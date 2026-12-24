# Builds GlucoGlance and installs it on a watch. Start it with install-windows.cmd.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'  # The progress bar makes downloads very slow.
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$project = Split-Path $PSScriptRoot
$tools = Join-Path $project '.tools'
Set-Location $project

function Stop-Install($message) {
    Write-Host "`n$message" -ForegroundColor Red
    exit 1
}

# Downloads a zip and puts its single top folder at $target.
function Get-Tool($name, $url, $target) {
    if (Test-Path $target) { return }
    Write-Host "Downloading $name..."
    $zip = Join-Path $tools 'download.zip'
    $unpacked = Join-Path $tools 'unpacked'
    if (Test-Path $unpacked) { Remove-Item $unpacked -Recurse -Force }
    Invoke-WebRequest $url -OutFile $zip -UseBasicParsing
    Expand-Archive $zip -DestinationPath $unpacked
    Move-Item (Get-ChildItem $unpacked -Directory | Select-Object -First 1).FullName $target
    Remove-Item $zip, $unpacked -Recurse -Force
}

function Find-Watch {
    foreach ($line in (& $adb devices)) {
        if ($line -match "^(.+)\tdevice$") {
            $serial = $Matches[1]
            if ((& $adb -s $serial shell getprop ro.build.characteristics) -match 'watch') {
                return $serial
            }
        }
    }
}

# A watch that's already paired connects by itself after a few seconds.
function Wait-Watch($seconds) {
    for ($i = 0; $i -lt $seconds; $i++) {
        $found = Find-Watch
        if ($found) { return $found }
        Start-Sleep 1
    }
}

try {
    Write-Host "`n1 of 3: Getting the build tools" -ForegroundColor Cyan
    # Use Android Studio's tools if it's installed. Otherwise download them to .tools.
    $env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
    $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
    $ownTools = -not ((Test-Path "$env:JAVA_HOME\bin\java.exe") -and
        (Test-Path "$env:ANDROID_HOME\platform-tools\adb.exe"))
    if ($ownTools) {
        New-Item -ItemType Directory -Force $tools | Out-Null
        $env:JAVA_HOME = Join-Path $tools 'jdk'
        $env:ANDROID_HOME = Join-Path $tools 'sdk'
        Get-Tool 'Java (about 200 MB)' `
            'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' `
            $env:JAVA_HOME
        $license = Join-Path $env:ANDROID_HOME 'licenses\android-sdk-license'
        if (-not (Test-Path $license)) {
            Write-Host "`nThe app needs Google's Android tools. Read the license: https://developer.android.com/studio/terms"
            if ((Read-Host 'Do you accept it? Type y or n').Trim() -ne 'y') { Stop-Install 'Stopped. Nothing was installed on the watch.' }
            New-Item -ItemType Directory -Force (Split-Path $license) | Out-Null
            # Google's ID for this license. The build looks for it, then downloads what it needs.
            Set-Content $license "`n24333f8a63b6825ea9c5514f83c2829b004d1fee" -Encoding ascii
        }
        Get-Tool 'Android tools (about 10 MB)' `
            'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' `
            (Join-Path $env:ANDROID_HOME 'platform-tools')
    }
    $adb = "$env:ANDROID_HOME\platform-tools\adb.exe"

    Write-Host "`n2 of 3: Building the app (several minutes the first time)" -ForegroundColor Cyan
    # These options stop Java running on afterwards, which would keep the folder in use.
    & .\gradlew.bat --no-daemon --console=plain -q '-Pkotlin.compiler.execution.strategy=in-process' assembleDebug
    if ($LASTEXITCODE -ne 0) { Stop-Install 'The build failed. The reason is shown above.' }
    Write-Host 'Built.'

    Write-Host "`n3 of 3: Installing on the watch" -ForegroundColor Cyan
    $watch = Find-Watch
    if (-not $watch) {
        Write-Host "`nOn the watch, open Settings > Developer options > Wireless debugging and turn it on."
        Read-Host 'Press Enter when it is on' | Out-Null
        Write-Host 'Looking for your watch...'
        $watch = Wait-Watch 10
    }
    while (-not $watch) {
        Write-Host "`nThe watch wasn't found by itself, so the script needs its address."
        Write-Host "First time on this computer? Tap 'Pair new device' and type what the watch shows."
        $address = (Read-Host "Pairing address, like 192.168.1.25:37123 (already paired? just press Enter)").Trim()
        if ($address) {
            $code = (Read-Host 'Pairing code').Trim()
            & $adb pair $address $code
            $watch = Wait-Watch 5
        }
        if (-not $watch) {
            Write-Host "`nGo back to the main Wireless debugging screen. The number after the colon is different there."
            $address = (Read-Host 'Address on that screen').Trim()
            if ($address) {
                & $adb connect $address
                $watch = Wait-Watch 5
            }
        }
        if (-not $watch) { Write-Host "`nNo watch found. Let's try again. Press Ctrl+C to stop." -ForegroundColor Yellow }
    }

    Write-Host 'Found your watch. Installing, which can take a minute...'
    & $adb -s $watch install -r app\build\outputs\apk\debug\app-debug.apk
    if ($LASTEXITCODE -ne 0) {
        Stop-Install ("The install failed. If it says INSTALL_FAILED_UPDATE_INCOMPATIBLE, uninstall " +
            "GlucoGlance from the watch and run this again.")
    }
    & $adb -s $watch shell am start -n dev.personal.glucoglance/.MainActivity | Out-Null
    Write-Host "`nDone. GlucoGlance is open on your watch. Sign in there, then turn Wireless debugging off." -ForegroundColor Green
} catch {
    Stop-Install "Something went wrong: $($_.Exception.Message)"
} finally {
    # Otherwise it keeps running and the folder can't be deleted.
    if ($ownTools -and $adb -and (Test-Path $adb)) { & $adb kill-server }
}
