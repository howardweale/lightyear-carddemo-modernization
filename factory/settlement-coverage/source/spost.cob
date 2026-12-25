identification division.
program-id. SPOST.
*> RULE SPOST Reject zero amounts and classify retries before pricing a new payment.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-amount = 0
            move "ZERO" to bw-status
        when bw-stage not = "N"
            if bw-amount = bw-face
                move "DUPE" to bw-status
            else
                move "CLAS" to bw-status
            end-if
        when other
            call static "STERMS" using bw-block
            if bw-status = "CONT"
                call static "SBASEFEE" using bw-block
                call static "SADJUST" using bw-block
                call static "SFUNDS" using bw-block
            end-if
            if bw-status = "CONT"
                call static "SBOOK" using bw-block
            end-if
    end-evaluate
    goback.
end program SPOST.
