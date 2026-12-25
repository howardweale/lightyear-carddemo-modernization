      *> DL/I profile read fragment. ROOT-SSA contains the customer key.
      *> The selected child is an assertion about the owner, even
      *> when the stored relationship has been corrupted on restore.
           call "CBLTDLI" using func-gu profile-pcb
                br-parent root-ssa
           evaluate pcb-status
             when "GE" move "X" to br-status
             when spaces
               call "CBLTDLI" using func-gnp profile-pcb
                    profile-child child-ssa
               evaluate pcb-status
                 when "GE" move "X" to br-status
                 when spaces
                   move profile-child to profile-part(7:24)
                 when other move "I" to br-fault
               end-evaluate
             when other move "I" to br-fault
           end-evaluate
