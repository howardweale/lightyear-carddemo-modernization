identification division.
program-id. BQUEUE.
data division.
working-storage section.
01 waiting-count pic 99.
01 posted-count pic 99.
01 settled-count pic 99.
01 stop-found pic x.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    move zero to waiting-count posted-count settled-count
    move "N" to stop-found
    *> The first waiting-count entries of w-idx are the queue for BBATCH.
    perform varying w-t from 1 by 1 until w-t > 40
        if t-kind(w-t) = "CA"
            CALL STATIC "BSOURCE" using ch-area
            if r-stat not = spaces
                goback
            end-if
            evaluate t-state(w-t)
                when "QU"
                    add 1 to waiting-count
                    move w-t to w-idx(waiting-count)
                    if w-t = q-slot
                        move "Y" to stop-found
                    end-if
                when "PO"
                    add 1 to posted-count settled-count
                when "RJ"
                    add 1 to settled-count
                when other
                    move "BQUE" to r-stat
                    goback
            end-evaluate
        end-if
    end-perform

    if waiting-count not = g-pend or posted-count not = g-post
        or settled-count not = b-ord
        move "BQUE" to r-stat
        goback
    end-if
    CALL STATIC "BSTAMPS" using ch-area
    if r-stat not = spaces
        goback
    end-if

    *> While stopped the checkpoint must still name the first live key.
    if b-stop not = zero
        if waiting-count = zero or b-stop > 40
            move "BCHK" to r-stat
            goback
        end-if
        if w-idx(1) not = b-stop
            move "BCHK" to r-stat
            goback
        end-if
    end-if
    if q-op = "BP"
        evaluate q-mode
            when "F"
                if stop-found not = "Y"
                    move "BSTP" to r-stat
                end-if
            when "R"
                if b-stop = zero
                    move "BCHK" to r-stat
                end-if
        end-evaluate
    end-if
    goback.
end program BQUEUE.
