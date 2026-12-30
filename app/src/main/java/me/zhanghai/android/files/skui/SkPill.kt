/*
 * 白い熊 fork (skui): the pill — the one button look of the black-yellow theme.
 *
 * A pill is fully round and never filled: an accent frame with the background
 * showing through. The main action of a block has a 3 dp frame and bold text,
 * every other action a 1.25 dp frame and normal text; they differ by weight
 * only. Buttons inflated from a theme get the same look from Widget.Sk.Pill
 * in sk_theme.xml — this file is for views built in code.
 */

package me.zhanghai.android.files.skui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources

const val SK_PILL_MAIN_STROKE_DP = 3f
const val SK_PILL_STROKE_DP = 1.25f

fun skPillStrokePx(density: Float, main: Boolean): Int =
    maxOf(1, Math.round((if (main) SK_PILL_MAIN_STROKE_DP else SK_PILL_STROKE_DP) * density))

/** The bare pill outline, without a ripple — for drawing on a canvas. */
fun skPillFrame(density: Float, ink: Int, fill: Int, main: Boolean): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 100 * density
        setColor(fill)
        setStroke(skPillStrokePx(density, main), ink)
    }

/** A pill background for a tappable view: the outline plus an accent ripple inside it. */
fun skPillBackground(
    density: Float,
    ink: Int,
    fill: Int = Color.TRANSPARENT,
    main: Boolean = false
): Drawable {
    // The ripple needs an opaque mask: the frame's own inside is transparent.
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 100 * density
        setColor(Color.WHITE)
    }
    return RippleDrawable(
        ColorStateList.valueOf((ink and 0x00FFFFFF) or 0x4D000000),
        skPillFrame(density, ink, fill, main),
        mask
    )
}

/** Turn a text view (or a Button) into a pill that hugs its label. */
fun TextView.applySkPill(
    main: Boolean = false,
    ink: Int = skColor(SkThemeSlot.PILL_TEXT),
    fill: Int = skColor(SkThemeSlot.PILL_GROUND),
    frame: Int = if (ink == skColor(SkThemeSlot.PILL_TEXT)) skColor(SkThemeSlot.PILL_FRAME) else ink
) {
    val density = resources.displayMetrics.density
    isAllCaps = false
    setTextColor(ink)
    typeface = Typeface.create(Typeface.SANS_SERIF, if (main) Typeface.BOLD else Typeface.NORMAL)
    background = skPillBackground(density, frame, fill, main)
    stateListAnimator = null
    minWidth = 0
    minimumWidth = 0
    minHeight = 0
    minimumHeight = 0
    val paddingH = (18 * density).toInt()
    val paddingV = (9 * density).toInt()
    setPadding(paddingH, paddingV, paddingH, paddingV)
}

/** The ground of a tappable plain row: nothing, and the pressed role as a ripple. */
fun skRowBackground(): Drawable =
    RippleDrawable(
        ColorStateList.valueOf(skColor(SkThemeSlot.LIST_PRESSED)), null, ColorDrawable(Color.WHITE)
    )

/** A colour swatch: a disc of the colour in the swatch-frame role. */
fun skSwatch(density: Float, color: Int): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(maxOf(1, Math.round(density)), skColor(SkThemeSlot.SWATCH_FRAME))
    }

/**
 * The icon of a row, at the start of its label: as tall as the label's text line (1.25 × its
 * text size), never under 18 dp, centred on the first line also when the label wraps. With no
 * [color] the drawable keeps its own.
 */
fun TextView.applySkRowIcon(icon: Drawable?, color: Int?, trailing: Drawable? = null) {
    icon ?: return
    val density = resources.displayMetrics.density
    val size = maxOf(Math.round(18 * density), Math.round(textSize * 1.25f))
    val drawable = icon.mutate()
    color?.let { drawable.setTint(it) }
    val placed = SkFirstLineIcon(drawable, this)
    placed.setBounds(0, 0, size, size)
    trailing?.setBounds(0, 0, size, size)
    compoundDrawablePadding = Math.round(8 * density)
    setCompoundDrawablesRelative(placed, null, trailing, null)
}

fun TextView.applySkRowIcon(iconRes: Int, color: Int) =
    applySkRowIcon(AppCompatResources.getDrawable(context, iconRes), color)

/**
 * The panel of a dialog, a sheet, a popup or a toast: a ground inside a 1 dp frame with round
 * corners. Built in code so both colours are roles.
 */
fun skPanel(
    density: Float,
    ground: Int = skColor(SkThemeSlot.DIALOG_GROUND),
    frame: Int = skColor(SkThemeSlot.DIALOG_FRAME),
    radiusDp: Float = 12f
): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusDp * density
        setColor(ground)
        setStroke(maxOf(1, Math.round(density)), frame)
    }
