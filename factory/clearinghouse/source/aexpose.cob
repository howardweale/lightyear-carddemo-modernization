identification division.
program-id. AEXPOSE.
data division.
working-storage section.
01 ws-slot pic 99.
01 ws-reserved-fees pic 9(8).
01 ws-required pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
measure-exposure.
    *> Unswept holds continue to tie up funds and authorization limits.
    move 0 to w-idx(1) w-num(1) ws-reserved-fees
    perform varying ws-slot from 1 by 1 until ws-slot > 40
        if t-kind(ws-slot) = "AU" and t-ac(ws-slot) = w-a
            evaluate t-state(ws-slot)
                when "OP"
                when "PT"
                    perform include-hold
                    if r-stat not = spaces
                        goback
                    end-if
                when other
                    if t-left(ws-slot) not = 0 or t-res(ws-slot) not = 0
                        move "ABAL" to r-stat
                        goback
                    end-if
            end-evaluate
        end-if
    end-perform

    compute ws-required = w-num(1) + ws-reserved-fees
    if ws-required not = a-held(w-a)
        move "ABAL" to r-stat
    end-if
    goback.

include-hold.
    if t-left(ws-slot) = 0 or t-left(ws-slot) > t-amt(ws-slot)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    if t-res(ws-slot) > t-fee(ws-slot)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    add 1 to w-idx(1)
    add t-left(ws-slot) to w-num(1)
    add t-res(ws-slot) to ws-reserved-fees.
end program AEXPOSE.
