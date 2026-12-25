identification division.
program-id. PCAP.
*> RULE PCAP Reduce the tier limit for account age before applying the risk reduction.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate bw-tier
        when "S"
            move 120000 to bw-limit
        when "G"
            move 450000 to bw-limit
        when "V"
            move 800000 to bw-limit
        when other
            move 0 to bw-limit
    end-evaluate
    if bw-age < 30
        compute bw-limit = bw-limit / 2
    end-if
    if bw-band >= 6 and bw-limit >= 3000
        subtract 3000 from bw-limit
    end-if
    goback.
end program PCAP.
