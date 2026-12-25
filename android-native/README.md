# EONIS Native Android

This is the native Kotlin + Jetpack Compose EONIS application. It is not a React WebView and does not use Capacitor.

## Design system

Copper Horizon now uses a warmer ivory-forward light palette with copper actions, olive secondary accents, soft ivory cards, and blue-charcoal typography. The optional dark appearance keeps the deep navy surfaces and warm ivory text.

## Native workspace

The app now has the same 11 top-level destinations as the React EONIS workspace:

- Today
- Tasks
- Calendar
- Timeline
- Planner
- Notes
- Insights
- Accounting
- Travel
- Browser
- Settings

The navigation drawer is native Compose. The main workspace has been reorganized around the same screen hierarchy and task/travel/accounting workflows rather than the earlier four-chip prototype.

## Implemented native interactions

- Create, complete, filter, search, and delete tasks.
- Create calendar events and notes; edit note content.
- Timeline assembled from local tasks, calendar entries, expenses, and fuel records.
- Daily planner rhythm templates.
- Insights from task completion, spending, and fuel entries.
- Daily / Travel / Custom accounting ledgers, opening balances, income and expense transactions, categories, and payment labels.
- Travel overview, explicit trip start/stop, fuel log, full-to-full mileage estimate, expense capture, saved places, and voice expense review.
- Browser destination/search field opens through Android's system browser; it does not modify navigation.
- Profile display name and light/dark appearance setting.

## Data and sync status

The native screens persist their records locally on the device. The existing React app's Supabase integration and database schema have not been changed. Native Supabase authentication, cloud sync, cross-device conflict handling, full data import/export, advanced planner editing, and parity for all web-only controls still require a dedicated port and verification. This native implementation must not be described as feature-complete parity yet.

The native app does not upload trip/location history to AI services. Trip tracking remains user-started and stoppable.

## Build

Requires JDK 17 and Android SDK Platform 36.

From this directory:

```sh
gradle :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

Android Auto remains implemented through the existing native Car App service. Production host validation and Android Auto review are still required before release.
