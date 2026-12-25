identification division.
program-id. N75309.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-op = "R" and cc-flag not = "N" and cc-flag not = "E"
            move "FLAG" to cc-status
        when cc-op not = "R" and cc-flag not = "0"
            move "FLAG" to cc-status
        when cc-op = "R" or cc-op = "P"
            if cc-amount = 0
              or (cc-flag = "E" and (cc-amount > 5000000 or function mod(cc-amount, 5) not = 0))
                move "AMNT" to cc-status
            end-if
        when cc-amount not = 0
            move "AMNT" to cc-status
    end-evaluate
    if cc-status = "0000"
        call static "N70429" using cc-block
    end-if
    goback.
end program N75309.
