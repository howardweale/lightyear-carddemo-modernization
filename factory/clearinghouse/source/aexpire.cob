identification division.
program-id. AEXPIRE.
data division.
working-storage section.
01 ws-account pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
sweep-holds.
    perform varying w-p from 1 by 1 until w-p > 40
        if t-kind(w-p) = "AU"
            evaluate t-state(w-p)
                when "OP"
                when "PT"
                    if t-exp(w-p) <= q-day
                        perform expire-one
                        if r-stat not = spaces
                            goback
                        end-if
                    end-if
            end-evaluate
        end-if
    end-perform

    *> Count the reserves still tied up across the whole network.
    move 0 to r-audit
    perform varying ws-account from 1 by 1 until ws-account > 8
        add a-held(ws-account) to r-audit
    end-perform
    if r-count = 0
        move "ANIL" to r-stat
        move "S" to r-flag
    else
        move "AEXP" to r-stat
        move "C" to r-flag
    end-if
    goback.

expire-one.
    move t-ac(w-p) to w-a
    move t-mc(w-p) to w-m
    CALL STATIC "AKEYS" USING ch-area
    if r-stat not = spaces
        exit paragraph
    end-if
    CALL STATIC "ARELEASE" USING ch-area.
end program AEXPIRE.
