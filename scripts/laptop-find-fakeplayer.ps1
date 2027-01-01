$ErrorActionPreference = 'Stop'
$cache = 'C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\.universalcraft\cache'
$javap = 'C:\Agents\UniversalCraft\jdk\25\bin\javap.exe'
$class = 'net.neoforged.neoforge.common.util.FakePlayer'
Add-Type -AssemblyName System.IO.Compression.FileSystem
foreach ($jar in Get-ChildItem -LiteralPath $cache -Filter '*-anyway.jar' -File) {
    $archive = [IO.Compression.ZipFile]::OpenRead($jar.FullName)
    try { $found = $archive.Entries | Where-Object { $_.FullName -eq 'net/neoforged/neoforge/common/util/FakePlayer.class' } | Select-Object -First 1 } finally { $archive.Dispose() }
    if ($found) {
        Write-Output "FAKEPLAYER JAR=$($jar.FullName)"
        & $javap -p -s -classpath $jar.FullName $class | Select-Object -First 28 | ForEach-Object { Write-Output $_ }
    }
}
