<#
  Les émulateurs de la semaine de test : les démarrer vite, y installer T8, garder leurs journaux, les arrêter.

  Pourquoi ce script plutôt que le bouton d'Android Studio
    Un démarrage à froid prend 100 à 130 s sur cette machine (mesuré le 2026-11-10 : api29 109 s, api36.1 105 s) ;
    un démarrage depuis un instantané, 3 à 15 s. Tout l'enjeu est de ne jamais repartir à froid :
      - « demarrer » repart de l'instantané de démarrage rapide (default_boot) ; « arreter » ferme proprement, ce
        qui l'enregistre de nouveau. Fermer la fenêtre de l'émulateur fait de même ; tuer le processus, non.
      - « figer » enregistre en plus un état prêt sous un nom (T8 installé, compte connecté) ; « revenir » y ramène
        un émulateur lancé, en quelques secondes : chaque session de test peut repartir du même point.
    Ce qui provoque un démarrage à froid : la première fois qu'un émulateur démarre, une mise à jour de l'émulateur
    ou d'une image système (les instantanés deviennent illisibles), un changement de réglage de l'AVD (mémoire,
    caméra…). Pendant la semaine de test : pas de mise à jour du SDK.

    Ne JAMAIS lancer un émulateur avec -snapshot <nom> -no-snapshot-save (essayé le 2026-11-10) : la mémoire de
    l'émulateur s'écrit alors directement dans le fichier de l'instantané, qui n'est pas réenregistré à la fermeture,
    et l'émulateur le jette (ram.img supprimé) : le démarrage suivant repart à froid, ou reste bloqué.

  Utilisation (PowerShell, depuis la racine de T8-android)
    .\tools\emulateurs.ps1                                   # état : AVD, émulateurs lancés, instantanés
    .\tools\emulateurs.ps1 demarrer api29-small,api36.1-medium
    .\tools\emulateurs.ps1 demarrer -Tous                    # les trois
    .\tools\emulateurs.ps1 demarrer api33-big -SansFenetre    # sans fenêtre (essais automatiques)
    .\tools\emulateurs.ps1 installer                         # le dernier APK debug, sur chaque appareil branché
    .\tools\emulateurs.ps1 lancer                            # ouvre T8 sur chaque appareil
    .\tools\emulateurs.ps1 journaux                          # logcat de chaque appareil dans tools\journaux\<date>\
    .\tools\emulateurs.ps1 journaux -Historique              # idem, avec tout le tampon de l'appareil
    .\tools\emulateurs.ps1 figer t8-pret                     # enregistre l'état de chaque émulateur lancé
    .\tools\emulateurs.ps1 revenir t8-pret                   # ramène chaque émulateur lancé à cet état
    .\tools\emulateurs.ps1 arreter                           # arrête les émulateurs (et les journaux)

  Le téléphone branché en USB (adb) reçoit aussi « installer », « lancer » et « journaux ».
#>
param(
    [Parameter(Position = 0)]
    [ValidateSet('etat', 'demarrer', 'installer', 'lancer', 'journaux', 'figer', 'revenir', 'arreter')]
    [string]$Action = 'etat',
    # les AVD (demarrer) ou le nom de l'instantané (figer, revenir)
    [Parameter(Position = 1)]
    [string[]]$Cible,
    # demarrer : sans fenêtre ni son
    [switch]$SansFenetre,
    # demarrer : sans instantané (après un changement de réglage, ou pour vérifier un démarrage complet)
    [switch]$AFroid,
    # demarrer : tous les AVD
    [switch]$Tous,
    # demarrer : délai d'attente du démarrage, en secondes
    [int]$Attente = 300,
    # journaux : tout le tampon de l'appareil, et pas seulement les lignes à partir de maintenant
    [switch]$Historique
)
$ErrorActionPreference = 'Stop'

