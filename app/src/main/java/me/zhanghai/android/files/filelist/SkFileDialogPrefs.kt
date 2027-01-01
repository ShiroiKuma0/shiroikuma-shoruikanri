/*
 * 白い熊 fork: what the file dialog (SkSaveDialog) remembers — the order and the hidden files for
 * all its uses, the look for each of the four uses, and the directories it was finished in. The
 * file list of the app has its own settings; neither touches the other's.
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import java.io.File
import java.net.URI
import java8.nio.file.Path
import java8.nio.file.Paths
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.provider.linux.isLinuxPath

enum class SkFileDialogLook(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    COLUMNS(R.string.sk_fd_look_columns, R.drawable.sk_ic_look_columns),
    ONE_COLUMN(R.string.sk_fd_look_one_column, R.drawable.sk_ic_look_list),
    COMPACT(R.string.sk_fd_look_compact, R.drawable.sk_ic_look_compact),
    TILES(R.string.sk_fd_look_tiles, R.drawable.sk_ic_look_tiles),
    LARGE_TILES(R.string.sk_fd_look_large_tiles, R.drawable.sk_ic_look_large_tiles);

    val isTiles: Boolean
        get() = this == TILES || this == LARGE_TILES
}

enum class SkFileDialogOrder(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    private val by: FileSortOptions.By,
    private val order: FileSortOptions.Order
) {
    NAME(
        R.string.sk_fd_order_name, R.drawable.sk_ic_order_name, FileSortOptions.By.NAME,
        FileSortOptions.Order.ASCENDING
    ),
    NEWEST(
        R.string.sk_fd_order_newest, R.drawable.sk_ic_order_newest,
        FileSortOptions.By.LAST_MODIFIED, FileSortOptions.Order.DESCENDING
    ),
    LARGEST(
        R.string.sk_fd_order_largest, R.drawable.sk_ic_order_size, FileSortOptions.By.SIZE,
        FileSortOptions.Order.DESCENDING
    ),
    KIND(
        R.string.sk_fd_order_kind, R.drawable.sk_ic_order_kind, FileSortOptions.By.TYPE,
        FileSortOptions.Order.ASCENDING
    );

    /** Directories always come first. */
    val sortOptions: FileSortOptions
        get() = FileSortOptions(by, order, true)
}

/** The uses whose look is remembered separately. */
enum class SkFileDialogUse {
    DIRECTORY, OPEN, PICTURES, SAVE;

    companion object {
        fun of(mode: PickOptions.Mode, mimeTypes: List<MimeType>): SkFileDialogUse =
            when (mode) {
                PickOptions.Mode.CREATE_FILE -> SAVE
                PickOptions.Mode.OPEN_DIRECTORY -> DIRECTORY
                PickOptions.Mode.OPEN_FILE ->
                    if (mimeTypes.isNotEmpty() &&
                        mimeTypes.all { it.type == "image" || it.type == "video" }) {
                        PICTURES
                    } else {
                        OPEN
                    }
            }
    }
}

object SkFileDialogPrefs {
    private const val KEY_ORDER = "file_dialog_order"
    private const val KEY_HIDDEN = "file_dialog_hidden"
    private const val KEY_LOOK = "file_dialog_look_"
    private const val KEY_USED = "used"
    private const val USED_MOST = 6

    // The looks travel with the colours in the export; the directories used last do not.
    private val prefs by lazy {
        application.getSharedPreferences("sk_ui", Context.MODE_PRIVATE)
    }
    private val usedPrefs by lazy {
        application.getSharedPreferences("sk_file_dialog", Context.MODE_PRIVATE)
    }

    var order: SkFileDialogOrder
        get() = prefs.getString(KEY_ORDER, null)
            ?.let { name -> SkFileDialogOrder.entries.firstOrNull { it.name == name } }
            ?: SkFileDialogOrder.NAME
        set(value) {
            prefs.edit().putString(KEY_ORDER, value.name).apply()
        }

    var isHiddenShown: Boolean
        get() = prefs.getBoolean(KEY_HIDDEN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_HIDDEN, value).apply()
        }

    fun look(use: SkFileDialogUse): SkFileDialogLook =
        prefs.getString(KEY_LOOK + use.name, null)
            ?.let { name -> SkFileDialogLook.entries.firstOrNull { it.name == name } }
            ?: if (use == SkFileDialogUse.PICTURES) {
                SkFileDialogLook.TILES
            } else {
                SkFileDialogLook.COLUMNS
            }

    fun setLook(use: SkFileDialogUse, look: SkFileDialogLook) {
        prefs.edit().putString(KEY_LOOK + use.name, look.name).apply()
    }

    /** The directories the dialog was finished in, the newest first, without those that are gone. */
    fun used(): List<Path> =
        usedPrefs.getString(KEY_USED, null).orEmpty().split('\n').filter { it.isNotEmpty() }
            .mapNotNull {
                try {
                    Paths.get(URI.create(it))
                } catch (e: Exception) {
                    // A storage that is not known any more.
                    null
                }
            }
            // Only what is on this device can be asked for without waiting.
            .filter { !it.isLinuxPath || File(it.toString()).isDirectory }

    fun addUsed(directory: Path) {
        val uri = directory.toUri().toString()
        val before = usedPrefs.getString(KEY_USED, null).orEmpty().split('\n')
        // One more than is shown, for the one that is open is left out of the menu.
        val all = (listOf(uri) + before.filter { it.isNotEmpty() && it != uri })
            .take(USED_MOST + 1)
        usedPrefs.edit().putString(KEY_USED, all.joinToString("\n")).apply()
    }

    fun usedForMenu(here: Path): List<Path> = used().filter { it != here }.take(USED_MOST)
}
