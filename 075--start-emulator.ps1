param([string]$Sdk = $env:ANDROID_HOME)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
if (!$Sdk) { $Sdk = (Get-Content -LiteralPath "$project/local-build.json" -Raw | ConvertFrom-Json).sdk }
$image = Join-Path $Sdk 'system-images/android-35/default/x86_64'
if (!(Test-Path -LiteralPath "$image/system.img")) { throw 'Install the Android 35 default x86_64 system image first.' }
$env:ANDROID_HOME = $Sdk
$env:ANDROID_AVD_HOME = Join-Path $project 'build/avd'
$env:ANDROID_USER_HOME = Join-Path $project 'build/android-user'
$env:ANDROID_EMULATOR_HOME = Join-Path $project 'build/emulator-user'
New-Item -ItemType Directory -Force -Path "$env:ANDROID_AVD_HOME/Vitamins_API35.avd", $env:ANDROID_USER_HOME, $env:ANDROID_EMULATOR_HOME | Out-Null
$avd = Join-Path $env:ANDROID_AVD_HOME 'Vitamins_API35.avd'
@"
avd.ini.encoding=UTF-8
path=$avd
target=android-35
"@ | Set-Content -LiteralPath "$env:ANDROID_AVD_HOME/Vitamins_API35.ini" -Encoding ascii
@"
avd.ini.encoding=UTF-8
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=2
hw.ramSize=2048
hw.lcd.width=1080
hw.lcd.height=1920
hw.lcd.density=420
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader_indirect
hw.keyboard=yes
hw.mainKeys=no
hw.battery=yes
hw.audioInput=no
hw.audioOutput=no
hw.camera.back=none
hw.camera.front=none
disk.dataPartition.size=2G
image.sysdir.1=$image\
tag.id=default
tag.display=Default Android System Image
showDeviceFrame=no
fastboot.forceColdBoot=yes
"@ | Set-Content -LiteralPath "$avd/config.ini" -Encoding ascii
$process = Start-Process -FilePath "$Sdk/emulator/emulator.exe" -ArgumentList @('-avd', 'Vitamins_API35', '-port', '5580', '-no-window', '-no-audio', '-no-snapshot', '-no-boot-anim', '-gpu', 'swiftshader_indirect') -WindowStyle Hidden -PassThru -RedirectStandardOutput "$project/build/emulator.stdout.log" -RedirectStandardError "$project/build/emulator.stderr.log"
$process.Id | Set-Content -LiteralPath "$project/build/emulator.pid"
Write-Output "Started isolated test emulator on emulator-5580 (PID $($process.Id))."
