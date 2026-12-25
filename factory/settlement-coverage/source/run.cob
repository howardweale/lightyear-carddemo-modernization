identification division.
program-id. BREAKWTR.
data division.
working-storage section.
copy "bw.cpy".
01 wire-record pic x(108).
procedure division.
    perform forever
        move spaces to wire-record
        accept wire-record
        if wire-record = spaces
            exit perform
        end-if
        initialize bw-block
        move wire-record to bw-input
        move "CONT" to bw-status
        move "X" to bw-writer
        call static "PBAND" using bw-block
        call static "PRATE" using bw-block
        call static "PCAP" using bw-block
        call static "SETTLE" using bw-block
        display bw-status bw-writer bw-state
    end-perform
    move zero to return-code
    stop run.
end program BREAKWTR.
