identification division.
program-id. BCOVER.
data division.
working-storage section.
01 hold-key pic 99.
01 child-key pic 99.
01 owner-key pic 99.
01 store-key pic 99.
01 drawn-base pic 9(10).
01 drawn-fee pic 9(10).
01 last-draw pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    perform varying hold-key from 1 by 1 until hold-key > 40
        if t-kind(hold-key) = "AU"
            move t-ac(hold-key) to owner-key
            move t-mc(hold-key) to store-key
            if owner-key < 1 or owner-key > 8 or store-key < 1 or store-key > 6
                move "BSRC" to r-stat
                goback
            end-if
            if a-tier(owner-key) = zero or m-cat(store-key) = zero
                or t-day(hold-key) = zero or t-day(hold-key) > g-day
                or t-seq(hold-key) = zero or t-seq(hold-key) > g-step
                or t-amt(hold-key) = zero
                move "BSRC" to r-stat
                goback
            end-if
            perform total-draws
            perform reconcile-reserve
            if r-stat not = spaces
                goback
            end-if
        end-if
    end-perform
    goback.

total-draws.
    *> Rejection compensates the wallet but still consumes the original draw.
    move zero to drawn-base drawn-fee last-draw
    perform varying child-key from 1 by 1 until child-key > 40
        if t-kind(child-key) = "CA" and t-ref(child-key) = hold-key
            add t-amt(child-key) to drawn-base
            add t-fee(child-key) to drawn-fee
            if t-seq(child-key) > last-draw
                move t-seq(child-key) to last-draw
            end-if
        end-if
    end-perform.

reconcile-reserve.
    evaluate t-state(hold-key)
        when "OP"
        when "PT"
            if drawn-base + t-left(hold-key) not = t-amt(hold-key)
                or drawn-fee + t-res(hold-key) not = t-fee(hold-key)
                or t-left(hold-key) = zero
                move "BSRC" to r-stat
            end-if
            if (t-state(hold-key) = "OP" and drawn-base not = zero)
                or (t-state(hold-key) = "PT" and drawn-base = zero)
                move "BSRC" to r-stat
            end-if
        when "CL"
            if drawn-base not = t-amt(hold-key) or drawn-fee not = t-fee(hold-key)
                or t-left(hold-key) not = zero or t-res(hold-key) not = zero
                or last-draw not = t-end-step(hold-key)
                move "BSRC" to r-stat
            end-if
        when "VO"
        when "EX"
            if drawn-base >= t-amt(hold-key) or drawn-fee > t-fee(hold-key)
                or t-left(hold-key) not = zero or t-res(hold-key) not = zero
                move "BSRC" to r-stat
            end-if
        when other
            move "BSRC" to r-stat
    end-evaluate.
end program BCOVER.
