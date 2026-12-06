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
if(!$Serial.StartsWith('emulator-') -or (Adb-Run @('emu','avd','name')) -notcontains 'Vitamins_API35'){throw 'Use the dedicated Vitamins_API35 emulator.'}
$runId='public-'+[Guid]::NewGuid().ToString('N').Substring(0,12)
$report=Join-Path $project "artifacts/android-0.24.1/$runId"
New-Item -ItemType Directory -Force -Path $report | Out-Null
$report | Set-Content -LiteralPath "$project/build/last-public-report.txt"
$originalFont="$(Adb-Run @('shell','settings','get','system','font_scale'))".Trim()
$testedHash=(Get-FileHash -LiteralPath $build.apk).Hash
Adb-Run @('shell','cmd','connectivity','airplane-mode','enable')
Adb-Run @('shell','svc','wifi','disable')
Adb-Run @('shell','svc','data','disable')
Adb-Run @('shell','settings','put','global','window_animation_scale','0')
Adb-Run @('shell','settings','put','global','transition_animation_scale','0')
Adb-Run @('shell','settings','put','global','animator_duration_scale','0')
Adb-Run @('shell','input','keyevent','82')
Adb-Run @('install','-r',$build.apk)
Adb-Run @('install','-r',"$project/artifacts/vitamins-minerals-tests.apk")
try {
    foreach($mode in @('public','publicpersist','publiclarge')) {
        $font=if($mode -eq 'publiclarge'){'1.5'}else{'1.0'}
        Adb-Run @('shell','am','force-stop','org.vitamins.guide')
        Adb-Run @('shell','settings','put','system','font_scale',$font)
        & $adb -s $Serial shell am instrument -w -e mode $mode -e runId "$runId-$mode" org.vitamins.guide.tests/ru.vitamins.guide.GuideInstrumentation 2>&1 | Tee-Object -FilePath "$report/$mode.txt"
        if($LASTEXITCODE -ne 0){throw 'Instrumentation command failed.'}
        $result=Get-Content -LiteralPath "$report/$mode.txt" -Raw
        Adb-Run @('pull',"/sdcard/Android/data/org.vitamins.guide/files/checks/$runId-$mode",$report)
        if($result -notmatch 'PASS:' -or $result -match 'FAIL:'){throw "Public checks failed: $mode"}
    }
    if((Get-FileHash -LiteralPath $build.apk).Hash -ne $testedHash){throw 'APK changed during the run; repeat checks on one immutable build.'}
    @{apkSha256=$testedHash;version='0.24.1';modes=@('public','publicpersist','publiclarge');offline=$true} | ConvertTo-Json | Set-Content -LiteralPath "$report/result.json"
} finally {
    if($originalFont -eq 'null'){Adb-Run @('shell','settings','delete','system','font_scale')}
    else{Adb-Run @('shell','settings','put','system','font_scale',$originalFont)}
    Write-Output "Public report: $report"
}
