"""Public marker only, real foreground PTY on the Linux CI fixture."""
import os
import select
import time
from frozen_prompt import confirm_once, terminal_input

def check():
    import pty
    import signal
    marker="a"*64
    for typed,code in ((marker,0),("b"*64,2)):
        pid,master=pty.fork()
        if pid==0:
            try:
                value=confirm_once(marker,terminal_input,lambda:7)
                os._exit(0 if value==7 else 1)
            except Exception:
                os._exit(2)
        try:
            buf=b""
            end=time.monotonic()+10
            while b"Enter the issued digest now:" not in buf:
                timeout=end-time.monotonic()
                assert timeout>0 and select.select([master],[],[],timeout)[0]
                buf+=os.read(master,4096)
            os.write(master,(typed+"\n").encode())
            while time.monotonic()<end:
                got,status=os.waitpid(pid,os.WNOHANG)
                if got:
                    pid=0
                    assert os.waitstatus_to_exitcode(status)==code
                    break
                time.sleep(.01)
            assert pid==0
        finally:
            os.close(master)
            if pid:
                os.kill(pid,signal.SIGKILL)
                os.waitpid(pid,0)
    return "frozen digest prompt matched and refused wrong public marker"
