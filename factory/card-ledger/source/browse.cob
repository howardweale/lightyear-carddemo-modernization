*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HLIST.
data division.
working-storage section.
01 scan-id pic 999.
01 row-tally pic 9.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
start-browse.
    move "B" to access-path
    evaluate true
        when req-op = "L"
            initialize browse-area
            move req-id to scan-id
            if scan-id = 0 move 1 to scan-id end-if
        when page-no = 0
            move "NONE" to desk-status
            goback
        when more-rows = "N"
            move "BTTM" to desk-status
            move first-id to focus-id
            goback
        when other
            compute scan-id = last-id + 1
    end-evaluate
    move 0 to row-tally first-id last-id
    move "N" to more-rows
    perform until scan-id > 99 or more-rows = "Y"
        if tx-card(scan-id) = chosen-card
            perform take-row
        end-if
        add 1 to scan-id
    end-perform
    move first-id to chosen-id focus-id
    if row-tally = 0
        move "EMPT" to desk-status
    else
        move "PAGE" to desk-status
        add 1 to page-no
        if more-rows = "Y"
            move "N" to next-op
        else
            move "V" to next-op
        end-if
    end-if
    goback.

take-row.
    if row-tally = 2
        move "Y" to more-rows
    else
        if row-tally = 0 move scan-id to first-id end-if
        move scan-id to last-id
        add 1 to row-tally
    end-if.
end program HLIST.
