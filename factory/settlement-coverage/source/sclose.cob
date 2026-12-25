identification division.
program-id. SCLOSE.
*> RULE SCLOSE Guard settlement and any reversal against sequence conflicts and locks.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-seq not = bw-version or bw-seq >= 9999
            move "RACE" to bw-status
        when bw-fault = "L"
            move "LOCK" to bw-status
        when other
            if bw-receipt = "V"
                call static "SREFUND" using bw-block
            end-if
            call static "SFINAL" using bw-block
    end-evaluate
    goback.
end program SCLOSE.
