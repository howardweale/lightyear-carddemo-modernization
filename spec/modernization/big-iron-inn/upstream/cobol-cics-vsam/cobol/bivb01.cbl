       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVB01.
      *****************************************************************
      * BIVB01: Big Iron Inn batch job BJ01 initial load, variant V.
      *
      * Loads the seven seed files, in the canonical layouts of
      * BIVCSEQ, into the seven empty KSDS clusters of the store.
      * 1. The parameter record may hold BUSDATE=CCYYMMDD, which
      *    replaces the business date of the control record. Any
      *    other item ends the job with BI909E and return code 12.
      * 2. A cluster that already holds a record ends the job with
      *    BI903S and return code 12. A cluster that was defined but
      *    never loaded may refuse OPEN INPUT with status 35; that
      *    counts as empty too.
      * 3. A first pass checks every seed record: formats and code
      *    values, ascending unique keys, references, room occupancy
      *    and the control numbers. Each bad record gives one BI902E
      *    line; then nothing is loaded and the return code is 8.
      * 4. A second pass opens each cluster OUTPUT, so VSAM loads it,
      *    and writes the records in key order with a change counter
      *    of zero. It writes one BI901I line per file at the end.
      * Charge codes are read ahead, since folio lines refer to them
      * but come last in the canonical file order.
      * The clusters are opened without their alternate keys: VSAM
      * does not keep the alternate indexes current while it loads a
      * base cluster, so the job builds them with BLDINDEX afterwards.
      * Plain VSAM batch has no rollback. An unexpected file status
      * shows its details on SYSOUT and ends the job with return code
      * 16; the store must then be defined again with BIVJDEF.
      *****************************************************************
       ENVIRONMENT DIVISION.
       CONFIGURATION SECTION.
       SPECIAL-NAMES.
      * The stored text characters of the data type rules, with the
      * letters in three ranges each so EBCDIC gaps stay outside.
           CLASS BI-TEXT IS 'A' THRU 'I' 'J' THRU 'R' 'S' THRU 'Z'
                            'a' THRU 'i' 'j' THRU 'r' 's' THRU 'z'
                            '0' THRU '9' SPACE '.' ',' "'" '-' '/'
                            '@' '+' '(' ')' '&' '#'.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT OPTIONAL PARM-FILE ASSIGN TO BIPARM
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-PARM-STATUS.
           SELECT LOG-FILE ASSIGN TO JOBLOG
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-LOG-STATUS.
           SELECT CTL-SEED ASSIGN TO SEEDCTL
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT RTY-SEED ASSIGN TO SEEDRTY
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT ROM-SEED ASSIGN TO SEEDROM
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT GST-SEED ASSIGN TO SEEDGST
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT RSV-SEED ASSIGN TO SEEDRSV
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT FOL-SEED ASSIGN TO SEEDFOL
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
           SELECT CHG-SEED ASSIGN TO SEEDCHG
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-SEED-STATUS.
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
       DATA DIVISION.
       FILE SECTION.
       FD  PARM-FILE RECORDING MODE F.
       01  PARM-RECORD                 PIC X(80).
       FD  LOG-FILE RECORDING MODE F.
       01  LOG-RECORD                  PIC X(100).
       FD  CTL-SEED RECORDING MODE F.
       01  CTL-SEED-REC                PIC X(30).
       FD  RTY-SEED RECORDING MODE F.
       01  RTY-SEED-REC                PIC X(44).
       FD  ROM-SEED RECORDING MODE F.
       01  ROM-SEED-REC                PIC X(16).
       FD  GST-SEED RECORDING MODE F.
       01  GST-SEED-REC                PIC X(200).
       FD  RSV-SEED RECORDING MODE F.
       01  RSV-SEED-REC                PIC X(79).
       FD  FOL-SEED RECORDING MODE F.
       01  FOL-SEED-REC                PIC X(74).
       FD  CHG-SEED RECORDING MODE F.
       01  CHG-SEED-REC                PIC X(40).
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
       WORKING-STORAGE SECTION.
       01  WS-STATUS-CODES.
           05  WS-PARM-STATUS          PIC XX.
           05  WS-LOG-STATUS           PIC XX.
           05  WS-SEED-STATUS          PIC XX.
       01  WS-FLAGS.
           05  WS-STOP-FLAG            PIC X         VALUE 'N'.
               88  WS-STOPPED                  VALUE 'Y'.
           05  WS-EOF-FLAG             PIC X.
               88  WS-EOF                      VALUE 'Y'.
               88  WS-NOT-EOF                  VALUE 'N'.
           05  WS-FOUND-FLAG           PIC X.
               88  WS-FOUND                    VALUE 'Y'.
               88  WS-NOT-FOUND                VALUE 'N'.
           05  WS-DATE-FLAG            PIC X.
               88  WS-DATE-OK                  VALUE 'Y'.
               88  WS-DATE-BAD                 VALUE 'N'.
           05  WS-ZERO-DATE-FLAG       PIC X.
               88  WS-ZERO-DATE-ALLOWED        VALUE 'Y'.
               88  WS-ZERO-DATE-REFUSED        VALUE 'N'.
           05  WS-CTL-FLAG             PIC X         VALUE 'N'.
               88  WS-CTL-REJECTED             VALUE 'Y'.
           05  WS-BUSDATE-FLAG         PIC X         VALUE 'N'.
               88  WS-BUSDATE-GIVEN            VALUE 'Y'.
       01  WS-RC                       PIC 9(2)      VALUE ZERO.
       01  WS-ERRORS                   PIC 9(7)      VALUE ZERO.
       01  WS-RECORD-NO                PIC 9(7).
       01  WS-REASON                   PIC X(20).
      * The control numbers of the first control record.
       01  WS-NEXT-RESNO               PIC 9(7)      VALUE ZERO.
       01  WS-NEXT-GUESTNO             PIC 9(6)      VALUE ZERO.
       01  WS-KEY                      PIC X(10).
       01  WS-PREV-KEY                 PIC X(10).
      * Records per file, in the canonical file order.
       01  WS-COUNTS.
           05  WS-COUNT                PIC 9(7)      OCCURS 7 TIMES.
       01  WS-FILE-NAMES.
           05  FILLER                  PIC X(12)  VALUE 'CONTROL'.
           05  FILLER                  PIC X(12)  VALUE 'ROOMTYPE'.
           05  FILLER                  PIC X(12)  VALUE 'ROOM'.
           05  FILLER                  PIC X(12)  VALUE 'GUEST'.
           05  FILLER                  PIC X(12)  VALUE 'RESERVATION'.
           05  FILLER                  PIC X(12)  VALUE 'FOLIO'.
           05  FILLER                  PIC X(12)  VALUE 'CHARGECODE'.
       01  WS-FILE-TABLE REDEFINES WS-FILE-NAMES.
           05  WS-FILE-NAME            PIC X(12)     OCCURS 7 TIMES.
       01  WS-FILE-NO                  PIC 9(2).
       01  WS-EDIT-WORK.
           05  WS-NUMBER-EDITED        PIC Z(6)9.
           05  WS-LEADING              PIC 9(3).
           05  WS-NUMBER-TEXT          PIC X(20).
      * The parameter record and its items.
       01  WS-PARM-WORK.
           05  WS-PARM-TEXT            PIC X(80).
           05  WS-PARM-INNER           PIC X(80).
           05  WS-PARM-LEN             PIC 9(3).
           05  WS-PARM-PTR             PIC 9(3).
           05  WS-TRAILING             PIC 9(3).
           05  WS-ITEM                 PIC X(80).
           05  WS-KEYWORD              PIC X(20).
           05  WS-KEY-VALUE            PIC X(20).
           05  WS-BUSDATE              PIC X(8).
      * The date being checked, as text and as a number.
       01  WS-CHECK-DATE               PIC X(8).
       01  WS-CHECK-DATE-N REDEFINES WS-CHECK-DATE
                                       PIC 9(8).
       01  WS-AMOUNT                   PIC S9(7)V99  PACKED-DECIMAL.
      * Keys seen in the first pass. A key enters its table only when
      * it is in ascending order, so SEARCH ALL can use the tables.
       01  WS-RTY-COUNT                PIC 9(3)      VALUE ZERO.
       01  WS-RTY-TABLE.
           05  WS-RTY-ENTRY            OCCURS 0 TO 200 TIMES
                                       DEPENDING ON WS-RTY-COUNT
                                       ASCENDING KEY IS WS-RTY-KEY
                                       INDEXED BY WS-RTY-X.
               10  WS-RTY-KEY          PIC X(3).
               10  WS-RTY-MAXOCC       PIC 9.
       01  WS-CHG-COUNT                PIC 9(3)      VALUE ZERO.
       01  WS-CHG-TABLE.
           05  WS-CHG-ENTRY            OCCURS 0 TO 200 TIMES
                                       DEPENDING ON WS-CHG-COUNT
                                       INDEXED BY WS-CHG-X.
               10  WS-CHG-KEY          PIC X(4).
      * Rooms by room number, with what the occupancy check needs.
       01  WS-ROM-TABLE.
           05  WS-ROM-ENTRY            OCCURS 999 TIMES.
               10  WS-ROM-PRESENT      PIC X.
                   88  WS-ROM-IS-PRESENT       VALUE 'Y'.
               10  WS-ROM-REJECTED     PIC X.
                   88  WS-ROM-IS-REJECTED      VALUE 'Y'.
               10  WS-ROM-TYPE         PIC X(3).
               10  WS-ROM-OCCUPIED-BY  PIC 9(7).
               10  WS-ROM-RECORD-NO    PIC 9(7).
       01  WS-ROOM-NO                  PIC 9(3).
       01  WS-ROOM-IX                  PIC 9(4).
       01  WS-GST-COUNT                PIC 9(4)      VALUE ZERO.
       01  WS-GST-TABLE.
           05  WS-GST-ENTRY            OCCURS 0 TO 9999 TIMES
                                       DEPENDING ON WS-GST-COUNT
                                       ASCENDING KEY IS WS-GST-KEY
                                       INDEXED BY WS-GST-X.
               10  WS-GST-KEY          PIC 9(6).
       01  WS-RSV-COUNT                PIC 9(4)      VALUE ZERO.
       01  WS-RSV-TABLE.
           05  WS-RSV-ENTRY            OCCURS 0 TO 9999 TIMES
                                       DEPENDING ON WS-RSV-COUNT
                                       ASCENDING KEY IS WS-RSV-KEY
                                       INDEXED BY WS-RSV-X.
               10  WS-RSV-KEY          PIC 9(7).
               10  WS-RSV-STATUS       PIC X.
               10  WS-RSV-ROOM         PIC 9(3).
               10  WS-RSV-NEXT-SEQ     PIC 9(3).
       01  WS-FIND-RSV                 PIC 9(7).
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
               DISPLAY 'BIVB01 CANNOT OPEN JOBLOG, STATUS '
                   WS-LOG-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           INITIALIZE WS-COUNTS WS-ROM-TABLE
           PERFORM CHECK-PARAMETER
           IF NOT WS-STOPPED
               PERFORM CHECK-STORE-EMPTY
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-SEED-FILES
           END-IF
           IF NOT WS-STOPPED
               IF WS-ERRORS > ZERO
                   MOVE 8 TO WS-RC
               ELSE
                   PERFORM LOAD-SEED-FILES
               END-IF
           END-IF
           CLOSE LOG-FILE
           MOVE WS-RC TO RETURN-CODE
           STOP RUN.

      *---------------------------------------------------------------*
      * Parameter and store checks.
      *---------------------------------------------------------------*
      * Reads at most one record of KEYWORD=value items separated by
      * commas. Apostrophes around the whole record are dropped, since
      * JCL keeps them when it substitutes a quoted PARM value.
       CHECK-PARAMETER.
           MOVE SPACES TO WS-PARM-TEXT
           OPEN INPUT PARM-FILE
           IF WS-PARM-STATUS = '00' OR '05'
               READ PARM-FILE INTO WS-PARM-TEXT
                   AT END MOVE SPACES TO WS-PARM-TEXT
               END-READ
               CLOSE PARM-FILE
           END-IF
           PERFORM MEASURE-PARAMETER
           IF WS-PARM-LEN > 1 AND WS-PARM-TEXT (1:1) = "'"
                              AND WS-PARM-TEXT (WS-PARM-LEN:1) = "'"
               MOVE SPACES TO WS-PARM-INNER
               IF WS-PARM-LEN > 2
                   MOVE WS-PARM-TEXT (2:WS-PARM-LEN - 2)
                       TO WS-PARM-INNER
               END-IF
               MOVE WS-PARM-INNER TO WS-PARM-TEXT
               PERFORM MEASURE-PARAMETER
           END-IF
           MOVE 1 TO WS-PARM-PTR
           PERFORM UNTIL WS-PARM-PTR > WS-PARM-LEN OR WS-STOPPED
               MOVE SPACES TO WS-ITEM
               UNSTRING WS-PARM-TEXT (1:WS-PARM-LEN) DELIMITED BY ','
                   INTO WS-ITEM
                   WITH POINTER WS-PARM-PTR
               END-UNSTRING
               PERFORM CHECK-PARAMETER-ITEM
           END-PERFORM.

       MEASURE-PARAMETER.
           MOVE ZERO TO WS-TRAILING
           INSPECT FUNCTION REVERSE (WS-PARM-TEXT)
               TALLYING WS-TRAILING FOR LEADING SPACE
           COMPUTE WS-PARM-LEN = LENGTH OF WS-PARM-TEXT - WS-TRAILING.

      * BUSDATE, once, with a valid CCYYMMDD date is the only item.
       CHECK-PARAMETER-ITEM.
           MOVE SPACES TO WS-KEYWORD WS-KEY-VALUE
           UNSTRING WS-ITEM DELIMITED BY '='
               INTO WS-KEYWORD WS-KEY-VALUE
           END-UNSTRING
           MOVE WS-KEY-VALUE (1:8) TO WS-CHECK-DATE
           SET WS-ZERO-DATE-REFUSED TO TRUE
           PERFORM CHECK-DATE
           IF WS-KEYWORD = 'BUSDATE' AND NOT WS-BUSDATE-GIVEN
              AND WS-KEY-VALUE (9:) = SPACES AND WS-DATE-OK
               MOVE WS-CHECK-DATE TO WS-BUSDATE
               SET WS-BUSDATE-GIVEN TO TRUE
           ELSE
               MOVE 'BI909E' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-ITEM TO ED-VALUE (1)
               PERFORM WRITE-MESSAGE
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * Any record in any cluster stops the load before the seed
      * checks. Each cluster is opened INPUT and read once.
       CHECK-STORE-EMPTY.
           MOVE 'OPEN INPUT BICTL' TO WS-VSAM-WHERE
           OPEN INPUT BICTL-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BICTL-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BICTL-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BIRTY' TO WS-VSAM-WHERE
           OPEN INPUT BIRTY-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BIRTY-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BIRTY-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BIROM' TO WS-VSAM-WHERE
           OPEN INPUT BIROM-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BIROM-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BIROM-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BIGST' TO WS-VSAM-WHERE
           OPEN INPUT BIGST-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BIGST-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BIGST-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BIRSV' TO WS-VSAM-WHERE
           OPEN INPUT BIRSV-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BIRSV-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BIRSV-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BIFOL' TO WS-VSAM-WHERE
           OPEN INPUT BIFOL-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BIFOL-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BIFOL-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           MOVE 'OPEN INPUT BICHG' TO WS-VSAM-WHERE
           OPEN INPUT BICHG-FILE
           IF WS-VSAM-STATUS = '00' OR '05'
               READ BICHG-FILE NEXT RECORD
               PERFORM CHECK-FIRST-READ
               CLOSE BICHG-FILE
           ELSE
               PERFORM CHECK-EMPTY-OPEN
           END-IF
           IF NOT WS-STOPPED AND WS-RC > ZERO
               MOVE 'BI903S' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               PERFORM WRITE-MESSAGE
               SET WS-STOPPED TO TRUE
           END-IF.

      * Status 10 on the first read means an empty cluster; a record
      * means the store is in use.
       CHECK-FIRST-READ.
           IF NOT WS-STOPPED
               EVALUATE WS-VSAM-STATUS
                   WHEN '00'
                       MOVE 12 TO WS-RC
                   WHEN '10'
                       CONTINUE
                   WHEN OTHER
                       PERFORM VSAM-FAILED
               END-EVALUATE
           END-IF.

      * A cluster that never held a record may refuse OPEN INPUT with
      * status 35; it is empty, so the load may go on.
       CHECK-EMPTY-OPEN.
           IF NOT WS-STOPPED AND WS-VSAM-STATUS NOT = '35'
               PERFORM VSAM-FAILED
           END-IF.

      *---------------------------------------------------------------*
      * First pass: check every seed record.
      *---------------------------------------------------------------*
       CHECK-SEED-FILES.
           PERFORM READ-AHEAD-CHARGE-CODES
           IF NOT WS-STOPPED
               PERFORM CHECK-CONTROL-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-ROOM-TYPE-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-ROOM-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-GUEST-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-RESERVATION-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-ROOM-OCCUPANCY
               PERFORM CHECK-CONTROL-NUMBERS
               PERFORM CHECK-FOLIO-FILE
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-CHARGE-CODE-FILE
           END-IF.

       READ-AHEAD-CHARGE-CODES.
           OPEN INPUT CHG-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ CHG-SEED INTO SQ-CHG-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           IF WS-CHG-COUNT < 200
                               ADD 1 TO WS-CHG-COUNT
                               MOVE SQ-CHG-CODE
                                   TO WS-CHG-KEY (WS-CHG-COUNT)
                           END-IF
                   END-READ
               END-PERFORM
               CLOSE CHG-SEED
           END-IF.

      * One control record; extra records are rejected, and a missing
      * one is reported as record 1.
       CHECK-CONTROL-FILE.
           MOVE 1 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           OPEN INPUT CTL-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ CTL-SEED INTO SQ-CTL-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-CONTROL
                           PERFORM END-RECORD-CHECK
                           IF WS-RECORD-NO = 1
                               IF WS-REASON = SPACES
                                   MOVE SQ-CTL-NEXT-RESNO
                                       TO WS-NEXT-RESNO
                                   MOVE SQ-CTL-NEXT-GUESTNO
                                       TO WS-NEXT-GUESTNO
                               ELSE
                                   SET WS-CTL-REJECTED TO TRUE
                               END-IF
                           END-IF
                   END-READ
               END-PERFORM
               CLOSE CTL-SEED
               IF WS-RECORD-NO = ZERO
                   MOVE 1 TO WS-RECORD-NO
                   MOVE 'missing record' TO WS-REASON
                   SET WS-CTL-REJECTED TO TRUE
                   PERFORM END-RECORD-CHECK
               END-IF
           END-IF.

       CHECK-ONE-CONTROL.
           MOVE SPACES TO WS-REASON
           IF WS-RECORD-NO > 1
               MOVE 'extra record' TO WS-REASON
           END-IF
           MOVE SQ-CTL-BUS-DATE TO WS-CHECK-DATE
           SET WS-ZERO-DATE-REFUSED TO TRUE
           PERFORM CHECK-DATE
           IF WS-REASON = SPACES AND WS-DATE-BAD
               MOVE 'bad business date' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-CTL-NEXT-RESNO NOT NUMERIC
                   OR SQ-CTL-NEXT-GUESTNO NOT NUMERIC
                   OR SQ-CTL-AUDIT-LASTKEY NOT NUMERIC)
               MOVE 'bad number' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-CTL-AUDIT-STATE NOT = SPACE AND NOT = 'R'
               MOVE 'bad audit state' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-CTL-AUDIT-PHASE NOT NUMERIC
                   OR SQ-CTL-AUDIT-PHASE > 3)
               MOVE 'bad audit phase' TO WS-REASON
           END-IF.

       CHECK-ROOM-TYPE-FILE.
           MOVE 2 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT RTY-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ RTY-SEED INTO SQ-RTY-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-ROOM-TYPE
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE RTY-SEED
           END-IF.

       CHECK-ONE-ROOM-TYPE.
           MOVE SPACES TO WS-REASON
           IF SQ-RTY-CODE NOT ALPHABETIC-UPPER
              OR SQ-RTY-CODE (1:1) = SPACE OR SQ-RTY-CODE (2:1) = SPACE
              OR SQ-RTY-CODE (3:1) = SPACE
               MOVE 'bad room type code' TO WS-REASON
           ELSE
               MOVE SQ-RTY-CODE TO WS-KEY
               PERFORM CHECK-KEY-ORDER
               IF WS-REASON = SPACES AND WS-RTY-COUNT < 200
                   ADD 1 TO WS-RTY-COUNT
                   MOVE SQ-RTY-CODE TO WS-RTY-KEY (WS-RTY-COUNT)
                   MOVE ZERO TO WS-RTY-MAXOCC (WS-RTY-COUNT)
                   IF SQ-RTY-MAXOCC NUMERIC
                       MOVE SQ-RTY-MAXOCC
                           TO WS-RTY-MAXOCC (WS-RTY-COUNT)
                   END-IF
               END-IF
           END-IF
           IF WS-REASON = SPACES AND SQ-RTY-DESC NOT BI-TEXT
               MOVE 'bad description' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-RTY-BEDS NOT NUMERIC OR SQ-RTY-BEDS < 1
                   OR SQ-RTY-BEDS > 4)
               MOVE 'bad beds' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-RTY-MAXOCC NOT NUMERIC
                   OR SQ-RTY-MAXOCC < SQ-RTY-BEDS
                   OR SQ-RTY-MAXOCC > 6)
               MOVE 'bad occupancy' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
               IF SQ-RTY-RATE-SIGN-OK AND SQ-RTY-RATE-INT NUMERIC
                  AND SQ-RTY-RATE-POINT-OK AND SQ-RTY-RATE-DEC NUMERIC
                   MOVE SQ-RTY-RATE-E TO WS-AMOUNT
                   IF WS-AMOUNT < 1 OR WS-AMOUNT > 9999.99
                       MOVE 'bad rate' TO WS-REASON
                   END-IF
               ELSE
                   MOVE 'bad rate' TO WS-REASON
               END-IF
           END-IF.

       CHECK-ROOM-FILE.
           MOVE 3 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT ROM-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ ROM-SEED INTO SQ-ROM-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-ROOM
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE ROM-SEED
           END-IF.

      * A room enters the room table when its number is valid and in
      * order; the occupancy check after the reservations uses it.
       CHECK-ONE-ROOM.
           MOVE SPACES TO WS-REASON
           IF SQ-ROM-NUMBER NOT NUMERIC OR SQ-ROM-NUMBER < 100
               MOVE 'bad room number' TO WS-REASON
           ELSE
               MOVE SQ-ROM-NUMBER TO WS-KEY
               PERFORM CHECK-KEY-ORDER
           END-IF
           IF WS-REASON = SPACES
               MOVE SQ-ROM-NUMBER TO WS-ROOM-NO
               SET WS-ROM-IS-PRESENT (WS-ROOM-NO) TO TRUE
               MOVE SQ-ROM-TYPE TO WS-ROM-TYPE (WS-ROOM-NO)
               MOVE WS-RECORD-NO TO WS-ROM-RECORD-NO (WS-ROOM-NO)
               IF SQ-ROM-OCCUPIED-BY NUMERIC
                   MOVE SQ-ROM-OCCUPIED-BY
                       TO WS-ROM-OCCUPIED-BY (WS-ROOM-NO)
               END-IF
               SEARCH ALL WS-RTY-ENTRY
                   AT END
                       MOVE 'unknown room type' TO WS-REASON
                   WHEN WS-RTY-KEY (WS-RTY-X) = SQ-ROM-TYPE
                       CONTINUE
               END-SEARCH
           END-IF
           IF WS-REASON = SPACES
              AND SQ-ROM-FLOOR NOT = SQ-ROM-NUMBER (1:1)
               MOVE 'bad floor' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-ROM-STATUS NOT = 'S' AND NOT = 'O'
               MOVE 'bad room status' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-ROM-HKEEP NOT = 'C' AND NOT = 'D'
               MOVE 'bad housekeeping' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES AND SQ-ROM-OCCUPIED-BY NOT NUMERIC
               MOVE 'bad occupant' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES AND SQ-ROM-OCCUPIED-BY > ZERO
              AND SQ-ROM-STATUS = 'O'
               MOVE 'occupied and closed' TO WS-REASON
           END-IF
           IF WS-REASON NOT = SPACES AND SQ-ROM-NUMBER NUMERIC
              AND SQ-ROM-NUMBER > ZERO
               MOVE SQ-ROM-NUMBER TO WS-ROOM-NO
               SET WS-ROM-IS-REJECTED (WS-ROOM-NO) TO TRUE
           END-IF.

       CHECK-GUEST-FILE.
           MOVE 4 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT GST-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ GST-SEED INTO SQ-GST-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-GUEST
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE GST-SEED
           END-IF.

       CHECK-ONE-GUEST.
           MOVE SPACES TO WS-REASON
           IF SQ-GST-NUMBER NOT NUMERIC OR SQ-GST-NUMBER = ZERO
               MOVE 'bad guest number' TO WS-REASON
           ELSE
               MOVE SQ-GST-NUMBER TO WS-KEY
               PERFORM CHECK-KEY-ORDER
               IF WS-REASON = SPACES
                   PERFORM ADD-GUEST-KEY
               END-IF
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-GST-LAST NOT BI-TEXT OR SQ-GST-FIRST NOT BI-TEXT
                   OR SQ-GST-ADDR1 NOT BI-TEXT
                   OR SQ-GST-ADDR2 NOT BI-TEXT
                   OR SQ-GST-CITY NOT BI-TEXT
                   OR SQ-GST-POSTAL NOT BI-TEXT
                   OR SQ-GST-PHONE NOT BI-TEXT
                   OR SQ-GST-EMAIL NOT BI-TEXT)
               MOVE 'bad text' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-GST-COUNTRY NOT ALPHABETIC-UPPER
                   OR SQ-GST-COUNTRY (1:1) = SPACE
                   OR SQ-GST-COUNTRY (2:1) = SPACE)
               MOVE 'bad country' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-GST-LOYALTY NOT = 'N' AND NOT = 'S'
                                 AND NOT = 'G'
               MOVE 'bad loyalty level' TO WS-REASON
           END-IF.

       ADD-GUEST-KEY.
           IF WS-GST-COUNT < 9999
               ADD 1 TO WS-GST-COUNT
               MOVE SQ-GST-NUMBER TO WS-GST-KEY (WS-GST-COUNT)
           ELSE
               MOVE 'too many records' TO WS-REASON
           END-IF.

       CHECK-RESERVATION-FILE.
           MOVE 5 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT RSV-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ RSV-SEED INTO SQ-RSV-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-RESERVATION
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE RSV-SEED
           END-IF.

       CHECK-ONE-RESERVATION.
           MOVE SPACES TO WS-REASON
           IF SQ-RSV-NUMBER NOT NUMERIC OR SQ-RSV-NUMBER = ZERO
               MOVE 'bad reservation no' TO WS-REASON
           ELSE
               MOVE SQ-RSV-NUMBER TO WS-KEY
               PERFORM CHECK-KEY-ORDER
               IF WS-REASON = SPACES
                   PERFORM ADD-RESERVATION-KEY
               END-IF
           END-IF
           IF WS-REASON = SPACES
               SET WS-NOT-FOUND TO TRUE
               IF SQ-RSV-GUEST NUMERIC
                   SEARCH ALL WS-GST-ENTRY
                       AT END
                           CONTINUE
                       WHEN WS-GST-KEY (WS-GST-X) = SQ-RSV-GUEST
                           SET WS-FOUND TO TRUE
                   END-SEARCH
               END-IF
               IF WS-NOT-FOUND
                   MOVE 'unknown guest' TO WS-REASON
               END-IF
           END-IF
           IF WS-REASON = SPACES
               SEARCH ALL WS-RTY-ENTRY
                   AT END
                       MOVE 'unknown room type' TO WS-REASON
                   WHEN WS-RTY-KEY (WS-RTY-X) = SQ-RSV-TYPE
                       IF SQ-RSV-GUESTS NOT NUMERIC
                          OR SQ-RSV-GUESTS < 1
                          OR SQ-RSV-GUESTS > WS-RTY-MAXOCC (WS-RTY-X)
                           MOVE 'bad number of guests' TO WS-REASON
                       END-IF
               END-SEARCH
           END-IF
           IF WS-REASON = SPACES
               PERFORM CHECK-RESERVATION-DATES
           END-IF
           IF WS-REASON = SPACES
              AND SQ-RSV-STATUS NOT = 'B' AND NOT = 'I' AND NOT = 'O'
                                AND NOT = 'C' AND NOT = 'N'
               MOVE 'bad status' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
               PERFORM CHECK-RESERVATION-ROOM
           END-IF
           IF WS-REASON = SPACES
               PERFORM CHECK-RESERVATION-AMOUNTS
           END-IF
           IF WS-REASON = SPACES
              AND (SQ-RSV-NEXT-SEQ NOT NUMERIC
                   OR SQ-RSV-NEXT-SEQ = ZERO)
               MOVE 'bad next sequence' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-RSV-INVOICED NOT = 'Y' AND NOT = 'N'
               MOVE 'bad invoiced flag' TO WS-REASON
           END-IF.

       ADD-RESERVATION-KEY.
           IF WS-RSV-COUNT < 9999
               ADD 1 TO WS-RSV-COUNT
               MOVE SQ-RSV-NUMBER TO WS-RSV-KEY (WS-RSV-COUNT)
               MOVE SQ-RSV-STATUS TO WS-RSV-STATUS (WS-RSV-COUNT)
               MOVE ZERO TO WS-RSV-ROOM (WS-RSV-COUNT)
                            WS-RSV-NEXT-SEQ (WS-RSV-COUNT)
               IF SQ-RSV-ROOM NUMERIC
                   MOVE SQ-RSV-ROOM TO WS-RSV-ROOM (WS-RSV-COUNT)
               END-IF
               IF SQ-RSV-NEXT-SEQ NUMERIC
                   MOVE SQ-RSV-NEXT-SEQ
                       TO WS-RSV-NEXT-SEQ (WS-RSV-COUNT)
               END-IF
           ELSE
               MOVE 'too many records' TO WS-REASON
           END-IF.

       CHECK-RESERVATION-DATES.
           SET WS-ZERO-DATE-REFUSED TO TRUE
           MOVE SQ-RSV-ARRIVAL TO WS-CHECK-DATE
           PERFORM CHECK-DATE
           IF WS-DATE-OK
               MOVE SQ-RSV-DEPART TO WS-CHECK-DATE
               PERFORM CHECK-DATE
           END-IF
           IF WS-DATE-OK
               MOVE SQ-RSV-BOOKED-ON TO WS-CHECK-DATE
               PERFORM CHECK-DATE
           END-IF
           IF WS-DATE-OK
               SET WS-ZERO-DATE-ALLOWED TO TRUE
               MOVE SQ-RSV-POSTED-THRU TO WS-CHECK-DATE
               PERFORM CHECK-DATE
           END-IF
           IF WS-DATE-BAD
               MOVE 'bad date' TO WS-REASON
           ELSE
               IF SQ-RSV-DEPART NOT > SQ-RSV-ARRIVAL
                   MOVE 'departure too early' TO WS-REASON
               END-IF
           END-IF.

      * Booked, canceled and no-show stays have no room yet. A stay
      * checked in or out names an existing room; a checked-in stay
      * also needs a room of its type that names it as occupant.
       CHECK-RESERVATION-ROOM.
           EVALUATE TRUE
               WHEN SQ-RSV-ROOM NOT NUMERIC
                   MOVE 'bad room number' TO WS-REASON
               WHEN SQ-RSV-STATUS = 'B' OR 'C' OR 'N'
                   IF SQ-RSV-ROOM NOT = ZERO
                       MOVE 'room not expected' TO WS-REASON
                   END-IF
               WHEN SQ-RSV-ROOM = ZERO
                   MOVE 'room missing' TO WS-REASON
               WHEN OTHER
                   MOVE SQ-RSV-ROOM TO WS-ROOM-NO
                   IF NOT WS-ROM-IS-PRESENT (WS-ROOM-NO)
                       MOVE 'unknown room' TO WS-REASON
                   ELSE
                       IF SQ-RSV-STATUS = 'I'
                          AND WS-ROM-TYPE (WS-ROOM-NO) NOT = SQ-RSV-TYPE
                           MOVE 'wrong room type' TO WS-REASON
                       END-IF
                       IF SQ-RSV-STATUS = 'I' AND WS-REASON = SPACES
                          AND WS-ROM-OCCUPIED-BY (WS-ROOM-NO)
                              NOT = SQ-RSV-NUMBER
                           MOVE 'room not occupied' TO WS-REASON
                       END-IF
                   END-IF
           END-EVALUATE.

       CHECK-RESERVATION-AMOUNTS.
           IF SQ-RSV-RATE-SIGN-OK AND SQ-RSV-RATE-INT NUMERIC
              AND SQ-RSV-RATE-POINT-OK AND SQ-RSV-RATE-DEC NUMERIC
               MOVE SQ-RSV-RATE-E TO WS-AMOUNT
               IF WS-AMOUNT < 1 OR WS-AMOUNT > 9999.99
                   MOVE 'bad rate' TO WS-REASON
               END-IF
           ELSE
               MOVE 'bad rate' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES AND SQ-RSV-DISC NOT NUMERIC
               MOVE 'bad discount' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND NOT (SQ-RSV-DEPOSIT-SIGN-OK
                       AND SQ-RSV-DEPOSIT-INT NUMERIC
                       AND SQ-RSV-DEPOSIT-POINT-OK
                       AND SQ-RSV-DEPOSIT-DEC NUMERIC)
               MOVE 'bad deposit' TO WS-REASON
           END-IF.

      * Every occupied room needs a checked-in stay in that room.
       CHECK-ROOM-OCCUPANCY.
           MOVE 3 TO WS-FILE-NO
           PERFORM VARYING WS-ROOM-IX FROM 1 BY 1
                   UNTIL WS-ROOM-IX > 999
               MOVE WS-ROOM-IX TO WS-ROOM-NO
               IF WS-ROM-IS-PRESENT (WS-ROOM-NO)
                  AND NOT WS-ROM-IS-REJECTED (WS-ROOM-NO)
                  AND WS-ROM-OCCUPIED-BY (WS-ROOM-NO) > ZERO
                   MOVE WS-ROM-OCCUPIED-BY (WS-ROOM-NO) TO WS-FIND-RSV
                   PERFORM FIND-RESERVATION
                   MOVE SPACES TO WS-REASON
                   IF WS-NOT-FOUND
                       MOVE 'no checked-in guest' TO WS-REASON
                   ELSE
                       IF WS-RSV-STATUS (WS-RSV-X) NOT = 'I'
                          OR WS-RSV-ROOM (WS-RSV-X) NOT = WS-ROOM-NO
                           MOVE 'no checked-in guest' TO WS-REASON
                       END-IF
                   END-IF
                   MOVE WS-ROM-RECORD-NO (WS-ROOM-NO) TO WS-RECORD-NO
                   PERFORM END-RECORD-CHECK
               END-IF
           END-PERFORM.

      * The next numbers lie above every reservation and guest number.
       CHECK-CONTROL-NUMBERS.
           IF NOT WS-CTL-REJECTED
               MOVE 1 TO WS-FILE-NO WS-RECORD-NO
               MOVE SPACES TO WS-REASON
               IF WS-RSV-COUNT > ZERO
                  AND WS-NEXT-RESNO NOT > WS-RSV-KEY (WS-RSV-COUNT)
                   MOVE 'next number too low' TO WS-REASON
               END-IF
               IF WS-GST-COUNT > ZERO
                  AND WS-NEXT-GUESTNO NOT > WS-GST-KEY (WS-GST-COUNT)
                   MOVE 'next number too low' TO WS-REASON
               END-IF
               PERFORM END-RECORD-CHECK
           END-IF.

       CHECK-FOLIO-FILE.
           MOVE 6 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT FOL-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ FOL-SEED INTO SQ-FOL-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-FOLIO-LINE
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE FOL-SEED
           END-IF.

       CHECK-ONE-FOLIO-LINE.
           MOVE SPACES TO WS-REASON
           IF SQ-FOL-RESNO NOT NUMERIC OR SQ-FOL-SEQ NOT NUMERIC
              OR SQ-FOL-SEQ = ZERO
               MOVE 'bad key' TO WS-REASON
           ELSE
               MOVE SQ-FOL-REC (1:10) TO WS-KEY
               PERFORM CHECK-KEY-ORDER
           END-IF
           IF WS-REASON = SPACES
               MOVE SQ-FOL-RESNO TO WS-FIND-RSV
               PERFORM FIND-RESERVATION
               IF WS-NOT-FOUND
                   MOVE 'unknown reservation' TO WS-REASON
               ELSE
                   IF SQ-FOL-SEQ NOT < WS-RSV-NEXT-SEQ (WS-RSV-X)
                       MOVE 'sequence too high' TO WS-REASON
                   END-IF
               END-IF
           END-IF
           IF WS-REASON = SPACES
               MOVE SQ-FOL-DATE TO WS-CHECK-DATE
               SET WS-ZERO-DATE-REFUSED TO TRUE
               PERFORM CHECK-DATE
               IF WS-DATE-BAD
                   MOVE 'bad date' TO WS-REASON
               END-IF
           END-IF
           IF WS-REASON = SPACES
               SET WS-CHG-X TO 1
               SEARCH WS-CHG-ENTRY
                   AT END
                       MOVE 'unknown charge code' TO WS-REASON
                   WHEN WS-CHG-KEY (WS-CHG-X) = SQ-FOL-CODE
                       CONTINUE
               END-SEARCH
           END-IF
           IF WS-REASON = SPACES AND SQ-FOL-DESC NOT BI-TEXT
               MOVE 'bad description' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND NOT (SQ-FOL-AMOUNT-SIGN-OK AND SQ-FOL-AMOUNT-INT
                       NUMERIC AND SQ-FOL-AMOUNT-POINT-OK
                       AND SQ-FOL-AMOUNT-DEC NUMERIC)
               MOVE 'bad amount' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND NOT (SQ-FOL-TAX-SIGN-OK AND SQ-FOL-TAX-INT NUMERIC
                       AND SQ-FOL-TAX-POINT-OK
                       AND SQ-FOL-TAX-DEC NUMERIC)
               MOVE 'bad tax' TO WS-REASON
           END-IF.

       CHECK-CHARGE-CODE-FILE.
           MOVE 7 TO WS-FILE-NO
           MOVE ZERO TO WS-RECORD-NO
           MOVE LOW-VALUES TO WS-PREV-KEY
           OPEN INPUT CHG-SEED
           PERFORM CHECK-OPEN
           IF NOT WS-STOPPED
               SET WS-NOT-EOF TO TRUE
               PERFORM UNTIL WS-EOF
                   READ CHG-SEED INTO SQ-CHG-REC
                       AT END
                           SET WS-EOF TO TRUE
                       NOT AT END
                           ADD 1 TO WS-RECORD-NO
                           PERFORM CHECK-ONE-CHARGE-CODE
                           PERFORM END-RECORD-CHECK
                   END-READ
               END-PERFORM
               CLOSE CHG-SEED
           END-IF.

       CHECK-ONE-CHARGE-CODE.
           MOVE SPACES TO WS-REASON
           IF SQ-CHG-CODE = SPACES OR SQ-CHG-CODE NOT BI-TEXT
               MOVE 'bad charge code' TO WS-REASON
           ELSE
               MOVE SQ-CHG-CODE TO WS-KEY
               PERFORM CHECK-KEY-ORDER
           END-IF
           IF WS-RECORD-NO > 200 AND WS-REASON = SPACES
               MOVE 'too many records' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES AND SQ-CHG-DESC NOT BI-TEXT
               MOVE 'bad description' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND SQ-CHG-KIND NOT = 'C' AND NOT = 'P' AND NOT = 'S'
                              AND NOT = 'R'
               MOVE 'bad kind' TO WS-REASON
           END-IF
           IF WS-REASON = SPACES
              AND NOT (SQ-CHG-TAXRATE-INT NUMERIC
                       AND SQ-CHG-TAXRATE-POINT-OK
                       AND SQ-CHG-TAXRATE-DEC NUMERIC)
               MOVE 'bad tax rate' TO WS-REASON
           END-IF.

      * Keys must rise strictly from record to record.
       CHECK-KEY-ORDER.
           EVALUATE TRUE
               WHEN WS-KEY = WS-PREV-KEY
                   MOVE 'duplicate key' TO WS-REASON
               WHEN WS-KEY < WS-PREV-KEY
                   MOVE 'key out of order' TO WS-REASON
               WHEN OTHER
                   MOVE WS-KEY TO WS-PREV-KEY
           END-EVALUATE.

       FIND-RESERVATION.
           SET WS-NOT-FOUND TO TRUE
           SEARCH ALL WS-RSV-ENTRY
               AT END
                   CONTINUE
               WHEN WS-RSV-KEY (WS-RSV-X) = WS-FIND-RSV
                   SET WS-FOUND TO TRUE
           END-SEARCH.

      * WS-CHECK-DATE is a valid CCYYMMDD date, or zeros if allowed.
       CHECK-DATE.
           SET WS-DATE-BAD TO TRUE
           IF WS-CHECK-DATE NUMERIC
               IF WS-CHECK-DATE-N = ZERO
                   IF WS-ZERO-DATE-ALLOWED
                       SET WS-DATE-OK TO TRUE
                   END-IF
               ELSE
                   IF FUNCTION TEST-DATE-YYYYMMDD (WS-CHECK-DATE-N)
                      = ZERO
                       SET WS-DATE-OK TO TRUE
                   END-IF
               END-IF
           END-IF.

      * A record with a reason gives one BI902E line.
       END-RECORD-CHECK.
           IF WS-REASON NOT = SPACES
               ADD 1 TO WS-ERRORS
               MOVE 'BI902E' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-RECORD-NO TO WS-NUMBER-EDITED
               PERFORM EDIT-NUMBER
               MOVE WS-NUMBER-TEXT TO ED-VALUE (1)
               MOVE WS-FILE-NAME (WS-FILE-NO) TO ED-VALUE (2)
               MOVE WS-REASON TO ED-VALUE (3)
               PERFORM WRITE-MESSAGE
           END-IF.

      *---------------------------------------------------------------*
      * Second pass: load every cluster in key order.
      *---------------------------------------------------------------*
       LOAD-SEED-FILES.
           PERFORM LOAD-CONTROL
           IF NOT WS-STOPPED
               PERFORM LOAD-ROOM-TYPES
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-ROOMS
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-GUESTS
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-RESERVATIONS
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-FOLIO-LINES
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-CHARGE-CODES
           END-IF
           IF NOT WS-STOPPED
               PERFORM VARYING WS-FILE-NO FROM 1 BY 1
                       UNTIL WS-FILE-NO > 7
                   MOVE 'BI901I' TO ED-MSG-ID
                   MOVE SPACES TO ED-VALUES
                   MOVE WS-COUNT (WS-FILE-NO) TO WS-NUMBER-EDITED
                   PERFORM EDIT-NUMBER
                   MOVE WS-NUMBER-TEXT TO ED-VALUE (1)
                   MOVE WS-FILE-NAME (WS-FILE-NO) TO ED-VALUE (2)
                   PERFORM WRITE-MESSAGE
               END-PERFORM
           END-IF.

      * The one control record always gets key 1.
       LOAD-CONTROL.
           OPEN INPUT CTL-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BICTL' TO WS-VSAM-WHERE
           OPEN OUTPUT BICTL-FILE
           PERFORM CHECK-VSAM
           IF NOT WS-STOPPED
               READ CTL-SEED INTO SQ-CTL-REC
               MOVE SPACES TO BICTL-REC
               MOVE 1 TO CTL-KEY
               IF WS-BUSDATE-GIVEN
                   MOVE WS-BUSDATE TO CTL-BUS-DATE
               ELSE
                   MOVE SQ-CTL-BUS-DATE TO CTL-BUS-DATE
               END-IF
               MOVE SQ-CTL-NEXT-RESNO TO CTL-NEXT-RESNO
               MOVE SQ-CTL-NEXT-GUESTNO TO CTL-NEXT-GUESTNO
               MOVE SQ-CTL-AUDIT-STATE TO CTL-AUDIT-STATE
               MOVE SQ-CTL-AUDIT-PHASE TO CTL-AUDIT-PHASE
               MOVE SQ-CTL-AUDIT-LASTKEY TO CTL-AUDIT-LASTKEY
               MOVE ZERO TO CTL-CHANGE-COUNT
               MOVE 'WRITE BICTL' TO WS-VSAM-WHERE
               WRITE BICTL-REC
               PERFORM CHECK-VSAM
               MOVE 1 TO WS-COUNT (1)
               CLOSE CTL-SEED BICTL-FILE
           END-IF.

       LOAD-ROOM-TYPES.
           OPEN INPUT RTY-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BIRTY' TO WS-VSAM-WHERE
           OPEN OUTPUT BIRTY-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ RTY-SEED INTO SQ-RTY-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       MOVE SPACES TO BIRTY-REC
                       MOVE SQ-RTY-CODE TO RTY-CODE
                       MOVE SQ-RTY-DESC TO RTY-DESC
                       MOVE SQ-RTY-BEDS TO RTY-BEDS
                       MOVE SQ-RTY-MAXOCC TO RTY-MAXOCC
                       MOVE SQ-RTY-RATE-E TO RTY-RATE
                       MOVE ZERO TO RTY-CHANGE-COUNT
                       MOVE 'WRITE BIRTY' TO WS-VSAM-WHERE
                       WRITE BIRTY-REC
                       PERFORM CHECK-VSAM
                       ADD 1 TO WS-COUNT (2)
               END-READ
           END-PERFORM
           CLOSE RTY-SEED BIRTY-FILE.

      * ROM-P1-NUMBER copies the room number into the alternate key.
       LOAD-ROOMS.
           OPEN INPUT ROM-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BIROM' TO WS-VSAM-WHERE
           OPEN OUTPUT BIROM-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ ROM-SEED INTO SQ-ROM-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       MOVE SPACES TO BIROM-REC
                       MOVE SQ-ROM-NUMBER TO ROM-NUMBER
                       MOVE SQ-ROM-TYPE TO ROM-TYPE
                       MOVE ROM-NUMBER TO ROM-P1-NUMBER
                       MOVE SQ-ROM-FLOOR TO ROM-FLOOR
                       MOVE SQ-ROM-STATUS TO ROM-STATUS
                       MOVE SQ-ROM-HKEEP TO ROM-HKEEP
                       MOVE SQ-ROM-OCCUPIED-BY TO ROM-OCCUPIED-BY
                       MOVE ZERO TO ROM-CHANGE-COUNT
                       MOVE 'WRITE BIROM' TO WS-VSAM-WHERE
                       WRITE BIROM-REC
                       PERFORM CHECK-VSAM
                       ADD 1 TO WS-COUNT (3)
               END-READ
           END-PERFORM
           CLOSE ROM-SEED BIROM-FILE.

       LOAD-GUESTS.
           OPEN INPUT GST-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BIGST' TO WS-VSAM-WHERE
           OPEN OUTPUT BIGST-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ GST-SEED INTO SQ-GST-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       MOVE SPACES TO BIGST-REC
                       MOVE SQ-GST-NUMBER TO GST-NUMBER
                       MOVE SQ-GST-LAST TO GST-LAST
                       MOVE SQ-GST-FIRST TO GST-FIRST
                       MOVE SQ-GST-ADDR1 TO GST-ADDR1
                       MOVE SQ-GST-ADDR2 TO GST-ADDR2
                       MOVE SQ-GST-CITY TO GST-CITY
                       MOVE SQ-GST-POSTAL TO GST-POSTAL
                       MOVE SQ-GST-COUNTRY TO GST-COUNTRY
                       MOVE SQ-GST-PHONE TO GST-PHONE
                       MOVE SQ-GST-EMAIL TO GST-EMAIL
                       MOVE SQ-GST-LOYALTY TO GST-LOYALTY
                       MOVE ZERO TO GST-CHANGE-COUNT
                       MOVE 'WRITE BIGST' TO WS-VSAM-WHERE
                       WRITE BIGST-REC
                       PERFORM CHECK-VSAM
                       ADD 1 TO WS-COUNT (4)
               END-READ
           END-PERFORM
           CLOSE GST-SEED BIGST-FILE.

      * RSV-P2-ARRIVAL and RSV-P2-NUMBER copy the arrival date and the
      * number into the contiguous keys of paths BIRSVP1 and BIRSVP2.
       LOAD-RESERVATIONS.
           OPEN INPUT RSV-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BIRSV' TO WS-VSAM-WHERE
           OPEN OUTPUT BIRSV-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ RSV-SEED INTO SQ-RSV-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       PERFORM WRITE-RESERVATION
               END-READ
           END-PERFORM
           CLOSE RSV-SEED BIRSV-FILE.

       WRITE-RESERVATION.
           MOVE SPACES TO BIRSV-REC
           MOVE SQ-RSV-NUMBER TO RSV-NUMBER
           MOVE SQ-RSV-TYPE TO RSV-TYPE
           MOVE SQ-RSV-ARRIVAL TO RSV-ARRIVAL
           MOVE SQ-RSV-GUEST TO RSV-GUEST
           MOVE RSV-ARRIVAL TO RSV-P2-ARRIVAL
           MOVE RSV-NUMBER TO RSV-P2-NUMBER
           MOVE SQ-RSV-DEPART TO RSV-DEPART
           MOVE SQ-RSV-GUESTS TO RSV-GUESTS
           MOVE SQ-RSV-STATUS TO RSV-STATUS
           MOVE SQ-RSV-ROOM TO RSV-ROOM
           MOVE SQ-RSV-RATE-E TO RSV-RATE
           MOVE SQ-RSV-DISC TO RSV-DISC
           MOVE SQ-RSV-DEPOSIT-E TO RSV-DEPOSIT
           MOVE SQ-RSV-POSTED-THRU TO RSV-POSTED-THRU
           MOVE SQ-RSV-BOOKED-ON TO RSV-BOOKED-ON
           MOVE SQ-RSV-NEXT-SEQ TO RSV-NEXT-SEQ
           MOVE SQ-RSV-INVOICED TO RSV-INVOICED
           MOVE ZERO TO RSV-CHANGE-COUNT
           MOVE 'WRITE BIRSV' TO WS-VSAM-WHERE
           WRITE BIRSV-REC
           PERFORM CHECK-VSAM
           ADD 1 TO WS-COUNT (5).

       LOAD-FOLIO-LINES.
           OPEN INPUT FOL-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BIFOL' TO WS-VSAM-WHERE
           OPEN OUTPUT BIFOL-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ FOL-SEED INTO SQ-FOL-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       MOVE SPACES TO BIFOL-REC
                       MOVE SQ-FOL-RESNO TO FOL-RESNO
                       MOVE SQ-FOL-SEQ TO FOL-SEQ
                       MOVE SQ-FOL-DATE TO FOL-DATE
                       MOVE SQ-FOL-CODE TO FOL-CODE
                       MOVE SQ-FOL-DESC TO FOL-DESC
                       MOVE SQ-FOL-AMOUNT-E TO FOL-AMOUNT
                       MOVE SQ-FOL-TAX-E TO FOL-TAX
                       MOVE ZERO TO FOL-CHANGE-COUNT
                       MOVE 'WRITE BIFOL' TO WS-VSAM-WHERE
                       WRITE BIFOL-REC
                       PERFORM CHECK-VSAM
                       ADD 1 TO WS-COUNT (6)
               END-READ
           END-PERFORM
           CLOSE FOL-SEED BIFOL-FILE.

       LOAD-CHARGE-CODES.
           OPEN INPUT CHG-SEED
           PERFORM CHECK-OPEN
           MOVE 'OPEN OUTPUT BICHG' TO WS-VSAM-WHERE
           OPEN OUTPUT BICHG-FILE
           PERFORM CHECK-VSAM
           SET WS-NOT-EOF TO TRUE
           PERFORM UNTIL WS-EOF OR WS-STOPPED
               READ CHG-SEED INTO SQ-CHG-REC
                   AT END
                       SET WS-EOF TO TRUE
                   NOT AT END
                       MOVE SPACES TO BICHG-REC
                       MOVE SQ-CHG-CODE TO CHG-CODE
                       MOVE SQ-CHG-DESC TO CHG-DESC
                       MOVE SQ-CHG-KIND TO CHG-KIND
                       MOVE SQ-CHG-TAXRATE-E TO CHG-TAXRATE
                       MOVE ZERO TO CHG-CHANGE-COUNT
                       MOVE 'WRITE BICHG' TO WS-VSAM-WHERE
                       WRITE BICHG-REC
                       PERFORM CHECK-VSAM
                       ADD 1 TO WS-COUNT (7)
               END-READ
           END-PERFORM
           CLOSE CHG-SEED BICHG-FILE.

      *---------------------------------------------------------------*
      * Shared services.
      *---------------------------------------------------------------*
      * A number without leading spaces or zeros.
       EDIT-NUMBER.
           MOVE ZERO TO WS-LEADING
           INSPECT WS-NUMBER-EDITED TALLYING WS-LEADING
               FOR LEADING SPACE
           MOVE WS-NUMBER-EDITED (WS-LEADING + 1:) TO WS-NUMBER-TEXT.

      * Formats ED-MSG-ID with ED-VALUES through R02 and writes the
      * line to the job log.
       WRITE-MESSAGE.
           SET ED-FORMAT-MESSAGE TO TRUE
           CALL 'BIVR02' USING BIVCEDIT
           WRITE LOG-RECORD FROM ED-MSG-LINE.

       CHECK-OPEN.
           IF WS-SEED-STATUS NOT = '00' AND NOT WS-STOPPED
               DISPLAY 'BIVB01 CANNOT OPEN A SEED FILE, STATUS '
                   WS-SEED-STATUS
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * A WRITE out of key order gives status 21 and a repeated key 22;
      * the first pass rules both out, so any status but 00 is a
      * failure.
       CHECK-VSAM.
           IF WS-VSAM-STATUS NOT = '00' AND NOT WS-STOPPED
               PERFORM VSAM-FAILED
           END-IF.

      * An unexpected file status stops the job with return code 16;
      * the details go to SYSOUT, since the job log holds messages
      * only. Records written so far stay in the clusters.
       VSAM-FAILED.
           DISPLAY 'BIVB01 ' WS-FILE-DETAIL
           MOVE 16 TO WS-RC
           SET WS-STOPPED TO TRUE.
