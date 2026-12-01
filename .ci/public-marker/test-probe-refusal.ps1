param([Parameter(Mandatory=$true)][string]$WireFixture)
$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest
# Load only the four reviewed functions; neither operator entry point runs.
$t=$null
$errors=$null
$tree=[Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot 'start-exchange.ps1'),[ref]$t,[ref]$errors)
if($errors.Count){throw 'source syntax'}
foreach($name in @('Need','CheckProbeExit','PublicRefusal','ReportWithdrawal')){
    $defs=@($tree.FindAll({param($n) $n -is [Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -ceq $name},$false))
    if($defs.Count -ne 1){throw 'definition count'}
    . ([ScriptBlock]::Create($defs[0].Extent.Text))
}
$RoleVerified=$true
$enc=[Text.UTF8Encoding]::new($false)
function Put([string]$Leaf,[byte[]]$Data){
    if($Leaf -cne 'withdrawn' -or $null -ne $script:Note){throw 'unexpected write'}
    $script:Note=$enc.GetString($Data)
}
function ExpectRefusal([string]$Role,[int]$ExitCode,[string]$Wire,[string]$ErrText,[string]$Expected){
    $script:Code='initial'
    $script:Note=$null
    try{CheckProbeExit $Role $ExitCode $Wire $ErrText}
    catch{
        $line=PublicRefusal $script:Code $_.Exception
        $out=@(ReportWithdrawal $line)
        $wanted="PUBLIC-MARKER-REFUSED $Expected InvalidOperationException"
        if($out.Count -ne 1 -or $out[0] -cne $wanted -or $script:Note -cne ($wanted+[char]10)){throw 'refusal delivery'}
        return
    }
    throw 'refusal expected'
}
$wire=[IO.File]::ReadAllText($WireFixture)
ExpectRefusal 'standard' 2 $wire '' 'linux-standard-clock-ahead'
ExpectRefusal 'foreign' 2 ($wire.Replace('clock-ahead','foreign-uid')) '' 'linux-foreign-foreign-uid'
ExpectRefusal 'standard' 2 ($wire.Replace('clock-ahead','probe-os-error-EINVAL')) '' 'linux-standard-probe-os-error-EINVAL'
ExpectRefusal 'standard' 2 ($wire.Replace('clock-ahead','probe-os-error-EUNKNOWN')) '' 'linux-observation'
foreach($bad in @('unknown','Clock-Ahead','private/path','x","extra":"y')){
    ExpectRefusal 'standard' 2 ($wire.Replace('clock-ahead',$bad)) '' 'linux-observation'
}
ExpectRefusal 'standard' 2 ($wire+$wire) '' 'linux-observation'
ExpectRefusal 'standard' 2 ('x'*2048) '' 'linux-observation'
ExpectRefusal 'standard' 2 $wire 'unexpected stderr' 'linux-observation'
ExpectRefusal 'standard' 124 $wire '' 'linux-observation'
CheckProbeExit 'standard' 0 '{}' ''
Write-Output 'PASS Python refusal reached console and withdrawn note. Malformed and unexpected failure output stayed generic.'
