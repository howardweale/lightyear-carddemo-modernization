identification division.
program-id. SADJUST.
*> RULE SADJUST Apply the volume discount and weekly surcharge before totaling the debit.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-tier = "G" and bw-amount >= 100000
        subtract 3 from bw-cost
    end-if
    if bw-rail = "I" and function mod(bw-day, 7) = 0
        add 13 to bw-cost
    end-if
    compute bw-total = bw-amount + bw-cost
    goback.
end program SADJUST.
