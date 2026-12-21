# TODO

## Τρέχον: Android Auto με Headunit Reloaded (self mode)

**Ζητούμενο:** η διάταξη του Android Auto (χάρτης και Spotify μαζί) στο Redmi, μέσα από τη ροή του Car Multimedia.
Το Headunit Reloaded σε **self mode** τρέχει το Android Auto στο ίδιο το Redmi, χωρίς δεύτερο κινητό.
Αποφάσεις χρήστη (2026-11-26): self mode, άνοιγμα Android Auto με το ρεύμα, dashcam από πίσω, ένδειξη REC από πάνω.
Ο τρόπος με τα παράθυρα (freeform) σταμάτησε (δες history).

**Κατάσταση:** ΣΕ ΠΑΥΣΗ (2026-11-26, κατά αίτημα του χρήστη). Συνέχεια από: Open Headunit → Wireless Mode «Headunit Server» → κουμπί Wi-Fi ή χειροκίνητα `127.0.0.1:5277` (ο server ακούει και η θύρα είναι ανοιχτή). Εναλλακτικά: custom ROM Android 11+. Αντίγραφο: branch `backup/before-android-auto`, APK 1.0.4.

### Βήμα 1: χειροκίνητη δοκιμή στο κινητό, χωρίς κώδικα

Προετοιμασία:
- [ ] Αναίρεση της δοκιμής freeform με `undo-freeform.bat` (για να μην επηρεάσει το Android Auto)
- [ ] Εγκατάσταση **Android Auto** από το Play Store στο Redmi
- [ ] Εγκατάσταση **Headunit Reloaded** από το Play Store (αρχικά η δοκιμαστική έκδοση)
- [ ] Android Auto → Ρυθμίσεις → 10 πατήματα στην «Έκδοση» → ⋮ → Ρυθμίσεις προγραμματιστή → **Άγνωστες πηγές**: ενεργό
- [ ] Headunit Reloaded → **Self mode**, και άδειες όπου ζητηθούν

Δοκιμές:
- [ ] Ανοίγει το Android Auto; Δουλεύει η αφή;
- [ ] Maps με πλοήγηση και Spotify μαζί: ταχύτητα, ήχος
- [ ] Ξεκίνα το dashcam από το Car Multimedia και μετά άνοιξε το self mode: γράφει ακόμα το dashcam; (έλεγχος στις Εγγραφές μετά από 5 λεπτά)
- [ ] Ζέστη και κόλλημα μετά από 15-20 λεπτά

### Βήμα 1β: παλαιότερο Android Auto (εμπόδιο: η Google απαιτεί πλέον Android 11)

Ευρήματα έρευνας (2026-11-26):
- Το Android Auto **18.1** αναφέρεται ως η τελευταία έκδοση που δέχεται Android 10. Οι νεότερες δείχνουν «δεν υποστηρίζει πλέον».
- Από την **16.4** η Google έκοψε την απευθείας εκκίνηση projection/self mode σε Android 10 και παλαιότερα. Από την **17.4** μπλοκάρει και τα παλιά wireless triggers.
- Παράκαμψη (wiki του Open Headunit): Android Auto → ρυθμίσεις προγραμματιστή → ⋮ → **«Start head unit server»**, και μετά στο Open Headunit: Settings → Wireless Mode = **Headunit Server** → κουμπί Wi-Fi → επιλογή του τοπικού server.
- Το **Open Headunit** (πρώην Headunit Revived) είναι δωρεάν, AGPL-3.0, στο Play Store και στα GitHub Releases (`com.andrerinas.headunitrevived`). Αν το ενσωματώσουμε κάποτε στον κώδικά μας, η εφαρμογή μας θα πρέπει να γίνει κι αυτή AGPL.

