/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.TypedValue
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import coil.load
import java8.nio.file.Path
import me.zhanghai.android.fastscroll.PopupTextProvider
import me.zhanghai.android.files.R
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import me.zhanghai.android.files.file.asMimeType
import me.zhanghai.android.files.skui.SkTagStore
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.coil.AppIconPackageName
import me.zhanghai.android.files.compat.foregroundCompat
import me.zhanghai.android.files.compat.getDrawableCompat
import me.zhanghai.android.files.compat.isSingleLineCompat
import me.zhanghai.android.files.databinding.FileItemGridBinding
import me.zhanghai.android.files.databinding.FileItemListBinding
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.file.fileSize
import me.zhanghai.android.files.file.formatShort
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.file.isApk
import me.zhanghai.android.files.file.isApkBundle
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.skui.SkApkRoute
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.provider.common.PosixFileAttributes
import me.zhanghai.android.files.provider.common.isEncrypted
import me.zhanghai.android.files.provider.common.toModeString
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.skui.SkGridEffective
import me.zhanghai.android.files.skui.SkQuickMenuBlock
import me.zhanghai.android.files.skui.SkQuickPlace
import me.zhanghai.android.files.skui.SkQuickTarget
import me.zhanghai.android.files.skui.SkQuickTargets
import me.zhanghai.android.files.skui.SkShotBadge
import me.zhanghai.android.files.skui.SkShots
import me.zhanghai.android.files.skui.SkGridName
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.SkUi
import me.zhanghai.android.files.skui.applySkSlot
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.ui.AnimatedListAdapter
import me.zhanghai.android.files.ui.AspectRatioFrameLayout
import me.zhanghai.android.files.ui.CheckableForegroundLinearLayout
import me.zhanghai.android.files.ui.CheckableItemBackground
import me.zhanghai.android.files.util.isMaterial3Theme
import me.zhanghai.android.files.util.layoutInflater
import me.zhanghai.android.files.util.valueCompat
import java.util.Locale

