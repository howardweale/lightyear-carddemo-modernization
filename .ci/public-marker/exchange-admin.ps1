$ErrorActionPreference='Stop'
Set-StrictMode -Version Latest
$Utf8=New-Object Text.UTF8Encoding($false)
$Base='C:\Program Files\Lightyear-Public-Exchange-R5'
$InputDir=Join-Path $Base 'to-windows'
$OutputDir=Join-Path $Base 'to-wsl'
$Nonce=[guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N')
$Ready=$false
$Code='initial'
function Require([bool]$Condition,[string]$Reason){if(-not $Condition){$script:Code=$Reason;throw [InvalidOperationException]::new($Reason)}}
function Dig([byte[]]$Bytes){$h=[Security.Cryptography.SHA256]::Create();try{return ([BitConverter]::ToString($h.ComputeHash($Bytes))).Replace('-','').ToLowerInvariant()}finally{$h.Dispose()}}
function FreshFile([string]$Path,[byte[]]$Bytes){
    $f=[IO.File]::Open($Path,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write,[IO.FileShare]::None)
    try {$f.Write($Bytes,0,$Bytes.Length); $f.Flush($true)}finally{$f.Dispose()}
}
function TextBytes([string]$Text){return ,$Utf8.GetBytes($Text)}
function SetRoleAcl([string]$Path,$ARights,$SRights){
    $acl=New-Object Security.AccessControl.DirectorySecurity
    $acl.SetAccessRuleProtection($true,$false)
    foreach($pair in @(@($AdminSid,$ARights),@($StandardSid,$SRights))){
        $rule=New-Object Security.AccessControl.FileSystemAccessRule(
            $pair[0],[Security.AccessControl.FileSystemRights]$pair[1],
            [Security.AccessControl.InheritanceFlags]'ObjectInherit,ContainerInherit',
            [Security.AccessControl.PropagationFlags]::None,[Security.AccessControl.AccessControlType]::Allow)
        $acl.AddAccessRule($rule)
    }
    [IO.Directory]::SetAccessControl($Path,$acl)
    $actual=[IO.Directory]::GetAccessControl($Path)
    Require ($actual.AreAccessRulesProtected -and $actual.Access.Count -eq 2) 'dacl-shape'
    foreach($pair in @(@($AdminSid,$ARights),@($StandardSid,$SRights))){
        $rule=@($actual.GetAccessRules($true,$false,[Security.Principal.SecurityIdentifier])|Where-Object {$_.IdentityReference.Value -eq $pair[0].Value})
        Require ($rule.Count -eq 1 -and $rule[0].AccessControlType -eq 'Allow' -and
            -not $rule[0].IsInherited -and $rule[0].InheritanceFlags -eq 'ObjectInherit,ContainerInherit' -and
            $rule[0].PropagationFlags -eq 'None' -and
            ([int]$rule[0].FileSystemRights -band (-bnot 1048576)) -eq ([int][Security.AccessControl.FileSystemRights]$pair[1] -band (-bnot 1048576))) 'dacl-rights'
    }
}
function PublicRefusal([string]$Check,[Exception]$Failure){
    $type=$Failure.GetBaseException().GetType().Name
    if($type -cnotmatch '^[A-Za-z][A-Za-z0-9]{0,79}$'){$type='Exception'}
    return "PUBLIC-MARKER-REFUSED $Check $type"
}
function AssertInboundAcl([Security.AccessControl.RawSecurityDescriptor]$Expected,
                          [Security.AccessControl.RawSecurityDescriptor]$Observed){
    # Raw masks include Synchronize. AceFlags cover inheritance and propagation.
    # Only the three ordinary explicit Allow entries may participate in this match.
    $rules=$Observed.DiscretionaryAcl
    Require (($Observed.ControlFlags -band [Security.AccessControl.ControlFlags]::DiscretionaryAclProtected) -ne 0) 'inbound-acl-protection'
    Require ($null -ne $rules -and $rules.Count -eq 3 -and $Expected.DiscretionaryAcl.Count -eq 3) 'inbound-acl-count'
    foreach($rule in $rules){
        Require ($rule -is [Security.AccessControl.CommonAce] -and
            $rule.AceType -eq [Security.AccessControl.AceType]::AccessAllowed -and
            -not $rule.IsInherited) 'inbound-acl-kind'
    }
    foreach($wanted in $Expected.DiscretionaryAcl){
        $matches=@($rules | Where-Object {
            $_.SecurityIdentifier.Equals($wanted.SecurityIdentifier) -and
            $_.AccessMask -eq $wanted.AccessMask -and $_.AceFlags -eq $wanted.AceFlags -and
            $_.AceType -eq $wanted.AceType
        })
        Require ($matches.Count -eq 1) 'inbound-acl-rule'
    }
}
function NewInboundAcl {
    # The standard producer can create leaves. It cannot rename, remove, or set
    # a reparse point on the inbox directory that the elevated reader opens.
    $acl=New-Object Security.AccessControl.DirectorySecurity
    $acl.SetAccessRuleProtection($true,$false)
    $rules=@(
        (New-Object Security.AccessControl.FileSystemAccessRule($AdminSid,'ReadAndExecute','ContainerInherit,ObjectInherit','None','Allow')),
        (New-Object Security.AccessControl.FileSystemAccessRule($StandardSid,'ReadAndExecute,CreateFiles','None','None','Allow')),
        (New-Object Security.AccessControl.FileSystemAccessRule($StandardSid,'Modify','ObjectInherit','InheritOnly','Allow'))
    )
    foreach($rule in $rules){$acl.AddAccessRule($rule)}
    return $acl
}
function SetInboundAcl([string]$Path){
    $script:Code='inbound-acl-build'
    $acl=NewInboundAcl
    $script:Code='inbound-acl-write'
    [IO.Directory]::SetAccessControl($Path,$acl)
    $script:Code='inbound-acl-read'
    $actual=[IO.Directory]::GetAccessControl($Path)
    $script:Code='inbound-acl-decode'
    $expected=[Security.AccessControl.RawSecurityDescriptor]::new($acl.GetSecurityDescriptorBinaryForm(),0)
    $observed=[Security.AccessControl.RawSecurityDescriptor]::new($actual.GetSecurityDescriptorBinaryForm(),0)
    AssertInboundAcl $expected $observed
}
function SessionFence {
    $p=Get-Process -Id $PID
    Require ($p.StartTime.ToUniversalTime().Ticks -eq $ProcessStart -and $p.SessionId -eq $Session -and
        [PublicMarkerWin]::ConsoleSession() -eq $Session -and
        [PublicMarkerWin]::ConsoleAccount() -eq $Account -and
        [Security.Principal.WindowsIdentity]::GetCurrent().User.Value -eq $AdminSid.Value) 'session-changed'
    $channel=Get-WinEvent -ListLog $Log
    $newest=(Get-WinEvent -LogName $Log -MaxEvents 1).RecordId
    Require ($channel.IsEnabled -and $channel.OldestRecordNumber -le $Watermark -and $newest -ge $Watermark) 'session-log-gap'
    $query="*[System[(EventRecordID > $Watermark) and (EventID=21 or EventID=22 or EventID=23 or EventID=24 or EventID=25 or EventID=39 or EventID=40)]]"
    $issues=@()
    $changes=@(Get-WinEvent -LogName $Log -FilterXPath $query -MaxEvents 1 -ErrorAction SilentlyContinue -ErrorVariable issues)
    foreach($issue in $issues){Require ($issue.FullyQualifiedErrorId -like 'NoMatchingEventsFound*') 'session-log-query'}
    Require ($changes.Count -eq 0 -and $Clock.Elapsed.TotalSeconds -lt 600) 'session-event-or-deadline'
}
function ReadAckLeaf([string]$Path){return ,([PublicMarkerWin]::ReadAck($Path))}
function AssertAckWindow($Timer){
    SessionFence
    Require ($Timer.Elapsed.TotalSeconds -lt 60) 'ack-read-deadline'
    Require (-not [IO.File]::Exists((Join-Path $InputDir 'withdrawn'))) 'peer-refused'
}
function WaitExactAck([string]$Path,[byte[]]$Expected){
    $wait=[Diagnostics.Stopwatch]::StartNew()
    while($true){
        AssertAckWindow $wait
        try{[byte[]]$bytes=ReadAckLeaf $Path}
        catch{
            $cause=$_.Exception.GetBaseException()
            if($cause -isnot [ComponentModel.Win32Exception] -or $cause.NativeErrorCode -ne 32){throw}
            Start-Sleep -Milliseconds 100
            continue
        }
        Require ($bytes.Length -le $Expected.Length) 'reply-join'
        for($i=0;$i -lt $bytes.Length;$i++){
            Require ($bytes[$i] -eq $Expected[$i]) 'reply-join'
        }
        if($bytes.Length -eq $Expected.Length){AssertAckWindow $wait;return ,$bytes}
        Start-Sleep -Milliseconds 100
    }
}
function R1Message([long]$Stamp){
    $v=[ordered]@{checks=@('synthetic-observation');deadline=($Stamp+7200);observed_at=$Stamp;operation=$Op;payload_sha256=$MarkerDigest;phase='opening';previous_ack=('0'*64);schema='public-window-message/1';sender='windows';seq=0;window_nonce=$Nonce}
    return ,(TextBytes (($v|ConvertTo-Json -Compress)+"`n"))
}
function R1Ack([byte[]]$First){
    $v=[ordered]@{message_sha256=(Dig $First);nonce=$Nonce;operation=$Op;receiver='wsl';schema='public-window-ack/1';seq=0}
    return ,(TextBytes (($v|ConvertTo-Json -Compress)+"`n"))
}
try {
    $Code='win32-witness'
    Add-Type -TypeDefinition @"
using System;
using System.IO;
using System.ComponentModel;
using System.Runtime.InteropServices;
using Microsoft.Win32.SafeHandles;
public static class PublicMarkerWin {
 [DllImport("kernel32",CharSet=CharSet.Unicode,SetLastError=true)] static extern bool CreateDirectory(string p,IntPtr sa);
 public static void NewDir(string p){if(!CreateDirectory(p,IntPtr.Zero))throw new Win32Exception();}
 [DllImport("kernel32")] static extern uint WTSGetActiveConsoleSessionId();
 public static int ConsoleSession(){return checked((int)WTSGetActiveConsoleSessionId());}
 [StructLayout(LayoutKind.Sequential)] struct Wts {public int id;public IntPtr name;public int state;}
 [DllImport("wtsapi32",SetLastError=true)] static extern bool WTSEnumerateSessionsW(IntPtr s,int a,int b,out IntPtr p,out int n);
 [DllImport("wtsapi32",SetLastError=true)] static extern bool WTSQuerySessionInformationW(IntPtr s,int id,int c,out IntPtr p,out int n);
 [DllImport("wtsapi32")] static extern void WTSFreeMemory(IntPtr p);
 static string Info(int id,int c){IntPtr p;int n;if(!WTSQuerySessionInformationW(IntPtr.Zero,id,c,out p,out n))throw new Win32Exception();try{return Marshal.PtrToStringUni(p)??"";}finally{WTSFreeMemory(p);}}
 public static string ConsoleAccount(){IntPtr p;int n;if(!WTSEnumerateSessionsW(IntPtr.Zero,0,1,out p,out n))throw new Win32Exception();string result=null;try{for(int i=0;i<n;i++){Wts s=(Wts)Marshal.PtrToStructure(IntPtr.Add(p,i*Marshal.SizeOf(typeof(Wts))),typeof(Wts));if(s.id==0||s.state==6)continue;string u=Info(s.id,5);if(u=="")continue;if(result!=null||s.id!=ConsoleSession()||s.state!=0)throw new Exception("sole-console");result=Info(s.id,7)+"\\"+u;}}finally{WTSFreeMemory(p);}if(result==null)throw new Exception("console");return result;}
 [StructLayout(LayoutKind.Sequential)] struct FI {public uint attr;public System.Runtime.InteropServices.ComTypes.FILETIME c,a,w;public uint volume,hi,lo,links,fhi,flo;}
 [DllImport("kernel32",CharSet=CharSet.Unicode,SetLastError=true)] static extern SafeFileHandle CreateFile(string p,uint access,uint share,IntPtr sa,uint create,uint flags,IntPtr tmpl);
 [DllImport("kernel32",SetLastError=true)] static extern bool GetFileInformationByHandle(SafeFileHandle h,out FI i);
 [DllImport("kernel32")] static extern IntPtr GetCurrentThread();
 [DllImport("advapi32",SetLastError=true)] static extern bool ImpersonateAnonymousToken(IntPtr t);
 [DllImport("advapi32",SetLastError=true)] static extern bool RevertToSelf();
 static bool DeniedRight(string p,uint right){using(var h=CreateFile(p,right,7,IntPtr.Zero,3,0x200000,IntPtr.Zero)){if(!h.IsInvalid)return false;int e=Marshal.GetLastWin32Error();if(e==5)return true;throw new Win32Exception(e);}}
 public static bool Denied(string p,bool write){return write?(DeniedRight(p,2u) && DeniedRight(p,4u)):DeniedRight(p,1u);}
 public static bool ForeignDenied(string p,bool write){if(!ImpersonateAnonymousToken(GetCurrentThread()))throw new Win32Exception();try{return Denied(p,write);}finally{if(!RevertToSelf())Environment.FailFast("impersonation restore");}}
 public static byte[] ReadBounded(string p){return ReadLeaf(p,false);}
 public static byte[] ReadAck(string p){return ReadLeaf(p,true);}
 static byte[] ReadLeaf(string p,bool allowEmpty){using(var h=CreateFile(p,0x80000000,1,IntPtr.Zero,3,0x200000,IntPtr.Zero)){if(h.IsInvalid)throw new Win32Exception();FI i;if(!GetFileInformationByHandle(h,out i)||(i.attr&0x410)!=0||i.links!=1||i.hi!=0||i.lo>4096||(!allowEmpty && i.lo==0))throw new Exception("ordinary-small-file");using(var f=new FileStream(h,FileAccess.Read)){byte[] b=new byte[(int)i.lo];int pos=0,count;while(pos<b.Length&&(count=f.Read(b,pos,b.Length-pos))>0)pos+=count;if(pos!=b.Length||f.ReadByte()!=-1)throw new Exception("length");return b;}}}
}
"@
    $Code='console-principals'
    $identity=[Security.Principal.WindowsIdentity]::GetCurrent()
    $principal=New-Object Security.Principal.WindowsPrincipal($identity)
    Require ($principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) 'elevation'
    $AdminSid=$identity.User
    $Account=[PublicMarkerWin]::ConsoleAccount()
    $StandardSid=(New-Object Security.Principal.NTAccount($Account)).Translate([Security.Principal.SecurityIdentifier])
    Require ($AdminSid.Value -ne $StandardSid.Value) 'distinct-principals'
    $p=Get-Process -Id $PID; $Session=$p.SessionId; $ProcessStart=$p.StartTime.ToUniversalTime().Ticks
    $Clock=[Diagnostics.Stopwatch]::StartNew()
    $Log='Microsoft-Windows-TerminalServices-LocalSessionManager/Operational'
    $Watermark=(Get-WinEvent -LogName $Log -MaxEvents 1).RecordId
    SessionFence
    $Code='new-public-tree'
    Require ((New-Object IO.DriveInfo('C')).DriveFormat -eq 'NTFS') 'ntfs'
    foreach($path in @('C:\','C:\Program Files')){Require (((Get-Item -LiteralPath $path).Attributes -band [IO.FileAttributes]::ReparsePoint) -eq 0) 'redirected-root'}
    [PublicMarkerWin]::NewDir($Base)
    SetRoleAcl $Base 'FullControl' 'ReadAndExecute'
    [PublicMarkerWin]::NewDir($OutputDir); [PublicMarkerWin]::NewDir($InputDir)
    SetRoleAcl $OutputDir 'Modify' 'ReadAndExecute'
    SetInboundAcl $InputDir
    $Code='public-rendezvous'
    FreshFile (Join-Path $OutputDir 'ready.pending') ($Utf8.GetBytes($Nonce+"`n"))
    [IO.File]::Move((Join-Path $OutputDir 'ready.pending'),(Join-Path $OutputDir 'ready'))
    $Ready=$true
    Write-Output 'PUBLIC MARKER ADMIN READY; START STANDARD PEER'
    $peerReady=Join-Path $InputDir 'peer-ready'
    while(-not [IO.File]::Exists($peerReady)){SessionFence;Start-Sleep -Milliseconds 200}
    Require ($Utf8.GetString([PublicMarkerWin]::ReadBounded($peerReady)) -ceq ($Nonce+"`n")) 'readiness-join'
    $MarkerDigest=Dig (TextBytes 'lightyear/public-cross-boundary-marker/v1')
    $Op=Dig (TextBytes ('lightyear/public-marker/operation/'+$Nonce))
    $first=R1Message ([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())
    $second=R1Ack $first
    $Code='challenge'
    SessionFence
    FreshFile (Join-Path $OutputDir 'pending') $first
    [IO.File]::Move((Join-Path $OutputDir 'pending'),(Join-Path $OutputDir '000.message'))
    $Ready=$true
    $Code='peer-observation'
    $report=Join-Path $InputDir 'observed.json'
    while(-not [IO.File]::Exists($report)){SessionFence;Require (-not [IO.File]::Exists((Join-Path $InputDir 'withdrawn'))) 'peer-refused'; Start-Sleep -Milliseconds 500}
    SessionFence
    $reply=Join-Path $InputDir '000.ack'
    $received=WaitExactAck $reply $second
    Require ((Dig $received) -eq (Dig $second) -and $received.Length -eq $second.Length) 'reply-join'
    $winDenied=[PublicMarkerWin]::Denied($reply,$true)
    $anonymousRead=[PublicMarkerWin]::ForeignDenied((Join-Path $OutputDir '000.message'),$false)
    $anonymousWrite=[PublicMarkerWin]::ForeignDenied($reply,$true)
    $v=$Utf8.GetString([PublicMarkerWin]::ReadBounded($report))|ConvertFrom-Json
    Require ($v.nonce -ceq $Nonce -and $v.schema -ceq 'marker-observations/1' -and $v.wsl_standard_sid_match -eq $true) 'observations'
    foreach($prop in @('unrelated_uid_read_denied','unrelated_uid_write_denied','interop_disabled_observed','consumer_write_denied','atomic_no_replace')){Require ($v.$prop -is [bool]) 'observation-type'}
    Require ($v.challenge_sha256 -ceq (Dig $first) -and $v.ack_sha256 -ceq (Dig $second)) 'observation-joins'
    SessionFence
    $rolesOk=$winDenied -and $anonymousRead -and $anonymousWrite -and $v.atomic_no_replace -and $v.consumer_write_denied
    $uidOk=$v.unrelated_uid_read_denied -and $v.unrelated_uid_write_denied -and $v.interop_disabled_observed
    $status='BLOCKED'
    if($rolesOk -and $uidOk){$status='OBSERVED-SCOPED'}
    $row=[ordered]@{schema='public-cross-boundary-readback/1';nonce=$Nonce;status=$status;challenge_sha256=(Dig $first);ack_sha256=(Dig $received);standard_read_and_publish=$true;admin_read=$true;admin_consumer_write_denied=$winDenied;standard_consumer_write_denied=$v.consumer_write_denied;foreign_windows_class='ANONYMOUS LOGON';foreign_windows_read_denied=$anonymousRead;foreign_windows_write_denied=$anonymousWrite;named_unrelated_windows_account='UNOBSERVED';foreign_linux_class='nonroot-nobody-in-owning-distro';foreign_linux_read_denied=$v.unrelated_uid_read_denied;foreign_linux_write_denied=$v.unrelated_uid_write_denied;windows_interop_disabled_observed=$v.interop_disabled_observed;session_continuity='same-process-console-and-event-fence';private_adoption_qualified=$false}
    $bytes=TextBytes (($row|ConvertTo-Json -Compress)+"`n")
    FreshFile (Join-Path $OutputDir 'result.pending') $bytes
    [IO.File]::Move((Join-Path $OutputDir 'result.pending'),(Join-Path $OutputDir '002.result'))
    Write-Output "$status PUBLIC MARKER RESULT $(Dig $bytes)"
    if($status -eq 'BLOCKED'){exit 2}
} catch {
    $line=PublicRefusal $Code $_.Exception
    Write-Output $line
    if($Ready){try{FreshFile (Join-Path $OutputDir 'refusal') (TextBytes ($line+[char]10))}catch{}}
    exit 2
}
