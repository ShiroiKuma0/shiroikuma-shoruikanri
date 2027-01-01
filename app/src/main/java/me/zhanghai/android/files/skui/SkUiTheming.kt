/*
 * 白い熊 fork (skui): helpers for applying the configured slot colors and fonts
 * to real views (toolbars, text views), used by the wired-up surfaces.
 */

package me.zhanghai.android.files.skui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.util.TypedValue
import android.view.Menu
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.view.menu.MenuItemImpl
import androidx.appcompat.widget.Toolbar
import androidx.core.view.MenuItemCompat
import androidx.core.view.children
import me.zhanghai.android.files.R

/** Apply a slot's font family / weight / size, leaving the view's colors alone. */
fun TextView.applySkFontOnly(slot: SkThemeSlot) {
    typeface = skTypeface(SkUi.getFontFamily(slot.key), SkUi.getFontWeight(slot.key))
    val sizeSp = SkUi.getFontSize(slot.key)
    if (sizeSp > 0) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
    }
}

/**
 * The icon of a bar's button that deletes: a solid bin in a ring, in the danger role; the others
 * keep the colour of their bar. For a menu that is inflated after applySkChrome, too. (In a ⋮
 * menu the rows see to it themselves, SkPillMenuItemView.)
 */
@SuppressLint("RestrictedApi")
fun Menu.applySkDestructiveIcons(context: Context) {
    if (!SkUi.isSkThemeEnabled) {
        return
    }
    for (item in children) {
        if (SkMenuPills.isDestructive(item) && item.icon != null) {
            if (item is MenuItemImpl
                && (item.requiresActionButton() || item.requestsActionButton())) {
                item.icon = skDeleteRingIcon(context)
            }
            MenuItemCompat.setIconTintList(
                item, ColorStateList.valueOf(skColor(SkThemeSlot.DANGER))
            )
        }
    }
}

// The ring reaches over the edges of an ordinary 24 dp icon, whose size the button goes on seeing:
// nothing in the bar moves or grows.
private fun skDeleteRingIcon(context: Context): Drawable? {
    val ring = AppCompatResources.getDrawable(context, R.drawable.sk_ic_delete_ring) ?: return null
    val iconSize = Math.round(24 * context.resources.displayMetrics.density)
    return InsetDrawable(ring, (iconSize - ring.intrinsicWidth) / 2)
}

/**
 * Apply background, title/subtitle color + font and icon tints to a toolbar.
 * The title/subtitle text views are looked up after layout since Toolbar
 * creates them lazily.
 */
fun Toolbar.applySkChrome(
    backgroundSlot: SkThemeSlot,
    titleSlot: SkThemeSlot,
    subtitleSlot: SkThemeSlot?,
    iconsSlot: SkThemeSlot
) {
    setBackgroundColor(skColor(backgroundSlot))
    setTitleTextColor(skColor(titleSlot))
    subtitleSlot?.let { setSubtitleTextColor(skColor(it)) }
    val iconColor = skColor(iconsSlot)
    navigationIcon?.setTint(iconColor)
    overflowIcon?.setTint(iconColor)
    menu?.let { menu ->
        for (index in 0 until menu.size()) {
            menu.getItem(index).takeIf { !SkMenuPills.isDestructive(it) }?.icon?.setTint(iconColor)
        }
        menu.applySkDestructiveIcons(context)
    }
    post {
        val titleText = title?.toString()
        val subtitleText = subtitle?.toString()
        children.filterIsInstance<TextView>().forEach { textView ->
            when (textView.text?.toString()) {
                titleText -> textView.applySkFontOnly(titleSlot)
                subtitleText -> subtitleSlot?.let { textView.applySkFontOnly(it) }
            }
        }
    }
}
