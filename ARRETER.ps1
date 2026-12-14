# Arrete uniquement les programmes lances par DEMARRER.ps1.
$ici = $PSScriptRoot
$run = Join-Path $ici 'run'

& "$ici\eval4-microservices\arreter.ps1"

function Stop-Si($processus, [string]$motif, [string]$nom) {
    if ($processus -and $processus.CommandLine -like "*$motif*") {
        Stop-Process -Id $processus.ProcessId -Force
        Wait-Process -Id $processus.ProcessId -Timeout 30 -ErrorAction SilentlyContinue
        Write-Host "$nom arrete"
    }
}
function Get-Lance([string]$nom) {
    $fichier = Join-Path $run "$nom.pid"
    if (Test-Path $fichier) {
        Get-CimInstance Win32_Process -Filter "ProcessId=$([int](Get-Content $fichier))"
        Remove-Item $fichier
    }
}

Stop-Si (Get-Lance 'unishop-api') 'unishop-api-1.0.0.jar' 'API REST'
Stop-Si (Get-Lance 'orchestrateur') 'unishop-orchestrator-1.0.0.jar' 'Orchestrateur'

# Tomcat : le processus Java porte le dossier de l'instance isolee dans sa ligne de commande
$instance = Join-Path $ici 'eval1-deploiement\instance'
Get-CimInstance Win32_Process -Filter "Name='java.exe'" | ForEach-Object { Stop-Si $_ $instance 'Tomcat' }
Stop-Si (Get-Lance 'tomcat') 'deployer.ps1' 'Script Tomcat'

# MySQL en dernier : seulement celui qui utilise le dossier de demonstration, et proprement.
# Sous Windows mysqld tourne en deux processus : on les cherche par ce dossier, pas par un seul numero.
$donnees = Join-Path $run 'mysql'
function Get-MySqlDemo {
    Get-CimInstance Win32_Process -Filter "Name='mysqld.exe'" | Where-Object { $_.CommandLine -like "*$donnees*" }
}
if (Get-MySqlDemo) {
    & 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqladmin.exe' '--host=127.0.0.1' '--port=3399' '--user=root' shutdown
    $limite = (Get-Date).AddSeconds(60)
    while ((Get-MySqlDemo) -and (Get-Date) -lt $limite) { Start-Sleep -Seconds 1 }
    Write-Host 'MySQL de demonstration arrete'
}
Remove-Item (Join-Path $run 'mysql.pid') -ErrorAction SilentlyContinue
