identification division.
program-id. SSAVE.
*> RULE SSAVE Reconcile a closed instruction once by saving its outcome and reference.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-mark not = "N"
            move "SAME" to bw-status
        when bw-fault = "K"
            move "BUSY" to bw-status
        when other
            move bw-stage to bw-mark
            move bw-ref to bw-cursor
            move "SAVE" to bw-status
            move "K" to bw-writer
    end-evaluate
    goback.
end program SSAVE.
