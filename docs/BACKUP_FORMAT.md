# SpendTide backup format (v1)

SpendTide's own backups are UTF-8 JSON files. They are **plaintext and
unencrypted**. SpendTide warns before creating one; store backups only in a
location you trust.

The app uses Android's Storage Access Framework for both export and import:

- Import: choose a file with the system document picker after seeing a
  read-only preview.
- Export: choose a destination with the system document picker. SpendTide
  suggests `spendtide-backup-YYYYMMDD-HHmmss.json`.

Mine's legacy format is different; see [MINE_MIGRATION.md](MINE_MIGRATION.md).

## Top-level object

```json
{
  "format": "spendtide-backup",
  "formatVersion": 1,
  "exportedAt": "2026-12-26T12:00:00+08:00",
  "appVersion": "1.0.0",
  "currency": "CNY",
  "monthlyBudgetMinor": 150000,
  "categories": [],
  "records": []
}
```

| Field | Required | Rules |
| --- | --- | --- |
| `format` | Yes | Must equal `spendtide-backup`. |
| `formatVersion` | Yes | Only `1` is accepted. A higher version is rejected with an upgrade prompt; other values are invalid. |
| `exportedAt` | Yes | ISO-8601 instant with an offset; parsed into an `Instant`. |
| `appVersion` | Yes | String, 1–32 characters; informational only. |
| `currency` | Yes | Only `CNY`; another currency rejects the whole file. |
| `monthlyBudgetMinor` | No | Integer 1–9,999,999,999, or `null`/missing for no budget. Zero, negative, or out-of-range values reject the whole file. |
| `categories` | Yes | Array, at most 1,000 rows. |
| `records` | Yes | Array, at most 200,000 rows. |

Unknown properties are ignored so that files remain forward-compatible within
the same format version. Unknown enum values, wrong types, missing required
fields, and out-of-range values are reported as row-level errors for categories
or records rather than silently dropped.

## Category rows

| Field | Required | Rules |
| --- | --- | --- |
| `id` | Yes | UUID; must be unique within the file. |
| `builtinKey` | No | `null` or one of SpendTide's built-in category keys. |
| `name` | Conditional | Required for a custom category; 1–20 characters after trimming. For a built-in category it may be `null` (use the localized built-in name) or a non-empty custom name. |
| `iconKey` | Yes | 1–40 characters. An unknown icon falls back to `other` with a warning. |
| `type` | Yes | `EXPENSE` or `INCOME`. |
| `sortOrder` | Yes | Integer 0–1,000,000. |
| `isSystem` | No | Written on export, ignored on import and recomputed from `builtinKey`. |
| `archivedAt` | No | `null` or an ISO-8601 instant with an offset. |
| `legacyUniqueName` | No | `null` or 1–64 characters; unique across the file and the existing ledger when non-null. |

Categories are matched in this order: `id`, `builtinKey`, `legacyUniqueName`,
then a normalized same-type name for custom categories. A matched category is
never overwritten; the preview lists fields that differ between the existing
category and the backup. A type or identity conflict skips the row and is
reported. Unmatched rows create new categories.
An unmatched category whose name duplicates an active category of the same
type is a name conflict and is skipped rather than created; archived
categories are not part of that name check.

## Record rows

| Field | Required | Rules |
| --- | --- | --- |
| `id` | Yes | UUID; must be unique within the file. |
| `categoryId` | Yes | UUID that resolves to a valid existing, merged, or newly planned category. |
| `type` | Yes | `EXPENSE` or `INCOME`; must match the resolved category's type. |
| `amountMinor` | Yes | Integer from 1 to 9,999,999,999, stored in cents. |
| `note` | No | Defaults to empty; at most 200 Unicode code points. |
| `occurredAt`, `createdAt`, `updatedAt` | Yes | ISO-8601 instants with an offset, between 1970-01-01T00:00:00Z and 2100-12-31T23:59:59Z. |
| `externalRef` | No | `null` or 1–128 non-whitespace characters; unique within the file and the existing ledger. |

Amounts are stored as integer cents; no floating-point totals are used.

### Duplicates and conflicts

- Duplicate `id` or `externalRef` rows inside the file with identical business
  content count as **duplicates in file** and are imported once.
- Matching rows with different business content are **reference conflicts**:
  none of the conflicting rows are imported, existing records are retained,
  and the conflict is listed in the preview.
- Rows already in the ledger with the same content count as **already in
  ledger** and are skipped. A same-reference row with different content is a
  reference conflict and is skipped.
- The preview reports importable rows plus four separate problem/duplicate
  categories: duplicates in file, already in ledger, reference conflicts, and
  illegal rows.

## Import transaction and budget

The preview is computed before anything is written. Confirm is disabled when
there are no importable rows and no executable budget action.

Categories and records are inserted in one Room transaction containing only the
rows that can be imported. A SQL failure rolls the whole transaction back.
Existing records and categories are never updated or deleted by import.

The monthly budget lives in Preferences DataStore, outside the Room
transaction. The preview shows the current budget and the backup budget.
Available choices depend on the values:

- Local budget unset, backup budget present: **Use backup budget** (default) or
  **Do not set a budget**.
- Local budget present, backup budget present: **Keep current budget**
  (default) or **Use backup budget**.
- Backup budget missing or `null`: no budget action; the current budget is
  unchanged.

The budget is written only after the Room transaction succeeds. If the DataStore
write fails, the result screen says that records were imported but the budget
was not applied, and offers a retry. It never claims that the whole import
rolled back.

## Export behavior

- The file contains all categories (including archived ones), all records, and
  the current global monthly budget (or `null`). Theme, hidden-amount state,
  search history, local record flags, and other app preferences are not
  exported. Imports never add or clear local record flags.
- SpendTide writes the complete JSON to a temporary cache file first, then
  copies it to the SAF destination. Success is shown only after copy, flush,
  and close succeed.
- If copying fails, SpendTide reports the failure and attempts to delete the
  target document as a half-finished file. Cross-provider atomic replacement is
  not guaranteed by SAF.
- The temporary file is removed in a `finally` block.

## Limits and recovery scope

- Maximum file size: 20 MiB.
- Maximum records: 200,000; maximum categories: 1,000.
- Only CNY is accepted. SpendTide has no multi-currency conversion.
- The format stores ledger data only. It is not an encrypted vault, and it does
  not include an API key, account, cloud credential, or device identifier.
- An existing profile can be merged with a backup, but existing matching rows
  are not overwritten. To restore to a fresh device, use an empty ledger.

For migration instructions for Mine files, see [MINE_MIGRATION.md](MINE_MIGRATION.md).
