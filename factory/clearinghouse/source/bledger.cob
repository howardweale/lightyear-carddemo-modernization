identification division.
program-id. BLEDGER.
data division.
working-storage section.
01 store-key pic 99.
01 entry-key pic 99.
01 control-totals.
  02 pending-base pic 9(10).
  02 posted-base pic 9(10).
  02 paid-back pic 9(10).
  02 under-review pic 9(10).
  02 day-sales pic 9(10).
  02 day-credits pic 9(10).
  02 day-count pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    perform varying store-key from 1 by 1 until store-key > 6
        initialize control-totals
        perform varying entry-key from 1 by 1 until entry-key > 40
            if t-mc(entry-key) = store-key
                evaluate t-kind(entry-key)
                    when "CA"
                        perform account-for-sale
                    when "RF"
                        if t-day(entry-key) = g-day
                            add t-amt(entry-key) to day-credits
                        end-if
                    when "DS"
                        if t-state(entry-key) = "AC" and t-end-day(entry-key) = g-day
                            add t-amt(entry-key) to day-credits
                        end-if
                end-evaluate
            end-if
        end-perform
        if m-pend(store-key) not = pending-base or m-gross(store-key) not = posted-base
            or m-back(store-key) not = paid-back
            or m-book(store-key) + paid-back not = posted-base
            or m-pay(store-key) + under-review not = m-book(store-key)
            or m-items(store-key) not = day-count
            or m-sales(store-key) not = day-sales
            or m-returns(store-key) not = day-credits
            move "BLED" to r-stat
            goback
        end-if
    end-perform
    goback.

account-for-sale.
    evaluate t-state(entry-key)
        when "QU"
            add t-amt(entry-key) to pending-base
        when "PO"
            add t-amt(entry-key) to posted-base
            add t-back(entry-key) to paid-back
            add t-open(entry-key) to under-review
            if t-end-day(entry-key) = g-day
                add 1 to day-count
                add t-amt(entry-key) to day-sales
            end-if
    end-evaluate.
end program BLEDGER.
