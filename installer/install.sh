#!/usr/bin/env bash
# Galaxy Watch - Rotate Screen installer (macOS / Linux)
# Usage:  bash install.sh
set -u
cd "$(dirname "$0")"
export PATH="$PWD/platform-tools:$PWD:$PATH"

if ! command -v adb >/dev/null 2>&1; then
  echo "[!] adb not found. Install it (macOS: brew install android-platform-tools,"
  echo "    Linux: sudo apt install adb) or unzip Platform-Tools next to this script:"
  echo "    https://developer.android.com/tools/releases/platform-tools"
  exit 1
fi

ask_yn() { local a; read -r -p "$1 [y/N]: " a; [[ "$a" =~ ^[Yy]$ ]]; }
fail()   { echo; echo "[!] Failed at: $1"; exit 1; }

cat <<'EOF'
================================================================
 Galaxy Watch - Rotate Screen  (+ optional extras)
================================================================
 On the watch: Settings > Developer options
   - ADB debugging       : ON
   - Wireless debugging  : ON   (watch and computer on the same Wi-Fi)
================================================================
EOF

read -r -p "First time with this computer? IP:port from 'Pair new device' (Enter = skip): " PAIR
[ -n "$PAIR" ] && adb pair "$PAIR"

IP=""
while [ -z "$IP" ]; do read -r -p "IP:port shown on the main Wireless debugging screen: " IP; done
adb connect "$IP"
adb -s "$IP" get-state >/dev/null 2>&1 || fail "connect (same Wi-Fi? correct port? try pairing)"
A=(adb -s "$IP")

echo; echo "[1/3] Installing Rotate Screen (shows as \"Xoay man hinh\")..."
"${A[@]}" install -r apk/rotate-screen.apk || fail "install rotate-screen.apk"
"${A[@]}" shell appops set com.hung.rotatetile WRITE_SETTINGS allow || fail "grant WRITE_SETTINGS"
SVC="com.hung.rotatetile/com.hung.rotatetile.ButtonService"
CUR="$("${A[@]}" shell settings get secure enabled_accessibility_services | tr -d '\r')"
if [[ "$CUR" != *"$SVC"* ]]; then
  if [ -z "$CUR" ] || [ "$CUR" = "null" ]; then NEW="$SVC"; else NEW="$CUR:$SVC"; fi
  "${A[@]}" shell settings put secure enabled_accessibility_services "$NEW" || fail "enable button service"
fi
"${A[@]}" shell settings put secure accessibility_enabled 1
echo "    OK"

echo; echo "[2/3] OPTIONAL - Remove Samsung Pay so holding the bottom button rotates instantly."
echo "      (Google Wallet is not touched. Undo: bash restore-samsung-pay.sh)"
if ask_yn "      Remove Samsung Pay?"; then
  PKGS="$("${A[@]}" shell pm list packages | tr -d '\r' | grep -iE 'samsungpay|\.spay' | cut -d: -f2)"
  if [ -z "$PKGS" ]; then echo "      Samsung Pay not found (already removed?)"; fi
  for p in $PKGS; do
    echo "      removing $p ..."
    "${A[@]}" shell pm uninstall -k --user 0 "$p"
    grep -qx "$p" samsung-pay-removed.txt 2>/dev/null || echo "$p" >> samsung-pay-removed.txt
  done
fi

echo; echo "[3/3] OPTIONAL - Compass app + tile (shows as \"La ban\")."
if ask_yn "      Install Compass?"; then
  "${A[@]}" install -r apk/compass.apk || fail "install compass.apk"
  echo "      OK"
fi

cat <<'EOF'

================================================================
 DONE. On the watch:
  - Hold the BOTTOM button ~0.5 s  = rotate 90 deg / rotate back
  - Or add the tile: swipe left on the watch face > + > "Xoay man hinh"
  - Turn OFF Wireless debugging now to save battery
================================================================
EOF
