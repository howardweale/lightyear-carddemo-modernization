identification division.
program-id. ASOURCE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-reference.
    if w-p < 1 or w-p > 40
        move "AREF" to r-stat
        goback
    end-if
    if t-kind(w-p) not = "AU"
        move "AREF" to r-stat
        goback
    end-if
    if t-ac(w-p) not = w-a or t-mc(w-p) not = w-m
        move "AOWN" to r-stat
        goback
    end-if
    evaluate t-state(w-p)
        when "OP"
            if t-left(w-p) not = t-amt(w-p)
                or t-res(w-p) not = t-fee(w-p)
                move "ABAL" to r-stat
                goback
            end-if
        when "PT"
            if t-left(w-p) >= t-amt(w-p)
                move "ABAL" to r-stat
                goback
            end-if
        when other
            move "ADON" to r-stat
            goback
    end-evaluate
    if q-day >= t-exp(w-p)
        move "ALAT" to r-stat
        goback
    end-if
    if q-op = "CA"
        if q-amt > t-left(w-p)
            move "AOVR" to r-stat
            goback
        end-if
        if q-code = 1 and q-amt < t-left(w-p)
            move "AFUL" to r-stat
        end-if
    end-if
    goback.
end program ASOURCE.
