/*
 * 白い熊 fork (skui): the editor of a quick target (SkQuickTargets) — opened by "Add quick
 * target…" in a file's menu, by the plus of the quick bar, by Edit on a target and from the
 * arranging dialog.
 *
 * Kind first, then the destination; the name, icon and colour follow from those and can each be
 * changed. The pill on top is a live preview. The two switches at the end decide where the
 * target is shown; a new target is shown where it was added from.
 */

package me.zhanghai.android.files.skui

import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.filelist.FileListActivity
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.util.showToast

class SkQuickTargetEditor(
    private val activity: AppCompatActivity,
    existing: SkQuickTarget?,
    /** For a new target: the directory a Copy / Move target starts with. */
    startDirectory: Path? = null,
    /** For a new target: the place it was added from, where it is shown from the start. */
    addedFrom: SkQuickPlace? = null,
    private val onDone: () -> Unit = {}
) {
    private val density = activity.resources.displayMetrics.density
    private fun dp(value: Int) = Math.round(value * density)

    private val id = existing?.id ?: SkQuickTarget.newId()
    private val isNew = existing == null
    private var kind = existing?.kind ?: SkQuickKind.COPY
    private var component: String? = existing?.component
    private var shareDestination: String? = existing?.destination
    private var shareDestinationLabel: String? = existing?.destinationLabel
    private var script: String = if (existing?.kind == SkQuickKind.TERMUX) existing.path.orEmpty() else ""
    private var directory: String =
        if (existing?.kind?.isTransfer == true) {
            existing.path.orEmpty()
        } else {
            startDirectory?.takeIf { it.isLinuxPath }?.toString().orEmpty()
        }
    private var background = existing?.background ?: false
    private var icon: String? = existing?.icon

    // The icon of some app or a picture of one's own, in the place of the icon.
    private var picture: String? = existing?.picture
    private var isAppIcon = existing?.isAppIcon ?: false
    private var color: Int? = existing?.color
    private var inMenu = existing?.let { SkQuickTargets.isIn(SkQuickPlace.MENU, it.id) }
        ?: (addedFrom != SkQuickPlace.BAR)
    private var inBar = existing?.let { SkQuickTargets.isIn(SkQuickPlace.BAR, it.id) }
        ?: (addedFrom != SkQuickPlace.MENU)

    private val preview = FrameLayout(activity)
    private val kindRow = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
    private val destination = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val nameEdit = EditText(activity).apply {
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        setSingleLine()
        setText(existing?.name.orEmpty())
    }
    private val iconGrid = GridLayout(activity)
    private val otherIcons =
        SkOtherIcons(activity, R.string.sk_fd_for_quick_icon) { newPicture, isOfApp ->
            picture = newPicture
            isAppIcon = isOfApp
            rebuildIcons()
            refreshPreview()
        }
    private val colorRow = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private var dialog: AlertDialog? = null

    init {
        nameEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = refreshPreview()
        })
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(8))
            addView(preview)
            addView(caption(R.string.sk_quick_kind))
            addView(kindRow)
            addView(caption(R.string.sk_quick_destination))
            addView(destination)
            addView(caption(R.string.sk_quick_name))
            addView(nameEdit)
            addView(caption(R.string.sk_quick_icon))
            addView(iconGrid)
            addView(
                otherIcons.view,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            )
            addView(caption(R.string.sk_quick_color))
            addView(
                android.widget.HorizontalScrollView(activity).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(colorRow)
                }
            )
            addView(caption(R.string.sk_quick_show_in))
            addView(switchRow(R.string.sk_quick_place_menu, inMenu) { inMenu = it })
            addView(switchRow(R.string.sk_quick_place_bar, inBar) { inBar = it })
        }
        val builder = SkMaterialAlertDialogBuilder(activity)
            .setCustomTitle(
                skDialogTitle(
                    activity, if (isNew) R.string.sk_quick_new else R.string.sk_quick_edit,
                    R.drawable.sk_ic_q_bolt
                )
            )
            .setView(ScrollView(activity).apply { addView(form) })
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)
        if (!isNew) {
            builder.setNeutralButton(R.string.delete, null)
        }
        rebuildKind()
        dialog = builder.show().also { shown ->
            SkFold.onRefit(activity, shown) { rebuildIcons() }
            shown.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save() }
            shown.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener { confirmDelete() }
        }
    }

    // --- Building ---

    private fun caption(textRes: Int) = TextView(activity).apply {
        text = activity.getString(textRes)
        textSize = 13f
        setTextColor(skColor(SkThemeSlot.NOTE))
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun switchRow(textRes: Int, checked: Boolean, onToggle: (Boolean) -> Unit): View {
        val switch = SkSwitch(activity).apply {
            isChecked = checked
            minHeight = 0
            minimumHeight = 0
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            addView(switch)
            addView(
                TextView(activity).apply {
                    text = activity.getString(textRes)
                    textSize = 16f
                    setTextColor(skColor(SkThemeSlot.TEXT))
                    setPaddingRelative(dp(12), 0, 0, 0)
                }
            )
            setOnClickListener { switch.toggle() }
        }
    }

    /** A plain pill: an icon, a label, and the › when it opens something. */
    private fun pill(
        label: String,
        iconRes: Int,
        role: SkIconRole,
        main: Boolean = false,
        opens: Boolean = false,
        onClick: () -> Unit
    ): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(dp(10), dp(7), dp(12), dp(7))
        background = skPillBackground(
            density, skColor(SkThemeSlot.PILL_FRAME), skColor(SkThemeSlot.PILL_GROUND), main
        )
        if (iconRes != 0) {
            addView(
                ImageView(activity).apply {
                    setImageDrawable(AppCompatResources.getDrawable(activity, iconRes))
                    imageTintList = ColorStateList.valueOf(skColor(role))
                    layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
                        .apply { marginEnd = dp(6) }
                }
            )
        }
        addView(
            TextView(activity).apply {
                text = label
                textSize = 15f
                setSingleLine()
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(skColor(SkThemeSlot.PILL_TEXT))
                if (main) setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
            }
        )
        if (opens) {
            addView(
                TextView(activity).apply {
                    text = "\u203A"
                    textSize = 20f
                    setTextColor(skColor(SkThemeSlot.PILL_TEXT))
                    setPaddingRelative(dp(8), 0, 0, 0)
                }
            )
        }
        setOnClickListener { onClick() }
    }

    private fun rebuildKind() {
        kindRow.removeAllViews()
        for (each in SkQuickKind.entries) {
            val selected = each == kind
            kindRow.addView(
                pill(
                    activity.getString(each.labelRes), each.badgeRes, SkIconRole.VIEW, selected
                ) {
                    if (kind != each) {
                        kind = each
                        rebuildKind()
                    }
                }.apply {
                    (getChildAt(0) as? ImageView)?.imageTintList =
                        ColorStateList.valueOf(skColor(each.slot))
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
            )
        }
        rebuildDestination()
        rebuildIcons()
        rebuildColors()
        refreshPreview()
    }

    private fun rebuildDestination() {
        destination.removeAllViews()
        when (kind) {
            SkQuickKind.SHARE -> {
                val flat = component
                val name = flat?.let { ComponentName.unflattenFromString(it) }
                    ?.let { SkQuickTargets.componentLabel(activity, it) }
                destination.addView(
                    pill(
                        name ?: activity.getString(R.string.sk_quick_choose_app),
                        R.drawable.sk_share_icon_control_normal_24dp, SkIconRole.SHARE,
                        opens = true
                    ) { chooseApp() }
                )
                addShareDestinationRows()
            }
            SkQuickKind.TERMUX -> {
                destination.addView(
                    EditText(activity).apply {
                        inputType = InputType.TYPE_CLASS_TEXT or
                            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        hint = activity.getString(R.string.sk_termux_path_hint)
                        setSingleLine()
                        setText(script)
                        addTextChangedListener(watcher { script = it; refreshPreview() })
                    }
                )
                destination.addView(
                    switchRow(R.string.sk_termux_run_in_terminal, !background) {
                        background = !it
                    }
                )
            }
            SkQuickKind.COPY, SkQuickKind.MOVE -> {
                val edit = EditText(activity).apply {
                    inputType = InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    hint = activity.getString(R.string.sk_quick_directory_hint)
                    setSingleLine()
                    setText(directory)
                    addTextChangedListener(watcher { directory = it; refreshPreview() })
                }
                destination.addView(edit)
                destination.addView(
                    pill(
                        activity.getString(R.string.sk_quick_choose_directory),
                        R.drawable.directory_icon_white_24dp, SkIconRole.OPEN, opens = true
                    ) { chooseDirectory(edit) },
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(4) }
                )
            }
        }
    }

    /** The app's own destinations (SkShareDestination), for an app that has a picker of them. */
    private fun addShareDestinationRows() {
        val packageName = component?.let { ComponentName.unflattenFromString(it) }?.packageName
            ?: return
        val isSet = shareDestination != null
        fun add(view: View) = destination.addView(
            view,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        )
        if (SkShareDestination.hasPicker(activity, packageName)) {
            val value = when {
                !isSet -> activity.getString(R.string.sk_quick_ask_every_time)
                else -> shareDestinationLabel
                    ?: activity.getString(R.string.sk_quick_app_destination_unnamed)
            }
            add(
                pill(
                    activity.getString(R.string.sk_quick_app_destination_format, value),
                    R.drawable.computer_icon_white_24dp, SkIconRole.SHARE, opens = true
                ) { chooseShareDestination(packageName) }
            )
        }
        if (isSet) {
            add(
                pill(
                    activity.getString(R.string.sk_quick_ask_every_time),
                    R.drawable.close_icon_control_normal_24dp, SkIconRole.VIEW
                ) { setShareDestination(null, null) }
            )
        }
    }

    private fun setShareDestination(value: String?, label: String?) {
        shareDestination = value
        shareDestinationLabel = label
        rebuildDestination()
        refreshPreview()
    }

    private fun watcher(onChange: (String) -> Unit) = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) = onChange(s?.toString()?.trim().orEmpty())
    }

    private fun effectiveIcon(): String {
        val chosen = icon
        val hasApp = kind == SkQuickKind.SHARE || kind == SkQuickKind.TERMUX
        return when {
            chosen == SkQuickTargets.ICON_APP && !hasApp -> kind.defaultIcon
            chosen != null -> chosen
            else -> kind.defaultIcon
        }
    }

    private fun rebuildIcons() {
        iconGrid.removeAllViews()
        val cell = dp(44)
        val columns = maxOf(
            4, (activity.resources.displayMetrics.widthPixels * 0.8f / (cell + dp(6))).toInt()
                .coerceAtMost(10)
        )
        iconGrid.columnCount = columns
        val current = effectiveIcon()
        val color = color ?: skColor(kind.slot)
        val keys = mutableListOf<String>()
        if (kind == SkQuickKind.SHARE || kind == SkQuickKind.TERMUX) {
            keys += SkQuickTargets.ICON_APP
        }
        keys += SkQuickTargets.GLYPHS.map { it.first }
        for ((index, key) in keys.withIndex()) {
            val drawable = if (key == SkQuickTargets.ICON_APP) {
                SkQuickTargets.appIcon(activity, appPackageNow())
                    ?: AppCompatResources.getDrawable(activity, R.drawable.sk_ic_apps)!!.mutate()
                        .also { it.setTint(color) }
            } else {
                AppCompatResources.getDrawable(activity, SkQuickTargets.glyphRes(key))!!.mutate()
                    .also { it.setTint(color) }
            }
            val selected = picture == null && key == current
            iconGrid.addView(
                ImageView(activity).apply {
                    setImageDrawable(drawable)
                    isSelected = selected
                    contentDescription = activity.getString(R.string.sk_icon_spoken, index + 1)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setPadding(dp(9), dp(9), dp(9), dp(9))
                    background = GradientDrawable().apply {
                        cornerRadius = 10 * density
                        setColor(Color.TRANSPARENT)
                        setStroke(
                            if (selected) dp(3) else dp(1),
                            if (selected) skColor(SkThemeSlot.ACCENT)
                            else skColor(SkThemeSlot.SWATCH_FRAME)
                        )
                    }
                    setOnClickListener {
                        icon = key
                        picture = null
                        rebuildIcons()
                        refreshPreview()
                    }
                },
                GridLayout.LayoutParams().apply {
                    width = cell
                    height = cell
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
            )
        }
        otherIcons.show(picture, isAppIcon)
    }

    private fun appPackageNow(): String? =
        SkQuickTargets.appPackage(draft())

    private fun swatch(fill: Int, selected: Boolean, onClick: () -> Unit): View =
        View(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fill)
                setStroke(
                    if (selected) dp(3) else dp(1),
                    if (selected) skColor(SkThemeSlot.ACCENT)
                    else skColor(SkThemeSlot.SWATCH_FRAME)
                )
            }
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { onClick() }
        }

    private fun rebuildColors() {
        colorRow.removeAllViews()
        // First: the kind's own colour, which follows the UI page.
        val kindColor = skColor(kind.slot)
        colorRow.addView(
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPaddingRelative(dp(4), dp(4), dp(12), dp(4))
                background = skPillBackground(
                    density, if (color == null) skColor(SkThemeSlot.ACCENT)
                    else skColor(SkThemeSlot.TEXT_TERTIARY), Color.TRANSPARENT, color == null
                )
                addView(swatch(kindColor, false) { pickColor(null) })
                addView(
                    TextView(activity).apply {
                        text = activity.getString(R.string.sk_quick_kind_color)
                        textSize = 14f
                        setTextColor(skColor(SkThemeSlot.TEXT))
                    }
                )
                setOnClickListener { pickColor(null) }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
        )
        val own = color
        var matched = false
        for ((index, each) in SkQuickTargets.COLORS.withIndex()) {
            val selected = own == each
            matched = matched || selected
            colorRow.addView(
                swatch(each, selected) { pickColor(each) }.apply {
                    isSelected = selected
                    contentDescription = activity.getString(R.string.sk_color_spoken, index + 1)
                }
            )
        }
        // Last: any other colour, through the picker; it shows the own colour when it is one
        // of none of the swatches.
        colorRow.addView(
            TextView(activity).apply {
                text = "…"
                contentDescription = activity.getString(R.string.sk_color_other_spoken)
                gravity = Gravity.CENTER
                textSize = 16f
                setTextColor(skColor(SkThemeSlot.TEXT))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (own != null && !matched) own else Color.TRANSPARENT)
                    setStroke(
                        if (own != null && !matched) dp(3) else dp(1),
                        if (own != null && !matched) skColor(SkThemeSlot.ACCENT)
                        else skColor(SkThemeSlot.SWATCH_FRAME)
                    )
                }
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                setOnClickListener {
                    SkColorPickerDialog(
                        activity, own ?: kindColor, activity.getString(R.string.sk_quick_color),
                        { skQuickPill(activity, draft().copy(color = it), main = true) }
                    ) { picked -> pickColor(picked) }
                }
            }
        )
    }

    private fun pickColor(value: Int?) {
        color = value
        rebuildColors()
        rebuildIcons()
        refreshPreview()
    }

    private fun draft(): SkQuickTarget = SkQuickTarget(
        id, kind, nameEdit.text?.toString()?.trim().orEmpty(), effectiveIcon(), color,
        component = if (kind == SkQuickKind.SHARE) component else null,
        path = when (kind) {
            SkQuickKind.TERMUX -> script
            SkQuickKind.COPY, SkQuickKind.MOVE -> directory
            SkQuickKind.SHARE -> null
        },
        background = kind == SkQuickKind.TERMUX && background,
        destination = if (kind == SkQuickKind.SHARE) shareDestination else null,
        destinationLabel = if (kind == SkQuickKind.SHARE) shareDestinationLabel else null,
        picture = picture,
        isAppIcon = isAppIcon
    )

    private fun refreshPreview() {
        val target = draft()
        nameEdit.hint = SkQuickTargets.defaultName(activity, target)
            .ifEmpty { activity.getString(target.kind.labelRes) }
        preview.removeAllViews()
        preview.addView(
            skQuickPill(activity, target, main = true),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
    }

    // --- Choosers ---

    private fun chooseApp() {
        val packageManager = activity.packageManager
        val seen = LinkedHashMap<String, Pair<String, android.graphics.drawable.Drawable?>>()
        for (type in listOf("*/*", "image/*", "video/*", "audio/*", "text/*", "application/*")) {
            for (action in listOf(Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
                val infos = try {
                    packageManager.queryIntentActivities(Intent(action).setType(type), 0)
                } catch (e: Exception) {
                    emptyList()
                }
                for (info in infos) {
                    val activityInfo = info.activityInfo
                    if (activityInfo.packageName == activity.packageName) continue
                    val flat = ComponentName(activityInfo.packageName, activityInfo.name)
                        .flattenToString()
                    if (flat !in seen) {
                        seen[flat] =
                            info.loadLabel(packageManager).toString() to info.loadIcon(packageManager)
                    }
                }
            }
        }
        val entries = seen.entries.sortedBy { it.value.first.lowercase() }
        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
        }
        lateinit var chooser: AlertDialog
        for ((flat, value) in entries) {
            list.addView(
                LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(7), dp(14), dp(7))
                    background = skPillBackground(density, skColor(SkThemeSlot.MENU_ROW_FRAME))
                    addView(
                        ImageView(activity).apply {
                            setImageDrawable(value.second)
                            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
                                .apply { marginEnd = dp(10) }
                        }
                    )
                    addView(
                        TextView(activity).apply {
                            text = value.first
                            textSize = 16f
                            setTextColor(skColor(SkThemeSlot.MENU_LABEL))
                        }
                    )
                    setOnClickListener {
                        // A destination belongs to the app that gave it.
                        if (component != flat) {
                            shareDestination = null
                            shareDestinationLabel = null
                        }
                        component = flat
                        if (icon == null) icon = SkQuickTargets.ICON_APP
                        chooser.dismiss()
                        rebuildDestination()
                        rebuildIcons()
                        refreshPreview()
                    }
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(3), 0, dp(3)) }
            )
        }
        chooser = SkMaterialAlertDialogBuilder(activity)
            .setCustomTitle(
                skDialogTitle(
                    activity, R.string.sk_quick_choose_app,
                    R.drawable.sk_share_icon_control_normal_24dp
                )
            )
            .setView(ScrollView(activity).apply { addView(list) })
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun chooseShareDestination(packageName: String) {
        val key = "sk_quick_destination_${System.nanoTime()}"
        var launcher: ActivityResultLauncher<SkShareDestination.Request>? = null
        launcher = activity.activityResultRegistry.register(
            key, SkShareDestination.PickContract()
        ) { picked ->
            launcher?.unregister()
            if (picked != null) {
                setShareDestination(picked.value, picked.label)
            }
        }
        try {
            launcher.launch(SkShareDestination.Request(packageName, shareDestination))
        } catch (e: Exception) {
            // The app went away, or does not let us in.
            launcher.unregister()
            activity.showToast(R.string.sk_quick_app_missing)
        }
    }

    private fun chooseDirectory(edit: EditText) {
        val start = directory.takeIf { it.startsWith("/") }?.let {
            try {
                java8.nio.file.Paths.get(it)
            } catch (e: Exception) {
                null
            }
        }
        val key = "sk_quick_directory_${System.nanoTime()}"
        var launcher: androidx.activity.result.ActivityResultLauncher<Path?>? = null
        launcher = activity.activityResultRegistry.register(
            key, FileListActivity.OpenDirectoryContract { it.getText(R.string.sk_fd_for_quick_target) }
        ) { picked ->
            launcher?.unregister()
            if (picked != null) {
                if (picked.isLinuxPath) {
                    directory = picked.toString()
                    edit.setText(directory)
                    refreshPreview()
                } else {
                    activity.showToast(R.string.sk_quick_local_only)
                }
            }
        }
        launcher.launch(start)
    }

    // --- Saving ---

    private fun save() {
        val target = draft()
        val missing = when (target.kind) {
            SkQuickKind.SHARE -> target.component.isNullOrEmpty()
            SkQuickKind.TERMUX -> target.path.isNullOrEmpty()
            SkQuickKind.COPY, SkQuickKind.MOVE -> target.path.isNullOrEmpty() ||
                !target.path.startsWith("/")
        }
        if (missing) {
            activity.showToast(R.string.sk_quick_destination_missing)
            return
        }
        SkQuickTargets.save(target)
        SkQuickTargets.setIn(SkQuickPlace.MENU, id, inMenu)
        SkQuickTargets.setIn(SkQuickPlace.BAR, id, inBar)
        dialog?.dismiss()
        onDone()
    }

    private fun confirmDelete() {
        SkMaterialAlertDialogBuilder(activity, destructive = true)
            .setTitle(R.string.sk_quick_delete_title)
            .setMessage(R.string.sk_quick_delete_message)
            .setNegativeButton(R.string.delete) { _, _ ->
                SkQuickTargets.delete(id)
                dialog?.dismiss()
                onDone()
            }
            .setPositiveButton(android.R.string.cancel, null)
            .show()
    }
}
