identification division.
program-id. APROOF.
*> RULE APROOF Prioritize missing delivery evidence by remaining exposure and case risk.
*> A proof needs both its record revision and its posting sequence for retrieval.
data division.
linkage section.
copy "bw.cpy".
procedure division using bw-block.
    evaluate true
        when bw-proof = 0
            compute bw-aux = bw-paid - bw-credit
            evaluate true
                when bw-aux = 0
                    move "REFNOPF" to bw-note
                when bw-mark = "O"
                    move "CASENOPF" to bw-note
                when bw-risk >= 80 or bw-aux >= 100000
                    move "RUSHPRF" to bw-note
                when other
                    move "NOPROOF" to bw-note
            end-evaluate
        when bw-version = 0 or bw-seq = 0
            move "NOPFLINK" to bw-note
            move bw-proof to bw-aux
    end-evaluate
    goback.
end program APROOF.
