identification division.
program-id. N94352.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-state = "O"
            call static "N36890" using cc-block
            if cc-status = "0000"
                compute cc-next = cc-held + cc-total
                if cc-total > cc-free or cc-next > cc-room
                    move "GAPS" to cc-status
                else
                    move "QUOT" to cc-status
                end-if
            end-if
        when cc-amount not = 0 or cc-flag not = "0"
            move "ARGS" to cc-status
        when cc-state = "D"
            call static "N68169" using cc-block
            if cc-status = "0000"
                move cc-bond to cc-total
                compute cc-next = cc-held - cc-bond
                if cc-today < cc-when
                    move "HELD" to cc-status
                else
                    move "AGED" to cc-status
                end-if
            end-if
        when other
            move cc-held to cc-next
            move cc-stamp to cc-when
            move "PAID" to cc-status
    end-evaluate
    goback.
end program N94352.
