identification division.
program-id. ARELEASE.
data division.
working-storage section.
01 ws-return pic 9(7).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
release-balance.
    *> Preserve the two components before extinguishing the hold.
    move t-left(w-p) to w-num(2)
    move t-res(w-p) to w-num(3)
    compute ws-return = w-num(2) + w-num(3)
    CALL STATIC "ADRAW" USING ch-area
    if r-stat not = spaces
        goback
    end-if
    add ws-return to a-free(w-a)
        on size error
            move "ABAL" to r-stat
            goback
    end-add

    *> The kernel starts these totals once per request, including EX.
    add 1 to r-count
    add w-num(2) to r-base
    add w-num(3) to r-fees
    add ws-return to r-net
    goback.
end program ARELEASE.
