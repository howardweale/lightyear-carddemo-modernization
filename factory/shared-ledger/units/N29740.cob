identification division.
program-id. N29740.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-portion from cc-pool
    move cc-next to cc-free
    move "1" to cc-phase
    move "B" to cc-writer
    move "SWPT" to cc-status
    goback.
end program N29740.
