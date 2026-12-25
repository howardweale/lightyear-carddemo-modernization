identification division.
program-id. N94785.
data division.
linkage section.
copy "cc.cpy".
procedure division using cc-block.
    evaluate true
        when cc-day is not numeric or cc-ticket is not numeric
          or cc-mwant is not numeric or cc-iwant is not numeric
          or cc-amount is not numeric
            move "FORM" to cc-status
        when cc-mid = "000"
          or (cc-fault not = "0" and cc-fault not = "1" and cc-fault not = "2")
            move "FORM" to cc-status
        when cc-op not = "R" and cc-op not = "P" and cc-op not = "V"
         and cc-op not = "I" and cc-op not = "S" and cc-op not = "C"
            move "OPER" to cc-status
        when other
            call static "N20867" using cc-block
    end-evaluate
    if cc-status = "0000"
        call static "N03159" using cc-block
    end-if
    if cc-status = "0000"
        call static "N37096" using cc-block
    end-if
    goback.
end program N94785.
