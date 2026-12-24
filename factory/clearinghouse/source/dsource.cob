identification division.
program-id. DSOURCE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
locate-sale.
    if q-ref < 1 or q-ref > 40
        move "DREF" to r-stat
        goback
    end-if
    move q-ref to w-t
    if q-op = "RV"
        if t-kind(q-ref) not = "DS"
            move "DREF" to r-stat
            goback
        end-if
        if t-ac(q-ref) not = q-ac or t-mc(q-ref) not = q-mc
            move "DOWN" to r-stat
            goback
        end-if
        if t-state(q-ref) not = "OP"
            move "DONE" to r-stat
            goback
        end-if
        move t-ref(q-ref) to w-t
    end-if

    if w-t < 1 or w-t > 40
        move "DREF" to r-stat
        goback
    end-if
    evaluate true
        when t-kind(w-t) not = "CA"
            move "DREF" to r-stat
        when t-ac(w-t) not = q-ac
        when t-mc(w-t) not = q-mc
            move "DOWN" to r-stat
        when t-state(w-t) not = "PO"
            move "DPOS" to r-stat
        when t-ord(w-t) = 0
        when t-ord(w-t) > b-ord
        when t-end-step(w-t) <= t-seq(w-t)
        when t-end-step(w-t) > g-step
        when t-end-day(w-t) < t-day(w-t)
        when t-end-day(w-t) > g-day
            move "DLED" to r-stat
        when other
            move t-ref(w-t) to w-p
    end-evaluate
    goback.
end program DSOURCE.
