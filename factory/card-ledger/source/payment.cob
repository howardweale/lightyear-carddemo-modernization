*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HPAY.
data division.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
authorize-bill.
    evaluate true
        when acct-current(chosen-account) <= 0
            move "PAID" to desk-status
        when work-id = 0
            move "NOID" to desk-status
            move "ID" to desk-cursor
        when req-amount = 0
            move "ZERO" to desk-status
            move "AM" to desk-cursor
        when req-amount > acct-current(chosen-account)
            move "OVER" to desk-status
            move "AM" to desk-cursor
        when other
            move "ID" to desk-cursor
            move 3 to work-class
            compute work-change = 0 - req-amount
            call static "HUNIT" using harbor-state
    end-evaluate
    goback.
end program HPAY.
