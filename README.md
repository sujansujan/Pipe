<p align="center">
  <img src="store/icon_512.png" width="96" alt="Pipe icon" />
</p>

<h1 align="center">Pipe</h1>

<p align="center">
  <strong>A fast, keyboard-first universal command palette for Android.</strong><br/>
  Search apps, shortcuts, contacts, recent files, bookmarks, Floccus sync, YouTube watch history, an offline dictionary, and custom web bangs — all from one lightweight floating prompt.
</p>

<p align="center">
  <a href="https://github.com/sujansujan/Pipe/releases/latest">Latest Release (APK + Dictionary Pack)</a>
</p>

---

## What Pipe Is (and Isn't)

**Pipe** is a **Raycast / Alfred / Spotlight–style command bar built specifically for Android thumbs**. Instead of bouncing between your app drawer, file manager, contacts, browser bookmarks, and calculator, you summon Pipe from anywhere (home widget, Quick Settings tile, Assistant gesture, or gesture app like UbikiTouch), type a few letters, and jump straight to what you need.

### Scope of the App
- **In scope:** Instant local-first search & launching across your phone (apps, deep app shortcuts, files & folders, contacts, system settings, bookmarks, Floccus `.xbel`, local YouTube watch history, on-demand offline dictionary, clipboard tools, timers/alarms, T9 calculator, and custom search-engine bangs).
- **Intentionally out of scope:** Pipe is **not** a full home-screen launcher replacement, **not** a web browser (it dispatches URLs cleanly to your preferred browser), and **not** a cloud-synced account service. Everything lives locally on your device in an ultra-light ~1.5 MB APK.

---

## Screenshots

| Floating Overlay (Bottom-Anchored) | Recent Files (`f recent`) | T9 Calculator (`=`) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01-overlay-bottom.jpg" width="240" alt="Floating overlay docked above keyboard" /> | <img src="docs/screenshots/02-recent-files.jpg" width="240" alt="Recent files sorted newest first" /> | <img src="docs/screenshots/03-calculator.jpg" width="240" alt="Built-in T9 calculator" /> |

| YouTube Watch History (`yth`) | Offline Dictionary (`def`) | Overlay Settings |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04-youtube-history.jpg" width="240" alt="Local YouTube watch history with resume timestamps" /> | <img src="docs/screenshots/05-dictionary.jpg" width="240" alt="On-demand offline dictionary" /> | <img src="docs/screenshots/06-settings.jpg" width="240" alt="Pipe overlay settings" /> |

---

## Key Features

### 1. Floating Overlay & Home Widget
- **Thumb-First Bottom-Anchored Mode:** Docks the search bar directly above your keyboard and grows results upward so the `#1` match is always closest to your thumb (switchable to top-anchored anytime).
- **Multiple Launch Triggers:** Home-screen search widget (1:1 visual match with overlay), Quick Settings tile, Digital Assistant (`ASSIST`) trigger, pinned overlay shortcut, or Android Share / Text Selection menu.
- **Zero-Bloat ASCII/Monospace UI:** Dracula, Alucard, Moss, and Lagoon palettes with adjustable glass opacity, corner radius, and background dim.

### 2. Universal Fuzzy Search & Custom Aliases
- One search box covers **installed apps**, **deep app shortcuts & app info**, **contacts**, **files & folders**, **Pipe bookmarks**, **Floccus bookmarks**, **system settings**, and **search pipes**.
- Assign a short `@alias` to **anything** (a file, a contact, a system setting, an app shortcut, a bookmark) to pin it to `#1` — with optional auto-launch on exact alias match.

### 3. Instant File & Recent Downloads Search (`f `)
- Two-phase storage indexer + **fast incremental `MediaStore` and hot-folder delta sync** (`Download/`, `DCIM/`, `Documents/`, `Pictures/Screenshots/`) so newly saved PDFs, APKs, photos, and screenshots show up within seconds.
- Empty `f ` and `f recent` (plus `f recent pdf`, `f recent apk`, etc.) list files **newest-first** with relative age (`just now`, `2m ago`, `3h ago`), inline folder peek, image preview, and one-tap share.

### 4. Contacts & Direct WhatsApp Messaging (`c `, `wa `, `wab `)
- Fuzzy-search contacts with one-tap **Call**, **SMS**, **WhatsApp**, and **WhatsApp Business** buttons.
- Message unsaved numbers directly without adding them to contacts: `wa 9841234567 hello` or `wab 9841234567 invoice`.

### 5. Local YouTube Watch History (`yth`)
- Captures watched videos and live playback timestamps (`&t=` resume) locally on your device from the apps **you explicitly allow** via the in-app **Choose Monitored Apps** picker (non-media notifications are always ignored).
- Supports importing Google Takeout (`watch-history.json` / `.html`), NewPipe, PipePipe, LibreTube, Grayjay, and FreeTube history.

### 6. Live-Linked Floccus Bookmarks (`fl `)
- Reads synced Floccus `.xbel` or Netscape `.html` files directly from storage (e.g. Google Drive / Syncthing / Nextcloud folders) and auto-reloads whenever the file changes, preserving folder paths as searchable tags.

