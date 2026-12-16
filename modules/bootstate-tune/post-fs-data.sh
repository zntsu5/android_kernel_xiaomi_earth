#!/system/bin/sh
# post-fs-data stage, runs as root on every boot. Safe to run repeatedly.

PATCH=2026-12-01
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
[ -x "$KSUD" ] || exit 0

# SUSFS: /data/adb and its known subdirectories are invisible to app processes.
"$KSUD" susfs add_sus_path /data/adb
for p in modules rezygisk magisk ksu tricky_store lspd; do
    [ -e "/data/adb/$p" ] && "$KSUD" susfs add_sus_path "/data/adb/$p"
done
"$KSUD" susfs hide_sus_mnts_for_non_su_procs 1

# Keep property, framework and attestation on the same values.
"$KSUD" resetprop -n ro.build.version.security_patch "$PATCH"
"$KSUD" resetprop -n ro.bootloader "$BOOTLOADER"
# Restore the flag instead of deleting it: a deleted property leaves a hole in
# the property area, which is a stronger "modified system" signal than the flag.
"$KSUD" resetprop -n persist.sys.fflag.override.settings_enable_monitor_phantom_procs false

# TrickyStore: seed only what is missing, never overwrite existing config.
mkdir -p "$TS"
[ -s "$TS/security_patch.txt" ] || echo "$PATCH" > "$TS/security_patch.txt"

add_target() {
    [ -f "$TS/target.txt" ] || : > "$TS/target.txt"
    grep -qxF "$1" "$TS/target.txt" || echo "$1" >> "$TS/target.txt"
}
add_target "$TARGET"
add_target "com.google.android.gms!"

# Optional: re-initialise zram with a different compressor. Write the algorithm
# (lz4hc, zstd, lz4) to /data/adb/bootstate-tune/zram-comp to switch; remove the
# file to keep whatever the ROM picked.
switch_zram() {
    CFG=/data/adb/bootstate-tune/zram-comp
    [ -r "$CFG" ] || return 0
    WANT=$(tr -d ' \n' < "$CFG")
    [ -n "$WANT" ] || return 0
    ALGO=$(cat /sys/block/zram0/comp_algorithm 2>/dev/null) || return 0
    case "$ALGO" in *"[$WANT]"*) return 0 ;; esac
    echo " $ALGO " | grep -qw "$WANT" || return 0
    SIZE=$(cat /sys/block/zram0/disksize 2>/dev/null) || return 0
    [ "${SIZE:-0}" -gt 0 ] || return 0
    # Bail out if the swapped pages cannot be pulled back in.
    swapoff /dev/zram0 2>/dev/null || return 0
    echo 1 > /sys/block/zram0/reset || return 0
    echo "$WANT" > /sys/block/zram0/comp_algorithm || return 0
    echo "$SIZE" > /sys/block/zram0/disksize || return 0
    mkswap /dev/zram0 >/dev/null 2>&1 || return 0
    swapon /dev/zram0 2>/dev/null || return 0
}

switch_zram
