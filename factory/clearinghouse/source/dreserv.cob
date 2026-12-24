identification division.
program-id. DRESERV.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-availability.
    if w-t < 1 or w-t > 40 or q-mc < 1 or q-mc > 6
        move "DLED" to r-stat
        goback
    end-if
    if q-op = "DS"
        perform check-conflicts
        if r-stat not = spaces
            goback
        end-if
    else
        if q-code = 1 and w-num(44) > 0
            move "DCON" to r-stat
            goback
        end-if
    end-if

    if q-amt > w-num(43) or q-amt > m-pay(q-mc)
        move "DAMT" to r-stat
        goback
    end-if
    if q-code = 1
        evaluate q-op
            when "RF"
                if q-amt not = w-num(43)
                    move "DFUL" to r-stat
                end-if
            when "DS"
                if q-amt not = t-amt(w-t)
                    move "DFUL" to r-stat
                end-if
        end-evaluate
    end-if
    goback.

check-conflicts.
    *> A merchant award settles the reason even after funds are released.
    if w-tag(1) = "DENIED" or w-tag(1) = "OPEN"
        move "DCON" to r-stat
        exit paragraph
    end-if
    if w-num(44) > 0
        if g-policy = 1 or m-cat(q-mc) = 4 or q-code = 1
            move "DCON" to r-stat
        end-if
    end-if.
end program DRESERV.
