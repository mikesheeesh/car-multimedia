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
