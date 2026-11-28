# Design

## Context

See proposal.md (Why) for the motivation. The current state that shapes the approach:

- `MainActivity` (~1,750 lines) owns the folder grid, the `MySearchMenu` toolbar, the third-party intent flags (`isPickImageIntent`, `isGetImageContentIntent`, `isSetWallpaperIntent`, …), the refresh-on-resume logic and the pinch zoom on the directory grid.
- `MediaActivity` (~1,140 lines) does two jobs: "show all" mode (`mPath == ""`) and a single folder's contents (including the virtual `FAVORITES` and `RECYCLE_BIN` paths). It is launched from `DirectoryAdapter`, `Activity.kt` (`openPath`-style helper), `MyWidgetProvider` and `MainActivity`.
- Both extend `SimpleActivity` → `BaseSimpleActivity` from `org.fossify:commons` 7.1.3. Adapters and dialogs take a `BaseSimpleActivity`, so they can run inside fragments by passing `requireActivity()`.
- Grouping (`GROUP_BY_DATE_TAKEN_DAILY`, `GROUP_BY_DATE_TAKEN_MONTHLY`), column count and zoom callbacks (`zoomIn`/`zoomOut` on `MyRecyclerView`) already exist.
- Colors are resolved at runtime through the commons helpers (`getProperBackgroundColor`, `getProperPrimaryColor`, `getProperTextColor`, …), not through XML theme attributes.
- The manifest has `ACCESS_MEDIA_LOCATION` and no `INTERNET`. `ViewPagerFragment` already reads EXIF GPS with `ExifInterface.getLatLong`.
- Material Components is available transitively through commons (`MaterialToolbar` is already used in layouts).

## Goals / Non-Goals

**Goals:**
- One host activity whose tabs keep their scroll position and state while you switch between them.
- One `MediaFragment` implementation for the Photos tab, opened albums and the `MediaActivity` wrapper, so media logic is not duplicated.
- No fork or patch of `org.fossify:commons`.
- No network traffic unless the user enables the map setting.

**Non-Goals:**
- Restyling the viewer chrome, editor, settings or dialogs beyond the info sheet.
- Jetpack Compose or a navigation-library migration. This stays a Views/Fragments codebase.
- Background location indexing or a Places tab.

## Decisions

### D1. Host activity + fragments, not activity swapping
`GalleryHostActivity` (a `SimpleActivity`) owns the app bar, bottom nav and a fragment container. Tabs are `MediaFragment("")` (Photos), `AlbumsFragment` and a Menu panel.
- *Alternative:* keep both activities and swap them with no animation. Rejected: the bar redraws on every switch, tab state is lost, and the One UI push transition is impossible.
- Tab fragments are added once and shown/hidden (`FragmentTransaction.show/hide`), not replaced, so each keeps its RecyclerView state and loaded data.

### D2. Opened albums are pushed fragments
Tapping an album adds `MediaFragment(path)` to the back stack over the tabs. The bottom nav hides and the header shows the album name. System back pops it.
- `MediaActivity` becomes a wrapper hosting a single `MediaFragment(path)` for entry points outside the host (widget, launcher shortcuts, `Activity.kt` helper callers, `PhotoVideoActivity` "show in folder").
- *Alternative:* keep `MediaActivity` for album contents. Rejected in exploration: inconsistent transition and header, and the Photos tab would still need the fragment.

