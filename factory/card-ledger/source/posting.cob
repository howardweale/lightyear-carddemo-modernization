*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HPOST.
data division.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
run-posting.
    move "Q" to access-path
    evaluate true
        when req-mode = "R"
            if batch-state not = "F"
                move "IDLE" to desk-status
                goback
            end-if
            move 0 to stopped-id
        when batch-state = "F"
            move "BUSY" to desk-status
            goback
        when other
            perform begin-pass
            if desk-status not = "GOOD" goback end-if
    end-evaluate
    perform until queue-head = 0 or desk-status = "UNDO"
        perform post-head
    end-perform
    if desk-status = "UNDO"
        move "F" to batch-state
        move work-id to stopped-id
        move "STOP" to desk-status
    else
        move "C" to batch-state
        move "H" to next-op
        if reject-count = 0
            move "DONE" to desk-status
        else
            move "WARN" to desk-status
        end-if
    end-if
    goback.

begin-pass.
    if req-mode = "F"
        if req-id = 0
            move "NOID" to desk-status
            exit paragraph
        end-if
        if tx-state(req-id) not = "Q"
            move "MISS" to desk-status
            exit paragraph
        end-if
    end-if
    if queue-depth = 0
        move "EMPT" to desk-status
        exit paragraph
    end-if
    add 1 to batch-no
    move 0 to checkpoint-id stopped-id good-count reject-count.

post-head.
    move queue-head to work-id focus-id
    move owner-account(tx-card(work-id)) to focus-account
    call static "HUNIT" using harbor-state
    if desk-status = "GOOD"
        move work-id to checkpoint-id
        if tx-state(work-id) = "P"
            add 1 to good-count
        else
            add 1 to reject-count
        end-if
    end-if.
end program HPOST.
