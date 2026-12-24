       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVB05.
      *****************************************************************
      * BIVB05: Big Iron Inn batch job BJ05 canonical unload, variant V.
      *
      * Reads every record of the seven KSDS clusters, in primary key
      * order, and writes it to its sequential file in the canonical
      * layout of BIVCSEQ, so the unload of every variant compares
      * byte for byte. Then writes one BI912I line per file and the
      * BI914I control totals to the job log. The job only reads; it
      * takes no parameter, so any parameter item ends it with BI909E
      * and return code 12.
      * Each cluster is opened INPUT with sequential access, so READ
      * NEXT returns the records in ascending key order. The copies
      * of key fields that serve the alternate indexes, the change
      * counters and the filler are not part of any unload file.
      * Return codes: 0 done, 12 parameter or file open error, 16 an
      * unexpected file status, whose details go to SYSOUT.
      *****************************************************************
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT OPTIONAL PARM-FILE ASSIGN TO BIPARM
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-PARM-STATUS.
           SELECT LOG-FILE ASSIGN TO JOBLOG
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-LOG-STATUS.
           SELECT BICTL-FILE ASSIGN TO BICTL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS CTL-KEY
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIRTY-FILE ASSIGN TO BIRTY
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS RTY-CODE
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIROM-FILE ASSIGN TO BIROM
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS ROM-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIGST-FILE ASSIGN TO BIGST
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS GST-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIRSV-FILE ASSIGN TO BIRSV
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS RSV-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIFOL-FILE ASSIGN TO BIFOL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS FOL-KEY
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BICHG-FILE ASSIGN TO BICHG
               ORGANIZATION IS INDEXED
               ACCESS MODE IS SEQUENTIAL
               RECORD KEY IS CHG-CODE
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT CTL-OUT ASSIGN TO UNLDCTL
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT RTY-OUT ASSIGN TO UNLDRTY
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT ROM-OUT ASSIGN TO UNLDROM
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT GST-OUT ASSIGN TO UNLDGST
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT RSV-OUT ASSIGN TO UNLDRSV
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT FOL-OUT ASSIGN TO UNLDFOL
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
           SELECT CHG-OUT ASSIGN TO UNLDCHG
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-OUT-STATUS.
       DATA DIVISION.
       FILE SECTION.
       FD  PARM-FILE RECORDING MODE F.
       01  PARM-RECORD                 PIC X(80).
       FD  LOG-FILE RECORDING MODE F.
       01  LOG-RECORD                  PIC X(100).
      * The cluster records; BIVCcode fixes each layout and key.
       FD  BICTL-FILE.
       COPY BIVCCTL.
       FD  BIRTY-FILE.
       COPY BIVCRTY.
       FD  BIROM-FILE.
       COPY BIVCROM.
       FD  BIGST-FILE.
       COPY BIVCGST.
       FD  BIRSV-FILE.
       COPY BIVCRSV.
       FD  BIFOL-FILE.
       COPY BIVCFOL.
       FD  BICHG-FILE.
       COPY BIVCCHG.
       FD  CTL-OUT RECORDING MODE F.
       01  CTL-OUT-REC                 PIC X(30).
       FD  RTY-OUT RECORDING MODE F.
       01  RTY-OUT-REC                 PIC X(44).
       FD  ROM-OUT RECORDING MODE F.
       01  ROM-OUT-REC                 PIC X(16).
       FD  GST-OUT RECORDING MODE F.
       01  GST-OUT-REC                 PIC X(200).
       FD  RSV-OUT RECORDING MODE F.
       01  RSV-OUT-REC                 PIC X(79).
       FD  FOL-OUT RECORDING MODE F.
       01  FOL-OUT-REC                 PIC X(74).
       FD  CHG-OUT RECORDING MODE F.
       01  CHG-OUT-REC                 PIC X(40).
       WORKING-STORAGE SECTION.
       01  WS-STATUS-CODES.
           05  WS-PARM-STATUS          PIC XX.
           05  WS-LOG-STATUS           PIC XX.
           05  WS-OUT-STATUS           PIC XX.
       01  WS-FLAGS.
           05  WS-STOP-FLAG            PIC X         VALUE 'N'.
               88  WS-STOPPED                  VALUE 'Y'.
           05  WS-RECORD-FLAG          PIC X.
               88  WS-RECORD-FOUND             VALUE 'Y'.
               88  WS-NO-MORE-RECORDS          VALUE 'N'.
       01  WS-RC                       PIC 9(2)      VALUE ZERO.
      * Records written per file, in the canonical file order.
       01  WS-COUNTS.
           05  WS-COUNT                PIC 9(7)      OCCURS 7 TIMES.
       01  WS-FILE-NAMES.
           05  FILLER                  PIC X(12)     VALUE 'CONTROL'.
           05  FILLER                  PIC X(12)     VALUE 'ROOMTYPE'.
           05  FILLER                  PIC X(12)     VALUE 'ROOM'.
           05  FILLER                  PIC X(12)     VALUE 'GUEST'.
           05  FILLER                  PIC X(12)  VALUE 'RESERVATION'.
           05  FILLER                  PIC X(12)     VALUE 'FOLIO'.
           05  FILLER                  PIC X(12)     VALUE 'CHARGECODE'.
       01  WS-FILE-TABLE REDEFINES WS-FILE-NAMES.
           05  WS-FILE-NAME            PIC X(12)     OCCURS 7 TIMES.
       01  WS-FILE-NO                  PIC 9(2).
       01  WS-TOTALS.
           05  WS-TOTAL-NET            PIC S9(11)V99 PACKED-DECIMAL
                                                     VALUE ZERO.
           05  WS-TOTAL-TAX            PIC S9(11)V99 PACKED-DECIMAL
                                                     VALUE ZERO.
           05  WS-TOTAL-DEPOSIT        PIC S9(11)V99 PACKED-DECIMAL
                                                     VALUE ZERO.
       01  WS-TOTAL-WORK.
           05  WS-TOTAL-IN             PIC S9(11)V99 PACKED-DECIMAL.
           05  WS-TOTAL-EDITED         PIC -(11)9.99.
           05  WS-LEADING              PIC 9(3)      VALUE ZERO.
           05  WS-TOTAL-TEXT           PIC X(20).
           05  WS-COUNT-EDITED         PIC Z(6)9.
       01  WS-PARM-TEXT                PIC X(80).
       01  WS-FILE-DETAIL.
           05  FILLER                  PIC X(12)  VALUE 'FILE STATUS '.
           05  WS-VSAM-STATUS          PIC XX.
           05  FILLER                  PIC X(4)      VALUE ' AT '.
           05  WS-VSAM-WHERE           PIC X(30).
       COPY BIVCSEQ.
       COPY BIVCEDIT.
       PROCEDURE DIVISION.
       MAIN-LINE.
           OPEN OUTPUT LOG-FILE
           IF WS-LOG-STATUS NOT = '00'
               DISPLAY 'BIVB05 CANNOT OPEN JOBLOG, STATUS '
                   WS-LOG-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           INITIALIZE WS-COUNTS
           PERFORM CHECK-PARAMETER
           IF NOT WS-STOPPED
               PERFORM OPEN-UNLOAD-FILES
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-CONTROL
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-ROOM-TYPES
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-ROOMS
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-GUESTS
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-RESERVATIONS
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-FOLIO-LINES
           END-IF
           IF NOT WS-STOPPED
               PERFORM UNLOAD-CHARGE-CODES
           END-IF
           IF NOT WS-STOPPED
               CLOSE CTL-OUT RTY-OUT ROM-OUT GST-OUT RSV-OUT FOL-OUT
                     CHG-OUT
               PERFORM WRITE-CONTROL-TOTALS
           END-IF
           CLOSE LOG-FILE
           MOVE WS-RC TO RETURN-CODE
           STOP RUN.

      * The job takes no parameter: a blank or missing record is fine,
      * anything else is reported with BI909E.
       CHECK-PARAMETER.
           MOVE SPACES TO WS-PARM-TEXT
           OPEN INPUT PARM-FILE
           IF WS-PARM-STATUS = '00' OR '05'
               READ PARM-FILE INTO WS-PARM-TEXT
                   AT END MOVE SPACES TO WS-PARM-TEXT
               END-READ
               CLOSE PARM-FILE
           END-IF
           IF WS-PARM-TEXT NOT = SPACES
               MOVE 'BI909E' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-PARM-TEXT TO ED-VALUE (1)
               PERFORM WRITE-MESSAGE
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

       OPEN-UNLOAD-FILES.
           OPEN OUTPUT CTL-OUT RTY-OUT ROM-OUT GST-OUT RSV-OUT FOL-OUT
                       CHG-OUT
           IF WS-OUT-STATUS NOT = '00'
               DISPLAY 'BIVB05 CANNOT OPEN AN UNLOAD FILE, STATUS '
                   WS-OUT-STATUS
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * The control key CTL-KEY is not part of the unload record.
       UNLOAD-CONTROL.
           MOVE 'OPEN INPUT BICTL' TO WS-VSAM-WHERE
           OPEN INPUT BICTL-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-CONTROL
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE CTL-BUS-DATE TO SQ-CTL-BUS-DATE
               MOVE CTL-NEXT-RESNO TO SQ-CTL-NEXT-RESNO
               MOVE CTL-NEXT-GUESTNO TO SQ-CTL-NEXT-GUESTNO
               MOVE CTL-AUDIT-STATE TO SQ-CTL-AUDIT-STATE
               MOVE CTL-AUDIT-PHASE TO SQ-CTL-AUDIT-PHASE
               MOVE CTL-AUDIT-LASTKEY TO SQ-CTL-AUDIT-LASTKEY
               WRITE CTL-OUT-REC FROM SQ-CTL-REC
               ADD 1 TO WS-COUNT (1)
               PERFORM READ-CONTROL
           END-PERFORM
           CLOSE BICTL-FILE.

       READ-CONTROL.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BICTL' TO WS-VSAM-WHERE
               READ BICTL-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

       UNLOAD-ROOM-TYPES.
           MOVE 'OPEN INPUT BIRTY' TO WS-VSAM-WHERE
           OPEN INPUT BIRTY-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-ROOM-TYPES
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE RTY-CODE TO SQ-RTY-CODE
               MOVE RTY-DESC TO SQ-RTY-DESC
               MOVE RTY-BEDS TO SQ-RTY-BEDS
               MOVE RTY-MAXOCC TO SQ-RTY-MAXOCC
               MOVE RTY-RATE TO SQ-RTY-RATE-E
               WRITE RTY-OUT-REC FROM SQ-RTY-REC
               ADD 1 TO WS-COUNT (2)
               PERFORM READ-ROOM-TYPES
           END-PERFORM
           CLOSE BIRTY-FILE.

       READ-ROOM-TYPES.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRTY' TO WS-VSAM-WHERE
               READ BIRTY-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * ROM-P1-NUMBER only repeats ROM-NUMBER for the path BIROMP1.
       UNLOAD-ROOMS.
           MOVE 'OPEN INPUT BIROM' TO WS-VSAM-WHERE
           OPEN INPUT BIROM-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-ROOMS
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE ROM-NUMBER TO SQ-ROM-NUMBER
               MOVE ROM-TYPE TO SQ-ROM-TYPE
               MOVE ROM-FLOOR TO SQ-ROM-FLOOR
               MOVE ROM-STATUS TO SQ-ROM-STATUS
               MOVE ROM-HKEEP TO SQ-ROM-HKEEP
               MOVE ROM-OCCUPIED-BY TO SQ-ROM-OCCUPIED-BY
               WRITE ROM-OUT-REC FROM SQ-ROM-REC
               ADD 1 TO WS-COUNT (3)
               PERFORM READ-ROOMS
           END-PERFORM
           CLOSE BIROM-FILE.

       READ-ROOMS.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIROM' TO WS-VSAM-WHERE
               READ BIROM-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

       UNLOAD-GUESTS.
           MOVE 'OPEN INPUT BIGST' TO WS-VSAM-WHERE
           OPEN INPUT BIGST-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-GUESTS
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE GST-NUMBER TO SQ-GST-NUMBER
               MOVE GST-LAST TO SQ-GST-LAST
               MOVE GST-FIRST TO SQ-GST-FIRST
               MOVE GST-ADDR1 TO SQ-GST-ADDR1
               MOVE GST-ADDR2 TO SQ-GST-ADDR2
               MOVE GST-CITY TO SQ-GST-CITY
               MOVE GST-POSTAL TO SQ-GST-POSTAL
               MOVE GST-COUNTRY TO SQ-GST-COUNTRY
               MOVE GST-PHONE TO SQ-GST-PHONE
               MOVE GST-EMAIL TO SQ-GST-EMAIL
               MOVE GST-LOYALTY TO SQ-GST-LOYALTY
               WRITE GST-OUT-REC FROM SQ-GST-REC
               ADD 1 TO WS-COUNT (4)
               PERFORM READ-GUESTS
           END-PERFORM
           CLOSE BIGST-FILE.

       READ-GUESTS.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIGST' TO WS-VSAM-WHERE
               READ BIGST-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * RSV-P2-ARRIVAL and RSV-P2-NUMBER only repeat key fields.
       UNLOAD-RESERVATIONS.
           MOVE 'OPEN INPUT BIRSV' TO WS-VSAM-WHERE
           OPEN INPUT BIRSV-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-RESERVATIONS
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE RSV-NUMBER TO SQ-RSV-NUMBER
               MOVE RSV-GUEST TO SQ-RSV-GUEST
               MOVE RSV-TYPE TO SQ-RSV-TYPE
               MOVE RSV-ARRIVAL TO SQ-RSV-ARRIVAL
               MOVE RSV-DEPART TO SQ-RSV-DEPART
               MOVE RSV-GUESTS TO SQ-RSV-GUESTS
               MOVE RSV-STATUS TO SQ-RSV-STATUS
               MOVE RSV-ROOM TO SQ-RSV-ROOM
               MOVE RSV-RATE TO SQ-RSV-RATE-E
               MOVE RSV-DISC TO SQ-RSV-DISC
               MOVE RSV-DEPOSIT TO SQ-RSV-DEPOSIT-E
               ADD RSV-DEPOSIT TO WS-TOTAL-DEPOSIT
               MOVE RSV-POSTED-THRU TO SQ-RSV-POSTED-THRU
               MOVE RSV-BOOKED-ON TO SQ-RSV-BOOKED-ON
               MOVE RSV-NEXT-SEQ TO SQ-RSV-NEXT-SEQ
               MOVE RSV-INVOICED TO SQ-RSV-INVOICED
               WRITE RSV-OUT-REC FROM SQ-RSV-REC
               ADD 1 TO WS-COUNT (5)
               PERFORM READ-RESERVATIONS
           END-PERFORM
           CLOSE BIRSV-FILE.

       READ-RESERVATIONS.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRSV' TO WS-VSAM-WHERE
               READ BIRSV-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

       UNLOAD-FOLIO-LINES.
           MOVE 'OPEN INPUT BIFOL' TO WS-VSAM-WHERE
           OPEN INPUT BIFOL-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-FOLIO-LINES
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE FOL-RESNO TO SQ-FOL-RESNO
               MOVE FOL-SEQ TO SQ-FOL-SEQ
               MOVE FOL-DATE TO SQ-FOL-DATE
               MOVE FOL-CODE TO SQ-FOL-CODE
               MOVE FOL-DESC TO SQ-FOL-DESC
               MOVE FOL-AMOUNT TO SQ-FOL-AMOUNT-E
               MOVE FOL-TAX TO SQ-FOL-TAX-E
               ADD FOL-AMOUNT TO WS-TOTAL-NET
               ADD FOL-TAX TO WS-TOTAL-TAX
               WRITE FOL-OUT-REC FROM SQ-FOL-REC
               ADD 1 TO WS-COUNT (6)
               PERFORM READ-FOLIO-LINES
           END-PERFORM
           CLOSE BIFOL-FILE.

       READ-FOLIO-LINES.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIFOL' TO WS-VSAM-WHERE
               READ BIFOL-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

       UNLOAD-CHARGE-CODES.
           MOVE 'OPEN INPUT BICHG' TO WS-VSAM-WHERE
           OPEN INPUT BICHG-FILE
           PERFORM CHECK-CLUSTER-OPEN
           PERFORM READ-CHARGE-CODES
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               MOVE CHG-CODE TO SQ-CHG-CODE
               MOVE CHG-DESC TO SQ-CHG-DESC
               MOVE CHG-KIND TO SQ-CHG-KIND
               MOVE CHG-TAXRATE TO SQ-CHG-TAXRATE-E
               WRITE CHG-OUT-REC FROM SQ-CHG-REC
               ADD 1 TO WS-COUNT (7)
               PERFORM READ-CHARGE-CODES
           END-PERFORM
           CLOSE BICHG-FILE.

       READ-CHARGE-CODES.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BICHG' TO WS-VSAM-WHERE
               READ BICHG-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * One BI912I line per file in the canonical order, then BI914I.
       WRITE-CONTROL-TOTALS.
           PERFORM VARYING WS-FILE-NO FROM 1 BY 1 UNTIL WS-FILE-NO > 7
               MOVE 'BI912I' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-COUNT (WS-FILE-NO) TO WS-COUNT-EDITED
               PERFORM EDIT-COUNT
               MOVE WS-TOTAL-TEXT TO ED-VALUE (1)
               MOVE WS-FILE-NAME (WS-FILE-NO) TO ED-VALUE (2)
               PERFORM WRITE-MESSAGE
           END-PERFORM
           MOVE 'BI914I' TO ED-MSG-ID
           MOVE SPACES TO ED-VALUES
           MOVE WS-TOTAL-NET TO WS-TOTAL-IN
           PERFORM EDIT-TOTAL
           MOVE WS-TOTAL-TEXT TO ED-VALUE (1)
           MOVE WS-TOTAL-TAX TO WS-TOTAL-IN
           PERFORM EDIT-TOTAL
           MOVE WS-TOTAL-TEXT TO ED-VALUE (2)
           MOVE WS-TOTAL-DEPOSIT TO WS-TOTAL-IN
           PERFORM EDIT-TOTAL
           MOVE WS-TOTAL-TEXT TO ED-VALUE (3)
           PERFORM WRITE-MESSAGE.

      * A total as message amounts show it: no leading spaces or
      * zeros, two decimals and a leading minus when negative. The
      * totals may outgrow the seven digits of the R02 amount field,
      * so the program edits them itself.
       EDIT-TOTAL.
           MOVE WS-TOTAL-IN TO WS-TOTAL-EDITED
           MOVE ZERO TO WS-LEADING
           INSPECT WS-TOTAL-EDITED TALLYING WS-LEADING
               FOR LEADING SPACE
           MOVE WS-TOTAL-EDITED (WS-LEADING + 1:) TO WS-TOTAL-TEXT.

      * A count without leading spaces or zeros.
       EDIT-COUNT.
           MOVE ZERO TO WS-LEADING
           INSPECT WS-COUNT-EDITED TALLYING WS-LEADING
               FOR LEADING SPACE
           MOVE WS-COUNT-EDITED (WS-LEADING + 1:) TO WS-TOTAL-TEXT.

      * Formats ED-MSG-ID with ED-VALUES through R02 and writes the
      * line to the job log.
       WRITE-MESSAGE.
           SET ED-FORMAT-MESSAGE TO TRUE
           CALL 'BIVR02' USING BIVCEDIT
           WRITE LOG-RECORD FROM ED-MSG-LINE.

      * A cluster that cannot be opened is an environment error.
       CHECK-CLUSTER-OPEN.
           IF WS-VSAM-STATUS NOT = '00'
               DISPLAY 'BIVB05 ' WS-FILE-DETAIL
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * Status 00 delivers a record and 10 ends the cluster; any other
      * status stops the job.
       CHECK-READ.
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   SET WS-RECORD-FOUND TO TRUE
               WHEN '10'
                   CONTINUE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

      * An unexpected file status stops the job with return code 16;
      * the details go to SYSOUT, since the job log holds messages
      * only.
       VSAM-FAILED.
           DISPLAY 'BIVB05 ' WS-FILE-DETAIL
           MOVE 16 TO WS-RC
           SET WS-STOPPED TO TRUE.
