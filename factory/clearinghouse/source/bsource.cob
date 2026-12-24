identification division.
program-id. BSOURCE.
data division.
working-storage section.
01 hold-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if w-t < 1 or w-t > 40
        move "BSRC" to r-stat
        goback
    end-if
    move t-ref(w-t) to hold-key
    if hold-key < 1 or hold-key > 40
        move "BSRC" to r-stat
        goback
    end-if
    if t-kind(hold-key) not = "AU"
        or t-ac(hold-key) not = t-ac(w-t)
        or t-mc(hold-key) not = t-mc(w-t)
        move "BSRC" to r-stat
        goback
    end-if

    *> Eligibility is measured at capture, even for a later settlement.
    if t-seq(w-t) <= t-seq(hold-key) or t-seq(w-t) > g-step
        or t-day(w-t) < t-day(hold-key) or t-day(w-t) > g-day
        or t-day(w-t) >= t-exp(hold-key)
        or t-amt(w-t) = zero or t-amt(w-t) > t-amt(hold-key)
        or t-fee(w-t) > t-fee(hold-key)
        move "BSRC" to r-stat
        goback
    end-if

    evaluate t-state(hold-key)
        when "PT"
            continue
        when "CL"
            if t-seq(w-t) > t-end-step(hold-key)
                move "BSRC" to r-stat
            end-if
        when "VO"
        when "EX"
            if t-seq(w-t) >= t-end-step(hold-key)
                move "BSRC" to r-stat
            end-if
        when other
            move "BSRC" to r-stat
    end-evaluate
    goback.
end program BSOURCE.
