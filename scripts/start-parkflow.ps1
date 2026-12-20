#Requires -Version 5.1
<#
.SYNOPSIS
    ParkFlow - build Maven, deploiement et demarrage de Tomcat.

.DESCRIPTION
    Sequence executee dans cet ordre :
      1. Detection d'un JDK 17 ou superieur
      2. Resolution de Maven (tools\maven, puis wrapper, puis PATH)
      3. Arret du Tomcat du projet si deja en cours d'execution
      4. Construction de target\parking.war (mvn package)
      5. Copie du WAR vers tools\tomcat\webapps + purge du repertoire explose
      6. Demarrage de Tomcat
      7. Affichage des logs utiles en cas d'erreur
      8. Verification HTTP de http://localhost:8080/parking/
      9. Ouverture de http://localhost:8080/parking/ dans Google Chrome
         (une seule fois : aucun onglet duplique si la page est deja ouverte)

    Garanties de securite :
      - Aucun processus Java n'est tue s'il n'appartient pas a ce Tomcat
        (identification par -Dcatalina.base / -Dcatalina.home).
      - L'ancien deploiement n'est purge qu'apres verification par MD5 que le
        nouveau WAR est bien en place.
      - Aucun fichier source, aucun pom.xml et aucune table MySQL ne sont modifies.

.PARAMETER SkipBuild
    Ne pas relancer mvn package, reutiliser target\parking.war existant.

.PARAMETER StartupTimeoutSec
    Delai maximum d'attente de la reponse HTTP (defaut : 90 secondes).

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\start-parkflow.ps1
#>
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [int]$StartupTimeoutSec = 90
)

# 'Continue' et non 'Stop' : les outils natifs (java, mvn, catalina.bat) ecrivent
# sur stderr, ce qui declencherait une erreur terminante sous PowerShell 5.1.
# Les erreurs sont traitees explicitement (Test-Path, $LASTEXITCODE, try/catch).
$ErrorActionPreference = 'Continue'

# ---------------------------------------------------------------------------
# Constantes du projet
# ---------------------------------------------------------------------------
$ProjectRoot  = Split-Path -Parent $PSScriptRoot
$TomcatHome   = Join-Path $ProjectRoot 'tools\tomcat'
$MavenLocal   = Join-Path $ProjectRoot 'tools\maven\apache-maven-3.9.15\bin\mvn.cmd'
$WarSource    = Join-Path $ProjectRoot 'target\parking.war'
$WarDeployed  = Join-Path $TomcatHome 'webapps\parking.war'
$ExplodedDir  = Join-Path $TomcatHome 'webapps\parking'
$JdkHintFile  = Join-Path $ProjectRoot 'tools\tomcat-jdk.txt'
$ContextUrl   = 'http://localhost:8080/parking/'
$HttpPort     = 8080
$ShutdownPort = 8005

# ---------------------------------------------------------------------------
# Affichage
# ---------------------------------------------------------------------------
function Write-Step([string]$Message) { Write-Host ''; Write-Host "==> $Message" -ForegroundColor Cyan }
function Write-Ok([string]$Message)   { Write-Host "    OK   $Message" -ForegroundColor Green }
function Write-Note([string]$Message) { Write-Host "    -    $Message" -ForegroundColor Gray }
function Write-Warn2([string]$Message){ Write-Host "    !!   $Message" -ForegroundColor Yellow }
function Stop-Fail([string]$Message, [int]$Code = 1) {
    Write-Host ''
    Write-Host "ECHEC : $Message" -ForegroundColor Red
    exit $Code
}

