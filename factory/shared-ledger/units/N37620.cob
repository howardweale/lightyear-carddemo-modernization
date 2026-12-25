identification division.
program-id. N37620.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate cc-state
        when "H"
            compute cc-total = cc-face + cc-bond
            if cc-total > cc-held
                move "LINK" to cc-status
            end-if
        when "P"
            if cc-stamp = cc-today and cc-face > cc-paid
                move "LINK" to cc-status
            end-if
    end-evaluate
    goback.
end program N37620.
