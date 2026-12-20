#!/system/bin/sh
MODDIR=${0%/*}
LOG=/data/local/tmp/zram_tune.log

exec 2>>"$LOG"
echo "--- $(date) post-fs-data ---" >>"$LOG"

i=0
until [ -b /dev/block/zram0 ] || [ $i -ge 50 ]; do
    sleep 0.2
    i=$((i + 1))
done
[ -b /dev/block/zram0 ] || exit 0

swapoff /dev/block/zram0 2>/dev/null
echo 1 > /sys/block/zram0/reset
echo lz4 > /sys/block/zram0/comp_algorithm
echo 2G > /sys/block/zram0/disksize
mkswap /dev/block/zram0
swapon /dev/block/zram0

echo 100 > /proc/sys/vm/swappiness
echo 0 > /proc/sys/vm/page-cluster
echo 100 > /proc/sys/vm/vfs_cache_pressure

echo "comp=$(cat /sys/block/zram0/comp_algorithm)" >>"$LOG"
echo "size=$(cat /sys/block/zram0/disksize)" >>"$LOG"
