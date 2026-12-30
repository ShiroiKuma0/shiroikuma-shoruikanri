/*
 * 白い熊 fork (skui): quick targets (クイック送り先) — one tap sends the selected files to a
 * fixed place: one share activity (no chooser), one Termux script, or a fixed directory to copy
 * or move them into.
 *
 * There is one library of targets. Two places show them, each its own subset in its own order:
 * the block at the top of a file's long-press menu (two columns of pills) and the quick bar
 * under the toolbar (a row of pills scrolling sideways). A target is defined once; editing it
 * changes it in both places.
 *
 * Every target has a kind, a destination, a name, an icon and a colour. The colour is the
 * kind's own (UI page → Quick targets: send blue, move yellow, copy dim yellow — send and move
 * are the main two; chosen with 白い熊 on 2026-12-25, keeping clear of green/orange/red pairs,
 * which 白い熊's eyes merge) unless the target sets its
 * own. A small badge on the icon repeats the kind.
 *
 * A share target can go one step further than the app: when the app offers a picker of its own
 * destinations (SkShareDestination — 白い熊 魔法絨毯 with its paired devices), the target keeps
 * the one chosen there and hands it over with the files, so that the app does not ask.
 *
 * A move can be undone: before the move starts, the job notes which names did not exist in the
 * target directory yet; once it has finished, a snackbar offers to move exactly those back.
 * Anything that was there before (a merged directory, a file kept under a new name) is never
 * moved back.
 *
 * Stored in the "sk_quick_targets" preferences, which Export/Import carries with the share
 * settings.
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import com.google.android.material.snackbar.Snackbar
import java.lang.ref.WeakReference
import java.util.UUID
import java8.nio.file.LinkOption
import java8.nio.file.Path
import java8.nio.file.Paths
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.fileProviderUri
import me.zhanghai.android.files.filejob.FileJobService
import me.zhanghai.android.files.provider.common.exists
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.util.createSendStreamIntent
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.startActivitySafe
import org.json.JSONArray
import org.json.JSONObject

enum class SkQuickKind(
    val key: String,
    @StringRes val labelRes: Int,
    @DrawableRes val badgeRes: Int,
    val slot: SkThemeSlot,
    val defaultIcon: String
) {
    SHARE(
        "share", R.string.sk_quick_kind_share, R.drawable.sk_share_icon_control_normal_24dp,
        SkThemeSlot.QUICK_SEND, SkQuickTargets.ICON_APP
    ),
    TERMUX(
        "termux", R.string.sk_quick_kind_termux, R.drawable.sk_ic_terminal,
        SkThemeSlot.QUICK_SEND, "terminal"
    ),
    COPY(
        "copy", R.string.sk_quick_kind_copy, R.drawable.copy_icon_control_normal_24dp,
        SkThemeSlot.QUICK_COPY, "folder"
    ),
    MOVE(
        "move", R.string.sk_quick_kind_move, R.drawable.sk_ic_q_move, SkThemeSlot.QUICK_MOVE,
        "move"
    );

    val isTransfer: Boolean
        get() = this == COPY || this == MOVE

    companion object {
        fun of(key: String?): SkQuickKind? = entries.firstOrNull { it.key == key }
    }
}

/** Where targets are shown; each place keeps its own list of target ids, in its own order. */
enum class SkQuickPlace(val key: String, @StringRes val labelRes: Int) {
    MENU("place_menu", R.string.sk_quick_place_menu),
    BAR("place_bar", R.string.sk_quick_place_bar)
}

