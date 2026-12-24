*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HUNIT.
data division.
working-storage section.
01 before-image.
copy "books.cpy".
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
stage-changes.
    move day-files to before-image
    if req-op = "D"
        call static "HAPPLY" using harbor-state
    else
        call static "HWRITE" using harbor-state
    end-if
    if desk-status not = "GOOD" goback end-if
    if req-mode = "F" and req-id = work-id
        move before-image to day-files
        move "R" to update-mark
        move "UNDO" to desk-status
        goback
    end-if
    move "W" to update-mark
    if req-op not = "D"
        move work-id to chosen-id focus-id
        move "SAVE" to desk-status
        move "AC" to desk-cursor
        move "V" to next-op
    end-if
    goback.
end program HUNIT.
