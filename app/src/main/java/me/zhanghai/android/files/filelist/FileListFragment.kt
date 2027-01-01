/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Parcelable
import android.text.TextUtils
import android.view.GestureDetector
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.view.GravityCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updatePaddingRelative
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.io.IOException
import java8.nio.file.NoSuchFileException
import java8.nio.file.Path
import java8.nio.file.Paths
import kotlin.math.roundToInt
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import me.zhanghai.android.files.skui.SkFilterHead
import me.zhanghai.android.files.skui.SkFilterModel
import me.zhanghai.android.files.skui.SkSearchFilters
import me.zhanghai.android.files.skui.SkTagQuery
import me.zhanghai.android.files.skui.SkTagsDialog
import me.zhanghai.android.files.skui.SkTagReportDialog
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.app.clipboardManager
import me.zhanghai.android.files.compat.checkSelfPermissionCompat
import me.zhanghai.android.files.compat.setGroupDividerEnabledCompat
import me.zhanghai.android.files.databinding.FileListFragmentAppBarIncludeBinding
import me.zhanghai.android.files.databinding.FileListFragmentBinding
import me.zhanghai.android.files.databinding.FileListFragmentBottomBarIncludeBinding
import me.zhanghai.android.files.databinding.FileListFragmentContentIncludeBinding
import me.zhanghai.android.files.databinding.FileListFragmentIncludeBinding
import me.zhanghai.android.files.databinding.FileListFragmentSpeedDialIncludeBinding
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.asMimeTypeOrNull
import me.zhanghai.android.files.file.extension
import me.zhanghai.android.files.file.fileProviderUri
import me.zhanghai.android.files.file.isApk
import me.zhanghai.android.files.file.loadFileItem
import me.zhanghai.android.files.file.isAudio
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.file.isApksLike
import me.zhanghai.android.files.file.isXapk
import me.zhanghai.android.files.filejob.FileJobService
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import me.zhanghai.android.files.fileproperties.FilePropertiesDialogFragment
import me.zhanghai.android.files.navigation.BookmarkDirectories
import me.zhanghai.android.files.navigation.BookmarkDirectory
import me.zhanghai.android.files.navigation.NavigationFragment
import me.zhanghai.android.files.navigation.NavigationRootMapLiveData
import me.zhanghai.android.files.provider.archive.createArchiveRootPath
import me.zhanghai.android.files.provider.apps.AppsFileSystemProvider
import me.zhanghai.android.files.provider.apps.appsPackageName
import me.zhanghai.android.files.provider.apps.isAppsPath
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.provider.gocryptfs.isGocryptfsPath
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.skui.SkGridStyleSheet
import me.zhanghai.android.files.skui.SkApkRoute
import me.zhanghai.android.files.skui.SkMaterialAlertDialogBuilder
import me.zhanghai.android.files.skui.SkOpenWith
import me.zhanghai.android.files.skui.SkOpenWithDialog
import me.zhanghai.android.files.skui.SkSeparatorDecoration
import me.zhanghai.android.files.skui.SkSeparators
import me.zhanghai.android.files.skui.SkShareDialog
import me.zhanghai.android.files.skui.SkShotShare
import me.zhanghai.android.files.skui.SkAction
import me.zhanghai.android.files.skui.SkIconRole
import me.zhanghai.android.files.skui.SkQuickArrange
import me.zhanghai.android.files.skui.SkQuickBar
import me.zhanghai.android.files.skui.SkQuickPlace
import me.zhanghai.android.files.skui.SkQuickTarget
import me.zhanghai.android.files.skui.SkQuickTargetEditor
import me.zhanghai.android.files.skui.SkQuickTargets
import me.zhanghai.android.files.skui.showActions
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.SkTabBar
import me.zhanghai.android.files.skui.SkTooltip
import me.zhanghai.android.files.skui.SkUi
import me.zhanghai.android.files.skui.SkUiActivity
import me.zhanghai.android.files.skui.applySkChrome
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.skui.skEffectiveGridStyle
import me.zhanghai.android.files.terminal.Terminal
import me.zhanghai.android.files.ui.AppBarLayoutExpandHackListener
import me.zhanghai.android.files.ui.CoordinatorAppBarLayout
import me.zhanghai.android.files.ui.DrawerLayoutOnBackPressedCallback
import me.zhanghai.android.files.ui.FixQueryChangeSearchView
import me.zhanghai.android.files.ui.OverlayToolbarActionMode
import me.zhanghai.android.files.ui.PersistentBarLayout
import me.zhanghai.android.files.ui.PersistentBarLayoutToolbarActionMode
import me.zhanghai.android.files.ui.PersistentDrawerLayout
import me.zhanghai.android.files.ui.ScrollingViewOnApplyWindowInsetsListener
import me.zhanghai.android.files.ui.SpeedDialViewOnBackPressedCallback
import me.zhanghai.android.files.ui.ThemedFastScroller
import me.zhanghai.android.files.ui.ThemedSpeedDialView
import me.zhanghai.android.files.ui.ToolbarActionMode
import me.zhanghai.android.files.util.DebouncedRunnable
import me.zhanghai.android.files.util.Failure
import me.zhanghai.android.files.util.Loading
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.Stateful
import me.zhanghai.android.files.util.Success
import me.zhanghai.android.files.util.addOnBackPressedCallback
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.asFileName
import me.zhanghai.android.files.util.asFileNameOrNull
import me.zhanghai.android.files.util.checkSelfPermission
import me.zhanghai.android.files.util.copyText
import me.zhanghai.android.files.util.create
import me.zhanghai.android.files.util.createInstallPackageIntent
import me.zhanghai.android.files.util.createIntent
import me.zhanghai.android.files.util.createSkAllFilesAccessIntent
import me.zhanghai.android.files.util.createSendStreamIntent
import me.zhanghai.android.files.util.createViewIntent
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.extraPathList
import me.zhanghai.android.files.util.fadeToVisibilityUnsafe
import me.zhanghai.android.files.util.getDimensionDp
import me.zhanghai.android.files.util.getParcelableSafe
import me.zhanghai.android.files.util.getQuantityString
import me.zhanghai.android.files.util.hasSw600Dp
import me.zhanghai.android.files.util.isOrientationLandscape
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.setOnEditorConfirmActionListener
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.startActivitySafe
import me.zhanghai.android.files.util.supportsExternalStorageManager
import me.zhanghai.android.files.util.takeIfNotEmpty
import me.zhanghai.android.files.util.valueCompat
import me.zhanghai.android.files.util.viewModels
import me.zhanghai.android.files.util.withChooser
import me.zhanghai.android.files.viewer.audio.AudioPlayerDialogFragment
import me.zhanghai.android.files.viewer.image.ImageViewerActivity
import kotlin.math.abs
import kotlin.math.roundToInt

