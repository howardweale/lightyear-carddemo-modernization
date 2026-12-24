identification division.
program-id. DTERMS.
data division.
working-storage section.
01 days-allowed pic 999.
01 elapsed-days pic 999.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-time.
    if q-mc < 1 or q-mc > 6 or w-t < 1 or w-t > 40
        move "DLED" to r-stat
        goback
    end-if
    if q-op = "RV"
        if q-ref < 1 or q-ref > 40
            move "DREF" to r-stat
            goback
        end-if
        if q-code = 2
            perform check-response
        end-if
        goback
    end-if

    *> Filing rights begin at posting under the capture's terms.
    compute elapsed-days = g-day - t-end-day(w-t)
    evaluate t-policy(w-t)
        when 1
            move 14 to days-allowed
        when 2
            move 21 to days-allowed
        when 3
            move 30 to days-allowed
        when 4
            move 45 to days-allowed
        when other
            move "DLED" to r-stat
            goback
    end-evaluate
    evaluate m-cat(q-mc)
        when 3
            add 7 to days-allowed
        when 4
            subtract 7 from days-allowed
    end-evaluate
    if q-op = "DS"
        add 14 to days-allowed
    end-if
    evaluate q-code
        when 1
            if q-op = "RF"
                move 1 to days-allowed
            else
                move 7 to days-allowed
            end-if
        when 2
            add 14 to days-allowed
    end-evaluate
    if elapsed-days > days-allowed
        move "DTIM" to r-stat
    end-if
    goback.

check-response.
    *> The response deadline is fixed when the dispute is opened.
    compute elapsed-days = g-day - t-day(q-ref)
    evaluate t-policy(q-ref)
        when 1
            move 5 to days-allowed
        when 2
            move 7 to days-allowed
        when 3
        when 4
            move 14 to days-allowed
        when other
            move "DLED" to r-stat
            exit paragraph
    end-evaluate
    if m-cat(q-mc) = 3
        add 3 to days-allowed
    end-if
    if elapsed-days > days-allowed
        move "DLAT" to r-stat
    end-if.
end program DTERMS.
