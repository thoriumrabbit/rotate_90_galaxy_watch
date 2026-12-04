# Galaxy Watch – Rotate Screen

Rotate your Wear OS watch screen 90° with a long-press of the bottom button –
made for reading **Google Maps on the watch while driving**, when your wrist is
on the steering wheel and the screen is sideways.

Plus an optional **Compass** app.

> Tested on a **Galaxy Watch4 Classic**. Needs Wear OS 3 or newer (API 30+).
> Installed by sideloading over Wi-Fi with `adb`. No phone app, no root.

## Features

**Rotate Screen** (`com.hung.rotatetile`, v3.3)
- **Hold the bottom button ~0.5 s** → rotate 90° (short vibration). Hold again → back to normal.
  A short press is still *Back*.
- **Tiles** in three sizes: *Rotate Screen*, *Rotate Screen (small)* and *Rotate Screen (large)*. Tap to toggle.
- While rotated, the screen is kept on (Always-On Display is drawn by a separate
  low-power chip and can't rotate). After **30 minutes** the screen is allowed to
  turn off again, so a forgotten rotation won't keep the display on forever.

**Compass** (`com.hung.compass`, v2.0, optional)
- A simple compass with an incline / bubble-level mode (tap the centre to switch).
  It stays correct while the screen is rotated.

Languages: English by default. Watches set to Vietnamese show Vietnamese labels.

## Install

### 1. Prepare the watch

- *Settings → About watch → Software information*: tap **Software version** 5×
  to unlock Developer options.
- *Settings → Developer options*: turn on **ADB debugging** and **Wireless debugging**.
  The watch and the computer must be on the same Wi-Fi.
- Keep the *Wireless debugging* screen open. It shows the IP:port, and the first time
  you'll also need *Pair new device* (IP:port + 6-digit code).

### 2a. Windows 10/11: one-file quick install (easiest)

1. Download **[`quick-install.bat`](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/quick-install.bat)**.
   If the browser opens it as text, go back and use *right-click → Save link as…*.
2. Double-click it. If Windows shows *“Windows protected your PC”*, click
   *More info → Run anyway*.
3. It downloads the latest package and Google's `adb` into
   `%LOCALAPPDATA%\GalaxyWatch-RotateScreen`, then asks for:
   - the pairing IP:port + code (first time only; press Enter to skip later);
   - the IP:port on the main *Wireless debugging* screen;
   - the optional steps (Y/N): remove Samsung Pay, install Compass.

### 2b. Any OS: zip package

1. Download **[`GalaxyWatch-RotateScreen.zip`](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/download/GalaxyWatch-RotateScreen.zip)** and unzip it.
   It contains both APKs and the installers.
2. Get `adb`:
   - **Windows:** [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools).
     Unzip it so `platform-tools\adb.exe` sits next to `install.bat`.
   - **macOS:** `brew install android-platform-tools`
   - **Linux:** `sudo apt install adb`
3. Run **`install.bat`** (Windows) or **`bash install.sh`** (macOS/Linux) and follow the prompts.

### 3. Finish

- Turn **Wireless debugging off** when you're done, to save battery.
- Updating from an older version? Run the installer again. Your settings are kept.

### Downloads

| File | What |
|---|---|
| [**quick-install.bat**](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/quick-install.bat) | Windows one-file installer (downloads everything itself) |
| [**GalaxyWatch-RotateScreen.zip**](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/download/GalaxyWatch-RotateScreen.zip) | Both APKs + Windows/macOS/Linux installers |
| [rotate-screen-v3.3.apk](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/download/rotate-screen-v3.3.apk) | Rotate Screen only, for manual `adb install` |
| [compass-v2.0.apk](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/download/compass-v2.0.apk) | Compass only |
| [restore-samsung-pay.bat](https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/installer/restore-samsung-pay.bat) | Windows: put Samsung Pay back (needs `adb`; easiest from the installer folder) |
| [SHA256SUMS.txt](download/SHA256SUMS.txt) | Checksums to verify the downloads |

### Optional: remove Samsung Pay

By default, holding the bottom button opens Samsung Pay. Rotate Screen works
either way: if Samsung Pay is installed, it flashes open, the screen rotates and
Pay closes again. Removing Samsung Pay makes the rotation instant.

- The installer removes it **for your user only**
  (`pm uninstall -k --user 0`). The system copy stays on the watch.
- To undo, run **`restore-samsung-pay.bat`** (Windows) or `bash restore-samsung-pay.sh`
  (macOS/Linux). It uses `cmd package install-existing`.
  - Zip package: the script is next to `install.bat`.
  - Quick installer: open `%LOCALAPPDATA%\GalaxyWatch-RotateScreen\GalaxyWatch-RotateScreen`
    (paste that path into the Explorer address bar) and double-click `restore-samsung-pay.bat`.
- **Google Wallet is not touched.** If you pay with Samsung Pay on the watch, skip this step.

### Install manually

```sh
adb pair <ip:pair-port>            # first time only
adb connect <ip:port>
adb install -r rotate-screen.apk
adb shell appops set com.hung.rotatetile WRITE_SETTINGS allow
adb shell settings put secure enabled_accessibility_services com.hung.rotatetile/com.hung.rotatetile.ButtonService
adb shell settings put secure accessibility_enabled 1
# optional
adb install -r compass.apk
adb shell pm uninstall -k --user 0 com.samsung.android.samsungpay.gear
```

The `enabled_accessibility_services` command above **replaces** the list. If you
already use other accessibility services, append this one with `:` instead.
The installer scripts handle that for you.

## Permissions & privacy

| What | Why |
|---|---|
| `WRITE_SETTINGS` | To change the system screen-rotation setting (`user_rotation`). |
| Accessibility service *“Rotate with bottom button”* | **Only** to see the long-press of the bottom button (`KEYCODE_STEM_PRIMARY`) and to notice when Samsung Pay opens, so it can close it. `canRetrieveWindowContent="false"`: it **cannot read anything on your screen**. Window events are limited to the Samsung Pay package. |
| `WAKE_LOCK`, `VIBRATE` | Keep the screen on while rotated; haptic feedback. |

No internet permission, no analytics, no data collection. Read the source in
[`rotate-screen/`](rotate-screen) and [`compass/`](compass).

Verify downloads against [`download/SHA256SUMS.txt`](download/SHA256SUMS.txt).

## Build from source

Each app is a standalone Gradle project (AGP 8.7, Kotlin 2.0, JDK 17).
Open `rotate-screen/` or `compass/` in Android Studio and build the `release` variant.

Your build is signed with **your own** debug key, so it can't be installed over
the official release APK. Uninstall the official app first.

## Troubleshooting

| Problem | Fix |
|---|---|
| `failed to authenticate` / `unauthorized` | Pair again (*Pair new device*). |
| `connection refused` | Same Wi-Fi? The port changes every time Wireless debugging is switched on. |
| `more than one device` | Run `adb disconnect`, then try again. |
| Holding the button does nothing | *Settings → Accessibility*: enable **“Rotate with bottom button”**, or rerun the installer. |
| Tile shows a “no permission” image | Rerun the installer (it re-grants `WRITE_SETTINGS`). |

## License

[MIT](LICENSE) © 2026 Lê Tuấn Hưng
