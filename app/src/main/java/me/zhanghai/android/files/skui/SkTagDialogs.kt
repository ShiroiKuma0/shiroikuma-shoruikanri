/*
 * 白い熊 fork (skui): the two dialogs of the tags after " -- " in file names.
 *
 * SkTagsDialog — "Tags…" on one file or on a selection: the chips of the tag list (a filter
 * line, the chosen ones first, then the groups of the list by their headlines) add or
 * remove tags in the names of all chosen files. Only the tag part of a name is written, in
 * the written order (SkTags.order); a file whose tags do not change is not touched, and a
 * name that exists already is never overwritten. A tag typed there that the list does not
 * have is offered for the list, and the list file is written only on a "yes".
 *
 * SkTagReportDialog — "Tags of this directory": every tag of the names under a directory
 * with its count, the tags used once, the tags the list does not have, and the names that
 * are not in NFC.
 */

package me.zhanghai.android.files.skui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.getSystemService
import java.util.concurrent.atomic.AtomicBoolean
import java8.nio.file.LinkOption
import java8.nio.file.Path
import kotlin.concurrent.thread
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filelist.name
import me.zhanghai.android.files.provider.common.exists
import me.zhanghai.android.files.provider.common.moveTo
import me.zhanghai.android.files.provider.common.search
import me.zhanghai.android.files.util.copyText
import me.zhanghai.android.files.util.showToast

object SkTagsDialog {
    // What happens to a tag in the names of the chosen files.
    private enum class Want { ON, OFF, KEEP }

    fun show(activity: Activity, files: List<FileItem>, onDone: () -> Unit) {
        if (files.isEmpty()) {
            return
        }
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = Math.round(value * density)
        val names = files.map { SkTagName.split(it.name, it.attributes.isDirectory) }
        val list = SkTagStore.tags()
        // How many of the files carry each tag now.
        val carried = LinkedHashMap<String, Int>()
        names.forEach { name ->
            name.tags.distinct().forEach { carried[it] = (carried[it] ?: 0) + 1 }
        }
        val want = LinkedHashMap<String, Want>()
        carried.forEach { (tag, count) ->
            want[tag] = if (count == files.size) Want.ON else Want.KEEP
        }

        val filterEdit = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setHint(R.string.sk_tags_filter_hint)
            maxLines = 1
        }
        val content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(activity).apply { addView(content) }

        fun colourOf(tag: String): Int = skColor(
            when {
                SkTags.isCode(tag) -> SkThemeSlot.SEARCH_CODES
                SkTags.isYear(tag) -> SkThemeSlot.SEARCH_YEARS
                else -> SkThemeSlot.SEARCH_TAGS
            }
        )

