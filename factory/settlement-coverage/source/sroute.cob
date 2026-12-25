identification division.
program-id. SROUTE.
*> RULE SROUTE Permit inquiries first and enforce operation and key checks before changes.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-op = "Q"
            call static "SQUERY" using bw-block
        when bw-op not = "P" and bw-op not = "R"
            move "OPER" to bw-status
        when bw-stage not = "N" and bw-key not = bw-ref
            move "KEYS" to bw-status
        when bw-op = "P"
            call static "SPOST" using bw-block
        when other
            call static "SRESUME" using bw-block
    end-evaluate
    goback.
end program SROUTE.
