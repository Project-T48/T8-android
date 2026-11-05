<#
  Android Lint hors ligne, sans Gradle : le lint autonome du SDK (cmdline-tools\latest\bin\lint.bat).

  `:app:lintDebug` a besoin de lint-gradle à la version de l'AGP (32.4.1 pour l'AGP 9.4.1) et ne tourne pas tant qu'elle
  n'est pas en cache. Ce script en tient lieu : il décrit le module à lint (manifeste, ressources, sources, classes
  compilées) et rend les constats groupés par règle, en 15 secondes environ.

  Ce qu'il ne voit PAS : les bibliothèques (androidx, Material, Glide, Media3). D'où le bruit écarté par défaut :
    MissingClass     toute classe de bibliothèque citée dans un layout
    UnusedResources  ViewBinding et classes de bibliothèques non résolus : l'usage n'est pas vu
    MissingVersion   versionCode/versionName sont posés par Gradle
    Typos            le dictionnaire est anglais, les chaînes par défaut sont françaises
    DataExtractionRules  allowBackup="false" coupe déjà la sauvegarde des API 29 et 30
  Les contrôles qui ont besoin des bibliothèques (NewApi, cycle de vie, API dépréciées…) ne tournent donc pas ici : ils
  attendent un `lintDebug` complet. Le rapport complet reste dans -Out (lint-report.xml / .txt).

  Utilisation (PowerShell, depuis la racine de T8-android) :
    # Gradle (pas le lint) doit tourner sous le JDK d'Android Studio, pas sous le JDK 27 : le Groovy de Gradle 9.6 ne
    # sait pas relire un script de build avec des classes en version 71 (« Unsupported class file major version 71 »)
    $env:JAVA_HOME = 'C:\Users\Administrateur\AppData\Local\Programs\Android Studio\jbr'
    .\gradlew.bat :app:compileDebugJavaWithJavac --offline   # une fois : le lint lit les classes compilées
    .\tools\lint-offline.ps1                                 # constats utiles
    .\tools\lint-offline.ps1 -All                            # tout, bruit compris
#>
param(
    [string]$Out = (Join-Path $env:TEMP 't8-lint'),
    [switch]$All
)
$ErrorActionPreference = 'Stop'

$root = Split-Path $PSScriptRoot -Parent
$app  = Join-Path $root 'app'
$props = Join-Path $root 'local.properties'
$sdkLine = Get-Content $props | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
if (-not $sdkLine) { throw "sdk.dir absent de $props" }
$sdk = ($sdkLine -replace '^sdk\.dir=', '') -replace '\\\\', '\' -replace '\\:', ':'
$lint = Join-Path $sdk 'cmdline-tools\latest\bin\lint.bat'
if (-not (Test-Path $lint)) { throw "lint.bat absent : $lint (sdkmanager --install 'cmdline-tools;latest')" }

if (-not $env:JAVA_HOME -and (Test-Path 'C:\Program Files\Java\jdk-27.0.1')) { $env:JAVA_HOME = 'C:\Program Files\Java\jdk-27.0.1' }

$classes = Join-Path $app 'build\intermediates\javac\debug\compileDebugJavaWithJavac\classes'
if (-not (Test-Path $classes)) { throw "classes compilées absentes : lancer d'abord .\gradlew.bat :app:compileDebugJavaWithJavac --offline" }

# minSdk et targetSdk sont dans app\build.gradle : le lint autonome ne les lit que dans le manifeste
$gradle = Get-Content (Join-Path $app 'build.gradle') -Raw
$min = [regex]::Match($gradle, 'minSdk\s+(\d+)').Groups[1].Value
$target = [regex]::Match($gradle, 'targetSdk\s+(\d+)').Groups[1].Value
$compile = [regex]::Match($gradle, 'compileSdk\s+(\d+)').Groups[1].Value

New-Item -ItemType Directory -Force $Out | Out-Null
$manifest = Get-Content (Join-Path $app 'src\main\AndroidManifest.xml') -Raw -Encoding UTF8
if ($manifest -notmatch '<uses-sdk') {
    $manifest = $manifest -replace '(<manifest[^>]*>)', "`$1`n    <uses-sdk android:minSdkVersion=`"$min`" android:targetSdkVersion=`"$target`" />"
}
$utf8 = New-Object Text.UTF8Encoding $false
[IO.File]::WriteAllText((Join-Path $Out 'AndroidManifest.xml'), $manifest, $utf8)

$sdkSlash = $sdk -replace '\\', '/'
$descriptor = @"
<?xml version="1.0" encoding="UTF-8"?>
<project>
  <sdk dir="$sdkSlash"/>
  <module name="app" android="true" library="false" compile-sdk-version="$compile">
    <manifest file="$(Join-Path $Out 'AndroidManifest.xml')" />
    <resource file="$(Join-Path $app 'src\main\res')" />
    <src file="$(Join-Path $app 'src\main\java')" />
    <classes file="$classes" />
  </module>
</project>
"@
[IO.File]::WriteAllText((Join-Path $Out 'lint-project.xml'), $descriptor, $utf8)

& $lint --project (Join-Path $Out 'lint-project.xml') --text (Join-Path $Out 'lint-report.txt') `
    --xml (Join-Path $Out 'lint-report.xml') --quiet 2>&1 | Where-Object { $_ -notmatch '^(WARNING|Java HotSpot)' }

[xml]$report = Get-Content (Join-Path $Out 'lint-report.xml') -Encoding UTF8
$noise = 'MissingClass', 'UnusedResources', 'MissingVersion', 'Typos', 'DataExtractionRules'
$issues = @($report.issues.issue)
"{0} constats au total (rapport : {1})" -f $issues.Count, $Out
$shown = if ($All) { $issues } else { $issues | Where-Object { $_.id -notin $noise } }
if (-not $All) {
    $hidden = $issues | Where-Object { $_.id -in $noise } | Group-Object id | ForEach-Object { "$($_.Name) x$($_.Count)" }
    "écartés comme bruit de classpath : " + ($hidden -join ', ')
}
foreach ($i in $shown) {
    $loc = $i.location | Select-Object -First 1
    $file = ($loc.file -replace '.*\\app\\src\\main\\', '')
    $msg = ($i.message -replace '\s+', ' ')
    '{0,-8} {1,-22} {2}:{3}  {4}' -f $i.severity, $i.id, $file, $loc.line, $msg.Substring(0, [Math]::Min(140, $msg.Length))
}
