      * BIVCCTL: RECORD OF THE CONTROL FILE BICTL, KSDS OF 40 BYTES.
      * The key CTL-KEY sits at offset 0 with length 1 and always
      * holds 1, so every program reads the one record with that key.
      * Dates are CCYYMMDD, zeros for no date. CTL-CHANGE-COUNT wraps
      * from 9999999 to 0; the filler keeps room for later fields.
       01  BICTL-REC.
           05  CTL-KEY                 PIC 9(1).
               88  CTL-KEY-FIXED               VALUE 1.
           05  CTL-BUS-DATE            PIC 9(8).
           05  CTL-NEXT-RESNO          PIC 9(7).
           05  CTL-NEXT-GUESTNO        PIC 9(6).
           05  CTL-AUDIT-STATE         PIC X(1).
               88  CTL-AUDIT-IDLE              VALUE SPACE.
               88  CTL-AUDIT-RUNNING           VALUE 'R'.
           05  CTL-AUDIT-PHASE         PIC 9(1).
           05  CTL-AUDIT-LASTKEY       PIC 9(7).
           05  CTL-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(5).
