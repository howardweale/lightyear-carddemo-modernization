identification division.
program-id. MERIDIAN.
data division.
working-storage section.
copy "record.cpy".
copy "reply.cpy".
01 inbound-line pic x(158).
procedure division.
    perform until 1 = 2
        move spaces to inbound-line
        accept inbound-line
        if inbound-line = spaces
            stop run
        end-if
        if inbound-line(158:1) not = space or
           inbound-line(157:1) = space
            move 12 to return-code
            stop run
        end-if
        move inbound-line(1:157) to bank-record
        move "    X" to bank-reply
        call static "GUARDREC" using bank-record bank-reply
        if br-code = spaces
            evaluate br-op
                when "Q" move "INQR" to br-code
                when "P"
                    call static "POSTWIRE" using bank-record bank-reply
                when "R"
                    call static "RESUMEP" using bank-record bank-reply
                when other move "OPER" to br-code
            end-evaluate
        end-if
        display bank-reply mutable-part
    end-perform.
