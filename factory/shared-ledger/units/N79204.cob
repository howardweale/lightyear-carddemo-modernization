identification division.
program-id. N79204.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-mrev = 99999
            move "MEND" to cc-status
        when cc-mrev = 99998 and (cc-op = "R" or cc-op = "S")
            move "MEND" to cc-status
        when cc-op = "S" or cc-op = "C"
            call static "N80527" using cc-block
        when other
            call static "N32981" using cc-block
    end-evaluate
    if cc-status = "0000" and cc-fault = "2"
        move "FAIL" to cc-status
    end-if
    goback.
end program N79204.
