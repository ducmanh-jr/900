<#
.SYNOPSIS
    Builds TOEIC 990 APK with incremented versionCode, updates releases/version.json,
    and pushes both source + APK to GitHub so phones receive an in-app OTA update notification.
#>
param(
    [string]$VersionName = "",
    [string]$Notes = "Cập nhật cải tiến và tối ưu ứng dụng TOEIC 990.",
    [switch]$SkipBump
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $RepoRoot

$PropsPath = Join-Path $RepoRoot "android-app\gradle.properties"
$PropsLines = Get-Content $PropsPath
$CurrentCode = 1
$CurrentName = "1.0.0"

foreach ($line in $PropsLines) {
    if ($line -match "^APP_VERSION_CODE=(\d+)$") { $CurrentCode = [int]$Matches[1] }
    if ($line -match "^APP_VERSION_NAME=(.+)$") { $CurrentName = $Matches[1].Trim() }
}

if ($SkipBump) {
    $NewCode = $CurrentCode
    $NewName = if ($VersionName) { $VersionName } else { $CurrentName }
} else {
    $NewCode = $CurrentCode + 1
    if ($VersionName) {
        $NewName = $VersionName
    } else {
        $parts = $CurrentName.Split(".")
        if ($parts.Count -eq 3 -and ($parts[2] -as [int]) -ne $null) {
            $NewName = "$($parts[0]).$($parts[1]).$([int]$parts[2] + 1)"
        } else {
            $NewName = "1.0.$NewCode"
        }
    }
}

$UpdatedProps = $PropsLines | ForEach-Object {
    if ($_ -match "^APP_VERSION_CODE=") { "APP_VERSION_CODE=$NewCode" }
    elseif ($_ -match "^APP_VERSION_NAME=") { "APP_VERSION_NAME=$NewName" }
    else { $_ }
}
$UpdatedProps | Set-Content -Path $PropsPath -Encoding UTF8

Write-Host "Building TOEIC 990 v$NewName (versionCode=$NewCode)..." -ForegroundColor Cyan
$GradleBat = Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists\gradle-9.1.0-bin\*\gradle-9.1.0\bin\gradle.bat" | Select-Object -First 1 -ExpandProperty FullName
& $GradleBat -p android-app :core:srs:test :core:adaptive:test :app:testDebugUnitTest :app:assembleDebug --no-daemon "-Dorg.gradle.jvmargs=-Xmx3072m -XX:MaxMetaspaceSize=768m" --console=plain
if ($LASTEXITCODE -ne 0) { throw "Gradle build/test failed." }

New-Item -ItemType Directory -Force -Path (Join-Path $RepoRoot "releases") | Out-Null
$BuiltApk = Join-Path $RepoRoot "android-app\app\build\outputs\apk\debug\app-debug.apk"
$TargetApk = Join-Path $RepoRoot "releases\toeic990-latest.apk"
Copy-Item -Path $BuiltApk -Destination $TargetApk -Force
$ApkSha256 = (Get-FileHash -Path $TargetApk -Algorithm SHA256).Hash.ToLowerInvariant()

$Manifest = [ordered]@{
    versionCode = $NewCode
    versionName = $NewName
    apkUrl = "https://raw.githubusercontent.com/ducmanh-jr/900/main/releases/toeic990-latest.apk"
    apkSha256 = $ApkSha256
    releaseNotes = $Notes
    publishedAt = (Get-Date).ToString("o")
} | ConvertTo-Json -Depth 4
$VersionJsonPath = Join-Path $RepoRoot "releases\version.json"
[System.IO.File]::WriteAllText($VersionJsonPath, $Manifest, [System.Text.UTF8Encoding]::new($false))

git add -A
git commit -m "release: v$NewName ($NewCode) - $Notes"
git push origin main

Write-Host "Published v$NewName ($NewCode) to GitHub! Phones will now see the OTA update notification." -ForegroundColor Green
