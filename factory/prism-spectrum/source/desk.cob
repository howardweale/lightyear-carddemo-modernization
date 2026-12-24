identification division.
program-id. DESKMAIN.
data division.
working-storage section.
copy "deskrec.cpy".
01 terminal-line pic x(11).
01 selected-key pic 99 value zero.
01 undo-key pic 99 value zero.
01 undo-units pic 999 value zero.
01 undo-charge pic 9(8) value zero.
01 total-charge pic 9(10) value zero.
procedure division.
read-screen.
    perform forever
        accept terminal-line
        if terminal-line(1:1) = "." or terminal-line = spaces
            stop run
        end-if
        initialize desk-record
        move terminal-line to d-command
        move "OK" to d-status
        perform dispatch-screen
        perform paint-screen
    end-perform.
dispatch-screen.
    evaluate d-action
        when "S"
            move "S" to d-op
            call static "STOCKDB" using desk-record
        when "C"
            move zero to selected-key
            move "CL" to d-status
        when "U" perform reverse-booking
        when "Q" when "B" when "I"
            perform find-depot
            if d-status = "OK" and d-action not = "I"
                perform offer-freight
            end-if
        when other move "AC" to d-status
    end-evaluate.
find-depot.
    if d-key = zero move selected-key to d-key end-if
    if d-key = zero
        move "NS" to d-status
    else
        move "R" to d-op
        call static "STOCKDB" using desk-record
        if d-status = "OK" move d-key to selected-key end-if
    end-if.
offer-freight.
    call static "TARIFF" using desk-record
    if d-status = "OK" and d-action = "B"
        subtract d-units from d-stock
        move "W" to d-op
        call static "STOCKDB" using desk-record
        move d-key to undo-key
        move d-units to undo-units
        move d-charge to undo-charge
        add d-charge to total-charge
    end-if.
reverse-booking.
    if undo-key = zero
        move "NU" to d-status
    else
        move undo-key to d-key
        move "R" to d-op
        call static "STOCKDB" using desk-record
        add undo-units to d-stock
        move "W" to d-op
        call static "STOCKDB" using desk-record
        move undo-charge to d-charge
        subtract undo-charge from total-charge
        move zero to undo-key
        move "RV" to d-status
    end-if.
paint-screen.
    display d-status "|" selected-key "|" d-stock "|"
            d-charge "|" total-charge "|" undo-key "|"
            d-read "|" d-write.
