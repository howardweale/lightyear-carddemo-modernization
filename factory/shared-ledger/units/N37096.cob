identification division.
program-id. N37096.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-mid not = cc-account or cc-owner not = cc-account or cc-key not = cc-ref
            move "KEYS" to cc-status
        when cc-op = "S" or cc-op = "C"
            if cc-key not = "0000"
                move "SLOT" to cc-status
            end-if
        when cc-key = "0000"
            move "SLOT" to cc-status
        when cc-state not = "U"
            call static "N81354" using cc-block
    end-evaluate
    goback.
end program N37096.
