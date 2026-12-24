identification division.
program-id. BDAILY.
data division.
working-storage section.
01 store-key pic 99.
01 sale-key pic 99.
01 day-returns pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    *> RC selects one merchant. DY reports the entire outgoing day.
    move zero to day-returns
    perform varying store-key from 1 by 1 until store-key > 6
        if q-op = "DY" or q-mc = store-key
            add m-items(store-key) to r-count
            add m-sales(store-key) to r-base
            add m-returns(store-key) to day-returns
        end-if
    end-perform
    compute r-net = r-base - day-returns

    *> Fees follow the posting date and the original capture allocation.
    perform varying sale-key from 1 by 1 until sale-key > 40
        if t-kind(sale-key) = "CA" and t-state(sale-key) = "PO"
            and t-end-day(sale-key) = g-day
            if q-op = "DY" or q-mc = t-mc(sale-key)
                add t-fee(sale-key) to r-fees
                if q-op = "RC" and t-day(sale-key) < g-day
                    add t-amt(sale-key) to r-audit
                end-if
            end-if
        end-if
    end-perform
    goback.
end program BDAILY.
