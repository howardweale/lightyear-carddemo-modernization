identification division.
program-id. AAGING.
*> RULE AAGING Measure days beyond the clearing deadline for holds and late settlements.
*> Instant transfers are due on booking day, wires the next day and standard items in three.
data division.
working-storage section.
01 a-days pic 999.
01 a-grace pic 9.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-rail
        when "I"
            move 0 to a-grace
        when "W"
            move 1 to a-grace
        when other
            move 3 to a-grace
    end-evaluate
    if bw-stage = "H"
        compute a-days = bw-day - bw-book
    else
        compute a-days = bw-closed - bw-book
    end-if
    if a-days > a-grace
        compute bw-aux = a-days - a-grace
        evaluate true
            when bw-stage = "S"
                move "LATEPAY" to bw-note
            when bw-aux > 7
                move "STALE" to bw-note
            when other
                move "LATEHOLD" to bw-note
        end-evaluate
    end-if
    goback.
end program AAGING.
