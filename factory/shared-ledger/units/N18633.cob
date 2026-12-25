identification division.
program-id. N18633.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-day is not numeric
        or cc-ticket is not numeric
        or cc-mwant is not numeric
        or cc-iwant is not numeric
        or cc-amount is not numeric
        or cc-today is not numeric
        or cc-mrev is not numeric
        or cc-free is not numeric
        or cc-held is not numeric
        or cc-pool is not numeric
        or cc-paid is not numeric
        or cc-limit is not numeric
        or cc-bseq is not numeric
        or cc-bbase is not numeric
        or cc-irev is not numeric
        or cc-face is not numeric
        or cc-bond is not numeric
        or cc-stamp is not numeric
        or cc-iseq is not numeric
        or cc-ibase is not numeric
        or cc-room is not numeric
        or cc-basis is not numeric
        or cc-rate is not numeric
        or cc-portion is not numeric
        move "NUMB" to cc-status
    end-if
    if cc-status = "0000"
        call static "N74691" using cc-block
    end-if
    if cc-status = "0000"
        call static "N06715" using cc-block
    end-if
    if cc-status = "0000"
        call static "N71436" using cc-block
    end-if
    if cc-status = "0000"
        call static "N42713" using cc-block
    end-if
    goback.
end program N18633.
