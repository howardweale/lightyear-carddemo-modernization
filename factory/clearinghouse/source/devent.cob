identification division.
program-id. DEVENT.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
price-event.
    if w-t < 1 or w-t > 40
        move "DLED" to r-stat
        goback
    end-if
    *> Principal is signed cash flow. A positive fee consumes cash.
    move 0 to w-num(41) w-num(42)
    if w-tag(1) = "CREATE"
        perform opening-entry
    else
        perform closing-entry
    end-if
    goback.

opening-entry.
    evaluate t-kind(w-t)
        when "LD"
            move t-amt(w-t) to w-num(41)
            move t-fee(w-t) to w-num(42)
        when "WD"
        when "AU"
            subtract t-amt(w-t) from w-num(41)
            move t-fee(w-t) to w-num(42)
        when "TR"
            if t-ac(w-t) = q-ac
                subtract t-amt(w-t) from w-num(41)
                move t-fee(w-t) to w-num(42)
            else
                move t-amt(w-t) to w-num(41)
            end-if
        when "RF"
            move t-amt(w-t) to w-num(41)
        when "CA"
        when "DS"
            continue
        when other
            move "DLED" to r-stat
    end-evaluate.

closing-entry.
    evaluate t-kind(w-t) also t-state(w-t)
        when "AU" also "VO"
        when "AU" also "EX"
            move w-t to w-p
            CALL STATIC "DALLOC" using ch-area
            if r-stat = spaces
                compute w-num(42) = 0 - w-num(42)
            end-if
        when "CA" also "RJ"
            move t-amt(w-t) to w-num(41)
            subtract t-fee(w-t) from w-num(42)
        when "DS" also "AC"
            move t-amt(w-t) to w-num(41)
        when "AU" also "CL"
        when "CA" also "PO"
        when "DS" also "MC"
            continue
        when other
            move "DLED" to r-stat
    end-evaluate.
end program DEVENT.
