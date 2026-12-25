# EONIS Native Android

This is a genuine Kotlin/Jetpack Compose Android application, separate from the existing Capacitor web APK.

## Build

Requires JDK 17 and Android SDK Platform 36.

```bash
cd android-native
gradle :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Current native MVP

- Native trip dashboard and trip-distance tracking.
- Copper Horizon native Material 3 palette: deep blue-charcoal surfaces, copper primary actions, warm amber highlights, and soft ivory text.
- Fuel entries with odometer, litres, total cost and full-tank flag.
- Full-to-full km/L calculation.
- Food, toll, parking and other expense logging, including confirmed voice entry; when Android Auto projection is active, opening EONIS on the phone starts speech recognition while Maps remains on the car display.
- Saved fuel/food places and opt-in arrival notifications after a 90-second dwell near a saved place.
- Android Auto POI category screen listing saved fuel stops and handing navigation to the host.

Trip tracking is explicitly started by the user and runs as a visible location foreground service with an ongoing notification. Stop tracking in the app to end location access. Place alerts currently use places the user saves manually; automatic discovery of every nearby station/restaurant needs a configured Places data provider and key, which is intentionally not embedded in the APK.

## Android Auto

The car experience is deliberately limited to fuel POIs and navigation. Expense entry and budget dashboards remain on the phone. The current service uses an allow-all host validator for development only; before a public/production release it must be replaced with a certificate allowlist and pass Android Auto review.

All trip, fuel, saved-place, and quick-expense records in this native MVP are currently local to the device. No location history or expense data is uploaded. Supabase account and cross-device sync still need to be connected to this native data model; the existing React app's Supabase integration and database schema are unchanged.
