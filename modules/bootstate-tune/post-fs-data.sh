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
