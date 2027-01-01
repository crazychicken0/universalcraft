$ErrorActionPreference = 'Stop'
$cache = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\.universalcraft\cache'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$wanted = @(
    'data/tconstruct/recipe/smeltery/melting/metal/zinc/ingot.json',
    'data/tconstruct/recipes/smeltery/melting/metal/zinc/ingot.json',
    'data/tconstruct/recipe/smeltery/alloys/molten_brass.json',
    'data/tconstruct/recipes/smeltery/alloys/molten_brass.json',
    'data/forge/tags/item/ingots/zinc.json',
    'data/forge/tags/items/ingots/zinc.json'
)
foreach ($file in Get-ChildItem -LiteralPath $cache -File -Filter '*.jar') {
    $zip = [IO.Compression.ZipFile]::OpenRead($file.FullName)
    try {
        $found = @($wanted | Where-Object { $null -ne $zip.GetEntry($_) })
        if ($found.Count -eq 0) { continue }
        "JAR $($file.Name)"
        foreach ($name in $found) {
            "FILE $name"
            $reader = [IO.StreamReader]::new($zip.GetEntry($name).Open())
            try { $reader.ReadToEnd() } finally { $reader.Dispose() }
        }
    } finally { $zip.Dispose() }
}
