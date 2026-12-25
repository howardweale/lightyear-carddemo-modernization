identification division.
program-id. N29821.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move cc-ticket to cc-bseq
    move cc-mrev to cc-bbase
    add 1 to cc-mrev
    move "DONE" to cc-status
    goback.
end program N29821.
