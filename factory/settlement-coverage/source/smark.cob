identification division.
program-id. SMARK.
*> RULE SMARK Require an empty checkpoint or a matching closed instruction and cursor.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-mark = "N"
        if bw-cursor not = 0
            move "MARK" to bw-status
        end-if
    else
        if (bw-stage not = "S" and bw-stage not = "V")
            or bw-mark not = bw-stage or bw-cursor not = bw-ref
            move "MARK" to bw-status
        end-if
    end-if
    goback.
end program SMARK.
