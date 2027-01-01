/*
 * 白い熊 fork (skui): the custom share dialog's data — the manual row order,
 * plus the AutoShare command-receiver coordinates used to jump straight into
 * AutoShare's command chooser.
 *
 * Order: every row of the share dialog (Termux script targets, the AutoShare
 * row, every share activity) has a stable key, and [order] holds those keys in
 * the order they were dragged into. A row whose key isn't in the list — a newly
 * installed app — keeps its natural place and follows the ordered ones.
 *
 * The stored order spans every file type, while one dialog only ever shows the
 * handlers of the type being shared, so [saveOrder] merges rather than
 * overwrites: keys that aren't on screen right now stay anchored behind the row
 * they used to follow.
 *
 * [links] are the direct targets added to the dialog: one destination inside another app each
 * (SkShareDestination). They are the dialog's own, apart from the quick targets, so that removing
 * one here leaves the quick bar as it is. [edits] is what was changed on a pill, of an app or a
 * direct target alike, by its key. [hidden] holds the keys of the rows taken off the dialog.
 *
 * [pinnedComponents] is the legacy pin-to-top list from before rows could be
 * dragged. It is still honoured as the *default* order, so old pins keep their
 * place until the first drag, but nothing writes it any more.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import android.content.SharedPreferences
import me.zhanghai.android.files.app.application
import android.graphics.drawable.Drawable
import androidx.core.content.edit
import me.zhanghai.android.files.R
import org.json.JSONArray
import org.json.JSONObject

object SkShare {
    const val AUTOSHARE_PACKAGE = "com.joaomgcd.autoshare"
    const val AUTOSHARE_COMMAND_ACTIVITY =
        "com.joaomgcd.autoshare.activity.ActivityReceiveShareCommand"

    private const val KEY_PINNED = "pinned"
    private const val KEY_ORDER = "order"
    private const val KEY_LINKS = "links"
    private const val KEY_HIDDEN = "hidden"
    private const val KEY_EDITS = "edits"

    private val prefs: SharedPreferences by lazy {
        application.getSharedPreferences("sk_share", Context.MODE_PRIVATE)
    }

    private fun getList(key: String): List<String> =
        try {
            val array = JSONArray(prefs.getString(key, "[]"))
            (0 until array.length()).map { array.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }

    private fun putList(key: String, value: List<String>) {
        prefs.edit()
            .putString(key, JSONArray().apply { value.forEach { put(it) } }.toString())
            .apply()
    }

    val pinnedComponents: List<String>
        get() = getList(KEY_PINNED)

    val order: List<String>
        get() = getList(KEY_ORDER)

    /**
     * A direct target; [destination] is the other app's own text, never read. [name] and [picture]
     * are what the app called it and gave with it when it was chosen: what was changed in the
     * editor is an [Edit]. The picture is a small PNG in Base64, kept here so that it travels in
     * the export.
     */
    class Link(
        val packageName: String,
        val destination: String,
        val name: String,
        val picture: String? = null
    ) {
        val key: String
            get() = "link:$packageName:$destination"

        fun pictureDrawable(context: Context): Drawable? =
            picture?.let { SkSharePicture.decode(context, it) }

        companion object {
            fun of(context: Context, packageName: String, picked: SkShareDestination.Picked) =
                Link(
                    packageName, picked.value,
                    picked.label ?: context.getString(R.string.sk_share_link_unnamed),
                    picked.picture
                )
        }
    }

    /**
     * What was changed on a pill in its editor (SkShareEditor), only what differs from the pill as
     * it is by itself: null means its own. [icon] is a glyph key of [SkQuickTargets.GLYPHS];
     * [picture] stands in its place: a PNG in Base64 (SkSharePicture), of an app's icon or of a
     * picture of one's own.
     */
    class Edit(
        val name: String?,
        val icon: String?,
        val color: Int?,
        val colorsFrame: Boolean,
        val colorsText: Boolean,
        val picture: String? = null,
        val isAppIcon: Boolean = false
    ) {
        val isChanged: Boolean
            get() = name != null || icon != null || color != null || picture != null
    }

    /** The edits by the key of their pill. That of an app that is gone stays: it may come back. */
    val edits: Map<String, Edit>
        get() = try {
            val json = JSONObject(prefs.getString(KEY_EDITS, "{}")!!)
            json.keys().asSequence().mapNotNull { key ->
                val edit = json.optJSONObject(key) ?: return@mapNotNull null
                key to Edit(
                    edit.optString("name").ifEmpty { null }, edit.optString("icon").ifEmpty { null },
                    if (edit.has("color")) edit.optInt("color") else null,
                    edit.optBoolean("frame"), edit.optBoolean("text"),
                    edit.optString("picture").ifEmpty { null }, edit.optBoolean("appIcon")
                )
            }.toMap()
        } catch (e: Exception) {
            emptyMap()
        }

    fun setEdit(key: String, edit: Edit?) {
        prefs.edit { putEdits(if (edit != null) edits + (key to edit) else edits - key) }
    }

    private fun SharedPreferences.Editor.putEdits(edits: Map<String, Edit>) {
        val json = JSONObject()
        for ((key, edit) in edits) {
            json.put(
                key,
                JSONObject().apply {
                    edit.name?.let { put("name", it) }
                    edit.icon?.let { put("icon", it) }
                    edit.color?.let { put("color", it) }
                    if (edit.colorsFrame) put("frame", true)
                    if (edit.colorsText) put("text", true)
                    edit.picture?.let { put("picture", it) }
                    if (edit.picture != null && edit.isAppIcon) put("appIcon", true)
                }
            )
        }
        putString(KEY_EDITS, json.toString())
    }

    private fun SharedPreferences.Editor.putKeys(name: String, keys: List<String>) {
        putString(name, JSONArray(keys).toString())
    }

    private fun SharedPreferences.Editor.putLinks(links: List<Link>) {
        val array = JSONArray()
        links.forEach {
            array.put(
                JSONObject().put("app", it.packageName).put("destination", it.destination)
                    .put("name", it.name).apply { it.picture?.let { put("picture", it) } }
            )
        }
        putString(KEY_LINKS, array.toString())
    }

    val links: List<Link>
        get() = try {
            val array = JSONArray(prefs.getString(KEY_LINKS, "[]"))
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                Link(
                    json.optString("app"), json.optString("destination"), json.optString("name"),
                    json.optString("picture").ifEmpty { null }
                ).takeIf { it.packageName.isNotEmpty() && it.destination.isNotEmpty() }
            }
        } catch (e: Exception) {
            emptyList()
        }

    /**
     * Puts [link] in the place of the one with [oldKey], or before all others when that is null.
     * With another destination the key is another one: its place in the order and its edits go
     * along, all in one write. Returns false, and writes nothing, when another pill has the
     * destination already.
     */
    fun saveLink(oldKey: String?, link: Link, edit: Edit?): Boolean {
        val key = link.key
        val list = links.toMutableList()
        if (key != oldKey && list.any { it.key == key }) {
            return false
        }
        val index = list.indexOfFirst { it.key == oldKey }
        if (index >= 0) list[index] = link else list += link
        var newOrder = order - key
        if (oldKey == null) {
            newOrder = listOf(key) + newOrder
        } else if (oldKey == key) {
            newOrder = order
        } else {
            newOrder = newOrder.map { if (it == oldKey) key else it }
        }
        var newEdits = edits - key
        oldKey?.let { newEdits = newEdits - it }
        if (edit != null) {
            newEdits = newEdits + (key to edit)
        }
        prefs.edit {
            putLinks(list)
            putKeys(KEY_ORDER, newOrder)
            putEdits(newEdits)
        }
        return true
    }

    fun removeLink(link: Link) {
        prefs.edit {
            putLinks(links.filter { it.key != link.key })
            putKeys(KEY_ORDER, order - link.key)
            putEdits(edits - link.key)
        }
    }

    /** A pill whose key is another one now, or, with null, that is gone for good. */
    fun moveKey(oldKey: String, newKey: String?) {
        if (oldKey == newKey) {
            return
        }
        val edit = edits[oldKey]
        var newEdits = edits - oldKey
        if (edit != null && newKey != null) {
            newEdits = newEdits + (newKey to edit)
        }
        prefs.edit {
            putKeys(
                KEY_ORDER,
                (if (newKey != null) order - newKey else order)
                    .mapNotNull { if (it == oldKey) newKey else it }
            )
            putEdits(newEdits)
        }
    }

    val hidden: List<String>
        get() = getList(KEY_HIDDEN)

    fun setHidden(key: String, isHidden: Boolean) {
        putList(KEY_HIDDEN, if (isHidden) hidden - key + key else hidden - key)
    }

    fun clearOrder() {
        prefs.edit().remove(KEY_ORDER).apply()
    }

    // Sort [items] into the manual order. Anything unknown keeps its natural
    // relative position, after the ordered rows (sortedBy is stable).
    fun <T> sortByOrder(items: List<T>, key: (T) -> String): List<T> {
        val positions = order.withIndex().associate { (index, orderKey) -> orderKey to index }
        if (positions.isEmpty()) {
            return items
        }
        return items.sortedBy { positions[key(it)] ?: Int.MAX_VALUE }
    }

    // Store [visible] — the rows of the dialog that just got rearranged — while
    // keeping every key that isn't showing right now (a handler of some other
    // file type) attached to the row it used to follow.
    fun saveOrder(visible: List<String>) {
        val visibleKeys = visible.toSet()
        val leading = mutableListOf<String>()
        val trailing = mutableMapOf<String, MutableList<String>>()
        var anchor: String? = null
        order.forEach { key ->
            if (key in visibleKeys) {
                anchor = key
            } else {
                val currentAnchor = anchor
                if (currentAnchor == null) {
                    leading += key
                } else {
                    trailing.getOrPut(currentAnchor) { mutableListOf() } += key
                }
            }
        }
        val merged = mutableListOf<String>()
        merged += leading
        visible.forEach { key ->
            merged += key
            trailing[key]?.let { merged += it }
        }
        putList(KEY_ORDER, merged)
    }
}
