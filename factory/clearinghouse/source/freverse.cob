identification division.
program-id. FREVERSE.
data division.
working-storage section.
01 reverse-work.
    02 return-percent pic 99.
    02 return-cap pic 9(7).
    02 unmatched-amt pic 9(10).
    02 offset-amt pic 9(6).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize reverse-work
    move 0 to w-num(3)
    if w-num(2) = 0
        goback
    end-if
    if w-t < 1 or w-t > 40
        move "FLED" to r-stat
        goback
    end-if
    if t-seq(w-t) < 1 or t-seq(w-t) > g-step
        move "FLED" to r-stat
        goback
    end-if
    if t-kind(w-t) not = "TR" or t-day(w-t) not = q-day
        move "FLED" to r-stat
        goback
    end-if
    if t-state(w-t) not = "OK" or t-ref(w-t) not = 0
        move "FLED" to r-stat
        goback
    end-if

    *> Only new matching volume consumes the daily return allowance.
    if w-num(2) <= w-num(1)
        goback
    end-if
    compute unmatched-amt = w-num(2) - w-num(1)
    compute offset-amt = function min(unmatched-amt, q-amt)
    evaluate g-policy
        when 1 move 30 to return-percent
        when 2 move 25 to return-percent
        when 3 move 50 to return-percent
        when 4 move 15 to return-percent
    end-evaluate
    compute return-cap = g-limit * return-percent / 100
    if w-num(1) + offset-amt > return-cap
        move "FREV" to r-stat
        goback
    end-if
    *> The return tariff applies only against the latest opposite leg.
    if t-ac(w-t) = q-code and t-code(w-t) = q-ac
        compute w-num(3) = function min(offset-amt, t-amt(w-t))
    end-if
    goback.
end program FREVERSE.
