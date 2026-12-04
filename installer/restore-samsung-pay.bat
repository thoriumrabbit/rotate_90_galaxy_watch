@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title Galaxy Watch - restore Samsung Pay
set "PATH=%~dp0platform-tools;%~dp0..\platform-tools;%~dp0;%PATH%"
where adb >nul 2>&1 || (echo [!] adb not found - see README.txt & pause & exit /b 1)

echo On the watch: Developer options ^> Wireless debugging ON.
:askip
set "IP="
set /p "IP=Type the IP:port shown on the Wireless debugging screen: "
if not defined IP goto askip
adb connect !IP!
set "DEV=-s !IP!"

rem packages removed by install.bat, plus the usual Galaxy Watch name
set "LIST=com.samsung.android.samsungpay.gear"
if exist samsung-pay-removed.txt (
  for /f "usebackq delims=" %%p in ("samsung-pay-removed.txt") do set "LIST=!LIST! %%p"
)
for %%p in (!LIST!) do (
  echo restoring %%p ...
  adb %DEV% shell cmd package install-existing %%p
)
echo.
echo DONE. Samsung Pay is back ^(you may need to set it up again^).
pause
