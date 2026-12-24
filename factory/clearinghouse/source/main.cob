identification division.
program-id. MAIN.
data division.
working-storage section.
COPY "shared.cpy".
01 k-line pic x(4285).
01 k-before pic x(4284).
01 k-next pic 9(4).
procedure division.
run-desk.
    initialize ch-area
    accept k-line
    if k-line(1:1) = "@"
        perform restore-state
        accept k-line
    end-if
    perform until k-line(1:1) = "." or k-line(1:1) = "!" or k-line = spaces
        perform handle-request
        accept k-line
    end-perform
    if k-line(1:1) = "!"
        perform save-state
    end-if
    stop run.

save-state.
    *> Only empty transaction text can contain spaces.
    move ch-state to k-line(1:4284)
    inspect k-line(1:4284) replacing all space by "~"
    display k-line(1:4284).

restore-state.
    *> A space in the last position means ACCEPT returned a partial line.
    perform until k-line(4285:1) not = space
        move 0 to k-next
        inspect k-line tallying k-next for characters before initial space
        add 1 to k-next
        accept k-line(k-next:)
        if k-line(k-next:1) = space
            stop run
        end-if
    end-perform
    move k-line(2:4284) to ch-state
    inspect ch-state replacing all "~" by space.

handle-request.
    move k-line(1:25) to ch-req
    initialize ch-work ch-res
    move ch-state to k-before
    CALL STATIC "KCHECK" USING ch-area
    if r-flag = space
        perform select-route
    end-if
    perform finish-request
    CALL STATIC "KSUM" USING ch-area
    CALL STATIC "KPRINT" USING ch-area.

select-route.
    evaluate q-op
        when "CF" when "OA" when "OM"
            CALL STATIC "KSEED" USING ch-area
        when "QA" when "QM" when "QT"
            CALL STATIC "KQUERY" USING ch-area
        when "LD" when "WD" when "TR" when "LK"
            CALL STATIC "FROUTE" USING ch-area
        when "AU" when "CA" when "VO" when "EX"
            CALL STATIC "AROUTE" USING ch-area
        when "BP" when "RJ" when "RC" when "DY"
            CALL STATIC "BROUTE" USING ch-area
        when "RF" when "DS" when "RV" when "ST"
            CALL STATIC "DROUTE" USING ch-area
        when other
            move "KUNK" to r-stat
            move "E" to r-flag
    end-evaluate.

finish-request.
    if r-flag = "C" and q-mode = "F"
        move "U" to r-flag
        move "KUND" to r-stat
    end-if
    evaluate r-flag
        when "C" when "I"
            add 1 to g-step
        when "E"
            move k-before to ch-state
            move 0 to r-count r-base r-fees r-net
        when "S" when "U"
            move k-before to ch-state
    end-evaluate.
end program MAIN.
