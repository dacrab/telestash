#!/usr/bin/env bash
# Build, install and launch TeleStash on the emulator (or first USB device).
# Usage:
#   scripts/run.sh          build + install + launch
#   scripts/run.sh fresh    uninstall first, then build + install + launch
#   scripts/run.sh log      build + install + launch, then stream filtered logcat
# The emulator AVD name can be overridden with the AVD environment variable.
set -euo pipefail
cd "$(dirname "$0")/.."

PKG="com.telestash"
MODE="${1:-run}"
case "$MODE" in
  run | fresh | log) ;;
  *)
    printf 'Unknown mode: %s (want run, fresh or log)\n' "$MODE" >&2
    exit 2
    ;;
esac

ADB="${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb"
EMULATOR="${ANDROID_HOME:-$HOME/Android/Sdk}/emulator/emulator"
AVD="${AVD:-Pixel_10}"

booted() {
  "$ADB" shell getprop sys.boot_completed 2>/dev/null | grep -q 1
}

if ! booted; then
  echo "==> No device booted; starting $AVD emulator..."
  nohup "$EMULATOR" -avd "$AVD" -netdelay none -netspeed full >/tmp/emulator.log 2>&1 &
  echo "==> Waiting for boot (first boot after a reboot can take a few minutes)..."
  for _ in $(seq 1 60); do
    booted && break
    sleep 5
  done
  if ! booted; then
    echo "==> Emulator did not finish booting; see /tmp/emulator.log" >&2
    exit 1
  fi
fi

if [[ "$MODE" == "fresh" ]]; then
  "$ADB" uninstall "$PKG" >/dev/null 2>&1 || true
fi

echo "==> Building..."
./gradlew -q installDebug

echo "==> Launching $PKG..."
"$ADB" shell am start -W -n "$PKG/.MainActivity" >/dev/null
echo "==> Running. Logs: scripts/run.sh log | Stop emulator: adb emu kill"

if [[ "$MODE" == "log" ]]; then
  exec "$ADB" logcat -v time | grep -iE "telestash|AndroidRuntime|FATAL"
fi
