identification division.
program-id. FROUTE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    move "E" to r-flag
    move spaces to r-stat
    CALL STATIC "FARGS" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "FACCESS" using ch-area
    if r-stat not = spaces
        goback
    end-if
    if q-op = "LK"
        perform set-restriction
        goback
    end-if

    move q-ac to w-a
    CALL STATIC "FLEDGER" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "FLIMIT" using ch-area
    if r-stat not = spaces
        goback
    end-if
    if q-op = "TR"
        move q-code to w-a
        CALL STATIC "FLEDGER" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-if
    if q-op = "LD" or q-op = "TR"
        CALL STATIC "FINFLOW" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-if
    if q-op = "TR"
        CALL STATIC "FPAIR" using ch-area
        if r-stat not = spaces
            goback
        end-if
        CALL STATIC "FREVERSE" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-if

    evaluate q-op
        when "LD"
            CALL STATIC "FLDFEE" using ch-area
        when "WD"
            CALL STATIC "FWDFEE" using ch-area
        when "TR"
            CALL STATIC "FTRFEE" using ch-area
    end-evaluate
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "FROUND" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "FFUNDS" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "FBOOK" using ch-area
    goback.

set-restriction.
    if q-ac < 1 or q-ac > 8
        move "FACC" to r-stat
        exit paragraph
    end-if
    move a-ops(q-ac) to r-audit
    if a-lock(q-ac) = q-code
        move "FSAM" to r-stat
        move "S" to r-flag
    else
        move q-code to a-lock(q-ac)
        move 1 to r-count
        move "FLCK" to r-stat
        move "C" to r-flag
    end-if.
end program FROUTE.