class SkQuickTarget(
    val id: String,
    val kind: SkQuickKind,
    val name: String,
    /** A glyph key of [SkQuickTargets.GLYPHS], or [SkQuickTargets.ICON_APP]. */
    val icon: String,
    /** The target's own colour, or null for its kind's colour. */
    val color: Int?,
    /** SHARE: the flattened component of the activity. */
    val component: String? = null,
    /** TERMUX: the script; COPY / MOVE: the target directory. */
    val path: String? = null,
    /** TERMUX: run in the background instead of a terminal session. */
    val background: Boolean = false,
    /** SHARE: what the app's own picker gave us (SkShareDestination); never read, only handed back. */
    val destination: String? = null,
    /** SHARE: how the app calls [destination]; as it was when it was picked. */
    val destinationLabel: String? = null
) {
    val effectiveColor: Int
        get() = color ?: skColor(kind.slot)

    fun copy(
        kind: SkQuickKind = this.kind,
        name: String = this.name,
        icon: String = this.icon,
        color: Int? = this.color,
        component: String? = this.component,
        path: String? = this.path,
        background: Boolean = this.background,
        destination: String? = this.destination,
        destinationLabel: String? = this.destinationLabel
    ) = SkQuickTarget(
        id, kind, name, icon, color, component, path, background, destination, destinationLabel
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind.key)
        put("name", name)
        put("icon", icon)
        if (color != null) put("color", color)
        if (component != null) put("component", component)
        if (path != null) put("path", path)
        if (background) put("background", true)
        if (destination != null) put("destination", destination)
        if (destinationLabel != null) put("destinationLabel", destinationLabel)
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()

        fun fromJson(json: JSONObject): SkQuickTarget? {
            val kind = SkQuickKind.of(json.optString("kind")) ?: return null
            val id = json.optString("id").ifEmpty { return null }
            return SkQuickTarget(
                id, kind, json.optString("name"),
                json.optString("icon").ifEmpty { kind.defaultIcon },
                if (json.has("color")) json.optInt("color") else null,
                json.optString("component").ifEmpty { null },
                json.optString("path").ifEmpty { null },
                json.optBoolean("background", false),
                json.optString("destination").ifEmpty { null },
                json.optString("destinationLabel").ifEmpty { null }
            )
        }
    }
}

object SkQuickTargets {
    const val PREFS_NAME = "sk_quick_targets"
    const val ICON_APP = "app"

    private const val KEY_TARGETS = "targets"
    private const val KEY_BAR_SHOWN = "bar_shown"
    private const val KEY_BAR_LINES = "bar_lines"
    private const val KEY_TEXT_PERCENT = "text_percent"
    private const val KEY_PADDING_PERCENT = "padding_percent"
    const val MAX_BAR_LINES = 8
    const val MIN_PERCENT = 50
    const val MAX_PERCENT = 150
    private const val UNDO_DURATION_MS = 8000

    /** The glyphs a target can wear, in the order the editor offers them. */
    val GLYPHS: List<Pair<String, Int>> = listOf(
        "folder" to R.drawable.directory_icon_white_24dp,
        "move" to R.drawable.sk_ic_q_move,
        "send" to R.drawable.sk_ic_q_send,
        "terminal" to R.drawable.sk_ic_terminal,
        "movie" to R.drawable.sk_ic_q_movie,
        "video" to R.drawable.video_icon_white_24dp,
        "image" to R.drawable.image_icon_white_24dp,
        "camera" to R.drawable.camera_icon_white_24dp,
        "audio" to R.drawable.audio_icon_white_24dp,
        "book" to R.drawable.sk_ic_q_book,
        "document" to R.drawable.document_icon_white_24dp,
        "archive" to R.drawable.sk_ic_archive,
        "android" to R.drawable.sk_ic_q_android,
        "download" to R.drawable.download_icon_white_24dp,
        "cloud" to R.drawable.sk_ic_q_cloud,
        "computer" to R.drawable.computer_icon_white_24dp,
        "sd" to R.drawable.sd_card_icon_white_24dp,
        "lock" to R.drawable.lock_icon_white_24dp,
        "home" to R.drawable.sk_ic_home,
        "work" to R.drawable.sk_ic_q_work,
        "star" to R.drawable.sk_ic_q_star,
        "heart" to R.drawable.sk_ic_q_heart,
        "bookmark" to R.drawable.sk_ic_bookmark,
        "person" to R.drawable.person_icon_white_24dp,
        "bolt" to R.drawable.sk_ic_q_bolt
    )

    /** The colours the editor offers after "Kind colour"; the last swatch opens the picker. */
    val COLORS: IntArray = intArrayOf(
        0xFF3399FF.toInt(), 0xFFFFFF00.toInt(), 0xFF8C8C00.toInt(), 0xFFFF2222.toInt(),
        0xFFFF8800.toInt(), 0xFF33DD33.toInt(), 0xFF00DDEE.toInt(), 0xFFAA66FF.toInt(),
        0xFFFFFFFF.toInt()
    )

