identification division.
program-id. AHOLD.
data division.
working-storage section.
01 ws-reservation pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
place-hold.
    CALL STATIC "AEXPOSE" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "ALIMITS" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "ATERM" USING ch-area
    if r-stat not = spaces
        goback
    end-if

    *> The same principal and fee pair goes into the ledger and reply.
    move q-amt to w-num(2)
    CALL STATIC "APRICE" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    compute ws-reservation = w-num(2) + w-num(3)
    if a-free(w-a) < ws-reservation
        move "AFND" to r-stat
        goback
    end-if

    CALL STATIC "AINSERT" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    subtract ws-reservation from a-free(w-a)
    add ws-reservation to a-held(w-a)
        on size error
            move "ABAL" to r-stat
            goback
    end-add

    move 1 to r-count
    move w-num(2) to r-base
    move w-num(3) to r-fees
    compute r-net = 0 - ws-reservation
    move "AHLD" to r-stat
    move "C" to r-flag
    goback.
end program AHOLD.
