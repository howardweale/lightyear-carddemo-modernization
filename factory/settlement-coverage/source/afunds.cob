identification division.
program-id. AFUNDS.
*> RULE AFUNDS Measure uncovered principal and sender fees before a pending debit.
*> Cash includes the reserve. The reserve covers principal only.
data division.
working-storage section.
01 a-debit pic 9(7).
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    compute a-debit = bw-face + bw-fee
    evaluate true
        when bw-cash < bw-face
            move "OVERDRAW" to bw-note
            compute bw-aux = a-debit - bw-cash
        when bw-cash < bw-held
            move "HOLDRISK" to bw-note
            compute bw-aux = bw-held - bw-cash
        when bw-cash < a-debit
            move "FEEGAP" to bw-note
            compute bw-aux = a-debit - bw-cash
    end-evaluate
    goback.
end program AFUNDS.
