#!/system/bin/sh
# late_start stage: init.rc has finished, so these values are the last word.

settings put global limit_ad_tracking 0 2>/dev/null

# 3 GB device: THP=always costs memory and causes compaction stalls, madvise
# keeps the wins without the cost.
echo madvise > /sys/kernel/mm/transparent_hugepage/enabled 2>/dev/null
echo madvise > /sys/kernel/mm/transparent_hugepage/defrag 2>/dev/null

# zram-backed reclaim defaults.
echo 100 > /proc/sys/vm/swappiness 2>/dev/null
echo 0 > /proc/sys/vm/page-cluster 2>/dev/null
# Reclaim early instead of stalling in direct reclaim.
echo 10 > /proc/sys/vm/watermark_scale_factor 2>/dev/null

# zram is RAM: sorting and merging requests on it is pure overhead.
[ -w /sys/block/zram0/queue/scheduler ] && echo none > /sys/block/zram0/queue/scheduler 2>/dev/null

# Freeze cached apps instead of letting them keep faulting pages back in.
settings put global cached_apps_freezer enabled 2>/dev/null

# Cached processes: 16 was too tight, the IME and the second app kept getting
# trimmed. Replace any existing value instead of appending a second one.
CUR=$(settings get global activity_manager_constants 2>/dev/null)
case "$CUR" in null) CUR="" ;; esac
KEPT=$(printf '%s' "$CUR" | tr ',' '\n' | grep -v '^max_cached_processes=' | grep -v '^$' | tr '\n' ',')
KEPT="${KEPT%,}"
settings put global activity_manager_constants "${KEPT:+$KEPT,}max_cached_processes=32"

# Some ROM builds pin scaling_min_freq at the top of the range, which keeps
# those cores at max frequency around the clock. Only ever lower it to the
# hardware minimum, never raise it.
fix_cpufreq_min() {
    for d in /sys/devices/system/cpu/cpu[0-9]*/cpufreq; do
        [ -r "$d/cpuinfo_min_freq" ] || continue
        hw=$(cat "$d/cpuinfo_min_freq")
        cur=$(cat "$d/scaling_min_freq" 2>/dev/null) || continue
        [ "${cur:-0}" -gt "${hw:-0}" ] && echo "$hw" > "$d/scaling_min_freq" 2>/dev/null
    done
}

fix_cpufreq_min
# Whatever pinned it may run after us; check once more a couple of minutes in.
( sleep 120; fix_cpufreq_min ) >/dev/null 2>&1 &

# ---------------------------------------------------------------- topology --
BD=/data/adb/bootstate-tune
LOG=/data/local/tmp/bootstate-tune.log
mkdir -p "$BD" 2>/dev/null

max_freq=0
for f in /sys/devices/system/cpu/cpu[0-9]*/cpufreq/cpuinfo_max_freq; do
    [ -r "$f" ] || continue
    v=$(cat "$f")
    [ "$v" -gt "$max_freq" ] && max_freq=$v
done

little_mask=0
little_list=""
for d in /sys/devices/system/cpu/cpu[0-9]*; do
    id=${d#/sys/devices/system/cpu/cpu}
    case "$id" in *[!0-9]*) continue ;; esac
    f=$d/cpufreq/cpuinfo_max_freq
    [ -r "$f" ] || continue
    [ "$(cat "$f")" -lt "$max_freq" ] || continue
    little_mask=$((little_mask | (1 << id)))
    little_list="${little_list:+$little_list,}$id"
done
mask_hex=$(printf '%x' "$little_mask")
[ -n "$little_list" ] && echo "little cores: $little_list mask=$mask_hex" >> "$LOG"

