identification division.
program-id. ACURRENT.
*> RULE ACURRENT Validate a live disposition before relying on its ledger entries.
*> H is held pending a decision, S settled on approval and V voided on cancel or decline.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-face = 0
            move "NOFACE" to bw-note
        when bw-stage = "H"
            if bw-result not = space and bw-result not = "P"
                move "ENDHELD" to bw-note
            end-if
        when bw-stage = "S"
            if bw-result not = "A"
                move "NOAPPR" to bw-note
            end-if
        when bw-stage = "V"
            if bw-result not = "C" and bw-result not = "D"
                move "BADVOID" to bw-note
            end-if
        when other
            move "BADSTAGE" to bw-note
    end-evaluate
    if bw-note not = spaces
        move bw-ref to bw-aux
        goback
    end-if
    call static "ADATES" using bw-block
    if bw-note = spaces
        call static "APOST" using bw-block
    end-if
    if bw-note = spaces and bw-stage = "H"
        call static "AFUNDS" using bw-block
    end-if
    if bw-note = spaces
        call static "AHOLD" using bw-block
    end-if
    goback.
end program ACURRENT.
