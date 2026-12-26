# Migrating from Mine

SpendTide can import JSON backups exported by
[coderpage/Mine](https://github.com/coderpage/Mine). The import is read-only
until you confirm a preview. SpendTide never scans storage and does not request
storage permissions; it reads only the document you pick through Android's
Storage Access Framework (SAF).

## Where Mine stores backups

The reviewed Mine 0.6.2 build writes backups under:

```text
/storage/emulated/0/com.coderpage.mine/backup/
```

File names have the form:

```text
backup_yyyy-MM-dd HH:mm:ss.json
```

The name contains spaces and colons. A file manager may show the same location
as **Internal storage → com.coderpage.mine → backup**. The exact path can vary
by device and Mine version.

## Export and import steps

1. In Mine, open its settings/backup screen and choose **Export data**. If Mine
   asks for storage permission, grant it to Mine. SpendTide itself declares no
   storage permission.
2. Locate the exported `backup_yyyy-MM-dd HH:mm:ss.json` file using a file
   manager. If a file picker does not show the Mine directory, copy the JSON
   file to **Downloads** first.
3. In SpendTide, open **Settings → Import & export → Choose Mine backup** and
   select the file in the system picker.
4. Review the preview. It shows the backup's Mine version, device, backup time,
   declared and actual record counts, account IDs, category and record counts,
   merge details, conflicts, illegal rows, warnings, and the current budget.
5. Choose **Confirm import** only after checking the preview. The result screen
   reports inserted categories and records. Mine imports do not change the
   monthly budget.
6. Set the monthly budget separately in SpendTide's settings if desired.

## What is supported

- Mine 0.5-style backups (`client_version_code < 60`) and Mine 0.6-style backups
  (`client_version_code >= 60`).
- Mine's numeric `expense_list` keys `"1"`–`"9"` and named `category_list`
  fields, including older records that omit fields introduced later.
- Unknown icons fall back to `other` with a preview warning. A missing category
  falls back to the matching type's **Other** category and is reported.
- Multiple `accountId` values are merged into SpendTide's single ledger and
  reported as a warning. `syncStatus` is ignored.
- Notes longer than 200 Unicode code points are truncated and reported as a
  warning.
- Categories that match an existing category by ID, `builtinKey`,
  `legacyUniqueName`, or a same-type display name are merged without
  overwriting existing fields. New categories are created. The preview lists
  the fields that differ for merged categories.
- Duplicate files are not imported twice. File-internal duplicates, records
  already in the ledger, reference conflicts, and illegal rows are reported
  separately; conflicting rows are skipped rather than overwriting or deleting
  existing data.

Records with a non-blank `syncId` use `external_ref = mine:sync:<syncId>`.
Records without a usable `syncId` use
`external_ref = mine:file:<sha256-of-original-file>:<zero-based-expense-list-index>`,
so two genuinely identical rows at different indexes are not collapsed and an
unchanged file remains idempotent. SpendTide does not deduplicate by hashing
record fields.

## Limits and failure behavior

- Backups must be UTF-8 JSON objects and at most 20 MiB; at most 1,000
  categories and 200,000 records are accepted.
- Unreadable files, invalid JSON, structural errors, and unsupported top-level
  values abort the import without writing data or offering a confirmable
  preview.
- Row-level errors and conflicts do not silently disappear: they are counted
  and listed in the preview, and only importable rows are written after you
  confirm.
- Category and record writes happen in one Room transaction. The global budget
  is stored in Preferences DataStore outside that transaction; Mine backups do
  not carry a budget.
- Automated verification uses synthetic Mine fixtures; no real user backup is
  included. A real Mine backup and the system SAF picker have not been verified
  on a physical device in this repository's verification environment. Keep a
  copy of the original Mine backup until you have checked the imported result.

For SpendTide's own backup format, see [BACKUP_FORMAT.md](BACKUP_FORMAT.md).
