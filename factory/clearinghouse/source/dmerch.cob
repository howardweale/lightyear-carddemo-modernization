identification division.
program-id. DMERCH.
data division.
working-storage section.
01 row-id pic 99.
01 merchant-totals.
    02 pending-total pic 9(10).
    02 posted-total pic 9(10).
    02 repaid-total pic 9(10).
    02 reserved-now pic 9(10).
    02 sales-today pic 9(10).
    02 count-today pic 999.
    02 paid-today pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
balance-merchant.
    if q-mc < 1 or q-mc > 6
        move "DMRC" to r-stat
        goback
    end-if
    initialize merchant-totals
    perform varying row-id from 1 by 1 until row-id > 40
        if t-mc(row-id) = q-mc
            evaluate t-kind(row-id)
                when "CA"
                    perform total-sale
                when "RF"
                    add t-amt(row-id) to repaid-total
                    if t-day(row-id) = g-day
                        add t-amt(row-id) to paid-today
                    end-if
                when "DS"
                    evaluate t-state(row-id)
                        when "OP"
                            add t-amt(row-id) to reserved-now
                        when "AC"
                            add t-amt(row-id) to repaid-total
                            if t-end-day(row-id) = g-day
                                add t-amt(row-id) to paid-today
                            end-if
                    end-evaluate
            end-evaluate
        end-if
    end-perform
    if pending-total not = m-pend(q-mc) or posted-total not = m-gross(q-mc)
        or repaid-total not = m-back(q-mc)
        or posted-total not = m-book(q-mc) + repaid-total
        or m-book(q-mc) not = m-pay(q-mc) + reserved-now
        or sales-today not = m-sales(q-mc)
        or count-today not = m-items(q-mc)
        or paid-today not = m-returns(q-mc)
        move "DLED" to r-stat
    end-if
    goback.

total-sale.
    evaluate t-state(row-id)
        when "QU"
            add t-amt(row-id) to pending-total
        when "PO"
            add t-amt(row-id) to posted-total
            if t-end-day(row-id) = g-day
                add t-amt(row-id) to sales-today
                add 1 to count-today
            end-if
        when "RJ"
            continue
        when other
            move "DLED" to r-stat
    end-evaluate.
end program DMERCH.
