identification division.
program-id. CCMAIN.
data division.
working-storage section.
copy "cc.cpy".
01 cc-frame pic x(168).
procedure division.
    perform forever
        move spaces to cc-frame
        accept cc-frame
        if cc-frame = spaces
            exit perform
        end-if
        move cc-frame(2:139) to cc-input
        move cc-frame(141:28) to cc-aux
        move all "0" to cc-work
        evaluate cc-frame(1:1)
            when "O"
                call static "N46183" using cc-block
            when "B"
                call static "N82517" using cc-block
            when other
                move 2 to return-code
                stop run
        end-evaluate
        display cc-status cc-writer cc-merchant cc-item
    end-perform
    move 0 to return-code
    stop run.
end program CCMAIN.