    private val prefs: SharedPreferences by lazy {
        application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    // --- Library ---

    val targets: List<SkQuickTarget>
        get() = try {
            val array = JSONArray(prefs.getString(KEY_TARGETS, "[]"))
            (0 until array.length()).mapNotNull {
                array.optJSONObject(it)?.let { json -> SkQuickTarget.fromJson(json) }
            }
        } catch (e: Exception) {
            emptyList()
        }

    private fun saveTargets(list: List<SkQuickTarget>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_TARGETS, array.toString()).apply()
    }

    fun find(id: String): SkQuickTarget? = targets.firstOrNull { it.id == id }

    /** Adds a new target or replaces the one with the same id. */
    fun save(target: SkQuickTarget) {
        val list = targets.toMutableList()
        val index = list.indexOfFirst { it.id == target.id }
        if (index >= 0) list[index] = target else list += target
        saveTargets(list)
    }

    /** Removes a target from the library and from every place. */
    fun delete(id: String) {
        saveTargets(targets.filter { it.id != id })
        SkQuickPlace.entries.forEach { place -> setIds(place, ids(place) - id) }
    }

    fun reorderLibrary(ids: List<String>) {
        val byId = targets.associateBy { it.id }
        val ordered = ids.mapNotNull { byId[it] }
        saveTargets(ordered + byId.values.filter { it.id !in ids })
    }

    // --- Places ---

    fun ids(place: SkQuickPlace): List<String> =
        try {
            val array = JSONArray(prefs.getString(place.key, "[]"))
            (0 until array.length()).map { array.optString(it) }.filter { it.isNotEmpty() }
        } catch (e: Exception) {
            emptyList()
        }

    fun setIds(place: SkQuickPlace, ids: List<String>) {
        val array = JSONArray()
        ids.distinct().forEach { array.put(it) }
        prefs.edit().putString(place.key, array.toString()).apply()
    }

    /** The targets of a place, in its order; ids whose target is gone are skipped. */
    fun of(place: SkQuickPlace): List<SkQuickTarget> {
        val byId = targets.associateBy { it.id }
        return ids(place).mapNotNull { byId[it] }
    }

    fun isIn(place: SkQuickPlace, id: String): Boolean = id in ids(place)

    fun setIn(place: SkQuickPlace, id: String, shown: Boolean) {
        val current = ids(place)
        when {
            shown && id !in current -> setIds(place, current + id)
            !shown && id in current -> setIds(place, current - id)
        }
    }

    var isBarShown: Boolean
        get() = prefs.getBoolean(KEY_BAR_SHOWN, true)
        set(value) = prefs.edit().putBoolean(KEY_BAR_SHOWN, value).apply()

    /** How many lines the quick bar may take; it takes no more than its pills need. */
    var barLines: Int
        get() = prefs.getInt(KEY_BAR_LINES, 3).coerceIn(1, MAX_BAR_LINES)
        set(value) = prefs.edit().putInt(KEY_BAR_LINES, value).apply()

    /** The text of the pills, with the icon beside it, in percent of 15 sp. */
    var textPercent: Int
        get() = prefs.getInt(KEY_TEXT_PERCENT, 90).coerceIn(MIN_PERCENT, MAX_PERCENT)
        set(value) = prefs.edit().putInt(KEY_TEXT_PERCENT, value).apply()

    /** The space between a pill's content and its frame, in percent of the first design. */
    var paddingPercent: Int
        get() = prefs.getInt(KEY_PADDING_PERCENT, 90).coerceIn(MIN_PERCENT, MAX_PERCENT)
        set(value) = prefs.edit().putInt(KEY_PADDING_PERCENT, value).apply()

    // --- Looks ---

    fun glyphRes(key: String): Int =
        GLYPHS.firstOrNull { it.first == key }?.second ?: R.drawable.directory_icon_white_24dp

    /** The package whose own icon a target can wear, or null when it has none. */
    fun appPackage(target: SkQuickTarget): String? =
        when (target.kind) {
            SkQuickKind.SHARE ->
                target.component?.let { ComponentName.unflattenFromString(it)?.packageName }
            SkQuickKind.TERMUX -> TERMUX_PACKAGE
            else -> null
        }

    fun appIcon(context: Context, packageName: String?): Drawable? =
        try {
            packageName?.let { context.packageManager.getApplicationIcon(it) }
        } catch (e: Exception) {
            null
        }

