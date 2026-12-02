# menu-panel Specification

## Purpose

Defines the Menu tab: a quick-access panel of icon shortcuts to filtered media views and app features that have no tab of their own.

## Requirements

### Requirement: Menu opens a shortcut panel
Selecting Menu in the bottom navigation SHALL open a rounded panel above the bottom navigation with a grid of labelled icon shortcuts, while the previous tab stays visible dimmed behind it.

#### Scenario: Open and dismiss
- **GIVEN** the user is on the Photos tab
- **WHEN** the user taps Menu and then taps outside the panel or presses back
- **THEN** the panel closes and the Photos tab is shown as before

### Requirement: Shortcut set
The panel SHALL contain Videos, Favorites, Recents, Trash, Hidden folders and Settings, in that order.

#### Scenario: Shortcuts listed
- **WHEN** the Menu panel is open
- **THEN** it shows the six shortcuts with icons and labels

### Requirement: Shortcut destinations
Videos SHALL open all videos only; Favorites SHALL open favorited media; Recents SHALL open media modified in the last 30 days, newest first; Trash SHALL open the recycle bin; Hidden folders SHALL open the hidden folders view behind the existing app lock if enabled; Settings SHALL open settings. Each media destination SHALL open as a pushed screen like an album.

#### Scenario: Open Favorites
- **WHEN** the user taps Favorites
- **THEN** a screen titled "Favorites" shows only favorited media, and back returns to the previous tab

#### Scenario: Locked hidden folders
- **GIVEN** the user protected hidden items with the app lock
- **WHEN** the user taps Hidden folders
- **THEN** the lock prompt is shown before the hidden folders appear

### Requirement: Unavailable shortcuts
When the recycle bin is disabled in settings, the Trash shortcut SHALL NOT be shown.

#### Scenario: Recycle bin off
- **GIVEN** "Use recycle bin" is disabled
- **WHEN** the Menu panel opens
- **THEN** Trash is not listed

### Requirement: Menu hidden when picking
The Menu SHALL NOT be available when the app was opened by another app to pick media.

#### Scenario: Picker mode
- **WHEN** the app is opened by a get-content request
- **THEN** the bottom navigation has no Menu item
