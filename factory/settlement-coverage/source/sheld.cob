identification division.
program-id. SHELD.
*> RULE SHELD Check the held principal and fee coverage before looking for premature closure.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-held not = bw-face
            move "HOLD" to bw-status
        when bw-income < bw-fee
            move "FEES" to bw-status
        when bw-proof not = 0 or bw-closed not = 0 or bw-result not = "N"
            move "BORD" to bw-status
    end-evaluate
    goback.
end program SHELD.
