*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HLOOK.
data division.
working-storage section.
01 lookup-account pic 99.
01 lookup-card pic 99.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
resolve-keys.
    if req-op = "S"
        perform open-account
        goback
    end-if
    move req-account to lookup-account
    move req-card to lookup-card
    evaluate true
        when req-op = "Z" and req-account = 0
            move "NEED" to desk-status
            goback
        when req-account > 0
            move "A" to access-path
        when req-card > 0
            move "K" to access-path
            move owner-account(req-card) to lookup-account
            if lookup-account = 0
                move "NCRD" to desk-status
                if desk-mask(2:1) = "E" move "CD" to desk-cursor end-if
                goback
            end-if
        when chosen-account > 0
            move "C" to access-path
            move chosen-account to lookup-account
        when req-op = "V"
            move "I" to access-path
            move owner-account(tx-card(work-id)) to lookup-account
        when other
            move "NEED" to desk-status
            goback
    end-evaluate
    evaluate true
        when acct-card(lookup-account) = 0
            move "NACC" to desk-status
        when lookup-card > 0 and lookup-card not = acct-card(lookup-account)
            move "PAIR" to desk-status
            if desk-mask(2:1) = "E" move "CD" to desk-cursor end-if
        when other
            perform select-account
    end-evaluate
    goback.

select-account.
    move lookup-account to focus-account
    if req-op = "H" or "Z" exit paragraph end-if
    if req-op = "V"
        if acct-card(lookup-account) not = tx-card(work-id)
            move "AWAY" to desk-status
            exit paragraph
        end-if
    end-if
    if lookup-account not = chosen-account
        initialize carried-area
        move "N" to more-rows
        move lookup-account to chosen-account
        move acct-card(lookup-account) to chosen-card
    end-if.

open-account.
    move req-day to business-day
    move req-account to focus-account owner-account(req-card)
    move req-card to acct-card(req-account)
    move req-plan to acct-plan(req-account)
    move req-amount to acct-start(req-account)
        acct-current(req-account) acct-booked(req-account)
    evaluate req-plan
        when "R"
            move 185000 to acct-limit(req-account)
            move 85000 to card-cap(req-card)
            move 185 to card-points(req-card)
        when "G"
            move 350000 to acct-limit(req-account)
            move 225000 to card-cap(req-card)
            move 75 to card-points(req-card)
        when "B"
            move 275000 to acct-limit(req-account)
            move 150000 to card-cap(req-card)
            move 125 to card-points(req-card)
    end-evaluate
    move "S" to access-path
    move "W" to update-mark
    move "SEED" to desk-status.
end program HLOOK.
