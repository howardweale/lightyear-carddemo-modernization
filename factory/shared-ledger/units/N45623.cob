identification division.
program-id. N45623.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move cc-ticket to cc-iseq
    move cc-mrev to cc-ibase
    move cc-today to cc-stamp
    add 1 to cc-irev
    call static "N29821" using cc-block
    goback.
end program N45623.
