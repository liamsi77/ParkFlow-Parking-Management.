#Requires -Version 5.1
<#
.SYNOPSIS
    ParkFlow - arret du Tomcat appartenant a ce projet uniquement.

.DESCRIPTION
    Identification stricte : un processus java.exe est considere comme celui de
    ParkFlow que si sa ligne de commande contient -Dcatalina.base= ou
    -Dcatalina.home= ET le chemin tools\tomcat de CE projet.

    Aucun autre processus Java (IDE, bases de donnees, services Windows) n'est
    touche, et aucun service Windows n'est modifie.

    Sequence :
      1. Signal SHUTDOWN gracieux sur le port 8005 (cible exclusivement cette instance)
      2. Attente de l'arret naturel (30 s)
      3. Repli : catalina.bat stop (avec timeout)
      4. Dernier recours : arret force DES SEULS PID identifies

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\stop-parkflow.ps1
#>
[CmdletBinding()]
param(
    [int]$GracefulTimeoutSec = 30
)

$ErrorActionPreference = 'Stop'

$ProjectRoot  = Split-Path -Parent $PSScriptRoot
$TomcatHome   = Join-Path $ProjectRoot 'tools\tomcat'
$HttpPort     = 8080
$ShutdownPort = 8005

function Write-Step([string]$Message) { Write-Host ''; Write-Host "==> $Message" -ForegroundColor Cyan }
function Write-Ok([string]$Message)   { Write-Host "    OK   $Message" -ForegroundColor Green }
function Write-Note([string]$Message) { Write-Host "    -    $Message" -ForegroundColor Gray }
function Write-Warn2([string]$Message){ Write-Host "    !!   $Message" -ForegroundColor Yellow }

# --- Identification stricte du Tomcat du projet -----------------------------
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

function Test-ListeningPort([int]$Port) {
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

Write-Host ''
Write-Host '=====================================================' -ForegroundColor White
Write-Host '  ParkFlow - arret du serveur' -ForegroundColor White
Write-Host '=====================================================' -ForegroundColor White
Write-Note "Tomcat cible : $TomcatHome"

if (-not (Test-Path $TomcatHome)) {
    Write-Warn2 "introuvable : $TomcatHome - rien a arreter"
    exit 0
}

# --- Inventaire : combien de processus sont les notres ? --------------------
$ours = @(Get-TomcatProcess)
$allJava = @(Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue)

if ($ours.Count -eq 0) {
    Write-Ok 'Aucun Tomcat ParkFlow en cours d execution.'
    Write-Note ("({0} autre(s) processus Java ont ete identifies comme etrangers et ignores)" -f $allJava.Count)
    exit 0
}

Write-Step ("1/3  Tomcat ParkFlow detecte : PID {0}" -f (($ours | ForEach-Object { $_.ProcessId }) -join ', '))
Write-Note ("({0} processus Java au total sur la machine - les autres sont ignores)" -f $allJava.Count)

# --- 1. Arret gracieux via le port de shutdown (specifique a cette instance)
if (Test-ListeningPort $ShutdownPort) {
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $client.Connect('127.0.0.1', $ShutdownPort)
        $stream = $client.GetStream()
        $bytes  = [System.Text.Encoding]::ASCII.GetBytes("SHUTDOWN`r`n")
        $stream.Write($bytes, 0, $bytes.Length)
        $stream.Close(); $client.Close()
        Write-Ok "signal SHUTDOWN envoye sur 127.0.0.1:$ShutdownPort"
    } catch {
        Write-Warn2 "port de shutdown injoignable : $($_.Exception.Message)"
    }
} else {
    Write-Note "port $ShutdownPort non ecoute, passage a catalina.bat stop"
}

Write-Step "2/3  Attente de l arret naturel ($GracefulTimeoutSec s)"
$deadline = (Get-Date).AddSeconds($GracefulTimeoutSec)
$stopped = $false
while ((Get-Date) -lt $deadline) {
    if (@(Get-TomcatProcess).Count -eq 0) { $stopped = $true; break }
    Start-Sleep -Milliseconds 500
}
if ($stopped) { Write-Ok 'Tomcat arrete proprement' }

# --- 2. Repli : catalina.bat stop ------------------------------------------
if (-not $stopped) {
    $bat = Join-Path $TomcatHome 'bin\catalina.bat'
    if (Test-Path $bat) {
        Write-Step '2b/3  Repli : catalina.bat stop'
        $env:CATALINA_HOME = $TomcatHome
        $env:CATALINA_BASE = $TomcatHome
        try {
            $p = Start-Process -FilePath $bat -ArgumentList 'stop' -PassThru -WindowStyle Hidden
            [void]$p.WaitForExit(20000)
        } catch {
            Write-Warn2 "catalina.bat stop a echoue : $($_.Exception.Message)"
        }
        $deadline2 = (Get-Date).AddSeconds(20)
        while ((Get-Date) -lt $deadline2) {
            if (@(Get-TomcatProcess).Count -eq 0) { $stopped = $true; break }
            Start-Sleep -Milliseconds 500
        }
        if ($stopped) { Write-Ok 'Tomcat arrete via catalina.bat stop' }
    }
}

# --- 3. Dernier recours : force, mais uniquement nos PID --------------------
if (-not $stopped) {
    Write-Step '3/3  Arret force (uniquement les PID ParkFlow)'
    foreach ($proc in @(Get-TomcatProcess)) {
        Write-Warn2 "Stop-Process -Id $($proc.ProcessId)  (PID du Tomcat ParkFlow)"
        Stop-Process -Id $proc.ProcessId -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 3
    $stopped = (@(Get-TomcatProcess).Count -eq 0)
}

# --- Bilan -----------------------------------------------------------------
Write-Host ''
if ($stopped) {
    if (Test-ListeningPort $HttpPort) {
        $owner = (Get-NetTCPConnection -LocalPort $HttpPort -State Listen -ErrorAction SilentlyContinue |
                  Select-Object -First 1 -ExpandProperty OwningProcess)
        Write-Warn2 "ParkFlow est arrete, mais le port $HttpPort est encore ecoute (PID $owner) - processus etranger, non touche."
    } else {
        Write-Ok "ParkFlow arrete. Port $HttpPort libere."
    }
    $left = @(Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue)
    Write-Note ("({0} processus Java restants sur la machine, aucun n a ete modifie)" -f $left.Count)
    Write-Host ''
    exit 0
} else {
    Write-Host ''
    Write-Host 'ECHEC : le Tomcat ParkFlow ne souhaite pas s arreter.' -ForegroundColor Red
    Write-Host '        Verifier tools\tomcat\logs\catalina.*.log' -ForegroundColor Red
    exit 1
}
