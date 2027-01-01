$ErrorActionPreference = 'Stop'
$jar = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\.universalcraft\cache\30420824c7f9fbca0317551c8fd6bbdce01c8d745edf5bc8d61e42393c5f0335-uc0.5.6-cf2720f2e3b7-mc26.4-anyway.jar'
& 'C:\Agents\UniversalCraft\jdk\25\bin\javap.exe' -classpath $jar -p -c net.mehvahdjukaar.moonlight.core.commands.ChangeDimensionCommand | Select-String -Pattern 'DimensionArgument|M27Arguments'
