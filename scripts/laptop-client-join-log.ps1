$log = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\logs\latest.log'
$lost = Select-String -LiteralPath $log -Pattern 'lost connection:|UCPLAY disconnected:' | Select-Object -Last 1
if (!$lost) { throw 'No protocol disconnect found.' }
Get-Content -LiteralPath $log | Select-Object -Skip ([Math]::Max(0, $lost.LineNumber - 105)) -First 112 |
    Where-Object { $_ -notmatch 'Parsing error loading recipe|io.netty.util.concurrent|io.netty.channel.AbstractChannelHandlerContext' }
