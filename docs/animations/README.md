# Interaction previews

This directory contains five step-state GIF animations:

- [bills-hide-reveal-month.gif](bills-hide-reveal-month.gif): hidden amounts →
  temporary reveal → hidden again → next-month empty state → back to current
  month.
- [editor-keypad-validation-type.gif](editor-keypad-validation-type.gif):
  empty-amount validation → keypad input of 12.34 → switch to income → choose
  the salary category.
- [categories-reorder-archive.gif](categories-reorder-archive.gif): reorder an
  expense category, archive it through the row menu, then restore it from the
  archived list.
- [stats-month-year-type.gif](stats-month-year-type.gif): switch between
  expense/income and month/year selections, then inspect the yearly trend.
- [backup-mine-import-export.gif](backup-mine-import-export.gif): preview a
  synthetic Mine backup, confirm import, then export a SpendTide backup after
  the plaintext warning.

The frames were captured from Robolectric + Compose interactions driven by the
real ViewModels and test repositories/operations. They are **not real-device
recordings**; their Simplified Chinese captions and step markers are for
documentation. The footer in each frame also marks them as simulated. The
backup animation uses synthetic data and test backup operations; it does not
open the Android system document picker. The GIFs are not a substitute for the
automated tests or for device verification.
