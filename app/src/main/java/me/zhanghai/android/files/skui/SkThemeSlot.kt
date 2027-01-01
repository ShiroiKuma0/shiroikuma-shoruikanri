/*
 * 白い熊 fork (skui): the customizable color slots, grouped by UI surface.
 *
 * Foundation slots are the small set everything else inherits from (two-tier):
 * a slot only diverges once the user gives it an explicit override, so a single
 * foundation change cascades through the whole app. The defaults seed the
 * 白い熊 look — black background, yellow text/icons/borders.
 */

package me.zhanghai.android.files.skui

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.graphics.ColorUtils
import me.zhanghai.android.files.R

enum class SkThemeGroup(@StringRes val labelRes: Int) {
    FOUNDATION(R.string.sk_ui_group_foundation),
    SECTION_ICONS(R.string.sk_ui_group_section_icons),
    TEXT(R.string.sk_ui_group_text),
    BUTTONS(R.string.sk_ui_group_buttons),
    DIALOGS(R.string.sk_ui_group_dialogs),
    SWITCHES(R.string.sk_ui_group_switches),
    MARKS(R.string.sk_ui_group_marks),
    MENUS(R.string.sk_ui_group_menus),
    LISTS(R.string.sk_ui_group_lists),
    FIELDS(R.string.sk_ui_group_fields),
    BARS(R.string.sk_ui_group_bars),
    PROGRESS(R.string.sk_ui_group_progress),
    TOASTS(R.string.sk_ui_group_toasts),
    TOOLBAR(R.string.sk_ui_group_toolbar),
    BREADCRUMBS(R.string.sk_ui_group_breadcrumbs),
    FILE_LIST(R.string.sk_ui_group_file_list),
    DRAWER(R.string.sk_ui_group_drawer),
    TABS(R.string.sk_ui_group_tabs),
    BOTTOM_BAR(R.string.sk_ui_group_bottom_bar),
    SPEED_DIAL(R.string.sk_ui_group_speed_dial),
    AUDIO_PLAYER(R.string.sk_ui_group_audio_player),
    EXTRACT_PROGRESS(R.string.sk_ui_group_extract_progress),
    DISK_USAGE(R.string.sk_ui_group_disk_usage),
    SAVE_DIALOG(R.string.sk_ui_group_save_dialog),
    OLD_VERSIONS(R.string.sk_ui_group_old_versions),
    QUICK_TARGETS(R.string.sk_quick_title),
    IMAGE_VIEWER(R.string.sk_ui_group_image_viewer),
    SEARCH(R.string.sk_ui_group_search)
}

