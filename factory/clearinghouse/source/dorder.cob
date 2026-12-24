identification division.
program-id. DORDER.
data division.
working-storage section.
01 phase-id pic 9.
01 row-id pic 99.
01 item-count pic 99.
01 step-key pic 999.
01 dest-pos pic 99.
01 prev-pos pic 99.
01 sorted-list.
    02 sort-item occurs 40 times.
        03 item-step pic 999.
        03 item-slot pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
order-events.
    *> Keep separate indexes for creations and terminal events.
    perform varying phase-id from 1 by 1 until phase-id > 2
        move 0 to item-count
        perform varying row-id from 1 by 1 until row-id > 40
            if t-ac(row-id) = q-ac
                or (t-kind(row-id) = "TR" and t-code(row-id) = q-ac)
                perform select-event
                if r-stat not = spaces
                    goback
                end-if
            end-if
        end-perform
        if phase-id = 1
            move item-count to w-i
            perform varying dest-pos from 1 by 1 until dest-pos > item-count
                move item-slot(dest-pos) to w-idx(dest-pos)
            end-perform
        else
            move item-count to w-j
            perform varying dest-pos from 1 by 1 until dest-pos > item-count
                move item-slot(dest-pos) to w-num(dest-pos)
            end-perform
        end-if
    end-perform
    goback.

select-event.
    if phase-id = 1
        if t-seq(row-id) = 0 or t-seq(row-id) > g-step
            or t-day(row-id) = 0 or t-day(row-id) > g-day
            move "DLED" to r-stat
            exit paragraph
        end-if
        move t-seq(row-id) to step-key
    else
        if t-end-step(row-id) = 0
            exit paragraph
        end-if
        if t-end-step(row-id) <= t-seq(row-id) or t-end-step(row-id) > g-step
            or t-end-day(row-id) < t-day(row-id) or t-end-day(row-id) > g-day
            move "DLED" to r-stat
            exit paragraph
        end-if
        move t-end-step(row-id) to step-key
    end-if
    perform insert-event.

insert-event.
    *> Each phase visits a slot once. Keep ascending slots on ties.
    if item-count >= 40
        move "DLED" to r-stat
        exit paragraph
    end-if
    add 1 to item-count
    move item-count to dest-pos
    perform until dest-pos <= 1
        compute prev-pos = dest-pos - 1
        if item-step(prev-pos) <= step-key
            exit perform
        end-if
        move sort-item(prev-pos) to sort-item(dest-pos)
        move prev-pos to dest-pos
    end-perform
    move step-key to item-step(dest-pos)
    move row-id to item-slot(dest-pos).
end program DORDER.
