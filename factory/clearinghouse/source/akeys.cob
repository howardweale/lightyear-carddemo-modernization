identification division.
program-id. AKEYS.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-parties.
    *> Single requests supply the pair. Sweeps derive it from each AU.
    if w-a < 1 or w-a > 8
        move "AACC" to r-stat
        goback
    end-if
    if a-tier(w-a) = 0
        move "AACC" to r-stat
        goback
    end-if
    if w-m < 1 or w-m > 6
        move "AMER" to r-stat
        goback
    end-if
    if m-cat(w-m) = 0
        move "AMER" to r-stat
        goback
    end-if

    if q-op = "AU"
        if a-lock(w-a) not = 0
            move "ALCK" to r-stat
            goback
        end-if
    end-if
    if q-op = "AU" or q-op = "CA"
        *> AINPUT has bounded the new key for both insert operations.
        if t-kind(q-slot) not = spaces
            move "ADUP" to r-stat
        end-if
    end-if
    goback.
end program AKEYS.
