/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import java8.nio.file.Path
import me.zhanghai.android.files.compat.getDrawableCompat

abstract class NavigationItem {
    abstract val id: Long

    fun getIcon(context: Context): Drawable = context.getDrawableCompat(iconRes!!)

    @get:DrawableRes
    protected abstract val iconRes: Int?

    abstract fun getTitle(context: Context): String

    open fun getSubtitle(context: Context): String? = null

    // 白い熊 fork: the space of the volume a storage item stands for, drawn as a bar under it.
    open fun getSkStorageSpace(): me.zhanghai.android.files.diskusage.SkStorageSpace? = null

    open fun isChecked(listener: Listener): Boolean = false

    abstract fun onClick(listener: Listener)

    open fun onLongClick(listener: Listener): Boolean = false

    // 白い熊 fork: what the item does, which colours its icon (black-yellow theme).
    open val skRole: me.zhanghai.android.files.skui.SkIconRole
        get() = me.zhanghai.android.files.skui.SkIconRole.VIEW

    // 白い熊 fork: favorites (bookmarks) can be drag-rearranged in the drawer.
    open val isDraggable: Boolean
        get() = false

    interface Listener {
        val currentPath: Path
        fun navigateTo(path: Path)
        fun navigateToRoot(path: Path)
        fun launchIntent(intent: Intent)
        fun closeNavigationDrawer()

        // 白い熊 fork.
        fun exitApp()

        // 白い熊 fork: the disk-usage screen, for the volume of the given path.
        fun openSkDiskUsage(path: String)
    }
}
