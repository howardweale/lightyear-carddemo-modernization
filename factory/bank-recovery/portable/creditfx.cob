identification division.
program-id. CREDITFX.
data division.
linkage section.
copy "record.cpy".
copy "reply.cpy".
procedure division using bank-record bank-reply.
    if br-fault = "T"
        move "TIME" to br-code
        goback
    end-if
    move br-saved to br-ref
    if br-fault = "V"
        move "V" to br-receipt
        move zero to br-paid
        move "DECLO" to bank-reply
    else
        move "S" to br-receipt
        move br-amount to br-paid
        add br-amount to br-remote
        move "SENDO" to bank-reply
    end-if
    goback.
