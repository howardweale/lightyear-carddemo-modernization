identification division.
program-id. N80527.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-op = "S" and cc-phase = "1"
            move "DONE" to cc-status
        when cc-op = "C" and cc-phase = "0"
            move "NEED" to cc-status
        when cc-op = "C" and cc-today = 9999
            move "LAST" to cc-status
        when cc-op = "S"
            compute cc-next = cc-free + cc-portion
            if cc-next > 99999999 or cc-portion > cc-pool
                move "OVER" to cc-status
            end-if
    end-evaluate
    goback.
end program N80527.
