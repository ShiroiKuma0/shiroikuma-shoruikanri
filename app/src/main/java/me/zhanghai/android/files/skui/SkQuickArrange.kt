/*
 * 白い熊 fork (skui): arranging the quick targets (SkQuickTargets) — one tab per place (the
 * long-press menu, the quick bar) and one for the whole library. Each place is its own list in
 * its own order: a long press on a pill lifts it to drag it elsewhere (SkPillDrag), its ✕ takes it
 * out of the place, a tap edits the target. The library holds every target, also those placed nowhere.
 *
 * Opened from the UI page (Quick targets → Arrange…) and from "Arrange…" on a target's own
 * menu.
 */

package me.zhanghai.android.files.skui

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import java8.nio.file.Path
import me.zhanghai.android.files.R

class SkQuickArrange(
    private val activity: AppCompatActivity,
    startPlace: SkQuickPlace? = SkQuickPlace.MENU,
    /** The directory a new Copy / Move target starts with. */
    private val startDirectory: Path? = null,
    private val onDone: () -> Unit = {}
) {
    private val density = activity.resources.displayMetrics.density
    private fun dp(value: Int) = Math.round(value * density)

    /** null = the library. */
    private var place: SkQuickPlace? = startPlace
    private val rows = mutableListOf<SkQuickTarget>()
    private val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val drag = SkPillDrag(list) { persistOrder() }
    private val tabs = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
    private val actions = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val empty = TextView(activity).apply {
        textSize = 14f
        setTextColor(skColor(SkThemeSlot.NOTE))
        setPadding(dp(8), dp(12), dp(8), dp(12))
    }
    private var dialog: AlertDialog? = null

    init {
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
            addView(tabs)
            addView(empty)
            addView(list)
            addView(actions)
        }
        dialog = SkMaterialAlertDialogBuilder(activity)
            .setCustomTitle(
                skDialogTitle(activity, R.string.sk_quick_arrange, R.drawable.sk_ic_q_bolt)
            )
            .setView(android.widget.ScrollView(activity).apply { addView(content) })
            .setPositiveButton(R.string.close, null)
            .setOnDismissListener { onDone() }
            .show()
        reload()
    }

    private fun reload() {
        rows.clear()
        rows += place?.let { SkQuickTargets.of(it) } ?: SkQuickTargets.targets
        list.removeAllViews()
        for (target in rows) {
            addRow(target)
        }
        rebuildTabs()
        rebuildActions()
        empty.text = activity.getString(
            if (place == null) R.string.sk_quick_library_empty else R.string.sk_quick_place_empty
        )
        empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tabPill(label: String, selected: Boolean, onClick: () -> Unit) =
        TextView(activity).apply {
            text = label
            textSize = 15f
            gravity = Gravity.CENTER
            setSingleLine()
            setTextColor(skColor(SkThemeSlot.PILL_TEXT))
            if (selected) setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = skPillBackground(
                density, skColor(SkThemeSlot.PILL_FRAME), skColor(SkThemeSlot.PILL_GROUND),
                selected
            )
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setOnClickListener { onClick() }
        }

    private fun rebuildTabs() {
        tabs.removeAllViews()
        val entries = SkQuickPlace.entries.map { it as SkQuickPlace? } + null
        for (each in entries) {
            val label = activity.getString(each?.labelRes ?: R.string.sk_quick_library)
            tabs.addView(
                tabPill(label, each == place) {
                    place = each
                    reload()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                    bottomMargin = dp(6)
                }
            )
        }
    }

    private fun actionPill(label: String, onClick: () -> Unit) =
        skQuickAddPill(activity, label).apply { setOnClickListener { onClick() } }

    private fun rebuildActions() {
        actions.removeAllViews()
        val here = place
        if (here != null) {
            val placed = SkQuickTargets.ids(here)
            val others = SkQuickTargets.targets.filter { it.id !in placed }
            if (others.isNotEmpty()) {
                actions.addView(
                    actionPill(activity.getString(R.string.sk_quick_add_from_library)) {
                        chooseFromLibrary(here, others)
                    },
                    spaced()
                )
            }
        }
        actions.addView(
            actionPill(activity.getString(R.string.sk_quick_new)) {
                SkQuickTargetEditor(activity, null, startDirectory, here) { reload() }
            },
            spaced()
        )
    }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(6) }

    private fun chooseFromLibrary(here: SkQuickPlace, others: List<SkQuickTarget>) {
        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
        }
        lateinit var chooser: AlertDialog
        for (target in others) {
            list.addView(
                skQuickPill(activity, target).apply {
                    setOnClickListener {
                        SkQuickTargets.setIds(here, SkQuickTargets.ids(here) + target.id)
                        chooser.dismiss()
                        reload()
                    }
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(3), 0, dp(3)) }
            )
        }
        chooser = SkMaterialAlertDialogBuilder(activity)
            .setTitle(R.string.sk_quick_add_from_library)
            .setView(android.widget.ScrollView(activity).apply { addView(list) })
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun persistOrder() {
        val ids = drag.order<SkQuickTarget>().map { it.id }
        val here = place
        if (here != null) SkQuickTargets.setIds(here, ids) else SkQuickTargets.reorderLibrary(ids)
    }

    private fun addRow(target: SkQuickTarget) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            tag = target
        }
        val pill = skQuickPill(activity, target).apply {
            setOnClickListener {
                SkQuickTargetEditor(activity, target) { reload() }
            }
        }
        row.addView(pill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val here = place
        if (here != null) {
            row.addView(
                ImageView(activity).apply {
                    setImageDrawable(
                        AppCompatResources.getDrawable(
                            activity, R.drawable.close_icon_control_normal_24dp
                        )
                    )
                    imageTintList = ColorStateList.valueOf(skColor(SkIconRole.BLOCK))
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    contentDescription = activity.getString(R.string.sk_quick_remove_here)
                    setOnClickListener {
                        SkQuickTargets.setIn(here, target.id, false)
                        reload()
                    }
                }
            )
        }
        list.addView(
            row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(3), 0, dp(3)) }
        )
        drag.attach(row, pill)
    }
}
