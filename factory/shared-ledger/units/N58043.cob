identification division.
program-id. N58043.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-held
    move cc-next to cc-free
    move "V" to cc-state
    move "V" to cc-writer
    move "BACK" to cc-status
    goback.
end program N58043.
