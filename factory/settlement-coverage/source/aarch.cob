identification division.
program-id. AARCH.
*> RULE AARCH Verify retained payment and void receipts independently of the live item.
*> P preserves the original gross payout. V records a cancellation with no funds moved.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-receipt
        when "P"
            if bw-paid = 0
                move "NOPAYOUT" to bw-note
                move bw-cursor to bw-aux
            else
                call static "ACREDIT" using bw-block
            end-if
        when "V"
            evaluate true
                when bw-paid > 0
                    move "VOIDPAY" to bw-note
                    move bw-paid to bw-aux
                when bw-credit > 0
                    move "VOIDCRED" to bw-note
                    move bw-credit to bw-aux
                when bw-mark not = space
                    move "VOIDCASE" to bw-note
                    move bw-cursor to bw-aux
            end-evaluate
        when space
            move "NOREC" to bw-note
            move bw-cursor to bw-aux
        when other
            move "BADREC" to bw-note
            move bw-cursor to bw-aux
    end-evaluate
    goback.
end program AARCH.