enum class SkThemeSlot(
    val key: String,
    val group: SkThemeGroup,
    @StringRes val labelRes: Int,
    val isFoundation: Boolean = false,
    // hasFont = true for concrete text elements (family / weight / size are configurable)
    val hasFont: Boolean = false
) {
    // Foundation — everything else inherits from these
    BACKGROUND("sk_background", SkThemeGroup.FOUNDATION, R.string.sk_ui_background, isFoundation = true),
    ACCENT("sk_accent", SkThemeGroup.FOUNDATION, R.string.sk_ui_accent, isFoundation = true),
    TEXT("sk_text", SkThemeGroup.FOUNDATION, R.string.sk_ui_text, isFoundation = true),
    TEXT_SECONDARY("sk_text_secondary", SkThemeGroup.FOUNDATION, R.string.sk_ui_text_secondary, isFoundation = true),

    // The icons of the UI page's sections and chips: seven colours, each with one meaning.
    SECTION_BASE("sk_section_base", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_base),
    SECTION_CONTROLS("sk_section_controls", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_controls),
    SECTION_WORDS("sk_section_words", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_words),
    SECTION_FRAME("sk_section_frame", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_frame),
    SECTION_REACH("sk_section_reach", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_reach),
    SECTION_WARNING("sk_section_warning", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_warning),
    SECTION_FLASH("sk_section_flash", SkThemeGroup.SECTION_ICONS, R.string.sk_ui_section_flash),

    // Text — every kind of text that has no surface of its own
    TEXT_TERTIARY("sk_text_tertiary", SkThemeGroup.TEXT, R.string.sk_ui_text_tertiary),
    TEXT_HINT("sk_text_hint", SkThemeGroup.TEXT, R.string.sk_ui_text_hint),
    TEXT_DISABLED("sk_text_disabled", SkThemeGroup.TEXT, R.string.sk_ui_text_disabled),
    TEXT_SECONDARY_DISABLED("sk_text_secondary_disabled", SkThemeGroup.TEXT, R.string.sk_ui_text_secondary_disabled),
    HEADING("sk_heading", SkThemeGroup.TEXT, R.string.sk_ui_heading),
    // The dim gold of explanations and of the rule down their left edge.
    NOTE("sk_note", SkThemeGroup.TEXT, R.string.sk_ui_note),
    LINK("sk_link", SkThemeGroup.TEXT, R.string.sk_ui_link),
    TEXT_SELECTION("sk_text_selection", SkThemeGroup.TEXT, R.string.sk_ui_text_selection),
    ICON("sk_icon", SkThemeGroup.TEXT, R.string.sk_ui_icon),
    ICON_ACTIVE("sk_icon_active", SkThemeGroup.TEXT, R.string.sk_ui_icon_active),

    // Buttons — the pill
    PILL_FRAME("sk_pill_frame", SkThemeGroup.BUTTONS, R.string.sk_ui_pill_frame),
    PILL_TEXT("sk_pill_text", SkThemeGroup.BUTTONS, R.string.sk_ui_pill_text),
    PILL_GROUND("sk_pill_ground", SkThemeGroup.BUTTONS, R.string.sk_ui_pill_ground),
    // A button that deletes lends this to its frame and its label; so does a menu row.
    DANGER("sk_danger", SkThemeGroup.BUTTONS, R.string.sk_ui_danger),

    // Dialogs
    DIALOG_GROUND("sk_dialog_ground", SkThemeGroup.DIALOGS, R.string.sk_ui_dialog_ground),
    DIALOG_FRAME("sk_dialog_frame", SkThemeGroup.DIALOGS, R.string.sk_ui_dialog_frame),
    DIALOG_TITLE("sk_dialog_title", SkThemeGroup.DIALOGS, R.string.sk_ui_dialog_title),
    DIALOG_TEXT("sk_dialog_text", SkThemeGroup.DIALOGS, R.string.sk_ui_dialog_text),

    // Switches. Off is an opaque darker yellow, never a faded one.
    SWITCH_ON("sk_switch_on", SkThemeGroup.SWITCHES, R.string.sk_ui_switch_on),
    SWITCH_OFF("sk_switch_off", SkThemeGroup.SWITCHES, R.string.sk_ui_switch_off),

    // Selection marks: check boxes and radio buttons
    MARK_ON("sk_mark_on", SkThemeGroup.MARKS, R.string.sk_ui_mark_on),
    MARK_OFF("sk_mark_off", SkThemeGroup.MARKS, R.string.sk_ui_mark_off),

    // Menus. The icon of a row is coloured by what the row does.
    MENU_GROUND("sk_menu_ground", SkThemeGroup.MENUS, R.string.sk_ui_menu_ground),
    MENU_FRAME("sk_menu_frame", SkThemeGroup.MENUS, R.string.sk_ui_menu_frame),
    MENU_LABEL("sk_menu_label", SkThemeGroup.MENUS, R.string.sk_ui_menu_label),
    MENU_ROW_FRAME("sk_menu_row_frame", SkThemeGroup.MENUS, R.string.sk_ui_menu_row_frame),
    MENU_DIVIDER("sk_menu_divider", SkThemeGroup.MENUS, R.string.sk_ui_menu_divider),
    MENU_ICON_OPEN("sk_menu_icon_open", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_open),
    MENU_ICON_WRITE("sk_menu_icon_write", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_write),
    MENU_ICON_PERSON("sk_menu_icon_person", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_person),
    DIALOG_CAUTION("sk_dialog_caution", SkThemeGroup.DIALOGS, R.string.sk_ui_dialog_caution),
    MENU_ICON_SHARE("sk_menu_icon_share", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_share),
    MENU_ICON_VIEW("sk_menu_icon_view", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_view),
    MENU_ICON_BLOCK("sk_menu_icon_block", SkThemeGroup.MENUS, R.string.sk_ui_menu_icon_block),

    // Lists
    LIST_DIVIDER("sk_list_divider", SkThemeGroup.LISTS, R.string.sk_ui_list_divider),
    LIST_PRESSED("sk_list_pressed", SkThemeGroup.LISTS, R.string.sk_ui_list_pressed),
    LIST_SELECTED("sk_list_selected", SkThemeGroup.LISTS, R.string.sk_ui_list_selected),
    LIST_SELECTED_TEXT("sk_list_selected_text", SkThemeGroup.LISTS, R.string.sk_ui_list_selected_text),
    // The ring around a colour swatch: on the UI page, in the colour picker, in the sheets.
    SWATCH_FRAME("sk_swatch_frame", SkThemeGroup.LISTS, R.string.sk_ui_swatch_frame),

    // Text fields
    FIELD_TEXT("sk_field_text", SkThemeGroup.FIELDS, R.string.sk_ui_field_text),
    FIELD_FRAME("sk_field_frame", SkThemeGroup.FIELDS, R.string.sk_ui_field_frame),
    // The cursor and the handles of a selection (Android 10 and later; before it they follow
    // ICON_ACTIVE).
    FIELD_CURSOR("sk_field_cursor", SkThemeGroup.FIELDS, R.string.sk_ui_field_cursor),

    // Sliders, waiting rings and bars, the handle of a long list (SkWindowWatch, ThemedFastScroller,
    // ThemedSwipeRefreshLayout)
    SLIDER("sk_slider", SkThemeGroup.PROGRESS, R.string.sk_ui_slider),
    SLIDER_TRACK("sk_slider_track", SkThemeGroup.PROGRESS, R.string.sk_ui_slider_track),
    PROGRESS_RING("sk_progress_ring", SkThemeGroup.PROGRESS, R.string.sk_ui_progress_ring),
    REFRESH_GROUND("sk_refresh_ground", SkThemeGroup.PROGRESS, R.string.sk_ui_refresh_ground),
    SCROLL_HANDLE("sk_scroll_handle", SkThemeGroup.PROGRESS, R.string.sk_ui_scroll_handle),
    SCROLL_TRACK("sk_scroll_track", SkThemeGroup.PROGRESS, R.string.sk_ui_scroll_track),

    // System bars
    STATUS_BAR("sk_status_bar", SkThemeGroup.BARS, R.string.sk_ui_status_bar),
    NAVIGATION_BAR("sk_navigation_bar", SkThemeGroup.BARS, R.string.sk_ui_navigation_bar),
    NOTIFICATION_ACCENT("sk_notification_accent", SkThemeGroup.BARS, R.string.sk_ui_notification_accent),

    // Toasts and tooltips
    TOAST_GROUND("sk_toast_ground", SkThemeGroup.TOASTS, R.string.sk_ui_toast_ground),
    TOAST_FRAME("sk_toast_frame", SkThemeGroup.TOASTS, R.string.sk_ui_toast_frame),
    TOAST_TEXT("sk_toast_text", SkThemeGroup.TOASTS, R.string.sk_ui_toast_text),

    // Toolbar (app bar)
    TOOLBAR_BACKGROUND("sk_toolbar_background", SkThemeGroup.TOOLBAR, R.string.sk_ui_toolbar_background),
    TOOLBAR_TITLE("sk_toolbar_title", SkThemeGroup.TOOLBAR, R.string.sk_ui_toolbar_title, hasFont = true),
    TOOLBAR_SUBTITLE("sk_toolbar_subtitle", SkThemeGroup.TOOLBAR, R.string.sk_ui_toolbar_subtitle, hasFont = true),
    TOOLBAR_ICONS("sk_toolbar_icons", SkThemeGroup.TOOLBAR, R.string.sk_ui_toolbar_icons),

    // Breadcrumbs
    BREADCRUMB_SELECTED("sk_breadcrumb_selected", SkThemeGroup.BREADCRUMBS, R.string.sk_ui_breadcrumb_selected, hasFont = true),
    BREADCRUMB_UNSELECTED("sk_breadcrumb_unselected", SkThemeGroup.BREADCRUMBS, R.string.sk_ui_breadcrumb_unselected),
    BREADCRUMB_ARROWS("sk_breadcrumb_arrows", SkThemeGroup.BREADCRUMBS, R.string.sk_ui_breadcrumb_arrows),

    // File list
    FILE_NAME("sk_file_name", SkThemeGroup.FILE_LIST, R.string.sk_ui_file_name, hasFont = true),
    FILE_DESCRIPTION("sk_file_description", SkThemeGroup.FILE_LIST, R.string.sk_ui_file_description, hasFont = true),
    FILE_ICONS("sk_file_icons", SkThemeGroup.FILE_LIST, R.string.sk_ui_file_icons),
    GRID_TEXT("sk_grid_text", SkThemeGroup.FILE_LIST, R.string.sk_ui_grid_text, hasFont = true),
    // The small mark on a file's icon: a link, a broken link, an encrypted file.
    FILE_BADGE("sk_file_badge", SkThemeGroup.FILE_LIST, R.string.sk_ui_file_badge),
    GRID_OUTLINE("sk_grid_outline", SkThemeGroup.FILE_LIST, R.string.sk_ui_grid_outline),
    // What lies on the picture of a grid tile, see-through by default: the discs under the type
    // icon and ⋮, the band under the name, and the disc of the link badge.
    GRID_DISC("sk_grid_disc", SkThemeGroup.FILE_LIST, R.string.sk_ui_grid_disc),
    GRID_BAND("sk_grid_band", SkThemeGroup.FILE_LIST, R.string.sk_ui_grid_band),
    LINK_BADGE_DISC("sk_link_badge_disc", SkThemeGroup.FILE_LIST, R.string.sk_ui_link_badge_disc),
    LINK_BADGE("sk_link_badge", SkThemeGroup.FILE_LIST, R.string.sk_ui_link_badge),

    // Navigation drawer
    DRAWER_BACKGROUND("sk_drawer_background", SkThemeGroup.DRAWER, R.string.sk_ui_drawer_background),
    DRAWER_ITEM("sk_drawer_item", SkThemeGroup.DRAWER, R.string.sk_ui_drawer_item, hasFont = true),
    DRAWER_ICONS("sk_drawer_icons", SkThemeGroup.DRAWER, R.string.sk_ui_drawer_icons),

    // Tabs — the house tab bar (SkTabBar): directories, the properties dialog, disk usage
    TAB_BACKGROUND("sk_tab_background", SkThemeGroup.TABS, R.string.sk_ui_tab_background),
    TAB_SELECTED("sk_tab_selected", SkThemeGroup.TABS, R.string.sk_ui_tab_selected, hasFont = true),
    TAB_UNSELECTED("sk_tab_unselected", SkThemeGroup.TABS, R.string.sk_ui_tab_unselected),
    TAB_FRAME("sk_tab_frame", SkThemeGroup.TABS, R.string.sk_ui_tab_frame),
    TAB_BUTTONS("sk_tab_buttons", SkThemeGroup.TABS, R.string.sk_ui_tab_buttons),
    TAB_CLOSE("sk_tab_close", SkThemeGroup.TABS, R.string.sk_ui_tab_close),

    // Bottom bar (paste / pick bar)
    BOTTOM_BAR_BACKGROUND("sk_bottom_bar_background", SkThemeGroup.BOTTOM_BAR, R.string.sk_ui_bottom_bar_background),
    BOTTOM_BAR_TEXT("sk_bottom_bar_text", SkThemeGroup.BOTTOM_BAR, R.string.sk_ui_bottom_bar_text, hasFont = true),
    BOTTOM_BAR_ICONS("sk_bottom_bar_icons", SkThemeGroup.BOTTOM_BAR, R.string.sk_ui_bottom_bar_icons),

    // Speed dial (new file/directory button)
    FAB_BACKGROUND("sk_fab_background", SkThemeGroup.SPEED_DIAL, R.string.sk_ui_fab_background),
    FAB_ICON("sk_fab_icon", SkThemeGroup.SPEED_DIAL, R.string.sk_ui_fab_icon),

    // Audio mini-player
    AUDIO_PLAYER_BACKGROUND("sk_audio_player_background", SkThemeGroup.AUDIO_PLAYER, R.string.sk_ui_audio_player_background),
    AUDIO_PLAYER_TITLE("sk_audio_player_title", SkThemeGroup.AUDIO_PLAYER, R.string.sk_ui_audio_player_title, hasFont = true),
    AUDIO_PLAYER_TIME("sk_audio_player_time", SkThemeGroup.AUDIO_PLAYER, R.string.sk_ui_audio_player_time, hasFont = true),
    AUDIO_PLAYER_CONTROLS("sk_audio_player_controls", SkThemeGroup.AUDIO_PLAYER, R.string.sk_ui_audio_player_controls),

    // Extraction progress dialog
    EXTRACT_PROGRESS_BAR("sk_extract_progress_bar", SkThemeGroup.EXTRACT_PROGRESS, R.string.sk_ui_extract_progress_bar),
    EXTRACT_PROGRESS_TRACK("sk_extract_progress_track", SkThemeGroup.EXTRACT_PROGRESS, R.string.sk_ui_extract_progress_track),
    EXTRACT_PROGRESS_NAME("sk_extract_progress_name", SkThemeGroup.EXTRACT_PROGRESS, R.string.sk_ui_extract_progress_name, hasFont = true),
    EXTRACT_PROGRESS_INFO("sk_extract_progress_info", SkThemeGroup.EXTRACT_PROGRESS, R.string.sk_ui_extract_progress_info, hasFont = true),
    EXTRACT_PROGRESS_SPEED("sk_extract_progress_speed", SkThemeGroup.EXTRACT_PROGRESS, R.string.sk_ui_extract_progress_speed, hasFont = true),

    // Disk usage: the storage bar
    DISK_USED("sk_disk_used", SkThemeGroup.DISK_USAGE, R.string.sk_ui_disk_used),
    DISK_FREE("sk_disk_free", SkThemeGroup.DISK_USAGE, R.string.sk_ui_disk_free),
    DISK_LOW("sk_disk_low", SkThemeGroup.DISK_USAGE, R.string.sk_ui_disk_low),
    DISK_TEXT("sk_disk_text", SkThemeGroup.DISK_USAGE, R.string.sk_ui_disk_text),

    // The "Save file" dialog (SkSaveDialog)
    SAVE_SURROUND(
        "sk_save_surround", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_surround
    ),
    SAVE_GROUND(
        "sk_save_ground", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_ground
    ),
    SAVE_FRAME(
        "sk_save_frame", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_frame
    ),
    SAVE_TITLE(
        "sk_save_title", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_title
    ),
    SAVE_INFO(
        "sk_save_info", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_info
    ),
    SAVE_DIVIDER(
        "sk_save_divider", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_divider
    ),
    SAVE_BOX_FRAME(
        "sk_save_box_frame", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_box_frame
    ),
    SAVE_FILE_TEXT(
        "sk_save_file_text", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_file_text
    ),
    SAVE_LABEL(
        "sk_save_label", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_label
    ),
    SAVE_FIELD_TEXT(
        "sk_save_field_text", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_field_text, hasFont = true
    ),
    SAVE_FIELD_FRAME(
        "sk_save_field_frame", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_field_frame
    ),
    SAVE_ICON_SAVE(
        "sk_save_icon_save", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_icon_save
    ),
    SAVE_ICON_OPEN(
        "sk_save_icon_open", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_icon_open
    ),
    SAVE_MARK(
        "sk_save_mark", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_mark
    ),
    SAVE_ICON_DIRECTORY(
        "sk_save_icon_directory", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_icon_directory
    ),
    SAVE_ICON_NAME(
        "sk_save_icon_name", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_icon_name
    ),
    SAVE_TOOL(
        "sk_save_tool", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_tool
    ),
    SAVE_ROW_LINE(
        "sk_save_row_line", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_row_line
    ),
    SAVE_GRIP(
        "sk_save_grip", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_grip
    ),
    SAVE_SIGN_NAME(
        "sk_save_sign_name", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_sign_name
    ),
    SAVE_SIGN_REGEX(
        "sk_save_sign_regex", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_sign_regex
    ),
    SAVE_ICON_HELP(
        "sk_save_icon_help", SkThemeGroup.SAVE_DIALOG, R.string.sk_ui_save_icon_help
    ),

    // Clean old versions: the timeline dialog
    OLD_GOES("sk_old_goes", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_goes),
    OLD_STAYS("sk_old_stays", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_stays),
    OLD_VERSION("sk_old_version", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_version),
    OLD_DATE("sk_old_date", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_date),
    OLD_HASH("sk_old_hash", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_hash),
    OLD_BUILD("sk_old_build", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_build),
    OLD_TEXT("sk_old_text", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_text),
    OLD_CARD("sk_old_card", SkThemeGroup.OLD_VERSIONS, R.string.sk_ui_old_card),

    // Quick targets: the colour of each kind (a target may override it). Chosen with 白い熊 so
    // that the three stay apart also for eyes that merge green and orange.
    QUICK_SEND("sk_quick_send", SkThemeGroup.QUICK_TARGETS, R.string.sk_ui_quick_send),
    QUICK_COPY("sk_quick_copy", SkThemeGroup.QUICK_TARGETS, R.string.sk_ui_quick_copy),
    QUICK_MOVE("sk_quick_move", SkThemeGroup.QUICK_TARGETS, R.string.sk_ui_quick_move),

    // Image viewer: the line under its top bar, and the panel of a screenshot of 自由作業盤
    // (SkShotBar) — ground, frame, handle, divider, the texts, and one icon colour per kind
    // of line.
    SHOT_TOP_RULE("sk_shot_top_rule", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_top_rule),
    SHOT_GROUND("sk_shot_ground", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_ground),
    SHOT_FRAME("sk_shot_frame", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_frame),
    SHOT_HANDLE("sk_shot_handle", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_handle),
    SHOT_DIVIDER("sk_shot_divider", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_divider),
    SHOT_TITLE("sk_shot_title", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_title),
    SHOT_TEXT("sk_shot_text", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_text),
    SHOT_INFO("sk_shot_info", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_info),
    SHOT_ICON_APP("sk_shot_icon_app", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_icon_app),
    SHOT_ICON_LINK("sk_shot_icon_link", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_icon_link),
    SHOT_ICON_WORDS("sk_shot_icon_words", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_icon_words),
    SHOT_ICON_PLAYING(
        "sk_shot_icon_playing", SkThemeGroup.IMAGE_VIEWER, R.string.sk_ui_shot_icon_playing
    ),

    // Search: the chips under the field (SkSearchChips) — one colour per group, the frame
    // and text of a chip, its count — and the headings of the grouped results.
    SEARCH_KINDS("sk_search_kinds", SkThemeGroup.SEARCH, R.string.sk_ui_search_kinds),
    SEARCH_KIND_PICTURES(
        "sk_search_kind_pictures", SkThemeGroup.SEARCH, R.string.sk_search_kind_pictures
    ),
    SEARCH_KIND_VIDEOS("sk_search_kind_videos", SkThemeGroup.SEARCH, R.string.sk_search_kind_videos),
    SEARCH_KIND_AUDIO("sk_search_kind_audio", SkThemeGroup.SEARCH, R.string.sk_search_kind_audio),
    SEARCH_KIND_DOCUMENTS(
        "sk_search_kind_documents", SkThemeGroup.SEARCH, R.string.sk_search_kind_documents
    ),
    SEARCH_KIND_ARCHIVES(
        "sk_search_kind_archives", SkThemeGroup.SEARCH, R.string.sk_search_kind_archives
    ),
    SEARCH_KIND_APPS("sk_search_kind_apps", SkThemeGroup.SEARCH, R.string.sk_search_kind_apps),
    SEARCH_KIND_DIRECTORIES(
        "sk_search_kind_directories", SkThemeGroup.SEARCH, R.string.sk_search_kind_directories
    ),
    SEARCH_KIND_OTHER("sk_search_kind_other", SkThemeGroup.SEARCH, R.string.sk_search_kind_other),
    SEARCH_CODES("sk_search_codes", SkThemeGroup.SEARCH, R.string.sk_ui_search_codes),
    SEARCH_YEARS("sk_search_years", SkThemeGroup.SEARCH, R.string.sk_ui_search_years),
    SEARCH_TAGS("sk_search_tags", SkThemeGroup.SEARCH, R.string.sk_ui_search_tags),
    SEARCH_CHIP_TEXT("sk_search_chip_text", SkThemeGroup.SEARCH, R.string.sk_ui_search_chip_text),
    SEARCH_CHIP_FRAME(
        "sk_search_chip_frame", SkThemeGroup.SEARCH, R.string.sk_ui_search_chip_frame
    ),
    SEARCH_CHIP_COUNT(
        "sk_search_chip_count", SkThemeGroup.SEARCH, R.string.sk_ui_search_chip_count
    ),
    SEARCH_GROUP_TEXT(
        "sk_search_group_text", SkThemeGroup.SEARCH, R.string.sk_ui_search_group_text
    ),
    SEARCH_GROUP_ICON(
        "sk_search_group_icon", SkThemeGroup.SEARCH, R.string.sk_ui_search_group_icon
    ),

    // The filter head (SkFilterHead): the count, the fold button and the head's own pills,
    // the badge, the fold-under, its help line, the mark where a carried chip may land.
    FILTER_COUNT_FOUND(
        "sk_filter_count_found", SkThemeGroup.SEARCH, R.string.sk_ui_filter_count_found
    ),
    FILTER_COUNT_TOTAL(
        "sk_filter_count_total", SkThemeGroup.SEARCH, R.string.sk_ui_filter_count_total
    ),
    FILTER_BASE("sk_filter_base", SkThemeGroup.SEARCH, R.string.sk_ui_filter_base),
    FILTER_BADGE_GROUND(
        "sk_filter_badge_ground", SkThemeGroup.SEARCH, R.string.sk_ui_filter_badge_ground
    ),
    FILTER_BADGE_TEXT(
        "sk_filter_badge_text", SkThemeGroup.SEARCH, R.string.sk_ui_filter_badge_text
    ),
    FILTER_PANEL_FRAME(
        "sk_filter_panel_frame", SkThemeGroup.SEARCH, R.string.sk_ui_filter_panel_frame
    ),
    FILTER_PANEL_GROUND(
        "sk_filter_panel_ground", SkThemeGroup.SEARCH, R.string.sk_ui_filter_panel_ground
    ),
    FILTER_HELP("sk_filter_help", SkThemeGroup.SEARCH, R.string.sk_ui_filter_help),
    FILTER_DROP_MARK("sk_filter_drop_mark", SkThemeGroup.SEARCH, R.string.sk_ui_filter_drop_mark)
}

