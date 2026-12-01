"""CI-only OS denial probes on freshly created, public temporary files."""
import ctypes
import os
from ctypes import wintypes
from pathlib import Path
import subprocess
import sys
import tempfile


def windows_probe():
    # A normal token can open its own file. Windows must reject the same real
    # opens after adding a restricting SID absent from the explicit DACL.
    adv=ctypes.WinDLL("advapi32",use_last_error=True)
    kernel=ctypes.WinDLL("kernel32",use_last_error=True)
    kernel.GetCurrentProcess.restype=wintypes.HANDLE
    handle=wintypes.HANDLE
    ptr=ctypes.c_void_p
    ulong=wintypes.DWORD
    class SidAttr(ctypes.Structure):
        _fields_=[("Sid",ptr),("Attributes",ulong)]
    adv.ConvertStringSidToSidW.argtypes=[wintypes.LPCWSTR,ctypes.POINTER(ptr)]
    adv.OpenProcessToken.argtypes=[handle,ulong,ctypes.POINTER(handle)]
    adv.CreateRestrictedToken.argtypes=[handle,ulong,ulong,ptr,ulong,ptr,ulong,ctypes.POINTER(SidAttr),ctypes.POINTER(handle)]
    adv.ImpersonateLoggedOnUser.argtypes=[handle]
    kernel.CloseHandle.argtypes=[handle]
    kernel.LocalFree.argtypes=[ptr]
    def checked(ok):
        if not ok:
            raise ctypes.WinError(ctypes.get_last_error())
    with tempfile.TemporaryDirectory() as tmp:
        f=Path(tmp)/"fixture-inbox"
        f.write_bytes(b"public")
        owner=subprocess.check_output(["whoami","/user","/fo","csv","/nh"],text=True).strip()
        import csv
        sid=next(csv.reader([owner]))[1]
        subprocess.run(["icacls",str(f),"/inheritance:r","/grant:r","*"+sid+":F"],check=True,stdout=subprocess.DEVNULL)
        assert f.read_bytes()==b"public"
        real,lim=handle(),handle()
        restricted_sid=ptr()
        checked(adv.OpenProcessToken(kernel.GetCurrentProcess(),0x0002|0x0008|0x0004|0x0001,ctypes.byref(real)))
        try:
            checked(adv.ConvertStringSidToSidW("S-1-5-12",ctypes.byref(restricted_sid)))
            restriction=SidAttr(restricted_sid,0)
            checked(adv.CreateRestrictedToken(real,1,0,None,0,None,1,ctypes.byref(restriction),ctypes.byref(lim)))
            checked(adv.ImpersonateLoggedOnUser(lim))
            try:
                for mode in ("rb","ab"):
                    try:
                        with f.open(mode):
                            pass
                    except PermissionError:
                        continue
                    raise AssertionError("restricted token obtained "+mode)
            finally:
                checked(adv.RevertToSelf())
        finally:
            if restricted_sid:
                kernel.LocalFree(restricted_sid)
            if lim:
                kernel.CloseHandle(lim)
            kernel.CloseHandle(real)
        assert f.read_bytes()==b"public"
    return {"fixture":"single-owner NTFS DACL","foreign_restricted_token_read":"denied",
            "foreign_restricted_token_write":"denied","owner_read":"allowed"}


def linux_probe():
    # Real unrelated standard UID; only a public temp fixture is observed.
    with tempfile.TemporaryDirectory() as tmp:
        root=Path(tmp); root.chmod(0o700)
        f=root/"fixture-inbox"; f.write_bytes(b"public"); f.chmod(0o600)
        assert f.read_bytes()==b"public"
        probe="""import os,sys
assert os.getuid()!=0
for mode in ('rb','ab'):
    try:
        with open(sys.argv[1],mode): pass
    except PermissionError: continue
    raise AssertionError('unexpected access')
"""
        subprocess.run(["sudo","-n","-u","nobody","/usr/bin/python3","-I","-S","-c",probe,str(f)],check=True)
    return {"fixture":"local POSIX owner-only inbox","foreign_uid_read":"denied",
            "foreign_uid_write":"denied","owner_read":"allowed"}


def probe():
    if os.name=="nt":
        return windows_probe()
    if sys.platform=="linux":
        return linux_probe()
    raise AssertionError("unsupported test platform")
