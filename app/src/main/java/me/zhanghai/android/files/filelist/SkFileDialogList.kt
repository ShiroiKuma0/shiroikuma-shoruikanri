/*
 * 白い熊 fork: the list of the file dialog (SkSaveDialog) — its entries in five looks, the thin
 * lines between them, and the scroll grip. The measures are 白い熊's ("make it tight") and the same
 * in every sister app: black-yellow-theme skill, "The list, its tools and the places". None is
 * made larger without asking.
 */

package me.zhanghai.android.files.filelist

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import coil.load
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java8.nio.file.Path
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.file.isApk
import me.zhanghai.android.files.file.isApkBundle
import me.zhanghai.android.files.file.isImage
import me.zhanghai.android.files.file.isVideo
import me.zhanghai.android.files.skui.SkThemeSlot
import me.zhanghai.android.files.skui.SkUi
import me.zhanghai.android.files.skui.skColor
import me.zhanghai.android.files.skui.skTypeface
import me.zhanghai.android.files.ui.AspectRatioFrameLayout

@SuppressLint("NotifyDataSetChanged")
class SkFileDialogAdapter(
    private val mode: PickOptions.Mode,
    private val listener: Listener
) : RecyclerView.Adapter<SkFileDialogAdapter.Holder>() {
    /** An entry: a file or directory, or the heading of what a search found in one directory. */
    private class Entry(val file: FileItem?, val directory: Path?, val label: String, val count: Int) {
        val key: Any
            get() = file?.path ?: directory!!

        override fun equals(other: Any?): Boolean =
            other is Entry && file == other.file && directory == other.directory &&
                count == other.count

        override fun hashCode(): Int = key.hashCode()
    }

    private var entries: List<Entry> = emptyList()
    private var isSearching = false
    private val marked = fileItemSetOf()

    var look: SkFileDialogLook = SkFileDialogLook.COLUMNS
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    /** A panel of 560 dp and more: the compact look has room for the date too. */
    var isWide = false
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    var pickOptions: PickOptions? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    fun clear() {
        entries = emptyList()
        isSearching = false
        notifyDataSetChanged()
    }

    fun submit(files: List<FileItem>, order: SkFileDialogOrder, isSearching: Boolean, root: Path) {
        val comparator = order.sortOptions.createComparator()
        val newEntries = if (isSearching) {
            group(files, comparator, root)
        } else {
            files.sortedWith(comparator).map { Entry(it, null, "", 0) }
        }
        val oldEntries = entries
        val isSame = this.isSearching == isSearching
        this.isSearching = isSearching
        entries = newEntries
        if (!isSame || oldEntries.size > DIFF_MOST || newEntries.size > DIFF_MOST) {
            notifyDataSetChanged()
            return
        }
        DiffUtil.calculateDiff(
            object : DiffUtil.Callback() {
                override fun getOldListSize(): Int = oldEntries.size
                override fun getNewListSize(): Int = newEntries.size
                override fun areItemsTheSame(old: Int, new: Int): Boolean =
                    oldEntries[old].key == newEntries[new].key &&
                        (oldEntries[old].file == null) == (newEntries[new].file == null)
                override fun areContentsTheSame(old: Int, new: Int): Boolean =
                    oldEntries[old] == newEntries[new]
            }
        ).dispatchUpdatesTo(this)
    }

    private fun group(
        files: List<FileItem>,
        comparator: Comparator<FileItem>,
        root: Path
    ): List<Entry> =
        files.groupBy { it.path.parent ?: root }.map { (directory, found) ->
            val label = if (directory == root) {
                "/"
            } else {
                try {
                    root.relativize(directory).joinToString("") { "/ $it " }.trimEnd()
                } catch (e: Exception) {
                    directory.toString()
                }
            }
            Entry(null, directory, label, found.size) to found
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first.label })
            .flatMap { (heading, found) ->
                listOf(heading) + found.sortedWith(comparator).map { Entry(it, null, "", 0) }
            }

    fun setMarked(files: FileItemSet) {
        val before = fileItemSetOf().apply { addAll(marked) }
        marked.clear()
        marked.addAll(files)
        entries.forEachIndexed { index, entry ->
            val file = entry.file ?: return@forEachIndexed
            if ((file in before) != (file in marked)) {
                notifyItemChanged(index, PAYLOAD_MARK)
            }
        }
    }

    /** The files of the list that can be opened. */
    fun takableFiles(): List<FileItem> = entries.mapNotNull { it.file }.filter { isTakable(it) }

    private fun isTakable(file: FileItem): Boolean =
        mode == PickOptions.Mode.OPEN_FILE && !file.attributes.isDirectory &&
            pickOptions?.mimeTypes?.any { it.match(file.mimeType) } ?: false

    fun isHeading(position: Int): Boolean = entries.getOrNull(position)?.let { it.file == null } ?: false

    override fun getItemCount(): Int = entries.size

    override fun getItemViewType(position: Int): Int =
        if (isHeading(position)) {
            TYPE_HEADING
        } else {
            when (look) {
                SkFileDialogLook.COLUMNS, SkFileDialogLook.ONE_COLUMN -> TYPE_ROW
                SkFileDialogLook.COMPACT -> TYPE_COMPACT
                SkFileDialogLook.TILES -> TYPE_TILE
                SkFileDialogLook.LARGE_TILES -> TYPE_LARGE_TILE
            }
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        return when (viewType) {
            TYPE_COMPACT, TYPE_HEADING -> createCompact(context, viewType == TYPE_HEADING)
            TYPE_TILE -> createTile(context, false)
            TYPE_LARGE_TILE -> createTile(context, true)
            else -> createRow(context)
        }
    }

    // The place of an entry, with the entry in it: as high as the highest of its line, which the
    // grid sees to. The mark and the touch cover the entry, the line below the whole place.
    private fun holder(
        context: Context,
        inner: LinearLayout,
        margins: Rect,
        markDp: Float,
        name: TextView,
        icon: ImageView,
        description: TextView?,
        picture: ImageView?
    ): Holder {
        val place = FrameLayout(context).apply {
            layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        }
        place.addView(
            inner,
            FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT).apply {
                setMargins(margins.left, margins.top, margins.right, margins.bottom)
            }
        )
        return Holder(place, inner, markDp, name, icon, description, picture)
    }

    private fun createRow(context: Context): Holder {
        val density = context.resources.displayMetrics.density
        fun dp(value: Float) = Math.round(value * density)
        val icon = ImageView(context)
        val name = text(context, 16f, 19f, 2)
        val description = text(context, 13f, 15f, 1)
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(name)
            addView(description)
        }
        val inner = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(40f)
            setPadding(dp(10f), dp(3f), dp(10f), dp(3f))
            addView(icon, LinearLayout.LayoutParams(dp(24f), dp(24f)))
            addView(
                texts,
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(12f) }
            )
        }
        return holder(
            context, inner, Rect(dp(4f), 0, dp(4f), 0), 3f, name, icon, description, null
        )
    }

    // One line; also the heading of a group, which is a little higher and bold.
    private fun createCompact(context: Context, isHeading: Boolean): Holder {
        val density = context.resources.displayMetrics.density
        fun dp(value: Float) = Math.round(value * density)
        val icon = ImageView(context)
        val name = if (isHeading) text(context, 15f, 19f, 2) else text(context, 14f, 17f, 1)
        if (!isHeading) {
            name.isSingleLine = true
            name.ellipsize = TextUtils.TruncateAt.MIDDLE
        }
        val description = text(context, 12f, 16f, 1)
        val inner = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(if (isHeading) 32f else 19f)
            val side = dp(if (isHeading) 10f else 8f)
            val above = dp(if (isHeading) 4f else 1f)
            setPadding(side, above, side, above)
            val iconSize = dp(if (isHeading) 20f else 16f)
            addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))
            addView(
                name, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8f) }
            )
            addView(
                description,
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
                    .apply { marginStart = dp(10f) }
            )
        }
        return holder(
            context, inner, Rect(dp(4f), 0, dp(4f), 0), 2f, name, icon, description, null
        )
    }

    private fun createTile(context: Context, isLarge: Boolean): Holder {
        val density = context.resources.displayMetrics.density
        fun dp(value: Float) = Math.round(value * density)
        val icon = ImageView(context)
        val picture = ImageView(context)
        val box = AspectRatioFrameLayout(context).apply {
            ratio = if (isLarge) 4f / 3f else 5f / 4f
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, 8 * density)
                }
            }
            addView(icon, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(picture, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        val name = text(context, 13f, 15f, 2).apply { gravity = Gravity.CENTER_HORIZONTAL }
        val description = if (isLarge) {
            text(context, 12f, 14f, 1).apply { gravity = Gravity.CENTER_HORIZONTAL }
        } else {
            null
        }
        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4f), dp(4f), dp(4f), dp(2f))
            addView(box, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(
                name,
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(1f) }
            )
            description?.let { addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        }
        return holder(
            context, inner, Rect(dp(1f), dp(1f), dp(1f), dp(1f)), 3f, name, icon, description,
            picture
        )
    }

    private fun text(context: Context, sizeSp: Float, lineSp: Float, lines: Int): TextView =
        TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            typeface = skTypeface(
                SkUi.getFontFamily(SkThemeSlot.FILE_NAME.key),
                SkUi.getFontWeight(SkThemeSlot.FILE_NAME.key)
            )
            includeFontPadding = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // Another script in the name does not make the line higher.
                isFallbackLineSpacing = false
            }
            maxLines = lines
            ellipsize = TextUtils.TruncateAt.END
            TextViewCompat.setLineHeight(
                this,
                Math.round(
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_SP, lineSp, resources.displayMetrics
                    )
                )
            )
        }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        throw UnsupportedOperationException()
    }

    override fun onBindViewHolder(holder: Holder, position: Int, payloads: List<Any>) {
        val entry = entries[position]
        val file = entry.file
        if (file == null) {
            bindHeading(holder, entry)
            return
        }
        holder.inner.foreground = touch(holder.inner, holder.markDp, file in marked)
        holder.inner.isSelected = file in marked
        if (payloads.isNotEmpty()) {
            return
        }
        val isDirectory = file.attributes.isDirectory
        val isBright = isDirectory || isTakable(file)
        val ink = skColor(if (isBright) SkThemeSlot.FILE_NAME else SkThemeSlot.SAVE_FILE_TEXT)
        holder.name.text = file.name
        holder.name.setTextColor(ink)
        holder.icon.setImageResource(
            if (isDirectory) R.drawable.sk_ic_directory else file.mimeType.iconRes
        )
        holder.icon.imageTintList = ColorStateList.valueOf(
            if (isDirectory) skColor(SkThemeSlot.SAVE_ICON_DIRECTORY) else ink
        )
        holder.description?.apply {
            text = describe(file, holder.itemViewType)
            isVisible = text.isNotEmpty()
            setTextColor(skColor(SkThemeSlot.SAVE_INFO))
        }
        bindPicture(holder, file, isDirectory, isBright)

        // When saving, a file that is there stands back and yet answers: a tap takes its name.
        val isTappable = isBright || mode == PickOptions.Mode.CREATE_FILE
        holder.inner.isEnabled = isTappable
        if (isTappable) {
            holder.inner.setOnClickListener {
                if (isDirectory) listener.onOpenDirectory(file.path) else listener.onTapFile(file)
            }
        } else {
            holder.inner.setOnClickListener(null)
            holder.inner.isClickable = false
        }
    }

    private fun bindHeading(holder: Holder, entry: Entry) {
        holder.icon.setImageResource(R.drawable.sk_ic_directory)
        holder.icon.imageTintList = ColorStateList.valueOf(skColor(SkThemeSlot.SEARCH_GROUP_ICON))
        val text = SpannableStringBuilder(entry.label)
        text.setSpan(StyleSpan(Typeface.BOLD), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val start = text.length
        text.append("  ").append(entry.count.toString())
        text.setSpan(
            ForegroundColorSpan(skColor(SkThemeSlot.SEARCH_CHIP_COUNT)), start, text.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        holder.name.text = text
        holder.name.setTextColor(skColor(SkThemeSlot.SEARCH_GROUP_TEXT))
        holder.description?.isVisible = false
        holder.inner.foreground = touch(holder.inner, holder.markDp, false)
        holder.inner.setOnClickListener { listener.onOpenDirectory(entry.directory!!) }
    }

    private fun describe(file: FileItem, viewType: Int): String {
        val attributes = file.attributes
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
            .format(Date(attributes.lastModifiedTime().toMillis()))
        val size = if (attributes.isDirectory) {
            null
        } else {
            attributes.size().asFileSize().formatHumanReadable(application)
        }
        return when (viewType) {
            TYPE_COMPACT ->
                if (isWide) listOfNotNull(stamp, size).joinToString(" · ") else size.orEmpty()
            TYPE_LARGE_TILE -> size ?: stamp
            else -> listOfNotNull(stamp, size).joinToString(" · ")
        }
    }

    // A picture or a video as it looks, a package by its icon, all else the icon of its kind.
    private fun bindPicture(
        holder: Holder,
        file: FileItem,
        isDirectory: Boolean,
        isBright: Boolean
    ) {
        val picture = holder.picture ?: return
        // An icon is drawn with a margin inside its square; it is enlarged by just that margin.
        val scale = if (isDirectory) 1.5f else 1.2f
        holder.icon.scaleX = scale
        holder.icon.scaleY = scale
        holder.icon.scaleType = ImageView.ScaleType.FIT_CENTER
        holder.icon.isVisible = true
        picture.dispose()
        picture.setImageDrawable(null)
        picture.alpha = if (isBright) 1f else 0.45f
        val mimeType = file.mimeType
        val isPackage = mimeType.isApk || mimeType.isApkBundle
        if (isDirectory || !(mimeType.isImage || mimeType.isVideo || isPackage) ||
            !file.supportsThumbnail) {
            return
        }
        picture.scaleType = if (isPackage) {
            ImageView.ScaleType.FIT_CENTER
        } else {
            ImageView.ScaleType.CENTER_CROP
        }
        picture.load(file.path to file.attributes) {
            listener { _, _ -> holder.icon.isVisible = false }
        }
    }

    // The touch feedback, and over it the frame of a marked file.
    private fun touch(view: View, markDp: Float, isMarked: Boolean): Drawable {
        val density = view.resources.displayMetrics.density
        fun shape(ground: Int) = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12 * density
            setColor(ground)
        }
        val ripple = RippleDrawable(
            ColorStateList.valueOf(skColor(SkThemeSlot.LIST_PRESSED)), null, shape(Color.WHITE)
        )
        if (!isMarked) {
            return ripple
        }
        val frame = shape(Color.TRANSPARENT).apply {
            setStroke(Math.round(markDp * density), skColor(SkThemeSlot.SAVE_MARK))
        }
        return LayerDrawable(arrayOf(ripple, frame))
    }

    class Holder(
        place: View,
        val inner: LinearLayout,
        val markDp: Float,
        val name: TextView,
        val icon: ImageView,
        val description: TextView?,
        val picture: ImageView?
    ) : RecyclerView.ViewHolder(place)

    interface Listener {
        fun onOpenDirectory(directory: Path)
        fun onTapFile(file: FileItem)
    }

    companion object {
        private const val TYPE_ROW = 0
        private const val TYPE_COMPACT = 1
        private const val TYPE_TILE = 2
        private const val TYPE_LARGE_TILE = 3
        private const val TYPE_HEADING = 4

        private const val DIFF_MOST = 1500
        private val PAYLOAD_MARK = Any()
    }
}