    /** The icon of a target with its kind badge, ready to draw at any size. */
    fun icon(context: Context, target: SkQuickTarget): Drawable {
        val color = target.effectiveColor
        val app = if (target.icon == ICON_APP) {
            appIcon(context, appPackage(target))
        } else {
            null
        }
        // An app icon keeps its own colours; a glyph takes the target's colour. A target set to
        // its app's icon whose app is gone falls back to its kind's glyph.
        val glyph = if (target.icon == ICON_APP) target.kind.defaultIconFallback else target.icon
        val base = app ?: AppCompatResources.getDrawable(context, glyphRes(glyph))!!.mutate()
            .also { it.setTint(color) }
        val badge = AppCompatResources.getDrawable(context, target.kind.badgeRes)!!.mutate()
        return SkQuickIconDrawable(base, badge, color, skColor(SkThemeSlot.MENU_GROUND))
    }

    private val SkQuickKind.defaultIconFallback: String
        get() = if (defaultIcon == ICON_APP) "send" else defaultIcon

    /** What a target is labelled with when it has no name of its own. */
    fun defaultName(context: Context, target: SkQuickTarget): String =
        when (target.kind) {
            SkQuickKind.SHARE ->
                target.destinationLabel?.takeIf { target.destination != null && it.isNotBlank() }
                    ?: target.component?.let { flat ->
                        ComponentName.unflattenFromString(flat)?.let { componentLabel(context, it) }
                    }.orEmpty()
            SkQuickKind.TERMUX -> target.path?.substringAfterLast('/').orEmpty()
            SkQuickKind.COPY -> context.getString(
                R.string.sk_quick_default_copy_format, lastName(target.path)
            )
            SkQuickKind.MOVE -> context.getString(
                R.string.sk_quick_default_move_format, lastName(target.path)
            )
        }

    fun label(context: Context, target: SkQuickTarget): String =
        target.name.ifBlank { defaultName(context, target) }.ifBlank {
            context.getString(target.kind.labelRes)
        }

    private fun lastName(path: String?): String =
        path?.trimEnd('/')?.substringAfterLast('/').orEmpty().ifEmpty { path.orEmpty() }

    fun componentLabel(context: Context, component: ComponentName): String? =
        try {
            context.packageManager.getActivityInfo(component, 0)
                .loadLabel(context.packageManager).toString()
        } catch (e: Exception) {
            null
        }

    // --- Running ---

    /**
     * Sends [paths] to [target]. Returns false when nothing was started (a toast says why), so
     * the caller keeps the selection.
     */
    fun run(
        activity: Activity,
        target: SkQuickTarget,
        paths: List<Path>,
        mimeTypes: List<MimeType>
    ): Boolean {
        if (paths.isEmpty()) {
            return false
        }
        return when (target.kind) {
            SkQuickKind.SHARE -> share(activity, target, paths, mimeTypes)
            SkQuickKind.TERMUX -> runTermux(activity, target, paths)
            SkQuickKind.COPY, SkQuickKind.MOVE -> transfer(activity, target, paths)
        }
    }

