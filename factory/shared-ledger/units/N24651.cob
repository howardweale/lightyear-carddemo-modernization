identification division.
program-id. N24651.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-phase = "1"
        move "S" to cc-prior
        move cc-today to cc-when
    else
        move "C" to cc-prior
        compute cc-when = cc-today - 1
    end-if
    if cc-op = cc-prior and cc-day = cc-when
      and cc-mwant = cc-bbase and cc-iwant = 0
      and cc-amount = 0 and cc-flag = "0"
        move "ECHO" to cc-status
    else
        move "CLSH" to cc-status
    end-if
    goback.
end program N24651.
