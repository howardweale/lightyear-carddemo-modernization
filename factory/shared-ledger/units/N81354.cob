identification division.
program-id. N81354.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-ibase >= cc-mrev or cc-stamp > cc-today
            move "LINK" to cc-status
        when cc-bseq > 0 and cc-ibase = cc-bbase
            move "LINK" to cc-status
        when cc-bseq = 0 or cc-ibase > cc-bbase
            if cc-stamp not = cc-today
                move "LINK" to cc-status
            end-if
        when cc-phase = "0" and cc-stamp >= cc-today
            move "LINK" to cc-status
    end-evaluate
    if cc-status = "0000"
        call static "N37620" using cc-block
    end-if
    goback.
end program N81354.
