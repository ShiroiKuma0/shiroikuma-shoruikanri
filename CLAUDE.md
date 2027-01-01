# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**白い熊 書類管理** — a personal fork of [Material Files](https://github.com/zhanghai/MaterialFiles)
(zhanghai/MaterialFiles), an open-source, Material Design Android file manager with proper
Linux-aware file handling (symlinks, permissions, SELinux contexts), archive support, and
FTP/SFTP/SMB/WebDAV clients. Written in Kotlin (with a backported Java NIO2 file API layer)
targeting Android API 23+.

This repository (`ShiroiKuma0/shiroikuma-shoruikanri`) is a fork. We track upstream
(`zhanghai/MaterialFiles`) and layer our own customizations on top of it.

## Fork Workflow — READ THIS FIRST

This is the most important section. The whole point of this repo is to maintain a small set of
customizations on top of upstream and rebuild as upstream moves.

**Sync, commit and release are the global skills “up”, “c”, “p”**, with this repository’s sheet
`~/.claude/skills/up/repos/shiroikuma-shoruikanri.md` (build command, version, extra steps on a
sync, what must survive one) and the rules `~/.claude/skills/up/RULES.md`.

### Git remotes & branches

- `origin` → `git@github.com:ShiroiKuma0/shiroikuma-shoruikanri` — our fork (push here).
- `upstream` → `https://github.com/zhanghai/MaterialFiles.git` — the original (fetch-only; its push
  address is `DISABLED`).
- **`master`** mirrors upstream's `master` (tracking `tip`). We do **not** develop on it.
- **`custom`** is our development branch. **All our work lives here.** This is the default working branch.

### Our customizations (what makes this a fork)