# ---------------------------------------------------------------------------
# 1. JDK
# ---------------------------------------------------------------------------
function Resolve-Jdk {
    $candidates = @()
    if (Test-Path $JdkHintFile) {
        $hint = Get-Content $JdkHintFile -ErrorAction SilentlyContinue |
                Where-Object { $_ -and $_.Trim() } | Select-Object -First 1
        if ($hint) { $candidates += $hint.Trim() }
    }
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $candidates += @(
        (Join-Path $env:USERPROFILE '.jdks\ms-21.0.11'),
        (Join-Path $env:USERPROFILE '.jdks\openjdk-26.0.1'),
        'C:\Program Files\Java\jdk-26.0.1'
    )
    foreach ($c in $candidates) {
        if ($c -and (Test-Path (Join-Path $c 'bin\java.exe'))) { return $c.TrimEnd('\') }
    }
    $onPath = Get-Command 'java.exe' -ErrorAction SilentlyContinue
    if ($onPath) {
        $home = Split-Path -Parent (Split-Path -Parent $onPath.Source)
        if (Test-Path (Join-Path $home 'bin\javac.exe')) { return $home }
    }
    return $null
}

function Get-JavaMajor([string]$Jdk) {
    $out = & (Join-Path $Jdk 'bin\java.exe') -version 2>&1 | Out-String
    if ($out -match 'version\s+"(\d+)') { return [int]$Matches[1] }
    return 0
}

# ---------------------------------------------------------------------------
# 2. Maven
# ---------------------------------------------------------------------------
function Resolve-Maven {
    if (Test-Path $MavenLocal) { return $MavenLocal }
    $wrapperRoot = Join-Path $env:USERPROFILE '.m2\wrapper\dists'
    if (Test-Path $wrapperRoot) {
        $w = Get-ChildItem $wrapperRoot -Recurse -Filter 'mvn.cmd' -ErrorAction SilentlyContinue |
             Select-Object -First 1
        if ($w) { return $w.FullName }
    }
    $onPath = Get-Command 'mvn.cmd' -ErrorAction SilentlyContinue
    if ($onPath) { return $onPath.Source }
    return $null
}

# ---------------------------------------------------------------------------
# 3. Identification du Tomcat du projet (et uniquement de celui-ci)
# ---------------------------------------------------------------------------
function Get-TomcatProcess {
    $found = @()
    $all = Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue
    foreach ($p in $all) {
        $cl = $p.CommandLine
        if (-not $cl) { continue }
        if ($cl -match 'catalina\.(base|home)=' -and
            $cl.IndexOf($TomcatHome, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
            $found += $p
        }
    }
    return $found
}

function Test-PortOwnedByProject([int]$Port) {
    $owners = @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
                Select-Object -ExpandProperty OwningProcess -Unique)
    if ($owners.Count -eq 0) { return $false }
    $ours = @(Get-TomcatProcess | Select-Object -ExpandProperty ProcessId)
    foreach ($o in $owners) { if ($ours -contains [int]$o) { return $true } }
    return $false
}

function Wait-PortFree([int]$Port, [int]$Seconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        $busy = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
        if (-not $busy) { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

# ---------------------------------------------------------------------------
# Arret propre du Tomcat du projet uniquement
# ---------------------------------------------------------------------------
function Stop-ParkflowTomcat {
    $procs = @(Get-TomcatProcess)
    if ($procs.Count -eq 0) { Write-Ok 'Tomcat du projet : deja arrete'; return $true }

    $pids = @($procs | ForEach-Object { $_.ProcessId })
    Write-Note ("Tomcat du projet detecte (PID {0})" -f ($pids -join ', '))

    # a) Arret gracieux : port de shutdown Tomcat (8005), n'agit QUE sur cette instance
    if (Test-PortOwnedByProject $ShutdownPort) {
        try {
            $client = New-Object System.Net.Sockets.TcpClient
            $client.Connect('127.0.0.1', $ShutdownPort)
            $stream = $client.GetStream()
            $bytes  = [System.Text.Encoding]::ASCII.GetBytes("SHUTDOWN`r`n")
            $stream.Write($bytes, 0, $bytes.Length)
            $stream.Close(); $client.Close()
            Write-Note "signal SHUTDOWN envoye sur 127.0.0.1:$ShutdownPort"
        } catch {
            Write-Warn2 "port de shutdown injoignable : $($_.Exception.Message)"
        }
    } else {
        # b) Repli : catalina.bat stop, avec timeout pour ne pas bloquer
        $bat = Join-Path $TomcatHome 'bin\catalina.bat'
        if (Test-Path $bat) {
            Write-Note 'execution de catalina.bat stop ...'
            try {
                $p = Start-Process -FilePath $bat -ArgumentList 'stop' -PassThru -WindowStyle Hidden
                [void]$p.WaitForExit(20000)
            } catch {
                Write-Warn2 "catalina.bat stop a echoue : $($_.Exception.Message)"
            }
        }
    }

    # Attente de l'arret naturel
    $deadline = (Get-Date).AddSeconds(30)
    while ((Get-Date) -lt $deadline) {
        if (@(Get-TomcatProcess).Count -eq 0) {
            Write-Ok 'Tomcat du projet arrete proprement'
            return $true
        }
        Start-Sleep -Milliseconds 500
    }

    # Dernier recours : force, mais uniquement sur les PID identifies comme les notres
    $still = @(Get-TomcatProcess)
    foreach ($p in $still) {
        Write-Warn2 "arret force du PID $($p.ProcessId) (Tomcat du projet uniquement)"
        Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 2
    if (@(Get-TomcatProcess).Count -eq 0) { return $true }
    return $false
}

# ---------------------------------------------------------------------------
# Logs
# ---------------------------------------------------------------------------
function Get-TomcatLogDirectory { return (Join-Path $TomcatHome 'logs') }

function Show-StartupErrors {
    $dir = Get-TomcatLogDirectory
    if (-not (Test-Path $dir)) { return }
    $files = Get-ChildItem $dir -File -ErrorAction SilentlyContinue |
             Where-Object { $_.Name -match '^(catalina|localhost)\.' -and $_.Extension -eq '.log' } |
             Sort-Object LastWriteTime -Descending | Select-Object -First 2
    foreach ($f in $files) {
        $hits = Select-String -Path $f.FullName -Pattern 'SEVERE|GRAVE|Exception|ERROR' `
                              -ErrorAction SilentlyContinue | Select-Object -Last 20
        if ($hits) {
            Write-Host ''
            Write-Host "--- erreurs dans $($f.Name) ---" -ForegroundColor Red
            foreach ($h in $hits) { Write-Host "    $($h.Line)" -ForegroundColor Red }
        }
    }
}

function Show-RecentLogTail([int]$Lines = 15) {
    $dir = Get-TomcatLogDirectory
    if (-not (Test-Path $dir)) { return }
    $f = Get-ChildItem $dir -File -ErrorAction SilentlyContinue |
         Where-Object { $_.Name -match '^catalina\.' -and $_.Extension -eq '.log' } |
         Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($f) {
        Write-Host ''
        Write-Host "--- $($f.Name) (dernieres $Lines lignes) ---" -ForegroundColor DarkGray
        Get-Content $f.FullName -Tail $Lines -ErrorAction SilentlyContinue |
            ForEach-Object { Write-Host "    $_" -ForegroundColor DarkGray }
    }
}

# ===========================================================================
# DEBUT DU SCRIPT
# ===========================================================================
Write-Host ''
Write-Host '=====================================================' -ForegroundColor White
Write-Host '  ParkFlow - demarrage de l application' -ForegroundColor White
Write-Host '=====================================================' -ForegroundColor White
Write-Note "projet : $ProjectRoot"

# --- Verifications de base -------------------------------------------------
if (-not (Test-Path $TomcatHome)) { Stop-Fail "Tomcat introuvable : $TomcatHome (lancer d abord scripts\setup.ps1)" }
if (-not (Test-Path (Join-Path $TomcatHome 'bin\catalina.bat'))) { Stop-Fail "catalina.bat introuvable dans $TomcatHome" }

# --- 1. JDK ----------------------------------------------------------------
Write-Step '1/8  Recherche d un JDK 17 ou superieur'
$Jdk = Resolve-Jdk
if (-not $Jdk) { Stop-Fail 'Aucun JDK 17+ trouve. Installer un JDK ou renseigner tools\tomcat-jdk.txt' }
$major = Get-JavaMajor $Jdk
if ($major -lt 17) { Stop-Fail "JDK trop ancien (version $major) : $Jdk" }
Write-Ok "JDK $major - $Jdk"

# Variables d environnement partagees (build + Tomcat)
$env:JAVA_HOME     = $Jdk
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $TomcatHome
$env:CATALINA_OPTS = '-Dnet.bytebuddy.experimental=true -Dfile.encoding=UTF-8 -Duser.language=fr -Duser.country=FR'

# --- 2. Maven --------------------------------------------------------------
Write-Step '2/8  Recherche de Maven'
$Mvn = Resolve-Maven
if (-not $Mvn) { Stop-Fail 'Maven introuvable. Verifier tools\maven\apache-maven-3.9.15\bin\mvn.cmd' }
Write-Ok "Maven : $Mvn"

# --- 3. Arret d une eventuelle instance existante --------------------------
Write-Step '3/8  Arret du Tomcat du projet si necessaire'
[void](Stop-ParkflowTomcat)
if (-not (Wait-PortFree $HttpPort 20)) {
    $foreign = Get-NetTCPConnection -LocalPort $HttpPort -State Listen -ErrorAction SilentlyContinue |
               Select-Object -ExpandProperty OwningProcess -Unique
    $msg = "Le port $HttpPort est encore occupe par un processus etranger (PID {0}). " +
           "ParkFlow ne tue jamais un processus qui n est pas son Tomcat."
    Stop-Fail ($msg -f ($foreign -join ', '))
}
Write-Ok "port $HttpPort libre"

# --- 4. Build --------------------------------------------------------------
if ($SkipBuild) {
    Write-Step '4/8  Build : ignore (-SkipBuild)'
    if (-not (Test-Path $WarSource)) { Stop-Fail "-SkipBuild mais $WarSource introuvable" }
} else {
    Write-Step '4/8  Build Maven (mvn -B -DskipTests package)'
    & $Mvn -B -DskipTests package
    if ($LASTEXITCODE -ne 0) { Show-StartupErrors; Stop-Fail "mvn package a echoue (code $LASTEXITCODE)" }
    if (-not (Test-Path $WarSource)) { Stop-Fail "mvn termine mais $WarSource introuvable" }
}
$buildHash = (Get-FileHash $WarSource -Algorithm MD5 -ErrorAction Stop).Hash
Write-Ok "target\parking.war genere ($([Math]::Round((Get-Item $WarSource).Length/1KB)) Ko, MD5 $buildHash)"

# --- 5. Deploiement --------------------------------------------------------
Write-Step '5/8  Deploiement vers tools\tomcat\webapps'
$webapps = Join-Path $TomcatHome 'webapps'
if (-not (Test-Path $webapps)) { New-Item -ItemType Directory -Force -Path $webapps | Out-Null }

Copy-Item $WarSource $WarDeployed -Force -ErrorAction Stop
$deployedHash = (Get-FileHash $WarDeployed -Algorithm MD5 -ErrorAction Stop).Hash
if ($deployedHash -ne $buildHash) { Stop-Fail 'Le WAR copie ne correspond pas au WAR construit' }
Write-Ok 'parking.war copie et verifie (MD5 identique)'

# Le repertoire explose n est purge qu a present que le remplacement est pret
if (Test-Path $ExplodedDir) {
    Remove-Item $ExplodedDir -Recurse -Force -ErrorAction SilentlyContinue
    if (Test-Path $ExplodedDir) { Write-Warn2 'ancien repertoire explose non purge (sera remplace au demarrage)' }
    else { Write-Ok 'ancien deploiement explose purge' }
}

# --- 6. Demarrage ----------------------------------------------------------
Write-Step '6/8  Demarrage de Tomcat'
$startup = Join-Path $TomcatHome 'bin\startup.bat'
if (-not (Test-Path $startup)) { Stop-Fail "startup.bat introuvable : $startup" }
Start-Process -FilePath $startup -WindowStyle Hidden
Write-Note 'startup.bat lance (fenetre cachee, Tomcat tourne en arriere-plan)'

$ready = $false
$deadline = (Get-Date).AddSeconds($StartupTimeoutSec)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 2
    if (@(Get-TomcatProcess).Count -eq 0) { break }   # Tomcat est mort : sortir vite
    try {
        $r = Invoke-WebRequest -Uri $ContextUrl -UseBasicParsing -TimeoutSec 5 `
                               -MaximumRedirection 10 -ErrorAction Stop
        if ($r.StatusCode -eq 200) { $ready = $true; break }
    } catch {
        if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -in 301,302,303,307,308) {
            # redirection = le contexte est deja en service
            $ready = $true; break
        }
    }
}
if (-not $ready) {
    Show-StartupErrors
    Show-RecentLogTail 30
    Stop-Fail "Tomcat n a pas repondu en $StartupTimeoutSec s sur $ContextUrl"
}

# --- 7. Verification finale ------------------------------------------------
Write-Step '7/8  Verification HTTP'
try {
    $r = Invoke-WebRequest -Uri $ContextUrl -UseBasicParsing -TimeoutSec 15 -MaximumRedirection 10
    Write-Ok "GET $ContextUrl -> HTTP $($r.StatusCode) ($([Math]::Round($r.RawContentLength/1KB)) Ko)"
} catch {
    Show-StartupErrors
    Stop-Fail "la verification de $ContextUrl a echoue : $($_.Exception.Message)"
}

$loginUrl = 'http://localhost:8080/parking/login'
try {
    $l = Invoke-WebRequest -Uri $loginUrl -UseBasicParsing -TimeoutSec 15
    if ($l.Content -match 'login|mot de passe|password') { Write-Ok "page de connexion accessible -> $loginUrl" }
    else { Write-Warn2 "page $loginUrl repond HTTP $($l.StatusCode) mais ne ressemble pas a la page de connexion" }
} catch {
    Write-Warn2 "page de connexion inaccessible : $($_.Exception.Message)"
}

if (@(Get-TomcatProcess).Count -gt 0) {
    $pidNow = (Get-TomcatProcess | Select-Object -First 1).ProcessId
    Write-Ok "processus Tomcat actif (PID $pidNow)"
}

# --- 8. Ouverture du navigateur --------------------------------------------
Write-Step '8/8  Ouverture de Google Chrome'

function Find-Chrome {
    $candidates = @()
    try {
        $ap = Get-ItemProperty -Path 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\chrome.exe' -ErrorAction SilentlyContinue
        if ($ap -and $ap.'(default)') { $candidates += [string]$ap.'(default)' }
    } catch { }
    foreach ($base in @($env:ProgramFiles, ${env:ProgramFiles(x86)}, $env:LOCALAPPDATA)) {
        if ($base) { $candidates += (Join-Path $base 'Google\Chrome\Application\chrome.exe') }
    }
    $onPath = Get-Command -Name 'chrome.exe' -ErrorAction SilentlyContinue
    if ($onPath -and $onPath.Source) { $candidates += $onPath.Source }
    foreach ($c in $candidates) {
        if ($c -and (Test-Path -LiteralPath $c)) { return $c }
    }
    return $null
}

# Un seul onglet : si une instance Chrome porte deja l URL dans sa ligne de
# commande (lancement precedent effectue par ce script), rien n est ouvert.
$alreadyShown = $false
$chromeProcs = @(Get-CimInstance Win32_Process -Filter "Name='chrome.exe'" -ErrorAction SilentlyContinue)
foreach ($proc in $chromeProcs) {
    if ($proc.CommandLine -and
        $proc.CommandLine.IndexOf($ContextUrl, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
        $alreadyShown = $true
        break
    }
}

if ($alreadyShown) {
    Write-Ok "Google Chrome ouvre deja $ContextUrl - aucun onglet duplique"
} else {
    $chrome = Find-Chrome
    if (-not $chrome) {
        Write-Warn2 "Google Chrome introuvable - ouvrez la page manuellement : $ContextUrl"
    } else {
        try {
            # Pas de -Wait : le script se termine sans attendre Chrome et Tomcat
            # continue de tourner en arriere-plan.
            Start-Process -FilePath $chrome -ArgumentList $ContextUrl
            Write-Ok "Google Chrome ouvert sur $ContextUrl"
        } catch {
            Write-Warn2 "impossible d ouvrir Google Chrome : $($_.Exception.Message)"
        }
    }
}

Show-RecentLogTail 8

Write-Host ''
Write-Host '=====================================================' -ForegroundColor Green
Write-Host '  ParkFlow est demarre : http://localhost:8080/parking/' -ForegroundColor Green
Write-Host '  Comptes : anas@gmail.com / Admin@123' -ForegroundColor Green
Write-Host '  Arreter : executer la configuration "Stop ParkFlow"' -ForegroundColor Green
Write-Host '=====================================================' -ForegroundColor Green
Write-Host ''
exit 0
