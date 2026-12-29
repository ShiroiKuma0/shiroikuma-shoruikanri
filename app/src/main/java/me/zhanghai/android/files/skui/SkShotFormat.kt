/*
 * 白い熊 fork: what a screenshot of 自由作業盤 carries — the format, in plain Kotlin.
 *
 * 自由作業盤 writes each screenshot as a WebP in the extended container (chunks VP8X, VP8, EXIF,
 * "XMP ") and puts what it knows about the screen into the XMP packet, in the namespace
 * http://shiroikuma/ns/shot/1.0/ : the link to open, the app that opens it, the title, the
 * highlighted passages, the whole visible text. `sk:version` says "this is one of ours".
 * A scrollshot longer than WebP's 16383 px stays a JPEG, with the same packet in one APP1
 * segment behind the EXIF one.
 *
 * Nothing here touches Android, so the file compiles and runs on the PC: check a change against
 * real pictures there (kxml2 from the Gradle cache gives the same pull parser as the phone).
 *
 * Every field may be missing, and a picture can come from anywhere: all of it is untrusted text.
 */

package me.zhanghai.android.files.skui

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class SkShot(
    val link: String?,
    val openWith: String?,
    val title: String?,
    val author: String?,
    val chapter: String?,
    val appPackage: String?,
    val appLabel: String?,
    val category: String?,
    val kind: String?,
    val tags: List<String>,
    val created: String?,
    val highlights: List<String>,
    val text: String?,
    val textSource: String?,
    val codes: List<String>,
    /** What was playing, one line of JSON: app, label, title, artist, album, position, duration. */
    val playing: String? = null,
    /**
     * The paragraph each highlight stands in: as many entries as [highlights], in the same
     * order, or none at all. An entry may be empty, or equal to its highlight.
     */
    val highlightParagraphs: List<String> = emptyList(),
    /** 白い熊's remark on the picture. */
    val note: String? = null,
    /** "quote" or "lookup" for each highlight, in step with [highlights]; or none at all. */
    val highlightKinds: List<String> = emptyList(),
    /** The id the book gave each highlight ("-" where none), in step; or none at all. */
    val bookHighlights: List<String> = emptyList(),
    /** Where a dictionary entry was opened from, one line of JSON: link, title, text, app. */
    val from: String? = null,
    /** The language of the text (BCP 47), for the quotation marks. */
    val language: String? = null,
    /** The reading of a dictionary entry. */
    val reading: String? = null
)

object SkShotXmp {
    private const val NS_SK = "http://shiroikuma/ns/shot/1.0/"
    private const val NS_RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"
    private const val NS_DC = "http://purl.org/dc/elements/1.1/"
    private const val NS_XMP = "http://ns.adobe.com/xap/1.0/"

