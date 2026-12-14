<#
  Reconstruit UniShop-corrige.war : mêmes JSP et ressources que le WAR fourni,
  classes recompilées depuis .\src contre la vraie API Servlet de Tomcat.
  Aucun Maven ni téléchargement nécessaire.

    .\reconstruire-war.ps1 -TomcatHome "C:\apache-tomcat-11.0.27"
#>
param([Parameter(Mandatory)] [string] $TomcatHome)
$ErrorActionPreference = "Stop"

$api = "$TomcatHome\lib\servlet-api.jar"
if (-not (Test-Path $api)) { throw "servlet-api.jar introuvable dans $TomcatHome\lib" }
if ($env:JAVA_HOME) { $bin = "$env:JAVA_HOME\bin" } else { $bin = Split-Path (Get-Command javac).Source }

$out = Join-Path $env:TEMP "unishop-classes"
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\WEB-INF\classes" | Out-Null

$sources = Get-ChildItem "$PSScriptRoot\src" -Recurse -Filter *.java | ForEach-Object FullName
& "$bin\javac.exe" -encoding UTF-8 --release 17 -cp $api -d "$out\WEB-INF\classes" $sources
if ($LASTEXITCODE -ne 0) { throw "La compilation a échoué" }

$war = "$PSScriptRoot\UniShop-corrige.war"
Copy-Item "$PSScriptRoot\UniShop.war" $war -Force
& "$bin\jar.exe" uf $war -C $out "WEB-INF/classes/tn"
Remove-Item -Recurse -Force $out
Write-Host "Créé : $war"
