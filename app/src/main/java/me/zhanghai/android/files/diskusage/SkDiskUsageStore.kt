/*
 * 白い熊 fork: the disk-usage scans of the process — one per root, kept while the process lives
 * and saved to the app's cache directory, so that the screen opens at once with the last scan
 * and its age. A scan runs in the process's own scope: leaving the screen does not stop it.
 */

package me.zhanghai.android.files.diskusage

import android.system.OsConstants
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.provider.common.toByteString
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.provider.linux.syscall.Syscall
import me.zhanghai.android.files.provider.linux.syscall.SyscallException
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** The device's own file system, through the app's syscalls. */
object SkDuLinuxFileSystem : SkDuFileSystem {
    override fun lstat(path: String): SkDuFileSystem.Stat? =
        try {
            val stat = Syscall.lstat(path.toByteString())
            SkDuFileSystem.Stat(
                stat.st_dev, stat.st_ino, OsConstants.S_ISDIR(stat.st_mode),
                OsConstants.S_ISLNK(stat.st_mode), stat.st_nlink, stat.st_size, stat.st_blocks,
                stat.st_mtim.tv_sec * 1000 + stat.st_mtim.tv_nsec / 1_000_000
            )
        } catch (e: SyscallException) {
            null
        }

    override fun list(path: String): List<String>? {
        val dir = try {
            Syscall.opendir(path.toByteString())
        } catch (e: SyscallException) {
            return null
        }
        try {
            val names = ArrayList<String>()
            while (true) {
                val entry = try {
                    Syscall.readdir(dir)
                } catch (e: SyscallException) {
                    break
                } ?: break
                val name = entry.d_name.toString()
                if (name != "." && name != "..") {
                    names += name
                }
            }
            return names
        } finally {
            try {
                Syscall.closedir(dir)
            } catch (ignored: SyscallException) {
            }
        }
    }
}

sealed class SkDuState {
    /** No scan, and none saved. */
    object None : SkDuState()
    /** A saved scan is being read. */
    object Loading : SkDuState()
    class Scanning(val progress: SkDuProgress?) : SkDuState()
    class Done(val root: SkDuNode, val scannedAt: Long) : SkDuState()
    object Cancelled : SkDuState()
}

object SkDiskUsageStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val states = HashMap<String, MutableLiveData<SkDuState>>()
    private val jobs = HashMap<String, Job>()

    @Synchronized
    fun state(rootPath: String): LiveData<SkDuState> =
        states.getOrPut(rootPath) {
            if (!file(rootPath).isFile) {
                return@getOrPut MutableLiveData<SkDuState>(SkDuState.None)
            }
            MutableLiveData<SkDuState>(SkDuState.Loading).also { data ->
                // The saved scan, read in the background; a scan started meanwhile wins. Until it
                // is read the state is Loading, so that nobody starts a scan for nothing.
                scope.launch {
                    val saved = load(rootPath)
                    synchronized(this@SkDiskUsageStore) {
                        if (data.value === SkDuState.Loading) {
                            data.postValue(saved ?: SkDuState.None)
                        }
                    }
                }
            }
        }

    /**
     * The root to show [path] under: the deepest root that holds it among the scans known —
     * running, finished, or saved and still being read — or null when none does.
     */
    @Synchronized
    fun rootFor(path: String): String? {
        warmUp()
        return states.keys.filter { it == path || path.startsWith(if (it.endsWith('/')) it else "$it/") }
            .maxByOrNull { it.length }
    }

    private fun data(rootPath: String) = state(rootPath) as MutableLiveData<SkDuState>

    @Synchronized
    fun isScanning(rootPath: String): Boolean = jobs[rootPath]?.isActive == true

    @Synchronized
    fun scan(rootPath: String) {
        if (isScanning(rootPath)) {
            return
        }
        val data = data(rootPath)
        data.value = SkDuState.Scanning(null)
        jobs[rootPath] = scope.launch {
            val job = coroutineContext[Job]!!
            val scanner = SkDuScanner(SkDuLinuxFileSystem, { !job.isActive }) {
                data.postValue(SkDuState.Scanning(it))
            }
            val result = try {
                scanner.scan(rootPath)
            } catch (e: SkDuScanner.CancelledException) {
                data.postValue(SkDuState.Cancelled)
                return@launch
            }
            val done = SkDuState.Done(result, System.currentTimeMillis())
            if (isActive) {
                data.postValue(done)
                save(rootPath, done)
            }
        }
    }

    @Synchronized
    fun cancel(rootPath: String) {
        jobs.remove(rootPath)?.cancel()
        val data = data(rootPath)
        if (data.value is SkDuState.Scanning) {
            data.value = SkDuState.Cancelled
        }
    }

    /** After nodes were taken out of a scan (deleted): tell the observers, save it again. */
    fun changed(rootPath: String) {
        val done = data(rootPath).value as? SkDuState.Done ?: return
        val updated = SkDuState.Done(done.root, done.scannedAt)
        data(rootPath).value = updated
        scope.launch { save(rootPath, updated) }
    }

    /** The newest finished scan whose tree holds [path], with the node for it. */
    @Synchronized
    fun findCovering(path: String): Pair<String, SkDuNode>? {
        var best: Pair<String, SkDuNode>? = null
        for ((rootPath, data) in states) {
            val done = data.value as? SkDuState.Done ?: continue
            val node = done.root.find(path) ?: continue
            if (best == null || rootPath.length > best.first.length) {
                best = rootPath to node
            }
        }
        return best
    }

    /** Whether sizes are shown as the files' length rather than the space they take. */
    val isApparentSize: Boolean
        get() = application.getSharedPreferences("sk_ui", android.content.Context.MODE_PRIVATE)
            .getBoolean("disk_usage_apparent", false)

    private var isWarm = false

    /**
     * Starts reading every saved scan in the background — once per process — so that the file
     * list has the directories' sizes and the screen finds the scan that holds a directory.
     */
    @Synchronized
    fun warmUp() {
        if (isWarm) {
            return
        }
        isWarm = true
        migrateFromCache()
        for (file in directory().listFiles().orEmpty()) {
            if (file.name.endsWith(".tmp")) {
                file.delete()
                continue
            }
            readRootPath(file)?.let { state(it) }
        }
    }

    // Up to 1.7.5+030 the scans were saved in the cache directory, which Android empties when
    // storage runs low; they are moved to the app's own files.
    private fun migrateFromCache() {
        val old = File(application.cacheDir, DIRECTORY)
        val files = old.listFiles() ?: return
        val directory = directory()
        directory.mkdirs()
        for (file in files) {
            if (!file.name.endsWith(".tmp")) {
                file.renameTo(File(directory, file.name))
            }
        }
        old.deleteRecursively()
    }

    /** The root a saved scan is of, read from its header alone. */
    private fun readRootPath(file: File): String? =
        try {
            DataInputStream(BufferedInputStream(file.inputStream(), 4096)).use { input ->
                if (input.readInt() != MAGIC || input.readInt() != VERSION) null else input.readUTF()
            }
        } catch (e: IOException) {
            null
        }

    /**
     * The size of the directory at [path] from a finished scan that holds it, or null. The file
     * list shows it for a directory and sorts by it.
     */
    fun directorySize(path: java8.nio.file.Path): Long? {
        if (!path.isLinuxPath) {
            return null
        }
        val node = findCovering(path.toFile().path)?.second ?: return null
        if (!node.isDirectory || node.isUnreadable || node.isOtherVolume) {
            return null
        }
        return node.size(isApparentSize)
    }

    // The saved form: a header, then every node in pre-order.
    private const val MAGIC = 0x534B4455 // "SKDU"
    private const val VERSION = 1

    private const val DIRECTORY = "sk_disk_usage"

    private fun directory(): File = File(application.filesDir, DIRECTORY)

    private fun file(rootPath: String): File =
        File(directory(), rootPath.hashCode().toUInt().toString(16))

    private fun save(rootPath: String, done: SkDuState.Done) {
        val file = file(rootPath)
        file.parentFile?.mkdirs()
        val temp = File(file.path + ".tmp")
        try {
            DataOutputStream(BufferedOutputStream(temp.outputStream(), 1 shl 16)).use { out ->
                out.writeInt(MAGIC)
                out.writeInt(VERSION)
                out.writeUTF(rootPath)
                out.writeLong(done.scannedAt)
                val stack = ArrayDeque<SkDuNode>()
                stack.addLast(done.root)
                while (stack.isNotEmpty()) {
                    val node = stack.removeLast()
                    out.writeUTF(node.name)
                    var flags = 0
                    if (node.isDirectory) flags = flags or 1
                    if (node.isUnreadable) flags = flags or 2
                    if (node.isOtherVolume) flags = flags or 4
                    out.writeByte(flags)
                    out.writeLong(node.allocated)
                    out.writeLong(node.apparent)
                    out.writeLong(node.fileCount)
                    out.writeLong(node.lastModified)
                    val children = node.children
                    out.writeInt(children?.size ?: 0)
                    children?.asReversed()?.forEach { stack.addLast(it) }
                }
            }
            if (!temp.renameTo(file)) {
                temp.delete()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            temp.delete()
        }
    }

    private fun load(rootPath: String): SkDuState.Done? {
        val file = file(rootPath)
        if (!file.isFile) {
            return null
        }
        return try {
            DataInputStream(BufferedInputStream(file.inputStream(), 1 shl 16)).use { input ->
                if (input.readInt() != MAGIC || input.readInt() != VERSION ||
                    input.readUTF() != rootPath) {
                    return null
                }
                val scannedAt = input.readLong()
                fun readNode(parent: SkDuNode?): Pair<SkDuNode, Int> {
                    val name = input.readUTF()
                    val flags = input.readByte().toInt()
                    val node = SkDuNode(name, parent, flags and 1 != 0)
                    node.isUnreadable = flags and 2 != 0
                    node.isOtherVolume = flags and 4 != 0
                    node.allocated = input.readLong()
                    node.apparent = input.readLong()
                    node.fileCount = input.readLong()
                    node.lastModified = input.readLong()
                    return node to input.readInt()
                }
                // Pre-order with child counts, read back without recursion.
                val (root, rootCount) = readNode(null)
                class Open(val node: SkDuNode, var left: Int)
                val stack = ArrayDeque<Open>()
                stack.addLast(Open(root, rootCount))
                while (stack.isNotEmpty()) {
                    val open = stack.last()
                    if (open.left == 0) {
                        stack.removeLast()
                        open.node.children?.trimToSize()
                        continue
                    }
                    open.left--
                    val (child, count) = readNode(open.node)
                    open.node.children!!.add(child)
                    if (count > 0) {
                        stack.addLast(Open(child, count))
                    }
                }
                SkDuState.Done(root, scannedAt)
            }
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }
}
