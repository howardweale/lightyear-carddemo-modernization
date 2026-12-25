identification division.
program-id. SSTAGE.
*> RULE SSTAGE Distinguish empty, active and closed instructions and reject unknown stages.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-stage = "N"
            call static "SEMPTY" using bw-block
        when bw-stage = "H" or bw-stage = "S" or bw-stage = "V"
            call static "SLINK" using bw-block
            if bw-status = "CONT"
                if bw-stage = "H"
                    call static "SHELD" using bw-block
                else
                    call static "SCLOSED" using bw-block
                end-if
            end-if
        when other
            move "STAG" to bw-status
    end-evaluate
    goback.
end program SSTAGE.
