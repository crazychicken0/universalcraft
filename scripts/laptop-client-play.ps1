# Companion to the existing laptop smoke launch. Keep that nine-mod check separate from this run with UCPlay.
# While packaging the local test archive: & ...\laptop-client-play.ps1 -Stage $zip
# In the laptop launch, before writing the argument file: $javaArgs += & ...\laptop-client-play.ps1 -Prepare -Game $game
# In its try block after CLIENT_STARTED: & ...\laptop-client-play.ps1 -Verify -Game $game -Client $proc
[CmdletBinding()]
param(
    [Parameter(Mandatory, ParameterSetName='Stage')] $Stage,
    [Parameter(Mandatory, ParameterSetName='Prepare')] [switch] $Prepare,
    [Parameter(Mandatory, ParameterSetName='Verify')] [switch] $Verify,
    [Parameter(Mandatory, ParameterSetName='Prepare')]
    [Parameter(Mandatory, ParameterSetName='Verify')] [string] $Game,
    [Parameter(Mandatory, ParameterSetName='Verify')] [Diagnostics.Process] $Client,
    [Parameter(ParameterSetName='Verify')] [int] $TimeoutSeconds = 260
)
$ErrorActionPreference = 'Stop'
$fixture = Join-Path $PSScriptRoot 'client-play.txt'
$jar = 'ucplay-26-1.jar'

# The offline, server-generated fixture from visual/make-world.ps1. Never package a player's save,
# spawn data, backups, player inventories, or arbitrary extra files from the world folder.
$worldFiles = @('level.dat', 'data/minecraft/game_rules.dat', 'data/minecraft/world_gen_settings.dat',
    'data/minecraft/world_clocks.dat', 'data/minecraft/weather.dat')
foreach ($x in -1, 0) {
    foreach ($z in -1, 0) { $worldFiles += "dimensions/minecraft/overworld/region/r.$x.$z.mca" }
}
if ($PSCmdlet.ParameterSetName -eq 'Stage') {
    $work = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
    $entries = @{
        'scripts/laptop-client-play.ps1' = $PSCommandPath
        'scripts/client-play.txt' = $fixture
    }
    foreach ($file in $worldFiles) { $entries["play-fixture/world/$file"] = Join-Path $work "visual\world\$file" }
    foreach ($entry in $entries.GetEnumerator()) {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($Stage, $entry.Value, $entry.Key,
            [IO.Compression.CompressionLevel]::Fastest) | Out-Null
    }
    return
}

$project = 'C:\Agents\UniversalCraftClientTest'
if ([IO.Path]::GetFullPath($Game) -ne "$project\client-play\minecraft") { throw "Unexpected gameplay test folder: $Game" }
$Game = "$project\client-play\minecraft"
if ($Prepare) {
    foreach ($folder in 'C:\Agents', $project, "$project\client-play", $Game, "$Game\mods") {
        if ((Get-Item -LiteralPath $folder).Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw "Refusing redirected test directory: $folder"
        }
    }
    foreach ($path in 'saves', 'options.txt', 'ucplay.txt', 'screenshots', 'logs', "mods\$jar", '.universalcraft-client-models-ready') {
        if (Test-Path -LiteralPath (Join-Path $Game $path)) { throw "Gameplay needs a fresh test directory. Found $path" }
    }
    $inputRoot = "$project\round50b\play-fixture"
    # Use the helper compiled from this source archive, never a prebuilt copy from an earlier run.
    [IO.File]::Copy("$project\round50b\fabric-26\build\ucplay\$jar", "$Game\mods\$jar")
    [IO.File]::Copy($fixture, "$Game\ucplay.txt")
    foreach ($file in $worldFiles) {
        $target = Join-Path "$Game\saves\ucplay" $file
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target))
        [IO.File]::Copy((Join-Path "$inputRoot\world" $file), $target)
    }
    [IO.File]::WriteAllLines("$Game\options.txt", [string[]]@('soundCategory_master:0.0', 'onboardAccessibility:false',
        'pauseOnLostFocus:false', 'tutorialStep:none', 'skipMultiplayerWarning:true', 'narrator:0', 'renderDistance:6',
        'simulationDistance:5', 'maxFps:60', 'fullscreen:false', 'guiScale:2'))
    # Only the two additional launcher arguments go to the caller's pipeline.
    '--quickPlaySingleplayer'
    'ucplay'
    return
}

