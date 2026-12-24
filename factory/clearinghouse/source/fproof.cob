identification division.
program-id. FPROOF.
data division.
working-storage section.
01 proof-work.
    02 origin-key pic 99.
    02 target-key pic 99.
    02 origin-before pic s9(11).
    02 target-before pic s9(11).
    02 prior-out pic s9(11).
    02 prior-in pic s9(11).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize proof-work
    move "FCHK" to r-stat
    if q-slot < 1 or q-slot > 40
        goback
    end-if
    if t-kind(q-slot) not = "TR" or t-state(q-slot) not = "OK"
        goback
    end-if
    if t-seq(q-slot) not = g-step + 1 or t-day(q-slot) not = g-day
        goback
    end-if
    if t-ser(q-slot) not = q-ser or t-ref(q-slot) not = 0
        goback
    end-if
    if t-amt(q-slot) not = q-amt or t-fee(q-slot) not = r-fees
        goback
    end-if
    move t-ac(q-slot) to origin-key
    move t-code(q-slot) to target-key
    if origin-key < 1 or origin-key > 8 or origin-key not = q-ac
        goback
    end-if
    if target-key < 1 or target-key > 8 or target-key not = q-code
        goback
    end-if
    if origin-key = target-key
        goback
    end-if
    compute origin-before = a-free(origin-key) + t-amt(q-slot) + t-fee(q-slot)
    compute target-before = a-free(target-key) - t-amt(q-slot)
    if origin-before not = w-num(21) or target-before not = w-num(22)
        goback
    end-if
    compute prior-out = a-out(origin-key) - t-amt(q-slot)
    compute prior-in = a-in(target-key) - t-amt(q-slot)
    if prior-out not = w-num(23) or prior-in not = w-num(24)
        goback
    end-if
    if a-ops(origin-key) not = w-num(25) + 1
        goback
    end-if
    if a-held(origin-key) not = w-num(26) or a-held(target-key) not = w-num(27)
        goback
    end-if
    move spaces to r-stat
    goback.
end program FPROOF.