| What | Value | Where |
| --- | --- | --- |
| NONFREE strip | Firebase Analytics/Crashlytics removed (FOSS build) | `app/build.gradle`, `AppInitializers.kt`, `AboutFragment.kt`; `google-services.json` + `nonfree/` deleted |
| Installed app ID | `shiroikuma.shoruikanri` | `gradle.properties` → `APP_ID`, applied in `app/build.gradle` |
| Code namespace | `me.zhanghai.android.files` (unchanged from upstream) | `app/build.gradle` |
| App label | `白い熊 書類管理` everywhere | `sk_launcher_name` (manifest `android:label`) **and** `app_name` in `values/strings.xml` (locale overrides of `app_name` deleted — re-delete after upstream rebases) |
| Fork versioning | `BUILD_NUMBER` / `FORK_VERSION_CODE` + upstream-base pin | `gradle.properties` + fork lines after upstream's own in `app/build.gradle` |
| ABI | arm64-v8a only (`ndk.abiFilters`) | `app/build.gradle` |
| Signing | `shiroikuma-shoruikanri.jks` via the gitignored `keystore.properties` (read in `app/build.gradle`, overriding upstream's `signing.gradle`) | `~/.android-keystores/shiroikuma-shoruikanri.jks`, alias `shoruikanri` |
| UI default palette | black `#000000` + **pure yellow `#FFFF00`** (never material `#FFEB3B`) | `SkUi.PALETTE_BLACK` / `SkUi.PALETTE_YELLOW` + `sk_theme.xml` |

The app ID is deliberately changed so this fork installs **alongside** upstream without conflict.
The namespace stays `me.zhanghai.android.files` so `R`/`BuildConfig` and all source packages remain
unchanged — only the installed package id differs (the provider authorities follow the app ID
automatically via `resValue`/`buildConfigField` in `app/build.gradle`).

The NONFREE strip removes the `//#ifdef NONFREE`…`//#endif` blocks exactly like F-Droid's prebuild
does for upstream. It is also required: the google-services plugin refuses to build under our
changed application ID.

### Versioning & APK naming

- **Upstream tracking: `git`** — `custom` is rebased onto the tip of upstream's `master`, so the
  fork versionName pins the upstream base:
  `<upstream versionName>+<base commit date>.<HH-MM>.g<8-char base sha>+<NNN>` (UTC), e.g.
  `1.7.5+2026-10-15.07-33.g93c33396+022`. See the global **git-versioning** skill.
- Upstream's own `versionCode` / `versionName` lines in `defaultConfig` are left as upstream
  writes them; the fork's two lines right after them override both.
- `versionCode` = `FORK_VERSION_CODE` in `gradle.properties`: a plain number, one higher with
  every build, never reset and computed from nothing.
- `BUILD_NUMBER` (unpadded in `gradle.properties`, padded to three digits in the name) restarts
  at `0` on every new base.
- `buildApk` builds the signed release, copies it to
  `~/tmp/shiroikuma-shoruikanri_<version>_arm64-v8a.apk` (refusing to overwrite an existing file)
  and raises both numbers for the next build. Older builds keep their old names (`1.7.4+49` and
  before unpadded, `1.7.5+021` and before without a pin).
- Our changelog is `CHANGELOG-shiroikuma.md` (upstream has none).

### Building

Requires **JDK 17+** (AGP 9.1) and the **Android SDK**. On this machine the default `java` is JDK 11,
so builds run with JDK 21; the exact command is in the sheet. `< /dev/null` keeps upstream's
`signing.gradle` from waiting on a console prompt when `keystore.properties` is missing.
(`sdk.dir` lives in the gitignored `local.properties`.)

## Build Commands

```bash
./gradlew buildApk           # Our fork build: signed release APK → ~/tmp, raises BUILD_NUMBER + FORK_VERSION_CODE
./gradlew assembleRelease    # Build the release APK only (signed via keystore.properties)
./gradlew assembleDebug      # Build a debug APK
./gradlew lint               # Run Android lint checks
```

There are no product flavors and no unit/instrumented tests in this repository.

## Development Backlog

Nothing open. (Dual-pane mode was dropped by 白い熊 on 2026-11-14.)

### Done

- **"Save file" as a dialog** (2026-12-30, built as `1.7.5+055`; asked for by 白い熊 through the
  雷起動盤 chat). `ACTION_CREATE_DOCUMENT` only: `filelist/SkSaveDialog.kt` is the fragment's root
  view there and **stands around the ordinary file list** — head (what is saved, from which app),
  "Save in" with the list's toolbar, path box, storage bar, the list in a box headed by its count
  and "New directory", the name field (upstream's own `EditText`, moved), Cancel and Save.
  `FileListActivity` makes its window see-through (`setTranslucent`, Android 11+); the dialog
  takes all insets, the keyboard's included, and hands the list **insets of nothing, not consumed
  ones** (the bar layouts wait to be told). On a low screen or with the keyboard open the head
  and the storage bar step aside. Roles `SAVE_*` (UI page section "save_dialog"). What the
  caller gets back is upstream's `pickPaths`, unchanged. Since `+064`
  the same dialog serves **all of pick mode** (`SkSaveDialog` takes the `PickOptions.Mode`):
  opening a file (a tap marks, "Open" hands over, several where the caller allows it; marks do
  not follow into another directory) and choosing a directory ("Use this directory" takes the
  open one). It is the model for the sister apps, each of which has its own copy
  (black-yellow-theme skill, "File dialog"): tell the Claude Code chat when its form changes.

- **Dialogs live through a fold** (2026-12-31, built as `1.7.5+071`; `skui/SkFold.kt`, the header says
  how). The four activities with plain dialogs of ours name the fold in `configChanges`; with a
  dialog open they are not made anew until the last one closes, and the file dialog never is
  (`AppActivity.skRefitsInPlace`). `SkMaterialAlertDialogBuilder.show()` holds a dialog by itself;
  **one made with `create()` or another class calls `SkFold.hold`**, and what is chosen by the width
  goes into `SkFold.onRefit`. A new activity that shows plain dialogs needs the `configChanges` too.

- **The editor of a share pill** (2026-12-31, built as `1.7.5+067`; the form is the black-yellow-theme
  skill, "The editor of a share pill", and this is **the reference for Views** that the sister apps
  port). `skui/SkSharePill.kt` is how a pill looks (itself plus its edits, the small app icon),
  `skui/SkShareEditor.kt` the dialog, `SkShare.Edit` / `edits` the storage: only what differs, by the
  key of the pill, in `sk_share`, so it travels in the export. `SkShare.saveLink` writes link,
  order and edits at once, since another destination is another key, and refuses a key that is
  taken. A destination's picture and its protected mark come through `SkShareDestination.Picked`
  (picture checked and encoded anew). Quick targets keep their own editor and ignore
  the two extras of the contract.
  Since `+069` a pill can wear any app's icon (`SkAppPicker.kt`, the list of installed apps with
  search and 族) or a picture (`SkSharePicture.kt`: 96 × 96 px PNG in Base64, `Edit.picture`).
  `SkColorPickerDialog` has RGB sliders and a preview everywhere; `previewOf` draws what is
  coloured, without it a swatch shows. Since `+070` the quick targets take both too
  (`SkQuickTarget.picture`); the two pills are `SkOtherIcons.kt`, shared by both editors.

- **The file dialog's own list, tools and search** (2026-12-31, built as `1.7.5+066`; the form is
  the black-yellow-theme skill, "File dialog", and binds every sister app — **measures and words
  are changed there first**). In pick mode the fragment, its view model and its bars stay
  upstream's, but the list does not:
  - `filelist/SkFileDialogList.kt`: `SkFileDialogAdapter` (five looks, group headings of a
    search, marks), `SkFileDialogLines`, `SkFileDialogGrip`. `FileListAdapter` knows nothing of
    the dialog any more. There is no long-press menu on an entry.
  - `filelist/SkFileDialogPrefs.kt`: order and hidden files (one setting for all uses) and the look
    per use in the `sk_ui` preferences, so they travel in the export; the directories used last
    in `sk_file_dialog`, which does not.
  - `filelist/SkFileDialogSearch.kt`: the field, the pills, suggestions, and the contents of the
    info and the tag panel. By tags is searched whenever the query has a " -- "; only the regular
    expression is a switch. The plain rules of typing tags are `SkTagTyping` in `SkTagNames.kt`
    (checked on the PC). All tags under the searched directory are counted by `SkSearchSession`
    only when `FileListViewModel.skCountsAllTags` is set.
  - `SkSaveDialog.kt` draws menus, info and tag panel in its `overlay`, inside the panel, never as
    popups; `SkSaveDialog.Host` is what it asks of the fragment.
  - No options menu, no drawer; places come from `skStoragePlaces` / `skBookmarkPlaces`
    (`NavigationItems.kt`), a typed path through `SkGoToPathDialogFragment`.
  - Whether a file is replaced is looked up on the disk (`skSaveFile`), not in the list, which
    may hold what a search found.
  - The `FileListActivity` contracts take a `purpose`, shown under the title: give one at every new
    call.

