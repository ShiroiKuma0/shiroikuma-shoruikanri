/*
 * 白い熊 fork (skui): the custom share dialog, replacing the system share
 * sheet. Same format as the open-with dialog: the title with its icon, then
 * every share target as an outlined pill with its own icon — in two columns
 * where the screen is wide and in one where not. A row that opens a further
 * dialog or chooser carries the › at its right.
 *
 * The rows are manually sortable: long-press one and drag it where it belongs —
 * the arrangement is remembered (SkShare.order) and used for every later share.
 * A long-press released *without* moving opens the row menu instead (move to
 * top/bottom, reset the order, plus edit/delete on a Termux target) — the same
 * idiom as the drawer's favorites.
 *
 * The list runs down to the frame of the dialog and Cancel floats over it (SkScrollPane).
 *
 * "Add…", always the last pill of the list and not to be dragged, adds a direct target — one destination inside another app, such as a
 * paired device of 白い熊 魔法絨毯 (SkShareDestination) — as a pill of its own, and brings back
 * apps that were hidden from the dialog; editing, removing and hiding are in the row menus.
 * "Edit…" (SkShareEditor) changes the name, icon and colours of any pill; how a pill looks with
 * its edits is SkSharePill. A protected destination opens the editor before it is added.
 * (Asked for by 白い熊 on 2026-12-31, together with 記事's share panel: keep the two alike.)
 *
 * Two integrations on top of the normal share targets:
 * - AutoShare: an "AutoShare command…" row opens AutoShare's own command
 *   chooser (AutoShare matches commands by an opaque internal id it doesn't
 *   expose, so a true one-tap to a specific command isn't possible).
 * - Termux: user-defined one-click script targets — each runs a chosen Termux
 *   script via RunCommandService with the selected file's real path(s) as
 *   command-line arguments (fully reliable: explicit path + arguments).
 */

package me.zhanghai.android.files.skui

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import me.zhanghai.android.files.R
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.startActivitySafe