Προετοιμασία:
- [ ] Ανάγνωση αρχιτεκτονικής: `adb shell getprop ro.product.cpu.abi` (το Redmi 7A μπορεί να τρέχει 32-bit: armeabi-v7a)
- [ ] Ανάγνωση τωρινής έκδοσης: `adb shell dumpsys package com.google.android.projection.gearhead | findstr versionName`
- [ ] Απεγκατάσταση του Android Auto (Play Store → Απεγκατάσταση)
- [ ] Λήψη του Android Auto **18.1.x** από το APKMirror (site τρίτων, αλλά ελέγχει την υπογραφή της Google), με αρχιτεκτονική ίδια με την παραπάνω και «Min: Android 10»
- [ ] Εγκατάσταση και **κλείσιμο της αυτόματης ενημέρωσης**: Play Store → Android Auto → ⋮ → αποεπιλογή «Αυτόματη ενημέρωση»
- [ ] Ξανά ρυθμίσεις προγραμματιστή και **Άγνωστες πηγές** στο Android Auto
- [ ] Εγκατάσταση **Open Headunit** από το Play Store

Δοκιμή Α (Open Headunit και Head unit server):
- [ ] Android Auto → ⋮ → «Start head unit server» (πρέπει να μείνει ειδοποίηση)
- [ ] Open Headunit → Settings → Wireless Mode: Headunit Server → Wi-Fi → επιλογή server
- [ ] Ανοίγει το Android Auto; Maps και Spotify μαζί; Αφή, ήχος, ταχύτητα
- [ ] Με το dashcam να γράφει: συνεχίζει η εγγραφή;

Δοκιμή Β (μόνο αν αποτύχει η Α): Android Auto **16.3** (πριν από τον περιορισμό) με κανονικό self mode στο Headunit Reloaded ή στο Open Headunit.

Αναίρεση: απεγκατάσταση της παλιάς έκδοσης, επανενεργοποίηση της αυτόματης ενημέρωσης ή απλώς απεγκατάσταση του Android Auto.

### Βήμα 2: πώς ξεκινά το self mode αυτόματα

- [ ] Ανάγνωση των activities/intents του Headunit Reloaded με `adb shell dumpsys package <package>` (θα γραφτεί μικρό script). Στόχος: άνοιγμα του self mode από τον κώδικα, όχι απλώς της εφαρμογής.

### Βήμα 3: υλοποίηση (μόνο αν περάσουν τα Βήματα 1-2, με νέα έγκριση)

- [ ] Κουμπί «Android Auto» στην αρχική οθόνη
- [ ] Ρύθμιση «Με το ρεύμα ανοίγει: Αρχική / Android Auto»
- [ ] Μικρή ένδειξη REC (overlay) πάνω από όλες τις εφαρμογές όσο γράφει το dashcam, χωρίς να μπλοκάρει την αφή
- [ ] Το dashcam και η αυτόματη λειτουργία παραμένουν όπως είναι

### Βήμα 4: επαλήθευση στο αυτοκίνητο

- [ ] Μίζα → Android Auto ανοίγει μόνο του, dashcam γράφει, REC φαίνεται
- [ ] Σβήσιμο → σταματούν όλα και το κινητό σβήνει

---

## Νέο: Samsung Galaxy J3 2017 (SM-J330FN): root και βελτιστοποίηση

Αρχεία: `tools/galaxy-j3/`. Αποφάσεις χρήστη (2026-11-27):
- Χρήση μόνο για **μουσική**.
- Δεν υπάρχουν δεδομένα για διατήρηση.
- Ο λογαριασμός Google δεν τον ενδιαφέρει (θα αφαιρεθεί πριν το σβήσιμο, λόγω FRP).

Συσκευή: SM-J330FN, Exynos 7570, 2 GB RAM, Android 9 (τελευταία επίσημη), κωδική ονομασία `j3y17lte`.
Μέθοδος: **Magisk patch του αρχείου AP** του επίσημου firmware και φόρτωμα με **Odin** (επίσημη μέθοδος Magisk για Samsung, χωρίς ανεπίσημο TWRP). Εναλλακτική αν αποτύχει: TWRP (XDA, ανεπίσημο) και Magisk.
**Μόνιμη συνέπεια:** καίγεται ο Knox (Samsung Pay και Ασφαλής φάκελος χάνονται για πάντα).

