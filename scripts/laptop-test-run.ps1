$ErrorActionPreference = 'Stop'
$source = Join-Path $PSScriptRoot 'round50b-laptop-tests.zip'
$repo = Join-Path $PSScriptRoot 'round50b'
$javaHome = 'C:\Agents\UniversalCraft\jdk\25'
if (-not (Test-Path -LiteralPath (Join-Path $javaHome 'bin\java.exe') -PathType Leaf)) {
    throw "JDK 25 not found: $javaHome"
}
$env:JAVA_HOME = $javaHome
$env:Path = (Join-Path $javaHome 'bin') + ';' + $env:Path
if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Source archive missing: $source" }
if ($repo -ne 'C:\Agents\UniversalCraftClientTest\round50b') { throw "Unexpected test folder: $repo" }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead($source)
try {
    $seen = @{}
    foreach ($entry in $zip.Entries) {
        $file = [IO.Path]::GetFullPath((Join-Path $repo $entry.FullName))
        if (-not $file.StartsWith($repo + '\')) { throw "Invalid archive path $file" }
        $seen[$file] = $true
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($file))
        [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $file, $true)
    }
    foreach ($tree in 'src','fabric-26\src','fabric-112\src','loader\src') {
        Get-ChildItem -LiteralPath (Join-Path $repo $tree) -File -Recurse | Where-Object { !$seen.ContainsKey($_.FullName) } |
            ForEach-Object { Remove-Item -LiteralPath $_.FullName }
    }
} finally { $zip.Dispose() }
Set-Location -LiteralPath $repo
$includePlay = $seen.ContainsKey((Join-Path $repo 'scripts\client-play.txt'))
$gradleTasks = @('test', ':fabric-26:test', ':loader:jar')
if ($includePlay) { $gradleTasks += ':fabric-26:ucplayJar' }
& (Join-Path $repo 'gradlew.bat') @gradleTasks --no-daemon --offline > (Join-Path $PSScriptRoot 'gradle-run.log')
$status = $LASTEXITCODE
Get-Content -LiteralPath (Join-Path $PSScriptRoot 'gradle-run.log') -Tail $(if ($status) { 65 } else { 3 })
if ($status) {
    Get-ChildItem -Path "$repo\build\test-results\test\TEST-*.xml","$repo\fabric-26\build\test-results\test\TEST-*.xml","$repo\loader\build\test-results\test\TEST-*.xml" -ErrorAction SilentlyContinue |
        Select-String '<failure ' -Context 0,9 | Select-Object -First 4
    exit $status
}
foreach ($module in '.', 'fabric-26', 'loader') {
    $results = Get-ChildItem -Path (Join-Path $repo "$module\build\test-results\test\TEST-*.xml") | ForEach-Object { ([xml](Get-Content $_.FullName -Raw)).testsuite }
    "$module tests=$(( $results | Measure-Object tests -Sum ).Sum) skipped=$(( $results | Measure-Object skipped -Sum ).Sum)"
}
$launchStarted = [DateTime]::UtcNow
& (Join-Path $repo 'scripts\laptop-client-desktop.ps1')
$smokeStatus = $LASTEXITCODE
# A missing item model must still fail the job, but the world run can provide separate evidence.
$startup = Get-Item -LiteralPath (Join-Path $PSScriptRoot 'client-full-smoke\client-started.txt') -ErrorAction SilentlyContinue
$smokeInitialized = $startup -and $startup.LastWriteTimeUtc -ge $launchStarted
if (($smokeStatus -eq 0 -or $smokeInitialized) -and $includePlay) {
    & (Join-Path $repo 'scripts\laptop-client-desktop.ps1') -Play
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
exit $smokeStatus
