identification division.
program-id. AJUST.
*> RULE AJUST Select the remittance and report its first actionable finding.
*>
*> C screens a chargeback and R reviews a response. Other operations audit
*> a statement. Only a statement may omit its key, preferring the live item.
*> The cursor identifies the retained receipt, which can outlive its item.
*>
*> Stop at the first finding. Ownership and posting controls take precedence
*> over disputes. Ordinary reviews then check the statement, proof, tariff
*> and service time. A clean report carries the remaining principal.
*> Exceptions carry the affected amount, days for timing, or a lookup key
*> for identification failures. Dispute decisions carry the amount at issue.
data division.
working-storage section.
01 a-live pic 9.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    move spaces to bw-note
    move 0 to bw-aux
    move 0 to a-live
    evaluate true
        when (bw-op = "C" or bw-op = "R") and bw-key = 0
            move "NEEDKEY" to bw-note
        when bw-ref > 0 and (bw-key = 0 or bw-key = bw-ref)
            move 1 to a-live
            call static "ACURRENT" using bw-block
        when bw-key = 0 and (bw-stage not = space or bw-face > 0 or bw-held > 0)
        when bw-key = 0 and (bw-book > 0 or bw-fee > 0 or bw-proof > 0)
        when bw-key = 0 and (bw-closed > 0 or bw-result not = space)
            move "NOREF" to bw-note
            if bw-held > 0
                move bw-held to bw-aux
            else
                move bw-face to bw-aux
            end-if
        when bw-cursor > 0 and (bw-key = 0 or bw-key = bw-cursor)
            call static "AARCH" using bw-block
        when bw-key > 0
            move "NOMATCH" to bw-note
            move bw-key to bw-aux
        when bw-receipt not = space or bw-paid > 0 or bw-credit > 0 or bw-mark not = space
            move "NOCURSOR" to bw-note
            if bw-credit > bw-paid
                move bw-credit to bw-aux
            else
                move bw-paid to bw-aux
            end-if
        when other
            move "EMPTY" to bw-note
    end-evaluate
    if bw-note not = spaces
        goback
    end-if
    if bw-op = "C" or bw-op = "R"
        call static "ADISPUT" using bw-block
        goback
    end-if
    call static "ASTMT" using bw-block
    if bw-note = spaces and a-live = 1 and bw-stage = "S"
        call static "APROOF" using bw-block
    end-if
    if bw-note = spaces and a-live = 1 and bw-stage not = "V"
        call static "AFEE" using bw-block
        if bw-note = spaces
            call static "AAGING" using bw-block
        end-if
    end-if
    if bw-note = spaces
        evaluate true
            when a-live = 0
                move "ARCHOK" to bw-note
            when bw-stage = "H"
                move "HELDOK" to bw-note
            when bw-stage = "V"
                move "VOIDOK" to bw-note
            when other
                move "PAIDOK" to bw-note
        end-evaluate
    end-if
    goback.
end program AJUST.
