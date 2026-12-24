#!/bin/sh
# Builds GlucoGlance and installs it on a watch. Run with: sh install-mac-linux.sh
set -e
cd "$(dirname "$0")"
tools="$PWD/.tools"

fail() {
    printf '\n%s\n' "$1" >&2
    exit 1
}

download() { # url, file
    if command -v curl >/dev/null; then
        curl -fL --progress-bar -o "$2" "$1"
    elif command -v wget >/dev/null; then
        wget -q --show-progress -O "$2" "$1"
    else
        fail "Install curl first, then run this again."
    fi
}

find_watch() {
    "$adb" devices | tr -d '\r' | sed -n 's/	device$//p' | while IFS= read -r serial; do
        case "$("$adb" -s "$serial" shell getprop ro.build.characteristics </dev/null)" in
            *watch*) printf '%s\n' "$serial"; break ;;
        esac
    done
}

# A watch that's already paired connects by itself after a few seconds.
wait_watch() { # seconds
    i=0
    while [ "$i" -lt "$1" ]; do
        found=$(find_watch)
        if [ -n "$found" ]; then
            printf '%s\n' "$found"
            return
        fi
        sleep 1
        i=$((i + 1))
    done
}

ask() { # question; the answer goes in $answer
    printf '%s: ' "$1"
    read -r answer || exit 1
    answer=$(printf '%s' "$answer" | tr -d ' \r')
}

case "$(uname -s)-$(uname -m)" in
    Darwin-arm64) java_os=mac/aarch64; android_os=darwin ;;
    Darwin-*) java_os=mac/x64; android_os=darwin ;;
    Linux-x86_64) java_os=linux/x64; android_os=linux ;;
    *) fail "Google's Android tools don't support this type of computer." ;;
esac

printf '\n1 of 3: Getting the build tools\n'
# Use Android Studio's tools if it's installed. Otherwise download them to .tools.
if [ "$(uname -s)" = Darwin ]; then
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    ANDROID_HOME="$HOME/Library/Android/sdk"
    jdk_home="$tools/jdk/Contents/Home"
else
    JAVA_HOME="$HOME/android-studio/jbr"
    ANDROID_HOME="$HOME/Android/Sdk"
    jdk_home="$tools/jdk"
fi
own_tools=
if [ ! -x "$JAVA_HOME/bin/java" ] || [ ! -x "$ANDROID_HOME/platform-tools/adb" ]; then
    own_tools=yes
    JAVA_HOME="$jdk_home"
    ANDROID_HOME="$tools/sdk"
    mkdir -p "$tools"
fi
export JAVA_HOME ANDROID_HOME
adb="$ANDROID_HOME/platform-tools/adb"

if [ -n "$own_tools" ]; then
    if [ ! -d "$tools/jdk" ]; then
        echo "Downloading Java (about 200 MB)..."
        download "https://api.adoptium.net/v3/binary/latest/21/ga/$java_os/jdk/hotspot/normal/eclipse" "$tools/jdk.tar.gz"
        rm -rf "$tools/unpacked" && mkdir "$tools/unpacked"
        tar -xzf "$tools/jdk.tar.gz" -C "$tools/unpacked"
        mv "$tools/unpacked"/* "$tools/jdk"
        rm -rf "$tools/unpacked" "$tools/jdk.tar.gz"
    fi
    license="$ANDROID_HOME/licenses/android-sdk-license"
    if [ ! -f "$license" ]; then
        printf "\nThe app needs Google's Android tools. Read the license: https://developer.android.com/studio/terms\n"
        ask "Do you accept it? Type y or n"
        case "$answer" in y | Y) ;; *) fail "Stopped. Nothing was installed on the watch." ;; esac
        mkdir -p "$ANDROID_HOME/licenses"
        # Google's ID for this license. The build looks for it, then downloads what it needs.
        printf '\n24333f8a63b6825ea9c5514f83c2829b004d1fee' >"$license"
    fi
    if [ ! -d "$ANDROID_HOME/platform-tools" ]; then
        echo "Downloading Android tools (about 10 MB)..."
        download "https://dl.google.com/android/repository/platform-tools-latest-$android_os.zip" "$tools/android.zip"
        rm -rf "$tools/unpacked" && mkdir "$tools/unpacked"
        # Java can unzip, so no separate unzip program is needed.
        (cd "$tools/unpacked" && "$JAVA_HOME/bin/jar" xf "$tools/android.zip")
        chmod +x "$tools/unpacked/platform-tools/adb"
        mv "$tools/unpacked/platform-tools" "$ANDROID_HOME/platform-tools"
        rm -rf "$tools/unpacked" "$tools/android.zip"
    fi
    # Otherwise adb keeps running after this script ends.
    trap '"$adb" kill-server' EXIT
fi

printf '\n2 of 3: Building the app (several minutes the first time)\n'
# These options stop Java running on afterwards.
sh ./gradlew --no-daemon --console=plain -q -Pkotlin.compiler.execution.strategy=in-process assembleDebug || fail "The build failed. The reason is shown above."
echo "Built."

printf '\n3 of 3: Installing on the watch\n'
watch=$(find_watch)
if [ -z "$watch" ]; then
    printf '\nOn the watch, open Settings > Developer options > Wireless debugging and turn it on.\n'
    ask "Press Enter when it is on"
    echo "Looking for your watch..."
    watch=$(wait_watch 10)
fi
while [ -z "$watch" ]; do
    printf "\nThe watch wasn't found by itself, so the script needs its address.\n"
    echo "First time on this computer? Tap 'Pair new device' and type what the watch shows."
    ask "Pairing address, like 192.168.1.25:37123 (already paired? just press Enter)"
    if [ -n "$answer" ]; then
        address=$answer
        ask "Pairing code"
        "$adb" pair "$address" "$answer" || true
        watch=$(wait_watch 5)
    fi
    if [ -z "$watch" ]; then
        printf '\nGo back to the main Wireless debugging screen. The number after the colon is different there.\n'
        ask "Address on that screen"
        if [ -n "$answer" ]; then
            "$adb" connect "$answer" || true
            watch=$(wait_watch 5)
        fi
    fi
    [ -n "$watch" ] || printf "\nNo watch found. Let's try again. Press Ctrl+C to stop.\n"
done

echo "Found your watch. Installing, which can take a minute..."
"$adb" -s "$watch" install -r app/build/outputs/apk/debug/app-debug.apk || fail \
    "The install failed. If it says INSTALL_FAILED_UPDATE_INCOMPATIBLE, uninstall GlucoGlance from the watch and run this again."
"$adb" -s "$watch" shell am start -n dev.personal.glucoglance/.MainActivity >/dev/null
printf '\nDone. GlucoGlance is open on your watch. Sign in there, then turn Wireless debugging off.\n'
