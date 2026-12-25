identification division.
program-id. ASTMT.
*> RULE ASTMT Compare the optional statement control with reserved or retained principal.
*> A zero control requests a balance report. A held item has no receipt of its own.
data division.
working-storage section.
01 a-held pic 9.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    move 0 to a-held
    if bw-stage = "H" and bw-ref > 0 and (bw-key = 0 or bw-key = bw-ref)
        move 1 to a-held
        move bw-held to bw-aux
    else
        compute bw-aux = bw-paid - bw-credit
    end-if
    if bw-amount = 0 or bw-amount = bw-aux
        goback
    end-if
    evaluate true
        when a-held = 1
            move "HOLDLINE" to bw-note
        when bw-receipt = "V"
            move "VOIDLINE" to bw-note
        when bw-credit > 0 and bw-amount = bw-paid
            move "MISSCRED" to bw-note
        when bw-amount > bw-aux
            move "LINEHIGH" to bw-note
        when other
            move "LINELOW" to bw-note
    end-evaluate
    if bw-amount > bw-aux
        compute bw-aux = bw-amount - bw-aux
    else
        subtract bw-amount from bw-aux
    end-if
    goback.
end program ASTMT.
