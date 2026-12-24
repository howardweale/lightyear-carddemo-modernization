identification division.
program-id. KCHECK.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
check-request.
    evaluate true
        when g-policy = 0 and q-op not = "CF"
            move "KREQ" to r-stat
        when q-op = "DY" and q-day <= g-day
            move "KDAY" to r-stat
        when g-policy not = 0 and q-op not = "DY" and q-day not = g-day
            move "KDAY" to r-stat
        when q-mode = "R" and q-op not = "BP"
            move "KMOD" to r-stat
        when q-mode = "R" and b-stop = 0
            move "KNOR" to r-stat
        when b-stop not = 0 and q-mode not = "R"
            evaluate q-op
                when "QA" when "QM" when "QT" when "RC" when "ST"
                    continue
                when other
                    move "KBSY" to r-stat
            end-evaluate
    end-evaluate
    if r-stat not = spaces
        move "E" to r-flag
    end-if
    goback.
end program KCHECK.