    /** The screenshot data in an XMP packet, or null when the packet is not one of ours. */
    fun parse(packet: ByteArray): SkShot? {
        val properties = HashMap<String, MutableList<String>>()
        try {
            val parser = XmlPullParserFactory.newInstance()
                .apply { isNamespaceAware = true }
                .newPullParser()
            parser.setInput(ByteArrayInputStream(packet), null)
            while (true) {
                val event = parser.next()
                if (event == XmlPullParser.END_DOCUMENT) {
                    break
                }
                if (event == XmlPullParser.START_TAG && parser.namespace == NS_RDF &&
                    parser.name == "Description") {
                    readDescription(parser, properties)
                }
            }
        } catch (e: Exception) {
            // A packet that breaks off still gives what stood before the break.
        }
        // A list keeps its empty entries, so that two lists in one order stay in step.
        fun raw(namespace: String, name: String): List<String> =
            properties[key(namespace, name)].orEmpty()
        fun all(namespace: String, name: String): List<String> =
            raw(namespace, name).filter { it.isNotBlank() }
        fun first(namespace: String, name: String): String? = all(namespace, name).firstOrNull()
        first(NS_SK, "version") ?: return null
        return SkShot(
            link = first(NS_SK, "link") ?: first(NS_DC, "source"),
            openWith = first(NS_SK, "openWith"),
            title = first(NS_DC, "title"),
            author = first(NS_SK, "author"),
            chapter = first(NS_SK, "chapter"),
            appPackage = first(NS_SK, "appPackage"),
            appLabel = first(NS_SK, "appLabel"),
            category = first(NS_SK, "category"),
            kind = first(NS_SK, "kind"),
            tags = all(NS_DC, "subject"),
            created = first(NS_XMP, "CreateDate"),
            highlights = all(NS_SK, "highlights"),
            text = first(NS_SK, "text"),
            textSource = first(NS_SK, "textSource"),
            codes = all(NS_SK, "codes"),
            playing = first(NS_SK, "playing"),
            highlightParagraphs = inStep(
                raw(NS_SK, "highlights"), raw(NS_SK, "highlightParagraphs")
            ),
            note = first(NS_SK, "note"),
            highlightKinds = inStep(raw(NS_SK, "highlights"), raw(NS_SK, "highlightKinds")),
            bookHighlights = inStep(raw(NS_SK, "highlights"), raw(NS_SK, "bookHighlights")),
            from = first(NS_SK, "from"),
            language = first(NS_SK, "language"),
            reading = first(NS_SK, "reading")
        )
    }

    // The entries of a list that runs in step with the highlights, for the highlights that
    // are kept (an empty highlight is dropped, and its entry with it). Two lists of
    // different length cannot be matched: none then.
    private fun inStep(highlights: List<String>, entries: List<String>): List<String> =
        if (entries.size == highlights.size) {
            entries.filterIndexed { index, _ -> highlights[index].isNotBlank() }
        } else {
            emptyList()
        }

    private fun key(namespace: String, name: String) = "$namespace $name"

    private fun add(
        properties: HashMap<String, MutableList<String>>,
        namespace: String,
        name: String,
        value: String
    ) {
        if (value.isNotBlank()) {
            properties.getOrPut(key(namespace, name)) { ArrayList() } += value
        }
    }

    // A property is either an attribute of rdf:Description or a child element of it; the
    // element holds plain text, or an rdf:Alt / rdf:Bag / rdf:Seq of rdf:li.
    private fun readDescription(
        parser: XmlPullParser,
        properties: HashMap<String, MutableList<String>>
    ) {
        for (index in 0 until parser.attributeCount) {
            val namespace = parser.getAttributeNamespace(index)
            if (namespace.isEmpty() || namespace == NS_RDF) {
                continue
            }
            add(
                properties, namespace, parser.getAttributeName(index),
                parser.getAttributeValue(index).trim()
            )
        }
        while (true) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> readProperty(parser, properties)
                XmlPullParser.END_TAG, XmlPullParser.END_DOCUMENT -> return
            }
        }
    }

    private fun readProperty(
        parser: XmlPullParser,
        properties: HashMap<String, MutableList<String>>
    ) {
        val namespace = parser.namespace
        val name = parser.name
        val items = ArrayList<String>()
        val text = StringBuilder()
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG ->
                    if (parser.namespace == NS_RDF && parser.name == "li") {
                        items += readText(parser)
                    } else {
                        ++depth
                    }
                XmlPullParser.END_TAG -> --depth
                XmlPullParser.TEXT -> if (depth == 1) {
                    text.append(parser.text)
                }
                XmlPullParser.END_DOCUMENT -> return
            }
        }
        if (items.isEmpty()) {
            add(properties, namespace, name, text.toString().trim())
        } else {
            // Entries of a list are kept as they are, the empty ones too.
            properties.getOrPut(key(namespace, name)) { ArrayList() } += items
        }
    }

    /** The text of the element the parser stands on, read through to its end tag. */
    private fun readText(parser: XmlPullParser): String {
        val text = StringBuilder()
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> ++depth
                XmlPullParser.END_TAG -> --depth
                XmlPullParser.TEXT -> text.append(parser.text)
                XmlPullParser.END_DOCUMENT -> break
            }
        }
        return text.toString().trim()
    }
}

