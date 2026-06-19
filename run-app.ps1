$ErrorActionPreference = "Stop"

function Test-Command($name) {
    return $null -ne (Get-Command $name -ErrorAction SilentlyContinue)
}

function Update-PathFromWindowsEnvironment {
    $machinePath = [Environment]::GetEnvironmentVariable("Path", "Machine")
    $userPath = [Environment]::GetEnvironmentVariable("Path", "User")
    $env:Path = "$machinePath;$userPath"
}

function Use-JavaHomeIfAvailable {
    $javaHome = [Environment]::GetEnvironmentVariable("JAVA_HOME", "Machine")
    if ([string]::IsNullOrWhiteSpace($javaHome)) {
        $javaHome = [Environment]::GetEnvironmentVariable("JAVA_HOME", "User")
    }

    if (-not [string]::IsNullOrWhiteSpace($javaHome)) {
        $javaBin = Join-Path $javaHome "bin"
        if (Test-Path (Join-Path $javaBin "java.exe")) {
            $env:JAVA_HOME = $javaHome
            if ($env:Path -notlike "*$javaBin*") {
                $env:Path = "$javaBin;$env:Path"
            }
        }
    }
}

function Use-LocalMavenIfAvailable {
    $localMaven = Get-ChildItem -Path (Join-Path $PSScriptRoot ".tools") -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
        Select-Object -First 1

    if ($null -ne $localMaven) {
        $mavenBin = Split-Path $localMaven.FullName -Parent
        if ($env:Path -notlike "*$mavenBin*") {
            $env:Path = "$mavenBin;$env:Path"
        }
    }
}

Write-Host "Checking clinic application prerequisites..."

Update-PathFromWindowsEnvironment
Use-JavaHomeIfAvailable
Use-LocalMavenIfAvailable

if (-not (Test-Command "java")) {
    Write-Host ""
    Write-Host "Java was not found on PATH."
    Write-Host "Install Java 17 or newer, then reopen PowerShell."
    Write-Host "Recommended command:"
    Write-Host "  winget install EclipseAdoptium.Temurin.21.JDK"
    Write-Host ""
    Write-Host "If Java is already installed, try this in the same window:"
    Write-Host "  `$env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')"
    exit 1
}

Write-Host "Java found:"
java -version
Write-Host ""

if (Test-Command "mvn") {
    Write-Host "Starting with Maven..."
    mvn javafx:run
    exit $LASTEXITCODE
}

if (Test-Command "gradle") {
    Write-Host "Starting with Gradle..."
    gradle run
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Maven or Gradle was not found on PATH."
Write-Host "Install Maven locally for this project, then run this script again."
Write-Host "Recommended command from this folder:"
Write-Host "  .\install-local-maven.ps1"
Write-Host ""
Write-Host "After installation:"
Write-Host "  .\run-app.ps1"
exit 1
