identification division.
program-id. FACCESS.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    if a-tier(q-ac) < 1 or a-tier(q-ac) > 4
        move "FACC" to r-stat
        goback
    end-if
    if q-op = "LK"
        goback
    end-if
    if q-op = "TR"
        if q-code < 1 or q-code > 8
            move "FREC" to r-stat
            goback
        end-if
        if a-tier(q-code) < 1 or a-tier(q-code) > 4
            move "FREC" to r-stat
            goback
        end-if
    end-if
    evaluate a-lock(q-ac)
        when 0
            continue
        when 1
            if q-op not = "LD"
                move "FBLK" to r-stat
                goback
            end-if
        when other
            move "FBLK" to r-stat
            goback
    end-evaluate
    if q-op = "TR"
        if a-lock(q-code) >= 2
            move "FFRZ" to r-stat
        end-if
    end-if
    goback.
end program FACCESS.
