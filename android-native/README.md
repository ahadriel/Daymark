# EONIS Native Android

This is the native Kotlin + Jetpack Compose EONIS application. It is not a React WebView and does not use Capacitor.

## Design system

Copper Horizon uses a warm ivory light palette with copper actions, olive secondary accents, soft ivory cards, and blue-charcoal typography. The optional dark appearance keeps deep navy surfaces and warm ivory text.

## Native workspace

The native app includes these destinations:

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
- Feature Lab
- Settings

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
- Feature Lab contains the 300-item feature roadmap. Selecting an item records a preference; it does not claim the feature is implemented.

## Supabase authentication and sync

The native Settings screen includes Supabase email/password sign-in, encrypted session persistence using Android Keystore, refresh-token handling, sign-out, and manual sync.

The native sync bridge currently handles:
- Tasks
- Calendar events
- Notes
- Accounting ledgers and transactions
- Travel fuel logs, travel expenses, saved places, trip distance/profile fields, and selected feature IDs

The repository migrations define the required tables and user-scoped row-level security. The EONIS workspace migration is present in the repository and has been applied to the linked Supabase project. Cloud sync still needs end-to-end sign-in testing with the user's account and broader conflict/deletion handling before it should be called production-complete.

## Android Auto

EONIS declares the Android for Cars POI category and includes a native Car App service. The car experience is intentionally read-only: it shows the trip summary, recent fuel and travel expense records, and saved places. It does not start location tracking or alter navigation routes from the car screen. Host validation and an Android Auto review are still required before public release.

## Known parity work

The 300-item Feature Lab is a roadmap, not a claim that all 300 capabilities are already functional. Advanced recurrence/reminders, editable planner blocks and focus sessions, calendar rescheduling, attachments, comprehensive reports/import-export, and robust bidirectional conflict/deletion handling remain follow-up work.

Trip/location history is not sent to AI services. Trip tracking remains explicitly user-started and stoppable.

## Build

Requires JDK 17 and Android SDK Platform 36.

From this directory:

```sh
gradle :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`
