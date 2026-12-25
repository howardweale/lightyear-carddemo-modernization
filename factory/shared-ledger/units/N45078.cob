identification division.
program-id. N45078.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate cc-state
        when "U"
            move "IDLE" to cc-status
        when "P"
            move "SENT" to cc-status
        when "V"
            move "VOID" to cc-status
        when "H"
            compute cc-next = cc-pool + cc-bond
            if cc-gate = "F" or cc-basis > cc-room or cc-next > 99999999
                move "TIED" to cc-status
            else
                move "HELD" to cc-status
            end-if
    end-evaluate
    goback.
end program N45078.
