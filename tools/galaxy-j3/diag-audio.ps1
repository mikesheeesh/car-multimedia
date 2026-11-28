[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $here "diag-audio"

function Finish($code) {
    Write-Host ""
    Write-Host "Συμπίεσε και στείλε μου τον φάκελο: $out" -ForegroundColor Cyan
    Write-Host "(δεξί κλικ → Συμπίεση σε αρχείο ZIP)"
    Read-Host "Πάτα Enter για έξοδο"
    exit $code
}

$adb = Join-Path $here "platform-tools\adb.exe"
$redmiAdb = Join-Path $here "..\redmi7a\platform-tools\adb.exe"
if (-not (Test-Path $adb) -and (Test-Path $redmiAdb)) { $adb = (Resolve-Path $redmiAdb).Path }
if (-not (Test-Path $adb)) { Write-Host "Δεν βρέθηκε το adb. Τρέξε πρώτα το read-info.bat." -ForegroundColor Red; Finish 1 }

function Save($name, [string]$cmd) {
    $file = Join-Path $out $name
    ((& $adb shell $cmd 2>&1) | ForEach-Object { "$_" }) | Set-Content -Path $file -Encoding UTF8
    Write-Host "  $name"
}

Write-Host "=== Galaxy J3: διάγνωση ήχου / ViPER4Android (δεν αλλάζει τίποτα) ===" -ForegroundColor Cyan
& $adb start-server 2>$null | Out-Null
if (((& $adb devices 2>&1) -join "`n") -notmatch "`tdevice") {
    Write-Host "Δεν βρέθηκε κινητό. Σύνδεσέ το με «Εντοπισμό σφαλμάτων USB»." -ForegroundColor Yellow
    Finish 1
}
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory -Path $out | Out-Null

Write-Host ""
Write-Host "1. Κάνε ΕΠΑΝΕΚΚΙΝΗΣΗ στο κινητό τώρα. Μόλις ανοίξει και ξεκλειδώσεις," -ForegroundColor Yellow
Write-Host "   βάλε μουσική να παίζει (Spotify/YouTube) και άνοιξε το ViPER4Android" -ForegroundColor Yellow
Write-Host "   (αν ζητήσει driver: Άκυρο). Μετά πάτα Enter εδώ." -ForegroundColor Yellow
Read-Host
& $adb wait-for-device 2>$null | Out-Null

Write-Host "Συλλογή..." -ForegroundColor Cyan
Save "getenforce.txt" "getenforce"
Save "processes.txt" "ps -A | grep -iE 'audio|media|viper'"
Save "audio_effects_sec.xml" "cat /vendor/etc/audio_effects_sec.xml"
Save "vendor_audio_effects.xml" "cat /vendor/etc/audio_effects.xml"
Save "audio_effects_common.conf" "cat /vendor/etc/audio_effects_common.conf"
Save "system_audio_effects.conf" "cat /system/etc/audio_effects.conf"
Save "soundfx_libs.txt" "ls -lZ /vendor/lib/soundfx/ /system/lib/soundfx/ /vendor/lib/libstdc++.so 2>&1"
Save "audio_flinger.txt" "dumpsys media.audio_flinger"
Save "audio_effects_dump.txt" "dumpsys media.audio_policy | grep -iA40 -E 'effect'"
Save "viper_package.txt" "dumpsys package com.pittvandewitt.viperfx | grep -iE 'version|enabled|install'"
Save "props_audio.txt" "getprop | grep -iE 'audio|soundalive|effect|dolby'"

$log = Join-Path $out "logcat_all.txt"
((& $adb logcat -d -b all 2>&1) | ForEach-Object { "$_" }) | Set-Content -Path $log -Encoding UTF8
Write-Host "  logcat_all.txt"
$flt = Join-Path $out "logcat_filtered.txt"
Get-Content $log | Select-String -Pattern "v4a|viper|Effect|soundfx|avc:|audit|dlopen|libstdc" | ForEach-Object { $_.Line } | Set-Content -Path $flt -Encoding UTF8
Write-Host "  logcat_filtered.txt"

Write-Host ""
Write-Host "2. Δοκιμή root για το Shell: κοίτα το κινητό και πάτα «Παραχώρηση» αν βγει παράθυρο Magisk." -ForegroundColor Yellow
Save "su_test.txt" "su -c id"
Save "su_dmesg_avc.txt" "su -c 'dmesg | grep -iE \"avc|v4a\"'"

Write-Host ""
Write-Host "Τέλος. Τίποτα δεν άλλαξε στο κινητό." -ForegroundColor Green
Finish 0
