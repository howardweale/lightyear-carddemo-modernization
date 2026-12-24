identification division.
program-id. KPRINT.
data division.
local-storage section.
01 p-fields.
    02 p-ac pic 99.
    02 p-tier pic 99.
    02 p-lock pic 99.
    02 p-free pic 9(10).
    02 p-held pic 9(10).
    02 p-spend pic 9(10).
    02 p-mc pic 99.
    02 p-cat pic 99.
    02 p-book pic 9(10).
    02 p-pay pic 9(10).
    02 p-pend pic 9(10).
    02 p-slot pic 99.
    02 p-kind pic xx.
    02 p-state pic xx.
    02 p-ref pic 99.
    02 p-amt pic 9(6).
    02 p-fee pic 9(6).
    02 p-left pic 9(6).
    02 p-res pic 9(6).
    02 p-back pic 9(6).
    02 p-open pic 9(6).
    02 p-exp pic 999.
    02 p-end-day pic 999.
    02 p-ord pic 99.
    02 p-base.
        03 p-base-sign pic x.
        03 p-base-digits pic 9(11).
    02 p-fees.
        03 p-fees-sign pic x.
        03 p-fees-digits pic 9(11).
    02 p-net.
        03 p-net-sign pic x.
        03 p-net-digits pic 9(11).
    02 p-summary pic 9(9).
    02 p-line pic x(249).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
print-response.
    initialize p-fields
    move "00" to p-kind p-state
    move q-ac to p-ac
    move q-mc to p-mc
    move q-slot to p-slot
    if p-slot = 0
        move q-ref to p-slot
    end-if
    if p-slot >= 1 and p-slot <= 40
        if t-kind(p-slot) not = spaces
            perform select-record
        end-if
    end-if
    if p-ac >= 1 and p-ac <= 8
        if a-tier(p-ac) not = 0
            move a-tier(p-ac) to p-tier
            move a-lock(p-ac) to p-lock
            move a-free(p-ac) to p-free
            move a-held(p-ac) to p-held
            move a-spend(p-ac) to p-spend
        end-if
    end-if
    if p-mc >= 1 and p-mc <= 6
        if m-cat(p-mc) not = 0
            move m-cat(p-mc) to p-cat
            move m-book(p-mc) to p-book
            move m-pay(p-mc) to p-pay
            move m-pend(p-mc) to p-pend
        end-if
    end-if
    perform format-amounts
    move w-num(1) to p-summary
    perform write-response
    goback.

select-record.
    if p-ac = 0
        move t-ac(p-slot) to p-ac
    end-if
    if p-mc = 0
        move t-mc(p-slot) to p-mc
    end-if
    move t-kind(p-slot) to p-kind
    move t-state(p-slot) to p-state
    move t-ref(p-slot) to p-ref
    move t-amt(p-slot) to p-amt
    move t-fee(p-slot) to p-fee
    move t-left(p-slot) to p-left
    move t-res(p-slot) to p-res
    move t-back(p-slot) to p-back
    move t-open(p-slot) to p-open
    move t-exp(p-slot) to p-exp
    move t-end-day(p-slot) to p-end-day
    move t-ord(p-slot) to p-ord.

format-amounts.
    move "+" to p-base-sign p-fees-sign p-net-sign
    if r-base < 0
        move "-" to p-base-sign
    end-if
    if r-fees < 0
        move "-" to p-fees-sign
    end-if
    if r-net < 0
        move "-" to p-net-sign
    end-if
    move r-base to p-base-digits
    move r-fees to p-fees-digits
    move r-net to p-net-digits.

write-response.
    string
        r-stat "|" q-op "|" q-ser "|" r-flag "|" g-policy "|" g-day "|" g-limit "|"
        p-ac "|" p-tier "|" p-lock "|" p-free "|" p-held "|" p-spend "|"
        p-mc "|" p-cat "|" p-book "|" p-pay "|" p-pend "|"
        p-slot "|" p-kind "|" p-state "|" p-ref "|" p-amt "|" p-fee "|"
        p-left "|" p-res "|" p-back "|" p-open "|" p-exp "|" p-end-day "|" p-ord "|"
        b-stop "|" g-pend "|" g-post "|" r-count "|"
        p-base "|" p-fees "|" p-net "|" r-audit "|" g-step "|" p-summary
        delimited by size into p-line
    end-string
    display p-line.
end program KPRINT.
