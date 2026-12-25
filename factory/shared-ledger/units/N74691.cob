identification division.
program-id. N74691.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-mid = spaces
            or cc-mid not = cc-account
            or cc-mid not = cc-owner
            or cc-key = spaces
            or cc-key not = cc-ref
            move "KEYS" to cc-status
        when cc-ticket = 0
            move "TICK" to cc-status
        when cc-ticket = cc-bseq and cc-mwant = cc-bbase
            move "REPL" to cc-status
        when cc-ticket = cc-iseq and cc-mwant = cc-ibase
            move "REPL" to cc-status
        when cc-ticket <= cc-bseq or cc-ticket <= cc-iseq
            move "OLDT" to cc-status
        when cc-mwant not = cc-mrev or cc-iwant not = cc-irev
            move "VERS" to cc-status
    end-evaluate
    goback.
end program N74691.
