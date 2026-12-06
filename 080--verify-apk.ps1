param([string]$PreviousApk)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$build = Get-Content -LiteralPath "$project/build/last-build.json" -Raw | ConvertFrom-Json
$apk = $build.apk
$androidTools = Join-Path $build.sdk 'build-tools/35.0.0'
$env:JAVA_HOME = $build.jdk
$env:PATH = "$($build.jdk)/bin;$env:PATH"
$manifest = [xml](Get-Content -LiteralPath "$project/app/src/main/AndroidManifest.xml" -Raw)
$androidNamespace = 'http://schemas.android.com/apk/res/android'
$version = $manifest.manifest.GetAttribute('versionName', $androidNamespace)
$versionCode = $manifest.manifest.GetAttribute('versionCode', $androidNamespace)
$minSdk = $manifest.manifest.'uses-sdk'.GetAttribute('minSdkVersion', $androidNamespace)
$targetSdk = $manifest.manifest.'uses-sdk'.GetAttribute('targetSdkVersion', $androidNamespace)
$gradle = Get-Content -LiteralPath "$project/app/build.gradle" -Raw
$appId = [regex]::Match($gradle, "applicationId\s+'([^']+)'").Groups[1].Value
if (!$appId -or $gradle -notmatch ("versionName\s+'" + [regex]::Escape($version) + "'") -or
    $gradle -notmatch ('versionCode\s+' + $versionCode + '\b')) { throw 'Gradle and manifest version metadata differ.' }

$signature = & "$androidTools/apksigner.bat" verify --verbose --print-certs $apk
if ($LASTEXITCODE -ne 0) { throw 'APK signature failed.' }
$certificate = @($signature | Select-String '^Signer #1 certificate SHA-256 digest:').Line
if (!$certificate) { throw 'Missing signing certificate fingerprint.' }
$badging = & "$androidTools/aapt2.exe" dump badging $apk
if ($LASTEXITCODE -ne 0) { throw 'Unable to inspect APK metadata.' }
$metadata = $badging -join "`n"
if ($metadata -notmatch ("package: name='" + [regex]::Escape($appId) + "' versionCode='" + $versionCode + "' versionName='" + [regex]::Escape($version) + "'")) { throw 'Wrong APK application ID or version.' }
if ($metadata -notmatch ("(?m)^(?:minSdkVersion|sdkVersion):'" + $minSdk + "'\s*$") -or
    $metadata -notmatch ("(?m)^targetSdkVersion:'" + $targetSdk + "'\s*$")) { throw 'Wrong APK SDK metadata.' }
if ($badging -match '^uses-permission:') { throw 'Unexpected Android permissions.' }

$sameKey = $null
if ($PreviousApk) {
    $previousSignature = & "$androidTools/apksigner.bat" verify --print-certs $PreviousApk
    if ($LASTEXITCODE -ne 0) { throw 'Previous APK signature failed.' }
    $previousCertificate = @($previousSignature | Select-String '^Signer #1 certificate SHA-256 digest:').Line
    $sameKey = $certificate -eq $previousCertificate
    if (!$sameKey) { throw 'Signing key differs from the previous APK.' }
}

function Hash-Bytes([byte[]]$Bytes) {
    return [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($Bytes)).ToLowerInvariant()
}
$zip = [IO.Compression.ZipFile]::OpenRead($apk)
try {
    if (@($zip.Entries | Where-Object { $_.FullName.StartsWith('lib/') -or $_.FullName.EndsWith('.so') }).Count) {
        throw 'Native libraries found; review architecture support before describing this APK as universal.'
    }
    $assetChecks = @{}
    foreach ($asset in Get-ChildItem -LiteralPath "$project/app/src/main/assets" -Filter '*.json' -File) {
        $entry = $zip.GetEntry('assets/' + $asset.Name)
        if (!$entry) { throw "Missing APK asset: $($asset.Name)" }
        $stream = $entry.Open()
        $memory = [IO.MemoryStream]::new()
        try { $stream.CopyTo($memory); $packaged = Hash-Bytes $memory.ToArray() }
        finally { $stream.Dispose(); $memory.Dispose() }
        $local = Hash-Bytes ([IO.File]::ReadAllBytes($asset.FullName))
        if ($local -ne $packaged) { throw "Bundled asset mismatch: $($asset.Name)" }
        $assetChecks[$asset.Name] = $packaged
    }
} finally { $zip.Dispose() }
$report = [ordered]@{
    version = $version; versionCode = [int]$versionCode; applicationId = $appId
    minSdk = [int]$minSdk; targetSdk = [int]$targetSdk
    apk = [IO.Path]::GetFileName($apk); bytes = (Get-Item -LiteralPath $apk).Length
    sha256 = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    certificate = $certificate; signatureVerified = $true; previousKeyMatches = $sameKey
    permissions = @(); nativeLibraries = @(); assets = $assetChecks
}
$report | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath "$project/artifacts/verification-$version.json" -Encoding utf8
Write-Output "PASS: $appId $version (code $versionCode), API $minSdk+, signature and $($assetChecks.Count) bundled assets; no permissions or native libraries."
Write-Output "SHA-256: $($report.sha256)"