$root = Split-Path $PSScriptRoot -Parent
$props = Join-Path $root 'local.properties'
$sdk = $env:ANDROID_HOME
if (Test-Path $props) {
    $sdkLine = Get-Content $props | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
    if ($sdkLine) { $sdk = ($sdkLine -replace '^sdk\.dir=', '') -replace '\\\\', '\' -replace '\\:', ':' }
}
if (-not $sdk -or -not (Test-Path $sdk)) { throw "SDK Android introuvable (sdk.dir de local.properties, ou ANDROID_HOME)" }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulator = Join-Path $sdk 'emulator\emulator.exe'
$package = 'com.project_t48.t8.main_class'
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$logRoot = Join-Path $PSScriptRoot 'journaux'

function Avds { & $emulator -list-avds 2>$null | Where-Object { $_ -and $_ -notmatch '^(INFO|WARNING|ERROR)' } }

# Un port fixe par AVD, dans l'ordre de la liste : le nom d'appareil (emulator-5554…) ne change pas d'une fois à l'autre
function PortOf([string]$avd) {
    $all = @(Avds)
    $i = [array]::IndexOf($all, $avd)
    if ($i -lt 0) { throw "AVD inconnu : $avd (connus : $($all -join ', '))" }
    return 5554 + 2 * $i
}

# Les appareils prêts, émulateurs et téléphone : @{ Serial; Avd }
function Devices {
    & $adb start-server *> $null
    foreach ($line in (& $adb devices)) {
        if ($line -match '^(\S+)\s+device$') {
            $serial = $Matches[1]
            $name = $null
            if ($serial -like 'emulator-*') { $name = ((& $adb -s $serial emu avd name 2>$null) | Select-Object -First 1) }
            if (-not $name) { $name = ((& $adb -s $serial shell getprop ro.product.model 2>$null) | Select-Object -First 1) }
            [pscustomobject]@{ Serial = $serial; Avd = "$name".Trim() }
        }
    }
}

function Booted([string]$serial) {
    return ("$(& $adb -s $serial shell getprop sys.boot_completed 2>$null)".Trim() -eq '1')
}

function ShowState {
    "AVD :"
    foreach ($avd in Avds) {
        $dir = Join-Path $env:USERPROFILE ".android\avd"
        $ini = Join-Path $dir "$avd.ini"
        $path = if (Test-Path $ini) { ((Get-Content $ini | Where-Object { $_ -match '^path=' }) -replace '^path=', '') } else { $null }
        $snapshots = if ($path -and (Test-Path (Join-Path $path 'snapshots'))) {
            (Get-ChildItem (Join-Path $path 'snapshots') -Directory | ForEach-Object Name) -join ', '
        } else { '(aucun)' }
        "  {0,-16} port {1}  instantanés : {2}" -f $avd, (PortOf $avd), $snapshots
    }
    "Appareils prêts :"
    $devices = @(Devices)
    if (-not $devices) { "  (aucun)" }
    foreach ($d in $devices) { "  {0,-16} {1}{2}" -f $d.Serial, $d.Avd, $(if (Booted $d.Serial) { '' } else { '  (démarrage en cours)' }) }
}

function Start-Emulators {
    $wanted = if ($Tous) { @(Avds) } else { @($Cible) }
    if (-not $wanted -or -not $wanted[0]) { throw "Quels AVD ? (.\tools\emulateurs.ps1 demarrer api29-small,api36.1-medium, ou -Tous)" }
    $running = @(Devices | ForEach-Object Avd)
    $logDir = Join-Path $logRoot 'emulateurs'
    New-Item -ItemType Directory -Force $logDir | Out-Null

    $started = @()
    foreach ($avd in $wanted) {
        if ($running -contains $avd) { "$avd : déjà lancé"; continue }
        $port = PortOf $avd
        $arguments = @('-avd', $avd, '-port', "$port", '-netdelay', 'none', '-netspeed', 'full', '-no-boot-anim')
        if ($AFroid) { $arguments += '-no-snapshot-load' }
        if ($SansFenetre) { $arguments += @('-no-window', '-no-audio') }
        $log = Join-Path $logDir "$avd.log"
        Start-Process -FilePath $emulator -ArgumentList $arguments -RedirectStandardOutput $log -RedirectStandardError "$log.err" -WindowStyle Hidden | Out-Null
        $started += [pscustomobject]@{ Avd = $avd; Serial = "emulator-$port"; Log = $log }
        "$avd : lancé sur emulator-$port$(if ($AFroid) { ' (à froid)' })"
    }

    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    $pending = [System.Collections.ArrayList]@($started)
    while ($pending.Count -gt 0 -and $watch.Elapsed.TotalSeconds -lt $Attente) {
        foreach ($e in @($pending)) {
            if ((& $adb -s $e.Serial get-state 2>$null) -eq 'device' -and (Booted $e.Serial)) {
                "{0} : prêt en {1:N0} s" -f $e.Avd, $watch.Elapsed.TotalSeconds
                [void]$pending.Remove($e)
            }
        }
        Start-Sleep -Milliseconds 500
    }
    foreach ($e in $pending) {
        "{0} : pas prêt après {1} s — voir {2}" -f $e.Avd, $Attente, $e.Log
        Select-String -Path $e.Log -Pattern 'snapshot|FATAL|ERROR' -ErrorAction SilentlyContinue | Select-Object -Last 3 | ForEach-Object { "    $($_.Line)" }
    }
}

function Install-Apk {
    if (-not (Test-Path $apk)) { throw "APK absent : $apk (.\gradlew.bat :app:assembleDebug)" }
    $built = (Get-Item $apk).LastWriteTime
    "APK : $apk (construit le $built)"
    foreach ($d in Devices) {
        $out = (& $adb -s $d.Serial install -r $apk 2>&1) -join ' '
        "  {0,-16} {1,-16} {2}" -f $d.Serial, $d.Avd, $(if ($out -match 'Success') { 'installé' } else { $out })
    }
}

function Launch-App {
    foreach ($d in Devices) {
        & $adb -s $d.Serial shell monkey -p $package -c android.intent.category.LAUNCHER 1 *> $null
        "  {0,-16} {1} : T8 ouvert" -f $d.Serial, $d.Avd
    }
}

function Start-Logs {
    $dir = Join-Path $logRoot (Get-Date -Format 'yyyy-MM-dd_HHmm')
    New-Item -ItemType Directory -Force $dir | Out-Null
    foreach ($d in Devices) {
        $name = ($d.Avd -replace '[^A-Za-z0-9._-]', '_')
        $file = Join-Path $dir "$($d.Serial)_$name.log"
        # -v threadtime : l'heure, le processus et le fil de chaque ligne ; un plantage y laisse sa pile (AndroidRuntime).
        # -T 1 : à partir de maintenant. Le tampon d'un émulateur parti d'un instantané contient les lignes de la
        # session où l'instantané a été pris, datées de ce jour-là : elles se mêlaient au rapport (-Historique les garde).
        $since = if ($Historique) { @() } else { @('-T', '1') }
        Start-Process -FilePath $adb -ArgumentList (@('-s', $d.Serial, 'logcat', '-v', 'threadtime') + $since) -RedirectStandardOutput $file -RedirectStandardError "$file.err" -WindowStyle Hidden | Out-Null
        "  {0,-16} {1} -> {2}" -f $d.Serial, $d.Avd, $file
    }
    "Les journaux s'arrêtent avec « arreter » ou quand l'appareil disparaît."
}

function Save-Snapshot {
    $name = if ($Cible) { $Cible[0] } else { 't8-pret' }
    foreach ($d in (Devices | Where-Object { $_.Serial -like 'emulator-*' })) {
        $out = (& $adb -s $d.Serial emu avd snapshot save $name 2>&1) -join ' '
        "  {0,-16} {1} : {2}" -f $d.Serial, $d.Avd, $(if ($out -match 'OK') { "instantané « $name » enregistré" } else { $out })
    }
}

function Restore-Snapshot {
    $name = if ($Cible) { $Cible[0] } else { 't8-pret' }
    foreach ($d in (Devices | Where-Object { $_.Serial -like 'emulator-*' })) {
        # un instantané nommé est une copie complète : le charger ne le modifie pas
        $out = (& $adb -s $d.Serial emu avd snapshot load $name 2>&1) -join ' '
        "  {0,-16} {1} : {2}" -f $d.Serial, $d.Avd, $(if ($out -match 'OK') { "revenu à « $name »" } else { $out })
    }
}

function Stop-Emulators {
    foreach ($d in (Devices | Where-Object { $_.Serial -like 'emulator-*' })) {
        & $adb -s $d.Serial emu kill *> $null
        "  {0,-16} {1} : arrêt demandé" -f $d.Serial, $d.Avd
    }
    # « emu kill » ferme proprement : l'instantané de démarrage rapide est enregistré (une ou deux secondes)
    # les logcat lancés par « journaux » s'arrêtent avec leur appareil ; ceux d'un téléphone sont arrêtés ici
    Get-CimInstance Win32_Process | Where-Object { $_.Name -eq 'adb.exe' -and $_.CommandLine -match '\slogcat\s' } |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
}

switch ($Action) {
    'etat' { ShowState }
    'demarrer' { Start-Emulators }
    'installer' { Install-Apk }
    'lancer' { Launch-App }
    'journaux' { Start-Logs }
    'figer' { Save-Snapshot }
    'revenir' { Restore-Snapshot }
    'arreter' { Stop-Emulators }
}
