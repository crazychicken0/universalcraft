$ErrorActionPreference = 'Stop'
$root = 'C:\Agents\UniversalCraftClientTest'
$shots = Join-Path $root 'client-play\minecraft\screenshots'
$archive = Join-Path $root 'render-evidence.zip'
$names = @('mixed-inventory.png', 'mixed-blocks.png', 'create-brass-in-tinkers.png',
    'create-brass-cast.png', 'create-bracket-before.png', 'create-bracket-after.png',
    'pulley-baseline.png', 'create-pulley.png', 'super-glue-applied.png',
    'special-inventory.png', 'quark-trowel-modded-block.png', 'supplementaries-cookie-jar.png',
    'furniture-oven.png', 'oddities-crate.png', 'rejoined.png')
$files = @($names | ForEach-Object { Join-Path $shots $_ } | Where-Object { Test-Path -LiteralPath $_ })
if (!$files.Count) { throw "No screenshots in $shots" }
Compress-Archive -LiteralPath $files -DestinationPath $archive -Force
Get-Item -LiteralPath $archive | Select-Object Name,Length
$files | ForEach-Object { [IO.Path]::GetFileName($_) }
