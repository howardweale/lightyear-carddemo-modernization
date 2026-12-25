identification division.
program-id. SREFUND.
*> RULE SREFUND Restore principal and fee to cash and reverse the original fee income.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    compute bw-cash = bw-cash + bw-face + bw-fee
    subtract bw-fee from bw-income
    goback.
end program SREFUND.
