# photos-timeline Specification

## Purpose

Defines the Photos tab: every visible photo and video in one date-ordered timeline that the user can zoom between day and month views.

## Requirements

### Requirement: Timeline grouped by day
The Photos tab SHALL list all non-hidden, non-excluded media newest first, grouped under day headers. Today and yesterday SHALL be labelled "Today" and "Yesterday"; other days SHALL show a localized date.

#### Scenario: Day headers
- **GIVEN** media taken today, yesterday and on 25 November
- **WHEN** the Photos tab is shown at the default zoom
- **THEN** three groups appear under "Today", "Yesterday" and "25 Nov" in that order

#### Scenario: Excluded folders stay out
- **GIVEN** the user excluded the "WhatsApp Images" folder
- **WHEN** the Photos tab is shown
- **THEN** no media from that folder appears

### Requirement: Pinch zoom between levels
Pinching fingers together on the timeline SHALL increase the number of columns one step at a time, and spreading them SHALL decrease it. Above a threshold column count the timeline SHALL group by month instead of by day.

#### Scenario: Zoom out to months
- **GIVEN** the timeline shows 3 columns grouped by day
- **WHEN** the user pinches in repeatedly
- **THEN** the column count increases step by step and, past the threshold, headers change to months such as "Nov 2026"

#### Scenario: Zoom level remembered
- **GIVEN** the user left the timeline at a monthly zoom level
- **WHEN** the app is reopened
- **THEN** the timeline is shown at the same zoom level

### Requirement: Zoom keeps the user's place
Changing zoom level SHALL keep the media under the pinch gesture visible on screen.

#### Scenario: Zoom anchored
- **GIVEN** the user is looking at photos from 25 November
- **WHEN** the user pinches to a different zoom level
- **THEN** photos from 25 November are still on screen after the change

### Requirement: Video thumbnails show duration
Video thumbnails SHALL show a play indicator and the video's duration in the lower-left corner.

#### Scenario: Video badge
- **WHEN** an 8-second video appears in the timeline
- **THEN** its thumbnail shows a play icon and "0:08"

### Requirement: Scroll to top shortcut
After the user scrolls away from the top, a floating scroll-to-top button SHALL appear above the bottom navigation; tapping it SHALL scroll to the newest item and the button SHALL disappear at the top.

#### Scenario: Jump to top
- **GIVEN** the user scrolled far down the timeline
- **WHEN** the user taps the scroll-to-top button
- **THEN** the timeline returns to the newest items and the button hides

### Requirement: Opening media from the timeline
Tapping a timeline item SHALL open it in the viewer, and swiping in the viewer SHALL move through the timeline in the same order.

#### Scenario: Swipe through timeline
- **WHEN** the user opens a photo from "Yesterday" and swipes left
- **THEN** the next older item in the timeline is shown
