*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HAUDIT.
data division.
working-storage section.
01 audit-key pic 999.
01 detail-net pic s9(7).
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
reconcile-account.
    move "H" to access-path
    perform varying audit-key from 1 by 1 until audit-key > 99
        if tx-card(audit-key) = acct-card(focus-account)
                and tx-processed(audit-key) = business-day
            evaluate tx-state(audit-key)
                when "P" perform total-detail
                when "L" add 1 to audit-rejected
            end-evaluate
        end-if
    end-perform
    add audit-page to audit-net
    move queue-head to audit-key
    perform until audit-key = 0
        if daily-account(audit-key) = focus-account
            add 1 to audit-pending
            add daily-change(audit-key) to audit-open
        end-if
        move daily-next(audit-key) to audit-key
    end-perform
    perform check-totals
    goback.

total-detail.
    if function mod(audit-posted, 3) = 0
        add audit-page to audit-net
        move 0 to audit-page
    end-if
    add 1 to audit-posted
    evaluate tx-class(audit-key)
        when 1 add tx-amount(audit-key) to audit-small
        when 2 add tx-amount(audit-key) to audit-large
        when 3 add tx-amount(audit-key) to audit-paid
    end-evaluate
    add tx-fee(audit-key) to audit-fees
    if tx-kind(audit-key) = "T"
        compute detail-net = tx-amount(audit-key) + tx-fee(audit-key)
    else
        compute detail-net = 0 - tx-amount(audit-key)
    end-if
    add detail-net to audit-page.

check-totals.
    evaluate true
        when audit-small not = category-total(focus-account, 1)
        when audit-large not = category-total(focus-account, 2)
        when audit-paid not = category-total(focus-account, 3)
        when audit-small + audit-large not = cycle-charges(focus-account)
        when audit-paid not = cycle-payments(focus-account)
        when audit-fees not = cycle-fees(focus-account)
        when acct-start(focus-account) + audit-net not = acct-booked(focus-account)
        when acct-booked(focus-account) + audit-open not = acct-current(focus-account)
            move "DIFF" to desk-status
        when audit-pending > 0
            move "PEND" to desk-status
        when other
            move "EVEN" to desk-status
    end-evaluate.
end program HAUDIT.
