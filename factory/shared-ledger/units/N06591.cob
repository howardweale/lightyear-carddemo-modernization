identification division.
program-id. N06591.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    add 1 to cc-today
    move 0 to cc-paid
    move "0" to cc-phase
    move "B" to cc-writer
    move "NEXT" to cc-status
    goback.
end program N06591.
