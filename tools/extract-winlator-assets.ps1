param(
    [Parameter(Mandatory = $true)]
    [string]$Apk,
    [string]$Assets,
    [string]$JniLibs,
    [switch]$ExtractNativeLibs
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.IO.Compression.FileSystem

$root = Split-Path -Parent $PSScriptRoot
if (-not $Assets) { $Assets = Join-Path $root "app\src\main\assets" }
if (-not $JniLibs) { $JniLibs = Join-Path $root "app\src\main\jniLibs\arm64-v8a" }

$apkPath = (Resolve-Path $Apk).Path
$zip = [System.IO.Compression.ZipFile]::OpenRead($apkPath)

try {
    New-Item -ItemType Directory -Force -Path $Assets | Out-Null

    $assetCount = 0
    $wineCount = 0
    foreach ($entry in $zip.Entries) {
        if ($entry.FullName -notlike "assets/*") { continue }
        if ($entry.FullName -notlike "*.txz") { continue }

        $name = [System.IO.Path]::GetFileName($entry.FullName)
        if (-not $name) { continue }

        $target = Join-Path $Assets $name
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
        Write-Host ("extracted assets/{0}" -f $name)
        $assetCount++
        if ($name -like "imagefs.txz" -or $name -like "proton-*.txz" -or $name -like "wine-*.txz") { $wineCount++ }
    }

    if ($assetCount -eq 0) {
        throw "No .txz runtime archives were found in $apkPath"
    }

    if (-not (Test-Path (Join-Path $Assets "imagefs.txz"))) {
        throw "imagefs.txz was not found in $apkPath"
    }

    if ($wineCount -eq 0) {
        throw "No Wine archive was found in $apkPath"
    }

    if ($ExtractNativeLibs) {
        New-Item -ItemType Directory -Force -Path $JniLibs | Out-Null
        $libCount = 0
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -notlike "lib/arm64-v8a/*.so") { continue }
            $name = [System.IO.Path]::GetFileName($entry.FullName)
            if (-not $name) { continue }
            $target = Join-Path $JniLibs $name
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
            Write-Host ("extracted lib/arm64-v8a/{0}" -f $name)
            $libCount++
        }
        Write-Host ("native libraries extracted: {0}" -f $libCount)
    }
}
finally {
    $zip.Dispose()
}

Write-Host ("runtime archives extracted: {0}" -f $assetCount)
Write-Host ("assets destination: {0}" -f $Assets)
Write-Host "Run: gradlew.bat assembleDebug"