**Κατάσταση:** το Βήμα 1 έτρεξε (2026-11-27). **Ο bootloader είναι ήδη ξεκλείδωτος** (`flash.locked=0`, verified boot `orange`) και ο Knox έχει ήδη καεί (`warranty_bit=1`). Άρα το Βήμα 3 (ξεκλείδωμα με σβήσιμο) μάλλον δεν χρειάζεται. Το αναθεωρημένο πλάνο εγκρίθηκε (2026-11-27): root χωρίς σβήσιμο, με patch μόνο του boot. **ROOT ΟΛΟΚΛΗΡΩΘΗΚΕ** (2026-11-28, Magisk 31.1, με επαναφορά εργοστασιακών). **ΟΛΟΚΛΗΡΩΘΗΚΕ** (2026-11-28): root (Magisk 31.1) και debloat. Δεν εκκρεμεί τίποτα.

Στοιχεία: AP/BL `J330FNXXS4CUD5`, CP `J330FNXXU4CTJ1`, Android 9, patch ασφαλείας 2021-04-01, armeabi-v7a (32-bit), RAM 1,8 GB, /data 85% γεμάτο (1,1 GB ελεύθερα). Το CSC δεν διαβάστηκε (κενές ιδιότητες). Δεν πειράζει: το boot.img είναι ίδιο σε όλα τα CSC με το ίδιο AP. Υπάρχουν λογαριασμοί Google και Samsung.

### J3 Βήμα 1: προετοιμασία (χωρίς αλλαγές)
- [x] Έλεγχος ότι υπάρχει «Ξεκλείδωμα OEM» στις Επιλογές προγραμματιστή (υπάρχει, 2026-11-27)
- [x] Ανάγνωση ακριβούς firmware με το `read-info.bat` (AP `J330FNXXS4CUD5`, CSC κενό)
- [ ] Αφαίρεση λογαριασμού Google και Samsung από το κινητό (λόγω FRP)

### J3 Βήμα 1β: έλεγχος υπάρχοντος root και λίστα εφαρμογών
- [x] `check-root.bat` έτρεξε (2026-11-28): δεν υπάρχει εφαρμογή Magisk ούτε SuperSU. Οι έλεγχοι `su` και TWRP απέτυχαν λόγω σφάλματος του script (παρενθέσεις στο `echo`), που διορθώθηκε. Boot στο `mmcblk0p9`, recovery στο `mmcblk0p10`, κρυπτογράφηση: encrypted, verified boot: orange. **CSC: EUR** (Ελλάδα, από `persist.audio.sales_code`). 277 πακέτα. Ελεύθερα 1,3 GB. Εγκατεστημένα: Nova Launcher, Android Auto, Microsoft Office, Facebook, Skype, upday.

### J3 Βήμα 2: λήψεις στον laptop
- [ ] Samsung USB Driver (επίσημο site της Samsung)
- [ ] Odin
- [x] Firmware SM-J330FN / **EUR** κατέβηκε με Bifrost (2026-11-28). Αρχικά κατέβηκε κατά λάθος η έκδοση arm64 του Bifrost και μετά η x64.
- [x] `prepare-boot.bat`: εξαγωγή μόνο του AP από το zip → έλεγχος έκδοσης `J330FNXXS4CUD5` → `boot.img(.lz4)` → `boot.tar` (ustar) + `stock-boot.tar` → `adb push` στο Download

### J3 Βήμα 3: (καταργήθηκε) ο bootloader είναι ήδη ξεκλείδωτος