### 7. Zero-RAM On-Demand Offline Dictionary (`def `)
- Uses a disk-based 2-letter byte-offset index (`RandomAccessFile`) so it uses **0 MB idle RAM** and answers lookups in milliseconds.
- Drop the optional `pipe-dict.tsv` from [Releases](https://github.com/sujansujan/Pipe/releases/latest) into `Download/` (or pick any `.tsv`, `.csv`, or `.json` dictionary file) and Pipe indexes it automatically.

### 8. Built-In Utilities
- **Arbitrary-Precision Calculator (`=` / `calc`):** `BigDecimal` math engine with a dedicated T9 keypad, tape history, percentage math (`200 + 10%`), and instant tap-to-copy.
- **Quick Timers & Alarms:** `timer 12m tea` or `alarm 6:30am workout`.
- **Clipboard Tools (`clip`):** Open copied URLs, strip tracking parameters (`utm_*`, `si=`, `fbclid`, `igshid`), save to bookmarks, or message a copied phone number.
- **Web Search Bangs (`s ` / direct keywords):** Built-in shortcuts like `g`, `yt`, `ytt` (YouTube Today), `ytw` (This Week), `ytm` (This Month), `w` (Wikipedia), `gh` (GitHub), `r` (Reddit), plus unlimited custom engines.

### 9. Full-State v3 JSON Backup & Restore
- Export and restore your **entire app state** in one JSON file: search pipes, bookmarks, search history, offline YouTube watch history, Floccus bookmarks snapshot & link, universal aliases, custom prefixes, excluded folders, usage counts, dictionary link metadata, and all theme/overlay/tracker preferences.

---

## Command Cheat Sheet

| Command | What It Does |
| :--- | :--- |
| `<anything>` | Unified fuzzy search across apps, contacts, files, bookmarks, settings & web fallback |
| `f ` or `f recent` | Show most recently modified files first (`f recent pdf` filters by keyword) |
| `f <name>` | Search all local files & folders |
| `d <name>` | Search folders only |
| `c <name>` | Search contacts (Call / SMS / WhatsApp / WA Business) |
| `wa <number> [msg]` | Open WhatsApp chat with an unsaved number (`wab` for WA Business) |
| `b <query>` | Search Pipe bookmarks (links, files, folders) |
| `fl <query>` | Search Floccus `.xbel` bookmarks & folder paths |
| `yth <query>` | Search local YouTube watch history (tap to resume at last timestamp) |
| `def <word>` | Look up a word in the on-demand offline dictionary |
| `app <name>` | Search installed apps & deep app shortcuts |
| `set <query>` | Jump to Android system settings or Pipe settings sections |
| `clip` | Smart actions on current clipboard (clean URL, bookmark, dial/WA, copy) |
| `=` or `calc` | Open built-in T9 `BigDecimal` calculator (or type `1250 * 1.13` inline) |
| `timer 10m [label]` | Start an Android countdown timer (`alarm 7:30 [label]` for alarms) |
| `yt <query>` | Search with any engine bang (`g`, `yt`, `ytt`, `ytw`, `gh`, `w`, `r`, etc.) |
| `+` or `add ...` | Quick-add a bookmark, search pipe, or contact inline |
| `rm <query>` | Quick-remove a bookmark, search pipe, or history entry |

_Every prefix (`f`, `c`, `b`, `fl`, `yth`, `def`, `app`, `set`, `clip`, `hist`, `s`) is customizable in Settings._

---

## Installation

1. Download **`pipe-vX.Y.Z-release.apk`** from the [GitHub Releases](https://github.com/sujansujan/Pipe/releases/latest) page and install it.
2. _(Optional)_ For offline dictionary definitions (`def`), also download **`pipe-dict.tsv`** from the same release into your phone's `Download/` folder — Pipe detects and indexes it automatically.
3. Open **Settings → Index** to grant only the optional permissions for features you want to use.

---

## Permissions & Privacy Scope

Pipe is built as a sideloaded personal utility (not restricted by Play Store policy) with **no analytics, no telemetry, and no cloud account**:

| Permission | Used For |
| :--- | :--- |
| **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) | Searching local files/folders, reading Floccus `.xbel` files, and indexing local dictionary files. |
| **Contacts** (`READ/WRITE_CONTACTS`) | Fuzzy-searching contacts and quick-saving new contacts from Pipe. |
| **Notification Access** _(optional)_ | Capturing local YouTube watch progress (`yth`). Android grants this at the OS level; Pipe strictly filters in-app to only the apps you check in **Choose Monitored Apps** and ignores non-media notifications. |
| **Query All Packages** (`QUERY_ALL_PACKAGES`) | Launching installed apps, discovering deep shortcuts, and letting you choose your preferred browser. |
| **Set Alarm** (`SET_ALARM`) | Starting timers (`timer 10m`) and alarms (`alarm 7:00`) directly. |
| **Internet** (`INTERNET`) | Optional favicon fetching for search engines/bookmarks and optional YouTube video-ID resolution for `&t=` resume links (can be toggled off in Settings). |

---

## Building from Source

Pipe builds with **JDK 17** and **Gradle 8.7** (Android API 26–34, Kotlin + Jetpack Compose):

```bash
./gradlew :app:testReleaseUnitTest :app:assembleRelease
```

### Release Signing (Local & GitHub Actions)
- **Local:** Create an untracked `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` (or pass `PIPE_KEYSTORE_PATH`, `PIPE_STORE_PASSWORD`, `PIPE_KEY_ALIAS`, `PIPE_KEY_PASSWORD` as environment variables).
- **CI (`.github/workflows/build-apk.yml`):** Automatically runs unit tests, builds an R8-minified release APK signed with GitHub Secrets (`PIPE_RELEASE_KEYSTORE_BASE64`, `PIPE_STORE_PASSWORD`, `PIPE_KEY_ALIAS`, `PIPE_KEY_PASSWORD`), and builds the separate `pipe-dict.tsv` dictionary pack.