### D3. Extracting fragments from the activities
Move logic by responsibility rather than rewriting:
- Activity-only concerns stay in the host: intent parsing, permission prompts, `onActivityResult` routing, back dispatch, and the options menu shell.
- Screen concerns move to fragments: data loading (`GetMediaAsynctask`, directory caching), adapters, zoom, empty states and refresh-on-resume (the fragment's `onResume` while visible, plus `onHiddenChanged`).
- Shared state passes through a small `HostContract` interface the fragments call: set title, set toolbar menu, enter/exit selection mode, read the pick-intent mode. Fragments never cast to the concrete host.
- `DirectoryOperationsListener` / `MediaOperationsListener` are implemented by the fragments.

### D4. Collapsing header without `MySearchMenu`
`CoordinatorLayout` → `AppBarLayout` → `CollapsingToolbarLayout` (expanded height about 35% of the screen) containing the big title and a pinned `MaterialToolbar` with the actions. The big title alpha follows the `AppBarLayout` offset. Search becomes a toolbar action that opens the existing `SearchActivity`, instead of the inline search field. Other screens keep `MySearchMenu`.
- *Alternative:* fork commons to add the header to `MySearchMenu`. Rejected: maintenance cost on every upstream bump.

### D5. Floating pill bottom nav
A custom view, not `BottomNavigationView`: a rounded container with a translucent background tinted from the user's background color, elevated over content. RecyclerViews get bottom padding equal to the bar height plus the gesture inset (`clipToPadding=false`), so content scrolls behind it. In selection mode the same container swaps its item set to actions (Share, Delete, More).
- *Alternative:* `BottomNavigationView` with a custom shape. Rejected: hard to make float and to swap to an action set with the same animation.

### D6. Theming
All new views take colors from the commons helpers. "Pure black by default" means only changing the app's default background color setting to `#000000` on fresh installs; existing users keep their choice. Surface colors (pill bar, cards, sheet) come from the background color lightened or darkened by a fixed amount, which keeps contrast in light and dark themes.

### D7. Photos timeline zoom levels
Pinch steps through a fixed ladder of column counts per orientation (e.g. 3 → 4 → 6 → 8 → 12 in portrait). Grouping follows the level: daily headers at or below a threshold (4 columns), monthly above it. The ladder replaces the free column-count setting only for the Photos tab; albums keep the existing per-folder setting.

### D8. Day-level selection
Section headers already exist as `ThumbnailSection` items in the media list. Selection mode shows a check on each header; tapping it toggles every medium up to the next section. The header check reflects all / none / partial state of its day. This lives in `MediaAdapter`. The commons `MyRecyclerViewAdapter` selection set already stores keys, so no library change is needed.

### D9. Info sheet in the viewer
A `BottomSheetBehavior` panel in `ViewPagerActivity` over the pager. It opens on a vertical swipe-up gesture outside zoom, or from the existing Properties menu item. Content is bound for the current page and refreshed when the page changes.
- **Location:** `ExifInterface.getLatLong` for images; `MediaMetadataRetriever.METADATA_KEY_LOCATION` (ISO 6709 string) for videos.
- **Place name:** `android.location.Geocoder` on a background thread, cached in memory by rounded coordinates. If `Geocoder.isPresent()` is false or the lookup fails, coordinates are shown instead.
- **Open in maps:** `geo:lat,lon?q=lat,lon` intent with a chooser; it is hidden if no app handles it.
- **Swipe-down-to-close:** the viewer's existing vertical swipe-to-close gesture must keep working on the photo and must not fight the sheet's drag.

### D10. Opt-in OSM map
The osmdroid `MapView` is created only when the setting is on and the sheet shows a geotagged item. Configuration:
- The user agent is set to the app id per the OSM tile usage policy.
- The disk tile cache is under the app cache directory, with a size cap.
- Interaction is disabled (a static preview); tapping it fires the same `geo:` intent.
- The marker is a circular crop of the current thumbnail.
- *Alternative:* MapLibre with vector tiles. Rejected: needs a hosted style/tile endpoint and is a heavier dependency.
- *Alternative:* no map. Rejected by the user; kept as the default-off state.

## Risks / Trade-offs

- [Activity → fragment extraction breaks the pick / get-content / wallpaper flows] → Extract `AlbumsFragment` first, behind the old activity, and verify each intent type from a test app before switching the launcher. Pick-mode is covered by a manual test checklist in tasks.
- [Lifecycle bugs: fragments refreshing while hidden, double loads] → Refresh only when visible (`onResume` + `!isHidden`, `onHiddenChanged(false)`); keep the existing cache-first load.
- [Loss of inline search on the main screen] → The search action opens `SearchActivity`, which already exists. Acceptable trade-off for the One UI header.
- [Adding `INTERNET` alarms privacy-minded users and stores] → Off by default; the setting describes what is sent (tile requests to openstreetmap.org); no network code is reachable while it is off.
- [OSM tile policy (heavy-use limits)] → Previews only, cached tiles, no prefetching, correct user agent.
- [Geocoder unavailable on de-Googled ROMs] → Coordinates fallback; nothing blocks.
- [Upstream merges from Fossify become painful] → Keep the new code in new files where possible; leave `ViewPagerActivity` changes additive.
- [Fixed zoom ladder removes the per-folder column choice for Photos] → Albums keep it; the ladder can become configurable later.

## Migration Plan

1. Ship the host behind the launcher intent-filter swap: the `MAIN/LAUNCHER` and pick/get-content filters move from `MainActivity` to `GalleryHostActivity`.
2. Keep `MainActivity` as a manifest alias that forwards to the host, so pinned shortcuts and external callers keep working.
3. Only the background default changes for new installs; existing preferences are untouched.
4. Rollback: revert the manifest filter move; the old activities remain functional until they are deleted in a follow-up.

## Open Questions

- The exact zoom ladder values and the daily/monthly threshold are to be tuned on device; they don't change the specs.
