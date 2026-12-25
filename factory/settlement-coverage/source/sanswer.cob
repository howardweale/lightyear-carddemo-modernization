identification division.
program-id. SANSWER.
*> RULE SANSWER Resolve a pending counterparty request as timeout, decline or payment.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-fault
        when "T"
            move "TIME" to bw-status
        when "V"
            move "V" to bw-receipt
            move "DECL" to bw-status
            move "O" to bw-writer
        when other
            call static "SCREDIT" using bw-block
    end-evaluate
    goback.
end program SANSWER.
