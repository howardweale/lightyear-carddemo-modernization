identification division.
program-id. N83946.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-held
    move cc-next to cc-free
    move 0 to cc-bond
    move "O" to cc-state
    move "R" to cc-writer
    call static "N45623" using cc-block
    goback.
end program N83946.
