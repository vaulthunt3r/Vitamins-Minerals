param()
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$result=& node "$project/scripts/export-medical-review.mjs"
if($LASTEXITCODE -ne 0){throw 'Review export failed.'}
$output=($result -join "`n" | ConvertFrom-Json).output
$manifest=Get-Content -LiteralPath "$output/manifest.json" -Raw | ConvertFrom-Json
$apk=Join-Path "$project/artifacts" $manifest.appApk.file
$apkHash=(Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
if($apkHash -ne $manifest.appApk.sha256){throw 'Application hash differs from the review manifest.'}
$archive=[IO.Compression.ZipFile]::OpenRead($apk)
try {
    foreach($name in @('knowledge.json','nutrients.json')) {
        $entry=$archive.GetEntry("assets/$name")
        if(!$entry){throw "Missing APK asset: $name"}
        $stream=$entry.Open()
        $hash=[Security.Cryptography.SHA256]::Create()
        try {$digest=[Convert]::ToHexString($hash.ComputeHash($stream)).ToLowerInvariant()} finally {$stream.Dispose();$hash.Dispose()}
        if($digest -ne $manifest.files.$name.sha256){throw "Export does not match the APK: $name"}
    }
} finally {$archive.Dispose()}
$zipPath="$output.zip"
# Create a new archive and include only these files, never reviewer working files.
$zip=[IO.Compression.ZipFile]::Open($zipPath,[IO.Compression.ZipArchiveMode]::Create)
try {
    foreach($name in @('review.html','feedback-template.txt','manifest.json','knowledge.json','nutrients.json')) {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$output/$name",$name) | Out-Null
    }
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$apk,$manifest.appApk.file) | Out-Null
} finally {$zip.Dispose()}
Write-Output "Review package: $zipPath"
Write-Output 'Exported JSON files match both assets inside the included APK.'
