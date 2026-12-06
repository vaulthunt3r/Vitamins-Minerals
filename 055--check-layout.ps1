param([string]$Serial='emulator-5580')
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$build=Get-Content -LiteralPath "$project/build/last-build.json" -Raw | ConvertFrom-Json
$adb=Join-Path $build.sdk 'platform-tools/adb.exe'
function Adb-Run([string[]]$Arguments) {
    $result=& $adb -s $Serial @Arguments 2>&1
    if($LASTEXITCODE -ne 0){throw "ADB failed: $result"}
    return $result
}
if(!$Serial.StartsWith('emulator-') -or (Adb-Run @('emu','avd','name')) -notcontains 'Vitamins_API35') {
    throw 'Only the dedicated Vitamins_API35 emulator may be modified.'
}
$version=[IO.Path]::GetFileNameWithoutExtension($build.apk).Replace('vitamins-minerals-','')
$installed=Adb-Run @('shell','dumpsys','package','org.vitamins.guide')
if(($installed -join "`n") -notmatch ('versionName='+[regex]::Escape($version)+'\s')) {throw 'Install and check the current app with check-device.ps1 first.'}
$runId='layout-'+[Guid]::NewGuid().ToString('N').Substring(0,12)
$report=Join-Path $project "artifacts/android-$version/$runId"
New-Item -ItemType Directory -Force -Path "$report/screenshots" | Out-Null
$report | Set-Content -LiteralPath "$project/build/last-layout-report.txt" -Encoding utf8
$originalFont="$(Adb-Run @('shell','settings','get','system','font_scale'))".Trim()
@{version=$version;runId=$runId;serial=$Serial;fontScale=1.5;originalFontScale=$originalFont;
  apkSha256=(Get-FileHash -LiteralPath $build.apk -Algorithm SHA256).Hash.ToLowerInvariant();
  testApkSha256=(Get-FileHash -LiteralPath "$project/artifacts/vitamins-minerals-tests.apk" -Algorithm SHA256).Hash.ToLowerInvariant()
} | ConvertTo-Json | Set-Content -LiteralPath "$report/run.json" -Encoding utf8
Adb-Run @('install','-r',"$project/artifacts/vitamins-minerals-tests.apk")
try {
    Adb-Run @('shell','am','force-stop','org.vitamins.guide')
    Adb-Run @('shell','settings','put','system','font_scale','1.5')
    & $adb -s $Serial shell am instrument -w -e mode layout -e runId $runId org.vitamins.guide.tests/ru.vitamins.guide.GuideInstrumentation 2>&1 |
        Tee-Object -FilePath "$report/layout-checks.txt"
    if($LASTEXITCODE -ne 0){throw 'Layout instrumentation command failed.'}
    $result=Get-Content -LiteralPath "$report/layout-checks.txt" -Raw
    if($result -notmatch 'PASS:' -or $result -match 'FAIL:'){throw 'Large-text layout checks failed.'}
} finally {
    if($originalFont -eq 'null'){Adb-Run @('shell','settings','delete','system','font_scale')}
    else {Adb-Run @('shell','settings','put','system','font_scale',$originalFont)}
    Adb-Run @('shell','am','force-stop','org.vitamins.guide')
    & $adb -s $Serial pull "/sdcard/Android/data/org.vitamins.guide/files/checks/$runId/." "$report/screenshots" 2>&1 | Write-Output
    Write-Output "Layout report: $report"
}
