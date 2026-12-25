identification division.
program-id. N56820.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    if cc-irev = 0 or cc-face = 0 or cc-bond = 0 or cc-stamp = 0
        move "IIMG" to cc-status
    else
        evaluate true
            when cc-bond > cc-face or cc-iseq < cc-irev or cc-ibase < cc-irev - 1
                move "IIMG" to cc-status
            when cc-speed not = "N" and cc-speed not = "E"
                move "IIMG" to cc-status
            when cc-speed = "E" and (cc-face > 5000000 or function mod(cc-face, 5) not = 0)
                move "IIMG" to cc-status
            when cc-state = "H"
                if function mod(cc-irev, 2) not = 1 or cc-iseq = 99999
                    move "IIMG" to cc-status
                end-if
            when function mod(cc-irev, 2) not = 0
                move "IIMG" to cc-status
        end-evaluate
    end-if
    goback.
end program N56820.
