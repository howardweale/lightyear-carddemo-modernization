identification division.
program-id. SRESUME.
*> RULE SRESUME Advance one step using the recorded instruction and counterparty receipt.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-stage
        when "N"
            move "NONE" to bw-status
        when "H"
            if bw-receipt = "N"
                call static "SANSWER" using bw-block
            else
                call static "SCLOSE" using bw-block
            end-if
        when other
            call static "SSAVE" using bw-block
    end-evaluate
    goback.
end program SRESUME.
