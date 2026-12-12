/*
 * 白い熊 fork: apps provider — the installed apps, each under the file name it is copied out as.
 *
 * The name is "<label>_<version>.apk" for an app of one APK and "<label>_<version>.apks" for an
 * app with split APKs. Two apps that would get the same name both carry their package name too.
 * The names are worked out over every installed app, whatever the "show system apps" switch
 * says, so that a name means the same app with the switch on and off.
 */

package me.zhanghai.android.files.provider.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.app.packageManager
import java.io.File
import java.util.Locale

internal class AppEntry(
    val packageName: String,
    val fileName: String,
    // The base APK first, then the split APKs.
    val files: List<File>,
    val isSystem: Boolean,
    val lastModifiedMillis: Long
) {
    val isBundle: Boolean
        get() = files.size > 1

    val size: Long
        get() = if (isBundle) ApksImage.sizeOf(files) else files[0].length()

    fun openImage(): ApksImage =
        if (isBundle) ApksImage.ofBundle(files) else ApksImage.ofFile(files[0])
}

internal object AppsCatalog {
    private const val PREFERENCES = "sk_ui"
    private const val KEY_SHOW_SYSTEM = "apps_show_system"

    // A label can be anything; a file name must survive FAT, SMB and the like.
    private val FORBIDDEN = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private const val MAX_LABEL_LENGTH = 80
    private const val MAX_VERSION_LENGTH = 40

    @Volatile
    private var entries: Map<String, AppEntry>? = null

    var showSystem: Boolean
        get() =
            application.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getBoolean(KEY_SHOW_SYSTEM, false)
        set(value) {
            application.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_SHOW_SYSTEM, value).apply()
        }

    fun invalidate() {
        entries = null
    }

    /** Every installed app by file name, read anew. */
    fun load(): Map<String, AppEntry> {
        class Raw(
            val packageName: String,
            val baseName: String,
            val files: List<File>,
            val isSystem: Boolean,
            val lastModifiedMillis: Long
        )

        val packageManager = packageManager
        val raws = packageManager.getInstalledPackages(0).mapNotNull { packageInfo ->
            val applicationInfo = packageInfo.applicationInfo ?: return@mapNotNull null
            val sourceDir = applicationInfo.publicSourceDir ?: applicationInfo.sourceDir
                ?: return@mapNotNull null
            val splitDirs = applicationInfo.splitPublicSourceDirs
                ?: applicationInfo.splitSourceDirs ?: emptyArray()
            val files = listOf(File(sourceDir)) + splitDirs.map { File(it) }
            val label = clean(applicationInfo.loadLabel(packageManager).toString())
                .take(MAX_LABEL_LENGTH).trim().ifEmpty { packageInfo.packageName }
            val version = clean(packageInfo.versionName.orEmpty()).take(MAX_VERSION_LENGTH).trim()
            val flags = applicationInfo.flags
            // A system app that was updated lives in /data like any other and is as much worth
            // keeping a copy of.
            val isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
            Raw(
                packageInfo.packageName, if (version.isEmpty()) label else "${label}_$version",
                files, isSystem, packageInfo.lastUpdateTime
            )
        }
        val taken = raws.groupingBy { it.baseName.lowercase(Locale.ROOT) }.eachCount()
        val entries = LinkedHashMap<String, AppEntry>()
        for (raw in raws) {
            val extension = if (raw.files.size > 1) "apks" else "apk"
            val isUnique = taken[raw.baseName.lowercase(Locale.ROOT)] == 1
            val baseName = if (isUnique) raw.baseName else "${raw.baseName}_${raw.packageName}"
            val fileName = "$baseName.$extension"
            entries[fileName] = AppEntry(
                raw.packageName, fileName, raw.files, raw.isSystem, raw.lastModifiedMillis
            )
        }
        this.entries = entries
        return entries
    }

    /** The app with this file name; null if there is none (any more). */
    fun get(fileName: String): AppEntry? {
        entries?.get(fileName)?.let { return it }
        // Not loaded yet, or installed since.
        return load()[fileName]
    }

    private fun clean(text: String): String = text.replace(FORBIDDEN, "_").trim().trim('.')
}
