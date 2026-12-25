identification division.
program-id. N70429.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-day not = cc-today
            move "DATE" to cc-status
        when cc-fault = "1"
            move "BUSY" to cc-status
        when cc-mwant not = cc-mrev
            move "MVER" to cc-status
        when cc-iwant not = cc-irev
            move "IVER" to cc-status
    end-evaluate
    goback.
end program N70429.
