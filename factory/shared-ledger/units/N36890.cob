identification division.
program-id. N36890.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-amount > cc-face
            move "AMNT" to cc-status
        when cc-amount = 0 and cc-basis not = cc-face
            move "BASE" to cc-status
        when cc-amount > 0 and cc-basis not = cc-amount
            move "BASE" to cc-status
        when cc-rate < 45 or cc-rate > 125
            move "RATE" to cc-status
        when cc-portion < 750 or cc-portion > 5000
            move "COST" to cc-status
        when other
            compute cc-total = cc-basis + cc-portion
            if cc-total > 9999999
                move "SIZE" to cc-status
            else
                call static "N68169" using cc-block
            end-if
    end-evaluate
    goback.
end program N36890.
