/*
 * 白い熊 fork (skui): the filters of a search, for the filter head (SkFilterHead) — what the
 * search found, counted: the kinds of file as the exclusive states (share bar and first
 * line), then one line each for codes, years and tags (with "Untagged").
 *
 * The chips of codes, years and tags are what was found, the most used first: their order
 * is not 白い熊's to set, but each can be carried up into the row and stays pinned there. A
 * chip that is on or pinned is always there, also when nothing carries it now — else it
 * could not be switched off.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import me.zhanghai.android.files.R
import me.zhanghai.android.files.filelist.SkSearchChip
import me.zhanghai.android.files.filelist.SkSearchFacets
import me.zhanghai.android.files.filelist.SkSearchKind

object SkSearchFilters {
    /** The key of this screen in SkFilterPrefs. Stored: never rename. */
    const val SCREEN = "search"

    private const val GROUP_CODES = "codes"
    private const val GROUP_YEARS = "years"
    private const val GROUP_TAGS = "tags"

    // Chips of one line: the most used; the rest is reached by typing.
    private const val CHIPS_MOST = 80

    fun model(context: Context, facets: SkSearchFacets?, on: Set<String>): SkFilterModel {
        val model = SkFilterModel()
        val pins = SkFilterPrefs.pins(SCREEN)
        fun pinned(group: String): List<String> {
            val prefix = group + SkFilterPrefs.PIN_SEPARATOR
            return pins.filter { it.startsWith(prefix) }.map { it.substring(prefix.length) }
        }

        model.error = facets?.error?.let { context.getString(R.string.sk_search_regex_error, it) }
        if (facets != null) {
            model.found = facets.found
            model.total = facets.total
            model.isCounting = !facets.isDone
        }

        // The kinds: every file is of exactly one.
        model.stateLabel = context.getString(R.string.sk_search_group_kind)
        model.stateIcon = R.drawable.sk_ic_layers
        model.allColor = skColor(SkThemeSlot.SEARCH_KINDS)
        model.chosenState = on.firstOrNull { it.startsWith(SkSearchChip.KIND) }
        val kindCounts = facets?.kinds?.toMap().orEmpty()
        val pinnedKinds = pinned(SkFilterHead.GROUP_STATE)
        for (kind in SkSearchKind.entries) {
            val count = kindCounts[kind] ?: 0
            if (count > 0 || kind.chip == model.chosenState || kind.chip in pinnedKinds) {
                model.states += SkFilterModel.State(
                    kind.chip, context.getString(kindLabel(kind)), kindIcon(kind),
                    skColor(kindSlot(kind)), count
                )
            }
        }

        fun group(
            id: String,
            labelRes: Int,
            icon: Int,
            slot: SkThemeSlot,
            counted: List<Pair<String, Int>>,
            belongs: (String) -> Boolean,
            withUntagged: Boolean = false
        ) {
            val ink = skColor(slot)
            val group = SkFilterModel.Group(id, context.getString(labelRes), icon, ink)
            val pinnedHere = pinned(id)
            if (withUntagged && ((facets?.untagged ?: 0) > 0 || SkSearchChip.UNTAGGED in on ||
                    SkSearchChip.UNTAGGED in pinnedHere)) {
                val label = context.getString(R.string.sk_search_untagged)
                group.chips += SkFilterModel.Chip(SkSearchChip.UNTAGGED, label, icon, ink).apply {
                    count = facets?.untagged ?: 0
                    this.on = SkSearchChip.UNTAGGED in on
                    movable = false
                    help = context.getString(R.string.sk_filter_untagged_help)
                }
            }
            val counts = counted.toMap()
            val keys = LinkedHashSet<String>()
            counted.take(CHIPS_MOST).forEach { keys += SkSearchChip.TAG + it.first }
            on.forEach {
                if (it.startsWith(SkSearchChip.TAG) && belongs(it.substring(SkSearchChip.TAG.length))) {
                    keys += it
                }
            }
            pinnedHere.forEach { if (it.startsWith(SkSearchChip.TAG)) keys += it }
            for (key in keys) {
                val tag = key.substring(SkSearchChip.TAG.length)
                group.chips += SkFilterModel.Chip(key, tag, icon, ink).apply {
                    count = counts[tag] ?: 0
                    this.on = key in on
                    // What was found, the most used first.
                    movable = false
                    help = context.getString(R.string.sk_filter_tag_help, tag)
                }
            }
            if (group.chips.isNotEmpty()) {
                model.groups += group
            }
        }
        group(
            GROUP_CODES, R.string.sk_search_group_codes, R.drawable.sk_ic_bookmark,
            SkThemeSlot.SEARCH_CODES, facets?.codes.orEmpty(), { SkTags.isCode(it) }
        )
        group(
            GROUP_YEARS, R.string.sk_search_group_years, R.drawable.sk_ic_search_year,
            SkThemeSlot.SEARCH_YEARS, facets?.years.orEmpty(),
            { !SkTags.isCode(it) && SkTags.isYear(it) }
        )
        group(
            GROUP_TAGS, R.string.sk_search_group_tags, R.drawable.sk_ic_search_tag,
            SkThemeSlot.SEARCH_TAGS, facets?.tags.orEmpty(),
            { !SkTags.isCode(it) && !SkTags.isYear(it) }, withUntagged = true
        )
        return model
    }

    private fun kindLabel(kind: SkSearchKind): Int =
        when (kind) {
            SkSearchKind.PICTURES -> R.string.sk_search_kind_pictures
            SkSearchKind.VIDEOS -> R.string.sk_search_kind_videos
            SkSearchKind.AUDIO -> R.string.sk_search_kind_audio
            SkSearchKind.DOCUMENTS -> R.string.sk_search_kind_documents
            SkSearchKind.ARCHIVES -> R.string.sk_search_kind_archives
            SkSearchKind.APPS -> R.string.sk_search_kind_apps
            SkSearchKind.DIRECTORIES -> R.string.sk_search_kind_directories
            SkSearchKind.OTHER -> R.string.sk_search_kind_other
        }

    private fun kindIcon(kind: SkSearchKind): Int =
        when (kind) {
            SkSearchKind.PICTURES -> R.drawable.image_icon_white_24dp
            SkSearchKind.VIDEOS -> R.drawable.video_icon_white_24dp
            SkSearchKind.AUDIO -> R.drawable.audio_icon_white_24dp
            SkSearchKind.DOCUMENTS -> R.drawable.document_icon_white_24dp
            SkSearchKind.ARCHIVES -> R.drawable.sk_ic_archive
            SkSearchKind.APPS -> R.drawable.sk_ic_q_android
            SkSearchKind.DIRECTORIES -> R.drawable.directory_icon_white_24dp
            SkSearchKind.OTHER -> R.drawable.file_icon_white_24dp
        }

    private fun kindSlot(kind: SkSearchKind): SkThemeSlot =
        when (kind) {
            SkSearchKind.PICTURES -> SkThemeSlot.SEARCH_KIND_PICTURES
            SkSearchKind.VIDEOS -> SkThemeSlot.SEARCH_KIND_VIDEOS
            SkSearchKind.AUDIO -> SkThemeSlot.SEARCH_KIND_AUDIO
            SkSearchKind.DOCUMENTS -> SkThemeSlot.SEARCH_KIND_DOCUMENTS
            SkSearchKind.ARCHIVES -> SkThemeSlot.SEARCH_KIND_ARCHIVES
            SkSearchKind.APPS -> SkThemeSlot.SEARCH_KIND_APPS
            SkSearchKind.DIRECTORIES -> SkThemeSlot.SEARCH_KIND_DIRECTORIES
            SkSearchKind.OTHER -> SkThemeSlot.SEARCH_KIND_OTHER
        }
}
