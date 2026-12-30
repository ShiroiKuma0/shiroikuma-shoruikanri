/*
 * 白い熊 fork: the disk-usage screen. It shows a scan of one root (SkDiskUsageStore) under the
 * directory in view, in one of four views chosen by a row of chips:
 *   - Directories: the children of the directory, largest first, each with its share as a bar;
 *     a tap on a directory goes into it, back goes up.
 *   - Largest files: the largest files anywhere under the directory.
 *   - By type: the total per kind of file (video, images, …); a tap lists the files of a kind.
 *   - Old and big: files of at least a size that have not changed for some months.
 * A long press selects. Rows can be opened in a new tab of the file list (the screen's result),
 * shared, deleted and inspected.
 */

package me.zhanghai.android.files.diskusage

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.format.DateUtils
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.lifecycle.LiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java8.nio.file.Paths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.AppActivity
import me.zhanghai.android.files.databinding.SkDiskUsageActivityBinding
import me.zhanghai.android.files.databinding.SkDiskUsageItemBinding
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.file.fileProviderUri
import me.zhanghai.android.files.file.guessFromPath
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.file.isApk
import me.zhanghai.android.files.file.isApkBundle
import me.zhanghai.android.files.file.isAudio
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.file.isSupportedArchive
import me.zhanghai.android.files.file.isVideo
import me.zhanghai.android.files.file.loadFileItem
import me.zhanghai.android.files.filejob.FileJobService
import me.zhanghai.android.files.fileproperties.FilePropertiesDialogFragment
import me.zhanghai.android.files.skui.SkMaterialAlertDialogBuilder
import me.zhanghai.android.files.skui.SkPopupMenu
import me.zhanghai.android.files.skui.SkShareDialog
import me.zhanghai.android.files.skui.SkShotShare
import me.zhanghai.android.files.skui.SkTab
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.applySkChrome
import me.zhanghai.android.files.skui.applySkDestructiveIcons
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.util.createSendStreamIntent
import java.text.NumberFormat
import java.util.PriorityQueue
import kotlin.math.max

class SkDiskUsageActivity : AppActivity() {
    private lateinit var binding: SkDiskUsageActivityBinding

    private lateinit var rootPath: String
    private lateinit var state: LiveData<SkDuState>
    /** The directory in view, as a path; it is looked up in the tree whenever the tree changes. */
    private var viewPath: String? = null
    private var root: SkDuNode? = null
    /** In "By type": the kind whose files are listed, or null for the list of kinds. */
    private var kindFilter: Kind? = null

    private val adapter = Adapter()
    private val selected = LinkedHashSet<SkDuNode>()
    private var rowsJob: Job? = null
    private var autoScan = false

