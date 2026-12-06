/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.provider.archive.archiver

import androidx.preference.PreferenceManager
import java8.nio.channels.SeekableByteChannel
import java8.nio.charset.StandardCharsets
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.provider.common.DelegateForceableSeekableByteChannel
import me.zhanghai.android.files.provider.common.DelegateInputStream
import me.zhanghai.android.files.provider.common.DelegateNonForceableSeekableByteChannel
import me.zhanghai.android.files.provider.common.ForceableChannel
import me.zhanghai.android.files.provider.common.PosixFileMode
import me.zhanghai.android.files.provider.common.PosixFileType
import me.zhanghai.android.files.provider.common.newByteChannel
import me.zhanghai.android.files.provider.common.newInputStream
import me.zhanghai.android.files.provider.root.isRunningAsRoot
import me.zhanghai.android.files.provider.root.rootContext
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.valueCompat
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset

object ArchiveReader {
    @Throws(IOException::class)
    fun readEntries(
        file: Path,
        passwords: List<String>,
        rootPath: Path
    ): Pair<Map<Path, ReadArchive.Entry>, Map<Path, List<Path>>> {
        val entries = mutableMapOf<Path, ReadArchive.Entry>()
        val rawEntries = readEntries(file, passwords)
        for (entry in rawEntries) {
            var path = rootPath.resolve(entry.name)
            // Normalize an absolute path to prevent path traversal attack.
            if (!path.isAbsolute) {
                // TODO: Will this actually happen?
                throw AssertionError("Path must be absolute: $path")
            }
            if (path.nameCount > 0) {
                path = path.normalize()
                if (path.nameCount == 0) {
                    // Don't allow a path to become the root path only after normalization.
                    continue
                }
            } else {
                if (!entry.isDirectory) {
                    // Ignore a root path that's not a directory
                    continue
                }
            }
            entries.getOrPut(path) { entry }
        }
        entries.getOrPut(rootPath) { createDirectoryEntry("") }
        val tree = mutableMapOf<Path, MutableList<Path>>()
        tree[rootPath] = mutableListOf()
        val paths = entries.keys.toList()
        for (path in paths) {
            var path = path
            while (true) {
                val parentPath = path.parent ?: break
                val entry = entries[path]!!
                if (entry.isDirectory) {
                    tree.getOrPut(path) { mutableListOf() }
                }
                tree.getOrPut(parentPath) { mutableListOf() }.add(path)
                if (entries.containsKey(parentPath)) {
                    break
                }
                entries[parentPath] = createDirectoryEntry(parentPath.toString())
                path = parentPath
            }
        }
        return entries to tree
    }

    private fun createDirectoryEntry(name: String): ReadArchive.Entry {
        require(!name.endsWith("/")) { "name $name should not end with a slash" }
        return ReadArchive.Entry(
            name, false, null, null, null, PosixFileType.DIRECTORY, 0, null, null,
            PosixFileMode.DIRECTORY_DEFAULT, null
        )
    }

    @Throws(IOException::class)
    private fun readEntries(file: Path, passwords: List<String>): List<ReadArchive.Entry> {
        val charset = archiveFileNameCharset
        val (archive, closeable) = openArchive(file, passwords)
        return closeable.use {
            buildList {
                while (true) {
                    this += archive.readEntry(charset) ?: break
                }
            }
        }
    }

    @Throws(IOException::class)
    fun newInputStream(file: Path, passwords: List<String>, entry: ReadArchive.Entry): InputStream? {
        // 白い熊 fork: an extraction that is running over this archive reads on from where it
        // stands, instead of opening the archive again for every entry.
        extractions[file]?.newInputStream(passwords, entry)?.let { return it }
        val charset = archiveFileNameCharset
        val (archive, closeable) = openArchive(file, passwords)
        var successful = false
        return try {
            while (true) {
                val currentEntry = archive.readEntry(charset) ?: break
                if (currentEntry.name != entry.name) {
                    continue
                }
                successful = true
                break
            }
            if (successful) {
                CloseableInputStream(archive.newDataInputStream(), closeable)
            } else {
                null
            }
        } finally {
            if (!successful) {
                closeable.close()
            }
        }
    }

