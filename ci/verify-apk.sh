#!/usr/bin/env bash
# Checks an APK before publishing: not debuggable, not signed with a debug key, no INTERNET permission,
# and (when given) signed with the expected certificate.
# Usage: ci/verify-apk.sh <file.apk> [expected-certificate-sha256]
# Needs ANDROID_HOME (or ANDROID_SDK_ROOT) with build-tools installed.
set -euo pipefail
APK="${1:?give the APK}"
EXPECTED="${2:-}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
BT="$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -n 1)"
AAPT2="${BT}aapt2"; APKSIGNER="${BT}apksigner"
[ -x "$AAPT2" ] || AAPT2="${AAPT2}.exe"
[ -e "$APKSIGNER" ] || APKSIGNER="${APKSIGNER}.bat"

BADGING="$("$AAPT2" dump badging "$APK")"
if printf '%s' "$BADGING" | grep -q "application-debuggable"; then
  echo "ERROR: $APK is debuggable" >&2; exit 1
fi
if printf '%s' "$BADGING" | grep -q "uses-permission: name='android.permission.INTERNET'"; then
  echo "ERROR: $APK asks for INTERNET; the app promises no network access" >&2; exit 1
fi
CERTS="$("$APKSIGNER" verify --print-certs "$APK")" || { echo "ERROR: invalid signature on $APK" >&2; exit 1; }
if printf '%s' "$CERTS" | grep -qi "CN=Android Debug"; then
  echo "ERROR: $APK is signed with the debug key" >&2; exit 1
fi
SHA="$(printf '%s\n' "$CERTS" | sed -n 's/.*certificate SHA-256 digest: //p' | head -n 1)"
if [ -n "$EXPECTED" ] && [ "$SHA" != "$EXPECTED" ]; then
  echo "ERROR: certificate $SHA differs from the expected $EXPECTED" >&2; exit 1
fi
echo "OK: $APK is not debuggable, has no INTERNET permission and is signed with $SHA"
