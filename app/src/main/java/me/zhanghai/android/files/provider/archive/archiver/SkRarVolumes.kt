package me.zhanghai.android.files.provider.archive.archiver

import java8.nio.channels.SeekableByteChannel
import java8.nio.file.Path
import me.zhanghai.android.files.provider.common.exists
import me.zhanghai.android.files.provider.common.newByteChannel
import me.zhanghai.android.files.provider.common.newInputStream
import java.io.IOException
import java.io.InputStream
import java.io.SequenceInputStream
import java.nio.ByteBuffer
import java.nio.channels.ClosedChannelException
import java.nio.channels.NonWritableChannelException
import java.util.Enumeration

// 白い熊 fork: multi-volume RAR archives.
//
// libarchive reads a RAR that is split over several volumes when it is given all of them as one
// continuous stream — that is all its own archive_read_open_filenames() does. Given the first
// volume alone, it fails with "Bad RAR file" as soon as an entry runs on into the next one. So
// the volumes that belong to a file are found by name here, and handed over as one channel that
// reads through them one after the other.
object SkRarVolumes {
    // name.part1.rar, name.part02.rar, name.part003.rar …
    private val PART_REGEX = Regex("^(.*\\.part)(\\d+)(\\.rar)$", RegexOption.IGNORE_CASE)
    // name.rar, followed by name.r00, name.r01 … name.r99, name.s00 …
    private val OLD_REGEX = Regex("^(.*\\.)(rar)$", RegexOption.IGNORE_CASE)

