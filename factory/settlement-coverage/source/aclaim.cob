identification division.
program-id. ACLAIM.
*> RULE ACLAIM Route timely chargebacks by prior denial, allegation and disputed share.
*> D is a duplicate, U unauthorized use, N nondelivery and M an amount error.
data division.
working-storage section.
01 a-left pic 9(6).
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    compute a-left = bw-paid - bw-credit
    move bw-amount to bw-aux
    evaluate true
        when bw-mark = "D"
            move "APPEAL" to bw-note
        when bw-fault = "U" and bw-risk >= 80
            move "FRAUDREV" to bw-note
        when bw-fault = "U"
            move "AUTHREV" to bw-note
        when bw-fault = "D" and bw-amount < a-left
            move "PARTDUP" to bw-note
        when bw-fault = "D"
            move "DUPTRACE" to bw-note
        when bw-fault = "N"
            move "DELIVERY" to bw-note
        when bw-amount = a-left
            move "FULLERR" to bw-note
        when other
            move "AMTDIFF" to bw-note
    end-evaluate
    goback.
end program ACLAIM.
