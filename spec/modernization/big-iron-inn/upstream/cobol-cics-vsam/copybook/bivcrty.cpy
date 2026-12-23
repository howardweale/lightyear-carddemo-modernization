      * BIVCRTY: RECORD OF THE ROOM TYPE FILE BIRTY, KSDS OF 48 BYTES.
      * The key RTY-CODE sits at offset 0 with length 3.
      * RTY-CHANGE-COUNT wraps from 9999999 to 0; the filler keeps
      * room for later fields.
       01  BIRTY-REC.
           05  RTY-CODE                PIC X(3).
           05  RTY-DESC                PIC X(30).
           05  RTY-BEDS                PIC 9(1).
           05  RTY-MAXOCC              PIC 9(1).
           05  RTY-RATE                PIC S9(5)V9(2) COMP-3.
           05  RTY-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(5).
