identification division.
program-id. AWINDOW.
*> RULE AWINDOW Enforce filing limits and the delivery waiting period by dispute reason.
*> Detached receipts use the supplied days since payment. Both endpoints are inclusive.
data division.
working-storage section.
01 a-days pic 999.
01 a-last pic 99.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-key = bw-ref
        compute a-days = bw-day - bw-closed
    else
        move bw-age to a-days
    end-if
    evaluate bw-fault
        when "D"
            move 30 to a-last
        when "U"
            move 60 to a-last
        when "N"
            move 90 to a-last
        when "M"
            move 45 to a-last
    end-evaluate
    evaluate true
        when bw-fault = "N" and a-days < 7
            move "WAITSHIP" to bw-note
            compute bw-aux = 7 - a-days
        when a-days > a-last
            move "TIMEBAR" to bw-note
            compute bw-aux = a-days - a-last
    end-evaluate
    goback.
end program AWINDOW.
