param([switch]$Restore)

[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$adb = Join-Path $here "platform-tools\adb.exe"
$log = Join-Path $here "removed.txt"

function Finish($code) {
    Write-Host ""
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}

# 1. Κατέβασμα adb (μία φορά)
if (-not (Test-Path $adb)) {
    Write-Host "Κατέβασμα του adb από την Google..."
    $zip = Join-Path $here "platform-tools.zip"
    try {
        Invoke-WebRequest "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -OutFile $zip -UseBasicParsing
        Expand-Archive $zip -DestinationPath $here -Force
        Remove-Item $zip
    } catch {
        Write-Host "Αποτυχία λήψης του adb: $_" -ForegroundColor Red
        Finish 1
    }
}

# 2. Έλεγχος σύνδεσης κινητού
$ErrorActionPreference = "Continue"
& $adb start-server 2>$null | Out-Null
$devices = (& $adb devices) | Where-Object { $_ -match "`tdevice$" }
if (-not $devices) {
    $unauth = (& $adb devices) | Where-Object { $_ -match "unauthorized" }
    if ($unauth) {
        Write-Host "Το κινητό ζητά έγκριση: ξεκλείδωσε την οθόνη και πάτα «Να επιτρέπεται» στο μήνυμα για τον εντοπισμό σφαλμάτων USB, μετά τρέξε ξανά το script." -ForegroundColor Yellow
    } else {
        Write-Host "Δεν βρέθηκε κινητό. Έλεγξε:" -ForegroundColor Yellow
        Write-Host " - Καλώδιο USB που μεταφέρει δεδομένα (όχι μόνο φόρτισης)"
        Write-Host " - Ενεργός «Εντοπισμός σφαλμάτων USB» στις Επιλογές προγραμματιστών"
        Write-Host " - Στο κινητό, στην ειδοποίηση USB, επίλεξε «Μεταφορά αρχείων»"
    }
    Finish 1
}
$model = (& $adb shell getprop ro.product.model).Trim()
$android = (& $adb shell getprop ro.build.version.release).Trim()
Write-Host "Βρέθηκε: $model (Android $android)" -ForegroundColor Green
Write-Host ""

# 3. Λίστα εφαρμογών
$packages = Get-Content (Join-Path $here "packages.txt") -Encoding UTF8 |
    ForEach-Object { ($_ -split "#")[0].Trim() } | Where-Object { $_ }

if ($Restore) {
    Write-Host "Επαναφορά εφαρμογών..." -ForegroundColor Cyan
    if (Test-Path $log) { $packages = Get-Content $log | Where-Object { $_ } }
    foreach ($p in $packages) {
        $r = (& $adb shell cmd package install-existing $p) -join " "
        Write-Host ("{0,-45} {1}" -f $p, $r)
    }
    Write-Host ""
    Write-Host "Η επαναφορά ολοκληρώθηκε." -ForegroundColor Green
    Finish 0
}

$installed = (& $adb shell pm list packages) | ForEach-Object { ($_ -replace "^package:", "").Trim() }
$toRemove = $packages | Where-Object { $installed -contains $_ }
Write-Host "Θα αφαιρεθούν $($toRemove.Count) εφαρμογές:" -ForegroundColor Cyan
$toRemove | ForEach-Object { Write-Host "  $_" }
Write-Host ""
$answer = Read-Host "Συνέχεια; (ν/ο)"
if ($answer -notmatch "^(ν|n|y|Ν|Y|N)") { Write-Host "Ακυρώθηκε."; Finish 0 }

$removed = @()
foreach ($p in $toRemove) {
    $r = ((& $adb shell pm uninstall -k --user 0 $p) -join " ").Trim()
    if ($r -match "Success") {
        $removed += $p
        Write-Host ("{0,-45} OK" -f $p) -ForegroundColor Green
    } else {
        Write-Host ("{0,-45} {1}" -f $p, $r) -ForegroundColor Yellow
    }
}
if ($removed.Count -gt 0) { Add-Content -Path $log -Value $removed }

# 4. Βελτιστοποιήσεις (αναστρέψιμες)
Write-Host ""
Write-Host "Βελτιστοποιήσεις..." -ForegroundColor Cyan
& $adb shell settings put global window_animation_scale 0.5
& $adb shell settings put global transition_animation_scale 0.5
& $adb shell settings put global animator_duration_scale 0.5
Write-Host "  Animations στο 0.5x (πιο γρήγορη αίσθηση)"
& $adb shell dumpsys deviceidle whitelist +com.carmultimedia.app 2>$null | Out-Null
Write-Host "  Car Multimedia εξαιρείται από το Doze (αν είναι εγκατεστημένο)"

Write-Host ""
Write-Host "Έτοιμο! Αφαιρέθηκαν $($removed.Count) εφαρμογές. Κάνε επανεκκίνηση στο κινητό." -ForegroundColor Green
Write-Host "Για επαναφορά: διπλό κλικ στο restore.bat"
Finish 0