- **Black-yellow, the rest of it** (2026-12-30, built as `1.7.5+053`–`+054`).
  - **The page's search** (`skui/SkPageSearch.kt`): the index is not written by hand. Every row
    builder of `SkUiActivity` first calls `named(...)`; at each `buildRows()` all sections, the
    folded ones too, run once with nothing drawn (`nameItems`), and what they name is the index.
    **A new row builder calls `named` first, returns when it is true, and marks its view with
    `isNamedRow()`**; section lambdas must not touch the disk while `namedItems` is set. Texts
    are `SkText`, readable in any language.
  - **"About this app"** (`addAboutRows`, key `about` among the open sections): not a section, no
    chip, not in the order.
  - **`skui/SkTabBar.kt`** is the one tab bar (it was `filelist/SkFolderTabBar`): directories,
    properties dialog, disk usage. What it can do depends on the callbacks given; without them a
    tap switches and nothing more.
  - **`skui/SkWindowWatch.kt`**: after each layout pass of a window (every `AppActivity`, every
    `SkMaterialAlertDialogBuilder` dialog, our sheets) hints go to `SkTooltip`, and text fields,
    sliders and progress views get their roles once. A view with colours of its own is left alone
    when its tint is set, or when it carries the tag `sk_watched`.
  - Rows of ours use `skRowBackground()`, `skSwatch()` and `applySkRowIcon()` from `SkPill.kt`.
  - The delete icon of a bar is red: `Menu.applySkDestructiveIcons()` (`SkUiTheming.kt`), called
    wherever a bar's menu is inflated or tinted; which item deletes is told by `SkMenuPills.ROWS`.
  - **`shiroikuma.action.SEND_TO_DESTINATION`** (`SkShareDestination.sendActivity`): a share
    target with a destination opens the other app's transfer dialog over ours when it has one.

