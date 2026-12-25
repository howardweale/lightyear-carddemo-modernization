identification division.
program-id. ARESP.
*> RULE ARESP Triage unanswered disputes by the remaining time to respond.
*> For responses the supplied age measures days since receipt of the case notice.
data division.
working-storage section.
01 a-due pic 99.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-fault
        when "U"
            move 7 to a-due
        when "N"
            move 14 to a-due
        when other
            move 10 to a-due
    end-evaluate
    move bw-amount to bw-aux
    evaluate true
        when bw-age > a-due
            move "MISSDUE" to bw-note
            compute bw-aux = bw-age - a-due
        when bw-age = a-due
            move "DUETODAY" to bw-note
        when bw-age + 1 = a-due and bw-key not = bw-ref
            move "RUSHARCH" to bw-note
        when other
            call static "AEVID" using bw-block
    end-evaluate
    goback.
end program ARESP.
