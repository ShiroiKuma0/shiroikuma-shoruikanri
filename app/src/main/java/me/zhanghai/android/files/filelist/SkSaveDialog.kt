/*
 * 白い熊 fork: the one file dialog — saving a file, opening one, choosing a directory — almost of
 * page size. The model for every sister app (black-yellow-theme skill, "File dialog").
 *
 * The fragment, its view model and its bars stay the file list's; this view stands around them and
 * puts a list of its own into them. From the top: a head that says what is being done and for
 * which app; the line of tools (search, order, look, hidden files); the search
 * (SkFileDialogSearch) while one runs; the path in a box, whose first step opens the places; the
 * storage bar; the filters of a search; the list in a box of its own (SkFileDialogList.kt), headed
 * by its count and "New directory" or "Mark all"; the file name in a labelled field (only when one
 * is saved); Cancel and the main pill, which carries the icon of the head. There is no drawer.
 *
 * Opening a file: a tap marks it, the main pill hands over what is marked and is dimmed while
 * nothing is. Choosing a directory: the main pill takes the one that is open. Saving: a tap on a
 * file takes its name.
 *
 * The menus, the info and the panel of all tags lie over the panel's content, inside its frame
 * ("overlay"); Back closes them first (closeOverlay).
 *
 * The window behind it is see-through (FileListActivity), so the app that asked shows dimmed
 * around the panel. All insets, the keyboard's included, are taken here, and the file list
 * inside gets none. Colours are the roles SAVE_* (UI page section "save_dialog").
 */

package me.zhanghai.android.files.filelist

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import java8.nio.file.Path
import kotlin.math.min
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.getName
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.applySkFontOnly
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.skui.applySkRowIcon
import me.zhanghai.android.files.navigation.skBookmarkPlaces
import me.zhanghai.android.files.navigation.skStoragePlaces
import me.zhanghai.android.files.skui.SkFilterHead
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.skui.skPillBackground

