identification division.
program-id. SPAIR.
*> RULE SPAIR Only held instructions may differ from their counterparty receipt.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-stage not = "H" and bw-receipt not = bw-stage
        move "PAIR" to bw-status
    end-if
    goback.
end program SPAIR.
