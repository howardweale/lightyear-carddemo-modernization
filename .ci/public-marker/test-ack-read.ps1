$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest
$t=$null;$e=$null
$tree=[Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot 'exchange-admin.ps1'),[ref]$t,[ref]$e)
if($e.Count){throw 'parse'}
foreach($name in @('Require','WaitExactAck','AssertAckWindow')){
    $defs=@($tree.FindAll({param($n) $n -is [Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -ceq $name},$false))
    if($defs.Count -ne 1){throw 'definition count'}
    . ([ScriptBlock]::Create($defs[0].Extent.Text))
}
$InputDir=Join-Path ([IO.Path]::GetTempPath()) ('unused-public-fixture-'+[guid]::NewGuid().ToString('N'))
$queue=[Collections.Queue]::new()
function SessionFence {}
function Start-Sleep([int]$Milliseconds){}
function ReadAckLeaf([string]$Path){
    $v=$queue.Dequeue()
    if($v -is [Exception]){throw $v}
    return ,$v
}
$want=[byte[]](1,2,3)
$queue.Enqueue([ComponentModel.Win32Exception]::new(32))
$queue.Enqueue([byte[]]@())
$queue.Enqueue([byte[]](1,2))
$queue.Enqueue($want)
$got=WaitExactAck 'synthetic' $want
if([Convert]::ToBase64String($got) -cne [Convert]::ToBase64String($want) -or $queue.Count){throw 'exact read'}
foreach($bad in @('01-09','01-02-09','01-02-03-04')){
    $queue.Enqueue([byte[]]@($bad.Split('-')|ForEach-Object {[int]$_}))
    $script:Code='initial'
    try{[void](WaitExactAck 'synthetic' $want);throw 'unexpected acceptance'}
    catch{if($script:Code -cne 'reply-join' -or $queue.Count){throw}}
}
$queue.Enqueue([ComponentModel.Win32Exception]::new(5))
try{[void](WaitExactAck 'synthetic' $want);throw 'unexpected acceptance'}
catch{if($_.Exception.GetBaseException() -isnot [ComponentModel.Win32Exception] -or $_.Exception.GetBaseException().NativeErrorCode -ne 5){throw}}
$script:Code='initial'
try{AssertAckWindow ([pscustomobject]@{Elapsed=[timespan]::FromSeconds(60)});throw 'accepted deadline'}
catch{if($script:Code -cne 'ack-read-deadline'){throw}}
Write-Output 'PASS share contention, empty and exact-prefix reads, exact acceptance, mismatches, access error and deadline'
# Compile the reviewed reader on the Windows CI runner and exercise its two entry points.
# Only the ordinary-read methods are called on a fresh public temporary leaf.
$code=@($tree.FindAll({param($n)
    $n -is [Management.Automation.Language.StringConstantExpressionAst] -and
    $n.Value.Contains('public static class PublicMarkerWin')
},$true))
if($code.Count -eq 0){
    $code=@($tree.FindAll({param($n)
        $n -is [Management.Automation.Language.ExpandableStringExpressionAst] -and
        $n.Value.Contains('public static class PublicMarkerWin')
    },$true))
}
if($code.Count -ne 1){throw 'reviewed C# reader not found'}
Add-Type -TypeDefinition $code[0].Value
$leaf=[IO.Path]::GetTempFileName()
try{
    if(([PublicMarkerWin]::ReadAck($leaf)).Length -ne 0){throw 'empty ack snapshot'}
    $refused=$false
    try{[void][PublicMarkerWin]::ReadBounded($leaf)}catch{$refused=$_.Exception.GetBaseException().Message -ceq 'ordinary-small-file'}
    if(-not $refused){throw 'other marker accepted empty leaf'}
    [IO.File]::WriteAllBytes($leaf,$want)
    if([Convert]::ToBase64String([PublicMarkerWin]::ReadAck($leaf)) -cne [Convert]::ToBase64String($want)){throw 'ack file bytes'}
}finally{[IO.File]::Delete($leaf)}
Write-Output 'PASS ordinary Windows ack reader, empty ack distinction and exact bytes'
