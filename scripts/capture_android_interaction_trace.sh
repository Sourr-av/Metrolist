#!/usr/bin/env bash
# Capture manually reproduced Search/player jank without logcat, screenshots or app data.
set -euo pipefail

package=com.metrolist.music.debug.modern
output="${1:-build/performance/interaction-$(date -u +%Y%m%dT%H%M%SZ)}"
remote=/data/misc/perfetto-traces/metrolist-interaction.perfetto-trace

command -v adb >/dev/null || { echo 'adb is required.' >&2; exit 1; }
adb get-state >/dev/null
adb shell pm path "$package" | grep -q '^package:' || {
    echo "Install the modern debug APK first: $package" >&2
    exit 1
}
mkdir -p "$output"
adb shell dumpsys gfxinfo "$package" reset >/dev/null
printf '%s\n' \
    'Recording for 35 seconds. Keep the app in the foreground.' \
    'Open Search, return Home, open Search again.' \
    'Then expand/collapse the player twice with a song already loaded.' \
    'Do not type personal queries or open account/login pages during capture.'

# Fixed app/package and section names only. No logcat, network payload or heap data sources.
adb shell perfetto --txt -c - -o "$remote" <<'CONFIG'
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
      atrace_apps: "com.metrolist.music.debug.modern"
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
