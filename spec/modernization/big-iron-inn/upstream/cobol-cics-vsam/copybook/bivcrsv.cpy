      * BIVCRSV: RECORD OF THE RESERVATION FILE BIRSV, KSDS OF 96
      * BYTES. The key RSV-NUMBER sits at offset 0 with length 7.
      * VSAM needs each alternate key in one contiguous piece, so the
      * fields of the three paths are grouped and two are copied:
      *   BIRSVP3  RSV-P3-KEY  type, arrival     offset  7, length 11
      *   BIRSVP1  RSV-P1-KEY  guest, arrival,   offset 18, length 21
      *                        number
      *   BIRSVP2  RSV-P2-KEY  arrival, number   offset 24, length 15
      * RSV-P2-ARRIVAL and RSV-P2-NUMBER copy RSV-ARRIVAL and
      * RSV-NUMBER. Every program that writes a reservation sets both
      * copies first, so all three paths stay in step.
      * Dates are CCYYMMDD, zeros for no date. RSV-CHANGE-COUNT wraps
      * from 9999999 to 0; the filler keeps room for later fields.
       01  BIRSV-REC.
           05  RSV-NUMBER              PIC 9(7).
           05  RSV-P3-KEY.
               10  RSV-TYPE            PIC X(3).
               10  RSV-ARRIVAL         PIC 9(8).
           05  RSV-P1-KEY.
               10  RSV-GUEST           PIC 9(6).
               10  RSV-P2-KEY.
                   15  RSV-P2-ARRIVAL  PIC 9(8).
                   15  RSV-P2-NUMBER   PIC 9(7).
           05  RSV-DEPART              PIC 9(8).
           05  RSV-GUESTS              PIC 9(1).
           05  RSV-STATUS              PIC X(1).
               88  RSV-ST-BOOKED               VALUE 'B'.
               88  RSV-ST-CHECKED-IN           VALUE 'I'.
               88  RSV-ST-CHECKED-OUT          VALUE 'O'.
               88  RSV-ST-CANCELED             VALUE 'C'.
               88  RSV-ST-NO-SHOW              VALUE 'N'.
               88  RSV-ST-OPEN                 VALUE 'B' 'I'.
           05  RSV-ROOM                PIC 9(3).
           05  RSV-RATE                PIC S9(5)V9(2) COMP-3.
           05  RSV-DISC                PIC 9(2).
           05  RSV-DEPOSIT             PIC S9(7)V9(2) COMP-3.
           05  RSV-POSTED-THRU         PIC 9(8).
           05  RSV-BOOKED-ON           PIC 9(8).
           05  RSV-NEXT-SEQ            PIC 9(3).
           05  RSV-INVOICED            PIC X(1).
               88  RSV-INV-YES                 VALUE 'Y'.
               88  RSV-INV-NO                  VALUE 'N'.
           05  RSV-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(9).
