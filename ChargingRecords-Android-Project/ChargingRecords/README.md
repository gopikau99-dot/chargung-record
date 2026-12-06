# Charging Records (Android)

Native Android app project for Samsung Galaxy S21 FE 5G.

## What it records
- Battery percentage and time when a charging session begins.
- Percentage and timestamp updates while charging.
- Session end time and ending percentage when unplugged.
- Whether the session reached 100%.
- Plug type and estimated charging mode.
- Local SQLite history stored on the phone.

## Important charging-mode limitation
Android's public APIs do not consistently expose Samsung's exact "Fast charging" / "Super fast charging" UI state. This app estimates Standard / Fast / High-power from available voltage/current telemetry. Treat the mode as an estimate, not a certified charger classification. A session can also show unknown when the device does not expose useful current telemetry.

## Build an APK
1. Open this folder in Android Studio (Giraffe or newer).
2. Allow Gradle sync and install Android SDK 35 if prompted.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install `app/build/outputs/apk/debug/app-debug.apk` on the S21 FE.
5. Open the app and tap **START AUTO TRACKING**. Keep the persistent notification enabled.

The GitHub Actions workflow in `.github/workflows/build-apk.yml` can also build a debug APK after you push this project to a GitHub repository.

## Notes
- This initial build keeps data locally on the phone; no account or internet is needed.
- Android may restrict automatic service restart after reboot depending on OS version and battery settings. If tracking stops after reboot, open the app and start tracking again.
- The current screen provides session history and basic overview. More detailed charts, filters, CSV export and charger comparisons can be added in the next iteration.
