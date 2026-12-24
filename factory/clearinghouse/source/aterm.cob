identification division.
program-id. ATERM.
data division.
working-storage section.
01 ws-valid-days pic 99.
01 ws-extra-days pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
set-expiry.
    *> The authorization day is the first valid day.
    if q-code = 1
        compute w-idx(2) = q-day + 1
        goback
    end-if
    evaluate m-cat(w-m)
        when 1
            move 2 to ws-valid-days
        when 2
            move 3 to ws-valid-days
        when 3
            move 5 to ws-valid-days
        when 4
            move 7 to ws-valid-days
        when other
            move "AMER" to r-stat
            goback
    end-evaluate
    if q-code = 2 and m-cat(w-m) < 3
        move "AOPT" to r-stat
        goback
    end-if

    evaluate g-policy
        when 1
            move 3 to ws-extra-days
        when 2
            if ws-valid-days > 3
                move 3 to ws-valid-days
            end-if
            move 2 to ws-extra-days
        when 3
            if ws-valid-days < 4
                move 4 to ws-valid-days
            end-if
            move 5 to ws-extra-days
        when 4
            add 1 to ws-valid-days
            move 7 to ws-extra-days
        when other
            move "AARG" to r-stat
            goback
    end-evaluate
    if q-code = 2
        add ws-extra-days to ws-valid-days
    end-if
    compute w-idx(2) = q-day + ws-valid-days
    goback.
end program ATERM.
