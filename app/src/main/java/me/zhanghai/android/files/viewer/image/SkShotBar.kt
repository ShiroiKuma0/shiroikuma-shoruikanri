/*
 * 白い熊 fork: the panel along the bottom of the image viewer for a screenshot of 自由作業盤 —
 * the app it was taken in, the title of the page or book, where its link leads, what was
 * playing, the highlighted passages (a few lines; a tap shows all), the words that were
 * looked up, 白い熊's note, and the pills "Open link" — or, for a picture without a link,
 * "Open <app>" — "Open source", "Copy quote" and "Text".
 *
 * It looks like a panel pulled up from the lower edge (白い熊, 2026-12-27): one thick line
 * runs along the top, turns down in a round corner at either end and on down both sides; a
 * short handle sits under the middle of the top line (an ornament — nothing is dragged).
 * Every line has its icon in one column at the left, coloured by what the line is. The
 * measures are shared with the highlight window of 自由作業盤; change them in both.
 *
 * All colours are roles of the group "Image viewer". The panel shows and hides with the
 * toolbar. A picture that is not one of ours has no panel.
 *
 * While the bars are hidden a picture with a link keeps one small "Open link" pill in the
 * corner (白い熊, 2026-12-27): the link must be within reach as soon as the picture is seen.
 */

package me.zhanghai.android.files.viewer.image

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import me.zhanghai.android.files.R
import me.zhanghai.android.files.skui.SkShot
import me.zhanghai.android.files.skui.SkShots
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.skui.skColor

class SkShotBar(private val holder: FrameLayout, private val linkPill: TextView) {
    private val context = holder.context
    private val density = context.resources.displayMetrics.density

    // One column for all icons: as wide as the largest of them, the title's.
    private val iconColumn = iconSize(sp(TITLE_SP))

    private val labelRow = Row(
        R.drawable.sk_ic_apps, SkThemeSlot.SHOT_ICON_APP, INFO_SP, SkThemeSlot.SHOT_INFO, 1
    )
    private val titleRow = Row(
        R.drawable.sk_ic_shot_page, SkThemeSlot.SHOT_ICON_APP, TITLE_SP, SkThemeSlot.SHOT_TITLE,
        2, bold = true
    )
    private val bookRow = Row(
        R.drawable.person_icon_white_24dp, SkThemeSlot.SHOT_ICON_APP, INFO_SP,
        SkThemeSlot.SHOT_INFO, 1
    )
    private val linkRow = Row(
        R.drawable.sk_ic_link, SkThemeSlot.SHOT_ICON_LINK, INFO_SP, SkThemeSlot.SHOT_INFO, 1
    )
    private val playingRow = Row(
        R.drawable.sk_ic_shot_music, SkThemeSlot.SHOT_ICON_PLAYING, TEXT_SP,
        SkThemeSlot.SHOT_TEXT, 1
    )
    private val highlightsRow = Row(
        R.drawable.sk_ic_shot_quote, SkThemeSlot.SHOT_ICON_WORDS, TEXT_SP,
        SkThemeSlot.SHOT_TEXT, HIGHLIGHT_LINES
    ).apply {
        view.isClickable = true
        view.setOnClickListener { shot?.let { SkShots.showHighlights(context, it) } }
    }
    // The words 白い熊 looked up, apart from the quotations.
    private val lookupsRow = Row(
        R.drawable.search_icon_control_normal_24dp, SkThemeSlot.SHOT_ICON_WORDS, TEXT_SP,
        SkThemeSlot.SHOT_TEXT, 2
    ).apply {
        view.isClickable = true
        view.setOnClickListener { shot?.let { SkShots.showHighlights(context, it) } }
    }
    // 白い熊's own remark.
    private val noteRow = Row(
        R.drawable.sk_ic_edit, SkThemeSlot.SHOT_ICON_WORDS, TEXT_SP, SkThemeSlot.SHOT_TEXT, 2
    ).apply {
        view.isClickable = true
        view.setOnClickListener { shot?.let { SkShots.showNote(context, it) } }
    }
    // The sentence a looked-up word was met in, and where; shown also without a link.
    private val sourceRow = Row(
        R.drawable.sk_ic_shot_quote, SkThemeSlot.SHOT_ICON_WORDS, TEXT_SP, SkThemeSlot.SHOT_TEXT, 2
    ).apply {
        view.isClickable = true
        view.setOnClickListener { shot?.let { SkShots.showSource(context, it) } }
    }
    private val rows = listOf(
        labelRow, titleRow, bookRow, linkRow, playingRow, highlightsRow, lookupsRow, sourceRow,
        noteRow
    )

    private val divider = View(context).apply {
        setBackgroundColor(skColor(SkThemeSlot.SHOT_DIVIDER))
    }

