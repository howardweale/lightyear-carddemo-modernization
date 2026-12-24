identification division.
program-id. FROUND.
data division.
working-storage section.
01 rounding-work.
    02 whole-units pic 9(9).
    02 fraction-units pic 9(5).
    02 fee-cents pic 9(10).
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
    initialize rounding-work
    *> Raw fee in ten-thousandths of a cent, bounds in whole cents.
    if w-num(11) < 0 or w-num(12) < 0 or w-num(13) < w-num(12)
        move "FFEE" to r-stat
        goback
    end-if
    if w-num(13) > 999999
        move "FFEE" to r-stat
        goback
    end-if
    if q-op not = "TR" and q-code = 1
        perform upward-nickel
    else
        perform nearest-cent
    end-if
    compute r-fees = function min(w-num(13), function max(fee-cents, w-num(12)))
    goback.

upward-nickel.
    divide w-num(11) by 50000 giving whole-units remainder fraction-units
    if fraction-units > 0
        add 1 to whole-units
    end-if
    compute fee-cents = whole-units * 5.

nearest-cent.
    divide w-num(11) by 10000 giving whole-units remainder fraction-units
    move whole-units to fee-cents
    evaluate true
        when fraction-units > 5000
            add 1 to fee-cents
        when fraction-units = 5000
            if function mod(whole-units, 2) = 1
                add 1 to fee-cents
            end-if
    end-evaluate.
end program FROUND.
