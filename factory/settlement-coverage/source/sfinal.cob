identification division.
program-id. SFINAL.
*> RULE SFINAL Release the hold and record proof of the final counterparty outcome.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    add 1 to bw-seq
    move 0 to bw-held
    move bw-ref to bw-proof
    move bw-day to bw-closed
    move bw-receipt to bw-stage
    move bw-receipt to bw-result
    if bw-receipt = "S"
        move "DONE" to bw-status
    else
        move "BACK" to bw-status
    end-if
    move "D" to bw-writer
    goback.
end program SFINAL.
