# Demarre tout le projet sur ce PC avec une base MySQL de demonstration (port 3399, dossier run\).
# Le MySQL habituel de la machine n'est pas touche. Arret : ARRETER.bat
param(
    [switch]$SansNavigateur,
    [switch]$Reset,   # repartir d'une base neuve
    [string]$TomcatHome = "$env:USERPROFILE\OneDrive\Bureau\apache-tomcat-11.0.27\apache-tomcat-11.0.27"
)
$ErrorActionPreference = 'Stop'
$ici = $PSScriptRoot
$run = Join-Path $ici 'run'
$mysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
New-Item -ItemType Directory -Force $run | Out-Null

function Test-Port([int]$port) { [bool](Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) }

function Wait-Port([int]$port, $processus, [string]$nom, [string]$journal) {
    $limite = (Get-Date).AddSeconds(150)
    while (-not (Test-Port $port)) {
        if ($processus.HasExited -or (Get-Date) -gt $limite) {
            Get-Content $journal -Tail 15 -ErrorAction SilentlyContinue
            throw "$nom n'a pas demarre. Journal : $journal"
        }
        Start-Sleep -Seconds 1
    }
    Write-Host "  OK  $nom (port $port)"
}

function Start-Jar([string]$nom, [string]$jar, [int]$port, [string]$dbUrl) {
    if (-not (Test-Path $jar)) {
        $projet = Split-Path (Split-Path $jar)
        Write-Host "  Construction de $nom (premiere fois : Maven est telecharge)..."
        Push-Location $projet
        try { & .\mvnw.cmd -q -B package -DskipTests; if ($LASTEXITCODE -ne 0) { throw "Construction de $nom echouee." } }
        finally { Pop-Location }
    }
    $dossier = Join-Path $run $nom
    New-Item -ItemType Directory -Force $dossier | Out-Null
    $env:DB_URL = $dbUrl
    $p = Start-Process java -ArgumentList '-jar', "`"$jar`"" -WorkingDirectory $dossier -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput "$dossier\journal.log" -RedirectStandardError "$dossier\erreurs.log"
    $env:DB_URL = $null
    Set-Content "$run\$nom.pid" $p.Id
    Wait-Port $port $p $nom "$dossier\journal.log"
}

$occupes = 3399, 8081, 8082, 8088, 8090, 8095, 8888 | Where-Object { Test-Port $_ }
if ($occupes) { throw "Ports deja utilises : $($occupes -join ', '). Lancez ARRETER.bat d'abord." }

Write-Host "1/4  Base de donnees de demonstration"
$donnees = Join-Path $run 'mysql'
$pret = Join-Path $run 'base-chargee.txt'
if ($Reset) { Remove-Item -Recurse -Force $donnees, $pret, (Join-Path $run 'orchestrateur') -ErrorAction SilentlyContinue }
if (-not (Test-Path $pret)) {
    Remove-Item -Recurse -Force $donnees -ErrorAction SilentlyContinue
    $init = Start-Process "$mysqlBin\mysqld.exe" -ArgumentList '--no-defaults', '--initialize-insecure', "--datadir=`"$donnees`"" `
        -Wait -PassThru -WindowStyle Hidden -RedirectStandardError "$run\mysql-init.log"
    if ($init.ExitCode -ne 0) { throw "Initialisation de MySQL echouee : $run\mysql-init.log" }
}
$mysqld = Start-Process "$mysqlBin\mysqld.exe" -PassThru -WindowStyle Hidden -RedirectStandardError "$run\mysql.log" `
    -ArgumentList '--no-defaults', "--datadir=`"$donnees`"", '--port=3399', '--bind-address=127.0.0.1', '--mysqlx=0', '--console'
Set-Content "$run\mysql.pid" $mysqld.Id
Wait-Port 3399 $mysqld 'MySQL de demonstration' "$run\mysql.log"
if (-not (Test-Path $pret)) {
    foreach ($script in 'eval1-deploiement\unishop_db.sql', 'eval1-deploiement\preparer-base.sql', 'eval4-microservices\base.sql') {
        $chemin = (Join-Path $ici $script) -replace '\\', '/'
        # entre guillemets : sinon PowerShell 5.1 coupe l'adresse au premier point
        & "$mysqlBin\mysql.exe" '--host=127.0.0.1' '--port=3399' '--user=root' '--default-character-set=utf8mb4' -e "source $chemin"
        if ($LASTEXITCODE -ne 0) { throw "Chargement de $script echoue." }
    }
    Set-Content $pret (Get-Date)
}

Write-Host "2/4  Evaluation 1 : application d'origine sur Tomcat"
$tomcat = $false
if (Test-Path "$TomcatHome\bin\catalina.bat") {
    $args1 = "-NoProfile -File `"$ici\eval1-deploiement\deployer.ps1`" -TomcatHome `"$TomcatHome`" -HttpPort 8088 " +
             "-DbHost 127.0.0.1 -DbPort 3399 -DbPassword unishop_pwd -War `"$ici\eval1-deploiement\UniShop-corrige.war`""
    $t = Start-Process powershell -ArgumentList $args1 -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput "$run\tomcat.log" -RedirectStandardError "$run\tomcat-erreurs.log"
    Set-Content "$run\tomcat.pid" $t.Id
    Wait-Port 8088 $t 'Tomcat' "$run\tomcat-erreurs.log"
    $tomcat = $true
} else {
    Write-Host "  Tomcat introuvable : evaluation 1 ignoree (option -TomcatHome)."
}

Write-Host "3/4  Evaluations 2 et 3 : API REST et orchestrateur BPMN"
Start-Jar 'unishop-api' "$ici\eval2-api-rest\unishop-api\target\unishop-api-1.0.0.jar" 8090 `
    'jdbc:mysql://127.0.0.1:3399/unishop_db?useSSL=false&allowPublicKeyRetrieval=true'
Start-Jar 'orchestrateur' "$ici\eval3-soa-bpmn\unishop-orchestrator\target\unishop-orchestrator-1.0.0.jar" 8095 $null

Write-Host "4/4  Evaluation 4 : microservices"
& "$ici\eval4-microservices\demarrer.ps1" -DbHost 127.0.0.1 -DbPort 3399 `
    -SansConstruction:(Test-Path "$ici\eval4-microservices\gateway\target\gateway-1.0.0.jar")

$pages = [ordered]@{
    'Eval 1  boutique (pages web)'    = 'http://localhost:8088/UniShop/produits'
    'Eval 2  API REST (Swagger)'      = 'http://localhost:8090/swagger-ui.html'
    'Eval 3  processus BPMN (Camunda)' = 'http://localhost:8095/camunda/app/tasklist/default/'
    'Eval 4  passerelle'              = 'http://localhost:8888/api/produits'
}
if (-not $tomcat) { $pages.Remove('Eval 1  boutique (pages web)') }
Write-Host ""
Write-Host "Tout est demarre :"
foreach ($nom in $pages.Keys) { Write-Host ("  {0,-34} {1}" -f $nom, $pages[$nom]) }
Write-Host "Connexion Camunda : voir camunda.bpm.admin-user dans application.properties (evaluation 3)."
Write-Host "Pour tout arreter : ARRETER.bat"
if (-not $SansNavigateur) { foreach ($url in $pages.Values) { Start-Process $url } }
