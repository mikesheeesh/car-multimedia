[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$adb = Join-Path $here "platform-tools\adb.exe"
$orig = Join-Path $here "freeform-original.txt"
$log = Join-Path $here "freeform-log.txt"

$MAPS = "com.google.android.apps.maps"
$SPOTIFY = "com.spotify.music"
# Οριζόντια οθόνη Redmi 7A: 1440 x 720. Αριστερή στήλη της εφαρμογής: 300 px.
$COL = 300; $W = 1440; $H = 720; $MID = 870

function Finish($code) {
    Stop-Transcript | Out-Null
    Write-Host ""
    Write-Host "Στείλε το freeform-log.txt και τα freeform-*.png από τον φάκελο:" -ForegroundColor Cyan
    Write-Host "  $here"
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}
function A([string[]]$a) { return (((& $adb @a 2>&1) | ForEach-Object { "$_" }) -join "`n").Trim() }
function Shot($name) {
    Start-Sleep -Seconds 3
    A @("shell", "screencap -p /sdcard/$name.png") | Out-Null
    A @("pull", "/sdcard/$name.png", (Join-Path $here "$name.png")) | Out-Null
    A @("shell", "rm /sdcard/$name.png") | Out-Null
    Write-Host "  screenshot: $name.png"
}
function Activity($pkg) {
    $r = A @("shell", "cmd package resolve-activity --brief -c android.intent.category.LAUNCHER $pkg")
    return ($r -split "`n" | Where-Object { $_ -match "^$([regex]::Escape($pkg))/" } | Select-Object -Last 1)
}
function TaskId($pkg) {
    $list = A @("shell", "am stack list")
    $m = [regex]::Matches($list, "taskId=(\d+):\s*$([regex]::Escape($pkg))/")
    if ($m.Count -gt 0) { return $m[$m.Count - 1].Groups[1].Value }
    return $null
}

Start-Transcript -Path $log -Force | Out-Null
Write-Host "=== Δοκιμή παραθύρων (freeform): Βήμα 1 ===" -ForegroundColor Cyan

if (-not (Test-Path $adb)) {
    Write-Host "Δεν βρέθηκε το adb. Τρέξε μία φορά το debloat.bat (ή απάντησε «ο» στη λίστα) για να κατέβει." -ForegroundColor Red
    Finish 1
}
if ((A @("devices")) -notmatch "`tdevice") {
    Write-Host "Δεν βρέθηκε κινητό. Άνοιξέ το, με «Εντοπισμό σφαλμάτων USB», και σύνδεσέ το." -ForegroundColor Yellow
    Finish 1
}

# 1. Αναγνώσεις
Write-Host ""
Write-Host "[1] Στοιχεία συσκευής" -ForegroundColor Cyan
Write-Host ("  MIUI:     " + (A @("shell", "getprop ro.miui.ui.version.name")))
Write-Host ("  Build:    " + (A @("shell", "getprop ro.build.version.incremental")))
Write-Host ("  Android:  " + (A @("shell", "getprop ro.build.version.release")))
Write-Host ("  Μέγεθος:  " + (A @("shell", "wm size")))
Write-Host ("  Density:  " + (A @("shell", "wm density")))
Write-Host ("  RAM:      " + (A @("shell", "grep MemTotal /proc/meminfo")))
$pkgs = A @("shell", "pm list packages")
$hasMaps = $pkgs -match "package:$([regex]::Escape($MAPS))(\s|$)"
$hasSpotify = $pkgs -match "package:$([regex]::Escape($SPOTIFY))(\s|$)"
Write-Host "  Google Maps: $(if ($hasMaps) {'ναι'} else {'ΟΧΙ'})"
Write-Host "  Spotify:     $(if ($hasSpotify) {'ναι'} else {'ΟΧΙ'})"
if (-not $hasMaps -or -not $hasSpotify) {
    Write-Host "Εγκατέστησε και συνδέσου στο Google Maps και στο Spotify και τρέξε ξανά." -ForegroundColor Yellow
    Finish 1
}

# 2. Αρχικές τιμές (γράφονται μόνο την πρώτη φορά, για να μη χαθούν)
$keys = @(
    @("global", "enable_freeform_support"),
    @("global", "force_resizable_activities"),
    @("system", "accelerometer_rotation"),
    @("system", "user_rotation")
)
Write-Host ""
Write-Host "[2] Τρέχουσες ρυθμίσεις" -ForegroundColor Cyan
$current = @{}
foreach ($k in $keys) {
    $v = A @("shell", "settings get $($k[0]) $($k[1])")
    $current["$($k[0]) $($k[1])"] = $v
    Write-Host "  $($k[0]) $($k[1]) = $v"
}
if (-not (Test-Path $orig)) {
    $current.GetEnumerator() | ForEach-Object { "$($_.Key)=$($_.Value)" } | Set-Content -Path $orig -Encoding UTF8
    Write-Host "  Οι αρχικές τιμές αποθηκεύτηκαν στο freeform-original.txt (για το undo-freeform.bat)." -ForegroundColor Green
} else {
    Write-Host "  Υπάρχει ήδη freeform-original.txt από προηγούμενη εκτέλεση: δεν αλλάζει."
}

# 3. Ενεργοποίηση freeform + επανεκκίνηση (μόνο αν χρειάζεται)
$needReboot = ($current["global enable_freeform_support"] -ne "1") -or ($current["global force_resizable_activities"] -ne "1")
if ($needReboot) {
    Write-Host ""
    Write-Host "[3] Ενεργοποίηση παραθύρων και επανεκκίνηση" -ForegroundColor Cyan
    A @("shell", "settings put global enable_freeform_support 1") | Out-Null
    A @("shell", "settings put global force_resizable_activities 1") | Out-Null
    A @("reboot") | Out-Null
    Write-Host "  Περιμένω να ανοίξει το κινητό (έως 3 λεπτά)..."
    A @("wait-for-device") | Out-Null
    $ok = $false
    for ($i = 0; $i -lt 90; $i++) {
        if ((A @("shell", "getprop sys.boot_completed")) -eq "1") { $ok = $true; break }
        Start-Sleep -Seconds 2
    }
    if (-not $ok) {
        Write-Host "Το κινητό δεν ολοκλήρωσε την εκκίνηση. Αν κόλλησε, τρέξε το undo-freeform.bat μόλις ανοίξει." -ForegroundColor Red
        Finish 1
    }
    Start-Sleep -Seconds 15
} else {
    Write-Host ""
    Write-Host "[3] Τα παράθυρα είναι ήδη ενεργά: χωρίς επανεκκίνηση." -ForegroundColor Cyan
}
Write-Host ""
Read-Host "Ξεκλείδωσε το κινητό (να φαίνεται η αρχική οθόνη) και πάτα Enter"

# 4. Οριζόντια οθόνη + Car Multimedia από κάτω
Write-Host ""
Write-Host "[4] Οριζόντια οθόνη και Car Multimedia στο φόντο" -ForegroundColor Cyan
A @("shell", "settings put system accelerometer_rotation 0") | Out-Null
A @("shell", "settings put system user_rotation 1") | Out-Null
Write-Host ("  " + (A @("shell", "am start -W -n com.carmultimedia.app/.HomeActivity")).Split("`n")[0])
Shot "freeform-0-home"

# 5. Εφαρμογές σε παράθυρα
$mapsAct = Activity $MAPS
$spotAct = Activity $SPOTIFY
Write-Host ""
Write-Host "[5] Activities" -ForegroundColor Cyan
Write-Host "  Maps:    $mapsAct"
Write-Host "  Spotify: $spotAct"
if (-not $mapsAct -or -not $spotAct) {
    Write-Host "Δεν βρέθηκε activity εκκίνησης. Το log είναι αρκετό για να δούμε γιατί." -ForegroundColor Yellow
    Finish 1
}

Write-Host ""
Write-Host "[6] Μόνο Maps σε παράθυρο δεξιά" -ForegroundColor Cyan
Write-Host ("  " + (A @("shell", "am start -W --windowingMode 5 -n $mapsAct")) -replace "`n", "`n  ")
Start-Sleep -Seconds 5
$mapsTask = TaskId $MAPS
Write-Host "  taskId Maps: $mapsTask"
if ($mapsTask) { Write-Host ("  " + (A @("shell", "am task resize $mapsTask $COL 0 $W $H"))) }
Shot "freeform-1-maps"

Write-Host ""
Write-Host "[7] Maps + Spotify δίπλα-δίπλα" -ForegroundColor Cyan
Write-Host ("  " + (A @("shell", "am start -W --windowingMode 5 -n $spotAct")) -replace "`n", "`n  ")
Start-Sleep -Seconds 5
$spotTask = TaskId $SPOTIFY
Write-Host "  taskId Spotify: $spotTask"
if ($mapsTask) { Write-Host ("  " + (A @("shell", "am task resize $mapsTask $COL 0 $MID $H"))) }
if ($spotTask) { Write-Host ("  " + (A @("shell", "am task resize $spotTask $MID 0 $W $H"))) }
Shot "freeform-2-both"

Write-Host ""
Write-Host "[8] Κατάσταση παραθύρων και μνήμης" -ForegroundColor Cyan
Write-Host (A @("shell", "am stack list"))
Write-Host (A @("shell", "grep -E 'MemFree|MemAvailable' /proc/meminfo"))

Write-Host ""
Write-Host "=== Τέλος δοκιμής ===" -ForegroundColor Green
Write-Host "Δοκίμασε τώρα με το χέρι και γράψε μου:"
Write-Host "  - Δουλεύουν και τα δύο (χάρτης κινείται, μουσική παίζει);"
Write-Host "  - Αν πατήσεις την αριστερή στήλη του Car Multimedia, κρύβονται τα παράθυρα;"
Write-Host "  - Πόσο ενοχλεί η μπάρα τίτλου των παραθύρων;"
Write-Host "Για επαναφορά όλων: undo-freeform.bat"
Finish 0
