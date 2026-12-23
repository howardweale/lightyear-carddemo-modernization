      * BIVCGST: RECORD OF THE GUEST FILE BIGST, KSDS OF 208 BYTES.
      * The key GST-NUMBER sits at offset 0 with length 6.
      * GST-CHANGE-COUNT wraps from 9999999 to 0; the filler keeps
      * room for later fields.
       01  BIGST-REC.
           05  GST-NUMBER              PIC 9(6).
           05  GST-LAST                PIC X(25).
           05  GST-FIRST               PIC X(20).
           05  GST-ADDR1               PIC X(30).
           05  GST-ADDR2               PIC X(30).
           05  GST-CITY                PIC X(20).
           05  GST-POSTAL              PIC X(10).
           05  GST-COUNTRY             PIC X(2).
           05  GST-PHONE               PIC X(16).
           05  GST-EMAIL               PIC X(40).
           05  GST-LOYALTY             PIC X(1).
               88  GST-LOYALTY-NONE            VALUE 'N'.
               88  GST-LOYALTY-SILVER          VALUE 'S'.
               88  GST-LOYALTY-GOLD            VALUE 'G'.
           05  GST-CHANGE-COUNT        PIC 9(7) COMP-3.
           05  FILLER                  PIC X(4).
