identification division.
program-id. N46183.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move "X" to cc-writer
    call static "N94785" using cc-block
    if cc-status = "0000"
        evaluate true
            when cc-op = "I"
                if cc-ticket not = 0
                    move "TICK" to cc-status
                end-if
            when cc-ticket = 0 or (cc-op = "R" and cc-ticket = 99999)
                move "TICK" to cc-status
            when cc-ticket < cc-iseq
                move "PAST" to cc-status
            when cc-ticket = cc-iseq
                call static "N61492" using cc-block
        end-evaluate
    end-if
    if cc-status = "0000"
        call static "N75309" using cc-block
    end-if
    if cc-status = "0000"
        if cc-op = "I"
            call static "N45078" using cc-block
        else
            call static "N79204" using cc-block
            if cc-status = "0000"
                call static "N08274" using cc-block
            end-if
        end-if
    end-if
    goback.
end program N46183.
