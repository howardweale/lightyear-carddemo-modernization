identification division.
program-id. FLIMIT.
data division.
working-storage section.
01 sender-work.
    02 max-ops pic 99.
    02 load-percent pic 999.
    02 out-percent pic 999.
    02 money-cap pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize sender-work
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        goback
    end-if
    evaluate a-tier(q-ac)
        when 1
            move 5 to max-ops
            move 100 to load-percent
            move 75 to out-percent
        when 2
            move 8 to max-ops
            move 125 to load-percent
            move 100 to out-percent
        when 3
            move 12 to max-ops
            move 150 to load-percent
            move 125 to out-percent
        when 4
            move 18 to max-ops
            move 200 to load-percent
            move 150 to out-percent
    end-evaluate
    evaluate g-policy
        when 2
            add 20 to load-percent
        when 3
            add 2 to max-ops
            add 25 to out-percent
        when 4
            subtract 1 from max-ops
            subtract 15 from load-percent out-percent
    end-evaluate
    if a-ops(q-ac) >= max-ops
        move "FOPS" to r-stat
        goback
    end-if
    if q-op = "LD"
        compute money-cap = g-limit * load-percent / 100
        if a-load(q-ac) + q-amt > money-cap
            move "FLIM" to r-stat
        end-if
    else
        compute money-cap = g-limit * out-percent / 100
        if a-out(q-ac) + q-amt > money-cap
            move "FOUT" to r-stat
        end-if
    end-if
    goback.
end program FLIMIT.
