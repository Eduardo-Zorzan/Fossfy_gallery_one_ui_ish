# host-navigation Specification

## Purpose

Defines the app's main screen: one place to switch between Photos, Albums and the Menu, with a One UI-style collapsing header and floating bottom navigation.

## Requirements

### Requirement: Launcher opens the tabbed main screen
Launching the app SHALL open a main screen with a bottom navigation offering Photos, Albums and Menu. The Photos tab SHALL be selected on first launch, and the last selected tab SHALL be restored on later launches.

#### Scenario: First launch
- **WHEN** the user opens the app for the first time after granting media access
- **THEN** the main screen shows the Photos tab selected in the bottom navigation

#### Scenario: Last tab restored
- **GIVEN** the user last left the app on the Albums tab
- **WHEN** the user opens the app again from the launcher
- **THEN** the Albums tab is shown

### Requirement: Tabs keep their state
Switching tabs SHALL NOT reload or reset the other tabs; each tab SHALL keep its scroll position, zoom level and loaded content while the main screen is alive.

#### Scenario: Return to a scrolled tab
- **GIVEN** the user scrolled halfway down the Photos tab
- **WHEN** the user switches to Albums and back to Photos
- **THEN** Photos is shown at the same scroll position without a loading state

### Requirement: Collapsing large title header
Each tab SHALL show a large title occupying roughly the top third of the screen when scrolled to the top, collapsing into a compact toolbar with the tab's action icons as content scrolls up, and expanding again when scrolled back to the top.

#### Scenario: Header collapses on scroll
- **GIVEN** the Albums tab is scrolled to the top and shows the large "Albums" title
- **WHEN** the user scrolls the grid up
- **THEN** the large title fades and collapses, leaving a compact toolbar with the action icons pinned at the top

#### Scenario: Header expands at top
- **GIVEN** the header is collapsed
- **WHEN** the user scrolls back to the first row
- **THEN** the large title expands again

### Requirement: Floating bottom navigation
The bottom navigation SHALL be a rounded bar floating above the content, with content visible scrolling behind it, and the last row of content SHALL remain reachable above it.

#### Scenario: Last items reachable
- **WHEN** the user scrolls to the very end of a tab
- **THEN** the last row of items is fully visible above the bottom navigation

### Requirement: Opened album is a pushed screen
Opening an album SHALL show its contents inside the main screen with the album name as title and the bottom navigation hidden; back SHALL return to the Albums tab at its previous scroll position.

#### Scenario: Open and close an album
- **GIVEN** the user is on the Albums tab
- **WHEN** the user taps the "Camera" album and then presses back
- **THEN** the Camera contents are shown without the bottom navigation, and after back the Albums tab is shown where it was

### Requirement: Back from a root tab exits
Pressing back on a root tab other than Photos SHALL switch to Photos; pressing back on Photos SHALL leave the app.

#### Scenario: Back from Albums
- **WHEN** the user presses back on the Albums tab
- **THEN** the Photos tab is shown

### Requirement: Picker mode for other apps
When another app asks to pick or get an image or video, or to choose a wallpaper, the main screen SHALL open without the Menu tab, SHALL restrict content to the requested media types, and SHALL return the chosen item to the caller.

#### Scenario: Another app picks an image
- **WHEN** a third-party app sends a get-content request for images
- **THEN** the main screen opens with Photos and Albums only, videos are hidden, and tapping an image returns it to the caller and closes the screen

### Requirement: External entry points still open folders
Home-screen widgets, shortcuts and other app screens that open a specific folder SHALL show that folder's contents with the same look as an album opened from the Albums tab.

#### Scenario: Widget tap
- **WHEN** the user taps a folder widget on the home screen
- **THEN** the folder's contents open with the album header and no bottom navigation

### Requirement: User colors apply to new screens
The main screen, header, bottom navigation and panels SHALL use the user's chosen background, text and accent colors; fresh installs SHALL default to a pure black background.

#### Scenario: Custom accent color
- **GIVEN** the user set a green accent color in settings
- **WHEN** the main screen is shown
- **THEN** the selected bottom navigation item is highlighted in green
