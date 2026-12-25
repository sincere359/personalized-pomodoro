# 构建入口：含中文路径下 assembleDebug 可直构，但 JVM 单测的测试进程无法加载中文 classpath，
# 故统一通过 ASCII junction 进入构建（源码仍在本工作区）。
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Tasks = @("assembleDebug"))
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$link = "C:\pomodoro-android"
if (-not (Test-Path $link)) {
    New-Item -ItemType Junction -Path $link -Target $root | Out-Null
}
Push-Location $link
try {
    & .\gradlew.bat @Tasks
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
