# Ιστορικό

## 2026-11-26: σχεδιασμός «Οθόνης οδήγησης»

- Διαβάστηκαν τα README, οι ρυθμίσεις build, η αρχική οθόνη, η πλοήγηση και το manifest.
- Συζήτηση: Google Maps και Spotify μέσα στην εφαρμογή. Στοιχεία: root έγινε, Android 10, Google Maps, δυνατότητα και για τα δύο μαζί.
- Γράφτηκε το πλάνο στο `.claude/todo.md` και προστέθηκαν `CLAUDE.md` και `.claude/history.md`.
- Δεν άλλαξε κώδικας και δεν έγινε καμία ενέργεια στο κινητό.

## 2026-11-26: σενάριο δοκιμής για το Βήμα 1 της «Οθόνης οδήγησης»

- Εγκρίθηκε ο τρόπος Α (παράθυρα freeform) και το Βήμα 1.
- Διορθώθηκε στο `CLAUDE.md` η έκδοση MIUI: Global 12.5.3.0 (QCMEUXM).
- Γράφτηκαν τα `tools/redmi7a/test-freeform.bat`/`.ps1` (αναγνώσεις, κράτηση αρχικών τιμών, ενεργοποίηση freeform, επανεκκίνηση, Maps και Spotify σε παράθυρα, screenshots, log) και `undo-freeform.bat`/`.ps1` (επαναφορά αρχικών τιμών και επανεκκίνηση).
- Τα scripts δεν έχουν τρέξει ακόμα. Καμία ενέργεια στο κινητό.

## 2026-11-26: αποτελέσματα Βήματος 1 (δοκιμή freeform)

- Το `test-freeform.bat` έτρεξε χωρίς σφάλμα: MIUI V125 (V12.5.3.0.QCMEUXM), Android 10, 720x1440, 320 dpi, RAM 1,9 GB.
- Τα παράθυρα δουλεύουν: το Maps άνοιξε σε παράθυρο και μετακινήθηκε δεξιά από στήλη 300 px.
- Όταν άνοιξε δεύτερο παράθυρο (Spotify), το Maps εξαφανίστηκε, αν και η μνήμη επαρκούσε. Πιθανό όριο ενός παραθύρου στο MIUI, προς επιβεβαίωση.
- Οι ρυθμίσεις freeform και η οριζόντια θέση έμειναν ενεργές στο κινητό.

## 2026-11-26: αλλαγή κατεύθυνσης σε Android Auto (Headunit Reloaded)

- Ο χρήστης διευκρίνισε ότι θέλει αποτέλεσμα σαν το Headunit Reloaded (διάταξη Android Auto), σε self mode.
- Ο τρόπος με τα παράθυρα (freeform) σταμάτησε. Ευρήματα για μελλοντική χρήση: το MIUI 12.5 δέχεται ένα παράθυρο freeform. Με δεύτερο παράθυρο χάθηκε το πρώτο. Η μπάρα είναι μόνο λαβή. Τα scripts `test-freeform.bat` και `undo-freeform.bat` μένουν στο `tools/redmi7a`.
- Γράφτηκε νέο πλάνο στο `.claude/todo.md`: χειροκίνητη δοκιμή self mode, μετά εντοπισμός τρόπου αυτόματης εκκίνησης, και μετά υλοποίηση.

## 2026-11-26: αντίγραφο πριν από το Android Auto

- Κατά αίτημα του χρήστη κρατήθηκε αντίγραφο της τωρινής εφαρμογής:
  - branch `backup/before-android-auto` (κώδικας ίδιος με το build-4). Tag δεν μπήκε, γιατί το περιβάλλον δεν επιτρέπει push tags.
  - το αντίστοιχο APK είναι το `CarMultimedia-1.0.4.apk` στο release `build-4`.
- Εγκρίθηκε το Βήμα 1 (χειροκίνητη δοκιμή self mode).

## 2026-11-26: το Android Auto δεν υποστηρίζει πλέον Android 10

- Οι ρυθμίσεις του Android Auto άνοιξαν (στο Android 10 δεν έχει εικονίδιο) και ενεργοποιήθηκαν οι Άγνωστες πηγές.
- Στο self mode του Headunit Reloaded, το Android Auto έβγαλε «Αυτό το τηλέφωνο δεν υποστηρίζει πλέον το Android Auto. Χρειάζεται νεότερη έκδοση Android».
- Αιτία: η Google ανέβασε το ελάχιστο σε Android 11 (Νοέμβριος 2026). Το Redmi 7A έχει Android 10.
- Η δοκιμή σταμάτησε. Εκκρεμεί απόφαση για τον τρόπο συνέχειας.

## 2026-11-26: έρευνα για παλαιότερο Android Auto

