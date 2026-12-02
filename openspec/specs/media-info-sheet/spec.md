# media-info-sheet Specification

## Purpose

Defines the details sheet in the photo and video viewer: when and where an item was taken, an optional map preview, and file details, without sending data over the network unless the user opts in.

## Requirements

### Requirement: Swipe up opens the details sheet
In the viewer, swiping up on an item that is not zoomed in SHALL open a details sheet over the lower part of the screen with the item still visible above; the existing Properties action SHALL open the same sheet. Dragging the sheet down or pressing back SHALL close it.

#### Scenario: Open by swipe
- **GIVEN** a photo is open in the viewer at normal zoom
- **WHEN** the user swipes up
- **THEN** the details sheet slides up and the photo stays visible above it

#### Scenario: Swipe down still closes the viewer
- **GIVEN** the details sheet is closed
- **WHEN** the user swipes down on the photo
- **THEN** the existing swipe-to-close behavior of the viewer applies

### Requirement: Sheet follows the current item
While the sheet is open, swiping to another item SHALL update the sheet to that item's details.

#### Scenario: Change item
- **GIVEN** the sheet is open for photo A
- **WHEN** the user swipes horizontally to photo B
- **THEN** the sheet shows photo B's date, location and details

### Requirement: Date and time
The sheet SHALL show the date taken with weekday and time in the device locale, falling back to the last-modified date when no date taken is known.

#### Scenario: Date taken shown
- **WHEN** the sheet opens for a photo taken on 27 Nov 2026 at 19:26
- **THEN** it shows "Fri, 27 Nov 2026 • 19:26" formatted for the device locale

### Requirement: Location from photo and video metadata
The sheet SHALL read location from image EXIF data and from video metadata. When a location exists it SHALL show a place name and an "Open in maps" action; when none exists the location section SHALL be hidden.

#### Scenario: Geotagged video
- **WHEN** the sheet opens for an MP4 recorded with location
- **THEN** a location section is shown for it

#### Scenario: No location
- **WHEN** the sheet opens for a screenshot without location
- **THEN** no location section is shown

### Requirement: Place name with offline fallback
The place name SHALL come from the device's location-name service; if it is unavailable or fails, the sheet SHALL show the coordinates instead, without errors or retries that block the sheet.

#### Scenario: Place resolved
- **GIVEN** the device can resolve place names
- **WHEN** the sheet opens for a photo taken in Passo Fundo
- **THEN** the location shows "Passo Fundo - RS"

#### Scenario: No location service
- **GIVEN** the device has no place-name service
- **WHEN** the sheet opens for a geotagged photo
- **THEN** the location shows the latitude and longitude

### Requirement: Open in maps
The "Open in maps" action SHALL hand the coordinates to the user's maps app; if no installed app can handle it, the action SHALL be hidden.

#### Scenario: Open maps app
- **WHEN** the user taps "Open in maps"
- **THEN** an installed maps app opens at the item's location

### Requirement: Opt-in map preview
A "Show map in details" setting, off by default, SHALL control a map preview. When on, the sheet SHALL show a rounded map centered on the location with the item's thumbnail as the marker; tapping the map SHALL act like "Open in maps". When off, the app SHALL make no network requests for location display.

#### Scenario: Map off by default
- **GIVEN** a fresh install
- **WHEN** the sheet opens for a geotagged photo
- **THEN** no map is shown and no network request is made

#### Scenario: Map enabled
- **GIVEN** the user turned on "Show map in details"
- **WHEN** the sheet opens for a geotagged photo
- **THEN** a map preview centered on the location shows the photo's thumbnail as the marker

#### Scenario: Map enabled but offline
- **GIVEN** the map setting is on and the device is offline with no cached tiles
- **WHEN** the sheet opens for a geotagged photo
- **THEN** the place name and "Open in maps" are still shown and the map area does not block or crash the sheet

### Requirement: Setting explains the network use
The map setting SHALL state that enabling it downloads map images from OpenStreetMap servers.

#### Scenario: Setting text
- **WHEN** the user views the map setting in Settings
- **THEN** its description mentions that map tiles are downloaded from OpenStreetMap

### Requirement: File details card
The sheet SHALL show a details card with the file name, a quality label for video (such as FHD or 4K) and the resolution; expanding the card SHALL show the remaining existing details (path, size, date modified, camera and exposure data when available).

#### Scenario: Collapsed card
- **WHEN** the sheet opens for a 1080x1920 MP4 named 20261127_192617.mp4
- **THEN** the card shows "20261127_192617.mp4", "FHD" and "1080 x 1920"

#### Scenario: Expanded card
- **WHEN** the user expands the details card for a photo
- **THEN** path, file size, date modified and available camera data are listed
