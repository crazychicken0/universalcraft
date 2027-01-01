param(
    [Parameter(Mandatory = $true)]
    [string] $Instance,

    [Parameter(Mandatory = $true)]
    [string] $InstanceDirectory,

    [string] $Launcher = 'C:\Users\crazychicken\AppData\Local\Programs\PrismLauncher\prismlauncher.exe',
    [int] $TimeoutSeconds = 240,
    [scriptblock] $StartClient
)

$ErrorActionPreference = 'Stop'

if (!$StartClient -and -not (Test-Path -LiteralPath $Launcher -PathType Leaf)) {
    throw "Prism Launcher not found: $Launcher"
}

$gameDirectory = Join-Path $InstanceDirectory 'minecraft'
if (-not (Test-Path -LiteralPath $gameDirectory -PathType Container)) {
    throw "Prism instance game directory not found: $gameDirectory"
}
$request = Join-Path $gameDirectory '.universalcraft-client-smoke-request'
$marker = Join-Path $gameDirectory '.universalcraft-client-smoke-ready'
if (Test-Path -LiteralPath $request) {
    throw "A client smoke test is already pending in $InstanceDirectory"
}

try {
    Set-Content -LiteralPath $request -Value 'CLIENT_SMOKE' -NoNewline
    Remove-Item -LiteralPath $marker -Force -ErrorAction SilentlyContinue
    $launcherProcess = if ($StartClient) { & $StartClient } else {
        Start-Process -FilePath $Launcher -ArgumentList @('--launch', $Instance) -PassThru
    }
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)

    while ([DateTime]::UtcNow -lt $deadline) {
        if ($StartClient -and $launcherProcess.HasExited) { throw 'Client exited before CLIENT_STARTED.' }
        if (Test-Path -LiteralPath $marker -PathType Leaf) {
            $result = Get-Content -LiteralPath $marker -Raw
            if ($result.Trim() -ne 'CLIENT_STARTED') {
                throw "Unexpected client smoke marker contents: $result"
            }
            Write-Output "PASS: Client '$Instance' reached Fabric CLIENT_STARTED."
            return
        }
        Start-Sleep -Seconds 2
    }

    $message = "FAIL: Prism instance '$Instance' did not reach Fabric CLIENT_STARTED within $TimeoutSeconds seconds."
    if (-not $launcherProcess.HasExited) {
        $message += " Prism launcher process $($launcherProcess.Id) is still running."
    }
    throw $message
}
finally {
    Remove-Item -LiteralPath $request -Force -ErrorAction SilentlyContinue
    Remove-Item -LiteralPath $marker -Force -ErrorAction SilentlyContinue
}
