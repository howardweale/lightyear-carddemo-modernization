identification division.
program-id. AEVID.
*> RULE AEVID Identify the evidence required to answer an open chargeback.
*> A delivery proof can answer nondelivery. Other allegations require additional records.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-key not = bw-ref
            move "GETARCH" to bw-note
        when bw-proof = 0
            if bw-fault = "N"
                move "UNPROVEN" to bw-note
            else
                move "FINDPRF" to bw-note
            end-if
        when bw-version = 0 or bw-seq = 0
            move "RELINK" to bw-note
        when bw-fault = "U"
            move "GETAUTH" to bw-note
        when bw-fault = "D"
            move "PAIRPOST" to bw-note
        when bw-fault = "M"
            move "INVOICE" to bw-note
        when other
            move "SENDPOD" to bw-note
    end-evaluate
    goback.
end program AEVID.
