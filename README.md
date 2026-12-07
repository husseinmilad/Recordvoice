# Recordvoice / جامع ضبط صدا

یک اپلیکیشن **اندروید**، **آفلاین** و **کاملاً فارسی** برای ضبط صدا، مدیریت
ثبت‌های صوتی، مرور و پخش آن‌ها، آمار و پشتیبان‌گیری.

Recordvoice — a fully offline, Persian (RTL) Android voice recorder for
recording, organizing, playing and backing up voice recordings.

## مزایا / Features

- 🎙 **ضبط صدا واقعی** — ضبط با میکروفون، توقف موقت، نمایش زمان‌سنج
- 🗂 **مدیریت ثبت‌ها** — ساخت، ویرایش، دسته‌بندی، علاقه‌مندی، حذف با تأیید
- 🔍 **جستجو، فیلتر و مرتب‌سازی** — جستجوی متن، فیلتر دسته‌بندی، مرتب‌سازی
  بر اساس تاریخ / مدت / نام
- 📊 **داشبورد آماری** — تعداد، مدت و حجم کل، توزیع بر اساس دسته‌بندی و
  نمودار ثبت‌های ۳۰ روز گذشته
- 📅 **تاریخ شمسی (جلالی)** — نمایش تمام تاریخ‌ها با سال و ماه شمسی
- 🔢 **اعداد فارسی** — نمایش اعداد به‌صورت فارسی (قابل تنظیم)
- 🌗 **روشن و تاریک** — تم Light / Dark / System
- 💾 **ذخیره‌سازی محلی** — Room/SQLite برای داده‌های ساختاریافته، DataStore
  برای تنظیمات؛ بدون هیچ نیاز به اینترنت
- 📦 **پشتیبان‌گیری و بازیابی** — فایل ZIP شامل ثبت‌ها و فایل‌های صوتی،
  قابل بازیابی در هر دستگاه
- 📤 **ارسال فایل‌های صوتی** — اشتراک‌گذاری ضبط‌ها از طریق متون ترجیحی
- ♿ **در دسترس‌پذیری** — تایپوگرافی Vazirmatn، contrast مناسب، لحن یکسان

## معماری / Architecture

```
core/     — AudioRecorder/AudioPlayer, DI container, JalaliCalendar, PersianFormat
data/     — Room (Recording, DAO, Database), DataStore, BackupManager, Repository
domain/   — StatsData, StatsUseCase
ui/       — Compose + Material 3 screens & ViewModels
```

معماری لایه‌ای (Clean Architecture سبک)، نگهداری وضعیت با StateFlow و
Repository، و ذخیره‌سازی کاملاً محلی. برای جزئیات،
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) را ببینید.

## ساخت و نصب / Build & Install

### الزامی‌ها / Requirements

- JDK 17
- Android Studio Hedgehog+ (یا Gradle Wrapper که در repo نصب شده)

### با Gradle / With Gradle

```bash
chmod +x gradlew
./gradlew assembleDebug        # تولید APK debug قابل نصب
./gradlew assembleRelease     # ساخت APK/AAB release
./gradlew testDebugUnitTest   # اجرای تست‌های واحد
```

خروجی‌های ساخت:

- `app/build/outputs/apk/debug/app-debug.apk` — قابل نصب (signed)
- `app/build/outputs/apk/release/app-release-unsigned.apk`
- `app/build/outputs/bundle/release/app-release.aab`

### با GitHub Actions / CI

Workflow `.github/workflows/build.yml` در هر push، APK، تست‌ها و گزارش
تست را تولید می‌کند و در tag `v*` به GitHub Release انتشار می‌دهد. همچنین
از بخش Actions می‌توان آن را با `workflow_dispatch` به‌صورت دستی اجرا کرد.

### نصب APK / Install

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## مستندات / Documentation

| فایل | توضیح |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | معماری نرم‌افزار، لایه‌ها، جریان داده |
| [docs/DATABASE.md](docs/DATABASE.md) | ساختار پایگاه داده، تنظیمات، فایل پشتیبان |
| [docs/API.md](docs/API.md) | API داخلی (Repository/DAO/Backup) |
| [docs/USER_GUIDE.md](docs/USER_GUIDE.md) | راهنمای نصب و استفاده |
| [CHANGELOG.md](CHANGELOG.md) | تغییرات نسخه‌ها |
| [reports/TEST_REPORT.md](reports/TEST_REPORT.md) | گزارش تست |
| [reports/BUGFIX_REPORT.md](reports/BUGFIX_REPORT.md) | گزارش خطاها و اصلاحات |

## مجوزها / Permissions

فقط یک مجوز: **RECORD_AUDIO** (میکروفون). هیچ مجوز Internet یا storage
در مانیفست وجود ندارد؛ اپلیکیشن به‌صورت کامل آفلاین است.

## اطلاعات فنی / Technical

- package: `com.recordvoice.app`
- minSdk 26 · targetSdk 34 · Kotlin 2.0 · Compose Material 3
- پلتفرم: Android Native (بدون web view، بدون سرور)

## جواز / License

MIT — جزئیات در فایل LICENSE.
