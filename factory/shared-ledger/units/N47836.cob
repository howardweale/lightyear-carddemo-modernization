identification division.
program-id. N47836.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    subtract cc-total from cc-held
    add cc-bond to cc-pool
    move cc-next to cc-paid
    move "P" to cc-state
    move "P" to cc-writer
    move "PAID" to cc-status
    goback.
end program N47836.