- Ο χρήστης απέρριψε την επιλογή 3 (δική μας οθόνη) και ενέκρινε την έρευνα για την επιλογή 1.
- Ευρήματα: η 18.1 είναι η τελευταία έκδοση για Android 10. Από την 16.4 και μετά, σε Android 10 το self mode θέλει τον «head unit server» του Android Auto και σύνδεση από το Open Headunit (δωρεάν, AGPL-3.0).
- Γράφτηκε το «Βήμα 1β» στο todo. Εκκρεμεί έγκριση για εκτέλεση.

## 2026-11-26: δοκιμές με παλαιότερο Android Auto (Βήμα 1β)

- Το `.apkm` δεν εγκαταστάθηκε από τον laptop: `INSTALL_FAILED_USER_RESTRICTED`, γιατί το MIUI θέλει «Εγκατάσταση μέσω USB», που απαιτεί SIM. Εγκαταστάθηκε από το κινητό με το APKMirror Installer.
- Εγκαταστάθηκε το Android Auto **16.3** και δεν εμφανίζει πια «δεν υποστηρίζει πλέον».
- Το self mode (Open Headunit και Headunit Reloaded) δεν ανοίγει: «δεν γίνεται τίποτα», ακόμα και μετά από Άγνωστες πηγές, «Προσθήκη νέων αυτοκινήτων» και άδειες.
- Επόμενο: διάγνωση με logcat τη στιγμή του self mode, αντί για άλλες δοκιμές στα τυφλά.

## 2026-11-26: παύση του Android Auto (κατά αίτημα του χρήστη)

- Διάγνωση: ο head unit server του Android Auto 16.3 ακούει στο `:::5277` (`gearhead:projection`), και η σύνδεση στο `127.0.0.1:5277` από το κινητό περνάει (`nc`: ANOIXTO). Το Headunit Reloaded ακούει στο 5288.
- Το Open Headunit έδειχνε «Ο διακομιστής κεντρικής μονάδας δεν εκτελείται» στη «Λειτουργία τηλεφώνου». Δεν δοκιμάστηκε ακόμα η Wireless Mode «Headunit Server» με το κουμπί Wi-Fi ή χειροκίνητη σύνδεση στο `127.0.0.1:5277`.
- Ο χρήστης ζήτησε να σταματήσουμε εδώ.
- Στο κινητό έμειναν: Android Auto 16.3 (αυτόματη ενημέρωση κλειστή), Headunit Reloaded, Open Headunit, APKMirror Installer. Δεν έχει επιβεβαιωθεί αν έτρεξε το `undo-freeform.bat`.

## 2026-11-27: νέο project Galaxy J3 2017 (σχεδιασμός)

- Ο χρήστης ζήτησε root και βελτιστοποίηση για Samsung Galaxy J3 2017, SM-J330FN, Android 9. Χρήση μόνο για μουσική, χωρίς δεδομένα. Αρχεία στο `tools/galaxy-j3`.
- Έρευνα: υπάρχουν ανεπίσημο TWRP (XDA) και firmware Android 9 για το J330FN. Επιλέχθηκε το Magisk patch AP + Odin.
- Γράφτηκε πλάνο 5 βημάτων στο `.claude/todo.md`. Εκκρεμεί έγκριση.

## 2026-11-27: Galaxy J3, αποτελέσματα ανάγνωσης

- Το `tools/galaxy-j3/read-info.bat` έτρεξε: SM-J330FN, `j3y17lte`, Android 9 (patch 2021-04-01), AP/BL `J330FNXXS4CUD5`, CP `J330FNXXU4CTJ1`, 32-bit.
- Ο bootloader είναι ήδη ξεκλείδωτος (orange) και ο Knox ήδη καμένος. Μάλλον το είχε ξεκλειδώσει κάποιος στο παρελθόν.
- Υπάρχουν λογαριασμοί Google και Samsung. Το /data είναι 85% γεμάτο.

## 2026-11-28: Galaxy J3, έλεγχος root και λίστα εφαρμογών

- Το `check-root.bat` έτρεξε. Δεν υπάρχει Magisk ούτε SuperSU. CSC: EUR. Κρυπτογραφημένο /data, boot στο `mmcblk0p9`.
- Βρέθηκε σφάλμα στο script (το `echo (κανένα)` σπάει το `sh`), που διορθώθηκε.
- Λήφθηκε η λίστα των 277 πακέτων για τη λίστα debloat.

## 2026-11-28: Galaxy J3, patch του boot με Magisk

- Το `prepare-boot.bat` έτρεξε και το `boot.tar` πήγε στο κινητό.
- Το Magisk 31.1 έβγαλε «Process error» μέχρι να του δοθεί η άδεια Αποθήκευσης (το ίδιο είχε γίνει και στο Redmi). Μετά δημιουργήθηκε το `magisk_patched….tar`.

