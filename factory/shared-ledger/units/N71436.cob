identification division.
program-id. N71436.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-op = "C" and (cc-today = 9999 or cc-day not = cc-today + 1)
            move "DATE" to cc-status
        when cc-op not = "C" and cc-day not = cc-today
            move "DATE" to cc-status
        when cc-op not = "Q" and cc-mrev = 99999
            move "FULL" to cc-status
        when cc-op not = "Q" and cc-op not = "C" and cc-irev = 999
            move "FULL" to cc-status
        when cc-op = "B" and cc-gate = "H"
            move "GATE" to cc-status
        when (cc-op = "B" or cc-op = "X") and cc-phase = "S"
            move "BUSY" to cc-status
        when cc-flag not = "0" and cc-flag not = "M"
            move "FLAG" to cc-status
        when cc-flag = "M" and cc-op not = "B" and cc-op not = "Q"
            move "FLAG" to cc-status
        when cc-fault not = "0"
            move "FAIL" to cc-status
    end-evaluate
    goback.
end program N71436.
