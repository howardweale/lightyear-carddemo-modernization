identification division.
program-id. APRICE.
data division.
working-storage section.
01 ws-retail-rate pic 999.
01 ws-general-rate pic 999.
01 ws-rental-rate pic 999.
01 ws-lodging-rate pic 999.
01 ws-basis-points pic 999.
01 ws-minimum pic 999.
01 ws-maximum pic 9(5).
01 ws-extension pic 999.
01 ws-quote pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
quote-purchase.
    perform policy-terms
    if r-stat not = spaces
        goback
    end-if
    perform category-rate
    if r-stat not = spaces
        goback
    end-if

    *> Round the percentage once to whole cents, with halves up.
    compute ws-quote rounded = w-num(2) * ws-basis-points / 10000
    if ws-quote < ws-minimum
        move ws-minimum to ws-quote
    end-if
    if q-code = 2
        add ws-extension to ws-quote
    end-if
    if ws-quote > ws-maximum
        move ws-maximum to ws-quote
    end-if
    move ws-quote to w-num(3)
    goback.

policy-terms.
    evaluate g-policy
        when 1
            move 65 to ws-retail-rate
            move 85 to ws-general-rate
            move 120 to ws-rental-rate
            move 140 to ws-lodging-rate
            move 5 to ws-minimum
            move 1800 to ws-maximum
            move 25 to ws-extension
        when 2
            move 75 to ws-retail-rate
            move 120 to ws-general-rate
            move 150 to ws-rental-rate
            move 175 to ws-lodging-rate
            move 2 to ws-minimum
            move 2400 to ws-maximum
            move 15 to ws-extension
        when 3
            move 40 to ws-retail-rate
            move 60 to ws-general-rate
            move 95 to ws-rental-rate
            move 130 to ws-lodging-rate
            move 10 to ws-minimum
            move 1200 to ws-maximum
            move 40 to ws-extension
        when 4
            move 90 to ws-retail-rate
            move 100 to ws-general-rate
            move 135 to ws-rental-rate
            move 125 to ws-lodging-rate
            move 1 to ws-minimum
            move 3000 to ws-maximum
            move 30 to ws-extension
        when other
            move "AARG" to r-stat
    end-evaluate.

category-rate.
    evaluate m-cat(w-m)
        when 1
            move ws-retail-rate to ws-basis-points
        when 2
            move ws-general-rate to ws-basis-points
        when 3
            move ws-rental-rate to ws-basis-points
        when 4
            move ws-lodging-rate to ws-basis-points
        when other
            move "AMER" to r-stat
    end-evaluate.
end program APRICE.
