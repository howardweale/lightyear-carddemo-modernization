identification division.
program-id. SBASEFEE.
*> RULE SBASEFEE Round the basis point charge half up and enforce the rail minimum.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    compute bw-cost = function integer((bw-amount * bw-rate + 5000) / 10000)
    evaluate true
        when bw-rail = "D" and bw-cost < 7
            move 7 to bw-cost
        when bw-rail = "I" and bw-cost < 39
            move 39 to bw-cost
    end-evaluate
    goback.
end program SBASEFEE.
