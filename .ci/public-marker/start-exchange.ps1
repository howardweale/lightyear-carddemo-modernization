param([Parameter(Mandatory=$true)][string]$Kit)
$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest
$enc=New-Object Text.UTF8Encoding($false)
$Base='C:\Program Files\Lightyear-Public-Exchange-R5'
$InDir=Join-Path $Base 'to-windows'
$OutDir=Join-Path $Base 'to-wsl'
$Pins=@{
  'wsl_marker.py'='9c2b2064543d6b5a229b16dc2631c6bcca4616f84b5bae404ebfe1b4a1e28479'
  'protocol.py'='d06d7e25203e99732e1a0be8be41ea424b4d9f543741d250b8c0937e6aa1be4b'
}
$Outcome='BLOCKED';$ResultHash='';$ResultKnown=$false;$RoleVerified=$false
$Code='standard-launch'
function PublicRefusal([string]$Check,[Exception]$Failure){
    $type=$Failure.GetBaseException().GetType().Name
    if($type -cnotmatch '^[A-Za-z][A-Za-z0-9]{0,79}$'){$type='Exception'}
    return "PUBLIC-MARKER-REFUSED $Check $type"
}
function Need([bool]$Okay,[string]$What){if(-not $Okay){$script:Code=$What;throw [InvalidOperationException]::new($What)}}
function Hash([byte[]]$b){$h=[Security.Cryptography.SHA256]::Create();try{return ([BitConverter]::ToString($h.ComputeHash($b))).Replace('-','').ToLowerInvariant()}finally{$h.Dispose()}}
function Inputs([string]$name){
    $bytes=[IO.File]::ReadAllBytes((Join-Path $Kit $name))
    Need ((Hash $bytes) -ceq $Pins[$name]) 'kit-pin'
    return ,$bytes
}
function Put([string]$leaf,[byte[]]$data){
    $file=Join-Path $InDir $leaf
    $tmp=$file+'.pending'
    $f=[IO.File]::Open($tmp,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write,[IO.FileShare]::None)
    try{$f.Write($data,0,$data.Length);$f.Flush($true)}finally{$f.Dispose()}
    [IO.File]::Move($tmp,$file)
}
function WaitPublic([string]$leaf,[int]$seconds){
    $wait=[Diagnostics.Stopwatch]::StartNew()
    while(-not [IO.File]::Exists((Join-Path $OutDir $leaf))){
        Need (-not [IO.File]::Exists((Join-Path $OutDir 'refusal'))) 'admin-refusal'
        Need ($wait.Elapsed.TotalSeconds -lt $seconds) 'wait-expired'
        Start-Sleep -Milliseconds 100
    }
}
function CheckProbeExit([string]$Role,[int]$ExitCode,[string]$OutputText,[string]$ErrorText){
    Need ($Role -cin @('standard','foreign')) 'linux-observation'
    Need ($ErrorText.Length -eq 0 -and $OutputText.Length -lt 2048) 'linux-observation'
    if($ExitCode -eq 2 -and $OutputText -cmatch '\A\{"refusal":"([A-Za-z-]{1,40})"\}\r?\n\z'){
        $reason=$Matches[1]
        $known=@('ack-changed', 'ack-write', 'scratch-bytes', 'scratch-write-allowed', 'probe-os-error-EINVAL', 'probe-os-error-EACCES', 'probe-os-error-EPERM', 'probe-os-error-ENOENT', 'probe-os-error-EEXIST', 'probe-os-error-EIO', 'probe-os-error-EROFS', 'probe-os-error-ENOSPC', 'probe-os-error-ENOSYS', 'probe-os-error-EOPNOTSUPP', 'probe-os-error-ELOOP', 'probe-os-error-ENOTDIR', 'probe-os-error-EISDIR', 'probe-os-error-EAGAIN', 'probe-os-error-EBUSY', 'probe-os-error-EXDEV', 'arguments', 'challenge-bytes', 'clock-ahead', 'clock-still-behind', 'consumer-obtained-write', 'expired', 'foreign-uid', 'marker-json', 'marker-size', 'marker-type', 'observation-unavailable', 'overwrite-possible', 'principal', 'probe-missing', 'probe-os-error', 'probe-permission', 'read-only-mount', 'stale-message', 'standard-uid', 'timestamp-type', 'unexpected-mount', 'unverified-drvfs', 'wsl-two')
        if($reason -cin $known){Need $false ("linux-"+$Role+"-"+$reason)}
    }
    Need ($ExitCode -eq 0) 'linux-observation'
}
function ReportWithdrawal([string]$Line){
    Write-Output $Line
    if($RoleVerified){
        try{Put 'withdrawn' ($enc.GetBytes($Line+[char]10))}
        catch{Write-Output 'WITHDRAWN NOTE UNAVAILABLE'}
    }
}
function RunLinux([string]$role,[byte[]]$program){
    $pi=New-Object Diagnostics.ProcessStartInfo
    $pi.FileName=Join-Path ([Environment]::SystemDirectory) 'wsl.exe'
    if($role -eq 'standard'){$subject=''}else{$subject='--user nobody '}
    $pi.Arguments="--distribution $Distro --cd / ${subject}--exec /usr/bin/timeout --kill-after=2s 45s /usr/bin/python3 -I -B -S - $role $Nonce"
    $pi.UseShellExecute=$false; $pi.RedirectStandardInput=$true
    $pi.RedirectStandardOutput=$true; $pi.RedirectStandardError=$true
    $pi.StandardOutputEncoding=$enc; $pi.StandardErrorEncoding=$enc
    $proc=[Diagnostics.Process]::Start($pi)
    try {
        $stdout=$proc.StandardOutput.ReadToEndAsync();$stderr=$proc.StandardError.ReadToEndAsync()
        $proc.StandardInput.BaseStream.Write($program,0,$program.Length)
        $proc.StandardInput.BaseStream.Close()
        if(-not $proc.WaitForExit(55000)){$proc.Kill();Need ($proc.WaitForExit(3000)) 'wsl-client-stop-unconfirmed';Need $false 'linux-observation-timeout'}
        CheckProbeExit $role $proc.ExitCode $stdout.Result $stderr.Result
        $row=$stdout.Result | ConvertFrom-Json
        Need ($row.phase -ceq $role -and $row.op -ceq $Nonce) 'linux-join'
        return $row
    } finally {try{if(-not $proc.HasExited){$proc.Kill();[void]$proc.WaitForExit(3000)}}finally{$proc.Dispose()}}
}
try {
    Need ([Environment]::Is64BitProcess -and $PSVersionTable.PSEdition -eq 'Desktop') 'powershell-version'
    $standard=[Security.Principal.WindowsIdentity]::GetCurrent()
    Need (-not (New-Object Security.Principal.WindowsPrincipal($standard)).IsInRole(
        [Security.Principal.WindowsBuiltInRole]::Administrator)) 'standard-token'
    Need ([IO.Directory]::Exists($Base) -and [IO.File]::Exists((Join-Path $OutDir 'ready')) -and -not [IO.File]::Exists((Join-Path $InDir 'peer-ready'))) 'fresh-admin-rendezvous'
    $Code='standard-kit'
    $Kit=(Get-Item -LiteralPath $Kit).FullName
    Need ($Kit -match '^[cC]:\\' -and -not $Kit.StartsWith($Base,[StringComparison]::OrdinalIgnoreCase)) 'kit-location'
    foreach($name in $Pins.Keys){[void](Inputs $name)}
    $wsl=Join-Path ([Environment]::SystemDirectory) 'wsl.exe'
    $Code='running-distro-query'
    $names=@(& $wsl --list --running --quiet | ForEach-Object {$_ -replace [char]0,''} | ForEach-Object {$_.Trim()} | Where-Object {$_})
    Need ($LASTEXITCODE -eq 0 -and $names.Count -eq 1 -and $names[0] -match '^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$') 'one-running-distro'
    $Distro=$names[0]
    $Code='rendezvous-acl'
    $acl=[IO.Directory]::GetAccessControl($Base)
    $ours=@($acl.GetAccessRules($true,$false,[Security.Principal.SecurityIdentifier]) | Where-Object {$_.IdentityReference.Value -eq $standard.User.Value})
    Need ($acl.AreAccessRulesProtected -and $ours.Count -eq 1 -and ($ours[0].FileSystemRights -band [Security.AccessControl.FileSystemRights]::WriteData) -eq 0) 'standard-sid-binding'
    $Code='ready-read'
    $Nonce=[IO.File]::ReadAllText((Join-Path $OutDir 'ready'),$enc).TrimEnd([char]10)
    Need ($Nonce -cmatch '^[0-9a-f]{64}$') 'nonce'
    $RoleVerified=$true
    $protocol=[Convert]::ToBase64String((Inputs 'protocol.py'))
    $prefix="import base64,sys,types`nm=types.ModuleType('protocol');exec(base64.b64decode('$protocol'),m.__dict__);sys.modules['protocol']=m`n"
    $program=$enc.GetBytes($prefix+$enc.GetString((Inputs 'wsl_marker.py')))
    $Code='peer-ready-write'
    Put 'peer-ready' ($enc.GetBytes($Nonce+"`n"))
    WaitPublic '000.message' 30
    $Code='standard-observation'
    $a=RunLinux 'standard' $program
    $Code='foreign-observation'
    $b=RunLinux 'foreign' $program
    $obs=[ordered]@{schema='marker-observations/1';nonce=$Nonce;challenge_sha256=$a.challenge_sha256;ack_sha256=$a.ack_sha256;consumer_write_denied=$a.consumer_write_denied;atomic_no_replace=$a.atomic_no_replace;unrelated_uid_read_denied=$b.unrelated_uid_read_denied;unrelated_uid_write_denied=$b.unrelated_uid_write_denied;interop_disabled_observed=$b.interop_disabled_observed;wsl_standard_sid_match=$true}
    $Code='observation-write'
    Put 'observed.json' ($enc.GetBytes(($obs|ConvertTo-Json -Compress)+"`n"))
    WaitPublic '002.result' 60
    $Code='result-read'
    $result=[IO.File]::ReadAllBytes((Join-Path $OutDir '002.result'))
    $v=$enc.GetString($result)|ConvertFrom-Json
    Need ($v.nonce -ceq $Nonce -and $v.status -in @('BLOCKED','OBSERVED-SCOPED') -and $v.schema -ceq 'public-cross-boundary-readback/1') 'result-binding'
    $Outcome=$v.status; $ResultHash=Hash $result; $ResultKnown=$true
    Write-Output "$Outcome PUBLIC MARKER RESULT $ResultHash"
} catch {
    $line=PublicRefusal $Code $_.Exception
    ReportWithdrawal $line
} finally {
    if($RoleVerified){
        Write-Output 'UAC = UAC responses. EXTRA = other manual actions, including setup and extra console starts. Exclude both program starts, UAC and this submission from EXTRA.'
        Write-Output 'CREDENTIALS = UAC responses that included a credential entry. This overlaps UAC and is counted separately. Total = 2 starts + UAC + EXTRA + 1 submission.'
        $counts=Read-Host 'Enter uac=N extra=N credentials=N with observed counts, or unknown'
        if($counts -cmatch '\Auac=(0|[1-9][0-9]?) extra=(0|[1-9][0-9]?) credentials=(0|[1-9][0-9]?)\z' -and [int]$Matches[3] -le [int]$Matches[1]){
            $u=[int]$Matches[1];$other=[int]$Matches[2];$creds=[int]$Matches[3]
            $touch=[ordered]@{schema='public-marker-operator-touches/1';nonce=$Nonce;ends_at='counter-submitted';status=$Outcome;result_sha256=$ResultHash;starts=2;count_submissions=1;uac_responses_operator_observed=$u;other_manual_operator_observed=$other;credential_submissions_overlapping_uac=$creds;sum=(3+$u+$other);live_stick_touches=0;private_verifier_prompts=0}
            $bytes=$enc.GetBytes(($touch|ConvertTo-Json -Compress)+"`n")
            if($ResultKnown){Put 'touches.json' $bytes}
            Write-Output ("TOUCHES "+$touch.sum+" READBACK "+(Hash $bytes)+" "+($touch|ConvertTo-Json -Compress))
        } else {$Outcome='BLOCKED';Write-Output 'TOUCH COUNT UNVERIFIED'}
    }
}
if($Outcome -cne 'OBSERVED-SCOPED'){exit 2}