    /**
     * All volumes of the archive [file] belongs to, the first one first — whichever of them
     * [file] is. Null when [file] is not a volume of a split RAR, or is the only one there.
     */
    fun of(file: Path): List<Path>? {
        val name = file.fileName?.toString() ?: return null
        if (!name.endsWith(".rar", true)) {
            return null
        }
        try {
            // Two independent archives may be named like volumes; the header knows.
            if (!isVolume(file)) {
                return null
            }
            val volumes = mutableListOf<Path>()
            val partMatch = PART_REGEX.matchEntire(name)
            if (partMatch != null) {
                val (prefix, number, suffix) = partMatch.destructured
                var index = 1
                while (true) {
                    val volume = file.resolveSibling(
                        prefix + index.toString().padStart(number.length, '0') + suffix
                    )
                    if (!volume.exists()) {
                        break
                    }
                    volumes.add(volume)
                    ++index
                }
            } else {
                val (prefix, extension) = OLD_REGEX.matchEntire(name)!!.destructured
                val isUpperCase = extension[0] == 'R'
                volumes.add(file)
                letters@ for (letter in 'r'..'z') {
                    for (index in 0..99) {
                        val volumeExtension = letter + index.toString().padStart(2, '0')
                        val volume = file.resolveSibling(
                            prefix + if (isUpperCase) {
                                volumeExtension.uppercase()
                            } else {
                                volumeExtension
                            }
                        )
                        if (!volume.exists()) {
                            break@letters
                        }
                        volumes.add(volume)
                    }
                }
            }
            return if (volumes.size > 1) volumes else null
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /** Whether the header of the RAR [file] says that it is one volume of several. */
    @Throws(IOException::class)
    private fun isVolume(file: Path): Boolean {
        val header = ByteArray(32)
        var length = 0
        file.newInputStream().use {
            while (length < header.size) {
                val bytesRead = it.read(header, length, header.size - length)
                if (bytesRead == -1) {
                    break
                }
                length += bytesRead
            }
        }
        val signature = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07)
        if (length < 13 || !signature.indices.all { header[it] == signature[it] }) {
            return false
        }
        if (header[6].toInt() == 0) {
            // RAR 1.5 to 4: the main header follows the 7 signature bytes — CRC (2), type (1),
            // flags (2); flag 0x0001 marks a volume.
            return header[9].toInt() == 0x73 && header[10].toInt() and 0x01 != 0
        }
        if (header[6].toInt() != 1 || header[7].toInt() != 0) {
            return false
        }
        // RAR 5: after the 8 signature bytes — CRC (4), header size, header type, header flags,
        // the extra area size if the header flags say so, then the archive flags, of which
        // 0x0001 marks a volume. All but the CRC are variable-length integers.
        var position = 12
        fun readVint(): Long {
            var value = 0L
            var shift = 0
            while (position < length) {
                val byte = header[position++].toInt()
                value = value or ((byte and 0x7F).toLong() shl shift)
                if (byte and 0x80 == 0) {
                    return value
                }
                shift += 7
            }
            throw IOException("Truncated RAR header")
        }
        readVint()
        val type = readVint()
        if (type != 1L) {
            // An archive with encrypted headers starts with another header; the name decides.
            return type == 4L
        }
        val headerFlags = readVint()
        if (headerFlags and 0x01L != 0L) {
            readVint()
        }
        return readVint() and 0x01L != 0L
    }

    // The volume an extraction is reading at the moment, by the archive file it was opened as.
    private val readingVolumes = java.util.concurrent.ConcurrentHashMap<Path, Path>()

    /** The volume the running extraction of [file] is reading right now, if there is one. */
    fun readingVolume(file: Path): Path? = readingVolumes[file]

    /** @param trackedFile when set, [readingVolume] of it follows this channel as it reads. */
    @Throws(IOException::class)
    fun newByteChannel(volumes: List<Path>, trackedFile: Path? = null): SeekableByteChannel =
        VolumesByteChannel(volumes, trackedFile)

    @Throws(IOException::class)
    fun newInputStream(volumes: List<Path>): InputStream {
        val iterator = volumes.iterator()
        return SequenceInputStream(object : Enumeration<InputStream> {
            override fun hasMoreElements(): Boolean = iterator.hasNext()

            override fun nextElement(): InputStream = iterator.next().newInputStream()
        })
    }

    @Throws(IOException::class)
    private fun SeekableByteChannel.readAt(position: Long, buffer: ByteArray): Boolean {
        val byteBuffer = ByteBuffer.wrap(buffer)
        position(position)
        while (byteBuffer.hasRemaining()) {
            if (read(byteBuffer) == -1) {
                return false
            }
        }
        return true
    }

    /**
     * Where the RAR volume in [channel] really ends: right after its end-of-archive header.
     * Volumes are often padded behind it (with zeros, by whoever uploaded them), and libarchive,
     * reading on into the next volume, would take the padding for a broken header. Returns
     * [size] whenever the headers cannot be followed to that end.
     */
    @Throws(IOException::class)
    private fun volumeEnd(channel: SeekableByteChannel, size: Long): Long {
        val signature = ByteArray(8)
        if (size < 8 || !channel.readAt(0, signature)) {
            return size
        }
        val isRar5 = when {
            signature[6].toInt() == 0 -> false
            signature[6].toInt() == 1 && signature[7].toInt() == 0 -> true
            else -> return size
        }
        var position = if (isRar5) 8L else 7L
        // Never loop for ever over a damaged file.
        repeat(1000000) {
            if (isRar5) {
                // CRC (4), then as variable-length integers: header size, type, flags, the
                // extra area size and the data size when the flags (0x01, 0x02) say so.
                val block = ByteArray(minOf(48L, size - position).toInt().coerceAtLeast(0))
                if (block.size < 7 || !channel.readAt(position, block)) {
                    return size
                }
                var offset = 4
                fun readVint(): Long {
                    var value = 0L
                    var shift = 0
                    while (offset < block.size && shift < 63) {
                        val byte = block[offset++].toInt()
                        value = value or ((byte and 0x7F).toLong() shl shift)
                        if (byte and 0x80 == 0) {
                            return value
                        }
                        shift += 7
                    }
                    return -1
                }
                val headerSize = readVint()
                val headerStart = position + offset
                val type = readVint()
                val flags = readVint()
                if (headerSize <= 0 || type !in 1..5 || flags < 0) {
                    return size
                }
                if (flags and 0x01L != 0L && readVint() < 0) {
                    return size
                }
                val dataSize = if (flags and 0x02L != 0L) readVint() else 0
                val end = headerStart + headerSize
                if (dataSize < 0 || end > size) {
                    return size
                }
                if (type == 5L) {
                    return end
                }
                position = end + dataSize
            } else {
                // CRC (2), type (1), flags (2), header size (2); with flag 0x8000 the size of
                // the data behind the header (4), and in a file header with flag 0x0100 its
                // upper half 25 bytes further on.
                val block = ByteArray(7)
                if (position + 7 > size || !channel.readAt(position, block)) {
                    return size
                }
                val type = block[2].toInt() and 0xFF
                val flags = (block[3].toInt() and 0xFF) or (block[4].toInt() and 0xFF shl 8)
                val headerSize = (block[5].toInt() and 0xFF) or (block[6].toInt() and 0xFF shl 8)
                if (type !in 0x72..0x7B || headerSize < 7 || position + headerSize > size) {
                    return size
                }
                if (type == 0x7B) {
                    return position + headerSize
                }
                var dataSize = 0L
                if (flags and 0x8000 != 0) {
                    val word = ByteArray(4)
                    fun readWord(at: Long): Long? {
                        if (at + 4 > size || !channel.readAt(at, word)) {
                            return null
                        }
                        return ByteBuffer.wrap(word).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                            .int.toLong() and 0xFFFFFFFFL
                    }
                    dataSize = readWord(position + 7) ?: return size
                    if ((type == 0x74 || type == 0x7A) && flags and 0x0100 != 0) {
                        val high = readWord(position + 32) ?: return size
                        if (high > Int.MAX_VALUE) {
                            return size
                        }
                        dataSize = dataSize or (high shl 32)
                    }
                }
                position += headerSize + dataSize
            }
            if (position >= size) {
                return size
            }
        }
        return size
    }

    // The volumes, read as if they were one file — each only as far as its own end-of-archive
    // header. They stay open until the whole channel is closed.
    private class VolumesByteChannel(
        private val volumes: List<Path>,
        private val trackedFile: Path?
    ) : SeekableByteChannel {
        private var trackedIndex = -1

        private val channels = arrayOfNulls<SeekableByteChannel>(volumes.size)
        // starts[i] is where volume i begins; starts[volumes.size] is the total size.
        private val starts = LongArray(volumes.size + 1)
        private var position = 0L
        private var isOpen = true

        init {
            var successful = false
            try {
                volumes.forEachIndexed { index, volume ->
                    val channel = volume.newByteChannel()
                    channels[index] = channel
                    val size = channel.size()
                    // The last volume has nothing behind it that could be misread.
                    val end = if (index < volumes.lastIndex) {
                        try {
                            volumeEnd(channel, size)
                        } catch (e: IOException) {
                            e.printStackTrace()
                            size
                        }
                    } else {
                        size
                    }
                    starts[index + 1] = starts[index] + end
                }
                successful = true
            } finally {
                if (!successful) {
                    channels.forEach {
                        try {
                            it?.close()
                        } catch (e: IOException) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }

        @Throws(IOException::class)
        override fun read(dst: ByteBuffer): Int {
            ensureOpen()
            if (!dst.hasRemaining()) {
                return 0
            }
            while (position < starts[volumes.size]) {
                var index = starts.binarySearch(position, 0, volumes.size)
                if (index < 0) {
                    index = -index - 2
                }
                // An empty volume shares its start with the next one: take the last of them.
                while (index + 1 < volumes.size && starts[index + 1] == position) {
                    ++index
                }
                val channel = channels[index]
                    ?: volumes[index].newByteChannel().also { channels[index] = it }
                val limit = dst.limit()
                val remainingInVolume = starts[index + 1] - position
                if (dst.remaining() > remainingInVolume) {
                    dst.limit(dst.position() + remainingInVolume.toInt())
                }
                val bytesRead = try {
                    channel.position(position - starts[index])
                    channel.read(dst)
                } finally {
                    dst.limit(limit)
                }
                if (bytesRead > 0) {
                    if (trackedFile != null && trackedIndex != index) {
                        trackedIndex = index
                        readingVolumes[trackedFile] = volumes[index]
                    }
                    position += bytesRead
                    return bytesRead
                }
                if (bytesRead == -1) {
                    throw IOException("Volume is shorter than it was: ${volumes[index]}")
                }
            }
            return -1
        }

        override fun write(src: ByteBuffer): Int {
            throw NonWritableChannelException()
        }

        @Throws(IOException::class)
        override fun position(): Long {
            ensureOpen()
            return position
        }

        @Throws(IOException::class)
        override fun position(newPosition: Long): SeekableByteChannel {
            ensureOpen()
            require(newPosition >= 0) { "newPosition $newPosition is negative" }
            position = newPosition
            return this
        }

        @Throws(IOException::class)
        override fun size(): Long {
            ensureOpen()
            return starts[volumes.size]
        }

        override fun truncate(size: Long): SeekableByteChannel {
            throw NonWritableChannelException()
        }

        override fun isOpen(): Boolean = isOpen

        @Throws(IOException::class)
        override fun close() {
            if (!isOpen) {
                return
            }
            isOpen = false
            if (trackedFile != null) {
                readingVolumes.remove(trackedFile)
            }
            var exception: IOException? = null
            for (channel in channels) {
                try {
                    channel?.close()
                } catch (e: IOException) {
                    if (exception == null) {
                        exception = e
                    }
                }
            }
            exception?.let { throw it }
        }

        @Throws(ClosedChannelException::class)
        private fun ensureOpen() {
            if (!isOpen) {
                throw ClosedChannelException()
            }
        }
    }
}