## 2026-11-28: Galaxy J3, Odin και επαναφορά

- Το Odin με AP = `magisk_patched….tar` πέρασε. Στην εκκίνηση όμως εμφανίστηκε «Αποτυχία επαλήθευσης… Πρέπει να επαναφέρετε τη συσκευή στις εργοστασιακές ρυθμίσεις»: τα κρυπτογραφημένα δεδομένα δεν ανοίγουν με το boot του Magisk. Αυτό είναι γνωστή απαίτηση των Samsung στην πρώτη εγκατάσταση, και δεν προβλέφθηκε στο πλάνο «χωρίς σβήσιμο».
- Ο χρήστης ενημερώθηκε για το FRP (υπάρχουν λογαριασμοί Google και Samsung) και επέλεξε «ΕΠΑΝΑΦΟΡΑ».

## 2026-11-28: Galaxy J3, το root ολοκληρώθηκε

- Μετά την επαναφορά: αρχική ρύθμιση, Magisk 31.1 «Installed» και δοκιμές εκκίνησης. Ο χρήστης ανέφερε «όλα οκ».
- Το αρχικό boot υπάρχει στο `tools/galaxy-j3/stock-boot.tar` του laptop (επαναφορά με Odin AP).

## 2026-11-28: Galaxy J3, debloat και ολοκλήρωση

- Το `tools/galaxy-j3/debloat.bat` έτρεξε (λίστα 46 πακέτων για χρήση μουσικής, μαζί με το FOTA και τα animations 0.5x). Ο χρήστης ανέφερε ότι μετά την επανεκκίνηση όλα δουλεύουν.
- Το project Galaxy J3 ολοκληρώθηκε: root με Magisk 31.1 και βελτιστοποίηση. Επαναφορά εφαρμογών με `restore.bat`, και του boot με Odin AP = `stock-boot.tar`.

## 2026-11-28: Galaxy J3, ViPER4Android: ο driver δεν φορτώνεται

- Το module `ViPER4AndroidFX repackagedhoch87` εγκαταστάθηκε και είναι ενεργό. Το πρώτο zip που κατέβηκε ήταν το «Source code» (εμφανίστηκε «not a Magisk module»).
- Ο driver `/vendor/lib/soundfx/libv4a_fx.so` υπάρχει, και και τα 4 αρχεία `audio_effects` (`/vendor/etc/audio_effects.xml`, `audio_effects_sec.xml`, `audio_effects_common.conf`, `/system/etc/audio_effects.conf`) περιέχουν τις γραμμές `v4a`.
- Στο logcat: `ViPEREffect: Unable to create driver instance … Cannot initialize effect engine for type ec7178ec-… Error: -19`. Δηλαδή το σύστημα ήχου δεν έχει το εφέ (-ENODEV). Δεν φαίνεται σφάλμα dlopen.
- Το Magisk δίνει root στο ViPER4Android. Το `adb shell su` απορρίπτεται (το Shell δεν εμφανίζεται στη λίστα).
- Η εφαρμογή ζητά συνέχεια να εγκαταστήσει driver με τον παλιό τρόπο, οδηγώντας σε κύκλο επανεκκινήσεων. Συστάθηκε να μην το κάνει.

## 2026-11-28: Galaxy J3, ViPER4Android: βρέθηκε η αιτία

- Το `diag-audio.bat` έδειξε ότι τα configs έχουν σωστό patch, αλλά το audio HAL (pid 2627) τα διαβάζει περίπου 0,8 δευτερόλεπτα πριν το Magisk προσαρτήσει τα αρχεία του module. Αυτό οφείλεται στην κρυπτογράφηση FDE (block), όπου τα HAL ξεκινούν πριν το post-fs-data.
- Φτιάχτηκε δικό μας Magisk module `j3-audio-restart-v1.zip`, που επανεκκινεί το `vendor.audio-hal-2-0` και τον `audioserver` αφού ολοκληρωθεί η εκκίνηση.

## 2026-11-28: Galaxy J3, ViPER4Android δουλεύει

- Μετά την εγκατάσταση του `j3-audio-restart-v1.zip` και επανεκκίνηση, το ViPER4Android δουλεύει. Ο χρήστης το επιβεβαίωσε.
- Ενεργά modules στο J3: ViPER4AndroidFX repackagedhoch87 και J3 Audio Restart v1. Και τα δύο χρειάζονται για να δουλεύει ο ViPER.

## 2026-12-20: Redmi 7A, πιο γρήγορο άναμμα (υλοποίηση)

