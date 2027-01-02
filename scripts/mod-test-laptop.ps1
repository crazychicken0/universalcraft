# The laptop half of mod-test.ps1. -Client runs in the signed-in desktop session through a scheduled task.
param([switch]$Client)
$ErrorActionPreference = 'Stop'
$root = 'C:\Agents\UniversalCraftDemo'
$shared = 'C:\Agents\UniversalCraft'
$old = 'C:\Agents\UniversalCraftClientTest'
$java = "$shared\jdk\25\bin\java.exe"
$job = Get-Content "$root\job.json" -Raw | ConvertFrom-Json
$game = "$root\run\minecraft"

if ($Client) {
    $p = Start-Process $java -ArgumentList "@`"$root\run\java.args`"" -WorkingDirectory $game -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput "$root\run\out.txt" -RedirectStandardError "$root\run\err.txt"
    [void]$p.Handle
    $end = (Get-Date).AddSeconds($job.seconds)
    $menu = "$game\.universalcraft-client-menu-ready"
    while (!$p.HasExited -and (Get-Date) -lt $end) {
        if ((Test-Path $menu) -and (Get-Content $menu -TotalCount 1) -eq 'MENU_FAIL') { Start-Sleep 5; break }
        # A crashed game can sit for minutes saving the world: its report says enough.
        if (Get-ChildItem "$game\crash-reports\*.txt" -ErrorAction SilentlyContinue) { [void]$p.WaitForExit(20000); break }
        if ((Get-Content "$game\logs\latest.log" -Tail 20 -ErrorAction SilentlyContinue) -match 'screen=DatapackLoadFailureScreen') { break }
        [void]$p.WaitForExit(2000)
    }
    $state = if ($p.HasExited) { "exited $($p.ExitCode)" } else { 'stopped by the harness (time limit or failed menu)' }
    if (!$p.HasExited) { Stop-Process -Id $p.Id -Force }
    Set-Content "$root\state.txt" $state
    exit 0
}

New-Item -ItemType Directory -Force "$root\mods-cache" | Out-Null
Remove-Item "$root\result.zip", "$root\state.txt" -Force -ErrorAction SilentlyContinue
Get-ChildItem $root -Filter *.jar | Move-Item -Destination "$root\mods-cache" -Force
$watch = [Diagnostics.Stopwatch]::StartNew()
if ($job.build) {
    if (Test-Path "$root\src") {
        # Keep Gradle's build folders, replace the sources.
        foreach ($tree in 'src', 'fabric-26\src', 'fabric-112\src', 'loader\src') {
            if (Test-Path "$root\src\$tree") { Remove-Item "$root\src\$tree" -Recurse -Force }
        }
    }
    Expand-Archive "$root\src.zip" "$root\src" -Force
    $env:JAVA_HOME = "$shared\jdk\25"; $env:GRADLE_USER_HOME = "$shared\gradle"
    $tasks = @(':loader:jar', ':fabric-26:ucplayJar')
    if ($job.tests) { $tasks += 'test', ':fabric-26:test' }
    $ErrorActionPreference = 'Continue'
    & "$root\src\gradlew.bat" -p "$root\src" @tasks "-Pgames=$shared\cache" --offline --no-daemon --max-workers=4 --console=plain *> "$root\build.log"
    $status = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    "build: exit $status after $([int]$watch.Elapsed.TotalSeconds) s"
    if ($status) { Get-Content "$root\build.log" | Select-String 'error:|FAILED|Test.*FAIL|went wrong' -Context 0,3 | Select-Object -First 12; exit 1 }
}

if (Test-Path "$root\run") { Remove-Item "$root\run" -Recurse -Force }
New-Item -ItemType Directory -Force "$game\mods", "$game\.universalcraft\cache", "$root\run\natives", "$game\saves\ucplay" | Out-Null
Copy-Item "$old\round50b\inputs\neoforge.jar" "$game\.universalcraft\cache"
foreach ($mod in $job.mods) { Copy-Item -LiteralPath "$root\mods-cache\$mod" "$game\mods" }
Copy-Item "$root\src\fabric-26\build\ucplay\ucplay-26-1.jar" "$game\mods"
Copy-Item "$root\play.txt" "$game\ucplay.txt"
Copy-Item "$old\round50b\play-fixture\world\*" "$game\saves\ucplay" -Recurse
[IO.File]::WriteAllLines("$game\options.txt", [string[]]@('soundCategory_master:0.0', 'onboardAccessibility:false',
    'pauseOnLostFocus:false', 'tutorialStep:none', 'skipMultiplayerWarning:true', 'narrator:0', 'renderDistance:6',
    'simulationDistance:5', 'maxFps:60', 'fullscreen:false', 'guiScale:2'))
$loader = Get-ChildItem "$root\src\loader\build\libs\*.jar" | Where-Object Name -notmatch 'sources|javadoc|installer' |
    Sort-Object Length -Descending | Select-Object -First 1
$base = "$shared\client\base"
$cp = @($loader.FullName) + @(Get-Content "$base\classpath.txt" | ForEach-Object { "$base\lib\$_" })
$javaArgs = @('-Xmx4G', '-Xlog:gc:file=gc.log:uptime', '-XX:StackShadowPages=38', '-Duc.popupAnswer=load', "-Duc.gameCache=$old\versions",
    '-Dminecraft.api.discovery.host=http://127.0.0.1:9/minecraft/client', '--enable-native-access=ALL-UNNAMED',
    '--add-exports', 'java.base/jdk.internal.misc=ALL-UNNAMED', "-Dorg.lwjgl.system.SharedLibraryExtractPath=$root\run\natives",
    '-cp', ($cp -join ';'), 'dev.universalcraft.loader.Main', '--username', 'Tester', '--version', '26.4', '--gameDir', $game,
    '--assetsDir', "$base\assets", '--assetIndex', '36', '--uuid', '00000000000000000000000000000000', '--accessToken', '0',
    '--versionType', 'release', '--width', '1280', '--height', '720', '--quickPlaySingleplayer', 'ucplay')
[IO.File]::WriteAllLines("$root\run\java.args", [string[]]($javaArgs | ForEach-Object { '"' + $_.Replace('\', '/') + '"' }))

$desktop = Get-Process explorer -IncludeUserName -ErrorAction SilentlyContinue |
    Where-Object { ($_.UserName -split '\\')[-1] -eq $env:USERNAME } | Select-Object -First 1
if (!$desktop) { throw 'The laptop has no signed-in desktop.' }
$task = 'UniversalCraftDemoClient'
$action = New-ScheduledTaskAction -Execute "$PSHOME\powershell.exe" -WorkingDirectory $root `
    -Argument "-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File $root\mod-test-laptop.ps1 -Client"
$principal = New-ScheduledTaskPrincipal -UserId $desktop.UserName -LogonType Interactive
Register-ScheduledTask -TaskName $task -Action $action -Principal $principal -Force | Out-Null
$runStart = $watch.Elapsed
try {
    Start-ScheduledTask -TaskName $task
    $end = (Get-Date).AddSeconds($job.seconds + 60)
    while (!(Test-Path "$root\state.txt") -and (Get-Date) -lt $end) { Start-Sleep 2 }
} finally {
    Stop-ScheduledTask -TaskName $task -ErrorAction SilentlyContinue
    Unregister-ScheduledTask -TaskName $task -Confirm:$false
}
# Nothing may keep the log and the screenshots open.
Get-CimInstance Win32_Process -Filter "name='java.exe'" | Where-Object { $_.CommandLine -match 'UniversalCraftDemo' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue; Start-Sleep 2 }
$state = if (Test-Path "$root\state.txt") { Get-Content "$root\state.txt" } else { 'no result written' }
"client: $state after $([int]($watch.Elapsed - $runStart).TotalSeconds) s"

$log = "$game\logs\latest.log"
$steps = @(Get-Content "$root\play.txt" | Where-Object { $_.Trim() -and !$_.Trim().StartsWith('#') }).Count
if (Test-Path $log) {
    $lines = @(Select-String -LiteralPath $log -SimpleMatch 'UCPLAY ' | ForEach-Object { $_.Line -replace '^.*?UCPLAY ', '' })
    "steps OK: $(@($lines -cmatch ' OK$').Count) of $steps"
    $lines -match 'FAILED|disconnected:|^bad ' | Select-Object -First 10
    Select-String -LiteralPath $log -Pattern 'renderer of .* failed|due to linkage error|Exception in server tick|Encountered an unexpected exception' |
        Select-Object -First 5 | ForEach-Object { $_.Line }
} else { 'no log'; Get-Content "$root\run\err.txt" -Tail 10 }
$crash = Get-ChildItem "$game\crash-reports\*.txt" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($crash) {
    '--- crash'
    Get-Content $crash.FullName | Select-String '^Description:|Exception|Error:|^Caused by|^\s+at ' | Select-Object -First 22 | ForEach-Object { $_.Line }
}
$fps = @(Select-String -LiteralPath $log -Pattern 'UCFPS fps=(\d+) worst_frame_ms=(\d+) worst_tick_gap_ms=(\d+)' -ErrorAction SilentlyContinue | ForEach-Object { ,@([int]$_.Matches[0].Groups[1].Value, [int]$_.Matches[0].Groups[3].Value) })
if ($fps.Count) {
    $rates = @($fps | ForEach-Object { $_[0] } | Sort-Object)
    "fps: median $($rates[[int]($rates.Count / 2)]), lowest $($rates[0]); seconds with a hitch over 250 ms: $(@($fps | Where-Object { $_[1] -gt 250 }).Count) of $($fps.Count)"
}
$keep = @($log, "$game\gc.log", "$root\run\err.txt", "$root\build.log", "$game\screenshots", $crash.FullName) | Where-Object { $_ -and (Test-Path $_) }
if ($keep) { Compress-Archive -Path $keep -DestinationPath "$root\result.zip" -Force }
exit 0
