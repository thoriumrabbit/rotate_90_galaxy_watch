#!/usr/bin/env bash
# Put Samsung Pay back on the watch (undoes step 2 of install.sh / install.bat)
cd "$(dirname "$0")"
export PATH="$PWD/platform-tools:$PWD:$PATH"
command -v adb >/dev/null 2>&1 || { echo "[!] adb not found - see README.txt"; exit 1; }

IP=""
while [ -z "$IP" ]; do read -r -p "IP:port shown on the Wireless debugging screen: " IP; done
adb connect "$IP"

LIST="com.samsung.android.samsungpay.gear"
[ -f samsung-pay-removed.txt ] && LIST="$LIST $(tr -d '\r' < samsung-pay-removed.txt)"
for p in $(printf '%s\n' $LIST | sort -u); do
  echo "restoring $p ..."
  adb -s "$IP" shell cmd package install-existing "$p"
done
echo "DONE. Samsung Pay is back (you may need to set it up again)."
