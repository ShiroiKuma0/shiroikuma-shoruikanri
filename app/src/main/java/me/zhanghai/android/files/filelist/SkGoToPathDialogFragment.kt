/*
 * 白い熊 fork: "Go to a path" of the file dialog (SkSaveDialog): the open path to be typed over. It
 * goes to a directory, or to where a file lies.
 */

package me.zhanghai.android.files.filelist

import android.view.LayoutInflater
import androidx.fragment.app.Fragment
import java.io.File
import java8.nio.file.Path
import java8.nio.file.Paths
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.R
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.ParcelableParceler
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show

class SkGoToPathDialogFragment : PathDialogFragment() {
    private val args by args<Args>()

    override val listener: NavigateToPathDialogFragment.Listener
        get() = super.listener as NavigateToPathDialogFragment.Listener

    override val titleRes: Int = R.string.sk_fd_go_to_path

    override val skConfirmRes: Int = R.string.sk_fd_go

    override val initialName: String?
        get() = args.path.toUserFriendlyString()

    override val name: String
        get() = super.name.removePrefix("file://")

    override fun onInflateBinding(inflater: LayoutInflater): Binding =
        super.onInflateBinding(inflater).apply {
            nameLayout.hint = getString(R.string.sk_fd_path)
        }

    override fun isNameValid(name: String): Boolean {
        if (!super.isNameValid(name)) {
            return false
        }
        // Only what is on this device can be asked for without waiting; elsewhere the list says
        // what is wrong.
        if (name.startsWith('/') && !File(name).exists()) {
            binding.nameLayout.error = getString(R.string.sk_fd_nothing_at_path)
            return false
        }
        return true
    }

    override fun onOk(path: Path) {
        if (path.isLinuxPath) {
            val file = File(path.toString()).absoluteFile.normalize()
            listener.navigateTo(Paths.get((if (file.isFile) file.parentFile!! else file).path))
        } else {
            listener.navigateTo(path)
        }
    }

    companion object {
        fun show(path: Path, fragment: Fragment) {
            SkGoToPathDialogFragment().putArgs(Args(path)).show(fragment)
        }
    }

    @Parcelize
    class Args(val path: @WriteWith<ParcelableParceler> Path) : ParcelableArgs
}
