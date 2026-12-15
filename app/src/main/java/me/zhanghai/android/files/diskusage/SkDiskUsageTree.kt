/*
 * 白い熊 fork: the result of a disk-usage scan — a tree of the files and directories under one
 * root, each with its sizes.
 *
 * Plain Kotlin with no Android in it, so that the walk can be checked on the PC against `du`.
 */

package me.zhanghai.android.files.diskusage

/** One file or directory of a scan. A directory's numbers are the sums over everything in it. */
class SkDuNode(
    val name: String,
    var parent: SkDuNode?,
    val isDirectory: Boolean
) {
    /** Bytes the item takes on the disk (blocks × 512). */
    var allocated: Long = 0
    /** Bytes the item says it holds (its length). */
    var apparent: Long = 0
    /** Files under a directory, or 1 for a file. */
    var fileCount: Long = 0
    /** The newest change under a directory, or the file's own, in milliseconds. */
    var lastModified: Long = 0
    /** A directory that could not be listed (no permission); its numbers are unknown. */
    var isUnreadable: Boolean = false
    /** A directory on another file system, which the scan does not enter. */
    var isOtherVolume: Boolean = false
    var children: ArrayList<SkDuNode>? = if (isDirectory) ArrayList() else null

    val path: String
        get() {
            val parent = parent ?: return name
            val parentPath = parent.path
            return if (parentPath.endsWith('/')) parentPath + name else "$parentPath/$name"
        }

    fun size(apparentSize: Boolean): Long = if (apparentSize) apparent else allocated

    /** Takes this node out of its parent, and its numbers out of every directory above it. */
    fun detach() {
        val parent = parent ?: return
        parent.children?.remove(this)
        var node: SkDuNode? = parent
        while (node != null) {
            node.allocated -= allocated
            node.apparent -= apparent
            node.fileCount -= fileCount
            node = node.parent
        }
        this.parent = null
    }

    /** Every file under this node, depth first. */
    fun forEachFile(action: (SkDuNode) -> Unit) {
        val stack = ArrayDeque<SkDuNode>()
        stack.addLast(this)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val children = node.children
            if (children == null) {
                action(node)
            } else {
                children.forEach { stack.addLast(it) }
            }
        }
    }

    /** The node at [path] under this one (which must be a root whose name is a path), or null. */
    fun find(path: String): SkDuNode? {
        val rootPath = this.path
        if (path == rootPath) {
            return this
        }
        val prefix = if (rootPath.endsWith('/')) rootPath else "$rootPath/"
        if (!path.startsWith(prefix)) {
            return null
        }
        var node = this
        for (name in path.substring(prefix.length).split('/')) {
            if (name.isEmpty()) {
                continue
            }
            node = node.children?.firstOrNull { it.name == name } ?: return null
        }
        return node
    }
}

/** What the scan needs of a file system; the app answers with syscalls, a test with java.io. */
interface SkDuFileSystem {
    class Stat(
        val device: Long,
        val inode: Long,
        val isDirectory: Boolean,
        val isSymbolicLink: Boolean,
        val linkCount: Long,
        val size: Long,
        val blocks: Long,
        val lastModifiedMillis: Long
    )

    /** The item at [path], not following a symbolic link; null when it cannot be read. */
    fun lstat(path: String): Stat?

    /** The names in the directory at [path] (no "." or ".."); null when it cannot be listed. */
    fun list(path: String): List<String>?
}

class SkDuProgress(val files: Long, val bytes: Long, val directory: String)

/**
 * Walks [rootPath] and builds its tree. Symbolic links are counted as themselves and never
 * followed; a file with several hard links is counted once; a directory on another file system
 * is shown but not entered. [isCancelled] is asked between items; [onProgress] is called about
 * every [progressIntervalMillis].
 */
class SkDuScanner(
    private val fileSystem: SkDuFileSystem,
    private val isCancelled: () -> Boolean = { false },
    private val progressIntervalMillis: Long = 100,
    private val onProgress: (SkDuProgress) -> Unit = {}
) {
    class CancelledException : Exception()

    private val seenLinks = HashSet<Pair<Long, Long>>()
    private var files = 0L
    private var bytes = 0L
    private var lastProgress = 0L

    fun scan(rootPath: String): SkDuNode {
        val rootStat = fileSystem.lstat(rootPath)
        val root = SkDuNode(rootPath, null, rootStat?.isDirectory ?: true)
        if (rootStat == null) {
            root.isUnreadable = true
            return root
        }
        if (!rootStat.isDirectory) {
            fill(root, rootStat)
            return root
        }
        // A directory's own length (its entry table) is not counted as apparent size, as `du`
        // does not count it.
        root.allocated = rootStat.blocks * 512
        root.lastModified = rootStat.lastModifiedMillis
        walk(root, rootPath, rootStat.device)
        return root
    }

    // Iterative, so that a deep tree cannot overflow the stack: directories are entered in
    // order, and each one's sums are added to its parent when all of it has been walked.
    private fun walk(root: SkDuNode, rootPath: String, device: Long) {
        class Frame(val node: SkDuNode, val path: String, val names: List<String>) {
            var index = 0
        }
        val stack = ArrayDeque<Frame>()
        val rootNames = fileSystem.list(rootPath)
        if (rootNames == null) {
            root.isUnreadable = true
            return
        }
        stack.addLast(Frame(root, rootPath, rootNames))
        while (stack.isNotEmpty()) {
            if (isCancelled()) {
                throw CancelledException()
            }
            val frame = stack.last()
            if (frame.index >= frame.names.size) {
                stack.removeLast()
                frame.node.children?.trimToSize()
                frame.node.parent?.let { addTo(it, frame.node) }
                continue
            }
            val name = frame.names[frame.index++]
            val path = if (frame.path.endsWith('/')) frame.path + name else frame.path + "/" + name
            val stat = fileSystem.lstat(path) ?: continue
            if (stat.isDirectory) {
                val child = SkDuNode(name, frame.node, true)
                frame.node.children!!.add(child)
                child.allocated = stat.blocks * 512
                child.lastModified = stat.lastModifiedMillis
                if (stat.device != device) {
                    child.isOtherVolume = true
                    child.allocated = 0
                    child.apparent = 0
                    addTo(frame.node, child)
                    continue
                }
                val names = fileSystem.list(path)
                if (names == null) {
                    child.isUnreadable = true
                    addTo(frame.node, child)
                    continue
                }
                stack.addLast(Frame(child, path, names))
                reportProgress(path)
            } else {
                if (stat.linkCount > 1 && !seenLinks.add(stat.device to stat.inode)) {
                    continue
                }
                val child = SkDuNode(name, frame.node, false)
                fill(child, stat)
                frame.node.children!!.add(child)
                addTo(frame.node, child)
                files++
                bytes += child.allocated
            }
        }
    }

    private fun fill(node: SkDuNode, stat: SkDuFileSystem.Stat) {
        node.allocated = stat.blocks * 512
        node.apparent = stat.size
        node.fileCount = 1
        node.lastModified = stat.lastModifiedMillis
    }

    private fun addTo(parent: SkDuNode, child: SkDuNode) {
        parent.allocated += child.allocated
        parent.apparent += child.apparent
        parent.fileCount += child.fileCount
        if (child.lastModified > parent.lastModified) {
            parent.lastModified = child.lastModified
        }
    }

    private fun reportProgress(directory: String) {
        val now = System.currentTimeMillis()
        if (now - lastProgress >= progressIntervalMillis) {
            lastProgress = now
            onProgress(SkDuProgress(files, bytes, directory))
        }
    }
}
