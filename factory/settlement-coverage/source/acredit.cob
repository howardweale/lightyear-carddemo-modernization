identification division.
program-id. ACREDIT.
*> RULE ACREDIT Check cumulative refunds against the payout and the latest case disposition.
*> A later open or denied case may follow a partial refund on the same payment.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-credit > bw-paid
            move "OVERCRED" to bw-note
            compute bw-aux = bw-credit - bw-paid
        when bw-mark = "F"
            if bw-credit < bw-paid
                move "SHORTREF" to bw-note
                compute bw-aux = bw-paid - bw-credit
            end-if
        when bw-credit = bw-paid
            move "UNCLOSED" to bw-note
            move bw-paid to bw-aux
        when bw-mark = "P"
            if bw-credit = 0
                move "NOCREDIT" to bw-note
                move bw-cursor to bw-aux
            end-if
        when bw-mark = space
            if bw-credit > 0
                move "UNMARKED" to bw-note
                move bw-credit to bw-aux
            end-if
        when bw-mark not = "O" and bw-mark not = "D"
            move "BADMARK" to bw-note
            move bw-cursor to bw-aux
    end-evaluate
    goback.
end program ACREDIT.