class FileListFragment : Fragment(), BreadcrumbLayout.Listener, FileListAdapter.Listener,
    ConfirmReplaceFileDialogFragment.Listener, OpenApkDialogFragment.Listener,
    ConfirmDeleteFilesDialogFragment.Listener, CreateArchiveDialogFragment.Listener,
    RenameFileDialogFragment.Listener, CreateFileDialogFragment.Listener,
    CreateDirectoryDialogFragment.Listener, NavigateToPathDialogFragment.Listener,
    NavigationFragment.Listener, ShowRequestAllFilesAccessRationaleDialogFragment.Listener,
    ShowRequestNotificationPermissionRationaleDialogFragment.Listener,
    ShowRequestNotificationPermissionInSettingsRationaleDialogFragment.Listener,
    ShowRequestStoragePermissionRationaleDialogFragment.Listener,
    ShowRequestStoragePermissionInSettingsRationaleDialogFragment.Listener {
    private val requestAllFilesAccessLauncher = registerForActivityResult(
        RequestAllFilesAccessContract(), this::onRequestAllFilesAccessResult
    )
    // 白い熊 fork: the disk-usage screen; a path it hands back opens in a new tab.
    private val skDiskUsageLauncher = registerForActivityResult(
        me.zhanghai.android.files.diskusage.SkDiskUsageActivity.Contract()
    ) { path ->
        if (path != null) {
            val target = java8.nio.file.Paths.get(path)
            val activity = activity as? FileListActivity
            if (activity != null) activity.openInNewTab(target) else navigateTo(target)
        }
    }
    private val requestStoragePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(), this::onRequestStoragePermissionResult
    )
    private val requestStoragePermissionInSettingsLauncher = registerForActivityResult(
        RequestPermissionInSettingsContract(android.Manifest.permission.WRITE_EXTERNAL_STORAGE),
        this::onRequestStoragePermissionInSettingsResult
    )
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(), this::onRequestNotificationPermissionResult
    )
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private val requestNotificationPermissionInSettingsLauncher = registerForActivityResult(
        RequestPermissionInSettingsContract(android.Manifest.permission.POST_NOTIFICATIONS),
        this::onRequestNotificationPermissionInSettingsResult
    )

    private val args by args<Args>()
    private val argsPath by lazy { args.intent.extraPath }

    private val viewModel by viewModels { { FileListViewModel() } }

    val currentPathLiveData: LiveData<Path>
        get() = viewModel.currentPathLiveData

    // The last visited path, saved in the instance state so that each tab can restore its
    // location after process death (the view model trail itself isn't saved yet).
    private var savedPath: Path? = null

    // 白い熊 fork: the SkUi.generation our styling was last applied for.
    private var appliedSkUiGeneration = -1L

    // 白い熊 fork: separator lines between files (global + per-directory, per view).
    private val skSeparatorDecoration = SkSeparatorDecoration()

    // 白い熊 fork: the listing view is per-directory, driven by viewModel.viewTypeLiveData
    // (a per-path MediatorLiveData that recomputes whenever this tab changes directory).
    // That mediator only computes its value once active (view lifecycle STARTED), and
    // applySkUi()/menu prepare can read it earlier (onActivityCreated during a tab
    // commitNow, or a posted populateOptionsMenu after restore), so fall back to the
    // global default until the live data delivers — onViewTypeChanged() then re-applies
    // the real per-directory value.
    private val effectiveViewType: FileViewType
        get() = viewModel.viewTypeLiveData.value
            ?: Settings.FILE_LIST_VIEW_TYPE.valueCompat

    private lateinit var binding: Binding

    private lateinit var navigationFragment: NavigationFragment

    private lateinit var menuBinding: MenuBinding

    private lateinit var overlayActionMode: ToolbarActionMode

    private lateinit var bottomActionMode: ToolbarActionMode

    private lateinit var layoutManager: GridLayoutManager

    private lateinit var adapter: FileListAdapter

    // 白い熊 fork: the tree is walked once and filtered in memory (SkSearchSession), so the
    // search no longer has to wait a whole second after the last key.
    private val debouncedSearchRunnable = DebouncedRunnable(Handler(Looper.getMainLooper()), 300) {
        if (!isResumed || !viewModel.isSearchViewExpanded) {
            return@DebouncedRunnable
        }
        val query = viewModel.searchViewQuery
        if (skSaveDialog != null) {
            skSearchInDialog(query)
            return@DebouncedRunnable
        }
        if (query.isEmpty()) {
            return@DebouncedRunnable
        }
        viewModel.search(query)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        savedPath = savedInstanceState?.getParcelableSafe<Parcelable>(STATE_SAVED_PATH) as Path?
        // 白い熊 fork: the file dialog has a line of tools of its own (SkSaveDialog).
        setHasOptionsMenu(skFileDialogMode == null)
        // 白い熊 fork: the saved disk-usage scan gives the directories their sizes.
        me.zhanghai.android.files.diskusage.SkDiskUsageStore.warmUp()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        savedPath?.let { outState.putParcelable(STATE_SAVED_PATH, it as Parcelable) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = Binding.inflate(inflater, container, false)
        skSaveDialog = skFileDialogMode?.let { createSkSaveDialog(it) }
        return skSaveDialog ?: binding.root
    }

    // 白い熊 fork: saving a file, opening one and choosing a directory are a dialog of almost page
    // size that stands around the file list (SkSaveDialog); null everywhere else.
    private var skSaveDialog: SkSaveDialog? = null

    private val skFileDialogMode: PickOptions.Mode?
        get() = when (args.intent.action) {
            Intent.ACTION_CREATE_DOCUMENT -> PickOptions.Mode.CREATE_FILE
            Intent.ACTION_GET_CONTENT, Intent.ACTION_OPEN_DOCUMENT -> PickOptions.Mode.OPEN_FILE
            Intent.ACTION_OPEN_DOCUMENT_TREE -> PickOptions.Mode.OPEN_DIRECTORY
            else -> null
        }

    private fun createSkSaveDialog(mode: PickOptions.Mode): SkSaveDialog =
        SkSaveDialog(
            requireContext(), mode, binding.root, binding.appBarLayout, binding.toolbar,
            binding.breadcrumbLayout, binding.skStorageBar, binding.skSearchFilters,
            binding.contentLayout, binding.swipeRefreshLayout, binding.recyclerView,
            listOf(binding.emptyView as TextView, binding.errorText), binding.speedDialView,
            binding.bottomCreateFileNameEdit, SkDialogHost(mode)
        )

    private inner class SkDialogHost(private val mode: PickOptions.Mode) : SkSaveDialog.Host {
        override val currentPath: Path
            get() = viewModel.currentPath

        override fun onOpenDirectory(directory: Path) = navigateTo(directory)

        override fun onOpenPlace(directory: Path) {
            if (directory != viewModel.currentPath) {
                navigateToRoot(directory)
            }
        }

        override fun onTypePath() {
            SkGoToPathDialogFragment.show(viewModel.currentPath, this@FileListFragment)
        }

        override fun onTapFile(file: FileItem) {
            when (mode) {
                PickOptions.Mode.OPEN_FILE -> {
                    val isMarked = file in viewModel.selectedFiles
                    if (!isMarked && viewModel.pickOptions?.allowMultiple != true) {
                        viewModel.clearSelectedFiles()
                    }
                    viewModel.selectFile(file, !isMarked)
                }
                // The name is taken; what it is saved over is asked when it is saved.
                PickOptions.Mode.CREATE_FILE -> setSkSaveFileName(file.name)
                PickOptions.Mode.OPEN_DIRECTORY -> {}
            }
        }

        override fun onMark(files: FileItemSet, isMarked: Boolean) =
            viewModel.selectFiles(files, isMarked)

        override fun onHiddenChanged() {
            viewModel.fileListLiveData.value?.let { onFileListChanged(it) }
        }

        override fun onNewDirectory() = showCreateDirectoryDialog()

        override fun onCancel() = requireActivity().finish()

        override fun onConfirm() {
            when (mode) {
                PickOptions.Mode.CREATE_FILE -> skSaveFile()
                PickOptions.Mode.OPEN_FILE ->
                    viewModel.selectedFiles.takeIf { it.isNotEmpty() }?.let { pickFiles(it) }
                PickOptions.Mode.OPEN_DIRECTORY ->
                    pickPaths(linkedSetOf(viewModel.currentPath))
            }
        }

        override fun onBeginSearch() {
            // Every search begins with the name.
            viewModel.searchViewQuery = ""
            viewModel.skSearchRegex = false
            viewModel.isSearchViewExpanded = true
            skSaveDialog?.showSearch("", false)
        }

        override fun onSearch(query: String, isRegex: Boolean) {
            viewModel.searchViewQuery = query
            isSkDialogRegex = isRegex
            debouncedSearchRunnable()
        }

        override fun onEndSearch() = collapseSearchView()
    }

    // 白い熊 fork: the search of the file dialog. Without a query the directory is shown.
    private var isSkDialogRegex = false

    private fun skSearchInDialog(query: String) {
        if (query.isBlank()) {
            viewModel.stopSearching()
            return
        }
        // Taken over together with the query, so that nothing is searched in between.
        viewModel.skSearch(
            if (isSkDialogRegex || SkTagQuery.divider(query) != null) query else query.trim(),
            isSkDialogRegex
        )
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        // This is also called with a null saved instance state when the fragment is re-attached
        // after a tab switch, so look the child fragment up instead of relying on the saved
        // instance state, lest we add a second NavigationFragment.
        val existingNavigationFragment =
            childFragmentManager.findFragmentById(R.id.navigationFragment) as NavigationFragment?
        if (existingNavigationFragment == null) {
            navigationFragment = NavigationFragment()
            childFragmentManager.commit { add(R.id.navigationFragment, navigationFragment) }
        } else {
            navigationFragment = existingNavigationFragment
        }
        navigationFragment.listener = this
        val activity = requireActivity() as AppCompatActivity
        activity.setTitle(R.string.file_list_title)
        activity.setSupportActionBar(binding.toolbar)
        // 白い熊 fork: long-press on the drawer (hamburger) icon opens the 白い熊 UI page.
        binding.toolbar.post {
            val navigationIcon = binding.toolbar.navigationIcon
            binding.toolbar.children
                .firstOrNull { it is ImageButton && it.drawable === navigationIcon }
                ?.setOnLongClickListener {
                    startActivity(SkUiActivity::class.createIntent())
                    true
                }
        }
        overlayActionMode = OverlayToolbarActionMode(binding.overlayToolbar, binding.toolbar)
        bottomActionMode = PersistentBarLayoutToolbarActionMode(
            binding.persistentBarLayout, binding.bottomBarLayout, binding.bottomToolbar
        )
        val contentLayoutInitialPaddingBottom = binding.contentLayout.paddingBottom
        binding.appBarLayout.addOnOffsetChangedListener { _, verticalOffset ->
            binding.contentLayout.updatePaddingRelative(
                bottom = contentLayoutInitialPaddingBottom +
                    binding.appBarLayout.totalScrollRange + verticalOffset
            )
        }
        binding.appBarLayout.syncBackgroundColorTo(binding.overlayToolbar)
        binding.breadcrumbLayout.setListener(this)
        if (!(activity.hasSw600Dp && activity.isOrientationLandscape)) {
            binding.swipeRefreshLayout.setProgressViewEndTarget(
                true, binding.swipeRefreshLayout.progressViewEndOffset
            )
        }
        binding.swipeRefreshLayout.setOnRefreshListener { this.refresh() }
        layoutManager = GridLayoutManager(activity, 1)
        // 白い熊 fork: the heading of a group of search results takes a whole row.
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int =
                if (adapter.skIsGroupHeading(position)) layoutManager.spanCount else 1
        }
        adapter = FileListAdapter(this)
        val dialog = skSaveDialog
        if (dialog != null) {
            // 白い熊 fork: the file dialog has a list of its own (SkFileDialogList.kt).
            layoutManager = dialog.layoutManager
            viewModel.skCountsAllTags = true
        } else {
            binding.recyclerView.layoutManager = layoutManager
            binding.recyclerView.adapter = adapter
            // 白い熊 fork: configurable separator lines between files.
            binding.recyclerView.addItemDecoration(skSeparatorDecoration)
            val fastScroller = ThemedFastScroller.create(binding.recyclerView)
            binding.recyclerView.setOnApplyWindowInsetsListener(
                ScrollingViewOnApplyWindowInsetsListener(binding.recyclerView, fastScroller)
            )
        }
        // 白い熊 fork: horizontal swipes in the directory body switch to the adjacent tab,
        // wrapping around at both ends.
        binding.recyclerView.addOnItemTouchListener(object :
            RecyclerView.SimpleOnItemTouchListener() {
            private val gestureDetector = GestureDetector(
                requireContext(),
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onFling(
                        e1: MotionEvent?,
                        e2: MotionEvent,
                        velocityX: Float,
                        velocityY: Float
                    ): Boolean {
                        e1 ?: return false
                        val deltaX = e2.x - e1.x
                        val minDistance = 64 * resources.displayMetrics.density
                        if (abs(velocityX) > 2 * abs(velocityY) && abs(deltaX) > minDistance) {
                            (activity as? FileListActivity)
                                ?.selectAdjacentTab(if (deltaX < 0) 1 else -1)
                            return true
                        }
                        return false
                    }
                }
            )

            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                gestureDetector.onTouchEvent(e)
                return false
            }
        })
        binding.speedDialView.inflate(R.menu.file_list_speed_dial)
        binding.speedDialView.setOnActionSelectedListener {
            when (it.id) {
                R.id.action_create_file -> showCreateFileDialog()
                R.id.action_create_directory -> showCreateDirectoryDialog()
            }
            // Returning false causes the speed dial to close without animation.
            //return false
            binding.speedDialView.close()
            true
        }

        val viewLifecycleOwner = viewLifecycleOwner
        addOnBackPressedCallback(
            object : OnBackPressedCallback(false) {
                override fun handleOnBackPressed() {
                    viewModel.navigateUp()
                }
            }
                .also { callback ->
                    viewModel.breadcrumbLiveData.observe(viewLifecycleOwner) {
                        callback.isEnabled = viewModel.canNavigateUpBreadcrumb
                    }
                }
        )
        addOnBackPressedCallback(overlayActionMode.onBackPressedCallback)
        addOnBackPressedCallback(SpeedDialViewOnBackPressedCallback(binding.speedDialView))
        binding.drawerLayout?.let {
            addOnBackPressedCallback(DrawerLayoutOnBackPressedCallback(it))
        }
        // 白い熊 fork: Back closes the file dialog, and what is open in it first.
        skSaveDialog?.let { dialog ->
            addOnBackPressedCallback(object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!dialog.closeOverlay()) {
                        requireActivity().finish()
                    }
                }
            })
        }
        // 白い熊 fork: no swipe-to-open for the drawer (it conflicts with the tab-switch
        // swipe); the drawer opens only from the top-left icon. While open, it unlocks so
        // that the scrim tap and swipe-to-close still work.
        binding.drawerLayout?.let { drawerLayout ->
            drawerLayout.setDrawerLockMode(
                DrawerLayout.LOCK_MODE_LOCKED_CLOSED, GravityCompat.START
            )
            drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
                override fun onDrawerOpened(drawerView: View) {
                    drawerLayout.setDrawerLockMode(
                        DrawerLayout.LOCK_MODE_UNLOCKED, GravityCompat.START
                    )
                }

                override fun onDrawerClosed(drawerView: View) {
                    drawerLayout.setDrawerLockMode(
                        DrawerLayout.LOCK_MODE_LOCKED_CLOSED, GravityCompat.START
                    )
                }
            })
        }

        if (!viewModel.hasTrail) {
            var path = argsPath
            val intent = args.intent
            var pickOptions: PickOptions? = null
            when (val action = intent.action) {
                Intent.ACTION_GET_CONTENT, Intent.ACTION_OPEN_DOCUMENT,
                Intent.ACTION_CREATE_DOCUMENT -> {
                    val mode = if (action == Intent.ACTION_CREATE_DOCUMENT) {
                        PickOptions.Mode.CREATE_FILE
                    } else {
                        PickOptions.Mode.OPEN_FILE
                    }
                    val mimeType = intent.type?.asMimeTypeOrNull() ?: MimeType.ANY
                    val fileName = if (mode == PickOptions.Mode.CREATE_FILE) {
                        intent.getStringExtra(Intent.EXTRA_TITLE)?.asFileNameOrNull()?.value
                            ?: mimeType.extension?.let { "file.$it" } ?: "file"
                    } else {
                        null
                    }
                    val readOnly = action == Intent.ACTION_GET_CONTENT
                    val extraMimeTypes = if (mode == PickOptions.Mode.OPEN_FILE) {
                        intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)
                            ?.mapNotNull { it.asMimeTypeOrNull() }?.takeIfNotEmpty()
                    } else {
                        null
                    }
                    val mimeTypes = extraMimeTypes ?: listOf(mimeType)
                    val localOnly = intent.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false)
                    val allowMultiple = mode != PickOptions.Mode.CREATE_FILE &&
                        intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
                    pickOptions =
                        PickOptions(mode, fileName, readOnly, mimeTypes, localOnly, allowMultiple)
                }
                Intent.ACTION_OPEN_DOCUMENT_TREE -> {
                    val localOnly = intent.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false)
                    pickOptions = PickOptions(
                        PickOptions.Mode.OPEN_DIRECTORY, null, false, emptyList(), localOnly, false
                    )
                }
                ACTION_VIEW_DOWNLOADS ->
                    path = Paths.get(
                        Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                        ).path
                    )
                else ->
                    if (path != null) {
                        val mimeType = intent.type?.asMimeTypeOrNull()
                        if (mimeType != null && path.isArchiveFile(mimeType)) {
                            path = path.createArchiveRootPath()
                        }
                    }
            }
            // Restore the last visited path after process death.
            savedPath?.let { path = it }
            if (path == null) {
                // 白い熊 fork: the file dialog begins where it was used last.
                path = skFileDialogMode?.let { SkFileDialogPrefs.used().firstOrNull() }
                    ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
            }
            viewModel.resetTo(path)
            if (pickOptions != null) {
                viewModel.pickOptions = pickOptions
            }
        }
        viewModel.currentPathLiveData.observe(viewLifecycleOwner) {
            // 白い熊 fork: a file marked in the "Open file" dialog is one that is seen: marks do
            // not follow into another directory. (The same path comes again after a rotation.)
            if (skFileDialogMode == PickOptions.Mode.OPEN_FILE && savedPath != null
                && savedPath != it) {
                viewModel.clearSelectedFiles()
            }
            savedPath = it
            onCurrentPathChanged(it)
        }
        viewModel.searchViewExpandedLiveData.observe(viewLifecycleOwner) {
            onSearchViewExpandedChanged(it)
        }
        viewModel.breadcrumbLiveData.observe(viewLifecycleOwner) {
            binding.breadcrumbLayout.setData(it)
        }
        viewModel.viewTypeLiveData.observe(viewLifecycleOwner) { onViewTypeChanged(it) }
        // Live data only calls observeForever() on its sources when it is active, so we have to
        // make view type live data active first (so that it can load its initial value) before we
        // register another observer that needs to get the view type.
        if (skSaveDialog != null) {
            // 白い熊 fork: the file dialog has no drawer; its places are in a menu.
            binding.persistentDrawerLayout?.closeDrawer(GravityCompat.START, false)
        } else if (binding.persistentDrawerLayout != null) {
            Settings.FILE_LIST_PERSISTENT_DRAWER_OPEN.observe(viewLifecycleOwner) {
                onPersistentDrawerOpenChanged(it)
            }
        }
        viewModel.sortOptionsLiveData.observe(viewLifecycleOwner) { onSortOptionsChanged(it) }
        viewModel.viewSortPathSpecificLiveData.observe(viewLifecycleOwner) {
            onViewSortPathSpecificChanged(it)
        }
        viewModel.pickOptionsLiveData.observe(viewLifecycleOwner) { onPickOptionsChanged(it) }
        viewModel.selectedFilesLiveData.observe(viewLifecycleOwner) { onSelectedFilesChanged(it) }
        viewModel.pasteStateLiveData.observe(viewLifecycleOwner) { onPasteStateChanged(it) }
        Settings.FILE_NAME_ELLIPSIZE.observe(viewLifecycleOwner) { onFileNameEllipsizeChanged(it) }
        viewModel.fileListLiveData.observe(viewLifecycleOwner) { onFileListChanged(it) }
        setUpSkSearchFilters()
        viewModel.skSearchFacetsLiveData.observe(viewLifecycleOwner) { updateSkSearchChips() }
        skSaveDialog?.let { dialog ->
            viewModel.skAllTagsLiveData.observe(viewLifecycleOwner) { dialog.setAllTags(it) }
            // The screen was turned during a search.
            if (viewModel.isSearchViewExpanded) {
                isSkDialogRegex = viewModel.skSearchRegex
                dialog.showSearch(viewModel.searchViewQuery, isSkDialogRegex)
            }
        }
        Settings.FILE_LIST_SHOW_HIDDEN_FILES.observe(viewLifecycleOwner) {
            onShowHiddenFilesChanged(it)
        }

        applySkUi()
    }

    // 白い熊 fork: apply the skui slot colors and fonts to this screen's chrome.
    private fun applySkUi() {
        appliedSkUiGeneration = SkUi.generation
        // Around the file dialog the window stays see-through.
        if (skSaveDialog == null) {
            requireActivity().window.setBackgroundDrawable(
                ColorDrawable(skColor(SkThemeSlot.BACKGROUND))
            )
        }
        binding.appBarLayout.setBackgroundColor(skColor(SkThemeSlot.TOOLBAR_BACKGROUND))
        binding.toolbar.applySkChrome(
            SkThemeSlot.TOOLBAR_BACKGROUND, SkThemeSlot.TOOLBAR_TITLE,
            SkThemeSlot.TOOLBAR_SUBTITLE, SkThemeSlot.TOOLBAR_ICONS
        )
        binding.overlayToolbar.applySkChrome(
            SkThemeSlot.TOOLBAR_BACKGROUND, SkThemeSlot.TOOLBAR_TITLE, null,
            SkThemeSlot.TOOLBAR_ICONS
        )
        binding.breadcrumbLayout.applySkStyle()
        binding.bottomBarLayout.setBackgroundColor(skColor(SkThemeSlot.BOTTOM_BAR_BACKGROUND))
        binding.bottomToolbar.applySkChrome(
            SkThemeSlot.BOTTOM_BAR_BACKGROUND, SkThemeSlot.BOTTOM_BAR_TEXT, null,
            SkThemeSlot.BOTTOM_BAR_ICONS
        )
        binding.speedDialView.mainFabClosedBackgroundColor = skColor(SkThemeSlot.FAB_BACKGROUND)
        binding.speedDialView.mainFabOpenedBackgroundColor = skColor(SkThemeSlot.FAB_BACKGROUND)
        binding.speedDialView.mainFab.apply {
            backgroundTintList = ColorStateList.valueOf(skColor(SkThemeSlot.FAB_BACKGROUND))
            imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.FAB_ICON))
            // The yellow ring around the otherwise black button.
            foreground = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke(
                    (2 * resources.displayMetrics.density).toInt(),
                    skColor(SkThemeSlot.FAB_ICON)
                )
            }
        }
        binding.speedDialView.applySkStyle()
        view?.findViewById<View>(R.id.navigationFragment)
            ?.setBackgroundColor(skColor(SkThemeSlot.DRAWER_BACKGROUND))
        binding.skGridStyleButton.imageTintList =
            ColorStateList.valueOf(skColor(SkThemeSlot.TOOLBAR_ICONS))
        binding.skGridStyleButton.setOnClickListener { showSkGridStyleSheet() }
        binding.skGridStyleButton.isVisible = skSaveDialog == null
        binding.skGocryptfsButton.imageTintList =
            ColorStateList.valueOf(skColor(SkThemeSlot.TOOLBAR_ICONS))
        refreshSkGridStyle()
        updateSkTabStrip()
        skSaveDialog?.applyColors()
    }

    // 白い熊 fork: (re)bind the tab bar (the open directories) between the toolbar and breadcrumbs.
    fun updateSkTabStrip() {
        if (!this::binding.isInitialized) {
            return
        }
        val activity = activity as? FileListActivity
        val items = activity?.skTabItems ?: emptyList()
        binding.skTabBar.isVisible = items.size > 1
        if (activity != null && items.size > 1) {
            binding.skTabBar.setTabs(
                items,
                onSelect = { activity.selectTabById(it) },
                onClose = { activity.closeTabById(it) },
                onNew = { activity.openCurrentPathInNewTab() },
                onReorder = { id, toIndex -> activity.moveTabById(id, toIndex) },
                onMenu = { id, anchor -> activity.showTabMenu(id, anchor) }
            )
        }
    }

    override fun onResume() {
        super.onResume()

        // 白い熊 fork: the quick targets may have been changed on the UI page.
        updateSkQuickBar()

        // 白い熊 fork: a scan may have finished or changed while another screen was shown; the
        // directories' sizes are drawn again.
        if (adapter.itemCount > 0) {
            adapter.notifyItemRangeChanged(0, adapter.itemCount)
        }

        if (!viewModel.isNotificationPermissionRequested) {
            ensureStorageAccess()
        }
        if (!viewModel.isStorageAccessRequested) {
            ensureNotificationPermission()
        }
        // 白い熊 fork: re-apply skui styling after the UI page changed something.
        if (appliedSkUiGeneration != SkUi.generation) {
            applySkUi()
            adapter.notifyDataSetChanged()
            navigationFragment.refreshSkStyle()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)

        menuBinding = MenuBinding.inflate(menu, inflater)
        menuBinding.viewSortItem.subMenu!!.setGroupDividerEnabledCompat(true)
        setUpSearchView()
    }

    private fun setUpSearchView() {
        val searchView = menuBinding.searchItem.actionView as FixQueryChangeSearchView
        // MenuItem.OnActionExpandListener.onMenuItemActionExpand() is called before SearchView
        // resets the query.
        searchView.setOnSearchClickListener {
            viewModel.isSearchViewExpanded = true
            searchView.setQuery(viewModel.searchViewQuery, false)
            debouncedSearchRunnable()
        }
        // SearchView.OnCloseListener.onClose() is not always called.
        menuBinding.searchItem.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(item: MenuItem): Boolean = true

            override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                viewModel.isSearchViewExpanded = false
                viewModel.stopSearching()
                return true
            }
        })
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                debouncedSearchRunnable.cancel()
                viewModel.search(query)
                return true
            }

            override fun onQueryTextChange(query: String): Boolean {
                if (searchView.shouldIgnoreQueryChange) {
                    return false
                }
                viewModel.searchViewQuery = query
                debouncedSearchRunnable()
                return false
            }
        })
        setUpSkRegexPill()
        if (viewModel.isSearchViewExpanded) {
            menuBinding.searchItem.expandActionView()
        }
    }

    // 白い熊 fork: ".*" beside the search field — a pill that reads the query as one regular
    // expression. Thick and bold while on, thin while off; never filled.
    private var skRegexPill: TextView? = null

    private fun setUpSkRegexPill() {
        // The search field's own context: the toolbar's, which may not be bound yet here.
        val context = menuBinding.searchItem.actionView?.context ?: requireContext()
        val density = resources.displayMetrics.density
        val pill = TextView(context).apply {
            text = ".*"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            contentDescription = getString(R.string.sk_search_regex)
            setOnClickListener {
                viewModel.skSearchRegex = !viewModel.skSearchRegex
                updateSkRegexPill()
            }
        }
        val holder = FrameLayout(context).apply {
            setPadding((4 * density).toInt(), 0, (4 * density).toInt(), 0)
            addView(
                pill,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }
        menuBinding.menu.findItem(R.id.action_sk_search_regex).actionView = holder
        skRegexPill = pill
        updateSkRegexPill()
    }

    private fun updateSkRegexPill() {
        val pill = skRegexPill ?: return
        val density = resources.displayMetrics.density
        pill.applySkPill(main = viewModel.skSearchRegex)
        pill.setPadding(
            (12 * density).toInt(), (5 * density).toInt(), (12 * density).toInt(),
            (5 * density).toInt()
        )
    }

    // 白い熊 fork: the chips under the search field show what the search found; a tap on
    // one narrows the result to it.
    // The filters of a search, in the house look (SkFilterHead): the screen owns what is
    // on, the head owns the look, the order and the pins.
    private fun setUpSkSearchFilters() {
        val head = binding.skSearchFilters
        head.screen = SkSearchFilters.SCREEN
        head.listener = object : SkFilterHead.Listener {
            override fun onClearAll() {
                viewModel.skClearSearchChips()
            }

            override fun onState(stateId: String?) {
                viewModel.skSetSearchKind(stateId)
            }

            override fun onChip(group: SkFilterModel.Group, chip: SkFilterModel.Chip) {
                viewModel.skToggleSearchChip(chip.id)
            }
        }
        head.attachScrolling(binding.recyclerView)
    }

    private fun updateSkSearchChips() {
        val searchState = viewModel.searchState
        val head = binding.skSearchFilters
        if (!searchState.isSearching) {
            head.isVisible = false
            skSaveDialog?.search?.setError(null)
            return
        }
        val model = SkSearchFilters.model(
            requireContext(), viewModel.skSearchFacetsLiveData.value, searchState.chips
        )
        // 白い熊 fork: the file dialog says it under its search field.
        skSaveDialog?.let {
            it.search.setError(model.error?.toString())
            model.error = null
        }
        head.setModel(model)
        head.isVisible = true
    }

    private fun collapseSearchView() {
        skSaveDialog?.let {
            if (viewModel.isSearchViewExpanded) {
                debouncedSearchRunnable.cancel()
                viewModel.isSearchViewExpanded = false
                viewModel.searchViewQuery = ""
                isSkDialogRegex = false
                viewModel.stopSearching()
                it.hideSearch()
            }
            return
        }
        if (this::menuBinding.isInitialized && menuBinding.searchItem.isActionViewExpanded) {
            menuBinding.searchItem.collapseActionView()
        }
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        super.onPrepareOptionsMenu(menu)

        updateViewSortMenuItems()
        updateNewTabMenuItem()
        updateSelectAllMenuItem()
        updateShowHiddenFilesMenuItem()
        updateSkShowSystemAppsMenuItem()
        // 白い熊 fork: re-skin the toolbar buttons' long-press tooltips (black/yellow);
        // long-press on the overflow (⋮) opens the UI page, like the navigation icon.
        SkTooltip.applyToToolbar(binding.toolbar) {
            startActivity(SkUiActivity::class.createIntent())
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                binding.drawerLayout?.openDrawer(GravityCompat.START)
                if (binding.persistentDrawerLayout != null) {
                    Settings.FILE_LIST_PERSISTENT_DRAWER_OPEN.putValue(
                        !Settings.FILE_LIST_PERSISTENT_DRAWER_OPEN.valueCompat
                    )
                }
                true
            }
            R.id.action_view_list, R.id.action_sk_view_list -> {
                setViewType(FileViewType.LIST)
                true
            }
            R.id.action_view_grid, R.id.action_sk_view_grid -> {
                setViewType(FileViewType.GRID)
                true
            }
            R.id.action_sk_view_compact -> {
                setViewType(FileViewType.COMPACT)
                true
            }
            R.id.action_sk_view_column -> {
                setViewType(FileViewType.COLUMN)
                true
            }
            R.id.action_sk_view_detailed -> {
                setViewType(FileViewType.DETAILED)
                true
            }
            R.id.action_sk_view_wrapped -> {
                setViewType(FileViewType.WRAPPED)
                true
            }
            R.id.action_sort_by_name -> {
                viewModel.setSortBy(By.NAME)
                true
            }
            R.id.action_sort_by_name_literal -> {
                viewModel.setSortBy(By.NAME_LITERAL)
                true
            }
            R.id.action_sort_by_type -> {
                viewModel.setSortBy(By.TYPE)
                true
            }
            R.id.action_sort_by_size -> {
                viewModel.setSortBy(By.SIZE)
                true
            }
            R.id.action_sort_by_last_modified -> {
                viewModel.setSortBy(By.LAST_MODIFIED)
                true
            }
            R.id.action_sort_order_ascending -> {
                viewModel.setSortOrder(
                    if (!menuBinding.sortOrderAscendingItem.isChecked) {
                        Order.ASCENDING
                    } else {
                        Order.DESCENDING
                    }
                )
                true
            }
            R.id.action_sort_directories_first -> {
                viewModel.setSortDirectoriesFirst(!menuBinding.sortDirectoriesFirstItem.isChecked)
                true
            }
            R.id.action_view_sort_path_specific -> {
                viewModel.isViewSortPathSpecific = !menuBinding.viewSortPathSpecificItem.isChecked
                true
            }
            R.id.action_new_tab -> {
                openInNewTab()
                true
            }
            R.id.action_new_task -> {
                newTask()
                true
            }
            R.id.action_navigate_up -> {
                navigateUp()
                true
            }
            R.id.action_navigate_to -> {
                showNavigateToPathDialog()
                true
            }
            R.id.action_refresh -> {
                refresh()
                true
            }
            R.id.action_select_all -> {
                selectAllFiles()
                true
            }
            R.id.action_show_hidden_files -> {
                setShowHiddenFiles(!menuBinding.showHiddenFilesItem.isChecked)
                true
            }
            R.id.action_sk_disk_usage -> {
                openSkDiskUsage(currentPath.toFile().path)
                true
            }
            R.id.action_sk_clean_old_versions -> {
                skCleanOldVersions()
                true
            }
            R.id.action_sk_tag_report -> {
                SkTagReportDialog.show(requireActivity(), currentPath)
                true
            }
            R.id.action_sk_show_system_apps -> {
                AppsFileSystemProvider.showSystemApps = !item.isChecked
                updateSkShowSystemAppsMenuItem()
                viewModel.reload()
                true
            }
            R.id.action_share -> {
                share()
                true
            }
            R.id.action_copy_path -> {
                copyPath()
                true
            }
            R.id.action_open_in_terminal -> {
                openInTerminal()
                true
            }
            R.id.action_add_bookmark -> {
                addBookmark()
                true
            }
            R.id.action_create_shortcut -> {
                createShortcut()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean {
        if (bottomActionMode.isActive) {
            val menu = bottomActionMode.menu
            menu.setQwertyMode(
                KeyCharacterMap.load(event.deviceId).keyboardType != KeyCharacterMap.NUMERIC
            )
            if (menu.performShortcut(keyCode, event, 0)) {
                return true
            }
        }
        if (overlayActionMode.isActive) {
            val menu = overlayActionMode.menu
            menu.setQwertyMode(
                KeyCharacterMap.load(event.deviceId).keyboardType != KeyCharacterMap.NUMERIC
            )
            if (menu.performShortcut(keyCode, event, 0)) {
                return true
            }
        }
        return false
    }

    private fun onPersistentDrawerOpenChanged(open: Boolean) {
        binding.persistentDrawerLayout?.let {
            if (open) {
                it.openDrawer(GravityCompat.START)
            } else {
                it.closeDrawer(GravityCompat.START)
            }
        }
        updateSpanCount()
    }

    private fun onCurrentPathChanged(path: Path) {
        updateSkShowSystemAppsMenuItem()
        updateOverlayToolbar()
        updateBottomToolbar()
        // 白い熊 fork: the new directory may carry its own grid/separator style.
        refreshSkGridStyle()
        updateSkStorageBar()
        if (effectiveViewType == FileViewType.GRID) {
            updateSpanCount()
        }
    }

    private fun onSearchViewExpandedChanged(expanded: Boolean) {
        updateViewSortMenuItems()
    }

    private fun onFileListChanged(stateful: Stateful<List<FileItem>>) {
        // 白い熊 fork: the file dialog counts what it shows, without the hidden files.
        val files = stateful.value?.let { skSaveDialog?.visible(it) ?: it }
        val isSearching = viewModel.searchState.isSearching
        val subtitle = when {
            stateful is Failure -> getString(R.string.error)
            stateful is Loading && !isSearching -> getString(R.string.loading)
            else -> getSubtitle(files!!)
        }
        // 白い熊 fork: in the file dialog the count heads the list itself; of a search the filters
        // tell it.
        skSaveDialog?.setCount(
            if (isSearching && stateful !is Failure) getString(R.string.sk_fd_results) else subtitle
        ) ?: run { binding.toolbar.subtitle = subtitle }
        val hasFiles = !files.isNullOrEmpty()
        binding.swipeRefreshLayout.isRefreshing = stateful is Loading && (hasFiles || isSearching)
        binding.progress.fadeToVisibilityUnsafe(stateful is Loading && !(hasFiles || isSearching))
        binding.errorText.fadeToVisibilityUnsafe(stateful is Failure && !hasFiles)
        val throwable = (stateful as? Failure)?.throwable
        if (throwable != null) {
            throwable.printStackTrace()
            val error = throwable.toString()
            if (hasFiles) {
                showToast(error)
            } else {
                binding.errorText.text = error
            }
        }
        binding.emptyView.fadeToVisibilityUnsafe(stateful is Success && !hasFiles)
        if (files != null) {
            updateAdapterFileList()
        } else {
            // This resets animation as well.
            adapter.clear()
            skSaveDialog?.clearFiles()
        }
        if (stateful is Success) {
            viewModel.pendingState?.let { layoutManager.onRestoreInstanceState(it) }
        }
        updateGocryptfsButton(files)
        // 白い熊 fork: a reload follows every file job in this directory, so the free space is
        // read again here.
        if (stateful is Success) {
            updateSkStorageBar()
        }
    }

    // 白い熊 fork: the storage bar under the path row, for a directory on this device's own file
    // system; hidden for archives, remote paths, document providers and the apps list.
    private fun updateSkStorageBar() {
        val path = currentPath
        val bar = binding.skStorageBar
        bar.showText = true
        bar.setOnClickListener { openSkDiskUsage(path.toFile().path) }
        bar.setSpace(
            if (path.isLinuxPath) {
                me.zhanghai.android.files.diskusage.SkStorageSpace.of(path.toFile().path)
            } else {
                null
            }
        )
    }

    // 白い熊 fork: an unlock (open padlock) button on a gocryptfs cipher dir — a real (linux) path
    // whose listing contains gocryptfs.conf — and a lock (closed padlock) button inside an unlocked
    // volume. Hidden everywhere else.
    private fun updateGocryptfsButton(files: List<FileItem>?) {
        val button = binding.skGocryptfsButton
        when {
            currentPath.isLinuxPath && files?.any { it.name == "gocryptfs.conf" } == true -> {
                button.setImageResource(R.drawable.sk_lock_open_24dp)
                button.setOnClickListener { SkGocryptfsUnlock.prompt(this, currentPath) }
                button.isVisible = true
            }
            currentPath.isGocryptfsPath -> {
                button.setImageResource(R.drawable.lock_icon_white_24dp)
                button.setOnClickListener { SkGocryptfsUnlock.lock(this, currentPath) }
                button.isVisible = true
            }
            else -> button.isVisible = false
        }
    }

    private fun getSubtitle(files: List<FileItem>): String {
        val directoryCount = files.count { it.attributes.isDirectory }
        val fileCount = files.size - directoryCount
        val directoryCountText = if (directoryCount > 0) {
            getQuantityString(
                R.plurals.file_list_subtitle_directory_count_format, directoryCount, directoryCount
            )
        } else {
            null
        }
        val fileCountText = if (fileCount > 0) {
            getQuantityString(
                R.plurals.file_list_subtitle_file_count_format, fileCount, fileCount
            )
        } else {
            null
        }
        return when {
            !directoryCountText.isNullOrEmpty() && !fileCountText.isNullOrEmpty() ->
                (directoryCountText + getString(R.string.file_list_subtitle_separator)
                    + fileCountText)
            !directoryCountText.isNullOrEmpty() -> directoryCountText
            !fileCountText.isNullOrEmpty() -> fileCountText
            else -> getString(R.string.empty)
        }
    }

    private fun onViewTypeChanged(viewType: FileViewType) {
        applyEffectiveViewType()
    }

    // 白い熊 fork: remember the chosen view for the current directory only. The write goes
    // to this path's per-directory setting (FileViewTypeLiveData.putValue), which feeds back
    // through viewModel.viewTypeLiveData → onViewTypeChanged(); applyEffectiveViewType()
    // here makes the change immediate even when that value is unchanged.
    private fun setViewType(viewType: FileViewType) {
        viewModel.viewType = viewType
        applyEffectiveViewType()
    }

    private fun applyEffectiveViewType() {
        refreshSkGridStyle()
        updateSpanCount()
        adapter.viewType = effectiveViewType
        updateViewSortMenuItems()
    }

    // 白い熊 fork: resolve the current directory's grid style (global defaults +
    // per-directory override) for the adapter and the span count, plus the
    // separator decoration for the current view.
    private fun refreshSkGridStyle() {
        val path = if (viewModel.hasTrail) viewModel.currentPath else null
        adapter.skGridStyle = skEffectiveGridStyle(path)
        skSeparatorDecoration.style = if (effectiveViewType == FileViewType.GRID) {
            null
        } else {
            SkSeparators.effective(path, effectiveViewType)
        }
        if (view != null) {
            binding.recyclerView.invalidateItemDecorations()
        }
    }

    private fun showSkGridStyleSheet() {
        if (!viewModel.hasTrail) {
            return
        }
        SkGridStyleSheet(requireActivity(), viewModel.currentPath, effectiveViewType) {
            refreshSkGridStyle()
            updateSpanCount()
            adapter.notifyDataSetChanged()
        }
    }

    private fun updateSpanCount() {
        if (skSaveDialog != null) {
            return
        }
        layoutManager.spanCount = when (effectiveViewType) {
            FileViewType.LIST, FileViewType.COMPACT, FileViewType.COLUMN,
            FileViewType.DETAILED -> 1
            FileViewType.WRAPPED -> 2
            FileViewType.GRID -> {
                var widthDp = resources.configuration.screenWidthDp
                val persistentDrawerLayout = binding.persistentDrawerLayout
                if (persistentDrawerLayout != null &&
                    persistentDrawerLayout.isDrawerOpen(GravityCompat.START)) {
                    widthDp -= getDimensionDp(R.dimen.navigation_max_width).roundToInt()
                }
                // 白い熊 fork: the column count follows the configured image width + padding.
                val style = adapter.skGridStyle
                if (style != null) {
                    val cellWidthDp = (style.imageWidthDp + 2 * style.paddingHDp).coerceAtLeast(48)
                    (widthDp / cellWidthDp).coerceAtLeast(1)
                } else {
                    (widthDp / 180).coerceAtLeast(2)
                }
            }
        }
    }

    private fun onSortOptionsChanged(sortOptions: FileSortOptions) {
        adapter.sortOptions = sortOptions
        updateViewSortMenuItems()
    }

    private fun onViewSortPathSpecificChanged(pathSpecific: Boolean) {
        updateViewSortMenuItems()
    }

    private fun updateViewSortMenuItems() {
        if (!this::menuBinding.isInitialized) {
            return
        }
        val searchViewExpanded = viewModel.isSearchViewExpanded
        menuBinding.menu.findItem(R.id.action_sk_search_regex).isVisible = searchViewExpanded
        updateSkRegexPill()
        if (!searchViewExpanded && this::binding.isInitialized) {
            binding.skSearchFilters.isVisible = false
        }
        menuBinding.viewSortItem.isVisible = !searchViewExpanded
        menuBinding.skViewItem.isVisible = !searchViewExpanded
        if (searchViewExpanded) {
            return
        }
        val viewType = effectiveViewType
        // 白い熊 fork: the view items are radio choices of an exclusive group, and an
        // exclusive item marks itself whatever value it is given — isChecked = false marks
        // it too. So only the item of the current view is touched; the group clears the rest.
        if (viewType == FileViewType.GRID) {
            menuBinding.viewGridItem.isChecked = true
        } else {
            menuBinding.viewListItem.isChecked = true
        }
        when (viewType) {
            FileViewType.LIST -> menuBinding.skViewListItem
            FileViewType.GRID -> menuBinding.skViewGridItem
            FileViewType.COMPACT -> menuBinding.skViewCompactItem
            FileViewType.COLUMN -> menuBinding.skViewColumnItem
            FileViewType.DETAILED -> menuBinding.skViewDetailedItem
            FileViewType.WRAPPED -> menuBinding.skViewWrappedItem
        }.isChecked = true
        val sortOptions = viewModel.sortOptions
        val checkedSortByItem = when (sortOptions.by) {
            By.NAME -> menuBinding.sortByNameItem
            By.NAME_LITERAL -> menuBinding.sortByNameLiteralItem
            By.TYPE -> menuBinding.sortByTypeItem
            By.SIZE -> menuBinding.sortBySizeItem
            By.LAST_MODIFIED -> menuBinding.sortByLastModifiedItem
        }
        checkedSortByItem.isChecked = true
        menuBinding.sortOrderAscendingItem.isChecked = sortOptions.order == Order.ASCENDING
        menuBinding.sortDirectoriesFirstItem.isChecked = sortOptions.isDirectoriesFirst
        menuBinding.viewSortPathSpecificItem.isChecked = viewModel.isViewSortPathSpecific
    }

    private fun navigateUp() {
        collapseSearchView()
        viewModel.navigateUp()
    }

    private fun showNavigateToPathDialog() {
        NavigateToPathDialogFragment.show(currentPath, this)
    }

    private fun newTask() {
        openInNewTask(currentPath)
    }

    private fun openInNewTab() {
        (activity as? FileListActivity)?.openInNewTab(viewModel.currentPath)
    }

    private fun updateNewTabMenuItem() {
        if (!this::menuBinding.isInitialized) {
            return
        }
        menuBinding.newTabItem.isVisible = viewModel.pickOptions == null
    }

    private fun refresh() {
        viewModel.reload()
    }

    private fun setShowHiddenFiles(showHiddenFiles: Boolean) {
        Settings.FILE_LIST_SHOW_HIDDEN_FILES.putValue(showHiddenFiles)
    }

    private fun onShowHiddenFilesChanged(showHiddenFiles: Boolean) {
        updateAdapterFileList()
        updateShowHiddenFilesMenuItem()
        updateSkShowSystemAppsMenuItem()
    }

    private fun updateAdapterFileList() {
        var files = viewModel.fileListStateful.value ?: return
        skSaveDialog?.let {
            it.setFiles(it.visible(files), viewModel.searchState.isSearching)
            return
        }
        if (!Settings.FILE_LIST_SHOW_HIDDEN_FILES.valueCompat) {
            files = files.filterNot { it.isHidden }
        }
        adapter.replaceListAndIsSearching(
            files, viewModel.searchState.isSearching, viewModel.currentPath
        )
    }

    // 白い熊 fork: the switch exists only where it means something - in the list of installed
    // apps.
    private fun updateSkShowSystemAppsMenuItem() {
        if (!this::menuBinding.isInitialized) {
            return
        }
        menuBinding.menu.findItem(R.id.action_sk_show_system_apps)?.apply {
            isVisible = currentPath.isAppsPath
            isChecked = AppsFileSystemProvider.showSystemApps
        }
        menuBinding.menu.findItem(R.id.action_sk_disk_usage)?.isVisible = currentPath.isLinuxPath
        menuBinding.menu.findItem(R.id.action_sk_clean_old_versions)?.isVisible =
            currentPath.isLinuxPath
    }

    // 白い熊 fork: every build in this directory that a newer build of the same app makes
    // redundant, offered for deletion — all ticked, nothing deleted without the Delete pill.
    private fun skCleanOldVersions() {
        val directory = currentPath
        val context = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val oldFiles = withContext(Dispatchers.IO) {
                SkOldVersions.find(context, directory.toFile())
            }
            if (!isAdded || currentPath != directory) {
                return@launch
            }
            if (oldFiles.isEmpty()) {
                showToast(R.string.sk_old_versions_none)
                return@launch
            }
            SkOldVersions.cached = directory.toFile().path to oldFiles
            SkOldVersionsDialogFragment.show(directory.toFile().path, this@FileListFragment)
        }
    }

    private fun updateShowHiddenFilesMenuItem() {
        if (!this::menuBinding.isInitialized) {
            return
        }
        val showHiddenFiles = Settings.FILE_LIST_SHOW_HIDDEN_FILES.valueCompat
        menuBinding.showHiddenFilesItem.isChecked = showHiddenFiles
    }

    private fun share() {
        shareFile(currentPath, MimeType.DIRECTORY)
    }

    private fun copyPath() {
        copyPath(currentPath)
    }

    private fun openInTerminal() {
        val path = currentPath
        if (path.isLinuxPath) {
            Terminal.open(path.toFile().path, requireContext())
        } else {
            // TODO
        }
    }

    override fun navigateTo(path: Path) {
        collapseSearchView()
        val state = layoutManager.onSaveInstanceState()
        viewModel.navigateTo(state!!, path)
    }

    override fun copyPath(path: Path) {
        clipboardManager.copyText(path.toUserFriendlyString(), requireContext())
    }

    override fun openInNewTask(path: Path) {
        val intent = FileListActivity.createViewIntent(path)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        startActivitySafe(intent)
    }

    // 白い熊 fork: breadcrumb long-press → real-path vs SAF access diagnostic.
    override fun showPathDiagnostics(path: Path) {
        val report = SkPathDiagnostics.report(requireContext(), path)
        SkMaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.sk_path_diagnostics_title)
            .setMessage(report)
            .setNeutralButton(android.R.string.copy) { _, _ ->
                clipboardManager.copyText(report, requireContext())
            }
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    override fun openInNewTab(file: FileItem) {
        (activity as? FileListActivity)?.openInNewTab(file.listablePath)
    }

    private fun onPickOptionsChanged(pickOptions: PickOptions?) {
        updateSkQuickBar()
        val title = if (pickOptions == null) {
            getString(R.string.file_list_title)
        } else {
            when (pickOptions.mode) {
                PickOptions.Mode.OPEN_FILE -> getString(R.string.sk_file_dialog_open_title)
                PickOptions.Mode.CREATE_FILE -> getString(R.string.file_list_title_create_file)
                PickOptions.Mode.OPEN_DIRECTORY ->
                    getString(R.string.sk_file_dialog_directory_title)
            }
        }
        requireActivity().title = title
        skSaveDialog?.let {
            if (pickOptions != null) {
                it.setPickOptions(
                    pickOptions, args.intent.getStringExtra(FileListActivity.EXTRA_SK_PURPOSE),
                    requireActivity().callingPackage
                )
            }
        }
        updateSelectAllMenuItem()
        updateOverlayToolbar()
        updateBottomToolbar()
        adapter.pickOptions = pickOptions
    }

    private fun updateSelectAllMenuItem() {
        if (!this::menuBinding.isInitialized) {
            return
        }
        val pickOptions = viewModel.pickOptions
        menuBinding.selectAllItem.isVisible = pickOptions == null || pickOptions.allowMultiple
    }

    private fun pickFiles(files: FileItemSet) {
        pickPaths(files.mapTo(linkedSetOf()) { it.path })
    }

    private fun pickPaths(paths: LinkedHashSet<Path>) {
        // 白い熊 fork: the file dialog begins here the next time.
        SkFileDialogPrefs.addUsed(
            if (viewModel.pickOptions!!.mode == PickOptions.Mode.OPEN_DIRECTORY) {
                paths.first()
            } else {
                paths.first().parent ?: viewModel.currentPath
            }
        )
        val intent = Intent().apply {
            val pickOptions = viewModel.pickOptions!!
            if (paths.size == 1) {
                val path = paths.single()
                data = path.fileProviderUri
                extraPath = path
            } else {
                val mimeTypes = pickOptions.mimeTypes.map { it.value }
                val items = paths.map { ClipData.Item(it.fileProviderUri) }
                clipData = ClipData::class.create(null, mimeTypes, items)
                extraPathList = paths.toList()
            }
            var flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            if (!pickOptions.readOnly) {
                flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            }
            if (pickOptions.mode == PickOptions.Mode.OPEN_DIRECTORY) {
                flags = flags or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            }
            addFlags(flags)
        }
        requireActivity().run {
            setResult(Activity.RESULT_OK, intent)
            finish()
        }
    }

    private fun onSelectedFilesChanged(files: FileItemSet) {
        updateOverlayToolbar()
        adapter.replaceSelectedFiles(files)
        updateSkQuickBar()
        skSaveDialog?.setMarked(files)
    }

    // 白い熊 fork: the selection title carries the total size of the selected files after their
    // number. The size of a directory is not known without walking it, so directories are left
    // out of the sum and a "+" after it says that there is more.
    private fun skSelectionTitle(files: FileItemSet): String {
        val count = getString(R.string.file_list_select_title_format, files.size)
        var size = 0L
        var hasFile = false
        var hasDirectory = false
        for (file in files) {
            val attributes = file.attributes
            if (attributes.isDirectory) {
                hasDirectory = true
            } else {
                hasFile = true
                size += attributes.size()
            }
        }
        if (!hasFile) {
            return count
        }
        val sizeText = size.asFileSize().formatHumanReadable(requireContext())
        return count + " · " + sizeText + if (hasDirectory) "+" else ""
    }

    private fun updateOverlayToolbar() {
        val files = viewModel.selectedFiles
        val pickOptions = viewModel.pickOptions
        // 白い熊 fork: in the "Open file" dialog the marks and the main pill say what is chosen,
        // and the tools of the list stay.
        if (files.isNotEmpty() && pickOptions?.mode != PickOptions.Mode.OPEN_FILE) {
            if (pickOptions != null) {
                overlayActionMode.title = skSelectionTitle(files)
                overlayActionMode.setMenuResource(R.menu.file_list_pick)
                val menu = overlayActionMode.menu
                val isOpen = when (pickOptions.mode) {
                    PickOptions.Mode.OPEN_FILE, PickOptions.Mode.OPEN_DIRECTORY -> true
                    PickOptions.Mode.CREATE_FILE -> false
                }
                menu.findItem(R.id.action_open).isVisible = isOpen
                menu.findItem(R.id.action_create).isVisible = !isOpen
                menu.findItem(R.id.action_select_all).isVisible = pickOptions.allowMultiple
            } else {
                overlayActionMode.title = skSelectionTitle(files)
                overlayActionMode.setMenuResource(R.menu.file_list_select)
                val menu = overlayActionMode.menu
                val isAnyFileReadOnly = files.any { it.path.fileSystem.isReadOnly }
                menu.findItem(R.id.action_cut).isVisible = !isAnyFileReadOnly
                val areAllFilesArchivePaths = files.all { it.path.isArchivePath }
                menu.findItem(R.id.action_copy)
                    .setIcon(
                        if (areAllFilesArchivePaths) {
                            R.drawable.extract_icon_control_normal_24dp
                        } else {
                            R.drawable.copy_icon_control_normal_24dp
                        }
                    )
                    .setTitle(
                        if (areAllFilesArchivePaths) {
                            R.string.file_list_select_action_extract
                        } else {
                            R.string.copy
                        }
                    )
                menu.findItem(R.id.action_delete).isVisible = !isAnyFileReadOnly
                val areAllFilesArchiveFiles = files.all { it.isArchiveFile }
                menu.findItem(R.id.action_extract).isVisible = areAllFilesArchiveFiles
                // 白い熊 fork: packing only marks the files; where the archive goes is chosen
                // afterwards, so a read-only directory here is no obstacle.
                menu.findItem(R.id.action_archive).isVisible = true
            }
        } else if (pickOptions == null && viewModel.pasteState.files.isNotEmpty()) {
            // 白い熊 fork: show the pending paste at the top in the overlay toolbar (in
            // place of the copy/cut icons) rather than in the bottom action-mode bar.
            val pasteState = viewModel.pasteState
            val pasteFiles = pasteState.files
            val areAllFilesArchivePaths = pasteFiles.all { it.path.isArchivePath }
            overlayActionMode.title = getString(
                if (pasteState.archive) {
                    R.string.sk_file_list_paste_archive_title_format
                } else if (pasteState.copy) {
                    if (areAllFilesArchivePaths) {
                        R.string.file_list_paste_extract_title_format
                    } else {
                        R.string.file_list_paste_copy_title_format
                    }
                } else {
                    R.string.file_list_paste_move_title_format
                }, pasteFiles.size
            )
            overlayActionMode.setMenuResource(R.menu.file_list_paste)
            val isCurrentPathReadOnly = viewModel.currentPath.fileSystem.isReadOnly
            overlayActionMode.menu.findItem(R.id.action_paste)
                .setIcon(
                    // 白い熊 fork: a pending pack shows the pack icon.
                    if (pasteState.archive) {
                        R.drawable.sk_archive_icon_control_normal_24dp
                    } else {
                        R.drawable.paste_icon_control_normal_24dp
                    }
                )
                .setTitle(
                    if (pasteState.archive) {
                        R.string.sk_file_list_paste_action_archive_here
                    } else if (areAllFilesArchivePaths) {
                        R.string.file_list_paste_action_extract_here
                    } else {
                        R.string.paste
                    }
                )
                .isEnabled = !isCurrentPathReadOnly
            // 白い熊 fork: long-press the paste icon to cancel the pending paste. Back no longer
            // does this — it navigates the filesystem instead (see the back callback at the end
            // of this method), so the files stay "selected" for paste while you navigate to the
            // destination. The menu-item view is (re)created when the toolbar lays out, so wire
            // the listener from a post once it exists.
            binding.overlayToolbar.post {
                binding.overlayToolbar.findViewById<View>(R.id.action_paste)
                    ?.setOnLongClickListener {
                        viewModel.clearPasteState()
                        true
                    }
            }
        } else {
            if (overlayActionMode.isActive) {
                overlayActionMode.finish()
            }
            return
        }
        if (!overlayActionMode.isActive) {
            binding.appBarLayout.setExpanded(true)
            binding.appBarLayout.addOnOffsetChangedListener(
                AppBarLayoutExpandHackListener(binding.recyclerView)
            )
            overlayActionMode.start(object : ToolbarActionMode.Callback {
                override fun onToolbarActionModeMenuItemClicked(
                    toolbarActionMode: ToolbarActionMode,
                    item: MenuItem
                ): Boolean = onOverlayActionModeMenuItemClicked(item)

                override fun onToolbarActionModeFinished(toolbarActionMode: ToolbarActionMode) {
                    onOverlayActionModeFinished()
                }
            })
        }
        // 白い熊 fork: while a paste is pending, Back navigates the filesystem (navigate-up)
        // rather than cancelling the paste, so the overlay action mode only intercepts Back in
        // the selection state. start() above always enables the callback, so override it here.
        // The pending paste is cancelled by long-pressing the paste icon (see the paste branch).
        overlayActionMode.onBackPressedCallback.isEnabled = viewModel.selectedFiles.isNotEmpty()
    }

    private fun onOverlayActionModeMenuItemClicked(item: MenuItem): Boolean =
        when (item.itemId) {
            R.id.action_open -> {
                pickFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_create -> {
                confirmReplaceFile(viewModel.selectedFiles.single())
                true
            }
            R.id.action_cut -> {
                cutFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_copy -> {
                copyFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_delete -> {
                confirmDeleteFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_extract -> {
                extractFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_archive -> {
                archiveFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_share -> {
                shareFiles(viewModel.selectedFiles)
                true
            }
            R.id.action_sk_tags -> {
                SkTagsDialog.show(requireActivity(), viewModel.selectedFiles.toList()) {
                    viewModel.clearSelectedFiles()
                    skAfterTagsChanged()
                }
                true
            }
            R.id.action_select_all -> {
                selectAllFiles()
                true
            }
            // 白い熊 fork: paste now lives in the overlay toolbar (top) instead of the bottom bar.
            R.id.action_paste -> {
                pasteFiles(currentPath)
                true
            }
            else -> false
        }

    private fun onOverlayActionModeFinished() {
        // 白い熊 fork: the overlay toolbar serves both selection and the pending paste, so
        // dismiss whichever it is currently showing. (When both are empty this is a no-op.)
        if (viewModel.selectedFiles.isNotEmpty()) {
            viewModel.clearSelectedFiles()
        } else if (viewModel.pickOptions == null && viewModel.pasteState.files.isNotEmpty()) {
            viewModel.clearPasteState()
        }
    }

    private fun confirmReplaceFile(file: FileItem) {
        ConfirmReplaceFileDialogFragment.show(file, this)
    }

    override fun replaceFile(file: FileItem) {
        pickFiles(fileItemSetOf(file))
    }

    private fun cutFiles(files: FileItemSet) {
        viewModel.addToPasteState(false, files)
        viewModel.selectFiles(files, false)
    }

    private fun copyFiles(files: FileItemSet) {
        viewModel.addToPasteState(true, files)
        viewModel.selectFiles(files, false)
    }

    private fun confirmDeleteFiles(files: FileItemSet) {
        ConfirmDeleteFilesDialogFragment.show(files, this)
    }

    override fun deleteFiles(files: FileItemSet) {
        FileJobService.delete(makePathListForJob(files), requireContext())
        viewModel.selectFiles(files, false)
    }

    private fun extractFiles(files: FileItemSet) {
        copyFiles(files.mapTo(fileItemSetOf()) { it.createDummyArchiveRoot() })
        viewModel.selectFiles(files, false)
    }

    // 白い熊 fork: packing works like cut and copy — the files wait in the top bar while
    // 白い熊 walks to the directory the archive should go to, and "Pack here" there opens
    // the dialog that names it.
    private fun archiveFiles(files: FileItemSet) {
        viewModel.addToPasteState(true, files, archive = true)
        viewModel.selectFiles(files, false)
    }

    private fun showCreateArchiveDialog(files: FileItemSet) {
        CreateArchiveDialogFragment.show(files, this)
    }

    override fun archive(
        files: FileItemSet,
        name: String,
        format: Int,
        filter: Int,
        password: String?
    ) {
        val archiveFile = viewModel.currentPath.resolve(name)
        FileJobService.archive(
            makePathListForJob(files), archiveFile, format, filter, password, requireContext()
        )
        viewModel.selectFiles(files, false)
        // 白い熊 fork: the pending pack is done with.
        if (viewModel.pasteState.archive) {
            viewModel.clearPasteState()
        }
    }

    private fun shareFiles(files: FileItemSet) {
        shareFiles(files.map { it.path }, files.map { it.mimeType })
        viewModel.selectFiles(files, false)
    }

    private fun selectAllFiles() {
        adapter.selectAllFiles()
    }

    private fun onPasteStateChanged(pasteState: PasteState) {
        // 白い熊 fork: the pending paste is shown in the overlay toolbar (top), not the bottom bar.
        updateOverlayToolbar()
    }

    private fun updateBottomToolbar() {
        // 白い熊 fork: nothing is left in the bottom bar. A pending paste is in the overlay toolbar
        // (see updateOverlayToolbar), and the file dialog has a foot of its own (SkSaveDialog).
        val pickOptions = viewModel.pickOptions
        if (pickOptions?.mode == PickOptions.Mode.CREATE_FILE) {
            initializeSkSaveFileName(pickOptions)
        }
        if (bottomActionMode.isActive) {
            bottomActionMode.finish()
        }
    }

    private fun initializeSkSaveFileName(pickOptions: PickOptions) {
        binding.bottomCreateFileNameEdit.setOnEditorConfirmActionListener { skSaveFile() }
        if (!viewModel.isCreateFileNameEditInitialized) {
            val fileName = pickOptions.fileName!!
            binding.bottomCreateFileNameEdit.setText(fileName)
            binding.bottomCreateFileNameEdit.setSelection(
                0, fileName.asFileName().baseName.length
            )
            binding.bottomCreateFileNameEdit.requestFocus()
            viewModel.isCreateFileNameEditInitialized = true
        }
    }

    // Upstream's "create" action, called from the dialog's Save pill and from the keyboard.
    private fun skSaveFile() {
        val fileName = binding.bottomCreateFileNameEdit.text.toString()
        if (fileName.isEmpty()) {
            showToast(R.string.file_list_create_file_name_error_empty)
        } else if (fileName.asFileNameOrNull() == null) {
            showToast(R.string.file_list_create_file_name_error_invalid)
        } else {
            // 白い熊 fork: the file is looked for on the disk and not in the list, which may hold
            // what a search found, or be still loading.
            val path = viewModel.currentPath.resolve(fileName)
            viewLifecycleOwner.lifecycleScope.launch {
                val file = try {
                    withContext(Dispatchers.IO) { path.loadFileItem() }
                } catch (e: NoSuchFileException) {
                    null
                } catch (e: IOException) {
                    // Whatever else is wrong there: what the list says is the next best.
                    getFileWithName(fileName)
                }
                when {
                    file == null -> pickPaths(linkedSetOf(path))
                    file.attributes.isDirectory -> showToast(R.string.sk_fd_name_is_directory)
                    else -> confirmReplaceFile(file)
                }
            }
        }
    }

    // 白い熊 fork: a tap on a file that is there takes its name.
    private fun setSkSaveFileName(fileName: String) {
        binding.bottomCreateFileNameEdit.setText(fileName)
        binding.bottomCreateFileNameEdit.setSelection(0, fileName.asFileName().baseName.length)
    }

    private fun pasteFiles(targetDirectory: Path) {
        val pasteState = viewModel.pasteState
        // 白い熊 fork: "Pack here" — ask for the archive's name and format. The files stay
        // pending until the dialog is confirmed, so cancelling it loses nothing.
        if (pasteState.archive) {
            showCreateArchiveDialog(pasteState.files)
            return
        }
        if (viewModel.pasteState.copy) {
            FileJobService.copy(
                makePathListForJob(pasteState.files), targetDirectory, requireContext()
            )
        } else {
            FileJobService.move(
                makePathListForJob(pasteState.files), targetDirectory, requireContext()
            )
        }
        viewModel.clearPasteState()
    }

    private fun makePathListForJob(files: FileItemSet): List<Path> =
        files.map { it.path }.sortedBy { it.toUri() }

    private fun onFileNameEllipsizeChanged(fileNameEllipsize: TextUtils.TruncateAt) {
        adapter.nameEllipsize = fileNameEllipsize
    }

    override fun clearSelectedFiles() {
        viewModel.clearSelectedFiles()
    }

    // 白い熊 fork: the heading of a group of search results opens its directory.
    override fun skOpenSearchGroup(directory: Path) {
        navigateTo(directory)
    }

    override fun skEditTags(file: FileItem) {
        SkTagsDialog.show(requireActivity(), listOf(file)) { skAfterTagsChanged() }
    }

    // A search keeps the names it walked: after a rename it has to walk again. A plain
    // listing follows the directory by itself.
    private fun skAfterTagsChanged() {
        if (view != null && viewModel.searchState.isSearching) {
            viewModel.reload()
        }
    }

    override fun selectFile(file: FileItem, selected: Boolean) {
        viewModel.selectFile(file, selected)
    }

    override fun selectFiles(files: FileItemSet, selected: Boolean) {
        viewModel.selectFiles(files, selected)
    }

    override fun openFile(file: FileItem) {
        val pickOptions = viewModel.pickOptions
        if (pickOptions != null) {
            if (file.attributes.isDirectory) {
                navigateTo(file.path)
            } else {
                when (pickOptions.mode) {
                    PickOptions.Mode.OPEN_FILE -> pickFiles(fileItemSetOf(file))
                    PickOptions.Mode.CREATE_FILE -> setSkSaveFileName(file.name)
                    PickOptions.Mode.OPEN_DIRECTORY -> {}
                }
            }
            return
        }
        // 白い熊 fork: an installed app opens its page in the system settings; its package file
        // is what a copy takes, not what a tap opens.
        file.path.appsPackageName?.let { packageName ->
            startActivitySafe(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
            )
            return
        }
        // 白い熊 fork: a package file goes to the VirusTotal scanner first, by SkApkRoute's
        // mode; the lambdas are what each type did before (and still does in INSTALL mode).
        if (file.mimeType.isApk) {
            routePackageFile(file) { openApk(file) }
            return
        }
        if (file.mimeType.isXapk) {
            routePackageFile(file) { openXapk(file) }
            return
        }
        if (file.mimeType.isApksLike) {
            routePackageFile(file) { openFileWithIntent(file, false) }
            return
        }
        if (file.isListable) {
            navigateTo(file.listablePath)
            return
        }
        if (file.mimeType.isAudio) {
            openAudio(file)
            return
        }
        if (file.mimeType.isImage) {
            openImage(file)
            return
        }
        openFileWithIntent(file, false)
    }

    // 白い熊 fork: show images in our own viewer (swipe through the directory, pinch in for the
    // grid) instead of whatever the system resolves image/* to, unless a different default was
    // set through our open-with dialog.
    private fun openImage(file: FileItem) {
        val path = file.path
        if (path.isArchivePath || SkOpenWith.getDefault(file.mimeType) != null) {
            openFileWithIntent(file, false)
            return
        }
        val intent = path.fileProviderUri.createViewIntent(file.mimeType)
            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            .apply {
                extraPath = path
                maybeAddImageViewerActivityExtras(this, path, file.mimeType)
            }
            .setClass(requireContext(), ImageViewerActivity::class.java)
        startActivitySafe(intent)
    }

    // 白い熊 fork: play audio in our built-in mini-player unless a different default was
    // set through our open-with dialog (mirrors how openApk() honors a remembered default).
    private fun openAudio(file: FileItem) {
        if (SkOpenWith.getDefault(file.mimeType) != null) {
            openFileWithIntent(file, false)
            return
        }
        AudioPlayerDialogFragment.show(file.path, this)
    }

    // 白い熊 fork: an XAPK is a ZIP of APKs, so a tap browses it like any other archive - unless
    // a default was remembered in our open-with dialog (a split-APK installer, typically), which
    // then wins and opens it in one tap. Mirrors how openApk() and openAudio() honor a default.
    private fun openXapk(file: FileItem) {
        if (SkOpenWith.getDefault(file.mimeType) != null) {
            openFileWithIntent(file, false)
            return
        }
        if (file.isListable) {
            navigateTo(file.listablePath)
            return
        }
        openFileWithIntent(file, false)
    }

    // 白い熊 fork: SkApkRoute decides what a tap on a package file does — consulted before any
    // remembered open-with default, which [install] (the pre-routing behaviour) still honors.
    // Whenever the scanner does not resolve, this is exactly [install].
    private fun routePackageFile(file: FileItem, install: () -> Unit) {
        when (SkApkRoute.mode) {
            SkApkRoute.Mode.SCAN -> if (!startScan(file)) install()
            SkApkRoute.Mode.INSTALL -> install()
            SkApkRoute.Mode.ASK -> {
                if (!SkApkRoute.isScannerAvailable(requireContext())) {
                    install()
                    return
                }
                SkMaterialAlertDialogBuilder(requireContext())
                    .setTitle(file.name)
                    .setMessage(R.string.sk_apk_route_ask_message)
                    .setPositiveButton(R.string.sk_apk_route_ask_scan) { _, _ ->
                        if (!startScan(file)) install()
                    }
                    .setNegativeButton(R.string.sk_apk_route_ask_install) { _, _ -> install() }
                    .show()
            }
        }
    }

    // 白い熊 fork: send [file] to 応用管理's VirusTotal report screen. False when the scanner
    // does not resolve, so the caller can fall back.
    private fun startScan(file: FileItem): Boolean {
        val intent = SkApkRoute.createScanIntent(requireContext(), file.path, file.mimeType)
            ?: return false
        startActivitySafe(intent)
        return true
    }

    // 白い熊 fork: the file item menu's "Scan with VirusTotal".
    override fun scanFile(file: FileItem) {
        if (!startScan(file)) {
            showToast(R.string.sk_apk_route_scanner_missing)
        }
    }

    private fun openApk(file: FileItem) {
        // 白い熊 fork: a default remembered in our open-with dialog takes precedence
        // over the install/view handling.
        if (SkOpenWith.getDefault(file.mimeType) != null) {
            openFileWithIntent(file, false)
            return
        }
        if (!file.isListable) {
            installApk(file)
            return
        }
        when (Settings.OPEN_APK_DEFAULT_ACTION.valueCompat) {
            OpenApkDefaultAction.INSTALL -> installApk(file)
            OpenApkDefaultAction.VIEW -> viewApk(file)
            OpenApkDefaultAction.ASK -> OpenApkDialogFragment.show(file, this)
        }
    }

    override fun installApk(file: FileItem) {
        val path = file.path
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (!path.isArchivePath) path.fileProviderUri else null
        } else {
            // PackageInstaller only supports file URI before N.
            if (path.isLinuxPath) Uri.fromFile(path.toFile()) else null
        }
        if (uri != null) {
            startActivitySafe(uri.createInstallPackageIntent())
        } else {
            FileJobService.installApk(path, requireContext())
        }
    }

    override fun viewApk(file: FileItem) {
        navigateTo(file.listablePath)
    }

    override fun openFileWith(file: FileItem) {
        openFileWithIntent(file, true)
    }

    private fun openFileWithIntent(file: FileItem, withChooser: Boolean) {
        val path = file.path
        // 白い熊 fork: an APKS opens exactly as before it had a type of its own - as a generic
        // file, so the split-APK installer remembered for that (or the system's pick) opens it.
        // (The same goes for an APKM.)
        val mimeType = if (file.mimeType.isApksLike) MimeType.GENERIC else file.mimeType
        if (path.isArchivePath) {
            FileJobService.open(path, mimeType, withChooser, requireContext())
        } else {
            // 白い熊 fork: our own open-with dialog (app list + set-as-default +
            // open-as-type) instead of the system chooser.
            if (withChooser) {
                SkOpenWithDialog(requireActivity(), path, mimeType)
                return
            }
            // 白い熊 fork: a default remembered in our open-with dialog wins.
            SkOpenWith.getDefault(mimeType)?.let { component ->
                val intent = path.fileProviderUri.createViewIntent(mimeType)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    .apply {
                        extraPath = path
                        maybeAddImageViewerActivityExtras(this, path, mimeType)
                    }
                    .setComponent(component)
                if (intent.resolveActivity(requireContext().packageManager) != null) {
                    startActivitySafe(intent)
                    return
                }
                // The app is gone; forget the default and fall through.
                SkOpenWith.clearDefault(mimeType)
            }
            val intent = path.fileProviderUri.createViewIntent(mimeType)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                .apply {
                    extraPath = path
                    maybeAddImageViewerActivityExtras(this, path, mimeType)
                }
            // 白い熊 fork: where the system would ask which app to use, our own dialog asks
            // instead. A default set there is kept in the fork's preferences; the system's
            // "always" is dropped by the system whenever the set of candidate apps changes.
            if (SkOpenWithDialog.wouldAskSystem(requireActivity(), intent)) {
                SkOpenWithDialog(requireActivity(), path, mimeType)
                return
            }
            startActivitySafe(intent)
        }
    }

    private fun maybeAddImageViewerActivityExtras(intent: Intent, path: Path, mimeType: MimeType) {
        if (!mimeType.isImage) {
            return
        }
        var paths = mutableListOf<Path>()
        // We need the ordered list from our adapter instead of the list from FileListLiveData.
        for (index in 0..<adapter.itemCount) {
            val file = adapter.getItem(index)
            val filePath = file.path
            if (file.mimeType.isImage || filePath == path) {
                paths.add(filePath)
            }
        }
        var position = paths.indexOf(path)
        if (position == -1) {
            return
        }
        // HACK: Don't send too many paths to avoid TransactionTooLargeException.
        if (paths.size > IMAGE_VIEWER_ACTIVITY_PATH_LIST_SIZE_MAX) {
            val start = (position - IMAGE_VIEWER_ACTIVITY_PATH_LIST_SIZE_MAX / 2)
                .coerceIn(0, paths.size - IMAGE_VIEWER_ACTIVITY_PATH_LIST_SIZE_MAX)
            paths = paths.subList(start, start + IMAGE_VIEWER_ACTIVITY_PATH_LIST_SIZE_MAX)
            position -= start
        }
        ImageViewerActivity.putExtras(intent, paths, position)
    }

    override fun cutFile(file: FileItem) {
        cutFiles(fileItemSetOf(file))
    }

    override fun copyFile(file: FileItem) {
        copyFiles(fileItemSetOf(file))
    }

    override fun confirmDeleteFile(file: FileItem) {
        confirmDeleteFiles(fileItemSetOf(file))
    }

    override fun showRenameFileDialog(file: FileItem) {
        RenameFileDialogFragment.show(file, this)
    }

    override fun hasFileWithName(name: String): Boolean = getFileWithName(name) != null

    private fun getFileWithName(name: String): FileItem? {
        val fileListData = viewModel.fileListStateful
        if (fileListData !is Success) {
            return null
        }
        return fileListData.value.find { it.name == name }
    }

    override fun renameFile(file: FileItem, newName: String) {
        FileJobService.rename(file.path, newName, requireContext())
        viewModel.selectFile(file, false)
    }

    override fun extractFile(file: FileItem) {
        copyFile(file.createDummyArchiveRoot())
    }

    override fun showCreateArchiveDialog(file: FileItem) {
        // 白い熊 fork: from a file's own menu too, packing waits for "Pack here".
        archiveFiles(fileItemSetOf(file))
    }

    override fun shareFile(file: FileItem) {
        shareFile(file.path, file.mimeType)
    }

    private fun shareFile(path: Path, mimeType: MimeType) {
        shareFiles(listOf(path), listOf(mimeType))
    }

    private fun shareFiles(paths: List<Path>, mimeTypes: List<MimeType>) {
        val activity = requireActivity()
        // 白い熊 fork: a screenshot of 自由作業盤 is shared as a clean copy, without the link
        // and the text it carries.
        SkShotShare.prepare(activity, paths, mimeTypes) { cleanPaths, cleanMimeTypes ->
            val uris = cleanPaths.map { it.fileProviderUri }
            // 白い熊 fork: our own share dialog (pinned candidates, AutoShare command
            // chooser, one-click Termux script targets) instead of the system sheet.
            val intent = uris.createSendStreamIntent(cleanMimeTypes)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Real filesystem paths for Termux script arguments (local files only). A script
            // of 白い熊's own works on the file itself, not on the clean copy.
            val filePaths = paths.mapNotNull { if (it.isLinuxPath) it.toFile().path else null }
            SkShareDialog(activity, intent, filePaths)
        }
    }

    override fun copyPath(file: FileItem) {
        copyPath(file.path)
    }

    override fun addBookmark(file: FileItem) {
        addBookmark(file.path)
    }

    private fun addBookmark() {
        addBookmark(currentPath)
    }

    private fun addBookmark(path: Path) {
        BookmarkDirectories.add(BookmarkDirectory(null, path))
        showToast(R.string.file_add_bookmark_success)
    }

    override fun createShortcut(file: FileItem) {
        createShortcut(file.path, file.mimeType)
    }

    private fun createShortcut() {
        createShortcut(currentPath, MimeType.DIRECTORY)
    }

    private fun createShortcut(path: Path, mimeType: MimeType) {
        val context = requireContext()
        val isDirectory = mimeType == MimeType.DIRECTORY
        val shortcutInfo = ShortcutInfoCompat.Builder(context, path.toString())
            .setShortLabel(path.name)
            .setIntent(
                if (isDirectory) {
                    FileListActivity.createViewIntent(path)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                } else {
                    OpenFileActivity.createIntent(path, mimeType)
                }
            )
            .setIcon(
                IconCompat.createWithResource(
                    context, if (isDirectory) {
                        R.mipmap.directory_shortcut_icon
                    } else {
                        R.mipmap.file_shortcut_icon
                    }
                )
            )
            .build()
        ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            showToast(R.string.shortcut_created)
        }
    }

    override fun showPropertiesDialog(file: FileItem) {
        FilePropertiesDialogFragment.show(file, this)
    }

    // 白い熊 fork: quick targets (SkQuickTargets) — the quick bar under the toolbar and the
    // block at the top of a file's menu.
    private fun updateSkQuickBar() {
        if (!this::binding.isInitialized) {
            return
        }
        val shown = SkQuickTargets.isBarShown && viewModel.pickOptions == null
        binding.skQuickBar.isVisible = shown
        if (!shown) {
            return
        }
        binding.skQuickBar.bind(
            SkQuickTargets.of(SkQuickPlace.BAR), viewModel.selectedFiles.isNotEmpty(),
            onRun = { runQuickTarget(it, viewModel.selectedFiles.toList()) },
            onLongPress = { target, _ -> showQuickTargetMenu(target, SkQuickPlace.BAR) },
            onAdd = { addQuickTarget(SkQuickPlace.BAR) }
        )
    }

    private fun runQuickTarget(target: SkQuickTarget, files: List<FileItem>) {
        if (files.isEmpty()) {
            return
        }
        if (SkQuickTargets.run(
                requireActivity(), target, files.map { it.path }, files.map { it.mimeType }
            )) {
            viewModel.selectFiles(FileItemSet().apply { addAll(files) }, false)
        }
    }

    // From a file's menu: the whole selection when the file is part of it, else the file.
    override fun runQuickTarget(target: SkQuickTarget, file: FileItem) {
        val selected = viewModel.selectedFiles
        runQuickTarget(
            target, if (file in selected) selected.toList() else listOf(file)
        )
    }

    override fun showQuickTargetMenu(target: SkQuickTarget, place: SkQuickPlace) {
        val activity = requireActivity() as AppCompatActivity
        val actions = listOf(
            SkAction(
                getString(R.string.sk_quick_edit), R.drawable.sk_ic_edit, SkIconRole.WRITE,
                opens = true
            ) { SkQuickTargetEditor(activity, target) { updateSkQuickBar() } },
            SkAction(
                getString(R.string.sk_quick_arrange), R.drawable.drag_handle_icon_white_24dp,
                SkIconRole.VIEW, opens = true
            ) { SkQuickArrange(activity, place, currentPath) { updateSkQuickBar() } },
            SkAction(
                getString(R.string.sk_quick_add_new), R.drawable.add_icon_white_24dp,
                SkIconRole.WRITE, opens = true
            ) { addQuickTarget(place) },
            SkAction(
                getString(
                    if (place == SkQuickPlace.MENU) R.string.sk_quick_remove_from_menu
                    else R.string.sk_quick_remove_from_bar
                ), R.drawable.close_icon_control_normal_24dp, SkIconRole.BLOCK
            ) {
                SkQuickTargets.setIn(place, target.id, false)
                updateSkQuickBar()
            },
            SkAction(
                getString(R.string.sk_quick_delete_title),
                R.drawable.sk_ic_delete, SkIconRole.DELETE, opens = true
            ) {
                SkMaterialAlertDialogBuilder(activity, destructive = true)
                    .setTitle(R.string.sk_quick_delete_title)
                    .setMessage(R.string.sk_quick_delete_message)
                    .setNegativeButton(R.string.delete) { _, _ ->
                        SkQuickTargets.delete(target.id)
                        updateSkQuickBar()
                    }
                    .setPositiveButton(android.R.string.cancel, null)
                    .show()
            }
        )
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(SkQuickTargets.label(activity, target))
            .setNegativeButton(android.R.string.cancel, null)
            .showActions(actions)
    }

    override fun addQuickTarget(place: SkQuickPlace) {
        SkQuickTargetEditor(
            requireActivity() as AppCompatActivity, null, currentPath, place
        ) { updateSkQuickBar() }
    }

    private fun showCreateFileDialog() {
        CreateFileDialogFragment.show(this)
    }

    override fun createFile(name: String) {
        val path = currentPath.resolve(name)
        FileJobService.create(path, false, requireContext())
    }

    private fun showCreateDirectoryDialog() {
        CreateDirectoryDialogFragment.show(this)
    }

    override fun createDirectory(name: String) {
        val path = currentPath.resolve(name)
        FileJobService.create(path, true, requireContext())
    }

    override val currentPath: Path
        get() = viewModel.currentPath

    override fun navigateToRoot(path: Path) {
        collapseSearchView()
        viewModel.resetTo(path)
    }

    override fun navigateToDefaultRoot() {
        navigateToRoot(Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat)
    }

    override fun observeCurrentPath(owner: LifecycleOwner, observer: (Path) -> Unit) {
        viewModel.currentPathLiveData.observe(owner, observer)
    }

    override fun closeNavigationDrawer() {
        binding.drawerLayout?.closeDrawer(GravityCompat.START)
    }

    override fun openSkDiskUsage(path: String) {
        skDiskUsageLauncher.launch(path)
    }

    private fun ensureStorageAccess() {
        if (viewModel.isStorageAccessRequested) {
            return
        }
        if (Environment::class.supportsExternalStorageManager()) {
            // 白い熊 fork: once per start by hand; upstream asked again whenever the list came back,
            // and over the request of another app.
            val activity = requireActivity() as FileListActivity
            if (!Environment.isExternalStorageManager() && activity.skMayAskForAllFiles()) {
                ShowRequestAllFilesAccessRationaleDialogFragment.show(this)
                viewModel.isStorageAccessRequested = true
            }
        } else if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            if (shouldShowRequestPermissionRationale(
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                )) {
                ShowRequestStoragePermissionRationaleDialogFragment.show(this)
            } else {
                requestStoragePermission()
            }
            viewModel.isStorageAccessRequested = true
        }
    }

    override fun onShowRequestAllFilesAccessRationaleResult(shouldRequest: Boolean) {
        if (shouldRequest) {
            requestAllFilesAccess()
        } else {
            viewModel.isStorageAccessRequested = false
            // This isn't an onActivityResult() callback so it's not delivered before calling
            // onResume(), and we need to do this manually.
            ensureNotificationPermission()
        }
    }

    private fun requestAllFilesAccess() {
        try {
            requestAllFilesAccessLauncher.launch(Unit)
        } catch (e: ActivityNotFoundException) {
            viewModel.isStorageAccessRequested = false
            showToast(R.string.activity_not_found)
        }
    }

    private fun onRequestAllFilesAccessResult(isGranted: Boolean) {
        viewModel.isStorageAccessRequested = false
        if (isGranted) {
            refresh()
        }
    }

    override fun onShowRequestStoragePermissionRationaleResult(shouldRequest: Boolean) {
        if (shouldRequest) {
            requestStoragePermission()
        } else {
            viewModel.isStorageAccessRequested = false
        }
    }

    private fun requestStoragePermission() {
        requestStoragePermissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    private fun onRequestStoragePermissionResult(isGranted: Boolean) {
        if (isGranted) {
            viewModel.isStorageAccessRequested = false
            refresh()
        } else if (shouldShowRequestPermissionRationale(
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE
        )) {
            ShowRequestStoragePermissionRationaleDialogFragment.show(this)
        } else {
            ShowRequestStoragePermissionInSettingsRationaleDialogFragment.show(this)
        }
    }

    override fun onShowRequestStoragePermissionInSettingsRationaleResult(shouldRequest: Boolean) {
        if (shouldRequest) {
            requestStoragePermissionInSettings()
        } else {
            viewModel.isStorageAccessRequested = false
        }
    }

    private fun requestStoragePermissionInSettings() {
        requestStoragePermissionInSettingsLauncher.launch(Unit)
    }

    private fun onRequestStoragePermissionInSettingsResult(isGranted: Boolean) {
        viewModel.isStorageAccessRequested = false
        if (isGranted) {
            refresh()
        }
    }

    private fun ensureNotificationPermission() {
        if (viewModel.isNotificationPermissionRequested) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED) {
                if (shouldShowRequestPermissionRationale(
                        android.Manifest.permission.POST_NOTIFICATIONS
                    )) {
                    ShowRequestNotificationPermissionRationaleDialogFragment.show(this)
                } else {
                    requestNotificationPermission()
                }
                viewModel.isNotificationPermissionRequested = true
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onShowRequestNotificationPermissionRationaleResult(shouldRequest: Boolean) {
        if (shouldRequest) {
            requestNotificationPermission()
        } else {
            viewModel.isNotificationPermissionRequested = false
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun requestNotificationPermission() {
        requestNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun onRequestNotificationPermissionResult(isGranted: Boolean) {
        if (isGranted) {
            viewModel.isNotificationPermissionRequested = false
        } else if (shouldShowRequestPermissionRationale(
            android.Manifest.permission.POST_NOTIFICATIONS
        )) {
            ShowRequestNotificationPermissionRationaleDialogFragment.show(this)
        } else {
            ShowRequestNotificationPermissionInSettingsRationaleDialogFragment.show(this)
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onShowRequestNotificationPermissionInSettingsRationaleResult(
        shouldRequest: Boolean
    ) {
        if (shouldRequest) {
            requestNotificationPermissionInSettings()
        } else {
            viewModel.isNotificationPermissionRequested = false
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun requestNotificationPermissionInSettings() {
        requestNotificationPermissionInSettingsLauncher.launch(Unit)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun onRequestNotificationPermissionInSettingsResult(isGranted: Boolean) {
        if (isGranted) {
            viewModel.isNotificationPermissionRequested = false
        }
    }

    companion object {
        private const val ACTION_VIEW_DOWNLOADS =
            "me.zhanghai.android.files.intent.action.VIEW_DOWNLOADS"

        private const val IMAGE_VIEWER_ACTIVITY_PATH_LIST_SIZE_MAX = 1000

        private const val STATE_SAVED_PATH = "savedPath"
    }

    private class RequestAllFilesAccessContract : ActivityResultContract<Unit, Boolean>() {
        @RequiresApi(Build.VERSION_CODES.R)
        override fun createIntent(context: Context, input: Unit): Intent =
            Environment::class.createSkAllFilesAccessIntent()

        @RequiresApi(Build.VERSION_CODES.R)
        override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
            Environment.isExternalStorageManager()
    }

    private class RequestPermissionInSettingsContract(private val permissionName: String)
        : ActivityResultContract<Unit, Boolean>() {
        override fun createIntent(context: Context, input: Unit): Intent =
            Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
            application.checkSelfPermissionCompat(permissionName) ==
                PackageManager.PERMISSION_GRANTED
    }

    @Parcelize
    class Args(val intent: Intent) : ParcelableArgs

    private class Binding private constructor(
        val root: View,
        val drawerLayout: DrawerLayout? = null,
        val persistentDrawerLayout: PersistentDrawerLayout? = null,
        val persistentBarLayout: PersistentBarLayout,
        val appBarLayout: CoordinatorAppBarLayout,
        val toolbar: Toolbar,
        val overlayToolbar: Toolbar,
        val skTabBar: SkTabBar,
        val skQuickBar: SkQuickBar,
        val skSearchFilters: SkFilterHead,
        val breadcrumbLayout: BreadcrumbLayout,
        val skGocryptfsButton: ImageButton,
        val skGridStyleButton: ImageButton,
        val skStorageBar: me.zhanghai.android.files.diskusage.SkStorageBarView,
        val contentLayout: ViewGroup,
        val progress: ProgressBar,
        val errorText: TextView,
        val emptyView: View,
        val swipeRefreshLayout: SwipeRefreshLayout,
        val recyclerView: RecyclerView,
        val bottomBarLayout: ViewGroup,
        val bottomToolbar: Toolbar,
        val bottomCreateFileNameEdit: EditText,
        val speedDialView: ThemedSpeedDialView
    ) {
        companion object {
            fun inflate(
                inflater: LayoutInflater,
                root: ViewGroup?,
                attachToRoot: Boolean
            ): Binding {
                val binding = FileListFragmentBinding.inflate(inflater, root, attachToRoot)
                val bindingRoot = binding.root
                val includeBinding = FileListFragmentIncludeBinding.bind(bindingRoot)
                val appBarBinding = FileListFragmentAppBarIncludeBinding.bind(bindingRoot)
                val contentBinding = FileListFragmentContentIncludeBinding.bind(bindingRoot)
                val bottomBarBinding = FileListFragmentBottomBarIncludeBinding.bind(bindingRoot)
                val speedDialBinding = FileListFragmentSpeedDialIncludeBinding.bind(bindingRoot)
                return Binding(
                    bindingRoot, includeBinding.drawerLayout, includeBinding.persistentDrawerLayout,
                    includeBinding.persistentBarLayout, appBarBinding.appBarLayout,
                    appBarBinding.toolbar, appBarBinding.overlayToolbar,
                    appBarBinding.skTabBar,
                    appBarBinding.skQuickBar,
                    appBarBinding.skSearchFilters,
                    appBarBinding.breadcrumbLayout,
                    appBarBinding.skGocryptfsButton,
                    appBarBinding.skGridStyleButton, appBarBinding.skStorageBar,
                    contentBinding.contentLayout,
                    contentBinding.progress, contentBinding.errorText, contentBinding.emptyView,
                    contentBinding.swipeRefreshLayout, contentBinding.recyclerView,
                    bottomBarBinding.bottomBarLayout, bottomBarBinding.bottomToolbar,
                    bottomBarBinding.bottomCreateFileNameEdit, speedDialBinding.speedDialView
                )
            }
        }
    }

    private class MenuBinding private constructor(
        val menu: Menu,
        val searchItem: MenuItem,
        val viewSortItem: MenuItem,
        val viewListItem: MenuItem,
        val viewGridItem: MenuItem,
        val sortByNameItem: MenuItem,
        val sortByNameLiteralItem: MenuItem,
        val sortByTypeItem: MenuItem,
        val sortBySizeItem: MenuItem,
        val sortByLastModifiedItem: MenuItem,
        val sortOrderAscendingItem: MenuItem,
        val sortDirectoriesFirstItem: MenuItem,
        val viewSortPathSpecificItem: MenuItem,
        val skViewItem: MenuItem,
        val skViewListItem: MenuItem,
        val skViewGridItem: MenuItem,
        val skViewCompactItem: MenuItem,
        val skViewColumnItem: MenuItem,
        val skViewDetailedItem: MenuItem,
        val skViewWrappedItem: MenuItem,
        val newTabItem: MenuItem,
        val selectAllItem: MenuItem,
        val showHiddenFilesItem: MenuItem
    ) {
        companion object {
            fun inflate(menu: Menu, inflater: MenuInflater): MenuBinding {
                inflater.inflate(R.menu.file_list, menu)
                return MenuBinding(
                    menu, menu.findItem(R.id.action_search), menu.findItem(R.id.action_view_sort),
                    menu.findItem(R.id.action_view_list), menu.findItem(R.id.action_view_grid),
                    menu.findItem(R.id.action_sort_by_name),
                    menu.findItem(R.id.action_sort_by_name_literal),
                    menu.findItem(R.id.action_sort_by_type),
                    menu.findItem(R.id.action_sort_by_size),
                    menu.findItem(R.id.action_sort_by_last_modified),
                    menu.findItem(R.id.action_sort_order_ascending),
                    menu.findItem(R.id.action_sort_directories_first),
                    menu.findItem(R.id.action_view_sort_path_specific),
                    menu.findItem(R.id.action_sk_view),
                    menu.findItem(R.id.action_sk_view_list),
                    menu.findItem(R.id.action_sk_view_grid),
                    menu.findItem(R.id.action_sk_view_compact),
                    menu.findItem(R.id.action_sk_view_column),
                    menu.findItem(R.id.action_sk_view_detailed),
                    menu.findItem(R.id.action_sk_view_wrapped),
                    menu.findItem(R.id.action_new_tab),
                    menu.findItem(R.id.action_select_all),
                    menu.findItem(R.id.action_show_hidden_files)
                )
            }
        }
    }
}
