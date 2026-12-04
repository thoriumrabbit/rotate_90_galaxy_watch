@echo off
setlocal EnableDelayedExpansion
title Galaxy Watch - Rotate Screen quick installer
rem ================================================================
rem  One-file installer for Windows 10/11.
rem  Downloads the latest package from GitHub and Google's adb
rem  (platform-tools), then runs the normal installer.
rem  https://github.com/thoriumrabbit/rotate_90_galaxy_watch
rem ================================================================

set "BASE=%LOCALAPPDATA%\GalaxyWatch-RotateScreen"
set "PKG_URL=https://github.com/thoriumrabbit/rotate_90_galaxy_watch/raw/main/download/GalaxyWatch-RotateScreen.zip"
set "ADB_URL=https://dl.google.com/android/repository/platform-tools-latest-windows.zip"

where curl >nul 2>&1 || goto :oldwin
where tar  >nul 2>&1 || goto :oldwin
if not exist "%BASE%" mkdir "%BASE%" || goto :dlfail

echo ================================================================
echo  Galaxy Watch - Rotate Screen : quick installer
echo  Files go to: %BASE%
echo ================================================================
echo.

echo [download 1/2] Latest Rotate Screen package from GitHub...
curl -fL --retry 2 --progress-bar -o "%BASE%\package.zip" "%PKG_URL%" || goto :dlfail
tar -xf "%BASE%\package.zip" -C "%BASE%" || goto :dlfail
set "APP=%BASE%\GalaxyWatch-RotateScreen"
if not exist "%APP%\install.bat" goto :dlfail

if exist "%BASE%\platform-tools\adb.exe" (
  echo [download 2/2] adb already downloaded - skipping.
) else (
  echo [download 2/2] adb ^(Android platform-tools^) from Google...
  curl -fL --retry 2 --progress-bar -o "%BASE%\platform-tools.zip" "%ADB_URL%" || goto :dlfail
  tar -xf "%BASE%\platform-tools.zip" -C "%BASE%" || goto :dlfail
)
if not exist "%BASE%\platform-tools\adb.exe" goto :dlfail
echo.

rem use the freshly downloaded adb (supports wireless pairing)
set "PATH=%BASE%\platform-tools;%PATH%"
rem (to undo the Samsung Pay step later: %APP%\restore-samsung-pay.bat)
call "%APP%\install.bat"
exit /b %ERRORLEVEL%

:oldwin
echo [!] This needs Windows 10 ^(version 1803 or newer^) or Windows 11.
echo     Otherwise download GalaxyWatch-RotateScreen.zip from the GitHub page
echo     and follow README.txt inside it.
pause
exit /b 1

:dlfail
echo.
echo [!] Download or unzip failed. Check your internet connection and try again.
echo     Manual alternative: download GalaxyWatch-RotateScreen.zip from
echo     https://github.com/thoriumrabbit/rotate_90_galaxy_watch
pause
exit /b 1
