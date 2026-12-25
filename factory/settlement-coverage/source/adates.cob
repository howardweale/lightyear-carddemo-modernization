identification division.
program-id. ADATES.
*> RULE ADATES Reject incomplete or reversed dates before measuring settlement delays.
*> Ledger days are positive ordinals within one reporting period. Zero is unset.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-day = 0
            move "NOASOF" to bw-note
        when bw-book = 0
            move "NOBOOK" to bw-note
        when bw-book > bw-day
            move "FUTBOOK" to bw-note
            compute bw-aux = bw-book - bw-day
        when bw-stage = "H"
            if bw-closed > 0
                move "ENDSTAMP" to bw-note
                move bw-closed to bw-aux
            end-if
        when bw-closed = 0
            move "NOCLOSE" to bw-note
            compute bw-aux = bw-day - bw-book
        when bw-closed < bw-book
            move "EARLYEND" to bw-note
            compute bw-aux = bw-book - bw-closed
        when bw-closed > bw-day
            move "FUTEND" to bw-note
            compute bw-aux = bw-closed - bw-day
    end-evaluate
    goback.
end program ADATES.
