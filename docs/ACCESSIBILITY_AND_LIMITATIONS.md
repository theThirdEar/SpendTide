# Accessibility, behavior, and known limitations

## Accessibility and layout

SpendTide targets Android 8.0 (API 26) and newer and uses Material 3 with a
single Compose activity.

- **Languages and themes:** Simplified Chinese and English resources follow the
  system locale. System, light, and dark themes are available. Android 12+
  devices can also use Material You dynamic color; the option is disabled with
  an explanation on older versions.
- **Font scaling:** 200% font-scale screenshots are produced for all 12 main
  screens in Chinese and English (24 images under
  [docs/screenshots/accessibility](../docs/screenshots/accessibility/)).
  Text-heavy rows reflow: the bills summary stacks at large font scales, the
  record editor stacks its note/date rows and reduces the category grid to
  fewer columns, and category names wrap instead of truncating.
- **Touch targets:** automated tests inspect the Compose touch bounds of
  clickable nodes on eight representative screens and require at least 48dp in
  both dimensions. These bounds include Material 3's minimum-interaction
  expansion: some visible chip/icon surfaces are smaller while their hit area
  is 48dp or larger.
- **TalkBack and semantics:** icon-only controls have descriptive labels;
  editable note/date controls expose descriptions; the numeric keypad has
  per-key labels; charts expose textual descriptions; hidden amounts mask
  semantics as well as visible text.
- **Direct record actions:** record rows are tappable to open details, a
  long-press opens a labeled quick menu, and swipe-left deletion can be undone
  from a Snackbar. Custom accessibility actions expose mark/unmark and delete,
  and a flagged record is announced as marked.
- **Orientation and back:** the launcher activity does not lock orientation.
  Predictive back is opted in through the Android 13+ manifest callback;
  critical import confirmation guards its back navigation. End-to-end
  predictive-back animation and TalkBack speech output require device testing.
- **Adaptive shell:** bottom navigation is used below 600dp width and a
  navigation rail at 600dp and above; content is capped at 840dp. Chip rows use
  wrapping layouts.

## Hidden amounts

When **Hide amounts** is enabled:

- every amount, budget, percentage, and chart value is masked, including
  accessibility descriptions;
- the statistics donut chart, ranking amounts/percentages, and trend chart are
  replaced by neutral content;
- the statistics page still shows the period's category names in the user's
  category order, without amounts or shares, as specified by the product
  rules;
- tapping the temporary reveal control shows values until hidden again; the
  temporary reveal state is not persisted across process recreation.

## Budget behavior

The monthly budget is global: editing it changes the budget remaining shown for
every month, and there are no per-month budget snapshots. Budget remaining is
the budget minus the selected month's expense total. A negative remaining
amount is shown as overspent; an unset budget is shown separately. Income does
not change the budget remaining.

Import previews show current and backup budget values. When the local budget is
not set and the backup contains one, the choices are **Use backup budget**
(default) and **Do not set a budget**. When both are present, the choices are
**Keep current budget** (default) and **Use backup budget**. A backup without a
budget has no budget action.

## Privacy and permissions

- The manifest declares no permissions, including no `INTERNET` or storage
  permission. `android:allowBackup` is `false`.
- There is no account, cloud sync, analytics, advertising, crash reporting, or
  auto-update SDK.
- Data stays in Room and Preferences DataStore. Import/export only access
  documents the user chooses through SAF.
- Backups are unencrypted plaintext JSON and the UI warns before export. They
  are not encrypted at rest by SpendTide.
- No sensitive record data is intentionally logged by production code.

## Known limitations and unverified areas

- **Device verification:** automated validation, screenshots, and interaction
  previews use Robolectric/Compose simulations. Real-device behavior for the
  final direct-record-action and visual changes (gesture feel, TalkBack speech,
  OEM font scaling, system SAF providers, real Mine backups, tablet/wide
  layouts, predictive-back animation, and launcher icon masks) is not part of
  the committed automated evidence and should be checked on a device when
  available.
- **Record flags:** flags are stored only in local Preferences DataStore. They
  are not included in SpendTide v1 backups and are not imported from Mine, so
  moving devices or restoring a backup does not preserve them.
- **Delete undo:** the undo opportunity is transient. Selecting undo immediately
  after a swipe restores the exact record and its flag, but leaving the list,
  rotating/recreating the activity, or letting the Snackbar expire removes the
  undo entry while the record remains deleted.
- **Real Mine backup:** imports are verified with synthetic Mine 0.5/0.6-style
  fixtures. No real user Mine backup is included; keep the original until the
  imported result is checked.
- **TalkBack, large system font, and wide screens:** semantics are tested, and
  200% font-scale captures use Compose's density at a 360dp viewport. Actual
  TalkBack sessions, OEM font-scaling settings, and tablet/Chromebook visual
  layouts are not device-verified. The navigation rail threshold is covered by
  unit tests.
- **Launcher icon and predictive back:** the launcher icon is a self-drawn
  adaptive vector with a monochrome layer. The mask, themed-icon rendering,
  and predictive-back animation depend on the launcher/OEM and were not
  verified on a device.
- **English import details:** warnings and category conflicts are localized;
  row-level illegal/reference-conflict details are rendered as a localized
  reason category and row number in English. Field-specific detailed messages
  are shown only in Simplified Chinese.
- **Search and direct-action edges:** search matches after a short debounce;
  while editing an existing query, previous results/history may briefly appear
  before the new match arrives. At 200% font scale the record editor's category
  management entry becomes a labeled icon button, and the 24 large-font
  screenshots do not include transient menus or sheets.
- **Export overwrite:** if you choose an existing document as the export
  destination, the SAF provider may replace it. If copying fails, SpendTide
  attempts to delete the target as a partial file, but cross-provider atomic
  replacement cannot be guaranteed.
- **Backups:** plaintext JSON only; no encryption, automatic cloud backup, or
  multi-currency conversion. CNY is the only accepted currency.
- **Distribution:** the signed 1.0.0 APK is attached to the GitHub Release;
  development builds are debug-signed. Play Store listing and store distribution
  are out of scope.

The earlier public `v0.1.0` tag is an initial Stage 3 preview. The final 1.0.0
source snapshot includes direct record actions, local record flags, in-page
category management, the final visual polish, categories, statistics, the
complete settings/about experience, Mine migration, and SpendTide v1
import/export.
