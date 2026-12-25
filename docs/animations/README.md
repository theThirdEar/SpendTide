# Interaction previews

This directory contains two step-state GIF animations:

- [bills-hide-reveal-month.gif](bills-hide-reveal-month.gif): hidden amounts →
  temporary reveal → hidden again → next-month empty state → back to current
  month.
- [editor-keypad-validation-type.gif](editor-keypad-validation-type.gif):
  empty-amount validation → keypad input of 12.34 → switch to income → choose
  the salary category.

The frames were captured from Robolectric + Compose interactions driven by the
real ViewModels and test repositories. They are **not real-device recordings**;
the 5-frame step animations and their Simplified Chinese captions are for
documentation. The footer in each frame also marks them as simulated. They are
not a substitute for the automated tests.
