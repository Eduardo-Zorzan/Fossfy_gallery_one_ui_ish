# selection-mode Specification

## Purpose

Defines how users select several photos, videos or albums at once and act on them, including selecting a whole day in one tap.

## Requirements

### Requirement: Entering selection mode
Long-pressing a media item SHALL enter selection mode with that item selected; every item SHALL then show a selection circle, and dragging after the long-press SHALL extend the selection across the items passed.

#### Scenario: Long-press then drag
- **WHEN** the user long-presses a photo and drags across five more photos
- **THEN** six photos are selected and each item shows a selection circle

### Requirement: Selection top bar
In selection mode the header SHALL be replaced by a bar showing a "select all" checkbox, the number of selected items (or "Select items" when none are selected) and a Cancel action.

#### Scenario: Counter updates
- **GIVEN** selection mode with 14 items selected
- **WHEN** the user taps one more unselected item
- **THEN** the bar reads "15 selected"

#### Scenario: Select all
- **WHEN** the user taps the select-all checkbox
- **THEN** every item in the current view is selected and the counter shows the total

#### Scenario: Cancel
- **WHEN** the user taps Cancel or presses back
- **THEN** selection mode ends and all selections are cleared

### Requirement: Select a whole day
In selection mode each date header SHALL show a checkbox; tapping it SHALL select all items in that group if any are unselected, otherwise deselect them all. The header checkbox SHALL show checked only when every item in its group is selected.

#### Scenario: Select a day
- **GIVEN** selection mode and a "Yesterday" group of 7 items with none selected
- **WHEN** the user taps the "Yesterday" header checkbox
- **THEN** all 7 items are selected and the header shows checked

#### Scenario: Partial day
- **GIVEN** the whole "Yesterday" group is selected
- **WHEN** the user deselects one item in it
- **THEN** the "Yesterday" header checkbox is no longer checked

### Requirement: Action bar replaces bottom navigation
In selection mode the bottom navigation SHALL be replaced, in the same floating bar, by the actions Share, Delete and More; More SHALL list the remaining existing media actions (move, copy, rename, favorite, rotate, hide, set as, properties, and others already offered).

#### Scenario: Share selection
- **GIVEN** three photos are selected
- **WHEN** the user taps Share
- **THEN** the system share sheet opens with the three photos

#### Scenario: Delete selection
- **GIVEN** photos are selected
- **WHEN** the user taps Delete
- **THEN** the existing delete flow runs, honoring the recycle bin setting and confirmation preference

### Requirement: Viewing inside selection mode
In selection mode tapping an item SHALL toggle its selection; each item SHALL also show an expand icon that opens the item in the viewer without leaving selection mode.

#### Scenario: Peek at an item
- **GIVEN** selection mode
- **WHEN** the user taps the expand icon on a photo
- **THEN** the photo opens in the viewer, and going back returns to selection mode with the selection unchanged
