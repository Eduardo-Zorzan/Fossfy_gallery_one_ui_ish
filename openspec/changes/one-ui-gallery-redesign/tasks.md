# Tasks

The project has no automated tests today. Pure logic introduced here gets JVM unit tests (group 1 adds JUnit). UI behavior is verified on a device or emulator against the spec scenarios named in each task. Every group must also pass `./gradlew detekt lintFossDebug assembleFossDebug`.

## 1. Setup

- [x] 1.1 Add JUnit to `app/build.gradle.kts` and `gradle/libs.versions.toml` with one placeholder test, and verify `./gradlew testFossDebugUnitTest` runs green
- [x] 1.2 Add the osmdroid dependency and the `INTERNET` permission, and verify `assembleFossDebug` and `assembleGplayDebug` build and the merged manifest lists `INTERNET`
- [x] 1.3 Define the shared dimens and color helpers (header expanded height, pill bar height/radius, card radius, surface tint derived from the user's background color), and verify they build and preview in a light and a dark color setting

## 2. Extract fragments behind the current activities

- [x] 2.1 Create `HostContract` (set title, set menu, enter/exit selection, picker mode) and `MediaFragment(path)`, moving the media loading, adapter, zoom and refresh logic out of `MediaActivity`; then make `MediaActivity` a thin host of `MediaFragment`, and verify opening a folder, Favorites, Recycle bin and the home widget behaves as before
- [x] 2.2 Create `AlbumsFragment`, moving the directory loading, adapter, zoom, caching and refresh logic out of `MainActivity`; then make `MainActivity` host it, and verify the folder grid, sorting, pinning, hide/exclude and custom covers behave as before
- [x] 2.3 Keep pick / get-content / set-wallpaper intent handling in the activity and pass the mode to the fragments, and verify from a test app (or `adb shell am start -a android.intent.action.GET_CONTENT -t image/*`) that picking an image and a video returns a result, and that the wallpaper picker from `SetWallpaperActivity` still works
- [x] 2.4 Make fragments refresh only while visible (`onResume` + `onHiddenChanged`), and verify via logcat that switching screens does not trigger duplicate loads

## 3. Host screen and navigation (spec: host-navigation)

- [x] 3.1 Create `GalleryHostActivity` with the `AppBarLayout`/`CollapsingToolbarLayout` header and big title fade, and verify the "Header collapses on scroll" and "Header expands at top" scenarios
- [x] 3.2 Build the floating pill bottom nav view with Photos / Albums / Menu, tinted from the user colors, and give the content RecyclerViews matching bottom padding; verify "Last items reachable" and "Custom accent color"
- [x] 3.3 Host the tab fragments with show/hide transactions, persist the last tab, and handle back (non-Photos tab → Photos → exit); verify "First launch", "Last tab restored", "Return to a scrolled tab" and "Back from Albums"
- [x] 3.4 Push `MediaFragment(path)` on album open with the nav hidden and the album title shown; verify "Open and close an album"
- [x] 3.5 Move the `MAIN/LAUNCHER` and pick intent filters to the host, turn `MainActivity` into a forwarding alias, and update `SplashActivity`, `PhotoVideoActivity`, `SetWallpaperActivity` and the `DirectoryAdapter` launch targets; verify the launcher icon, a pinned shortcut, "Another app picks an image" and "Widget tap"
- [x] 3.6 Set pure black as the default background for fresh installs only, and verify on a clean install, and on an upgrade with a custom color, that the existing color is kept

## 4. Photos timeline (spec: photos-timeline)

- [x] 4.1 Make the Photos tab show all media grouped by date taken, with "Today"/"Yesterday"/localized date headers; unit-test the header label function and verify "Day headers" and "Excluded folders stay out"
- [x] 4.2 Implement the zoom ladder with daily→monthly grouping switch and a persisted level; unit-test the ladder/threshold mapping and verify "Zoom out to months" and "Zoom level remembered"
- [x] 4.3 Keep the pinch focal item on screen across zoom changes, and verify "Zoom anchored"
- [x] 4.4 Add the video play/duration badge to grid thumbnails, and verify "Video badge"
- [x] 4.5 Add the scroll-to-top button above the nav, and verify "Jump to top"
- [x] 4.6 Open the viewer from the timeline with the timeline order, and verify "Swipe through timeline"

## 5. Albums grid (spec: albums-grid)

- [x] 5.1 Create the rounded album card layout with a gradient label overlay and an "All albums" header, and verify "Album card content" and "Readable on light covers"
- [x] 5.2 Wire the header actions (+, search → `SearchActivity`, overflow with the existing folder options), and verify "Create a folder", "Search", "Pinned folder first" and "Pinch changes columns"
- [x] 5.3 Open album contents grouped by date through the pushed fragment, and verify "Open Screenshots"
- [x] 5.4 Show folder actions in the pill bar during album selection, and verify "Select albums"

## 6. Selection mode (spec: selection-mode)

- [x] 6.1 Add the selection top bar (select-all, counter, Cancel) driven through `HostContract`, and verify "Counter updates", "Select all" and "Cancel"
- [x] 6.2 Add day-header checkboxes with all/none/partial state in `MediaAdapter`; unit-test the group toggle/state logic and verify "Select a day" and "Partial day"
- [x] 6.3 Swap the pill bar to Share / Delete / More, with More listing the existing media actions; verify "Long-press then drag", "Share selection" and "Delete selection" with the recycle bin both on and off
- [x] 6.4 Add the expand icon that opens the viewer while keeping the selection, and verify "Peek at an item"

## 7. Menu panel (spec: menu-panel)

- [x] 7.1 Build the rounded shortcut panel with dimmed background and dismiss behavior, and verify "Open and dismiss" and "Shortcuts listed"
- [x] 7.2 Wire the destinations (Videos filter, Favorites, Recents = modified in the last 30 days, Trash, Hidden folders through the app lock, Settings) as pushed screens; verify "Open Favorites" and "Locked hidden folders"
- [x] 7.3 Hide Trash when the recycle bin is off and hide Menu in picker mode, and verify "Recycle bin off" and "Picker mode"

## 8. Viewer info sheet (spec: media-info-sheet)

- [x] 8.1 Add the bottom sheet to `ViewPagerActivity`, opened by swipe-up (when not zoomed) and by Properties, without breaking swipe-down-to-close; verify "Open by swipe", "Swipe down still closes the viewer" and "Change item"
- [x] 8.2 Show the date with weekday and time and the last-modified fallback, and verify "Date taken shown"
- [x] 8.3 Read the location from EXIF and video metadata (ISO 6709); unit-test the ISO 6709 parser and verify "Geotagged video" and "No location"
- [ ] 8.4 Resolve the place name with `Geocoder` off the main thread, with an in-memory cache and a coordinates fallback; verify "Place resolved" and "No location service" (the latter on an emulator image without Google APIs)
- [x] 8.5 Add the `geo:` "Open in maps" action, hidden when no handler exists, and verify "Open maps app"
- [x] 8.6 Add the "Show map in details" setting (default off) with OSM wording, and the osmdroid preview (user agent, capped cache, non-interactive, thumbnail marker); verify "Map off by default" (no network requests in the logcat/network inspector), "Map enabled", "Map enabled but offline" and "Setting text"
- [x] 8.7 Build the details card with the quality label and resolution plus the expandable full details; unit-test the quality label mapping and verify "Collapsed card" and "Expanded card"

## 9. Integration checks

- [ ] 9.1 Run a full pass on a phone and a tablet/landscape emulator: every spec scenario, a light and a dark user color theme, and picker mode from two different apps; record the results in the PR description
- [x] 9.2 Run `./gradlew detekt lintFossDebug lintGplayDebug testFossDebugUnitTest assembleFossRelease` and verify it is clean

## Workflow follow-up

- Archive the change once implementation is reviewed and merged.
