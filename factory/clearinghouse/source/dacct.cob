identification division.
program-id. DACCT.
data division.
working-storage section.
01 row-id pic 99.
01 wallet-totals.
    02 held-now pic 9(10).
    02 purchased-today pic 9(10).
    02 loaded-today pic 9(10).
    02 outbound-today pic 9(10).
    02 received-in pic 9(10).
    02 initiated-today pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
balance-wallet.
    if q-ac < 1 or q-ac > 8
        move "DACC" to r-stat
        goback
    end-if
    initialize wallet-totals
    perform varying row-id from 1 by 1 until row-id > 40
        if t-ac(row-id) = q-ac
            if t-kind(row-id) = "AU"
                evaluate t-state(row-id)
                    when "OP"
                    when "PT"
                        add t-left(row-id) t-res(row-id) to held-now
                end-evaluate
            end-if
            if t-day(row-id) = g-day
                perform total-activity
            end-if
        end-if
        if t-kind(row-id) = "TR" and t-code(row-id) = q-ac
            and t-day(row-id) = g-day
            add t-amt(row-id) to received-in
        end-if
    end-perform
    if held-now not = a-held(q-ac) or purchased-today not = a-spend(q-ac)
        or loaded-today not = a-load(q-ac) or outbound-today not = a-out(q-ac)
        or received-in not = a-in(q-ac) or initiated-today not = a-ops(q-ac)
        move "DLED" to r-stat
    end-if
    goback.

total-activity.
    evaluate t-kind(row-id)
        when "LD"
            add t-amt(row-id) to loaded-today
            add 1 to initiated-today
        when "WD"
        when "TR"
            add t-amt(row-id) to outbound-today
            add 1 to initiated-today
        when "CA"
            if t-state(row-id) not = "RJ"
                add t-amt(row-id) to purchased-today
            end-if
    end-evaluate.
end program DACCT.
