#!/system/bin/sh
# Ξεκινά την αυτόματη λειτουργία του Car Multimedia μόλις τελειώσει η εκκίνηση,
# χωρίς να περιμένει τη (συχνά καθυστερημένη) αποστολή του BOOT_COMPLETED από το MIUI.
until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 1; done

charging=0
for f in /sys/class/power_supply/*/online; do
  [ "$(cat "$f" 2>/dev/null)" = "1" ] && charging=1
done
[ "$charging" = "1" ] || exit 0

pm path com.carmultimedia.app >/dev/null 2>&1 || exit 0
am start-foreground-service -n com.carmultimedia.app/.PowerWatcherService --ez from_boot true >/dev/null 2>&1
