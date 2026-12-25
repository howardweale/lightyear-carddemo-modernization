identification division.
program-id. RESUMEP.
data division.
linkage section.
copy "record.cpy".
copy "reply.cpy".
procedure division using bank-record bank-reply.
    evaluate true
        when br-stage = "N" move "NONE" to br-code
        when br-stage = "W" and br-receipt = "N"
            call static "CREDITFX" using bank-record bank-reply
        when br-stage = "W" perform acknowledge
        when br-mark not = "N" move "SAME" to br-code
        when br-fault = "K" move "BUSY" to br-code
        when other
            move br-stage to br-mark
            move br-saved to br-cursor
            move br-endver to br-seen
            move "MARKK" to bank-reply
    end-evaluate
    goback.
acknowledge.
    if br-ver not = br-seq or br-seq >= 9999
        move "RACE" to br-code
        exit paragraph
    end-if
    if br-fault = "D"
        move "RETR" to br-code
        exit paragraph
    end-if
    add 1 to br-seq
    move zero to br-suspense
    move br-receipt to br-stage br-result
    move br-saved to br-token
    move br-day to br-endday
    move br-seq to br-endver
    if br-receipt = "S"
        move "DONED" to bank-reply
    else
        add br-amount br-fee to br-balance
        subtract br-fee from br-income
        move "UNDOD" to bank-reply
    end-if.
