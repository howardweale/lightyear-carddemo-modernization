identification division.
program-id. POSTWIRE.
data division.
working-storage section.
01 principal-amt pic 9(7).
01 charge-amt pic 9(6).
linkage section.
copy "record.cpy".
copy "reply.cpy".
procedure division using bank-record bank-reply.
    call static "BRPACK" using br-packed br-flags br-code
    if br-code not = spaces goback end-if
    move br-packed(1:7) to principal-amt
    if br-stage not = "N"
        if br-amount = principal-amt
            move "DUPL" to br-code
        else
            move "CONF" to br-code
        end-if
        goback
    end-if
    evaluate true
        when br-fault = "I" move "IMSE" to br-code
        when br-parent = 0
        when br-status = "X" move "MISS" to br-code
        when br-parent not = br-child move "TREE" to br-code
        when br-status not = "A" move "STOP" to br-code
        when br-tier < 1 or br-tier > 3 move "TIER" to br-code
        when br-used + principal-amt > br-limit
            move "LIMT" to br-code
    end-evaluate
    if br-code not = spaces goback end-if
    call static "BRTARIF" using principal-amt br-tier br-flags charge-amt
    evaluate true
        when br-balance < principal-amt + charge-amt
            move "FUND" to br-code
        when br-seq >= 9998 move "FULL" to br-code
        when br-fault = "D" move "RETR" to br-code
        when other
            subtract principal-amt charge-amt from br-balance
            move principal-amt to br-suspense br-amount
            add charge-amt to br-income
            move charge-amt to br-fee
            add 1 to br-seq
            move "W" to br-stage
            move br-key to br-saved
            move br-day to br-stamp
            move br-seq to br-ver
            move "BOOKD" to bank-reply
    end-evaluate
    goback.