        fun heading(text: String) = TextView(activity).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(skColor(SkThemeSlot.TEXT_SECONDARY))
            setPadding(0, dp(10), 0, dp(4))
        }

        lateinit var rebuild: () -> Unit

        fun chip(tag: String, label: String = tag): TextView = TextView(activity).apply {
            val state = want[tag] ?: Want.OFF
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(skColor(SkThemeSlot.SEARCH_CHIP_TEXT))
            typeface = Typeface.create(
                Typeface.SANS_SERIF, if (state == Want.ON) Typeface.BOLD else Typeface.NORMAL
            )
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 100 * density
                when (state) {
                    Want.ON -> setStroke(Math.round(SK_PILL_MAIN_STROKE_DP * density), colourOf(tag))
                    // Some of the files have it: a broken frame, until 白い熊 decides.
                    Want.KEEP -> setStroke(
                        Math.round(SK_PILL_MAIN_STROKE_DP * density), colourOf(tag),
                        6 * density, 4 * density
                    )
                    Want.OFF -> setStroke(
                        maxOf(1, Math.round(SK_PILL_STROKE_DP * density)),
                        skColor(SkThemeSlot.SEARCH_CHIP_FRAME)
                    )
                }
            }
            setOnClickListener {
                val mixed = (carried[tag] ?: 0) in 1 until files.size
                val next = when (state) {
                    Want.OFF -> if (mixed) Want.KEEP else Want.ON
                    Want.KEEP -> Want.ON
                    Want.ON -> Want.OFF
                }
                if (next == Want.OFF && tag !in carried) {
                    want.remove(tag)
                } else {
                    want[tag] = next
                }
                rebuild()
            }
        }

        rebuild = {
            content.removeAllViews()
            val filter = filterEdit.text.toString().trim()
            val folded = SkTags.fold(filter)
            fun shown(tag: String) = folded.isEmpty() || SkTags.fold(tag).contains(folded)
            // A tag that is typed and is neither chosen nor in the list can be added.
            val typed = SkTags.clean(filter)
            if (typed.isNotEmpty() && typed !in want && list.none { it.name == typed }) {
                content.addView(
                    SkFlow(activity, dp(6)).apply {
                        addView(chip(typed, activity.getString(R.string.sk_tags_add, typed)))
                    }
                )
            }
            val chosen = SkTags.order(want.keys.toList()).filter { shown(it) }
            if (chosen.isNotEmpty()) {
                content.addView(heading(activity.getString(R.string.sk_tags_chosen)))
                content.addView(SkFlow(activity, dp(6)).apply { chosen.forEach { addView(chip(it)) } })
            }
            val rest = list.filter { it.name !in want && it.fits(filter) }
            rest.groupBy { it.group }.forEach { (group, tags) ->
                content.addView(
                    heading(group.ifEmpty { activity.getString(R.string.sk_tags_ungrouped) })
                )
                content.addView(
                    SkFlow(activity, dp(6)).apply { tags.forEach { addView(chip(it.name)) } }
                )
            }
            if (list.isEmpty()) {
                content.addView(
                    heading(
                        activity.getString(
                            if (SkTagStore.path.isEmpty()) {
                                R.string.sk_tags_no_list
                            } else {
                                R.string.sk_tags_list_unreadable
                            }
                        )
                    )
                )
            }
        }
        filterEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                rebuild()
            }
        })
        rebuild()

        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), 0)
            addView(filterEdit)
            addView(
                scroll,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            )
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(
                if (files.size == 1) {
                    activity.getString(R.string.sk_tags_title)
                } else {
                    activity.getString(R.string.sk_tags_title_count, files.size)
                }
            )
            .setView(form)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                apply(activity, files, names, want.toMap(), list, onDone)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun apply(
        activity: Activity,
        files: List<FileItem>,
        names: List<SkTagName>,
        want: Map<String, Want>,
        list: List<SkTag>,
        onDone: () -> Unit
    ) {
        val on = want.filterValues { it == Want.ON }.keys
        val off = want.filterValues { it == Want.OFF }.keys
        // Old path to new name, for the files whose tags change.
        val renames = ArrayList<Pair<Path, String>>()
        files.forEachIndexed { index, file ->
            val name = names[index]
            val tags = name.tags.filter { it !in off } + on.filter { it !in name.tags }
            if (tags.toSet() != name.tags.toSet()) {
                renames += file.path to name.with(tags)
            }
        }
        if (renames.isEmpty()) {
            return
        }
        thread(name = "sk-tags") {
            var renamed = 0
            var existing = 0
            var failed = 0
            for ((path, newName) in renames) {
                val target = path.resolveSibling(newName)
                try {
                    // A name that is taken stays taken: nothing is ever overwritten.
                    if (target.exists(LinkOption.NOFOLLOW_LINKS)) {
                        ++existing
                    } else {
                        path.moveTo(target)
                        ++renamed
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    ++failed
                }
            }
            activity.runOnUiThread {
                val message = StringBuilder(activity.getString(R.string.sk_tags_renamed, renamed))
                if (existing > 0) {
                    message.append('\n')
                        .append(activity.getString(R.string.sk_tags_skipped_existing, existing))
                }
                if (failed > 0) {
                    message.append('\n').append(activity.getString(R.string.sk_tags_failed, failed))
                }
                activity.showToast(message.toString())
                if (!activity.isFinishing && !activity.isDestroyed) {
                    onDone()
                    offerForList(activity, on, list)
                }
            }
        }
    }

    // Word tags that were added and that the list does not have: offered, never written
    // unasked.
    private fun offerForList(activity: Activity, added: Set<String>, list: List<SkTag>) {
        if (!SkTagStore.hasFile) {
            return
        }
        val unknown = added.filter { tag ->
            !SkTags.isCode(tag) && !SkTags.isYear(tag) && list.none { it.name == tag }
        }
        if (unknown.isEmpty()) {
            return
        }
        SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_tags_add_to_list)
            .setMessage(
                activity.getString(
                    R.string.sk_tags_add_to_list_message, unknown.joinToString(", "),
                    SkTagStore.path
                )
            )
            .setPositiveButton(R.string.sk_tags_add_to_list_yes) { _, _ ->
                thread(name = "sk-tag-list") {
                    val written = SkTagStore.add(unknown)
                    activity.runOnUiThread {
                        activity.showToast(
                            if (written) R.string.sk_tags_list_written else R.string.sk_tags_list_failed
                        )
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

object SkTagReportDialog {
    fun show(activity: Activity, directory: Path) {
        val isCancelled = AtomicBoolean()
        val dialog = SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_tags_report)
            .setMessage(R.string.sk_tags_report_reading)
            .setPositiveButton(R.string.copy, null)
            .setNegativeButton(R.string.close, null)
            .show()
        dialog.setOnDismissListener { isCancelled.set(true) }
        val message = dialog.findViewById<TextView>(android.R.id.message)
        message?.setTextIsSelectable(true)
        thread(name = "sk-tag-report") {
            val names = ArrayList<String>()
            try {
                directory.search("", 500) { paths ->
                    if (isCancelled.get()) {
                        throw InterruptedException()
                    }
                    paths.forEach { path -> path.fileName?.toString()?.let { names += it } }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            if (isCancelled.get()) {
                return@thread
            }
            val report = SkTagReport.of(names, SkTagStore.tags())
            activity.runOnUiThread {
                if (!dialog.isShowing) {
                    return@runOnUiThread
                }
                val text = text(activity, report)
                message?.text = text
                dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
                    ?.setOnClickListener {
                        activity.getSystemService<ClipboardManager>()
                            ?.copyText(text.toString(), activity)
                    }
            }
        }
    }

    private fun text(context: Context, report: SkTagReport): CharSequence {
        val text = SpannableStringBuilder()
        fun heading(value: String) {
            if (text.isNotEmpty()) {
                text.append("\n\n")
            }
            val start = text.length
            text.append(value)
            text.setSpan(StyleSpan(Typeface.BOLD), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(
                ForegroundColorSpan(skColor(SkThemeSlot.ACCENT)), start, text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        fun counted(titleRes: Int, counts: Map<String, Int>) {
            if (counts.isEmpty()) {
                return
            }
            heading(context.getString(titleRes, counts.size))
            SkTagCounts.sorted(counts).forEach { (tag, count) ->
                text.append('\n').append(tag).append("  ").append(count.toString())
            }
        }
        heading(
            context.getString(
                R.string.sk_tags_report_names, report.names, report.counts.tagged
            )
        )
        counted(R.string.sk_tags_report_codes, report.counts.codes)
        counted(R.string.sk_tags_report_years, report.counts.years)
        counted(R.string.sk_tags_report_tags, report.counts.words)
        if (report.once.isNotEmpty()) {
            heading(context.getString(R.string.sk_tags_report_once, report.once.size))
            text.append('\n').append(report.once.joinToString("  "))
        }
        if (report.unlisted.isNotEmpty() && SkTagStore.path.isNotEmpty()) {
            heading(context.getString(R.string.sk_tags_report_unlisted, report.unlisted.size))
            report.unlisted.forEach { (tag, known) ->
                text.append('\n').append(tag)
                // The list knows the word, under another written form.
                if (known != null) {
                    text.append(" → ").append(known)
                }
            }
        }
        if (SkTagStore.path.isEmpty()) {
            heading(context.getString(R.string.sk_tags_no_list))
        }
        if (report.notNfc.isNotEmpty()) {
            heading(context.getString(R.string.sk_tags_report_not_nfc, report.notNfc.size))
            report.notNfc.take(NOT_NFC_MOST).forEach { text.append('\n').append(it) }
            if (report.notNfc.size > NOT_NFC_MOST) {
                text.append("\n…")
            }
        }
        return text
    }

    private const val NOT_NFC_MOST = 200
}

/** A minimal wrapping row layout (also the wide size of the filters' fold-under). */
@SuppressLint("ViewConstructor")
internal class SkFlow(context: Context, private val gap: Int) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val inner = width - paddingLeft - paddingRight
        var x = 0
        var y = paddingTop
        var rowHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) {
                continue
            }
            measureChild(
                child, MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            )
            if (x > 0 && x + child.measuredWidth > inner) {
                x = 0
                y += rowHeight + gap
                rowHeight = 0
            }
            x += child.measuredWidth + gap
            rowHeight = maxOf(rowHeight, child.measuredHeight)
        }
        setMeasuredDimension(width, y + rowHeight + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val inner = width - paddingLeft - paddingRight
        var x = paddingLeft
        var y = paddingTop
        var rowHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) {
                continue
            }
            if (x > paddingLeft && x + child.measuredWidth > paddingLeft + inner) {
                x = paddingLeft
                y += rowHeight + gap
                rowHeight = 0
            }
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
            x += child.measuredWidth + gap
            rowHeight = maxOf(rowHeight, child.measuredHeight)
        }
    }
}
