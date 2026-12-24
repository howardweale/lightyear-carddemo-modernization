identification division.
program-id. FARGS.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if q-mc not = 0 or q-ref not = 0
        move "FARG" to r-stat
        goback
    end-if
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    evaluate q-op
        when "LK"
            if q-slot not = 0 or q-amt not = 0
                move "FARG" to r-stat
            else
                if q-code > 2
                    move "FOPT" to r-stat
                end-if
            end-if
            goback
        when "LD"
        when "WD"
            if q-code > 1
                move "FOPT" to r-stat
                goback
            end-if
        when "TR"
            if q-code < 1 or q-code > 8
                move "FREC" to r-stat
                goback
            end-if
            if q-code = q-ac
                move "FSLF" to r-stat
                goback
            end-if
        when other
            move "FARG" to r-stat
            goback
    end-evaluate
    if q-amt = 0 or q-amt > 400000
        move "FAMT" to r-stat
        goback
    end-if
    if q-slot < 1 or q-slot > 40
        move "FKEY" to r-stat
        goback
    end-if
    if t-kind(q-slot) not = spaces
        move "FDUP" to r-stat
    end-if
    goback.
end program FARGS.
