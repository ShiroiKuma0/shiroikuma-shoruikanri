/*
 * 白い熊 fork (skui): the file name of a grid tile on a line of its own (白い熊, 2026-12-25,
 * variant 2.2 of the grid-names sheet). Upstream sets the type icon, the name and the ⋮ button
 * side by side under the image, which leaves a large name only a few characters ("2026 / 09…").
 * Here the type icon and ⋮ move onto the image's corners, each on a small dark disc, and the
 * name has the tile's full width: one line, made smaller when it does not fit (down to
 * MIN_SCALE of the configured size), and cut in the middle only when even that is too long, so
 * the extension stays visible.
 *
 * With the name over the image (the grid style's overlay switch) the name lies on a dark band
 * along the bottom, and the discs stay at the image's bottom corners just above that band
 * (白い熊, 2026-12-25: the two icons belong at the bottom of the photo).
 */

package me.zhanghai.android.files.skui

import android.graphics.drawable.GradientDrawable
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import me.zhanghai.android.files.R

object SkGridName {
    private const val MIN_SCALE = 0.7f
    private const val DISC_DP = 40
    private const val DISC_MARGIN_DP = 4

    /** Once, when a grid tile is created: rebuild it as described above. */
    fun prepare(iconLayout: View, menuButton: View, nameText: TextView, frame: FrameLayout) {
        val density = nameText.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        (iconLayout.parent as? ViewGroup)?.removeView(iconLayout)
        (menuButton.parent as? ViewGroup)?.removeView(menuButton)
        for ((view, gravity) in listOf(iconLayout to Gravity.START, menuButton to Gravity.END)) {
            view.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(skColor(SkThemeSlot.GRID_DISC))
            }
            view.setPadding(dp(8), dp(8), dp(8), dp(8))
            frame.addView(
                view,
                FrameLayout.LayoutParams(dp(DISC_DP), dp(DISC_DP), Gravity.BOTTOM or gravity)
                    .apply {
                        val margin = dp(DISC_MARGIN_DP)
                        setMargins(margin, margin, margin, margin)
                    }
            )
        }
        nameText.apply {
            isSingleLine = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.MIDDLE
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
            setTag(R.id.sk_grid_name_default_size, textSize)
            addOnLayoutChangeListener { view, left, _, right, _, oldLeft, _, oldRight, _ ->
                if (right - left != oldRight - oldLeft) {
                    view.post { fit(view as TextView) }
                }
            }
        }
    }

    /** Before the slot and the grid style set their sizes: back to the layout's own size. */
    fun resetSize(nameText: TextView) {
        val size = nameText.getTag(R.id.sk_grid_name_default_size) as? Float ?: return
        nameText.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
    }

    /**
     * After the sizes are set: remember the configured size, size the name row for it, and put
     * the discs and the band where the overlay switch wants them.
     */
    fun place(nameText: TextView, nameRow: View, discs: List<View>, isOverlay: Boolean) {
        val density = nameText.resources.displayMetrics.density
        nameText.setTag(R.id.sk_grid_name_size, nameText.textSize)
        val rowHeight = nameText.lineHeight + (8 * density).toInt()
        nameRow.layoutParams = nameRow.layoutParams.apply { height = rowHeight }
        nameRow.setBackgroundColor(if (isOverlay) skColor(SkThemeSlot.GRID_BAND) else 0)
        val margin = (DISC_MARGIN_DP * density).toInt()
        val bottom = if (isOverlay) rowHeight + margin else margin
        for (disc in discs) {
            (disc.background as? GradientDrawable)?.setColor(skColor(SkThemeSlot.GRID_DISC))
            val params = disc.layoutParams as? FrameLayout.LayoutParams ?: continue
            if (params.bottomMargin != bottom) {
                params.bottomMargin = bottom
                disc.layoutParams = params
            }
        }
    }

    /** After the name is set, and whenever the tile's width changes. */
    fun fit(nameText: TextView) {
        val size = nameText.getTag(R.id.sk_grid_name_size) as? Float ?: return
        val available = nameText.width - nameText.paddingLeft - nameText.paddingRight
        if (available <= 0) {
            return
        }
        val paint = TextPaint(nameText.paint).apply { textSize = size }
        val needed = paint.measureText(nameText.text.toString())
        val fitted = if (needed <= available) size else {
            (size * available / needed).coerceAtLeast(size * MIN_SCALE)
        }
        if (nameText.textSize != fitted) {
            nameText.setTextSize(TypedValue.COMPLEX_UNIT_PX, fitted)
        }
    }
}
