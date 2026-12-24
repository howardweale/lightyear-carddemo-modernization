identification division.
program-id. BWALLET.
data division.
working-storage section.
01 entry-key pic 99.
01 account-totals.
  02 reserve-total pic 9(10).
  02 purchase-total pic 9(10).
  02 credit-total pic 9(10).
  02 debit-total pic 9(10).
  02 incoming-total pic 9(10).
  02 initiated-count pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if w-a < 1 or w-a > 8
        move "BWAL" to r-stat
        goback
    end-if
    initialize account-totals
    perform varying entry-key from 1 by 1 until entry-key > 40
        if t-ac(entry-key) = w-a
            if t-kind(entry-key) = "AU"
                if t-state(entry-key) = "OP" or t-state(entry-key) = "PT"
                    add t-left(entry-key) t-res(entry-key) to reserve-total
                end-if
            end-if
            if t-day(entry-key) = g-day
                perform count-activity
            end-if
        end-if
        if t-kind(entry-key) = "TR" and t-code(entry-key) = w-a
            and t-day(entry-key) = g-day
            add t-amt(entry-key) to incoming-total
        end-if
    end-perform
    if a-held(w-a) not = reserve-total or a-spend(w-a) not = purchase-total
        or a-load(w-a) not = credit-total or a-out(w-a) not = debit-total
        or a-in(w-a) not = incoming-total or a-ops(w-a) not = initiated-count
        move "BWAL" to r-stat
    end-if
    goback.

count-activity.
    evaluate t-kind(entry-key)
        when "LD"
            add 1 to initiated-count
            add t-amt(entry-key) to credit-total
        when "WD"
        when "TR"
            add 1 to initiated-count
            add t-amt(entry-key) to debit-total
        when "CA"
            if t-state(entry-key) not = "RJ"
                add t-amt(entry-key) to purchase-total
            end-if
    end-evaluate.
end program BWALLET.
