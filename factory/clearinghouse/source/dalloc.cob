identification division.
program-id. DALLOC.
data division.
working-storage section.
01 child-slot pic 99.
01 last-draw pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
trace-authorization.
    if w-p < 1 or w-p > 40
        move "DLED" to r-stat
        goback
    end-if
    if t-kind(w-p) not = "AU" or t-ac(w-p) not = q-ac
        or t-ref(w-p) not = 0 or t-seq(w-p) = 0
        move "DLED" to r-stat
        goback
    end-if
    if q-op not = "ST" and t-mc(w-p) not = q-mc
        move "DOWN" to r-stat
        goback
    end-if

    *> Rejection compensates a capture but never restores its allocation.
    move t-amt(w-p) to w-num(41)
    move t-fee(w-p) to w-num(42)
    move 0 to last-draw
    perform varying child-slot from 1 by 1 until child-slot > 40
        if t-kind(child-slot) = "CA" and t-ref(child-slot) = w-p
            perform apply-draw
            if r-stat not = spaces
                goback
            end-if
        end-if
    end-perform
    evaluate t-state(w-p)
        when "OP"
        when "PT"
            if w-num(41) not = t-left(w-p) or w-num(41) <= 0
                or w-num(42) not = t-res(w-p)
                or t-end-step(w-p) not = 0
                move "DLED" to r-stat
            end-if
            if (last-draw = 0 and t-state(w-p) = "PT")
                or (last-draw > 0 and t-state(w-p) = "OP")
                move "DLED" to r-stat
            end-if
        when "CL"
            if w-num(41) not = 0 or w-num(42) not = 0
                or last-draw not = t-end-step(w-p)
                move "DLED" to r-stat
            end-if
        when "VO"
        when "EX"
            if w-num(41) <= 0 or last-draw >= t-end-step(w-p)
                or t-end-step(w-p) <= t-seq(w-p)
                or t-end-step(w-p) > g-step
                move "DLED" to r-stat
            end-if
        when other
            move "DLED" to r-stat
    end-evaluate
    goback.

apply-draw.
    if t-ac(child-slot) not = t-ac(w-p)
        or t-mc(child-slot) not = t-mc(w-p)
        or t-seq(child-slot) <= t-seq(w-p)
        or t-seq(child-slot) > g-step
        or t-day(child-slot) < t-day(w-p)
        or t-day(child-slot) >= t-exp(w-p)
        or t-amt(child-slot) = 0
        or t-amt(child-slot) > w-num(41)
        or t-fee(child-slot) > w-num(42)
        move "DLED" to r-stat
        exit paragraph
    end-if
    subtract t-amt(child-slot) from w-num(41)
    subtract t-fee(child-slot) from w-num(42)
    if t-seq(child-slot) > last-draw
        move t-seq(child-slot) to last-draw
    end-if.
end program DALLOC.
