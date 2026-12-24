identification division.
program-id. FWDFEE.
data division.
working-storage section.
01 cash-work.
    02 cash-bps pic 999.
    02 cash-band pic 9(6).
    02 excess-amt pic 9(6).
    02 service-cents pic 999.
    02 cycle-weekday pic 9.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize cash-work
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    evaluate a-tier(q-ac)
        when 1
            move 85 to cash-bps
            move 10000 to cash-band
        when 2
            move 70 to cash-bps
            move 20000 to cash-band
        when 3
            move 55 to cash-bps
            move 35000 to cash-band
        when 4
            move 40 to cash-bps
            move 50000 to cash-band
    end-evaluate
    evaluate g-policy
        when 1 move 30 to service-cents
        when 2 move 50 to service-cents
        when 3 move 15 to service-cents
        when 4 move 70 to service-cents
    end-evaluate
    compute cycle-weekday = function mod(g-day - 1, 7) + 1
    if cycle-weekday > 5
        add 20 to service-cents
    else
        if w-idx(1) = 0 and q-code = 0
            move 0 to service-cents
        end-if
    end-if
    if q-amt > cash-band
        compute excess-amt = q-amt - cash-band
    end-if
    if q-code = 1
        add 15 to cash-bps
        add 40 to service-cents
        move 75 to w-num(12)
        move 2500 to w-num(13)
    else
        move 10 to w-num(12)
        move 1800 to w-num(13)
    end-if
    compute w-num(11) = service-cents * 10000 + q-amt * cash-bps
        + excess-amt * 30
    goback.
end program FWDFEE.
