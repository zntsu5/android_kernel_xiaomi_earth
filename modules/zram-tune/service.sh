#!/system/bin/sh
MODDIR=${0%/*}

until [ "$(getprop sys.boot_completed)" = "1" ]; do
    sleep 2
done
sleep 5

echo 100 > /proc/sys/vm/swappiness
echo 0 > /proc/sys/vm/page-cluster
echo 100 > /proc/sys/vm/vfs_cache_pressure

if [ -d /sys/block/zram0 ]; then
    cur=$(cat /sys/block/zram0/comp_algorithm 2>/dev/null | grep -o '\[.*\]' | tr -d '[]')
    [ "$cur" = "lz4" ] || echo lz4 > /sys/block/zram0/comp_algorithm 2>/dev/null
fi
