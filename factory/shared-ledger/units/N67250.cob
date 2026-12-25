identification division.
program-id. N67250.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-state not = "O"
            move "STAT" to cc-status
        when cc-amount = 0
            move "AMNT" to cc-status
        when cc-irev = 998
            move "FULL" to cc-status
        when other
            call static "N36890" using cc-block
    end-evaluate
    if cc-status = "0000"
        call static "N82013" using cc-block
    end-if
    if cc-status = "0000"
        call static "N58941" using cc-block
    end-if
    goback.
end program N67250.
