identification division.
program-id. KQUERY.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
inspect-key.
    move "E" to r-flag
    move "KARG" to r-stat
    if q-ref not = 0 or q-amt not = 0 or q-code not = 0
        goback
    end-if
    evaluate q-op
        when "QA"
            if q-ac >= 1 and q-ac <= 8 and q-mc = 0 and q-slot = 0
                perform inspect-wallet
            end-if
        when "QM"
            if q-mc >= 1 and q-mc <= 6 and q-ac = 0 and q-slot = 0
                perform inspect-merchant
            end-if
        when "QT"
            if q-slot >= 1 and q-slot <= 40 and q-ac = 0 and q-mc = 0
                perform inspect-record
            end-if
    end-evaluate
    goback.

inspect-wallet.
    if a-tier(q-ac) = 0
        move "KMIS" to r-stat
        exit paragraph
    end-if
    *> Daily funding flow includes incoming transfers without sender fees.
    move a-ops(q-ac) to r-count
    compute r-base = a-load(q-ac) + a-in(q-ac)
    perform varying w-i from 1 by 1 until w-i > 40
        if t-ac(w-i) = q-ac and t-day(w-i) = g-day
            evaluate t-kind(w-i)
                when "LD" when "WD" when "TR"
                    add t-fee(w-i) to r-fees
            end-evaluate
        end-if
    end-perform
    compute r-net = r-base - a-out(q-ac) - r-fees
    move f-mark to r-audit
    move "KGET" to r-stat
    move "S" to r-flag.

inspect-merchant.
    if m-cat(q-mc) = 0
        move "KMIS" to r-stat
        exit paragraph
    end-if
    *> Fees accompany postings but do not reduce merchant principal.
    move m-items(q-mc) to r-count
    move m-sales(q-mc) to r-base
    perform varying w-i from 1 by 1 until w-i > 40
        if t-mc(w-i) = q-mc and t-end-day(w-i) = g-day
            and t-kind(w-i) = "CA" and t-state(w-i) = "PO"
            add t-fee(w-i) to r-fees
        end-if
    end-perform
    compute r-net = r-base - m-returns(q-mc)
    move b-mark to r-audit
    move "KGET" to r-stat
    move "S" to r-flag.

inspect-record.
    if t-kind(q-slot) = spaces
        move "KMIS" to r-stat
        exit paragraph
    end-if
    move 1 to r-count
    move t-amt(q-slot) to r-base
    move t-fee(q-slot) to r-fees
    compute r-audit = t-seq(q-slot) * 1000000 + t-day(q-slot) * 1000 + t-ser(q-slot)
    move "KGET" to r-stat
    move "S" to r-flag.
end program KQUERY.
