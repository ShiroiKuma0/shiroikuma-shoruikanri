/*
 * 白い熊 fork: "Clean old versions" — find the builds in a directory that a newer build of the same
 * app makes redundant, and offer them for deletion.
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import android.content.pm.PackageInfo
import android.graphics.drawable.Drawable
import android.text.format.Formatter
import java.io.File
import java.math.BigInteger

/**
 * Build files are named `<app>_<version>[_<abi>][-unsigned].<ext>`, e.g.
 * `shiroikuma-moji_0.1.0+003_arm64-v8a.apk`. Files of one app, ABI, signedness and extension form
 * a group; every file of a group but the newest is an old version.
 *
 * Which is newest: for APKs of one package, the higher version code (our forks raise it with every
 * build); otherwise the version in the name, compared part by part with numbers as numbers — which
 * also orders the git-pinned versions (`2.9.0+2026-12-19.06-27.ga48c6881+000`) by their base date.
 */
object SkOldVersions {

    /** The last scan (directory, groups), so the dialog need not scan again. */
    @Volatile
    var cached: Pair<String, List<Group>>? = null

    class Build(val file: File, val version: String) {
        val size = file.length()
        val lastModified = file.lastModified()
    }

    /** One app's builds: [olds] oldest first, then the one that stays. */
    class Group(
        val label: String,
        val kind: String,
        val icon: Drawable?,
        val olds: List<Build>,
        val kept: Build
    )

    private val EXTENSIONS = setOf(
        "apk", "apks", "apkm", "xapk", "aab", "xpi", "deb", "rpm", "zip", "appimage", "exe", "msi"
    )

    private val ABI = Regex("_(arm64-v8a|armeabi-v7a|x86_64|x86|universal)$")

    // A version starts with a number and a dot, or starts with a number and ends with our build
    // counter, as Jami's does: `20261218-01+2026-12-30.04-38.g0baf08cb+004`. A name with a date
    // alone, “backup_20261220_165805.zip”, is no build.
    private val VERSION = Regex("^\\d+\\.\\d+.*|^\\d.*\\+\\d{3,}$")

    private class Entry(
        val file: File,
        val key: String,
        val app: String,
        val kind: String,
        val version: String,
        var packageName: String? = null,
        var versionCode: Long = -1
    )

    /** Runs on a background thread: it reads the manifests of the APKs. */
    fun find(context: Context, directory: File): List<Group> {
        val files = directory.listFiles() ?: return emptyList()
        val groups = files
            .filter { it.isFile && !it.name.startsWith(".") }
            .mapNotNull { parse(it) }
            .groupBy { it.key }
            .values
            .filter { it.size > 1 }
        val result = mutableListOf<Group>()
        for (group in groups) {
            val sorted = sort(context, group)
            val newest = sorted.last()
            var label = newest.app.removePrefix("shiroikuma-")
            var icon: Drawable? = null
            if (newest.file.name.endsWith(".apk", true)) {
                try {
                    val packageManager = context.packageManager
                    packageManager.getPackageArchiveInfo(newest.file.path, 0)?.applicationInfo
                        ?.let { info ->
                            info.sourceDir = newest.file.path
                            info.publicSourceDir = newest.file.path
                            label = info.loadLabel(packageManager).toString()
                            icon = info.loadIcon(packageManager)
                        }
                } catch (e: Exception) {
                    // The name stands in for the label, the generic icon for the app's own.
                }
            }
            result += Group(
                label, newest.kind, icon,
                sorted.dropLast(1).map { Build(it.file, it.version) },
                Build(newest.file, newest.version)
            )
        }
        return result.sortedBy { it.label.lowercase() }
    }

    private fun parse(file: File): Entry? {
        val name = file.name
        val dot = name.lastIndexOf('.')
        if (dot <= 0) {
            return null
        }
        val extension = name.substring(dot + 1).lowercase()
        if (extension !in EXTENSIONS) {
            return null
        }
        var base = name.substring(0, dot)
        val unsigned = base.endsWith("-unsigned")
        if (unsigned) {
            base = base.removeSuffix("-unsigned")
        }
        val abi = ABI.find(base)?.groupValues?.get(1) ?: ""
        if (abi.isNotEmpty()) {
            base = base.substring(0, base.length - abi.length - 1)
        }
        val underscore = base.indexOf('_')
        if (underscore <= 0) {
            return null
        }
        val app = base.substring(0, underscore)
        val version = base.substring(underscore + 1)
        if (!VERSION.matches(version)) {
            return null
        }
        val kind = listOfNotNull(
            extension, abi.ifEmpty { null }, if (unsigned) "unsigned" else null
        ).joinToString(" · ")
        return Entry(
            file, "$app\u0000$abi\u0000$unsigned\u0000$extension", app, kind, version
        )
    }

    private fun sort(context: Context, group: List<Entry>): List<Entry> {
        if (group.all { it.file.name.endsWith(".apk", true) }) {
            group.forEach { readPackage(context, it) }
            val packageName = group.first().packageName
            if (packageName != null && group.all { it.packageName == packageName }) {
                return group.sortedWith(
                    compareBy<Entry> { it.versionCode }
                        .thenComparator { a, b -> compareVersions(a.version, b.version) }
                )
            }
        }
        return group.sortedWith { a, b -> compareVersions(a.version, b.version) }
    }

    private fun readPackage(context: Context, entry: Entry) {
        val info: PackageInfo = try {
            context.packageManager.getPackageArchiveInfo(entry.file.path, 0)
        } catch (e: Exception) {
            null
        } ?: return
        entry.packageName = info.packageName
        entry.versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private val TOKEN = Regex("\\d+|\\D+")

    /** Natural order: runs of digits compare as numbers, everything else as text. */
    fun compareVersions(a: String, b: String): Int {
        val ta = TOKEN.findAll(a).map { it.value }.toList()
        val tb = TOKEN.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(ta.size, tb.size)) {
            val x = ta[i]
            val y = tb[i]
            val xNumber = x[0].isDigit()
            val yNumber = y[0].isDigit()
            val c = when {
                xNumber && yNumber -> BigInteger(x).compareTo(BigInteger(y))
                xNumber -> 1
                yNumber -> -1
                else -> x.compareTo(y)
            }
            if (c != 0) {
                return c
            }
        }
        return ta.size.compareTo(tb.size)
    }

    fun formatSize(context: Context, bytes: Long): String = Formatter.formatFileSize(context, bytes)

    enum class Part { VERSION, DATE, HASH, BUILD }

    class Segment(val part: Part, val text: String)

    private val PIN = Regex("^(\\d{4}-\\d\\d-\\d\\d)\\.(\\d\\d)-(\\d\\d)\\.(g[0-9a-f]+)$")

    /**
     * A version cut into what the eye compares: `2.9.0+2026-12-20.14-06.g72c5a098+000` is the
     * version 2.9.0, the base date 2026-12-20 14:06, the commit g72c5a098 and the build +000.
     */
    fun segments(version: String): List<Segment> {
        val parts = version.split('+')
        val segments = mutableListOf<Segment>()
        parts.forEachIndexed { index, part ->
            val pin = PIN.matchEntire(part)
            when {
                index == 0 -> segments += Segment(Part.VERSION, part)
                pin != null -> {
                    val (date, hour, minute, hash) = pin.destructured
                    segments += Segment(Part.DATE, "$date $hour:$minute")
                    segments += Segment(Part.HASH, hash)
                }
                index == parts.lastIndex -> segments += Segment(Part.BUILD, "+$part")
                else -> segments += Segment(Part.VERSION, part)
            }
        }
        return segments
    }
}
