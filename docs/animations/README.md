# Interaction previews

This directory contains nine step-state GIF animations and matching H.264 MP4
versions under [mp4/](mp4/). They are documentation of the final 1.0.0 snapshot;
they are **not real-device recordings**.

> **Simulation notice:** every frame comes from Robolectric + Compose +
> Roborazzi captures driven by production composables and ViewModels with test
> repositories, test backup operations, and a fixed clock. No physical device,
> emulator, ADB session, or real storage provider is used. The footer in each
> frame and the MP4 metadata mark the animation as simulated. The animations are
> visual aid evidence; they do not replace the automated test suite.

## Step-state previews

| Preview | What it shows |
| --- | --- |
| [bills-swipe-delete-undo.gif](bills-swipe-delete-undo.gif) | Bills: swipe a record left, delete it, then restore it and its flag from the Snackbar undo. |
| [search-swipe-delete-undo.gif](search-swipe-delete-undo.gif) | Search: swipe a result left, delete it, then restore it with undo. |
| [bills-longpress-mark-unmark.gif](bills-longpress-mark-unmark.gif) | Bills: long-press quick menu; mark a record so the flag appears, then long-press again to unmark. |
| [editor-category-sheet-add-rename.gif](editor-category-sheet-add-rename.gif) | Record editor: open category management in place, add a custom category, rename a built-in default, close the sheet, and keep the draft. |
| [bills-hide-reveal-month.gif](bills-hide-reveal-month.gif) | Bills: hide amounts, temporarily reveal, hide again, next month, return to the current month. |
| [editor-keypad-validation-type.gif](editor-keypad-validation-type.gif) | New record: empty-amount validation, keypad input of 12.34, switch to income, choose salary. |
| [categories-reorder-archive.gif](categories-reorder-archive.gif) | Categories: reorder, archive through the row menu, then restore. |
| [stats-month-year-type.gif](stats-month-year-type.gif) | Statistics: switch expense/income and month/year, then inspect the trend. |
| [backup-mine-import-export.gif](backup-mine-import-export.gif) | Mine preview, confirm import, then export a SpendTide backup after the plaintext warning. |

The MP4 files have the same basenames and step content. For example,
`mp4/bills-swipe-delete-undo.mp4` corresponds to
[bills-swipe-delete-undo.gif](bills-swipe-delete-undo.gif). They are encoded from
the same captioned frames (H.264 / yuv420p / 10 fps / 720×1712) and carry the
simulation notice in their container metadata.

## Capture and disclosure notes

- **Bills/search row gestures** use the production `SwipeToDismissBox`,
  long-press `DropdownMenu`, Snackbar, ViewModel actions, and test
  repositories/preferences. Compose test gestures are injected atomically, so
  the GIFs show the state immediately after the gesture rather than an
  intermediate drag frame exposing the delete background.
- **Record-editor category management** uses the production `RecordEditorScreen`
  and its `ModalBottomSheet`, with the real `CategoryManagementScreen` and
  `CategoryManagementViewModel` supplied through the screen's
  `categoryManagementContent` slot and test repositories. The new/rename actions
  call the same `create`/`rename` methods as the dialogs; the dialog input frames
  themselves are omitted because nested `AlertDialog` capture inside the sheet
  does not settle under the test harness. Dialog UI and validation are covered by
  Compose tests. The real Hilt destination's open/close wiring is covered by a
  MainActivity navigation test, not by these captures.
- **Backup animation** uses synthetic Mine-style fixtures and fake backup
  operations. It does not open the Android document picker or touch real files.
- **Rendering scope:** captures use Robolectric + Compose at a 360dp viewport,
  SDK 36, with real ViewModels and test data. They are not device screenshots or
  screen recordings. Real-device gesture feel, TalkBack speech, OEM font scaling,
  system SAF providers, and launcher icon rendering remain outside this evidence.

See [screenshots](../screenshots/README.md) for the 72 Robolectric golden
screenshots and [ACCESSIBILITY_AND_LIMITATIONS.md](../ACCESSIBILITY_AND_LIMITATIONS.md)
for behavior and verification limits.
