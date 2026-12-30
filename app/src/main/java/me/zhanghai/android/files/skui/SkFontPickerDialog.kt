/*
 * 白い熊 fork (skui): font picker — lists every available font with its name
 * drawn in its own typeface, plus an "Add font…" action for importing .ttf/.otf
 * files. Ported from the sister repos.
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import me.zhanghai.android.files.R

class SkFontPickerDialog(
    private val activity: Activity,
    private val onAddFont: () -> Unit,
    private val onPick: (fileName: String) -> Unit
) {
    private var dialog: AlertDialog? = null

    init {
        val density = activity.resources.displayMetrics.density
        val paddingH = (24 * density).toInt()
        val paddingV = (14 * density).toInt()

        val holder = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
        }

        fun addRow(label: String, typefaceFileName: String, onClick: () -> Unit) {
            holder.addView(
                TextView(activity).apply {
                    text = label
                    textSize = 18f
                    setTextColor(skColor(SkThemeSlot.DIALOG_TEXT))
                    typeface = skFontTypeface(typefaceFileName)
                    applySkRowIcon(R.drawable.sk_ic_text, skColor(SkIconRole.WRITE))
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(paddingH, paddingV, paddingH, paddingV)
                    background = skRowBackground()
                    setOnClickListener {
                        dialog?.dismiss()
                        onClick()
                    }
                }
            )
        }

        activity.skAvailableFontOptions().forEach { option ->
            addRow(option.displayName, option.fileName) {
                onPick(option.fileName)
            }
        }
        // Opens the system's picker: a pill with its ›.
        holder.addView(
            TextView(activity).apply {
                text = activity.getString(R.string.sk_font_add)
                textSize = 16f
                applySkPill()
                val chevron =
                    AppCompatResources.getDrawable(activity, R.drawable.sk_ic_chevron)?.mutate()
                chevron?.setTint(skColor(SkThemeSlot.PILL_TEXT))
                applySkRowIcon(
                    AppCompatResources.getDrawable(activity, R.drawable.add_icon_white_24dp),
                    skColor(SkIconRole.WRITE), chevron
                )
                setOnClickListener {
                    dialog?.dismiss()
                    onAddFont()
                }
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(paddingH, paddingV / 2, paddingH, 0) }
        )

        dialog = SkMaterialAlertDialogBuilder(activity)
            .setCustomTitle(skDialogTitle(activity, R.string.sk_font, R.drawable.sk_ic_text))
            .setView(ScrollView(activity).apply { addView(holder) })
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
