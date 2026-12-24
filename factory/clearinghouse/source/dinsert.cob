identification division.
program-id. DINSERT.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
record-adjustment.
    if q-slot < 1 or q-slot > 40 or w-t < 1 or w-t > 40
        or q-mc < 1 or q-mc > 6
        move "DLED" to r-stat
        goback
    end-if
    initialize t-row(q-slot)
    move q-op to t-kind(q-slot)
    move q-day to t-day(q-slot)
    move q-ser to t-ser(q-slot)
    move q-ac to t-ac(q-slot)
    move q-mc to t-mc(q-slot)
    move q-ref to t-ref(q-slot)
    move q-code to t-code(q-slot)
    move q-amt to t-amt(q-slot)
    compute t-seq(q-slot) = g-step + 1
    move g-policy to t-policy(q-slot)
    move g-limit to t-limit(q-slot)

    move 1 to r-count
    move q-amt to r-base
    subtract q-amt from m-pay(q-mc)
    subtract q-amt from r-audit
    if q-op = "DS"
        move "OP" to t-state(q-slot)
        add q-amt to t-open(w-t)
        move "DOPN" to r-stat
    else
        move "OK" to t-state(q-slot)
        CALL STATIC "DCREDIT" using ch-area
        if r-stat not = spaces
            goback
        end-if
        move "DRFD" to r-stat
    end-if
    move "C" to r-flag
    goback.
end program DINSERT.
