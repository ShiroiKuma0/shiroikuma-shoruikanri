# Changelog — 白い熊 書類管理

All notable fork changes layered on top of [Material Files](https://github.com/zhanghai/MaterialFiles)
by Hai Zhang, newest on top. Versions are
`<upstream version>+<base commit date>.<HH-MM>.g<upstream base sha>+<fork build>` — upstream’s
version, the upstream commit the fork is rebased on (UTC), and our build counter, zero-padded to
three digits so builds sort in order. Builds up to `1.7.5+021` carry no commit pin. This fork
installs side-by-side with upstream under the app ID `shiroikuma.shoruikanri`.

## 1.7.5+2026-10-15.07-33.g93c33396+071 — 2026-12-31

### 白い熊 書類管理

- **Folding, unfolding or turning the phone closes no dialog any more:** the share dialog, the
  editors of share pills and quick targets, the colour picker, the list of apps and “Open with” stay
  open with everything entered, and fit themselves to the new width. A picture or destination being
  chosen at that moment still arrives.
- **The file dialog** keeps the typed name, the search and the marks in the same way.

## 1.7.5+2026-10-15.07-33.g93c33396+070 — 2026-12-31

### 白い熊 書類管理

**Quick targets: any icon**

- **“App icon…” and “Picture…”** stand in the editor of a quick target too, as for a share pill since
  +069. The icon is kept with the target and travels in the export; no colour tints it. Targets
  already set up keep their icons.

**Colour picker**

- The swatches wrap by the width of the dialog, so none is cut off on a narrow screen.
- Violet is no longer among the colours offered for share pills and quick targets. What has it keeps it.
- The icons and colours to choose from have a name that a screen reader can speak.

**Access to all files**

- When it is not granted, the app asks once at each start by hand, with “Grant” and “Not now”. It no
  longer asks again each time the list comes back, nor over the request of another app.
- The section “File dialog” of the UI page shows whether it is granted and opens Android’s page for it.

## 1.7.5+2026-10-15.07-33.g93c33396+069 — 2026-12-31

### 白い熊 書類管理

**Share dialog: any icon for a pill**

- **“App icon…”** in the editor of a share pill lists the installed apps, with a search by name or
  app ID and 族 for the sister apps only. A tap takes the app’s icon.
- **“Picture…”** takes the middle square of any picture, chosen in the file dialog.
- Both are kept as a small picture with the pill, so they stay when the app or the picture is gone,
  and they travel in the export.

**Colour picker**

- **Three sliders** for red, green and blue with their values. Swatches, sliders and the hex field
  follow each other.
- **A live preview** at the top: the pill itself for a share pill and a quick target, a swatch
  everywhere else.

## 1.7.5+2026-10-15.07-33.g93c33396+068 — 2026-12-31

### 白い熊 書類管理

**File dialog**

- **More room for what is found:** while the filters are open on the folded or half-open screen, the
  head, the path and the storage bar step aside. They come back when the filters are closed.
- Fixed: Cancel and the main button stand 12 dp apart, as meant, and no longer touch.
- “How to search” by name says in three sentences what is searched and what “ -- ” does.

**Clean old versions**

- Fixed: builds whose version is a date without a dot, such as those of 白い熊 GNU Jami
  (`20261218-01+…+004`), are recognised.

## 1.7.5+2026-10-15.07-33.g93c33396+067 — 2026-12-31

### 白い熊 書類管理

**Share dialog: every pill can be edited**

- **“Edit…” is the first row of the menu** of a long press, for an app and for a direct target alike.
  It opens a dialog with a live preview, the name, the icon (the app’s own or one of 25 glyphs) and
  the colour. It takes the place of “Rename”.
- **A colour changes the glyph only.** Two switches colour the frame and the text too. An app’s own
  icon keeps its colours.
- **“Send to”** chooses another destination for a direct target; its place in the list stays.
- **“Reset”** brings back the pill’s own name, icon and colours. Nothing is kept before “Save”.
- **A small app icon** at the lower right shows where an item goes: on a direct target with a
  picture, and on an app that wears a glyph.
- **A destination can bring its picture**, such as that of a chat. It travels in the export with the
  edits.
- **A protected contact** opens the editor before it is added, with a note that its name and picture
  will show in the share dialog. Cancel keeps nothing of it.
- A destination that has a pill already is said to have one, and no longer replaces it silently.
- A Termux script has “Edit…” like the others, and “Edit the script…” for the script itself.
- New colour in the section “Dialogs” of the UI page: a caution in a dialog.

## 1.7.5+2026-10-15.07-33.g93c33396+066 — 2026-12-31

### 白い熊 書類管理

**File dialog: a list of its own**

- **Five looks:** columns, one column, compact, tiles and large tiles. The look is remembered
  separately for saving, for opening, for opening pictures (which begins with tiles) and for
  choosing a directory. The tiles show pictures and videos as they look, and packages by their icon.
- **Four orders:** by name, newest first, largest first, by kind. Directories always come first.
- **Hidden files** are shown or left out with one tap on the eye.
- **The places are a menu** under the first step of the path: storages, bookmarks, the directories
  used last, and “Type a path”. The dialog has no side drawer any more. A long press anywhere on
  the path asks for a path too.
- **The dialog begins in the directory it was used in last**, unless the app that asks names one.
- **Mark all / Mark none** where several files may be opened.
- **When saving, a tap on a file takes its name.** Whether a file is replaced is asked when “Save”
  is tapped, and is now looked up on the disk, also during a search.
- Under the title stands what the file or directory is for, when this app itself asks.
- Back closes the dialog; a menu or an info that is open closes first.
- A scroll grip that can be dragged, and thin lines between the entries.

**File dialog: the search**

- **Three ways, as pills under the field:** Name, Tags (“ -- ”) and Regular expression. Each has its
  sign in its colour, and the one in use has the thick frame.
- **“How to search”** explains the way in use, with examples that go into the field when tapped.
- **Tags are suggested while they are typed**, each with the number of files that carry it. “All
  tags” opens a panel of the whole tag list, codes and years, to be chosen by tapping.
- What is found is grouped by directory and narrowed by the same filters as in the file list.
- An expression that cannot be read is explained in red under the pills.

**Sharing**

- **The picture viewer shares through our own share dialog**, no longer through the system’s sheet.

New colours in the section “File dialog” of the UI page: tools, thin lines, scroll grip and the
signs of the search.

## 1.7.5+2026-10-15.07-33.g93c33396+065 — 2026-12-31

### 白い熊 書類管理

- **File dialog on the folded screen:** where Cancel and the main button do not fit on one line, as
  with “Use this directory” in Japanese, they stand under each other.

## 1.7.5+2026-10-15.07-33.g93c33396+064 — 2026-12-31

### 白い熊 書類管理

**One file dialog**

- **Opening a file and choosing a directory look like saving a file**: the same dialog of almost
  page size, for other apps and inside this one, for example in “Choose directory…” of a quick
  target.
- **Opening a file:** a tap marks the file with a thick frame, “Open” hands it over. Where the app
  that asks takes several files, several can be marked, and the button says how many.
- **Choosing a directory:** “Use this directory” takes the one that is open.
- New colours in the section “File dialog” of the UI page: the icon for opening, and the frame of a
  marked file.
- Fixed: the line with the tools of the list repeated the title of the dialog; it says “Save in” or
  “Location” now.
- In Japanese, the count above the list says ディレクトリ.

## 1.7.5+2026-10-15.07-33.g93c33396+063 — 2026-12-31

### 白い熊 書類管理

**Dialogs**

- **The safe button is the main one, at the right**, in every dialog that can destroy something;
  the button that destroys stands left of it as a thin red pill. This holds for deleting files,
  pictures, old versions, quick targets and in the disk usage, for replacing a file, for
  discarding changes to a text, for resetting all colours and for a new automation token.
- **These buttons say what they do**: “Delete” and “Replace” instead of “OK”.
- **A name conflict while copying** offers Skip as the main button and Replace in red. With a new
  name typed in, the main button is Rename.

## 1.7.5+2026-10-15.07-33.g93c33396+062 — 2026-12-31

### 白い熊 書類管理

**Share dialog**

- **The list runs down to the frame of the dialog**, with no button bar under it. Where more of it
  follows, it fades into the ground; Cancel floats over it at the bottom right.
- **A scroll bar** that can be dragged stands in the gap beside the pills, and **a count**, such as
  “32/37”, beside Cancel says how far down the list one is.
- **“Add…” is now the last pill of the list**, no longer on the line of Cancel.

## 1.7.5+2026-10-15.07-33.g93c33396+061 — 2026-12-31

### 白い熊 書類管理

**Share dialog**

- **Direct targets.** “Add…”, on the line of Cancel, adds one destination inside another app, such
  as a paired device of 白い熊 魔法絨毯, as a pill of its own. One tap sends there. Any app that
  offers its destinations to the quick bar is offered here too.
- A new target stands first and can be dragged like every row; its long-press menu renames and
  removes it. The quick targets are a separate list and are not touched by it.
- **Apps can be hidden** from the dialog in their long-press menu, and shown again under
  “Add…” → “Hidden apps”.

## 1.7.5+2026-10-15.07-33.g93c33396+060 — 2026-12-31

### 白い熊 書類管理

**Delete stands out**

- **The delete button of a bar is a solid red bin in a red ring**, in place of a thin outline that
  was lost beside the yellow icons. Nothing in the bar moves or grows.
- Menu rows and lists that delete show the same solid bin, without the ring.

## 1.7.5+2026-10-15.07-33.g93c33396+059 — 2026-12-30

### 白い熊 書類管理

**Tabs**

- **No lines cross any more.** The outline of a tab behind ends exactly at the line around the
  shown tab, instead of running through its round feet, and nothing reaches below the border line.
  The left side of the first tab is no longer half cut off by the edge of the bar.
- **A smaller ✕ in less room**: each tab with a ✕ is 10 dp narrower. On the shown tab the ✕ has
  the colour of the tab buttons; on the others it is dim, with a colour of its own on the UI page
  (“Close button of the other tabs”).
- The slant beside a tab also closes it when tapped, so that the narrower ✕ stays easy to hit.

## 1.7.5+2026-10-15.07-33.g93c33396+058 — 2026-12-30

### 白い熊 書類管理

**Sharing**

- **A shared screenshot no longer arrives empty.** The clean copy of a 自由作業盤 screenshot, made
  for every share, lies in the app’s own cache, and the app gave no size for it: the question went
  through the root check, which failed without root. An app that relies on the size, such as
  白い熊 魔法絨毯, then sent 0 bytes. The size and the date of any file the app can read itself are
  now read directly.
- The original screenshots were never touched.

## 1.7.5+2026-10-15.07-33.g93c33396+057 — 2026-12-30

### 白い熊 書類管理

**“Save file” is a dialog**

- **A framed panel of almost page size** in place of the full-screen list with a bare line at the
  bottom, whenever an app asks where to save a file (`ACTION_CREATE_DOCUMENT`). On Android 11 and
  later the app that asked shows dimmed around it.
- **The head says what is being saved**: a save icon in a ring, “Save file”, the type of the file,
  and the name and icon of the app it comes from.
- **“Save in”** holds the drawer, search, sort and view buttons, then the path in a box of its own
  and the storage bar.
- **The list has its own frame**, headed by the count of directories and files and a “New
  directory” pill, which replaces the floating “+”. Directories have solid blue icons; the files
  that are there already stand back in dim yellow.
- **The file name is a labelled, framed field**, and **Cancel and Save are pills** side by side,
  Save the thick, bold one. The panel stays above the keyboard; when room gets short, the head and
  the storage bar step aside for the list.
- What the calling app gets back is unchanged, and so is the question before an existing file is
  replaced. Opening a file or a directory keeps its page.
- Fourteen new colour roles, in the section “Save file dialog” of the UI page.

**Quick targets**

- **The quick bar takes as many lines as its pills need**, up to a number set on the UI page (1 to
  8, default 3). Pills that do not fit in that many scroll sideways, all lines together.
- **The text size of the pills can be set**, 50 to 150 %, and is 10 % smaller by default; the icon
  in the pill follows it.
- **The space between a pill’s text and its frame can be set**, 50 to 150 %, and is 10 % smaller by
  default. Both sizes hold for every quick target pill: the bar, the long-press menu, the arranging
  screen.
- **The “+” pill is gone from the bar.** “Add new…” is in the menu of every quick pill (hold it and
  let go); an empty bar still shows “Add quick target…”.

All new texts are in English and Japanese.

### Upstream Material Files

- Nothing new: still based on `93c33396` (2026-10-15), three commits past `v1.7.5`.

## 1.7.5+2026-10-15.07-33.g93c33396+054 — 2026-12-30

### 白い熊 書類管理

- **The UI page has a search.** A field above the chips finds any heading, row, description or
  option of the page in every language the app offers. A tap on a hit unfolds the section,
  scrolls to the item and flashes it.
- **“About this app” on the UI page**, folded under the chips and headed by the app’s own icon:
  package, versions, upstream version and commit, build, installation times, running time,
  author, licence, and a pill to the source code on GitHub.
- **One tab bar everywhere.** The open directories, the properties dialog and the four views of
  the disk usage screen share one look. A ‹ and a › show where more tabs are, the outline has a
  colour of its own, and the label of the active tab is bold.
- **A tab that is held and let go opens a menu**: add to bookmarks, new tab, close tab, close
  other tabs. (Until now it added the bookmark at once.) Held and carried, it still moves.
- **Long-press hints in our colours in every window**, also on buttons that are only an icon.
- **Colours that could not be set before**: sliders and their track, waiting rings and progress
  bars, the ground of the refresh ring, the scroll handle and its track (the new section
  “Sliders and progress”), the text cursor, the ring around a swatch, the tab outline, and on
  thumbnails the discs, the band under the name and the link badge.
- **“Clean old versions” without magenta and pale colours**: the build number is in the accent,
  the date and what stays in the light blue and the green of the other icons.
- **More icons coloured by what the row does**: the font picker, the grid-style and separator
  sheet, the export sheet, the About screen, the list of LAN servers. “Add font…” is a pill, and
  the colour picker says which colour is being chosen.
- **The delete icon is red** in the bar of a selection, in the file list and on the disk usage
  screen; it follows the colour of what deletes.
- **The automation token has a “Copy” pill** beside “Regenerate”; the row itself is no longer a
  hidden button.
- **A quick target with a destination no longer brings the other app to the front.** When the app
  offers an activity for `shiroikuma.action.SEND_TO_DESTINATION`, its transfer dialog opens over
  書類管理 (白い熊 魔法絨毯 from `10.0.6+106`); an older one is started as before.
- All new texts are in English and Japanese, and the Japanese says ディレクトリ throughout.

## 1.7.5+2026-10-15.07-33.g93c33396+052 — 2026-12-30

### 白い熊 書類管理

- **A quick target can go one step further than the app: straight to one device.** A Share
  target for 白い熊 魔法絨毯 (from its build `10.0.6+105`) can carry one of its paired devices,
  for example the PC, so that one tap hands the files over together with their destination and
  魔法絨毯 need not ask for the device.
- **“Send to: …” in the target editor.** The pill stands under the chosen app and opens that
  app’s own picker of destinations; it shows the one chosen, or “Ask every time”. A second
  pill, “Ask every time”, clears it. Choosing another app clears it too. The pill appears only
  for an app that offers such a picker.
- **The target takes the destination’s name** when it has no name of its own. Several targets
  can point at the same app, each with its own destination.
- **Open to other apps.** The app offers an exported activity for the action
  `shiroikuma.action.PICK_SHARE_DESTINATION`, which returns the extras
  `shiroikuma.extra.SHARE_DESTINATION` and `shiroikuma.extra.SHARE_DESTINATION_LABEL`; 書類管理
  keeps the first as it is, never reads it, and hands it back with the shared files.
- The destination travels in Export / Import with the target; targets made earlier stay as they
  are. All new texts are in English and Japanese.

### Upstream Material Files

- Nothing new: still based on `93c33396` (2026-10-15), three commits past `v1.7.5`.

## 1.7.5+2026-10-15.07-33.g93c33396+051 — 2026-12-29

### 白い熊 書類管理

**Screenshots of 白い熊 自由作業盤: the link and the text they carry**

- **A screenshot knows where it came from.** 自由作業盤 files each screenshot with an XMP packet
  — the app, the title, the link of the page, the highlighted passages with their paragraphs,
  a note, what was playing, the place, where a dictionary entry was opened from. 書類管理 reads
  it from WebP, from JPEG (long scrollshots) and from PNG, with its own readers of the
  containers.
- **A pull-up panel in the image viewer.** Along the bottom of the picture: a framed panel with
  one line per fact, each with an icon in its own colour — app and title, the link or the
  place, the highlights (quotes and looked-up words apart), the note, what was playing
  (“title — artist, 12:34”), the sentence and the title a dictionary entry was opened from, the
  reading 【…】 of a headword — and outlined pills: “Open link”, “Open source”, “Copy quote”,
  “Text”. A tap on the highlights shows all of them, each paragraph under its passage. The
  panel hides with the toolbar; in full screen a picture with a link keeps one small “Open
  link” pill in the corner. The toolbar has a 3 dp line under it.
- **“Open link” everywhere.** In the long-press menu of the file and in the image tab of the
  properties, beside the viewer. A picture without a link offers “Open <app>” instead, when
  that app is installed. A place opens as `geo:` in the map app.
- **A link badge in the list.** A picture that carries a link wears a small chain-link badge on
  the corner of its thumbnail, in list and grid; local files only, read in the background.
- **What a picture carries is untrusted text.** Every link goes through one gate: `http`,
  `https`, `shiroikuma-shosekietsuran` and `geo:` open as they are; an app’s own link opens
  only when the picture names the app it belongs to, and only in that app, with a message when
  it is not installed; `file`, `content`, `javascript`, `intent`, `data` and `android-app`
  never open.
- **Sharing hands over a clean copy.** Every share route — the share dialog, the viewer, quick
  targets, disk usage — sends a screenshot of ours as a temporary copy without EXIF and XMP,
  named by its date-time stamp alone. Copy, move and rename inside 書類管理 keep the data, a
  Termux script gets the real file, and so does an app that picks a file through our picker.
- **“Copy quote”.** The quoted passages in the quotation marks of their language, then
  “— title, author”; in the panel, the item menu and the properties.
- **The viewer keeps its own bar state.** On some phones the system reported its bars hidden
  although they were asked for, and the toolbar was gone from the moment a picture opened; a
  tap now always toggles toolbar and panel.
- **Colours.** Roles `SHOT_*` in the section “Image viewer” of the UI page: app and title
  accent, link and place green, words light blue, playing heavy blue.

**The search that knows “ -- ” tags**

- **Tags in file names.** For names written `Title (Author) -- [codes] (year) tags.ext`,
  everything after the last “ -- ” and before the extension is the tag part: codes in square
  brackets, years and spans of years in round ones, words, sub-tags after “_”.
- **A query with two halves.** `sumo -- [227] 2019 相撲`: before the “ -- ” a part of the name,
  after it terms that are matched against the tags only — a whole tag or the head of a tag
  before “_”. All terms must fit, `-term` must not, `a|b` is either. A code is a whole tag
  (`[06]` does not find `[06][277]`); a year finds every span that holds it
  (`(2020~2023)`); a word goes through the tag list, so `sumo` finds `相撲`; “ -- ” alone finds
  everything that is tagged. Without “ -- ” the whole name is searched, as before. Case and the
  marks above Latin letters are ignored, those of Kana are not.
- **A “.*” pill beside the search field** reads the query as one regular expression.
- **Walk once, filter many.** A search walks the directory tree once and keeps the names in
  memory; every further keystroke and every filter narrows that list at once instead of
  walking again. There is no index file.
- **Results grouped by directory.** Each directory that holds a result is a heading — a whole
  row also in the grid — and a tap on it opens the directory.
- **Filters under the toolbar, in the house look.** A share bar of the kinds (pictures, videos,
  audio, documents, archives, apps, directories, other), one segment each, as wide as its
  share; a row with the count “187 / 412”, what is on as tokens with ✕, pinned filters while
  nothing is on, “✕ All” from two on, and a fold button with a badge; a fold-under with one
  line per group — kinds, codes, years, tags with “Untagged” — each chip with its count, in
  two sizes, with “Clear”. A chip dragged up into the row is pinned; pins and the lines can be
  dragged into another order; a chip held and let go says what it does. On is a thick frame,
  bold text and a soft glow, never a fill. A chip that is on or pinned stays in view also with
  a count of 0.
- **“Tags…”** on one file or a selection: the tags of the tag list as chips, the chosen ones
  first, a broken frame where only some of the files have the tag; a new tag can be typed.
  Only the tag part of a name is rewritten, a file whose tags do not change is not touched,
  and **a name that exists is never overwritten**. A new tag is offered for the list.
- **“Tags of this directory”** in the ⋮ menu: every tag with its count, the tags used once, the
  tags the list does not have, the names not in NFC; with Copy.
- **The tag list** is an Org file (`- 哲学 :: philosophy`), chosen in our own file picker on
  the UI page (section “Search and filters”) or by “Use as tag list” in the menu of an Org
  file.
- **Colours and measures.** Roles `SEARCH_*` and `FILTER_*` and five measures (chip height,
  glow, bar heights, badge size) on the UI page; order, pins and the open state travel in the
  export; “Reset filter order” in Maintenance.

### Upstream Material Files

- Nothing new: still based on `93c33396` (2026-10-15), three commits past `v1.7.5`.

## 1.7.5+2026-10-15.07-33.g93c33396+041 — 2026-12-25

### 白い熊 書類管理

- **The Undo bar after a quick move is black and yellow again.** Material's snackbar tinted the
  panel we gave it with the theme's near-white surface, so it flashed yellow text on white; the
  tint is now cleared before our panel is laid down.
- **Quick-target kind colours: Move yellow, Copy dim yellow.** Send and Move are the two main
  quick targets, so Move takes the accent yellow `#FFFF00` (its pills and the Undo bar's
  “元に戻す”) and Copy a dim yellow `#8C8C00`; Send stays blue. The magenta of Move is gone. The
  target editor's colour swatches offer the dim yellow in magenta's place (magenta is still there
  through “…”). A colour set on a target or on the UI page still wins.
- **Grid: the file name on a line of its own.** The type icon and the ⋮ button sat beside the
  name under the image, leaving a large name only four characters (“2026 / 09…”). They now sit on
  the image's bottom corners, each on a small dark disc (tapping the icon still selects), and the
  name takes the tile's full width: one line, shrunk to fit down to 70 % of the configured size,
  and cut in the middle only when even that is too long, so the extension stays visible. With the
  name drawn over the image (the grid style's overlay switch) it lies on a dark band along the
  bottom, and the discs sit just above it.

### Upstream Material Files

- Nothing new: still based on `93c33396` (2026-10-15), three commits past `v1.7.5`.

## 1.7.5+2026-10-15.07-33.g93c33396+038 — 2026-12-25

### 白い熊 書類管理

- **Quick targets (クイック送り先): share, copy or move in one tap.** A target sends the selected
  files to one fixed place — one share activity, without the chooser; one Termux script, with
  the real paths; or a fixed directory to copy or move them into, through the usual transfer job
  and its progress dialog. Every target has a kind, a destination, a name, an icon (25 glyphs,
  or the app’s own icon for a share or Termux target) and a colour; a small badge on the icon
  repeats the kind.
- **Two places, each with its own targets in its own order.** A block of two columns of pills at
  the top of a file’s long-press menu, closed by “Add…”; and the quick bar, a row of pills under
  the toolbar that scrolls sideways, with a “+” at its end. The bar is always shown (a switch on
  the UI page turns it off); with nothing selected its pills are dimmed and do nothing. From the
  menu a target acts on the whole selection when the long-pressed file is part of it, else on
  that file.
- **Editing in place.** A long press on a target offers Edit, Arrange, Remove from here and
  Delete. The editor asks for the kind, then the destination (the app from a list of share
  activities, the script, or the directory — typed or picked); name, icon and colour follow and
  can be changed, with a live preview pill on top and switches for the menu and the bar. The
  arranging dialog has a tab per place and one for the whole library: drag to reorder, ✕ to take
  a target out of a place, “Add from the library…”, “New quick target”.
- **Kind colours** on the UI page (section Quick targets): send blue `#3399FF`, copy the accent
  yellow, move magenta `#CC00CC` — chosen to stay apart also for eyes that merge green and
  orange. A target may set its own colour.
- **A quick move can be undone** from the snackbar that follows it: exactly the items the move
  put into names that were free before are moved back; nothing that was there already is
  touched.
- The quick targets travel with Export/Import, in the share category.
- **Quick targets drag to reorder** — in the quick bar, in the menu block and in the arranging
  dialog: a long press lifts the pill, and the others make room as it moves. A long press let
  go without moving still opens the target’s menu. The arranging dialog lost its drag handles,
  which never worked inside the scrolling dialog.
- **The progress dialog no longer covers a conflict or error dialog.** It stays away while the
  job waits for an answer, and comes back afterwards. Its Cancel used to end the job under the
  conflict dialog, so a Replace pressed there afterwards did nothing.
- **Long press selects.** A long press on a file that is not selected selects it; a long press
  on a selected file opens its menu; a tap on a selected file deselects it.

## 1.7.5+2026-10-15.07-33.g93c33396+035 — 2026-12-20

### 白い熊 書類管理

Built as `+033` to `+035`.

- **Clean old versions (古い版を整理): the old builds beside a newer one, at a glance.** A new
  item in the ⋮ menu of a directory on the device finds every build that a newer build of the
  same app makes redundant — files named `<app>_<version>[_<abi>][-unsigned].<ext>` (APK, APKS,
  APKM, XAPK, AAB, XPI, DEB, RPM, ZIP, AppImage, EXE, MSI), grouped by app, ABI, signedness and
  extension. APKs of one package are ordered by their version code, everything else by the
  version in the name with its numbers compared as numbers, so git-pinned versions order by
  their base date. A name whose version does not start with “number.number” is no build.
- **The dialog is a timeline per app**, almost the size of the screen. On top: what goes (red,
  count and size), how many builds stay (green), a bar of the device’s space with the part to be
  freed in red and “free space before → after”, and a “Select all” switch. Below, one card per
  app with its own icon and name (read from the APK), its kind (`apk · arm64-v8a`) and the space
  it frees; inside, a short timeline from the oldest build down to the one that stays — red
  trash dots for the builds that go, a green shield for the one that stays, date and size under
  each. Every version is cut into chips — version, base date, commit, build number, each in its
  own colour — and only the chips that differ between a deleted build and the kept one are
  filled, red or green, so a wrong pairing shows at once. A tap on a red build spares it; the
  delete pill names the count (“6 件を削除”). The ticks survive folding and unfolding. Nothing is
  deleted without the pill.
- **Colours on the UI page**, new section “Clean old versions”: deleted build, build that stays,
  version, base date, commit, build number, text, card frame.

## 1.7.5+2026-10-15.07-33.g93c33396+032 — 2026-12-16

### 白い熊 書類管理

- **Video thumbnails survive a wrong duration.** A video whose file states a nonsense length
  (MKVs with a placeholder duration of millions of years) showed only the plain icon: its
  thumbnail was asked for at a third of that length, far past the end. Such a length is now
  ignored, and a frame that does not come is asked for again at 10 s and then at the start.

## 1.7.5+2026-10-15.07-33.g93c33396+031 — 2026-12-15

### 白い熊 書類管理

Built as `+027` to `+031`.

- **Disk usage (ディスク使用量): what fills the storage.** A new screen lists the directories
  and files under a root, largest first; each row shows its size, its share of the directory,
  its number of files and a bar of that share. A tap on a directory goes into it, back goes up.
  - It opens from the drawer (“Disk usage”, the internal storage), from a tap on the storage
    bar of the file list, and from the file list’s ⋮ (“Disk usage”, at the directory shown).
    Inside a scan it opens at that directory; elsewhere it scans the directory itself.
  - The scan reads only the files’ sizes and dates, never their contents, through the system’s own calls. It
    shows its progress, can be cancelled, and goes on when the screen is left. A finished scan
    is kept and opens at once next time, with its age (“Scanned 5 minutes ago”); “Rescan”
    reads it again.
  - Sizes are what the files take on the disk, as `du` counts them: a file with several hard
    links is counted once, symbolic links are not followed, and another volume mounted inside
    is not entered. The ⋮ switches to the apparent size (the length of the files). Sort by
    size, number of files, name or last change.
  - A directory the system keeps closed (`Android/data` and `Android/obb` since Android 11) is
    marked “Not readable”.
  - A row’s ⋮ (or a tap on a file): select, open in a new tab of the file list, share, delete,
    properties. A long press selects; the selection shows its count and total size, and can be
    shared or deleted. A delete runs as the usual file job, and the scan is corrected at once,
    with no rescan.
  - “Scan this directory only” scans the directory in view as a root of its own.
- **Disk usage: four views.** A row of chips under the total chooses what the screen lists,
  always under the directory in view:
  - **Directories** — the drill-down, as before.
  - **Largest files** — the 200 largest files anywhere below, each with the place it lies in.
  - **By type** — the total of videos, images, audio, documents, archives, app packages and
    the rest, each with its share; a tap lists the files of that kind, largest first.
  - **Old and big** — files of at least 50 MB that have not changed for six months; both
    thresholds are chips of their own (10 MB – 1 GB, one month – two years).
  - A file’s “Open in a new tab” opens the directory it lies in.
- **Disk usage: a saved scan is never thrown away or scanned again for nothing.**
  - The screen waits until the saved scan has been read (“Reading the saved scan…”) before it
    decides to scan; a large scan read slowly no longer started a new one.
  - Scans are kept in the app’s own files instead of its cache, which Android empties when
    storage runs low — just when this screen is wanted — and which “Clear cache” deletes.
    Scans saved by earlier builds are moved over.
  - Every saved scan is read at start, not only that of the internal storage: a directory
    inside any of them opens in it, and the file list shows sizes from all of them.
- **Directory sizes in the file list.** Once a scan holds a directory, the file list shows each
  subdirectory’s size from it beside its date, and “Sort by size” orders directories by it.
  Nothing is scanned for this; a directory no scan holds shows no size, as before.
- **The storage bar: how full a volume is.** Every storage in the drawer has a thin bar under
  its “free of total”, the used part against the whole. The file list has one under the path
  row, for the volume the shown directory lives on, with “81.2 GB used of 256 GB” at its left
  and “174.8 GB free” at its right; it is read again after every reload, so a copy or a delete
  shows at once. It is shown on this device’s own file system only — not in archives, on
  remote servers or in the apps list. With less than a tenth free the bar turns red. Its
  colours are a new section of the UI page, “Disk usage” (ディスク使用量).
- **The selection bar shows the total size.** Beside the number of selected files stands
  their size together: “12 · 753.6 MB”. The size of a directory is not known without walking
  it, so selected directories are not counted, and a “+” after the size says so; with
  directories alone, only the number is shown.

## 1.7.5+2026-10-15.07-33.g93c33396+026 — 2026-12-14

### 白い熊 書類管理

- **The view menu marks the view that is shown.** Whatever view a directory had, the menu
  marked “Wrapped” (折り返し) — and “Grid” in the view and sort menu — so a view just chosen
  seemed to jump back. The list itself was drawn in the chosen view all along; only the mark
  was wrong. The items are radio choices, and marking one “off” marks it “on”; now only the
  item of the shown view is marked.

## 1.7.5+2026-10-15.07-33.g93c33396+025 — 2026-12-12

### 白い熊 書類管理

- **The installed apps, as a directory to copy from.** The drawer has a new entry, “Apps”
  (アプリ), below the standard directories. It opens a list of the installed apps, each with its
  own icon, in the ordinary file list: every view, sorting, search, selection and tabs work
  there as anywhere else. Select apps, copy, go to any directory — local, SFTP, SMB, an
  encrypted volume — and paste: their package files are written there, with the usual progress
  dialog.
  - An app of one APK is written as `<label>_<version>.apk`.
  - An app with split APKs is written as `<label>_<version>.apks`: a ZIP holding the base APK
    and every split, which a split-APK installer installs in one go. It is put together while
    it is being written; nothing is staged on the phone first. Its files are read once for
    their checksums before the progress starts.
  - Two apps that would get the same name both carry their package name as well.
  - The list shows the apps you installed, and system apps that were updated. "Show system
    apps" in the ⋮ menu, there only, adds the rest; it is off by default and remembered.
  - A tap on an app opens its page in the system settings. The list is read-only — no cut,
    delete or rename — and follows installs, updates and removals by itself.
  - “Open with” and “Share” hand the same package file to another app, and an `.apks` entry can
    be opened in a new tab to look inside.
  - Both new strings are translated to Japanese.

### Upstream Material Files

Nothing new: the base is still upstream’s commit `93c33396`.

## 1.7.5+2026-10-15.07-33.g93c33396+024 — 2026-12-10

### 白い熊 書類管理

- **An archive opens in the view of the directory it lies in** (built as `+023`). Opening a
  RAR, ZIP or any other archive from a directory shown in the one-column details view shows the
  archive’s contents in that view too, and likewise for every other view; the directories
  inside the archive follow. Before, an archive always opened in the general default view. A
  view chosen inside an archive is still remembered for that place and wins. An archive inside
  an archive takes the view of the directory that holds the outer one.
- **A picture that is alone can be shrunk.** Pinching in on a picture with neighbours opens the
  wall of them, as before. A picture with none — the only one in its directory, or one opened
  from another app — did not react to a pinch-in at all. It now shrinks freely, down to a
  twentieth of the screen, centred on the black ground: a small picture such as a QR code no
  longer has to fill the screen. A double tap anywhere, a tap on the picture or a pinch out
  brings it back to filling the screen. The frame that marks the current picture in the wall is
  not drawn around a lone one.

### Upstream Material Files

Nothing new: the base is still upstream’s commit `93c33396`.

## 1.7.5+2026-10-15.07-33.g93c33396+022 — 2026-12-08

### 白い熊 書類管理

The app works exactly as `1.7.5+021` does; this release changes how the fork is versioned and
built.

- **The version names the upstream commit the build sits on.** The version is now
  `1.7.5+2026-10-15.07-33.g93c33396+022`: upstream Material Files 1.7.5, rebased on upstream’s
  commit `93c33396` of 2026-10-15 07:33 UTC, our build 22. Upstream moves between its releases,
  and `1.7.5+021` alone did not say how far the fork had followed it. The About screen and the
  APK name carry the same string.
- **The version code is our own plain number**, one higher with every build (`400022` for this
  one, after `400021`), no longer computed as upstream’s code × 10000 plus the build counter.
  Upstream’s own `versionCode` / `versionName` lines stay as upstream writes them, and the fork
  overrides them right after — one conflict point less on every upstream sync. The counter will
  start again at `+000` whenever the fork moves to a new upstream commit.
- **A build never overwrites an APK that already exists**; it stops instead.
- **The release key is read from the gitignored `keystore.properties`** (it was upstream’s
  `signing.properties`); upstream’s `signing.gradle` is untouched. The key is the same, so this
  version installs over `1.7.5+021` as an update.
- This changelog moved from `CHANGELOG.md` to `CHANGELOG-shiroikuma.md`; the repository no
  longer carries its own chat skills or chat settings.

### Upstream Material Files 1.7.5 (`93c33396`)

Nothing new: the base is the same upstream commit as in `1.7.5+021`.

## 1.7.5+021 — 2026-12-06

### New since 1.7.5+020

Built on upstream Material Files **1.7.5**, now at upstream commit `93c33396` (2026-10-15) — one
commit past the base of `1.7.5+020`. The fork’s own features are unchanged.

#### 🌐 SMB server scan (from upstream)

- **The scan for SMB servers on the local network no longer drops servers it has found.** In
  “Add storage → SMB server”, a server found while the scan was still running could vanish from
  the list again, because each result was added to a stale copy of the list; the list is now built
  up in one place and every server found stays in it. (Upstream bug #1649.)
- Servers found by an earlier scan stay listed, in their old order, while a new scan runs, and are
  removed at its end only if they were not found again.

#### 📦 Packaging

- `shiroikuma-shoruikanri_1.7.5+021_arm64-v8a.apk` — signed release, arm64-v8a, app ID
  `shiroikuma.shoruikanri`, version code 400021.

## 1.7.5+020 — 2026-12-06

### New since 1.7.5+017

Built on upstream Material Files **1.7.5**. (Builds `+018` and `+019` were steps of the same work
and were not released.)

#### 🗜 Multi-volume RAR archives

- **A RAR split over several volumes opens and unpacks.** Entering one used to end in “Bad RAR
  file”, because only the one volume was read; now all volumes are found beside it and read as one
  archive, so its content can be browsed, selected and unpacked like that of any other archive.
- **Any volume is a way in** — `part1.rar`, `part2.rar`, … all open the same, whole archive.
- **Both namings are understood:** `name.part1.rar`, `name.part2.rar` … (with any number of
  digits), and the older `name.rar` followed by `name.r00`, `name.r01` ….
- **Padded volumes are read correctly.** Uploaders often leave filler bytes behind a volume’s end
  marker; each volume is now read only up to that marker, for RAR 4 and RAR 5 alike. Without this
  the first step into the next volume failed.
- **Archives that are merely named like volumes stay separate:** a file is treated as a volume
  only when its RAR header says that it is one.
- **The progress box names the volume being read.** While a split archive is unpacked, the “from”
  line moves on from one volume to the next.
- Files larger than 4 GB that run across volumes are handled, and unpacking stays a single pass
  over the archive.

#### 📦 Packaging

- `shiroikuma-shoruikanri_1.7.5+020_arm64-v8a.apk` — signed release, arm64-v8a, app ID
  `shiroikuma.shoruikanri`, version code 400020.

## 1.7.5+017 — 2026-11-27

### New since 1.7.5+016

Built on upstream Material Files **1.7.5**.

#### 📤 Sharing — the share dialog redrawn like “Open with”

- **Every share target is an outlined pill with its own icon** — the apps, the Termux script
  targets and the AutoShare entry alike. On a wide screen the pills stand in two equal columns, on
  a narrow one in one.
- The title carries the share icon.
- **“Add Termux script…” has an icon** (a plus; it had none), and it and “AutoShare command…”
  show a › at the right, because they open a further dialog or chooser.
- All labels are drawn in the one menu label colour; a long label is cut with an ellipsis instead
  of wrapping.
- **Arranging by hand is kept and works across both columns:** long-press a pill and drag it up,
  down or sideways; while it is dragged it wears the thick frame. A long-press released without
  moving still opens the row menu (move to top or bottom, reset the order, edit or delete a
  Termux target).

#### 📦 Packaging

- `shiroikuma-shoruikanri_1.7.5+017_arm64-v8a.apk` — signed release, arm64-v8a, app ID
  `shiroikuma.shoruikanri`, version code 400017.

## 1.7.5+016 — 2026-11-27

### New since 1.7.5+014

Built on upstream Material Files **1.7.5**. (Build `+015` was the same work without the flag
images and was not released.)

#### 📂 Opening files — a redrawn “Open with”, and a default that stays

- **“Open with” redrawn.** Every app is an outlined pill with the app's own icon. On a wide
  screen the pills stand in two equal columns, on a narrow one in one. The remembered default
  comes first, as a thick full-width pill marked “Default”.
- **“Always use for this type” is a switch at the top**, where it is set before an app is
  tapped; its explanation sits beneath it. It replaces the check box at the bottom of the list.
- The title carries its icon, and the file type stands beneath it as a tag line of its own.
- “Open as” is a full-width pill with an icon and a ›, set off by dividers.
- **A plain tap no longer lands in the system's app chooser.** Where several apps can open a
  type and the system has no single answer, the fork's own dialog opens instead.
- **A default set in that dialog is kept by the app itself** and is used for every plain tap
  until “Forget default” — or until the chosen app is uninstalled. Opening a file once with
  another app, with the switch off, leaves the default alone.
- Background: the system's own “always” choice is dropped by the system whenever the set of apps
  that can open the type changes — after installing any app that handles it, for instance — which
  made a default seem to vanish at random. A system default that exists is still honoured.

#### 🌐 App language

- **“App language” is the first section of the UI page**, and the first chip of its index: one
  row, “Language: …”, that opens a picker.
- **The picker:** 日本語 and English as two pills that never scroll; beneath them one framed box
  that scrolls by itself, with “System default” first and the other languages sorted by their own
  name. Every row shows a selection mark, the **flag**, the language in its own words, its country
  and its tag. The current language is a thick pill. A choice applies at once.
- **A short list instead of everything:** Japanese and English, then the 30 languages translated
  to four fifths or more — one row per language (Portuguese is Portugal's; Chinese has a
  simplified and a traditional row). Basque, at 52 %, is no longer offered; a language chosen
  earlier stays in force. The picker in Settings and the system's per-app language screen show the
  same list.
- The chosen language is stored with the UI settings, travels in the export, and is put back in
  force at every start — some systems forget an app's language when the app is updated from a
  file. Below Android 13 it also reaches notifications and background work.
- Flags are bundled images (Noto Color Emoji), not emoji text.

#### 🎨 UI page and colours

- **Section icons in seven colours, each with one meaning:** yellow for what the app is, green for
  controls, light blue for words, heavy blue for the frame and its boxes, orange where the app
  reaches out, red for warnings, rose for a brief flash. The seven are settable under
  Foundation → “Section icons of this page”.
- **Every chip of the index carries its section's icon**, in the same colour as the heading.
- The default order of the sections changed so that no two neighbours share a colour. An order
  you arranged yourself is kept.
- **Menu icon defaults changed** for readability: heavy green `#00A550` (was pure green), heavy
  blue `#0066FF`, light blue `#00B0FF` (was cyan) and rose `#FF3D7F` (was magenta). Colours you
  set yourself are untouched.
- The icon of a row stays beside the first line of a label that wraps.

#### 🇯🇵 Japanese

- The 39 fork strings that were still English in a Japanese app are translated: the automation
  rows, the file operation progress box, the gocryptfs unlock dialog, path diagnostics and
  “Exit app”. Every string this release adds has its Japanese as well.

#### 📦 Packaging

- `shiroikuma-shoruikanri_1.7.5+016_arm64-v8a.apk` — signed release, arm64-v8a, app ID
  `shiroikuma.shoruikanri`, version code 400016.

## 1.7.5+014 — 2026-11-22

### New since 1.7.5+009

Built on upstream Material Files **1.7.5**. (Builds `+010` to `+013` were test builds of the same
work and were not released.)

#### 📦 File operations — a progress box, faster extraction, a pack mode

- **A progress box for extraction, copy, move and packing.** A dialog over the file list — which
  stays visible behind it, undimmed — with a thick progress bar, “done / total (percent)”, the
  **speed**, the **time left**, the elapsed time, where the items come from and where they go.
- **Two bars with several files:** one for the file being written, with its own sizes, and one for
  the whole job; a single file keeps the one bar. The entry being written is shown as “3 / 12 —
  name”.
- **Cancel** stops the job. **Hide** closes the box and leaves the job to its notification; a tap
  on the notification brings the box back. The notification also shows the speed and time left.
- **Rename while it runs.** The name of the item being produced can be edited from the first
  moment; it is applied as soon as the item is complete. If the job ends while the name is still
  being edited, the box stays and **Done** applies it. It never renames over an existing item,
  and never renames an item the job skipped or merged into an existing directory.
- The box appears only when a job lasts longer than 0.4 s, and closes by itself when the job is
  over.
- **Extraction reads the archive once.** Until now the archive was opened and read from its start
  again for every single entry, so a many-file archive — and above all a solid RAR or a `.tar.gz`
  — was decompressed over and over. Files are now extracted in the order the archive stores them,
  with the archive kept open in between.
- **Packing works like cut and copy.** A **pack icon** sits on the selection bar beside Copy (no
  longer in the ⋮ overflow). Tapping it puts the files in a waiting state — “Packing N” in the top
  bar — while you walk to any directory; tapping the icon there (“Pack here”) asks for the
  archive's name and format and writes it into that directory. A long press on the icon drops the
  pending files. “Compress” in a single file's menu does the same.

#### 🎨 UI & theming — the black-yellow theme, applied in full

- **Every colour is a settable role of its own** — 83 roles instead of 38, each with a swatch row
  in the section of the thing it colours: Text and icons, Buttons, Dialogs, Switches, Check boxes
  and radio buttons, Menus, Lists, Text fields, System bars, Toasts and tooltips, File operation
  progress, beside the existing Toolbar, Breadcrumbs, File list, Navigation drawer, Tabs, Bottom
  bar, New-item button and Audio player. **Reset all colours** is under Maintenance.
- **No colour is written into the theme any more.** The theme names roles, and the values 白い熊
  sets reach every screen at run time (Android 11 and later; older systems show each role's
  default). An activity built from older colours rebuilds itself when you return to it.
- **Menus: every action is a full-width pill** with its icon inside at the left and a › when it
  opens something. Icons are **coloured by what the row does** — open / extract green, write /
  create blue, copy / share orange, view / select yellow, hide / protect magenta, delete red. A row
  that deletes is red throughout; a disabled one is dimmed. Toggle rows are plain with the
  outlined switch instead of a checkbox; single choices (sort key, view type) keep a radio mark.
  Groups are separated by a clear line. Every menu item has an icon now.
- **A menu no longer scrolls while the screen has room:** a long menu opened low on the screen is
  shifted up instead.
- The FTP server address has a pill menu on long press in place of the system context menu.
- **Buttons everywhere** are drawn as pills from their roles, including in screens the fork never
  touched. The confirm button of a **dialog that deletes is red**, and so is any Delete / Remove
  button.
- **Every switch in the app** is the outlined one, whatever screen it is on. Check boxes and radio
  buttons stay selection marks, in their own two roles.
- **Lists of actions in dialogs** (Add storage, Open as, a share target's actions) are full-width
  icon pills instead of plain lines.
- **Icons coloured by role** in the navigation drawer, on every row of Settings and FTP server,
  and in the storage and standard-directory lists. On the two settings screens, every row that
  opens something is a pill with a ›, its summary in the dim gold.
- **白い熊 UI page, rebuilt:** every section **folds** (all folded at first) and remembers its
  state; a **chip index** on top jumps to a section with a tap, and a long press drags a chip to
  **reorder the sections**; every row has an icon sized by its label; explanations are dim gold
  with a thin rule down the left edge; **Reset section order** is under Maintenance. Order and
  fold state travel in the UI-theme export.
- New roles for the small things: the link / encrypted **badge** on a file icon, the outline of a
  grid thumbnail, the accent of the app's notifications, and the system bars (which stay
  see-through until given a colour).

#### 🐞 Fixes

- The conflict and error dialogs of a file job no longer black out the screen behind them under
  the 白い熊 theme.

## 1.7.5+009 — 2026-11-14

### New since 1.7.5+008

Built on upstream Material Files **1.7.5**.

#### 🎨 UI & theming — the black-yellow theme, everywhere

- **Every button is a pill.** Fully round, an accent frame, the background showing through — never
  filled and never bare text. The main action of a block has a thick 3 dp frame and bold text;
  every other action a thin 1.25 dp frame and normal weight.
- **Dialog buttons are pills in every dialog of the app.** The positive button (OK, Save, Delete,
  Rename…) is the main pill; Cancel and neutral buttons are thin pills. Button text is no longer
  all caps.
- **The speed dial's “File” and “Directory” are two pills**, each around its label and icon, in
  place of one box around both. The whole pill is tappable, not only the label and the icon.
- **Other buttons follow:** the Save / Cancel / Remove bar of the FTP, SFTP, SMB and WebDAV server
  screens (Save is the main pill) and the Remount button of the file-job error dialog.
- **Switches are outlined pills with a solid dot** — on the right and in the accent when on, on the
  left and in an opaque darker yellow (`#8C8C00`) when off. Nothing is filled in either state. They
  replace the stock switch on the 白い熊 UI page, in the per-directory style sheet and in the app's
  settings screens. The off colour is a new settable slot, **Switch, off**, under Foundation.
- **白い熊 UI page:** action pills are as wide as their label instead of spanning the line, and
  **Regenerate** beside the automation token is a pill instead of bold text.
- **Sheets:** **Reset to defaults** in the per-directory style sheet and **Open as…** in the
  open-with dialog are pills. In Export / Import the main action (Export, OK, Restart now) is thick
  and bold, the others thin.
- Ripples inside pills now fill the whole pill instead of only its frame.

#### ✏️ Wording

- **“Directory” instead of “folder”** in every English string: New directory, Directories first,
  Only for this directory, Parent Directory, Default directory, Standard directories, Bookmark
  directories, Root directory, Per-directory view & sort, and the copy / move / merge / delete
  messages.

## 1.7.5+008 — 2026-11-14

### New since 1.7.5+007

Built on upstream Material Files **1.7.5**.

#### 🔧 Fixes

- **Text fields in dialogs are no longer cut off at the bottom.** With the keyboard up on a short
  screen (a folded phone, landscape), the Rename dialog showed its text field with the bottom edge
  clipped. Material insets every dialog 80 dp from the top and the bottom of its window, which left
  less height than title, field and buttons need. Dialogs now use a 16 dp inset, so the field fits.
- **The same fix covers every dialog with a text field** — new file and new directory, create
  archive, archive password, the bookmark and storage edit dialogs, set mode, set SELinux context
  and the rename field of the conflict dialog.
- Tall dialogs (long lists, licences) may now reach closer to the top and bottom of the screen.

## 1.7.5+007 — 2026-11-14

### New since 1.7.5+005

Built on upstream Material Files **1.7.5**.

#### 🛡 Package files: scan before installing

- **A tap on a package file can go to a VirusTotal scan first.** With 白い熊 応用管理 installed, a
  tap on an APK, XAPK, APKS or APKM hands the file to its VirusTotal report screen, whose Install
  button then passes it on to the installer. Local files are handed over with their real path;
  files inside archives and on remote storage go as a content URI.
- **Three modes, set on the UI page** under the new **APK files** section, “On tapping an APK”:
  **Scan first** (the default), **Install directly** (exactly the behaviour from before, including
  a remembered “Open with” default) and **Ask** (a dialog offering Scan or Install each time).
- **Falls back by itself.** If the scanner is not installed, is an older build, or has its
  VirusTotal screen switched off, a tap behaves as Install directly.
- **“Scan with VirusTotal” in the file menu** — shown only on package files and only while the
  scanner is available.
- **The mode travels with Export / import** as its own category, “APK tap routing”.

#### 📦 APKM bundles

- **APKM bundles are recognised.** An `.apkm` file (APKMirror's bundle: a ZIP of `base.apk` plus
  split APKs) gets the app's own icon and opens exactly as an APKS does — it is not browsed as a
  ZIP.

#### 🔧 Fixes & wording

- “Staging folder” on the UI page now reads “Staging directory”.

## 1.7.5+005 — 2026-11-08

### New since 1.7.5+003

Built on upstream Material Files **1.7.5**.

#### 📦 APKS bundles

- **APKS bundles show the app's own icon.** An `.apks` file (the bundletool / SAI format: a ZIP of
  `base.apk` plus split APKs) used to be listed with a blank file icon. 書類管理 now streams
  `base.apk` out of the bundle into a temporary file in its cache, reads the launcher icon from it
  the same way it does for a plain APK, and deletes the file again — so the icon works in every
  storage location, and large bundles never sit in memory.
- **A tap still opens the installer.** The bundle gets a type of its own only for the icon: it is
  not browsed as a ZIP, and it opens exactly as before — as a generic file, so the split-APK
  installer remembered for that (or the system's choice) opens it in one tap, and "Open with" works
  as it did.

#### 🎨 UI page

- **Every row you tap to do something is an outlined pill.** A new thick **Settings** pill with ›
  sits right under the page title and opens the app's own settings; **Export / import** is a thick
  pill with ›, its status (the latest export, or the warning in red) beneath it. Only the pill is
  the touch target. Rows with their own control — switches, colour swatches, sliders, values —
  stay plain rows.
- **Minimal row padding.** Rows are only as tall as their content: no 48 dp minimum height, 2 dp
  above and below (was 4 dp), switches without a minimum height, no extra gap under the font
  sample lines, and a slimmer Regenerate button on the token row. Headings and the previews are
  unchanged.

## 1.7.5+003 — 2026-10-06

### New since 1.7.5+001

Built on upstream Material Files **1.7.5**.

#### 🖼 Image viewer

- **Images open in the built-in viewer.** Tapping a PNG, JPEG or other image no longer hands it to
  the system's default image app (on Huawei, Gallery — where a flick moved through Gallery's own
  albums instead of the folder). It now opens in 書類管理's own viewer, which pages through **every
  image of the current folder, in the list's sort order**, with a left/right flick. A default you
  set for that image type in the open-with dialog still wins, and images inside archives still go
  the old route.
- **Pinch in to a zoomable wall of the whole folder.** On an image at normal zoom, pinching in
  shrinks it into a wall of all the folder's images, starting at three-quarter size so the
  neighbours already peek in — and the same pinch keeps zooming without lifting a finger.
  - **Continuous zoom** anywhere between "one image fills the screen" and "the whole folder fits":
    one image and part of the next, two and a bit, and so on.
  - **Drag and fling in any direction**; the pinch's midpoint pans too.
  - **The layout fits the screen.** Images are placed once, in folder order, with the column count
    chosen so the fully zoomed-out wall matches the screen's shape — a single strip for a few
    images on a wide screen, rows for many. Cells take the shape of the image you started from.
    Rotating or unfolding re-lays the wall around the image in the middle.
  - **Sharp at every zoom, light on memory.** Each image is decoded at roughly its on-screen size,
    refreshed sharper as you zoom in (the old copy stays until the new one lands), and images far
    off screen are released.
  - **Back to one image:** tap an image, pinch out past one-image size, or press back. Double-tap
    zooms to the tapped image, or back out to the whole folder. The image you came from is outlined
    in the accent colour, and the toolbar shows how many images the folder holds.

## 1.7.5+001 — 2026-09-26

### New since 1.7.4+062

Built on upstream Material Files **1.7.5** — the whole fork is now rebased onto it. No fork feature
changed in this build; everything below is what arrives from upstream, and how the fork carries it.

#### ⬆️ From upstream 1.7.5

- **Shizuku support.** Root-level file access can now go through Shizuku, replacing the old
  Sui-only file service — so rooted-style access works on phones that run Shizuku without Sui.
- **Stronger ZIP encryption.** Password-protected ZIP archives are now created with **AES-256**
  instead of the weak legacy ZipCrypto.
- **Background file operations use the `specialUse` foreground-service type**, so a long copy or
  move over a slow network share is no longer cut off by Android's six-hour `dataSync` limit.
- **Targets Android 16 (API 36)**, up from API 34 in the previous fork line — the app is now drawn
  edge to edge under the status and navigation bars.
- **Text editor: saving no longer throws the cursor back to the start.**
- **Fixes:** the Shizuku service is now properly shut down; root access for `Android/obb` works;
  the regular toolbar can no longer grab focus while the selection toolbar is showing; radio-button
  text is aligned again.
- **New Danish and Galician translations**, plus refreshed ones across other languages.
- Updated libraries throughout (Material Components 1.14, libarchive, NDK 30).

#### 🧷 How the fork carries it

- **Still fully FOSS.** Upstream moved its Firebase Analytics/Crashlytics into a new initializer;
  the fork strips it again — no Google services, no crash reporting, nothing phoning home.
- **The in-app name stays 白い熊 書類管理** in the two new languages too.
- **Every fork feature rides along unchanged** — tabs, the 白い熊 UI theming, the custom open-with
  and share dialogs, the audio mini-player, XAPK support, EPUB covers, Export/Import and the
  保存復元/応用管理 automation contract v2.
- **Version line restarts:** `1.7.5+001`, version code `400001` — above every `1.7.4` build, so it
  installs as a normal upgrade.

## 1.7.4+062

### New since 1.7.4+060

Built on upstream Material Files 1.7.4.

#### 🔐 Backed up with its data, onto a clean phone

- **白い熊 応用管理 can now back this app up *with* its settings, and put them back.** Without root
  nothing can reach another app's data, so a wiped phone used to mean reinstalling and setting the
  app up again from scratch. The APK and the data now travel together — the same result a rooted
  full-app restore would give.
- **It works where nothing has been configured yet**, which is the entire point of it. The backup
  app proves who it is with its **package name, its uid and its pinned signing certificate**, so
  there is no shared secret that had to be pasted in beforehand and therefore nothing to lose in
  the wipe.
- **The data moves through a file descriptor the caller opens**, not a folder path. That is what
  puts the backup *inside* 応用管理's encrypted, checksummed archive instead of sitting beside it in
  plaintext — and it means this app needs **no storage permission at all** on that route. All-files
  access is a per-app toggle a freshly installed app has not been granted, so the older path-based
  export would have failed on precisely the device a restore is for.
- **A restore can no longer be lost between “done” and the restart.** The backup app force-stops
  this one the instant a restore reports success, which can cut off a settings write that had not
  yet reached disk — a restore that reported success and was quietly gone. Every store is now
  flushed before the reply is sent.

#### ⏹ A headless export can be stopped

- **A long automated export can be cancelled from where it was started**, instead of running on to
  the end after the panel had stopped listening and delivering a backup nobody was waiting for.
- **A cancelled export leaves the backup folder exactly as it found it.** The archive is written
  under a temporary name and only renamed once it is complete, so an export that is stopped — or
  killed — no longer leaves behind a short file that is indistinguishable from a real backup until
  the day someone tries to restore from it.
- **Stopping is always safe.** A cancel that arrives when nothing is running, or after the export
  already finished, does nothing at all rather than reporting an error.

#### 🔓 Automation is on by default, with the token now optional

- **Automation ships enabled**, so this app is ready for a sister app's backup run without anything
  being switched on first — necessary for a phone being set up from scratch.
- **The authorization token became opt-in.** A new 「Use authorization token?」 switch, off by
  default, decides whether a caller must present one; the token row is hidden until it is asked
  for, so a long secret is no longer sitting under a switch that is not using it.
- **A token sent when none is required is ignored rather than rejected**, so a caller configured
  long ago keeps working instead of failing for a reason that looks like nothing.

#### 🧹 Fixes

- **Fixed: a reply that could go unheard.** The app never declared which sister apps it needed to
  see, which on modern Android can silently discard the reply to a completed export.
- **Fixed: a stale retry could kill the app.** A second automation request arriving with an
  already-finished job id could take the whole app down instead of being ignored.
- **Fixed: two exports at once.** A second export request arriving while one is running is now
  refused outright rather than both writing at the same time.

## 1.7.4+060

### New since 1.7.4+057

#### ➕ The new-item dialog gets its frame

- **Tapping “+” now opens a proper dialog.** The “File” and “Folder” entries used to float over the
  listing with nothing around them — bare labels and round buttons whose black fill was invisible
  against the black background, so they read as loose text dropped on top of the files rather than
  as a menu. They are enclosed now, in a single black box with a yellow border.
- **One frame around the whole thing**, labels and buttons together, rather than a border drawn
  around each row: it is one dialog, and it looks like one. The corners and border weight are the
  audio mini-player's, so the two things that float above the file list are the same shape.
- **The “+” button stays outside it**, keeping its own ring — it is what opens the dialog, not a
  part of it. The frame fades in and out with the entries as the button spins into “×”.
- **It follows the theme.** The box takes its fill and border from the same two 白い熊 UI page
  slots the button itself uses, so recolouring the new-item button recolours its dialog with it.

## 1.7.4+057

### New since 1.7.4+056

#### 📚 EPUB covers in the listing

- **An EPUB is listed under its own cover.** Books used to share one generic ebook icon, so a folder
  of them told you nothing until you read the filenames — while a PDF has always drawn its first
  page. Now the cover is pulled out of the book itself and shown as its thumbnail, in every listing
  view, at whatever thumbnail size that view uses.
- **Covers are found however the book declares them** — the modern EPUB 3 marking, the older EPUB 2
  one, and, for the many books that point at the *page* showing the cover rather than at the image,
  the cover image itself. Books that declare no cover at all keep the familiar ebook icon.
- **Wherever the book is stored.** The cover comes out of the file, so it needs nothing from the
  storage underneath: SMB, SFTP, WebDAV and encrypted volumes show covers just like internal storage
  and the SD card. (A PDF's first page still needs local or SAF storage.) Reading books over the
  network for thumbnails stays governed by the existing setting.

## 1.7.4+056

### New since 1.7.4+053

#### 📤 A share dialog you arrange yourself

- **Drag the rows of the share dialog into the order you want.** Long-press a row and drag it up or
  down; where you drop it is where it stays, for that share and every share afterwards. Until now
  the list was fixed — pinned apps first, then everything else alphabetically — so an app whose name
  starts late in the alphabet sat at the bottom of a long scroll forever.
- **Every row takes part**, not just the apps: the Termux script targets, the “AutoShare command…”
  entry and “Add Termux script…” can all be dragged wherever they are most useful.
- **A long press released without moving opens that row's own menu** instead — **Move to top**,
  **Move to bottom**, **Reset order**, plus **Edit** and **Delete** on a Termux target. Moving a row
  from the bottom of a long list to the top is one tap, no scroll-dragging. It is the same gesture
  the drawer's favorites already use.
- **Pin-to-top is retired** — dragging a row to the top is exactly what pinning did, and the two
  would only have fought over the same list. **Existing pins are kept**: they still define the
  starting arrangement, so the dialog opens looking just as it did until your first drag.
- **Rearranging while sharing one kind of file never scrambles another.** The order is remembered
  across all file types, but a dialog only ever lists the handlers of the type being shared, so
  saving *merges*: an app that isn't on screen stays anchored behind the row it used to follow.
- **A dragged Termux target moves everywhere it appears** — the script list itself is reordered, so
  the system-share tiles and the one-tap target follow the order you see in the dialog. This
  replaces the old “Move up” / “Move down” menu entries.
- The order rides along with **settings export/import**, like the rest of the share settings.

#### 👆 The full item menu on a long press

- **Long-pressing a file now pops up its whole menu** — Open with, Open in new tab, Cut, Copy,
  Delete, Rename, Extract, Share, Properties and the rest — instead of merely toggling the
  selection. In the grid views, which can hide the entire name row and the overflow button with it,
  the item itself had been the only thing left to touch and most actions were simply unreachable.
- **Select / Deselect leads that menu**, so the toggle the long press used to do is still one tap
  away — titled for whether the file is already selected, and hidden for items that cannot be
  selected at all.
- The menu anchors on the overflow button while it is on screen, and on the item itself otherwise.

Everything from 1.7.4+053 and earlier (below) is included in this build.

## 1.7.4+053

### New since 1.7.4+050

#### 📦 XAPK bundles, handled properly

- **An XAPK now shows the app's own icon in the listing**, the way an APK does, instead of the blank
  generic-file icon it used to get. The icon is read straight out of the bundle (its root
  `icon.png`) — `PackageManager` cannot parse an XAPK, so the icon an APK gets could never have come
  from there. A bundle without one simply keeps the plain icon.
- **XAPKs browse and extract like the ZIPs they are.** Tap one to look inside at the base APK, the
  split APKs and the OBB files, or extract it like any other archive — previously the app treated it
  as an unrecognised blob and offered neither.
- **One-tap install still works.** Set your split-APK installer as the open-with default for XAPKs
  and a tap goes straight there; without a default, a tap opens the bundle for browsing. Either way
  “Open with” from the long-press menu behaves as usual.
- The type is recognised as its own kind of file, so an “always open with” choice made for XAPKs
  binds to XAPKs alone — before, an XAPK counted as an unknown file, and setting a default for it
  would have hijacked every other unrecognised file on the device.

#### 🚪 Exit app

- **A new “Exit app” entry at the bottom of the navigation drawer**, below “About”. It quits
  outright — every tab of the window closes and the app leaves the recents list, so the next launch
  starts fresh instead of restoring where you left the drawer open.
- A window opened with **“New window”** is a separate task and stays open, and **background work is
  never killed mid-operation**: a running copy/move job or the FTP server carries on under its own
  notification.

#### 🎨 Launcher icon

- **The folder glyph on the launcher icon is 10% smaller** (90% of the masked icon, down from
  full-bleed 100%), so it sits more comfortably inside the adaptive-icon mask and the launcher's own
  shape. The themed (monochrome) icon and the legacy pre-Android-8 rasters were regenerated to
  match.

Everything from 1.7.4+050 and earlier (below) is included in this build.

## 1.7.4+050

### New since 1.7.4+47

#### 🔭 File names are shown in full

- **A long file name is never cut short any more.** In every listing view — **List, Compact,
  Column, Detailed** and **Wrapped** — the name now flows onto as many lines as it needs instead of
  being ellipsized on a single line, and the row grows to fit it. Names like
  `shiroikuma-rindenwa_6.3.0-alpha.2026-07-30.g5c0ed6a3+002_arm64-v8a.apk` or a long video title,
  which used to lose their middle to a `…` exactly where the version or the episode number sits,
  are readable at a glance.
- Wrapping **never invents a hyphen**: automatic hyphenation is off on the name, so every character
  you see belongs to the file name.
- **Wrapped** (the two-column view) loses its old two-line cap and shows the whole name too, and the
  additional views no longer force a trailing `…`.
- The **Grid** view is unchanged, and is now the only view that uses the **"File name ellipsize"**
  preference (start / middle / end / marquee) — there is nothing left to ellipsize elsewhere.

#### 📦 Packaging

- **The fork build counter is zero-padded to three digits** — this build is `1.7.4+050`, not
  `1.7.4+49`. Versions and APK file names now sort in build order in any file listing, matching the
  convention used across the 白い熊 apps. `versionCode` is unaffected (`390050`), and releases up to
  `1.7.4+49` keep the names they were published under.

Everything from 1.7.4+47 and earlier (below) is included in this build.

## 1.7.4+47

### New since 1.7.4+46

#### 🤖 Headless automation export

- **A sister app can now run this app's export for you, without opening it.** 書類管理 answers the
  白い熊 family's state-export contract, so 自由作業盤's 保存復元 project can back up every app on the
  phone in one run: it fires a token-gated broadcast, the app exports itself in the background and
  replies with the written path, the exact byte count, a human-readable size and the number of
  categories.
- **Two intents**, both exported and gated by a shared secret rather than a permission (the caller
  can't hold one): `shiroikuma.shoruikanri.action.EXPORT_STATE` runs the export — with an optional
  absolute **target directory** that overrides the configured one, and an optional **`items` list**
  to export only some categories — and `…action.LIST_CATEGORIES` enumerates the categories so the
  caller can offer a picker.
- **Live progress with real numbers, never a percentage** — the export broadcasts `区分 3/8 —
  App settings` as it goes (with the structured current / total / unit alongside), so the calling
  task can show what is actually happening.
- **The gate lives in the UI page's Export / Import section**, right below the existing rows: an
  **Automation export** switch — **off until you turn it on**, and nothing answers before you do —
  and an **Automation token** row that shows the secret abbreviated, **copies it whole on tap** and
  regenerates it on demand. The token is kept in its own device-local store that belongs to no
  export category, so it can never travel inside a backup ZIP.
- **One export core, two callers** — the automation path runs exactly the same category ZIP the
  Export / Import panel writes, so a headless backup is a normal, restorable one.
- **Backup file names now follow the 白い熊 family convention**:
  `shiroikuma-shoruikanri_2026-07-25_22-31-05.zip` — no version, no `-export` infix, no decoration,
  and always exactly one ZIP per app, so every app's backups sort and read uniformly in one folder.
  Backups written by earlier builds are still recognised as ours.

Everything from 1.7.4+46 and earlier (below) is included in this build.

## 1.7.4+46

### New since 1.7.4+43

#### 💾 Settings Export / Import

- **Every setting in the app can now be exported and imported**, from the new **Export / Import**
  section at the top of the UI page. The export is a single ZIP of **plain, type-tagged JSON files —
  one per category** — plus your imported font files as real files and a manifest; nothing binary,
  nothing opaque.
- **Eight selectable categories** cover everything settable: **UI theme** (colours · fonts, with the
  font files), **separators & grid styles**, **app settings**, **storages & bookmarks**,
  **per-folder view & sort**, **open tabs**, **share** (Termux scripts · pinned targets), and
  **open-with defaults**. One checklist drives both directions — export saves the ticked categories,
  import applies the ticked categories the chosen ZIP contains (absent ones are skipped).
- **A persisted export directory** (picked with the app's own directory picker) enables **one-tap
  export**; the panel — and the UI page itself, on every open — shows the **latest export** found
  there, with red warnings when the folder is unset or empty. Export files are named
  `shiroikuma-shoruikanri-<version>-export_<timestamp>.zip`.
- **Safe import semantics:** merges per key — never clears — so device-local state survives; skips
  unknown keys and categories, so exports round-trip across app versions. After import, styling
  refreshes immediately and a **Restart now / Later** dialog offers the full reload.
- The panel is a bottom sheet in the sister-repo style: an inset yellow-bordered box, a tappable
  directory box, the category checklist, and **round pill buttons** — Cancel alone on the left,
  Import / Export on the right. Success ends in a **yellow-bordered info dialog**; acknowledging it
  closes the whole chain (dialog → panel → UI page). Failures toast and leave the panel open.

#### 🎨 UI page restyle (kxkb look)

- The whole UI page now follows the kxkb sister-repo visual system: **bold yellow section headings
  underlined exactly as wide as their text** (20 sp with a 2.5 dp underline; sub-sections 17 sp with
  1.5 dp), an **edge-to-edge 1 px yellow rule** separating consecutive sections, and a tightened
  **36/54/72/90 dp indent ladder** (18 dp per nesting level) replacing the old 72 dp jumps — deep
  controls no longer crawl across the screen.

#### 🧰 Toolbar

- **Long-press the overflow (⋮) button — top-right on the main page — to open the UI page**, same
  as the existing long-press on the drawer (hamburger) icon on the left. The selection-mode
  toolbars keep their black/yellow tooltip on long-press.

#### 🛠 Fixes

- **No more phantom errors when navigating quickly on slow (e.g. SFTP) folders.** Starting a new
  folder load cancels the previous one; the cancelled load's interrupt used to surface as an error
  flash — an error the app caused itself — and a slow stale load could even overwrite a newer
  listing. Superseded loads now discard their outcome entirely.

Everything from 1.7.4+43 and earlier (below) is included in this build.

## 1.7.4+43

### New since 1.7.4+42

#### 🗂 Tabs & favorites

- **Folder tabs show bookmark names.** A tab sitting at a bookmarked folder now titles itself with
  the bookmark's name — including a custom name given via long-press → rename in the drawer —
  instead of the folder's literal directory name. **Renaming a bookmark updates any open tab's
  title immediately**; navigating into a subfolder shows that folder's own name again, as before.

Everything from 1.7.4+42 and earlier (below) is included in this build.

## 1.7.4+42

### New since 1.7.4+37

#### 🎵 Built-in audio mini-player

- **Play audio in-app.** Tapping a voice recording, `.m4a` or other audio file opens a small
  **floating mini-player** docked at the bottom — not a full-screen player — so the file list stays
  visible and usable behind it (non-modal: no dimming, and touches pass straight through to the list).
- Three rows: **filename + close**, a **seek bar**, and **current time · play/pause · duration**. It
  auto-plays on open, rewinds to the start when it finishes, and **playback survives rotation** (the
  `MediaPlayer` lives in a ViewModel). Closing it (the ✕ or Back) stops and releases playback; only
  one track plays at a time, and it floats over the list across tab switches.
- Plays **any provider path** — local recordings and, via the file provider, remote / SAF sources.
  Tapping uses the mini-player by default, but a **remembered open-with default still wins**, and
  long-press → **Open with** → an external player still works (and can be set as the default).
- **Themeable** from the UI page: a new **Audio player** slot group — background, title, time and
  controls — with the **title and time** carrying their own font family / weight / size.

#### 🔭 Per-folder listing view

- The listing view (**List / Grid / Compact / Column / Detailed / Wrapped**) is now remembered
  **per folder** instead of per tab. Change the view in a folder and it sticks to **that folder
  only**; navigating away — including **Back** — restores each folder's own remembered view, falling
  back to **List** where you've set none. (This supersedes the earlier per-tab listing view.)
- **Fixed stale check marks** in the view menu: after switching views the previously selected ones
  stayed ticked (the six view items were independent checkboxes, so the marks piled up) — now only
  the active view is checked.

#### 🎨 Theme system (skui)

- **Black/yellow long-press tooltips.** The long-press tooltips on the toolbar buttons (e.g.
  **"More options"** on the overflow) now match the theme — a **black popup with a yellow border and
  yellow text** — instead of the platform's light box. The platform tooltip background is a private
  attribute that can't be themed in XML, so the fork suppresses it and draws its own; this covers the
  main toolbar and the selection-mode action toolbars.

Everything from 1.7.4+37 and 1.7.4+36 (below) is included in this build.

## 1.7.4+37

### New since 1.7.4+36

#### 📋 File operations

- **Copy/Cut now survives Back.** With a paste pending (the paste icon showing top-right in the
  overlay toolbar), **Back navigates the filesystem** — up the directory tree — instead of cancelling
  the pending copy/cut. The selected files stay armed for paste while you browse to the destination,
  so Back is pure navigation again.
- **Long-press the paste icon to cancel** a pending paste (the overlay toolbar's close button still
  cancels it too). The plain selection action mode is unchanged — Back there still clears the
  selection.

Everything from 1.7.4+36 (below) is included in this build.

## 1.7.4+36

First public release. Everything below is what this fork adds to (or changes from) stock Material
Files 1.7.4.

### 🔒 Encryption — gocryptfs volumes, in-app

- A JNI-backed NIO2 `FileSystemProvider` over **libgocryptfs** — browse, read and write encrypted
  **gocryptfs** volumes like any other location, with **no FUSE and no root**.
- `provider/gocryptfs/`: a `GocryptfsVolume` JNI client (wrapper adapted from DroidFS) plus
  `GocryptfsStat` / `GocryptfsEntry`; a read/write provider (list / stat / read, and
  write / truncate / mkdir / delete / rename / copy / move) over a 128 KiB-chunked seekable channel,
  with `LocalWatchService` notifications so listings auto-refresh. Registered in `FileSystemProviders`.
- Native libraries vendored in `jniLibs/arm64-v8a` (the `libgocryptfs.so` engine + a
  `libgocryptfs_jni.so` bridge, built in the `shiroikuma-gcfs` sister project); ProGuard keeps the
  JNI-constructed client types (invisible to R8).
- **Unlock / lock from the address row.** A padlock button sits left of the address-line hamburger:
  on a cipher directory (a real path whose listing contains `gocryptfs.conf`) it shows an open
  padlock and prompts for the password to unlock and navigate into the decrypted tree; inside an
  unlocked volume it shows a closed padlock that locks (navigates back to the cipher dir, then closes
  the native session). Hidden everywhere else, so it never prompts off a volume.
- **Path diagnostics** on breadcrumb long-press: URI / scheme / provider, a native stat & access
  probe, and the storage-volume list.

### 🗂 Tabs & navigation

- **Multi-folder tabs.** `FileListActivity` is a tab host — one full `FileListFragment` per tab,
  switched via `FragmentManager` attach/detach. The tab strip only appears with two or more tabs, so
  single-tab use looks stock; pick mode stays single-tab.
- **Folder-style tab bar** (`SkFolderTabBar`), between the toolbar and the breadcrumbs: stacked paper
  folders — a rounded border running under the inactive tabs, up and over the active one and slanting
  down on its right, with shaded outlines behind.
- **Reorder, swipe, favorite.** Long-press a tab and drag to rearrange; release without moving to add
  that folder to the favorites. Horizontal flings in the folder body switch to the adjacent tab,
  wrapping around at the ends.
- **Persistent tab set.** The open tabs (paths + selection + per-tab view) survive restarts, reboots
  and app updates via a parceled preference; explicit intents open on top of the restored set.
- **Per-tab listing view.** Each tab keeps its own view (`TabInfo.viewType`), which wins over the
  global / path-specific setting, persists with the tab set, and is inherited by tabs opened from it;
  tabs with no explicit choice follow the stock setting.
- "Open in new tab" in the file context menu, "New tab" in the overflow. Back closes the current tab
  (when more than one is open) once the tab itself no longer handles it.
- The navigation drawer no longer swipe-opens (it conflicted with the tab swipe) — it opens from the
  top-left icon and unlocks while open. The app bar no longer lifts on scroll (kept the surface from
  greying under the address bar).
- Each fragment saves its last visited path and prefers it over the args path when recreating the
  trail, so tabs restore their location after process death.
- Fixed a latent upstream bug exposed by attach/detach (`onActivityCreated` re-running with a null
  `savedInstanceState` on re-attach would duplicate the `NavigationFragment` — now it looks the child
  up), and a new-tab crash (`effectiveViewType` read the view-type `MediatorLiveData` before it was
  active; it now falls back through `skTabViewType` → `viewTypeLiveData.value` →
  `Settings.FILE_LIST_VIEW_TYPE` until the live data delivers).

### ⭐ Favorites (bookmarks)

- Moved to the **top** of the drawer and made drag-rearrangeable in place via an `ItemTouchHelper`
  (order persists); a long-press released without movement opens the existing rename/delete dialog.
- A long-press on a folder tab adds that folder to the favorites.

### 🎨 Black & yellow theme system (skui)

- A pure-**black** background with pure-**yellow `#FFFF00`** text, icons and borders across the whole
  app. `ThemeOverlay.Sk` (applied in `AppActivity`, default on) forces black surfaces and yellow
  `colorPrimary` / `Secondary` / `Accent` / `colorControlActivated` on every activity, dialog and
  menu; elevation overlays are disabled (they tinted elevated surfaces translucent-yellow) and popup
  menus get a solid black, yellow-bordered background.
- The **`skui/` engine**: `SkThemeSlot` colour slots in eight groups with two-tier inheritance from a
  Background / Accent / Text foundation; per-text-element fonts (importable `.ttf`/`.otf` — family,
  weight, size) with a picker that renders each font in its own glyphs; a colour picker with swatches
  and hex; file-list icon size and inter-file padding. All stored in the `sk_ui` preferences with a
  generation counter for cheap re-styling.
- The **白い熊 書類管理 UI page** (`SkUiActivity`): a section → subgroup → item cascade with deep
  indents, colour / text / slider / switch / value rows and live previews, opened from a new top entry
  in Settings. A one-time migration rewrites earlier material-yellow slot overrides to pure yellow.
- **Black, yellow-bordered dialogs everywhere** via a drop-in `SkMaterialAlertDialogBuilder` at every
  call site (M3 surface-container roles forced black, `colorOnSurfaceVariant` /
  `textColorAlertDialogListItem` pointed at yellow; AppCompat preference dialogs themed via
  `alertDialogTheme`).
- **Themed toasts**: `showToast` routes through `SkToast` — black background, yellow text and border.
- **Black/yellow speed-dial**: the new-item button is a black circle with a yellow ring and a yellow
  plus (a 2 dp ring drawn as the button's foreground, closed and opened).
- The internal **image viewer**'s toolbar chrome (back arrow, title, menu) is explicitly yellow.
- **Rebranded launcher icon**: a solid `#000000` field with upstream's folder glyph traced in
  `#FFFF00` scaled to the full masked icon — new adaptive layers (`launcher_icon_foreground_sk` /
  `launcher_icon_monochrome_sk`, leaving upstream's untouched) plus regenerated legacy rasters.
- **白い熊 書類管理 name everywhere**: launcher label via `sk_launcher_name`, and the in-app `app_name`
  set to 白い熊 書類管理 as a single untranslatable value (per-locale overrides removed) so About,
  notifications and every in-app surface use the fork name in all languages.

### 🔭 Listing views & per-folder styling

- **Six listing views** from a new view menu (the 3×3-grid icon between sort and overflow): **List**,
  **Grid**, **Compact** (name only), **Column** (name + right-aligned date/time), **Detailed** (exact
  size, date/time, POSIX attributes) and **Wrapped** (two columns with wrapping names). The added
  views always ellipsize with trailing dots; icon size and inter-file padding follow the UI-page
  sliders (rows shrink to `wrap_content`, so padding 0 means no gap between files).
- **Grid styling** — text size plus a full `GRID_TEXT` font slot (grid names get their own font and
  colour, separate from the list), image width and height, horizontal/vertical padding (down to 0),
  the image-to-name gap (down to 0), a text-over-image overlay (the name floats over the bottom of the
  photo with no background, for seamless photo walls) and a show-file-name toggle. Global defaults
  live in the UI page's Grid view subgroup with a live preview cell; the column count follows image
  width + padding.
- **File separators** — `SkSeparators` thickness (0 = none) and colour per listing view, with global
  defaults in the UI page's Separators subgroup. Drawn as a `RecyclerView` decoration: a line under
  every row/cell plus vertical lines between columns in multi-column (Wrapped) views, meeting the
  horizontal lines into a closed lattice.
- **Per-folder overrides** — a hamburger at the right of the address line opens a bottom sheet with
  live sliders/toggles, view-aware (grid controls in grid view, separator controls elsewhere). Values
  are stored per path (`sk_grid_styles`), so a folder opens with its style in any tab and after
  restarts/reboots/updates; Reset reverts the folder to the globals.

### 📂 Open-with

- `SkOpenWithDialog` replaces the system chooser: every handling app with its icon, the current
  default marked, an **"always use for this type"** checkbox that remembers the app per MIME type
  (`SkOpenWith` prefs), an **"Open as…"** entry to re-choose among another type's handlers, and a
  neutral button that forgets the default.
- Plain opens consult the remembered default first (cleared automatically if the app is gone); APK
  taps check it before upstream's install/view handling, so a remembered installer bypasses the
  prompt.

### 📤 Sharing & Termux integration

- A **custom share dialog** (`SkShareDialog`) replaces the system share sheet for file-list shares —
  every handler with its icon, long-press to pin/unpin (pinned sort to the top), and shared URIs
  granted to the chosen app explicitly so apps that read the file asynchronously still can.
- **AutoShare**: an "AutoShare command…" row opens AutoShare's own command chooser.
- **Termux script targets** (`SkTermux`): user-defined one-click targets, each running a chosen Termux
  script via `RunCommandService` with the selected file's real path(s) as command-line arguments
  (`$1`, `$2`…); long-press to move/edit/delete. Requires Termux's `allow-external-apps=true` and the
  new `com.termux.permission.RUN_COMMAND`.
- **Inbound system-share → Termux**: 白い熊 書類管理 receives `ACTION_SEND` / `SEND_MULTIPLE` and routes
  the shared file(s) to a Termux script (`SkShareReceiverActivity`), resolving each URI to a
  Termux-readable real path (a readable shared-storage path, else a copy staged under a settable
  folder, default `/storage/emulated/0/tmp`).
- **One-tap share tiles**: because some launchers (EMUI) group every `SEND` target of an app under one
  tile, the app exposes exactly **one** `SEND` tile (`SkShareShortcuts` toggles component-enabled
  state) — one-target mode fires the first script directly (`SkShareSlot1`), multi mode opens the
  in-app chooser (`SkShareChooser` alias). The upstream 「保存」 `SaveAsActivity` SEND tile is hidden
  whenever scripts exist; dynamic Direct-Share shortcuts are also published.
- New UI rows (共有 → Termux): the one-tap / multi toggle (default one-tap) and the staging-folder path.
- **Selection action-mode reorg**: Delete moved to the left and isolated by a transparent spacer so it
  isn't mis-tapped; Share and Select-all are visible icons on the right.

### 🔤 Sorting

- A new per-folder **"Name (literal)"** sort mode (`FileSortOptions.By.NAME_LITERAL`, appended last so
  persisted ordinals stay valid): it compares names with a plain `Collator`, so digit runs sort by
  character (`[06]`, `[3070]`, `[6473]`…) instead of by numeric magnitude. The default numeric-aware
  "Name" is unchanged.

### 📋 File operations

- **Paste from the top toolbar.** After Copy/Cut, the pending paste now appears top-right in the
  overlay toolbar (in place of the Copy/Cut icons) rather than in a bottom action-mode bar; the
  toolbar's close button clears whichever it is showing, and the `v` paste shortcut still works. The
  bottom bar is now used only for pick mode (create file / open directory).

### 🛠 Build, identity & FOSS strip

- **NONFREE strip** — removed Firebase Analytics/Crashlytics: the Google-services and Crashlytics
  Gradle plugins, the `firebaseCrashlytics` release option, the Firebase dependencies, the Crashlytics
  initializer and the privacy-policy entry; deleted `google-services.json` and `nonfree/`. A clean
  FOSS build (and required anyway — the google-services plugin refuses the changed application ID).
- **Side-by-side identity** — installed app ID `shiroikuma.shoruikanri` so the fork coexists with
  upstream; the code namespace stays `me.zhanghai.android.files`, and the provider authorities follow
  the app ID.
- **Fork versioning** — `VERSION_NAME` / `VERSION_CODE` track upstream (1.7.4 / 39); `BUILD_NUMBER` is
  our increment. `versionName = "<VERSION_NAME>+<BUILD_NUMBER>"`,
  `versionCode = VERSION_CODE * 10000 + BUILD_NUMBER`. Native libraries restricted to **arm64-v8a**.
- **`buildApk` Gradle task** — `assembleRelease` (signed via the gitignored `signing.properties`),
  copies the APK to `~/tmp/shiroikuma-shoruikanri_<version>_arm64-v8a.apk`, then bumps `BUILD_NUMBER`
  for the next build.
- **Dependency fix** — use the lowercase JitPack group `com.github.bitfireat` for `dav4jvm` (the
  mixed-case path 404s on a fresh resolve).
- **Fork docs & tooling** — `CLAUDE.md` (fork workflow, customization table, hard rules) plus the
  `build-apk`, `upstream-new-version` and `publish-version` skills.
