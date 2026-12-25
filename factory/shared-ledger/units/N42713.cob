identification division.
program-id. N42713.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-op = "B" or cc-op = "Q" or cc-op = "S"
        compute cc-next = cc-limit - cc-paid
        if cc-next > 99999999 - cc-pool
            compute cc-next = 99999999 - cc-pool
        end-if
        if cc-room not = cc-next
            move "ROOM" to cc-status
        end-if
    else
        if cc-room not = 0
            move "ROOM" to cc-status
        end-if
    end-if
    if cc-status = "0000" and cc-op not = "B" and cc-op not = "Q"
        if cc-basis not = 0 or cc-rate not = 0 or cc-portion not = 0
            move "COST" to cc-status
        end-if
    end-if
    move cc-state to cc-prior
    goback.
end program N42713.
