# Proposal

## Why

Fossify Gallery's main screens follow a classic folder-first layout with a search toolbar, which feels dated next to Samsung One UI Gallery: a photo timeline, a large collapsing title, a floating bottom nav and a quick-access menu. This fork aims to give Fossify that One UI look and flow while keeping its offline, privacy-first behavior and the user's own color theme.

## What Changes

- **BREAKING (UI):** `MainActivity` (folders) and the "show all" mode of `MediaActivity` are replaced as the launcher screen by one host activity with bottom-nav tabs: **Photos**, **Albums**, **Menu**. There is no toggle back to the old layout.
- A One UI-style header: a large title filling about a third of the screen that collapses into a compact toolbar with action icons as the user scrolls.
- A pill-shaped bottom nav floating over the content; in selection mode it turns into the action bar.
- **Photos tab:** all media in a timeline grouped by day ("Today", "Yesterday", dates). Pinching switches between day and month views and changes the column count. Videos show a duration badge, and a scroll-to-top button appears after scrolling.
- **Albums tab:** a rounded 3-column grid with album name and count laid over the thumbnail. Opening an album pushes its contents inside the host with the bottom nav hidden.
- **Selection mode:** checkboxes on day headers select a whole day; the top bar shows "Select all / N selected / Cancel"; the bottom nav becomes Share / Delete / More.
- **Menu panel:** a rounded grid of shortcuts to existing features: Videos, Favorites, Recents, Trash, Hidden folders (the "private album") and Settings.
- **Viewer info sheet:** swiping up in the photo/video viewer opens a sheet with date taken, place name, an "Open in maps" link, an optional map preview and file details. It reads location from EXIF for images and from container metadata for videos.
- **Opt-in map:** a new setting, off by default, shows an OpenStreetMap preview in the info sheet. This adds the `INTERNET` permission, which is used only while the setting is on.
- Theming keeps Fossify's user-chosen colors (background, text, accent), with pure black as the default background for the new screens.
- Not included: the Collections tab (ML stories, documents, places), cloud sync promotions, the editor "Studio", and captions.

## Capabilities

### New Capabilities
- `host-navigation`: the single host screen, its collapsing header, floating bottom nav, tab switching, back-stack behavior for opened albums, and the reduced mode used when another app is picking an image.
- `photos-timeline`: the Photos tab's date-grouped media grid, day/month pinch zoom, video badges and scroll-to-top.
- `albums-grid`: the Albums tab's rounded album grid, its actions, and opening an album's contents.
- `selection-mode`: multi-select across the timeline and album contents, including day-level selection and the action bar that replaces the bottom nav.
- `menu-panel`: the Menu tab's shortcut grid and where each shortcut leads.
- `media-info-sheet`: the viewer's swipe-up details sheet, place-name lookup, open-in-maps, and the opt-in map preview.

### Modified Capabilities
<!-- No existing specs in openspec/specs/. -->

## Impact

- **Code:** `MainActivity.kt` and `MediaActivity.kt` logic moves into fragments (`AlbumsFragment`, `MediaFragment`) under a new host activity. `MediaActivity` stays as a thin wrapper for the widget (`MyWidgetProvider`), shortcuts and external intents. `SplashActivity`, `SetWallpaperActivity`, `PhotoVideoActivity` and `DirectoryAdapter` launch targets change. `ViewPagerActivity`/`ViewPagerFragment` gain the info sheet.
- **Layouts:** new host, tab and sheet layouts; `MySearchMenu` is replaced on the host screen only. Settings, the editor and the viewer toolbar keep the commons components.
- **Dependencies:** adds osmdroid for the map preview. No fork of `org.fossify:commons`.
- **Permissions:** adds `INTERNET`, used only when the map setting is enabled.
- **Settings:** new "Show map in details" option. The existing view-type, grouping and column settings are reused by the Photos and Albums tabs.
- **Risk:** splitting about 2,900 lines of activity code into fragments while keeping the pick-image, get-content and set-wallpaper flows working.