# The scripted 'quit' step stops the client before UCPlay gets another tick to print DONE.
# Wait for normal shutdown so the screenshot workers and final integrated-server save can finish.
$log = Join-Path $Game 'logs\latest.log'
[void]$Client.Handle
$deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
$menuReport = Join-Path $Game '.universalcraft-client-menu-ready'
while (!$Client.HasExited -and [DateTime]::UtcNow -lt $deadline) {
    if ((Test-Path -LiteralPath $menuReport) -and (Get-Content -LiteralPath $menuReport -TotalCount 1) -eq 'MENU_FAIL') {
        Get-Content -LiteralPath $menuReport -TotalCount 12
        throw 'Initial resource reload or mod loading failed before gameplay.'
    }
    if (Test-Path -LiteralPath $log) {
        $failure = Select-String -LiteralPath $log -SimpleMatch "can't proceed with server load" -Context 0,15 | Select-Object -Last 1
        if ($failure) {
            Write-Output $failure
            throw 'The integrated server could not load the disposable world.'
        }
    }
    [void]$Client.WaitForExit(1000)
}
if (!$Client.HasExited) {
    if (Test-Path -LiteralPath $log) { Select-String -LiteralPath $log -SimpleMatch 'UCPLAY ' | Select-Object -Last 8 }
    throw "Gameplay did not finish in $TimeoutSeconds seconds."
}
$Client.WaitForExit()
$lines = @(Select-String -LiteralPath $log -SimpleMatch 'UCPLAY ' | ForEach-Object { $_.Line })
$steps = @(Get-Content -LiteralPath $fixture | ForEach-Object { $_.Trim() } | Where-Object { $_ -and !$_.StartsWith('#') })
$ok = @($lines -cmatch 'UCPLAY \d+ .+ OK$')
$errors = @($lines -match 'UCPLAY (\d+ .* FAILED|disconnected:|bad )')
$errors | Select-Object -First 15
$lines -match 'UCPLAY (in the world |inventory |shot |[0-9]+ (rejoin|quit) )'
if ($Client.ExitCode -ne 0) { throw "Gameplay client exited with $($Client.ExitCode)." }
if (!($lines -match 'UCPLAY in the world ucplay$')) { throw 'The scripted player never joined the disposable world.' }
if ($errors.Count -or $ok.Count -ne $steps.Count) {
    throw "UCPlay finished $($ok.Count)/$($steps.Count) steps successfully with $($errors.Count) reported problems."
}
$renderErrors = @(Select-String -LiteralPath $log -Pattern 'UniversalCraft: the .* renderer of .* failed|Skipping extra tooltip lines .* due to linkage error')
if ($renderErrors.Count) {
    $renderErrors | Select-Object -First 8 | ForEach-Object Line
    throw "The game skipped $($renderErrors.Count) renderer or tooltip operation(s)."
}
for ($i = 0; $i -lt $steps.Count; $i++) {
    if (!$ok[$i].EndsWith("UCPLAY $($i+1) $($steps[$i]) OK")) { throw "Unexpected UCPlay result at step $($i+1)." }
}
if (!($lines -match 'UCPLAY inventory .*8=tconstruct:pickaxe x1 damage [1-9]')) {
    throw 'No evidence of wear on the crafted pickaxe after mining.'
}
$shots = @($steps -match '^shot ')
foreach ($shot in $shots) {
    $name = $shot.Substring(5) + '.png'
    $data = [IO.File]::ReadAllBytes((Join-Path "$Game\screenshots" $name))
    if ($data.Length -lt 33 -or [BitConverter]::ToString($data, 0, 8) -ne '89-50-4E-47-0D-0A-1A-0A' -or
            [BitConverter]::ToString($data, $data.Length - 8) -ne '49-45-4E-44-AE-42-60-82') {
        throw "Incomplete screenshot: $name"
    }
}
Write-Output "UCPLAY_PASS steps=$($ok.Count) screenshots=$($shots.Count) for visual review in $Game\screenshots"
$report = Get-Content -LiteralPath (Join-Path $Game '.universalcraft-client-models-ready') -TotalCount 24
$report
if ($report[0] -ne 'MODELS_PASS') { throw 'Client model checks failed. Gameplay results are recorded separately.' }
