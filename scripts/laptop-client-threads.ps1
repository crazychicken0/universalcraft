$client = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
    Where-Object CommandLine -match 'UniversalCraftClientTest[\\/]client-(full-smoke|play)[\\/]java.args' |
    Select-Object -First 1
if (!$client) { throw 'No UniversalCraft test client process found.' }
& 'C:\Agents\UniversalCraft\jdk\25\bin\jcmd.exe' $client.ProcessId Thread.print |
    Select-String -Pattern '^"Render thread"' -Context 0,36
