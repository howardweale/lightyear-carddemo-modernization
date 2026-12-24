      * BIVCROM: RECORD OF THE ROOM FILE BIROM, KSDS OF 24 BYTES.
      * The key ROM-NUMBER sits at offset 0 with length 3.
      * The path BIROMP1 runs by type and number. VSAM needs one
      * contiguous alternate key, so ROM-P1-KEY joins ROM-TYPE with
      * ROM-P1-NUMBER, a copy of ROM-NUMBER at offset 6. Every program
      * that writes a room sets the copy equal to ROM-NUMBER first.
      * ROM-CHANGE-COUNT wraps from 9999999 to 0.
       01  BIROM-REC.
           05  ROM-NUMBER              PIC 9(3).
           05  ROM-P1-KEY.
               10  ROM-TYPE            PIC X(3).
               10  ROM-P1-NUMBER       PIC 9(3).
           05  ROM-FLOOR               PIC 9(1).
           05  ROM-STATUS              PIC X(1).
               88  ROM-IN-SERVICE              VALUE 'S'.
               88  ROM-OUT-OF-SERVICE          VALUE 'O'.
           05  ROM-HKEEP               PIC X(1).
               88  ROM-CLEAN                   VALUE 'C'.
               88  ROM-DIRTY                   VALUE 'D'.
           05  ROM-OCCUPIED-BY         PIC 9(7).
               88  ROM-VACANT                  VALUE ZERO.
           05  ROM-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(1).
