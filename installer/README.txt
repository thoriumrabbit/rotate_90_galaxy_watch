GALAXY WATCH - ROTATE SCREEN
============================
Rotates the watch screen 90 degrees - handy when the watch is on your wrist
while driving and you want to read Google Maps the right way up.

What's inside
  apk/rotate-screen.apk     Rotate Screen app + tiles (v3.3)   - required
  apk/compass.apk           Compass app (v2.0)                 - optional
  install.bat               Installer for Windows
  install.sh                Installer for macOS / Linux
  restore-samsung-pay.*     Puts Samsung Pay back if you removed it

Tested on: Galaxy Watch4 Classic (Wear OS 3 or newer needed).
Languages: English by default; Vietnamese on watches set to Vietnamese.


1. GET ADB (one time)
---------------------
Windows : download "SDK Platform-Tools for Windows" from
          https://developer.android.com/tools/releases/platform-tools
          and unzip it here, so you have  .\platform-tools\adb.exe
macOS   : brew install android-platform-tools
Linux   : sudo apt install adb


2. PREPARE THE WATCH
--------------------
a) Settings > About watch > Software information
   tap "Software version" 5 times  -> Developer options unlocked
b) Settings > Developer options
   - ADB debugging       : ON
   - Wireless debugging  : ON  (watch and computer on the SAME Wi-Fi)
c) Keep the "Wireless debugging" screen open - it shows the IP:port.
   First time only: tap "Pair new device" for a pairing IP:port + 6-digit code.


3. RUN THE INSTALLER
--------------------
Windows      : double-click install.bat
macOS/Linux  : open a terminal in this folder and run  bash install.sh

It asks for:
  - pairing IP:port + code   (first time only; press Enter to skip later)
  - the IP:port on the main Wireless debugging screen
  - [Y/N] remove Samsung Pay   (optional, see below)
  - [Y/N] install Compass      (optional)


4. HOW TO USE
-------------
- HOLD the bottom button ~0.5 s  -> rotate 90 deg (short vibration).
  Hold again                     -> back to normal.
  A short press is still "Back" as usual.
- Or add a tile: swipe left from the watch face > "+" > "Rotate Screen"
  (normal, small and large sizes available). Tap the tile to toggle.
- While rotated, the screen is kept on (Always-On Display can't rotate).
  After 30 minutes it is allowed to turn off again, so a forgotten rotation
  won't keep the display on forever.
- When finished installing, turn OFF Wireless debugging to save battery.


ABOUT THE OPTIONAL SAMSUNG PAY STEP
-----------------------------------
By default, holding the bottom button opens Samsung Pay. Rotate Screen still
works with Samsung Pay installed (Pay flashes open, the screen rotates, Pay
closes), but removing it makes the hold-to-rotate instant and clean.
- It is only hidden for your user account; the system copy stays on the
  watch, so you can undo it any time:
    Windows: restore-samsung-pay.bat     macOS/Linux: bash restore-samsung-pay.sh
- Google Wallet / Google Pay is NOT affected.
- If you use Samsung Pay on the watch to pay, answer N.


TROUBLESHOOTING
---------------
"failed to authenticate" / "unauthorized"
    Run again and do the pairing step (Pair new device).
"cannot connect" / "connection refused"
    Same Wi-Fi? The port changes every time Wireless debugging is turned on -
    use the number currently on the watch screen.
"more than one device"
    Run:  adb disconnect   then run the installer again.
Holding the button does nothing
    Settings > Accessibility: find the installed service
    "Rotate with bottom button" and turn it ON (or just run the installer again).
Tile shows a "no permission" picture
    Run the installer again (it re-grants the permission).

Updating: just run the installer again - settings are kept.
Uninstall: on the watch, Settings > Apps > Rotate Screen / Compass > Uninstall.
