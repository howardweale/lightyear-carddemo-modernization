param()
$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest

# Load only named function definitions. The CI test never enters the operator programs.
# Function parameters are on the FunctionDefinitionAst, outside Body.
# Install the full definition in script scope using its original declarations.
function Use-Definitions([string]$File,[string[]]$Names){
    $tokens=$null
    $errors=$null
    $tree=[Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot $File),[ref]$tokens,[ref]$errors)
    if($errors.Count){throw 'source parse error'}
    foreach($name in $Names){
        $found=@($tree.FindAll({param($n) $n -is [Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -ceq $name},$false))
        if($found.Count -ne 1){throw 'function count'}
        $definition=$found[0].Extent.Text.Replace("function $name","function script:$name")
        . ([ScriptBlock]::Create($definition))
    }
}
Use-Definitions 'exchange-admin.ps1' @('AssertInboundAcl','Require','PublicRefusal','NewInboundAcl')
$AdminSid=[Security.Principal.SecurityIdentifier]::new('S-1-5-21-101-202-303-1101')
$StandardSid=[Security.Principal.SecurityIdentifier]::new('S-1-5-21-101-202-303-1102')
$acl=NewInboundAcl
$expected=[Security.AccessControl.RawSecurityDescriptor]::new($acl.GetSecurityDescriptorBinaryForm(),0)
function Raw([string]$Descriptor){return [Security.AccessControl.RawSecurityDescriptor]::new($Descriptor)}
$admin="(A;OICI;0x1200a9;;;$AdminSid)"
$self="(A;;0x1200ab;;;$StandardSid)"
$child="(A;OIIO;0x1301bf;;;$StandardSid)"
$ordered="D:P$self$child$admin"
$builtOrder="D:P$admin$self$child"
if((Raw $ordered).GetSddlForm('Access') -ceq (Raw $builtOrder).GetSddlForm('Access')){throw 'fixture failed to exercise sequence'}
AssertInboundAcl $expected (Raw $ordered)
AssertInboundAcl $expected (Raw $builtOrder)
Write-Output 'PASS operator-reported order and construction order'
function Refuses([string]$Name,[string]$Descriptor,[string]$ExpectedCode){
    $script:Code='unexpected'
    try {AssertInboundAcl $expected (Raw $Descriptor)}
    catch {
        $line=PublicRefusal $script:Code $_.Exception
        if($line -cne "PUBLIC-MARKER-REFUSED $ExpectedCode InvalidOperationException"){throw "wrong refusal for $Name"}
        Write-Output "PASS $Name"
        return
    }
    throw "unexpected acceptance for $Name"
}
Refuses 'unprotected' $ordered.Replace('D:P','D:') 'inbound-acl-protection'
Refuses 'missing entry' "D:P$self$admin" 'inbound-acl-count'
Refuses 'extra entry' ($ordered+$child) 'inbound-acl-count'
Refuses 'duplicate replacing missing entry' "D:P$self$self$admin" 'inbound-acl-rule'
Refuses 'wrong SID' $ordered.Replace($AdminSid.Value,$StandardSid.Value) 'inbound-acl-rule'
Refuses 'extra directory write bit' $ordered.Replace('0x1200ab','0x1200af') 'inbound-acl-rule'
Refuses 'missing Synchronize' $ordered.Replace('0x1301bf','0x0301bf') 'inbound-acl-rule'
Refuses 'inheritance changed' $ordered.Replace(';OIIO;',';OICIIO;') 'inbound-acl-rule'
Refuses 'inherit-only removed' $ordered.Replace(';OIIO;',';OI;') 'inbound-acl-rule'
Refuses 'deny entry' $ordered.Replace('(A;OIIO;','(D;OIIO;') 'inbound-acl-kind'
Refuses 'inherited entry' $ordered.Replace(';OIIO;',';OIIOID;') 'inbound-acl-kind'
foreach($program in @('exchange-admin.ps1','start-exchange.ps1')){
    Use-Definitions $program @('PublicRefusal')
    $err=[IO.IOException]::new('synthetic private path and synthetic SID')
    $line=PublicRefusal 'synthetic-read' $err
    if($line -cne 'PUBLIC-MARKER-REFUSED synthetic-read IOException'){throw 'unsafe refusal'}
}
Write-Output 'PASS refusal omits exception message in both programs'
