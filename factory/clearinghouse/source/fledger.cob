identification division.
program-id. FLEDGER.
data division.
working-storage section.
01 ledger-work.
    02 row-no pic 99.
    02 load-total pic 9(10).
    02 out-total pic 9(10).
    02 in-total pic 9(10).
    02 initiated-count pic 999.
    02 withdrawal-count pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize ledger-work
    if w-a < 1 or w-a > 8
        move "FACC" to r-stat
        goback
    end-if
    perform varying row-no from 1 by 1 until row-no > 40
        if t-day(row-no) = g-day
            evaluate t-kind(row-no)
                when "LD"
                when "WD"
                    if t-ac(row-no) = w-a
                        perform tally-entry
                    end-if
                when "TR"
                    if t-ac(row-no) = w-a or t-code(row-no) = w-a
                        perform tally-entry
                    end-if
            end-evaluate
        end-if
        if r-stat not = spaces
            goback
        end-if
    end-perform
    if load-total not = a-load(w-a) or out-total not = a-out(w-a)
        move "FLED" to r-stat
        goback
    end-if
    if in-total not = a-in(w-a) or initiated-count not = a-ops(w-a)
        move "FLED" to r-stat
        goback
    end-if
    move withdrawal-count to w-idx(1)
    goback.

tally-entry.
    if t-state(row-no) not = "OK" or t-amt(row-no) = 0
        move "FLED" to r-stat
        exit paragraph
    end-if
    if t-ref(row-no) not = 0 or t-mc(row-no) not = 0
        move "FLED" to r-stat
        exit paragraph
    end-if
    if t-seq(row-no) < 1 or t-seq(row-no) > g-step
        move "FLED" to r-stat
        exit paragraph
    end-if
    if t-ac(row-no) = w-a
        add 1 to initiated-count
        evaluate t-kind(row-no)
            when "LD"
                add t-amt(row-no) to load-total
            when "WD"
                add 1 to withdrawal-count
                add t-amt(row-no) to out-total
            when "TR"
                add t-amt(row-no) to out-total
        end-evaluate
    else
        add t-amt(row-no) to in-total
    end-if.
end program FLEDGER.
