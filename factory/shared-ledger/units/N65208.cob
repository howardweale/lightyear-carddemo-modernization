identification division.
program-id. N65208.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-bseq = 0
            if cc-phase not = "0" or cc-bbase not = 0
                move "MIMG" to cc-status
            end-if
        when cc-bbase >= cc-mrev
            move "MIMG" to cc-status
        when cc-phase = "1"
            if cc-bseq = 99999
                move "MIMG" to cc-status
            end-if
        when cc-today < 2 or cc-bseq < 2 or cc-bbase < 1
            move "MIMG" to cc-status
        when cc-mrev = cc-bbase + 1 and cc-paid not = 0
            move "MIMG" to cc-status
    end-evaluate
    goback.
end program N65208.
