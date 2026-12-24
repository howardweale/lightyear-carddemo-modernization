identification division.
program-id. BBATCH.
data division.
working-storage section.
01 batch-size pic 99.
01 item-no pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    *> Freeze the length before retiring items from the live queue.
    move g-pend to batch-size
    if batch-size > 40
        move "BQUE" to r-stat
        goback
    end-if
    if batch-size = zero
        move "BEMP" to r-stat
        move "S" to r-flag
        goback
    end-if

    *> BQUEUE has verified that a recovery begins with b-stop itself.
    perform varying item-no from 1 by 1 until item-no > batch-size
        move w-idx(item-no) to w-t
        if q-mode = "F" and w-t = q-slot
            move q-slot to b-stop
            move "BINT" to r-stat
            move "I" to r-flag
            goback
        end-if
        CALL STATIC "BRETIRE" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-perform

    if q-mode = "R"
        move zero to b-stop
        move "BRES" to r-stat
    else
        move "BPOS" to r-stat
    end-if
    move "C" to r-flag
    goback.
end program BBATCH.
