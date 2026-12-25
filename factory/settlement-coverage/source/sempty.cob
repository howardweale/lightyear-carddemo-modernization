identification division.
program-id. SEMPTY.
*> RULE SEMPTY Reject residual booking or closure data on an empty instruction.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-held not = 0 or bw-ref not = 0 or bw-face not = 0
        or bw-fee not = 0 or bw-book not = 0 or bw-version not = 0
        or bw-proof not = 0 or bw-closed not = 0 or bw-result not = "N"
        move "EMPT" to bw-status
    end-if
    goback.
end program SEMPTY.
