identification division.
program-id. N01578.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-amount not = 0
        move "AMNT" to cc-status
    else
        move cc-paid to cc-total
        compute cc-next = 99999999 - cc-pool
        if cc-limit < cc-next
            move cc-limit to cc-next
        end-if
        move cc-day to cc-when
        move cc-day to cc-today
        move 0 to cc-paid
        move "O" to cc-phase
        move "C" to cc-writer
        call static "N29821" using cc-block
    end-if
    goback.
end program N01578.
