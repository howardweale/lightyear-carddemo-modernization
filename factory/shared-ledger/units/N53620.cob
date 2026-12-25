identification division.
program-id. N53620.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move "X" to cc-writer
    call static "N18633" using cc-block
    if cc-status = "0000"
        evaluate cc-op
            when "S"
                call static "N12361" using cc-block
            when "C"
                call static "N01578" using cc-block
            when other
                move "OPER" to cc-status
        end-evaluate
    end-if
    goback.
end program N53620.
