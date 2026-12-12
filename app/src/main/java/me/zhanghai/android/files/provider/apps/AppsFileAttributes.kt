/*
 * 白い熊 fork: apps provider — attributes of the root and of an app.
 *
 * An app's time is the time it was last updated; its size is the size of what a copy writes.
 */

package me.zhanghai.android.files.provider.apps

import android.os.Parcelable
import java8.nio.file.NoSuchFileException
import java8.nio.file.attribute.BasicFileAttributeView
import java8.nio.file.attribute.FileTime
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.provider.common.AbstractBasicFileAttributes
import me.zhanghai.android.files.provider.common.BasicFileType
import me.zhanghai.android.files.provider.common.FileTimeParceler
import java.io.IOException

@Parcelize
internal class AppsFileAttributes(
    override val lastModifiedTime: @WriteWith<FileTimeParceler> FileTime,
    override val lastAccessTime: @WriteWith<FileTimeParceler> FileTime,
    override val creationTime: @WriteWith<FileTimeParceler> FileTime,
    override val type: BasicFileType,
    override val size: Long,
    override val fileKey: Parcelable
) : AbstractBasicFileAttributes()

internal class AppsFileAttributeView(private val path: AppsPath) : BasicFileAttributeView {
    override fun name(): String = NAME

    @Throws(IOException::class)
    override fun readAttributes(): AppsFileAttributes {
        val absolute = path.toAbsolutePath()
        if (absolute.nameCount == 0) {
            val time = FileTime.fromMillis(0)
            return AppsFileAttributes(time, time, time, BasicFileType.DIRECTORY, 0, absolute)
        }
        val entry = absolute.entry ?: throw NoSuchFileException(path.toString())
        val time = FileTime.fromMillis(entry.lastModifiedMillis)
        return AppsFileAttributes(
            time, time, time, BasicFileType.REGULAR_FILE, entry.size, absolute
        )
    }

    override fun setTimes(
        lastModifiedTime: FileTime?,
        lastAccessTime: FileTime?,
        createTime: FileTime?
    ) {
        throw UnsupportedOperationException()
    }

    companion object {
        private val NAME = AppsFileSystemProvider.scheme

        val SUPPORTED_NAMES = setOf("basic", NAME)
    }
}
