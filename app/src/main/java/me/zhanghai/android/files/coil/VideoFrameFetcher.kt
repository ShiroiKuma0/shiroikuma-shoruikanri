/*
 * Copyright (c) 2022 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.coil

import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.DecodeUtils
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.request.videoFrameOption
import coil.request.videoFramePercent
import me.zhanghai.android.files.compat.getFrameAtTimeCompat
import me.zhanghai.android.files.compat.getScaledFrameAtTimeCompat
import me.zhanghai.android.files.compat.use
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class VideoFrameFetcher(
    private val options: Options,
    private val setDataSource: MediaMetadataRetriever.() -> Unit
) : Fetcher {
    override suspend fun fetch(): FetchResult =
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource()
            val rotation =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
            var srcWidth: Int
            var srcHeight: Int
            when (rotation) {
                90, 270 -> {
                    srcWidth =
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                            ?.toIntOrNull() ?: 0
                    srcHeight =
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                            ?.toIntOrNull() ?: 0
                }
                else -> {
                    srcWidth =
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                            ?.toIntOrNull() ?: 0
                    srcHeight =
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                            ?.toIntOrNull() ?: 0
                }
            }
            val durationMillis =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            // 1/3 is the first percentage tried by totem-video-thumbnailer.
            // @see https://gitlab.gnome.org/GNOME/totem/-/blob/master/src/totem-video-thumbnailer.c#L543
            val framePercent = options.parameters.videoFramePercent() ?: (1.0 / 3.0)
            // 白い熊 fork: a file may carry a nonsense duration (an MKV with a placeholder of
            // Long.MAX_VALUE µs); the frame at a third of it lies far past the end and comes back
            // null. Such a duration is not used, and a missing frame is asked for again at 10 s
            // and then at the start.
            val isDurationPlausible = durationMillis in 1..SK_MAX_PLAUSIBLE_DURATION_MILLIS
            val skFrameMicrosList = buildList {
                if (isDurationPlausible) {
                    add(
                        TimeUnit.MICROSECONDS.convert(
                            (framePercent * durationMillis).roundToLong(), TimeUnit.MILLISECONDS
                        )
                    )
                }
                if (!isDurationPlausible || durationMillis > SK_FALLBACK_FRAME_MICROS / 1000) {
                    add(SK_FALLBACK_FRAME_MICROS)
                }
                add(0L)
            }.distinct()
            var frameMicros = skFrameMicrosList.first()
            val frameOption = options.parameters.videoFrameOption()
                ?: MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            val bitmapParams = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                MediaMetadataRetriever.BitmapParams().apply { preferredConfig = options.config }
            } else {
                null
            }
            var outBitmap: android.graphics.Bitmap? = null
            for (skFrameMicros in skFrameMicrosList) {
                frameMicros = skFrameMicros
                outBitmap = try {
                    skGetFrame(retriever, frameMicros, frameOption, bitmapParams, srcWidth, srcHeight)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
                if (outBitmap != null) {
                    break
                }
            }
            if (outBitmap != null && (srcWidth <= 0 || srcHeight <= 0
                    || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1)) {
                srcWidth = outBitmap.width
                srcHeight = outBitmap.height
            }
            val dstWidth = options.size.widthPx(options.scale) { srcWidth }
            val dstHeight = options.size.heightPx(options.scale) { srcHeight }
            val rawScale = DecodeUtils.computeSizeMultiplier(
                srcWidth = srcWidth,
                srcHeight = srcHeight,
                dstWidth = dstWidth,
                dstHeight = dstHeight,
                scale = options.scale
            )
            checkNotNull(outBitmap) { "Failed to decode frame at $frameMicros microseconds" }
            val scale = if (options.allowInexactSize) {
                rawScale.coerceAtMost(1.0)
            } else {
                rawScale
            }
            val width = (scale * srcWidth).roundToInt()
            val height = (scale * srcHeight).roundToInt()
            val isValidSize = if (options.allowInexactSize) {
                outBitmap.width <= width && outBitmap.height <= height
            } else {
                outBitmap.width == width && outBitmap.height == height
            }
            val isValidConfig = outBitmap.config?.isHardware != true || options.config.isHardware
            val bitmap = if (isValidSize && isValidConfig) {
                outBitmap
            } else {
                val config = options.config.toSoftware()
                createBitmap(width, height, config).applyCanvas {
                    scale(scale.toFloat(), scale.toFloat())
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    drawBitmap(outBitmap, 0f, 0f, paint)
                    outBitmap.recycle()
                }
            }
            DrawableResult(
                drawable = bitmap.toDrawable(options.context.resources),
                isSampled = scale < 1.0,
                dataSource = DataSource.DISK
            )
        }

    // 白い熊 fork: upstream's frame grab, moved here so that it can be tried at several times.
    private fun skGetFrame(
        retriever: MediaMetadataRetriever,
        frameMicros: Long,
        frameOption: Int,
        bitmapParams: MediaMetadataRetriever.BitmapParams?,
        srcWidth: Int,
        srcHeight: Int
    ): android.graphics.Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
            && srcWidth > 0 && srcHeight > 0) {
            val dstWidth = options.size.widthPx(options.scale) { srcWidth }
            val dstHeight = options.size.heightPx(options.scale) { srcHeight }
            val rawScale = DecodeUtils.computeSizeMultiplier(
                srcWidth = srcWidth,
                srcHeight = srcHeight,
                dstWidth = dstWidth,
                dstHeight = dstHeight,
                scale = options.scale
            )
            val scale = if (options.allowInexactSize) {
                rawScale.coerceAtMost(1.0)
            } else {
                rawScale
            }
            val width = (scale * srcWidth).roundToInt()
            val height = (scale * srcHeight).roundToInt()
            retriever.getScaledFrameAtTimeCompat(
                frameMicros, frameOption, width, height, bitmapParams
            )
        } else {
            retriever.getFrameAtTimeCompat(frameMicros, frameOption, bitmapParams)
        }

    companion object {
        // 白い熊 fork: a week; anything longer is taken for a placeholder.
        private const val SK_MAX_PLAUSIBLE_DURATION_MILLIS = 7L * 24 * 60 * 60 * 1000
        private const val SK_FALLBACK_FRAME_MICROS = 10_000_000L
    }

    abstract class Factory<T : Any> : Fetcher.Factory<T> {
        override fun create(data: T, options: Options, imageLoader: ImageLoader): Fetcher =
            VideoFrameFetcher(options) { setDataSource(data) }

        protected abstract fun MediaMetadataRetriever.setDataSource(data: T)
    }
}
