# Recordvoice — API / Interface Documentation

Recordvoice is a purely local application: there is **no remote API** and no
network access. This document specifies the **internal programmatic
interfaces**: repository API, DAO API, and the backup file format contract.

## 1. `RecordingRepository` (data layer)

```kotlin
class RecordingRepository(context: Context, database: RecordvoiceDatabase, settings: SettingsDataStore)
```

### Recording CRUD

| Function | Returns | Description |
| --- | --- | --- |
| `observeRecordings(category, favoriteOnly, query, sort): Flow<List<Recording>>` | Flow | Reactive filtered list (SQL-side filtering) |
| `getRecording(id): Recording?` | Recording? | Fetch one |
| `insert(recording): Long` | Long | Create, returns row id |
| `update(recording)` | Unit | Update metadata |
| `delete(recording)` | Unit | Delete file + row |
| `deleteAll(): Int` | Int | Delete everything, returns count |

### Statistics

| Function | Returns |
| --- | --- |
| `totalCount()` | Int |
| `totalDurationMs()` | Long |
| `totalSizeBytes()` | Long |
| `favoriteCount()` | Int |
| `countByCategory()` | List<CategoryCount> |
| `durationByCategory()` | List<CategoryDuration> |
| `countByDaySince(days)` | List<DayBucket> |

### Files

| Function | Description |
| --- | --- |
| `recordingsDir` | Recordings directory (app-external/Music) |
| `backupsDir` | Backup ZIP directory |
| `createRecordingFileName(ext)` | Unique file name |
| `fileExists(recording)` | Whether the audio file exists |
| `clearCache()` | Remove orphaned audio files |

## 2. `RecordingDao` (Room)

Full SQL surface as described in `DATABASE.md`: insert/update/delete,
reactive `observeAll`/`observeFiltered`, aggregate queries
(`count`, `totalDurationMs`, `totalSizeBytes`, `favoriteCount`,
`countByCategory`, `durationByCategory`, `countByDaySince`).

## 3. `BackupManager`

```kotlin
class BackupManager(repository: RecordingRepository)
```

| Function | Description |
| --- | --- |
| `exportToFile(target: File): File` | Write ZIP (manifest.json + audio/) |
| `exportDefault(): File` | Timestamped ZIP in backups dir |
| `importFromFile(zip: File): Int` | Merge backup into DB, returns imported count |

`BackupData` / `BackupRecording` are `@Serializable` (kotlinx.serialization)
and define the JSON contract of `manifest.json` — see `DATABASE.md`.

## 4. `SettingsDataStore`

| Function | Description |
| --- | --- |
| `themeMode: Flow<ThemeMode>` | SYSTEM / LIGHT / DARK |
| `persianDigits: Flow<Boolean>` | Persian digits on/off |
| `sortBy: Flow<String>` | Default sort |
| `defaultCategory: Flow<String>` | Default category |
| `setThemeMode / setPersianDigits / setSortBy / setDefaultCategory` | Persist settings |

## 5. Core utilities

```kotlin
object JalaliCalendar {
    fun fromGregorian(gy, gm, gd): JalaliDate
    fun toGregorian(jy, jm, jd): Triple<Int, Int, Int>
    fun fromEpochMillis(epochMillis: Long): JalaliDate
    fun isLeapYear(jy: Int): Boolean
    fun monthLength(jy: Int, jm: Int): Int
    val MONTH_NAMES: Array<String>   // فروردین … اسفند
}

object PersianFormat {
    fun toPersianDigits(s: String): String
    fun formatDurationMs(ms: Long): String      // mm:ss
    fun formatDurationHuman(ms: Long): String   // 2 ساعت، 3 دقیقه
    fun formatSize(bytes: Long): String
    fun formatJalaliDate(epochMillis: Long): String
    fun formatJalaliLong(epochMillis: Long): String
}
```

## 6. Audio engine

```kotlin
class AudioRecorder {
    fun start(file: File)
    fun pause() / resume()
    fun stop(cancel: Boolean): RecordingResult?
    val isRecording: Boolean
    fun setTickCallback((Long) -> Unit)
}

class AudioPlayer {
    fun play(file: File): Boolean
    fun pause() / resume() / seekTo(ms: Long)
    fun setPositionCallback((pos, dur, playing) -> Unit)
    fun setCompletionCallback(() -> Unit)
    fun release()
}
```

## 7. Error contract

- Recording failures (permission / recorder / storage) are surfaced as
  `error` states in `RecordViewModel` and shown as snackbars.
- Backup/restore failures raise `IllegalStateException` /
  `IllegalArgumentException` caught at the screen boundary and reported.
- No network errors exist — the app has no network code.
