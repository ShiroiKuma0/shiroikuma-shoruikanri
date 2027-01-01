/*
 * 白い熊 fork: the search of the file dialog (SkSaveDialog), the same in every sister app
 * (black-yellow-theme skill, "File dialog", "The search").
 *
 * Under the tools line: the field; a line of pills — Name, Tags, Regular expression, one of them
 * always in use, and "How to search"; while tags are typed, a line of tags to complete the word
 * and "All tags". The info and the panel of all tags are built here and shown by the dialog.
 *
 * How the query is read follows from the query: with a " -- " in it, by tags. Only a regular
 * expression is switched on by its pill. The rules themselves are in SkTagNames.kt.
 */

package me.zhanghai.android.files.filelist

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import me.zhanghai.android.files.R
import me.zhanghai.android.files.skui.SK_PILL_MAIN_STROKE_DP
import me.zhanghai.android.files.skui.SK_PILL_STROKE_DP
import me.zhanghai.android.files.skui.SkFlow
import me.zhanghai.android.files.skui.SkTag
import me.zhanghai.android.files.skui.SkTagQuery
import me.zhanghai.android.files.skui.SkTagStore
import me.zhanghai.android.files.skui.SkTagTyping
import me.zhanghai.android.files.skui.SkTags
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.skui.applySkRowIcon
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.util.hideSoftInput
import me.zhanghai.android.files.util.showSoftInput

@SuppressLint("ViewConstructor")
class SkFileDialogSearch(context: Context) : LinearLayout(context) {
    enum class Way { NAME, TAGS, REGEX }

    /** The query was changed, or the way it is read. */
    var onQuery: (query: String, isRegex: Boolean) -> Unit = { _, _ -> }
    var onEnd: () -> Unit = {}
    /** "How to search" and "All tags" were tapped. */
    var onInfo: () -> Unit = {}
    var onAllTags: () -> Unit = {}
    /** The way of searching is another one now: what is open under the pills belongs to it. */
    var onWayChanged: () -> Unit = {}
    /** The field got or lost the focus. */
    var onTyping: () -> Unit = {}

    private val density = resources.displayMetrics.density

    private val fieldBox = LinearLayout(context)
    private val fieldIcon = ImageView(context)
    private val edit = EditText(context)
    private val clearIcon = ImageView(context)
    private val pills = SkFlow(context, dp(5f))
    private val namePill = TextView(context)
    private val tagsPill = TextView(context)
    private val regexPill = TextView(context)
    private val infoPill = TextView(context)
    private val errorText = TextView(context)
    private val suggestionLine = LinearLayout(context)
    private val suggestionScroll = HorizontalScrollView(context)
    private val suggestions = LinearLayout(context)
    private val allTagsPill = TextView(context)

    private var isRegex = false
    private var shownWay = Way.NAME
    // The tags of a query that was switched back to Name, for a second thought.
    private var droppedTags = ""
    private var isFilling = false

    var allTags: SkAllTags? = null
        set(value) {
            field = value
            updateSuggestions()
        }

    /** Which of the two is open under the pills: its pill has the thick frame. */
    var isInfoOpen = false
        set(value) {
            field = value
            stylePills()
        }
    var isTagPanelOpen = false
        set(value) {
            field = value
            stylePills()
        }

    val query: String
        get() = edit.text.toString()

    val way: Way
        get() = when {
            isRegex -> Way.REGEX
            SkTagQuery.divider(query) != null -> Way.TAGS
            else -> Way.NAME
        }

    val isTyping: Boolean
        get() = edit.isFocused

