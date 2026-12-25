identification division.
program-id. STERMS.
*> RULE STERMS Enforce tier, rail, risk and principal limits in order.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-tier = "X"
            move "TIER" to bw-status
        when bw-rail = "Z"
            move "RAIL" to bw-status
        when bw-risk >= 87 or (bw-rail = "I" and bw-band >= 8)
            move "RISK" to bw-status
        when bw-amount > bw-limit
            move "CAPX" to bw-status
    end-evaluate
    goback.
end program STERMS.
