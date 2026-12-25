identification division.
program-id. N61492.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-day not = cc-stamp or cc-mwant not = cc-ibase or cc-iwant not = cc-irev - 1
            move "CLSH" to cc-status
        when cc-state = "H" and cc-op = "R" and cc-amount = cc-face and cc-flag = cc-speed
            move "ECHO" to cc-status
        when cc-state = "P" and cc-op = "P" and cc-amount = cc-face and cc-flag = "0"
            move "ECHO" to cc-status
        when cc-state = "V" and cc-op = "V" and cc-amount = 0 and cc-flag = "0"
            move "ECHO" to cc-status
        when other
            move "CLSH" to cc-status
    end-evaluate
    goback.
end program N61492.
