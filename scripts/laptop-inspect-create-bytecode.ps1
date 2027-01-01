$ErrorActionPreference = 'Stop'
$project = 'C:\Agents\UniversalCraftClientTest'
$original = Join-Path $project 'mods-input\create-1.21.1-6.0.10.jar'
$cache = 'C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\.universalcraft\cache'
$converted = Get-ChildItem -LiteralPath $cache -Filter '*-mc26.4-anyway.jar' -File | Where-Object { $_.Length -gt 15MB } | Sort-Object Length -Descending | Select-Object -First 1
$javap = 'C:\Agents\UniversalCraft\jdk\25\bin\javap.exe'
$class = 'com.simibubi.create.content.kinetics.deployer.DeployerMovementBehaviour'
$loader = Get-ChildItem -LiteralPath 'C:\Agents\UniversalCraftClientTest\round50b\loader\build\libs' -Filter '*.jar' -File | Where-Object { $_.Name -notmatch '(sources|javadoc|installer)' } | Sort-Object Length -Descending | Select-Object -First 1
Write-Output "TARGET NEOFORGE FakePlayer FROM $($loader.FullName)"
& $javap -p -s -classpath $loader.FullName 'net.neoforged.neoforge.common.util.FakePlayer' | Select-Object -First 12 | ForEach-Object { Write-Output $_ }
foreach ($jar in @($original, $converted.FullName)) {
    Write-Output "FAKE PLAYER HIERARCHY $jar"
    & $javap -p -s -classpath $jar 'com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer' | Select-Object -First 5 | ForEach-Object { Write-Output $_ }
}
foreach ($jar in @($original, $converted.FullName)) {
    Write-Output "CLASS $class JAR $jar"
    & $javap -p -s -classpath $jar $class | Select-Object -First 4 | ForEach-Object { Write-Output $_ }
    $text = (& $javap -p -c -classpath $jar $class | Out-String)
    $index = $text.IndexOf('activateAsSchematicPrinter(')
    if ($index -lt 0) { Write-Output 'METHOD NOT FOUND'; continue }
    $end = $text.IndexOf('  public ', $index + 30)
    if ($end -lt 0) { $end = $text.Length }
    $chunk = $text.Substring($index, [Math]::Min($end - $index, 20000))
    $chunk -split "`r?`n" | Where-Object { $_ -match '^\s*(3[5-9][0-9]|4[0-1][0-9]):|BlockSnapshot|WorldEntities|DeployerFakePlayer|^\s*[0-9]+:\s+(invokestatic|invokevirtual|invokespecial)' } | Select-Object -First 45 | ForEach-Object { Write-Output $_ }
}
