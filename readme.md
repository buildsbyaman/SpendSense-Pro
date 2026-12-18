<p align="center">
  <img src="brand/spendsense-rupee.svg" alt="SpendSense Pro app logo" width="240">
</p>

<h1 align="center">SpendSense Pro</h1>

<p align="center">
  A private, local-first personal finance tracker for Android.
</p>

SpendSense Pro helps you track wallets, expenses, income, transfers, budgets, subscriptions, and spending trends without an account, cloud service, or internet connection. All financial data stays on the device unless you explicitly export a backup.

## Features

- **Local-first ledger** with no account and no internet permission.
- **Multiple wallets** for bank, card, digital, and cash accounts, with derived balances and saved ordering.
- **Transactions** for expenses, income, and transfers, including categories, notes, dates, and source/destination wallets.
- **Transaction history** with search, type/date/category/wallet filters, spend-size filters, sorting, paging, and day grouping.
- **Budgets** per expense category with monthly recurring or custom date ranges, progress, and over-budget states.
- **Subscriptions** with weekly, monthly, quarterly, and yearly schedules, billing-date previews, and monthly-equivalent totals. Subscriptions are planning records and do not post transactions automatically.
- **Analytics** for monthly or all-time reporting, with wallet filters, category breakdowns, income/expense trends, and line or bar charts.
- **Custom categories** with icons, colors, hide/restore support for built-in categories, and independent expense/income ordering.
- **Currency support** for standard and custom currencies, optional amount conversion, and locally stored exchange rates.
- **Profile and preferences** for name, avatar, appearance, display refresh rate, reporting month start, and app lock.
- **Reminders** for expense check-ins, daily wrap-ups, and bills/spending, with daily, weekday, weekend, and weekly schedules.
- **Encrypted full backup and restore** using a password-protected JSON file.
- **CSV and JSON report exports** with selectable sections, transaction columns, date ranges, and filters.

## Privacy and security

- SpendSense Pro does not request the Android `INTERNET` permission.
- Financial records are stored locally in SQLite; profile settings and reminders use local preferences.
- Android Auto Backup is disabled. Data leaves the device only through a user-created export or backup.
- Card and bank account numbers are encrypted with an Android Keystore-backed key. Only the final four digits are stored separately for display.
- Full backups use an encrypted JSON envelope with PBKDF2-HMAC-SHA256 key derivation (600,000 iterations) and AES-GCM encryption.
- App Lock uses the device authentication prompt and can protect the app when it returns to the foreground.
- Restoring a backup replaces the current ledger. It does not merge records with existing data.

## Tech stack

| Area | Technology |
| --- | --- |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose, Material 3, Compose BOM 2026.02.01 |
| Build | Gradle 9.6.0, Android Gradle Plugin 9.5.3 |
| Android SDK | Minimum 29, compile/target 37 |
| Persistence | SQLite through `SQLiteOpenHelper`, `SharedPreferences` for preferences |
| Security | Android Keystore, AES-GCM backups, biometric/device-credential app lock |
| Testing | JUnit 4, AndroidX Test, Espresso, Compose UI Test |

## Project structure

```text
.
├── app/                                  Android application module
│   ├── src/main/java/.../finance/        Ledger, SQLite persistence, analytics, exports, backup
│   ├── src/main/java/.../ui/             Compose screens and UI state
│   ├── src/main/java/.../notifications/  Reminder scheduling and receivers
│   ├── src/main/java/.../preferences/    Profile and app preferences
│   ├── src/main/java/.../platform/       Android-specific helpers
│   ├── src/main/java/.../demo/           Development-only demo data
│   ├── src/main/res/                     Resources, launcher icons, and themes
│   ├── src/test/                         Unit tests
│   ├── src/androidTest/                  Instrumented tests
│   └── features.md                       Detailed feature and routing reference
├── core/model/                           Pure Kotlin domain module
│   ├── src/main/kotlin/.../finance/      Ledger models, money formatting, analytics
│   └── src/test/kotlin/                  Domain unit tests
├── gradle/                               Gradle wrapper and version catalog
├── build.gradle.kts                      Root build configuration
├── settings.gradle.kts                   Includes :app and :core:model
├── gradle.properties                     Project-wide Gradle settings
└── readme.md
```

## Architecture

SpendSense Pro is a single-activity Compose application with a shared Kotlin domain module.

- `:core:model` contains pure Kotlin ledger models, money handling, reporting-period logic, budget calculations, subscription schedules, and analytics calculations.
- `:app` contains the Android UI, SQLite storage, DAO queries, preferences, reminders, app lock, exports, and backup handling.
- Wallet balances are derived from opening balances plus stored transaction effects rather than maintained as separate running totals.
- The active ledger is hydrated from local storage and refreshed after mutations so Home, History, Analytics, budgets, subscriptions, and wallets remain consistent.
- The database uses additive schema migrations so existing local data is preserved across upgrades.

## Requirements

- Android Studio with support for Android Gradle Plugin 9.5.3.
- JDK 25, as configured for the Gradle daemon in `gradle/gradle-daemon-jvm.properties`.
- Android SDK Platform 37.
- An Android device or emulator running Android 10 (API 29) or newer.

Gradle itself is provided by the wrapper. Do not install a separate Gradle version for normal development.

## Release builds

Release builds are signed with the upload keystore. Copy `keystore.properties.example` to `keystore.properties`, then set `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` locally. Both `keystore.properties` and the keystore are git-ignored.

```bash
./gradlew :app:bundleRelease
```

The signed bundle is written to `app/build/outputs/bundle/release/`. Do not commit or share the keystore or its passwords.

## Data and backup

- The local database is `spendsense_pro.db` (schema version 13).
- Full backups are encrypted JSON files with a minimum 12-character password and a 16 MB file limit.
- Restore validates the backup format, version, IDs, wallet references, dates, amounts, and wallet-number formats before replacing the ledger.
- Report exports support CSV and JSON with selectable transactions, wallets, categories, plans, preferences, and summary totals.
- There is no selective import or merge flow; restore replaces the current data.

## Current scope

- Local-only operation; there is no cloud sync or multi-device sync.
- No automatic bank or statement import.
- Subscriptions generate schedule previews but not transactions.
- Report exports are limited to CSV and JSON.
- Backups are full replacements, not merge operations.