#!/usr/bin/env bash
# No network, emulator or actual device required. Fake ADB + GitHub CLI.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TESTDIR="$(mktemp -d)"
trap 'rm -rf -- "$TESTDIR"' EXIT
export HOME="$TESTDIR/home" ANDROID_HOME="$TESTDIR/sdk"
export ADB_LOG="$TESTDIR/adb.log" GH_LOG="$TESTDIR/gh.log"
mkdir -p "$HOME" "$ANDROID_HOME/platform-tools" "$ANDROID_HOME/emulator" "$TESTDIR/bin"
export PATH="$TESTDIR/bin:$PATH"
touch "$TESTDIR/local.apk"
cat > "$ANDROID_HOME/platform-tools/adb" <<'MOCK'
#!/usr/bin/env bash
set -eu
printf '%s\n' "$*" >> "$ADB_LOG"
case "$1" in
  start-server|connect|pair) echo OK ;;
  devices)
    printf 'List of devices attached\n%s\tdevice\n' "${MOCK_DEVICE:-192.168.1.50:5555}"
    if [[ "${MOCK_MULTIPLE:-0}" == 1 ]]; then printf 'second\tdevice\n'; fi ;;
  -s)
    shift 2
    case "$*" in
      'shell getprop sys.boot_completed') echo 1 ;;
      'shell getprop ro.build.version.sdk') echo 34 ;;
      'shell pm list features') echo 'feature:android.software.leanback' ;;
      'emu avd name') printf 'AntenneTV\nOK\n' ;;
      'install -r '*)
        if [[ "${MOCK_FAIL:-0}" == 1 ]]; then echo 'Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]'; exit 1; fi
        echo Success ;;
      'shell pm path fr.antenne.poc') echo 'package:/data/app/base.apk' ;;
      'shell am start -W -n fr.antenne.poc/.MainActivity') echo 'Status: ok' ;;
      *) exit 99 ;;
    esac ;;
  *) exit 98 ;;
esac
MOCK
cat > "$TESTDIR/bin/gh" <<'MOCK'
#!/usr/bin/env bash
set -eu
printf '%s\n' "$*" >> "$GH_LOG"
case "$1 $2" in
  'auth status') exit 0 ;;
  'run list') echo 12345 ;;
  'run download')
    while [[ $# -gt 0 ]]; do
      if [[ "$1" == -D ]]; then mkdir -p "$2"; touch "$2/app-debug.apk"; exit 0; fi
      shift
    done
    exit 97 ;;
  *) exit 96 ;;
esac
MOCK
cat > "$ANDROID_HOME/emulator/emulator" <<'MOCK'
#!/usr/bin/env bash
[[ "$1" == -list-avds ]] && echo AntenneTV
MOCK
chmod +x "$ANDROID_HOME/platform-tools/adb" "$ANDROID_HOME/emulator/emulator" "$TESTDIR/bin/gh"
run() { bash "$ROOT/scripts/deploy-mac.sh" "$@"; }
run --device 192.168.1.50:5555 > "$TESTDIR/result"
grep -q 'run download 12345' "$GH_LOG"
grep -q 'install -r' "$ADB_LOG"
grep -q 'am start -W' "$ADB_LOG"
MOCK_DEVICE=emulator-5554 run --avd AntenneTV --apk "$TESTDIR/local.apk" > "$TESTDIR/result"
grep -q 'emulator-5554 install -r' "$ADB_LOG"
if MOCK_FAIL=1 run --device 192.168.1.50:5555 --apk "$TESTDIR/local.apk" >"$TESTDIR/result" 2>&1; then
  echo 'Expected signature failure' >&2; exit 1
fi
grep -q 'Signature différente' "$TESTDIR/result"
if MOCK_MULTIPLE=1 run --apk "$TESTDIR/local.apk" >"$TESTDIR/result" 2>&1; then
  echo 'Expected ambiguity failure' >&2; exit 1
fi
grep -q 'Plusieurs appareils' "$TESTDIR/result"
if run --device >"$TESTDIR/result" 2>&1; then
  echo 'Expected argument failure' >&2; exit 1
fi
grep -q 'Valeur manquante' "$TESTDIR/result"
if grep -q 'uninstall' "$ADB_LOG"; then echo 'Unexpected uninstall' >&2; exit 1; fi
echo 'Deploy script: download, TV deployment, AVD, signature mismatch, ambiguity and argument checks passed.'
