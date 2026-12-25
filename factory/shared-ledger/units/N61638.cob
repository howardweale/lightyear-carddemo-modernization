identification division.
program-id. N61638.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-free
    move cc-next to cc-held
    move "H" to cc-state
    move cc-basis to cc-face
    move cc-portion to cc-bond
    move cc-flag to cc-speed
    move "R" to cc-writer
    move "BOOK" to cc-status
    goback.
end program N61638.