- **The search that knows " -- " tags; "Tags…"; the tag report** (2026-12-29, built as
  `1.7.5+049`–`+050`; designed by 白い熊 in the 自由作業盤 chat). 白い熊 names files
  `Title (Author) -- [codes] (year) tags.ext`; everything after the LAST " -- " and before the
  extension is the tag part. `skui/SkTagNames.kt` is the whole of it in plain Kotlin — the
  rules of a name (`SkTags`, `SkTagName`, `SkYears`), the tag list (`SkTagList`, an Org file,
  `- 哲学 :: philosophy`), the query (`SkTagQuery`), counts and the report, the quotation
  marks (`SkQuotes`) — **check it on the PC** with a small harness, as [[epub-covers]]
  describes; it is a port of `ShotTags` / `ShotTag` / `ShotTagList` in 自由作業盤's
  `ShotNaming.kt`, and **the two must read names and the list alike**.
  - **Query**: `sumo -- [227] 2019 相撲`. Before " -- ": part of the name's part before its
    " -- ". After it: terms against the tags only — a whole tag or the head of a tag before
    "_"; all must fit, `-term` must not, `a|b` is either; a code is a whole tag (`[06]` is not
    `[06][277]`); a year finds every span that holds it (`(2020~2023)`, older
    `(2020-2023)`); a word goes through the tag list (`sumo` finds `相撲`); " -- " alone finds
    all that is tagged. No " -- ": the whole name, as before. Case and the marks above Latin
    letters are ignored, never those of Kana. The pill ".*" beside the field
    (`action_sk_search_regex`, its view set in `FileListFragment.setUpSkRegexPill`) reads the
    query as one regular expression; it is off at the start of every search.
  - **Walk once, filter many** (`filelist/SkSearchSession.kt`): one session per search of
    one directory, kept by `FileListSwitchMapLiveData`; it walks the tree once through
    `Path.search("")`, keeps a name and the number of its directory per file (no index file,
    白い熊: no), and filters in memory on its own thread; `SearchFileListLiveData` only asks
    it. `SearchState` carries the regex flag and the chips.
  - **Filters in the house look** (since `+050`, 白い熊: "Build"; in the app bar under the
    toolbar). `skui/SkFilterHead.kt` is the look itself, for any screen — a Kotlin port of
    `filterlook/` in 白い熊 応用管理, **keep the two alike**: the share bar (`SkShareBar`),
    the row (count "187 / 412", what is on as tokens with ✕, the pins while nothing is on,
    "✕ All" from two on, the fold button with its badge), the fold-under (one line per
    group, "All" / "Less", "Clear"; stays open until folded), dragging (a chip within its
    group, up into the row = pinned, a line by its heading; a tick when it starts), held
    and let go = what it does. The screen owns what is on (`SkFilterModel`,
    `SkFilterHead.Listener`); the head owns order, pins, open state and the measures
    (`SkFilterPrefs`, keys `filter.<screen>.…` and `filter_m_…` in the `sk_ui` preferences,
    so they travel in the export; "Reset filter order" in Maintenance).
    `skui/SkSearchFilters.kt` builds the search's model: **the kinds are the exclusive
    states** (share bar, first line; counted before a kind narrows), then codes, years,
    tags with "Untagged" — what was found, the 80 most used; their order is not 白い熊's to
    set (`movable = false`), but each can be pinned, and a chip that is on or pinned is
    always in the model, also with a count of 0. Not there: the count inside the search
    field (the field is upstream's toolbar `SearchView`; the count stands at the left of
    the row), 族, "Sort by" (the sort is the directory's, in the menu).
  - **Results grouped by directory** (`FileListAdapter.skGrouped`): a heading is an item of
    the list — a `FileItem` of the media type `sk/search-group` lying "in" its directory
    under a name no file has — with its own view type, a whole row in the grid
    (`spanSizeLookup`), not selectable; a tap opens the directory.
  - **"Tags…"** (`skui/SkTagDialogs.kt`, on one file and on a selection): chips of the tag
    list, chosen first; a broken frame = some of the files have it. Only the tag part is
    written, in the written order; a file whose tags do not change is not touched; **a name
    that exists is never overwritten**. A new tag is offered for the list, which is written
    only on "Add" (`SkTagStore.add`, through a `.part` file). The list's path is
    `tag_list_path` in the `sk_ui` preferences — chosen in our own file picker (UI page
    section "search"; 白い熊: a file selector, never a field to type in) or by "Use as tag
    list" in the menu of an Org file.
  - **"Tags of this directory"** (⋮, `SkTagReportDialog`): every tag with its count, tags
    used once, tags the list does not have, names not in NFC.
  - Roles `SEARCH_*` and `FILTER_*` (group `SEARCH`). The kinds' heading heavy blue, codes
    accent, years orange, tags light blue; each kind its own colour (`SEARCH_KIND_*`) — no
    green beside the orange.

- **Screenshots of 自由作業盤: the link and the text they carry** (2026-12-27, built as
  `1.7.5+042`–`+051`). 自由作業盤 writes each screenshot as a WebP (chunks VP8X, VP8, EXIF, `XMP `) with
  an XMP packet in the namespace `http://shiroikuma/ns/shot/1.0/`; `sk:version` marks one of
  ours. A scrollshot longer than WebP's 16383 px stays a JPEG with the same packet in an APP1
  segment (JPEG since `+043`).
  `skui/SkShotFormat.kt` is the format in plain Kotlin — `SkShotWebp` (walks the RIFF
  chunks; `strip` drops EXIF and XMP byte for byte), `SkShotJpeg` (walks the segments; `strip`
  drops every APP1 and keeps the rest, APP2 included), `SkShotXmp` (pull parser; a property may
  be an attribute or an element with text or `rdf:li`), `SkShotName` — **check it on the PC**
  with kxml2 and webpmux-made files, as [[epub-covers]] describes. `skui/SkShots.kt`: `read`
  (WebP and JPEG by our own walkers, PNG through `ExifInterface.TAG_XMP`), `open` (VIEW with
  `setPackage(sk:openWith)`; what a picture carries is untrusted text, so
  **`SkShots.linkUri` is the one gate**: `http`, `https`, `shiroikuma-shosekietsuran` and
  `geo:` open as they are; `file`, `content`, `javascript`, `intent`, `data`, `android-app`
  never; any other scheme — an app's own link, `sk:kind` `entry` / `video` / `conversation`,
  since `+049` — only together with `sk:openWith`, and then to that app alone, with a message
  when it is not installed), and `SkShotShare.prepare`, through which **every
  share route goes** (`FileListFragment.shareFiles`, the viewer, quick targets, disk usage): a
  screenshot of ours leaves as a clean temporary copy in `cacheDir/sk_share/`, named by its
  stamp alone (白い熊's decision); copy, move and rename keep the data, and Termux scripts get
  the real file. `viewer/image/SkShotBar.kt` is the viewer's bottom bar (app, title,
  highlights, pills "Open link" and "Text"), hiding with the toolbar. Since `+047` it is a
  **pull-up panel** (白い熊: the bars ran into dark pictures, and "more eye-candy"): a 3 dp
  frame along the top that turns down in 22 dp corners and runs down both sides, a 44 × 4 dp
  handle 8 dp under it (an ornament), every line with an icon in one column coloured by what
  the line is (app and title accent, link or place green, words light blue, playing heavy
  blue since `+051` — 白い熊: no orange beside the green),
  a 1 dp divider, and pills that stay outlined with a coloured icon; the toolbar got a 3 dp
  line under it (`skTopRule`). **These measures are shared with 自由作業盤's highlight
  window — change them in both.** All colours are the roles `SHOT_*` (group `IMAGE_VIEWER`,
  UI page section "image_viewer");
  while the bars are hidden a picture with a link keeps one small "Open link" pill in the
  bottom corner (`skShotLinkHolder`, since `+043` — 白い熊 looked at a picture in full screen
  and found nothing to tap).
  **The viewer keeps its own bar state** (`ImageViewerFragment.setChromeVisible`, since
  `+044`): `SystemUiHelper` only switches the system's bars, and its listener is not used —
  on 白い熊's phone the toolbar was gone from the moment a picture opened and a tap did nothing,
  as happens when the system reports "hidden" although the bars were asked for. Never drive
  our own views from that listener again.
  `skui/SkShotBadge.kt` (since `+044`): a chain-link badge on the top corner of the thumbnail
  in list and grid for a picture with a link — read on two background threads, remembered by
  path + size + modification time in memory, local files only; it only marks.
  "Open link" in the item menu (`action_sk_open_link`, read as the menu opens, local files
  only) and rows in the properties dialog's image tab. Since `+045`: a picture of ours
  **without** a link offers "Open <app>" in the same two places (`SkShots.appToOpen` /
  `openApp`: the launcher activity of `sk:appPackage`, only when installed, never for this app
  itself; the badge and the full-screen pill stay for links only); `geo:` joins the allowed
  schemes; `sk:playing` (one line of JSON) shows as "title — artist, 12:34" in the bar and
  the properties (`SkShots.playingLine`). Since `+048`: `sk:highlightParagraphs` (an rdf:Seq
  in step with `sk:highlights`, written by 自由作業盤 from 1.7.3+000, which no longer writes
  `sk:text`) — the reader keeps the empty entries of a list so that the two stay in step, and
  the dialog of all highlights shows each paragraph under its passage. "Text" has always
  shown only where `sk:text` is there. Since `+049` (自由作業盤 1.8.0+000): `sk:note` (a row,
  a dialog with Copy), `sk:highlightKinds` (`quote` / `lookup`, in step: quotes and looked-up
  words are shown apart), `sk:bookHighlights` (read, not shown), `sk:from` (JSON; the pill
  "Open source", through the same gate; a dictionary gives the sentence and the title
  without a link, which since `+051` stand as a row of their own, with no pill),
  `sk:language`, `sk:reading`; **"Copy quote"** (panel
  pill, item menu, properties): the quotes in the marks of their language, then
  "— title, author" (`SkQuotes.format`). A file another app picks through our picker is
  handed over as it is, with its data — 白い熊's decision (2026-12-29: "2.4.1."); only "Share"
  cleans. Do not propose cleaning the picker again.

- **Grid names on their own line** (2026-12-25, built as `1.7.5+040`–`+041`). `skui/SkGridName.kt`:
  in the grid the type icon and ⋮ move onto the image's bottom corners on dark discs (in
  overlay mode just above the dark band the name lies on), and the name gets the tile's full
  width — one line, shrunk to fit down to 70 % of the configured size, then cut in the middle. Wired in
  `FileListAdapter` (`prepare` at creation, `resetSize` / `place` / `fit` at bind).

