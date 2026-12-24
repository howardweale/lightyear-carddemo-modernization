identification division.
program-id. BCLOSE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    perform varying w-a from 1 by 1 until w-a > 8
        CALL STATIC "BWALLET" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-perform

    CALL STATIC "BDAILY" using ch-area
    perform varying w-m from 1 by 1 until w-m > 6
        add m-pend(w-m) to r-audit
        initialize m-daily(w-m)
    end-perform
    perform varying w-a from 1 by 1 until w-a > 8
        initialize a-daily(w-a)
    end-perform
    move q-day to g-day
    move "BDAY" to r-stat
    move "C" to r-flag
    goback.
end program BCLOSE.
