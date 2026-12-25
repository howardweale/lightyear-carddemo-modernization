identification division.
program-id. SLINK.
*> RULE SLINK Validate booking identity, principal, date, account version and fee range.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-ref = 0 or bw-face = 0 or bw-book = 0 or bw-book > bw-day
        or bw-version = 0 or bw-version > bw-seq or bw-fee > 9999
        move "LINK" to bw-status
    end-if
    goback.
end program SLINK.
