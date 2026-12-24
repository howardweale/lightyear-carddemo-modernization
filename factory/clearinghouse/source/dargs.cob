identification division.
program-id. DARGS.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-request.
    if q-ac < 1 or q-ac > 8
        move "DARG" to r-stat
        goback
    end-if
    evaluate q-op
        when "ST"
            if q-mc not = 0 or q-slot not = 0
                or q-ref not = 0 or q-amt not = 0
                move "DARG" to r-stat
            else
                if q-code > 3
                    move "DOPT" to r-stat
                end-if
            end-if
        when "RV"
            if q-slot not = 0 or q-amt not = 0
                move "DARG" to r-stat
            else
                if q-code not = 1 and q-code not = 2
                    move "DOPT" to r-stat
                end-if
            end-if
        when "RF"
        when "DS"
            if q-slot < 1 or q-slot > 40 or q-amt = 0
                move "DARG" to r-stat
            else
                if q-code > 2
                    move "DOPT" to r-stat
                end-if
            end-if
        when other
            move "DARG" to r-stat
    end-evaluate
    if r-stat not = spaces
        goback
    end-if
    if a-tier(q-ac) = 0
        move "DACC" to r-stat
        goback
    end-if
    if q-op = "ST"
        goback
    end-if
    if q-mc < 1 or q-mc > 6 or q-ref < 1 or q-ref > 40
        move "DARG" to r-stat
        goback
    end-if
    if m-cat(q-mc) = 0
        move "DMRC" to r-stat
        goback
    end-if
    if q-slot > 0
        if t-kind(q-slot) not = spaces
            move "DUSE" to r-stat
        end-if
    end-if
    goback.
end program DARGS.
