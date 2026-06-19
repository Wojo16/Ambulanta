$ErrorActionPreference = "Stop"

$version = "3.9.16"
$toolsDir = Join-Path $PSScriptRoot ".tools"
$mavenDir = Join-Path $toolsDir "apache-maven-$version"
$zipPath = Join-Path $toolsDir "apache-maven-$version-bin.zip"
$downloadUrl = "https://dlcdn.apache.org/maven/maven-3/$version/binaries/apache-maven-$version-bin.zip"

New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null

if (-not (Test-Path (Join-Path $mavenDir "bin\mvn.cmd"))) {
    Write-Host "Downloading Apache Maven $version..."
    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath

    Write-Host "Extracting Maven..."
    Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
}

Write-Host "Local Maven is ready:"
& (Join-Path $mavenDir "bin\mvn.cmd") -version

Write-Host ""
Write-Host "You can now start the app with:"
Write-Host "  .\run-app.ps1"
