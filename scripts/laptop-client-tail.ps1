$ErrorActionPreference = 'Stop'
$run = 'C:\Agents\UniversalCraftClientTest\client-full-smoke'
foreach ($file in @((Join-Path $run 'minecraft\logs\latest.log'), (Join-Path $run 'out.txt'), (Join-Path $run 'err.txt'))) {
    if (Test-Path -LiteralPath $file -PathType Leaf) {
        Write-Output "TAIL $file"
        Get-Content -LiteralPath $file -Tail 80
    }
}
$crash = Get-ChildItem -LiteralPath (Join-Path $run 'minecraft\crash-reports') -Filter '*-client.txt' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($crash) { Write-Output "CRASH $($crash.FullName)"; Get-Content -LiteralPath $crash.FullName -TotalCount 130 }
