identification division.
program-id. N20867.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-today is not numeric or cc-mrev is not numeric
      or cc-free is not numeric or cc-held is not numeric
      or cc-pool is not numeric or cc-paid is not numeric
      or cc-limit is not numeric or cc-bseq is not numeric
      or cc-bbase is not numeric
        move "MIMG" to cc-status
    else
        evaluate true
            when cc-account = "000" or cc-today = 0
                move "MIMG" to cc-status
            when cc-plan not = "A" and cc-plan not = "B" and cc-plan not = "C"
                move "MIMG" to cc-status
            when cc-gate not = "O" and cc-gate not = "D" and cc-gate not = "F"
                move "MIMG" to cc-status
            when cc-phase not = "0" and cc-phase not = "1"
                move "MIMG" to cc-status
            when cc-paid > cc-limit
                move "MIMG" to cc-status
            when cc-mrev = 0 and (cc-held not = 0 or cc-paid not = 0)
                move "MIMG" to cc-status
            when other
                call static "N65208" using cc-block
        end-evaluate
    end-if
    goback.
end program N20867.
