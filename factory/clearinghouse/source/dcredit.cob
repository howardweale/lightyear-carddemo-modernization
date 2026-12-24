identification division.
program-id. DCREDIT.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
pay-account.
    if q-ac < 1 or q-ac > 8 or q-mc < 1 or q-mc > 6
        or w-t < 1 or w-t > 40
        move "DLED" to r-stat
        goback
    end-if
    *> Payable already excludes this principal, including on awards.
    if m-pay(q-mc) + r-base > m-book(q-mc)
        or t-open(w-t) + t-back(w-t) + r-base > t-amt(w-t)
        or a-free(q-ac) + r-base > 9999999999
        or m-back(q-mc) + r-base > 9999999999
        or m-returns(q-mc) + r-base > 9999999999
        move "DLED" to r-stat
        move w-num(43) to r-audit
        goback
    end-if
    subtract r-base from m-book(q-mc)
    add r-base to t-back(w-t)
    add r-base to m-back(q-mc)
    add r-base to m-returns(q-mc)
    add r-base to a-free(q-ac)
    move r-base to r-net
    goback.
end program DCREDIT.
