identification division.
program-id. BSTAMPS.
data division.
working-storage section.
01 sequence-map.
  02 event-key pic 99 occurs 40 times.
01 slot-no pic 99.
01 settlement-no pic 99.
01 prior-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize sequence-map
    perform varying slot-no from 1 by 1 until slot-no > 40
        if t-kind(slot-no) = "CA"
            if t-state(slot-no) = "QU"
                if t-ord(slot-no) not = zero or t-end-step(slot-no) not = zero
                    or t-end-day(slot-no) not = zero or t-end-ser(slot-no) not = zero
                    or t-end-code(slot-no) not = zero
                    move "BORD" to r-stat
                    goback
                end-if
            else
                perform index-event
                if r-stat not = spaces
                    goback
                end-if
            end-if
        end-if
    end-perform

    move zero to prior-key
    perform varying settlement-no from 1 by 1 until settlement-no > b-ord
        if settlement-no > 40
            move "BORD" to r-stat
            goback
        end-if
        move event-key(settlement-no) to slot-no
        if slot-no < 1 or slot-no > 40
            move "BORD" to r-stat
            goback
        end-if
        if prior-key >= 1 and prior-key <= 40
            perform compare-events
            if r-stat not = spaces
                goback
            end-if
        end-if
        move slot-no to prior-key
    end-perform
    goback.

index-event.
    move t-ord(slot-no) to settlement-no
    if settlement-no < 1 or settlement-no > 40
        move "BORD" to r-stat
        exit paragraph
    end-if
    if event-key(settlement-no) not = zero
        or t-end-step(slot-no) <= t-seq(slot-no) or t-end-step(slot-no) > g-step
        or t-end-day(slot-no) < t-day(slot-no) or t-end-day(slot-no) > g-day
        or t-end-ser(slot-no) = zero
        move "BORD" to r-stat
        exit paragraph
    end-if
    move slot-no to event-key(settlement-no).

compare-events.
    if t-end-step(slot-no) < t-end-step(prior-key)
        or t-end-day(slot-no) < t-end-day(prior-key)
        move "BORD" to r-stat
    end-if
    *> Only one ascending run of postings can share a commit.
    if t-end-step(slot-no) = t-end-step(prior-key)
        if slot-no <= prior-key or t-state(slot-no) not = "PO"
            or t-state(prior-key) not = "PO"
            or t-end-day(slot-no) not = t-end-day(prior-key)
            or t-end-ser(slot-no) not = t-end-ser(prior-key)
            move "BORD" to r-stat
        end-if
    end-if.
end program BSTAMPS.
