identification division.
program-id. BREJECT.
data division.
working-storage section.
01 wallet-credit pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    move q-ac to w-a
    CALL STATIC "BWALLET" using ch-area
    if r-stat not = spaces
        goback
    end-if

    move q-ref to w-t
    if w-t < 1 or w-t > 40
        move "BREF" to r-stat
        goback
    end-if
    compute wallet-credit = t-amt(w-t) + t-fee(w-t)
    if a-free(w-a) + wallet-credit > 9999999999
        move "BWAL" to r-stat
        goback
    end-if
    if t-day(w-t) = g-day and a-spend(w-a) < t-amt(w-t)
        move "BWAL" to r-stat
        goback
    end-if

    CALL STATIC "BRETIRE" using ch-area
    if r-stat not = spaces
        goback
    end-if
    add wallet-credit to a-free(w-a)
    if t-day(w-t) = g-day
        subtract t-amt(w-t) from a-spend(w-a)
    end-if
    move wallet-credit to r-net
    move "BREJ" to r-stat
    move "C" to r-flag
    goback.
end program BREJECT.
