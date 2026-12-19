# ==========================================================================
#  ParkFlow — build + deploiement + demarrage
#   1. mvn package (WAR)
#   2. copie target/parking.war -> tools/tomcat/webapps/
#   3. demarre Tomcat (JDK 17-21, UTF-8, Byte Buddy experimental)
#  Utilisation :  .\scripts\run.ps1          (demarrage)
#                 .\scripts\run.ps1 -Stop    (arret)
#                 .\scripts\run.ps1 -NoBuild  (redemarrage sans rebuild)
# ==========================================================================
param(
    [switch]$Stop,
    [switch]$NoBuild,
    [int]$Port = 8080
)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tomcat = Join-Path $root "tools\tomcat"
$war = Join-Path $root "target\parking.war"

if ($Stop) {
    Write-Host "== Arret de Tomcat ==" -ForegroundColor Cyan
    $bat = Join-Path $tomcat "bin\catalina.bat"
    if (Test-Path $bat) { & $bat stop }
    else { Write-Host "Tomcat absent ($tomcat)" -ForegroundColor Yellow }
    exit 0
}

if (-not (Test-Path (Join-Path $tomcat "bin\catalina.bat"))) {
    Write-Host "[!!] Tomcat absent. Lancez d'abord : .\scripts\setup.ps1" -ForegroundColor Red
    exit 1
}

# ------------------------------------------------------------ Le Maven ----
function Find-Maven {
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $wrapper = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-*-bin" -Directory -ErrorAction SilentlyContinue |
               Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($wrapper) {
        $mvn = Get-ChildItem $wrapper.FullName -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
               Select-Object -First 1
        if ($mvn) { return $mvn.FullName }
    }
    return $null
}

# ------------------------------------------------------------- Build ------
if (-not $NoBuild) {
    $mvn = Find-Maven
    if (-not $mvn) {
        Write-Host "[!!] Maven introuvable (mvn.cmd)." -ForegroundColor Red
        exit 1
    }
    Write-Host "== Build Maven (mvn package) ==" -ForegroundColor Cyan
    & $mvn -q -f (Join-Path $root "pom.xml") package -DskipTests
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $war)) {
        Write-Host "[!!] Echec du build." -ForegroundColor Red
        exit 1
    }
    Write-Host "[OK] WAR genere : $war" -ForegroundColor Green
}

# ----------------------------------------------------- Deploiement --------
$apps = Join-Path $tomcat "webapps"
New-Item -ItemType Directory -Force -Path $apps | Out-Null
Copy-Item $war (Join-Path $apps "parking.war") -Force
$old = Join-Path $apps "parking"
if (Test-Path $old) { Remove-Item $old -Recurse -Force }
Write-Host "[OK] parking.war copie dans webapps\" -ForegroundColor Green

# ------------------------------------------------------- JDK de Tomcat ----
$jdkFile = Join-Path $root "tools\tomcat-jdk.txt"
if (Test-Path $jdkFile) {
    $env:JAVA_HOME = (Get-Content $jdkFile -Raw).Trim()
}
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\java.exe" } else { "java" }

# ------------------------------------------------------- Configuration -----
$env:CATALINA_OPTS = "-Dnet.bytebuddy.experimental=true -Dfile.encoding=UTF-8 -Duser.language=fr -Duser.country=FR"
$env:JAVA_TOOL_OPTIONS = "-Dfile.encoding=UTF-8"
$serverXml = Join-Path $tomcat "conf\server.xml"
if (Test-Path $serverXml) {
    $xml = Get-Content $serverXml -Raw
    if ($xml -notmatch 'URIEncoding="UTF-8"') {
        $xml = $xml -replace '(<Connector[^>]*port="\d+")', '$1 URIEncoding="UTF-8"'
        Set-Content -Path $serverXml -Value $xml -Encoding ascii
        Write-Host "[OK] URIEncoding=UTF-8 active dans server.xml" -ForegroundColor Green
    }
}

# ------------------------------------------------------- Demarrage ---------
$running = Get-Process -Name java -ErrorAction SilentlyContinue |
           Where-Object { $_.Path -and $_.Path.StartsWith($tomcat) }
if ($running) {
    Write-Host "[..] Tomcat deja demarre : arret puis redemarrage..." -ForegroundColor Yellow
    & (Join-Path $tomcat "bin\catalina.bat") stop | Out-Null
    Start-Sleep -Seconds 4
}

Write-Host "== Demarrage de Tomcat (port $Port) ==" -ForegroundColor Cyan
$env:CATALINA_HOME = $tomcat
$env:CATALINA_BASE = $tomcat
& (Join-Path $tomcat "bin\startup.bat")
Start-Sleep -Seconds 3

$url = "http://localhost:$Port/parking/"
Write-Host ""
Write-Host "ParkFlow demarre !" -ForegroundColor Green
Write-Host "  URL      : $url" -ForegroundColor Cyan
Write-Host "  Logs     : tools\tomcat\logs\catalina.out" -ForegroundColor DarkGray
Write-Host "  Comptes  : anas@gmail.com / Admin@123 (ADMIN)" -ForegroundColor DarkGray
Write-Host "             ismail@gmail.com / Employe@123 (EMPLOYE)" -ForegroundColor DarkGray
Write-Host "             imad@gmail.com / Client@123 (CLIENT)" -ForegroundColor DarkGray
Write-Host ""
Write-Host "Ouverture du navigateur..." -ForegroundColor Yellow
Start-Process $url
