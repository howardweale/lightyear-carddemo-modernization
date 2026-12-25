identification division.
program-id. N98134.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move "X" to cc-writer
    call static "N18633" using cc-block
    if cc-status = "0000"
        evaluate cc-op
            when "B"
                call static "N67250" using cc-block
            when "X"
                call static "N26057" using cc-block
            when "Q"
                call static "N94352" using cc-block
            when other
                move "OPER" to cc-status
        end-evaluate
    end-if
    goback.
end program N98134.
