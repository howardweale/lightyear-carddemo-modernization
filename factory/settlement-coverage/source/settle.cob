identification division.
program-id. SETTLE.
*> RULE SETTLE Require a sound instruction, receipt and checkpoint before routing a command.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    call static "SSTAGE" using bw-block
    if bw-status = "CONT"
        call static "SRCPT" using bw-block
    end-if
    if bw-status = "CONT"
        call static "SPAIR" using bw-block
    end-if
    if bw-status = "CONT"
        call static "SMARK" using bw-block
    end-if
    if bw-status = "CONT"
        call static "SROUTE" using bw-block
    end-if
    goback.
end program SETTLE.
