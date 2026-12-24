identification division.
program-id. DCLOSE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
settle-claim.
    if q-ref < 1 or q-ref > 40 or w-t < 1 or w-t > 40
        or q-mc < 1 or q-mc > 6
        move "DLED" to r-stat
        goback
    end-if
    if t-amt(q-ref) > t-open(w-t)
        or m-pay(q-mc) + t-amt(q-ref) > m-book(q-mc)
        move "DLED" to r-stat
        goback
    end-if
    move 1 to r-count
    move t-amt(q-ref) to r-base
    subtract t-amt(q-ref) from t-open(w-t)
    move q-day to t-end-day(q-ref)
    move q-ser to t-end-ser(q-ref)
    move q-code to t-end-code(q-ref)
    compute t-end-step(q-ref) = g-step + 1

    if q-code = 1
        move "AC" to t-state(q-ref)
        CALL STATIC "DCREDIT" using ch-area
        if r-stat not = spaces
            goback
        end-if
        move "DCRD" to r-stat
    else
        move "MC" to t-state(q-ref)
        add t-amt(q-ref) to m-pay(q-mc)
        add t-amt(q-ref) to r-audit
        move "DREL" to r-stat
    end-if
    move "C" to r-flag
    goback.
end program DCLOSE.