    private val openPill = pill(
        R.string.sk_shot_open_link, R.drawable.sk_ic_open_in_new, SkThemeSlot.SHOT_ICON_LINK, true
    ) { shot -> SkShots.open(context, shot) }
    // A picture without a link offers the app it was taken in instead.
    private val appPill = pill(
        R.string.sk_shot_open_link, R.drawable.sk_ic_open_in_new, SkThemeSlot.SHOT_ICON_LINK, true
    ) { shot -> SkShots.openApp(context, shot) }
    // Where a dictionary entry was opened from.
    private val sourcePill = pill(
        R.string.sk_shot_open_source, R.drawable.sk_ic_open_in_new, SkThemeSlot.SHOT_ICON_LINK,
        false
    ) { shot -> SkShots.openSource(context, shot) }
    private val quotePill = pill(
        R.string.sk_shot_copy_quote, R.drawable.copy_icon_control_normal_24dp,
        SkThemeSlot.SHOT_ICON_WORDS, false
    ) { shot -> SkShots.copyQuote(context, shot) }
    private val textPill = pill(
        R.string.sk_shot_text, R.drawable.sk_ic_text, SkThemeSlot.SHOT_ICON_WORDS, false
    ) { shot -> SkShots.showText(context, shot) }
    private val pills = listOf(openPill, appPill, sourcePill, quotePill, textPill)
    // More pills than the width holds scroll sideways.
    private val pillRow = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                pills.forEach {
                    addView(
                        it,
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { marginEnd = dp(8) }
                    )
                }
            }
        )
    }

    private var shot: SkShot? = null

    /** Whether there is anything to show for the picture bound last. */
    var hasContent = false
        private set

    /** Whether the picture bound last carries a link that may be opened. */
    var canOpen = false
        private set

    init {
        // The ground fills the corners too, so the picture ends above the panel.
        holder.background = PanelFrame(
            skColor(SkThemeSlot.SHOT_GROUND), skColor(SkThemeSlot.SHOT_FRAME),
            FRAME_DP * density, CORNER_DP * density
        )
        // A tap on the panel is not a tap on the picture.
        holder.isClickable = true
        val handle = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = HANDLE_HEIGHT_DP * density
                setColor(skColor(SkThemeSlot.SHOT_HANDLE))
            }
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(FRAME_DP + HANDLE_GAP_DP), dp(16), dp(10))
            addView(
                handle,
                LinearLayout.LayoutParams(dp(HANDLE_WIDTH_DP), dp(HANDLE_HEIGHT_DP)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    bottomMargin = dp(4)
                }
            )
            rows.forEach { addView(it.view, spaced(4)) }
            addView(
                divider,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
                    topMargin = dp(10)
                }
            )
            addView(pillRow, spaced(10))
        }
        linkPill.apply {
            setText(R.string.sk_shot_open_link)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, PILL_SP)
            // It lies on the picture, so it brings the panel's ground along.
            applySkPill(main = true, fill = skColor(SkThemeSlot.SHOT_GROUND))
            setIcon(R.drawable.sk_ic_open_in_new, SkThemeSlot.SHOT_ICON_LINK)
            setOnClickListener { shot?.let { SkShots.open(context, it) } }
        }
        holder.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    fun bind(shot: SkShot?) {
        this.shot = shot
        if (shot == null) {
            hasContent = false
            canOpen = false
            return
        }
        canOpen = SkShots.canOpen(shot)
        val hasText = !shot.text.isNullOrBlank()
        labelRow.show(SkShots.appLabel(context, shot))
        titleRow.icon.setImageResource(
            if (shot.kind == "book") R.drawable.sk_ic_q_book else R.drawable.sk_ic_shot_page
        )
        // A dictionary entry has its reading beside it.
        titleRow.show(
            shot.title?.let { title ->
                shot.reading?.takeIf { it.isNotBlank() }?.let { "$title 【$it】" } ?: title
            }
        )
        bookRow.show(SkShots.bookLine(shot))
        linkRow.icon.setImageResource(
            when {
                SkShots.isPlace(shot) -> R.drawable.sk_ic_shot_place
                shot.kind == "entry" -> R.drawable.sk_ic_q_book
                shot.kind == "video" -> R.drawable.sk_ic_play
                shot.kind == "conversation" -> R.drawable.person_icon_white_24dp
                else -> R.drawable.sk_ic_link
            }
        )
        linkRow.show(SkShots.linkLine(context, shot))
        playingRow.show(SkShots.playingLine(shot))
        highlightsRow.show(SkShots.quotes(shot).joinToString("\n"))
        lookupsRow.show(SkShots.lookups(shot).joinToString(" · "))
        sourceRow.show(SkShots.sourceLine(shot))
        noteRow.show(shot.note)
        val app = if (canOpen) null else SkShots.appToOpen(context, shot)
        openPill.isVisible = canOpen
        appPill.isVisible = app != null
        appPill.text = app?.let { context.getString(R.string.sk_shot_open_app, it) }
        sourcePill.isVisible = SkShots.canOpenSource(shot)
        quotePill.isVisible = SkShots.quote(shot) != null
        textPill.isVisible = hasText
        val hasRows = rows.any { it.view.isVisible }
        pillRow.isVisible = pills.any { it.isVisible }
        // The divider parts the lines from the pills; it needs both.
        divider.isVisible = hasRows && pillRow.isVisible
        hasContent = hasRows || pillRow.isVisible
    }

    /** One line of the panel: its icon in the icon column, then the text. */
    private inner class Row(
        iconRes: Int,
        iconSlot: SkThemeSlot,
        sizeSp: Float,
        textSlot: SkThemeSlot,
        lines: Int,
        bold: Boolean = false
    ) {
        val text = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            setTextColor(skColor(textSlot))
            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
            maxLines = lines
            ellipsize = TextUtils.TruncateAt.END
        }
        val icon = ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(skColor(iconSlot))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            // The icon is centred on the first line of its text, whichever of the two is
            // the taller.
            val size = iconSize(text.textSize)
            val line = text.lineHeight
            addView(
                icon,
                LinearLayout.LayoutParams(iconColumn, size).apply {
                    topMargin = maxOf(0, (line - size) / 2)
                    marginEnd = dp(10)
                }
            )
            addView(
                text,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    topMargin = maxOf(0, (size - line) / 2)
                }
            )
        }

        fun show(value: String?) {
            text.text = value
            view.isVisible = !value.isNullOrBlank()
        }
    }

    private fun pill(
        labelRes: Int,
        iconRes: Int,
        iconSlot: SkThemeSlot,
        main: Boolean,
        onClick: (SkShot) -> Unit
    ): TextView =
        TextView(context).apply {
            setText(labelRes)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, PILL_SP)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            applySkPill(main = main)
            setIcon(iconRes, iconSlot)
            setOnClickListener { shot?.let(onClick) }
        }

    // The pill stays outlined; its icon carries the colour of what the pill does.
    private fun TextView.setIcon(iconRes: Int, slot: SkThemeSlot) {
        val icon = AppCompatResources.getDrawable(context, iconRes)?.mutate() ?: return
        val size = Math.round(textSize * 1.2f)
        icon.setTint(skColor(slot))
        icon.setBounds(0, 0, size, size)
        compoundDrawablePadding = dp(6)
        setCompoundDrawablesRelative(icon, null, null, null)
    }

    // As tall as 1.25 of the text beside it, and never under 18 dp.
    private fun iconSize(textSizePx: Float): Int = maxOf(dp(18), Math.round(textSizePx * 1.25f))

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, value, context.resources.displayMetrics
        )

    private fun spaced(topDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(topDp) }

    private fun dp(value: Int): Int = Math.round(value * density)

    /**
     * The panel's ground and its frame: a line along the top that turns down in a round
     * corner at either end and runs down both sides to the lower edge. No line along the
     * bottom — the panel comes up from under the screen's edge.
     */
    private class PanelFrame(
        ground: Int,
        frame: Int,
        private val stroke: Float,
        private val corner: Float
    ) : Drawable() {
        private val groundPaint = Paint().apply { color = ground }
        private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        private val path = Path()
        private val arc = RectF()

        override fun draw(canvas: Canvas) {
            val bounds = bounds
            canvas.drawRect(bounds, groundPaint)
            // The line is drawn along its middle; the corner's measure is its outer edge.
            val half = stroke / 2
            val left = bounds.left + half
            val top = bounds.top + half
            val right = bounds.right - half
            val bottom = bounds.bottom.toFloat()
            val radius = maxOf(0f, corner - half)
            path.rewind()
            path.moveTo(left, bottom)
            path.lineTo(left, top + radius)
            arc.set(left, top, left + 2 * radius, top + 2 * radius)
            path.arcTo(arc, 180f, 90f)
            path.lineTo(right - radius, top)
            arc.set(right - 2 * radius, top, right, top + 2 * radius)
            path.arcTo(arc, 270f, 90f)
            path.lineTo(right, bottom)
            canvas.drawPath(path, framePaint)
        }

        override fun setAlpha(alpha: Int) {}

        override fun setColorFilter(colorFilter: ColorFilter?) {}

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    companion object {
        private const val HIGHLIGHT_LINES = 3
        private const val TITLE_SP = 15f
        private const val TEXT_SP = 13f
        private const val INFO_SP = 12f
        private const val PILL_SP = 14f
        // The measures shared with 自由作業盤's highlight window.
        private const val FRAME_DP = 3
        private const val CORNER_DP = 22
        private const val HANDLE_WIDTH_DP = 44
        private const val HANDLE_HEIGHT_DP = 4
        private const val HANDLE_GAP_DP = 8
    }
}
