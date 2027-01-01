param([switch]$Play)
$ErrorActionPreference = 'Stop'
$project = 'C:\Agents\UniversalCraftClientTest'
$run = Join-Path $project $(if ($Play) { 'client-play' } else { 'client-full-smoke' })
$base = 'C:\Agents\UniversalCraft\client\base'
$java = 'C:\Agents\UniversalCraft\jdk\25\bin\java.exe'
$requiredMods = @(
    'create-1.21.1-6.0.10.jar',
    'furniture-6.3.2-1.12.2.jar',
    'Mantle-1.20.1-1.11.128.jar',
    'TConstruct-1.20.1-3.12.1.231.jar',
    'Quark-4.1-482.jar',
    'QuarkOddities-1.21.1.jar',
    'supplementaries-neoforge-1.21.1-3.8.5.jar',
    'moonlight-neoforge-1.21.1-3.3.0.jar',
    'Zeta-1.1-40.jar'
)
if (-not (Test-Path -LiteralPath $base -PathType Container)) { throw "Missing client base: $base" }
if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { throw "Missing JDK: $java" }
$modInput = Join-Path $project 'round50b\inputs'
$hashes = @{}
foreach ($line in Get-Content -LiteralPath (Join-Path $project 'round50b\inputs.sha256')) {
    $sha, $name = $line -split ' ', 2
    $hashes[$name] = $sha
}
foreach ($name in ($requiredMods + 'neoforge.jar')) {
    if ((Get-FileHash -LiteralPath (Join-Path $modInput $name)).Hash -ne $hashes[$name]) { throw "Mismatched input: $name" }
}
Write-Output "Verified all nine mods and NeoForge against Prism."
$loader = Get-ChildItem -LiteralPath (Join-Path $project 'round50b\loader\build\libs') -Filter '*.jar' -File |
    Where-Object { $_.Name -notmatch '(sources|javadoc|installer)' } |
    Sort-Object Length -Descending | Select-Object -First 1
