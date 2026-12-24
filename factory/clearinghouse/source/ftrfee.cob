identification division.
program-id. FTRFEE.
data division.
working-storage section.
01 transfer-work.
    02 send-bps pic 999.
    02 repeat-cents pic 99.
    02 ordinary-amt pic 9(6).
    02 large-amt pic 9(6).
    02 cycle-weekday pic 9.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize transfer-work
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    if q-code < 1 or q-code > 8
        move "FREC" to r-stat
        goback
    end-if
    evaluate g-policy
        when 1 move 35 to send-bps
        when 2 move 45 to send-bps
        when 3 move 25 to send-bps
        when 4 move 55 to send-bps
    end-evaluate
    compute send-bps = send-bps - 2 * (a-tier(q-ac) + a-tier(q-code))
    compute cycle-weekday = function mod(g-day - 1, 7) + 1
    if cycle-weekday > 5
        add 8 to send-bps
    end-if
    if w-num(1) > 0
        move 8 to repeat-cents
    end-if
    compute ordinary-amt = q-amt - w-num(3)
    if ordinary-amt > 30000
        compute large-amt = ordinary-amt - 30000
    end-if
    compute w-num(11) = ordinary-amt * send-bps + large-amt * 10
        + w-num(3) * 5 + repeat-cents * 10000
    move 1 to w-num(12)
    move 900 to w-num(13)
    goback.
end program FTRFEE.
