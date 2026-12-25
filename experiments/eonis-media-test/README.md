# EONIS TEST — Android Auto media discovery experiment

This is a deliberately isolated native Android prototype. It does not modify the Capacitor EONIS app.

## What it tests

- A real AndroidX Media3 `MediaLibraryService`
- A `MediaLibrarySession` exposed to Android media browsers
- Android Auto media-app manifest declaration
- An empty browsable root and empty search results
- An idle player with **zero playable items and no audio playback**

The prototype does not generate fake tracks, play silence, or pretend that playback is happening. Its purpose is to test whether Android Auto discovers an app that exposes the media-service architecture but has no playable media.

## Important expectation

Google's Android for Cars documentation describes this architecture for apps that play audio. Therefore, discovery is not guaranteed, and an empty library may be filtered out or rejected by Android Auto. A successful service bind is not the same as being accepted into the media carousel.

## Build

Requires JDK 17, Android SDK platform 36, and Gradle 8.13.

From this directory:

```sh
gradle assembleDebug
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

A GitHub Actions workflow on this branch can also build the APK and publish it as an artifact.

## Test on the phone and car

1. Install the debug APK on the Android phone.
2. Open **EONIS TEST** once so Android registers the app normally.
3. Connect the phone to the Android Auto head unit.
4. Check the media app/source picker and the swipeable media area.
5. Record whether EONIS TEST appears, whether it opens, and whether Android Auto reports an error or hides it.
6. If it does not appear, capture the Android Auto version, phone Android version, and any relevant error/log output.

Use a parked vehicle for setup and testing. Do not interact with the phone or head unit while driving.

## Interpretation

- **Listed and opens:** Android Auto discovered this empty MediaLibraryService on this device/version. This does not establish Play Store approval or guarantee the same result on other head units.
- **Listed but empty/unusable:** Discovery works, but the host expects playable content for a usable media source.
- **Not listed:** The empty-service approach does not meet this host's discovery/eligibility behavior. It does not prove that a full, genuine audio app would fail.

## Scope boundary

No Plexamp, Spotify, Supabase, trip tracking, location, vehicle features, startup jingle, or main EONIS integration is included. This experiment must remain separate until its results are reviewed.
