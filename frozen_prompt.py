# Verbatim functions from accepted session6.py SHA 535d3536...828a, with public-test imports.
import os
import re
from protocol import need as require

def need(value):
    require(value, 'foreground')

def confirm_once(expected, confirm, invoke):
    need(re.fullmatch("[0-9a-f]{64}", expected) and confirm() == expected)
    return invoke()


def terminal_input():
    import termios
    with open("/dev/tty", "r", encoding="ascii") as terminal:
        need(terminal.isatty() and os.tcgetpgrp(terminal.fileno()) == os.getpgrp())
        termios.tcflush(terminal.fileno(), termios.TCIFLUSH)
        print("Enter the issued digest now:", flush=True)
        line = terminal.readline(66)
        need(len(line) == 65 and line.endswith("\n"))
        return line[:-1]


