identification division.
program-id. N03159.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-irev is not numeric or cc-face is not numeric
      or cc-bond is not numeric or cc-stamp is not numeric
      or cc-iseq is not numeric or cc-ibase is not numeric
        move "IIMG" to cc-status
    else
        evaluate true
            when cc-owner = "000"
                move "IIMG" to cc-status
            when cc-state = "U"
                if cc-irev not = 0 or cc-face not = 0 or cc-bond not = 0
                  or cc-speed not = "0" or cc-stamp not = 0
                  or cc-iseq not = 0 or cc-ibase not = 0
                    move "IIMG" to cc-status
                end-if
            when cc-ref = "0000"
                move "IIMG" to cc-status
            when cc-state = "H" or cc-state = "P" or cc-state = "V"
                call static "N56820" using cc-block
            when other
                move "IIMG" to cc-status
        end-evaluate
    end-if
    goback.
end program N03159.
