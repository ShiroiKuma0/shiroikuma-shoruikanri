/*
 * 白い熊 fork: the "Clean old versions" dialog — one card per app, each a short timeline from its
 * oldest build down to the one that stays. The builds that go are red, the one that stays green,
 * and only the parts of a version that differ between the two are filled, so a wrong pairing
 * shows at a glance.
 */

package me.zhanghai.android.files.filelist

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.StatFs
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import java.io.File
import java.time.Instant
import java8.nio.file.Paths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.formatShort
import me.zhanghai.android.files.filejob.FileJobService
import me.zhanghai.android.files.skui.SkMaterialAlertDialogBuilder
import me.zhanghai.android.files.skui.SkSwitch
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show
import me.zhanghai.android.files.util.showToast

class SkOldVersionsDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    private var groups: List<SkOldVersions.Group>? = null
    /** Paths of the old builds the user unticked: they stay. */
    private val kept = mutableSetOf<String>()

    private lateinit var goesView: TextView
    private lateinit var staysView: TextView
    private lateinit var barView: FreedBarView
    private lateinit var barText: TextView
    private lateinit var selectAll: SkSwitch
    private lateinit var listView: LinearLayout
    private lateinit var progress: ProgressBar
    private var updatingSwitch = false
    private val refreshers = mutableListOf<() -> Unit>()

    private val density get() = resources.displayMetrics.density
    private fun dp(value: Float) = (value * density).toInt()
    private fun dpf(value: Float) = value * density

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        savedInstanceState?.getStringArrayList(STATE_KEPT)?.let { kept += it }
        val context = requireContext()
        val root = buildRoot(context)
        val dialog = SkMaterialAlertDialogBuilder(context, destructive = true)
            .setTitle(R.string.sk_old_versions_title)
            .setView(root)
            .setPositiveButton(R.string.delete) { _, _ -> deleteTicked() }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        // The size is set before the dialog is first shown, and the panels between the window
        // and our view are stretched before the first layout: set later, the dialog first shows
        // small and then jumps to its full size.
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                stretchToWindow(view)
            }

            override fun onViewDetachedFromWindow(view: View) {}
        })
        dialog.setOnShowListener { refresh() }
        val cached = SkOldVersions.cached
        if (cached != null && cached.first == args.directory) {
            showGroups(cached.second)
        } else {
            lifecycleScope.launch {
                val found = withContext(Dispatchers.IO) {
                    SkOldVersions.find(context.applicationContext, File(args.directory))
                }
                SkOldVersions.cached = args.directory to found
                if (found.isEmpty()) {
                    showToast(R.string.sk_old_versions_none)
                    dismiss()
                } else {
                    showGroups(found)
                }
            }
        }
        return dialog
    }

    /**
     * The alert dialog wraps its custom panel around its content; let every container from our
     * view up to the window's content fill the height, so the list takes all the room and the
     * buttons sit at the bottom.
     */
    private fun stretchToWindow(view: View) {
        var child = view
        while (child.id != android.R.id.content) {
            val parent = child.parent as? ViewGroup ?: break
            val params = child.layoutParams ?: break
            if (parent is LinearLayout && parent.orientation == LinearLayout.VERTICAL) {
                params.height = 0
                (params as LinearLayout.LayoutParams).weight = 1f
            } else {
                params.height = ViewGroup.LayoutParams.MATCH_PARENT
            }
            child.layoutParams = params
            child = parent
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_KEPT, ArrayList(kept))
    }

    private fun buildRoot(context: Context): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(dp(16f), dp(4f), dp(16f), 0)
        }
        val pills = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        goesView = summaryPill(context, R.drawable.delete_icon_control_normal_24dp, goes)
        staysView = summaryPill(context, R.drawable.sk_ic_shield, stays)
        pills.addView(goesView)
        pills.addView(staysView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(8f) })
        root.addView(pills)
        barView = FreedBarView(context)
        root.addView(barView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(8f)
        ).apply { topMargin = dp(10f) })
        barText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(skColor(SkThemeSlot.OLD_TEXT))
        }
        root.addView(barText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2f) })
        val selectAllRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        selectAll = SkSwitch(context).apply {
            setOnCheckedChangeListener { _, isChecked ->
                if (updatingSwitch) {
                    return@setOnCheckedChangeListener
                }
                kept.clear()
                if (!isChecked) {
                    groups.orEmpty().forEach { group -> group.olds.forEach { kept += it.file.path } }
                }
                refresh()
            }
        }
        selectAllRow.addView(TextView(context).apply {
            setText(R.string.sk_old_versions_select_all)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(skColor(SkThemeSlot.TEXT))
            setPadding(0, dp(8f), dp(8f), dp(8f))
            setOnClickListener { selectAll.toggle() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        selectAllRow.addView(selectAll)
        root.addView(selectAllRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2f) })
        root.addView(View(context).apply { setBackgroundColor(skColor(SkThemeSlot.OLD_CARD)) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)).apply {
                topMargin = dp(6f)
            })
        val content = FrameLayout(context)
        listView = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10f), 0, dp(10f))
        }
        content.addView(ScrollView(context).apply { addView(listView) })
        progress = ProgressBar(context).apply {
            indeterminateTintList = ColorStateList.valueOf(skColor(SkThemeSlot.PROGRESS_RING))
        }
        content.addView(progress, FrameLayout.LayoutParams(
            dp(40f), dp(40f), Gravity.CENTER
        ))
        root.addView(content, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        return root
    }

    private fun summaryPill(context: Context, icon: Int, color: Int) = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10f), dp(3f), dp(12f), dp(3f))
        background = GradientDrawable().apply {
            cornerRadius = dpf(100f)
            setStroke(dp(1.5f), color)
        }
        val drawable = context.getDrawable(icon)?.mutate()?.apply {
            setBounds(0, 0, dp(16f), dp(16f))
            setTint(color)
        }
        setCompoundDrawablesRelative(drawable, null, null, null)
        compoundDrawablePadding = dp(5f)
    }

    private val goes get() = skColor(SkThemeSlot.OLD_GOES)
    private val stays get() = skColor(SkThemeSlot.OLD_STAYS)

    private fun showGroups(found: List<SkOldVersions.Group>) {
        groups = found
        progress.visibility = View.GONE
        listView.removeAllViews()
        refreshers.clear()
        found.forEach { listView.addView(card(it)) }
        refresh()
    }

    private fun card(group: SkOldVersions.Group): View {
        val context = requireContext()
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10f), dp(8f), dp(10f), dp(10f))
            background = GradientDrawable().apply {
                cornerRadius = dpf(16f)
                setStroke(dp(1.5f), skColor(SkThemeSlot.OLD_CARD))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10f) }
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(context).apply {
            if (group.icon != null) {
                setImageDrawable(group.icon)
            } else {
                setImageResource(R.drawable.sk_ic_apps)
                imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.ACCENT))
            }
        }, LinearLayout.LayoutParams(dp(30f), dp(30f)))
        header.addView(TextView(context).apply {
            text = group.label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(skColor(SkThemeSlot.TEXT))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginStart = dp(8f) })
        header.addView(TextView(context).apply {
            text = group.kind
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(skColor(SkThemeSlot.OLD_TEXT))
            setPadding(dp(7f), 0, dp(7f), dp(1f))
            background = GradientDrawable().apply {
                cornerRadius = dpf(100f)
                setStroke(dp(1f), skColor(SkThemeSlot.OLD_CARD))
            }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(8f) })
        val freed = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(goes)
        }
        header.addView(freed, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(10f) })
        card.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(6f) })
        refreshers += {
            val bytes = group.olds.filter { it.file.path !in kept }.sumOf { it.size }
            freed.text = if (bytes > 0) {
                "−" + SkOldVersions.formatSize(context, bytes)
            } else {
                ""
            }
        }

        val keptSegments = SkOldVersions.segments(group.kept.version)
        group.olds.forEachIndexed { index, build ->
            card.addView(node(build, group.kept, keptSegments, isKept = false))
            val next = if (index == group.olds.lastIndex) stays else goes
            card.addView(connector(goes, next))
        }
        card.addView(
            node(
                group.kept, group.olds.last(), SkOldVersions.segments(group.olds.last().version),
                isKept = true
            )
        )
        return card
    }

    private fun connector(from: Int, to: Int) = View(requireContext()).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(from, to)
        )
        layoutParams = LinearLayout.LayoutParams(dp(3f), dp(12f)).apply {
            marginStart = dp(16f) - dp(1.5f)
        }
    }

    private fun node(
        build: SkOldVersions.Build,
        other: SkOldVersions.Build,
        otherSegments: List<SkOldVersions.Segment>,
        isKept: Boolean
    ): View {
        val context = requireContext()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(1f), 0, dp(1f))
        }
        val dot = FrameLayout(context)
        val icon = ImageView(context).apply {
            setImageResource(
                if (isKept) R.drawable.sk_ic_shield else R.drawable.delete_icon_control_normal_24dp
            )
        }
        dot.addView(icon, FrameLayout.LayoutParams(dp(18f), dp(18f), Gravity.CENTER))
        row.addView(dot, LinearLayout.LayoutParams(dp(32f), dp(32f)))
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val chips = TextView(context).apply {
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setLineSpacing(dpf(5f), 1f)
            setPadding(0, dp(3f), 0, dp(2f))
        }
        column.addView(chips)
        val modified = Instant.ofEpochMilli(build.lastModified).formatShort(context)
        column.addView(TextView(context).apply {
            text = getString(
                R.string.sk_old_versions_meta_format, modified,
                SkOldVersions.formatSize(context, build.size)
            )
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(skColor(SkThemeSlot.OLD_TEXT))
        })
        row.addView(column, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginStart = dp(8f) })
        val segments = SkOldVersions.segments(build.version)
        val apply = {
            val going = !isKept && build.file.path !in kept
            val tone = when {
                isKept -> stays
                going -> goes
                else -> skColor(SkThemeSlot.OLD_TEXT)
            }
            dot.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(if (isKept) 3f else 2f), tone)
                if (isKept) {
                    setColor(ColorUtils.setAlphaComponent(tone, 0x30))
                }
            }
            icon.imageTintList = ColorStateList.valueOf(tone)
            chips.text = chipText(segments, otherSegments, if (isKept || going) tone else null)
            column.alpha = if (isKept || going) 1f else 0.45f
        }
        if (!isKept) {
            row.setOnClickListener {
                val path = build.file.path
                if (!kept.remove(path)) {
                    kept += path
                }
                refresh()
            }
        }
        refreshers += apply
        return row
    }

    private fun chipText(
        segments: List<SkOldVersions.Segment>,
        otherSegments: List<SkOldVersions.Segment>,
        tone: Int?
    ): CharSequence {
        val text = SpannableStringBuilder()
        val plainFrame = ColorUtils.blendARGB(
            skColor(SkThemeSlot.BACKGROUND), skColor(SkThemeSlot.OLD_TEXT), 0.45f
        )
        segments.forEachIndexed { index, segment ->
            if (index > 0) {
                text.append(' ')
            }
            val differs = otherSegments.getOrNull(index)?.text != segment.text
            val partColor = skColor(
                when (segment.part) {
                    SkOldVersions.Part.VERSION -> SkThemeSlot.OLD_VERSION
                    SkOldVersions.Part.DATE -> SkThemeSlot.OLD_DATE
                    SkOldVersions.Part.HASH -> SkThemeSlot.OLD_HASH
                    SkOldVersions.Part.BUILD -> SkThemeSlot.OLD_BUILD
                }
            )
            val bold = segment.part == SkOldVersions.Part.VERSION ||
                segment.part == SkOldVersions.Part.BUILD
            val span = if (differs && tone != null) {
                ChipSpan(
                    ColorUtils.blendARGB(tone, skColor(SkThemeSlot.OLD_VERSION), 0.6f), tone,
                    ColorUtils.setAlphaComponent(tone, 0x55), bold = true, density
                )
            } else {
                ChipSpan(partColor, plainFrame, Color.TRANSPARENT, bold, density)
            }
            val start = text.length
            // A no-break space: the date and its time stay one chip.
            text.append(segment.text.replace(' ', '\u00A0'))
            text.setSpan(span, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }

    private fun refresh() {
        val groups = groups ?: return
        val ticked = groups.flatMap { it.olds }.filter { it.file.path !in kept }
        val bytes = ticked.sumOf { it.size }
        val context = requireContext()
        goesView.text = getString(
            R.string.sk_old_versions_goes_format, ticked.size,
            SkOldVersions.formatSize(context, bytes)
        )
        staysView.text = getString(R.string.sk_old_versions_stays_format, groups.size)
        val stat = try {
            StatFs(args.directory)
        } catch (e: IllegalArgumentException) {
            null
        }
        if (stat != null) {
            barView.set(stat.totalBytes, stat.availableBytes, bytes)
            barText.text = getString(
                R.string.sk_old_versions_free_format,
                SkOldVersions.formatSize(context, stat.availableBytes),
                SkOldVersions.formatSize(context, stat.availableBytes + bytes)
            )
        }
        updatingSwitch = true
        selectAll.isChecked = kept.isEmpty()
        updatingSwitch = false
        refreshers.forEach { it() }
        (dialog as? AlertDialog)?.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            text = resources.getQuantityString(
                R.plurals.sk_old_versions_delete_format, ticked.size, ticked.size
            )
            isEnabled = ticked.isNotEmpty()
        }
    }

    private fun deleteTicked() {
        val paths = groups.orEmpty().flatMap { it.olds }
            .filter { it.file.path !in kept }
            .map { Paths.get(it.file.path) }
        if (paths.isNotEmpty()) {
            FileJobService.delete(paths, requireContext())
        }
        SkOldVersions.cached = null
    }

    /** A version part drawn as a rounded chip; it never breaks across lines. */
    private class ChipSpan(
        private val textColor: Int,
        private val frameColor: Int,
        private val fillColor: Int,
        private val bold: Boolean,
        private val density: Float
    ) : ReplacementSpan() {
        private val padH = 5 * density
        private val padV = 2 * density
        private val rect = RectF()
        private val shape = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun getSize(
            paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?
        ): Int {
            val wasBold = paint.isFakeBoldText
            paint.isFakeBoldText = bold
            val width = paint.measureText(text, start, end) + 2 * padH
            paint.isFakeBoldText = wasBold
            if (fm != null) {
                paint.getFontMetricsInt(fm)
                fm.ascent -= padV.toInt()
                fm.top -= padV.toInt()
                fm.descent += padV.toInt()
                fm.bottom += padV.toInt()
            }
            return (width + density * 2).toInt()
        }

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int,
            y: Int, bottom: Int, paint: Paint
        ) {
            val metrics = paint.fontMetrics
            val wasBold = paint.isFakeBoldText
            val oldColor = paint.color
            paint.isFakeBoldText = bold
            val width = paint.measureText(text, start, end) + 2 * padH
            rect.set(x + density, y + metrics.ascent - padV, x + density + width,
                y + metrics.descent + padV)
            val radius = 6 * density
            if (Color.alpha(fillColor) != 0) {
                shape.style = Paint.Style.FILL
                shape.color = fillColor
                canvas.drawRoundRect(rect, radius, radius, shape)
            }
            shape.style = Paint.Style.STROKE
            shape.strokeWidth = density
            shape.color = frameColor
            canvas.drawRoundRect(rect, radius, radius, shape)
            paint.color = textColor
            canvas.drawText(text, start, end, x + density + padH, y.toFloat(), paint)
            paint.color = oldColor
            paint.isFakeBoldText = wasBold
        }
    }

    /** The device's space: used, what the ticked builds free, and free. */
    private class FreedBarView(context: Context) : View(context) {
        private var total = 0L
        private var available = 0L
        private var freed = 0L
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        fun set(total: Long, available: Long, freed: Long) {
            this.total = total
            this.available = available
            this.freed = freed
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            if (total <= 0) {
                return
            }
            val w = width.toFloat()
            val h = height.toFloat()
            val r = h / 2
            paint.color = skColor(SkThemeSlot.DISK_FREE)
            rect.set(0f, 0f, w, h)
            canvas.drawRoundRect(rect, r, r, paint)
            val used = total - available
            val usedEnd = w * used / total
            val keptEnd = w * (used - freed).coerceAtLeast(0) / total
            paint.color = skColor(SkThemeSlot.OLD_GOES)
            rect.set(0f, 0f, usedEnd, h)
            canvas.drawRoundRect(rect, r, r, paint)
            paint.color = skColor(SkThemeSlot.DISK_USED)
            rect.set(0f, 0f, keptEnd, h)
            canvas.drawRoundRect(rect, r, r, paint)
        }
    }

    companion object {
        private const val STATE_KEPT = "sk_kept"

        fun show(directory: String, fragment: Fragment) {
            SkOldVersionsDialogFragment().putArgs(Args(directory)).show(fragment)
        }
    }

    @Parcelize
    class Args(val directory: String) : ParcelableArgs
}
