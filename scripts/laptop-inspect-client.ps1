$ErrorActionPreference = 'Continue'
foreach ($path in @('C:\Agents\UniversalCraft\client\cl-testbuild', 'C:\Agents\UniversalCraft\client\base', 'C:\Agents\UniversalCraft\round50b\in', 'C:\Agents\UniversalCraft\round50b\mods')) {
    if (Test-Path -LiteralPath $path) {
        Write-Output "PATH $path"
        Get-ChildItem -LiteralPath $path -Force | Select-Object -First 30 | ForEach-Object { Write-Output "  $($_.Name) [$($_.Mode)]" }
    } else { "MISSING $path" }
}
Write-Output 'PRIOR CLIENT LAUNCHER'
Get-Content -LiteralPath 'C:\Agents\UniversalCraft\client\cl-testbuild\run-loader.ps1' -TotalCount 140
Write-Output 'INSTANCE METADATA'
Get-Content -LiteralPath 'C:\Agents\UniversalCraft\client\cl-testbuild\mmc-pack.json' -TotalCount 80
Write-Output 'PRIOR CLIENT OUTPUT TAIL'
Get-Content -LiteralPath 'C:\Agents\UniversalCraft\client\cl-testbuild\out.txt' -Tail 24
foreach ($path in @('C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\logs\latest.log', 'C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\.universalcraft\cache')) {
    if (Test-Path -LiteralPath $path -PathType Leaf) {
        Write-Output "CLIENT LOG $path"
        Select-String -Path $path -Pattern 'HumanoidArmorLayerMixin|NoSuchMethodError|Exception|conversion report|convert-' | Select-Object -Last 30 | ForEach-Object { Write-Output $_.Line }
    } elseif (Test-Path -LiteralPath $path -PathType Container) {
        Write-Output "CACHE $path"
        Get-ChildItem -LiteralPath $path -File | Sort-Object LastWriteTime -Descending | Select-Object -First 20 | ForEach-Object { Write-Output "  $($_.Name) $($_.Length)" }
        $report = Get-ChildItem -LiteralPath $path -Filter 'convert-*.txt' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($report) {
            Write-Output 'REPORT MATCHES'
            Select-String -Path $report.FullName -Pattern 'HumanoidArmorLayer|quark_color_runes|ArmorLayerMixin' -Context 2,2 | Select-Object -First 20 | ForEach-Object { Write-Output $_.ToString() }
        }
    }
}
foreach ($path in @('C:\Agents\UniversalCraft\round50b\run\mods', 'C:\Agents\UniversalCraft\round50b\in')) {
    Write-Output "JARS IN $path"
    Get-ChildItem -LiteralPath $path -Filter '*.jar' -File -Recurse -ErrorAction SilentlyContinue | ForEach-Object { Write-Output "  $($_.FullName) ($($_.Length))" }
}
Write-Output 'SESSION'
cmd /c 'query session'
Write-Output 'CLIENT PROCESSES'
Get-Process -Name explorer, prismlauncher, javaw, java -ErrorAction SilentlyContinue | ForEach-Object { Write-Output "$($_.Name) $($_.Id) Session=$($_.SessionId) $($_.Path)" }
Write-Output "INSPECT SESSION $((Get-Process -Id $PID).SessionId)"
foreach ($path in @('C:\Agents\UniversalCraft\client', 'C:\Agents\UniversalCraft\round50b\client', 'C:\Agents\UniversalCraft\round50b\run', 'C:\Agents\UniversalCraft\round50b\out')) {
    if (Test-Path -LiteralPath $path) {
        Write-Output "PATH $path"
        Get-ChildItem -LiteralPath $path -Force | Select-Object -First 20 | ForEach-Object { Write-Output "  $($_.Name) [$($_.Mode)] $($_.LastWriteTime)" }
    }
}
