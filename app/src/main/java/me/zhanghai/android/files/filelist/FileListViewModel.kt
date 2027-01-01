/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.os.Parcelable
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import java8.nio.file.Path
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import me.zhanghai.android.files.provider.archive.archiveRefresh
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.util.CloseableLiveData
import me.zhanghai.android.files.util.Stateful
import me.zhanghai.android.files.util.valueCompat
import java.io.Closeable

// TODO: Use SavedStateHandle to save state.
class FileListViewModel : ViewModel() {
    private val trailLiveData = TrailLiveData()
    val hasTrail: Boolean
        get() = trailLiveData.value != null
    val pendingState: Parcelable?
        get() = trailLiveData.valueCompat.pendingState

    fun navigateTo(lastState: Parcelable, path: Path) = trailLiveData.navigateTo(lastState, path)

    fun resetTo(path: Path) = trailLiveData.resetTo(path)

    fun navigateUp(): Boolean = trailLiveData.navigateUp()

    val currentPathLiveData = trailLiveData.map { it.currentPath }
    val currentPath: Path
        get() = currentPathLiveData.valueCompat

    private val _searchStateLiveData = MutableLiveData(SearchState(false, ""))
    val searchStateLiveData: LiveData<SearchState> = _searchStateLiveData
    val searchState: SearchState
        get() = _searchStateLiveData.valueCompat

    fun search(query: String) {
        val searchState = _searchStateLiveData.valueCompat
        if (searchState.isSearching && searchState.query == query &&
            searchState.isRegex == skSearchRegex && searchState.chips == skSearchChips) {
            return
        }
        _searchStateLiveData.value = SearchState(true, query, skSearchRegex, skSearchChips)
    }

    fun stopSearching() {
        val searchState = _searchStateLiveData.valueCompat
        if (searchState.isSearching) {
            _searchStateLiveData.value = SearchState(false, "")
        }
        // 白い熊 fork: every new search starts as plain text and without chips.
        skSearchRegex = false
        skSearchChips = emptySet()
    }

    // 白い熊 fork: whether the query is read as one regular expression, the chips that
    // narrow what was found, and what the chips have to show (SkSearchSession).
    private var _skSearchRegex = false
    var skSearchRegex: Boolean
        get() = _skSearchRegex
        set(value) {
            if (_skSearchRegex == value) {
                return
            }
            _skSearchRegex = value
            skSearchAgain()
        }

    /** A query and how it is read, both at once: the search of the file dialog. */
    fun skSearch(query: String, isRegex: Boolean) {
        // Not through the setter, which would look for the old query again.
        _skSearchRegex = isRegex
        search(query)
    }

    var skSearchChips: Set<String> = emptySet()
        private set

    fun skToggleSearchChip(chip: String) {
        skSearchChips = if (chip in skSearchChips) skSearchChips - chip else skSearchChips + chip
        skSearchAgain()
    }

    /** The kinds are exclusive: one of them, or null for all. */
    fun skSetSearchKind(kind: String?) {
        skSearchChips = skSearchChips.filterNot { it.startsWith(SkSearchChip.KIND) }.toSet() +
            listOfNotNull(kind)
        skSearchAgain()
    }

    fun skClearSearchChips() {
        if (skSearchChips.isNotEmpty()) {
            skSearchChips = emptySet()
            skSearchAgain()
        }
    }

    private fun skSearchAgain() {
        val searchState = _searchStateLiveData.valueCompat
        if (searchState.isSearching) {
            search(searchState.query)
        }
    }

    private val _skSearchFacetsLiveData = MutableLiveData<SkSearchFacets?>(null)
    val skSearchFacetsLiveData: LiveData<SkSearchFacets?> = _skSearchFacetsLiveData

    // 白い熊 fork: the tags of all names under the searched directory, for the tag help of the
    // file dialog, which asks for them.
    var skCountsAllTags = false
    private val _skAllTagsLiveData = MutableLiveData<SkAllTags?>(null)
    val skAllTagsLiveData: LiveData<SkAllTags?> = _skAllTagsLiveData

