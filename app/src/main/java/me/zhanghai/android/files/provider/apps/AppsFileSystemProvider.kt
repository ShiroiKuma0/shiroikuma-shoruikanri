/*
 * 白い熊 fork: apps provider — the installed apps as a read-only directory of package files.
 *
 * "apps:///" lists one file per installed app. Reading such a file gives the app's APK, or, for
 * an app with split APKs, an ".apks" built on the fly (ApksImage). So the file list's own copy
 * and paste, selection, search, sorting and progress dialog work on apps without knowing about
 * them. Nothing can be written, renamed or deleted here.
 */

package me.zhanghai.android.files.provider.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java8.nio.channels.FileChannel
import java8.nio.channels.SeekableByteChannel
import java8.nio.file.AccessDeniedException
import java8.nio.file.AccessMode
import java8.nio.file.CopyOption
import java8.nio.file.DirectoryStream
import java8.nio.file.FileStore
import java8.nio.file.FileSystem
import java8.nio.file.FileSystemAlreadyExistsException
import java8.nio.file.LinkOption
import java8.nio.file.NoSuchFileException
import java8.nio.file.NotDirectoryException
import java8.nio.file.OpenOption
import java8.nio.file.Path
import java8.nio.file.ProviderMismatchException
import java8.nio.file.attribute.BasicFileAttributes
import java8.nio.file.attribute.FileAttribute
import java8.nio.file.attribute.FileAttributeView
import java8.nio.file.spi.FileSystemProvider
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.provider.common.AbstractFileByteChannel
import me.zhanghai.android.files.provider.common.AbstractPathObservable
import me.zhanghai.android.files.provider.common.IsDirectoryException
import me.zhanghai.android.files.provider.common.PathListDirectoryStream
import me.zhanghai.android.files.provider.common.PathObservable
import me.zhanghai.android.files.provider.common.PathObservableProvider
import me.zhanghai.android.files.provider.common.ReadOnlyFileSystemException
import me.zhanghai.android.files.provider.common.Searchable
import me.zhanghai.android.files.provider.common.WalkFileTreeSearchable
import me.zhanghai.android.files.provider.common.decodedPathByteString
import me.zhanghai.android.files.provider.common.toAccessModes
import me.zhanghai.android.files.provider.common.toOpenOptions
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.nio.ByteBuffer

object AppsFileSystemProvider : FileSystemProvider(), PathObservableProvider, Searchable {
    private const val SCHEME = "apps"

    internal val fileSystem = AppsFileSystem(this)

    override fun getScheme(): String = SCHEME

    /** Whether the list holds the apps of the system image too. Off unless switched on. */
    var showSystemApps: Boolean
        get() = AppsCatalog.showSystem
        set(value) {
            AppsCatalog.showSystem = value
        }

    override fun newFileSystem(uri: URI, env: Map<String, *>): FileSystem {
        uri.requireSameScheme()
        throw FileSystemAlreadyExistsException()
    }

    override fun getFileSystem(uri: URI): FileSystem {
        uri.requireSameScheme()
        return fileSystem
    }

    override fun getPath(uri: URI): Path {
        uri.requireSameScheme()
        val path = uri.decodedPathByteString
            ?: throw IllegalArgumentException("URI must have a path")
        return fileSystem.getPath(path)
    }

    private fun URI.requireSameScheme() {
        val scheme = scheme
        require(scheme == SCHEME) { "URI scheme $scheme must be $SCHEME" }
    }

    @Throws(IOException::class)
    private fun requireEntry(file: AppsPath, forWriting: Boolean): AppEntry {
        if (forWriting) {
            throw ReadOnlyFileSystemException(file.toString())
        }
        if (file.toAbsolutePath().nameCount == 0) {
            throw IsDirectoryException(file.toString())
        }
        return file.entry ?: throw NoSuchFileException(file.toString())
    }

    @Throws(IOException::class)
    override fun newInputStream(file: Path, vararg options: OpenOption): InputStream {
        file as? AppsPath ?: throw ProviderMismatchException(file.toString())
        val openOptions = options.toOpenOptions()
        val entry = requireEntry(file, openOptions.write || openOptions.append)
        return entry.openImage().newInputStream()
    }

    @Throws(IOException::class)
    override fun newFileChannel(
        file: Path,
        options: Set<OpenOption>,
        vararg attributes: FileAttribute<*>
    ): FileChannel {
        file as? AppsPath ?: throw ProviderMismatchException(file.toString())
        throw UnsupportedOperationException()
    }

    @Throws(IOException::class)
    override fun newByteChannel(
        file: Path,
        options: Set<OpenOption>,
        vararg attributes: FileAttribute<*>
    ): SeekableByteChannel {
        file as? AppsPath ?: throw ProviderMismatchException(file.toString())
        val openOptions = options.toOpenOptions()
        val isWriting = openOptions.write || openOptions.append || openOptions.create ||
            openOptions.createNew || openOptions.truncateExisting || openOptions.deleteOnClose
        val entry = requireEntry(file, isWriting)
        return ImageByteChannel(entry.openImage())
    }

    @Throws(IOException::class)
    override fun newDirectoryStream(
        directory: Path,
        filter: DirectoryStream.Filter<in Path>
    ): DirectoryStream<Path> {
        directory as? AppsPath ?: throw ProviderMismatchException(directory.toString())
        val absolute = directory.toAbsolutePath()
        if (absolute.nameCount != 0) {
            if (absolute.entry == null) {
                throw NoSuchFileException(directory.toString())
            }
            throw NotDirectoryException(directory.toString())
        }
        val showSystem = AppsCatalog.showSystem
        val paths = AppsCatalog.load().values
            .filter { showSystem || !it.isSystem }
            .map { absolute.resolve(it.fileName) as Path }
        return PathListDirectoryStream(paths, filter)
    }

