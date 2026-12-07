# Recordvoice — Architecture

## 1. Overview

**Recordvoice / جامع ضبط صدا** is an offline-first Android voice recorder
and voice-note manager. All data is stored locally: recording metadata in
Room/SQLite, settings in DataStore, audio files in the app-private external
files directory. The app never requires a network connection.

- **Package**: `com.recordvoice.app`
- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3, custom Vazirmatn typography, full RTL
- **Min SDK 26 / Target SDK 34 / compileSdk 34**

## 2. Architectural style

Modular single-module app organized in layers (Clean Architecture-lite):

```
app/src/main/java/com/recordvoice/app/
├── core/
│   ├── audio/        AudioRecorder (MediaRecorder), AudioPlayer (MediaPlayer)
│   ├── di/           AppContainer (manual DI), ViewModelFactory, composition local
│   └── util/         JalaliCalendar, PersianFormat
├── data/
│   ├── local/        Recording (entity), RecordingDao, RecordvoiceDatabase,
│   │                 SettingsDataStore (Jetpack DataStore)
│   ├── backup/       BackupManager (ZIP export/import)
│   └── repository/   RecordingRepository (single source of truth)
├── domain/
│   ├── model/        StatsData
│   └── usecase/      StatsUseCase
└── ui/
    ├── theme/        Material 3 colors, typography (Vazirmatn), RecordvoiceTheme
    ├── common/       RecordingCard, EmptyState, ConfirmDialog, ...
    ├── home/         HomeScreen + HomeViewModel
    ├── record/       RecordScreen + RecordViewModel
    ├── player/       PlayerScreen + PlayerViewModel
    ├── edit/         EditScreen + EditViewModel
    ├── stats/        StatsScreen + StatsViewModel
    ├── settings/     SettingsScreen + SettingsViewModel
    └── backup/       BackupScreen + BackupViewModel
```

**Layering rules**

- `ui` never touches `data` directly; it only talks to ViewModels.
- `data` implements what `domain`/`ui` needs; the repository is the single
  source of truth for recordings.
- `core` is pure infrastructure (no UI or business rules).

## 3. Data flow

1. **Record**: `RecordScreen` → `RecordViewModel` → `AudioRecorder` (MediaRecorder)
   → on stop, duration/size read from the file → `RecordingRepository.insert`
   (Room, transactional with the audio file write).
2. **List**: `HomeViewModel` observes a Room `Flow` (`observeFiltered`) that
   applies search / category / favorite / sort filters at the SQL level, so
   the list updates reactively after any change.
3. **Play**: `PlayerViewModel` → `AudioPlayer` (MediaPlayer) with progress,
   seek, share (FileProvider) and delete (confirm dialog).
4. **Stats**: `StatsUseCase` aggregates counts/duration/size per category and
   per-day buckets via SQL `GROUP BY` queries.
5. **Backup**: `BackupManager` serializes all recordings to a `manifest.json`
   inside a ZIP, attaching each audio file; import re-inserts metadata and
   re-copies audio files with fresh names.

## 4. State management

- ViewModels expose `StateFlow`s; screens collect with `collectAsState`.
- Room `Flow`s drive the list; DataStore `Flow`s drive settings.
- All heavy work (DB, file IO) runs on `viewModelScope` coroutines.

## 5. Error handling

- Recording errors (permission denied, recorder failure, storage failure)
  surface as snackbars with distinct messages.
- File-missing recordings still render, with a clear "file not found" card.
- Backup/restore failures are reported per-operation.
- Destructive actions (delete one, delete all, restore) always require
  explicit confirmation.

## 6. Security & privacy

- Single permission: `RECORD_AUDIO`. No `INTERNET` permission at all.
- Audio files live in app-private external storage (`getExternalFilesDir`),
  so no storage permission is needed and files are removed with the app.
- No analytics, no telemetry, no network calls.
- User input is validated (title required before record/save).
- Delete operations are confirmed before execution.