    private val _fileListLiveData = FileListSwitchMapLiveData(
        currentPathLiveData, _searchStateLiveData, _skSearchFacetsLiveData
    ) { if (skCountsAllTags) _skAllTagsLiveData else null }
    val fileListLiveData: LiveData<Stateful<List<FileItem>>>
        get() = _fileListLiveData
    val fileListStateful: Stateful<List<FileItem>>
        get() = _fileListLiveData.valueCompat

    fun reload() {
        val path = currentPath
        if (path.isArchivePath) {
            path.archiveRefresh()
        }
        _fileListLiveData.reload()
    }

    val searchViewExpandedLiveData = MutableLiveData(false)
    var isSearchViewExpanded: Boolean
        get() = searchViewExpandedLiveData.valueCompat
        set(value) {
            if (searchViewExpandedLiveData.valueCompat == value) {
                return
            }
            searchViewExpandedLiveData.value = value
        }

    private val _searchViewQueryLiveData = MutableLiveData("")
    var searchViewQuery: String
        get() = _searchViewQueryLiveData.valueCompat
        set(value) {
            if (_searchViewQueryLiveData.valueCompat == value) {
                return
            }
            _searchViewQueryLiveData.value = value
        }

    val breadcrumbLiveData: LiveData<BreadcrumbData> = BreadcrumbLiveData(trailLiveData)
    val canNavigateUpBreadcrumb: Boolean
        get() = breadcrumbLiveData.valueCompat.selectedIndex > 0

    private val _viewTypeLiveData = FileViewTypeLiveData(currentPathLiveData)
    val viewTypeLiveData: LiveData<FileViewType> = _viewTypeLiveData
    var viewType: FileViewType
        get() = _viewTypeLiveData.valueCompat
        set(value) {
            _viewTypeLiveData.putValue(value)
        }

    private val _sortOptionsLiveData = FileSortOptionsLiveData(currentPathLiveData)
    val sortOptionsLiveData: LiveData<FileSortOptions> = _sortOptionsLiveData
    val sortOptions: FileSortOptions
        get() = _sortOptionsLiveData.valueCompat

    fun setSortBy(by: By) = _sortOptionsLiveData.putBy(by)

    fun setSortOrder(order: Order) = _sortOptionsLiveData.putOrder(order)

    fun setSortDirectoriesFirst(isDirectoriesFirst: Boolean) =
        _sortOptionsLiveData.putIsDirectoriesFirst(isDirectoriesFirst)

    private val _viewSortPathSpecificLiveData =
        FileViewSortPathSpecificLiveData(currentPathLiveData)
    val viewSortPathSpecificLiveData: LiveData<Boolean>
        get() = _viewSortPathSpecificLiveData
    var isViewSortPathSpecific: Boolean
        get() = _viewSortPathSpecificLiveData.valueCompat
        set(value) {
            _viewSortPathSpecificLiveData.putValue(value)
        }

    private val _pickOptionsLiveData = MutableLiveData<PickOptions?>()
    val pickOptionsLiveData: LiveData<PickOptions?>
        get() = _pickOptionsLiveData
    var pickOptions: PickOptions?
        get() = _pickOptionsLiveData.value
        set(value) {
            _pickOptionsLiveData.value = value
        }

    var isCreateFileNameEditInitialized: Boolean = false

    private val _selectedFilesLiveData = MutableLiveData(fileItemSetOf())
    val selectedFilesLiveData: LiveData<FileItemSet>
        get() = _selectedFilesLiveData
    val selectedFiles: FileItemSet
        get() = _selectedFilesLiveData.valueCompat

    fun selectFile(file: FileItem, selected: Boolean) {
        selectFiles(fileItemSetOf(file), selected)
    }

