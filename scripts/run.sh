#!/usr/bin/env bash
# Build, install, and launch TeleStash on the emulator (or first USB device).
# Usage:
#   scripts/run.sh          # build + install + launch
#   scripts/run.sh log      # ... then stream filtered logcat
#   scripts/run.sh fresh    # uninstall first, then build + install + launch
set -euo pipefail
cd "$(dirname "$0")/.."

PKG="com.telestash"
ADB="${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb"
EMULATOR="${ANDROID_HOME:-$HOME/Android/Sdk}/emulator/emulator"

# Boot the emulator if nothing is connected.
if ! "$ADB" shell getprop sys.boot_completed 2>/dev/null | grep -q 1; then
  echo "==> No device booted; starting Pixel_10 emulator..."
  nohup "$EMULATOR" -avd Pixel_10 -netdelay none -netspeed full >/tmp/emulator.log 2>&1 &
  echo "==> Waiting for boot (first boot after a reboot can take a few minutes)..."
  until "$ADB" shell getprop sys.boot_completed 2>/dev/null | grep -q 1; do sleep 5; done
fi

case "${1:-run}" in
  fresh) "$ADB" uninstall "$PKG" >/dev/null 2>&1 || true ;;
  log)
    "$ADB" logcat -v time | grep -iE "telestash|AndroidRuntime|FATAL" ;;
esac

echo "==> Building..."
./gradlew -q installDebug

echo "==> Launching $PKG..."
"$ADB" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
echo "==> Running. Logs: scripts/run.sh log | Stop emulator: adb emu kill"
