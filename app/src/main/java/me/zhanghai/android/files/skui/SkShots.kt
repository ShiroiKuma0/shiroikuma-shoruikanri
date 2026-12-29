/*
 * 白い熊 fork: the screenshots of 自由作業盤 — reading what one carries, opening its link, and
 * the clean copy that leaves the app when one is shared. The format itself is SkShotFormat.kt.
 *
 * A picture can come from anywhere, so what it carries is untrusted text: the link is opened
 * only when its scheme is one of SCHEMES, and never through anything but a plain VIEW.
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.TextView
import androidx.core.content.getSystemService
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java8.nio.file.Path
import java8.nio.file.Paths
import kotlin.concurrent.thread
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.asMimeType
import me.zhanghai.android.files.file.guessFromPath
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.provider.common.newInputStream
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.util.copyText
import me.zhanghai.android.files.util.showToast
import org.json.JSONObject

object SkShots {
    // http(s) for pages, the book reader's own scheme for a place in a book, geo: for a place
    // on the map.
    private val SCHEMES = setOf("http", "https", "shiroikuma-shosekietsuran", "geo")
    // Never opened, whatever app the picture names with them.
    private val REFUSED_SCHEMES =
        setOf("file", "content", "javascript", "intent", "data", "android-app")

    /**
     * What the picture at [path] carries, or null: not one of ours, not a picture, unreadable.
     * Reads the file, so not for the main thread unless the file is local.
     */
    fun read(path: Path): SkShot? =
        try {
            val header = ByteArray(SkShotWebp.HEADER_SIZE)
            var isJpeg = false
            var isPng = false
            val packet = open(path).use { input ->
                val length = readHeader(input, header)
                if (SkShotWebp.isWebp(header, length)) {
                    SkShotWebp.readXmp(input)
                } else {
                    isJpeg = SkShotJpeg.isJpeg(header, length)
                    isPng = isPng(header, length)
                    null
                }
            } ?: when {
                // A scrollshot too long for WebP stays a JPEG.
                isJpeg -> open(path).use { SkShotJpeg.readXmp(it) }
                isPng -> open(path).use {
                    ExifInterface(it).getAttributeBytes(ExifInterface.TAG_XMP)
                }
                else -> null
            }
            packet?.let { SkShotXmp.parse(it) }
        } catch (e: Exception) {
            null
        }

    // A local file through java.io when that works: skipping the picture data to reach the
    // packet behind it is then a seek, not a read.
    private fun open(path: Path): InputStream {
        if (path.isLinuxPath) {
            try {
                return FileInputStream(path.toFile()).buffered()
            } catch (e: Exception) {
                // Not ours to read this way (a root-only path): the provider's own stream.
            }
        }
        return path.newInputStream().buffered()
    }

    private fun readHeader(input: InputStream, header: ByteArray): Int {
        var length = 0
        while (length < header.size) {
            val read = input.read(header, length, header.size - length)
            if (read < 0) {
                break
            }
            length += read
        }
        return length
    }

    fun isPng(header: ByteArray, length: Int = header.size): Boolean =
        length >= 4 && header[0] == 0x89.toByte() && header[1] == 'P'.code.toByte() &&
            header[2] == 'N'.code.toByte() && header[3] == 'G'.code.toByte()

    /**
     * The link as something that may be opened, or null: missing, or one we refuse. What a
     * picture carries is untrusted text, so:
     *
     * - `http`, `https`, the book reader's scheme and `geo:` are opened as they are;
     * - `file`, `content`, `javascript`, `intent`, `data` and `android-app` never are;
     * - any other scheme is an app's own link (a dictionary entry, a video, a conversation)
     *   and is taken only together with the app that is to open it — it goes to that app
     *   and to no other (see [open]).
     */
    private fun linkUri(link: String?, openWith: String?): Uri? {
        val text = link?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val uri = try {
            Uri.parse(text).normalizeScheme()
        } catch (e: Exception) {
            return null
        }
        val scheme = uri.scheme ?: return null
        if (scheme in REFUSED_SCHEMES) {
            return null
        }
        if (scheme !in SCHEMES && openWith?.trim().isNullOrEmpty()) {
            return null
        }
        if (scheme.startsWith("http") && uri.host.isNullOrEmpty()) {
            return null
        }
        return uri
    }

    private fun linkUri(shot: SkShot): Uri? = linkUri(shot.link, shot.openWith)

    fun canOpen(shot: SkShot): Boolean = linkUri(shot) != null

    /** Opens the link: in the app the picture names when it is installed, else wherever. */
    fun open(context: Context, shot: SkShot) {
        open(context, shot.link, shot.openWith)
    }

    private fun open(context: Context, link: String?, openWithName: String?) {
        val uri = linkUri(link, openWithName)
        if (uri == null) {
            context.showToast(R.string.sk_shot_link_refused)
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openWith = openWithName?.trim()?.takeIf { isInstalled(context, it) }
        if (uri.scheme !in SCHEMES) {
            // An app's own link goes to that app alone; without the app there is a message.
            if (openWith == null) {
                context.showToast(R.string.sk_shot_link_no_app)
                return
            }
            try {
                context.startActivity(intent.setPackage(openWith))
            } catch (e: Exception) {
                context.showToast(R.string.sk_shot_link_no_app)
            }
            return
        }
        if (openWith != null) {
            try {
                context.startActivity(Intent(intent).setPackage(openWith))
                return
            } catch (e: Exception) {
                // That app does not take this link after all: ask the system.
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            context.showToast(R.string.sk_shot_link_no_app)
        } catch (e: Exception) {
            context.showToast(R.string.sk_shot_link_refused)
        }
    }

    private fun isInstalled(context: Context, packageName: String): Boolean =
        try {
            context.packageManager.getApplicationInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }

    /** The name of the app the screenshot was taken in, as the picture or the system has it. */
    fun appLabel(context: Context, shot: SkShot): String? {
        shot.appLabel?.let { return it }
        val packageName = shot.appPackage ?: return null
        return try {
            val packageManager = context.packageManager
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: Exception) {
            packageName
        }
    }

    /** The whole visible text of the screen, in a dialog with Copy. */
    fun showText(context: Context, shot: SkShot) {
        val title = if (shot.textSource == "ocr") R.string.sk_shot_text_ocr else R.string.sk_shot_text
        showTextDialog(context, context.getString(title), shot.text.orEmpty())
    }

    /** All highlighted passages, in reading order. */
    fun showHighlights(context: Context, shot: SkShot) {
        // Under each passage the paragraph it stands in, dimmer, where the picture has one
        // that says more than the passage itself. A word that was looked up says so.
        val text = SpannableStringBuilder()
        shot.highlights.forEachIndexed { index, highlight ->
            if (index > 0) {
                text.append("\n\n")
            }
            val isLookup = shot.highlightKinds.getOrNull(index) == KIND_LOOKUP
            val paragraph = shot.highlightParagraphs.getOrNull(index)?.trim().orEmpty()
            if (!isLookup && (paragraph.isEmpty() || paragraph == highlight.trim())) {
                text.append(highlight)
                return@forEachIndexed
            }
            val start = text.length
            text.append(highlight)
            text.setSpan(
                StyleSpan(Typeface.BOLD), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            if (isLookup) {
                val labelStart = text.length
                text.append("  ").append(context.getString(R.string.sk_shot_lookup))
                text.setSpan(
                    ForegroundColorSpan(skColor(SkThemeSlot.SHOT_ICON_WORDS)), labelStart,
                    text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            if (paragraph.isEmpty() || paragraph == highlight.trim()) {
                return@forEachIndexed
            }
            text.append("\n")
            val paragraphStart = text.length
            text.append(paragraph)
            text.setSpan(
                ForegroundColorSpan(skColor(SkThemeSlot.TEXT_SECONDARY)), paragraphStart,
                text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        showTextDialog(context, context.getString(R.string.sk_shot_highlights), text)
    }

    private fun showTextDialog(context: Context, title: String, text: CharSequence) {
        val dialog = SkMaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton(R.string.copy) { _, _ ->
                context.getSystemService<ClipboardManager>()?.copyText(text.toString(), context)
            }
            .setNegativeButton(R.string.close, null)
            .show()
        dialog.findViewById<TextView>(android.R.id.message)?.setTextIsSelectable(true)
    }

    /**
     * The name of the app the screenshot was taken in, when that app is installed and can be
     * started — for "Open <app>" on a picture that has no link. Null otherwise, and for a
     * screenshot of this app itself.
     */
    fun appToOpen(context: Context, shot: SkShot): String? {
        val packageName = shot.appPackage?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (packageName == context.packageName) {
            return null
        }
        context.packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return appLabel(context, shot)
    }

    /** Starts the app the screenshot was taken in, as its launcher icon would. */
    fun openApp(context: Context, shot: SkShot) {
        val intent = shot.appPackage?.trim()
            ?.let { context.packageManager.getLaunchIntentForPackage(it) }
        if (intent == null) {
            context.showToast(R.string.sk_shot_link_no_app)
            return
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            context.showToast(R.string.sk_shot_link_no_app)
        }
    }

    /**
     * Where "Open link" leads, for showing: the host of a page, the coordinates of a place.
     * Null for a link that may not be opened, and for a place in a book, which the title
     * and the chapter name already.
     */
    fun linkLine(context: Context, shot: SkShot): String? {
        val uri = linkUri(shot) ?: return null
        return when (uri.scheme) {
            "http", "https" -> uri.host?.removePrefix("www.")
            "geo" -> uri.schemeSpecificPart?.substringBefore('?')?.replace(",", ", ")
            "shiroikuma-shosekietsuran" -> null
            // An app's own link: the app it goes to.
            else -> shot.openWith?.trim()?.let { openWith ->
                try {
                    val packageManager = context.packageManager
                    packageManager.getApplicationInfo(openWith, 0).loadLabel(packageManager)
                        .toString()
                } catch (e: Exception) {
                    openWith
                }
            }
        }?.takeIf { it.isNotBlank() }
    }

    /** Whether the link is a place on the map. */
    fun isPlace(shot: SkShot): Boolean = linkUri(shot)?.scheme == "geo"

    /** What was playing: "title — artist, 12:34", with whatever of it the picture has. */
    fun playingLine(shot: SkShot): String? {
        val playing = playing(shot) ?: return null
        val title = string(playing, "title")
        val artist = string(playing, "artist")
        val position = playing.optLong("position", -1)
        val line = StringBuilder(title)
        if (artist.isNotEmpty()) {
            line.append(if (line.isEmpty()) "" else " — ").append(artist)
        }
        if (position >= 0) {
            line.append(if (line.isEmpty()) "" else ", ").append(formatTime(position))
        }
        return line.toString().takeIf { it.isNotEmpty() }
    }

    fun playingAlbum(shot: SkShot): String? =
        playing(shot)?.let { string(it, "album") }?.takeIf { it.isNotEmpty() }

    // optString() alone gives the word "null" for a key that is present but null.
    private fun string(json: JSONObject, key: String): String =
        if (json.isNull(key)) "" else json.optString(key).trim()

    private fun playing(shot: SkShot): JSONObject? {
        val json = shot.playing?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            JSONObject(json)
        } catch (e: Exception) {
            null
        }
    }

    private fun formatTime(millis: Long): String {
        val seconds = millis / 1000
        val hours = seconds / 3600
        val minutes = seconds % 3600 / 60
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds % 60)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds % 60)
        }
    }

    private const val KIND_LOOKUP = "lookup"

    /** The highlights that are quotations: all of them where the picture names no kinds. */
    fun quotes(shot: SkShot): List<String> =
        shot.highlights.filterIndexed { index, _ ->
            shot.highlightKinds.getOrNull(index) != KIND_LOOKUP
        }

    /** The highlights that are words 白い熊 looked up. */
    fun lookups(shot: SkShot): List<String> =
        shot.highlights.filterIndexed { index, _ ->
            shot.highlightKinds.getOrNull(index) == KIND_LOOKUP
        }

    /**
     * The quotations in the quotation marks of their language, followed by title and
     * author — what "Copy quote" copies. Null without a quotation.
     */
    fun quote(shot: SkShot): String? =
        SkQuotes.format(quotes(shot), shot.language.orEmpty(), shot.title, shot.author)
            .takeIf { it.isNotEmpty() }

    fun copyQuote(context: Context, shot: SkShot) {
        val quote = quote(shot) ?: return
        context.getSystemService<ClipboardManager>()?.copyText(quote, context)
    }

    /** 白い熊's remark, in a dialog with Copy. */
    fun showNote(context: Context, shot: SkShot) {
        showTextDialog(context, context.getString(R.string.sk_shot_note), shot.note.orEmpty())
    }

    /** Where a dictionary entry was opened from. */
    class Source(val link: String?, val title: String?, val text: String?, val app: String?)

    fun source(shot: SkShot): Source? {
        val json = shot.from?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            val from = JSONObject(json)
            Source(
                string(from, "link").takeIf { it.isNotEmpty() },
                string(from, "title").takeIf { it.isNotEmpty() },
                string(from, "text").takeIf { it.isNotEmpty() },
                string(from, "app").takeIf { it.isNotEmpty() }
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The sentence a word was met in and where that was, "sentence — title", or null. A
     * dictionary gives these without a link, so they are shown also where nothing opens.
     */
    fun sourceLine(shot: SkShot): String? {
        val source = source(shot) ?: return null
        val text = source.text.orEmpty()
        val title = source.title.orEmpty()
        return when {
            text.isNotEmpty() && title.isNotEmpty() -> "$text — $title"
            else -> text.ifEmpty { title }.takeIf { it.isNotEmpty() }
        }
    }

    /** The same in full, in a dialog with Copy. */
    fun showSource(context: Context, shot: SkShot) {
        showTextDialog(
            context, context.getString(R.string.sk_shot_source), sourceLine(shot).orEmpty()
        )
    }

    fun canOpenSource(shot: SkShot): Boolean =
        source(shot)?.let { linkUri(it.link, it.app) != null } == true

    /** Opens what the entry was opened from, under the same rules as the link itself. */
    fun openSource(context: Context, shot: SkShot) {
        val source = source(shot)
        open(context, source?.link, source?.app)
    }

    /** "Author · chapter" of a book, or null. */
    fun bookLine(shot: SkShot): String? =
        listOfNotNull(shot.author, shot.chapter).joinToString(" · ").takeIf { it.isNotEmpty() }
}

/**
 * Sharing: a screenshot of ours leaves the app as a temporary copy without its EXIF and XMP,
 * named by its date-time stamp alone (白い熊, 2026-12-27) — the link, the text and the place in
 * the book are not the recipient's business. Copy, move and rename inside the app keep the data.
 */
object SkShotShare {
    private const val DIRECTORY = "sk_share"
    private const val KEEP_MILLIS = 24L * 60 * 60 * 1000

    /**
     * Calls [then] on the main thread with [paths] and [mimeTypes], each screenshot of ours
     * replaced by its clean copy. When a clean copy cannot be made nothing is shared, and a
     * toast says so.
     */
    fun prepare(
        activity: Activity,
        paths: List<Path>,
        mimeTypes: List<MimeType>,
        then: (List<Path>, List<MimeType>) -> Unit
    ) {
        val candidates = paths.indices.filter {
            (mimeTypes.getOrNull(it) ?: MimeType.guessFromPath(paths[it].toString())).isImage
        }
        if (candidates.isEmpty()) {
            then(paths, mimeTypes)
            return
        }
        thread(name = "sk-shot-share") {
            val cleanPaths = paths.toMutableList()
            val cleanMimeTypes = mimeTypes.toMutableList()
            val directory by lazy { newDirectory(activity) }
            val names = HashSet<String>()
            var failed = false
            for (index in candidates) {
                val path = paths[index]
                val shot = SkShots.read(path) ?: continue
                val copy = try {
                    cleanCopy(path, shot, directory, names)
                } catch (e: Exception) {
                    null
                }
                if (copy == null) {
                    failed = true
                    break
                }
                cleanPaths[index] = Paths.get(copy.first.path)
                if (index < cleanMimeTypes.size) {
                    cleanMimeTypes[index] = copy.second
                }
            }
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    return@runOnUiThread
                }
                if (failed) {
                    activity.showToast(R.string.sk_shot_share_failed)
                } else {
                    then(cleanPaths, cleanMimeTypes)
                }
            }
        }
    }

    private fun newDirectory(context: Context): File {
        val root = File(context.cacheDir, DIRECTORY)
        val now = System.currentTimeMillis()
        // A receiving app may read its copy for a while yet; yesterday's are done with.
        root.listFiles()?.forEach {
            if (now - it.lastModified() > KEEP_MILLIS) {
                it.deleteRecursively()
            }
        }
        return File(root, now.toString()).apply { mkdirs() }
    }

    private fun cleanCopy(
        path: Path,
        shot: SkShot,
        directory: File,
        names: MutableSet<String>
    ): Pair<File, MimeType>? {
        val bytes = path.newInputStream().use { it.readBytes() }
        var extension = "webp"
        var mimeType = "image/webp"
        val clean = SkShotWebp.strip(bytes) ?: SkShotJpeg.strip(bytes)?.also {
            extension = "jpg"
            mimeType = "image/jpeg"
        } ?: run {
            // Neither: drawing the picture afresh leaves everything it carried behind.
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val output = ByteArrayOutputStream()
            if (SkShots.isPng(bytes)) {
                extension = "png"
                mimeType = "image/png"
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } else {
                extension = "jpg"
                mimeType = "image/jpeg"
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
            }
            bitmap.recycle()
            output.toByteArray()
        }
        val stamp = SkShotName.stamp(path.fileName.toString(), shot.created)
            ?: SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(Date())
        var name = stamp
        var count = 2
        while (!names.add(name)) {
            name = "${stamp}_${count++}"
        }
        val file = File(directory, "$name.$extension")
        file.writeBytes(clean)
        return file to mimeType.asMimeType()
    }
}
