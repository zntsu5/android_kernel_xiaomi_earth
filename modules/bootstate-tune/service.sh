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

# zram is RAM: sorting and merging requests on it is pure overhead.
[ -w /sys/block/zram0/queue/scheduler ] && echo none > /sys/block/zram0/queue/scheduler 2>/dev/null

# Freeze cached apps instead of letting them keep faulting pages back in.
settings put global cached_apps_freezer enabled 2>/dev/null

# Keep fewer cached processes alive. Merge into the existing constant string
# instead of replacing whatever the ROM put there.
CUR=$(settings get global activity_manager_constants 2>/dev/null)
case "$CUR" in
    *max_cached_processes=*) ;;
    null|"") settings put global activity_manager_constants max_cached_processes=16 ;;
    *) settings put global activity_manager_constants "$CUR,max_cached_processes=16" ;;
esac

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
