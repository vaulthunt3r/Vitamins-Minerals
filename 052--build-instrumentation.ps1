param()
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$build=Get-Content -LiteralPath "$project/build/last-build.json" -Raw | ConvertFrom-Json
$output=Join-Path $project ('build/native-tests-'+[Guid]::NewGuid().ToString('N').Substring(0,12))
$jdk=$build.jdk
$androidJar=Join-Path $build.sdk 'platforms/android-35/android.jar'
$buildTools=Join-Path $build.sdk 'build-tools/35.0.0'
$env:JAVA_HOME=$jdk
$env:PATH="$jdk/bin;$env:PATH"
function Run-Tool([string]$Executable,[string[]]$Arguments) {
    & $Executable @Arguments
    if($LASTEXITCODE -ne 0){throw "Failed: $Executable"}
}
New-Item -ItemType Directory -Force -Path "$output/classes","$output/dex" | Out-Null
Run-Tool "$jdk/bin/javac.exe" @('--release','8','-encoding','UTF-8','-classpath',"$androidJar;$($build.output)/classes",'-d',"$output/classes","$project/tests/GuideInstrumentation.java")
Run-Tool "$jdk/bin/jar.exe" @('cf',"$output/tests.jar",'-C',"$output/classes",'.')
Run-Tool "$buildTools/d8.bat" @('--min-api','26','--lib',$androidJar,'--classpath',"$($build.output)/classes.jar",'--output',"$output/dex","$output/tests.jar")
Run-Tool "$buildTools/aapt2.exe" @('link','-o',"$output/unsigned.apk",'-I',$androidJar,'--manifest',"$project/tests/AndroidManifest.xml")
$zip=[IO.Compression.ZipFile]::Open("$output/unsigned.apk",[IO.Compression.ZipArchiveMode]::Update)
try {[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$output/dex/classes.dex",'classes.dex') | Out-Null} finally {$zip.Dispose()}
Run-Tool "$buildTools/zipalign.exe" @('-f','4',"$output/unsigned.apk","$output/aligned.apk")
Run-Tool "$buildTools/apksigner.bat" @('sign','--ks',"$project/build/debug.keystore",'--ks-key-alias','androiddebugkey','--ks-pass','pass:android','--key-pass','pass:android','--out',"$project/artifacts/vitamins-minerals-tests.apk","$output/aligned.apk")
Run-Tool "$buildTools/apksigner.bat" @('verify','--verbose',"$project/artifacts/vitamins-minerals-tests.apk")
Write-Output "Native test APK rebuilt against $($build.apk); application APK preserved."
