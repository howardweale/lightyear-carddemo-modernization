identification division.
program-id. SCLOSED.
*> RULE SCLOSED Require release, proof, timely closure and a later account sequence.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-held not = 0 or bw-proof not = bw-ref
        or bw-closed < bw-book or bw-closed > bw-day
        or bw-result not = bw-stage or bw-version >= bw-seq
        move "CLOS" to bw-status
    end-if
    goback.
end program SCLOSED.
