*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HCHARGE.
data division.
working-storage section.
01 base-fee pic 9(4)v99.
01 price-factor pic 9v999.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
authorize-sale.
    move "ID" to desk-cursor
    if work-id = 0
        move "NOID" to desk-status
        goback
    end-if
    move "AM" to desk-cursor
    evaluate true
        when req-amount = 0
            move "ZERO" to desk-status
        when req-amount > card-cap(chosen-card)
            move "CAPS" to desk-status
        when other
            perform price-sale
            if acct-current(chosen-account) + work-change >
                    acct-limit(chosen-account)
                move "LIMT" to desk-status
            else
                move "ID" to desk-cursor
                call static "HUNIT" using harbor-state
            end-if
    end-evaluate
    goback.

price-sale.
    compute base-fee = req-amount * card-points(chosen-card) / 10000
    if req-amount >= 50000
        move 2 to work-class
        move 0.875 to price-factor
    else
        move 1 to work-class
        move 1 to price-factor
    end-if
    if function mod(business-day, 30) = 0
        add 0.125 to price-factor
    end-if
    compute work-fee rounded = base-fee * price-factor
    if work-fee < 5 move 5 to work-fee end-if
    compute work-change = req-amount + work-fee.
end program HCHARGE.
