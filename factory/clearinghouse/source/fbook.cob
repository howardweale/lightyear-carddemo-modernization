identification division.
program-id. FBOOK.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    if q-slot < 1 or q-slot > 40
        move "FKEY" to r-stat
        goback
    end-if
    if t-kind(q-slot) not = spaces
        move "FDUP" to r-stat
        goback
    end-if
    if q-op = "TR"
        if q-code < 1 or q-code > 8
            move "FREC" to r-stat
            goback
        end-if
    end-if
    perform append-entry
    move w-num(31) to a-free(q-ac)
    add 1 to a-ops(q-ac)
    evaluate q-op
        when "LD"
            add q-amt to a-load(q-ac)
            move a-load(q-ac) to r-audit
            move "FLOD" to r-stat
        when "WD"
            add q-amt to a-out(q-ac)
            move a-out(q-ac) to r-audit
            move "FWDR" to r-stat
        when "TR"
            add q-amt to a-out(q-ac)
            move w-num(32) to a-free(q-code)
            add q-amt to a-in(q-code)
            CALL STATIC "FPROOF" using ch-area
            if r-stat not = spaces
                goback
            end-if
            move a-out(q-ac) to r-audit
            move "FXFR" to r-stat
    end-evaluate
    move q-amt to r-base
    move 1 to r-count
    move "C" to r-flag
    goback.

append-entry.
    initialize t-row(q-slot)
    move q-op to t-kind(q-slot)
    move "OK" to t-state(q-slot)
    compute t-seq(q-slot) = g-step + 1
    move q-day to t-day(q-slot)
    move q-ser to t-ser(q-slot)
    move q-ac to t-ac(q-slot)
    move q-mc to t-mc(q-slot)
    move q-ref to t-ref(q-slot)
    move q-code to t-code(q-slot)
    move g-policy to t-policy(q-slot)
    move g-limit to t-limit(q-slot)
    move q-amt to t-amt(q-slot)
    move r-fees to t-fee(q-slot).
end program FBOOK.
