[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$adb = Join-Path $here "platform-tools\adb.exe"
$module = Join-Path $here "car-fastboot-v1.zip"
$log = Join-Path $here "fast-log.txt"
$PKG = "com.carmultimedia.app"

function Finish($code) {
    Stop-Transcript | Out-Null
    Write-Host ""
    Write-Host "Στείλε μου το αρχείο: $log" -ForegroundColor Cyan
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}
function A([string[]]$a) { return (((& $adb @a 2>&1) | ForEach-Object { "$_" }) -join "`n").Trim() }
function Su([string]$cmd) { return A @("shell", "su -c '$cmd'") }

function WaitBoot() {
    A @("wait-for-device") | Out-Null
    for ($i = 0; $i -lt 180; $i++) {
        if ((A @("shell", "getprop sys.boot_completed")) -eq "1") { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}
function HomeShown() {
    $r = A @("shell", "dumpsys activity activities | grep -E 'mResumedActivity|ResumedActivity'")
    return $r -match "$PKG/.HomeActivity"
}
function Awake() { return (A @("shell", "dumpsys power | grep mWakefulness=")) -match "Awake" }

function MeasureReboot($label) {
    Write-Host ""
    Write-Host "[$label] Επανεκκίνηση και μέτρηση..." -ForegroundColor Cyan
    $sw = [Diagnostics.Stopwatch]::StartNew()
    A @("reboot") | Out-Null
    Start-Sleep -Seconds 3
    if (-not (WaitBoot)) { Write-Host "  Δεν ολοκληρώθηκε η εκκίνηση σε 90''." -ForegroundColor Red; return }
    $boot = $sw.Elapsed.TotalSeconds
    $homeAt = $null
    for ($i = 0; $i -lt 120; $i++) {
        if (HomeShown) { $homeAt = $sw.Elapsed.TotalSeconds; break }
        Start-Sleep -Milliseconds 500
    }
    Write-Host ("  Εκκίνηση συστήματος:        {0,5:N1} δευτ." -f $boot)
    if ($homeAt) { Write-Host ("  Αρχική Car Multimedia:      {0,5:N1} δευτ." -f $homeAt) -ForegroundColor Green }
    else { Write-Host "  Η αρχική του Car Multimedia δεν εμφανίστηκε σε 60'' μετά την εκκίνηση." -ForegroundColor Yellow }
}

Start-Transcript -Path $log -Force | Out-Null
Write-Host "=== Redmi 7A: γρήγορο άναμμα: εγκατάσταση και δοκιμή ===" -ForegroundColor Cyan

# 0. Έλεγχοι
if (-not (Test-Path $adb)) { Write-Host "Δεν βρέθηκε το adb (τρέξε μία φορά το debloat.bat)." -ForegroundColor Red; Finish 1 }
& $adb start-server 2>$null | Out-Null
if ((A @("devices")) -notmatch "`tdevice") { Write-Host "Δεν βρέθηκε το Redmi. Σύνδεσέ το με «Εντοπισμό σφαλμάτων USB»." -ForegroundColor Yellow; Finish 1 }
if ((A @("shell", "getprop ro.product.device")) -ne "pine") { Write-Host "Η συσκευή δεν είναι Redmi 7A (pine)." -ForegroundColor Red; Finish 1 }
Write-Host "Αν το Magisk ρωτήσει για «Shell», πάτα «Παραχώρηση»." -ForegroundColor Yellow
if ((Su "id") -notmatch "uid=0") { Write-Host "Δεν δόθηκε root στο Shell (Magisk → Υπερχρήστης → Shell: ενεργό)." -ForegroundColor Red; Finish 1 }
if (-not (Test-Path $module)) { Write-Host "Λείπει το car-fastboot-v1.zip δίπλα στο script." -ForegroundColor Red; Finish 1 }

# APK: εδώ ή στις Λήψεις
$apk = @(Get-ChildItem -Path $here, (Join-Path $env:USERPROFILE "Downloads") -Filter "CarMultimedia-*.apk" -ErrorAction SilentlyContinue) |
    Sort-Object { [version]($_.BaseName -replace '^CarMultimedia-', '') } -Descending | Select-Object -First 1
if (-not $apk -or [version]($apk.BaseName -replace '^CarMultimedia-', '') -lt [version]"1.0.5") {
    Write-Host "Δεν βρέθηκε CarMultimedia-1.0.5.apk (ή νεότερο) στις Λήψεις ή εδώ." -ForegroundColor Red
    Write-Host "Κατέβασέ το από τα Releases του repo στον laptop και τρέξε ξανά."
    Finish 1
}
Write-Host "APK: $($apk.Name)"
$before = A @("shell", "dumpsys package $PKG | grep versionName")
Write-Host "Εγκατεστημένη έκδοση τώρα: $before"

# 1. Μέτρηση πριν
MeasureReboot "ΠΡΙΝ"

# 2. Εγκατάσταση APK (με root, παρακάμπτει τον περιορισμό του MIUI) και module
Write-Host ""
Write-Host "[Εγκατάσταση]" -ForegroundColor Cyan
A @("push", $apk.FullName, "/data/local/tmp/cm.apk") | Out-Null
$r = Su "pm install -r /data/local/tmp/cm.apk"
Write-Host "  APK: $r"
if ($r -notmatch "Success") { Write-Host "Η εγκατάσταση του APK απέτυχε." -ForegroundColor Red; Finish 1 }
A @("push", $module, "/data/local/tmp/car-fastboot-v1.zip") | Out-Null
$m = Su "magisk --install-module /data/local/tmp/car-fastboot-v1.zip"
Write-Host "  Module: $($m -split "`n" | Select-Object -Last 3)"
Su "rm -f /data/local/tmp/cm.apk /data/local/tmp/car-fastboot-v1.zip" | Out-Null
Write-Host ("  Νέα έκδοση: " + (A @("shell", "dumpsys package $PKG | grep versionName")))

# 3. Μέτρηση μετά
MeasureReboot "ΜΕΤΑ"
Write-Host ("  Animation εκκίνησης: " + $(if ((A @("shell", "getprop debug.sf.nobootanimation")) -eq "1") {"κλειστό ✔"} else {"ενεργό (το module δεν φορτώθηκε;)"}))

# 4. Δοκιμή ύπνου: προσομοίωση αποσύνδεσης ρεύματος
Write-Host ""
Write-Host "[Ύπνος] Προσομοίωση: κόβεται το ρεύμα..." -ForegroundColor Cyan
$wifiBefore = A @("shell", "settings get global wifi_on")
$btBefore = A @("shell", "settings get global bluetooth_on")
A @("shell", "dumpsys battery unplug") | Out-Null
$slept = $false
for ($i = 0; $i -lt 60; $i++) { Start-Sleep -Seconds 1; if (-not (Awake)) { $slept = $true; break } }
if ($slept) {
    Write-Host "  Μπήκε σε ύπνο ✔ (μετά από $i δευτ.)" -ForegroundColor Green
    Start-Sleep -Seconds 3
    Write-Host ("  Wi-Fi στον ύπνο: " + (A @("shell", "settings get global wifi_on")) + "  (πριν: $wifiBefore)")
    Write-Host ("  Bluetooth στον ύπνο: " + (A @("shell", "settings get global bluetooth_on")) + "  (πριν: $btBefore)")
} else {
    Write-Host "  Δεν μπήκε σε ύπνο σε 60 δευτ. (έλεγξε Ρυθμίσεις → Root → «Χρήση root» και «Πλήρης απενεργοποίηση»)." -ForegroundColor Yellow
}

Write-Host "[Ξύπνημα] Προσομοίωση: έρχεται ρεύμα..." -ForegroundColor Cyan
$sw = [Diagnostics.Stopwatch]::StartNew()
A @("shell", "dumpsys battery reset") | Out-Null
$wake = $null; $homeAt = $null
for ($i = 0; $i -lt 100; $i++) {
    if (-not $wake -and (Awake)) { $wake = $sw.Elapsed.TotalSeconds }
    if ($wake -and (HomeShown)) { $homeAt = $sw.Elapsed.TotalSeconds; break }
    Start-Sleep -Milliseconds 300
}
if ($wake) { Write-Host ("  Οθόνη αναμμένη σε:          {0,5:N1} δευτ." -f $wake) -ForegroundColor Green } else { Write-Host "  Η οθόνη δεν άναψε σε 30''." -ForegroundColor Red }
if ($homeAt) { Write-Host ("  Αρχική Car Multimedia σε:   {0,5:N1} δευτ." -f $homeAt) -ForegroundColor Green }
Start-Sleep -Seconds 5
Write-Host ("  Wi-Fi μετά: " + (A @("shell", "settings get global wifi_on")) + ", Bluetooth μετά: " + (A @("shell", "settings get global bluetooth_on")))
$rec = A @("shell", "dumpsys activity services $PKG/.DashcamService | grep -c ServiceRecord")
Write-Host "  Dashcam service: $(if ($rec -match '^[1-9]') {'τρέχει ✔'} else {'δεν τρέχει'})"

Write-Host ""
Write-Host "Τέλος." -ForegroundColor Green
Finish 0
