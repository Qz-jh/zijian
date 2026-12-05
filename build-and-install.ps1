# 字笺 ZiJian 一键编译装机脚本（适配本机 android-env 环境）
# 用法: powershell -File build-and-install.ps1 [-SkipInstall]
param([switch]$SkipInstall)

$ErrorActionPreference = 'Continue'
$root = $PSScriptRoot
$env:JAVA_HOME = 'D:\工具\ai\android-env\jdk17'
$env:ANDROID_HOME = 'D:\工具\ai\android-env\sdk'
$gradle = 'D:\工具\ai\android-env\gradle-8.11.1\bin\gradle.bat'

Write-Host '== 1/4 Gradle assembleDebug ==' -ForegroundColor Cyan
Push-Location $root
& $gradle assembleDebug --console=plain 2>&1 | ForEach-Object { "$_" } |
    Select-String -Pattern 'BUILD|error:|^e:|FAILURE|Task :app' | ForEach-Object { Write-Host $_ }
$code = $LASTEXITCODE
Pop-Location
if ($code -ne 0) { Write-Host '编译失败，见上方错误' -ForegroundColor Red; exit 1 }

$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path $apk)) { Write-Host '未找到 APK 产物' -ForegroundColor Red; exit 1 }
Write-Host ('== 2/4 APK 就绪: {0} ({1:N1} MB) ==' -f $apk, ((Get-Item $apk).Length / 1MB)) -ForegroundColor Green

if ($SkipInstall) { Write-Host '已跳过装机 (-SkipInstall)' -ForegroundColor Yellow; exit 0 }

$adbCandidates = @(
    'D:\工具\ai\android-env\sdk\platform-tools\adb.exe',
    'C:\Users\24570\Desktop\设备\adb\platform-tools\adb.exe'
)
$adb = $adbCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $adb) { Write-Host '未找到 adb，跳过装机' -ForegroundColor Yellow; exit 0 }

Write-Host '== 3/4 检测设备 ==' -ForegroundColor Cyan
$devices = & $adb devices | Select-String 'device$'
if (-not $devices) { Write-Host '无已连接设备，APK 已生成，可手动安装' -ForegroundColor Yellow; exit 0 }

Write-Host '== 4/4 安装 zijian.app ==' -ForegroundColor Cyan
& $adb install -r $apk
& $adb shell dumpsys package zijian.app | Select-String 'versionName|lastUpdateTime'
Write-Host '完成' -ForegroundColor Green