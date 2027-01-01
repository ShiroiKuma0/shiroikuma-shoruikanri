/*
 * 白い熊 fork (skui): how a pill of the share dialog looks — what it is by itself (SkSharePill) and
 * what was changed on it in its editor (SkShare.Edit), put together. The dialog, its menus and the
 * editor's preview all draw from here.
 *
 * A colour changes the glyph only, unless the frame and the text were switched on too. An app's
 * own icon and the picture a destination came with are never tinted. The small icon of the app at
 * the lower right says where the item goes, wherever the pill does not show the app's own icon.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import me.zhanghai.android.files.R

/** A pill as it is without any change. The icons are asked for anew each time they are drawn. */
class SkSharePill(
    /** Under which its place in the order, its edits and whether it is hidden are kept. */
    val key: String,
    val name: String,
    /** The icon of the app behind it; null when the app is gone. */
    val appIcon: () -> Drawable?,
    /** For a direct target only. */
    val link: SkShare.Link? = null
) {
    private val hasPicture: Boolean
        get() = link?.picture != null

    fun shownName(edit: SkShare.Edit?): String = edit?.name ?: name

    fun icon(context: Context, edit: SkShare.Edit?): Drawable {
        val glyph = edit?.icon
        val app = appIcon()
        val picture = edit?.picture?.let { SkSharePicture.decode(context, it) }
        val base = when {
            picture != null -> picture
            glyph != null -> glyph(context, SkQuickTargets.glyphRes(glyph), edit.color)
            else -> ownIcon(context, app)
        }
        // Nothing to add where the icon is the app's own already.
        return if (app != null && (picture != null || glyph != null || hasPicture)) {
            SkShareIconDrawable(base, app.fresh(), pillGround())
        } else {
            base
        }
    }

    /** The first icon the editor offers. */
    fun ownIcon(context: Context, app: Drawable? = appIcon()): Drawable =
        link?.pictureDrawable(context) ?: app
            ?: glyph(context, R.drawable.sk_share_icon_control_normal_24dp, null)

    fun frameColor(edit: SkShare.Edit?): Int =
        edit?.color?.takeIf { edit.colorsFrame } ?: skColor(SkThemeSlot.MENU_ROW_FRAME)

    fun textColor(edit: SkShare.Edit?): Int =
        edit?.color?.takeIf { edit.colorsText } ?: skColor(SkThemeSlot.MENU_LABEL)

    companion object {
        /** The colour of a glyph with "Own colours". */
        val glyphColor: Int
            get() = skColor(SkThemeSlot.MENU_LABEL)

        fun glyph(context: Context, res: Int, color: Int?): Drawable =
            AppCompatResources.getDrawable(context, res)!!.mutate()
                .apply { setTint(color ?: glyphColor) }

        // The badge has bounds of its own.
        private fun Drawable.fresh(): Drawable = constantState?.newDrawable()?.mutate() ?: this

        private fun pillGround(): Int =
            ColorUtils.compositeColors(
                skColor(SkThemeSlot.PILL_GROUND),
                ColorUtils.setAlphaComponent(skColor(SkThemeSlot.DIALOG_GROUND), 255)
            )
    }
}

/** An icon with the small icon of an app at its lower right, on a disc of the ground. */
class SkShareIconDrawable(
    private val base: Drawable,
    private val app: Drawable,
    ground: Int
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ground }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height())
        if (size <= 0) {
            return
        }
        // The icon a little smaller than the bounds, so that the small one can stand out of it.
        val iconSize = Math.round(size * 0.86f)
        base.setBounds(b.left, b.top, b.left + iconSize, b.top + iconSize)
        base.draw(canvas)
        val diameter = size * 0.54f
        val left = b.left + size - diameter
        val top = b.top + size - diameter
        canvas.drawCircle(left + diameter / 2, top + diameter / 2, diameter / 2, fill)
        val inset = diameter * 0.08f
        app.setBounds(
            Math.round(left + inset), Math.round(top + inset),
            Math.round(left + diameter - inset), Math.round(top + diameter - inset)
        )
        app.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        base.alpha = alpha
        app.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = -1

    override fun getIntrinsicHeight(): Int = -1
}
