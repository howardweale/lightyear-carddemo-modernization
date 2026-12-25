identification division.
program-id. N52631.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    compute cc-total = cc-basis + cc-portion
    if cc-free < cc-total
        move "CASH" to cc-status
    else
        compute cc-next = cc-held + cc-total
        if cc-next > 99999999 or cc-basis > 9999999 or cc-portion > 9999999
            move "OVER" to cc-status
        end-if
    end-if
    goback.
end program N52631.
