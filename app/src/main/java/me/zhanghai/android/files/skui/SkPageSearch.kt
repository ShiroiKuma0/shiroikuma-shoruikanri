/*
 * 白い熊 fork (skui): the search of the UI page — a field above the chip index that finds any item
 * of the page, in every language the app offers at once (black-yellow theme, "Search").
 *
 * The index cannot be forgotten: it is not written beside the page but taken from it. Every row
 * builder of SkUiActivity first names its row (SkUiActivity.named); before the page is drawn all
 * sections, the folded ones too, are run once with nothing drawn, and what they name is the
 * index. The same count then finds the row's view for the jump.
 *
 * Every word typed must stand somewhere in an item: in its label, in the label it stands under,
 * in its description or in the names of its options. Case, the marks above Latin letters and
 * full-width forms make no difference. Hits come in three groups — headings, then items found by
 * their label, then the rest — each in the order of the page.
 */

package me.zhanghai.android.files.skui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import me.zhanghai.android.files.R
import java.text.Normalizer
import java.util.Locale
import kotlin.concurrent.thread

/** A text of the page that can be read in any language of the app. */
fun interface SkText {
    fun read(context: Context): String
}

/** A string resource, with arguments that may be texts themselves. */
fun skText(@StringRes res: Int, vararg arguments: Any): SkText =
    SkText { context ->
        if (arguments.isEmpty()) {
            context.getString(res)
        } else {
            context.getString(
                res, *arguments.map { if (it is SkText) it.read(context) else it }.toTypedArray()
            )
        }
    }

/** One entry of a string array. */
fun skTextOf(@ArrayRes res: Int, index: Int): SkText =
    SkText { it.resources.getStringArray(res).getOrNull(index).orEmpty() }

/** A text that is the same in every language: a name, a path, a value. */
fun skRawText(text: String): SkText = SkText { text }

/**
 * An item of the page.
 *
 * @param number its place among the rows of its section, 0 for the section's heading.
 * @param path the label the item stands under, where its own label does not say enough.
 * @param more what else leads to it: its description, the names of its options, notes under it.
 */
class SkPageItem(
    val sectionKey: String,
    val sectionTitle: SkText,
    val sectionIcon: () -> Drawable?,
    val number: Int,
    val label: SkText,
    val path: SkText?,
    val more: MutableList<SkText>
)

