identification division.
program-id. N06715.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-today = 0 or cc-stamp > cc-today
            move "DATE" to cc-status
        when cc-gate not = "O" and cc-gate not = "H"
            move "GATE" to cc-status
        when cc-phase not = "O" and cc-phase not = "S"
            move "PHAS" to cc-status
        when cc-speed not = "F" and cc-speed not = "N"
            move "MODE" to cc-status
        when cc-state not = "O" and cc-state not = "D" and cc-state not = "P"
            move "STAT" to cc-status
        when cc-paid > cc-limit or cc-paid > cc-pool
            move "BOOK" to cc-status
        when cc-face = 0 or cc-bond > cc-held
            move "BOOK" to cc-status
        when cc-state not = "D" and cc-bond not = 0
            move "BOND" to cc-status
        when cc-state = "D" and (cc-bond <= 750 or cc-bond > cc-face + 5000 or cc-stamp = 0)
            move "BOND" to cc-status
        when cc-bbase > cc-mrev or cc-ibase > cc-mrev
            move "VERS" to cc-status
    end-evaluate
    goback.
end program N06715.
