<#
  Déploie UniShop.war sur une instance Tomcat ISOLÉE (CATALINA_BASE dans .\instance).
  L'installation Tomcat existante n'est pas modifiée.

  Exemple :
    .\deployer.ps1 -TomcatHome "C:\apache-tomcat-11.0.27" -DbPort 3306 -DbPassword "motdepasse"

  -SansPilote / -SansConfig servent à reproduire les deux erreurs du compte rendu.
#>
param(
    [Parameter(Mandatory)] [string] $TomcatHome,
    [int]    $HttpPort = 8080,
    [string] $DbHost = "localhost",
    [int]    $DbPort = 3306,
    [string] $DbUser = "unishop_user",
    [string] $DbPassword = "",
    [string] $ConnectorJar = "",
    [string] $Instance = "",
    [switch] $SansPilote,
    [switch] $SansConfig,
    [string] $War = ""
)
$ErrorActionPreference = "Stop"
# Valeurs par défaut calculées ici : sous PowerShell 5.1, $PSScriptRoot est vide dans param() avec -File.
if (-not $Instance) { $Instance = Join-Path $PSScriptRoot "instance" }
if (-not $War) { $War = Join-Path $PSScriptRoot "UniShop.war" }

if (-not (Test-Path "$TomcatHome\bin\catalina.bat")) { throw "Tomcat introuvable dans $TomcatHome" }
if (-not $env:JAVA_HOME -and -not $env:JRE_HOME) {
    $javac = (Get-Command javac -ErrorAction Stop).Source
    $env:JAVA_HOME = Split-Path (Split-Path $javac)
}

# 1. Instance neuve : conf copiée, dossiers vides
if (Test-Path $Instance) { Remove-Item -Recurse -Force $Instance }
foreach ($d in "bin","conf","lib","logs","temp","webapps","work") { New-Item -ItemType Directory -Force "$Instance\$d" | Out-Null }
Copy-Item "$TomcatHome\conf\*" "$Instance\conf" -Recurse -Force
# Un setenv.bat dans CATALINA_BASE remplace celui de TomcatHome, qui peut contenir
# les chemins d'une autre machine (JAVA_HOME, CATALINA_HOME en dur).
Set-Content "$Instance\bin\setenv.bat" "rem instance UniShop : environnement fourni par deployer.ps1" -Encoding ASCII

# 2. Port HTTP (et port d'arrêt désactivé)
$server = Get-Content "$Instance\conf\server.xml" -Raw -Encoding UTF8
$server = $server -replace '<Server port="\d+"', '<Server port="-1"'
$server = $server -replace '<Connector port="8080"', "<Connector port=`"$HttpPort`""
[IO.File]::WriteAllText("$Instance\conf\server.xml", $server)

# 3. Pilote MySQL (absent du WAR fourni)
if (-not $SansPilote) {
    if (-not $ConnectorJar) {
        $ConnectorJar = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\mysql\mysql-connector-j" -Recurse -Filter "mysql-connector-j-*.jar" -ErrorAction SilentlyContinue |
            Where-Object Name -notmatch "sources" | Sort-Object Name | Select-Object -Last 1 -ExpandProperty FullName
    }
    if (-not $ConnectorJar) { throw "Pilote MySQL introuvable : préciser -ConnectorJar" }
    Copy-Item $ConnectorJar "$Instance\lib"
}

# 4. WAR : on déploie une copie, avec db.properties renseigné
Copy-Item $War "$Instance\webapps\UniShop.war"
if (-not $SansConfig) {
    $tmp = "$Instance\temp\cfg"
    New-Item -ItemType Directory -Force "$tmp\WEB-INF\classes" | Out-Null
    $props = "db.url=jdbc:mysql://${DbHost}:${DbPort}/unishop_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`ndb.user=$DbUser`ndb.password=$DbPassword`n"
    [IO.File]::WriteAllText("$tmp\WEB-INF\classes\db.properties", $props)
    & "$env:JAVA_HOME\bin\jar.exe" uf "$Instance\webapps\UniShop.war" -C $tmp "WEB-INF/classes/db.properties"
    Remove-Item -Recurse -Force $tmp
}

Write-Host "Application : http://localhost:$HttpPort/UniShop/produits   (Ctrl+C pour arrêter)"
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $Instance
& "$TomcatHome\bin\catalina.bat" run
