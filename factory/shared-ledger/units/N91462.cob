identification division.
program-id. N91462.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-op = "P"
        compute cc-next = cc-pool + cc-bond
        if cc-next > 99999999
            move "OVER" to cc-status
        else
            compute cc-next = cc-paid + cc-basis
            if cc-next > 99999999
                move "OVER" to cc-status
            end-if
        end-if
    else
        compute cc-next = cc-free + cc-total
        if cc-next > 99999999
            move "OVER" to cc-status
        end-if
    end-if
    goback.
end program N91462.
