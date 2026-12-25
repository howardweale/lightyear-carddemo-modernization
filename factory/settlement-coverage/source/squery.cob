identification division.
program-id. SQUERY.
*> RULE SQUERY Report availability, pending settlement or a final decision.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-stage
        when "N"
            move "OPEN" to bw-status
        when "H"
            move "WAIT" to bw-status
        when other
            move "FINL" to bw-status
    end-evaluate
    goback.
end program SQUERY.
