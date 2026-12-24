identification division.
program-id. BREASON.
data division.
working-storage section.
01 other-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if q-ref < 1 or q-ref > 40
        move "BREF" to r-stat
        goback
    end-if
    evaluate true
        when t-kind(q-ref) not = "CA"
            move "BREF" to r-stat
        when t-ac(q-ref) not = q-ac or t-mc(q-ref) not = q-mc
            move "BOWN" to r-stat
        when t-state(q-ref) not = "QU"
            move "BDON" to r-stat
        when q-code = 1
            if t-day(q-ref) not = g-day
                move "BAGE" to r-stat
            end-if
        when q-code = 2
            if t-day(q-ref) >= g-day
                move "BAGE" to r-stat
            end-if
        when q-code = 3
            perform find-presentment
    end-evaluate
    goback.

find-presentment.
    *> Split captures may match in amount. Require explicit duplicate advice.
    perform varying other-key from 1 by 1 until other-key > 40
        if t-kind(other-key) = "CA" and t-ref(other-key) = t-ref(q-ref)
            and t-seq(other-key) < t-seq(q-ref)
            and t-day(other-key) = t-day(q-ref)
            and t-amt(other-key) = t-amt(q-ref)
            and (t-state(other-key) = "QU" or t-state(other-key) = "PO")
            exit paragraph
        end-if
    end-perform
    move "BTWN" to r-stat.
end program BREASON.