    init {
        orientation = VERTICAL
        setPadding(dp(14f), 0, dp(14f), 0)

        fieldBox.gravity = Gravity.CENTER_VERTICAL
        fieldBox.setPadding(dp(12f), 0, dp(4f), 0)
        fieldIcon.setImageResource(R.drawable.search_icon_control_normal_24dp)
        fieldBox.addView(fieldIcon, LayoutParams(dp(19f), dp(19f)).apply { marginEnd = dp(8f) })
        edit.setTag(R.id.sk_watched, true)
        edit.background = null
        edit.setPadding(0, dp(7f), 0, dp(7f))
        edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        edit.imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        edit.setHint(R.string.sk_fd_search_hint)
        edit.setOnEditorActionListener { _, _, _ ->
            stopTyping()
            true
        }
        edit.setOnFocusChangeListener { _, _ -> onTyping() }
        edit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                colorTags(s)
                if (!isFilling) {
                    queryChanged()
                }
            }
        })
        fieldBox.addView(edit, LayoutParams(0, WRAP_CONTENT, 1f))
        clearIcon.setImageResource(R.drawable.close_icon_white_24dp)
        clearIcon.setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
        clearIcon.contentDescription = context.getString(R.string.sk_fd_search_clear)
        clearIcon.setOnClickListener { if (query.isEmpty()) onEnd() else setQuery("") }
        fieldBox.addView(clearIcon, LayoutParams(dp(38f), dp(38f)))
        addView(fieldBox, LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        for (pill in listOf(namePill, tagsPill, regexPill, infoPill, allTagsPill)) {
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            pill.maxLines = 1
        }
        namePill.setOnClickListener { useName() }
        tagsPill.setOnClickListener { useTags() }
        regexPill.setOnClickListener { useRegex() }
        infoPill.setOnClickListener { onInfo() }
        for (pill in listOf(namePill, tagsPill, regexPill, infoPill)) {
            pills.addView(pill, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }
        addView(pills, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(5f) })

        suggestionLine.gravity = Gravity.CENTER_VERTICAL
        suggestionScroll.isHorizontalScrollBarEnabled = false
        suggestionScroll.addView(suggestions)
        suggestionLine.addView(suggestionScroll, LayoutParams(0, WRAP_CONTENT, 1f))
        allTagsPill.setOnClickListener { onAllTags() }
        suggestionLine.addView(
            allTagsPill,
            LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(5f) }
        )
        addView(
            suggestionLine, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(5f) }
        )

        errorText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        errorText.setPadding(dp(4f), dp(5f), dp(4f), 0)
        errorText.isVisible = false
        addView(errorText, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        // The space above the path.
        addView(View(context), LayoutParams(MATCH_PARENT, dp(8f)))
        applyColors()
    }

    private fun dp(value: Float): Int = Math.round(value * density)

    /** Take up a search: a new one, or the one that was there before the screen was turned. */
    fun begin(query: String, isRegex: Boolean) {
        isFilling = true
        this.isRegex = isRegex
        droppedTags = ""
        edit.setText(query)
        edit.setSelection(edit.length())
        isFilling = false
        setError(null)
        updateWay()
    }

    fun startTyping() {
        edit.requestFocus()
        edit.post { edit.showSoftInput() }
    }

    fun stopTyping() {
        edit.hideSoftInput()
        edit.clearFocus()
    }

    fun setQuery(query: String) {
        edit.setText(query)
        edit.setSelection(edit.length())
    }

    fun setError(error: String?) {
        errorText.text = error
        errorText.isVisible = !error.isNullOrEmpty()
    }

    private fun queryChanged() {
        updateWay()
        onQuery(query, isRegex)
    }

    private fun updateWay() {
        val way = way
        stylePills()
        updateSuggestions()
        if (way != shownWay) {
            shownWay = way
            onWayChanged()
        }
    }

    private fun useName() {
        isRegex = false
        val (name, tags) = SkTagTyping.split(query)
        if (tags.isNotEmpty()) {
            droppedTags = tags
            setQuery(name)
        } else {
            colorTags(edit.text)
            queryChanged()
        }
    }

    private fun useTags() {
        if (way == Way.TAGS) {
            return
        }
        isRegex = false
        val query = query
        if (SkTagQuery.divider(query) != null) {
            colorTags(edit.text)
            queryChanged()
        } else {
            setQuery(
                if (droppedTags.isNotEmpty()) query + droppedTags
                else SkTagTyping.withDivider(query)
            )
            droppedTags = ""
        }
    }

    private fun useRegex() {
        if (!isRegex) {
            isRegex = true
            colorTags(edit.text)
            queryChanged()
        }
    }

    // From " -- " on the text is bold and in the colour of the tags.
    private fun colorTags(text: Editable) {
        text.getSpans(0, text.length, TagColor::class.java).forEach { text.removeSpan(it) }
        text.getSpans(0, text.length, TagBold::class.java).forEach { text.removeSpan(it) }
        val start = SkTagQuery.divider(text.toString())?.first ?: return
        if (isRegex) {
            return
        }
        for (span in listOf(TagColor(skColor(SkThemeSlot.SEARCH_TAGS)), TagBold())) {
            text.setSpan(span, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private class TagColor(color: Int) : ForegroundColorSpan(color)

    private class TagBold : StyleSpan(Typeface.BOLD)

    fun applyColors() {
        fieldBox.background = GradientDrawable().apply {
            cornerRadius = 100 * density
            setColor(skColor(SkThemeSlot.SAVE_GROUND))
            setStroke(dp(1.25f), skColor(SkThemeSlot.SAVE_FIELD_FRAME))
        }
        val ink = skColor(SkThemeSlot.SAVE_FIELD_TEXT)
        fieldIcon.imageTintList = ColorStateList.valueOf(ink)
        clearIcon.imageTintList = ColorStateList.valueOf(ink)
        edit.setTextColor(ink)
        edit.setHintTextColor(skColor(SkThemeSlot.SAVE_INFO))
        errorText.setTextColor(skColor(SkThemeSlot.DANGER))
        colorTags(edit.text)
        stylePills()
        updateSuggestions()
    }

    private fun stylePills() {
        val way = way
        stylePill(namePill, "Aa", SkThemeSlot.SAVE_SIGN_NAME, R.string.sk_fd_way_name, way == Way.NAME)
        stylePill(tagsPill, "--", SkThemeSlot.SEARCH_TAGS, R.string.sk_fd_way_tags, way == Way.TAGS)
        stylePill(
            regexPill, "^…$", SkThemeSlot.SAVE_SIGN_REGEX, R.string.sk_fd_way_regex,
            way == Way.REGEX
        )
        stylePill(infoPill, null, SkThemeSlot.SAVE_ICON_HELP, R.string.sk_fd_way_info, isInfoOpen)
        infoPill.applySkRowIcon(R.drawable.sk_ic_book_open, skColor(SkThemeSlot.SAVE_ICON_HELP))
        infoPill.compoundDrawablePadding = dp(5f)
        stylePill(
            allTagsPill, null, SkThemeSlot.SEARCH_TAGS, R.string.sk_fd_all_tags, isTagPanelOpen
        )
        val arrow = AppCompatResources.getDrawable(context, R.drawable.sk_ic_drop_down)!!.mutate()
        arrow.setTint(skColor(SkThemeSlot.PILL_TEXT))
        arrow.setBounds(0, 0, dp(16f), dp(16f))
        allTagsPill.compoundDrawablePadding = 0
        allTagsPill.setPadding(dp(11f), dp(5f), dp(7f), dp(5f))
        allTagsPill.setCompoundDrawablesRelative(null, null, arrow, null)
    }

    // The sign in its colour stands where another pill has its icon.
    private fun stylePill(
        pill: TextView,
        sign: String?,
        slot: SkThemeSlot,
        @StringRes label: Int,
        isOn: Boolean
    ) {
        val text = SpannableStringBuilder()
        if (sign != null) {
            text.append(sign).append(" ")
            text.setSpan(
                ForegroundColorSpan(skColor(slot)), 0, sign.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            text.setSpan(
                StyleSpan(Typeface.BOLD), 0, sign.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        text.append(context.getString(label))
        pill.text = text
        pill.applySkPill(main = isOn)
        pill.setPadding(dp(11f), dp(5f), dp(11f), dp(5f))
        pill.isSelected = isOn
    }

    // The tags that begin with the word that is typed; the most used ones while there is none.
    private fun updateSuggestions() {
        val isShown = way == Way.TAGS
        suggestionLine.isVisible = isShown
        if (!isShown) {
            return
        }
        val list = SkTagStore.tags()
        val query = query
        val word = SkTags.fold(SkTagTyping.word(query))
        fun begins(tag: String): Boolean {
            val folded = SkTags.fold(tag)
            // "227" offers "[227]", "2019" offers "(2019)".
            return folded.startsWith(word) || folded.trimStart('[', '(').startsWith(word)
        }
        val also = list.associateBy { it.name }
        val counted = allTags?.let { it.codes + it.years + it.words }.orEmpty()
            .sortedByDescending { it.second }
        val names = counted.mapTo(HashSet()) { it.first }
        val candidates = counted + list.filter { it.name !in names }.map { it.name to 0 }
        val terms = SkTagTyping.terms(query)
        val fitting = candidates.asSequence().filter { (tag, _) ->
            if (word.isEmpty()) {
                tag !in terms
            } else {
                begins(tag) || also[tag]?.also.orEmpty().any { SkTags.fold(it).startsWith(word) }
            }
        }.take(SUGGESTIONS_MOST).toList()
        suggestions.removeAllViews()
        fitting.forEachIndexed { index, (tag, count) ->
            suggestions.addView(
                chip(tag, also[tag], count, false) { setQuery(SkTagTyping.complete(this.query, tag)) },
                LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
                    .apply { marginStart = if (index == 0) 0 else dp(5f) }
            )
        }
        suggestionScroll.scrollTo(0, 0)
    }

    // A tag, a word of the list that finds it, and in how many names it stands.
    private fun chip(
        tag: String,
        listed: SkTag?,
        count: Int,
        isOn: Boolean,
        onTap: () -> Unit
    ): TextView =
        TextView(context).apply {
            val text = SpannableStringBuilder(tag)
            fun add(more: String, slot: SkThemeSlot) {
                val start = text.length
                text.append(" ").append(more)
                text.setSpan(
                    ForegroundColorSpan(skColor(slot)), start, text.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            listed?.also?.firstOrNull()?.let { add(it, SkThemeSlot.SAVE_INFO) }
            if (count > 0) {
                add(count.toString(), SkThemeSlot.SEARCH_TAGS)
            }
            this.text = text
            maxLines = 1
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(skColor(SkThemeSlot.SEARCH_CHIP_TEXT))
            typeface = if (isOn) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setPadding(dp(11f), dp(5f), dp(11f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = 100 * density
                setStroke(
                    maxOf(1, dp(if (isOn) SK_PILL_MAIN_STROKE_DP else SK_PILL_STROKE_DP)),
                    skColor(SkThemeSlot.SEARCH_TAGS)
                )
            }
            isSelected = isOn
            setOnClickListener { onTap() }
        }

    /** The panel "All tags": what is chosen, the groups of the tag list, then the others. */
    fun buildTagPanel(onClose: () -> Unit, onChanged: () -> Unit): Panel {
        val content = LinearLayout(context).apply { orientation = VERTICAL }
        val list = SkTagStore.tags()
        val listed = list.associateBy { it.name }
        val all = allTags
        val counts = HashMap<String, Int>()
        listOfNotNull(all?.codes, all?.years, all?.words)
            .forEach { tags -> tags.forEach { (tag, count) -> counts[tag] = count } }
        val query = query

        fun group(title: String, tags: List<String>, isRaw: Boolean = false) {
            if (tags.isEmpty()) {
                return
            }
            content.addView(heading(title))
            val flow = SkFlow(context, dp(6f))
            for (tag in tags) {
                val terms = if (isRaw) listOf(tag) else SkTagTyping.termsOf(query, tag, list)
                flow.addView(
                    chip(tag, listed[tag], counts[tag] ?: 0, terms.isNotEmpty()) {
                        setQuery(
                            if (terms.isNotEmpty()) {
                                SkTagTyping.remove(this.query, terms)
                            } else {
                                SkTagTyping.add(this.query, tag)
                            }
                        )
                        onChanged()
                    }
                )
            }
            content.addView(flow, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

        // As they are written in the field, "-" and "|" included.
        group(context.getString(R.string.sk_fd_tags_chosen), SkTagTyping.terms(query), true)
        val tagsTitle = context.getString(R.string.sk_fd_way_tags)
        for ((title, tags) in list.groupBy { it.group }) {
            group(title.ifEmpty { tagsTitle }, tags.map { it.name })
        }
        fun most(tags: List<Pair<String, Int>>?) =
            tags.orEmpty().map { it.first }.filter { it !in listed }.take(TAGS_MOST)
        group(context.getString(R.string.sk_search_group_codes), most(all?.codes))
        group(context.getString(R.string.sk_search_group_years), most(all?.years))
        group(
            if (list.isEmpty()) tagsTitle else context.getString(R.string.sk_fd_tags_not_listed),
            most(all?.words)
        )
        return Panel(
            context, context.getString(R.string.sk_fd_tags_title),
            context.getString(R.string.sk_fd_tags_help), content, onClose
        )
    }

    /** The info of the way that is in use. [isWide]: the explanation beside its example. */
    fun buildInfo(isWide: Boolean, onClose: () -> Unit): Panel {
        val content = LinearLayout(context).apply { orientation = VERTICAL }
        fun paragraph(@StringRes res: Int, slot: SkThemeSlot = SkThemeSlot.SAVE_LABEL) {
            content.addView(line(context.getString(res), slot).apply { setPadding(0, dp(2f), 0, 0) })
        }

        fun row(head: View, explanation: String) {
            val row = LinearLayout(context).apply {
                orientation = if (isWide) HORIZONTAL else VERTICAL
                gravity = if (isWide) Gravity.CENTER_VERTICAL else Gravity.START
                setPadding(0, dp(3f), 0, dp(3f))
            }
            val box = FrameLayout(context).apply {
                addView(head, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            }
            row.addView(box, LayoutParams(if (isWide) dp(210f) else MATCH_PARENT, WRAP_CONTENT))
            row.addView(
                line(explanation, SkThemeSlot.SAVE_LABEL),
                if (isWide) {
                    LayoutParams(0, WRAP_CONTENT, 1f)
                } else {
                    LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                        marginStart = dp(11f)
                        topMargin = dp(2f)
                    }
                }
            )
            content.addView(row, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

        fun signs(vararg signs: Pair<String, Int>) {
            content.addView(heading(context.getString(R.string.sk_fd_info_signs)))
            for ((sign, res) in signs) {
                row(
                    line(sign, SkThemeSlot.SEARCH_TAGS).apply {
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(11f), 0, dp(11f), 0)
                    },
                    context.getString(res)
                )
            }
        }

        fun examples(vararg examples: Pair<String, Int>) {
            content.addView(heading(context.getString(R.string.sk_fd_info_examples)))
            for ((example, res) in examples) {
                val pill = TextView(context).apply {
                    text = example
                    maxLines = 1
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    applySkPill(ink = skColor(SkThemeSlot.SEARCH_TAGS))
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(11f), dp(4f), dp(11f), dp(4f))
                    setOnClickListener {
                        onClose()
                        setQuery(example)
                    }
                }
                row(pill, context.getString(res))
            }
        }

        val title = when (way) {
            Way.NAME -> {
                paragraph(R.string.sk_fd_info_name)
                paragraph(R.string.sk_fd_info_name_tags)
                paragraph(R.string.sk_fd_info_name_case)
                R.string.sk_fd_info_name_title
            }
            Way.TAGS -> {
                paragraph(R.string.sk_fd_info_tags)
                paragraph(R.string.sk_fd_info_tags_form)
                examples(
                    "sumo -- 相撲" to R.string.sk_fd_info_tags_1,
                    "-- [227]" to R.string.sk_fd_info_tags_2,
                    "-- 2019" to R.string.sk_fd_info_tags_3,
                    "-- 相撲 歴史" to R.string.sk_fd_info_tags_4,
                    "-- 相撲|歴史" to R.string.sk_fd_info_tags_5,
                    "-- 相撲 -歴史" to R.string.sk_fd_info_tags_6,
                    "--" to R.string.sk_fd_info_tags_7
                )
                content.addView(View(context), LayoutParams(MATCH_PARENT, dp(8f)))
                paragraph(R.string.sk_fd_info_tags_list, SkThemeSlot.SAVE_INFO)
                paragraph(R.string.sk_fd_info_tags_without, SkThemeSlot.SAVE_INFO)
                R.string.sk_fd_info_tags_title
            }
            Way.REGEX -> {
                paragraph(R.string.sk_fd_info_regex)
                signs(
                    ".   .*" to R.string.sk_fd_info_regex_1, "^   $" to R.string.sk_fd_info_regex_2,
                    "[abc]   [0-9]   \\d" to R.string.sk_fd_info_regex_3,
                    "*   +   ?   {4}" to R.string.sk_fd_info_regex_4,
                    "a|b   ( )" to R.string.sk_fd_info_regex_5,
                    "\\.   \\[   \\(" to R.string.sk_fd_info_regex_6
                )
                examples(
                    "\\.pdf$" to R.string.sk_fd_info_regex_7,
                    "^IMG_2026" to R.string.sk_fd_info_regex_8,
                    "\\.(jpg|png)$" to R.string.sk_fd_info_regex_9,
                    "\\[227\\]" to R.string.sk_fd_info_regex_10
                )
                R.string.sk_fd_info_regex_title
            }
        }
        return Panel(context, context.getString(title), null, content, onClose)
    }

    private fun line(text: String, slot: SkThemeSlot): TextView =
        TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(skColor(slot))
        }

    private fun heading(text: String): TextView =
        line(text, SkThemeSlot.SAVE_INFO).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2f), dp(10f), 0, dp(4f))
        }

    /** A card with a title and ✕; what it holds scrolls when the room is short. */
    @SuppressLint("ViewConstructor")
    class Panel(
        context: Context,
        title: String,
        help: String?,
        content: View,
        onClose: () -> Unit
    ) : LinearLayout(context) {
        val scroll = android.widget.ScrollView(context)

        init {
            val density = resources.displayMetrics.density
            fun dp(value: Float) = Math.round(value * density)
            orientation = VERTICAL
            // Touches do not go through to what lies under the card.
            isClickable = true
            clipToOutline = true
            background = GradientDrawable().apply {
                cornerRadius = 16 * density
                setColor(skColor(SkThemeSlot.SAVE_GROUND))
                setStroke(dp(1.5f), skColor(SkThemeSlot.MENU_FRAME))
            }
            val head = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14f), dp(4f), dp(4f), 0)
            }
            val texts = LinearLayout(context).apply { orientation = VERTICAL }
            texts.addView(
                TextView(context).apply {
                    text = title
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(skColor(SkThemeSlot.SAVE_TITLE))
                }
            )
            if (help != null) {
                texts.addView(
                    TextView(context).apply {
                        text = help
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(skColor(SkThemeSlot.SAVE_INFO))
                    }
                )
            }
            head.addView(texts, LayoutParams(0, WRAP_CONTENT, 1f))
            head.addView(
                ImageView(context).apply {
                    setImageResource(R.drawable.close_icon_white_24dp)
                    imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.SAVE_TOOL))
                    setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
                    contentDescription = context.getString(R.string.sk_fd_close)
                    setOnClickListener { onClose() }
                },
                LayoutParams(dp(44f), dp(44f))
            )
            addView(head, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            content.setPadding(dp(14f), 0, dp(14f), dp(14f))
            scroll.addView(content)
            addView(scroll, LayoutParams(MATCH_PARENT, 0, 1f))
        }
    }

    companion object {
        private const val SUGGESTIONS_MOST = 20
        private const val TAGS_MOST = 150
    }
}
