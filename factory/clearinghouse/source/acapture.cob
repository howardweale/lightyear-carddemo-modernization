identification division.
program-id. ACAPTURE.
data division.
working-storage section.
01 ws-slot pic 99.
01 ws-queued pic 99.
01 ws-merchant-due pic 9(8).
01 ws-captured-today pic 9(8).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
capture-purchase.
    perform reconcile-captures
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "ALIMITS" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "ASHARE" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "ADRAW" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "AINSERT" USING ch-area
    if r-stat not = spaces
        goback
    end-if

    perform enqueue-principal
    if r-stat not = spaces
        goback
    end-if
    move 1 to r-count
    move w-num(2) to r-base
    move w-num(3) to r-fees
    move 0 to r-net
    move "ACAP" to r-stat
    move "C" to r-flag
    goback.

reconcile-captures.
    *> Check the three totals that will change together. Queued items
    *> can span dates while daily spend follows the capture date.
    move 0 to ws-queued ws-merchant-due ws-captured-today
    perform varying ws-slot from 1 by 1 until ws-slot > 40
        if t-kind(ws-slot) = "CA"
            perform count-capture
            if r-stat not = spaces
                exit paragraph
            end-if
        end-if
    end-perform
    if ws-queued not = g-pend
        move "ABAL" to r-stat
        exit paragraph
    end-if
    if ws-merchant-due not = m-pend(w-m)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    if ws-captured-today not = a-spend(w-a)
        move "ABAL" to r-stat
    end-if.

count-capture.
    evaluate t-state(ws-slot)
        when "QU"
            add 1 to ws-queued
            if t-mc(ws-slot) = w-m
                add t-amt(ws-slot) to ws-merchant-due
            end-if
        when "PO"
            continue
        when "RJ"
            exit paragraph
        when other
            move "ABAL" to r-stat
            exit paragraph
    end-evaluate
    if t-day(ws-slot) = q-day and t-ac(ws-slot) = w-a
        add t-amt(ws-slot) to ws-captured-today
    end-if.

enqueue-principal.
    *> Only the purchase amount is payable to the merchant.
    add q-amt to m-pend(w-m)
        on size error
            move "ABAL" to r-stat
            exit paragraph
    end-add
    add 1 to g-pend
        on size error
            move "ABAL" to r-stat
            exit paragraph
    end-add
    add q-amt to a-spend(w-a)
        on size error
            move "ABAL" to r-stat
    end-add.
end program ACAPTURE.