private fun Int.withAlphaFraction(fraction: Float): Int =
    ColorUtils.setAlphaComponent(this, (fraction * 255).toInt())

/** A disabled control shows its colour at 38 %. */
const val SK_DISABLED_FRACTION = 0.38f

fun skDisabled(color: Int): Int =
    ColorUtils.setAlphaComponent(color, (android.graphics.Color.alpha(color) * SK_DISABLED_FRACTION).toInt())

// An opaque colour the given share of the way from the background to the accent.
private fun skBlend(fraction: Float): Int = ColorUtils.blendARGB(
    skColor(SkThemeSlot.BACKGROUND), skColor(SkThemeSlot.ACCENT), fraction
) or 0xFF000000.toInt()

/**
 * What a row does — of a menu, a drawer, a list, the UI page. It decides the colour of the row's
 * icon, so a surface is read by colour before it is read by word.
 */
enum class SkIconRole(val slot: SkThemeSlot) {
    // opens, connects, loads, extracts
    OPEN(SkThemeSlot.MENU_ICON_OPEN),
    // writes, creates, renames, edits
    WRITE(SkThemeSlot.MENU_ICON_WRITE),
    // is about a person or an owner
    PERSON(SkThemeSlot.MENU_ICON_PERSON),
    // copies, shares, exports, sends
    SHARE(SkThemeSlot.MENU_ICON_SHARE),
    // views, sorts, selects, settings
    VIEW(SkThemeSlot.MENU_ICON_VIEW),
    // locks, hides, stops, cancels
    BLOCK(SkThemeSlot.MENU_ICON_BLOCK),
    // deletes, removes
    DELETE(SkThemeSlot.DANGER)
}

