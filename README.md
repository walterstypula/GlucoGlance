# GlucoGlance

Shows your latest Dexcom reading, trend arrow and its age on a Pixel Watch watch face.

**Not a medical device.** Keep the Dexcom app and its alerts on, and check it before
any treatment decision. This app has no alarms.

## Install it

Download the project, then run one script. It builds the app and puts it on your watch, on Windows,
Mac or Linux, without Android Studio: **[Install guide](BUILDING.md)**.

To change the code, open the folder in [Android Studio](https://developer.android.com/studio).

## What you'll see

| Watch face | Meaning |
|---|---|
| `123→` with `3m` | 123 mg/dL, steady, taken 3 minutes ago |
| `LOW` / `HIGH` | Below 40 / above 400 |
| `---` with `no data` | Nothing newer than 15 minutes. Check your Dexcom app |
| `---` with `sign in` | Tap to sign in |

| Arrow | Direction |
|---|---|
| `↑↑` | Going up quickly |
| `↑` or `↗` | Going up (`↗` is slower) |
| `→` | Steady |
| `↓` or `↘` | Going down (`↘` is slower) |
| `↓↓` | Going down quickly |

Some faces hide the age. Tap the number to open the app, which shows the age, the direction in
words and a graph of the last 3 hours. The shaded band is 70 to 180 mg/dL, the white dot is the
current reading, and a break in the line means readings are missing.

## Good to know

- Your phone must be online with the Dexcom app running, and the watch needs a connection
  through the phone, Wi-Fi or LTE.
- Wear OS can delay updates while the watch is idle or off your wrist.
- Dexcom Share is unofficial. Dexcom can change or block it without notice.
- Your login is stored encrypted on the watch and sent only to Dexcom. If Dexcom rejects
  it, the app erases it and asks again, so it can't lock your account by retrying.
- Outside the US, change `US_URL` in `ShareClient.kt`.
