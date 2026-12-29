/*
 * 白い熊 fork (skui): the tag list — an Org file whose path is a setting (SkTagList reads
 * it). 白い熊 自由作業盤 reads the same file, so both apps offer the same tags.
 *
 * The file is only ever written when 白い熊 confirms an addition, and then whole, through
 * a ".part" file beside it.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import java.io.File
import me.zhanghai.android.files.app.application

object SkTagStore {
    private const val KEY_PATH = "tag_list_path"

    private val prefs by lazy {
        application.getSharedPreferences("sk_ui", Context.MODE_PRIVATE)
    }

    private var cached: List<SkTag> = emptyList()
    private var cachedOf = ""

    /** The path of the tag list file; empty while none is chosen. */
    var path: String
        get() = prefs.getString(KEY_PATH, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_PATH, value.trim()).apply()
        }

    val hasFile: Boolean
        get() = path.isNotEmpty() && File(path).isFile

    /** The tags of the list; read again when the file has changed. Empty without a file. */
    @Synchronized
    fun tags(): List<SkTag> {
        val path = path
        if (path.isEmpty()) {
            return emptyList()
        }
        val file = File(path)
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != cachedOf) {
            cached = try {
                SkTagList.parse(file.readText())
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
            cachedOf = state
        }
        return cached
    }

    /** Adds the tags to the end of the file. False when it could not be written. */
    @Synchronized
    fun add(tags: List<String>): Boolean {
        val file = File(path)
        if (path.isEmpty() || !file.isFile || tags.isEmpty()) {
            return false
        }
        return try {
            val text = SkTagList.append(file.readText(), tags)
            val part = File(file.parentFile, file.name + ".part")
            part.writeText(text)
            if (!part.renameTo(file)) {
                part.delete()
                false
            } else {
                cachedOf = ""
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
