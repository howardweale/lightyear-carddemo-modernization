identification division.
program-id. FLDFEE.
data division.
working-storage section.
01 load-work.
    02 load-bps pic 999.
    02 cycle-day pic 99.
    02 waived-amt pic 9(6).
    02 billable-amt pic 9(6).
    02 lower-band pic 9(6).
    02 lower-amt pic 9(6).
    02 upper-amt pic 9(6).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize load-work
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    evaluate g-policy
        when 1 move 40 to load-bps
        when 2 move 25 to load-bps
        when 3 move 55 to load-bps
        when 4 move 65 to load-bps
    end-evaluate
    compute load-bps = load-bps - (a-tier(q-ac) - 1) * 5
    compute cycle-day = function mod(g-day - 1, 30) + 1
    if cycle-day = 1 or cycle-day = 15
        if a-load(q-ac) < 5000
            compute waived-amt = function min(q-amt, 5000 - a-load(q-ac))
        end-if
    end-if
    compute billable-amt = q-amt - waived-amt
    compute lower-band = g-limit / 3
    if a-load(q-ac) + waived-amt < lower-band
        compute lower-amt = function min(billable-amt,
            lower-band - a-load(q-ac) - waived-amt)
    end-if
    compute upper-amt = billable-amt - lower-amt
    compute w-num(11) = lower-amt * load-bps + upper-amt * (load-bps + 25)
    move 950 to w-num(13)
    if billable-amt > 0
        move 2 to w-num(12)
    else
        move 0 to w-num(12)
    end-if
    if q-code = 1
        compute w-num(11) = w-num(11) + 200000 + q-amt * 10
        move 25 to w-num(12)
        move 1700 to w-num(13)
    end-if
    goback.
end program FLDFEE.
