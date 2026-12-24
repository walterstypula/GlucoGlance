# GlucoGlance: project notes

Wear OS app for the owner's Pixel Watch 5. Shows the latest Dexcom reading, trend arrow
and age as a watch-face complication. Personal use, sideloaded.
See BUILDING.md for setup steps. Keep it short and written for people who have never programmed.

## Status (24 December 2026)

- Verified by the owner on a Pixel Watch 5 on 24 December 2026, as GlucoGlance with the graph and
  direction words. Builds with the install script or Android Studio on Windows.
- Region and units: US, mg/dL. The owner is new to Android Studio: give click-by-click steps.
- Watch face checked on Wear OS 6 in an emulator (Utility face). RANGED_VALUE deliberately has no age,
  because small round slots drew it over the number. SHORT_TEXT and LONG_TEXT keep it.
- Not measured yet: battery use, and how much Wear OS delays updates overnight.
- Renamed from Glucose Glance on 24 December 2026, including the application ID. The watch treats it
  as a new app: sign in again, add the complication again, and uninstall the old one.
- Missing readings, old readings, LOW and HIGH were checked in an emulator at watch size with a mock
  server.
- The Windows script installed the app on the owner's watch on 24 December 2026. The watch was already
  paired, so the script's pairing step is untested. The Mac and Linux script was only tested in Git
  Bash on Windows.
- Screenshots in `docs/screenshots/` use made-up readings from an emulator at watch size. The project is
  public, so never publish screenshots of the owner's real readings.
- Automated tests are not in the project. The Share client was tested during
  development against a mock server.

## Preferences

- Never add a co-author to any commit.

## How it works

Code is in `app/src/main/kotlin/dev/personal/glucoglance/`.

| File | Job |
|---|---|
| `ShareClient.kt` | Dexcom Share calls: account ID, session ID, last 3 hours of readings |
| `GlucoseRepository.kt` | Sign-in, refresh, session renewal, throttling |
| `AlarmReceiver.kt` | `AlarmReceiver` and `Schedule`: exact alarm about 20 s after each reading is due |
| `GlucoseComplicationService.kt` | SHORT_TEXT, LONG_TEXT and RANGED_VALUE complications |
| `MainActivity.kt` | Sign-in screen and current reading, direction and graph, plain Android views |
| `GraphView.kt` | 3-hour graph in the app, drawn on a Canvas. Band is 70-180 mg/dL |
| `Store.kt` | Storage encrypted with an Android Keystore key |
| `Reading.kt` | Reading model, trend arrows, staleness rule |

`install-windows.cmd` (runs `tools/install-windows.ps1`) and `install-mac-linux.sh` build the app and
install it on the watch. They use Android Studio's tools if present, otherwise they download Java and
adb to `.tools/`. Keep the two in step. They must ask before accepting Google's SDK license.
If `compileSdk` changes, check that the license ID in both scripts still works.

Versions: AGP 9.0.1 (built-in Kotlin, no separate plugin), Gradle 9.1.0, compileSdk 36,
targetSdk 35, minSdk 33, watchface-complications-data-source-ktx 1.3.0.

## Rules to keep

- Never show a reading 15 minutes old or older as current. The complication timeline
  switches to `---` by itself, even if the app isn't running.
- The graph must not highlight an old reading or draw a line across missing ones.
- If Dexcom rejects the sign-in, erase it and stop. Retrying could lock the account.
- Never log, commit or ask for the Dexcom password. It is typed only on the watch.
- Not a medical device. Keep the treatment warning, and don't present any vibration
  feature as a replacement for Dexcom's own alerts.
- Keep the "Not affiliated with Dexcom" statement in README.md and BUILDING.md.
- Dexcom Share is unofficial and may change. The official API is delayed by 1 hour in the US.

## Ideas discussed, not started

- Graph on the watch face (the app itself has one)
- High/low vibration
- Checking every 10 minutes, all day or only overnight, to save battery

Open source alternatives discussed: GlucoDataHandler, GlucoWatch, xDrip+, Juggluco.
