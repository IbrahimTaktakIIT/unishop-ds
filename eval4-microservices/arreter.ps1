# Arrête uniquement les processus lancés par demarrer.ps1.
param([string]$Service = '*')
$run = Join-Path $PSScriptRoot 'run'
foreach ($fichier in Get-ChildItem $run -Filter "$Service.pid" -ErrorAction SilentlyContinue) {
    $id = [int](Get-Content $fichier.FullName)
    $p = Get-CimInstance Win32_Process -Filter "ProcessId=$id"
    if ($p -and $p.CommandLine -like "*$($fichier.BaseName)-1.0.0.jar*") {
        Stop-Process -Id $id -Force
        Write-Host "$($fichier.BaseName) arrêté (processus $id)"
    }
    Remove-Item $fichier.FullName
}
