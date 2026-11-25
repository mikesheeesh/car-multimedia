[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$adb = Join-Path $here "platform-tools\adb.exe"
$out = Join-Path $here "magisk_patched-bootoncharge.img"

function Finish($code) {
    Write-Host ""
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}

function Run([string[]]$a) { return ((& $adb @a 2>&1) | ForEach-Object { "$_" }) -join "`n" }

Write-Host "=== Αυτόματο άναμμα με το ρεύμα ===" -ForegroundColor Cyan
Write-Host "Όταν το κινητό είναι σβηστό και έρθει ρεύμα, θα ανοίγει κανονικά αντί να δείχνει μόνο τη φόρτιση."
Write-Host ""

if (-not (Test-Path $adb)) {
    Write-Host "Δεν βρέθηκε το adb. Τρέξε πρώτα μία φορά το debloat.bat." -ForegroundColor Red
    Finish 1
}
if ((Run @("devices")) -notmatch "`tdevice") {
    Write-Host "Δεν βρέθηκε κινητό. Άνοιξέ το κανονικά, με «Εντοπισμό σφαλμάτων USB», και σύνδεσέ το." -ForegroundColor Yellow
    Finish 1
}

# Ο κανόνας: σε εκκίνηση για φόρτιση (charger mode) κάνε κανονική επανεκκίνηση.
$rc = "on charger`n    setprop sys.powerctl reboot`n"
$sh = @'
W=/data/local/tmp/boc
rm -rf $W; mkdir -p $W; cd $W || exit 1
MB=/data/adb/magisk/magiskboot
[ -x $MB ] || { echo "ERR_NO_MAGISK"; exit 1; }
BOOT=/dev/block/bootdevice/by-name/boot
[ -e $BOOT ] || BOOT=/dev/block/by-name/boot
[ -e $BOOT ] || { echo "ERR_NO_BOOT"; exit 1; }
dd if=$BOOT of=boot.img bs=1048576 2>/dev/null || { echo "ERR_DUMP"; exit 1; }
$MB unpack boot.img >/dev/null 2>&1 || { echo "ERR_UNPACK"; exit 1; }
$MB cpio ramdisk.cpio "exists .backup/.magisk" || { echo "ERR_NOT_MAGISK_BOOT"; exit 1; }
$MB cpio ramdisk.cpio "mkdir 750 overlay.d" "add 644 overlay.d/bootoncharge.rc /data/local/tmp/bootoncharge.rc" || { echo "ERR_CPIO"; exit 1; }
$MB repack boot.img new-boot.img >/dev/null 2>&1 || { echo "ERR_REPACK"; exit 1; }
cp new-boot.img /data/local/tmp/magisk_patched-bootoncharge.img
chmod 644 /data/local/tmp/magisk_patched-bootoncharge.img
rm -rf $W
echo "BOC_OK"
'@

$tmp = Join-Path $env:TEMP "boc"
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
# Αρχεία με τέλη γραμμής Unix (LF), αλλιώς το Android δεν τα διαβάζει σωστά.
[IO.File]::WriteAllText((Join-Path $tmp "bootoncharge.rc"), $rc)
[IO.File]::WriteAllText((Join-Path $tmp "boc.sh"), ($sh -replace "`r`n", "`n"))
Run @("push", (Join-Path $tmp "bootoncharge.rc"), "/data/local/tmp/bootoncharge.rc") | Out-Null
Run @("push", (Join-Path $tmp "boc.sh"), "/data/local/tmp/boc.sh") | Out-Null

Write-Host "Ετοιμάζω το νέο boot στο κινητό..." -ForegroundColor Cyan
Write-Host "ΚΟΙΤΑ ΤΟ ΚΙΝΗΤΟ: αν το Magisk ρωτήσει για «Shell», πάτα «Παραχώρηση / Grant»." -ForegroundColor Yellow
$result = Run @("shell", "su -c 'sh /data/local/tmp/boc.sh'")
Write-Host $result
if ($result -notmatch "BOC_OK") {
    if ($result -match "ERR_NO_MAGISK|not found|permission denied|Permission denied") {
        Write-Host "Δεν δόθηκε root στο Shell ή δεν είναι εγκατεστημένο το Magisk." -ForegroundColor Red
    } elseif ($result -match "ERR_NOT_MAGISK_BOOT") {
        Write-Host "Το τρέχον boot δεν έχει Magisk. Κάνε πρώτα root με το root.bat." -ForegroundColor Red
    } else {
        Write-Host "Κάτι απέτυχε. Το κινητό ΔΕΝ άλλαξε. Στείλε φωτογραφία." -ForegroundColor Red
    }
    Finish 1
}

if (Test-Path $out) { Remove-Item $out }
Run @("pull", "/data/local/tmp/magisk_patched-bootoncharge.img", $out) | Out-Null
Run @("shell", "rm -f /data/local/tmp/magisk_patched-bootoncharge.img /data/local/tmp/boc.sh /data/local/tmp/bootoncharge.rc") | Out-Null
if (-not (Test-Path $out) -or (Get-Item $out).Length -lt 1MB) {
    Write-Host "Δεν μεταφέρθηκε το αρχείο στον υπολογιστή." -ForegroundColor Red
    Finish 1
}
Write-Host "Το νέο boot είναι έτοιμο: $out" -ForegroundColor Green
Write-Host ""
Write-Host "Τώρα θα φορτωθεί με το root.bat (το κινητό θα μπει μόνο του σε Fastboot)." -ForegroundColor Cyan
& (Join-Path $here "root.ps1")
