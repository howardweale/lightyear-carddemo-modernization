identification division.
program-id. N32981.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-irev = 999 or (cc-op = "R" and cc-irev = 998)
        move "IEND" to cc-status
    else
        call static "N13975" using cc-block
    end-if
    if cc-status = "0000"
        evaluate true
            when (cc-op = "R" or cc-op = "P") and cc-basis > cc-room
                move "CAPX" to cc-status
            when cc-op = "R"
                call static "N52631" using cc-block
            when other
                call static "N91462" using cc-block
        end-evaluate
    end-if
    goback.
end program N32981.
