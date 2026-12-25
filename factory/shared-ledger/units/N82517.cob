identification division.
program-id. N82517.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move "X" to cc-writer
    call static "N94785" using cc-block
    if cc-status = "0000"
        evaluate true
            when cc-ticket = 0 or (cc-op = "S" and cc-ticket = 99999)
                move "TICK" to cc-status
            when cc-ticket < cc-bseq
                move "PAST" to cc-status
            when cc-ticket = cc-bseq
                call static "N24651" using cc-block
        end-evaluate
    end-if
    if cc-status = "0000"
        call static "N75309" using cc-block
    end-if
    if cc-status = "0000"
        call static "N79204" using cc-block
    end-if
    if cc-status = "0000"
        call static "N98326" using cc-block
    end-if
    goback.
end program N82517.