- **Quick targets** (2026-12-25, released in `1.7.5+038`). `skui/SkQuickTargets.kt` (model,
  the `sk_quick_targets` preferences: a library of targets plus one id list per place —
  `SkQuickPlace.MENU` / `BAR` — and running them: share to one component, Termux, copy, move
  with Undo through `FileJob.skBeforeRun` / `skAfterSuccess`), `SkQuickViews.kt` (badged icon,
  pills, `SkQuickGrid`, `SkQuickBar`, and `SkQuickMenuBlock` — the menu item
  `action_sk_quick_block` at the top of `file_item.xml`, whose row `SkPillMenuItemView` swaps
  for two columns of pills; the binding is set by `FileListAdapter.showPopupMenu`),
  `SkQuickTargetEditor.kt`, `SkQuickArrange.kt`. Kind colours are the roles `QUICK_SEND` /
  `QUICK_COPY` / `QUICK_MOVE` (blue, dim yellow `#8C8C00`, accent yellow since `+040` — send
  and move are the main two; 白い熊 cannot tell green from orange, so avoid green/orange/red
  pairs). The bar sits in `file_list_fragment_app_bar_include.xml`
  under the toolbar, bound by `FileListFragment.updateSkQuickBar`. Pills are reordered by dragging
  (`SkPillDrag`: long press lifts, a still long press opens the target's menu), released in
  `1.7.5+038` together with "long press selects" (`FileListAdapter`) and the progress dialog
  stepping aside while a job asks (`SkExtractProgress.Session.beginUserQuestion` from
  `FileJobs.kt`'s conflict / error / user-action dialogs).
  Since `+056` the bar takes **as many lines as its pills need**, up to a number set on the UI
  page (default 3; beyond it the lines scroll sideways together — `SkQuickLines`), and the size
  of text with icon and the inner padding of every quick pill (bar, menu, arranging) are set
  there in percent, both 90 by default (`SkQuickTargets.barLines` / `textPercent` /
  `paddingPercent`). Since `+057` the bar has no "+" pill: "Add new…" is in the long-press menu
  of every pill, and only an empty bar shows the dashed "add" pill.
  Since `+052` a share target can carry **a destination inside the app**
  (`skui/SkShareDestination.kt`, a contract with 白い熊 魔法絨毯, open to any sister app): the
  app's exported picker for `shiroikuma.action.PICK_SHARE_DESTINATION` gives an opaque string
  and a label, the target keeps both, and the share intent hands the string back in
  `shiroikuma.extra.SHARE_DESTINATION`. Never read or change that string. The editor's row
  shows only for an app that has the picker; choosing another app clears the destination.

- **Disk usage** (2026-12-15, built as `1.7.5+028`–`+031`).
  `diskusage/`: `SkStorageBarView` (the used/total bar in the drawer under each local storage
  and under the file list's path row; `SkStorageSpace.of` uses the drawer's own `JavaFile`
  numbers); `SkDiskUsageTree.kt` (the node tree and `SkDuScanner`, plain Kotlin behind the
  `SkDuFileSystem` interface — **check it on the PC against `du`** with a java.io harness:
  allocated = blocks × 512, apparent leaves out directories' own length as modern `du` does,
  hard links once, symlinks not followed, other volumes not entered); `SkDiskUsageStore`
  (`SkDuLinuxFileSystem` over `Syscall.opendir/readdir/lstat`, the scans per root in the
  process scope, saved to `filesDir/sk_disk_usage/` — never the cache, which Android empties
  when storage is low; `warmUp` reads every saved scan at start, `rootFor`, `directorySize`);
  `SkDiskUsageActivity` (views Directories / Largest files / By type / Old and big, selection,
  delete through `FileJobService.delete` with the tree corrected by `SkDuNode.detach`, result =
  a path the file list opens in a new tab via `SkDiskUsageActivity.Contract`). Entry points:
  drawer item `SkDiskUsageItem`, ⋮ `action_sk_disk_usage`, a tap on the storage bar — all
  through `openSkDiskUsage` on the navigation listeners. Roles `DISK_*` (UI page section
  "disk_usage"). The file list shows and sorts directories by a scan's size (`FileItem.skSize`
  in `FileSortOptions.kt`). Settings in the `sk_ui` preferences (`disk_usage_*`).

- **Installed apps as a directory** (2026-12-12, shipped in `1.7.5+025`). `provider/apps/`: a
  read-only provider, scheme `apps`, whose root lists one file per installed app; "アプリ" in the
  drawer (`AppsItem` in `NavigationItems.kt`) opens it. Reading a file gives the app's APK, or
  for an app with split APKs an `.apks` (a ZIP storing base and splits) laid out on the fly by
  `ApksImage.java` — segments of in-memory headers and the APK files, so the size is known
  without reading and any position can be read (stream for the copy job, byte channel for the
  file provider and the archive provider). `ApksImage` is plain Java on purpose: compile it with
  `javac` on the PC and check its output with `unzip -t`; ZIP64 was checked with sparse files
  over 4 GB. Names come from `AppsCatalog` (`<label>_<version>.apk` / `.apks`, the package name
  added when two apps collide; worked out over all apps so the "show system apps" switch never
  changes a name). The switch is `apps_show_system` in the `sk_ui` preferences, a menu item
  shown only in that list. A tap opens the system's app-info screen (`openFile`, before the APK
  route). Apps paths count as local (`isLocalPath`), so their icons load; the icon is asked for
  by package name in `PathAttributesFetcher`.

