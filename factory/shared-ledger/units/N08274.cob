identification division.
program-id. N08274.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    move cc-mrev to cc-ibase
    move cc-ticket to cc-iseq
    move cc-today to cc-stamp
    add 1 to cc-irev
    add 1 to cc-mrev
    evaluate cc-op
        when "R"
            call static "N61638" using cc-block
        when "P"
            call static "N47836" using cc-block
        when "V"
            call static "N58043" using cc-block
    end-evaluate
    goback.
end program N08274.
