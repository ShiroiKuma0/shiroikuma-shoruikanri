/*
 * 白い熊 fork: apps provider — the one, read-only file system that lists the installed apps.
 */

package me.zhanghai.android.files.provider.apps

import android.os.Parcel
import android.os.Parcelable
import java8.nio.file.FileStore
import java8.nio.file.FileSystem
import java8.nio.file.Path
import java8.nio.file.PathMatcher
import java8.nio.file.WatchService
import java8.nio.file.attribute.UserPrincipalLookupService
import java8.nio.file.spi.FileSystemProvider
import me.zhanghai.android.files.provider.common.ByteString
import me.zhanghai.android.files.provider.common.ByteStringBuilder
import me.zhanghai.android.files.provider.common.ByteStringListPathCreator
import me.zhanghai.android.files.provider.common.toByteString

internal class AppsFileSystem(private val provider: AppsFileSystemProvider) : FileSystem(),
    ByteStringListPathCreator, Parcelable {
    val rootDirectory = AppsPath(this, SEPARATOR_BYTE_STRING)

    override fun provider(): FileSystemProvider = provider

    override fun close() {
        throw UnsupportedOperationException()
    }

    override fun isOpen(): Boolean = true

    override fun isReadOnly(): Boolean = true

    override fun getSeparator(): String = SEPARATOR_STRING

    override fun getRootDirectories(): Iterable<Path> = listOf(rootDirectory)

    override fun getFileStores(): Iterable<FileStore> {
        throw UnsupportedOperationException()
    }

    override fun supportedFileAttributeViews(): Set<String> = AppsFileAttributeView.SUPPORTED_NAMES

    override fun getPath(first: String, vararg more: String): AppsPath {
        val path = ByteStringBuilder(first.toByteString())
            .apply { more.forEach { append(SEPARATOR).append(it.toByteString()) } }
            .toByteString()
        return AppsPath(this, path)
    }

    override fun getPath(first: ByteString, vararg more: ByteString): AppsPath {
        val path = ByteStringBuilder(first)
            .apply { more.forEach { append(SEPARATOR).append(it) } }
            .toByteString()
        return AppsPath(this, path)
    }

    override fun getPathMatcher(syntaxAndPattern: String): PathMatcher {
        throw UnsupportedOperationException()
    }

    override fun getUserPrincipalLookupService(): UserPrincipalLookupService {
        throw UnsupportedOperationException()
    }

    override fun newWatchService(): WatchService {
        throw UnsupportedOperationException()
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {}

    companion object {
        const val SEPARATOR = '/'.code.toByte()
        private val SEPARATOR_BYTE_STRING = SEPARATOR.toByteString()
        private const val SEPARATOR_STRING = "/"

        @JvmField
        val CREATOR = object : Parcelable.Creator<AppsFileSystem> {
            override fun createFromParcel(source: Parcel): AppsFileSystem =
                AppsFileSystemProvider.fileSystem

            override fun newArray(size: Int): Array<AppsFileSystem?> = arrayOfNulls(size)
        }
    }
}
