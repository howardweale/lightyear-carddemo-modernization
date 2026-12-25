identification division.
program-id. ADISPUT.
*> RULE ADISPUT Admit a dispute only against available principal in the right case state.
*> The command supplies the contested amount. O denotes an open case, D a denial,
*> P a partial recovery and F a full recovery. Only one case can be open at a time.
data division.
working-storage section.
01 a-left pic 9(6).
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    if bw-key = bw-ref and bw-stage = "H"
        move "NOTPAID" to bw-note
        move bw-held to bw-aux
        goback
    end-if
    compute a-left = bw-paid - bw-credit
    evaluate true
        when bw-receipt = "V"
            move "ONVOID" to bw-note
            move bw-key to bw-aux
        when a-left = 0
            move "REFUNDED" to bw-note
            move bw-credit to bw-aux
        when bw-op = "C" and bw-mark = "O"
            move "CASEOPEN" to bw-note
            move bw-key to bw-aux
        when bw-op = "R" and bw-mark not = "O"
            move "NOCASE" to bw-note
            move bw-key to bw-aux
        when bw-amount = 0
            move "NOCLAIM" to bw-note
            move a-left to bw-aux
        when bw-amount > a-left
            move "OVERCLM" to bw-note
            compute bw-aux = bw-amount - a-left
        when not (bw-fault = "D" or bw-fault = "U" or bw-fault = "N" or bw-fault = "M")
            move "NOREASON" to bw-note
            move bw-amount to bw-aux
        when bw-op = "C"
            call static "AWINDOW" using bw-block
            if bw-note = spaces
                call static "ACLAIM" using bw-block
            end-if
        when other
            call static "ARESP" using bw-block
    end-evaluate
    goback.
end program ADISPUT.
