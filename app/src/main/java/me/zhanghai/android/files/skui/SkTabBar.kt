/*
 * 白い熊 fork (skui): the house tab bar — the one look of every row of tabs in this app: the open
 * directories above the file list, the tabs of the properties dialog, the views of the disk usage
 * screen. (Until 1.7.5+052 it was filelist/SkFolderTabBar, for the directories only.)
 *
 * One border line runs along the bottom under the tabs behind, turns up the left side of the
 * active tab, runs along its top, slants down on its right and runs on under the rest. The tabs
 * behind are lower and show their own outlines at reduced strength; nothing is filled. No two lines
 * cross: a tab behind ends at the line around the active one, and nothing reaches below the border
 * line. While the row is wider than the bar, a ‹ and a › on a fading strip say at which end more tabs are.
 *
 * What a bar can do depends on what it is given: a tap always switches; with onClose each tab has
 * an × (the slant beside the tab belongs to it for touch); with onNew a "+" ends the row; with onReorder a held tab is carried sideways; with onMenu
 * a tab that is held and let go opens its menu. Tabs the app fixes have none of that.
 *
 * The bar is laid out from left to right in every language: the slant leans one way.
 */

package me.zhanghai.android.files.skui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Region
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.view.doOnLayout
import me.zhanghai.android.files.R
import kotlin.math.abs
import kotlin.math.hypot

/** One tab. An [icon] stands before the label in its own [iconColor]. */
class SkTab(
    val id: Int,
    val title: String,
    val isSelected: Boolean,
    val icon: Int = 0,
    val iconColor: Int = 0
)

class SkTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val row = TabRow(context)
    private val scroller = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
        addView(row, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
    }

    private val markPaint = Paint()
    private var markGround = 0
    private var shownTabs: List<Int> = emptyList()
    private var shownSelected = -1

    /** The role of what lies behind the tabs; a dialog puts its own ground here. */
    var groundSlot = SkThemeSlot.TAB_BACKGROUND

    init {
        layoutDirection = LAYOUT_DIRECTION_LTR
        addView(scroller, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        scroller.setOnScrollChangeListener { _, _, _, _, _ -> invalidate() }
    }

    fun setTabs(
        items: List<SkTab>,
        onSelect: (Int) -> Unit,
        onClose: ((Int) -> Unit)? = null,
        onNew: (() -> Unit)? = null,
        onReorder: ((id: Int, toIndex: Int) -> Unit)? = null,
        onMenu: ((id: Int, anchor: View) -> Unit)? = null
    ) {
        val ground = skColor(groundSlot)
        setBackgroundColor(ground)
        markGround = ground
        row.rebuild(items, Actions(onSelect, onClose, onNew, onReorder, onMenu))
        // Bring the active tab into view once it has been laid out — when it changed, not at
        // every rebuild, which would take back a swipe.
        val ids = items.map { it.id }
        val selected = items.firstOrNull { it.isSelected }?.id ?: -1
        if (ids != shownTabs || selected != shownSelected) {
            shownTabs = ids
            shownSelected = selected
            row.doOnLayout {
                post {
                    row.selectedTabView?.let {
                        scroller.smoothScrollTo((it.left - width / 4).coerceAtLeast(0), 0)
                    }
                    invalidate()
                }
            }
        }
        post { invalidate() }
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)

        if (scroller.canScrollHorizontally(-1)) {
            drawMark(canvas, isLeft = true)
        }
        if (scroller.canScrollHorizontally(1)) {
            drawMark(canvas, isLeft = false)
        }
    }

    // "More tabs here": a ‹ or a › on a strip that fades into the tabs, above the border line.
    private fun drawMark(canvas: Canvas, isLeft: Boolean) {
        val strip = MARK_WIDTH_DP * density
        val left = if (isLeft) 0f else width - strip
        val bottom = height - 2 * STROKE_DP * density
        val clear = ColorUtils.setAlphaComponent(markGround, 0)
        markPaint.shader = LinearGradient(
            left, 0f, left + strip, 0f,
            if (isLeft) intArrayOf(markGround, markGround, clear)
            else intArrayOf(clear, markGround, markGround),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(left, 0f, left + strip, bottom, markPaint)
        val chevron = AppCompatResources.getDrawable(context, R.drawable.sk_ic_chevron)?.mutate()
            ?: return
        chevron.setTint(skColor(SkThemeSlot.TAB_BUTTONS))
        val size = (MARK_ICON_DP * density).toInt()
        canvas.save()
        val x = if (isLeft) left else left + strip - size
        canvas.translate(x, bottom - (BEHIND_HEIGHT_DP * density + size) / 2)
        if (isLeft) {
            canvas.rotate(180f, size / 2f, size / 2f)
        }
        chevron.setBounds(0, 0, size, size)
        chevron.draw(canvas)
        canvas.restore()
    }

    private class Actions(
        val onSelect: (Int) -> Unit,
        val onClose: ((Int) -> Unit)?,
        val onNew: (() -> Unit)?,
        val onReorder: ((Int, Int) -> Unit)?,
        val onMenu: ((Int, View) -> Unit)?
    )

    private class TabRow(context: Context) : LinearLayout(context) {
        private val density = resources.displayMetrics.density
        private val slantPx = SLANT_DP * density
        private val touchSlopPx = 8 * density
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = STROKE_DP * density
        }
        private val behindPaint = Paint(borderPaint)
        private val linePath = Path()
        private val behindPath = Path()
        private val shownArea = Path()

        // The tab on whose slant a touch went down.
        private var slantTab: View? = null

        private var tabCount = 0
        var selectedTabView: View? = null
            private set

        private var actions: Actions? = null

        // Drag state: the held tab follows the finger sideways; the others shift out of its
        // way; letting go commits the new order.
        private var draggedView: View? = null
        private var draggedId = 0
        private var dragStartIndex = 0
        private var dragDownRawX = 0f
        private var dragExceededSlop = false

        init {
            orientation = HORIZONTAL
            gravity = Gravity.BOTTOM
            layoutDirection = LAYOUT_DIRECTION_LTR
            setWillNotDraw(false)
        }

        private fun dp(value: Float) = Math.round(value * density)

        fun rebuild(items: List<SkTab>, actions: Actions) {
            endDrag()
            this.actions = actions
            slantTab = null
            removeAllViews()
            tabCount = items.size
            selectedTabView = null
            val frame = skColor(SkThemeSlot.TAB_FRAME)
            borderPaint.color = frame
            behindPaint.color = ColorUtils.setAlphaComponent(frame, BEHIND_ALPHA)
            items.forEach { item ->
                val view = tab(item, actions)
                val params = LayoutParams(
                    LayoutParams.WRAP_CONTENT,
                    if (item.isSelected) LayoutParams.MATCH_PARENT else dp(BEHIND_HEIGHT_DP)
                )
                params.marginEnd = slantPx.toInt()
                if (item.isSelected) {
                    params.topMargin = dp(ACTIVE_TOP_MARGIN_DP)
                    selectedTabView = view
                }
                addView(view, params)
            }
            actions.onNew?.let { onNew ->
                addView(
                    button(
                        R.drawable.add_icon_white_24dp, R.string.sk_file_list_action_new_tab,
                        onClick = onNew
                    ),
                    LayoutParams(dp(40f), dp(40f)).apply { marginEnd = dp(4f) }
                )
            }
            invalidate()
        }

        private fun tab(item: SkTab, actions: Actions): View {
            val view = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12f), 0, if (actions.onClose != null) 0 else dp(8f), 0)
                isSelected = item.isSelected
                setOnClickListener { actions.onSelect(item.id) }
            }
            view.addView(label(item))
            actions.onClose?.let { onClose ->
                view.addView(
                    button(
                        R.drawable.close_icon_control_normal_24dp, R.string.sk_file_list_close_tab,
                        if (item.isSelected) SkThemeSlot.TAB_BUTTONS else SkThemeSlot.TAB_CLOSE
                    ) { onClose(item.id) }.apply {
                        // The middle of the cross stands CLOSE_CENTER_DP from the start of its
                        // room; what is short at the end, the slant gives.
                        val start = dp(CLOSE_CENTER_DP - CLOSE_ICON_DP / 2)
                        setPadding(start, 0, dp(CLOSE_ROOM_DP) - start - dp(CLOSE_ICON_DP), 0)
                    },
                    LayoutParams(dp(CLOSE_ROOM_DP), LayoutParams.MATCH_PARENT)
                )
            }
            if (actions.onReorder != null || actions.onMenu != null) {
                view.setOnLongClickListener { beginDrag(it, item.id) }
                @SuppressLint("ClickableViewAccessibility")
                view.setOnTouchListener { held, event -> onDragTouch(held, event) }
            }
            return view
        }

        private fun label(item: SkTab): TextView = TextView(context).apply {
            text = item.title
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(200f)
            val slot = SkThemeSlot.TAB_SELECTED
            val sizeSp = SkUi.getFontSize(slot.key)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (sizeSp > 0) sizeSp.toFloat() else LABEL_SP)
            typeface = skTypeface(
                SkUi.getFontFamily(slot.key), SkUi.getFontWeight(slot.key),
                if (item.isSelected) Typeface.BOLD else Typeface.NORMAL
            )
            setTextColor(skColor(if (item.isSelected) slot else SkThemeSlot.TAB_UNSELECTED))
            if (item.icon != 0) {
                AppCompatResources.getDrawable(context, item.icon)?.mutate()?.let { icon ->
                    val size = Math.round(textSize * 1.2f)
                    icon.setTint(item.iconColor)
                    if (!item.isSelected) {
                        icon.alpha = BEHIND_ICON_ALPHA
                    }
                    icon.setBounds(0, 0, size, size)
                    compoundDrawablePadding = dp(6f)
                    setCompoundDrawablesRelative(icon, null, null, null)
                }
            }
        }

        private fun button(
            iconRes: Int,
            descriptionRes: Int,
            slot: SkThemeSlot = SkThemeSlot.TAB_BUTTONS,
            onClick: () -> Unit
        ) =
            ImageButton(context).apply {
                setImageResource(iconRes)
                imageTintList = ColorStateList.valueOf(skColor(slot))
                background = null
                contentDescription = context.getString(descriptionRes)
                setOnClickListener { onClick() }
            }

        // --- The slant beside a tab belongs to its ×: narrow to look at, wide to hit ---

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> slantTab = slantTabAt(event.x, event.y)
                MotionEvent.ACTION_UP -> {
                    val tab = slantTab ?: return super.onTouchEvent(event)
                    slantTab = null
                    if (tab === slantTabAt(event.x, event.y)) {
                        (tab as LinearLayout).getChildAt(tab.childCount - 1).performClick()
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> slantTab = null
            }
            return slantTab != null || super.onTouchEvent(event)
        }

        private fun slantTabAt(x: Float, y: Float): View? {
            if (actions?.onClose == null) {
                return null
            }
            for (i in 0..<tabCount) {
                val child = getChildAt(i)
                if (x >= child.right && x < child.right + slantPx &&
                    y >= child.top && y < child.bottom) {
                    return child
                }
            }
            return null
        }

        // --- Held: carried it moves, let go in place it opens its menu ---

        private fun beginDrag(view: View, id: Int): Boolean {
            draggedView = view
            draggedId = id
            dragStartIndex = indexOfChild(view)
            dragExceededSlop = false
            view.alpha = 0.7f
            view.translationZ = 4 * density
            parent?.requestDisallowInterceptTouchEvent(true)
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            return true
        }

        private fun onDragTouch(view: View, event: MotionEvent): Boolean {
            if (draggedView !== view) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    dragDownRawX = event.rawX
                }
                return false
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - dragDownRawX
                    if (abs(dx) > touchSlopPx) {
                        dragExceededSlop = true
                    }
                    if (actions?.onReorder != null) {
                        view.translationX = dx
                        updateDragShifts(view)
                        invalidate()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val targetIndex = dragTargetIndex(view)
                    val moved = dragExceededSlop && targetIndex != dragStartIndex
                    val stayed = !dragExceededSlop
                    view.isPressed = false
                    endDrag()
                    when {
                        moved -> actions?.onReorder?.invoke(draggedId, targetIndex)
                        stayed -> actions?.onMenu?.invoke(draggedId, view)
                    }
                }
                MotionEvent.ACTION_CANCEL -> endDrag()
            }
            return true
        }

        private fun dragTargetIndex(dragged: View): Int {
            val draggedCenter = dragged.left + dragged.width / 2f + dragged.translationX
            var index = 0
            for (i in 0..<tabCount) {
                val child = getChildAt(i)
                if (child === dragged) {
                    continue
                }
                if ((child.left + child.right) / 2f < draggedCenter) {
                    index++
                }
            }
            return index
        }

        private fun updateDragShifts(dragged: View) {
            val targetIndex = dragTargetIndex(dragged)
            val shiftPx = (dragged.width + slantPx).let {
                if (targetIndex >= dragStartIndex) -it else it
            }
            for (i in 0..<tabCount) {
                val child = getChildAt(i)
                if (child === dragged) {
                    continue
                }
                val between = if (targetIndex >= dragStartIndex) {
                    i in (dragStartIndex + 1)..targetIndex
                } else {
                    i in targetIndex..<dragStartIndex
                }
                val translation = if (between) shiftPx else 0f
                if (child.translationX != translation) {
                    child.animate().translationX(translation).setDuration(100).start()
                }
            }
        }

        private fun endDrag() {
            val view = draggedView ?: return
            draggedView = null
            view.alpha = 1f
            view.translationZ = 0f
            view.translationX = 0f
            for (i in 0..<childCount) {
                val child = getChildAt(i)
                child.animate().cancel()
                child.translationX = 0f
            }
            invalidate()
        }

        // --- The outlines ---

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val half = borderPaint.strokeWidth / 2
            val bottom = height - half
            // The border line begins and ends outside the bar, so that no end of it shows.
            val outside = height.toFloat()
            val startX = -outside
            val endX = width + outside
            val selected = selectedTabView
            if (selected != null) {
                val left = (selected.left + selected.translationX).coerceAtLeast(half)
                val right = selected.right + selected.translationX
                val top = selected.top + half
                linePath.setRounded(
                    startX, bottom, left, bottom, left, top, right, top, right + slantPx, bottom,
                    endX, bottom
                )
                // The same line, closed below the bar: what lies inside the active tab.
                shownArea.set(linePath)
                shownArea.lineTo(endX, height + outside)
                shownArea.lineTo(startX, height + outside)
                shownArea.close()
            } else {
                linePath.setRounded(startX, bottom, endX, bottom)
                shownArea.reset()
            }

            // The tabs behind: their own outlines, weaker, up to the line of the active tab.
            canvas.save()
            canvas.clipRect(0, 0, width, height)
            if (selected != null) {
                // clipOutPath() needs Android 8.
                @Suppress("DEPRECATION")
                canvas.clipPath(shownArea, Region.Op.DIFFERENCE)
            }
            for (i in 0..<tabCount) {
                val child = getChildAt(i)
                if (child == null || child === selected) {
                    continue
                }
                // The first tab's side stands inside the bar, not half cut off by its edge.
                val left = (child.left + child.translationX).coerceAtLeast(half)
                val right = child.right + child.translationX
                val top = child.top + half
                behindPath.setRounded(
                    left, bottom, left, top, right, top, right + slantPx, bottom
                )
                canvas.drawPath(behindPath, behindPaint)
            }
            canvas.restore()

            // The border line, wrapping around the active tab.
            canvas.drawPath(linePath, borderPaint)
        }

        /**
         * The line through these points (x, y, x, y …) with round corners: worked out here and not
         * left to a CornerPathEffect, which rounds only what is drawn, never a clip.
         */
        private fun Path.setRounded(vararg points: Float) {
            val corner = CORNER_DP * density
            reset()
            moveTo(points[0], points[1])
            for (i in 2..<points.size step 2) {
                val fromX = points[i - 2]
                val fromY = points[i - 1]
                val dx = points[i] - fromX
                val dy = points[i + 1] - fromY
                val length = hypot(dx, dy)
                // A short side is left at its middle.
                val part = if (length <= 2 * corner) 0.5f else corner / length
                if (i > 2) {
                    quadTo(fromX, fromY, fromX + dx * part, fromY + dy * part)
                }
                if (i + 2 < points.size) {
                    lineTo(points[i] - dx * part, points[i + 1] - dy * part)
                } else {
                    lineTo(points[i], points[i + 1])
                }
            }
        }
    }

    private companion object {
        const val STROKE_DP = 1.5f
        const val CORNER_DP = 8f
        const val SLANT_DP = 10f
        const val BEHIND_HEIGHT_DP = 34f
        const val ACTIVE_TOP_MARGIN_DP = 4f
        const val LABEL_SP = 15f
        const val BEHIND_ALPHA = 100
        const val BEHIND_ICON_ALPHA = 160
        const val CLOSE_ROOM_DP = 30f
        const val CLOSE_ICON_DP = 21f
        const val CLOSE_CENTER_DP = 16f
        const val MARK_WIDTH_DP = 26f
        const val MARK_ICON_DP = 22f
    }
}
