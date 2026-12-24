identification division.
program-id. DROUTE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
dispatch-request.
    move "E" to r-flag
    move spaces to r-stat
    CALL STATIC "DARGS" using ch-area
    if r-stat not = spaces
        goback
    end-if
    if q-op not = "ST"
        CALL STATIC "DSOURCE" using ch-area
        if r-stat = spaces
            CALL STATIC "DALLOC" using ch-area
        end-if
    end-if
    if r-stat = spaces
        CALL STATIC "DACCT" using ch-area
    end-if
    if r-stat not = spaces
        goback
    end-if
    if q-op = "ST"
        CALL STATIC "DORDER" using ch-area
        if r-stat = spaces
            CALL STATIC "DSTMT" using ch-area
        end-if
        goback
    end-if

    CALL STATIC "DMERCH" using ch-area
    if r-stat = spaces
        CALL STATIC "DCLAIMS" using ch-area
    end-if
    if r-stat = spaces
        CALL STATIC "DTERMS" using ch-area
    end-if
    if r-stat not = spaces
        goback
    end-if

    if q-op = "RV"
        CALL STATIC "DCLOSE" using ch-area
    else
        CALL STATIC "DRESERV" using ch-area
        if r-stat = spaces
            CALL STATIC "DINSERT" using ch-area
        end-if
    end-if
    goback.
end program DROUTE.
