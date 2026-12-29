/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

// 白い熊 fork: also whether the query is one regular expression, and the chips that narrow
// what it found (SkSearchSession).
class SearchState(
    val isSearching: Boolean,
    val query: String,
    val isRegex: Boolean = false,
    val chips: Set<String> = emptySet()
)
