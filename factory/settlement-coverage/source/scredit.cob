identification division.
program-id. SCREDIT.
*> RULE SCREDIT Credit the booked principal and record the successful receipt.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    move "S" to bw-receipt
    move bw-face to bw-paid
    add bw-face to bw-credit
    move "PAID" to bw-status
    move "O" to bw-writer
    goback.
end program SCREDIT.
