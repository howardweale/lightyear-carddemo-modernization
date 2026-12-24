identification division.
program-id. AINPUT.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-arguments.
    evaluate q-op
        when "AU"
            if q-ref not = 0
                move "AARG" to r-stat
                goback
            end-if
            if q-code > 2
                move "AOPT" to r-stat
                goback
            end-if
        when "CA"
            if q-code > 1
                move "AOPT" to r-stat
                goback
            end-if
        when "VO"
            perform check-release
            goback
        when "EX"
            perform check-release
            if q-ac not = 0 or q-mc not = 0 or q-ref not = 0
                move "AARG" to r-stat
            end-if
            goback
        when other
            move "AARG" to r-stat
            goback
    end-evaluate

    if q-amt = 0
        move "AAMT" to r-stat
        goback
    end-if
    if q-slot < 1 or q-slot > 40
        move "ASLT" to r-stat
    end-if
    goback.

check-release.
    if q-slot not = 0 or q-amt not = 0 or q-code not = 0
        move "AARG" to r-stat
    end-if.
end program AINPUT.