class SkShareDialog(
    private val activity: ComponentActivity,
    private val baseIntent: Intent,
    // Real filesystem paths of the shared files (local files only), for Termux args.
    private val filePaths: List<String> = emptyList()
) {
    private val density = activity.resources.displayMetrics.density
    private var dialog: AlertDialog? = null

    // The rows, in the order they are shown — dragging rewrites this list.
    private val entries = mutableListOf<Entry>()
    private val adapter = EntryAdapter()
    private val edits = SkShare.edits
    private var recyclerView: RecyclerView? = null

    private fun dp(value: Int): Int = Math.round(value * density)

    // Two columns of equal pills where the screen is wide, one column where it is not.
    private val columns: Int
        get() = if (activity.resources.configuration.screenWidthDp >= 600) 2 else 1

    private fun isInstalled(packageName: String): Boolean =
        try {
            activity.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }

    init {
        entries += SkShare.sortByOrder(buildEntries()) { it.key }

        val list = RecyclerView(activity).apply {
            layoutManager = GridLayoutManager(activity, columns)
            adapter = this@SkShareDialog.adapter
        }
        ItemTouchHelper(DragCallback()).attachToRecyclerView(list)
        recyclerView = list
        val cancel = Button(activity).apply {
            setText(android.R.string.cancel)
            textSize = 14f
            // The ground of the dialog behind it: the list runs on below.
            applySkPill(
                fill = ColorUtils.compositeColors(
                    skColor(SkThemeSlot.PILL_GROUND), skColor(SkThemeSlot.DIALOG_GROUND)
                )
            )
            setPadding(paddingLeft, 0, paddingRight, 0)
            gravity = Gravity.CENTER
            setOnClickListener { dialog?.dismiss() }
        }
        // "Add…" is not counted.
        val pane = SkScrollPane(activity, list, cancel) { lastVisible ->
            "${minOf(lastVisible + 1, entries.size)}/${entries.size}"
        }

        dialog = SkMaterialAlertDialogBuilder(activity)
            .setCustomTitle(
                skDialogTitle(
                    activity, R.string.share, R.drawable.sk_share_icon_control_normal_24dp
                )
            )
            .setView(pane)
            .apply {
                if (entries.isEmpty()) {
                    setMessage(R.string.sk_open_with_no_apps)
                }
            }
            .show()
        dialog?.let {
            SkFold.onRefit(activity, it) { (list.layoutManager as GridLayoutManager).spanCount = columns }
        }
    }

    // --- Rows ---

    // One row of the dialog. [key] identifies it across dialogs and app starts,
    // so the manual order can be stored and re-applied.
    private class Entry(
        val key: String,
        val label: String,
        val icon: Drawable?,
        // The tint of a glyph icon; null for an app's own icon, which keeps its colours.
        val iconTint: Int? = null,
        // Whether the row opens a further dialog or chooser — it then shows the ›.
        val opens: Boolean = false,
        val onClick: () -> Unit,
        // Row-specific entries of the long-press menu, after the move actions.
        val extraActions: List<SkAction> = emptyList(),
        // Whether the row can be hidden from the dialog and shown again.
        val canHide: Boolean = false,
        // The pill as it is by itself, for one that can be edited, and what was changed on it.
        val pill: SkSharePill? = null,
        val edit: SkShare.Edit? = null
    )

    // A row that can be edited, as it looks with its edits.
    private fun pillEntry(
        pill: SkSharePill,
        opens: Boolean = false,
        canHide: Boolean = false,
        extraActions: List<SkAction> = emptyList(),
        onClick: () -> Unit
    ): Entry {
        val edit = edits[pill.key]
        return Entry(
            pill.key, pill.shownName(edit), pill.icon(activity, edit), null, opens, onClick,
            extraActions, canHide, pill, edit
        )
    }

    private fun buildEntries(): List<Entry> {
        val packageManager = activity.packageManager
        val built = mutableListOf<Entry>()
        val hidden = SkShare.hidden

        // Direct targets. One whose app is gone stays, so that it can be removed.
        SkShare.links.forEach { link ->
            built += pillEntry(
                linkPill(link),
                extraActions = listOf(
                    SkAction(
                        activity.getString(R.string.sk_share_remove_link),
                        R.drawable.sk_ic_delete, SkIconRole.DELETE
                    ) {
                        SkShare.removeLink(link)
                        reopen()
                    }
                )
            ) { sendToLink(link) }
        }

        // Termux one-click script targets (only meaningful with real file paths).
        val termuxIcon = appIconOrNull(TERMUX_PACKAGE)
        if (termuxIcon != null && filePaths.isNotEmpty()) {
            SkTermux.scripts.forEach { script ->
                built += pillEntry(
                    SkSharePill(
                        termuxKey(script), script.label, { appIconOrNull(TERMUX_PACKAGE) }
                    ),
                    extraActions = listOf(
                        SkAction(
                            activity.getString(R.string.sk_share_edit_script),
                            R.drawable.sk_ic_terminal, SkIconRole.WRITE, opens = true
                        ) { showTermuxScriptEditor(script) },
                        SkAction(
                            activity.getString(R.string.delete), R.drawable.sk_ic_delete,
                            SkIconRole.DELETE, opens = true
                        ) { removeTermuxScript(script) }
                    )
                ) { runTermuxScript(script) }
            }
            built += Entry(
                key = KEY_TERMUX_ADD,
                label = activity.getString(R.string.sk_termux_add),
                icon = AppCompatResources.getDrawable(activity, R.drawable.add_icon_white_24dp),
                iconTint = skColor(SkIconRole.WRITE),
                opens = true,
                onClick = { showTermuxScriptEditor(null) }
            )
        }

        // AutoShare commands: one tap into AutoShare's command chooser, then pick.
        if (isInstalled(SkShare.AUTOSHARE_PACKAGE)) {
            built += pillEntry(
                SkSharePill(
                    KEY_AUTOSHARE, activity.getString(R.string.sk_share_autoshare_command),
                    { appIconOrNull(SkShare.AUTOSHARE_PACKAGE) }
                ),
                opens = true, canHide = true
            ) { launchAutoShareCommandChooser() }
        }

        // Then the apps, in their default arrangement: the legacy pinned ones
        // first, everything else alphabetically. A stored order overrides this.
        val pinned = SkShare.pinnedComponents
        val (pinnedInfos, otherInfos) = packageManager.queryIntentActivities(baseIntent, 0)
            .filter { it.activityInfo.packageName != activity.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
            .partition {
                ComponentName(it.activityInfo.packageName, it.activityInfo.name)
                    .flattenToString() in pinned
            }
        (pinnedInfos + otherInfos).forEach { resolveInfo ->
            val component = ComponentName(
                resolveInfo.activityInfo.packageName, resolveInfo.activityInfo.name
            )
            built += pillEntry(
                SkSharePill(
                    component.flattenToString(), resolveInfo.loadLabel(packageManager).toString(),
                    { resolveInfo.loadIcon(packageManager) }
                ),
                canHide = true
            ) {
                grantSharedUrisTo(component.packageName)
                dialog?.dismiss()
                activity.startActivitySafe(Intent(baseIntent).setComponent(component))
            }
        }
        return built.filterNot { it.canHide && it.key in hidden }
    }

    // Lazy: the dialog is shown from the constructor.
    private val addEntry by lazy {
        Entry(
            key = "",
            label = activity.getString(R.string.sk_quick_add_short),
            icon = AppCompatResources.getDrawable(activity, R.drawable.sk_ic_add_circle),
            iconTint = skColor(SkIconRole.SHARE),
            opens = true,
            onClick = { showAddMenu() }
        )
    }

    private fun linkPill(link: SkShare.Link) =
        SkSharePill(link.key, link.name, { appIconOrNull(link.packageName) }, link)

    private fun appIconOrNull(packageName: String) =
        try {
            activity.packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            null
        }

    private fun reopen() {
        dialog?.dismiss()
        SkShareDialog(activity, baseIntent, filePaths)
    }

    // --- Manual order ---

    private fun moveEntry(from: Int, to: Int) {
        if (from !in entries.indices || to !in entries.indices || from == to) {
            return
        }
        entries.add(to, entries.removeAt(from))
        adapter.notifyItemMoved(from, to)
        recyclerView?.scrollToPosition(to)
        persistOrder()
    }

    private fun persistOrder() {
        SkShare.saveOrder(entries.map { it.key })
        // The Termux script list also drives the Direct-Share tiles and the
        // one-tap target, so keep it in the order the rows now show.
        val scripts = SkTermux.scripts
        val scriptsByKey = scripts.associateBy { termuxKey(it) }
        val reordered = entries.mapNotNull { scriptsByKey[it.key] }
        if (scriptsByKey.size == scripts.size && reordered.size == scripts.size &&
            reordered != scripts) {
            SkTermux.reorder(reordered)
        }
    }

    // A long-press released without dragging: the row's own menu.
    private fun showEntryMenu(entry: Entry) {
        val index = entries.indexOf(entry)
        if (index < 0) {
            return
        }
        val actions = mutableListOf<SkAction>()
        entry.pill?.let { pill ->
            actions += SkAction(
                activity.getString(R.string.sk_share_edit), R.drawable.sk_ic_edit,
                SkIconRole.WRITE, opens = true
            ) { SkShareEditor(activity, pill, false, false) { reopen() } }
        }
        if (index > 0) {
            actions += SkAction(
                activity.getString(R.string.sk_share_move_to_top), R.drawable.sk_ic_arrow_up,
                SkIconRole.VIEW
            ) { moveEntry(index, 0) }
        }
        if (index < entries.size - 1) {
            actions += SkAction(
                activity.getString(R.string.sk_share_move_to_bottom),
                R.drawable.sk_ic_arrow_down, SkIconRole.VIEW
            ) { moveEntry(index, entries.size - 1) }
        }
        if (entry.canHide) {
            actions += SkAction(
                activity.getString(R.string.sk_share_hide),
                R.drawable.close_icon_control_normal_24dp, SkIconRole.BLOCK
            ) {
                SkShare.setHidden(entry.key, true)
                reopen()
            }
        }
        if (SkShare.order.isNotEmpty()) {
            actions += SkAction(
                activity.getString(R.string.sk_share_reset_order),
                R.drawable.reset_icon_white_24dp, SkIconRole.BLOCK
            ) {
                SkShare.clearOrder()
                reopen()
            }
        }
        // The one that removes stands last.
        actions += entry.extraActions
        if (actions.isEmpty()) {
            return
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(entry.label)
            .setNegativeButton(android.R.string.cancel, null)
            .showActions(actions)
    }

    // --- Direct targets and hidden apps ---

    // "Add…": the apps that offer destinations of their own, and the hidden rows.
    private fun showAddMenu() {
        val actions = mutableListOf<SkAction>()
        SkShareDestination.offeringApps(activity).forEach { (packageName, label) ->
            actions += SkAction(
                activity.getString(R.string.sk_share_link_in_format, label),
                R.drawable.add_icon_white_24dp, SkIconRole.SHARE, opens = true
            ) { pickLink(packageName) }
        }
        val hiddenCount = SkShare.hidden.size
        if (hiddenCount > 0) {
            actions += SkAction(
                activity.getString(R.string.sk_share_hidden_format, hiddenCount),
                R.drawable.sk_ic_eye, SkIconRole.VIEW, opens = true
            ) { showHiddenRows() }
        }
        if (actions.isEmpty()) {
            activity.showToast(R.string.sk_share_nothing_to_add)
            return
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_share_add_title)
            .setNegativeButton(android.R.string.cancel, null)
            .showActions(actions)
    }

    private fun showHiddenRows() {
        val actions = SkShare.hidden.map { key ->
            SkAction(hiddenLabel(key), R.drawable.sk_ic_eye, SkIconRole.VIEW) {
                SkShare.setHidden(key, false)
                reopen()
            }
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_share_hidden_title)
            .setNegativeButton(android.R.string.cancel, null)
            .showActions(actions)
    }

    // An app that is no longer installed goes by its address.
    private fun hiddenLabel(key: String): String =
        edits[key]?.name ?: if (key == KEY_AUTOSHARE) {
            activity.getString(R.string.sk_share_autoshare_command)
        } else {
            ComponentName.unflattenFromString(key)
                ?.let { SkQuickTargets.componentLabel(activity, it) } ?: key
        }

    private fun pickLink(packageName: String) {
        var launcher: ActivityResultLauncher<SkShareDestination.Request>? = null
        launcher = activity.activityResultRegistry.register(
            "sk_share_link_${System.nanoTime()}", SkShareDestination.PickContract()
        ) { picked ->
            launcher?.unregister()
            if (picked != null) {
                val link = SkShare.Link.of(activity, packageName, picked)
                when {
                    SkShare.links.any { it.key == link.key } ->
                        activity.showToast(R.string.sk_share_link_exists)
                    // Nothing of a protected contact is kept before it was looked at.
                    picked.isProtected ->
                        SkShareEditor(activity, linkPill(link), true, true) { reopen() }
                    else -> {
                        SkShare.saveLink(null, link, null)
                        reopen()
                    }
                }
            }
        }
        try {
            launcher.launch(SkShareDestination.Request(packageName, null))
        } catch (e: Exception) {
            // The app went away, or does not let us in.
            launcher.unregister()
            activity.showToast(R.string.sk_quick_app_missing)
        }
    }

    // The same way as a quick target: the app's own transfer dialog over our screen, or else its
    // ordinary share, which finds the destination in the intent.
    private fun sendToLink(link: SkShare.Link) {
        if (!isInstalled(link.packageName)) {
            activity.showToast(R.string.sk_quick_app_missing)
            return
        }
        val uris = sharedUris()
        val intent = Intent(baseIntent)
        if (uris.isEmpty() || !SkShareDestination.address(
                activity, intent, link.packageName, link.destination, uris
            )) {
            val share = activity.packageManager.queryIntentActivities(
                Intent(baseIntent).setPackage(link.packageName), PackageManager.MATCH_DEFAULT_ONLY
            ).firstOrNull { it.activityInfo.exported }?.activityInfo
            if (share == null) {
                activity.showToast(R.string.sk_share_link_not_taken)
                return
            }
            intent.component = ComponentName(share.packageName, share.name)
        }
        grantSharedUrisTo(link.packageName)
        dialog?.dismiss()
        activity.startActivitySafe(intent)
    }

    // --- Termux ---

    private fun termuxKey(script: SkTermuxScript): String = "termux:${script.scriptPath}"

    // The stored scripts are re-parsed on every read, so a row's captured script
    // has to be found again by value rather than by identity or by position.
    private fun termuxIndexOf(script: SkTermuxScript): Int =
        SkTermux.scripts.indexOfFirst {
            it.scriptPath == script.scriptPath && it.label == script.label
        }

    private fun runTermuxScript(script: SkTermuxScript) {
        if (!isInstalled(TERMUX_PACKAGE)) {
            activity.showToast(R.string.sk_termux_missing)
            return
        }
        dialog?.dismiss()
        if (!SkTermux.run(activity, script, filePaths)) {
            // Most commonly: allow-external-apps not enabled, or permission denied.
            activity.showToast(R.string.sk_termux_failed)
        }
    }

    private fun removeTermuxScript(script: SkTermuxScript) {
        val index = termuxIndexOf(script)
        if (index >= 0) {
            SkTermux.remove(index)
            SkShare.moveKey(termuxKey(script), null)
        }
        reopen()
    }

    private fun showTermuxScriptEditor(script: SkTermuxScript?) {
        val labelEdit = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = activity.getString(R.string.sk_termux_label_hint)
            setText(script?.label.orEmpty())
        }
        val pathEdit = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            hint = activity.getString(R.string.sk_termux_path_hint)
            setText(script?.scriptPath.orEmpty())
        }
        val terminalBox = CheckBox(activity).apply {
            text = activity.getString(R.string.sk_termux_run_in_terminal)
            isChecked = !(script?.background ?: false)
            applySkMark()
        }
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(
                TextView(activity).apply {
                    text = activity.getString(R.string.sk_termux_help)
                    textSize = 13f
                    setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
                    setPadding(0, 0, 0, dp(8))
                }
            )
            addView(labelEdit)
            addView(pathEdit)
            addView(terminalBox)
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_termux_title)
            .setView(form)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val path = pathEdit.text.toString().trim()
                val label = labelEdit.text.toString().trim().ifEmpty {
                    path.substringAfterLast('/').ifEmpty { path }
                }
                if (path.isNotEmpty()) {
                    val newScript = SkTermuxScript(label, path, !terminalBox.isChecked)
                    val index = script?.let { termuxIndexOf(it) } ?: -1
                    if (index >= 0) {
                        SkTermux.update(index, newScript)
                        SkShare.moveKey(termuxKey(script!!), termuxKey(newScript))
                    } else {
                        SkTermux.add(newScript)
                    }
                }
                reopen()
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> reopen() }
            .show()
        dialog?.dismiss()
    }

    // --- AutoShare ---

    private fun launchAutoShareCommandChooser() {
        grantSharedUrisTo(SkShare.AUTOSHARE_PACKAGE)
        dialog?.dismiss()
        activity.startActivitySafe(
            Intent(baseIntent)
                .setClassName(SkShare.AUTOSHARE_PACKAGE, SkShare.AUTOSHARE_COMMAND_ACTIVITY)
        )
    }

    // --- URI grants ---

    private fun sharedUris(): List<Uri> {
        val uris = mutableListOf<Uri>()
        baseIntent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { uris += it }
            }
        }
        if (uris.isEmpty()) {
            @Suppress("DEPRECATION")
            baseIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { uris += it }
            @Suppress("DEPRECATION")
            baseIntent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { uris += it }
        }
        return uris
    }

    private fun grantSharedUrisTo(packageName: String) {
        sharedUris().forEach {
            try {
                activity.grantUriPermission(
                    packageName, it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Best effort; the intent's own grant still applies for synchronous reads.
            }
        }
    }

    // --- List ---

    private class EntryHolder(
        itemView: View,
        val iconView: ImageView,
        val labelView: TextView,
        val chevronView: ImageView
    ) : RecyclerView.ViewHolder(itemView)

    // The pill of a row; thick while the row is being dragged.
    private fun pillBackground(entry: Entry?, thick: Boolean): Drawable =
        skPillBackground(
            density, entry?.pill?.frameColor(entry.edit) ?: skColor(SkThemeSlot.MENU_ROW_FRAME),
            skColor(SkThemeSlot.PILL_GROUND), thick
        )

    private inner class EntryAdapter : RecyclerView.Adapter<EntryHolder>() {
        // The last one is "Add…".
        override fun getItemCount(): Int = entries.size + 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryHolder {
            val ink = skColor(SkThemeSlot.MENU_LABEL)
            val iconView = ImageView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                    marginEnd = dp(10)
                }
            }
            val labelView = TextView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
                textSize = 16f
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(ink)
            }
            val chevronView = ImageView(activity).apply {
                setImageDrawable(
                    AppCompatResources.getDrawable(activity, R.drawable.sk_ic_chevron)
                )
                imageTintList = ColorStateList.valueOf(ink)
            }
            val row = LinearLayout(activity).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(7), dp(14), dp(7))
                addView(iconView)
                addView(labelView)
                addView(chevronView)
            }
            return EntryHolder(row, iconView, labelView, chevronView)
        }

        override fun onBindViewHolder(holder: EntryHolder, position: Int) {
            val entry = entries.getOrNull(position) ?: addEntry
            holder.iconView.setImageDrawable(entry.icon)
            holder.iconView.imageTintList = entry.iconTint?.let { ColorStateList.valueOf(it) }
            holder.labelView.text = entry.label
            holder.labelView.setTextColor(
                entry.pill?.textColor(entry.edit) ?: skColor(SkThemeSlot.MENU_LABEL)
            )
            holder.itemView.background = pillBackground(entry, false)
            holder.chevronView.visibility = if (entry.opens) View.VISIBLE else View.GONE
            holder.itemView.setOnClickListener { entry.onClick() }
        }
    }

    // Long-press to drag a row into place; a long-press released without moving
    // opens the row menu instead (same as the drawer's favorites).
    private inner class DragCallback : ItemTouchHelper.Callback() {
        private var hasMoved = false
        private var draggedEntry: Entry? = null

        override fun isLongPressDragEnabled(): Boolean = true

        override fun getMovementFlags(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder
        ): Int =
            if (viewHolder.bindingAdapterPosition !in entries.indices) {
                0
            } else {
                makeMovementFlags(
                    ItemTouchHelper.UP or ItemTouchHelper.DOWN or
                        if (columns > 1) ItemTouchHelper.START or ItemTouchHelper.END else 0,
                    0
                )
            }

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            val fromPosition = viewHolder.bindingAdapterPosition
            val toPosition = target.bindingAdapterPosition
            if (fromPosition !in entries.indices || toPosition !in entries.indices) {
                return false
            }
            entries.add(toPosition, entries.removeAt(fromPosition))
            adapter.notifyItemMoved(fromPosition, toPosition)
            hasMoved = true
            return true
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)

            if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                hasMoved = false
                draggedEntry = entries.getOrNull(viewHolder.bindingAdapterPosition)
                viewHolder.itemView.background = pillBackground(draggedEntry, true)
            }
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)

            viewHolder.itemView.background = pillBackground(draggedEntry, false)
            val entry = draggedEntry ?: return
            draggedEntry = null
            if (hasMoved) {
                hasMoved = false
                persistOrder()
            } else {
                showEntryMenu(entry)
            }
        }
    }

    companion object {
        private const val KEY_AUTOSHARE = "autoshare"
        private const val KEY_TERMUX_ADD = "termux_add"
    }
}
