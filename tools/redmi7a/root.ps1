param([switch]$Restore)

[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$fb = Join-Path $here "platform-tools\fastboot.exe"

function Finish($code) {
    Write-Host ""
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}

function FB([string[]]$fbArgs) {
    # Το fastboot γράφει στο stderr, οπότε τα μαζεύουμε όλα σε ένα κείμενο.
    return ((& $fb @fbArgs 2>&1) | ForEach-Object { "$_" }) -join "`n"
}

if (-not (Test-Path $fb)) {
    Write-Host "Δεν βρέθηκε το fastboot. Τρέξε πρώτα μία φορά το debloat.bat για να κατέβει το adb/fastboot." -ForegroundColor Red
    Finish 1
}

# 1. Αρχείο προς φόρτωμα
if ($Restore) {
    $img = Join-Path $here "boot.img"
    if (-not (Test-Path $img)) {
        Write-Host "Βάλε το αρχικό boot.img (από το Fastboot ROM) σε αυτόν τον φάκελο:" -ForegroundColor Yellow
        Write-Host "  $here"
        Finish 1
    }
    $title = "ΕΠΑΝΑΦΟΡΑ αρχικού boot (αφαίρεση root)"
} else {
    $found = Get-ChildItem -Path $here -Filter "magisk_patched*.img" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $found) {
        Write-Host "Βάλε το magisk_patched-xxxxx.img (από το Download του κινητού) σε αυτόν τον φάκελο:" -ForegroundColor Yellow
        Write-Host "  $here"
        Finish 1
    }
    $img = $found.FullName
    $title = "ROOT με Magisk"
}
Write-Host "=== $title ===" -ForegroundColor Cyan
Write-Host "Αρχείο: $img"
Write-Host ""

# 2. Κινητό σε fastboot
$devices = FB @("devices")
if ($devices -notmatch "fastboot") {
    # Αν το κινητό είναι ανοιχτό με USB debugging, το στέλνουμε μόνοι μας σε fastboot.
    $adb = Join-Path $here "platform-tools\adb.exe"
    $adbDevices = ((& $adb devices 2>&1) | ForEach-Object { "$_" }) -join "`n"
    if ($adbDevices -match "`tdevice") {
        Write-Host "Το κινητό είναι ανοιχτό· το στέλνω σε Fastboot..." -ForegroundColor Cyan
        & $adb reboot bootloader 2>&1 | Out-Null
        for ($i = 0; $i -lt 30; $i++) {
            Start-Sleep -Seconds 2
            $devices = FB @("devices")
            if ($devices -match "fastboot") { break }
        }
    }
}
if ($devices -notmatch "fastboot") {
    Write-Host "Δεν βρέθηκε κινητό σε λειτουργία Fastboot." -ForegroundColor Yellow
    Write-Host " - Σβήσε το κινητό και κράτα Χαμήλωμα έντασης + Power μέχρι να δεις «FASTBOOT»"
    Write-Host " - Σύνδεσέ το με το καλό καλώδιο και τρέξε ξανά"
    Write-Host " - Αν το κινητό είναι σε fastboot αλλά δεν βρίσκεται, θέλει driver (Google USB Driver)"
    Finish 1
}

# 3. Έλεγχοι ασφαλείας
$product = FB @("getvar", "product")
if ($product -notmatch "product:\s*pine") {
    Write-Host "Η συσκευή δεν φαίνεται να είναι Redmi 7A (pine):" -ForegroundColor Red
    Write-Host $product
    Finish 1
}
Write-Host "Συσκευή: Redmi 7A (pine) ✔" -ForegroundColor Green

$info = FB @("oem", "device-info")
if ($info -match "Device unlocked:\s*false") {
    Write-Host "Ο bootloader είναι ΚΛΕΙΔΩΜΕΝΟΣ. Ξεκλείδωσέ τον πρώτα με το Mi Unlock Tool." -ForegroundColor Red
    Finish 1
} elseif ($info -match "Device unlocked:\s*true") {
    Write-Host "Bootloader: ξεκλείδωτος ✔" -ForegroundColor Green
} else {
    Write-Host "Δεν μπόρεσα να ελέγξω αν ο bootloader είναι ξεκλείδωτος." -ForegroundColor Yellow
}

Write-Host ""
$answer = Read-Host "Να φορτωθεί το αρχείο στο boot; (ν/ο)"
if ($answer -notmatch "^(ν|y)") { Write-Host "Ακυρώθηκε."; Finish 0 }

# 4. Φόρτωμα
$out = FB @("flash", "boot", $img)
Write-Host $out
# Το νέο fastboot δοκιμάζει το partition «super» που το Redmi 7A δεν έχει και τυπώνει
# ένα ακίνδυνο FAILED. Κρίνουμε μόνο από τη γραμμή εγγραφής του boot.
if ($out -notmatch "Writing 'boot'\s+OKAY") {
    Write-Host "Το φόρτωμα απέτυχε. Το κινητό δεν άλλαξε· στείλε φωτογραφία του μηνύματος." -ForegroundColor Red
    Finish 1
}
FB @("reboot") | Out-Null
Write-Host ""
if ($Restore) {
    Write-Host "Έγινε επαναφορά. Το κινητό ξεκινά χωρίς root." -ForegroundColor Green
} else {
    Write-Host "Έτοιμο! Το κινητό ξεκινά. Άνοιξε το Magisk: πρέπει να γράφει «Installed»." -ForegroundColor Green
    Write-Host "Αν κολλήσει σε επανεκκινήσεις: βάλε το boot.img εδώ, πήγαινε σε Fastboot και τρέξε restore-boot.bat"
}
Finish 0
