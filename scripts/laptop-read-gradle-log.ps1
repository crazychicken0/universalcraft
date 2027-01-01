$ErrorActionPreference = 'Stop'
Get-Content -LiteralPath 'C:\Agents\UniversalCraftClientTest\round50b\gradle-run.log' -Tail 120
