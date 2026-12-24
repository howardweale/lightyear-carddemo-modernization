      * BIVCCHG: RECORD OF THE CHARGE CODE FILE BICHG, KSDS OF 48
      * BYTES. The key CHG-CODE sits at offset 0 with length 4.
      * CHG-CHANGE-COUNT wraps from 9999999 to 0; the filler keeps
      * room for later fields.
       01  BICHG-REC.
           05  CHG-CODE                PIC X(4).
           05  CHG-DESC                PIC X(30).
           05  CHG-KIND                PIC X(1).
               88  CHG-KIND-CHARGE             VALUE 'C'.
               88  CHG-KIND-PAYMENT            VALUE 'P'.
               88  CHG-KIND-SYSTEM             VALUE 'S'.
               88  CHG-KIND-CREDIT             VALUE 'R'.
               88  CHG-KIND-POSTABLE           VALUE 'C' 'P'.
           05  CHG-TAXRATE             PIC S9(2)V9(2) COMP-3.
           05  CHG-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(6).
