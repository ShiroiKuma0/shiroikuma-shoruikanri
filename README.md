<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/launcher_icon.png" width="120" alt="白い熊 書類管理 app icon" />

# 白い熊 書類管理

## 書類管理 is read SHORUI-KANRI — “document management” in Japanese: a file manager built for keeping your documents in order, in private. :@)

**A black-and-yellow, tab-driven file manager — with encrypted gocryptfs volumes built right in.**

A fork of [Material Files](https://github.com/zhanghai/MaterialFiles) with **major additions**:
in-app **gocryptfs** encrypted volumes (no FUSE, no root), **multi-directory tabs**, a full
**black/yellow theme system**, **six listing views** with per-directory styling, a **progress box with speed and time left** for
every extraction, copy, move and pack, an **image viewer that
pinches out into a zoomable wall of the whole directory**, a **built-in audio mini-player**, a **disk-usage view** that finds what fills the storage, a **clean-old-versions** timeline that clears superseded builds, **one-tap quick targets** to send, copy or move the selection, a **search that reads the tags in file names** with filters to narrow it, **screenshots that open the page they were taken from**, a **custom open-with chooser**, **full settings export/import** that can be
**backed up with its data onto a clean phone**, and deep **Termux / share** integration.

Installs **side-by-side** with the official Material Files (app ID `shiroikuma.shoruikanri`).

**📥 Latest release: [`1.7.5+2026-10-15.07-33.g93c33396+072`](https://github.com/ShiroiKuma0/shiroikuma-shoruikanri/releases/latest)** — [all releases & APK downloads »](https://github.com/ShiroiKuma0/shiroikuma-shoruikanri/releases)

</div>

<!-- README screenshots / videos go here once captured. -->

---

## 🔒 Encrypted gocryptfs volumes, in-app

Open, browse, read and write **gocryptfs** encrypted volumes like any other directory — **no FUSE, no
root**. A JNI-backed file provider over `libgocryptfs` does the crypto in-process. On any cipher
directory a padlock appears next to the address bar: tap it, enter the password, and you’re inside
the decrypted tree; a closing padlock locks the volume again. Your encrypted documents stay encrypted
on disk and never leave the device.

## 🗂 Multi-directory tabs

Keep several directories open at once in a stacked **tab bar** drawn like paper dividers. **Drag** a tab to
reorder, **swipe** the file area to flip between tabs, and **hold** a tab for its menu: bookmark its
directory, open a new tab, close this one or all the others. The whole tab set — paths and selection — **survives restarts, reboots and app updates**.

## 🎨 Black & yellow, themed to the pixel

A pure-**black** background with pure-**yellow** text, icons and borders, everywhere — lists,
dialogs, menus, toasts, the image viewer, and the new-item button together with the framed dialog
it opens. Every button is an outlined **pill**, every switch an outlined pill with a dot, and every
menu a column of full-width pills whose **icons are coloured by what the row does** — open green,
write blue, share orange, delete red. A dedicated **UI page** lets you retune all of it: **170 colour
roles**, one for every separate thing on screen (picker with swatches + hex), **fonts** (import your
own `.ttf`/`.otf`, set family/weight/size), icon size and spacing — with live previews, folding
sections and a chip index you can drag to reorder the page. A **search field** finds any setting on
it, in every language the app offers, and takes you there; **“About this app”** shows exactly which
build you are running.

## 📦 Extract, copy, move and pack — with a real progress box

Every long file operation opens a **progress box** over the still-visible file list: a thick bar
(two with several files — this file, and the total), sizes, **speed**, **time left** and elapsed
time, with **Cancel** and **Hide** — hidden, the job lives on in its notification, and a tap brings
the box back. The **name of the item being produced can be edited while the job runs** and is
applied the moment it is complete. Archives are **extracted in a single pass** instead of being
re-read for every entry, which makes many-file and solid RAR archives far quicker. **A RAR split
over several volumes** opens from any of its parts and unpacks from all of them — padded volumes
included — while the box names the part being read. **Packing works
like copying:** select, tap the pack icon, walk to the target directory, tap **Pack here**.

## 🔭 Six listing views + per-directory styling

**List, Grid, Compact, Column, Detailed** and **Wrapped** views — and each **directory remembers its own
view**, restored as you navigate (Back included), defaulting to List. **File names are shown in
full**: a long name wraps onto as many lines as it needs instead of losing its middle to a `…`, so
build numbers, dates and episode numbers stay readable. In the **grid** the type icon and ⋮ sit on
the photo's bottom corners, so the name gets the **tile's whole width** on a line of its own —
shrunk to fit, cut in the middle only as a last resort. Style the grid to taste — image
size, padding down to zero, a name-over-photo overlay for **seamless photo walls**, or no names at
all — and set **row/column separators** as a clean lattice. Every tweak can be a **global default**
or a **per-directory override** from a sheet on the address line, remembered per path.

## 📂 A smarter Open-with

An in-app open-with chooser that shows every handler with its icon and lets you **remember a default
per file type** — with an “Open as…” escape hatch and a one-tap “forget default”. Remembered
installers even bypass the APK prompt. No more wrestling with the system chooser.

## 💾 Full settings export / import

Everything settable in the app — theme colours and fonts (including your imported font files),
separators and grid styles, app settings, storages and bookmarks, per-directory views and sorting, open
tabs, share targets and open-with defaults — exports to a **single ZIP of plain JSON**, split into
**selectable categories**. Set an export directory once and it's **one-tap export** from then on, with
the latest export shown right on the UI page. Import merges category-by-category — take a whole
setup, or just the theme — and never wipes what it doesn't touch.

And it runs **headlessly** too: a sister app's backup task can trigger the very same export — pick
the target directory and the categories, watch **real counts** stream back as it writes
(`区分 3/8 — App settings`, never a percentage), and get the path and exact size in reply. A long
export can be **stopped from where it was started**, and a cancelled one leaves the backup directory
exactly as it found it. Automation ships **on**, with an optional **authorization token** for when
you'd rather it were closed.

## 🔐 Backed up with its data, onto a clean phone

Restoring a wiped phone used to mean reinstalling this app and then setting it up again from
scratch, because without root nothing can reach another app's data. Now **白い熊 応用管理 can back
this app up *with* its settings and put them back** — the APK and the data together, the same result
a rooted full-app restore would give.

It works on a phone where **nothing has been configured yet**, which is the whole point: the backup
app is identified by its **package name, its uid and its pinned signing certificate**, so there is
no secret to have pasted beforehand and nothing to lose in the wipe. The data moves through a **file
descriptor the caller opens** rather than a directory path — so it lands inside the encrypted, checksummed
backup instead of beside it, and this app needs **no storage permission at all** on that route.


## 📊 Disk usage — what fills the storage

A thin bar under every storage in the drawer and under the path row shows **used against
total** at a glance, red when space runs low. Tap it, and the **disk-usage screen** lists
what lies below, largest first, each row with its size, share and a bar: drill into
directories, or switch to the **largest files**, the **totals by type** (videos, images,
archives, app packages …) or the **old and big** files. Select, open in a tab, share or
delete right there — the totals correct themselves without a rescan. Scans are kept, so the
screen opens instantly with the last one, and the file list shows **directory sizes** from it.

---

## 🧹 Clean old versions
A directory full of app builds — `myapp_1.2.0+004_arm64-v8a.apk` beside `+005`, `+006` … —
cleans itself up from the ⋮ menu. Every build that a newer build of the same app replaces is
shown in a near-full-screen dialog, **one card per app as a timeline**: red trash dots for the
builds that go, a green shield for the one that stays, the app's own icon and name on top.
Each version is cut into **coloured chips** — version, base date, commit, build number — and
only the parts that differ are lit, so you see at once that `+124` goes and `+125` stays.
Untick what you want to keep; nothing is deleted without the red pill.

---

## 📲 Installed apps, as a directory
“Apps” in the drawer lists everything installed, icons and all, in the normal file list. Select, copy, paste anywhere — a plain app lands as an `.apk`, an app with split APKs as one `.apks` holding the base and every split, built on the fly. System apps are a switch away.

---

## 🖼 Images: flick through, then pinch out to the whole directory

Tap a PNG or JPEG and it opens in the **built-in viewer**, not whatever gallery the phone defaults
to — so a flick left or right moves to the **next image in this directory**, in the list's own order.
Pinch in and the picture shrinks into a **wall of every image in the directory**: zoom it smoothly
anywhere from one image to the whole lot, so you can sit at one-and-a-bit images with the
neighbour peeking in, and **drag the wall in any direction**. The wall reshapes itself to the
screen — a strip of a few pictures, or rows of many on a big unfolded display. Tap any image (or
pinch back out) to see it alone again.

## 🎵 Built-in audio mini-player

Tap a voice recording or `.m4a` and it plays **in-app** — in a small **mini-player** docked at the
bottom, not a full-screen takeover. The list stays visible and usable behind it, so you can keep
browsing while it plays. Filename, a seek bar, play/pause and the time read-out; it auto-plays,
survives rotation, and closing it stops playback. A remembered open-with default still wins if you'd
rather use another player, and the player's colours and fonts are tunable from the UI page.

## 🔎 A search that reads the tags in your file names

Name a file `Title (Author) -- [06][277] (2019) 相撲.pdf` and everything after the last “ -- ” is
its **tags** — codes, years, words. The search understands them: `sumo -- [277] 2019` looks for
“sumo” in the name and for the code and the year among the tags; `-term` excludes, `a|b` is
either, a year finds every span that holds it, and a word goes through your **tag list**, so `sumo`
finds `相撲`. The tree is **walked once**, so every further keystroke narrows the result at once.
Results come **grouped by directory**, and a **filter head** under the toolbar narrows them: a
share bar of the kinds of file, chips for every code, year and tag with their counts, pins you
drag into the row. **“Tags…”** edits the tags of one file or a whole selection without ever
overwriting a name, and **“Tags of this directory”** counts them all.

## 🔗 Screenshots that remember where they came from

A screenshot filed by 白い熊 自由作業盤 carries the **link of the page, the app, the title and
the passages you highlighted**. The image viewer shows them in a **pull-up panel**, with pills to
**open the link**, copy the **quote** with its source, or read the text; the file list marks such a
picture with a small **link badge**, and the long-press menu opens the link directly. A link in a
picture is treated as untrusted text and passes one strict gate. **Sharing hands over a clean
copy** — no EXIF, no XMP, named by its time stamp alone.

## ⚡ Quick targets — send, copy or move in one tap

The places you send things to every day become **one-tap targets**: share to one app without the
chooser, run one Termux script, or **copy or move into a fixed directory**. They sit as a
**two-column block at the top of the long-press menu** and in a **quick bar of pills under the
toolbar** that grows to **as many lines as it needs** (you set the limit, and the size of the pills) —
each place with its own targets in its own order, **drag a pill to reorder it**. Every
target has its own name, icon and colour, with a small badge for its kind, and the kinds have their
own colours (blue send, yellow move, dim yellow copy). A quick move has **Undo** in the snackbar that
follows it. Long-press a file to select it, long-press it again for the menu.

A share target can even name **one device inside the app**: with 白い熊 魔法絨毯, one tap sends the
files to the paired PC without asking which device, and the transfer shows in a **small dialog over
the file list** instead of a second app taking the screen. Any other app can offer its destinations the
same way.

## 📥 One file dialog worth looking at

Saving, opening and choosing a directory share one **framed, almost page-size dialog** — when another
app asks, standing over that app, and inside 書類管理 itself. It has **five looks** from columns to
large tiles with real thumbnails, four orders, a menu of places with the directories you used last,
and the tools to make a directory or type a path. Its **search** works by name, by the tags in file
names or by regular expression, suggests tags while you type and narrows the result with the same
filters as the file list. **Fold or turn the phone** and it stays as it is, with the name, the search
and the marks.

## 📤 Share & Termux, your way

A custom share dialog you arrange yourself — every target an outlined pill with its own icon, in two
columns on a wide screen: **long-press any pill and drag it where you want it**,
and that order is remembered for every future share — the app you actually use is one tap away
instead of buried alphabetically. Add **one device or chat inside another app** as a pill of its own,
**hide** the apps you never share to, and **edit any pill**: its name, its colours, and its icon — a
glyph, the icon of any installed app, or a picture of yours. Alongside the normal apps it carries an **AutoShare** command
entry and **one-click Termux script targets** that run a script on the selected file’s real path. It
works the other way too: **share files from any app into 書類管理** and have them piped straight to a
Termux script, with one-tap share tiles.

## 🔤 Power-user touches

- **“Name (literal)” sort** — a per-directory mode that orders digit runs by character instead of
  numeric magnitude, for when you want strict lexicographic order.
- **Paste from the top toolbar** — the pending paste sits top-right where Copy/Cut were, not in a
  bottom bar. **Back keeps your copy armed** (it just navigates the filesystem); long-press the
  paste icon to cancel a pending paste.
- **Books show their covers** — an EPUB is listed under its own cover instead of a generic ebook
  icon, wherever it is stored, and a PDF has always shown its first page. A shelf of books looks
  like a shelf of books.
- **XAPK bundles, handled properly** — an XAPK shows the app's own icon in the listing instead of a
  blank file icon, and browses and extracts like the ZIP it actually is. Set a split-APK installer
  as its open-with default and a tap goes straight there; without one, a tap opens the bundle.
- **APKS and APKM bundles show their app icon too** — the icon is read out of the bundle's base
  APK, and a tap still hands the bundle to your split-APK installer.
- **Scan a package before installing it** — with 白い熊 応用管理 installed, a tap on an APK, XAPK,
  APKS or APKM opens its VirusTotal report first, and its Install button carries on from there.
  Choose Scan first, Install directly or Ask on the UI page; “Scan with VirusTotal” is also in
  the file menu.
- **“Exit app” in the drawer** — quit outright instead of backing out tab by tab: every tab closes
  and the app leaves recents, so the next launch starts fresh.
- **Long-press a file for its full menu** — the same menu the overflow button gives, Select /
  Deselect included, so every action stays reachable in the grid views that hide the name row.
- **FOSS & independent** — Firebase Analytics/Crashlytics stripped out, arm64-v8a, signed and
  released on its own, installed alongside the official app.

See [`CHANGELOG-shiroikuma.md`](CHANGELOG-shiroikuma.md) for the complete, detailed list of everything this fork adds.

---

## Built on Material Files

This project is a fork of [Material Files](https://github.com/zhanghai/MaterialFiles) by Hai Zhang
(installed as `shiroikuma.shoruikanri`, so it coexists with the official build). All upstream work —
the backported NIO2 file layer, Linux-aware file handling (symlinks, permissions, SELinux contexts),
archive support, the FTP/SFTP/SMB/WebDAV clients and the Material Design base — belongs to the
Material Files authors. See the [upstream repository](https://github.com/zhanghai/MaterialFiles) for
issues, contributing and the canonical source. The code remains under the [GNU GPL v3](LICENSE).

## Building

Requires **JDK 17+** and the **Android SDK**. On a machine whose default `java` is older, point
`JAVA_HOME` at a newer JDK:

```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildApk
```

`buildApk` produces a signed release APK (signing via the gitignored `keystore.properties`), copies it
to `~/tmp/` (never over an existing file), and raises the build number and version code. The
version names the upstream commit the fork is rebased on, e.g.
`1.7.5+2026-10-15.07-33.g93c33396+024`. See [`CLAUDE.md`](CLAUDE.md) for the fork’s layout.
