identification division.
program-id. AINSERT.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
record-purchase.
    *> Both writers use the new slot checked by AINPUT and AKEYS.
    if w-num(2) not = q-amt or w-num(3) < 0 or w-num(3) > 999999
        move "ABAL" to r-stat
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
    move w-num(3) to t-fee(q-slot)
    compute t-seq(q-slot) = g-step + 1
    move g-policy to t-policy(q-slot)
    move g-limit to t-limit(q-slot)

    evaluate q-op
        when "AU"
            move "OP" to t-state(q-slot)
            move q-amt to t-left(q-slot)
            move w-num(3) to t-res(q-slot)
            move w-idx(2) to t-exp(q-slot)
        when "CA"
            move "QU" to t-state(q-slot)
    end-evaluate
    goback.
end program AINSERT.