if (-not $loader) { throw 'No built UniversalCraft loader JAR found.' }
if (Test-Path -LiteralPath $run -PathType Container) {
    $resolved = (Resolve-Path -LiteralPath $run).Path.TrimEnd('\')
    if ($resolved -ne $run) { throw "Refusing unexpected client test directory: $resolved" }
    if ($Play) {
        Move-Item -LiteralPath $resolved -Destination ($resolved + '-' + [Guid]::NewGuid().ToString('N'))
    } else {
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
$game = Join-Path $run 'minecraft'
$natives = Join-Path $run 'natives'
$mods = Join-Path $game 'mods'
New-Item -ItemType Directory -Force -Path $mods, $natives | Out-Null
$cache = Join-Path $game '.universalcraft\cache'
New-Item -ItemType Directory -Force -Path $cache | Out-Null
Copy-Item -LiteralPath (Join-Path $modInput 'neoforge.jar') -Destination $cache
foreach ($name in $requiredMods) { Copy-Item -LiteralPath (Join-Path $modInput $name) -Destination $mods }
$cp = @($loader.FullName) + @(Get-Content -LiteralPath (Join-Path $base 'classpath.txt') | ForEach-Object { Join-Path (Join-Path $base 'lib') $_ })
$javaArgs = @(
    '-Xmx4G', '-XX:StackShadowPages=38', '-Duc.popupAnswer=load',
    "-Duc.gameCache=$project\versions",
    '-Duc.probe.mods=create+,cfm+,mantle,moonlight,quark+,quarkoddities,supplementaries+,tconstruct+,zeta',
    '-Dminecraft.api.discovery.host=http://127.0.0.1:9/minecraft/client',
    '--enable-native-access=ALL-UNNAMED', '--add-exports', 'java.base/jdk.internal.misc=ALL-UNNAMED',
    "-Dorg.lwjgl.system.SharedLibraryExtractPath=$natives", '-cp', ($cp -join ';'),
    'dev.universalcraft.loader.Main', '--username', 'Tester', '--version', '26.4',
    '--gameDir', $game, '--assetsDir', (Join-Path $base 'assets'), '--assetIndex', '36',
    '--uuid', '00000000000000000000000000000000', '--accessToken', '0', '--versionType', 'release',
    '--width', '1280', '--height', '720'
)
$argFile = Join-Path $run 'java.args'
if ($Play) { $javaArgs += & (Join-Path $PSScriptRoot 'laptop-client-play.ps1') -Prepare -Game $game }
[IO.File]::WriteAllLines($argFile, [string[]]($javaArgs | ForEach-Object { '"' + $_.Replace('\', '/') + '"' }))
$outFile = Join-Path $run 'out.txt'
$errFile = Join-Path $run 'err.txt'
$logFile = Join-Path $game 'logs\latest.log'
$started = Get-Date
$client = @{}
$launch = {
    $client.process = Start-Process -FilePath $java -ArgumentList "@`"$argFile`"" -WorkingDirectory $game `
        -RedirectStandardOutput $outFile -RedirectStandardError $errFile -PassThru -WindowStyle Hidden
    $client.process
}
$passed = $false
try {
    & (Join-Path $PSScriptRoot 'test-client-launch.ps1') -Instance 'UniversalCraft-26.4-prism' -InstanceDirectory $run -TimeoutSeconds 540 -StartClient $launch
    Set-Content -LiteralPath (Join-Path $run 'client-started.txt') -Value 'CLIENT_STARTED'
    $proc = $client.process
    if ($Play) {
        & (Join-Path $PSScriptRoot 'laptop-client-play.ps1') -Verify -Game $game -Client $proc
        return
    }
    $menu = Join-Path $game '.universalcraft-client-menu-ready'
    while (-not $proc.HasExited -and ((Get-Date) - $started).TotalSeconds -lt 600) {
        if (Test-Path -LiteralPath $menu) {
            Get-Content -LiteralPath $menu -TotalCount 24
            if ((Get-Content -LiteralPath $menu -TotalCount 1) -ne 'MENU_PASS') { throw 'Initial resource reload or mod loading failed.' }
            Start-Sleep -Seconds 12
            $passed = $true
            break
        }
        Start-Sleep -Seconds 1
        $proc.Refresh()
    }
    if ($proc.HasExited) {
        $proc.WaitForExit()
        $proc.Refresh()
        $exitCode = if ($null -eq $proc.ExitCode) { 'unknown' } else { $proc.ExitCode }
        $crash = Get-ChildItem -LiteralPath (Join-Path $game 'crash-reports') -Filter '*-client.txt' -File -ErrorAction SilentlyContinue |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1
        $cause = if ($crash) {
            (Select-String -LiteralPath $crash.FullName -Pattern '^Description:|^Caused by:' | Select-Object -First 5 | ForEach-Object { $_.Line }) -join ' | '
        } else { 'No crash report was written.' }
        throw "Client exited early with code $exitCode. $cause"
    }
    if (-not $passed) { throw 'No completed menu probe within 600 seconds.' }
    Write-Output "CLIENT_MENU_INIT=PASS"
    Write-Output "LOADER_JAR=$($loader.Name)"
    Write-Output "MODS=$($requiredMods -join ',')"
    Write-Output "LOG=$logFile"
} finally {
    $proc = $client.process
    if ($proc -and -not $proc.HasExited) {
        [void]$proc.CloseMainWindow()
        if (-not $proc.WaitForExit(15000)) { Stop-Process -Id $proc.Id -Force; $proc.WaitForExit() }
    }
    if (Test-Path -LiteralPath $logFile) {
        Copy-Item -LiteralPath $logFile -Destination (Join-Path $run 'latest.log') -Force
        Get-Content -LiteralPath $logFile -Tail 8
    }
    if (Test-Path -LiteralPath $errFile) { Get-Content -LiteralPath $errFile -Tail 12 }
    if (Test-Path -LiteralPath $outFile) { Get-Content -LiteralPath $outFile -Tail 5 }
    $crash = Get-ChildItem -LiteralPath (Join-Path $game 'crash-reports') -Filter '*.txt' -File -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($crash) {
        Get-Content -LiteralPath $crash.FullName -TotalCount 65 | Select-Object -Skip 5 |
            Where-Object { $_ -notmatch '^\s*[\w.-]+\.dll:' }
    }
}
