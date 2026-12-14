# Construit et démarre les trois services, chacun dans son processus Java.
# Exemple : .\demarrer.ps1 -DbPort 3307
# Un seul service : .\demarrer.ps1 -Service catalogue-service
param(
    [string]$DbHost = 'localhost',
    [int]$DbPort = 3306,
    [switch]$SansConstruction,
    [string]$Service = '*'
)
$ErrorActionPreference = 'Stop'
$run = Join-Path $PSScriptRoot 'run'
New-Item -ItemType Directory -Force $run | Out-Null

$services = @(
    @{ Nom = 'catalogue-service'; Port = 8081; Base = 'unishop_catalogue' },
    @{ Nom = 'commande-service';  Port = 8082; Base = 'unishop_commandes' },
    @{ Nom = 'gateway';           Port = 8888; Base = $null }
)
$services = @($services | Where-Object { $_.Nom -like $Service })

foreach ($s in $services) {
    if (Get-NetTCPConnection -State Listen -LocalPort $s.Port -ErrorAction SilentlyContinue) {
        throw "Le port $($s.Port) ($($s.Nom)) est déjà utilisé."
    }
}

foreach ($s in $services) {
    $dossier = Join-Path $PSScriptRoot $s.Nom
    $jar = Join-Path $dossier "target\$($s.Nom)-1.0.0.jar"
    if (-not $SansConstruction) {
        Push-Location $dossier
        try { & .\mvnw.cmd -q -B package; if ($LASTEXITCODE -ne 0) { throw "Construction de $($s.Nom) échouée." } }
        finally { Pop-Location }
    }
    if (-not (Test-Path $jar)) { throw "JAR introuvable : $jar" }

    $env:DB_URL = if ($s.Base) { "jdbc:mysql://${DbHost}:$DbPort/$($s.Base)?useSSL=false&allowPublicKeyRetrieval=true" } else { $null }
    $journal = Join-Path $run "$($s.Nom).log"
    $p = Start-Process java -ArgumentList '-jar', "`"$jar`"" -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $journal -RedirectStandardError (Join-Path $run "$($s.Nom).err")
    Set-Content (Join-Path $run "$($s.Nom).pid") $p.Id

    $limite = (Get-Date).AddSeconds(90)
    while (-not (Get-NetTCPConnection -State Listen -LocalPort $s.Port -ErrorAction SilentlyContinue)) {
        if ($p.HasExited -or (Get-Date) -gt $limite) {
            Get-Content $journal -Tail 20
            throw "$($s.Nom) n'a pas démarré (journal : $journal)."
        }
        Start-Sleep -Seconds 1
    }
    Write-Host "$($s.Nom) prêt sur le port $($s.Port) (processus $($p.Id))"
}
$env:DB_URL = $null
Write-Host "Point d'entrée des clients : http://localhost:8888"
