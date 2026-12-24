identification division.
program-id. ADRAW.
data division.
working-storage section.
01 ws-backed pic 9(7).
01 ws-draw pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
reduce-authorization.
    *> ASOURCE or the bounded sweep selects the parent. AKEYS validates
    *> the account before either type of draw.
    perform check-backing
    if r-stat not = spaces
        goback
    end-if
    perform check-draw
    if r-stat not = spaces
        goback
    end-if

    compute ws-draw = w-num(2) + w-num(3)
    subtract ws-draw from a-held(w-a)
    subtract w-num(2) from t-left(w-p)
    subtract w-num(3) from t-res(w-p)
    if t-left(w-p) > 0
        move "PT" to t-state(w-p)
    else
        perform finish-hold
    end-if
    goback.

check-backing.
    if t-left(w-p) = 0 or t-left(w-p) > t-amt(w-p)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    if t-res(w-p) > t-fee(w-p)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    compute ws-backed = t-left(w-p) + t-res(w-p)
    if a-held(w-a) < ws-backed
        move "ABAL" to r-stat
    end-if.

check-draw.
    if w-num(2) < 1 or w-num(2) > t-left(w-p)
        move "AOVR" to r-stat
        exit paragraph
    end-if
    if w-num(3) < 0 or w-num(3) > t-res(w-p)
        move "ABAL" to r-stat
        exit paragraph
    end-if
    if w-num(2) = t-left(w-p)
        if w-num(3) not = t-res(w-p)
            move "ABAL" to r-stat
        end-if
    else
        if q-op not = "CA"
            move "ABAL" to r-stat
        end-if
    end-if.

finish-hold.
    if q-op = "CA"
        move "CL" to t-state(w-p)
    else
        move q-op to t-state(w-p)
    end-if
    move q-day to t-end-day(w-p)
    move q-ser to t-end-ser(w-p)
    move q-code to t-end-code(w-p)
    compute t-end-step(w-p) = g-step + 1.
end program ADRAW.
