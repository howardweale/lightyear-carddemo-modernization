identification division.
program-id. N82013.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    compute cc-next = cc-held + cc-total
    evaluate true
        when cc-free < cc-total
            move "CASH" to cc-status
        when cc-next > cc-room
            move "CAPS" to cc-status
        when cc-mrev + 2 + cc-when - cc-today > 99999
            move "FULL" to cc-status
        when cc-ticket + 1 + cc-when - cc-today > 99999
            move "TICK" to cc-status
    end-evaluate
    goback.
end program N82013.
