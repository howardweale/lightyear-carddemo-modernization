identification division.
program-id. APOST.
*> RULE APOST Tie each final disposition to its own posting and flag early payouts.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-stage = "H"
        if bw-cursor = bw-ref
            if bw-paid > 0
                move "EARLYPAY" to bw-note
                move bw-paid to bw-aux
            else
                move "EARLYREC" to bw-note
                move bw-ref to bw-aux
            end-if
        end-if
        goback
    end-if
    if bw-cursor not = bw-ref
        evaluate true
            when bw-day = bw-closed
                move "POSTDUE" to bw-note
            when bw-cursor = 0
                move "NOPOST" to bw-note
            when other
                move "MISPOST" to bw-note
        end-evaluate
        move bw-ref to bw-aux
        goback
    end-if
    evaluate true
        when bw-stage = "V" and bw-paid > 0
            move "VOIDPAY" to bw-note
            move bw-paid to bw-aux
        when bw-stage = "V" and bw-receipt = "P"
            move "VOIDSALE" to bw-note
            move bw-ref to bw-aux
        when bw-stage = "S" and bw-receipt = "V"
            move "PAYVOID" to bw-note
            move bw-face to bw-aux
        when other
            call static "AARCH" using bw-block
            if bw-note = spaces and bw-stage = "S"
                call static "ARECON" using bw-block
            end-if
    end-evaluate
    goback.
end program APOST.
