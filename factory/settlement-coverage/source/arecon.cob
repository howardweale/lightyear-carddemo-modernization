identification division.
program-id. ARECON.
*> RULE ARECON Reconcile gross settlement and isolate fees taken from the wrong side.
*> Fees are charged to the sender and recognized in cumulative income at posting.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-paid < bw-face
            compute bw-aux = bw-face - bw-paid
            if bw-aux = bw-fee
                move "FEENET" to bw-note
            else
                move "SHORTPAY" to bw-note
            end-if
        when bw-paid > bw-face
            compute bw-aux = bw-paid - bw-face
            if bw-aux = bw-fee
                move "FEEPAID" to bw-note
            else
                move "OVERPAY" to bw-note
            end-if
        when bw-income < bw-fee
            move "FEEBOOK" to bw-note
            compute bw-aux = bw-fee - bw-income
    end-evaluate
    goback.
end program ARECON.