- Α: νέα ρύθμιση «Ύπνος πριν το πλήρες σβήσιμο» (προεπιλογή 12 ώρες) και «Wi-Fi/δεδομένα/Bluetooth κλειστά στον ύπνο». Όταν κόβεται το ρεύμα: οθόνη off και ασύρματα off (η κατάσταση αποθηκεύεται), και alarm (`setAndAllowWhileIdle`) για πλήρες σβήσιμο. Όταν έρχεται ρεύμα: ακύρωση του alarm και επαναφορά. Αρχεία: `SleepManager.kt` (μαζί με `ShutdownReceiver`), `PowerWatcherService.kt`, `Prefs.kt`, `preferences.xml`, `arrays.xml`, manifest.
- Β: Magisk module `tools/redmi7a/car-fastboot-v1.zip`: `debug.sf.nobootanimation=1`, και `service.sh` που ξεκινά τον PowerWatcherService με `from_boot` μόλις γίνει `sys.boot_completed=1` και υπάρχει ρεύμα.
- Τίποτα δεν έχει δοκιμαστεί ακόμα στη συσκευή.

## 2026-12-20: Redmi 7A, γρήγορο άναμμα: εγκατάσταση και δοκιμή

- Το cloud session συνδέθηκε στον laptop μέσω Remote Control (φάκελος `car-multimedia-main`) και δούλεψε απευθείας με adb.
- Εγκατάσταση: APK 1.0.5 με `su pm install` και module `car-fastboot-v1.zip` με `magisk --install-module`. Το Git Bash χάλασε τις διαδρομές `/data/...` στο `adb push`, οπότε χρησιμοποιήθηκε PowerShell.
- Μέτρηση επανεκκίνησης: πριν 51,8/55,7 s, μετά 48,3/51,1 s (περίπου 4,6 s κέρδος από το Β).
- Ύπνος (προσομοίωση): μπήκε σε ύπνο μετά από 27 s και ξύπνησε σε 0,4 s (αρχική σε 0,6 s). Wi-Fi και dashcam επανήλθαν.
- Οι ρυθμίσεις auto/root/power_off του χρήστη ήταν κλειστές. Ενεργοποιήθηκαν για τη δοκιμή και επανήλθαν (backup και restore του shared_prefs με `cat`, για να μείνουν ίδια owner και context).

## 2026-12-20: Redmi 7A, οριζόντιο logo εκκίνησης

- Το `splash` (`mmcblk0p45`) έχει 4 εικόνες Qualcomm RLE24 720x1440. Αλλάχτηκαν μόνο οι δύο «Redmi» (offsets 1024 και 716800). Το Fastboot και η οθόνη σφάλματος έμειναν ίδια.
- Σχέδιο: μπλε αυτοκινητάκι + «HYUNDAI» (Inter Display, όχι το επίσημο σήμα) + «ACCENT» + «CAR MULTIMEDIA», γυρισμένο για ROTATION_90 (μετρήθηκε από το κινητό στη θέση του αμαξιού).
- Αρχικά αντίγραφα στον laptop: `tools\redmi7a\splash-backup\splash_orig.img` και `bootanimation_orig.zip`.
- Το `car-fastboot` v2 αντικατέστησε το v1: αφαιρέθηκε το `nobootanimation` και μπήκε δικό μας `bootanimation.zip`.

- Ο χρήστης επιβεβαίωσε οπτικά ότι το logo του bootloader και το animation είναι όρθια και καθαρά («όλα οκ»).

## 2026-12-21: Dashcam, σταθερή εστίαση

- Το «zoom in/out» σε κοντινά αντικείμενα ήταν η αυτόματη εστίαση. Το dashcam κλειδώνει πλέον την εστίαση στο άπειρο, με Camera2 interop (`CONTROL_AF_MODE_OFF`, `LENS_FOCUS_DISTANCE=0`). Νέα ρύθμιση «Σταθερή εστίαση» (ενεργή από προεπιλογή).
- Το APK 1.0.6 εγκαταστάθηκε στο Redmi. Ο φακός δέχεται χειροκίνητη εστίαση (minFocus 10.0), και ο χρήστης επιβεβαίωσε ότι δουλεύει.
- Σημείωση: μετά από επανεκκίνηση του cloud session, ο laptop χρειάστηκε νέα σύνδεση (request_computer_folder). Το adb δεν έβλεπε το Redmi μέχρι να ξαναγίνει η έγκριση του USB debugging στο κινητό.

## 2026-12-21: Magic Earth

- Προστέθηκε το Magic Earth (`com.generalmagic.magicearth`) ως πρώτη επιλογή πλοήγησης. Το APK 1.0.7 και το Magic Earth εγκαταστάθηκαν στο Redmi, και ο χρήστης επιβεβαίωσε ότι δουλεύουν.
