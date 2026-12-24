# GlucoGlance

Shows your latest Dexcom reading, trend arrow and its age on a Pixel Watch watch face.

<p align="center">
  <img src="docs/screenshots/steady.png" width="190" alt="118 with a flat arrow, steady, and a 3-hour graph">
  <img src="docs/screenshots/going-up.png" width="190" alt="149 with a slanted up arrow, going up, and a 3-hour graph">
  <img src="docs/screenshots/going-up-quickly.png" width="190" alt="214 with two up arrows, going up quickly, and a 3-hour graph">
  <img src="docs/screenshots/going-down.png" width="190" alt="124 with a slanted down arrow, going down, and a 3-hour graph">
</p>
<p align="center"><em>The app at watch size, with example readings</em></p>

**Not a medical device.** Keep the Dexcom app and its alerts on, and check it before
any treatment decision. This app has no alarms.

**Not affiliated with Dexcom.** GlucoGlance is an independent personal project. It is not made,
endorsed or supported by Dexcom, Inc., so please don't contact Dexcom for help with it. Dexcom is a
trademark of Dexcom, Inc.

## Install it

Download the project, then run one script. It builds the app and puts it on your watch, on Windows,
Mac or Linux, without Android Studio: **[Install guide](BUILDING.md)**.

To change the code, open the folder in [Android Studio](https://developer.android.com/studio).

## What you'll see

<p align="center">
  <img src="docs/screenshots/watch-face.png" width="220" alt="Watch face with 118 and a flat arrow above the time, taken 5 minutes ago">
</p>
<p align="center"><em>An example reading above the time: 118, steady, taken 5 minutes ago</em></p>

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

Small round slots show only the number and arrow, and some faces hide the age too. Tap the number to
open the app, which shows the age, the direction in words and a graph of the last 3 hours. The shaded band is 70 to 180 mg/dL, the white dot is the
current reading, and a break in the line means readings are missing.

## Good to know

- Your phone must be online with the Dexcom app running, and the watch needs a connection
  through the phone, Wi-Fi or LTE.
- Wear OS can delay updates while the watch is idle or off your wrist.
- Dexcom Share is unofficial. Dexcom can change or block it without notice.
- Your login is stored encrypted on the watch and sent only to Dexcom. If Dexcom rejects
  it, the app erases it and asks again, so it can't lock your account by retrying.
- Outside the US, change `US_URL` in `ShareClient.kt`.
