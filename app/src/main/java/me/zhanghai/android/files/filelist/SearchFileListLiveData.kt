/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.util.CloseableLiveData
import me.zhanghai.android.files.util.Loading
import me.zhanghai.android.files.util.Stateful

// 白い熊 fork: the search no longer walks the tree for every query — it asks the session of
// this search (SkSearchSession), which walked it once and filters its names in memory.
class SearchFileListLiveData(
    private val session: SkSearchSession,
    private val spec: SkSearchSpec
) : CloseableLiveData<Stateful<List<FileItem>>>() {
    private val sink: (Stateful<List<FileItem>>) -> Unit = { postValue(it) }

    init {
        value = Loading(emptyList())
        session.setSpec(spec, sink)
    }

    fun loadValue() {
        value = Loading(emptyList())
        session.restart()
    }

    override fun close() {
        session.detach(sink)
    }
}
