identification division.
program-id. BROUTE.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    move "E" to r-flag
    perform check-request
    if r-stat not = spaces
        goback
    end-if

    if q-op = "RJ"
        CALL STATIC "BREASON" using ch-area
        if r-stat not = spaces
            goback
        end-if
    end-if

    *> Complete the controls even for an interrupted posting prefix.
    CALL STATIC "BQUEUE" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "BCOVER" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "BCLAIMS" using ch-area
    if r-stat not = spaces
        goback
    end-if
    CALL STATIC "BLEDGER" using ch-area
    if r-stat not = spaces
        goback
    end-if

    evaluate q-op
        when "BP"
            CALL STATIC "BBATCH" using ch-area
        when "RJ"
            CALL STATIC "BREJECT" using ch-area
        when "RC"
            CALL STATIC "BRECON" using ch-area
        when "DY"
            CALL STATIC "BCLOSE" using ch-area
    end-evaluate
    goback.

check-request.
    evaluate true
        when q-amt not = zero
            move "BARG" to r-stat
        when q-op = "BP"
            evaluate true
                when q-ac not = zero or q-mc not = zero
                when q-ref not = zero or q-code not = zero
                    move "BARG" to r-stat
                when q-mode = "F"
                    if q-slot < 1 or q-slot > 40
                        move "BSTP" to r-stat
                    end-if
                when q-slot not = zero
                    move "BARG" to r-stat
            end-evaluate
        when q-op = "RJ"
            evaluate true
                when q-slot not = zero
                    move "BARG" to r-stat
                when q-code > 3
                    move "BOPT" to r-stat
                when q-ac < 1 or q-ac > 8
                    move "BACC" to r-stat
                when other
                    if a-tier(q-ac) = zero
                        move "BACC" to r-stat
                    else
                        perform check-merchant
                    end-if
            end-evaluate
        when q-op = "RC"
            evaluate true
                when q-ac not = zero or q-slot not = zero or q-ref not = zero
                    move "BARG" to r-stat
                when q-code > 4
                    move "BOPT" to r-stat
                when other
                    perform check-merchant
            end-evaluate
        when q-op = "DY"
            if q-ac not = zero or q-mc not = zero or q-slot not = zero
                or q-ref not = zero or q-code not = zero
                move "BARG" to r-stat
            end-if
        when other
            move "BARG" to r-stat
    end-evaluate.

check-merchant.
    if q-mc < 1 or q-mc > 6
        move "BMER" to r-stat
    else
        if m-cat(q-mc) = zero
            move "BMER" to r-stat
        end-if
    end-if.
end program BROUTE.
