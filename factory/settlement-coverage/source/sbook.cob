identification division.
program-id. SBOOK.
*> RULE SBOOK Debit the sender and bind the held payment to the new account sequence.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    subtract bw-total from bw-cash
    add bw-cost to bw-income
    move bw-amount to bw-held
    move bw-amount to bw-face
    move bw-cost to bw-fee
    move bw-key to bw-ref
    move bw-day to bw-book
    add 1 to bw-seq
    move bw-seq to bw-version
    move "H" to bw-stage
    move "BOOK" to bw-status
    move "D" to bw-writer
    goback.
end program SBOOK.
