identification division.
program-id. ASHARE.
data division.
working-storage section.
01 ws-slot pic 99.
01 ws-prior-base pic 9(8).
01 ws-prior-fee pic 9(8).
01 ws-through-base pic 9(8).
01 ws-through-fee pic 9(8).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
allocate-fee.
    *> Even a rejected child consumed its share of this authorization.
    move 0 to ws-prior-base ws-prior-fee
    perform varying ws-slot from 1 by 1 until ws-slot > 40
        if t-kind(ws-slot) = "CA" and t-ref(ws-slot) = w-p
            if t-ac(ws-slot) not = w-a or t-mc(ws-slot) not = w-m
                move "ABAL" to r-stat
                goback
            end-if
            add t-amt(ws-slot) to ws-prior-base
            add t-fee(ws-slot) to ws-prior-fee
        end-if
    end-perform
    if t-amt(w-p) = 0
        move "ABAL" to r-stat
        goback
    end-if
    if ws-prior-base + t-left(w-p) not = t-amt(w-p)
        move "ABAL" to r-stat
        goback
    end-if
    if ws-prior-fee + t-res(w-p) not = t-fee(w-p)
        move "ABAL" to r-stat
        goback
    end-if

    move q-amt to w-num(2)
    compute ws-through-base = ws-prior-base + q-amt
    if ws-through-base = t-amt(w-p)
        move t-res(w-p) to w-num(3)
        goback
    end-if

    *> Truncate the cumulative entitlement. Fractional cents stay with
    *> the hold until the cumulative charge reaches the next cent.
    compute ws-through-fee =
        t-fee(w-p) * ws-through-base / t-amt(w-p)
    if ws-through-fee < ws-prior-fee
        move "ABAL" to r-stat
        goback
    end-if
    compute w-num(3) = ws-through-fee - ws-prior-fee
    goback.
end program ASHARE.
