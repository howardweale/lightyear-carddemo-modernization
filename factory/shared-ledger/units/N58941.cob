identification division.
program-id. N58941.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-free
    move cc-next to cc-held
    move cc-total to cc-bond
    move "D" to cc-state
    move "B" to cc-writer
    call static "N45623" using cc-block
    goback.
end program N58941.
