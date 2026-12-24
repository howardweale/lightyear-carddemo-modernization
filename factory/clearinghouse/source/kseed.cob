identification division.
program-id. KSEED.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
prepare-seed.
    move "E" to r-flag
    evaluate true
        when q-slot not = 0 or q-ref not = 0
            move "KARG" to r-stat
        when q-code < 1 or q-code > 4
            move "KCOD" to r-stat
        when q-op = "CF"
            perform set-policy
        when q-op = "OA"
            perform open-wallet
        when q-op = "OM"
            perform open-merchant
    end-evaluate
    if r-flag = "C"
        move 1 to r-count
        move q-amt to r-base
        compute r-audit = (g-step + 1) * 1000000 + q-day * 1000 + q-ser
    end-if
    goback.

set-policy.
    evaluate true
        when q-ac not = 0 or q-mc not = 0
            move "KARG" to r-stat
        when q-amt < 20000 or q-amt > 300000
            move "KAMT" to r-stat
        when q-code = g-policy and q-amt = g-limit
            move "KCFG" to r-stat
            move "S" to r-flag
        when other
            move q-code to g-policy
            move q-amt to g-limit
            move q-day to g-day
            move "KCFG" to r-stat
            move "C" to r-flag
    end-evaluate.

open-wallet.
    evaluate true
        when q-ac < 1 or q-ac > 8 or q-mc not = 0
            move "KARG" to r-stat
        when q-amt < 10000 or q-amt > 300000
            move "KAMT" to r-stat
        when other
            if a-tier(q-ac) not = 0
                move "KDUP" to r-stat
            else
                move q-code to a-tier(q-ac)
                move q-amt to a-free(q-ac) r-net
                move "KACT" to r-stat
                move "C" to r-flag
            end-if
    end-evaluate.

open-merchant.
    evaluate true
        when q-mc < 1 or q-mc > 6 or q-ac not = 0
            move "KARG" to r-stat
        when q-amt not = 0
            move "KAMT" to r-stat
        when other
            if m-cat(q-mc) not = 0
                move "KDUP" to r-stat
            else
                move q-code to m-cat(q-mc)
                move "KMER" to r-stat
                move "C" to r-flag
            end-if
    end-evaluate.
end program KSEED.