### J3 Βήμα 4: root χωρίς σβήσιμο
- [x] `boot.tar` → Magisk 31.1 «Επιλογή και επιδιόρθωση» → `magisk_patched….tar` (2026-11-28). Πρώτα απέτυχε με «Process error»· πέτυχε αφού δόθηκε στο Magisk η άδεια Αποθήκευσης.
- [x] Odin: **μόνο AP** = `magisk_patched….tar` → PASS. Ζήτησε όμως επαναφορά εργοστασιακών ρυθμίσεων (κρυπτογράφηση) και ο χρήστης την επέλεξε (2026-11-28).
- [x] Επαναφορά εργοστασιακών, αρχική ρύθμιση, Magisk «Installed», δοκιμές εκκίνησης: ο χρήστης ανέφερε «όλα οκ» (2026-11-28)
- [ ] Αναίρεση αν κολλήσει: Odin με AP = το αρχικό `boot.tar`

### J3 Βήμα 5: βελτιστοποίηση για μουσική
- [x] `debloat.bat` με `packages.txt` (46 πακέτα, μαζί με το FOTA) έτρεξε, και μετά την επανεκκίνηση όλα δουλεύουν κανονικά (2026-11-28)
- [x] Animations 0.5x (μέσα στο debloat.bat)

### J3 Βήμα 6 (προαιρετικό): ViPER4Android για καλύτερο ήχο

Έρευνα (2026-11-28):
- Επιλογή: **ViPER4Android Repackaged** (`programminghoch10/ViPER4AndroidRepackaged`), module του Magisk. Τελευταία έκδοση: v87, Φεβρουάριος 2024.
- Ελέγχθηκε στον κώδικα: ελάχιστο Android 9 (`MINAPI=28`). Ο driver `system/vendor/lib/soundfx/libv4a_fx.so` είναι **ELF 32-bit ARM**, άρα ταιριάζει στο J3 (armeabi-v7a). Εγκαθιστά μόνο του την εφαρμογή (`com.pittvandewitt.viperfx`). Απαιτεί Magisk ≥ 27 (έχουμε 31.1).
- Το SoundAlive της Samsung δεν αναφέρεται πουθενά, οπότε μια σύγκρουση δεν αποκλείεται. Στο SoundAlive αφήνουμε κλειστά τα εφέ.

Βήματα:
- [x] Στο κινητό: λήψη του zip από τα Releases του repo (v87)
- [x] Magisk → Modules → «Εγκατάσταση από αποθηκευτικό χώρο» → zip → επανεκκίνηση
- [x] Άνοιγμα ViPER4Android → ο driver δουλεύει (με το module επανεκκίνησης ήχου)
- [x] Δοκιμή: δουλεύει
- Αναίρεση: Magisk → Modules → διαγραφή του module → επανεκκίνηση

ViPER, κατάσταση (2026-11-28): το module είναι ενεργό και τα configs έχουν patch, αλλά η εφαρμογή βγάζει `Error: -19` (το εφέ δεν φορτώνεται στο σύστημα ήχου). Ο χρήστης επέλεξε **Α: διάγνωση** (εναλλακτικά: Wavelet χωρίς root).
- [x] `tools/galaxy-j3/diag-audio.bat` έτρεξε (2026-11-28): configs, `dumpsys media.audio_flinger`, ps, `ls -lZ` soundfx, logcat όλων των buffers (και φιλτραρισμένο), getenforce, δοκιμή `su` για dmesg/avc → φάκελος `diag-audio`
- [x] Ανάλυση: **αιτία = σειρά εκκίνησης.** Το audio HAL φόρτωσε το `audio_effects_sec.xml` στις 16:30:07.429, ενώ το Magisk προσάρτησε τα αρχεία του ViPER στις 16:30:08.270 (κρυπτογράφηση FDE, `ro.crypto.type=block`). Το HAL δεν ξαναδιαβάζει το config, γι' αυτό το `v4a_fx` δεν υπάρχει στο «Libraries loaded» και βγαίνει `Error -19`. SELinux Enforcing, χωρίς σχετικό avc. Τα configs είναι σωστά.
- [x] Διόρθωση: δικό μας module `tools/galaxy-j3/j3-audio-restart-v1.zip` (service.sh: μετά το boot, `setprop ctl.restart vendor.audio-hal-2-0` και μετά `audioserver`). Εγκατάσταση από Magisk → επανεκκίνηση → έλεγχος στο ViPER. Αναίρεση: αφαίρεση του module. **ΔΟΥΛΕΥΕΙ** (2026-11-28, επιβεβαίωση από τον χρήστη).

