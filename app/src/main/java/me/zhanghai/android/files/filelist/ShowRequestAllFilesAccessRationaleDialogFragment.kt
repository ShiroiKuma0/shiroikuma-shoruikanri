/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.fragment.app.Fragment
import me.zhanghai.android.files.skui.SkMaterialAlertDialogBuilder
import me.zhanghai.android.files.skui.skDialogTitle
import me.zhanghai.android.files.R
import me.zhanghai.android.files.util.show

class ShowRequestAllFilesAccessRationaleDialogFragment : AppCompatDialogFragment() {
    private val listener: Listener
        get() = requireParentFragment() as Listener

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // 白い熊 fork: in the form all our apps share (black-yellow-theme skill, "All files access is
        // requested at the start").
        return SkMaterialAlertDialogBuilder(requireContext(), theme)
            .setCustomTitle(
                skDialogTitle(
                    requireContext(), R.string.sk_all_files_title,
                    R.drawable.directory_icon_white_24dp
                )
            )
            .setMessage(R.string.sk_all_files_message)
            .setPositiveButton(R.string.sk_all_files_grant) { _, _ ->
                listener.onShowRequestAllFilesAccessRationaleResult(true)
            }
            .setNegativeButton(R.string.sk_all_files_not_now) { _, _ ->
                listener.onShowRequestAllFilesAccessRationaleResult(false)
            }
            .create()
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)

        listener.onShowRequestAllFilesAccessRationaleResult(false)
    }

    companion object {
        fun show(fragment: Fragment) {
            ShowRequestAllFilesAccessRationaleDialogFragment().show(fragment)
        }
    }

    interface Listener {
        fun onShowRequestAllFilesAccessRationaleResult(shouldRequest: Boolean)
    }
}
