identification division.
program-id. ALIMITS.
data division.
working-storage section.
01 ws-max-count pic 99.
01 ws-limit-percent pic 999.
01 ws-tier-limit pic 9(7).
01 ws-proposed pic 9(11).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-principal.
    evaluate a-tier(w-a)
        when 1
            move 3 to ws-max-count
            move 100 to ws-limit-percent
        when 2
            move 5 to ws-max-count
            move 150 to ws-limit-percent
        when 3
            move 7 to ws-max-count
            move 200 to ws-limit-percent
        when 4
            move 10 to ws-max-count
            move 300 to ws-limit-percent
        when other
            move "AACC" to r-stat
            goback
    end-evaluate
    *> Drop any fractional cent of capacity. Outstanding principal and
    *> daily purchases draw on separate limits of the same size.
    compute ws-tier-limit = g-limit * ws-limit-percent / 100
    if q-op = "AU"
        perform check-portfolio
    else
        perform check-daily
    end-if
    goback.

check-portfolio.
    if q-amt > g-limit
        move "ALIM" to r-stat
        exit paragraph
    end-if
    if w-idx(1) >= ws-max-count
        move "ACNT" to r-stat
        exit paragraph
    end-if
    compute ws-proposed = w-num(1) + q-amt
    if ws-proposed > ws-tier-limit
        move "ARSK" to r-stat
    end-if.

check-daily.
    compute ws-proposed = a-spend(w-a) + q-amt
    if ws-proposed > ws-tier-limit
        move "ADAY" to r-stat
    end-if.
end program ALIMITS.
