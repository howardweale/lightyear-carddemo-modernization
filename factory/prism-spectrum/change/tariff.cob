identification division.
program-id. TARIFF.
data division.
working-storage section.
01 gross-cents pic 9(8).
01 adjustment pic 9(8).
linkage section.
copy "deskrec.cpy".
procedure division using desk-record.
validate-request.
    evaluate true
        when d-units = zero move "ZQ" to d-status
        when d-units > d-stock move "LS" to d-status
        when d-class = "X" move "SC" to d-status
        when other perform price-request
    end-evaluate
    goback.
price-request.
    compute gross-cents = d-price * d-units
    move gross-cents to d-charge
    evaluate d-class
        when "G"
            if d-units >= 6
                compute adjustment rounded = gross-cents * 125 / 1000
                subtract adjustment from d-charge
            end-if
        when "P"
            compute adjustment = gross-cents * 25 / 1000
            if adjustment < 35 move 35 to adjustment end-if
            add adjustment to d-charge
            if d-units <= 10 add 23 to d-charge end-if
    end-evaluate.
