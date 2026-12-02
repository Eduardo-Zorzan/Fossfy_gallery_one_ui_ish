# albums-grid Specification

## Purpose

Defines the Albums tab: every media folder shown as a rounded thumbnail card, with actions to create, find and open albums.

## Requirements

### Requirement: Rounded album grid
The Albums tab SHALL show folders in a grid of rounded square cards, three per row in portrait by default, under an "All albums" section header. Each card SHALL show the cover thumbnail with the album name and item count laid over its lower part on a gradient that keeps the text readable.

#### Scenario: Album card content
- **GIVEN** a "Camera" folder with 5,407 items
- **WHEN** the Albums tab is shown
- **THEN** a rounded card shows the Camera cover with "Camera" and "5407" over the bottom of the image

#### Scenario: Readable on light covers
- **GIVEN** an album whose cover is a mostly white screenshot
- **WHEN** the card is shown
- **THEN** the album name and count remain legible

### Requirement: Existing album settings still apply
Folder sorting, pinned folders, hidden and excluded folders, custom covers and the per-folder column count SHALL keep working on the Albums tab.

#### Scenario: Pinned folder first
- **GIVEN** the user pinned "WhatsApp Images"
- **WHEN** the Albums tab is shown
- **THEN** "WhatsApp Images" appears before unpinned albums

#### Scenario: Pinch changes columns
- **WHEN** the user pinches on the album grid
- **THEN** the number of columns changes and is remembered

### Requirement: Album tab actions
The Albums header SHALL offer create folder, search and a more-options menu; the more-options menu SHALL keep the existing folder-level options (sort, filter, view type, temporarily show hidden, settings).

#### Scenario: Create a folder
- **WHEN** the user taps the "+" action
- **THEN** the existing create-folder flow starts

#### Scenario: Search
- **WHEN** the user taps the search action
- **THEN** the media search screen opens

### Requirement: Opening an album
Tapping an album card SHALL open that album's contents as a date-grouped grid with the album name as title and the same selection, zoom and viewer behavior as the Photos tab.

#### Scenario: Open Screenshots
- **WHEN** the user taps the "Screenshots" album
- **THEN** only media from that folder is shown, grouped by date, titled "Screenshots"

### Requirement: Album long-press
Long-pressing an album card SHALL enter selection mode for albums with the existing folder actions available (rename, hide, exclude, pin, delete, change cover).

#### Scenario: Select albums
- **WHEN** the user long-presses the "Pins" album
- **THEN** the album is selected and folder actions appear in place of the bottom navigation
