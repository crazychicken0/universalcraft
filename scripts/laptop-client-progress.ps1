$project = 'C:\Agents\UniversalCraftClientTest'
foreach ($name in 'desktop-result.txt','desktop-client.log','client-full-smoke\out.txt','client-full-smoke\minecraft\.universalcraft-client-menu-ready','client-play\minecraft\logs\latest.log','client-play\minecraft\.universalcraft-client-models-ready') {
    $file = Get-Item -LiteralPath (Join-Path $project $name) -ErrorAction SilentlyContinue
    if (!$file) { continue }
    "$name $($file.LastWriteTime)"
    if ($name.EndsWith('-ready')) {
        Get-Content -LiteralPath $file.FullName -TotalCount 22
        Select-String -LiteralPath $file.FullName -Pattern '^FAIL .+? (missing model|missing texture|no GUI layers|no render submissions|java\.)' |
            ForEach-Object { $_.Matches[0].Groups[1].Value } |
            Group-Object | Sort-Object Count -Descending | Select-Object Count, Name
    } else {
        Get-Content -LiteralPath $file.FullName -Tail 8
        if ($name -like '*client-play*') {
            Select-String -LiteralPath $file.FullName -Pattern 'logged in|lost connection|DecoderException|EncoderException|Internal Exception|Unhandled exception|Encountered an unexpected exception|Exception caught|Couldn.t place player|Failed to handle packet|protocol error|Connection.*ERROR|Netty|Failed to serialize' -Context 0,9 |
                Select-Object -Last 12 | ForEach-Object { $_.Line; $_.Context.PostContext }
            Select-String -LiteralPath $file.FullName -Pattern 'Failed to parse .* from pack' -Context 0,24 | Select-Object -Last 6 |
                ForEach-Object { $_.Line; $_.Context.PostContext }
            Select-String -LiteralPath $file.FullName -Pattern 'Failed to parse|Failed to load registries|Missing key in|Unbound values|Failed to load element|Registry Loading|Errors in registry' |
                Select-Object -Last 52 | ForEach-Object Line
            Select-String -LiteralPath $file.FullName -Pattern 'UCPLAY|Starting integrated|Preparing level|failed to load|Could not load|QuickPlay|Missing registry|Errors in registry' |
                Select-Object -Last 22 | ForEach-Object Line
        }
        if ($name -eq 'client-full-smoke\out.txt') {
            Select-String -LiteralPath $file.FullName -SimpleMatch 'Dest texture' -Context 3,14 | Select-Object -First 3
            Select-String -LiteralPath $file.FullName -Pattern 'Sound engine started|Created: .*atlas|Failed to reload|Reloading ResourceManager|Resource reload failed|model probe|Starting Minecraft' |
                Select-Object -Last 12 | ForEach-Object Line
        }
    }
}
$debug = 'C:\Agents\UniversalCraftClientTest\client-play\minecraft\debug'
Get-ChildItem -LiteralPath $debug -Recurse -File -ErrorAction SilentlyContinue |
    Where-Object Name -match 'disconnect' | Sort-Object LastWriteTime -Descending | Select-Object -First 2 |
    ForEach-Object { Get-Content -LiteralPath $_.FullName -TotalCount 30 }
