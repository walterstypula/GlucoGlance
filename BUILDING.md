# Install GlucoGlance on your watch

You don't need to know programming, and you don't need Android Studio. A script builds the app
and puts it on your watch.

**GlucoGlance is not a medical device.** Keep the Dexcom app and its alerts on, and check it
before any treatment decision.

**Not affiliated with Dexcom.** This is an independent project, not made, endorsed or supported by
Dexcom, Inc.

## What you need

- A Wear OS watch with Android 13 (Wear OS 4) or newer. Verified to work on a
  Pixel Watch 5. Other watches are untested.
- Your own Dexcom username and password (US account). In the Dexcom app, turn on **Share** and
  invite at least one follower.
- A Windows, Mac or Linux computer with about 3 GB of free space, on the same Wi-Fi as the
  watch. Linux computers with ARM processors won't work.

## 1. Get the watch ready

1. Open **Settings > System > About > Versions** and tap **Build number** seven times. This
   turns on a hidden menu called Developer options.
2. Open **Settings > Developer options** and turn on **ADB debugging**.
3. Turn on **Wireless debugging** and allow it on your network.

## 2. Run the script

[Download the project](https://github.com/walterstypula/GlucoGlance/archive/refs/heads/main.zip)
and unzip it. Then follow the line for your computer.

**Windows:** open the unzipped folder and double-click **install-windows**. If Windows warns you
about the file, choose **Run**, or **More info > Run anyway**.

**Mac:** press **Command + Space**, type `Terminal` and press **Return**. Type `sh` and a space,
drag the **install-mac-linux.sh** file into the window, and press **Return**.

**Linux:** open a terminal, go to the unzipped folder and run:

```bash
sh install-mac-linux.sh
```

The script asks you for:

1. **Google's license.** Read it at the link shown, then type `y` to accept. You're only asked
   once, and not at all if you have Android Studio.
2. **The pairing address and code**, the first time you use this computer. On the watch, open
   **Wireless debugging > Pair new device** and type in what it shows.
3. **A second address**, if the watch doesn't connect by itself. It's on the main
   **Wireless debugging** screen, and the number after the colon is different.

The first run downloads the build tools and can take several minutes. It has worked when you see
**Done** and GlucoGlance opens on your watch.

## 3. Finish on the watch

1. Sign in with your Dexcom username and password. Type them only on the watch, never on the
   computer.
2. Check that the number matches your Dexcom app.
3. Touch and hold your watch face, tap the pencil, and swipe to the complications. Tap a slot and
   choose **GlucoGlance > Glucose**. If a slot doesn't offer it, try another.
4. Turn **Wireless debugging** off. This saves battery and is safer.

## Update later

Download and unzip the project again, turn **Wireless debugging** back on, and run the script.
It finds a watch you've already paired by itself. If it still asks for a pairing address, press
**Enter** and type the address from the main **Wireless debugging** screen. You stay signed in.

## If something goes wrong

It's always safe to run the script again.

| Problem | What to do |
|---|---|
| The watch won't pair or connect | Check that both are on the same Wi-Fi, not a guest network, and turn off any VPN. Turn Wireless debugging off and on, then use the new address and code |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The app on the watch was built on a different computer. Uninstall it from the watch, then run the script again and sign in again |
| A download fails | Delete the `.tools` folder inside the project folder, then run the script again. On Mac and Linux, folders starting with a dot are hidden |

Still stuck? [Open an issue](https://github.com/walterstypula/GlucoGlance/issues) with the last
lines the script showed. Issues are public, so leave out your Dexcom sign-in, pairing code and
glucose readings.

## Remove it from the computer

Delete the project folder. The tools the script downloaded are in its `.tools` folder. The build
also keeps files in a `.gradle` folder in your home folder, which you can delete if you don't
build other Android apps.
