identification division.
program-id. BCLAIMS.
data division.
working-storage section.
01 claim-totals.
  02 capture-sums occurs 40 times.
    03 realized-amt pic 9(10).
    03 reserved-amt pic 9(10).
01 claim-key pic 99.
01 sale-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize claim-totals
    perform varying claim-key from 1 by 1 until claim-key > 40
        if t-kind(claim-key) = "RF" or t-kind(claim-key) = "DS"
            perform match-sale
            if r-stat not = spaces
                goback
            end-if
            perform classify-claim
            if r-stat not = spaces
                goback
            end-if
        end-if
    end-perform

    *> Neither queued nor declined captures can support any adjustments.
    perform varying sale-key from 1 by 1 until sale-key > 40
        if t-kind(sale-key) = "CA"
            if t-back(sale-key) not = realized-amt(sale-key)
                or t-open(sale-key) not = reserved-amt(sale-key)
                or realized-amt(sale-key) + reserved-amt(sale-key) > t-amt(sale-key)
                move "BADJ" to r-stat
                goback
            end-if
        end-if
    end-perform
    goback.

match-sale.
    move t-ref(claim-key) to sale-key
    if sale-key < 1 or sale-key > 40
        move "BADJ" to r-stat
        exit paragraph
    end-if
    if t-kind(sale-key) not = "CA" or t-state(sale-key) not = "PO"
        or t-ac(claim-key) not = t-ac(sale-key)
        or t-mc(claim-key) not = t-mc(sale-key)
        or t-amt(claim-key) = zero or t-amt(claim-key) > t-amt(sale-key)
        or t-seq(claim-key) <= t-end-step(sale-key) or t-seq(claim-key) > g-step
        or t-day(claim-key) < t-end-day(sale-key) or t-day(claim-key) > g-day
        move "BADJ" to r-stat
    end-if.

classify-claim.
    if t-kind(claim-key) = "RF"
        if t-state(claim-key) = "OK"
            add t-amt(claim-key) to realized-amt(sale-key)
        else
            move "BADJ" to r-stat
        end-if
        exit paragraph
    end-if

    evaluate t-state(claim-key)
        when "OP"
            add t-amt(claim-key) to reserved-amt(sale-key)
        when "AC"
        when "MC"
            if t-end-step(claim-key) <= t-seq(claim-key)
                or t-end-step(claim-key) > g-step
                or t-end-day(claim-key) < t-day(claim-key)
                or t-end-day(claim-key) > g-day
                move "BADJ" to r-stat
            else
                if t-state(claim-key) = "AC"
                    add t-amt(claim-key) to realized-amt(sale-key)
                end-if
            end-if
        when other
            move "BADJ" to r-stat
    end-evaluate.
end program BCLAIMS.
