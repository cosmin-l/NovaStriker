<#
.SYNOPSIS
  Builds self-contained Windows deliverables of Nova Striker (no Java needed on the player's PC).

.DESCRIPTION
  Produces in dist/:
    NovaStriker-<ver>-windows-<arch>.zip   portable app: unzip and run NovaStriker.exe
    NovaStriker-<ver>.jar                  plain jar for anyone who already has Java 17+
    NovaStriker-<ver>-windows-<arch>-setup.exe   installer (only with -Installer; needs WiX Toolset)

  Requires a JDK 17+ (with jpackage) on PATH or in JAVA_HOME.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File packaging\build.ps1
  powershell -ExecutionPolicy Bypass -File packaging\build.ps1 -Version 1.2.0 -Installer
#>
param(
    [string]$Version = "1.0.0",
    [switch]$Installer
)
$ErrorActionPreference = 'Stop'
$Name = 'NovaStriker'
$Root = Split-Path -Parent $PSScriptRoot
Set-Location $Root

function Find-Tool([string]$tool) {
    if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\$tool.exe")) { return "$env:JAVA_HOME\bin\$tool.exe" }
    $cmd = Get-Command $tool -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw "$tool not found. Install a JDK 17+ (e.g. Eclipse Temurin) and put it on PATH or set JAVA_HOME."
}
function Invoke-Tool([string]$exe, [string[]]$toolArgs) {
    & $exe @toolArgs
    if ($LASTEXITCODE -ne 0) { throw "$([IO.Path]::GetFileName($exe)) failed with exit code $LASTEXITCODE" }
}

$javac = Find-Tool 'javac'
$jar = Find-Tool 'jar'
$jpackage = Find-Tool 'jpackage'
$arch = if ($env:PROCESSOR_ARCHITECTURE -eq 'ARM64') { 'arm64' } else { 'x64' }

Write-Host "== Nova Striker $Version for windows-$arch"
Remove-Item -Recurse -Force build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build\classes, build\jar, build\image, dist | Out-Null

Write-Host "-- compiling"
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
Invoke-Tool $javac (@('--release', '17', '-encoding', 'UTF-8', '-d', 'build\classes') + $sources)

Write-Host "-- packaging jar"
Invoke-Tool $jar @('--create', '--file', "build\jar\$Name.jar", '--main-class', 'novastriker.Main', '-C', 'build\classes', '.')
Copy-Item "build\jar\$Name.jar" "dist\$Name-$Version.jar" -Force

Write-Host "-- bundling runtime (jpackage app-image)"
Invoke-Tool $jpackage @(
    '--type', 'app-image', '--name', $Name, '--app-version', $Version,
    '--vendor', 'Nova Striker', '--description', 'An 8-bit vertical scrolling shooter',
    '--input', 'build\jar', '--main-jar', "$Name.jar", '--main-class', 'novastriker.Main',
    '--add-modules', 'java.desktop', '--icon', 'packaging\icons\icon.ico',
    '--dest', 'build\image')

$zip = "dist\$Name-$Version-windows-$arch.zip"
Remove-Item $zip -ErrorAction SilentlyContinue
Compress-Archive -Path "build\image\$Name" -DestinationPath $zip
Write-Host "   -> $zip"

if ($Installer) {
    # jpackage needs the WiX Toolset for .exe/.msi; add a standard v3 install to PATH if present.
    foreach ($d in (Get-ChildItem 'C:\Program Files*\WiX Toolset v3*\bin' -Directory -ErrorAction SilentlyContinue)) { $env:PATH = "$($d.FullName);$env:PATH" }
    if (-not (Get-Command candle.exe -ErrorAction SilentlyContinue) -and -not (Get-Command wix.exe -ErrorAction SilentlyContinue)) {
        Write-Warning "WiX Toolset not found - skipping installer. Install it (https://wixtoolset.org) or use the portable zip."
    } else {
        Write-Host "-- building installer"
        Invoke-Tool $jpackage @(
            '--type', 'exe', '--app-image', "build\image\$Name", '--name', $Name, '--app-version', $Version,
            '--vendor', 'Nova Striker', '--win-menu', '--win-menu-group', 'Games', '--win-shortcut',
            '--win-dir-chooser', '--dest', 'build\installer')
        Move-Item -Force (Get-ChildItem build\installer\*.exe).FullName "dist\$Name-$Version-windows-$arch-setup.exe"
        Get-ChildItem dist\*.exe | ForEach-Object { Write-Host "   -> $($_.FullName)" }
    }
}
Write-Host "== done. Deliverables in $Root\dist"
