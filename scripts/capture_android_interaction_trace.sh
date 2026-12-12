#!/usr/bin/env bash
# Capture manually reproduced scrolling/navigation/player jank without logcat or app data.
set -euo pipefail

package="${METROLIST_PACKAGE:-com.metrolist.music.debug.modern}"
# The package is embedded in a Perfetto text-proto below, not just passed to adb.
[[ "$package" =~ ^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$ ]] || {
    echo 'METROLIST_PACKAGE must be an Android package name.' >&2
    exit 1
}
output="${1:-build/performance/interaction-$(date -u +%Y%m%dT%H%M%SZ)}"
remote=/data/misc/perfetto-traces/metrolist-interaction.perfetto-trace

command -v adb >/dev/null || { echo 'adb is required.' >&2; exit 1; }
adb get-state >/dev/null
adb shell pm path "$package" | grep -q '^package:' || {
    echo "Install the APK for the selected package first: $package" >&2
    exit 1
}
mkdir -p "$output"
adb shell dumpsys package "$package" | grep -E 'versionCode=|versionName=|pkgFlags=|privateFlags=' > "$output/build-info.txt"
if grep -q 'DEBUGGABLE' "$output/build-info.txt"; then
    echo 'Warning: this APK is debuggable. Use the benchmark variant for representative performance timings.' >&2
fi
adb shell dumpsys gfxinfo "$package" reset >/dev/null
printf '%s\n' \
    'Recording for 35 seconds. Keep the app in the foreground.' \
    'Scroll Home, open Library and scroll, then return Home.' \
    'Open/close Search twice; then expand/collapse the player with a song loaded.' \
    'Do not type personal queries or open account/login pages during capture.'

# No logcat, network payload or heap data sources. Only the validated package is interpolated.
adb shell perfetto --txt -c - -o "$remote" <<CONFIG
buffers { size_kb: 32768 fill_policy: RING_BUFFER }
duration_ms: 35000
data_sources {
  config {
    name: "linux.ftrace"
    ftrace_config {
      ftrace_events: "sched/sched_switch"
      ftrace_events: "sched/sched_waking"
      ftrace_events: "power/cpu_frequency"
      ftrace_events: "power/cpu_idle"
      atrace_categories: "gfx"
      atrace_categories: "view"
      atrace_categories: "dalvik"
      atrace_categories: "wm"
      atrace_apps: "$package"
    }
  }
}
data_sources { config { name: "android.surfaceflinger.frametimeline" } }
CONFIG
adb pull "$remote" "$output/interaction.perfetto-trace"
adb shell rm -f "$remote"
adb shell dumpsys gfxinfo "$package" framestats > "$output/framestats.txt"
printf 'Saved locally to %s\n' "$output"
printf '%s\n' 'Review before sharing: system traces can contain process/window names and timing metadata.'
