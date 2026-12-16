#!/system/bin/sh
# late_start stage: init.rc has finished, so these values are the last word.

settings put global limit_ad_tracking 0 2>/dev/null

# 3 GB device: THP=always costs memory and causes compaction stalls, madvise
# keeps the wins without the cost.
echo madvise > /sys/kernel/mm/transparent_hugepage/enabled 2>/dev/null
echo madvise > /sys/kernel/mm/transparent_hugepage/defrag 2>/dev/null

# zram-backed reclaim tuning.
echo 100 > /proc/sys/vm/swappiness 2>/dev/null
echo 0 > /proc/sys/vm/page-cluster 2>/dev/null
echo 150 > /proc/sys/vm/watermark_scale_factor 2>/dev/null

# Use TEO when the kernel offers it; timer events dominate on this SoC.
if [ -r /sys/devices/system/cpu/cpuidle/available_governors ] &&
   grep -qw teo /sys/devices/system/cpu/cpuidle/available_governors; then
    echo teo > /sys/devices/system/cpu/cpuidle/current_governor 2>/dev/null
fi
