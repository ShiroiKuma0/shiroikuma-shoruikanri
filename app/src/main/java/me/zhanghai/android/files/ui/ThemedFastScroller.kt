/*
 * Copyright (c) 2019 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.ui

import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import me.zhanghai.android.fastscroll.FastScroller
import me.zhanghai.android.fastscroll.FastScrollerBuilder
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.SkUi
import me.zhanghai.android.files.skui.skColor

object ThemedFastScroller {
    fun create(view: ViewGroup): FastScroller =
        FastScrollerBuilder(view).useMd2Style()
            .apply {
                // 白い熊 fork: the handle and its track in their roles; the shape is the library's.
                if (SkUi.isSkThemeEnabled) {
                    val context = view.context
                    AppCompatResources.getDrawable(
                        context, me.zhanghai.android.fastscroll.R.drawable.afs_md2_thumb
                    )?.mutate()?.let {
                        it.setTint(skColor(SkThemeSlot.SCROLL_HANDLE))
                        setThumbDrawable(it)
                    }
                    val density = context.resources.displayMetrics.density
                    setTrackDrawable(
                        GradientDrawable().apply {
                            cornerRadius = 8 * density
                            setSize(Math.round(8 * density), -1)
                            setColor(skColor(SkThemeSlot.SCROLL_TRACK))
                        }
                    )
                }
            }
            .build()
}
