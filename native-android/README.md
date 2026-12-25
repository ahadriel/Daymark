# EONIS Native Android

This directory is the native Android implementation of EONIS. It is a Kotlin + Jetpack Compose application; it does not embed the React web app or use Capacitor.

## Open in Android Studio

Open the `native-android/` directory as the project root. Use JDK 17 and Android SDK 36. Gradle 8.13 and the Android Gradle Plugin are configured by the project.

## Supabase configuration

The app uses the existing EONIS Supabase project through the Kotlin Supabase SDK. Supply the project URL and **publishable/anon key** at build time:

- Gradle properties: `SUPABASE_URL`, `SUPABASE_ANON_KEY`
- Or environment variables with those names.

Never put a Supabase service-role key in the Android app. The native client is intentionally configured with the public client key; database access must continue to be protected by the existing Supabase RLS policies.

## Build a debug APK

From this directory, run:

```sh
gradle :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Current implementation status

- Native Kotlin Activity and Jetpack Compose UI.
- Copper Horizon dark Material 3 design tokens.
- Native bottom navigation and initial dashboard shell.
- Supabase Kotlin client initialization, configured only from build-time credentials.
- No Supabase schema, RLS policy, account, or production data changes.

This is the native foundation, not yet a complete port of every React feature. Trips, expenses, vehicle setup, sign-in UI, data repositories, offline persistence, and Android Auto integration still need to be ported and tested before replacing the current app.
