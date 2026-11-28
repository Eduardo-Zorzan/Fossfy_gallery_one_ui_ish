# Fossify Gallery – One UI-ish

<img alt="Logo" src="graphics/icon.webp" width="120" />

An unofficial fork of [Fossify Gallery](https://github.com/FossifyOrg/Gallery) that redesigns the main screens to look and flow like Samsung's One UI Gallery, while keeping everything that makes Fossify good: offline, open source, no ads, no trackers.

> This project is not affiliated with Fossify or Samsung. All credit for the gallery itself (media loading, viewer, editor, settings, privacy features) goes to the [Fossify](https://www.fossify.org) team and the original Simple Gallery contributors.

## Why this fork exists

Fossify Gallery is one of the best privacy-respecting gallery apps on Android, but its home screen still uses a classic folder-first layout with a search toolbar. Anyone coming from a Samsung phone misses the One UI Gallery flow: a photo timeline as the home screen, a big title that collapses as you scroll, a floating bottom bar, and a quick-access menu.

I wanted that experience without giving up a FOSS, offline gallery. This fork changes only the UI layer. It does not fork `org.fossify:commons`, it keeps the user's own color theme, and it sends no network traffic unless you turn on the optional map preview.

## Screenshots

<div align="center">
<img alt="Photos timeline" src="graphics/screenshots/photos.png" width="30%">
<img alt="Collapsed header while scrolling" src="graphics/screenshots/photos_collapsed.png" width="30%">
<img alt="Albums grid" src="graphics/screenshots/albums.png" width="30%">
</div>
<div align="center">
<img alt="Menu panel" src="graphics/screenshots/menu.png" width="30%">
<img alt="Selection mode" src="graphics/screenshots/selection.png" width="30%">
<img alt="Viewer info sheet with map" src="graphics/screenshots/info_sheet.png" width="30%">
</div>

<sub>Screenshots use generated sample images. The location shown is a public landmark.</sub>

## What's different from upstream

- **Single home screen with bottom tabs:** Photos, Albums and Menu replace the old folder list as the launcher screen.
- **One UI-style header:** a large title that takes about a third of the screen and collapses into a compact toolbar as you scroll.
- **Floating pill bottom nav** over the content. In selection mode it turns into the Share / Delete / More action bar.
- **Photos tab:** every photo and video in a timeline grouped by day ("Today", "Yesterday", dates). Pinch to switch between day and month views. Videos show a duration badge, and a scroll-to-top button appears after scrolling.
- **Albums tab:** a rounded 3-column grid with the album name and item count over the thumbnail. Opening an album pushes its contents in place, with the bottom nav hidden.
- **Selection mode:** a checkbox on each day header selects the whole day, plus "Select all / N selected / Cancel" in the top bar.
- **Menu panel:** shortcuts to Videos, Favorites, Recents, Trash, Hidden folders and Settings.
- **Viewer info sheet:** swipe up (or tap ⓘ) in the viewer to see the date taken, the place name, an "Open in maps" link, file details and an optional map preview. Location comes from EXIF for images and from container metadata for videos.
- **Opt-in map preview:** an OpenStreetMap preview ([osmdroid](https://github.com/osmdroid/osmdroid)), off by default. It is the only feature that uses the `INTERNET` permission, and only while it is enabled.
- **Pure black** is the default background on fresh installs. Your Fossify color theme (background, text, accent) is still respected.

Everything else (the photo editor, recycle bin, app lock, EXIF stripping, format support, widgets and pick-image flows for other apps) is upstream Fossify Gallery.

The full design notes, specs and task list are in [`openspec/changes/one-ui-gallery-redesign`](openspec/changes/one-ui-gallery-redesign).

## How it was built

This redesign was built with the help of [Claude Code](https://claude.com/claude-code), Anthropic's AI coding assistant, which was used for planning the changes, writing the code, and testing on a real device.

## Building

```bash
./gradlew assembleFossDebug
adb install app/build/outputs/apk/foss/debug/gallery-51-foss-debug.apk
```

The app installs as `io.github.eduardozorzan.gallery` (debug: `io.github.eduardozorzan.gallery.debug`), so it can sit next to the official Fossify Gallery.

## Original project

- Upstream repository: https://github.com/FossifyOrg/Gallery
- Fossify website: https://www.fossify.org
- Get the official app: [Google Play](https://play.google.com/store/apps/details?id=org.fossify.gallery) · [F-Droid](https://f-droid.org/en/packages/org.fossify.gallery/) · [IzzyOnDroid](https://apt.izzysoft.de/fdroid/index/apk/org.fossify.gallery)
- Community: [Reddit](https://www.reddit.com/r/Fossify) · [Telegram](https://t.me/Fossify)

## License

Like upstream, this fork is licensed under the [GNU General Public License v3.0](LICENSE).
