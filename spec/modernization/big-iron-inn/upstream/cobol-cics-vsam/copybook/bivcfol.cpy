      * BIVCFOL: RECORD OF THE FOLIO FILE BIFOL, KSDS OF 80 BYTES.
      * The key FOL-KEY joins FOL-RESNO and FOL-SEQ at offset 0 with
      * length 10; a browse with the generic key FOL-RESNO, length 7,
      * reads the lines of one reservation in sequence order.
      * Dates are CCYYMMDD. Lines are never changed once written.
      * FOL-CHANGE-COUNT wraps from 9999999 to 0; the filler keeps
      * room for later fields.
       01  BIFOL-REC.
           05  FOL-KEY.
               10  FOL-RESNO           PIC 9(7).
               10  FOL-SEQ             PIC 9(3).
           05  FOL-DATE                PIC 9(8).
           05  FOL-CODE                PIC X(4).
           05  FOL-DESC                PIC X(30).
           05  FOL-AMOUNT              PIC S9(7)V9(2) COMP-3.
           05  FOL-TAX                 PIC S9(7)V9(2) COMP-3.
           05  FOL-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(14).
