/*
 * 白い熊 fork (skui): drop-in replacement for MaterialAlertDialogBuilder that
 * gives every dialog the 白い熊 look — solid black background with a yellow
 * border and pill buttons (the text colors come from the theme overlay).
 */

package me.zhanghai.android.files.skui

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import me.zhanghai.android.files.R

/**
 * @param destructive the dialog confirms a deletion: its main button is drawn in the danger
 * role, still an unfilled pill.
 */
class SkMaterialAlertDialogBuilder @JvmOverloads constructor(
    context: Context,
    overrideThemeResId: Int = 0,
    destructive: Boolean = false
) : MaterialAlertDialogBuilder(
    context,
    // The dialog buttons are pills: an overlay on top of the Material dialog theme.
    if (overrideThemeResId == 0 && SkUi.isSkThemeEnabled) {
        if (destructive) {
            R.style.ThemeOverlay_Sk_MaterialAlertDialog_Destructive
        } else {
            R.style.ThemeOverlay_Sk_MaterialAlertDialog
        }
    } else {
        overrideThemeResId
    }
) {
    init {
        // Material insets every dialog 80 dp from the top and the bottom of its window. With the
        // keyboard up on a short screen that leaves less height than title + text field + buttons
        // need, so the field's scroll view shrinks and cuts the bottom of the field off. A small
        // inset gives the room back to the content.
        val verticalInset = (VERTICAL_INSET_DP * context.resources.displayMetrics.density).toInt()
        setBackgroundInsetTop(verticalInset)
        setBackgroundInsetBottom(verticalInset)
        if (SkUi.isSkThemeEnabled) {
            setBackground(skPanel(context.resources.displayMetrics.density))
        }
    }

    // Hints, text fields, sliders and waiting rings in their roles.
    override fun create(): AlertDialog =
        super.create().also { SkWindowWatch.watch(it.window) }

    companion object {
        private const val VERTICAL_INSET_DP = 16
    }
}
