/*
 * 白い熊 fork (skui): the views of the quick targets (SkQuickTargets) — the icon with its kind
 * badge, the pill of a target, the dashed "add" pill, the two-column grid of the menu block and
 * the quick bar under the toolbar.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import me.zhanghai.android.files.R

/**
 * A target's icon with its kind badge: the icon fills the bounds, the badge — a small disc in
 * the ground colour, ringed and drawn in the target's colour — sits on its lower right corner.
 */
class SkQuickIconDrawable(
    private val base: Drawable,
    private val badge: Drawable,
    private val color: Int,
    private val ground: Int
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    init {
        badge.setTint(color)
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height())
        if (size <= 0) {
            return
        }
        // The icon a little smaller than the bounds, so the badge can stand out of it.
        val iconSize = Math.round(size * 0.86f)
        base.setBounds(b.left, b.top, b.left + iconSize, b.top + iconSize)
        base.draw(canvas)
        val diameter = size * 0.56f
        val cx = b.right - diameter / 2
        val cy = b.bottom - diameter / 2
        fill.color = ground
        canvas.drawCircle(cx, cy, diameter / 2, fill)
        ring.color = color
        ring.strokeWidth = maxOf(1f, size / 20f)
        canvas.drawCircle(cx, cy, diameter / 2 - ring.strokeWidth / 2, ring)
        val glyph = Math.round(diameter * 0.62f)
        val left = Math.round(cx - glyph / 2f)
        val top = Math.round(cy - glyph / 2f)
        badge.setBounds(left, top, left + glyph, top + glyph)
        badge.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        base.alpha = alpha
        badge.alpha = alpha
        fill.alpha = alpha
        ring.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = -1

    override fun getIntrinsicHeight(): Int = -1
}

private fun Context.dp(value: Float): Int = Math.round(value * resources.displayMetrics.density)

// The measures of a pill follow the two sizes set on the UI page. The upright padding is 7 dp at
// 100 %, which with the icon makes the pill 40 dp high.
private val textScale: Float
    get() = SkQuickTargets.textPercent / 100f

private val paddingScale: Float
    get() = SkQuickTargets.paddingPercent / 100f

private const val PILL_TEXT_SP = 15f
private const val PILL_ICON_DP = 26f
private const val PILL_PADDING_V_DP = 7f

/** The pill of a target: its icon and label inside a frame in its colour. */
fun skQuickPill(context: Context, target: SkQuickTarget, main: Boolean = false): LinearLayout {
    val density = context.resources.displayMetrics.density
    val color = target.effectiveColor
    return LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val paddingV = context.dp(PILL_PADDING_V_DP * paddingScale)
        setPaddingRelative(
            context.dp(10f * paddingScale), paddingV, context.dp(14f * paddingScale), paddingV
        )
        background = skPillBackground(density, color, skColor(SkThemeSlot.PILL_GROUND), main)
        addView(
            ImageView(context).apply {
                setImageDrawable(SkQuickTargets.icon(context, target))
                layoutParams = LinearLayout.LayoutParams(
                    context.dp(PILL_ICON_DP * textScale), context.dp(PILL_ICON_DP * textScale)
                ).apply { marginEnd = context.dp(8f * paddingScale) }
            }
        )
        addView(
            TextView(context).apply {
                text = SkQuickTargets.label(context, target)
                textSize = PILL_TEXT_SP * textScale
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(skColor(SkThemeSlot.MENU_LABEL))
                if (main) setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        )
        contentDescription = SkQuickTargets.label(context, target)
    }
}

/** The dashed pill that adds a target; with no label it is only the plus. */
fun skQuickAddPill(context: Context, label: String?): LinearLayout {
    val density = context.resources.displayMetrics.density
    val ink = skColor(SkThemeSlot.MENU_LABEL)
    val frame = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 100 * density
        setColor(Color.TRANSPARENT)
        setStroke(skPillStrokePx(density, false), ink, 6 * density, 4 * density)
    }
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 100 * density
        setColor(Color.WHITE)
    }
    return LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val paddingV = context.dp(PILL_PADDING_V_DP * paddingScale)
        setPaddingRelative(
            context.dp(10f * paddingScale), paddingV,
            context.dp((if (label == null) 10f else 14f) * paddingScale), paddingV
        )
        background = RippleDrawable(
            ColorStateList.valueOf((ink and 0x00FFFFFF) or 0x4D000000), frame, mask
        )
        alpha = 0.75f
        addView(
            ImageView(context).apply {
                setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.add_icon_white_24dp)
                        ?.mutate()?.also { it.setTint(skColor(SkIconRole.WRITE)) }
                )
                layoutParams = LinearLayout.LayoutParams(
                    context.dp(PILL_ICON_DP * textScale), context.dp(PILL_ICON_DP * textScale)
                )
            }
        )
        if (label != null) {
            addView(
                TextView(context).apply {
                    text = label
                    textSize = PILL_TEXT_SP * textScale
                    setSingleLine()
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(ink)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = context.dp(8f * paddingScale) }
                }
            )
        }
        contentDescription = label ?: context.getString(R.string.sk_quick_add)
    }
}

