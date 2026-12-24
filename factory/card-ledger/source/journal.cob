*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HWRITE.
data division.
working-storage section.
01 prior-id pic 99.
01 link-id pic 99.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
write-history.
    if tx-state(work-id) not = space
        move "DUPL" to desk-status
        goback
    end-if
    move req-op to tx-kind(work-id)
    move work-class to tx-class(work-id)
    move chosen-card to tx-card(work-id)
    move req-amount to tx-amount(work-id)
    move work-fee to tx-fee(work-id)
    move business-day to tx-origin(work-id)
    move "Q" to tx-state(work-id)
    add 1 to accepted-count
    perform enqueue-daily
    add work-change to acct-current(chosen-account)
    goback.

enqueue-daily.
    move chosen-account to daily-account(work-id)
    move work-change to daily-change(work-id)
    move 0 to prior-id
    move queue-head to link-id
    perform until link-id = 0 or link-id > work-id
        move link-id to prior-id
        move daily-next(prior-id) to link-id
    end-perform
    move link-id to daily-next(work-id)
    if prior-id = 0
        move work-id to queue-head
    else
        move work-id to daily-next(prior-id)
    end-if
    add 1 to queue-depth.
end program HWRITE.