class SkPageSearch(
    private val activity: Activity,
    private val onJump: (sectionKey: String, number: Int) -> Unit
) {
    private class Words(val raw: String) {
        val folded = fold(raw)
    }

    private class Entry(
        val item: SkPageItem,
        val label: List<Words>,
        val own: List<Words>,
        val more: List<Words>
    )

    private class Hit(val item: SkPageItem, val rank: Int, val note: String?)

    private val density = activity.resources.displayMetrics.density
    private fun dp(value: Float) = Math.round(value * density)

    private var items: List<SkPageItem> = emptyList()
    private var signature: List<String> = emptyList()
    private var entries: List<Entry> = emptyList()

    private val magnifier = ImageView(activity)
    private val field = EditText(activity)
    private val clear = ImageView(activity)
    private val box = LinearLayout(activity)
    private val list = LinearLayout(activity)

    /** The field with the hits under it; the page puts it back at every rebuild. */
    val view = LinearLayout(activity)

    init {
        view.orientation = LinearLayout.VERTICAL
        box.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(dp(14f), 0, dp(6f), 0)
        }
        magnifier.setImageResource(R.drawable.search_icon_control_normal_24dp)
        box.addView(magnifier, LinearLayout.LayoutParams(dp(22f), dp(22f)))
        field.apply {
            setHint(R.string.sk_ui_search_hint)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            background = null
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            // No full-screen editor when the phone lies on its side.
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            setPadding(dp(10f), dp(9f), dp(6f), dp(9f))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}

                override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) {}

                override fun afterTextChanged(s: Editable) = showHits()
            })
            // The text stays after a jump; touching the field brings the hits back.
            setOnClickListener { showHits() }
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    showHits()
                }
            }
            setOnEditorActionListener { _, _, _ ->
                hideKeyboard()
                true
            }
        }
        box.addView(field, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        clear.apply {
            setImageResource(R.drawable.close_icon_control_normal_24dp)
            contentDescription = activity.getString(R.string.sk_ui_search_clear)
            scaleType = ImageView.ScaleType.CENTER
            isVisible = false
            setOnClickListener { field.setText("") }
        }
        box.addView(clear, LinearLayout.LayoutParams(dp(40f), dp(40f)))
        view.addView(
            box, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        list.orientation = LinearLayout.VERTICAL
        list.isVisible = false
        view.addView(
            list, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4f) }
        )
        applyColors()
    }

    /** The field in the roles of a text field, as they are now. */
    fun applyColors() {
        box.background = GradientDrawable().apply {
            cornerRadius = 100 * density
            setColor(skColor(SkThemeSlot.BACKGROUND))
            setStroke(skPillStrokePx(density, false), skColor(SkThemeSlot.FIELD_FRAME))
        }
        magnifier.imageTintList = ColorStateList.valueOf(skColor(SkIconRole.VIEW))
        clear.imageTintList = ColorStateList.valueOf(skColor(SkIconRole.BLOCK))
        field.setTextColor(skColor(SkThemeSlot.FIELD_TEXT))
        field.setHintTextColor(skColor(SkThemeSlot.NOTE))
    }

    /**
     * The items of the page as it is now. Their words in every language are read in the
     * background, and only again when an item has changed.
     */
    fun setItems(items: List<SkPageItem>) {
        this.items = items
        val newSignature = items.map { item ->
            listOfNotNull(item.label, item.path).plus(item.more)
                .joinToString("\n", "${item.sectionKey}#${item.number}\n") { it.read(activity) }
        }
        if (newSignature == signature) {
            return
        }
        signature = newSignature
        val application = activity.applicationContext
        thread(name = "sk-page-search") {
            val contexts = SkLanguage.offeredTags(application).map { tag ->
                application.createConfigurationContext(
                    Configuration(application.resources.configuration)
                        .apply { setLocale(Locale.forLanguageTag(tag)) }
                )
            }
            fun words(texts: List<SkText>): List<Words> =
                texts.flatMap { text -> contexts.map { text.read(it) } }
                    .filter { it.isNotBlank() }.distinct().map { Words(it) }
            val newEntries = items.map { item ->
                val label = words(listOf(item.label))
                Entry(item, label, label + words(listOfNotNull(item.path)), words(item.more))
            }
            activity.runOnUiThread {
                if (signature === newSignature && !activity.isDestroyed) {
                    entries = newEntries
                    if (list.isVisible || field.hasFocus()) {
                        showHits()
                    }
                }
            }
        }
    }

    private fun search(query: String): List<Hit> {
        val words = fold(query).split(WHITESPACE).filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            return emptyList()
        }
        fun List<Words>.have(word: String) = any { word in it.folded }
        return entries.mapNotNull { entry ->
            val all = entry.own + entry.more
            if (!words.all { all.have(it) }) {
                return@mapNotNull null
            }
            val rank = when {
                !words.all { entry.label.have(it) } -> 2
                entry.item.number == 0 -> 0
                else -> 1
            }
            // Where the words cannot be seen in the hit itself, say where they were found.
            val shown = fold(titleOf(entry.item))
            val note = if (words.all { it in shown }) {
                null
            } else {
                all.maxByOrNull { text -> words.count { it in text.folded && it !in shown } }?.raw
            }
            Hit(entry.item, rank, note)
        }.sortedBy { it.rank }
    }

    private fun titleOf(item: SkPageItem): String {
        val section = item.sectionTitle.read(activity)
        return if (item.number == 0) {
            section
        } else {
            listOfNotNull(section, item.path?.read(activity), item.label.read(activity))
                .joinToString(" › ")
        }
    }

    private fun showHits() {
        val query = field.text.toString()
        clear.isVisible = query.isNotEmpty()
        list.removeAllViews()
        list.isVisible = query.isNotBlank()
        if (query.isBlank()) {
            return
        }
        val hits = search(query)
        if (hits.isEmpty()) {
            list.addView(note(activity.getString(R.string.sk_ui_search_none)))
            return
        }
        hits.take(MAX_HITS).forEach { addHit(it) }
        if (hits.size > MAX_HITS) {
            val rest = hits.size - MAX_HITS
            list.addView(
                note(
                    activity.resources.getQuantityString(
                        R.plurals.sk_ui_search_more_format, rest, rest
                    )
                )
            )
        }
    }

    private fun addHit(hit: Hit) {
        val ink = skColor(SkThemeSlot.PILL_TEXT)
        val pill = TextView(activity).apply {
            text = titleOf(hit.item)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            if (hit.rank == 0) {
                setTypeface(typeface, Typeface.BOLD)
            }
            setTextColor(ink)
            gravity = Gravity.CENTER_VERTICAL
            background = skPillBackground(
                density, skColor(SkThemeSlot.PILL_FRAME), skColor(SkThemeSlot.PILL_GROUND)
            )
            setPaddingRelative(dp(14f), dp(8f), dp(12f), dp(8f))
            val chevron =
                AppCompatResources.getDrawable(activity, R.drawable.sk_ic_chevron)?.mutate()
            chevron?.setTint(ink)
            applySkRowIcon(hit.item.sectionIcon(), null, chevron)
            setOnClickListener { jump(hit.item) }
        }
        list.addView(
            pill, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4f) }
        )
        hit.note?.let { list.addView(note(it)) }
    }

    private fun note(text: String) =
        TextView(activity).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(skColor(SkThemeSlot.NOTE))
            maxLines = 3
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPaddingRelative(dp(18f), dp(2f), dp(12f), dp(2f))
        }

    private fun jump(item: SkPageItem) {
        list.isVisible = false
        hideKeyboard()
        field.clearFocus()
        // Leaving the field can hand the focus straight back to it, which shows the hits again.
        list.isVisible = false
        onJump(item.sectionKey, item.number)
    }

    private fun hideKeyboard() {
        activity.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(field.windowToken, 0)
    }

    companion object {
        private const val MAX_HITS = 60
        private const val FLASHES = 5
        private const val FLASH_MILLIS = 640L
        private const val FLASH_STRENGTH = 0.45f
        private val WHITESPACE = Regex("\\s+")
        private val LATIN_MARKS = Regex("[\\u0300-\\u036f]")

        /** Lower case, without the marks above Latin letters, full-width forms as plain ones. */
        private fun fold(text: String): String =
            Normalizer.normalize(text, Normalizer.Form.NFKD).replace(LATIN_MARKS, "")
                .lowercase(Locale.ROOT)

        /** The ground of the item gone to swells in the accent five times, about three seconds. */
        @SuppressLint("Recycle")
        fun flash(view: View) {
            val ground = ColorDrawable(skColor(SkThemeSlot.ACCENT))
            ground.setBounds(0, 0, view.width, view.height)
            ground.alpha = 0
            view.overlay.add(ground)
            ValueAnimator.ofFloat(0f, FLASH_STRENGTH, 0f).apply {
                duration = FLASH_MILLIS
                repeatCount = FLASHES - 1
                addUpdateListener {
                    ground.alpha = Math.round((it.animatedValue as Float) * 255)
                }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        view.overlay.remove(ground)
                    }
                })
            }.start()
        }
    }
}
