identification division.
program-id. PBAND.
*> RULE PBAND Group risk by tens and raise the band for young accounts.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    compute bw-band = function integer(bw-risk / 10)
    if bw-age < 30
        add 2 to bw-band
    end-if
    goback.
end program PBAND.
