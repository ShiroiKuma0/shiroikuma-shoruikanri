/*
 * 白い熊 fork (skui): dialogs that live through folding, unfolding and turning the phone.
 *
 * Android answers such a change by making the activity anew. A dialog that is not a fragment is
 * gone then, with everything entered in it, and so is what another app was just asked for. So an
 * activity that shows such dialogs names the change in its configChanges
 * (orientation|screenSize|smallestScreenSize|screenLayout) and leaves it to this class:
 *
 * - While a dialog is open nothing is made anew. The dialog refits; what depends on the width, as
 *   the number of columns, is set again by its refit function.
 * - The screen behind has layouts and measures of its own per width, so it still has to be made
 *   anew, by the same recreation Android would have done — but only once the last dialog is
 *   closed and the activity is in front. Folded and unfolded again in the meantime, it is not.
 * - A screen that refits by itself (AppActivity.skRefitsInPlace: the file dialog) never is.
 *
 * What was asked of another app arrives with the activity still the same one. Its answer comes
 * before onPostResume, so a dialog it opens is seen here first.
 *
 * SkMaterialAlertDialogBuilder.show() holds its dialogs by itself; any other dialog that is not a
 * fragment calls [hold].
 */

package me.zhanghai.android.files.skui

import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.view.View
import androidx.lifecycle.Lifecycle
import me.zhanghai.android.files.app.AppActivity
import me.zhanghai.android.files.compat.recreateCompat

class SkFold(private val activity: AppActivity) {
    private data class Shape(val orientation: Int, val smallestWidthDp: Int, val widthDp: Int)

    private class Held(val dialog: Dialog) {
        var refit: (() -> Unit)? = null
    }

    private fun shapeOf(configuration: Configuration) =
        Shape(
            configuration.orientation, configuration.smallestScreenWidthDp,
            configuration.screenWidthDp
        )

    // What the screen was built for, and what it is now.
    private val builtFor = shapeOf(activity.resources.configuration)
    private var current = builtFor

    private val held = mutableListOf<Held>()

    fun onConfigurationChanged(configuration: Configuration) {
        val shape = shapeOf(configuration)
        if (shape == current) {
            return
        }
        current = shape
        held.toList().forEach { if (it.dialog.isShowing) it.refit?.invoke() }
        settleSoon()
    }

    /** To be called whenever the reason to wait may be over. */
    fun settleSoon() {
        // Posted: a dialog that is closed may just be making way for the next one.
        activity.window.decorView.post { settle() }
    }

    private fun settle() {
        held.removeAll { !it.dialog.isShowing }
        if (current != builtFor && held.isEmpty() && !activity.skRefitsInPlace &&
            activity.lifecycle.currentState == Lifecycle.State.RESUMED) {
            activity.recreateCompat()
        }
    }

    private fun hold(dialog: Dialog) {
        held += Held(dialog)
        dialog.window?.decorView?.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(view: View) {}

                override fun onViewDetachedFromWindow(view: View) {
                    settleSoon()
                }
            }
        )
    }

    companion object {
        /** To be called once [dialog] is shown. */
        fun hold(context: Context, dialog: Dialog) {
            foldOf(context)?.hold(dialog)
        }

        /** [refit] sets again what [dialog], which is held already, had chosen by the width. */
        fun onRefit(context: Context, dialog: Dialog, refit: () -> Unit) {
            foldOf(context)?.held?.find { it.dialog === dialog }?.refit = refit
        }

        private fun foldOf(context: Context): SkFold? {
            var each: Context? = context
            while (each is ContextWrapper) {
                if (each is AppActivity) {
                    return each.skFold
                }
                each = each.baseContext
            }
            return null
        }
    }
}
