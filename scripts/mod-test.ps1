# Starts the 26.4 client on the laptop with any set of mods and an UCPlay script, and brings the log and
# screenshots back. It builds what is committed or staged here (git stash create), not untracked files.
#   mod-test.ps1 -Name tacz -Mods C:\x\a.jar,C:\x\b.jar -Play C:\x\play.txt [-NoBuild] [-Tests]
param([Parameter(Mandatory)][string]$Name, [Parameter(Mandatory)][string[]]$Mods, [Parameter(Mandatory)][string]$Play,
    [switch]$NoBuild, [switch]$Tests, [int]$Seconds = 420)
$ErrorActionPreference = 'Stop'
if ($Name -notmatch '^[\w-]+$') { throw 'Name: letters, digits, - and _ only' }
$repo = Split-Path -Parent $PSScriptRoot
$out = "D:\universalcraft\.work\mod-test\$Name"
$stage = "D:\universalcraft\.work\mod-test\stage"
New-Item -ItemType Directory -Force $out, $stage, "$stage\jars" | Out-Null
Remove-Item "$out\*" -Recurse -Force
$send = @("$stage\job.json")
if (-not $NoBuild) {
    $rev = git -C $repo stash create
    if (-not $rev) { $rev = 'HEAD' }
    git -C $repo archive --format=zip -o "$stage\src.zip" $rev
    if ($LASTEXITCODE) { throw 'git archive failed' }
    $send += "$stage\src.zip"
}
$sentList = "$stage\sent.txt"
$sent = @(if (Test-Path $sentList) { Get-Content $sentList })
$keys = @()
foreach ($mod in $Mods) {
    $file = Get-Item -LiteralPath $mod
    $key = "$($file.Name)|$($file.Length)"
    if ($sent -notcontains $key) { $send += $file.FullName; $keys += $key }
}
Copy-Item -LiteralPath $Play "$stage\play.txt" -Force
$send += "$stage\play.txt"
@{ name = $Name; mods = @($Mods | ForEach-Object { Split-Path $_ -Leaf }); build = -not $NoBuild; tests = [bool]$Tests; seconds = $Seconds } |
    ConvertTo-Json | Set-Content -Encoding ascii "$stage\job.json"
& "$env:USERPROFILE\.claude\scripts\laptop.ps1" -Project UniversalCraftDemo -Send $send -Script "$PSScriptRoot\mod-test-laptop.ps1" `
    -Get "C:/Agents/UniversalCraftDemo/result.zip" -To $out
$code = $LASTEXITCODE
if ($keys) { Add-Content $sentList $keys }
if (Test-Path "$out\result.zip") { Expand-Archive "$out\result.zip" $out -Force; Remove-Item "$out\result.zip" }
"results: $out"
exit $code
