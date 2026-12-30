/*
 * 白い熊 fork: the link badge in the file list — a small chain link on the top corner of the
 * thumbnail of a screenshot of 自由作業盤 that carries a link we may open, "so we see this is
 * a special image" (白い熊, 2026-12-27). It only marks; opening is the viewer's and the menu's.
 *
 * Whether a picture carries a link is read off the main thread and remembered by path, size
 * and modification time, so a row that scrolls back in costs nothing and a changed file is
 * read again. Local pictures only: a list must not read every remote picture it shows.
 */

package me.zhanghai.android.files.skui

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.isVisible
import java.util.concurrent.Executors
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.provider.linux.isLinuxPath

object SkShotBadge {
    private const val LIST_SIZE_DP = 16
    private const val GRID_SIZE_DP = 24

    private val links = LruCache<String, Boolean>(8192)
    private val executor = Executors.newFixedThreadPool(2) { runnable ->
        Thread(runnable, "sk-shot-badge").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Shows or hides the badge on [thumbnail]'s frame for [file]. [large] is the grid, where
     * the thumbnail is the whole tile.
     */
    fun bind(thumbnail: View, file: FileItem, large: Boolean) {
        val frame = thumbnail.parent as? FrameLayout ?: return
        var badge = frame.findViewById<ImageView>(R.id.sk_shot_badge)
        if (!file.mimeType.isImage || !file.path.isLinuxPath) {
            badge?.tag = null
            badge?.isVisible = false
            return
        }
        if (badge == null) {
            badge = create(frame, large)
        }
        badge.imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.LINK_BADGE))
        (badge.background as? GradientDrawable)?.setColor(skColor(SkThemeSlot.LINK_BADGE_DISC))
        val key = key(file)
        badge.tag = key
        val known = links.get(key)
        badge.isVisible = known == true
        if (known != null) {
            return
        }
        val path = file.path
        executor.execute {
            val hasLink = SkShots.read(path)?.let { SkShots.canOpen(it) } == true
            links.put(key, hasLink)
            if (hasLink) {
                mainHandler.post {
                    // The row may show another file by now.
                    if (badge.tag == key) {
                        badge.isVisible = true
                    }
                }
            }
        }
    }

    private fun key(file: FileItem): String {
        val attributes = file.attributes
        return "${file.path}|${attributes.size()}|${attributes.lastModifiedTime().toMillis()}"
    }

    private fun create(frame: FrameLayout, large: Boolean): ImageView {
        val density = frame.resources.displayMetrics.density
        fun dp(value: Int) = Math.round(value * density)
        val size = dp(if (large) GRID_SIZE_DP else LIST_SIZE_DP)
        val padding = dp(if (large) 4 else 2)
        val margin = if (large) dp(6) else 0
        val badge = ImageView(frame.context).apply {
            id = R.id.sk_shot_badge
            setImageResource(R.drawable.sk_ic_link)
            // A dark disc, so that the sign reads on any picture.
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(skColor(SkThemeSlot.LINK_BADGE_DISC))
            }
            setPadding(padding, padding, padding, padding)
            isVisible = false
        }
        frame.addView(
            badge,
            FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply {
                topMargin = margin
                marginEnd = margin
            }
        )
        return badge
    }
}
