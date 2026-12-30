/*
 * 白い熊 fork: the "Save file" page as a dialog of almost page size.
 *
 * The file list stays the ordinary one; this view stands around it. From the top: a head that
 * says that something is being saved, what and from which app; "Save in" with the list's own
 * tools, the path in a box, the storage bar; the list in a box of its own, headed by its count
 * and "New directory"; the file name in a labelled field; Cancel and Save.
 *
 * The window behind it is see-through (FileListActivity), so the app that asked shows dimmed
 * around the panel. All insets, the keyboard's included, are taken here, and the file list
 * inside gets none. Colours are the roles SAVE_* (UI page section "save_dialog").
 */

package me.zhanghai.android.files.filelist

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.appbar.AppBarLayout
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.MimeType
import me.zhanghai.android.files.file.getName
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.applySkFontOnly
import me.zhanghai.android.files.skui.applySkPill
import me.zhanghai.android.files.skui.applySkRowIcon
import me.zhanghai.android.files.skui.skColor

@SuppressLint("ViewConstructor")
class SkSaveDialog(
    context: Context,
    // The file list's own views, which this one stands around.
    private val listRoot: View,
    private val appBarLayout: View,
    private val toolbar: View,
    private val overlayToolbar: View,
    private val breadcrumbLayout: ViewGroup,
    private val storageBar: View,
    private val contentLayout: ViewGroup,
    private val listView: View,
    recyclerView: ViewGroup,
    private val messages: List<TextView>,
    speedDialView: View,
    private val nameEdit: EditText
) : FrameLayout(context) {
    var onNewDirectory: () -> Unit = {}
    var onCancel: () -> Unit = {}
    var onSave: () -> Unit = {}

    private val density = resources.displayMetrics.density

    private val panel = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    private val head = LinearLayout(context)
    private val headIcon = ImageView(context)
    private val titleText = TextView(context)
    private val whatText = TextView(context)
    private val callerIcon = ImageView(context)
    private val headDivider = View(context)

    private val breadcrumbRow = breadcrumbLayout.parent as LinearLayout
    private val breadcrumbIcon = ImageView(context)

    private val listHead = LinearLayout(context)
    private val countText = TextView(context)
    private val newDirectoryPill = TextView(context)
    private val listDivider = View(context)

    private val nameLabel = TextView(context)
    private val nameBox = LinearLayout(context)
    private val nameIcon = ImageView(context)
    private val cancelPill = TextView(context)
    private val savePill = TextView(context)

    init {
        // A tap beside the panel does nothing: a name that was typed is not lost by accident.
        isClickable = true
        // The view keeps its place in the fragment; the list moves into the panel.
        (listRoot.parent as? ViewGroup)?.removeView(listRoot)

        buildHead()
        panel.addView(headDivider, LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))
        panel.addView(listRoot, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        arrangeList(recyclerView)
        (speedDialView.parent as View).isVisible = false
        buildFoot()

        panel.clipToOutline = true
        addView(panel, LayoutParams(MATCH_PARENT, MATCH_PARENT))

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                    or WindowInsetsCompat.Type.ime()
            )
            val margin = dp(10f)
            setPadding(
                bars.left + margin, bars.top + margin, bars.right + margin, bars.bottom + margin
            )
            post { updateRoom() }
            // Not consumed insets but insets of nothing: the list's views wait to be told.
            WindowInsetsCompat.Builder().setSystemWindowInsets(Insets.NONE).build()
        }
        applyColors()
    }

    private fun dp(value: Float): Int = Math.round(value * density)

    private fun buildHead() {
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
        headIcon.setImageResource(R.drawable.save_icon_control_normal_24dp)
        headIcon.setPadding(dp(11f), dp(11f), dp(11f), dp(11f))
        head.addView(headIcon, LinearLayout.LayoutParams(dp(50f), dp(50f)))
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleText.setText(R.string.file_list_title_create_file)
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        titleText.setTypeface(null, Typeface.BOLD)
        ViewCompat.setAccessibilityHeading(titleText, true)
        whatText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        whatText.maxLines = 2
        whatText.ellipsize = TextUtils.TruncateAt.END
        texts.addView(titleText)
        texts.addView(
            whatText,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(2f) }
        )
        head.addView(
            texts,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                marginStart = dp(14f)
                marginEnd = dp(12f)
            }
        )
        callerIcon.isVisible = false
        head.addView(callerIcon, LinearLayout.LayoutParams(dp(40f), dp(40f)))
        panel.addView(head, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun arrangeList(recyclerView: ViewGroup) {
        // Nothing scrolls away in a dialog, so the list's box ends where the panel's room does.
        (toolbar.parent as View).updateLayoutParams<AppBarLayout.LayoutParams> { scrollFlags = 0 }

        breadcrumbIcon.setImageResource(R.drawable.sk_ic_directory)
        breadcrumbRow.addView(
            breadcrumbIcon, 0,
            LinearLayout.LayoutParams(dp(22f), dp(22f)).apply { marginStart = dp(12f) }
        )
        // BreadcrumbLayout hands its padding to its row of items.
        breadcrumbLayout.getChildAt(0).setPaddingRelative(0, 0, dp(8f), 0)
        breadcrumbRow.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = dp(14f)
            marginEnd = dp(14f)
        }
        storageBar.setPaddingRelative(dp(18f), dp(8f), dp(18f), 0)

        contentLayout.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            setMargins(dp(14f), dp(10f), dp(14f), dp(4f))
        }
        contentLayout.clipToOutline = true
        recyclerView.setPadding(0, dp(4f), 0, dp(8f))

        listHead.orientation = LinearLayout.HORIZONTAL
        listHead.gravity = Gravity.CENTER_VERTICAL
        listHead.setPadding(dp(16f), 0, dp(8f), 0)
        countText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        countText.maxLines = 2
        countText.ellipsize = TextUtils.TruncateAt.END
        listHead.addView(
            countText,
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(8f) }
        )
        newDirectoryPill.setText(R.string.sk_save_new_directory)
        newDirectoryPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        newDirectoryPill.maxLines = 1
        newDirectoryPill.setOnClickListener { onNewDirectory() }
        listHead.addView(newDirectoryPill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        contentLayout.addView(listHead, 0, LayoutParams(MATCH_PARENT, dp(LIST_HEAD_DP)))
        contentLayout.addView(
            listDivider, 1,
            LayoutParams(MATCH_PARENT, dp(1f)).apply { topMargin = dp(LIST_HEAD_DP) }
        )
        listView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = dp(LIST_HEAD_DP + 1f)
        }
        // "No files" and errors: their picture is made for a whole screen.
        for (message in messages) {
            message.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = dp(LIST_HEAD_DP + 1f)
            }
            message.setPadding(dp(16f), dp(4f), dp(16f), dp(4f))
            message.compoundDrawablesRelative[1]?.let {
                it.setBounds(0, 0, dp(96f), dp(96f))
                message.setCompoundDrawablesRelative(null, it, null, null)
            }
        }
    }

    private fun buildFoot() {
        val foot = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14f), dp(6f), dp(14f), dp(14f))
        }
        nameLabel.setText(R.string.file_list_create_file_name_hint)
        nameLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        nameLabel.setTypeface(null, Typeface.BOLD)
        nameLabel.setPadding(dp(4f), 0, 0, dp(4f))
        foot.addView(nameLabel, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        // The field is the bottom bar's own, moved here: its text is kept over a restart, and
        // the code that reads and fills it stays as it is.
        (nameEdit.parent as ViewGroup).removeView(nameEdit)
        nameEdit.isVisible = true
        nameEdit.minimumHeight = dp(46f)
        nameEdit.gravity = Gravity.CENTER_VERTICAL
        nameEdit.setPadding(0, 0, 0, 0)
        nameEdit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        nameEdit.setOnFocusChangeListener { _, _ -> applyNameFrame() }
        nameLabel.labelFor = nameEdit.id
        nameBox.orientation = LinearLayout.HORIZONTAL
        nameBox.gravity = Gravity.CENTER_VERTICAL
        nameBox.setPadding(dp(12f), dp(2f), dp(12f), dp(2f))
        nameBox.addView(
            nameIcon,
            LinearLayout.LayoutParams(dp(24f), dp(24f)).apply { marginEnd = dp(10f) }
        )
        nameBox.addView(nameEdit, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        foot.addView(nameBox, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        val pills = LinearLayout(context).apply {
            gravity = Gravity.END
            isBaselineAligned = false
        }
        cancelPill.setText(android.R.string.cancel)
        cancelPill.setOnClickListener { onCancel() }
        savePill.setText(R.string.save)
        savePill.setOnClickListener { onSave() }
        for (pill in listOf(cancelPill, savePill)) {
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            pill.gravity = Gravity.CENTER
            pills.addView(
                pill,
                LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT)
                    .apply { marginStart = dp(12f) }
            )
        }
        foot.addView(
            pills,
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12f) }
        )
        panel.addView(foot, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    /** What is being saved, and — when another app asked — for which app. */
    fun setWhat(mimeType: MimeType, fileName: String, callingPackage: String?) {
        nameIcon.setImageResource(mimeType.iconRes)
        val type = mimeType.getName(fileName.substringAfterLast('.', ""), context)
        var callerLabel: CharSequence? = null
        var caller: Drawable? = null
        if (callingPackage != null && callingPackage != context.packageName) {
            val packageManager = context.packageManager
            try {
                val info = packageManager.getApplicationInfo(callingPackage, 0)
                callerLabel = packageManager.getApplicationLabel(info)
                caller = packageManager.getApplicationIcon(info)
            } catch (e: Exception) {
                // An app that cannot be looked up is not named.
            }
        }
        whatText.text = if (callerLabel != null) {
            context.getString(R.string.sk_save_what_format, type, callerLabel)
        } else {
            type
        }
        callerIcon.setImageDrawable(caller)
        callerIcon.isVisible = caller != null
    }

    /** The line that heads the list: how much is there, or that it is loading or failed. */
    fun setCount(text: CharSequence?) {
        countText.text = text
    }

    fun applyColors() {
        setBackgroundColor(skColor(SkThemeSlot.SAVE_SURROUND))
        val ground = skColor(SkThemeSlot.SAVE_GROUND)
        val frameWidth = dp(3f)
        panel.background = box(ground, skColor(SkThemeSlot.SAVE_FRAME), frameWidth, 24f)
        panel.setPadding(frameWidth, frameWidth, frameWidth, frameWidth)
        for (view in listOf(appBarLayout, toolbar, overlayToolbar)) {
            view.setBackgroundColor(ground)
        }

        val save = skColor(SkThemeSlot.SAVE_ICON_SAVE)
        headIcon.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ground)
            setStroke(dp(2.5f), save)
        }
        headIcon.imageTintList = ColorStateList.valueOf(save)
        titleText.setTextColor(skColor(SkThemeSlot.SAVE_TITLE))
        whatText.setTextColor(skColor(SkThemeSlot.SAVE_INFO))
        val divider = skColor(SkThemeSlot.SAVE_DIVIDER)
        headDivider.setBackgroundColor(divider)
        listDivider.setBackgroundColor(divider)

        val boxFrame = skColor(SkThemeSlot.SAVE_BOX_FRAME)
        val directory = skColor(SkThemeSlot.SAVE_ICON_DIRECTORY)
        breadcrumbRow.background = box(ground, boxFrame, dp(1.25f), 14f)
        breadcrumbIcon.imageTintList = ColorStateList.valueOf(directory)
        contentLayout.background = box(ground, boxFrame, dp(1.25f), 16f)
        // Drawn again over the rows, which would otherwise cover it at the sides.
        contentLayout.foreground =
            box(android.graphics.Color.TRANSPARENT, boxFrame, dp(1.25f), 16f)
        countText.setTextColor(skColor(SkThemeSlot.SAVE_INFO))
        newDirectoryPill.applySkPill()
        newDirectoryPill.setPadding(dp(12f), dp(6f), dp(14f), dp(6f))
        newDirectoryPill.applySkRowIcon(R.drawable.sk_ic_directory_new, directory)

        val name = skColor(SkThemeSlot.SAVE_ICON_NAME)
        nameLabel.setTextColor(skColor(SkThemeSlot.SAVE_LABEL))
        nameLabel.applySkRowIcon(R.drawable.sk_ic_edit, name)
        nameIcon.imageTintList = ColorStateList.valueOf(name)
        nameEdit.setTextColor(skColor(SkThemeSlot.SAVE_FIELD_TEXT))
        nameEdit.applySkFontOnly(SkThemeSlot.SAVE_FIELD_TEXT)
        applyNameFrame()

        cancelPill.applySkPill()
        cancelPill.applySkRowIcon(
            R.drawable.close_icon_white_24dp, skColor(SkThemeSlot.PILL_TEXT)
        )
        savePill.applySkPill(main = true)
        savePill.applySkRowIcon(R.drawable.save_icon_control_normal_24dp, save)
    }

    // The field is heavier while it is written in.
    private fun applyNameFrame() {
        nameBox.background = box(
            skColor(SkThemeSlot.SAVE_GROUND), skColor(SkThemeSlot.SAVE_FIELD_FRAME),
            dp(if (nameEdit.isFocused) 2f else 1.25f), 14f
        )
    }

    private fun box(ground: Int, frame: Int, width: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * density
            setColor(ground)
            setStroke(maxOf(1, width), frame)
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        post { updateRoom() }
    }

    // With the keyboard open, or on a low screen, the list keeps its room: first the head and
    // the storage bar step aside, then the tools of the list.
    private fun updateRoom() {
        if (height == 0) {
            return
        }
        val room = (height - paddingTop - paddingBottom) / density
        val isLow = room < 560
        head.isVisible = !isLow
        headDivider.isVisible = !isLow
        storageBar.updateLayoutParams { height = if (isLow) 0 else WRAP_CONTENT }
        val isVeryLow = room < 330
        appBarLayout.isVisible = !isVeryLow
        nameLabel.isVisible = !isVeryLow
    }

    companion object {
        private const val LIST_HEAD_DP = 48f
    }
}
