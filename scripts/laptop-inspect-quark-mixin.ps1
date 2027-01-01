$ErrorActionPreference = 'Stop'
$project = 'C:\Agents\UniversalCraftClientTest'
$quark = Join-Path $project 'mods-input\Quark-4.1-482.jar'
$report = 'C:\Agents\UniversalCraftClientTest\client-full-smoke\minecraft\.universalcraft\cache\convert-1798762641476.txt'
$cache = Split-Path -Parent $report
$javap = 'C:\Agents\UniversalCraft\jdk\25\bin\javap.exe'
Write-Output 'QUARK MIXIN CLASS ENTRIES'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [IO.Compression.ZipFile]::OpenRead($quark)
try { $archive.Entries | Where-Object { $_.FullName -match 'HumanoidArmorLayerMixin\.class$' } | ForEach-Object { Write-Output $_.FullName } } finally { $archive.Dispose() }
Write-Output 'QUARK MIXIN BYTECODE / ANNOTATIONS'
& $javap -p -c -v -cp $quark 'org.violetmoon.quark.mixin.mixins.client.HumanoidArmorLayerMixin' |
    Select-String -Pattern 'quark_color_runes_mixin|renderArmor|WrapOperation|Redirect|Modify|@At|InjectionInfo|target=' -Context 2,3 |
    Select-Object -First 50 | ForEach-Object { Write-Output $_.ToString() }
Write-Output 'QUARK VERDICT'
$quarkVerdict = Get-ChildItem -LiteralPath $cache -Filter 'c05b1c9d39d37694d197ef84ffe70f9dbe995261333cc7c06610c7bff6d9599e*.verdict' -File | Select-Object -First 1
if ($quarkVerdict) { Get-Content -LiteralPath $quarkVerdict.FullName }
Write-Output 'REPORT QUARK MIXIN REFERENCES'
Select-String -Path $report -Pattern 'org/violetmoon/quark/mixin/mixins/client/HumanoidArmorLayerMixin|HumanoidArmorLayerMixin' -Context 1,1 |
    Select-Object -First 20 | ForEach-Object { Write-Output $_.ToString() }