class FileListAdapter(
    private val listener: Listener
) : AnimatedListAdapter<FileItem, FileListAdapter.ViewHolder>(CALLBACK), PopupTextProvider {
    private var isSearching = false

    private lateinit var _viewType: FileViewType
    var viewType: FileViewType
        get() = _viewType
        set(value) {
            _viewType = value
            if (!isSearching) {
                super.replace(list, true)
            }
        }

    private lateinit var _sortOptions: FileSortOptions
    var sortOptions: FileSortOptions
        get() = _sortOptions
        set(value) {
            _sortOptions = value
            if (!isSearching) {
                val sortedList = list.sortedWith(value.createComparator())
                super.replace(sortedList, true)
                rebuildFilePositionMap()
            }
        }

    var pickOptions: PickOptions? = null
        set(value) {
            field = value
            notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE_CHANGED)
        }

    // 白い熊 fork: the resolved grid style for the current directory (set by the fragment).
    var skGridStyle: SkGridEffective? = null

    private val selectedFiles = fileItemSetOf()

    private val filePositionMap = mutableMapOf<Path, Int>()

    private lateinit var _nameEllipsize: TextUtils.TruncateAt
    var nameEllipsize: TextUtils.TruncateAt
        get() = _nameEllipsize
        set(value) {
            _nameEllipsize = value
            notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE_CHANGED)
        }

    fun replaceSelectedFiles(files: FileItemSet) {
        val changedFiles = fileItemSetOf()
        val iterator = selectedFiles.iterator()
        while (iterator.hasNext()) {
            val file = iterator.next()
            if (file !in files) {
                iterator.remove()
                changedFiles.add(file)
            }
        }
        for (file in files) {
            if (file !in selectedFiles) {
                selectedFiles.add(file)
                changedFiles.add(file)
            }
        }
        for (file in changedFiles) {
            val position = filePositionMap[file.path]
            position?.let { notifyItemChanged(it, PAYLOAD_STATE_CHANGED) }
        }
    }

    private fun selectFile(file: FileItem) {
        if (!isFileSelectable(file)) {
            return
        }
        val selected = file in selectedFiles
        val pickOptions = pickOptions
        if (!selected && pickOptions != null && !pickOptions.allowMultiple) {
            listener.clearSelectedFiles()
        }
        listener.selectFile(file, !selected)
    }

    fun selectAllFiles() {
        val files = fileItemSetOf()
        for (index in 0..<itemCount) {
            val file = getItem(index)
            if (isFileSelectable(file)) {
                files.add(file)
            }
        }
        listener.selectFiles(files, true)
    }

    private fun isFileSelectable(file: FileItem): Boolean {
        if (file.mimeType == SK_GROUP_MIME_TYPE) {
            return false
        }
        val pickOptions = pickOptions ?: return true
        return when (pickOptions.mode) {
            PickOptions.Mode.OPEN_FILE, PickOptions.Mode.CREATE_FILE ->
                !file.attributes.isDirectory &&
                    pickOptions.mimeTypes.any { it.match(file.mimeType) }
            PickOptions.Mode.OPEN_DIRECTORY -> file.attributes.isDirectory
        }
    }

    override fun clear() {
        super.clear()

        rebuildFilePositionMap()
    }

    @Deprecated("", ReplaceWith("replaceListAndSearching(list, searching)"))
    override fun replace(list: List<FileItem>, clear: Boolean) {
        throw UnsupportedOperationException()
    }

    fun replaceListAndIsSearching(
        list: List<FileItem>,
        isSearching: Boolean,
        skSearchRoot: Path? = null
    ) {
        val clear = this.isSearching != isSearching
        this.isSearching = isSearching
        val sortedList = if (!isSearching) {
            list.sortedWith(sortOptions.createComparator())
        } else {
            skGrouped(list, skSearchRoot)
        }
        super.replace(sortedList, clear)
        rebuildFilePositionMap()
    }

    // 白い熊 fork: what a search found is grouped by the directory it lies in, each group
    // headed by that directory's path from where the search began. A heading is an item of
    // the list like any other — a FileItem of its own media type, lying "in" its directory
    // under a name no file has — so that the list's diffing and positions need no second
    // kind of item; it cannot be selected, and a tap opens the directory.
    private class SkGroup(val directory: Path, val label: String, val count: Int)

    private val skGroups = HashMap<Path, SkGroup>()

    private fun skGrouped(list: List<FileItem>, root: Path?): List<FileItem> {
        skGroups.clear()
        if (root == null || list.isEmpty()) {
            return list
        }
        val comparator = sortOptions.createComparator()
        val byDirectory = LinkedHashMap<Path, MutableList<FileItem>>()
        for (file in list) {
            byDirectory.getOrPut(file.path.parent ?: root) { ArrayList() } += file
        }
        val groups = byDirectory.map { (directory, files) ->
            val label = if (directory == root) {
                "."
            } else {
                try {
                    root.relativize(directory).toString()
                } catch (e: Exception) {
                    directory.toString()
                }
            }
            SkGroup(directory, label, files.size) to files
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.label })
        val grouped = ArrayList<FileItem>(list.size + groups.size)
        for ((group, files) in groups) {
            val sorted = files.sortedWith(comparator)
            // The count is part of the item, so that a heading whose group grew is redrawn.
            val heading = sorted[0].copy(
                path = group.directory.resolve(SK_GROUP_NAME),
                symbolicLinkTarget = group.count.toString(), isHidden = false,
                mimeType = SK_GROUP_MIME_TYPE
            )
            skGroups[heading.path] = group
            grouped += heading
            grouped += sorted
        }
        return grouped
    }

    /** Whether the item at [position] is the heading of a group of search results. */
    fun skIsGroupHeading(position: Int): Boolean =
        position in 0..<itemCount && getItem(position).mimeType == SK_GROUP_MIME_TYPE

    private fun skCreateGroupHeading(parent: ViewGroup): ViewHolder {
        val holder = ViewHolder(
            FileItemListBinding.inflate(parent.context.layoutInflater, parent, false)
        )
        val density = parent.resources.displayMetrics.density
        holder.itemLayout.apply {
            updateLayoutParams<ViewGroup.LayoutParams> {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            minimumHeight = 0
            setPadding(paddingLeft, (10 * density).toInt(), paddingRight, (4 * density).toInt())
            background = CheckableItemBackground.create(0f, 0f, context)
        }
        (holder.iconLayout as ViewGroup).apply {
            setPadding(0, 0, 0, 0)
            updateLayoutParams<ViewGroup.MarginLayoutParams> {
                width = (24 * density).toInt()
                height = (24 * density).toInt()
                marginStart = (16 * density).toInt()
                marginEnd = (12 * density).toInt()
            }
            for (index in 0..<childCount) {
                getChildAt(index).isVisible = false
            }
        }
        holder.iconImage.isVisible = true
        holder.iconImage.setImageResource(R.drawable.file_directory_icon)
        holder.menuButton.isVisible = false
        holder.descriptionText?.text = null
        holder.nameText.setSingleLine(false)
        holder.nameText.maxLines = Int.MAX_VALUE
        holder.nameText.ellipsize = null
        holder.nameText.typeface = Typeface.DEFAULT_BOLD
        return holder
    }

    private fun skBindGroupHeading(holder: ViewHolder, file: FileItem) {
        val group = skGroups[file.path]
        holder.itemLayout.isEnabled = true
        holder.itemLayout.isChecked = false
        holder.itemLayout.setOnClickListener {
            group?.let { listener.skOpenSearchGroup(it.directory) }
        }
        holder.itemLayout.setOnLongClickListener(null)
        holder.iconImage.imageTintList =
            ColorStateList.valueOf(skColor(SkThemeSlot.SEARCH_GROUP_ICON))
        val text = SpannableStringBuilder(group?.label.orEmpty())
        val start = text.length
        text.append("  ").append(group?.count?.toString().orEmpty())
        text.setSpan(
            ForegroundColorSpan(skColor(SkThemeSlot.SEARCH_CHIP_COUNT)), start, text.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        text.setSpan(
            StyleSpan(Typeface.NORMAL), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        holder.nameText.text = text
        holder.nameText.setTextColor(skColor(SkThemeSlot.SEARCH_GROUP_TEXT))
    }

    private fun rebuildFilePositionMap() {
        filePositionMap.clear()
        for (index in 0..<itemCount) {
            val file = getItem(index)
            filePositionMap[file.path] = index
        }
    }

    override fun getItemViewType(position: Int): Int =
        if (getItem(position).mimeType == SK_GROUP_MIME_TYPE) {
            SK_GROUP_VIEW_TYPE
        } else {
            viewType.ordinal
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        if (viewType == SK_GROUP_VIEW_TYPE) {
            return skCreateGroupHeading(parent)
        }
        val viewType = FileViewType.entries[viewType]
        val inflater = parent.context.layoutInflater
        // 白い熊 fork: the additional listing views reuse the list item layout with
        // structural tweaks below.
        val holder = when (viewType) {
            FileViewType.GRID -> ViewHolder(FileItemGridBinding.inflate(inflater, parent, false))
            else -> ViewHolder(FileItemListBinding.inflate(inflater, parent, false))
        }
        val density = parent.resources.displayMetrics.density
        when (viewType) {
            FileViewType.COLUMN -> {
                // File name and datetime on the same line, datetime right-aligned.
                val textLayout = holder.nameText.parent as LinearLayout
                textLayout.orientation = LinearLayout.HORIZONTAL
                holder.nameText.updateLayoutParams<LinearLayout.LayoutParams> {
                    width = 0
                    weight = 1f
                }
                holder.descriptionText?.updateLayoutParams<LinearLayout.LayoutParams> {
                    marginStart = (8 * density).toInt()
                }
            }
            else -> {}
        }
        if (viewType != FileViewType.GRID) {
            // 白い熊 fork: in every listing view a long file name flows onto as many lines as
            // it needs, so the whole name is always visible instead of being ellipsized.
            holder.nameText.setSingleLine(false)
            holder.nameText.maxLines = Int.MAX_VALUE
            holder.nameText.ellipsize = null
        } else {
            // 白い熊 fork: the name on a line of its own, icon and ⋮ on the image (SkGridName).
            SkGridName.prepare(
                holder.iconLayout, holder.menuButton, holder.nameText,
                holder.thumbnailImage.parent as FrameLayout
            )
        }
        return holder.apply {
            itemLayout.apply {
                val context = context
                val isMaterial3Theme = context.isMaterial3Theme
                if (viewType == FileViewType.GRID && isMaterial3Theme) {
                    foregroundCompat =
                        context.getDrawableCompat(R.drawable.file_item_grid_foreground_material3)
                }
                background = if (viewType == FileViewType.GRID && isMaterial3Theme) {
                    CheckableItemBackground.create(4f, 12f, context)
                } else {
                    CheckableItemBackground.create(0f, 0f, context)
                }
            }
            thumbnailOutlineView?.apply {
                val context = context
                if (context.isMaterial3Theme) {
                    background = context.getDrawableCompat(
                        R.drawable.file_item_grid_thumbnail_outline_material3
                    )
                }
            }
        }
    }

    // 白い熊 fork: the item menu is built on demand instead of once per view holder, so it can
    // be anchored either on the overflow button or on the item itself — a long press pops up the
    // very same menu, and in the grid views the whole name row (overflow button included) can be
    // hidden, leaving the item as the only possible anchor.
    private fun showPopupMenu(file: FileItem, anchor: View) {
        val popupMenu = me.zhanghai.android.files.skui.SkPopupMenu(anchor.context, anchor).apply { inflate(R.menu.file_item) }
        val menu = popupMenu.menu
        val path = file.path
        val hasPickOptions = pickOptions != null
        val isReadOnly = path.fileSystem.isReadOnly
        val isArchivePath = path.isArchivePath
        menu.findItem(R.id.action_select).apply {
            isVisible = isFileSelectable(file)
            setTitle(
                if (file in selectedFiles) {
                    R.string.sk_file_item_action_deselect
                } else {
                    R.string.sk_file_item_action_select
                }
            )
        }
        // 白い熊 fork: hand a package file to 応用管理's VirusTotal scan.
        menu.findItem(R.id.action_sk_scan_virustotal).isVisible = !hasPickOptions &&
            SkApkRoute.isPackageFile(file.mimeType) &&
            SkApkRoute.isScannerAvailable(anchor.context)
        // 白い熊 fork: the link a screenshot of 自由作業盤 carries. Read here, as the menu
        // opens — local pictures only, so the main thread never waits on a network.
        val shot = if (!hasPickOptions && file.mimeType.isImage && path.isLinuxPath) {
            SkShots.read(path)
        } else {
            null
        }
        val canOpenLink = shot != null && SkShots.canOpen(shot)
        // Without a link: the app the screenshot was taken in, by its name.
        val appToOpen = if (shot != null && !canOpenLink) {
            SkShots.appToOpen(anchor.context, shot)
        } else {
            null
        }
        menu.findItem(R.id.action_sk_open_link).isVisible = canOpenLink
        menu.findItem(R.id.action_sk_open_app).apply {
            isVisible = appToOpen != null
            if (appToOpen != null) {
                title = anchor.context.getString(R.string.sk_shot_open_app, appToOpen)
            }
        }
        // 白い熊 fork: the tags after " -- " in the name; the quote a screenshot carries; an
        // Org file as the tag list.
        menu.findItem(R.id.action_sk_tags).isVisible = !hasPickOptions && !isReadOnly
        menu.findItem(R.id.action_sk_copy_quote).isVisible =
            shot != null && SkShots.quote(shot) != null
        menu.findItem(R.id.action_sk_use_tag_list).isVisible = !hasPickOptions &&
            path.isLinuxPath && !file.attributes.isDirectory &&
            file.name.endsWith(".org", true) && path.toString() != SkTagStore.path
        menu.findItem(R.id.action_open_in_new_tab).isVisible = !hasPickOptions && file.isListable
        menu.findItem(R.id.action_cut).isVisible = !hasPickOptions && !isReadOnly
        menu.findItem(R.id.action_copy).apply {
            isVisible = !hasPickOptions
            setTitle(if (isArchivePath) R.string.file_item_action_extract else R.string.copy)
        }
        menu.findItem(R.id.action_delete).isVisible = !isReadOnly
        menu.findItem(R.id.action_rename).isVisible = !isReadOnly
        menu.findItem(R.id.action_extract).isVisible = file.isArchiveFile
        menu.findItem(R.id.action_archive).isVisible = !isArchivePath
        menu.findItem(R.id.action_add_bookmark).isVisible = file.attributes.isDirectory
        // 白い熊 fork: the quick targets on top — one block of two columns with the 白い熊
        // theme, plain rows without it.
        val quickTargets = if (hasPickOptions) emptyList() else SkQuickTargets.of(SkQuickPlace.MENU)
        val quickIds = mutableMapOf<Int, SkQuickTarget>()
        menu.findItem(R.id.action_sk_quick_block).isVisible =
            !hasPickOptions && SkUi.isSkThemeEnabled
        if (!hasPickOptions) {
            if (SkUi.isSkThemeEnabled) {
                SkQuickMenuBlock.current = SkQuickMenuBlock.Binding(
                    quickTargets,
                    onRun = { listener.runQuickTarget(it, file) },
                    onLongPress = { listener.showQuickTargetMenu(it, SkQuickPlace.MENU) },
                    onAdd = { listener.addQuickTarget(SkQuickPlace.MENU) }
                ).apply { dismiss = { popupMenu.dismiss() } }
            } else {
                quickTargets.forEach { target ->
                    val itemId = View.generateViewId()
                    quickIds[itemId] = target
                    menu.add(Menu.NONE, itemId, Menu.NONE, SkQuickTargets.label(anchor.context, target))
                }
            }
        }
        popupMenu.setOnDismissListener { SkQuickMenuBlock.current = null }
        popupMenu.setOnMenuItemClickListener {
            quickIds[it.itemId]?.let { target ->
                listener.runQuickTarget(target, file)
                return@setOnMenuItemClickListener true
            }
            when (it.itemId) {
                R.id.action_sk_quick_block -> true
                R.id.action_select -> {
                    selectFile(file)
                    true
                }
                R.id.action_open_with -> {
                    listener.openFileWith(file)
                    true
                }
                R.id.action_sk_scan_virustotal -> {
                    listener.scanFile(file)
                    true
                }
                R.id.action_sk_open_link -> {
                    shot?.let { SkShots.open(anchor.context, it) }
                    true
                }
                R.id.action_sk_open_app -> {
                    shot?.let { SkShots.openApp(anchor.context, it) }
                    true
                }
                R.id.action_sk_tags -> {
                    listener.skEditTags(file)
                    true
                }
                R.id.action_sk_copy_quote -> {
                    shot?.let { SkShots.copyQuote(anchor.context, it) }
                    true
                }
                R.id.action_sk_use_tag_list -> {
                    SkTagStore.path = path.toString()
                    anchor.context.showToast(R.string.sk_tags_list_set)
                    true
                }
                R.id.action_open_in_new_tab -> {
                    listener.openInNewTab(file)
                    true
                }
                R.id.action_cut -> {
                    listener.cutFile(file)
                    true
                }
                R.id.action_copy -> {
                    listener.copyFile(file)
                    true
                }
                R.id.action_delete -> {
                    listener.confirmDeleteFile(file)
                    true
                }
                R.id.action_rename -> {
                    listener.showRenameFileDialog(file)
                    true
                }
                R.id.action_extract -> {
                    listener.extractFile(file)
                    true
                }
                R.id.action_archive -> {
                    listener.showCreateArchiveDialog(file)
                    true
                }
                R.id.action_share -> {
                    listener.shareFile(file)
                    true
                }
                R.id.action_copy_path -> {
                    listener.copyPath(file)
                    true
                }
                R.id.action_add_bookmark -> {
                    listener.addBookmark(file)
                    true
                }
                R.id.action_create_shortcut -> {
                    listener.createShortcut(file)
                    true
                }
                R.id.action_properties -> {
                    listener.showPropertiesDialog(file)
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        throw UnsupportedOperationException()
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: List<Any>) {
        val file = getItem(position)
        if (file.mimeType == SK_GROUP_MIME_TYPE) {
            skBindGroupHeading(holder, file)
            return
        }
        val isDirectory = file.attributes.isDirectory
        val isEnabled = isFileSelectable(file) || isDirectory
        holder.itemLayout.isEnabled = isEnabled
        holder.menuButton.isEnabled = isEnabled
        val path = file.path
        val checked = file in selectedFiles
        holder.itemLayout.isChecked = checked
        holder.nameText.apply {
            if (isSingleLineCompat && viewType != FileViewType.GRID) {
                val nameEllipsize = nameEllipsize
                ellipsize = nameEllipsize
                isSelected = nameEllipsize == TextUtils.TruncateAt.MARQUEE
            }
        }
        // 白い熊 fork: per-element file list styling from the UI page.
        if (viewType == FileViewType.GRID) {
            SkGridName.resetSize(holder.nameText)
        }
        holder.nameText.applySkSlot(
            if (viewType == FileViewType.GRID) SkThemeSlot.GRID_TEXT else SkThemeSlot.FILE_NAME
        )
        holder.descriptionText?.applySkSlot(SkThemeSlot.FILE_DESCRIPTION)
        holder.iconImage.imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.FILE_ICONS))
        // 白い熊 fork: in the "Save file" dialog the directories are what is chosen; the files
        // only show what is there already.
        val isSaveDialog = pickOptions?.mode == PickOptions.Mode.CREATE_FILE
        if (isSaveDialog) {
            if (isDirectory) {
                holder.iconImage.imageTintList =
                    ColorStateList.valueOf(skColor(SkThemeSlot.SAVE_ICON_DIRECTORY))
            } else {
                val fileColor = skColor(SkThemeSlot.SAVE_FILE_TEXT)
                holder.nameText.setTextColor(fileColor)
                holder.descriptionText?.setTextColor(fileColor)
            }
        }
        // 白い熊 fork: grid style — text size, image dimensions and paddings, with
        // per-directory overrides (see SkGridStyles).
        if (viewType == FileViewType.GRID) {
            skGridStyle?.let { style ->
                val density = holder.itemView.resources.displayMetrics.density
                if (style.textSizeSp > 0) {
                    holder.nameText.setTextSize(
                        TypedValue.COMPLEX_UNIT_SP, style.textSizeSp.toFloat()
                    )
                }
                val paddingHPx = (style.paddingHDp * density).toInt()
                val paddingVPx = (style.paddingVDp * density).toInt()
                (holder.thumbnailImage.parent as? AspectRatioFrameLayout)?.let { container ->
                    container.ratio =
                        style.imageWidthDp.toFloat() / style.imageHeightDp.coerceAtLeast(1)
                    container.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        leftMargin = paddingHPx
                        rightMargin = paddingHPx
                        topMargin = paddingVPx
                        // With the name line hidden (or drawn over the image), the image
                        // itself carries the bottom padding.
                        bottomMargin =
                            if (!style.isTextVisible || style.isTextOverlay) paddingVPx else 0
                    }
                }
                (holder.nameText.parent as? ViewGroup)?.let { nameRow ->
                    SkGridName.place(
                        holder.nameText, nameRow, listOf(holder.iconLayout, holder.menuButton),
                        style.isTextOverlay
                    )
                    SkGridName.fit(holder.nameText)
                    nameRow.isVisible = style.isTextVisible
                    nameRow.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        bottomMargin = if (style.isTextOverlay) 0 else paddingVPx
                        // Overlay mode pulls the name line up over the bottom of the image
                        // (no background, seamless photos); otherwise the configured gap
                        // separates the image and the name.
                        topMargin = if (style.isTextOverlay) {
                            -(nameRow.layoutParams.height.takeIf { it > 0 }
                                ?: holder.itemView.resources.getDimensionPixelSize(
                                    R.dimen.single_line_list_item_height
                                )) - paddingVPx
                        } else {
                            (style.textGapDp * density).toInt()
                        }
                    }
                }
            }
        }
        // 白い熊 fork: configurable icon size and inter-file padding; the row grows with a
        // wrapped file name.
        if (viewType != FileViewType.GRID) {
            val density = holder.itemView.resources.displayMetrics.density
            val iconSizePx = (SkUi.fileIconSizeDp * density).toInt()
            holder.iconImage.updateLayoutParams {
                width = iconSizePx
                height = iconSizePx
            }
            holder.thumbnailImage.updateLayoutParams {
                width = iconSizePx + (16 * density).toInt()
                height = iconSizePx + (16 * density).toInt()
            }
            (holder.iconLayout as? ViewGroup)?.updateLayoutParams {
                width = iconSizePx + (24 * density).toInt()
                height = iconSizePx + (24 * density).toInt()
            }
            val paddingPx = (SkUi.filePaddingDp * density).toInt()
            holder.itemLayout.updateLayoutParams { height = ViewGroup.LayoutParams.WRAP_CONTENT }
            holder.itemLayout.updatePadding(top = paddingPx, bottom = paddingPx)
        }
        if (payloads.isNotEmpty()) {
            return
        }
        bindViewHolderAnimation(holder)
        holder.itemLayout.apply {
            setOnClickListener {
                if (selectedFiles.isEmpty()) {
                    listener.openFile(file)
                } else {
                    selectFile(file)
                }
            }
            // 白い熊 fork: a long press on a file that is not selected selects it; a long press
            // on a selected one (or on one that cannot be selected) pops up the item menu —
            // everything the overflow ("hamburger") button offers. A plain tap on a selected
            // file deselects it (above). The menu anchors on the overflow button when that is
            // actually on screen, and on the item itself otherwise (the grid views can hide the
            // whole name row).
            setOnLongClickListener {
                if (file !in selectedFiles && isFileSelectable(file)) {
                    selectFile(file)
                    return@setOnLongClickListener true
                }
                showPopupMenu(
                    file, if (holder.menuButton.isShown) holder.menuButton else holder.itemLayout
                )
                true
            }
        }
        holder.menuButton.setOnClickListener { showPopupMenu(file, it) }
        holder.iconLayout.setOnClickListener { selectFile(file) }
        val iconRes = file.mimeType.iconRes
        holder.iconImage.apply {
            isVisible = true
            setImageResource(
                if (isSaveDialog && isDirectory) R.drawable.sk_ic_directory else iconRes
            )
        }
        holder.directoryThumbnailImage?.isVisible = isDirectory
        holder.thumbnailOutlineView?.isVisible = !isDirectory
        // 白い熊 fork: the outline of a grid thumbnail in its own role. Only the stroke of
        // the shape is recoloured — a tint on the view laid a film over the whole thumbnail.
        if (SkUi.isSkThemeEnabled) {
            holder.thumbnailOutlineView?.let { outline ->
                outline.backgroundTintList = null
                (outline.background?.mutate() as? android.graphics.drawable.GradientDrawable)
                    ?.setStroke(
                        Math.round(outline.resources.displayMetrics.density),
                        skColor(SkThemeSlot.GRID_OUTLINE)
                    )
            }
        }
        val supportsThumbnail = file.supportsThumbnail
        // 白い熊 fork: XAPK and APKS icons go into the icon slot too, so they look like APK icons.
        val shouldLoadThumbnailIcon = supportsThumbnail && holder.thumbnailIconImage != null &&
            (file.mimeType.isApk || file.mimeType.isApkBundle)
        val attributes = file.attributes
        holder.thumbnailIconImage?.apply {
            dispose()
            isVisible = !isDirectory
            setImageResource(iconRes)
            if (shouldLoadThumbnailIcon) {
                load(path to attributes)
            }
        }
        holder.thumbnailImage.apply {
            dispose()
            setImageDrawable(null)
            val shouldLoadThumbnail = supportsThumbnail && !shouldLoadThumbnailIcon
            isVisible = shouldLoadThumbnail
            if (shouldLoadThumbnail) {
                load(path to attributes) {
                    listener { _, _ ->
                        val iconImage = holder.thumbnailIconImage ?: holder.iconImage
                        iconImage.isVisible = false
                    }
                }
            }
        }
        holder.appIconBadgeImage.apply {
            dispose()
            setImageDrawable(null)
            val appDirectoryPackageName = file.appDirectoryPackageName
            val hasAppIconBadge = appDirectoryPackageName != null
            isVisible = hasAppIconBadge
            if (hasAppIconBadge) {
                load(AppIconPackageName(appDirectoryPackageName!!))
            }
        }
        holder.badgeImage.apply {
            val badgeIconRes = if (file.attributesNoFollowLinks.isSymbolicLink) {
                if (file.isSymbolicLinkBroken) {
                    R.drawable.error_badge_icon_18dp
                } else {
                    R.drawable.symbolic_link_badge_icon_18dp
                }
            } else if (file.attributesNoFollowLinks.isEncrypted()) {
                R.drawable.encrypted_badge_icon_18dp
            } else {
                null
            }
            val hasBadge = badgeIconRes != null
            isVisible = hasBadge
            if (hasBadge) {
                setImageResource(badgeIconRes!!)
                // 白い熊 fork: the badge in its own role, not in upstream's grey.
                if (me.zhanghai.android.files.skui.SkUi.isSkThemeEnabled) {
                    imageTintList = android.content.res.ColorStateList.valueOf(
                        me.zhanghai.android.files.skui.skColor(me.zhanghai.android.files.skui.SkThemeSlot.FILE_BADGE)
                    )
                }
            } else {
                setImageDrawable(null)
            }
        }
        // 白い熊 fork: a screenshot of 自由作業盤 that carries a link wears a link badge.
        SkShotBadge.bind(holder.thumbnailImage, file, viewType == FileViewType.GRID)
        holder.nameText.text = file.name
        if (viewType == FileViewType.GRID) {
            SkGridName.fit(holder.nameText)
        }
        // 白い熊 fork: the description line depends on the listing view.
        holder.descriptionText?.text = getDescriptionText(file, holder.itemView.context)
    }

    // 白い熊 fork: per-view description content.
    private fun getDescriptionText(file: FileItem, context: Context): String? {
        val attributes = file.attributes
        val isDirectory = attributes.isDirectory
        val separator = context.getString(R.string.file_item_description_separator)
        val lastModificationTime = attributes.lastModifiedTime().toInstant().formatShort(context)
        // 白い熊 fork: a directory a disk-usage scan holds shows its size from the scan.
        val scannedSize = file.skScannedDirectorySize
            ?.let { it.asFileSize().formatHumanReadable(context) }
        return when (viewType) {
            FileViewType.LIST, FileViewType.GRID ->
                if (isDirectory) {
                    scannedSize?.let { listOf(lastModificationTime, it).joinToString(separator) }
                } else {
                    listOf(lastModificationTime, attributes.fileSize.formatHumanReadable(context))
                        .joinToString(separator)
                }
            FileViewType.COMPACT -> null
            FileViewType.COLUMN -> lastModificationTime
            FileViewType.DETAILED -> {
                val parts = mutableListOf<String>()
                if (!isDirectory) {
                    parts += attributes.fileSize.formatInBytes(context)
                } else if (scannedSize != null) {
                    parts += scannedSize
                }
                parts += lastModificationTime
                (attributes as? PosixFileAttributes)?.mode()?.let { parts += it.toModeString() }
                parts.joinToString(separator)
            }
            FileViewType.WRAPPED ->
                if (isDirectory) {
                    scannedSize?.let { listOf(lastModificationTime, it).joinToString(separator) }
                        ?: lastModificationTime
                } else {
                    listOf(lastModificationTime, attributes.fileSize.formatHumanReadable(context))
                        .joinToString(separator)
                }
        }
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        val file = getItem(position)
        if (file.mimeType == SK_GROUP_MIME_TYPE) {
            return skGroups[file.path]?.label?.take(1).orEmpty()
        }
        return when (sortOptions.by) {
            FileSortOptions.By.NAME, FileSortOptions.By.NAME_LITERAL ->
                file.name.take(1).uppercase(Locale.getDefault())
            FileSortOptions.By.TYPE -> file.extension.uppercase(Locale.getDefault())
            FileSortOptions.By.SIZE -> file.skSize.asFileSize().formatHumanReadable(view.context)
            FileSortOptions.By.LAST_MODIFIED ->
                file.attributes.lastModifiedTime().toInstant().formatShort(view.context)
        }
    }

    override val isAnimationEnabled: Boolean
        get() = Settings.FILE_LIST_ANIMATION.valueCompat

    companion object {
        private val PAYLOAD_STATE_CHANGED = Any()

        // 白い熊 fork: the heading of a group of search results (skGrouped).
        private const val SK_GROUP_VIEW_TYPE = 100
        private const val SK_GROUP_NAME = "\u2063sk-search-group"
        private val SK_GROUP_MIME_TYPE = "sk/search-group".asMimeType()

        private val CALLBACK = object : DiffUtil.ItemCallback<FileItem>() {
            override fun areItemsTheSame(oldItem: FileItem, newItem: FileItem): Boolean =
                oldItem.path == newItem.path

            override fun areContentsTheSame(oldItem: FileItem, newItem: FileItem): Boolean =
                oldItem == newItem
        }
    }

    class ViewHolder private constructor(
        root: View,
        val itemLayout: CheckableForegroundLinearLayout,
        val iconLayout: View,
        val iconImage: ImageView,
        val directoryThumbnailImage: ImageView?,
        val thumbnailOutlineView: View?,
        val thumbnailIconImage: ImageView?,
        val thumbnailImage: ImageView,
        val appIconBadgeImage: ImageView,
        val badgeImage: ImageView,
        val nameText: TextView,
        val descriptionText: TextView?,
        val menuButton: ImageButton
    ) : RecyclerView.ViewHolder(root) {
        constructor(binding: FileItemListBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            null,
            null,
            null,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            binding.nameText,
            binding.descriptionText,
            binding.menuButton
        )

        constructor(binding: FileItemGridBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            binding.directoryThumbnailImage,
            binding.thumbnailOutlineView,
            binding.thumbnailIconImage,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            binding.nameText,
            null,
            binding.menuButton
        )
    }

    interface Listener {
        fun clearSelectedFiles()
        fun selectFile(file: FileItem, selected: Boolean)
        fun selectFiles(files: FileItemSet, selected: Boolean)
        fun openFile(file: FileItem)
        fun openFileWith(file: FileItem)
        fun openInNewTab(file: FileItem)
        // 白い熊 fork.
        fun scanFile(file: FileItem)
        fun cutFile(file: FileItem)
        fun copyFile(file: FileItem)
        fun confirmDeleteFile(file: FileItem)
        fun showRenameFileDialog(file: FileItem)
        fun extractFile(file: FileItem)
        fun showCreateArchiveDialog(file: FileItem)
        fun shareFile(file: FileItem)
        fun copyPath(file: FileItem)
        fun addBookmark(file: FileItem)
        fun createShortcut(file: FileItem)
        fun showPropertiesDialog(file: FileItem)
        // 白い熊 fork: a heading of the search results was tapped; "Tags…" on one file.
        fun skOpenSearchGroup(directory: Path)
        fun skEditTags(file: FileItem)
        // 白い熊 fork: quick targets (SkQuickTargets) from a file's menu.
        fun runQuickTarget(target: SkQuickTarget, file: FileItem)
        fun showQuickTargetMenu(target: SkQuickTarget, place: SkQuickPlace)
        fun addQuickTarget(place: SkQuickPlace)
    }
}
