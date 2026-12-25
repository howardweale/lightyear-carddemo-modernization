identification division.
program-id. PRATE.
*> RULE PRATE Price the rail in basis points with band and tier adjustments.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-rail
        when "D"
            move 17 to bw-rate
        when "I"
            move 63 to bw-rate
        when other
            move 0 to bw-rate
    end-evaluate
    if bw-band >= 6
        add 11 to bw-rate
    end-if
    if bw-tier = "V" and bw-rate >= 7
        subtract 7 from bw-rate
    end-if
    goback.
end program PRATE.
