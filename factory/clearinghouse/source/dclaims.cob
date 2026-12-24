identification division.
program-id. DCLAIMS.
data division.
working-storage section.
01 row-id pic 99.
01 claim-totals.
    02 realized-total pic 9(10).
    02 disputed-total pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
reconcile-claims.
    if w-t < 1 or w-t > 40
        move "DLED" to r-stat
        goback
    end-if
    initialize claim-totals
    move 0 to w-num(44)
    move spaces to w-tag(1)
    perform varying row-id from 1 by 1 until row-id > 40
        if t-ref(row-id) = w-t and t-kind(row-id) not = spaces
            perform check-child
            if r-stat not = spaces
                goback
            end-if
        end-if
    end-perform
    if realized-total not = t-back(w-t) or disputed-total not = t-open(w-t)
        or realized-total + disputed-total > t-amt(w-t)
        move "DLED" to r-stat
        goback
    end-if
    compute w-num(43) = t-amt(w-t) - realized-total - disputed-total
    move w-num(43) to r-audit
    goback.

check-child.
    if t-ac(row-id) not = q-ac or t-mc(row-id) not = q-mc
        or t-day(row-id) < t-end-day(w-t) or t-day(row-id) > g-day
        or t-seq(row-id) <= t-end-step(w-t) or t-seq(row-id) > g-step
        or t-amt(row-id) = 0 or t-amt(row-id) > t-amt(w-t)
        or t-fee(row-id) not = 0
        move "DLED" to r-stat
        exit paragraph
    end-if
    evaluate t-kind(row-id)
        when "RF"
            if t-state(row-id) not = "OK" or t-end-step(row-id) not = 0
                move "DLED" to r-stat
            end-if
            add t-amt(row-id) to realized-total
        when "DS"
            perform total-claim
        when other
            move "DLED" to r-stat
    end-evaluate.

total-claim.
    if t-state(row-id) = "OP"
        if t-end-step(row-id) not = 0 or t-end-day(row-id) not = 0
            move "DLED" to r-stat
        end-if
        add 1 to w-num(44)
        add t-amt(row-id) to disputed-total
        if t-code(row-id) = q-code
            move "OPEN" to w-tag(1)
        end-if
        exit paragraph
    end-if
    if t-end-step(row-id) <= t-seq(row-id) or t-end-step(row-id) > g-step
        or t-end-day(row-id) < t-day(row-id) or t-end-day(row-id) > g-day
        move "DLED" to r-stat
        exit paragraph
    end-if
    evaluate t-state(row-id)
        when "AC"
            add t-amt(row-id) to realized-total
        when "MC"
            if t-code(row-id) = q-code
                move "DENIED" to w-tag(1)
            end-if
        when other
            move "DLED" to r-stat
    end-evaluate.
end program DCLAIMS.
