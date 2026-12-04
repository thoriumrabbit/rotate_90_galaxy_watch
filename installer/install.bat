@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title Galaxy Watch - Rotate Screen installer

rem ---- find adb: next to this script, in .\platform-tools, or on PATH ----
set "PATH=%~dp0platform-tools;%~dp0..\platform-tools;%~dp0;%PATH%"
where adb >nul 2>&1
if errorlevel 1 (
  echo [!] adb was not found.
  echo     1. Download "SDK Platform-Tools for Windows":
  echo        https://developer.android.com/tools/releases/platform-tools
  echo     2. Unzip it so the "platform-tools" folder sits next to install.bat
  echo     3. Run install.bat again.
  pause
  exit /b 1
)

echo ================================================================
echo  Galaxy Watch - Rotate Screen  (+ optional extras)
echo ================================================================
echo  On the watch: Settings ^> Developer options
echo    - ADB debugging       : ON
echo    - Wireless debugging  : ON   (watch and PC on the same Wi-Fi)
echo  (No Developer options? Settings ^> About watch ^> Software info,
echo   tap "Software version" 5 times.)
echo ================================================================
echo.

rem ---- pair (first time only) ----
set "PAIR="
set /p "PAIR=First time with this PC? Type the IP:port from 'Pair new device' (Enter = skip): "
if defined PAIR (
  echo Type the 6-digit pairing code shown on the watch when asked.
  adb pair !PAIR!
  echo.
)

rem ---- connect ----
:askip
set "IP="
set /p "IP=Type the IP:port shown on the main Wireless debugging screen: "
if not defined IP goto askip
adb connect !IP!
adb -s !IP! get-state >nul 2>&1
if errorlevel 1 (
  echo.
  echo [!] Could not connect. Check that:
  echo     - the watch and PC are on the same Wi-Fi
  echo     - the IP:port matches the watch screen ^(the port changes each time^)
  echo     - if it says "failed to authenticate", run again and do the pairing step
  pause
  exit /b 1
)
set "DEV=-s !IP!"
echo Connected.
echo.

rem ================================================================
echo [1/3] Installing Rotate Screen...
adb %DEV% install -r "apk\rotate-screen.apk" || goto :fail
adb %DEV% shell appops set com.hung.rotatetile WRITE_SETTINGS allow || goto :fail

rem enable the "hold bottom button" accessibility service, keeping any others
set "SVC=com.hung.rotatetile/com.hung.rotatetile.ButtonService"
set "CUR="
for /f "delims=" %%a in ('adb %DEV% shell settings get secure enabled_accessibility_services') do set "CUR=%%a"
if "!CUR!"=="" set "CUR=null"
echo !CUR! | findstr /c:"%SVC%" >nul
if errorlevel 1 (
  if "!CUR!"=="null" (set "NEW=%SVC%") else (set "NEW=!CUR!:%SVC%")
  adb %DEV% shell settings put secure enabled_accessibility_services "!NEW!" || goto :fail
)
adb %DEV% shell settings put secure accessibility_enabled 1 || goto :fail
echo     OK
echo.

rem ================================================================
echo [2/3] OPTIONAL - Remove Samsung Pay ^(Samsung Wallet on the watch^).
echo       Without it, holding the bottom button rotates instantly.
echo       With it kept, rotation still works but Samsung Pay flashes open first.
echo       Google Wallet is NOT touched. Undo any time: restore-samsung-pay.bat
choice /c YN /n /m "      Remove Samsung Pay? [Y/N]: "
if errorlevel 2 goto :skippay
set "FOUND="
for /f "tokens=2 delims=:" %%p in ('adb %DEV% shell pm list packages ^| findstr /i /c:"samsungpay" /c:".spay"') do (
  set "FOUND=1"
  echo       removing %%p ...
  adb %DEV% shell pm uninstall -k --user 0 %%p
  findstr /x /c:"%%p" samsung-pay-removed.txt >nul 2>&1 || >>samsung-pay-removed.txt echo %%p
)
if not defined FOUND echo       Samsung Pay not found ^(already removed?^)
:skippay
echo.

rem ================================================================
echo [3/3] OPTIONAL - Compass app.
choice /c YN /n /m "      Install Compass? [Y/N]: "
if errorlevel 2 goto :done
adb %DEV% install -r "apk\compass.apk" || goto :fail
echo       OK
echo.

:done
echo ================================================================
echo  DONE. On the watch:
echo   - Hold the BOTTOM button ~0.5 s  = rotate 90 deg / rotate back
echo   - Or add the tile: swipe left on the watch face ^> + ^> "Rotate Screen"
echo   - Turn OFF Wireless debugging now to save battery
echo.
echo  Undo the Samsung Pay step any time with restore-samsung-pay.bat in:
echo    %~dp0
echo ================================================================
pause
exit /b 0

:fail
echo.
echo [!] Something went wrong in the step above. Take a screenshot of this
echo     window and send it to whoever shared this package.
pause
exit /b 1
