identification division.
program-id. BRECON.
data division.
working-storage section.
01 entry-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if q-mc < 1 or q-mc > 6
        move "BMER" to r-stat
        goback
    end-if
    if q-code = 1
        CALL STATIC "BDAILY" using ch-area
    else
        perform varying entry-key from 1 by 1 until entry-key > 40
            if t-mc(entry-key) = q-mc
                perform select-entry
            end-if
        end-perform
        perform value-position
    end-if
    move "BREC" to r-stat
    move "S" to r-flag
    goback.

select-entry.
    if q-code = 4
        if t-kind(entry-key) = "DS" and t-state(entry-key) = "OP"
            add 1 to r-count
            add t-amt(entry-key) to r-base
            if t-day(entry-key) < g-day
                add t-amt(entry-key) to r-audit
            end-if
        end-if
        exit paragraph
    end-if
    if t-kind(entry-key) not = "CA"
        exit paragraph
    end-if

    evaluate true
        when q-code = zero and t-state(entry-key) = "PO"
            perform include-capture
        when q-code = 2 and t-state(entry-key) = "QU"
            perform include-capture
            if t-day(entry-key) < g-day
                add t-amt(entry-key) to r-audit
            end-if
        when q-code = 3 and t-state(entry-key) = "RJ"
            perform include-capture
            if t-day(entry-key) = t-end-day(entry-key)
                add t-amt(entry-key) to r-audit
            end-if
    end-evaluate.

include-capture.
    add 1 to r-count
    add t-amt(entry-key) to r-base
    add t-fee(entry-key) to r-fees.

value-position.
    evaluate q-code
        when zero
            move m-book(q-mc) to r-net
            move m-pay(q-mc) to r-audit
        when 2
        when 3
            compute r-net = r-base + r-fees
        when 4
            compute r-net = zero - r-base
    end-evaluate.
end program BRECON.