fun skColor(role: SkIconRole): Int = skColor(role.slot)

/** The effective color for a slot: the user's override if set, otherwise its inherited default. */
fun skColor(slot: SkThemeSlot): Int {
    val override = SkUi.getColorOverride(slot.key)
    return if (override != SkUi.UNSET) override else skDefault(slot)
}

private fun skDefault(slot: SkThemeSlot): Int = when (slot) {
    // Foundation — the 白い熊 palette
    SkThemeSlot.BACKGROUND -> SkUi.PALETTE_BLACK
    SkThemeSlot.ACCENT -> SkUi.PALETTE_YELLOW
    SkThemeSlot.TEXT -> SkUi.PALETTE_YELLOW
    SkThemeSlot.TEXT_SECONDARY -> skColor(SkThemeSlot.TEXT).withAlphaFraction(0.7f)

    // Section icons of the UI page
    SkThemeSlot.SECTION_BASE -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SECTION_CONTROLS -> SkUi.PALETTE_ICON_GREEN
    SkThemeSlot.SECTION_WORDS -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.SECTION_FRAME -> SkUi.PALETTE_ICON_BLUE
    SkThemeSlot.SECTION_REACH -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.SECTION_WARNING -> SkUi.PALETTE_RED
    SkThemeSlot.SECTION_FLASH -> SkUi.PALETTE_ICON_ROSE

    // Text
    SkThemeSlot.TEXT_TERTIARY -> skColor(SkThemeSlot.TEXT).withAlphaFraction(0.5f)
    SkThemeSlot.TEXT_HINT -> skColor(SkThemeSlot.TEXT).withAlphaFraction(0.5f)
    SkThemeSlot.TEXT_DISABLED -> skColor(SkThemeSlot.TEXT).withAlphaFraction(SK_DISABLED_FRACTION)
    SkThemeSlot.TEXT_SECONDARY_DISABLED -> skColor(SkThemeSlot.TEXT).withAlphaFraction(0.3f)
    SkThemeSlot.HEADING -> skColor(SkThemeSlot.ACCENT)
    // 78 % of the way from the background to the accent: #C8C800 on the default palette.
    SkThemeSlot.NOTE -> skBlend(0.785f)
    SkThemeSlot.LINK -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.TEXT_SELECTION -> skColor(SkThemeSlot.ACCENT).withAlphaFraction(0.35f)
    SkThemeSlot.ICON -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.ICON_ACTIVE -> skColor(SkThemeSlot.ACCENT)

    // Buttons
    SkThemeSlot.PILL_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.PILL_TEXT -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.PILL_GROUND -> SkUi.PALETTE_CLEAR
    SkThemeSlot.DANGER -> SkUi.PALETTE_RED

    // Dialogs
    SkThemeSlot.DIALOG_GROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.DIALOG_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.DIALOG_TITLE -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.DIALOG_TEXT -> skColor(SkThemeSlot.TEXT)

    // Switches. Off: 55 % of the way from the background to the accent, #8C8C00 by default.
    SkThemeSlot.SWITCH_ON -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SWITCH_OFF -> skBlend(0.55f)

    // Selection marks
    SkThemeSlot.MARK_ON -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.MARK_OFF -> skBlend(0.55f)

    // Menus. The divider: 70 % of the way from the background to the accent, #B3B300.
    SkThemeSlot.MENU_GROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.MENU_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.MENU_LABEL -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.MENU_ROW_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.MENU_DIVIDER -> skBlend(0.7f)
    SkThemeSlot.MENU_ICON_OPEN -> SkUi.PALETTE_ICON_GREEN
    SkThemeSlot.MENU_ICON_WRITE -> SkUi.PALETTE_ICON_BLUE
    SkThemeSlot.MENU_ICON_PERSON -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.MENU_ICON_SHARE -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.MENU_ICON_VIEW -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.MENU_ICON_BLOCK -> SkUi.PALETTE_ICON_ROSE

    // Lists
    SkThemeSlot.LIST_DIVIDER -> skColor(SkThemeSlot.ACCENT).withAlphaFraction(0.2f)
    SkThemeSlot.LIST_PRESSED -> skColor(SkThemeSlot.ACCENT).withAlphaFraction(0.3f)
    SkThemeSlot.LIST_SELECTED -> skBlend(0.25f)
    SkThemeSlot.LIST_SELECTED_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.SWATCH_FRAME -> skColor(SkThemeSlot.TEXT_TERTIARY)

    // Text fields
    SkThemeSlot.FIELD_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.FIELD_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.FIELD_CURSOR -> skColor(SkThemeSlot.ICON_ACTIVE)

    // Sliders and progress
    SkThemeSlot.SLIDER -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SLIDER_TRACK -> skBlend(0.55f)
    SkThemeSlot.PROGRESS_RING -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.REFRESH_GROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.SCROLL_HANDLE -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SCROLL_TRACK -> skColor(SkThemeSlot.ACCENT).withAlphaFraction(0.2f)

    // System bars
    SkThemeSlot.STATUS_BAR -> skColor(SkThemeSlot.TOOLBAR_BACKGROUND)
    SkThemeSlot.NAVIGATION_BAR -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.NOTIFICATION_ACCENT -> skColor(SkThemeSlot.ACCENT)

    // Toasts and tooltips
    SkThemeSlot.TOAST_GROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.TOAST_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.TOAST_TEXT -> skColor(SkThemeSlot.TEXT)

    // Toolbar
    SkThemeSlot.TOOLBAR_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.TOOLBAR_TITLE -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.TOOLBAR_SUBTITLE -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.TOOLBAR_ICONS -> skColor(SkThemeSlot.ACCENT)

    // Breadcrumbs
    SkThemeSlot.BREADCRUMB_SELECTED -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.BREADCRUMB_UNSELECTED -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.BREADCRUMB_ARROWS -> skColor(SkThemeSlot.TEXT_SECONDARY)

    // File list
    SkThemeSlot.FILE_NAME -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.FILE_DESCRIPTION -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.FILE_ICONS -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.GRID_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.FILE_BADGE -> skColor(SkThemeSlot.FILE_ICONS)
    SkThemeSlot.GRID_OUTLINE -> skColor(SkThemeSlot.LIST_DIVIDER)
    SkThemeSlot.GRID_DISC -> skColor(SkThemeSlot.BACKGROUND).withAlphaFraction(0.8f)
    SkThemeSlot.GRID_BAND -> skColor(SkThemeSlot.BACKGROUND).withAlphaFraction(0.667f)
    SkThemeSlot.LINK_BADGE_DISC -> skColor(SkThemeSlot.BACKGROUND).withAlphaFraction(0.8f)
    SkThemeSlot.LINK_BADGE -> skColor(SkThemeSlot.FILE_BADGE)

    // Navigation drawer
    SkThemeSlot.DRAWER_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.DRAWER_ITEM -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.DRAWER_ICONS -> skColor(SkThemeSlot.ACCENT)

    // Tab bar
    SkThemeSlot.TAB_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.TAB_SELECTED -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.TAB_UNSELECTED -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.TAB_FRAME -> skColor(SkThemeSlot.TAB_SELECTED)
    SkThemeSlot.TAB_BUTTONS -> skColor(SkThemeSlot.ACCENT)
    // The × of the tabs behind: #B3B300 on the default palette.
    SkThemeSlot.TAB_CLOSE -> skBlend(0.702f)

    // Bottom bar
    SkThemeSlot.BOTTOM_BAR_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.BOTTOM_BAR_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.BOTTOM_BAR_ICONS -> skColor(SkThemeSlot.ACCENT)

    // Speed dial: black button, yellow border and plus
    SkThemeSlot.FAB_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.FAB_ICON -> skColor(SkThemeSlot.ACCENT)

    // Audio mini-player
    SkThemeSlot.AUDIO_PLAYER_BACKGROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.AUDIO_PLAYER_TITLE -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.AUDIO_PLAYER_TIME -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.AUDIO_PLAYER_CONTROLS -> skColor(SkThemeSlot.ACCENT)

    // Extraction progress dialog: an accent bar on a track a quarter of the way from the
    // background to the bar.
    SkThemeSlot.EXTRACT_PROGRESS_BAR -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.EXTRACT_PROGRESS_TRACK -> ColorUtils.blendARGB(
        skColor(SkThemeSlot.BACKGROUND), skColor(SkThemeSlot.EXTRACT_PROGRESS_BAR), 0.25f
    ) or 0xFF000000.toInt()
    SkThemeSlot.EXTRACT_PROGRESS_NAME -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.EXTRACT_PROGRESS_INFO -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.EXTRACT_PROGRESS_SPEED -> skColor(SkThemeSlot.ACCENT)

    // Disk usage: the used part in the accent on a track a quarter of the way from the
    // background to it; red when less than a tenth is free.
    SkThemeSlot.DISK_USED -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.DISK_FREE -> ColorUtils.blendARGB(
        skColor(SkThemeSlot.BACKGROUND), skColor(SkThemeSlot.DISK_USED), 0.25f
    ) or 0xFF000000.toInt()
    SkThemeSlot.DISK_LOW -> SkUi.PALETTE_RED
    SkThemeSlot.DISK_TEXT -> skColor(SkThemeSlot.TEXT_SECONDARY)

    // The file dialog. Saving hands something over: orange; the directories, which hold
    // things, heavy blue; the name, which is words, light blue. The files that are there
    // already stand back in the dim yellow.
    SkThemeSlot.SAVE_SURROUND -> skColor(SkThemeSlot.BACKGROUND).withAlphaFraction(0.7f)
    SkThemeSlot.SAVE_GROUND -> skColor(SkThemeSlot.DIALOG_GROUND)
    SkThemeSlot.SAVE_FRAME -> skColor(SkThemeSlot.DIALOG_FRAME)
    SkThemeSlot.SAVE_TITLE -> skColor(SkThemeSlot.DIALOG_TITLE)
    SkThemeSlot.SAVE_INFO -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.SAVE_DIVIDER -> skBlend(0.7f)
    SkThemeSlot.SAVE_BOX_FRAME -> skBlend(0.7f)
    SkThemeSlot.SAVE_FILE_TEXT -> skBlend(0.55f)
    SkThemeSlot.SAVE_LABEL -> skColor(SkThemeSlot.DIALOG_TEXT)
    SkThemeSlot.SAVE_FIELD_TEXT -> skColor(SkThemeSlot.FIELD_TEXT)
    SkThemeSlot.SAVE_FIELD_FRAME -> skColor(SkThemeSlot.FIELD_FRAME)
    SkThemeSlot.SAVE_ICON_SAVE -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.SAVE_ICON_OPEN -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.SAVE_MARK -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SAVE_ICON_DIRECTORY -> SkUi.PALETTE_ICON_BLUE
    SkThemeSlot.SAVE_ICON_NAME -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.SAVE_TOOL -> skColor(SkThemeSlot.TOOLBAR_ICONS)
    SkThemeSlot.SAVE_ROW_LINE -> skBlend(0.3f)
    SkThemeSlot.SAVE_GRIP -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SAVE_SIGN_NAME -> SkUi.PALETTE_ICON_ROSE
    SkThemeSlot.SAVE_SIGN_REGEX -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.SAVE_ICON_HELP -> SkUi.PALETTE_ICON_BLUE

    // Clean old versions: red goes, green stays; the parts of a version each in their colour
    // (no magenta and no pale blue or green: 白い熊's colour rules of 2026-11-23).
    SkThemeSlot.OLD_GOES -> skColor(SkThemeSlot.DANGER)
    SkThemeSlot.OLD_STAYS -> SkUi.PALETTE_ICON_GREEN
    SkThemeSlot.OLD_VERSION -> SkUi.PALETTE_WHITE
    SkThemeSlot.OLD_DATE -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.OLD_HASH -> SkUi.PALETTE_GREY
    SkThemeSlot.OLD_BUILD -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.OLD_TEXT -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.OLD_CARD -> ColorUtils.blendARGB(
        skColor(SkThemeSlot.BACKGROUND), skColor(SkThemeSlot.ACCENT), 0.4f
    ) or 0xFF000000.toInt()

    // Quick targets: send blue, move the accent yellow (send and move are the main two),
    // copy a dim yellow (白い熊, 2026-12-25).
    SkThemeSlot.DIALOG_CAUTION -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.QUICK_SEND -> SkUi.PALETTE_SEND_BLUE
    SkThemeSlot.QUICK_COPY -> SkUi.PALETTE_DIM_YELLOW
    SkThemeSlot.QUICK_MOVE -> skColor(SkThemeSlot.ACCENT)

    // Image viewer. The panel wears the toolbar's ground and texts until it is given its
    // own; handle and divider are the darker accent (#B3B300 on the default palette). The
    // icons: app and title the accent, link or place green (connects), the words light
    // blue, playing heavy blue — the measures shared with 自由作業盤.
    SkThemeSlot.SHOT_TOP_RULE -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SHOT_GROUND -> skColor(SkThemeSlot.TOOLBAR_BACKGROUND)
    SkThemeSlot.SHOT_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SHOT_HANDLE -> skBlend(0.7f)
    SkThemeSlot.SHOT_DIVIDER -> skBlend(0.7f)
    SkThemeSlot.SHOT_TITLE -> skColor(SkThemeSlot.TOOLBAR_TITLE)
    SkThemeSlot.SHOT_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.SHOT_INFO -> skColor(SkThemeSlot.TOOLBAR_SUBTITLE)
    SkThemeSlot.SHOT_ICON_APP -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SHOT_ICON_LINK -> SkUi.PALETTE_ICON_GREEN
    SkThemeSlot.SHOT_ICON_WORDS -> SkUi.PALETTE_ICON_SKY
    // Heavy blue, not orange (白い熊, 2026-12-29): orange stood beside the green of the link.
    SkThemeSlot.SHOT_ICON_PLAYING -> SkUi.PALETTE_ICON_BLUE

    // Search. Kinds heavy blue (the boxes), codes the accent (the base of 白い熊's order),
    // years orange, tags light blue (words). No green beside the orange.
    SkThemeSlot.SEARCH_KINDS -> SkUi.PALETTE_ICON_BLUE
    SkThemeSlot.SEARCH_CODES -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SEARCH_YEARS -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.SEARCH_TAGS -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.SEARCH_CHIP_TEXT -> skColor(SkThemeSlot.TEXT)
    SkThemeSlot.SEARCH_CHIP_FRAME -> skBlend(0.7f)
    SkThemeSlot.SEARCH_CHIP_COUNT -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.SEARCH_GROUP_TEXT -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SEARCH_GROUP_ICON -> SkUi.PALETTE_ICON_BLUE
    // The kinds are the states of the share bar: eight that can be told apart, without
    // the heading's heavy blue and without a green beside the orange.
    SkThemeSlot.SEARCH_KIND_PICTURES -> SkUi.PALETTE_ICON_SKY
    SkThemeSlot.SEARCH_KIND_VIDEOS -> SkUi.PALETTE_ICON_ROSE
    SkThemeSlot.SEARCH_KIND_AUDIO -> SkUi.PALETTE_ICON_ORANGE
    SkThemeSlot.SEARCH_KIND_DOCUMENTS -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.SEARCH_KIND_ARCHIVES -> SkUi.PALETTE_DIM_YELLOW
    SkThemeSlot.SEARCH_KIND_APPS -> SkUi.PALETTE_RED
    SkThemeSlot.SEARCH_KIND_DIRECTORIES -> SkUi.PALETTE_WHITE
    SkThemeSlot.SEARCH_KIND_OTHER -> SkUi.PALETTE_GREY

    SkThemeSlot.FILTER_COUNT_FOUND -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.FILTER_COUNT_TOTAL -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.FILTER_BASE -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.FILTER_BADGE_GROUND -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.FILTER_BADGE_TEXT -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.FILTER_PANEL_FRAME -> skColor(SkThemeSlot.ACCENT)
    SkThemeSlot.FILTER_PANEL_GROUND -> skColor(SkThemeSlot.BACKGROUND)
    SkThemeSlot.FILTER_HELP -> skColor(SkThemeSlot.TEXT_SECONDARY)
    SkThemeSlot.FILTER_DROP_MARK -> skColor(SkThemeSlot.ACCENT)
}

fun setSkColor(slot: SkThemeSlot, color: Int) = SkUi.setColorOverride(slot.key, color)

/** Revert a slot to its default (palette for the foundation slots, inherited otherwise). */
fun resetSkColor(slot: SkThemeSlot) = SkUi.clearColorOverride(slot.key)

@Suppress("unused")
fun Context.skColorOf(slot: SkThemeSlot): Int = skColor(slot)
