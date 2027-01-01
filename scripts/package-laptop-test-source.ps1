param([switch]$IncludeInstance, [switch]$IncludePlay, [string]$Instance = 'C:\MCInstances\UniversalCraft-26.4-prism')
$ErrorActionPreference = 'Stop'
$repo = 'D:\universalcraft\.work\round50b'
$archive = 'D:\universalcraft\.work\round50b\round50b-laptop-tests.zip'
Add-Type -AssemblyName System.IO.Compression.FileSystem
Add-Type -AssemblyName System.IO.Compression
if (Test-Path -LiteralPath $archive) { Remove-Item -LiteralPath $archive -Force }
$zip = [System.IO.Compression.ZipFile]::Open($archive, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    foreach ($relative in @('src', 'fabric-26', 'fabric-112', 'loader', 'gradle')) {
        $folder = Join-Path $repo $relative
        Get-ChildItem -LiteralPath $folder -Recurse -File | ForEach-Object {
            $entry = $_.FullName.Substring($repo.Length + 1).Replace('\', '/')
            if ($entry -match '(^|/)(build|\.gradle)(/|$)') { return }
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, $_.FullName, $entry, [System.IO.Compression.CompressionLevel]::Fastest) | Out-Null
        }
    }
    foreach ($name in @('build.gradle', 'settings.gradle', 'gradle.properties', 'gradlew.bat', 'gradlew',
            '.gitignore', 'LICENSE', 'README.md', 'THIRD-PARTY.md')) {
        $file = Join-Path $repo $name
        if (Test-Path -LiteralPath $file -PathType Leaf) {
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, $file, $name, [System.IO.Compression.CompressionLevel]::Fastest) | Out-Null
        }
    }
    foreach ($relative in @('scripts/laptop-full-client-smoke.ps1', 'scripts/test-client-launch.ps1', 'scripts/laptop-client-desktop.ps1')) {
        $file = Join-Path $repo ($relative.Replace('/', '\'))
        if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Required laptop test input missing: $file" }
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $zip, $file, $relative, [System.IO.Compression.CompressionLevel]::Fastest) | Out-Null
    }
    if ($IncludePlay) { & (Join-Path $PSScriptRoot 'laptop-client-play.ps1') -Stage $zip }
    $minecraft = Join-Path $Instance 'minecraft'
    $inputs = @(Get-ChildItem -LiteralPath (Join-Path $minecraft 'mods') -File -Filter '*.jar')
    if ($inputs.Count -ne 9) { throw 'Expected the nine active demo JARs.' }
    $inputs += Get-Item -LiteralPath (Join-Path $minecraft '.universalcraft\cache\neoforge.jar')
    $manifest = foreach ($inputJar in $inputs) {
        if ($IncludeInstance) {
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $zip, $inputJar.FullName, "inputs/$($inputJar.Name)", [System.IO.Compression.CompressionLevel]::NoCompression) | Out-Null
        }
        (Get-FileHash -LiteralPath $inputJar.FullName).Hash + ' ' + $inputJar.Name
    }
    $writer = [IO.StreamWriter]::new($zip.CreateEntry('inputs.sha256').Open())
    try { $manifest | ForEach-Object { $writer.WriteLine($_) } } finally { $writer.Dispose() }
} finally {
    $zip.Dispose()
}
Get-Item -LiteralPath $archive | Select-Object FullName, Length
