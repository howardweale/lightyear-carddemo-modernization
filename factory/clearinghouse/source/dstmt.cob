identification division.
program-id. DSTMT.
data division.
working-storage section.
01 first-day pic s999.
01 new-step pic 9(4).
01 final-step pic 9(4).
01 new-slot pic 999.
01 final-slot pic 999.
01 event-day pic 999.
01 new-pos pic 99.
01 final-pos pic 99.
01 opening-funds pic s9(11).
01 running-totals.
    02 life-net pic s9(11).
    02 life-low pic s9(11).
    02 period-high pic s9(11).
    02 worst-drop pic 9(11).
    02 last-day pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
account-statement.
    if q-ac < 1 or q-ac > 8 or w-i > 40 or w-j > 40
        move "DLED" to r-stat
        goback
    end-if
    initialize running-totals
    evaluate q-code
        when 1
            move g-day to first-day
        when 2
            compute first-day = g-day - 6
        when 3
            compute first-day = g-day - 29
        when other
            move 1 to first-day
    end-evaluate

    move 1 to new-pos final-pos
    perform until new-pos > w-i and final-pos > w-j
        perform next-event
        if r-stat not = spaces
            goback
        end-if
        if event-day < last-day
            move "DLED" to r-stat
            goback
        end-if
        move event-day to last-day
        CALL STATIC "DEVENT" using ch-area
        if r-stat not = spaces
            goback
        end-if
        perform post-movement
    end-perform

    *> Opening funds predate the first transaction and have no slot.
    compute opening-funds = a-free(q-ac) - life-net
    if opening-funds < 10000 or opening-funds > 300000
        or opening-funds + life-low < 0
        move "DLED" to r-stat
        goback
    end-if
    move worst-drop to r-audit
    move "DSTT" to r-stat
    move "S" to r-flag
    goback.

next-event.
    move 1000 to new-step final-step
    move 0 to new-slot final-slot
    if new-pos <= w-i
        move w-idx(new-pos) to new-slot
        if new-slot < 1 or new-slot > 40
            move "DLED" to r-stat
            exit paragraph
        end-if
        move t-seq(new-slot) to new-step
    end-if
    if final-pos <= w-j
        move w-num(final-pos) to final-slot
        if final-slot < 1 or final-slot > 40
            move "DLED" to r-stat
            exit paragraph
        end-if
        move t-end-step(final-slot) to final-step
    end-if
    if new-step <= final-step
        move new-slot to w-t
        move "CREATE" to w-tag(1)
        move t-day(new-slot) to event-day
        add 1 to new-pos
    else
        move final-slot to w-t
        move "CLOSE" to w-tag(1)
        move t-end-day(final-slot) to event-day
        add 1 to final-pos
    end-if.

post-movement.
    compute life-net = life-net + w-num(41) - w-num(42)
    if life-net < life-low
        move life-net to life-low
    end-if
    if event-day >= first-day
        add 1 to r-count
        add w-num(41) to r-base
        add w-num(42) to r-fees
        compute r-net = r-base - r-fees
        if r-net > period-high
            move r-net to period-high
        end-if
        if period-high - r-net > worst-drop
            compute worst-drop = period-high - r-net
        end-if
    end-if.
end program DSTMT.