/**
 * The WebP container: "RIFF", the size, "WEBP", then chunks — four bytes of name, four bytes of
 * little-endian size, the data, padded to an even length.
 */
object SkShotWebp {
    const val HEADER_SIZE = 12

    private const val MAX_XMP_SIZE = 8L * 1024 * 1024
    private const val VP8X_EXIF = 0x08
    private const val VP8X_XMP = 0x04

    fun isWebp(header: ByteArray, length: Int = header.size): Boolean =
        length >= HEADER_SIZE && name(header, 0) == "RIFF" && name(header, 8) == "WEBP"

    /**
     * The XMP packet of a WebP whose first [HEADER_SIZE] bytes have been read from [input]
     * already, or null when it has none.
     */
    fun readXmp(input: InputStream): ByteArray? {
        val chunk = ByteArray(8)
        while (readFully(input, chunk)) {
            val size = size(chunk, 4)
            if (name(chunk, 0) == "XMP ") {
                if (size > MAX_XMP_SIZE) {
                    return null
                }
                val data = ByteArray(size.toInt())
                return if (readFully(input, data)) data else null
            }
            if (!skipFully(input, size + (size and 1))) {
                return null
            }
        }
        return null
    }

    /**
     * The same picture without its EXIF and XMP chunks, byte for byte otherwise; null when
     * [bytes] is not a WebP that can be walked to its end.
     */
    fun strip(bytes: ByteArray): ByteArray? {
        if (!isWebp(bytes)) {
            return null
        }
        val declaredEnd = 8 + size(bytes, 4)
        val end = if (declaredEnd in HEADER_SIZE..bytes.size) declaredEnd else bytes.size.toLong()
        val output = ByteArrayOutputStream(bytes.size)
        output.write(bytes, 0, HEADER_SIZE)
        var position = HEADER_SIZE.toLong()
        while (position + 8 <= end) {
            val size = size(bytes, position.toInt() + 4)
            val dataEnd = position + 8 + size
            if (dataEnd > end) {
                return null
            }
            val name = name(bytes, position.toInt())
            if (name != "EXIF" && name != "XMP ") {
                val chunk = bytes.copyOfRange(position.toInt(), dataEnd.toInt())
                if (name == "VP8X" && size >= 1) {
                    // Its first byte says which chunks the file holds.
                    chunk[8] = (chunk[8].toInt() and (VP8X_EXIF or VP8X_XMP).inv()).toByte()
                }
                output.write(chunk, 0, chunk.size)
                if (size and 1 == 1L) {
                    output.write(0)
                }
            }
            position = dataEnd + (size and 1)
        }
        val result = output.toByteArray()
        val riffSize = result.size - 8
        for (index in 0 until 4) {
            result[4 + index] = (riffSize ushr (8 * index)).toByte()
        }
        return result
    }

    private fun name(bytes: ByteArray, offset: Int): String =
        String(bytes, offset, 4, Charsets.ISO_8859_1)

    private fun size(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)

}

/**
 * JPEG: the start marker FF D8, then segments — FF, a marker byte, two bytes of big-endian
 * length that count themselves, the data — up to the start of scan (FF DA), behind which the
 * picture itself runs to the end of the file. XMP sits in an APP1 segment (FF E1) that begins
 * with XMP_HEADER; EXIF in one that begins with "Exif".
 */