    override fun createDirectory(directory: Path, vararg attributes: FileAttribute<*>) {
        directory as? AppsPath ?: throw ProviderMismatchException(directory.toString())
        throw ReadOnlyFileSystemException(directory.toString())
    }

    override fun createSymbolicLink(link: Path, target: Path, vararg attributes: FileAttribute<*>) {
        link as? AppsPath ?: throw ProviderMismatchException(link.toString())
        throw ReadOnlyFileSystemException(link.toString())
    }

    override fun createLink(link: Path, existing: Path) {
        link as? AppsPath ?: throw ProviderMismatchException(link.toString())
        throw ReadOnlyFileSystemException(link.toString())
    }

    override fun delete(path: Path) {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        throw ReadOnlyFileSystemException(path.toString())
    }

    override fun readSymbolicLink(link: Path): Path {
        link as? AppsPath ?: throw ProviderMismatchException(link.toString())
        throw UnsupportedOperationException()
    }

    override fun copy(source: Path, target: Path, vararg options: CopyOption) {
        source as? AppsPath ?: throw ProviderMismatchException(source.toString())
        target as? AppsPath ?: throw ProviderMismatchException(target.toString())
        throw ReadOnlyFileSystemException(source.toString(), target.toString(), null)
    }

    override fun move(source: Path, target: Path, vararg options: CopyOption) {
        source as? AppsPath ?: throw ProviderMismatchException(source.toString())
        target as? AppsPath ?: throw ProviderMismatchException(target.toString())
        throw ReadOnlyFileSystemException(source.toString(), target.toString(), null)
    }

    override fun isSameFile(path: Path, path2: Path): Boolean {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        return path == path2
    }

    override fun isHidden(path: Path): Boolean {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        return false
    }

    override fun getFileStore(path: Path): FileStore {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        throw UnsupportedOperationException()
    }

    @Throws(IOException::class)
    override fun checkAccess(path: Path, vararg modes: AccessMode) {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        if (path.toAbsolutePath().nameCount != 0 && path.entry == null) {
            throw NoSuchFileException(path.toString())
        }
        val accessModes = modes.toAccessModes()
        if (accessModes.write) {
            throw ReadOnlyFileSystemException(path.toString())
        }
        if (accessModes.execute) {
            throw AccessDeniedException(path.toString())
        }
    }

    override fun <V : FileAttributeView> getFileAttributeView(
        path: Path,
        type: Class<V>,
        vararg options: LinkOption
    ): V? {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        if (!type.isAssignableFrom(AppsFileAttributeView::class.java)) {
            return null
        }
        @Suppress("UNCHECKED_CAST")
        return AppsFileAttributeView(path) as V
    }

    @Throws(IOException::class)
    override fun <A : BasicFileAttributes> readAttributes(
        path: Path,
        type: Class<A>,
        vararg options: LinkOption
    ): A {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        if (!type.isAssignableFrom(AppsFileAttributes::class.java)) {
            throw UnsupportedOperationException(type.toString())
        }
        @Suppress("UNCHECKED_CAST")
        return AppsFileAttributeView(path).readAttributes() as A
    }

    override fun readAttributes(
        path: Path,
        attributes: String,
        vararg options: LinkOption
    ): Map<String, Any> {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        throw UnsupportedOperationException()
    }

    override fun setAttribute(
        path: Path,
        attribute: String,
        value: Any,
        vararg options: LinkOption
    ) {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        throw ReadOnlyFileSystemException(path.toString())
    }

    @Throws(IOException::class)
    override fun observe(path: Path, intervalMillis: Long): PathObservable {
        path as? AppsPath ?: throw ProviderMismatchException(path.toString())
        return PackagesObservable(intervalMillis)
    }

    @Throws(IOException::class)
    override fun search(
        directory: Path,
        query: String,
        intervalMillis: Long,
        listener: (List<Path>) -> Unit
    ) {
        directory as? AppsPath ?: throw ProviderMismatchException(directory.toString())
        WalkFileTreeSearchable.search(directory, query, intervalMillis, listener)
    }

    // Read-only and seekable, which is what the file provider needs to hand an app's package to
    // another app, and what the archive provider needs to look inside an ".apks".
    private class ImageByteChannel(private val image: ApksImage) : AbstractFileByteChannel(false) {
        override fun onRead(position: Long, size: Int): ByteBuffer {
            val buffer = ByteArray(size.coerceAtMost(MAX_READ_SIZE))
            val read = image.read(position, buffer, 0, buffer.size)
            if (read <= 0) {
                return ByteBuffer.allocate(0)
            }
            return ByteBuffer.wrap(buffer, 0, read)
        }

        override fun onWrite(position: Long, source: ByteBuffer) {
            throw ReadOnlyFileSystemException(null)
        }

        override fun onTruncate(size: Long) {
            throw ReadOnlyFileSystemException(null)
        }

        override fun onSize(): Long = image.size()

        override fun onClose() {
            image.close()
        }

        companion object {
            private const val MAX_READ_SIZE = 1 shl 20
        }
    }

    // The list changes when an app is installed, updated or removed.
    private class PackagesObservable(intervalMillis: Long) :
        AbstractPathObservable(intervalMillis) {
        private val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                AppsCatalog.invalidate()
                notifyObservers()
            }
        }

        init {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                application, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        override fun onCloseLocked() {
            application.unregisterReceiver(receiver)
        }
    }
}
