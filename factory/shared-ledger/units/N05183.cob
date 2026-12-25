identification division.
program-id. N05183.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-held
    move cc-next to cc-pool
    add cc-total to cc-paid
    move 0 to cc-bond
    move "P" to cc-state
    move "S" to cc-phase
    move "S" to cc-writer
    call static "N45623" using cc-block
    goback.
end program N05183.