---

## Νέο: Redmi 7A: πιο γρήγορο «άναμμα» στο αυτοκίνητο (2026-12-20)

Αίτημα: να είναι έτοιμο πιο γρήγορα μετά τη μίζα. Ο χρήστης ενέκρινε **και τα δύο** (Α και Β).
Σήμερα: κόβεται το ρεύμα → πλήρες σβήσιμο. Έρχεται ρεύμα → charger mode → επανεκκίνηση (κανόνας boot-on-charge) → πλήρης εκκίνηση MIUI (περίπου 1 λεπτό, δεν έχει μετρηθεί).

### Α. «Ύπνος» αντί για σβήσιμο (εφαρμογή, νέο APK): γράφτηκε (`SleepManager.kt`, `ShutdownReceiver`), αδοκίμαστο στη συσκευή
- [x] Ρύθμιση «Ύπνος πριν το σβήσιμο»: 0 (σβήνει αμέσως, όπως τώρα) / 1 / 4 / 8 / **12** (προεπιλογή) / 24 ώρες
- [x] Κόβεται το ρεύμα → dashcam stop → οθόνη σβηστή (root) → προαιρετικά Wi-Fi/δεδομένα/Bluetooth off (αποθηκεύεται η κατάσταση) → alarm για πλήρες σβήσιμο μετά από Χ ώρες
- [x] Έρχεται ρεύμα πριν το alarm → ακύρωση alarm, επαναφορά ασυρμάτων, οθόνη on, αρχική, dashcam (σε 1-2 δευτερόλεπτα)
- [x] Αν το κινητό σβήσει από το alarm: στην επόμενη εκκίνηση επαναφορά των ασυρμάτων

### Β. Πιο γρήγορη πλήρης εκκίνηση: γράφτηκε το `tools/redmi7a/car-fastboot-v1.zip`, αδοκίμαστο
- [x] `debug.sf.nobootanimation=1` (χωρίς animation εκκίνησης)
- [x] `service.sh`: μόλις `sys.boot_completed=1` και υπάρχει ρεύμα → εκκίνηση του PowerWatcherService ως root (χωρίς αναμονή για το BOOT_COMPLETED του MIUI)
- [x] Μέτρηση (adb reboot): πριν 51,8 s boot / 55,7 s αρχική → μετά 48,3 s / 51,1 s
- [x] (Έγινε απευθείας από το cloud session μέσω Remote Control στον laptop, αντί για το script) `tools/redmi7a/install-fast.bat`: εγκαθιστά το APK (root `pm install`, παρακάμπτει τον περιορισμό USB του MIUI) και το module (`magisk --install-module`). Μετρά την επανεκκίνηση πριν και μετά, και δοκιμάζει ύπνο/ξύπνημα με `dumpsys battery unplug/reset` → `fast-log.txt`
- [ ] Δοκιμή στο αυτοκίνητο: πραγματική μίζα, πλήρες άναμμα από σβηστό

**Αποτελέσματα (2026-12-20):** εγκαταστάθηκαν το APK 1.0.5 (root `pm install`) και το module `car_fastboot` (`nobootanimation=1` ✔).
Δοκιμή ύπνου με προσομοίωση (`dumpsys battery unplug/reset`): ύπνος μετά από 27 s (οθόνη Dozing, Wi-Fi off, κατάσταση αποθηκευμένη) → ξύπνημα: **οθόνη σε 0,4 s, αρχική σε 0,6 s**, Wi-Fi ξανά on, dashcam ξεκίνησε.
**Προσοχή:** στο κινητό οι ρυθμίσεις `auto_enabled`, `use_root`, `power_off` ήταν **false**. Ενεργοποιήθηκαν μόνο για τη δοκιμή και **επανήλθαν σε false** κατά αίτημα του χρήστη. Για να δουλέψει ο ύπνος στο αυτοκίνητο πρέπει να ενεργοποιηθούν.

