identification division.
program-id. AHOLD.
*> RULE AHOLD Identify missing or excess reservations and releases still due at close.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-stage = "H"
        evaluate true
            when bw-held = 0
                move "NOHOLD" to bw-note
                move bw-face to bw-aux
            when bw-held < bw-face
                move "LOWHOLD" to bw-note
                compute bw-aux = bw-face - bw-held
            when bw-held > bw-face
                move "HIGHHOLD" to bw-note
                compute bw-aux = bw-held - bw-face
        end-evaluate
    else
        if bw-held > 0
            if bw-stage = "V"
                move "VOIDHOLD" to bw-note
            else
                move "PAIDHOLD" to bw-note
            end-if
            move bw-held to bw-aux
        end-if
    end-if
    goback.
end program AHOLD.
