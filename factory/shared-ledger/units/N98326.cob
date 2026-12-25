identification division.
program-id. N98326.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move cc-mrev to cc-bbase
    move cc-ticket to cc-bseq
    add 1 to cc-mrev
    if cc-op = "S"
        call static "N29740" using cc-block
    else
        call static "N06591" using cc-block
    end-if
    goback.
end program N98326.
