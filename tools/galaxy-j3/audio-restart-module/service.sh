#!/system/bin/sh
# Σε συσκευές με κρυπτογράφηση FDE (ro.crypto.type=block), όπως το Galaxy J3 2017,
# το audio HAL και ο audioserver διαβάζουν τα audio_effects ΠΡΙΝ το Magisk
# προσαρτήσει τα αρχεία των modules. Επανεκκίνηση και των δύο μετά την εκκίνηση.
until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
sleep 5
setprop ctl.restart vendor.audio-hal-2-0
sleep 3
setprop ctl.restart audioserver
