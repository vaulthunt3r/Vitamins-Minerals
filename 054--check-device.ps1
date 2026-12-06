param([string]$Serial = 'emulator-5580', [string]$Adb, [ValidateSet('full','food')][string]$Mode='full')
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$build = Get-Content -LiteralPath "$project/build/last-build.json" -Raw | ConvertFrom-Json
if (!$Adb) { $Adb = Join-Path $build.sdk 'platform-tools/adb.exe' }
if (!$Serial.StartsWith('emulator-')) { throw 'These checks change device settings. Use a dedicated emulator.' }
function Adb-Run([string[]]$Arguments) {
    $result = & $Adb -s $Serial @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $result" }
    return $result
}
$avd = Adb-Run @('emu', 'avd', 'name')
if ($avd -notcontains 'Vitamins_API35') { throw 'Only the dedicated Vitamins_API35 emulator may be modified.' }
$boot = Adb-Run @('shell', 'getprop', 'sys.boot_completed')
if ("$boot".Trim() -ne '1') { throw 'Emulator has not finished booting yet.' }
$windows=Adb-Run @('shell','dumpsys','window')
if(($windows -join "`n") -match 'mCurrentFocus=.*Application Not Responding') {throw 'Resolve emulator ANR before running UI checks.'}
$version = [IO.Path]::GetFileNameWithoutExtension($build.apk).Replace('vitamins-minerals-', '')
$runId = 'run-' + [Guid]::NewGuid().ToString('N').Substring(0, 12)
$report = Join-Path $project "artifacts/android-$version/$runId"
New-Item -ItemType Directory -Force -Path "$report/screenshots" | Out-Null
$report | Set-Content -LiteralPath "$project/build/last-native-report.txt" -Encoding utf8
$before = Adb-Run @('shell', 'dumpsys', 'package', 'org.vitamins.guide')
$before | Set-Content -LiteralPath "$report/package-before.txt" -Encoding utf8
@{ version=$version;runId=$runId;serial=$Serial;apk=$build.apk;mode=$Mode;
   apkSha256=(Get-FileHash -LiteralPath $build.apk -Algorithm SHA256).Hash.ToLowerInvariant();
   testApkSha256=(Get-FileHash -LiteralPath "$project/artifacts/vitamins-minerals-tests.apk" -Algorithm SHA256).Hash.ToLowerInvariant()
} | ConvertTo-Json | Set-Content -LiteralPath "$report/run.json" -Encoding utf8
Adb-Run @('shell', 'settings', 'put', 'global', 'window_animation_scale', '0')
Adb-Run @('shell', 'settings', 'put', 'global', 'transition_animation_scale', '0')
Adb-Run @('shell', 'settings', 'put', 'global', 'animator_duration_scale', '0')
Adb-Run @('shell', 'input', 'keyevent', '82')
# Start offline before installing: first launch must work with no downloads.
Adb-Run @('shell', 'cmd', 'connectivity', 'airplane-mode', 'enable')
Adb-Run @('shell', 'svc', 'wifi', 'disable')
Adb-Run @('shell', 'svc', 'data', 'disable')
Adb-Run @('install', '-r', $build.apk)
Adb-Run @('install', '-r', "$project/artifacts/vitamins-minerals-tests.apk")
try {
    & $Adb -s $Serial shell am instrument -w -e mode $Mode -e runId $runId org.vitamins.guide.tests/ru.vitamins.guide.GuideInstrumentation 2>&1 |
        Tee-Object -FilePath "$report/native-checks.txt"
    if ($LASTEXITCODE -ne 0) { throw 'Native instrumentation command failed.' }
    $mainResult = Get-Content -LiteralPath "$report/native-checks.txt" -Raw
    if ($mainResult -notmatch 'PASS:' -or $mainResult -match 'FAIL:') { throw 'Native UI checks failed.' }
    Adb-Run @('shell', 'am', 'force-stop', 'org.vitamins.guide')
    # Reinstallation must preserve the app's saved query, group and region.
    Adb-Run @('install', '-r', $build.apk)
    $persistMode=if($Mode -eq 'full'){'persist'}else{'foodpersist'}
    & $Adb -s $Serial shell am instrument -w -e mode $persistMode -e runId $runId org.vitamins.guide.tests/ru.vitamins.guide.GuideInstrumentation 2>&1 |
        Tee-Object -FilePath "$report/persistence-checks.txt"
    if ($LASTEXITCODE -ne 0) { throw 'Persistence instrumentation command failed.' }
    $persistResult = Get-Content -LiteralPath "$report/persistence-checks.txt" -Raw
    if ($persistResult -notmatch 'PASS:' -or $persistResult -match 'FAIL:') { throw 'Persistence checks failed.' }
} finally {
    & $Adb -s $Serial pull "/sdcard/Android/data/org.vitamins.guide/files/checks/$runId/." "$report/screenshots" 2>&1 | Write-Output
    Adb-Run @('shell', 'dumpsys', 'package', 'org.vitamins.guide') | Set-Content -LiteralPath "$report/package-after.txt" -Encoding utf8
    Adb-Run @('shell', 'cmd', 'connectivity', 'airplane-mode') | Set-Content -LiteralPath "$report/airplane-mode.txt" -Encoding utf8
    Write-Output "Native report: $report"
}
