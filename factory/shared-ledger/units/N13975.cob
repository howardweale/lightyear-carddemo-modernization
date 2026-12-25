identification division.
program-id. N13975.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-op = "R" and cc-gate not = "O"
            move "GATE" to cc-status
        when cc-op = "P" and cc-gate = "F"
            move "GATE" to cc-status
        when cc-op = "R" and cc-state = "H"
            move "LIVE" to cc-status
        when (cc-op = "P" or cc-op = "V") and cc-state not = "H"
            move "LIVE" to cc-status
        when cc-op = "R" and (cc-state = "P" or cc-state = "V") and cc-stamp = cc-today
            move "REST" to cc-status
        when cc-op = "P" and cc-amount not = cc-face
            move "FACE" to cc-status
    end-evaluate
    goback.
end program N13975.
