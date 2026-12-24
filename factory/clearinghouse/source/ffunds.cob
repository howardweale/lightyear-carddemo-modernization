identification division.
program-id. FFUNDS.
data division.
working-storage section.
01 available-work.
    02 debit-cents pic 9(7).
    02 free-after pic s9(11).
    02 receipt-after pic 9(11).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize available-work
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    if q-op = "LD"
        if r-fees >= q-amt
            move "FNET" to r-stat
            goback
        end-if
        compute r-net = q-amt - r-fees
    else
        compute debit-cents = q-amt + r-fees
        if a-free(q-ac) < debit-cents
            move "FBAL" to r-stat
            goback
        end-if
        compute r-net = 0 - debit-cents
    end-if
    compute free-after = a-free(q-ac) + r-net
    if free-after < 0 or free-after > 9999999999
        move "FRNG" to r-stat
        goback
    end-if
    move free-after to w-num(31)
    if q-op = "TR"
        if q-code < 1 or q-code > 8
            move "FREC" to r-stat
            goback
        end-if
        compute receipt-after = a-free(q-code) + q-amt
        if receipt-after > 9999999999
            move "FRNG" to r-stat
            goback
        end-if
        move receipt-after to w-num(32)
        *> Keep both sides for the inverse check after booking.
        move a-free(q-ac) to w-num(21)
        move a-free(q-code) to w-num(22)
        move a-out(q-ac) to w-num(23)
        move a-in(q-code) to w-num(24)
        move a-ops(q-ac) to w-num(25)
        move a-held(q-ac) to w-num(26)
        move a-held(q-code) to w-num(27)
    end-if
    goback.
end program FFUNDS.
