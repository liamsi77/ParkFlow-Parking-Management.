# ==========================================================================
#  ParkFlow — installation de l'environnement (une seule fois)
#  - Télécharge Apache Tomcat 10.1.48 dans tools/tomcat
#  - Détecte un JDK 17-21 pour Tomcat (Hibernate/Byte Buddy)
#  - Vérifie MySQL et la base parking_db
# ==========================================================================
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tomcatDir = Join-Path $root "tools\tomcat"
$tomcatZip = Join-Path $root "tools\apache-tomcat-10.1.48.zip"
$baseUrl = "https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.48/bin/apache-tomcat-10.1.48.zip"

Write-Host "== ParkFlow / installation ==" -ForegroundColor Cyan

# ---------------------------------------------------------------- Tomcat ---
if (Test-Path (Join-Path $tomcatDir "bin\catalina.bat")) {
    Write-Host "[OK] Tomcat deja installe dans tools\tomcat" -ForegroundColor Green
} else {
    Write-Host "[..] Telechargement de Tomcat 10.1.48 (~11 Mo)..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Force -Path (Join-Path $root "tools") | Out-Null
    if (-not (Test-Path $tomcatZip)) {
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest -Uri $baseUrl -OutFile $tomcatZip
    }
    Write-Host "[..] Extraction..." -ForegroundColor Yellow
    $tmp = Join-Path $env:TEMP "tomcat-extract"
    if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
    Expand-Archive -Path $tomcatZip -DestinationPath $tmp -Force
    $extracted = Get-ChildItem $tmp -Directory | Select-Object -First 1
    New-Item -ItemType Directory -Force -Path $root\tools | Out-Null
    Move-Item $extracted.FullName $tomcatDir
    Remove-Item $tmp -Recurse -Force
    Write-Host "[OK] Tomcat installe dans tools\tomcat" -ForegroundColor Green
}

# ------------------------------------------------------- JDK pour Tomcat ---
# Tomcat doit tourner sur un JDK 17-21 (Hibernate 6 / Byte Buddy).
$jdkCandidates = @()
if ($env:JAVA_HOME) { $jdkCandidates += $env:JAVA_HOME }
Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue | ForEach-Object { $jdkCandidates += $_.FullName }
$jdkCandidates += "C:\Program Files\Java"
Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue | ForEach-Object { $jdkCandidates += $_.FullName }

$chosenJdk = $null
foreach ($c in $jdkCandidates) {
    if (-not (Test-Path $c)) { continue }
    $javac = Join-Path $c "bin\javac.exe"
    if (-not (Test-Path $javac)) {
        # dossier parent (JAVA_HOME pointe parfois sur un sous-dossier)
        $javac = Join-Path (Split-Path $c -Parent) "bin\javac.exe"
        if (-not (Test-Path $javac)) { continue }
        $c = Split-Path $c -Parent
    }
    $ver = & $javac -version 2>&1
    if ($ver -match 'javac (1[7-9]|2[0-1])') {
        $chosenJdk = $c
        break
    }
}
if (-not $chosenJdk) {
    Write-Host "[!!] Aucun JDK 17-21 trouve. Installez par exemple:" -ForegroundColor Red
    Write-Host "     winget install Microsoft.OpenJDK.21" -ForegroundColor Red
    Write-Host "     (le projet compile avec n'importe quel JDK via <release>17</release>," -ForegroundColor Red
    Write-Host "      mais Tomcat doit demarrer sur un JDK 17-21)" -ForegroundColor Red
} else {
    Write-Host "[OK] JDK pour Tomcat : $chosenJdk" -ForegroundColor Green
    $envFile = Join-Path $root "tools\tomcat-jdk.txt"
    Set-Content -Path $envFile -Value $chosenJdk -Encoding ascii
}

# ------------------------------------------------------------- MySQL -------
try {
    $mysqlsh = "C:\Program Files\MySQL\MySQL Shell 8.0\bin\mysqlsh.exe"
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $out = & $mysqlsh --sql --password=123456 --uri root@127.0.0.1:3306 -e "SELECT COUNT(*) AS n FROM parking_db.utilisateur;" 2>&1 | Out-String
    $ErrorActionPreference = $prev
    $ping = ($out -split "`r?`n" | Where-Object { $_ -match '^\s*\d+\s*$' } | Select-Object -First 1)
    if ($ping) {
        Write-Host "[OK] MySQL accessible - parking_db contient $([int]$ping) utilisateur(s)" -ForegroundColor Green
    } else {
        Write-Host "[!!] MySQL injoignable ou base parking_db absente" -ForegroundColor Red
    }
} catch {
    Write-Host "[!!] MySQL non verifie : $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host ""
Write-Host "Termine. Lancez ensuite :  .\scripts\run.ps1" -ForegroundColor Cyan