    private val prefs by lazy { getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private var sort: Sort
        get() = Sort.entries.getOrNull(prefs.getInt(KEY_SORT, 0)) ?: Sort.SIZE
        set(value) = prefs.edit().putInt(KEY_SORT, value.ordinal).apply()
    private var apparent: Boolean
        get() = prefs.getBoolean(KEY_APPARENT, false)
        set(value) = prefs.edit().putBoolean(KEY_APPARENT, value).apply()
    private var mode: Mode
        get() = Mode.entries.getOrNull(prefs.getInt(KEY_MODE, 0)) ?: Mode.DIRECTORIES
        set(value) = prefs.edit().putInt(KEY_MODE, value.ordinal).apply()
    private var oldMinMegabytes: Int
        get() = prefs.getInt(KEY_OLD_MIN_MB, 50)
        set(value) = prefs.edit().putInt(KEY_OLD_MIN_MB, value).apply()
    private var oldMonths: Int
        get() = prefs.getInt(KEY_OLD_MONTHS, 6)
        set(value) = prefs.edit().putInt(KEY_OLD_MONTHS, value).apply()

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            when {
                selected.isNotEmpty() -> clearSelection()
                kindFilter != null -> {
                    kindFilter = null
                    refresh()
                }
                else -> goUp()
            }
        }
    }

    enum class Sort { SIZE, COUNT, NAME, MODIFIED }

    enum class Mode(
        @StringRes val labelRes: Int,
        @DrawableRes val iconRes: Int,
        // The icon's colour, by what the view is about.
        val tone: SkThemeSlot
    ) {
        DIRECTORIES(
            R.string.sk_du_view_directories, R.drawable.directory_icon_white_24dp,
            SkThemeSlot.SECTION_BASE
        ),
        LARGEST(
            R.string.sk_du_view_largest, R.drawable.sk_ic_disk_usage, SkThemeSlot.SECTION_FRAME
        ),
        TYPES(R.string.sk_du_view_types, R.drawable.sk_ic_layers, SkThemeSlot.SECTION_WORDS),
        OLD(
            R.string.sk_du_view_old, R.drawable.delete_icon_control_normal_24dp,
            SkThemeSlot.SECTION_WARNING
        )
    }

    enum class Kind(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
        VIDEO(R.string.sk_du_kind_video, R.drawable.file_video_icon),
        IMAGE(R.string.sk_du_kind_image, R.drawable.file_image_icon),
        AUDIO(R.string.sk_du_kind_audio, R.drawable.file_audio_icon),
        DOCUMENT(R.string.sk_du_kind_document, R.drawable.file_document_icon),
        ARCHIVE(R.string.sk_du_kind_archive, R.drawable.file_archive_icon),
        APK(R.string.sk_du_kind_apk, R.drawable.file_apk_icon),
        OTHER(R.string.sk_du_kind_other, R.drawable.file_generic_icon);

        companion object {
            fun of(name: String): Kind {
                val mimeType = MimeType.guessFromPath(name)
                val value = mimeType.value
                return when {
                    mimeType.isVideo -> VIDEO
                    mimeType.isImage -> IMAGE
                    mimeType.isAudio -> AUDIO
                    mimeType.isApk || mimeType.isApkBundle -> APK
                    mimeType.isSupportedArchive -> ARCHIVE
                    value.startsWith("text/") || value == "application/pdf" ||
                        value == "application/epub+zip" || value == "application/msword" ||
                        value.startsWith("application/vnd.openxmlformats-officedocument") ||
                        value.startsWith("application/vnd.oasis.opendocument") ||
                        value.startsWith("application/vnd.ms-") -> DOCUMENT
                    else -> OTHER
                }
            }
        }
    }

    /** A row of the list: a file or directory of the scan, or the total of one kind. */
    private sealed class Row {
        class Node(val node: SkDuNode, val showPlace: Boolean) : Row()
        class KindTotal(val kind: Kind, val size: Long, val count: Long) : Row()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = SkDiskUsageActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
        onBackPressedDispatcher.addCallback(this, backCallback)

        val path = intent.getStringExtra(EXTRA_PATH) ?: DEFAULT_ROOT
        // A finished scan that holds the asked-for directory is shown at it; otherwise the
        // directory becomes a root of its own.
        // "Scan this directory only" makes the directory a root of its own.
        val coveringRoot = if (intent.getBooleanExtra(EXTRA_OWN_ROOT, false)) {
            SkDiskUsageStore.rootFor(path)?.takeIf { it == path }
        } else {
            SkDiskUsageStore.rootFor(path)
        }
        rootPath = savedInstanceState?.getString(STATE_ROOT) ?: coveringRoot ?: path
        viewPath = savedInstanceState?.getString(STATE_VIEW) ?: path
        kindFilter = savedInstanceState?.getInt(STATE_KIND, -1)?.let { Kind.entries.getOrNull(it) }

        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.cancelButton.setOnClickListener { SkDiskUsageStore.cancel(rootPath) }
        binding.scanButton.setOnClickListener { SkDiskUsageStore.scan(rootPath) }
        applyColors()

        // Asked for a directory no scan holds, the screen scans it — but only once it is sure
        // that there is no saved scan (the state is Loading while one is read).
        autoScan = savedInstanceState == null && coveringRoot == null
        state = SkDiskUsageStore.state(rootPath)
        state.observe(this) { onState(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_ROOT, rootPath)
        outState.putString(STATE_VIEW, viewPath)
        outState.putInt(STATE_KIND, kindFilter?.ordinal ?: -1)
    }

    private fun applyColors() {
        val background = skColor(SkThemeSlot.BACKGROUND)
        window.setBackgroundDrawable(ColorDrawable(background))
        binding.appBar.setBackgroundColor(skColor(SkThemeSlot.TOOLBAR_BACKGROUND))
        binding.pathText.setTextColor(skColor(SkThemeSlot.BREADCRUMB_SELECTED))
        binding.totalText.setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
        binding.progressText.setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
        binding.emptyText.setTextColor(skColor(SkThemeSlot.TEXT))
        binding.nothingText.setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
        binding.storageBar.showText = true
    }

    private fun applyToolbar() {
        binding.toolbar.applySkChrome(
            SkThemeSlot.TOOLBAR_BACKGROUND, SkThemeSlot.TOOLBAR_TITLE,
            SkThemeSlot.TOOLBAR_SUBTITLE, SkThemeSlot.TOOLBAR_ICONS
        )
    }

    private fun onState(state: SkDuState) {
        if (state === SkDuState.None && autoScan) {
            autoScan = false
            SkDiskUsageStore.scan(rootPath)
            return
        }
        if (state !== SkDuState.Loading) {
            autoScan = false
        }
        binding.progressPanel.isVisible =
            state is SkDuState.Scanning || state === SkDuState.Loading
        binding.cancelButton.isVisible = state is SkDuState.Scanning
        when (state) {
            SkDuState.Loading -> {
                binding.progressText.text = getString(R.string.sk_du_loading)
                binding.emptyPanel.isVisible = false
            }
            is SkDuState.Scanning -> {
                val progress = state.progress
                binding.progressText.text = if (progress != null) {
                    getString(
                        R.string.sk_du_progress_format, formatCount(progress.files),
                        formatSize(progress.bytes), progress.directory
                    )
                } else {
                    getString(R.string.sk_du_scan) + "…"
                }
                if (root == null) {
                    binding.emptyPanel.isVisible = false
                }
            }
            is SkDuState.Done -> {
                root = state.root
                binding.emptyPanel.isVisible = false
                supportActionBar!!.subtitle = getString(
                    R.string.sk_du_scanned_format,
                    DateUtils.getRelativeTimeSpanString(
                        state.scannedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                    )
                )
                // Nodes of an old tree are not those of a new one.
                selected.retainAll { it.isAttachedTo(state.root) }
            }
            SkDuState.None, SkDuState.Cancelled -> {
                if (root == null) {
                    binding.emptyPanel.isVisible = true
                    binding.emptyText.text = if (state === SkDuState.Cancelled) {
                        getString(R.string.sk_du_cancelled)
                    } else {
                        getString(R.string.sk_du_not_scanned, rootPath)
                    }
                }
            }
        }
        refresh()
    }

    private fun SkDuNode.isAttachedTo(root: SkDuNode): Boolean {
        var node: SkDuNode? = this
        while (node != null) {
            if (node === root) {
                return true
            }
            node = node.parent
        }
        return false
    }

    private val currentNode: SkDuNode?
        get() {
            val root = root ?: return null
            return viewPath?.let { root.find(it) } ?: root
        }

    private fun refresh() {
        val node = currentNode
        binding.pathText.text = node?.path ?: rootPath
        binding.totalText.text = node?.let {
            getString(
                R.string.sk_du_total_format, formatSize(it.size(apparent)),
                formatCount(it.fileCount)
            )
        } ?: ""
        val isRoot = node != null && node === root
        binding.storageBar.setSpace(if (isRoot) SkStorageSpace.of(rootPath) else null)
        buildModeTabs(node != null)
        backCallback.isEnabled =
            selected.isNotEmpty() || kindFilter != null || (node != null && node !== root)
        updateSelectionToolbar()
        if (node == null) {
            showRows(emptyList(), 0)
            return
        }
        val mode = mode
        val kind = kindFilter
        val apparent = apparent
        val sort = sort
        val minBytes = oldMinMegabytes * 1024L * 1024L
        val before = System.currentTimeMillis() - oldMonths * 30L * DateUtils.DAY_IN_MILLIS
        // The flat views walk the whole tree; they are built off the main thread.
        rowsJob?.cancel()
        rowsJob = lifecycleScope.launch {
            val (rows, total) = withContext(Dispatchers.Default) {
              try {
                when (mode) {
                    Mode.DIRECTORIES ->
                        sorted(node.children.orEmpty(), sort, apparent)
                            .map { Row.Node(it, false) } to node.size(apparent)
                    Mode.LARGEST ->
                        largestFiles(node, apparent) { true }
                            .map { Row.Node(it, true) } to node.size(apparent)
                    Mode.TYPES ->
                        if (kind == null) {
                            kindTotals(node, apparent) to node.size(apparent)
                        } else {
                            largestFiles(node, apparent) { Kind.of(it.name) == kind }
                                .map { Row.Node(it, true) } to node.size(apparent)
                        }
                    Mode.OLD ->
                        largestFiles(node, apparent) {
                            it.size(apparent) >= minBytes && it.lastModified < before
                        }.map { Row.Node(it, true) } to node.size(apparent)
                }
              } catch (e: ConcurrentModificationException) {
                  // The tree changed under the walk (a delete); the refresh that follows rebuilds.
                  null
              }
            } ?: return@launch
            showRows(rows, total)
        }
    }

    private fun showRows(rows: List<Row>, parentSize: Long) {
        adapter.parentSize = parentSize
        adapter.items = rows
        adapter.notifyDataSetChanged()
        binding.nothingText.isVisible = rows.isEmpty() && root != null
    }

    private fun sorted(children: List<SkDuNode>, sort: Sort, apparent: Boolean): List<SkDuNode> =
        when (sort) {
            Sort.SIZE -> children.sortedByDescending { it.size(apparent) }
            Sort.COUNT -> children.sortedByDescending { it.fileCount }
            Sort.NAME -> children.sortedWith(
                compareBy<SkDuNode> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) {
                    it.name
                }
            )
            Sort.MODIFIED -> children.sortedByDescending { it.lastModified }
        }

    /** The [LIMIT] largest files under [node] that [accept] lets through, largest first. */
    private fun largestFiles(
        node: SkDuNode,
        apparent: Boolean,
        accept: (SkDuNode) -> Boolean
    ): List<SkDuNode> {
        val heap = PriorityQueue<SkDuNode>(LIMIT + 1, compareBy { it.size(apparent) })
        node.forEachFile {
            if (it !== node && accept(it)) {
                heap.add(it)
                if (heap.size > LIMIT) {
                    heap.poll()
                }
            }
        }
        return heap.sortedByDescending { it.size(apparent) }
    }

    private fun kindTotals(node: SkDuNode, apparent: Boolean): List<Row> {
        val sizes = LongArray(Kind.entries.size)
        val counts = LongArray(Kind.entries.size)
        node.forEachFile {
            if (it !== node) {
                val kind = Kind.of(it.name).ordinal
                sizes[kind] += it.size(apparent)
                counts[kind]++
            }
        }
        return Kind.entries.filter { counts[it.ordinal] > 0 }
            .map { Row.KindTotal(it, sizes[it.ordinal], counts[it.ordinal]) }
            .sortedByDescending { it.size }
    }

    // The tabs: the four views. Under them the pills of the view in front: the kind that is
    // looked into (its ✕ leaves it), or the two thresholds of "Old and big".

    private fun buildModeTabs(hasScan: Boolean) {
        val current = mode
        binding.modeTabs.isVisible = hasScan
        val options = binding.modeOptions
        options.removeAllViews()
        if (hasScan) {
            binding.modeTabs.groundSlot = SkThemeSlot.TOOLBAR_BACKGROUND
            binding.modeTabs.setTabs(
                Mode.entries.map {
                    SkTab(it.ordinal, getString(it.labelRes), it == current, it.iconRes, skColor(it.tone))
                },
                onSelect = { showMode(Mode.entries[it]) }
            )
            val kind = kindFilter
            if (current == Mode.TYPES && kind != null) {
                options.addView(chip(getString(kind.labelRes) + "  ✕", true) {
                    kindFilter = null
                    refresh()
                })
            }
            if (current == Mode.OLD) {
                options.addView(chip(
                    getString(
                        R.string.sk_du_old_min_size_format,
                        formatSize(oldMinMegabytes * 1024L * 1024L)
                    ), false
                ) { anchor -> chooseOldMinSize(anchor) })
                options.addView(chip(
                    resources.getQuantityString(
                        R.plurals.sk_du_old_age_format, oldMonths, oldMonths
                    ), false
                ) { anchor -> chooseOldMonths(anchor) })
            }
        }
        options.isVisible = options.childCount > 0
    }

    private fun showMode(entry: Mode) {
        if (mode == entry) {
            return
        }
        mode = entry
        kindFilter = null
        clearSelectionQuietly()
        binding.list.scrollToPosition(0)
        refresh()
    }

    private fun chip(text: String, on: Boolean, onClick: (View) -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            applySkPill(main = on)
            setOnClickListener { onClick(it) }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * resources.displayMetrics.density).toInt() }
        }

    private fun chooseOldMinSize(anchor: View) {
        SkPopupMenu(this, anchor).apply {
            for (megabytes in intArrayOf(10, 50, 100, 500, 1024)) {
                menu.add(formatSize(megabytes * 1024L * 1024L)).setOnMenuItemClickListener {
                    oldMinMegabytes = megabytes
                    refresh()
                    true
                }
            }
        }.show()
    }

    private fun chooseOldMonths(anchor: View) {
        SkPopupMenu(this, anchor).apply {
            for (months in intArrayOf(1, 3, 6, 12, 24)) {
                menu.add(resources.getQuantityString(R.plurals.sk_du_old_age_format, months, months))
                    .setOnMenuItemClickListener {
                        oldMonths = months
                        refresh()
                        true
                    }
            }
        }.show()
    }

    private fun goInto(node: SkDuNode) {
        viewPath = node.path
        binding.list.scrollToPosition(0)
        refresh()
    }

    private fun goUp() {
        val node = currentNode ?: return
        val parent = node.parent ?: return
        val childPath = node.path
        viewPath = parent.path
        refresh()
        // Keep the directory just left in view (the rows are built a moment later).
        binding.list.post {
            val index = adapter.items.indexOfFirst {
                it is Row.Node && it.node.path == childPath
            }
            if (index >= 0) {
                (binding.list.layoutManager as LinearLayoutManager)
                    .scrollToPositionWithOffset(index, binding.list.height / 3)
            }
        }
    }

    // Menus

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(
            if (selected.isEmpty()) R.menu.sk_disk_usage else R.menu.sk_disk_usage_select, menu
        )
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.applySkDestructiveIcons()
        if (selected.isEmpty()) {
            menu.findItem(R.id.action_sk_du_apparent)?.isChecked = apparent
            menu.findItem(
                when (sort) {
                    Sort.SIZE -> R.id.action_sk_du_sort_size
                    Sort.COUNT -> R.id.action_sk_du_sort_count
                    Sort.NAME -> R.id.action_sk_du_sort_name
                    Sort.MODIFIED -> R.id.action_sk_du_sort_modified
                }
            )?.isChecked = true
            // The flat views are always largest first.
            menu.findItem(R.id.action_sk_du_sort)?.isVisible = mode == Mode.DIRECTORIES
            val node = currentNode
            menu.findItem(R.id.action_sk_du_scan_here)?.isVisible =
                node != null && node !== root
        }
        applyToolbar()
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                if (selected.isNotEmpty()) clearSelection() else finish()
                return true
            }
            R.id.action_sk_du_rescan -> {
                SkDiskUsageStore.scan(rootPath)
                return true
            }
            R.id.action_sk_du_sort_size -> changeSort(Sort.SIZE)
            R.id.action_sk_du_sort_count -> changeSort(Sort.COUNT)
            R.id.action_sk_du_sort_name -> changeSort(Sort.NAME)
            R.id.action_sk_du_sort_modified -> changeSort(Sort.MODIFIED)
            R.id.action_sk_du_apparent -> {
                apparent = !apparent
                invalidateOptionsMenu()
                refresh()
            }
            R.id.action_sk_du_scan_here -> {
                currentNode?.let {
                    startActivity(createIntent(this, it.path).putExtra(EXTRA_OWN_ROOT, true))
                }
            }
            R.id.action_share -> share(selected.toList())
            R.id.action_delete -> confirmDelete(selected.toList())
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun changeSort(sort: Sort) {
        this.sort = sort
        invalidateOptionsMenu()
        refresh()
    }

    private fun showItemMenu(node: SkDuNode, anchor: View) {
        SkPopupMenu(this, anchor).apply {
            inflate(R.menu.sk_disk_usage_item)
            menu.findItem(R.id.action_share).isVisible = !node.isDirectory
            menu.findItem(R.id.action_delete).isVisible = node.parent != null
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.action_select -> toggleSelected(node)
                    R.id.action_open_in_new_tab -> openInFileList(node)
                    R.id.action_share -> share(listOf(node))
                    R.id.action_delete -> confirmDelete(listOf(node))
                    R.id.action_properties -> showProperties(node)
                }
                true
            }
        }.show()
    }

    // Selection

    private fun toggleSelected(node: SkDuNode) {
        if (!selected.remove(node)) {
            selected += node
        }
        adapter.notifyDataSetChanged()
        backCallback.isEnabled = true
        updateSelectionToolbar()
        invalidateOptionsMenu()
    }

    private fun clearSelectionQuietly() {
        selected.clear()
        invalidateOptionsMenu()
    }

    private fun clearSelection() {
        selected.clear()
        refresh()
        invalidateOptionsMenu()
    }

    private fun updateSelectionToolbar() {
        title = if (selected.isEmpty()) {
            getString(R.string.sk_du_title)
        } else {
            getString(
                R.string.sk_du_selected_format, selected.size,
                formatSize(selected.sumOf { it.size(apparent) })
            )
        }
    }

    // Actions

    private fun openInFileList(node: SkDuNode) {
        // A file opens its directory.
        val path = if (node.isDirectory) node.path else node.parent?.path ?: node.path
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_PATH, path))
        finish()
    }

    private fun share(nodes: List<SkDuNode>) {
        val files = nodes.filter { !it.isDirectory }
        if (files.isEmpty()) {
            return
        }
        val paths = files.map { Paths.get(it.path) }
        val mimeTypes = files.map { MimeType.guessFromPath(it.path) }
        // A screenshot of 自由作業盤 leaves as a clean copy, without what it carries.
        SkShotShare.prepare(this, paths, mimeTypes) { cleanPaths, cleanMimeTypes ->
            val intent = cleanPaths.map { it.fileProviderUri }
                .createSendStreamIntent(cleanMimeTypes)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            SkShareDialog(this, intent, files.map { it.path })
        }
    }

    private fun confirmDelete(nodes: List<SkDuNode>) {
        val deletable = nodes.filter { it.parent != null }
        if (deletable.isEmpty()) {
            return
        }
        SkMaterialAlertDialogBuilder(this, destructive = true)
            .setTitle(R.string.sk_du_delete_title)
            .setMessage(
                getString(
                    R.string.sk_du_delete_message_format, deletable.size,
                    formatSize(deletable.sumOf { it.size(apparent) })
                )
            )
            .setPositiveButton(R.string.delete) { _, _ -> delete(deletable) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun delete(nodes: List<SkDuNode>) {
        // An item inside another one that is deleted too goes with it.
        val roots = nodes.filter { node ->
            nodes.none { other -> other !== node && node.isAttachedTo(other) }
        }
        FileJobService.delete(roots.map { Paths.get(it.path) }, this)
        // The tree is corrected at once rather than rescanned: the numbers of the deleted items
        // are taken out of every directory above them.
        roots.forEach { it.detach() }
        selected.clear()
        SkDiskUsageStore.changed(rootPath)
        invalidateOptionsMenu()
    }

    private fun showProperties(node: SkDuNode) {
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) {
                try {
                    Paths.get(node.path).loadFileItem()
                } catch (e: Exception) {
                    null
                }
            } ?: return@launch
            FilePropertiesDialogFragment.show(file, hostFragment())
        }
    }

    // FilePropertiesDialogFragment is shown from a fragment; this screen has none, so it keeps
    // an empty one for the purpose.
    private fun hostFragment(): androidx.fragment.app.Fragment {
        val manager = supportFragmentManager
        manager.findFragmentByTag(PROPERTIES_HOST_TAG)?.let { return it }
        val fragment = androidx.fragment.app.Fragment()
        manager.beginTransaction().add(fragment, PROPERTIES_HOST_TAG).commitNow()
        return fragment
    }

    // Formatting

    private fun formatSize(bytes: Long): String = bytes.asFileSize().formatHumanReadable(this)

    private fun formatCount(count: Long): String = NumberFormat.getIntegerInstance().format(count)

    private fun formatPercent(size: Long, parentSize: Long): String {
        val percent = if (parentSize > 0) size * 100.0 / parentSize else 0.0
        return if (percent >= 10 || percent == 0.0) {
            "${percent.toInt()} %"
        } else {
            String.format("%.1f %%", percent)
        }
    }

    private fun detailText(row: Row.Node, parentSize: Long): String {
        val node = row.node
        if (node.isUnreadable) {
            return getString(R.string.sk_du_unreadable)
        }
        if (node.isOtherVolume) {
            return getString(R.string.sk_du_other_volume)
        }
        val size = node.size(apparent)
        val percentText = formatPercent(size, parentSize)
        if (node.isDirectory) {
            return getString(
                R.string.sk_du_detail_format, formatSize(size), percentText,
                formatCount(node.fileCount)
            )
        }
        val date = DateUtils.formatDateTime(
            this, node.lastModified, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR
        )
        val text = "${formatSize(size)} · $percentText · $date"
        if (!row.showPlace) {
            return text
        }
        // Where the file lies, from the directory in view.
        val base = currentNode?.path ?: rootPath
        val place = node.parent?.path?.removePrefix(base)?.trimStart('/')
        return if (place.isNullOrEmpty()) text else "$text · $place"
    }

    // The list

    private inner class Adapter : RecyclerView.Adapter<Holder>() {
        var items: List<Row> = emptyList()
        var parentSize: Long = 0

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(SkDiskUsageItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            when (val row = items[position]) {
                is Row.Node -> bindNode(holder.binding, row)
                is Row.KindTotal -> bindKind(holder.binding, row)
            }
        }

        private fun bindNode(binding: SkDiskUsageItemBinding, row: Row.Node) {
            val node = row.node
            val isSelected = node in selected
            binding.root.setBackgroundColor(
                if (isSelected) skColor(SkThemeSlot.LIST_SELECTED) else 0
            )
            binding.icon.setImageResource(
                if (node.isDirectory) {
                    R.drawable.directory_icon_white_24dp
                } else {
                    MimeType.guessFromPath(node.name).iconRes
                }
            )
            binding.icon.setColorFilter(skColor(SkThemeSlot.FILE_ICONS))
            binding.nameText.text = node.name
            binding.nameText.setTextColor(
                skColor(if (isSelected) SkThemeSlot.LIST_SELECTED_TEXT else SkThemeSlot.FILE_NAME)
            )
            binding.detailText.text = detailText(row, parentSize)
            binding.detailText.setTextColor(
                skColor(
                    if (node.isUnreadable) SkThemeSlot.DISK_LOW else SkThemeSlot.FILE_DESCRIPTION
                )
            )
            binding.shareBar.fraction =
                if (parentSize > 0) node.size(apparent).toFloat() / parentSize else 0f
            binding.menuButton.isVisible = true
            binding.menuButton.setColorFilter(skColor(SkThemeSlot.FILE_ICONS))
            binding.menuButton.setOnClickListener { showItemMenu(node, it) }
            binding.root.setOnClickListener {
                when {
                    selected.isNotEmpty() -> toggleSelected(node)
                    node.isDirectory && !node.isUnreadable && !node.isOtherVolume -> {
                        if (mode != Mode.DIRECTORIES) {
                            mode = Mode.DIRECTORIES
                            kindFilter = null
                        }
                        goInto(node)
                    }
                    else -> showItemMenu(node, binding.menuButton)
                }
            }
            binding.root.setOnLongClickListener {
                toggleSelected(node)
                true
            }
        }

        private fun bindKind(binding: SkDiskUsageItemBinding, row: Row.KindTotal) {
            binding.root.setBackgroundColor(0)
            binding.icon.setImageResource(row.kind.iconRes)
            binding.icon.setColorFilter(skColor(SkThemeSlot.FILE_ICONS))
            binding.nameText.text = getString(row.kind.labelRes)
            binding.nameText.setTextColor(skColor(SkThemeSlot.FILE_NAME))
            binding.detailText.text = getString(
                R.string.sk_du_detail_format, formatSize(row.size),
                formatPercent(row.size, parentSize), formatCount(row.count)
            )
            binding.detailText.setTextColor(skColor(SkThemeSlot.FILE_DESCRIPTION))
            binding.shareBar.fraction =
                if (parentSize > 0) row.size.toFloat() / parentSize else 0f
            binding.menuButton.isVisible = false
            binding.root.setOnClickListener {
                kindFilter = row.kind
                binding.root.post {
                    this@SkDiskUsageActivity.binding.list.scrollToPosition(0)
                }
                refresh()
            }
            binding.root.setOnLongClickListener(null)
        }
    }

    private class Holder(val binding: SkDiskUsageItemBinding) : RecyclerView.ViewHolder(binding.root)

    /** Opens the screen; its result is a path to open in a new tab of the file list. */
    class Contract : ActivityResultContract<String, String?>() {
        override fun createIntent(context: Context, input: String): Intent =
            Companion.createIntent(context, input)

        override fun parseResult(resultCode: Int, intent: Intent?): String? =
            if (resultCode == Activity.RESULT_OK) intent?.getStringExtra(EXTRA_PATH) else null
    }

    companion object {
        private const val EXTRA_PATH = "me.zhanghai.android.files.diskusage.extra.PATH"
        private const val EXTRA_OWN_ROOT = "me.zhanghai.android.files.diskusage.extra.OWN_ROOT"
        private const val STATE_ROOT = "sk_du_root"
        private const val STATE_VIEW = "sk_du_view"
        private const val STATE_KIND = "sk_du_kind"
        private const val PROPERTIES_HOST_TAG = "sk_du_properties_host"
        private const val PREFS = "sk_ui"
        private const val KEY_SORT = "disk_usage_sort"
        private const val KEY_APPARENT = "disk_usage_apparent"
        private const val KEY_MODE = "disk_usage_mode"
        private const val KEY_OLD_MIN_MB = "disk_usage_old_min_mb"
        private const val KEY_OLD_MONTHS = "disk_usage_old_months"
        /** How many files the flat views list at most. */
        private const val LIMIT = 200

        @Suppress("DEPRECATION")
        val DEFAULT_ROOT: String =
            android.os.Environment.getExternalStorageDirectory().path

        fun createIntent(context: Context, path: String): Intent =
            Intent(context, SkDiskUsageActivity::class.java).putExtra(EXTRA_PATH, path)
    }
}

/** The bar of a row: its share of the directory in view. */
class SkDuShareBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    var fraction: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val height = height.toFloat()
        val radius = height / 2
        rect.set(0f, 0f, width.toFloat(), height)
        paint.color = skColor(SkThemeSlot.DISK_FREE)
        canvas.drawRoundRect(rect, radius, radius, paint)
        if (fraction > 0f) {
            rect.right = max(height, width * fraction)
            paint.color = skColor(SkThemeSlot.DISK_USED)
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }
}