@SuppressLint("ViewConstructor")
class SkSaveDialog(
    context: Context,
    private val mode: PickOptions.Mode,
    // The file list's own views, which this one stands around.
    private val listRoot: View,
    private val appBarLayout: View,
    private val toolbar: View,
    private val breadcrumbLayout: BreadcrumbLayout,
    private val storageBar: View,
    private val filters: SkFilterHead,
    private val contentLayout: ViewGroup,
    private val listView: View,
    private val recyclerView: RecyclerView,
    private val messages: List<TextView>,
    speedDialView: View,
    private val nameEdit: EditText,
    private val host: Host
) : FrameLayout(context) {
    interface Host {
        val currentPath: Path
        fun onOpenDirectory(directory: Path)
        /** The top of a storage, or a bookmark, or a directory used last. */
        fun onOpenPlace(directory: Path)
        fun onTypePath()
        fun onTapFile(file: FileItem)
        fun onMark(files: FileItemSet, isMarked: Boolean)
        /** Files are hidden or shown now: the list has to be handed over again. */
        fun onHiddenChanged()
        fun onNewDirectory()
        fun onCancel()
        fun onConfirm()
        fun onBeginSearch()
        fun onSearch(query: String, isRegex: Boolean)
        fun onEndSearch()
    }

    private val density = resources.displayMetrics.density

    private val panel = FrameLayout(context)
    private val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val overlay = FrameLayout(context)

    private val head = LinearLayout(context)
    private val headIcon = ImageView(context)
    private val titleText = TextView(context)
    private val whatText = TextView(context)
    private val callerIcon = ImageView(context)
    private val headDivider = View(context)

    private val tools = LinearLayout(context)
    private val whereText = TextView(context)
    private val searchTool = ImageView(context)
    private val orderTool = ImageView(context)
    private val lookTool = ImageView(context)
    private val hiddenTool = ImageView(context)
    val search = SkFileDialogSearch(context)

    private val breadcrumbRow = breadcrumbLayout.parent as LinearLayout
    private val breadcrumbIcon = ImageView(context)

    private val listHead = LinearLayout(context)
    private val countText = TextView(context)
    private val newDirectoryPill = TextView(context)
    private val markAllPill = TextView(context)
    private val listDivider = View(context)
    private val adapter = SkFileDialogAdapter(mode, object : SkFileDialogAdapter.Listener {
        override fun onOpenDirectory(directory: Path) = host.onOpenDirectory(directory)
        override fun onTapFile(file: FileItem) = host.onTapFile(file)
    })
    val layoutManager = GridLayoutManager(context, 1)
    private val lines = SkFileDialogLines { look }
    private val grip = SkFileDialogGrip(context, recyclerView)

    private var pickOptions: PickOptions? = null
    private var marked = fileItemSetOf()
    private var order = SkFileDialogPrefs.order
    private var isHiddenShown = SkFileDialogPrefs.isHiddenShown
    private var use = SkFileDialogUse.of(mode, emptyList())
    private var look = SkFileDialogPrefs.look(use)
    private var isKeyboardOpen = false
    // What was handed over last, to be ordered anew when the order is another one.
    private var files: List<FileItem> = emptyList()
    private var isSearchResult = false

    private val foot = LinearLayout(context)

    private val nameLabel = TextView(context)
    private val nameBox = LinearLayout(context)
    private val nameIcon = ImageView(context)
    private val cancelPill = TextView(context)
    private val mainPill = TextView(context)

    private val isSaving = mode == PickOptions.Mode.CREATE_FILE
    private val isOpening = mode == PickOptions.Mode.OPEN_FILE

    private val modeIconRes = when (mode) {
        PickOptions.Mode.CREATE_FILE -> R.drawable.save_icon_control_normal_24dp
        PickOptions.Mode.OPEN_FILE -> R.drawable.file_icon_white_24dp
        PickOptions.Mode.OPEN_DIRECTORY -> R.drawable.sk_ic_directory
    }

    private val modeIconSlot = when (mode) {
        PickOptions.Mode.CREATE_FILE -> SkThemeSlot.SAVE_ICON_SAVE
        PickOptions.Mode.OPEN_FILE -> SkThemeSlot.SAVE_ICON_OPEN
        PickOptions.Mode.OPEN_DIRECTORY -> SkThemeSlot.SAVE_ICON_DIRECTORY
    }

    init {
        // A tap beside the panel does nothing: a name that was typed is not lost by accident.
        isClickable = true
        // The view keeps its place in the fragment; the list moves into the panel.
        (listRoot.parent as? ViewGroup)?.removeView(listRoot)

        buildHead()
        body.addView(headDivider, LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))
        body.addView(listRoot, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        buildTools()
        buildSearch()
        arrangeList()
        (speedDialView.parent as View).isVisible = false
        buildFoot()

        panel.addView(body, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        overlay.isVisible = false
        overlay.setOnClickListener { closeOverlay() }
        overlay.isSoundEffectsEnabled = false
        panel.addView(overlay, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        panel.clipToOutline = true
        addView(panel, LayoutParams(MATCH_PARENT, MATCH_PARENT))

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                    or WindowInsetsCompat.Type.ime()
            )
            val margin = dp(10f)
            isKeyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime())
            setPadding(
                bars.left + margin, bars.top + margin, bars.right + margin, bars.bottom + margin
            )
            post { updateRoom() }
            // Not consumed insets but insets of nothing: the list's views wait to be told.
            WindowInsetsCompat.Builder().setSystemWindowInsets(Insets.NONE).build()
        }
        applyColors()
    }

    private fun dp(value: Float): Int = Math.round(value * density)

    private fun buildHead() {
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
        headIcon.setImageResource(modeIconRes)
        headIcon.setPadding(dp(11f), dp(11f), dp(11f), dp(11f))
        head.addView(headIcon, LinearLayout.LayoutParams(dp(50f), dp(50f)))
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleText.setText(
            when (mode) {
                PickOptions.Mode.CREATE_FILE -> R.string.file_list_title_create_file
                PickOptions.Mode.OPEN_FILE -> R.string.sk_file_dialog_open_title
                PickOptions.Mode.OPEN_DIRECTORY -> R.string.sk_file_dialog_directory_title
            }
        )
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        titleText.setTypeface(null, Typeface.BOLD)
        ViewCompat.setAccessibilityHeading(titleText, true)
        whatText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        whatText.maxLines = 2
        whatText.ellipsize = TextUtils.TruncateAt.END
        texts.addView(titleText)
        texts.addView(
            whatText,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(2f) }
        )
        head.addView(
            texts,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                marginStart = dp(14f)
                marginEnd = dp(12f)
            }
        )
        callerIcon.isVisible = false
        head.addView(callerIcon, LinearLayout.LayoutParams(dp(40f), dp(40f)))
        body.addView(head, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    // The line of tools takes the place of the list's own toolbar. Each says by its icon how it
    // stands.
    private fun buildTools() {
        // Nothing scrolls away in a dialog, so the list's box ends where the panel's room does.
        (toolbar.parent as View).updateLayoutParams<AppBarLayout.LayoutParams> { scrollFlags = 0 }
        (toolbar.parent as View).isVisible = false

        tools.gravity = Gravity.CENTER_VERTICAL
        tools.setPadding(dp(18f), 0, dp(8f), 0)
        whereText.setText(if (isSaving) R.string.sk_save_where else R.string.sk_file_dialog_where)
        whereText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        whereText.maxLines = 1
        whereText.ellipsize = TextUtils.TruncateAt.END
        tools.addView(whereText, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        searchTool.setOnClickListener {
            if (search.isVisible) host.onEndSearch() else host.onBeginSearch()
        }
        orderTool.contentDescription = context.getString(R.string.sk_fd_order)
        orderTool.setOnClickListener { showOrderMenu() }
        lookTool.contentDescription = context.getString(R.string.sk_fd_look)
        lookTool.setOnClickListener { showLookMenu() }
        hiddenTool.setOnClickListener {
            isHiddenShown = !isHiddenShown
            SkFileDialogPrefs.isHiddenShown = isHiddenShown
            updateTools()
            host.onHiddenChanged()
        }
        for (tool in listOf(searchTool, orderTool, lookTool, hiddenTool)) {
            tool.setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
            tool.background = RippleDrawable(
                ColorStateList.valueOf(skColor(SkThemeSlot.LIST_PRESSED)), null,
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(android.graphics.Color.WHITE)
                }
            )
            tools.addView(tool, LinearLayout.LayoutParams(dp(44f), dp(44f)))
        }
        (appBarLayout as ViewGroup).addView(
            tools, 0, AppBarLayout.LayoutParams(MATCH_PARENT, dp(52f)).apply { scrollFlags = 0 }
        )
    }

    private fun updateTools() {
        val ink = ColorStateList.valueOf(skColor(SkThemeSlot.SAVE_TOOL))
        searchTool.setImageResource(
            if (search.isVisible) {
                R.drawable.close_icon_white_24dp
            } else {
                R.drawable.search_icon_control_normal_24dp
            }
        )
        searchTool.contentDescription = context.getString(
            if (search.isVisible) R.string.sk_fd_search_end else R.string.sk_fd_search_begin
        )
        orderTool.setImageResource(order.iconRes)
        lookTool.setImageResource(look.iconRes)
        hiddenTool.setImageResource(
            if (isHiddenShown) R.drawable.sk_ic_eye else R.drawable.sk_ic_eye_off
        )
        hiddenTool.contentDescription = context.getString(
            if (isHiddenShown) R.string.sk_fd_hidden_shown else R.string.sk_fd_hidden_not_shown
        )
        for (tool in listOf(searchTool, orderTool, lookTool, hiddenTool)) {
            tool.imageTintList = ink
        }
    }

    private fun buildSearch() {
        search.isVisible = false
        search.onQuery = { query, isRegex -> host.onSearch(query, isRegex) }
        search.onEnd = { host.onEndSearch() }
        search.onTyping = { post { updateRoom() } }
        search.onInfo = { if (search.isInfoOpen) closeOverlay() else showInfo() }
        search.onAllTags = { if (search.isTagPanelOpen) closeOverlay() else showTagPanel() }
        search.onWayChanged = {
            if (search.isInfoOpen) {
                showInfo()
            } else if (search.isTagPanelOpen && search.way != SkFileDialogSearch.Way.TAGS) {
                closeOverlay()
            }
        }
        val bar = appBarLayout as ViewGroup
        bar.addView(
            search, 1,
            AppBarLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { scrollFlags = 0 }
        )
        // The filters stand right above what they narrow.
        bar.removeView(filters)
        bar.addView(
            filters,
            AppBarLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                scrollFlags = 0
                topMargin = dp(6f)
                marginStart = dp(8f)
                marginEnd = dp(8f)
            }
        )
        // What lies over the content keeps to its place in it, when the keyboard goes for one.
        body.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (overlay.isVisible) {
                post { placeOverlay() }
            }
            // The filters were opened or closed, or the search has ended.
            if (isFiltering() != wasFiltering) {
                post { updateRoom() }
            }
        }
    }

    /** The search is open: a new one, or the one from before the screen was turned. */
    fun showSearch(query: String, isRegex: Boolean) {
        search.isVisible = true
        search.begin(query, isRegex)
        updateTools()
        updateRoom()
        if (query.isEmpty()) {
            search.startTyping()
        }
    }

    fun hideSearch() {
        if (!search.isVisible) {
            return
        }
        closeOverlay()
        search.stopTyping()
        search.isVisible = false
        updateTools()
        updateRoom()
    }

    private fun arrangeList() {
        breadcrumbIcon.setImageResource(R.drawable.sk_ic_directory)
        breadcrumbRow.addView(
            breadcrumbIcon, 0,
            LinearLayout.LayoutParams(dp(22f), dp(22f)).apply { marginStart = dp(12f) }
        )
        breadcrumbLayout.skDialog = object : BreadcrumbLayout.SkDialog {
            override fun onPlaces() = showPlacesMenu()
            override fun onTypePath() = host.onTypePath()
        }
        breadcrumbIcon.setOnClickListener { showPlacesMenu() }
        breadcrumbIcon.setOnLongClickListener {
            host.onTypePath()
            true
        }
        // BreadcrumbLayout hands its padding to its row of items.
        breadcrumbLayout.getChildAt(0).setPaddingRelative(0, 0, dp(8f), 0)
        breadcrumbRow.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = dp(14f)
            marginEnd = dp(14f)
        }
        storageBar.setPaddingRelative(dp(18f), dp(8f), dp(18f), 0)

        contentLayout.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            setMargins(dp(14f), dp(10f), dp(14f), dp(4f))
        }
        contentLayout.clipToOutline = true
        // The list gets no insets, and would lose its padding to them.
        recyclerView.fitsSystemWindows = false
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int =
                if (adapter.isHeading(position)) layoutManager.spanCount else 1
        }
        recyclerView.layoutManager = layoutManager
        recyclerView.adapter = adapter
        recyclerView.addItemDecoration(lines)
        recyclerView.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) {
                recyclerView.post { applyLook() }
            }
        }

        listHead.orientation = LinearLayout.HORIZONTAL
        listHead.gravity = Gravity.CENTER_VERTICAL
        listHead.setPadding(dp(16f), 0, dp(8f), 0)
        countText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        countText.maxLines = 2
        countText.ellipsize = TextUtils.TruncateAt.END
        listHead.addView(
            countText,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(8f) }
        )
        newDirectoryPill.setText(R.string.sk_save_new_directory)
        newDirectoryPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        newDirectoryPill.maxLines = 1
        newDirectoryPill.isVisible = !isOpening
        newDirectoryPill.setOnClickListener { host.onNewDirectory() }
        listHead.addView(newDirectoryPill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        markAllPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        markAllPill.maxLines = 1
        markAllPill.isVisible = false
        markAllPill.setOnClickListener {
            val takable = fileItemSetOf().apply { addAll(adapter.takableFiles()) }
            host.onMark(takable, !takable.all { it in marked })
        }
        listHead.addView(markAllPill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        contentLayout.addView(listHead, 0, LayoutParams(MATCH_PARENT, dp(LIST_HEAD_DP)))
        contentLayout.addView(
            listDivider, 1,
            LayoutParams(MATCH_PARENT, dp(1f)).apply { topMargin = dp(LIST_HEAD_DP) }
        )
        listView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = dp(LIST_HEAD_DP + 1f)
        }
        contentLayout.addView(
            grip,
            LayoutParams(MATCH_PARENT, MATCH_PARENT).apply { topMargin = dp(LIST_HEAD_DP + 1f) }
        )
        // "No files" and errors: their picture is made for a whole screen.
        for (message in messages) {
            message.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = dp(LIST_HEAD_DP + 1f)
            }
            message.setPadding(dp(16f), dp(4f), dp(16f), dp(4f))
            message.compoundDrawablesRelative[1]?.let {
                it.setBounds(0, 0, dp(96f), dp(96f))
                message.setCompoundDrawablesRelative(null, it, null, null)
            }
        }
    }

    private fun buildFoot() {
        foot.orientation = LinearLayout.VERTICAL
        foot.setPadding(dp(14f), dp(6f), dp(14f), dp(14f))
        if (isSaving) {
            buildName(foot)
        }
        buildPills(foot)
        body.addView(foot, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun buildName(foot: LinearLayout) {
        nameLabel.setText(R.string.file_list_create_file_name_hint)
        nameLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        nameLabel.setTypeface(null, Typeface.BOLD)
        nameLabel.setPadding(dp(4f), 0, 0, dp(4f))
        foot.addView(nameLabel, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        // The field is the bottom bar's own, moved here: its text is kept over a restart, and
        // the code that reads and fills it stays as it is.
        (nameEdit.parent as ViewGroup).removeView(nameEdit)
        nameEdit.isVisible = true
        nameEdit.minimumHeight = dp(46f)
        nameEdit.gravity = Gravity.CENTER_VERTICAL
        nameEdit.setPadding(0, 0, 0, 0)
        nameEdit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        nameEdit.setOnFocusChangeListener { _, _ -> applyNameFrame() }
        nameLabel.labelFor = nameEdit.id
        nameBox.orientation = LinearLayout.HORIZONTAL
        nameBox.gravity = Gravity.CENTER_VERTICAL
        nameBox.setPadding(dp(12f), dp(2f), dp(12f), dp(2f))
        nameBox.addView(
            nameIcon,
            LinearLayout.LayoutParams(dp(24f), dp(24f)).apply { marginEnd = dp(10f) }
        )
        nameBox.addView(nameEdit, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        foot.addView(nameBox, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun buildPills(foot: LinearLayout) {
        val pills = PillRow(context)
        cancelPill.setText(android.R.string.cancel)
        cancelPill.setOnClickListener { host.onCancel() }
        when (mode) {
            PickOptions.Mode.CREATE_FILE -> mainPill.setText(R.string.save)
            PickOptions.Mode.OPEN_FILE -> setMarked(fileItemSetOf())
            PickOptions.Mode.OPEN_DIRECTORY ->
                mainPill.setText(R.string.sk_file_dialog_directory_use)
        }
        mainPill.setOnClickListener { host.onConfirm() }
        for (pill in listOf(cancelPill, mainPill)) {
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            pill.gravity = Gravity.CENTER
            pills.addView(pill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }
        foot.addView(
            pills,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12f) }
        )
    }

    /** The marked files; only where files are opened. */
    fun setMarked(files: FileItemSet) {
        if (!isOpening) {
            return
        }
        marked = fileItemSetOf().apply { addAll(files) }
        adapter.setMarked(marked)
        updateMarkAll()
        val count = marked.size
        mainPill.text = if (count > 1) {
            context.getString(R.string.sk_file_dialog_open_count_format, count)
        } else {
            context.getString(R.string.sk_file_dialog_open)
        }
        mainPill.isEnabled = count > 0
        mainPill.alpha = if (count > 0) 1f else 0.38f
    }

    // Where several files may be opened: all that can be taken at once, and none again.
    private fun updateMarkAll() {
        val takable = if (pickOptions?.allowMultiple == true && isOpening) {
            adapter.takableFiles()
        } else {
            emptyList()
        }
        markAllPill.isVisible = takable.isNotEmpty()
        if (takable.isEmpty()) {
            return
        }
        val areAllMarked = takable.all { it in marked }
        markAllPill.setText(
            if (areAllMarked) R.string.sk_fd_mark_none else R.string.sk_fd_mark_all
        )
        markAllPill.applySkPill()
        markAllPill.setPadding(dp(12f), dp(6f), dp(14f), dp(6f))
        markAllPill.applySkRowIcon(
            if (areAllMarked) R.drawable.close_icon_white_24dp else R.drawable.sk_ic_mark_all,
            skColor(SkThemeSlot.PILL_TEXT)
        )
    }

    /** What the list shows of the files in a directory: the hidden ones only when asked for. */
    fun visible(files: List<FileItem>): List<FileItem> =
        if (isHiddenShown) files else files.filterNot { it.isHidden }

    fun setFiles(files: List<FileItem>, isSearchResult: Boolean) {
        this.files = files
        this.isSearchResult = isSearchResult
        adapter.submit(files, order, isSearchResult, host.currentPath)
        updateMarkAll()
    }

    fun clearFiles() {
        files = emptyList()
        adapter.clear()
        updateMarkAll()
    }

    // As many entries side by side as the box holds.
    private fun applyLook() {
        val widthDp = recyclerView.width / density
        if (widthDp <= 0) {
            return
        }
        layoutManager.spanCount = when (look) {
            SkFileDialogLook.COLUMNS -> (widthDp / 300).toInt()
            SkFileDialogLook.ONE_COLUMN, SkFileDialogLook.COMPACT -> 1
            SkFileDialogLook.TILES -> (widthDp / 104).toInt()
            SkFileDialogLook.LARGE_TILES -> (widthDp / 168).toInt()
        }.coerceAtLeast(1)
        recyclerView.clipToPadding = false
        recyclerView.setPadding(0, if (look.isTiles) dp(2f) else 0, 0, dp(8f))
        adapter.isWide = width / density >= 560
        adapter.look = look
        recyclerView.invalidateItemDecorations()
    }

    /** What the place that asks is after: the kinds of file, the name, the reason. */
    fun setPickOptions(pickOptions: PickOptions, purpose: String?, callingPackage: String?) {
        this.pickOptions = pickOptions
        use = SkFileDialogUse.of(mode, pickOptions.mimeTypes)
        look = SkFileDialogPrefs.look(use)
        adapter.pickOptions = pickOptions
        applyLook()
        updateTools()
        updateMarkAll()
        setWhat(pickOptions.mimeTypes, pickOptions.fileName.orEmpty(), callingPackage)
        if (purpose != null) {
            whatText.text = purpose
            whatText.isVisible = true
        }
    }

    private fun showOrderMenu() =
        showMenu(tools, 250f, false) { menu ->
            for (choice in SkFileDialogOrder.entries) {
                menu.addRow(
                    choice.iconRes, SkThemeSlot.SAVE_TOOL, context.getString(choice.labelRes), null,
                    choice == order
                ) {
                    order = choice
                    SkFileDialogPrefs.order = choice
                    updateTools()
                    adapter.submit(files, order, isSearchResult, host.currentPath)
                    recyclerView.scrollToPosition(0)
                }
            }
        }

    private fun showLookMenu() =
        showMenu(tools, 250f, false) { menu ->
            for (choice in SkFileDialogLook.entries) {
                menu.addRow(
                    choice.iconRes, SkThemeSlot.SAVE_TOOL, context.getString(choice.labelRes), null,
                    choice == look
                ) {
                    look = choice
                    SkFileDialogPrefs.setLook(use, choice)
                    updateTools()
                    applyLook()
                }
            }
        }

    private fun showPlacesMenu() =
        showMenu(breadcrumbRow, 360f, true) { menu ->
            val blue = SkThemeSlot.SAVE_ICON_DIRECTORY
            val here = host.currentPath
            val storages = skStoragePlaces(context)
            val open = storages.filter { it.holds(here) }.maxByOrNull { it.path.nameCount }
            menu.addWord(R.string.sk_fd_storages)
            for (place in storages) {
                menu.addRow(place.iconRes, blue, place.name, null, place === open) {
                    host.onOpenPlace(place.path)
                }
            }
            val bookmarks = skBookmarkPlaces()
            if (bookmarks.isNotEmpty()) {
                menu.addWord(R.string.sk_fd_bookmarks)
                for (place in bookmarks) {
                    menu.addRow(R.drawable.sk_ic_bookmark, blue, place.name, null, false) {
                        host.onOpenPlace(place.path)
                    }
                }
            }
            val used = SkFileDialogPrefs.usedForMenu(here)
            if (used.isNotEmpty()) {
                menu.addWord(R.string.sk_fd_used_last)
                for (path in used) {
                    menu.addRow(
                        R.drawable.sk_ic_order_newest, blue, path.name,
                        path.toUserFriendlyString(), false
                    ) { host.onOpenPlace(path) }
                }
            }
            menu.addRow(
                R.drawable.sk_ic_keyboard, SkThemeSlot.SAVE_TOOL,
                context.getString(R.string.sk_fd_type_path), null, false
            ) { host.onTypePath() }
        }

    // A menu is drawn inside the panel and not as a popup, so that it stays within it in every
    // size. A tap beside it closes it.
    private fun showMenu(
        anchor: View,
        widthDp: Float,
        isAtStart: Boolean,
        fill: (Menu) -> Unit
    ) {
        closeOverlay()
        if (search.isTyping) {
            search.stopTyping()
        }
        val menu = Menu(context)
        fill(menu)
        val scroll = ScrollView(context).apply {
            isClickable = true
            clipToOutline = true
            background = box(
                skColor(SkThemeSlot.MENU_GROUND), skColor(SkThemeSlot.MENU_FRAME), dp(1.5f), 18f
            )
            addView(menu)
        }
        overlay.addView(
            scroll,
            LayoutParams(
                min(dp(widthDp), panel.width - panel.paddingLeft * 2 - dp(28f)), WRAP_CONTENT,
                Gravity.TOP or if (isAtStart) Gravity.START else Gravity.END
            ).apply { setMargins(dp(14f), 0, dp(14f), dp(14f)) }
        )
        menuAnchor = anchor
        overlay.isVisible = true
        placeOverlay()
    }

    private fun bottomOf(view: View): Int {
        val rect = Rect(0, 0, view.width, view.height)
        body.offsetDescendantRectToMyCoords(view, rect)
        return rect.bottom
    }

    private var openPanel: SkFileDialogSearch.Panel? = null
    // The menu that is open hangs under it.
    private var menuAnchor: View? = null

    private fun showInfo() {
        clearOverlay()
        search.stopTyping()
        showPanel(search.buildInfo(panel.width / density >= 560) { closeOverlay() })
        search.isInfoOpen = true
    }

    private fun showTagPanel(scrollY: Int = 0) {
        clearOverlay()
        search.stopTyping()
        val card = search.buildTagPanel(
            onClose = { closeOverlay() },
            // Chosen and not chosen are drawn again, where one was.
            onChanged = {
                if (search.isTagPanelOpen) {
                    openPanel?.let { showTagPanel(it.scroll.scrollY) }
                }
            }
        )
        showPanel(card)
        search.isTagPanelOpen = true
        if (scrollY > 0) {
            card.scroll.post { card.scroll.scrollTo(0, scrollY) }
        }
    }

    // The card lies under the pills of the search and above the foot. The tools and the search
    // above it stay in use, so it is only as large as it looks.
    private fun showPanel(card: SkFileDialogSearch.Panel) {
        openPanel = card
        overlay.addView(card, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        overlay.isVisible = true
        overlay.isClickable = false
        placeOverlay()
    }

    private fun placeOverlay() {
        val view = overlay.getChildAt(0) ?: return
        val anchor = menuAnchor
        val params = view.layoutParams as LayoutParams
        val top = if (anchor != null) bottomOf(anchor) + dp(2f) else bottomOf(search) - dp(4f)
        val bottom = if (anchor == null && foot.isVisible) foot.height else dp(14f)
        if (params.topMargin != top || params.bottomMargin != bottom) {
            params.topMargin = top
            params.bottomMargin = bottom
            view.layoutParams = params
        }
    }

    private fun clearOverlay() {
        overlay.removeAllViews()
        overlay.isVisible = false
        overlay.isClickable = true
        openPanel = null
        menuAnchor = null
        search.isInfoOpen = false
        search.isTagPanelOpen = false
    }

    /** Closes the menu, the info or the panel that is open. Whether there was one. */
    fun closeOverlay(): Boolean {
        if (!overlay.isVisible) {
            return false
        }
        clearOverlay()
        return true
    }

    /** The tags under the searched directory are counted, or counted further. */
    fun setAllTags(allTags: SkAllTags?) {
        search.allTags = allTags
        // Not at every step of the count: the panel would be built again and again.
        if (allTags?.isDone == true && search.isTagPanelOpen) {
            openPanel?.let { showTagPanel(it.scroll.scrollY) }
        }
    }

    private inner class Menu(context: Context) : LinearLayout(context) {
        init {
            orientation = VERTICAL
            setPadding(dp(10f), dp(2f), dp(10f), dp(10f))
        }

        fun addWord(@StringRes word: Int) {
            val text = TextView(context).apply {
                setText(word)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(skColor(SkThemeSlot.SAVE_INFO))
                setPadding(dp(6f), 0, 0, 0)
            }
            addView(
                text, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8f) }
            )
        }

        /** The one in use has the thick frame, bold words and a tick. */
        fun addRow(
            @DrawableRes icon: Int,
            slot: SkThemeSlot,
            name: String,
            below: String?,
            isChosen: Boolean,
            onTap: () -> Unit
        ) {
            val ink = skColor(SkThemeSlot.MENU_LABEL)
            val row = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(42f)
                setPadding(dp(14f), dp(6f), dp(14f), dp(6f))
                background = skPillBackground(
                    density, skColor(SkThemeSlot.MENU_ROW_FRAME), main = isChosen
                )
                isSelected = isChosen
                setOnClickListener {
                    closeOverlay()
                    onTap()
                }
            }
            row.addView(
                ImageView(context).apply {
                    setImageResource(icon)
                    imageTintList = ColorStateList.valueOf(skColor(slot))
                },
                LayoutParams(dp(22f), dp(22f))
            )
            val texts = LinearLayout(context).apply { orientation = VERTICAL }
            texts.addView(
                TextView(context).apply {
                    text = name
                    isSingleLine = true
                    ellipsize = TextUtils.TruncateAt.MIDDLE
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    setTextColor(ink)
                    setTypeface(null, if (isChosen) Typeface.BOLD else Typeface.NORMAL)
                }
            )
            if (below != null) {
                texts.addView(
                    TextView(context).apply {
                        text = below
                        isSingleLine = true
                        ellipsize = TextUtils.TruncateAt.START
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setTextColor(skColor(SkThemeSlot.SAVE_INFO))
                    }
                )
            }
            row.addView(
                texts, LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(12f) }
            )
            if (isChosen) {
                row.addView(
                    ImageView(context).apply {
                        setImageResource(R.drawable.check_icon_control_normal_24dp)
                        imageTintList = ColorStateList.valueOf(ink)
                    },
                    LayoutParams(dp(20f), dp(20f)).apply { marginStart = dp(8f) }
                )
            }
            addView(row, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8f) })
        }
    }

    // What is being saved or asked for, and — when another app asked — for which app.
    private fun setWhat(mimeTypes: List<MimeType>, fileName: String, callingPackage: String?) {
        val type = when (mode) {
            PickOptions.Mode.CREATE_FILE -> {
                val mimeType = mimeTypes.first()
                nameIcon.setImageResource(mimeType.iconRes)
                mimeType.getName(fileName.substringAfterLast('.', ""), context)
            }
            PickOptions.Mode.OPEN_FILE -> getTypeNames(mimeTypes)
            PickOptions.Mode.OPEN_DIRECTORY -> null
        }
        var callerLabel: CharSequence? = null
        var caller: Drawable? = null
        if (callingPackage != null && callingPackage != context.packageName) {
            val packageManager = context.packageManager
            try {
                val info = packageManager.getApplicationInfo(callingPackage, 0)
                callerLabel = packageManager.getApplicationLabel(info)
                caller = packageManager.getApplicationIcon(info)
            } catch (e: Exception) {
                // An app that cannot be looked up is not named.
            }
        }
        whatText.text = when {
            callerLabel == null -> type
            type == null -> context.getString(R.string.sk_file_dialog_from_format, callerLabel)
            else -> context.getString(R.string.sk_save_what_format, type, callerLabel)
        }
        whatText.isVisible = !whatText.text.isNullOrEmpty()
        callerIcon.setImageDrawable(caller)
        callerIcon.isVisible = caller != null
    }

    // A kind without a name of its own is told by its media type.
    private fun getTypeNames(mimeTypes: List<MimeType>): String {
        if (mimeTypes.isEmpty() || MimeType.ANY in mimeTypes) {
            return context.getString(R.string.sk_file_dialog_all_files)
        }
        val unknown = context.getString(R.string.file_type_name_unknown)
        return mimeTypes.map { mimeType ->
            mimeType.getName("", context).trim().takeIf { it.isNotEmpty() && it != unknown }
                ?: mimeType.value
        }.distinct().joinToString(", ")
    }

    /** The line that heads the list: how much is there, or that it is loading or failed. */
    fun setCount(text: CharSequence?) {
        countText.text = text
    }

    fun applyColors() {
        setBackgroundColor(skColor(SkThemeSlot.SAVE_SURROUND))
        val ground = skColor(SkThemeSlot.SAVE_GROUND)
        val frameWidth = dp(3f)
        panel.background = box(ground, skColor(SkThemeSlot.SAVE_FRAME), frameWidth, 24f)
        panel.setPadding(frameWidth, frameWidth, frameWidth, frameWidth)
        appBarLayout.setBackgroundColor(ground)
        // A menu or card in the old colours is not worth keeping.
        closeOverlay()
        whereText.setTextColor(skColor(SkThemeSlot.SAVE_TITLE))
        updateTools()
        search.applyColors()

        val modeColor = skColor(modeIconSlot)
        headIcon.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ground)
            setStroke(dp(2.5f), modeColor)
        }
        headIcon.imageTintList = ColorStateList.valueOf(modeColor)
        titleText.setTextColor(skColor(SkThemeSlot.SAVE_TITLE))
        whatText.setTextColor(skColor(SkThemeSlot.SAVE_INFO))
        val divider = skColor(SkThemeSlot.SAVE_DIVIDER)
        headDivider.setBackgroundColor(divider)
        listDivider.setBackgroundColor(divider)

        val boxFrame = skColor(SkThemeSlot.SAVE_BOX_FRAME)
        val directory = skColor(SkThemeSlot.SAVE_ICON_DIRECTORY)
        breadcrumbRow.background = box(ground, boxFrame, dp(1.25f), 14f)
        breadcrumbIcon.imageTintList = ColorStateList.valueOf(directory)
        contentLayout.background = box(ground, boxFrame, dp(1.25f), 16f)
        // Drawn again over the rows, which would otherwise cover it at the sides.
        contentLayout.foreground =
            box(android.graphics.Color.TRANSPARENT, boxFrame, dp(1.25f), 16f)
        countText.setTextColor(skColor(SkThemeSlot.SAVE_INFO))
        newDirectoryPill.applySkPill()
        newDirectoryPill.setPadding(dp(12f), dp(6f), dp(14f), dp(6f))
        newDirectoryPill.applySkRowIcon(R.drawable.sk_ic_directory_new, directory)
        updateMarkAll()
        adapter.notifyDataSetChanged()
        recyclerView.recycledViewPool.clear()
        grip.invalidate()

        if (isSaving) {
            applyNameColors()
        }

        cancelPill.applySkPill()
        cancelPill.applySkRowIcon(
            R.drawable.close_icon_white_24dp, skColor(SkThemeSlot.PILL_TEXT)
        )
        mainPill.applySkPill(main = true)
        mainPill.applySkRowIcon(modeIconRes, modeColor)
    }

    private fun applyNameColors() {
        val name = skColor(SkThemeSlot.SAVE_ICON_NAME)
        nameLabel.setTextColor(skColor(SkThemeSlot.SAVE_LABEL))
        nameLabel.applySkRowIcon(R.drawable.sk_ic_edit, name)
        nameIcon.imageTintList = ColorStateList.valueOf(name)
        nameEdit.setTextColor(skColor(SkThemeSlot.SAVE_FIELD_TEXT))
        nameEdit.applySkFontOnly(SkThemeSlot.SAVE_FIELD_TEXT)
        applyNameFrame()
    }

    // The field is heavier while it is written in.
    private fun applyNameFrame() {
        nameBox.background = box(
            skColor(SkThemeSlot.SAVE_GROUND), skColor(SkThemeSlot.SAVE_FIELD_FRAME),
            dp(if (nameEdit.isFocused) 2f else 1.25f), 14f
        )
    }

    private fun box(ground: Int, frame: Int, width: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * density
            setColor(ground)
            setStroke(maxOf(1, width), frame)
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        post { updateRoom() }
    }

    // With the keyboard open, or on a low screen, the list keeps its room: first the head and
    // the storage bar step aside, then the tools of the list. While a search is typed there, the
    // path, the filters and the foot step aside too, so that what is found can be seen; they are
    // back as soon as the keyboard is closed.
    private var wasFiltering = false

    // While the filters are open, below the height of the fully unfolded screen, the head, the
    // path and the storage bar step aside for the list (白い熊, 2026-12-31).
    private fun isFiltering(): Boolean =
        search.isVisible && filters.isVisible && filters.isOpen && openPanel == null &&
            (height - paddingTop - paddingBottom) / density < 1100

    private fun updateRoom() {
        if (height == 0) {
            return
        }
        val room = (height - paddingTop - paddingBottom) / density
        val isLow = room < 560
        val isFiltering = isFiltering()
        wasFiltering = isFiltering
        val isHeadShown = !isLow && !isFiltering
        head.isVisible = isHeadShown
        headDivider.isVisible = isHeadShown
        storageBar.updateLayoutParams { height = if (isHeadShown) WRAP_CONTENT else 0 }
        // The line with the search field stays while it is written in.
        val isVeryLow = room < 330 && !(search.isVisible && search.isTyping)
        appBarLayout.isVisible = !isVeryLow
        nameLabel.isVisible = !isVeryLow
        val isTypingSearch = isLow && isKeyboardOpen && search.isVisible && search.isTyping
        breadcrumbRow.isVisible = !isTypingSearch && !isFiltering
        filters.updateLayoutParams { height = if (isTypingSearch) 0 else WRAP_CONTENT }
        foot.isVisible = !isTypingSearch
    }

    /**
     * The pills of the foot in one line at the right. Where they are too wide for one — "Use this
     * directory" in Japanese on the folded screen — they stand under each other, the main one
     * last.
     */
    private inner class PillRow(context: Context) : LinearLayout(context) {
        init {
            gravity = Gravity.END
            isBaselineAligned = false
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val gap = dp(12f)
            var needed = gap * (childCount - 1)
            for (index in 0..<childCount) {
                val child = getChildAt(index)
                child.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
                needed += child.measuredWidth
            }
            val isStacked = needed > MeasureSpec.getSize(widthMeasureSpec)
            val newOrientation = if (isStacked) VERTICAL else HORIZONTAL
            if (orientation != newOrientation) {
                orientation = newOrientation
            }
            for (index in 0..<childCount) {
                (getChildAt(index).layoutParams as LayoutParams).apply {
                    height = if (isStacked) WRAP_CONTENT else MATCH_PARENT
                    marginStart = if (isStacked || index == 0) 0 else gap
                    topMargin = if (isStacked && index > 0) dp(8f) else 0
                    // The child was measured above, and a margin set after that is not resolved
                    // by itself: the pills would touch.
                    resolveLayoutDirection(layoutDirection)
                }
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    companion object {
        private const val LIST_HEAD_DP = 48f
    }
}