---

## Νέο: Redmi 7A: οριζόντιο logo εκκίνησης (Hyundai Accent + μπλε αυτοκινητάκι) (2026-12-20)

- [x] Ανάλυση `splash` (`mmcblk0p45`, 16 MB): 4 εικόνες Qualcomm «SPLASH!!» 720x1440 RLE24 στα 1024 (Redmi), 102400 (Fastboot), 716800 (Redmi με κλειδαριά), 819200 (σφάλμα). Αντίγραφο στον laptop: `tools\redmi7a\splash-backup\splash_orig.img` (SHA256 772f2b69…0595) και `bootanimation_orig.zip`.
- [x] Σχέδιο `tools/redmi7a/branding/logo.html` → `logo-landscape.png`. Το κινητό στο αμάξι είναι σε **ROTATION_90** (κάμερα αριστερά) → εικόνα γυρισμένη 90° δεξιόστροφα (`logo-portrait-rot90.png`) → `logo.rle24` (61.732 bytes, 121 blocks, έλεγχος αποσυμπίεσης ✔).
- [x] `make_splash.py`: αλλάζει μόνο τις εικόνες στα 1024 και 716800 και ελέγχει ότι τα υπόλοιπα bytes μένουν ίδια.
- [x] Module `car-fastboot-v2.zip`: αφαιρέθηκε το `nobootanimation`, και μπήκε `system/media/bootanimation.zip` (720x1440, ίδια εικόνα, STORED).
- [x] Στον laptop (2026-12-20): `make_splash.py` → `splash_new.img` (SHA256 c35cb7b3…bf99), `dd` στο `splash` και επανάγνωση με ίδιο hash ✔. Module v2 εγκαταστάθηκε, το `/system/media/bootanimation.zip` είναι το δικό μας (27.478 bytes), και το BootAnimation τρέχει. Εκκίνηση 50,2 s / αρχική 52,9 s.
- [x] Οπτική επιβεβαίωση από τον χρήστη: «όλα οκ» (2026-12-20)
- Επαναφορά: `dd if=splash_orig.img of=/dev/block/bootdevice/by-name/splash`. Για το animation: αφαίρεση του module ή επιστροφή στο v1.

---

## Νέο: Dashcam: σταθερή εστίαση (2026-12-21)

Ο χρήστης παρατήρησε «zoom in/zoom out» όταν η κάμερα κοιτάζει κάτι κοντινό: είναι η αυτόματη εστίαση που ψάχνει, και κάνει το ίδιο και στην κανονική κάμερα. Για το dashcam, εγκρίθηκε σταθερή εστίαση στο άπειρο.
- [x] `DashcamService.applyFocus()`: Camera2 interop, `CONTROL_AF_MODE_OFF` και `LENS_FOCUS_DISTANCE=0` αν `LENS_INFO_MINIMUM_FOCUS_DISTANCE>0`, αλλιώς `CONTINUOUS_VIDEO`. Ρύθμιση `dc_fixed_focus` (προεπιλογή: ενεργό).
- [x] Build #6 (APK 1.0.6) ✔ → εγκατάσταση στο Redmi μέσω laptop (root `pm install`) ✔ → logcat: `focus: fixed-infinity (minFocus=10.0, afModes=[1, 0, 2, 3, 4])` ✔ → ο χρήστης επιβεβαίωσε «όλα οκ» (2026-12-21)

---

## Νέο: Magic Earth ως εφαρμογή πλοήγησης (2026-12-21)

- [x] `Navigation.kt`: το `com.generalmagic.magicearth` μπαίνει πρώτο στη σειρά «Αυτόματα». Επιλογή στο `nav_app`, και `<queries>` στο manifest.
- [x] Build #7 (APK 1.0.7) → εγκατάσταση στο Redmi ✔
- [x] Εγκατάσταση Magic Earth στο Redmi (Play Store) → το κουμπί «Πλοήγηση» το ανοίγει. Ο χρήστης επιβεβαίωσε «όλα οκ» (2026-12-21)
