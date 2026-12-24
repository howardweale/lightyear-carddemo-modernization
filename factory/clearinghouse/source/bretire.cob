identification division.
program-id. BRETIRE.
data division.
working-storage section.
01 store-key pic 99.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    if w-t < 1 or w-t > 40
        move "BQUE" to r-stat
        goback
    end-if
    move t-mc(w-t) to store-key
    if store-key < 1 or store-key > 6
        move "BMER" to r-stat
        goback
    end-if
    if t-kind(w-t) not = "CA" or t-state(w-t) not = "QU"
        or g-pend = zero or b-ord >= 40 or m-pend(store-key) < t-amt(w-t)
        move "BQUE" to r-stat
        goback
    end-if

    subtract t-amt(w-t) from m-pend(store-key)
    subtract 1 from g-pend
    add 1 to b-ord
    move b-ord to t-ord(w-t)
    move q-day to t-end-day(w-t)
    move q-ser to t-end-ser(w-t)
    move q-code to t-end-code(w-t)
    compute t-end-step(w-t) = g-step + 1

    add 1 to r-count
    add t-amt(w-t) to r-base
    add t-fee(w-t) to r-fees
    if q-op = "RJ"
        move "RJ" to t-state(w-t)
        move m-pend(store-key) to r-audit
    else
        perform recognize-sale
    end-if
    goback.

recognize-sale.
    *> The fee was collected from the wallet at capture.
    move "PO" to t-state(w-t)
    add 1 to g-post m-items(store-key)
    add t-amt(w-t) to m-gross(store-key) m-book(store-key)
        m-pay(store-key) m-sales(store-key) r-net
    if t-day(w-t) < g-day
        add t-amt(w-t) to r-audit
    end-if.
end program BRETIRE.
