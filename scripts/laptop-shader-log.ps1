$ErrorActionPreference = 'Continue'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$gz = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\logs\2026-12-31-1.log.gz'
$in = [IO.File]::OpenRead($gz)
$g = New-Object IO.Compression.GZipStream($in, [IO.Compression.CompressionMode]::Decompress)
$r = New-Object IO.StreamReader($g)
$text = $r.ReadToEnd(); $r.Close()
$text -split "`n" | Select-String -Pattern 'UniversalCraft:|geometry loaders|model files|unregistered|ModelEvent|Registered Forge|supplementaries:jar' | Select-Object -First 60 | ForEach-Object { $_.ToString() }
