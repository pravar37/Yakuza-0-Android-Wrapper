param(
    [Parameter(Mandatory = $true)]
    [string]$Source,

    [string]$AssetsDir
)

$ErrorActionPreference = "Stop"

$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if (-not $AssetsDir) { $AssetsDir = Join-Path $root "app\src\main\assets" }
$downloadsDir = Join-Path $root "build\downloads"
New-Item -ItemType Directory -Force -Path $downloadsDir | Out-Null
New-Item -ItemType Directory -Force -Path $AssetsDir | Out-Null

$sourcePath = $Source
$isUrl = $Source -match "^https?://"

if ($isUrl) {
    $fileName = [System.IO.Path]::GetFileName((New-Object System.Uri($Source)).AbsolutePath)
    if (-not $fileName) { $fileName = "winlator.apk" }
    $sourcePath = Join-Path $downloadsDir $fileName
    Invoke-WebRequest -Uri $Source -OutFile $sourcePath -TimeoutSeconds 300
}

if (-not (Test-Path $sourcePath)) {
    throw "Source file not found: $sourcePath"
}

$length = (Get-Item $sourcePath).Length
if ($length -eq 0) {
    throw "Source file is empty: $sourcePath"
}

$lower = $sourcePath.ToLower()
$extracted = $false

if ($lower -endswith(".apk")) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($sourcePath)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -notlike "assets/*") { continue }
            $name = [System.IO.Path]::GetFileName($entry.FullName)
            if (-not $name) { continue }
            if ($name -eq "imagefs.txz" -or ($name -like "*.txz" -and ($name -like "proton-*" -or $name -like "wine-*"))) {
                $target = Join-Path $AssetsDir $name
                if (-not (Test-Path $target) -or ((Get-Item $target).Length -eq 0)) {
                    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
                    Write-Host ("extracted assets/{0}" -f $name)
                } else {
                    Write-Host ("skipping existing {0}" -f $name)
                }
                $extracted = $true
            }
        }
    }
    finally {
        $zip.Dispose()
    }
}
elseif ($lower -endswith(".txz")) {
    $name = [System.IO.Path]::GetFileName($sourcePath)
    $target = Join-Path $AssetsDir $name
    if (-not (Test-Path $target) -or ((Get-Item $target).Length -eq 0)) {
        Copy-Item $sourcePath $target -Force
        Write-Host ("copied {0}" -f $name)
    } else {
        Write-Host ("skipping existing {0}" -f $name)
    }
    $extracted = $true
}
else {
    throw "Unsupported source type: $sourcePath (must be .apk or .txz)"
}

if (-not $extracted) {
    throw "No imagefs.txz or Wine/Proton .txz files were extracted from $sourcePath"
}

if (-not (Test-Path (Join-Path $AssetsDir "imagefs.txz"))) {
    throw "imagefs.txz is missing after extraction from $sourcePath"
}

Write-Host ("Runtime assets ready in {0}" -f $AssetsDir)