- **Multi-volume RAR** (2026-12-06, shipped in `1.7.5+020`).
  `provider/archive/archiver/SkRarVolumes.kt`: `ArchiveReader.openArchive` asks `SkRarVolumes.of`
  for the volumes of the file (`name.partN.rar`, or `name.rar` + `name.r00` …; only when the RAR
  header carries the volume flag) and hands libarchive one channel over all of them — which is
  all libarchive's own `archive_read_open_filenames` does. **Each volume but the last is cut at
  its end-of-archive header** (`volumeEnd`, RAR 4 and RAR 5): uploaders pad volumes behind it,
  and libarchive takes the padding for a broken header ("Bad RAR file"). The channel an
  extraction opens records the volume it reads (`readingVolume`), which the progress dialog shows
  in its source line. Testable on the PC without the data: sparse files of the true sizes around
  the first and last kilobyte of each volume, listed through the desktop `libarchive.so` with
  `ctypes`.

- **Share dialog redrawn like the open-with dialog** (2026-11-27, shipped in `1.7.5+017`).
  `skui/SkShareDialog.kt`: the title with the share icon, then every target — apps, Termux script
  targets, "AutoShare command…", "Add Termux script…" — as an outlined pill with its own icon, in
  a `GridLayoutManager` of two columns from 600 dp of screen width and one below that (the same
  threshold as `SkOpenWithDialog`). A row that opens a further dialog or chooser sets
  `Entry.opens` and shows the ›; a glyph icon is tinted through `Entry.iconTint`, an app's own
  icon is not. All labels use `MENU_LABEL`. Drag-to-sort stays (sideways too in two columns; the
  dragged pill wears the thick frame), and a long-press without moving opens the row menu. There
  is no "always use" switch: sharing has no default. The pill is built in the adapter, not with
  `SkOpenWithDialog.pill`, because the rows are recycled.

