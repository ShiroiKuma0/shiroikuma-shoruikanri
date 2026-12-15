/*
 * 白い熊 fork: the storage bar — how full a volume is, used against total.
 *
 * Drawn in the drawer under every local storage (bar alone: the item's subtitle already says how
 * much is free) and under the path row of the file list (bar with a line of text above it).
 */

package me.zhanghai.android.files.diskusage

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Environment
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.JavaFile
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.storage.FileSystemRoot
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.skColor
import kotlin.math.max

/** The size and the free space of the volume a path lives on. */
class SkStorageSpace(val total: Long, val free: Long) {
    val used: Long
        get() = max(0L, total - free)

    /** Less than a tenth is free: the bar turns to its warning colour. */
    val isLow: Boolean
        get() = free * 10 < total

    companion object {
        /**
         * The space of the volume [linuxPath] lives on, or null when it is not known. "Free" is
         * what the drawer has always shown ([JavaFile.getFreeSpace]).
         */
        fun of(linuxPath: String): SkStorageSpace? {
            var path = linuxPath
            var total = JavaFile.getTotalSpace(path)
            if (total == 0L && path == FileSystemRoot.LINUX_PATH) {
                // The root may be a ramdisk on old systems; the system partition stands in for it.
                path = Environment.getRootDirectory().path
                total = JavaFile.getTotalSpace(path)
            }
            if (total <= 0L) {
                return null
            }
            return SkStorageSpace(total, JavaFile.getFreeSpace(path))
        }
    }
}

class SkStorageBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    /** Whether a line of text ("12.3 GB used of 256 GB" … "243 GB free") stands above the bar. */
    var showText: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
                invalidate()
            }
        }

    private var space: SkStorageSpace? = null

    private val barHeight = dp(5f)
    private val gap = dp(3f)
    private val barRect = RectF()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, 12f, resources.displayMetrics
        )
    }

    fun setSpace(space: SkStorageSpace?) {
        this.space = space
        visibility = if (space != null) VISIBLE else GONE
        contentDescription = space?.let { usedText(it) + " · " + freeText(it) }
        invalidate()
    }

    private fun usedText(space: SkStorageSpace): String =
        context.getString(
            R.string.sk_disk_used_of_format,
            space.used.asFileSize().formatHumanReadable(context),
            space.total.asFileSize().formatHumanReadable(context)
        )

    private fun freeText(space: SkStorageSpace): String =
        context.getString(
            R.string.sk_disk_free_format, space.free.asFileSize().formatHumanReadable(context)
        )

    private fun textHeight(): Float = if (showText) {
        val metrics = textPaint.fontMetrics
        metrics.descent - metrics.ascent
    } else {
        0f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = paddingTop + paddingBottom + barHeight +
            (if (showText) textHeight() + gap else 0f)
        setMeasuredDimension(width, kotlin.math.ceil(height).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val space = space ?: return
        val left = paddingLeft.toFloat()
        val right = (width - paddingRight).toFloat()
        var top = paddingTop.toFloat()
        if (showText) {
            textPaint.color = skColor(SkThemeSlot.DISK_TEXT)
            val baseline = top - textPaint.fontMetrics.ascent
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(usedText(space), left, baseline, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = skColor(
                if (space.isLow) SkThemeSlot.DISK_LOW else SkThemeSlot.DISK_TEXT
            )
            canvas.drawText(freeText(space), right, baseline, textPaint)
            top += textHeight() + gap
        }
        val radius = barHeight / 2
        barRect.set(left, top, right, top + barHeight)
        barPaint.color = skColor(SkThemeSlot.DISK_FREE)
        canvas.drawRoundRect(barRect, radius, radius, barPaint)
        val fraction = (space.used.toDouble() / space.total).coerceIn(0.0, 1.0).toFloat()
        if (fraction > 0f) {
            // Never thinner than the bar is high, so a nearly empty volume still shows a dot.
            val usedRight = max(left + barHeight, left + (right - left) * fraction)
            barRect.set(left, top, usedRight, top + barHeight)
            barPaint.color = skColor(
                if (space.isLow) SkThemeSlot.DISK_LOW else SkThemeSlot.DISK_USED
            )
            canvas.drawRoundRect(barRect, radius, radius, barPaint)
        }
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
}
