/*
 * 白い熊 fork (skui): drag-to-reorder for pills laid out in any ViewGroup — a row, a grid, a
 * column. A long press lifts the pill; it then follows the finger, and the pills it passes over
 * make room for it. A long press released without moving is handed to [onLongPressStill] (the
 * pill's own menu), so the two never compete.
 *
 * Only the other pills are ever moved in the container: removing the dragged one would end its
 * touch. The container's parents (a scroll view, the menu's list) are told not to steal the
 * gesture while a pill is lifted.
 */

package me.zhanghai.android.files.skui

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup

class SkPillDrag(
    private val container: ViewGroup,
    private val onLongPressStill: (item: View) -> Unit = {},
    private val onReordered: () -> Unit
) {
    private val draggable = mutableSetOf<View>()
    private val slop = ViewConfiguration.get(container.context).scaledTouchSlop
    private val location = IntArray(2)

    private var dragged: View? = null
    private var moved = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    private val relayoutListener =
        View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ -> follow(view) }

    /** Makes [item], a child of the container, draggable by a long press on [handle]. */
    @SuppressLint("ClickableViewAccessibility")
    fun attach(item: View, handle: View = item) {
        draggable += item
        handle.setOnLongClickListener {
            lift(item)
            true
        }
        handle.setOnTouchListener { _, event ->
            if (dragged !== item) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                }
                return@setOnTouchListener false
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    if (!moved && (Math.abs(lastRawX - downRawX) > slop ||
                            Math.abs(lastRawY - downRawY) > slop)) {
                        moved = true
                    }
                    follow(item)
                    if (moved) {
                        makeRoom(item)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drop(item)
            }
            true
        }
    }

    private fun lift(item: View) {
        dragged = item
        moved = false
        container.getLocationOnScreen(location)
        offsetX = lastRawX - location[0] - item.left
        offsetY = lastRawY - location[1] - item.top
        container.parent?.requestDisallowInterceptTouchEvent(true)
        item.scaleX = 1.06f
        item.scaleY = 1.06f
        item.translationZ = 8 * container.resources.displayMetrics.density
        item.addOnLayoutChangeListener(relayoutListener)
        item.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun follow(item: View) {
        if (dragged !== item) {
            return
        }
        container.getLocationOnScreen(location)
        item.translationX = lastRawX - location[0] - offsetX - item.left
        item.translationY = lastRawY - location[1] - offsetY - item.top
    }

    private fun makeRoom(item: View) {
        val x = (lastRawX - location[0]).toInt()
        val y = (lastRawY - location[1]).toInt()
        var over: View? = null
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)
            if (child !== item && child in draggable && x >= child.left && x < child.right &&
                y >= child.top && y < child.bottom) {
                over = child
                break
            }
        }
        over ?: return
        val from = container.indexOfChild(item)
        val to = container.indexOfChild(over)
        if (to > from) {
            repeat(to - from) {
                val next = container.getChildAt(container.indexOfChild(item) + 1)
                container.removeView(next)
                container.addView(next, container.indexOfChild(item))
            }
        } else {
            repeat(from - to) {
                val previous = container.getChildAt(container.indexOfChild(item) - 1)
                container.removeView(previous)
                container.addView(previous, container.indexOfChild(item) + 1)
            }
        }
    }

    private fun drop(item: View) {
        dragged = null
        item.removeOnLayoutChangeListener(relayoutListener)
        item.translationX = 0f
        item.translationY = 0f
        item.translationZ = 0f
        item.scaleX = 1f
        item.scaleY = 1f
        container.parent?.requestDisallowInterceptTouchEvent(false)
        if (moved) {
            onReordered()
        } else {
            onLongPressStill(item)
        }
    }

    /** The tags of the draggable children, in their present order. */
    fun <T> order(): List<T> {
        val result = mutableListOf<T>()
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)
            if (child in draggable) {
                @Suppress("UNCHECKED_CAST")
                result += child.tag as T
            }
        }
        return result
    }
}
