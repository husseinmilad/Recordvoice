# گزارش تست / Test Report

## خلاصه / Overview

این گزارش نتایج تست‌های خودکار (unit tests) و تست‌های Build پروژه
Recordvoice را منعکس می‌کند. نتایج عینی پس از اجرای CI در این فایل
به‌روز می‌شود.

## ساختار تست‌ها / Test Suites

| Suite | مسیر | وضاحت |
| --- | --- | --- |
| `JalaliCalendarTest` | `app/src/test/.../core/util/JalaliCalendarTest.kt` | تبدیل‌های Gregorian ↔ Jalali، سال‌های کبیسه، roundtrip |
| `PersianFormatTest` | `app/src/test/.../core/util/PersianFormatTest.kt` | اعداد فارسی، duration، size، تاریخ شمسی |
| `BackupSerializationTest` | `app/src/test/.../data/backup/BackupSerializationTest.kt` | roundtrip JSON manifest پشتیبان |

## نتایج / Results

<!-- این بخش پس از اجرای CI به‌روز می‌شود -->

_در انتظار اجرای CI — نتایج پایین‌تر پس از اتمام Workflow اضافه می‌شود._

## دستور اجرا / How to run

```bash
./gradlew testDebugUnitTest
```

 گزارش: `app/build/reports/tests/testDebugUnitTest/index.html`