object SkShotJpeg {
    private val XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.ISO_8859_1)

    private const val APP1 = 0xE1
    private const val START_OF_SCAN = 0xDA
    private const val END_OF_IMAGE = 0xD9

    fun isJpeg(header: ByteArray, length: Int = header.size): Boolean =
        length >= 2 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte()

    // RST0–RST7 and TEM stand alone, without a length.
    private fun standsAlone(marker: Int): Boolean = marker in 0xD0..0xD7 || marker == 0x01

    /** The XMP packet of the JPEG that [input] reads from its first byte, or null. */
    fun readXmp(input: InputStream): ByteArray? {
        if (input.read() != 0xFF || input.read() != 0xD8) {
            return null
        }
        while (true) {
            if (input.read() != 0xFF) {
                return null
            }
            var marker = input.read()
            while (marker == 0xFF) {
                marker = input.read()
            }
            if (marker < 0 || marker == START_OF_SCAN || marker == END_OF_IMAGE) {
                return null
            }
            if (standsAlone(marker)) {
                continue
            }
            val high = input.read()
            val low = input.read()
            if (low < 0) {
                return null
            }
            val length = ((high shl 8) or low) - 2
            if (length < 0) {
                return null
            }
            if (marker == APP1) {
                val data = ByteArray(length)
                if (!readFully(input, data)) {
                    return null
                }
                if (startsWith(data, XMP_HEADER)) {
                    return data.copyOfRange(XMP_HEADER.size, data.size)
                }
            } else if (!skipFully(input, length.toLong())) {
                return null
            }
        }
    }

    /**
     * The same picture without its APP1 segments (EXIF, XMP), byte for byte otherwise — the
     * colour profile in APP2 stays; null when [bytes] is not a JPEG that can be walked to its
     * picture data.
     */
    fun strip(bytes: ByteArray): ByteArray? {
        if (!isJpeg(bytes)) {
            return null
        }
        val output = ByteArrayOutputStream(bytes.size)
        output.write(bytes, 0, 2)
        var position = 2
        while (true) {
            if (position >= bytes.size || bytes[position] != 0xFF.toByte()) {
                return null
            }
            var markerAt = position + 1
            while (markerAt < bytes.size && bytes[markerAt] == 0xFF.toByte()) {
                ++markerAt
            }
            if (markerAt >= bytes.size) {
                return null
            }
            val marker = bytes[markerAt].toInt() and 0xFF
            if (marker == START_OF_SCAN || marker == END_OF_IMAGE) {
                output.write(bytes, position, bytes.size - position)
                return output.toByteArray()
            }
            if (standsAlone(marker)) {
                output.write(bytes, position, markerAt + 1 - position)
                position = markerAt + 1
                continue
            }
            if (markerAt + 2 >= bytes.size) {
                return null
            }
            val length = ((bytes[markerAt + 1].toInt() and 0xFF) shl 8) or
                (bytes[markerAt + 2].toInt() and 0xFF)
            val end = markerAt + 1 + length
            if (length < 2 || end > bytes.size) {
                return null
            }
            if (marker != APP1) {
                output.write(bytes, position, end - position)
            }
            position = end
        }
    }

    private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
        if (data.size < prefix.size) {
            return false
        }
        for (index in prefix.indices) {
            if (data[index] != prefix[index]) {
                return false
            }
        }
        return true
    }
}

private fun readFully(input: InputStream, buffer: ByteArray): Boolean {
    var done = 0
    while (done < buffer.size) {
        val read = input.read(buffer, done, buffer.size - done)
        if (read < 0) {
            return false
        }
        done += read
    }
    return true
}

private fun skipFully(input: InputStream, count: Long): Boolean {
    var left = count
    while (left > 0) {
        val skipped = input.skip(left)
        if (skipped > 0) {
            left -= skipped
        } else if (input.read() < 0) {
            return false
        } else {
            --left
        }
    }
    return true
}

/** The name a clean copy is shared under: the date-time stamp alone. */
object SkShotName {
    private val STAMP = Regex("""(\d{4})-(\d{2})-(\d{2})[_T ](\d{2})[-:.](\d{2})[-:.](\d{2})""")

    /**
     * `yyyy-MM-dd_HH-mm-ss` from the file's own name, else from the creation date the picture
     * carries, else null.
     */
    fun stamp(fileName: String, created: String?): String? {
        val match = STAMP.find(fileName) ?: created?.let { STAMP.find(it) } ?: return null
        val (year, month, day, hour, minute, second) = match.destructured
        return "$year-$month-${day}_$hour-$minute-$second"
    }
}
