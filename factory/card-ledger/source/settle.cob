*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HAPPLY.
data division.
working-storage section.
01 proposed-balance pic s9(7).
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
settle-item.
    compute proposed-balance = acct-booked(focus-account)
        + daily-change(work-id)
    if tx-kind(work-id) = "T" and
            proposed-balance > acct-limit(focus-account)
        subtract daily-change(work-id) from acct-current(focus-account)
        move "L" to tx-state(work-id)
        add 1 to refused-count
    else
        perform post-category
        move proposed-balance to acct-booked(focus-account)
        move "P" to tx-state(work-id)
        add 1 to posted-count
    end-if
    move business-day to tx-processed(work-id)
    move daily-next(work-id) to queue-head
    initialize daily-row(work-id)
    subtract 1 from queue-depth
    goback.

post-category.
    add tx-amount(work-id) to category-total(focus-account, tx-class(work-id))
    if tx-kind(work-id) = "T"
        add tx-amount(work-id) to cycle-charges(focus-account)
        add tx-fee(work-id) to cycle-fees(focus-account)
    else
        add tx-amount(work-id) to cycle-payments(focus-account)
    end-if.
end program HAPPLY.
