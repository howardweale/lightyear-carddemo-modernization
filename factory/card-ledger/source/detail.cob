*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HVIEW.
data division.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
read-detail.
    move req-id to work-id
    if work-id = 0 move chosen-id to work-id end-if
    if work-id = 0
        move "NOID" to desk-status
        goback
    end-if
    move "I" to access-path
    if tx-state(work-id) = space
        move "MISS" to desk-status
        goback
    end-if
    call static "HLOOK" using harbor-state
    if desk-status = "GOOD"
        move "I" to access-path
        move work-id to chosen-id focus-id
        if page-no > 0 move "L" to next-op end-if
    end-if
    goback.
end program HVIEW.
