# Recordvoice — Database & Storage Design

## 1. Room database (`recordvoice.db`)

**Table `recordings`**

| Column         | Type    | Notes                                        |
| -------------- | ------- | -------------------------------------------- |
| `id`           | INTEGER | Primary key, auto-generated                  |
| `title`        | TEXT    | Required, validated before save              |
| `description`  | TEXT    | Optional                                     |
| `category`     | TEXT    | One of: `voice`, `music`, `note`, `interview`, `meeting`, `other` |
| `filePath`     | TEXT    | Relative path of the audio file in the app's recordings dir |
| `fileName`     | TEXT    | Original file name (backup compatibility)    |
| `durationMs`   | INTEGER | Duration read from the audio file (MediaMetadataRetriever) |
| `sizeBytes`    | INTEGER | File size                                    |
| `createdAt`    | INTEGER | Epoch millis                                 |
| `updatedAt`    | INTEGER | Epoch millis                                 |
| `favorite`     | INTEGER | 0/1 boolean                                  |

**DAOs** (`RecordingDao`)

- `insert` / `update` / `delete` / `deleteAll` — CRUD with
  `OnConflictStrategy.ABORT` and transactional file+row deletion in the
  repository.
- `observeAll` / `observeFiltered(category, favoriteOnly, query, sort)` —
  reactive lists; filtering, `LIKE` search and `ORDER BY` are done in SQL
  with a `CASE` expression for sort modes (`newest`, `oldest`, `duration`,
  `name`).
- Aggregates: `count`, `totalDurationMs`, `totalSizeBytes`,
  `favoriteCount`, `countByCategory`, `durationByCategory`,
  `countByDaySince(sinceMillis)` (per-day buckets for the 30-day chart).

**Migrations**: database is at `version = 1`. New schema changes go through
`Migration` objects added to `RecordvoiceDatabase`; `fallbackToDestructiveMigration`
is enabled as a safety net for local-only data with backups available.

## 2. Settings (Jetpack DataStore — Preferences)

File `recordvoice_settings.xml` (shared preferences file managed by
DataStore):

| Key              | Type   | Default | Meaning                 |
| ---------------- | ------ | ------- | ----------------------- |
| `theme_mode`     | string | `SYSTEM`| `SYSTEM` / `LIGHT` / `DARK` |
| `persian_digits` | bool   | `true`  | Persian digit rendering |
| `sort_by`        | string | `newest`| Default list sort mode  |
| `default_category`| string | `voice` | Default category for new recordings |

## 3. Audio file storage

- Recordings: `<app-external-files>/Music/rec_<ts>_<uuid>.m4a`
  (`getExternalFilesDir(DIRECTORY_MUSIC)`).
- Backups: `<app-external-files>/backups/recordvoice_backup_<timestamp>.zip`
- Export via SAF (`CreateDocument`) writes to a user-chosen location;
  import reads via `OpenDocument`.

## 4. Backup format (ZIP)

```
recordvoice_backup_YYYYMMDD_HHMMSS.zip
├── manifest.json          # kotlinx.serialization JSON (BackupData)
└── audio/
    ├── rec_1.m4a
    └── rec_2.m4a
```

`manifest.json`:

```json
{
  "version": 1,
  "exportedAt": 1733462400000,
  "recordings": [
    {
      "title": "جلسه",
      "description": "",
      "category": "meeting",
      "fileName": "rec_1.m4a",
      "durationMs": 5200,
      "sizeBytes": 10240,
      "createdAt": 1733462400000,
      "updatedAt": 1733462400000,
      "favorite": false
    }
  ]
}
```

Import merges all entries: metadata is inserted with fresh row ids; audio
files found in the archive are re-copied with new unique names (so imports
never overwrite existing files). Missing audio is imported as metadata-only.

## 5. Integrity & transactions

- Recordings are inserted in a single Room transaction; the file write
  happens before insertion, and delete removes the file before the row.
- Backup/restore runs as one pass; a failed import leaves the DB unchanged
  (no partial writes per file).
