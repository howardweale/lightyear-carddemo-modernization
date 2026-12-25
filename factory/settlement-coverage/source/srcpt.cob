identification division.
program-id. SRCPT.
*> RULE SRCPT Require a recognized receipt and payment of exactly the successful principal.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if (bw-receipt not = "N" and bw-receipt not = "S" and bw-receipt not = "V")
        or (bw-receipt = "S" and bw-paid not = bw-face)
        or (bw-receipt not = "S" and bw-paid not = 0)
        move "RCPT" to bw-status
    end-if
    goback.
end program SRCPT.
