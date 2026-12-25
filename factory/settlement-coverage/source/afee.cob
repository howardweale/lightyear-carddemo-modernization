identification division.
program-id. AFEE.
*> RULE AFEE Reprice the sender fee with rail minimums, preferred pricing and a cap.
*> Rates are basis points, rounded up to a whole minor unit. A blank rail is standard.
data division.
working-storage section.
01 a-rate pic 99.
01 a-min pic 999.
01 a-fee pic 9(4).
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-rail
        when space
        when "A"
            move 35 to a-rate
            move 25 to a-min
        when "W"
            move 60 to a-rate
            move 150 to a-min
        when "I"
            move 90 to a-rate
            move 50 to a-min
        when other
            move "NORATE" to bw-note
            move bw-fee to bw-aux
            goback
    end-evaluate
    if bw-tier = "P"
        subtract 10 from a-rate
    end-if
    compute a-fee = function integer((bw-face * a-rate + 9999) / 10000)
    evaluate true
        when a-fee < a-min
            move a-min to a-fee
        when a-fee > 7500
            move 7500 to a-fee
    end-evaluate
    evaluate true
        when bw-fee < a-fee
            move "FEELOW" to bw-note
            compute bw-aux = a-fee - bw-fee
        when bw-fee > a-fee
            move "FEEHIGH" to bw-note
            compute bw-aux = bw-fee - a-fee
    end-evaluate
    goback.
end program AFEE.