- **App language, section-icon colours, open-with dialog and its default** (2026-11-27, shipped in
  `1.7.5+016`; `+015` is the same without the flags).
  - **App language** is the first section of the UI page: `skui/SkLanguage.kt`. The offered
    languages are the hand-written `res/xml/sk_locales_config.xml` (`generateLocaleConfig` is
    off; the manifest points at the file), so upstream's picker in Settings and the system's
    screen show the same short list: Japanese, English, then every language upstream translates
    to four fifths or more, one row per language. **Measure again after an upstream rebase**; a
    new country needs its flag (`tools/sk_flags.py`, into `res/drawable-nodpi/`). The flags are
    looked up by name, so `res/raw/sk_keep.xml` keeps them from the resource shrinker. The tag is
    `app_language` in the `sk_ui` preferences, re-asserted at start (`initializeSkLanguage`);
    upstream's `LocalePreference` writes the same value (one fork line there).
  - **Section icons** take one of seven colours by what the section is (`SkThemeSlot.SECTION_*`);
    heading and chip draw the same icon. The sections are built in their default order, in which
    no two neighbours share a colour — keep that when adding a section.
  - **Open-with**: `SkOpenWithDialog` — the "always use" switch on top, the default first as a
    thick pill, apps in two columns from 600 dp of screen width. A plain tap never shows the
    system chooser: `SkOpenWithDialog.wouldAskSystem` sends it to our dialog, because the
    system's own "always" is dropped whenever the set of candidate apps changes (that, not our
    dialog, lost 白い熊's mpv default for MKV).
  - Every fork string has its Japanese; compare the key sets of `strings.xml` and
    `sk_strings.xml` against `values-ja` before calling a build done.

