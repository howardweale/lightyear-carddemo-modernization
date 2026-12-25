identification division.
program-id. N26057.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-state not = "D"
            move "STAT" to cc-status
        when cc-amount not = 0
            move "AMNT" to cc-status
        when other
            call static "N68169" using cc-block
    end-evaluate
    if cc-status = "0000"
        move cc-bond to cc-total
        compute cc-next = cc-free + cc-total
        evaluate true
            when cc-today >= cc-when
                move "LATE" to cc-status
            when cc-next > 99999999
                move "SIZE" to cc-status
            when other
                call static "N83946" using cc-block
        end-evaluate
    end-if
    goback.
end program N26057.