    fun selectFiles(files: FileItemSet, selected: Boolean) {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles === files) {
            if (!selected && selectedFiles.isNotEmpty()) {
                selectedFiles.clear()
                _selectedFilesLiveData.value = selectedFiles
            }
            return
        }
        var changed = false
        for (file in files) {
            changed = changed or if (selected) {
                selectedFiles.add(file)
            } else {
                selectedFiles.remove(file)
            }
        }
        if (changed) {
            _selectedFilesLiveData.value = selectedFiles
        }
    }

    fun replaceSelectedFiles(files: FileItemSet) {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles == files) {
            return
        }
        selectedFiles.clear()
        selectedFiles.addAll(files)
        _selectedFilesLiveData.value = selectedFiles
    }

    fun clearSelectedFiles() {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles.isEmpty()) {
            return
        }
        selectedFiles.clear()
        _selectedFilesLiveData.value = selectedFiles
    }

    val pasteStateLiveData: LiveData<PasteState> = _pasteStateLiveData
    val pasteState: PasteState
        get() = _pasteStateLiveData.valueCompat

    // 白い熊 fork: archive = the files are to be packed, not pasted.
    fun addToPasteState(copy: Boolean, files: FileItemSet, archive: Boolean = false) {
        val pasteState = _pasteStateLiveData.valueCompat
        var changed = false
        if (pasteState.copy != copy || pasteState.archive != archive) {
            changed = pasteState.files.isNotEmpty()
            pasteState.files.clear()
            pasteState.copy = copy
            pasteState.archive = archive
        }
        changed = changed or pasteState.files.addAll(files)
        if (changed) {
            _pasteStateLiveData.value = pasteState
        }
    }

    fun clearPasteState() {
        val pasteState = _pasteStateLiveData.valueCompat
        if (pasteState.files.isEmpty()) {
            return
        }
        pasteState.files.clear()
        _pasteStateLiveData.value = pasteState
    }

    private val _isRequestingStorageAccessLiveData = MutableLiveData(false)
    var isStorageAccessRequested: Boolean
        get() = _isRequestingStorageAccessLiveData.valueCompat
        set(value) {
            _isRequestingStorageAccessLiveData.value = value
        }

    private val _isRequestingNotificationPermissionLiveData = MutableLiveData(false)
    var isNotificationPermissionRequested: Boolean
        get() = _isRequestingNotificationPermissionLiveData.valueCompat
        set(value) {
            _isRequestingNotificationPermissionLiveData.value = value
        }

    override fun onCleared() {
        _fileListLiveData.close()
    }

    companion object {
        private val _pasteStateLiveData = MutableLiveData(PasteState())
    }

    private class FileListSwitchMapLiveData(
        private val pathLiveData: LiveData<Path>,
        private val searchStateLiveData: LiveData<SearchState>,
        private val skSearchFacetsLiveData: MutableLiveData<SkSearchFacets?>,
        private val skAllTagsLiveData: () -> MutableLiveData<SkAllTags?>?
    ) : MediatorLiveData<Stateful<List<FileItem>>>(), Closeable {
        private var liveData: CloseableLiveData<Stateful<List<FileItem>>>? = null

        // 白い熊 fork: one session per search of one directory: it walks the tree once and
        // answers every query and chip from memory.
        private var skSearchSession: SkSearchSession? = null

        init {
            addSource(pathLiveData) { updateSource() }
            addSource(searchStateLiveData) { updateSource() }
        }

        private fun updateSource() {
            liveData?.let {
                removeSource(it)
                it.close()
            }
            val path = pathLiveData.valueCompat
            val searchState = searchStateLiveData.valueCompat
            val liveData = if (searchState.isSearching) {
                val session = skSearchSession?.takeIf { it.root == path }
                    ?: createSkSearchSession(path).also {
                        skSearchSession?.close()
                        skSearchSession = it
                    }
                SearchFileListLiveData(
                    session,
                    SkSearchSpec(searchState.query, searchState.isRegex, searchState.chips)
                )
            } else {
                skSearchSession?.close()
                skSearchSession = null
                skSearchFacetsLiveData.value = null
                FileListLiveData(path)
            }
            this.liveData = liveData
            addSource(liveData) { value = it }
        }

        private fun createSkSearchSession(path: Path): SkSearchSession {
            val allTagsLiveData = skAllTagsLiveData()
            allTagsLiveData?.value = null
            return SkSearchSession(
                path, allTagsLiveData?.let { liveData -> { liveData.postValue(it) } }
            ) { skSearchFacetsLiveData.postValue(it) }
        }

        fun reload() {
            when (val liveData = liveData) {
                is FileListLiveData -> liveData.loadValue()
                is SearchFileListLiveData -> liveData.loadValue()
            }
        }

        override fun close() {
            liveData?.let {
                removeSource(it)
                it.close()
                this.liveData = null
            }
            skSearchSession?.close()
            skSearchSession = null
        }
    }
}
