param(
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$Jdk = $env:JAVA_HOME,
    [switch]$Test
)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$configPath = Join-Path $project 'local-build.json'
if (Test-Path -LiteralPath $configPath) {
    $config = Get-Content -LiteralPath $configPath -Raw | ConvertFrom-Json
    if (!$Sdk) { $Sdk = $config.sdk }
    if (!$Jdk) { $Jdk = $config.jdk }
}
if (!$Sdk -or !$Jdk) { throw 'Set ANDROID_HOME and JAVA_HOME, or pass -Sdk and -Jdk.' }
$env:JAVA_HOME = $Jdk
$env:PATH = "$Jdk\bin;$env:PATH"
$androidJar = Join-Path $Sdk 'platforms/android-35/android.jar'
$buildTools = Join-Path $Sdk 'build-tools/35.0.0'
foreach ($required in @($androidJar, "$Jdk/bin/javac.exe", "$buildTools/aapt2.exe", "$buildTools/d8.bat", "$buildTools/apksigner.bat")) {
    if (!(Test-Path -LiteralPath $required)) { throw "Missing build tool: $required" }
}
function Run-Tool([string]$Executable, [string[]]$Arguments) {
    & $Executable @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Failed ($LASTEXITCODE): $Executable" }
}
function Add-Dex([string]$Apk, [string]$Dex) {
    $archive = [IO.Compression.ZipFile]::Open($Apk, [IO.Compression.ZipArchiveMode]::Update)
    try { [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $Dex, 'classes.dex') | Out-Null }
    finally { $archive.Dispose() }
}
$buildId = [Guid]::NewGuid().ToString('N').Substring(0, 12)
$output = Join-Path $project "build/$buildId"
$artifacts = Join-Path $project 'artifacts'
$main = Join-Path $project 'app/src/main'
Run-Tool 'node' @("$project/scripts/generate-knowledge.mjs")
Run-Tool 'node' @("$project/scripts/generate-food-catalog.mjs")
Run-Tool 'node' @("$project/scripts/generate-localizations.mjs")
New-Item -ItemType Directory -Force -Path "$output/classes", "$output/generated", "$output/dex", $artifacts | Out-Null
$manifest = [xml](Get-Content -LiteralPath "$main/AndroidManifest.xml" -Raw)
$version = $manifest.manifest.GetAttribute('versionName', 'http://schemas.android.com/apk/res/android')
$apkPath = Join-Path $artifacts "vitamins-minerals-$version.apk"
$manifest.manifest.SetAttribute('package', 'org.vitamins.guide')
$manifest.Save("$output/AndroidManifest.xml")
Run-Tool "$buildTools/aapt2.exe" @('compile', '--dir', "$main/res", '-o', "$output/resources.zip")
Run-Tool "$buildTools/aapt2.exe" @('link', '-o', "$output/unsigned.apk", '-I', $androidJar, '--manifest', "$output/AndroidManifest.xml", '--java', "$output/generated", '--custom-package', 'ru.vitamins.guide', '-A', "$main/assets", "$output/resources.zip")
$sources = @(Get-ChildItem -LiteralPath "$main/java", "$output/generated" -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
Run-Tool "$Jdk/bin/javac.exe" (@('--release', '8', '-encoding', 'UTF-8', '-classpath', $androidJar, '-d', "$output/classes") + $sources)
Run-Tool "$Jdk/bin/jar.exe" @('cf', "$output/classes.jar", '-C', "$output/classes", '.')
Run-Tool "$buildTools/d8.bat" @('--min-api', '26', '--lib', $androidJar, '--output', "$output/dex", "$output/classes.jar")
Add-Dex "$output/unsigned.apk" "$output/dex/classes.dex"
$key = Join-Path $project 'build/debug.keystore'
if (!(Test-Path -LiteralPath $key)) {
    Run-Tool "$Jdk/bin/keytool.exe" @('-genkeypair', '-keystore', $key, '-alias', 'androiddebugkey', '-storepass', 'android', '-keypass', 'android', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000', '-dname', 'CN=Android Debug,O=Vitamins Guide,C=RU')
}
function Sign-Apk([string]$InputApk, [string]$Aligned, [string]$Destination) {
    Run-Tool "$buildTools/zipalign.exe" @('-f', '4', $InputApk, $Aligned)
    Run-Tool "$buildTools/apksigner.bat" @('sign', '--ks', $key, '--ks-key-alias', 'androiddebugkey', '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', $Destination, $Aligned)
    Run-Tool "$buildTools/apksigner.bat" @('verify', '--verbose', $Destination)
}
Sign-Apk "$output/unsigned.apk" "$output/aligned.apk" $apkPath
if ($Test) {
    New-Item -ItemType Directory -Force -Path "$output/unit", "$output/instrumentation", "$output/test-dex" | Out-Null
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/CatalogQueryTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.CatalogQueryTest')
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/SymptomAnalyzerTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.SymptomAnalyzerTest')
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/ReadingPositionTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.ReadingPositionTest')
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/AnalysisOutlineTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.AnalysisOutlineTest')
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/FoodTableOrderTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.FoodTableOrderTest')
    Run-Tool 'node' @("$project/tests/validate-catalog.mjs")
    Run-Tool 'node' @("$project/tests/validate-knowledge.mjs")
    Run-Tool 'node' @("$project/tests/validate-foods.mjs")
    Run-Tool 'node' @("$project/tests/validate-localizations.mjs")
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$output/classes", '-d', "$output/unit", "$project/tests/FoodCalculatorTest.java")
    Run-Tool "$Jdk/bin/java.exe" @('-cp', "$output/unit;$output/classes", 'ru.vitamins.guide.FoodCalculatorTest')
    Run-Tool "$Jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-classpath', "$androidJar;$output/classes", '-d', "$output/instrumentation", "$project/tests/GuideInstrumentation.java")
    Run-Tool "$Jdk/bin/jar.exe" @('cf', "$output/instrumentation.jar", '-C', "$output/instrumentation", '.')
    Run-Tool "$buildTools/d8.bat" @('--min-api', '26', '--lib', $androidJar, '--classpath', "$output/classes.jar", '--output', "$output/test-dex", "$output/instrumentation.jar")
    Run-Tool "$buildTools/aapt2.exe" @('link', '-o', "$output/test-unsigned.apk", '-I', $androidJar, '--manifest', "$project/tests/AndroidManifest.xml")
    Add-Dex "$output/test-unsigned.apk" "$output/test-dex/classes.dex"
    Sign-Apk "$output/test-unsigned.apk" "$output/test-aligned.apk" "$artifacts/vitamins-minerals-tests.apk"
}
@{ output = $output; sdk = $Sdk; jdk = $Jdk; apk = $apkPath } | ConvertTo-Json | Set-Content -LiteralPath "$project/build/last-build.json" -Encoding utf8
Get-Item -LiteralPath $apkPath | Select-Object FullName, Length
