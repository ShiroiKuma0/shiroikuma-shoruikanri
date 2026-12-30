/*
 * Copyright (c) 2023 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import java8.nio.file.Path
import me.zhanghai.android.files.provider.archive.archiveFile
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.settings.PathSettings
import me.zhanghai.android.files.settings.SettingLiveData
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.valueCompat

class FileViewTypeLiveData(pathLiveData: LiveData<Path>) : MediatorLiveData<FileViewType>() {
    private lateinit var pathViewTypeLiveData: SettingLiveData<FileViewType?>

    // 白い熊 fork: inside an archive, a directory without a view of its own takes the view of
    // the directory that holds the archive (and, for an archive inside an archive, of the
    // directory that holds the outer one, and so on).
    private var containingViewTypeLiveDatas = emptyList<SettingLiveData<FileViewType?>>()

    private fun loadValue() {
        if (!this::pathViewTypeLiveData.isInitialized) {
            // Not yet initialized.
            return
        }
        val value = pathViewTypeLiveData.value
            ?: containingViewTypeLiveDatas.firstNotNullOfOrNull { it.value }
            ?: Settings.FILE_LIST_VIEW_TYPE.valueCompat
        if (this.value != value) {
            this.value = value
        }
    }

    fun putValue(value: FileViewType) {
        // 白い熊 fork: the listing view is per-directory. Always store it against the
        // current path so changing it in one directory never leaks into others;
        // the global Settings.FILE_LIST_VIEW_TYPE stays the default for directories
        // that have no override of their own (see loadValue()).
        pathViewTypeLiveData.putValue(value)
    }

    init {
        addSource(Settings.FILE_LIST_VIEW_TYPE) { loadValue() }
        addSource(pathLiveData) { path: Path ->
            if (this::pathViewTypeLiveData.isInitialized) {
                removeSource(pathViewTypeLiveData)
            }
            containingViewTypeLiveDatas.forEach { removeSource(it) }
            pathViewTypeLiveData = PathSettings.getFileListViewType(path)
            containingViewTypeLiveDatas = buildList {
                var containingPath = path
                while (containingPath.isArchivePath) {
                    containingPath = containingPath.archiveFile.parent ?: break
                    add(PathSettings.getFileListViewType(containingPath))
                }
            }
            // Sources call back as soon as they are added: the containing directories go
            // first, so the first value computed for the new path already counts them.
            containingViewTypeLiveDatas.forEach { liveData -> addSource(liveData) { loadValue() } }
            addSource(pathViewTypeLiveData) { loadValue() }
        }
    }
}
