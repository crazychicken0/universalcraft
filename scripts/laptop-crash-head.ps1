$ErrorActionPreference = 'Stop'
$dir = 'C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\crash-reports'
$crash = Get-ChildItem -LiteralPath $dir -Filter '*-client.txt' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $crash) { throw 'No client crash report found.' }
Write-Output "CRASH=$($crash.Name)"
Get-Content -LiteralPath $crash.FullName -TotalCount 75