/** The thin line under each entry and between two columns; the tiles have none. */
class SkFileDialogLines(private val look: () -> SkFileDialogLook) : RecyclerView.ItemDecoration() {
    private val paint = Paint()

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val hasLines = !look().isTiles
        val adapter = parent.adapter as? SkFileDialogAdapter ?: return
        val spanCount = (parent.layoutManager as GridLayoutManager).spanCount
        val thick = max(1f, parent.resources.displayMetrics.density)
        paint.color = skColor(SkThemeSlot.SAVE_ROW_LINE)
        for (index in 0..<parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            if (!hasLines && !(position >= 0 && adapter.isHeading(position))) {
                continue
            }
            val top = child.top + child.translationY
            val bottom = child.bottom + child.translationY
            canvas.drawRect(
                child.left.toFloat(), bottom - thick, child.right.toFloat(), bottom, paint
            )
            val params = child.layoutParams as GridLayoutManager.LayoutParams
            if (params.spanIndex + params.spanSize < spanCount) {
                canvas.drawRect(
                    child.right - thick, top, child.right.toFloat(), bottom, paint
                )
            }
        }
    }
}

/**
 * The scroll grip over the right edge of the list: a grip on a thin line. Only the grip is
 * dragged, every other touch goes through to the list. Nothing is drawn where everything fits.
 * The same grip as in SkScrollPane, for a list whose entries differ in height.
 */