# ------------------------------------------------------------ irq affinity --
# Network and storage interrupts only ever need the little cluster; keeping
# them off the big cores lets those idle instead of waking on every packet.
if [ ! -f "$BD/no-irq-affinity" ] && [ "$little_mask" -ne 0 ]; then
    for irq in $(awk -F: '/wlan|mmc|msdc|ccmni|rmnet|eth|usb/ {gsub(/ /,"",$1); print $1}' /proc/interrupts); do
        case "$irq" in *[!0-9]*) continue ;; esac
        [ -w "/proc/irq/$irq/smp_affinity" ] || continue
        echo "$mask_hex" > "/proc/irq/$irq/smp_affinity" 2>/dev/null &&
            echo "irq $irq -> $mask_hex" >> "$LOG"
    done
fi

# ------------------------------------------------------------------ cpuset --
# The framework only moves tasks between cpusets, so writing the cpu list
# here survives; top-app and foreground keep the whole package.
if [ ! -f "$BD/no-cpuset" ] && [ -n "$little_list" ]; then
    for cs in background restricted system-background; do
        f=/dev/cpuset/$cs/cpus
        [ -w "$f" ] || continue
        echo "$little_list" > "$f" 2>/dev/null &&
            echo "cpuset $cs -> $little_list" >> "$LOG"
    done
fi

# ---------------------------------------------------------------- vm knobs --
# swappiness and page-cluster are set above; these keep dirty writeback off
# the eMMC in smaller bursts and leave a little headroom for allocations.
echo 150 > /proc/sys/vm/vfs_cache_pressure 2>/dev/null
echo 5 > /proc/sys/vm/dirty_background_ratio 2>/dev/null
echo 15 > /proc/sys/vm/dirty_ratio 2>/dev/null
cur=$(cat /proc/sys/vm/min_free_kbytes 2>/dev/null)
[ "${cur:-0}" -lt 16384 ] && echo 16384 > /proc/sys/vm/min_free_kbytes 2>/dev/null

# ------------------------------------------------------------------- lmkd --
# lmkd reads these once at start, so the daemon has to be restarted. The PSI
# thresholds are raised above the AOSP defaults so lmkd waits for a real
# stall instead of killing the IME as soon as memory gets tight.
# Opt out with: touch /data/adb/bootstate-tune/no-lmkd-tune
if [ ! -f "$BD/no-lmkd-tune" ] && command -v resetprop >/dev/null 2>&1; then
    for p in use_minfree_levels psi_partial_stall_ms psi_complete_stall_ms \
             low medium critical critical_upgrade upgrade_pressure \
             downgrade_pressure kill_heaviest_task kill_timeout_ms; do
        echo "lmkd before: $p=$(getprop ro.lmk.$p)" >> "$LOG"
    done
    resetprop -n ro.lmk.use_minfree_levels false
    resetprop -n ro.lmk.psi_partial_stall_ms 100
    resetprop -n ro.lmk.psi_complete_stall_ms 1000
    resetprop -n ro.lmk.low 1001
    resetprop -n ro.lmk.medium 800
    resetprop -n ro.lmk.critical 0
    resetprop -n ro.lmk.critical_upgrade false
    resetprop -n ro.lmk.upgrade_pressure 40
    resetprop -n ro.lmk.downgrade_pressure 60
    resetprop -n ro.lmk.kill_heaviest_task false
    resetprop -n ro.lmk.kill_timeout_ms 100
    setprop ctl.restart lmkd
    echo "lmkd props applied and daemon restarted" >> "$LOG"
fi

# ------------------------------------------------------- optional debloat --
# /data/adb/bootstate-tune/freeze lists packages, one per line, to force-stop
# once the system has settled. Blank lines and #comments are ignored.
FREEZE_LIST=/data/adb/bootstate-tune/freeze
if [ -r "$FREEZE_LIST" ]; then
    sleep 60
    while read -r pkg; do
        case "$pkg" in ''|'#'*) continue ;; esac
        am force-stop "$pkg" 2>/dev/null && echo "force-stopped $pkg" >> "$LOG"
    done < "$FREEZE_LIST"
fi