    private fun share(
        activity: Activity,
        target: SkQuickTarget,
        paths: List<Path>,
        mimeTypes: List<MimeType>
    ): Boolean {
        val component = target.component?.let { ComponentName.unflattenFromString(it) }
        if (component == null || componentLabel(activity, component) == null) {
            activity.showToast(R.string.sk_quick_app_missing)
            return false
        }
        // A screenshot of 自由作業盤 leaves as a clean copy, without what it carries.
        SkShotShare.prepare(activity, paths, mimeTypes) { cleanPaths, cleanMimeTypes ->
            val uris = cleanPaths.map { it.fileProviderUri }
            val intent = uris.createSendStreamIntent(cleanMimeTypes)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .setComponent(component)
            target.destination?.let { destination ->
                intent.putExtra(SkShareDestination.EXTRA_DESTINATION, destination)
                // The app's own transfer dialog, over our screen, when it has one.
                SkShareDestination.sendActivity(activity, component.packageName, intent.type)
                    ?.let { sendActivity ->
                        intent.action = SkShareDestination.ACTION_SEND_TO
                        intent.component = sendActivity
                        // The system copies the streams into the clip data for the standard
                        // send actions only, and the grant goes by the clip data.
                        intent.clipData = ClipData(
                            null, arrayOf(intent.type ?: "*/*"), ClipData.Item(uris.first())
                        ).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
                    }
            }
            uris.forEach {
                try {
                    activity.grantUriPermission(
                        component.packageName, it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    // Best effort; the intent's own grant still applies.
                }
            }
            activity.startActivitySafe(intent)
        }
        return true
    }

    private fun runTermux(activity: Activity, target: SkQuickTarget, paths: List<Path>): Boolean {
        val script = target.path
        if (script.isNullOrBlank()) {
            return false
        }
        if (!SkTermux.isInstalled(activity)) {
            activity.showToast(R.string.sk_termux_missing)
            return false
        }
        val filePaths = paths.mapNotNull { if (it.isLinuxPath) it.toFile().path else null }
        if (filePaths.isEmpty()) {
            activity.showToast(R.string.sk_quick_local_only)
            return false
        }
        if (!SkTermux.run(
                activity, SkTermuxScript(label(activity, target), script, target.background),
                filePaths
            )) {
            activity.showToast(R.string.sk_termux_failed)
            return false
        }
        return true
    }

    private fun transfer(activity: Activity, target: SkQuickTarget, paths: List<Path>): Boolean {
        val directory = target.path?.takeIf { it.isNotBlank() }?.let {
            try {
                Paths.get(it)
            } catch (e: Exception) {
                null
            }
        }
        if (directory == null) {
            activity.showToast(R.string.sk_quick_directory_missing)
            return false
        }
        val sources = paths.filter { it.parent != directory }.sortedBy { it.toUri() }
        if (sources.isEmpty()) {
            activity.showToast(R.string.sk_quick_already_there)
            return false
        }
        if (target.kind == SkQuickKind.COPY) {
            FileJobService.copy(sources, directory, activity)
        } else {
            moveWithUndo(activity, sources, directory, label(activity, target))
        }
        return true
    }

    private fun moveWithUndo(
        activity: Activity,
        sources: List<Path>,
        directory: Path,
        targetLabel: String
    ) {
        val activityRef = WeakReference(activity)
        // Moved item → the directory it came from; only names that were free before the move.
        val fresh = mutableListOf<Pair<Path, Path>>()
        FileJobService.move(
            sources, directory, activity,
            skBeforeRun = {
                for (source in sources) {
                    val parent = source.parent ?: continue
                    val name = source.fileName?.toString() ?: continue
                    val moved = directory.resolve(name)
                    if (!moved.exists(LinkOption.NOFOLLOW_LINKS)) {
                        fresh += moved to parent
                    }
                }
            },
            skAfterSuccess = {
                val arrived = fresh.filter { it.first.exists(LinkOption.NOFOLLOW_LINKS) }
                if (arrived.isNotEmpty()) {
                    Handler(Looper.getMainLooper()).post {
                        activityRef.get()?.let { showUndo(it, arrived, targetLabel) }
                    }
                }
            }
        )
    }

    private fun showUndo(activity: Activity, arrived: List<Pair<Path, Path>>, label: String) {
        if (activity.isFinishing || activity.isDestroyed) {
            return
        }
        val root = activity.findViewById<View>(android.R.id.content) ?: return
        val text = activity.resources.getQuantityString(
            R.plurals.sk_quick_moved_format, arrived.size, arrived.size, label
        )
        val snackbar = Snackbar.make(root, text, UNDO_DURATION_MS)
            .setAction(R.string.sk_quick_undo) {
                arrived.groupBy({ it.second }, { it.first }).forEach { (parent, moved) ->
                    FileJobService.move(moved, parent, activity)
                }
            }
        if (SkUi.isSkThemeEnabled) {
            val density = activity.resources.displayMetrics.density
            // The snackbar's layout tints every background it is given with the theme's
            // inverse-surface colour (near white) — clear that tint before laying our panel down.
            snackbar.view.backgroundTintList = null
            snackbar.view.background = skPanel(
                density, skColor(SkThemeSlot.TOAST_GROUND), skColor(SkThemeSlot.TOAST_FRAME), 16f
            )
            snackbar.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)
                ?.setTextColor(skColor(SkThemeSlot.TOAST_TEXT))
            snackbar.setActionTextColor(skColor(SkThemeSlot.QUICK_MOVE))
        }
        snackbar.show()
    }
}
