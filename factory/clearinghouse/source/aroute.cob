identification division.
program-id. AROUTE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
handle-request.
    *> A blank status allows the next check. Only a completed action
    *> can replace the default rejection disposition.
    move "E" to r-flag
    CALL STATIC "AINPUT" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    if q-op = "EX"
        CALL STATIC "AEXPIRE" USING ch-area
        goback
    end-if

    move q-ac to w-a
    move q-mc to w-m
    CALL STATIC "AKEYS" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    if q-op = "AU"
        CALL STATIC "AHOLD" USING ch-area
    else
        perform use-authorization
    end-if
    if r-flag = "C"
        move a-held(w-a) to r-audit
    end-if
    goback.

use-authorization.
    move q-ref to w-p
    CALL STATIC "ASOURCE" USING ch-area
    if r-stat not = spaces
        exit paragraph
    end-if
    if q-op = "CA"
        CALL STATIC "ACAPTURE" USING ch-area
    else
        CALL STATIC "ARELEASE" USING ch-area
        if r-stat = spaces
            move "AVOI" to r-stat
            move "C" to r-flag
        end-if
    end-if.
end program AROUTE.
