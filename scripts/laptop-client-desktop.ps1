param([switch]$Play)

$ErrorActionPreference = 'Stop'
$script = Join-Path $PSScriptRoot 'laptop-full-client-smoke.ps1'
$jobRoot = 'C:\Agents\UniversalCraftClientTest'
$result = Join-Path $jobRoot 'desktop-result.txt'
$transcript = Join-Path $jobRoot 'desktop-client.log'
$taskName = 'UniversalCraftClientTest-' + [Guid]::NewGuid().ToString('N')
$interactive = Get-Process -Name explorer -IncludeUserName -ErrorAction SilentlyContinue |
    Where-Object { ($_.UserName -split '\\')[-1] -eq $env:USERNAME } |
    Select-Object -First 1
if (-not $interactive) { throw 'The laptop has no signed-in desktop for the graphics test.' }
if (Get-Process -Name LogonUI -ErrorAction SilentlyContinue | Where-Object SessionId -eq $interactive.SessionId) {
    throw 'The laptop desktop is locked.'
}
Remove-Item -LiteralPath $result, $transcript -ErrorAction SilentlyContinue
$mode = if ($Play) { ' -Play' } else { '' }
$command = @"
$('$ErrorActionPreference') = 'Stop'
Start-Transcript -LiteralPath '$transcript'
try {
    & '$script'$mode
    Set-Content -LiteralPath '$result' -Value '0'
} catch {
    Write-Host $('$_')
    Set-Content -LiteralPath '$result' -Value '1'
} finally { Stop-Transcript }
"@
$encoded = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($command))
$action = New-ScheduledTaskAction -Execute (Join-Path $PSHOME 'powershell.exe') -Argument "-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -EncodedCommand $encoded" -WorkingDirectory $jobRoot
$principal = New-ScheduledTaskPrincipal -UserId $interactive.UserName -LogonType Interactive -RunLevel Limited
$settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit (New-TimeSpan -Minutes 14)
Register-ScheduledTask -TaskName $taskName -Action $action -Principal $principal -Settings $settings | Out-Null
try {
    Start-ScheduledTask -TaskName $taskName
    $limit = (Get-Date).AddMinutes(14)
    while (!(Test-Path -LiteralPath $result) -and (Get-Date) -lt $limit) { Start-Sleep -Seconds 2 }
    if (Test-Path -LiteralPath $transcript) {
        Get-Content -LiteralPath $transcript -Tail 115 |
            Where-Object { $_ -notmatch '^\s*([A-Z]:[\\/].*\.dll|Host Application:|Username:|RunAs User:)' }
    }
    if (!(Test-Path -LiteralPath $result)) { throw 'The desktop test did not write its result.' }
    exit [int](Get-Content -LiteralPath $result -TotalCount 1)
} finally {
    Stop-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
    Unregister-ScheduledTask -TaskName $taskName -Confirm:$false
}
