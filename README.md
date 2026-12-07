# Obol

[![License: GPLv3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![GitHub Release](https://img.shields.io/github/v/release/97ryan/Obol?label=Release)](https://github.com/97ryan/Obol/releases)
[![F-Droid](https://img.shields.io/f-droid/v/app.obol?label=F-Droid)](https://f-droid.org/packages/app.obol/)

**Obol** is a minimalist, 100% offline-first personal budgeting app for Android written in Kotlin and Jetpack Compose, licensed under **GNU GPLv3**, and designed for strict **F-Droid** compliance.

---

## Features

- **100% Offline & Private:** Zero internet permission (`android.permission.INTERNET` is never declared), no analytics, no proprietary SDKs, and cloud backups disabled. Your financial ledger stays strictly on your device.
- **Monthly Budget Target & Pace:** Set a monthly spending ceiling and track remaining budget, daily safe spend, and spending pace against the month's progress.
- **Dual Complexity Modes:**
  - **Simple Mode (Cashflow):** Fast In/Out cashflow tracking with amount, date, and optional note.
  - **Detailed Mode (Categorized):** Full category breakdown across customizable categories (Rent/Home, Car/Transport, Food, Bills, Utilities, Discretionary, Savings, Health/Supplements, plus custom categories and Material icons).
  - **Seamless Continuity:** Switch modes anytime without losing data—uncategorized items automatically group under **Uncategorized** in Detailed Mode.
- **Intelligent Periodic Expense Amortization:** Track irregular non-monthly purchases (e.g., `$50` every `3.5 months` → `$14.29/mo`, or `$120` every `6 months` → `$20.00/mo`) using decimal months, weeks, days (`30.4375 days/month`), or years. Amortized monthly equivalents are factored directly into your monthly budget bar without double-counting lump sums.
- **Material You & Minimalist Design:** Dynamic wallpaper colors on Android 12+, 5 curated minimalist accent palettes (*Olive*, *Slate*, *Terracotta*, *Cobalt*, *Monochrome*), Light/Dark/System modes, optional **AMOLED Pure Black**, tabular numerals (`tnum`), and purposeful Compose transitions.
- **Data Portability & In-App Changelog:** Local JSON and RFC-4180 CSV export/import via Android's Storage Access Framework, plus a structured in-app What's New changelog.

---

## Architecture & Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material Design 3
- **Architecture:** MVVM + Clean Architecture (`domain` → `data` → `ui`), Kotlin Coroutines, `StateFlow`
- **Financial Math:** Strict `java.math.BigDecimal` precision across all currency, pace, and amortization calculations (never `Float` or `Double`)
- **Storage:** Room (SQLite) for categories, transactions, and periodic schedules; Jetpack DataStore (Preferences) for settings

---

## Building from Source

### Prerequisites
- JDK 17+
- Android SDK Platform 35 & Build Tools

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Build Debug / Release APK
```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

If signing secrets are omitted, `assembleRelease` cleanly outputs an unsigned release APK at `app/build/outputs/apk/release/app-release-unsigned.apk`.

### CI / Release Signing Secrets (GitHub Actions)
To enable signed APKs in `.github/workflows/release.yml`, add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (`base64 -w 0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias |
| `KEY_PASSWORD` | Signing key password |

Push a semantic version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) to run tests, compile the release APK, and publish a GitHub Release automatically.

---

## License

Obol is Free and Open Source Software licensed under the **GNU General Public License v3.0 (GPLv3)**. See [LICENSE](LICENSE) for full terms.
