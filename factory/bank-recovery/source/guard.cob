identification division.
program-id. GUARDREC.
data division.
linkage section.
copy "record.cpy".
copy "reply.cpy".
procedure division using bank-record bank-reply.
    evaluate br-stage
        when "N"
            if item-part(2:39) not = all "0" or br-result not = "N"
               or br-suspense not = 0
                move "EMPT" to br-code
            end-if
        when "W" when "S" when "V"
            if br-key = 0 or br-saved not = br-key or br-amount = 0
               or br-stamp = 0 or br-stamp > br-day
               or br-ver = 0 or br-ver > br-seq
                move "LINK" to br-code
            else
                if br-stage = "W"
                    perform open-item
                else
                    perform closed-item
                end-if
            end-if
        when other move "STAG" to br-code
    end-evaluate
    if br-code = spaces perform credit-check end-if
    if br-code = spaces perform restart-check end-if
    goback.
open-item.
    evaluate true
        when br-suspense not = br-amount
            move "HOLD" to br-code
        when br-income < br-fee
            move "FEES" to br-code
        when br-token not = 0
        when br-endday not = 0
        when br-endver not = 0
        when br-result not = "N"
            move "BORD" to br-code
    end-evaluate.
closed-item.
    if br-suspense not = 0 or br-token not = br-saved
       or br-endday < br-stamp or br-endday > br-day
       or br-endver not = br-ver + 1 or br-endver > br-seq
       or br-result not = br-stage
        move "CLOS" to br-code
    end-if.
credit-check.
    evaluate br-receipt
        when "N"
            if br-ref not = 0 or br-paid not = 0
                move "ORPH" to br-code
            end-if
        when "S" when "V"
            if br-stage = "N" or br-ref not = br-saved
               or (br-receipt = "S" and
                   (br-paid not = br-amount or br-remote < br-paid))
               or (br-receipt = "V" and br-paid not = 0)
                move "ORPH" to br-code
            end-if
        when other move "ORPH" to br-code
    end-evaluate
    if br-code = spaces and (br-stage = "S" or br-stage = "V")
       and br-receipt not = br-stage
        move "PAIR" to br-code
    end-if.
restart-check.
    if br-mark = "N"
        if br-cursor not = 0 or br-seen not = 0
            move "CKPT" to br-code
        end-if
    else
        if (br-stage not = "S" and br-stage not = "V")
           or br-mark not = br-stage or br-cursor not = br-saved
           or br-seen not = br-endver
            move "CKPT" to br-code
        end-if
    end-if.
