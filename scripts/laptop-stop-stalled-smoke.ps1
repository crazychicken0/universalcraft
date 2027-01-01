$run = 'C:\Agents\UniversalCraftClientTest\client-full-smoke'
$ready = Join-Path $run 'minecraft\.universalcraft-client-models-ready'
if (Test-Path -LiteralPath $ready) { Write-Output (Get-Content -LiteralPath $ready -TotalCount 15); exit 0 }
$argFile = [regex]::Escape((Join-Path $run 'java.args'))
$clients = @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
    Where-Object { $_.CommandLine -match "@\x22?$argFile(\x22|\s|$)" })
if ($clients.Count -ne 1) { throw 'Could not identify exactly one smoke client.' }
$client = Get-Process -Id $clients[0].ProcessId
if (((Get-Date) - $client.StartTime).TotalMinutes -lt 5) { throw 'The client is still within its initial load window.' }
Stop-Process -Id $client.Id
Write-Output 'Stopped the test JVM after its model report stalled.'
