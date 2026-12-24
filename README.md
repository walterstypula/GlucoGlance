# Glucose Glance

Shows your latest Dexcom reading, trend arrow and its age on a Pixel Watch watch face.

**Not a medical device.** Keep the Dexcom app and its alerts on, and check it before
any treatment decision. This app has no alarms.

## Before you start

- In the Dexcom app, turn on **Share** and invite at least one follower.
- You need your own Dexcom username and password (US account), not a follower's.
- Install the latest [Android Studio](https://developer.android.com/studio).

## 1. Open the project

1. Unzip the folder somewhere permanent.
2. In Android Studio choose **Open** and pick the `GlucoseGlance` folder.
3. Wait for "Gradle sync" to finish. The first run downloads a lot. If it offers to
   install a missing SDK, accept.

## 2. Connect the watch

The watch and computer must be on the same Wi-Fi network.

1. Watch: **Settings > System > About > Versions**, then tap **Build number** seven times.
2. Watch: **Settings > Developer options**. Turn on **ADB debugging**, then
   **Wireless debugging**, and allow it on your network.
3. Watch: open **Wireless debugging > Pair new device**. Leave the code on screen.
4. Android Studio: **Device Manager > Pair Devices Using Wi-Fi > Pair using pairing code**.
   Pick the watch and enter the code.

If the watch doesn't appear, use the Terminal in Android Studio. `adb` is in the SDK's
`platform-tools` folder:

    adb pair IP:PAIRING_PORT      (from the "Pair new device" screen)
    adb connect IP:PORT           (from the main Wireless debugging screen)

## 3. Install and sign in

1. Choose the watch in the device menu at the top and press the green **Run** button.
2. On the watch, enter your Dexcom username and password and tap **Sign in**.
3. Check that the number matches your Dexcom app.

## 4. Add it to your watch face

1. Touch and hold the watch face, tap the edit (pencil) button, and swipe to the
   complications.
2. Tap a slot and choose **Glucose Glance > Glucose**.

Not every slot accepts it. Try another slot, or a face with larger ones.
When it works, turn Wireless debugging off: it saves battery and is safer.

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
