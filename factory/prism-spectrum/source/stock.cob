identification division.
program-id. STOCKDB.
data division.
working-storage section.
01 depot-table.
    02 depot-row occurs 99 times.
        03 has-depot pic x value "N".
        03 qty-left pic 999 value zero.
        03 unit-rate pic 9(4) value zero.
linkage section.
copy "deskrec.cpy".
procedure division using desk-record.
operate-stock.
    evaluate d-op
        when "S"
            move "Y" to has-depot(d-key)
            move d-price to unit-rate(d-key)
            move d-units to d-stock
            perform persist-stock
        when "R"
            move d-key to d-read
            if has-depot(d-key) = "Y"
                move qty-left(d-key) to d-stock
                move unit-rate(d-key) to d-price
            else
                move "NF" to d-status
            end-if
        when "W" perform persist-stock
    end-evaluate
    goback.
persist-stock.
    move d-stock to qty-left(d-key)
    move d-key to d-write.
