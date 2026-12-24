*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HARBOR.
data division.
working-storage section.
copy "harbor.cpy".
procedure division.
run-desk.
    initialize harbor-state
    move "N" to more-rows
    move "I" to batch-state
    accept request-line
    perform until req-op = "."
        initialize exchange-area
        call static "HMAP" using harbor-state
        if desk-status = "GOOD"
            perform route-request
        end-if
        call static "HREPLY" using harbor-state
        accept request-line
    end-perform
    stop run.

route-request.
    evaluate req-op
        when "D"
            call static "HPOST" using harbor-state
        when "V"
            call static "HVIEW" using harbor-state
        when "X"
            move "BADC" to desk-status
        when other
            call static "HLOOK" using harbor-state
            if desk-status = "GOOD"
                perform serve-account
            end-if
    end-evaluate.

serve-account.
    evaluate true
        when req-op = "H"
            call static "HAUDIT" using harbor-state
        when req-op = "L" or "N"
            call static "HLIST" using harbor-state
        when req-op = "T" or "P"
            move "U" to update-mark
            move req-id to work-id
            evaluate true
                when batch-state = "F"
                    move "BUSY" to desk-status
                    move "D" to next-op
                when req-op = "T"
                    call static "HCHARGE" using harbor-state
                when other
                    call static "HPAY" using harbor-state
            end-evaluate
        when req-op = "A" or "K"
            move "L" to next-op
    end-evaluate.
end program HARBOR.
