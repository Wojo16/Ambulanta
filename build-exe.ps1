$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$JfxVersion = "21.0.5"
$JmodsDir = "$env:LOCALAPPDATA\javafx-jmods-$JfxVersion"
$JmodsZip = "$env:TEMP\javafx-jmods-$JfxVersion.zip"
$OutputDir = "$ProjectRoot\dist\installer"

Write-Host "=== Ambulanta Build ===" -ForegroundColor Cyan

# 1. Download JavaFX JMODs if not cached
if (!(Test-Path "$JmodsDir\javafx.base.jmod")) {
    Write-Host "Downloading JavaFX $JfxVersion JMODs..." -ForegroundColor Yellow

    $urls = @(
        "https://download2.gluonhq.com/openjfx/$JfxVersion/openjfx-${JfxVersion}_windows-x64_bin-jmods.zip"
        "https://download.oracle.com/java/21/latest/javafx-21_windows-x64_bin-jmods.zip"
    )

    $downloaded = $false

    # use curl.exe (native on Win10+) - progress goes to stderr which is fine
    foreach ($url in $urls) {
        Write-Host "  Trying: $url" -ForegroundColor DarkGray
        $ok = $false
        curl.exe -L --silent --show-error -o $JmodsZip --user-agent "Mozilla/5.0" --connect-timeout 30 $url
        if ($LASTEXITCODE -eq 0) { $ok = $true }
        if ($ok -and (Test-Path $JmodsZip) -and ((Get-Item $JmodsZip).Length -gt 1MB)) {
            $downloaded = $true
            break
        }
        Remove-Item $JmodsZip -Force -ErrorAction SilentlyContinue
    }

    if (!$downloaded) {
        Write-Host "`nDOWNLOAD FAILED." -ForegroundColor Red
        Write-Host "Manual steps:" -ForegroundColor Yellow
        Write-Host "  1. Open https://gluonhq.com/products/javafx/" -ForegroundColor Yellow
        Write-Host "  2. Pick JavaFX $JfxVersion / Windows / x64 / jmods / Download" -ForegroundColor Yellow
        Write-Host "  3. Extract the zip to: $JmodsDir" -ForegroundColor Yellow
        Write-Host "     (so that javafx.base.jmod exists in that folder)" -ForegroundColor Yellow
        Write-Host "  4. Run this script again`n" -ForegroundColor Yellow
        exit 1
    }

    Write-Host "Extracting..." -ForegroundColor Yellow
    Expand-Archive -Path $JmodsZip -DestinationPath $env:LOCALAPPDATA -Force
    Remove-Item $JmodsZip -Force -ErrorAction SilentlyContinue
    if (!(Test-Path "$JmodsDir\javafx.base.jmod")) {
        $found = Get-ChildItem "$env:LOCALAPPDATA\javafx-jmods-*" -Directory | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($found) { Rename-Item $found.FullName $JmodsDir -Force }
    }
}

# Ensure tools: Maven + WiX
$toolsDir = "$ProjectRoot\.tools"
$mvnDir = "$toolsDir\apache-maven-3.9.16"
$mvnCmd = "$mvnDir\bin\mvn.cmd"
if (!(Test-Path $mvnCmd)) {
    Write-Host "Downloading Maven 3.9.16..." -ForegroundColor Yellow
    $mvnZip = "$env:TEMP\maven.zip"
    curl.exe -L --silent --show-error -o $mvnZip "https://dlcdn.apache.org/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"
    Expand-Archive -Path $mvnZip -DestinationPath $toolsDir -Force
    Remove-Item $mvnZip -Force
}
$env:Path = "$mvnDir\bin;$env:Path"

$wixPaths = @(
    "C:\Program Files (x86)\WiX Toolset v3.14\bin",
    "C:\Program Files (x86)\WiX Toolset v3.11\bin",
    "C:\Program Files\WiX Toolset v3.14\bin",
    "C:\Program Files\WiX Toolset v3.11\bin"
)
foreach ($wp in $wixPaths) {
    if (Test-Path "$wp\candle.exe") { $env:Path = "$wp;$env:Path"; break }
}

# 2. Build fat JAR via Maven
Write-Host "Building fat JAR..." -ForegroundColor Yellow
mvn clean package -f "$ProjectRoot\pom.xml" -DskipTests
if ($LASTEXITCODE -ne 0) { Write-Host "Maven build failed." -ForegroundColor Red; exit 1 }

$jar = Get-ChildItem "$ProjectRoot\target\*.jar" | Where-Object { $_.Name -notlike "*-sources*" -and $_.Name -notlike "*-javadoc*" -and $_.Name -notlike "*-original*" } | Select-Object -First 1
if (!$jar) { Write-Host "No JAR found." -ForegroundColor Red; exit 1 }
Write-Host "JAR: $($jar.Name)" -ForegroundColor Green

# 3. Create .exe with jpackage
Write-Host "Creating Ambulanta.exe..." -ForegroundColor Yellow
New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null

& "$env:JAVA_HOME\bin\jpackage" `
    --type exe `
    --name Ambulanta `
    --app-version "1.0.1" `
    --input "$($jar.Directory.FullName)" `
    --main-jar $jar.Name `
    --main-class com.clinic.ClinicApp `
    --module-path "$JmodsDir;$env:JAVA_HOME\jmods" `
    --add-modules javafx.controls,java.sql,java.xml,java.naming,java.logging `
    --dest $OutputDir `
    --vendor "Ambulanta" `
    --description "Kartoteka pacijenata" `
    --win-menu `
    --win-shortcut `
    --win-dir-chooser `
    --verbose

if ($LASTEXITCODE -ne 0) { Write-Host "jpackage failed." -ForegroundColor Red; exit 1 }

Write-Host "`nSUCCESS: $OutputDir\Ambulanta.exe" -ForegroundColor Green