@SuppressLint("ViewConstructor")
class SkFileDialogGrip(context: Context, private val list: RecyclerView) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    private var hasGrip = false
    private var gripHeight = 0f
    private var gripTop = 0f
    private var isDown = false
    private var isHeld = false
    private var downY = 0f
    private var heldAt = 0f
    private var heldPart = 0f

    init {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                invalidate()
            }
        })
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> invalidate() }
    }

    private fun px(value: Float): Float = value * density

    private fun measureGrip() {
        val more = list.computeVerticalScrollRange() - list.computeVerticalScrollExtent()
        hasGrip = isHeld || (more > 0 && (list.canScrollVertically(1) || list.canScrollVertically(-1)))
        gripHeight = min(px(72f), height / 3f)
        val part = when {
            isHeld -> heldPart
            more <= 0 -> 0f
            !list.canScrollVertically(1) -> 1f
            else -> (list.computeVerticalScrollOffset() / more.toFloat()).coerceIn(0f, 1f)
        }
        gripTop = part * (height - gripHeight)
    }

    override fun onDraw(canvas: Canvas) {
        measureGrip()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = if (hasGrip) {
                listOf(
                    Rect(
                        (width - px(20f)).toInt(), (gripTop - px(10f)).toInt(), width,
                        (gripTop + gripHeight + px(10f)).toInt()
                    )
                )
            } else {
                emptyList()
            }
        }
        if (!hasGrip) {
            return
        }
        val right = width - px(2f)
        val middle = right - px(3f)
        paint.color = skColor(SkThemeSlot.SAVE_DIVIDER)
        canvas.drawRect(
            middle - px(0.625f), 0f, middle + px(0.625f), height.toFloat(), paint
        )
        val wide = px(if (isHeld) 8f else 6f)
        paint.color = skColor(SkThemeSlot.SAVE_GRIP)
        box.set(right - wide, gripTop, right, gripTop + gripHeight)
        canvas.drawRoundRect(box, wide / 2, wide / 2, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                measureGrip()
                if (!hasGrip || event.x < width - px(20f) || event.y < gripTop - px(10f) ||
                    event.y > gripTop + gripHeight + px(10f)) {
                    return false
                }
                isDown = true
                downY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isDown) {
                    return false
                }
                if (!isHeld) {
                    if (abs(event.y - downY) < px(4f)) {
                        return true
                    }
                    measureGrip()
                    // From here on, so that the grip does not jump.
                    heldAt = event.y - gripTop
                    isHeld = true
                }
                heldPart = ((event.y - heldAt) / max(1f, height - gripHeight)).coerceIn(0f, 1f)
                scrollToPart(heldPart)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDown = false
                isHeld = false
                invalidate()
            }
        }
        return true
    }

    private fun scrollToPart(part: Float) {
        val manager = list.layoutManager as GridLayoutManager
        val total = list.adapter?.itemCount ?: 0
        val shown = manager.findLastVisibleItemPosition() - manager.findFirstVisibleItemPosition()
        val more = total - max(0, shown)
        if (more <= 0) {
            return
        }
        list.stopScroll()
        if (part >= 1f) {
            list.scrollToPosition(total - 1)
        } else {
            manager.scrollToPositionWithOffset(Math.round(part * more), 0)
        }
    }
}
