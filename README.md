# Standalone Media Preview

This is a standalone Android app. It does not use Xposed/LSPosed, hooks, camera interception, or camera-feed replacement in other apps.

## Features
- Lists launchable apps installed on the device (subject to Android package-visibility rules).
- Multi-select apps and save the selection locally.
- Open any selected app from the saved list.
- Pick a photo or video using Android's system picker.
- Preview photos and loop video playback inside this app.

## Important limitation
Android does not provide an ordinary third-party app with a public API to kill another app's camera or replace that app's camera input. The selected media preview works only inside this app. Opening another app does not change that app's camera behavior.

## Build
Open this project in Android Studio with JDK 17 and Android SDK 34, then build the `app` debug variant. The project uses AndroidX AppCompat, Material Components, and View Binding.
