/*
 * 白い熊 fork (skui): the per-directory style sheet, opened from the button at
 * the right of the address line. A bottom sheet with live controls — the list
 * stays visible above it and restyles as you slide. In grid view it edits the
 * directory's grid style; in the other views it edits the directory's separator
 * line for that view. Values are stored as per-directory overrides, so the
 * directory opens with them in any tab; "Reset" reverts to the global defaults
 * from the UI page.
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import com.google.android.material.bottomsheet.BottomSheetDialog
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.filelist.FileViewType

class SkGridStyleSheet(
    private val activity: Activity,
    private val path: Path,
    private val viewType: FileViewType,
    private val onChanged: () -> Unit
) {
    private val density = activity.resources.displayMetrics.density

    private fun dp(value: Int): Int = (value * density).toInt()

    private fun update(transform: (SkGridStyle) -> SkGridStyle) {
        SkGridStyles.set(path, transform(SkGridStyles.get(path) ?: SkGridStyle()))
        onChanged()
    }

    init {
        val dialog = BottomSheetDialog(activity)
        val holder = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = skPanel(activity.resources.displayMetrics.density)
            setPadding(dp(20), dp(16), dp(20), dp(20))
        }

        holder.addView(
            TextView(activity).apply {
                text = activity.getString(
                    if (viewType == FileViewType.GRID) {
                        R.string.sk_grid_style_title
                    } else {
                        R.string.sk_separator_style_title
                    }
                )
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(skColor(SkThemeSlot.DIALOG_TITLE))
                applySkRowIcon(
                    if (viewType == FileViewType.GRID) {
                        R.drawable.sk_ic_apps
                    } else {
                        R.drawable.sk_ic_list
                    }, skColor(SkThemeSlot.ICON)
                )
                setPadding(0, 0, 0, dp(8))
            }
        )

        if (viewType == FileViewType.GRID) {
            addGridControls(holder, dialog)
        } else {
            addSeparatorControls(holder, dialog)
        }

        dialog.setContentView(holder)
        SkWindowWatch.watch(dialog.window)
        // Let our bordered background show instead of the sheet's own.
        (holder.parent as? View)?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        dialog.show()
        SkFold.hold(activity, dialog)
    }

    // Non-grid views: the separator line under each file, for this directory + view.
    private fun addSeparatorControls(holder: LinearLayout, dialog: BottomSheetDialog) {
        addSlider(
            holder, R.string.sk_ui_separator_thickness, 0, 8,
            SkSeparators.effectiveDirectoryThickness(path, viewType)
        ) { value ->
            SkSeparators.setDirectoryThickness(path, viewType, value)
            onChanged()
        }
        addColorRow(
            holder, R.string.sk_ui_separator_color,
            SkSeparators.effectiveDirectoryColor(path, viewType)
        ) { color ->
            SkSeparators.setDirectoryColor(path, viewType, color)
            onChanged()
        }
        addResetRow(holder, dialog) { SkSeparators.clearDirectory(path, viewType) }
    }

    private fun addGridControls(holder: LinearLayout, dialog: BottomSheetDialog) {
        val effective = skEffectiveGridStyle(path)

        addSlider(holder, R.string.sk_font_size, 0, 40, effective.textSizeSp, isSp = true) { value ->
            update { it.copy(textSizeSp = value) }
        }
        addSlider(holder, R.string.sk_ui_grid_image_width, 48, 320, effective.imageWidthDp) { value ->
            update { it.copy(imageWidthDp = value) }
        }
        addSlider(
            holder, R.string.sk_ui_grid_image_height, 48, 320, effective.imageHeightDp
        ) { value ->
            update { it.copy(imageHeightDp = value) }
        }
        addSlider(holder, R.string.sk_ui_grid_padding_h, 0, 32, effective.paddingHDp) { value ->
            update { it.copy(paddingHDp = value) }
        }
        addSlider(holder, R.string.sk_ui_grid_padding_v, 0, 32, effective.paddingVDp) { value ->
            update { it.copy(paddingVDp = value) }
        }
        addSlider(holder, R.string.sk_ui_grid_text_gap, 0, 24, effective.textGapDp) { value ->
            update { it.copy(textGapDp = value) }
        }
        addSwitch(holder, R.string.sk_ui_grid_text_overlay, effective.isTextOverlay) { checked ->
            update { it.copy(textOverlay = if (checked) 1 else 0) }
        }
        addSwitch(holder, R.string.sk_ui_grid_text_show, effective.isTextVisible) { checked ->
            update { it.copy(textVisible = if (checked) 1 else 0) }
        }
        addResetRow(holder, dialog) { SkGridStyles.set(path, null) }
    }

    private fun addResetRow(holder: LinearLayout, dialog: BottomSheetDialog, onReset: () -> Unit) {
        holder.addView(
            TextView(activity).apply {
                text = activity.getString(R.string.sk_grid_style_reset)
                textSize = 15f
                applySkPill()
                setOnClickListener {
                    onReset()
                    onChanged()
                    dialog.dismiss()
                }
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.END
                topMargin = dp(10)
            }
        )
    }

    private fun addColorRow(
        holder: LinearLayout,
        @StringRes labelRes: Int,
        color: Int,
        onResult: (Int?) -> Unit
    ) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = skRowBackground()
            setPadding(0, dp(6), 0, dp(6))
        }
        row.addView(
            TextView(activity).apply {
                text = activity.getString(labelRes)
                textSize = 14f
                setTextColor(skColor(SkThemeSlot.DIALOG_TEXT))
                applySkRowIcon(R.drawable.sk_ic_palette, skColor(SkIconRole.VIEW))
                layoutParams =
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        val swatch = View(activity).apply {
            background = skSwatch(density, color)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
        }
        row.addView(swatch)
        row.setOnClickListener {
            SkColorPickerDialog(activity, color, activity.getString(labelRes)) { newColor ->
                onResult(newColor)
                (swatch.background as? GradientDrawable)
                    ?.setColor(newColor ?: SkSeparators.DEFAULT_COLOR)
            }
        }
        holder.addView(row)
    }

    private fun addSlider(
        holder: LinearLayout,
        @StringRes labelRes: Int,
        min: Int,
        max: Int,
        value: Int,
        isSp: Boolean = false,
        onChange: (Int) -> Unit
    ) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        fun format(v: Int): String =
            when {
                isSp && v <= 0 -> activity.getString(R.string.sk_font_size_default)
                isSp -> activity.getString(R.string.sk_font_size_sp_format, v)
                else -> activity.getString(R.string.sk_ui_dp_format, v)
            }
        row.addView(
            TextView(activity).apply {
                text = activity.getString(labelRes)
                textSize = 14f
                setTextColor(skColor(SkThemeSlot.DIALOG_TEXT))
                applySkRowIcon(
                    if (isSp) R.drawable.sk_ic_text else R.drawable.sk_ic_tune,
                    skColor(SkIconRole.VIEW)
                )
                layoutParams =
                    LinearLayout.LayoutParams(dp(124), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
        )
        val valueView = TextView(activity).apply {
            textSize = 13f
            setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
            text = format(value)
            layoutParams = LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT)
            gravity = Gravity.END
        }
        val seekBar = SeekBar(activity).apply {
            this.max = max - min
            progress = (value - min).coerceIn(0, max - min)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(seekBar)
        row.addView(valueView)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) {
                    return
                }
                val newValue = progress + min
                valueView.text = format(newValue)
                onChange(newValue)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
        holder.addView(row)
    }

    private fun addSwitch(
        holder: LinearLayout,
        @StringRes labelRes: Int,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = skRowBackground()
            setPadding(0, dp(4), 0, dp(4))
        }
        row.addView(
            TextView(activity).apply {
                text = activity.getString(labelRes)
                textSize = 14f
                setTextColor(skColor(SkThemeSlot.DIALOG_TEXT))
                applySkRowIcon(R.drawable.sk_ic_toggle, skColor(SkIconRole.VIEW))
                layoutParams =
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        val switch = SkSwitch(activity).apply { isChecked = checked }
        switch.setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        row.addView(switch)
        row.setOnClickListener { switch.toggle() }
        holder.addView(row)
    }
}
