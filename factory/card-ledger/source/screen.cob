*> Changed for Harbor. Adapted from AWS CardDemo for an in-memory desk.
*> Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
*> Licensed under the Apache License, Version 2.0.
identification division.
program-id. HMAP.
data division.
linkage section.
copy "harbor.cpy".
procedure division using harbor-state.
prepare-map.
    move "GOOD" to desk-status
    move "--" to desk-cursor
    move "PPPP" to desk-mask
    move "-" to access-path update-mark
    move req-op to next-op
    evaluate req-op
        when "S"
            move "LOAD" to desk-map
            move "A" to next-op
        when "A" when "H" when "Z"
            evaluate req-op
                when "A" move "ACCT" to desk-map
                when "H" move "REPT" to desk-map
                when "Z" move "BOOK" to desk-map
            end-evaluate
            move "AC" to desk-cursor
            move "EPPP" to desk-mask
        when "K"
            move "CARD" to desk-map
            move "CD" to desk-cursor
            move "PEPP" to desk-mask
        when "T"
            move "SALE" to desk-map
            move "AC" to desk-cursor
            move "EEEE" to desk-mask
        when "P"
            move "BILL" to desk-map
            move "AC" to desk-cursor
            move "EPEE" to desk-mask
        when "L" when "N" perform list-map
        when "V"
            move "ITEM" to desk-map
            move "ID" to desk-cursor
            move "PPEP" to desk-mask
        when "D"
            move "POST" to desk-map
            move "ID" to desk-cursor
            move "PPEP" to desk-mask
        when other
            move "HOME" to desk-map
            move "A" to next-op
    end-evaluate
    evaluate req-key
        when "C"
            move "CLER" to desk-status
            move 0 to chosen-id
            initialize browse-area
            move "N" to more-rows
        when "P"
            perform leave-map
    end-evaluate
    goback.

list-map.
    move "LIST" to desk-map
    move "ID" to desk-cursor
    move "EPEP" to desk-mask
    move "L" to next-op.

leave-map.
    move "BACK" to desk-status
    if req-op = "V" and page-no > 0
        perform list-map
        move chosen-account to focus-account
        move first-id to focus-id chosen-id
        move "B" to access-path
        if more-rows = "Y" move "N" to next-op end-if
    else
        initialize carried-area
        move "N" to more-rows
        move "HOME" to desk-map
        move "--" to desk-cursor
        move "PPPP" to desk-mask
        move "A" to next-op
    end-if.
end program HMAP.
