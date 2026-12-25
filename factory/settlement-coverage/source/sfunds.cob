identification division.
program-id. SFUNDS.
*> RULE SFUNDS Require available cash, sequence space for booking and close, and account access.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-cash < bw-total
            move "FUND" to bw-status
        when bw-seq >= 9998
            move "FULL" to bw-status
        when bw-fault = "L"
            move "LOCK" to bw-status
    end-evaluate
    goback.
end program SFUNDS.
