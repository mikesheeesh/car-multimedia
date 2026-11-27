[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $here "j3-info.txt"

function Finish($code) {
    Stop-Transcript | Out-Null
    Write-Host ""
    Write-Host "Στείλε μου το αρχείο: $out" -ForegroundColor Cyan
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}

# adb: από τον φάκελο του Redmi αν υπάρχει, αλλιώς κατέβασμα εδώ.
$adb = Join-Path $here "platform-tools\adb.exe"
$redmiAdb = Join-Path $here "..\redmi7a\platform-tools\adb.exe"
if (-not (Test-Path $adb) -and (Test-Path $redmiAdb)) { $adb = (Resolve-Path $redmiAdb).Path }

Start-Transcript -Path $out -Force | Out-Null
Write-Host "=== Galaxy J3: ανάγνωση στοιχείων (δεν αλλάζει τίποτα) ===" -ForegroundColor Cyan

if (-not (Test-Path $adb)) {
    Write-Host "Κατέβασμα του adb από την Google..."
    $zip = Join-Path $here "platform-tools.zip"
    try {
        Invoke-WebRequest "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -OutFile $zip -UseBasicParsing
        Expand-Archive $zip -DestinationPath $here -Force
        Remove-Item $zip
        $adb = Join-Path $here "platform-tools\adb.exe"
    } catch {
        Write-Host "Αποτυχία λήψης του adb: $_" -ForegroundColor Red
        Finish 1
    }
}

function A([string[]]$a) { return (((& $adb @a 2>&1) | ForEach-Object { "$_" }) -join "`n").Trim() }
function P($label, $prop) { Write-Host ("  {0,-28} {1}" -f $label, (A @("shell", "getprop $prop"))) }

& $adb start-server 2>$null | Out-Null
$devices = A @("devices")
if ($devices -notmatch "`tdevice") {
    if ($devices -match "unauthorized") {
        Write-Host "Στο κινητό πάτα «Να επιτρέπεται» στο μήνυμα για τον εντοπισμό σφαλμάτων USB και τρέξε ξανά." -ForegroundColor Yellow
    } else {
        Write-Host "Δεν βρέθηκε κινητό. Έλεγξε:" -ForegroundColor Yellow
        Write-Host " - Επιλογές προγραμματιστή → «Εντοπισμός σφαλμάτων USB»: ενεργό"
        Write-Host " - Καλώδιο δεδομένων (όχι μόνο φόρτισης)"
        Write-Host " - Αν τα Windows δεν το αναγνωρίζουν: Samsung USB Driver (developer.samsung.com → Android USB Driver)"
    }
    Finish 1
}

Write-Host ""
Write-Host "[Συσκευή]" -ForegroundColor Cyan
P "Μοντέλο" "ro.product.model"
P "Κωδική ονομασία" "ro.product.device"
P "Android" "ro.build.version.release"
P "Επίπεδο ασφαλείας" "ro.build.version.security_patch"
P "Αρχιτεκτονική" "ro.product.cpu.abi"

Write-Host ""
Write-Host "[Firmware: για το σωστό κατέβασμα]" -ForegroundColor Cyan
P "AP (PDA)" "ro.build.PDA"
P "Build" "ro.build.display.id"
P "Bootloader (BL)" "ro.boot.bootloader"
P "Baseband (CP)" "gsm.version.baseband"
P "CSC (sales code)" "ro.csc.sales_code"
P "CSC (omc)" "persist.omc.sales_code"
P "CSC (boot)" "ro.boot.sales_code"
P "Χώρα CSC" "ro.csc.country_code"

Write-Host ""
Write-Host "[Κλειδώματα]" -ForegroundColor Cyan
P "Ξεκλείδωμα OEM επιτρέπεται" "sys.oem_unlock_allowed"
P "Bootloader κλειδωμένος" "ro.boot.flash.locked"
P "Verified boot" "ro.boot.verifiedbootstate"
P "Knox warranty bit" "ro.boot.warranty_bit"
P "RMM / KG" "ro.boot.rmm_state"
P "KG state" "ro.boot.kg"

Write-Host ""
Write-Host "[Λογαριασμοί (μόνο τύπος, όχι email)]" -ForegroundColor Cyan
$acc = A @("shell", "dumpsys account")
$google = ([regex]::Matches($acc, "type=com\.google\b")).Count
$samsung = ([regex]::Matches($acc, "type=com\.osp\.app\.signin")).Count
Write-Host "  Google:   $(if ($google -gt 0) {'ΝΑΙ, αφαίρεσέ τον πριν το ξεκλείδωμα'} else {'όχι'})"
Write-Host "  Samsung:  $(if ($samsung -gt 0) {'ΝΑΙ, αφαίρεσέ τον πριν το ξεκλείδωμα'} else {'όχι'})"

Write-Host ""
Write-Host "[Χώρος και μνήμη]" -ForegroundColor Cyan
Write-Host (A @("shell", "df -h /data"))
Write-Host (A @("shell", "grep MemTotal /proc/meminfo"))

Write-Host ""
Write-Host "Τέλος. Τίποτα δεν άλλαξε στο κινητό." -ForegroundColor Green
Finish 0
