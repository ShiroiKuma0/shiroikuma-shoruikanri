/*
 * 白い熊 fork: apps provider — a path in the list of installed apps.
 *
 * There is the root, "/", and one file under it for every installed app.
 */

package me.zhanghai.android.files.provider.apps

import android.os.Parcel
import android.os.Parcelable
import java8.nio.file.LinkOption
import java8.nio.file.Path
import java8.nio.file.WatchEvent
import java8.nio.file.WatchKey
import java8.nio.file.WatchService
import me.zhanghai.android.files.provider.common.ByteString
import me.zhanghai.android.files.provider.common.ByteStringListPath
import me.zhanghai.android.files.util.readParcelable
import java.io.File

internal class AppsPath : ByteStringListPath<AppsPath> {
    private val fileSystem: AppsFileSystem

    constructor(fileSystem: AppsFileSystem, path: ByteString) : super(
        AppsFileSystem.SEPARATOR, path
    ) {
        this.fileSystem = fileSystem
    }

    private constructor(
        fileSystem: AppsFileSystem,
        absolute: Boolean,
        segments: List<ByteString>
    ) : super(AppsFileSystem.SEPARATOR, absolute, segments) {
        this.fileSystem = fileSystem
    }

    override fun isPathAbsolute(path: ByteString): Boolean =
        !path.isEmpty() && path[0] == AppsFileSystem.SEPARATOR

    override fun createPath(path: ByteString): AppsPath = AppsPath(fileSystem, path)

    override fun createPath(absolute: Boolean, segments: List<ByteString>): AppsPath =
        AppsPath(fileSystem, absolute, segments)

    override val defaultDirectory: AppsPath
        get() = fileSystem.rootDirectory

    override fun getFileSystem(): AppsFileSystem = fileSystem

    override fun getRoot(): AppsPath? = if (isAbsolute) fileSystem.rootDirectory else null

    override fun toRealPath(vararg options: LinkOption): AppsPath = toAbsolutePath()

    override fun toFile(): File {
        throw UnsupportedOperationException()
    }

    override fun register(
        watcher: WatchService,
        events: Array<WatchEvent.Kind<*>>,
        vararg modifiers: WatchEvent.Modifier
    ): WatchKey {
        throw UnsupportedOperationException()
    }

    /** The app this path names; null for the root and for a name no app has. */
    val entry: AppEntry?
        get() {
            val absolute = toAbsolutePath()
            if (absolute.nameCount != 1) {
                return null
            }
            return AppsCatalog.get(absolute.fileName.toString())
        }

    private constructor(source: Parcel) : super(source) {
        fileSystem = source.readParcelable()!!
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        super.writeToParcel(dest, flags)

        dest.writeParcelable(fileSystem, flags)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<AppsPath> {
            override fun createFromParcel(source: Parcel): AppsPath = AppsPath(source)

            override fun newArray(size: Int): Array<AppsPath?> = arrayOfNulls(size)
        }
    }
}

val Path.isAppsPath: Boolean
    get() = this is AppsPath

/** The package of the installed app this path stands for, if it is one. */
val Path.appsPackageName: String?
    get() = (this as? AppsPath)?.entry?.packageName

/** The list of installed apps. */
val appsRootPath: Path
    get() = AppsFileSystemProvider.fileSystem.rootDirectory
