#!/system/bin/sh
# post-fs-data stage, runs as root on every boot. Safe to run repeatedly.

BOOTLOADER=earth
TS=/data/adb/tricky_store
TARGET=ru.vd171.vdinfos

find_ksud() {
    for p in /data/adb/ksu/bin/ksud /data/adb/ksud /system/bin/ksud; do
        [ -x "$p" ] && { echo "$p"; return 0; }
    done
    command -v ksud 2>/dev/null
}

KSUD=$(find_ksud)

# Everything below is KernelSU specific; on Magisk there is no ksud and the
# zram and TrickyStore work further down still has to happen.
if [ -x "$KSUD" ]; then
    # SUSFS: /data/adb and its known subdirectories are invisible to app processes.
    "$KSUD" susfs add_sus_path /data/adb
    for p in modules rezygisk magisk ksu tricky_store lspd; do
        [ -e "/data/adb/$p" ] && "$KSUD" susfs add_sus_path "/data/adb/$p"
    done
    "$KSUD" susfs hide_sus_mnts_for_non_su_procs 1

    # The security patch date is left untouched: spoofing it only makes the
    # property, the framework and the attestation disagree with each other.
    "$KSUD" resetprop -n ro.bootloader "$BOOTLOADER"
    # Restore the flag instead of deleting it: a deleted property leaves a hole
    # in the property area, which is a stronger "modified system" signal.
    "$KSUD" resetprop -n persist.sys.fflag.override.settings_enable_monitor_phantom_procs false
fi

# TrickyStore: target list only, no security patch date.
mkdir -p "$TS"

add_target() {
    [ -f "$TS/target.txt" ] || : > "$TS/target.txt"
    grep -qxF "$1" "$TS/target.txt" || echo "$1" >> "$TS/target.txt"
}
add_target "$TARGET"
add_target "com.google.android.gms!"

# lz4, not lz4hc: hc compresses ~10% better but eight times slower, and zram
# pays that on every swapped page. Write lz4, zstd or lz4hc to
# /data/adb/bootstate-tune/zram-comp to override; the value is ignored when the
# kernel does not provide that compressor.
# Two gigabytes on a three gigabyte phone: the ROM hands out three, which is
# the whole of RAM, and the kernel then swaps until it thrashes. Override the
# target in MB with /data/adb/bootstate-tune/zram-size-mb, or write 0 to leave
# the size alone.
ZRAM_TARGET_MB=2048

switch_zram() {
    COMP_CFG=/data/adb/bootstate-tune/zram-comp
    SIZE_CFG=/data/adb/bootstate-tune/zram-size-mb
    if [ -r "$COMP_CFG" ]; then
        WANT=$(tr -d ' \n' < "$COMP_CFG")
    else
        WANT=lz4
    fi
    ALGO=$(cat /sys/block/zram0/comp_algorithm 2>/dev/null) || return 0
    SIZE=$(cat /sys/block/zram0/disksize 2>/dev/null) || return 0
    [ "${SIZE:-0}" -gt 0 ] || return 0

    NEED_COMP=0
    if [ -n "$WANT" ]; then
        case "$ALGO" in
            *"[$WANT]"*) : ;;
            *) echo " $ALGO " | grep -qw "$WANT" && NEED_COMP=1 ;;
        esac
    fi

    TARGET_MB=$ZRAM_TARGET_MB
    if [ -r "$SIZE_CFG" ]; then
        TARGET_MB=$(tr -d ' \n' < "$SIZE_CFG")
    fi
    case "$TARGET_MB" in ''|*[!0-9]*) TARGET_MB=0 ;; esac
    NEW=$SIZE
    [ "$TARGET_MB" -gt 0 ] && NEW=$((TARGET_MB * 1048576))

    [ "$NEED_COMP" -eq 0 ] && [ "$NEW" -eq "$SIZE" ] && return 0

    # Bail out if the swapped pages cannot be pulled back in.
    swapoff /dev/block/zram0 2>/dev/null || swapoff /dev/zram0 2>/dev/null || return 0
    echo 1 > /sys/block/zram0/reset || return 0
    [ -n "$WANT" ] && echo " $ALGO " | grep -qw "$WANT" && echo "$WANT" > /sys/block/zram0/comp_algorithm
    echo "$NEW" > /sys/block/zram0/disksize || return 0
    mkswap /dev/block/zram0 >/dev/null 2>&1 || return 0
    swapon /dev/block/zram0 2>/dev/null || return 0
}

switch_zram
