identification division.
program-id. FINFLOW.
data division.
working-storage section.
01 credit-work.
    02 receipt-percent pic 999.
    02 combined-percent pic 999.
    02 credit-cap pic 9(7).
    02 gross-credit pic 9(11).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize credit-work
    if w-a < 1 or w-a > 8
        move "FACC" to r-stat
        goback
    end-if
    evaluate a-tier(w-a)
        when 1
            move 75 to receipt-percent
            move 125 to combined-percent
        when 2
            move 100 to receipt-percent
            move 160 to combined-percent
        when 3
            move 125 to receipt-percent
            move 200 to combined-percent
        when 4
            move 175 to receipt-percent
            move 250 to combined-percent
    end-evaluate
    evaluate g-policy
        when 2
            add 20 to combined-percent
        when 3
            add 25 to receipt-percent combined-percent
        when 4
            subtract 15 from receipt-percent combined-percent
    end-evaluate
    if q-op = "TR"
        compute credit-cap = g-limit * receipt-percent / 100
        if a-in(w-a) + q-amt > credit-cap
            move "FRCV" to r-stat
            goback
        end-if
    end-if
    compute credit-cap = g-limit * combined-percent / 100
    compute gross-credit = a-in(w-a) + a-load(w-a) + q-amt
    if gross-credit > credit-cap
        move "FINC" to r-stat
    end-if
    goback.
end program FINFLOW.
