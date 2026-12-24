identification division.
program-id. FPAIR.
data division.
working-storage section.
01 pair-work.
    02 row-no pic 99.
    02 latest-step pic 999.
    02 common-tier pic 99.
    02 pair-percent pic 999.
    02 pair-cap pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize pair-work
    move 0 to w-t w-num(1) w-num(2)
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    if q-code < 1 or q-code > 8
        move "FREC" to r-stat
        goback
    end-if
    perform varying row-no from 1 by 1 until row-no > 40
        if t-kind(row-no) = "TR" and t-day(row-no) = g-day
            evaluate true
                when t-ac(row-no) = q-ac and t-code(row-no) = q-code
                    add t-amt(row-no) to w-num(1)
                    perform track-latest
                when t-ac(row-no) = q-code and t-code(row-no) = q-ac
                    add t-amt(row-no) to w-num(2)
                    perform track-latest
            end-evaluate
        end-if
    end-perform
    compute common-tier = function min(a-tier(q-ac), a-tier(q-code))
    evaluate common-tier
        when 1 move 60 to pair-percent
        when 2 move 80 to pair-percent
        when 3 move 100 to pair-percent
        when 4 move 125 to pair-percent
    end-evaluate
    if g-policy = 3
        add 15 to pair-percent
    end-if
    if g-policy = 4
        subtract 10 from pair-percent
    end-if
    compute pair-cap = g-limit * pair-percent / 100
    if w-num(1) + q-amt > pair-cap
        move "FPRL" to r-stat
    end-if
    goback.

track-latest.
    if t-seq(row-no) > latest-step
        move t-seq(row-no) to latest-step
        move row-no to w-t
    end-if.
end program FPAIR.