    // 白い熊 fork: one-pass extraction.
    //
    // newInputStream() above opens the archive and reads it from its start up to the wanted
    // entry — once per entry, so extracting n entries reads the archive n times, and a solid
    // archive (most RARs, every .tar.gz) is decompressed n times over. An Extraction keeps the
    // archive open instead: asked for entries in the order the archive stores them
    // (entryOrder()), it hands out one after the other and the archive is read exactly once.
    // An entry asked for out of order is simply not found ahead; the cursor is then dropped
    // and the caller falls back to the stock way, so the result is the same either way.
    private val extractions = java.util.concurrent.ConcurrentHashMap<Path, Extraction>()

    /** Start reading [file] in one pass for the calling thread; close it when done. */
    fun beginExtraction(file: Path): Closeable =
        Extraction(file).also { extractions[file] = it }

    /** The position of every entry in the archive, by entry name. */
    @Throws(IOException::class)
    fun entryOrder(file: Path, passwords: List<String>): Map<String, Int> {
        val order = HashMap<String, Int>()
        readEntries(file, passwords).forEachIndexed { index, entry ->
            if (entry.name !in order) {
                order[entry.name] = index
            }
        }
        return order
    }

    private class Extraction(private val file: Path) : Closeable {
        // Only the thread that extracts follows the cursor; a thumbnail loader or the file
        // list reading the same archive must not move it.
        private val thread = Thread.currentThread()

        private var opened: Pair<ReadArchive, ArchiveCloseable>? = null

        @Throws(IOException::class)
        fun newInputStream(passwords: List<String>, entry: ReadArchive.Entry): InputStream? {
            if (Thread.currentThread() !== thread) {
                return null
            }
            val charset = archiveFileNameCharset
            val archive =
                (opened ?: openArchive(file, passwords, true).also { opened = it }).first
            try {
                while (true) {
                    val current = archive.readEntry(charset)
                    if (current == null) {
                        // Not ahead of the cursor: start over the stock way.
                        closeArchive()
                        return null
                    }
                    if (current.name == entry.name) {
                        return CursorInputStream(archive.newDataInputStream())
                    }
                }
            } catch (e: Throwable) {
                closeArchive()
                throw e
            }
        }

        private fun closeArchive() {
            val closeable = opened?.second
            opened = null
            try {
                closeable?.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }

        override fun close() {
            extractions.remove(file, this)
            closeArchive()
        }
    }

    // The data of one entry; closing it leaves the archive open for the next one.
    private class CursorInputStream(inputStream: InputStream) : DelegateInputStream(inputStream) {
        override fun close() {}
    }

    // 白い熊 fork: read the content of a single entry, matched by name, in one pass over the
    // archive. Used for the XAPK icon thumbnail, so it stays bounded: an entry larger than
    // maxSize is not read at all, and null is returned when nothing matches.
    @Throws(IOException::class)
    fun readEntryBytes(
        file: Path,
        passwords: List<String>,
        maxSize: Int,
        matchesName: (String) -> Boolean
    ): ByteArray? {
        val charset = archiveFileNameCharset
        val (archive, closeable) = openArchive(file, passwords)
        return closeable.use {
            var bytes: ByteArray? = null
            while (true) {
                val entry = archive.readEntry(charset) ?: break
                if (entry.isDirectory || !matchesName(entry.name)) {
                    continue
                }
                if (entry.size > maxSize) {
                    break
                }
                bytes = archive.newDataInputStream().readBytesAtMost(maxSize)
                break
            }
            bytes
        }
    }

    // 白い熊 fork: stream a single entry, matched by name, into a file in one pass over the
    // archive. Used for the APKS icon thumbnail, whose base.apk is too large to hold in memory.
    // Returns false when nothing matches.
    @Throws(IOException::class)
    fun copyEntryTo(
        file: Path,
        passwords: List<String>,
        target: File,
        matchesName: (String) -> Boolean
    ): Boolean {
        val charset = archiveFileNameCharset
        val (archive, closeable) = openArchive(file, passwords)
        return closeable.use {
            while (true) {
                val entry = archive.readEntry(charset) ?: break
                if (entry.isDirectory || !matchesName(entry.name)) {
                    continue
                }
                target.outputStream().use { archive.newDataInputStream().copyTo(it) }
                return@use true
            }
            false
        }
    }

