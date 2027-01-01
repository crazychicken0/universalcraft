$log = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\logs\latest.log'
Select-String -LiteralPath $log -Pattern 'MinecraftServerMixin|MixinMinecraftServer|biolith.*(error|failed|Critical injection)' -Context 0,3 |
    Select-Object -Last 22 | ForEach-Object { $_.Line; $_.Context.PostContext }
Select-String -LiteralPath $log -Pattern 'SoftFluidInternalImpl|TagsUpdatedEvent cannot run|Failed to register fluid' -Context 10,5 |
    Select-Object -Last 21 | ForEach-Object { $_.Context.PreContext; $_.Line; $_.Context.PostContext }
