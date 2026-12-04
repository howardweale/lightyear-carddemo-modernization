"""Attended dispatcher; isolates the proof gate, reservation and closure from decision entry."""
from tools.posttran_pair import arm
from tools.posttran_pair.audit_bundle import close
from tools.posttran_pair.protocol import require


def attended(mode, ports):
    require(mode in ("check","first","second"), "mode")
    operation = ports.operation_id()
    category = "mac-check" if mode == "check" else "arm"
    directory = ports.fresh_sitting_directory(operation)
    try:
        if mode == "check":
            ports.issue_check_decision(directory)
            value = arm.qualify(ports)
        else:
            value = arm.run(mode,ports)
    except BaseException:
        close(directory,category,operation,"refused")
        raise
    receipt = close(directory,category,operation,"closed")
    ports.report("CLOSED SITTING "+receipt)
    return value