/**
 * Children in [columns] equal columns, row by row. Asked for its width freely (as a popup menu
 * measures its rows), it asks for the columns its widest child needs, up to [maxWidthPx].
 */
class SkQuickGrid(
    context: Context,
    private val columns: Int,
    private val maxWidthPx: Int
) : ViewGroup(context) {
    private val gap = context.dp(6f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val horizontalPadding = paddingLeft + paddingRight
        val width = when (MeasureSpec.getMode(widthMeasureSpec)) {
            MeasureSpec.UNSPECIFIED -> {
                var widest = 0
                for (index in 0 until childCount) {
                    val child = getChildAt(index)
                    child.measure(
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                    )
                    widest = maxOf(widest, child.measuredWidth)
                }
                minOf(maxWidthPx, columns * widest + (columns - 1) * gap + horizontalPadding)
            }
            else -> MeasureSpec.getSize(widthMeasureSpec)
        }
        val cellWidth = maxOf(0, (width - horizontalPadding - (columns - 1) * gap) / columns)
        var height = paddingTop + paddingBottom
        var rowHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            child.measure(
                MeasureSpec.makeMeasureSpec(cellWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            )
            rowHeight = maxOf(rowHeight, child.measuredHeight)
            if (index % columns == columns - 1 || index == childCount - 1) {
                height += rowHeight + if (index == childCount - 1) 0 else gap
                rowHeight = 0
            }
        }
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val cellWidth = maxOf(
            0, (width - paddingLeft - paddingRight - (columns - 1) * gap) / columns
        )
        var top = paddingTop
        var index = 0
        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        while (index < childCount) {
            val rowEnd = minOf(childCount, index + columns)
            var rowHeight = 0
            for (i in index until rowEnd) {
                rowHeight = maxOf(rowHeight, getChildAt(i).measuredHeight)
            }
            for (i in index until rowEnd) {
                val child = getChildAt(i)
                val column = i - index
                val left = if (rtl) {
                    width - paddingRight - (column + 1) * cellWidth - column * gap
                } else {
                    paddingLeft + column * (cellWidth + gap)
                }
                child.layout(left, top, left + cellWidth, top + child.measuredHeight)
            }
            top += rowHeight + gap
            index = rowEnd
        }
    }
}

/**
 * Children in lines, each as wide as it is: as many lines as they need in [viewportWidth], up
 * to [maxLines]. When that many do not hold them, the lines grow beyond the viewport, no
 * further than they must, and the scroll view around them scrolls all of them together.
 */
private class SkQuickLines(context: Context) : ViewGroup(context) {
    var viewportWidth = 0
    var maxLines = 1
    private val gap = context.dp(6f)
    private var lineWidth = 0

    // The number of lines when each may be [width] wide; [place] is told where a child goes.
    private inline fun flow(width: Int, place: (View, Int, Int) -> Unit): Int {
        var line = 0
        var x = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (x > 0 && x + child.measuredWidth > width) {
                line++
                x = 0
            }
            place(child, x, line)
            x += child.measuredWidth + gap
        }
        return line + 1
    }

    private val lineHeight: Int
        get() = (0 until childCount).maxOfOrNull { getChildAt(it).measuredHeight } ?: 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        var widest = 0
        var total = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            child.measure(free, free)
            widest = maxOf(widest, child.measuredWidth)
            total += child.measuredWidth + gap
        }
        val padding = paddingLeft + paddingRight
        var low = maxOf(viewportWidth - padding, widest)
        if (flow(low) { _, _, _ -> } > maxLines) {
            // The narrowest width at which the lines are few enough.
            var high = maxOf(low, total)
            while (low < high) {
                val middle = (low + high) / 2
                if (flow(middle) { _, _, _ -> } > maxLines) low = middle + 1 else high = middle
            }
        }
        lineWidth = low
        val lines = flow(lineWidth) { _, _, _ -> }
        setMeasuredDimension(
            lineWidth + padding,
            paddingTop + paddingBottom + lines * lineHeight + (lines - 1) * gap
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val height = lineHeight
        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        flow(lineWidth) { child, x, line ->
            val left = if (rtl) {
                width - paddingRight - x - child.measuredWidth
            } else {
                paddingLeft + x
            }
            val top = paddingTop + line * (height + gap) + (height - child.measuredHeight) / 2
            child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
        }
    }
}

/**
 * The quick bar: the targets of [SkQuickPlace.BAR] as pills in as many lines as they need, up
 * to the number set on the UI page (beyond it the lines scroll sideways). An empty bar holds the dashed "add" pill. With nothing selected its pills are dimmed and do nothing.
 */
class SkQuickBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : HorizontalScrollView(context, attrs) {
    private val row = SkQuickLines(context).apply {
        setPaddingRelative(context.dp(8f), context.dp(4f), context.dp(8f), context.dp(4f))
    }

    init {
        isHorizontalScrollBarEnabled = false
        isFillViewport = false
        addView(
            row, LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        row.viewportWidth = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        // The scroll view asks its child again only when something about it has changed.
        row.forceLayout()
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun bind(
        targets: List<SkQuickTarget>,
        enabled: Boolean,
        onRun: (SkQuickTarget) -> Unit,
        onLongPress: (SkQuickTarget, View) -> Unit,
        onAdd: () -> Unit
    ) {
        row.removeAllViews()
        row.maxLines = SkQuickTargets.barLines
        // A long press lifts a pill to drag it along the bar; let go without moving for its menu.
        lateinit var drag: SkPillDrag
        drag = SkPillDrag(
            row, onLongPressStill = { onLongPress(it.tag as SkQuickTarget, it) }
        ) {
            SkQuickTargets.setIds(SkQuickPlace.BAR, drag.order<SkQuickTarget>().map { it.id })
        }
        for (target in targets) {
            val pill = skQuickPill(context, target).apply {
                tag = target
                alpha = if (enabled) 1f else SK_DISABLED_FRACTION
                setOnClickListener { if (enabled) onRun(target) }
            }
            row.addView(pill)
            drag.attach(pill)
        }
        // A target is added from the menu of any pill; only an empty bar needs a pill for it.
        if (targets.isEmpty()) {
            row.addView(
                skQuickAddPill(context, context.getString(R.string.sk_quick_add))
                    .apply { setOnClickListener { onAdd() } }
            )
        }
    }
}

/**
 * The quick-target block at the top of a file's menu: a small heading, then the targets of
 * [SkQuickPlace.MENU] in two columns of pills, closed by "Add…". It is one menu item
 * (R.id.action_sk_quick_block) whose row SkPillMenuItemView swaps for this block; the menu's
 * owner sets [current] before it shows the menu.
 */
object SkQuickMenuBlock {
    const val COLUMNS = 2

    class Binding(
        var targets: List<SkQuickTarget>,
        val onRun: (SkQuickTarget) -> Unit,
        val onLongPress: (SkQuickTarget) -> Unit,
        val onAdd: () -> Unit
    ) {
        /** Closes the menu; set by the menu's owner. */
        var dismiss: () -> Unit = {}
    }

    var current: Binding? = null

    fun fill(block: LinearLayout, binding: Binding) {
        val context = block.context
        val side = context.dp(SkMenuPills.SIDE_MARGIN_DP.toFloat())
        block.setPadding(side, context.dp(4f), side, context.dp(6f))
        block.addView(
            TextView(context).apply {
                text = context.getString(R.string.sk_quick_title)
                textSize = 12f
                letterSpacing = 0.08f
                setTextColor(skColor(SkThemeSlot.NOTE))
                setPaddingRelative(context.dp(6f), 0, 0, context.dp(4f))
            }
        )
        val grid = SkQuickGrid(
            context, COLUMNS, Math.round(context.resources.displayMetrics.widthPixels * 0.9f)
        )
        // A long press lifts a pill to drag it to another place in the block; let go without
        // moving for its menu.
        lateinit var drag: SkPillDrag
        drag = SkPillDrag(
            grid, onLongPressStill = {
                binding.dismiss()
                binding.onLongPress(it.tag as SkQuickTarget)
            }
        ) {
            binding.targets = drag.order()
            SkQuickTargets.setIds(SkQuickPlace.MENU, binding.targets.map { it.id })
        }
        for (target in binding.targets) {
            val pill = skQuickPill(context, target).apply {
                tag = target
                setOnClickListener {
                    binding.dismiss()
                    binding.onRun(target)
                }
            }
            grid.addView(pill)
            drag.attach(pill)
        }
        grid.addView(
            skQuickAddPill(
                context, context.getString(
                    if (binding.targets.isEmpty()) R.string.sk_quick_add else R.string.sk_quick_add_short
                )
            ).apply {
                setOnClickListener {
                    binding.dismiss()
                    binding.onAdd()
                }
            }
        )
        block.addView(
            grid, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    /** The block's height, a little generously, for SkMenuPills.verticalOffset. */
    fun estimatedHeight(context: Context): Float {
        val count = (current?.targets?.size ?: 0) + 1
        val rows = (count + COLUMNS - 1) / COLUMNS
        val density = context.resources.displayMetrics.density
        val pill = PILL_ICON_DP * textScale + 2 * PILL_PADDING_V_DP * paddingScale
        return (30 + rows * (pill + 6)) * density
    }
}