- **Black-yellow theme, applied fully** (2026-11-22, shipped in `1.7.5+014`), the **mixed way**
  (白い熊's decision: the fork follows upstream's releases, so upstream's layouts are not edited
  for colour). `ThemeOverlay.Sk` (`sk_theme.xml`) holds no colour: every colour attribute points at
  a role colour `@color/sk_role_*` (`sk_roles.xml`, default `values/` only — never add a qualified
  copy, it would beat the loader), and `skui/SkPalette.kt` lays the stored roles over them with a
  `ResourcesLoader` (Android 11+; `com/google/android/material/color/SkColorLoaderBridge.java` is
  the one class in Material's package that reaches its loader creator). The values written in
  `sk_roles.xml` are each role's computed default, shown on Android 6–10 — change a default in
  `SkThemeSlot.skDefault()` and there together. The role table is `skui/SkThemeSlot.kt`; a new
  coloured thing gets a role there and a swatch row in its section of `SkUiActivity`.
  `skui/SkViewInflater.kt` (the theme's `viewInflaterClass`) turns every inflated button into a
  pill, every switch into `SkSwitch`, and tints check boxes / radio buttons as selection marks
  (they stay marks; glyph-only buttons stay glyphs — 白い熊, 2026-11-22). Menus:
  `SkPillMenuItemView` through the app's copies of AppCompat's two `abc_*_menu_item_layout.xml`
  (**diff them against the library after an AppCompat upgrade**), `SkMenuPills.ROWS` (item id →
  icon, role, ›; add a line for every new menu item), `SkPopupMenu` (shifts up instead of
  scrolling; use it for every new popup). Dialog action lists: `showActions` /
  `createWithActions` (`SkActionList.kt`); a deleting dialog:
  `SkMaterialAlertDialogBuilder(destructive = true)`. The UI page is a folding accordion with a
  draggable chip index (`SkSectionIndex.kt`; order and fold state in the `sk_ui` preferences).
  `AppActivity` gives translucent dialog-host windows their clear ground back, which the overlay
  would otherwise paint black.

- **File job progress dialog, one-pass extraction, pack mode** (2026-11-22, shipped in
  `1.7.5+014`). `filejob/SkExtractProgress.kt` is a session shared by a job and
  `SkExtractProgressDialogFragment` (hosted by the translucent `SkExtractProgressActivity`), for
  extraction, copy, move and archive creation: progress bar (two with several files — the file
  and the total), sizes, speed, time left, Cancel and Hide; the job's notification reopens it; it
  appears only when the job lasts over 0.4 s and closes by itself. The name of the produced item
  is editable from the start and applied by the job once the item is complete — only to an item
  the job wrote itself (`TransferInfo.skLastTarget`). Extraction reads the archive **once**:
  `ArchiveReader.beginExtraction` keeps it open and `CopyFileJob.skExtractDeferred` asks for the
  files in archive order (stock code re-read the archive from its start for every entry). Packing
  is a pending mode like cut / copy (`PasteState.archive`): the pack icon on the selection bar,
  then "Pack here" in the target directory opens the name dialog. RAR cannot be written (no
  open RAR compressor exists); 白い熊 declined an "Open" pill on the finished dialog.

- **XAPK support** (2026-08-04, shipped in `1.7.4+053`). XAPK bundles (a ZIP holding a base APK,
  split APKs and OBBs) get their own fork media type `application/x-xapk` — minted in
  `MimeTypeConversionExtensions.kt` because the extension is unregistered and would otherwise fall
  through to `application/octet-stream`. Three consequences hang off it: `coil/XapkIconFetcher.kt`
  pulls the bundle's root `icon.png` for the list icon (via `ArchiveReader.readEntryBytes`, a fork
  helper that grabs one entry in a single pass and refuses anything over 4 MB), the type joins
  `supportedArchiveMimeTypes` so bundles browse and extract like ZIPs, and `openXapk()` in
  `FileListFragment` consults `SkOpenWith.getDefault` **before** the `isListable` branch so a
  remembered split-APK installer still opens in one tap. `PackageManager` cannot parse an XAPK, so
  the APK path (`AppIconFetcher` + install intent) must not be reused for it; the intent type is
  aliased to `*/*` in `mimeTypeToIntentMimeTypeMap`, since no installer declares a filter for our
  invented media type and the open-with list would otherwise come up empty.

- **Tabs** (2026-06-12, commit `48b77f94`, shipped in `1.7.4+2`). `FileListActivity` is the tab
  host: a tab strip (since `+053` `skui/SkTabBar`, drawn by the attached fragment) over a
  fragment container, one **full `FileListFragment` per tab** switched via `FragmentManager`
  attach/detach (tags `tab_<id>`). The strip only shows with ≥ 2 tabs; pick mode stays single-tab.
  Tab state (id + last path) lives in the activity instance state; each fragment also saves its
  last visited path and prefers it over the args path when recreating the trail, so tabs restore
  their location after process death. "Open in new tab" is in the file context menu, "New tab" in
  the overflow; back closes the tab (when > 1) once the tab no longer handles it. Fork resources
  are `sk_`-prefixed in new files. Notes:
  - `PasteState` needed **no hoisting** — upstream already keeps `_pasteStateLiveData` in a
    `companion object` (`FileListViewModel.kt`), i.e. process-wide; cross-tab paste works
    as-is.
  - `FileListFragment.onActivityCreated` re-runs with a null `savedInstanceState` on every
    re-attach — it must look up child fragments instead of recreating them (fixed for
    `NavigationFragment`); any future per-tab child fragments need the same care.
  - **Never read `viewModel.viewType` (or any `MediatorLiveData` `valueCompat`) before the view
    lifecycle is STARTED.** The mediator only computes its value once active, so it is still null
    during `onActivityCreated` (e.g. a tab `commitNow`) and in early menu-prepare after a restore —
    this crashed every new-tab "+" for tabs following the global view (fixed in `1.7.4+14`:
    `effectiveViewType` falls back to `Settings.FILE_LIST_VIEW_TYPE.valueCompat` until
    `onViewTypeChanged` re-applies the real value).

- **Audio mini-player** (2026-06-28, shipped in `1.7.4+41`). A floating mini-player for audio
  files (voice recordings, m4a), in `viewer/audio/`: `AudioPlayerDialogFragment` (a non-modal
  bottom `DialogFragment` — a small rounded box over the file list with `FLAG_NOT_TOUCH_MODAL` and
  no dim, so the list stays visible and usable behind it) + `AudioPlayerViewModel` (owns the
  `MediaPlayer`, so playback survives rotation; source is
  `MediaPlayer.setDataSource(application, path.fileProviderUri)`, which works for any provider
  path — local fd / remote proxy fd). Hosted on the activity `FragmentManager` via
  `show(path, fragment)` with a fixed tag (one instance at a time, floats over the list across tab
  switches). Routed from `FileListFragment.openFile` → `openAudio` when `mimeType.isAudio`,
  honoring a remembered `SkOpenWith` default first (so long-press → "Open with" → external still
  works and can be set default). Themeable from the 白い熊 UI page via the `AUDIO_PLAYER` slot
  group (background, title, time, controls; title/time carry font family/weight/size), applied in
  `applySkUi()`. Not yet: prev/next within the directory, background-playback notification /
  foreground service, playback speed.

## Architecture (orientation)

- `filelist/` — the main file-list UI (`FileListActivity`/`FileListFragment`/`FileListViewModel`,
  breadcrumbs, sorting, paste state). The tabs work happens here.
- `provider/` — the NIO2 filesystem providers (local/root, archive, FTP, SFTP, SMB, WebDAV, content).
- `filejob/` — long-running file operations (copy/move/delete…) as foreground services.
- `fileproperties/`, `fileaction/`, `viewer/` — properties dialogs, actions, image/text viewers.
- `ftpserver/` — the built-in FTP server.
- `navigation/` — the navigation drawer model (roots, bookmarks, storages).
- `settings/`, `theme/`, `colorpicker/` — preferences and theming.
- `app/` — `Application` subclass and initializers.

## Commit convention — no Claude attribution

Do **not** add any `Co-Authored-By: Claude …` trailer — nor a "🤖 Generated with Claude Code" /
Anthropic-attribution line — to commit messages or PR bodies in this repo. 白い熊 does not want
Claude attribution in the history; this **overrides** the harness's default to append such a
trailer. End commit messages at the last line of the body. (The global rule lives in
`~/.claude/CLAUDE.md`.)
