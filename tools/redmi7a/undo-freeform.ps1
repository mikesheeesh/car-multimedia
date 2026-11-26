[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$adb = Join-Path $here "platform-tools\adb.exe"
$orig = Join-Path $here "freeform-original.txt"

function Finish($code) { Write-Host ""; Read-Host "Πάτα Enter για έξοδο"; exit $code }
function A([string[]]$a) { return (((& $adb @a 2>&1) | ForEach-Object { "$_" }) -join "`n").Trim() }

Write-Host "=== Αναίρεση δοκιμής παραθύρων ===" -ForegroundColor Cyan
if (-not (Test-Path $orig)) {
    Write-Host "Δεν βρέθηκε το freeform-original.txt: δεν έχει τρέξει η δοκιμή, δεν υπάρχει κάτι να αναιρεθεί." -ForegroundColor Yellow
    Finish 1
}
if ((A @("devices")) -notmatch "`tdevice") {
    Write-Host "Δεν βρέθηκε κινητό. Άνοιξέ το, με «Εντοπισμό σφαλμάτων USB», και σύνδεσέ το." -ForegroundColor Yellow
    Finish 1
}
foreach ($line in Get-Content $orig -Encoding UTF8) {
    if ($line -notmatch "^(global|system) (\S+)=(.*)$") { continue }
    $ns = $Matches[1]; $key = $Matches[2]; $val = $Matches[3].Trim()
    if ($val -eq "null" -or $val -eq "") {
        A @("shell", "settings delete $ns $key") | Out-Null
        Write-Host "  $ns $key -> διαγραφή (ήταν κενό)"
    } else {
        A @("shell", "settings put $ns $key $val") | Out-Null
        Write-Host "  $ns $key -> $val"
    }
}
Remove-Item $orig
Write-Host "Επανεκκίνηση του κινητού..." -ForegroundColor Cyan
A @("reboot") | Out-Null
Write-Host "Έτοιμο. Το κινητό γυρίζει όπως ήταν πριν τη δοκιμή." -ForegroundColor Green
Finish 0
