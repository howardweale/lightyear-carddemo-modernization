identification division.
program-id. N68169.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-state = "D"
        move cc-stamp to cc-next
    else
        move cc-today to cc-next
    end-if
    if cc-speed = "F"
        add 1 to cc-next
    else
        add 3 to cc-next
    end-if
    if cc-next > 9999
        move "DATE" to cc-status
    else
        move cc-next to cc-when
    end-if
    goback.
end program N68169.
