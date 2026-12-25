identification division.
program-id. N12361.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-state not = "D"
            move "STAT" to cc-status
        when cc-amount not = cc-bond
            move "AMNT" to cc-status
        when other
            call static "N68169" using cc-block
    end-evaluate
    if cc-status = "0000"
        move cc-bond to cc-total
        compute cc-next = cc-pool + cc-total
        evaluate true
            when cc-today < cc-when
                move "WAIT" to cc-status
            when cc-total > cc-room
                move "CAPS" to cc-status
            when other
                call static "N05183" using cc-block
        end-evaluate
    end-if
    goback.
end program N12361.
