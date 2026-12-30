/*
 * 白い熊 fork (skui): what no theme attribute reaches, taken care of in every window — whichever
 * layout, dialog or library a view comes from (after 白い熊 メッセージ's helpers/Tooltips.kt).
 *
 * After each layout pass of a watched window its views are looked at once:
 *  - a view that carries a long-press hint hands it to SkTooltip, whose popup has our colours
 *    (the platform's hint takes its frame from private attributes);
 *  - a text field gets the cursor and the selection handles in their role;
 *  - a slider gets its two roles, a waiting ring or bar gets its one. A view whose own code
 *    has coloured it (the audio player, the progress dialog) keeps what it has.
 *
 * Watched are the window of every activity (AppActivity), of every dialog made by
 * SkMaterialAlertDialogBuilder, and those of our bottom sheets.
 */

package me.zhanghai.android.files.skui

import android.content.res.ColorStateList
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.SeekBar
import androidx.core.view.children
import com.google.android.material.progressindicator.BaseProgressIndicator
import me.zhanghai.android.files.R

object SkWindowWatch {
    fun watch(window: Window?) {
        val root = window?.decorView ?: return
        if (!SkUi.isSkThemeEnabled || root.getTag(R.id.sk_watched) != null) {
            return
        }
        root.setTag(R.id.sk_watched, true)
        root.viewTreeObserver.addOnGlobalLayoutListener { visit(root) }
    }

    private fun visit(view: View) {
        SkTooltip.adopt(view)
        if (view.getTag(R.id.sk_watched) == null) {
            when (view) {
                is EditText -> {
                    view.setTag(R.id.sk_watched, true)
                    colourField(view)
                }
                is SeekBar -> {
                    view.setTag(R.id.sk_watched, true)
                    colourSlider(view)
                }
                is ProgressBar -> {
                    view.setTag(R.id.sk_watched, true)
                    colourProgress(view)
                }
            }
        }
        if (view is ViewGroup) {
            view.children.forEach { visit(it) }
        }
    }

    private fun colourField(view: EditText) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return
        }
        val color = skColor(SkThemeSlot.FIELD_CURSOR)
        view.textCursorDrawable?.mutate()?.let {
            it.setTint(color)
            view.textCursorDrawable = it
        }
        view.textSelectHandle?.mutate()?.let {
            it.setTint(color)
            view.setTextSelectHandle(it)
        }
        view.textSelectHandleLeft?.mutate()?.let {
            it.setTint(color)
            view.setTextSelectHandleLeft(it)
        }
        view.textSelectHandleRight?.mutate()?.let {
            it.setTint(color)
            view.setTextSelectHandleRight(it)
        }
    }

    private fun colourSlider(view: SeekBar) {
        if (view.progressTintList != null || view.thumbTintList != null) {
            return
        }
        val color = ColorStateList.valueOf(skColor(SkThemeSlot.SLIDER))
        view.thumbTintList = color
        view.progressTintList = color
        view.progressBackgroundTintList =
            ColorStateList.valueOf(skColor(SkThemeSlot.SLIDER_TRACK))
    }

    private fun colourProgress(view: ProgressBar) {
        val color = skColor(SkThemeSlot.PROGRESS_RING)
        if (view is BaseProgressIndicator<*>) {
            view.setIndicatorColor(color)
            return
        }
        if (view.indeterminateTintList != null || view.progressTintList != null) {
            return
        }
        view.indeterminateTintList = ColorStateList.valueOf(color)
        view.progressTintList = ColorStateList.valueOf(color)
    }
}
