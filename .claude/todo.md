# TODO

## Τρέχον: «Οθόνη οδήγησης» (Google Maps και Spotify μέσα στην εφαρμογή)

**Πρόβλημα:** επιλέγοντας χάρτη ή Spotify, ο χρήστης πετάγεται έξω από το Car Multimedia
(το `Navigation.kt` απλώς εκκινεί την άλλη εφαρμογή).

**Ζητούμενο:** Google Maps και Spotify να φαίνονται μέσα στην εφαρμογή, το καθένα μόνο του ή και τα δύο μαζί.

```
 Μόνο ένα                       Και τα δύο
┌──────┬───────────────────┐   ┌──────┬────────────┬──────┐
│14:32 │                   │   │14:32 │            │      │
│62km/h│   Google Maps     │   │62km/h│ Google Maps│Spoti-│
│● REC │   ή Spotify       │   │● REC │            │  fy  │
│[Χ][S]│                   │   │[Χ][S]│            │      │
│[Χ+S] │                   │   │[Χ+S] │            │      │
└──────┴───────────────────┘   └──────┴────────────┴──────┘
```

### Τρόποι

| Τρόπος | Πώς | Σχόλιο |
|---|---|---|
| **Α. Παράθυρα (freeform), προτεινόμενος** | Οι κανονικές εφαρμογές σε παράθυρα στη δεξιά περιοχή, με root | Δοκιμάζεται με adb πριν γραφτεί κώδικας |
| Β. Εικονική οθόνη | Η εφαρμογή τρέχει σε virtual display που προβάλλεται μέσα στη δική μας, με προώθηση αγγιγμάτων | Εναλλακτική αν αποτύχει το Α. Μεγαλύτερη δουλειά |
| Γ. Δικός μας χάρτης και χειριστήρια | Χωρίς τις κανονικές εφαρμογές | Η πλοήγηση με οδηγίες είναι πολύ δύσκολη |

**Κατάσταση:** εγκρίθηκε ο τρόπος Α και το Βήμα 1 (2026-11-26). Γράφτηκαν τα `tools/redmi7a/test-freeform.bat` και `undo-freeform.bat`.
Επόμενο: ο χρήστης τα τρέχει από τον υπολογιστή του σπιτιού και στέλνει το `freeform-log.txt` και τα `freeform-*.png`.

### Βήμα 1: δοκιμή στο κινητό, χωρίς κώδικα

Προετοιμασία:
- [ ] Κινητό με USB, με ενεργό τον «Εντοπισμό σφαλμάτων USB»
- [ ] Google Maps και Spotify εγκατεστημένα και συνδεδεμένα
- [ ] Αν λείπει το `tools/redmi7a/platform-tools/adb.exe`, κατέβασμα από το URL που έχει το `debloat.ps1` (δεν χρειάζεται να ξανατρέξει το debloat). Ο φάκελος δεν είναι στο `.gitignore`, δεν γίνεται commit.

Οι παρακάτω εντολές γίνονται αυτόματα από το `test-freeform.bat` (δεν έχουν δοκιμαστεί σε αυτή τη συσκευή).
Επιπλέον, το script γυρίζει την οθόνη σε οριζόντια θέση (`accelerometer_rotation`, `user_rotation`) και κρατά και αυτές τις αρχικές τιμές.
Αναίρεση: `undo-freeform.bat`.
- [ ] Ανάγνωση: `adb shell getprop ro.miui.ui.version.name`, `adb shell getprop ro.build.version.release`, `adb shell wm density`, `adb shell pm list packages` (`com.google.android.apps.maps`, `com.spotify.music`)
- [ ] Καταγραφή αρχικών τιμών: `adb shell settings get global enable_freeform_support`, `adb shell settings get global force_resizable_activities`
- [ ] `adb shell settings put global enable_freeform_support 1`
- [ ] `adb shell settings put global force_resizable_activities 1`
- [ ] `adb reboot`
- [ ] Εύρεση activity: `adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER <package>`
- [ ] Άνοιγμα σε παράθυρο: `adb shell am start --windowingMode 5 -n <package/activity>`
- [ ] Τοποθέτηση: `adb shell am stack list` για το taskId, μετά `adb shell am task resize <taskId> <αριστερά> <πάνω> <δεξιά> <κάτω>`
- [ ] Screenshot: `adb shell screencap -p /sdcard/shot.png` και `adb pull /sdcard/shot.png`

Αναίρεση: επαναφορά των δύο settings στις αρχικές τιμές (ή `settings delete global ...` αν ήταν `null`), `adb shell wm density reset` αν άλλαξε η πυκνότητα, και `adb reboot`.

### Βήμα 2: έλεγχος ρίσκων

- [ ] Δέχεται το MIUI τα παράθυρα;
- [ ] Μένουν και οι δύο εφαρμογές ενεργές ταυτόχρονα;
- [ ] Κρύβει τα παράθυρα ένα άγγιγμα στην αριστερή στήλη; Αν ναι, η στήλη γίνεται overlay (η άδεια `SYSTEM_ALERT_WINDOW` υπάρχει ήδη στο manifest)
- [ ] Πόσο ενοχλεί η μπάρα τίτλου και ποιο είναι το ελάχιστο πλάτος παραθύρου
- [ ] Χωράνε και τα δύο ή χρειάζεται μικρότερη πυκνότητα οθόνης;

### Βήμα 3: υλοποίηση (μόνο αν περάσει η δοκιμή, με νέα έγκριση)

- [ ] «Οθόνη οδήγησης» με τρία κουμπιά: Χάρτης, Spotify, και τα δύο

### Βήμα 4: επαλήθευση

- [ ] Όλα μαζί με το dashcam να γράφει: κολλήματα, ζέστη