    /** @return the stream content, or null if it is longer than [maxSize]. */
    @Throws(IOException::class)
    private fun InputStream.readBytesAtMost(maxSize: Int): ByteArray? {
        val outputStream = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val bytesRead = read(buffer)
            if (bytesRead == -1) {
                break
            }
            if (outputStream.size() + bytesRead > maxSize) {
                return null
            }
            outputStream.write(buffer, 0, bytesRead)
        }
        return outputStream.toByteArray()
    }

    @Throws(IOException::class)
    private fun openArchive(
        file: Path,
        passwords: List<String>,
        // 白い熊 fork: an extraction tells which volume of a split archive it is reading.
        isExtraction: Boolean = false
    ): Pair<ReadArchive, ArchiveCloseable> {
        // 白い熊 fork: a volume of a split RAR stands for all of its volumes, read as one.
        val volumes = SkRarVolumes.of(file)
        val channel = try {
            CacheSizeSeekableByteChannel(
                if (volumes != null) {
                    SkRarVolumes.newByteChannel(volumes, if (isExtraction) file else null)
                } else {
                    file.newByteChannel()
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
        if (channel != null) {
            var successful = false
            try {
                val archive = ReadArchive(channel, passwords)
                successful = true
                return archive to ArchiveCloseable(archive, channel)
            } finally {
                if (!successful) {
                    channel.close()
                }
            }
        }
        val inputStream =
            if (volumes != null) SkRarVolumes.newInputStream(volumes) else file.newInputStream()
        var successful = false
        try {
            val archive = ReadArchive(inputStream, passwords)
            successful = true
            return archive to ArchiveCloseable(archive, inputStream)
        } finally {
            if (!successful) {
                inputStream.close()
            }
        }
    }

    // size() may be called repeatedly for ZIP and 7Z, so make it cached to improve performance.
    private fun CacheSizeSeekableByteChannel(channel: SeekableByteChannel): SeekableByteChannel =
        if (channel is ForceableChannel) {
            CacheSizeForceableSeekableByteChannel(channel)
        } else {
            CacheSizeNonForceableSeekableByteChannel(channel)
        }

    private class CacheSizeNonForceableSeekableByteChannel(
        channel: SeekableByteChannel
    ) : DelegateNonForceableSeekableByteChannel(channel) {
        private val size: Long by lazy { super.size() }

        override fun size(): Long = size
    }

    private class CacheSizeForceableSeekableByteChannel(
        channel: SeekableByteChannel
    ) : DelegateForceableSeekableByteChannel(channel) {
        private val size: Long by lazy { super.size() }

        override fun size(): Long = size
    }

    private val archiveFileNameCharset: Charset
        get() =
            if (isRunningAsRoot) {
                try {
                    val sharedPreferences =
                        PreferenceManager.getDefaultSharedPreferences(rootContext)
                    val key = rootContext.getString(R.string.pref_key_archive_file_name_encoding)
                    val defaultValue = rootContext.getString(
                        R.string.pref_default_value_archive_file_name_encoding
                    )
                    Charset.forName(sharedPreferences.getString(key, defaultValue)!!)
                } catch (e: Exception) {
                    e.printStackTrace()
                    StandardCharsets.UTF_8
                }
            } else {
                Charset.forName(Settings.ARCHIVE_FILE_NAME_ENCODING.valueCompat)
            }

    private class ArchiveCloseable(
        private val archive: ReadArchive,
        private val closeable: Closeable
    ) : Closeable {
        override fun close() {
            @Suppress("ConvertTryFinallyToUseCall")
            try {
                archive.close()
            } finally {
                closeable.close()
            }
        }
    }

    private class CloseableInputStream(
        inputStream: InputStream,
        private val closeable: Closeable
    ) : DelegateInputStream(inputStream) {
        @Throws(IOException::class)
        override fun close() {
            super.close()

            closeable.close()
        }
    }
}
