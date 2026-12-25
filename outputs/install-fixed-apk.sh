#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=../app/version.env
source "$ROOT/app/version.env"
APK="$ROOT/outputs/$APK_NAME"
PKG="com.hopefactory2021.fakegpslocation"
SERIAL="${1:-${ANDROID_SERIAL:-}}"

ADB_BIN="${ADB_BIN:-$ROOT/work/android-sdk/platform-tools/adb}"
if [[ ! -x "$ADB_BIN" ]]; then
  ADB_BIN="$(command -v adb)"
fi
adb_cmd=("$ADB_BIN")
if [[ -n "$SERIAL" ]]; then
  adb_cmd+=(-s "$SERIAL")
fi

current_top_component() {
  "${adb_cmd[@]}" shell dumpsys activity activities 2>/dev/null \
    | sed -nE 's/.*topResumedActivity=.* u0 ([^ ]+\/[^ ]+) t[0-9]+.*/\1/p' \
    | head -n 1 || true
}

echo "等待手机连接并授权 USB 调试…"
"${adb_cmd[@]}" wait-for-device

previous_component="$(current_top_component)"

echo "覆盖安装修复版（不使用增量传输，不清数据）…"
"${adb_cmd[@]}" install -r --no-incremental "$APK"

echo "恢复权限与系统能力…"
"${adb_cmd[@]}" shell pm grant "$PKG" android.permission.ACCESS_FINE_LOCATION
"${adb_cmd[@]}" shell pm grant "$PKG" android.permission.ACCESS_COARSE_LOCATION
"${adb_cmd[@]}" shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
"${adb_cmd[@]}" shell pm grant "$PKG" android.permission.POST_PROMOTED_NOTIFICATIONS >/dev/null 2>&1 || true
"${adb_cmd[@]}" shell appops set "$PKG" android:mock_location allow
"${adb_cmd[@]}" shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow
"${adb_cmd[@]}" shell appops set "$PKG" POST_PROMOTED_NOTIFICATIONS allow || true
"${adb_cmd[@]}" shell appops set "$PKG" REQUEST_INSTALL_PACKAGES allow || true
"${adb_cmd[@]}" shell cmd location set-location-enabled true
"${adb_cmd[@]}" shell dumpsys deviceidle whitelist +"$PKG" >/dev/null

if [[ -n "$previous_component" && "$previous_component" != "$PKG/"* ]]; then
  for _attempt in 1 2 3 4 5; do
    current_component="$(current_top_component)"
    if [[ "$current_component" == "$PKG/"* ]]; then
      echo "恢复安装前正在使用的应用任务…"
      "${adb_cmd[@]}" shell am start -n "$previous_component" \
        --activity-single-top --activity-reorder-to-front >/dev/null 2>&1 || true
      break
    fi
    sleep 0.35
  done
fi

echo "安装完成。脚本未主动启动应用，可继续使用手机。"
