/*
 * 白い熊 fork (skui): the two pills under the icons an editor offers — "App icon…" for the icon of
 * any installed app (SkAppPicker) and "Picture…" for a picture of one's own (SkSharePicture). The
 * one in use wears what was chosen, in the thick frame. For share pills and quick targets alike.
 */

package me.zhanghai.android.files.skui

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.StringRes
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.filelist.FileListActivity
import me.zhanghai.android.files.util.showToast
import kotlin.concurrent.thread

class SkOtherIcons(
    private val activity: ComponentActivity,
    /** What the picture is for, shown in the file dialog. */
    @StringRes private val purposeRes: Int,
    private val onTaken: (picture: String, isAppIcon: Boolean) -> Unit
) {
    private val density = activity.resources.displayMetrics.density
    private fun dp(value: Int) = Math.round(value * density)

    private var picture: String? = null

    private val flow = SkFlow(activity, dp(8))
    val view: View
        get() = flow

    /** [picture] is the one in use, if any: the icon of an app, or a picture of one's own. */
    fun show(picture: String?, isAppIcon: Boolean) {
        this.picture = picture
        flow.removeAllViews()
        flow.addView(
            otherIconPill(R.string.sk_share_app_icon, R.drawable.sk_ic_apps, isAppIcon) {
                SkAppPicker(activity) { onTaken(SkSharePicture.ofIcon(it), true) }
            }
        )
        flow.addView(
            otherIconPill(R.string.sk_share_picture, R.drawable.image_icon_white_24dp, !isAppIcon) {
                choosePicture()
            }
        )
    }

    // The one in use wears what was chosen.
    private fun otherIconPill(
        textRes: Int,
        iconRes: Int,
        isItsKind: Boolean,
        onClick: () -> Unit
    ): View {
        val chosen = picture?.takeIf { isItsKind }?.let { SkSharePicture.decode(activity, it) }
        val ink = skColor(SkThemeSlot.PILL_TEXT)
        return LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
            background = skPillBackground(
                density, skColor(if (chosen != null) SkThemeSlot.ACCENT else SkThemeSlot.PILL_FRAME),
                skColor(SkThemeSlot.PILL_GROUND), chosen != null
            )
            addView(
                ImageView(activity).apply {
                    setImageDrawable(chosen ?: SkSharePill.glyph(activity, iconRes, ink))
                },
                LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) }
            )
            addView(
                TextView(activity).apply {
                    setText(textRes)
                    textSize = 15f
                    setTextColor(ink)
                    if (chosen != null) setTypeface(typeface, Typeface.BOLD)
                }
            )
            addView(
                ImageView(activity).apply {
                    setImageDrawable(SkSharePill.glyph(activity, R.drawable.sk_ic_chevron, ink))
                }
            )
            isSelected = chosen != null
            setOnClickListener { onClick() }
        }
    }

    private fun choosePicture() {
        var launcher: ActivityResultLauncher<List<MimeType>>? = null
        launcher = activity.activityResultRegistry.register(
            "sk_other_icon_${System.nanoTime()}",
            FileListActivity.OpenFileContract { it.getText(purposeRes) }
        ) { path ->
            launcher?.unregister()
            if (path == null) {
                return@register
            }
            // It may lie on a server.
            thread(name = "sk-other-icon") {
                val newPicture = SkSharePicture.ofFile(path)
                activity.runOnUiThread {
                    if (!view.isAttachedToWindow) {
                        return@runOnUiThread
                    }
                    if (newPicture != null) {
                        onTaken(newPicture, false)
                    } else {
                        activity.showToast(R.string.sk_share_picture_unreadable)
                    }
                }
            }
        }
        launcher.launch(listOf(MimeType.IMAGE_ANY))
    }
}
