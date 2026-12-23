       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVB02.
      *****************************************************************
      * BIVB02: Big Iron Inn batch job BJ02 night audit, variant V.
      *
      * Closes business date D of the control record in three phases:
      * 1  booked reservations arriving on or before D become no-shows
      *    with a NOSH line priced like a late cancellation (BR-17);
      * 2  checked-in reservations get the ROOM line of night D
      *    (BR-19); those departing on or before D are only listed
      *    as overdue;
      * 3  the business date moves to D plus one day and the audit
      *    fields of the control record are cleared.
      * Phases 1 and 2 position BIRSV after the restart key with START
      * and read on with READ NEXT, so they run in reservation order.
      * Each processed reservation gets its folio line first and its
      * REWRITE second. Plain VSAM batch has no rollback, so every
      * COMMIT=nnn processed reservations the program marks the
      * interval committed by rewriting the control record with the
      * phase and the last reservation number. A failure inside an
      * interval keeps the updates already made; the next run repeats
      * the interval from the last committed key. The repeat is
      * harmless: a no-show is no longer booked, a night already
      * posted is skipped (BR-19), and a folio line written before a
      * failed REWRITE is found again under its key and kept.
      * Parameters: COMMIT=nnn (1 to 999, default 5) and STOPAFTER=nnn
      * (1 to 999), which stops the job after that many interval
      * commits as a restart test aid.
      * Return codes: 0 done, 12 parameter or environment error, 16
      * STOPAFTER or an unexpected file status, whose details go to
      * SYSOUT. Run BIVJCLOS before this job and BIVJOPEN after it.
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
           SELECT REPORT-FILE ASSIGN TO AUDRPT
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-RPT-STATUS.
           SELECT BICTL-FILE ASSIGN TO BICTL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS DYNAMIC
               RECORD KEY IS CTL-FILE-KEY
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIRSV-FILE ASSIGN TO BIRSV
               ORGANIZATION IS INDEXED
               ACCESS MODE IS DYNAMIC
               RECORD KEY IS RSV-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIFOL-FILE ASSIGN TO BIFOL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS DYNAMIC
               RECORD KEY IS FOL-KEY
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIGST-FILE ASSIGN TO BIGST
               ORGANIZATION IS INDEXED
               ACCESS MODE IS RANDOM
               RECORD KEY IS GST-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BICHG-FILE ASSIGN TO BICHG
               ORGANIZATION IS INDEXED
               ACCESS MODE IS RANDOM
               RECORD KEY IS CHG-CODE
               FILE STATUS IS WS-VSAM-STATUS.
       DATA DIVISION.
       FILE SECTION.
       FD  PARM-FILE RECORDING MODE F.
       01  PARM-RECORD                 PIC X(80).
       FD  LOG-FILE RECORDING MODE F.
       01  LOG-RECORD                  PIC X(100).
       FD  REPORT-FILE RECORDING MODE F.
       01  REPORT-RECORD               PIC X(80).
      * The control record lives in working storage between the reads
      * and rewrites, so its fields stay valid after each REWRITE.
       FD  BICTL-FILE.
       01  BICTL-FILE-REC.
           05  CTL-FILE-KEY            PIC 9(1).
           05  FILLER                  PIC X(39).
       FD  BIRSV-FILE.
       COPY BIVCRSV.
       FD  BIFOL-FILE.
       COPY BIVCFOL.
       FD  BIGST-FILE.
       COPY BIVCGST.
       FD  BICHG-FILE.
       COPY BIVCCHG.
       WORKING-STORAGE SECTION.
       01  WS-STATUS-CODES.
           05  WS-PARM-STATUS          PIC XX.
           05  WS-LOG-STATUS           PIC XX.
           05  WS-RPT-STATUS           PIC XX.
       01  WS-FLAGS.
           05  WS-STOP-FLAG            PIC X         VALUE 'N'.
               88  WS-STOPPED                  VALUE 'Y'.
           05  WS-RECORD-FLAG          PIC X.
               88  WS-RECORD-FOUND             VALUE 'Y'.
               88  WS-NO-MORE-RECORDS          VALUE 'N'.
           05  WS-COMMIT-FLAG          PIC X         VALUE 'N'.
               88  WS-COMMIT-GIVEN             VALUE 'Y'.
           05  WS-STOPAFTER-FLAG       PIC X         VALUE 'N'.
               88  WS-STOPAFTER-GIVEN          VALUE 'Y'.
           05  WS-FINISHED-FLAG        PIC X         VALUE 'N'.
               88  WS-FINISHED                 VALUE 'Y'.
           05  WS-FAILED-FLAG          PIC X         VALUE 'N'.
               88  WS-FAILED                   VALUE 'Y'.
           05  WS-OPENED-FLAG          PIC X         VALUE 'N'.
               88  WS-FILES-OPENED             VALUE 'Y'.
           05  WS-POSTED-FLAG          PIC X.
               88  WS-POSTED                   VALUE 'Y'.
       01  WS-RC                       PIC 9(2)      VALUE ZERO.
       01  WS-PRICER                   PIC X(8)      VALUE 'BIVR01'.
      * The parameter record and its items.
       01  WS-PARM-WORK.
           05  WS-PARM-TEXT            PIC X(80).
           05  WS-PARM-INNER           PIC X(80).
           05  WS-PARM-LEN             PIC 9(3).
           05  WS-PARM-PTR             PIC 9(3).
           05  WS-EQUALS               PIC 9(3).
           05  WS-ITEM                 PIC X(80).
           05  WS-KEYWORD              PIC X(20).
           05  WS-KEY-VALUE            PIC X(20).
           05  WS-VALUE-LEN            PIC 9(3).
           05  WS-VALUE-DIGITS         PIC X(3)      JUSTIFIED RIGHT.
           05  WS-VALUE-NUMBER REDEFINES WS-VALUE-DIGITS
                                       PIC 9(3).
           05  WS-VALUE-OK-FLAG        PIC X.
               88  WS-VALUE-OK                 VALUE 'Y'.
      * Run settings and restart state.
       01  WS-RUN.
           05  WS-COMMIT-SIZE          PIC 9(3)      VALUE 5.
           05  WS-STOP-AFTER           PIC 9(3)      VALUE ZERO.
           05  WS-COMMITS              PIC 9(5)      VALUE ZERO.
           05  WS-OPEN-COUNT           PIC 9(3)      VALUE ZERO.
           05  WS-START-PHASE          PIC 9.
           05  WS-PHASE                PIC 9.
           05  WS-START-KEY            PIC 9(7).
           05  WS-LAST-KEY             PIC 9(7).
           05  WS-ROW-KEY              PIC 9(7).
      * Business date D, the next date, and their ISO forms.
       01  WS-DATES.
           05  WS-BUS-DATE             PIC 9(8).
           05  WS-BUS-ISO              PIC X(10).
           05  WS-NEXT-DATE            PIC 9(8).
           05  WS-NEXT-ISO             PIC X(10).
       01  WS-CHARGES.
           05  WS-NOSH-DESC            PIC X(30).
           05  WS-NOSH-TAXRATE         PIC S9(2)V99  COMP-3.
           05  WS-ROOM-TAXRATE         PIC S9(2)V99  COMP-3.
       01  WS-ROOM-NO                  PIC 9(3).
      * The folio line about to be written; a duplicate key is the
      * same line when key, date and code (bytes 1 to 22) match.
       01  WS-FOL-SAVE                 PIC X(80).
      * Report totals of this run.
       01  WS-TOTALS.
           05  WS-NOSHOW-COUNT         PIC 9(5)      VALUE ZERO.
           05  WS-NIGHT-COUNT          PIC 9(5)      VALUE ZERO.
           05  WS-OVERDUE-COUNT        PIC 9(5)      VALUE ZERO.
           05  WS-TOTAL-NET            PIC S9(9)V99  COMP-3
                                                     VALUE ZERO.
           05  WS-TOTAL-TAX            PIC S9(9)V99  COMP-3
                                                     VALUE ZERO.
       01  WS-EDIT-WORK.
           05  WS-NUMBER-EDITED        PIC Z(6)9.
           05  WS-LEADING              PIC 9(3).
           05  WS-NUMBER-TEXT          PIC X(20).
       01  WS-PAGING.
           05  WS-PAGE-NO              PIC 9(3)      VALUE ZERO.
           05  WS-LINE-NO              PIC 9(3)      VALUE 99.
           05  WS-PAGE-LINES           PIC 9(3)      VALUE 60.
      * Report lines: 80 print positions, carriage control added by
      * the WRITE ... ADVANCING statements.
       01  RL-HEADING.
           05  FILLER                  PIC X(20)     VALUE
               'BJ02  BIG IRON INN  '.
           05  FILLER                  PIC X(27)     VALUE
               'NIGHT AUDIT'.
           05  FILLER                  PIC X(14)     VALUE
               'Business date '.
           05  RL-H-DATE               PIC X(10).
           05  FILLER                  PIC X(6)      VALUE '  Page'.
           05  RL-H-PAGE               PIC ZZ9.
       01  RL-COLUMNS.
           05  FILLER                  PIC X(20)     VALUE
               'Action      Res no  '.
           05  FILLER                  PIC X(26)     VALUE 'Guest'.
           05  FILLER                  PIC X(23)     VALUE
               'Room Code        Amount'.
           05  FILLER                  PIC X(11)     VALUE
               '        Tax'.
       01  RL-DETAIL.
           05  RL-D-ACTION             PIC X(11).
           05  FILLER                  PIC X.
           05  RL-D-RESNO              PIC 9(7).
           05  FILLER                  PIC X.
           05  RL-D-GUEST              PIC X(26).
           05  FILLER                  PIC X.
           05  RL-D-ROOM               PIC X(3).
           05  FILLER                  PIC X.
           05  RL-D-TAIL.
               10  RL-D-CODE           PIC X(4).
               10  FILLER              PIC X(3).
               10  RL-D-AMOUNT         PIC -(7)9.99.
               10  RL-D-TAX            PIC -(7)9.99.
           05  RL-D-OVERDUE REDEFINES RL-D-TAIL.
               10  RL-D-LABEL          PIC X(10).
               10  RL-D-DEPART         PIC X(10).
               10  FILLER              PIC X(9).
       01  RL-TOTALS.
           05  FILLER                  PIC X(8)      VALUE 'No-shows'.
           05  RL-T-NOSHOWS            PIC Z(3)9.
           05  FILLER                  PIC X(14)     VALUE
               '   Room nights'.
           05  RL-T-NIGHTS             PIC Z(3)9.
           05  FILLER                  PIC X(10)     VALUE
               '   Overdue'.
           05  RL-T-OVERDUE            PIC Z(3)9.
           05  FILLER                  PIC X(6)      VALUE '   Net'.
           05  RL-T-NET                PIC -(7)9.99.
           05  FILLER                  PIC X(6)      VALUE '   Tax'.
           05  RL-T-TAX                PIC -(7)9.99.
       01  RL-NEW-DATE.
           05  FILLER                  PIC X(18)     VALUE
               'New business date '.
           05  RL-N-DATE               PIC X(10).
       01  WS-FILE-DETAIL.
           05  FILLER                  PIC X(12)  VALUE 'FILE STATUS '.
           05  WS-VSAM-STATUS          PIC XX.
           05  FILLER                  PIC X(4)      VALUE ' AT '.
           05  WS-VSAM-WHERE           PIC X(30).
       COPY BIVCCTL.
       COPY BIVCPRIC.
       COPY BIVCEDIT.
       PROCEDURE DIVISION.
       MAIN-LINE.
           OPEN OUTPUT LOG-FILE
           IF WS-LOG-STATUS NOT = '00'
               DISPLAY 'BIVB02 CANNOT OPEN JOBLOG, STATUS '
                   WS-LOG-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           PERFORM CHECK-PARAMETER
           IF NOT WS-STOPPED
               PERFORM OPEN-CLUSTERS
           END-IF
           IF NOT WS-STOPPED
               PERFORM READ-CONTROL
           END-IF
           IF NOT WS-STOPPED
               PERFORM READ-CHARGE-CODES
           END-IF
           IF NOT WS-STOPPED
               OPEN OUTPUT REPORT-FILE
               IF WS-RPT-STATUS NOT = '00'
                   DISPLAY 'BIVB02 CANNOT OPEN AUDRPT, STATUS '
                       WS-RPT-STATUS
                   MOVE 12 TO WS-RC
                   SET WS-STOPPED TO TRUE
               END-IF
           END-IF
           IF NOT WS-STOPPED
               MOVE SPACES TO RL-DETAIL
               PERFORM START-OR-RESUME
               IF NOT WS-STOPPED AND WS-START-PHASE < 2
                   PERFORM MARK-NO-SHOWS
               END-IF
               IF NOT WS-STOPPED AND WS-START-PHASE < 3
                   IF WS-START-PHASE < 2
                       MOVE ZERO TO WS-START-KEY
                   END-IF
                   PERFORM POST-ROOM-NIGHTS
               END-IF
               IF NOT WS-STOPPED
                   PERFORM ADVANCE-BUSINESS-DATE
               END-IF
               IF NOT WS-FAILED
                   PERFORM PRINT-TOTALS
               END-IF
               CLOSE REPORT-FILE
           END-IF
           IF WS-FILES-OPENED
               CLOSE BICTL-FILE BIRSV-FILE BIFOL-FILE BIGST-FILE
                     BICHG-FILE
           END-IF
           CLOSE LOG-FILE
           MOVE WS-RC TO RETURN-CODE
           STOP RUN.

      *---------------------------------------------------------------*
      * Parameter, clusters, control record and charge codes.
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
           IF WS-PARM-TEXT = SPACES
               MOVE ZERO TO WS-PARM-LEN
           ELSE
               COMPUTE WS-PARM-LEN = FUNCTION LENGTH
                   (FUNCTION TRIM (WS-PARM-TEXT TRAILING))
           END-IF.

      * COMMIT and STOPAFTER, each at most once, with 1 to 3 digits
      * worth 1 to 999. An item needs exactly one equal sign.
       CHECK-PARAMETER-ITEM.
           MOVE SPACES TO WS-KEYWORD WS-KEY-VALUE
           MOVE ZERO TO WS-EQUALS
           INSPECT WS-ITEM TALLYING WS-EQUALS FOR ALL '='
           UNSTRING WS-ITEM DELIMITED BY '='
               INTO WS-KEYWORD WS-KEY-VALUE
           END-UNSTRING
           PERFORM CHECK-COUNT-VALUE
           IF WS-EQUALS NOT = 1
               MOVE 'N' TO WS-VALUE-OK-FLAG
           END-IF
           EVALUATE WS-KEYWORD
               WHEN 'COMMIT'
                   IF WS-VALUE-OK AND NOT WS-COMMIT-GIVEN
                       MOVE WS-VALUE-NUMBER TO WS-COMMIT-SIZE
                       SET WS-COMMIT-GIVEN TO TRUE
                   ELSE
                       PERFORM REJECT-PARAMETER-ITEM
                   END-IF
               WHEN 'STOPAFTER'
                   IF WS-VALUE-OK AND NOT WS-STOPAFTER-GIVEN
                       MOVE WS-VALUE-NUMBER TO WS-STOP-AFTER
                       SET WS-STOPAFTER-GIVEN TO TRUE
                   ELSE
                       PERFORM REJECT-PARAMETER-ITEM
                   END-IF
               WHEN OTHER
                   PERFORM REJECT-PARAMETER-ITEM
           END-EVALUATE.

       CHECK-COUNT-VALUE.
           MOVE 'N' TO WS-VALUE-OK-FLAG
           MOVE ZERO TO WS-VALUE-LEN
           IF WS-KEY-VALUE NOT = SPACES
               COMPUTE WS-VALUE-LEN = FUNCTION LENGTH
                   (FUNCTION TRIM (WS-KEY-VALUE TRAILING))
           END-IF
           IF WS-VALUE-LEN > 0 AND WS-VALUE-LEN < 4
               IF WS-KEY-VALUE (1:WS-VALUE-LEN) IS NUMERIC
                   MOVE ZEROS TO WS-VALUE-DIGITS
                   MOVE WS-KEY-VALUE (1:WS-VALUE-LEN)
                       TO WS-VALUE-DIGITS
                   INSPECT WS-VALUE-DIGITS REPLACING LEADING SPACE
                       BY ZERO
                   IF WS-VALUE-NUMBER > ZERO
                       SET WS-VALUE-OK TO TRUE
                   END-IF
               END-IF
           END-IF.

       REJECT-PARAMETER-ITEM.
           MOVE 'BI909E' TO ED-MSG-ID
           MOVE SPACES TO ED-VALUES
           MOVE WS-ITEM TO ED-VALUE (1)
           PERFORM WRITE-MESSAGE
           MOVE 12 TO WS-RC
           SET WS-STOPPED TO TRUE.

      * The three updated clusters open I-O, guests and charge codes
      * INPUT. A cluster that cannot be opened is an environment
      * error.
       OPEN-CLUSTERS.
           SET WS-FILES-OPENED TO TRUE
           MOVE 'OPEN I-O BICTL' TO WS-VSAM-WHERE
           OPEN I-O BICTL-FILE
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 'OPEN I-O BIRSV' TO WS-VSAM-WHERE
               OPEN I-O BIRSV-FILE
               PERFORM CHECK-CLUSTER-OPEN
           END-IF
           IF NOT WS-STOPPED
               MOVE 'OPEN I-O BIFOL' TO WS-VSAM-WHERE
               OPEN I-O BIFOL-FILE
               PERFORM CHECK-CLUSTER-OPEN
           END-IF
           IF NOT WS-STOPPED
               MOVE 'OPEN INPUT BIGST' TO WS-VSAM-WHERE
               OPEN INPUT BIGST-FILE
               PERFORM CHECK-CLUSTER-OPEN
           END-IF
           IF NOT WS-STOPPED
               MOVE 'OPEN INPUT BICHG' TO WS-VSAM-WHERE
               OPEN INPUT BICHG-FILE
               PERFORM CHECK-CLUSTER-OPEN
           END-IF.

      * The control record gives D and the restart state; a missing
      * record or date is an environment error.
       READ-CONTROL.
           MOVE 1 TO CTL-FILE-KEY
           MOVE 'READ BICTL' TO WS-VSAM-WHERE
           READ BICTL-FILE INTO BICTL-REC
               KEY IS CTL-FILE-KEY
           END-READ
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   IF CTL-BUS-DATE = ZERO
                       PERFORM STORE-NOT-READY
                   ELSE
                       MOVE CTL-BUS-DATE TO WS-BUS-DATE
                       MOVE WS-BUS-DATE TO ED-DATE
                       SET ED-DATE-FROM-NUMBER TO TRUE
                       CALL 'BIVR02' USING BIVCEDIT
                       MOVE ED-DATE-TEXT TO WS-BUS-ISO
                   END-IF
               WHEN '23'
                   PERFORM STORE-NOT-READY
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

      * The NOSH description and the tax percents of NOSH and ROOM.
       READ-CHARGE-CODES.
           MOVE 'NOSH' TO CHG-CODE
           PERFORM READ-CHARGE-CODE
           IF NOT WS-STOPPED
               MOVE CHG-DESC TO WS-NOSH-DESC
               MOVE CHG-TAXRATE TO WS-NOSH-TAXRATE
               MOVE 'ROOM' TO CHG-CODE
               PERFORM READ-CHARGE-CODE
           END-IF
           IF NOT WS-STOPPED
               MOVE CHG-TAXRATE TO WS-ROOM-TAXRATE
           END-IF.

       READ-CHARGE-CODE.
           MOVE SPACES TO WS-VSAM-WHERE
           STRING 'READ BICHG ' CHG-CODE DELIMITED BY SIZE
               INTO WS-VSAM-WHERE
           END-STRING
           READ BICHG-FILE
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   CONTINUE
               WHEN '23'
                   PERFORM STORE-NOT-READY
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

       STORE-NOT-READY.
           DISPLAY 'BIVB02 THE STORE LACKS ' WS-VSAM-WHERE
           MOVE 12 TO WS-RC
           SET WS-STOPPED TO TRUE.

      *---------------------------------------------------------------*
      * Audit phases.
      *---------------------------------------------------------------*
      * A blank audit state starts a run and commits state R, phase 1
      * and last key zero; state R resumes after the saved phase and
      * last key.
       START-OR-RESUME.
           IF CTL-AUDIT-RUNNING
               MOVE CTL-AUDIT-PHASE TO WS-START-PHASE
               IF WS-START-PHASE = ZERO
                   MOVE 1 TO WS-START-PHASE
               END-IF
               MOVE CTL-AUDIT-LASTKEY TO WS-START-KEY WS-LAST-KEY
               MOVE WS-START-PHASE TO WS-PHASE
               MOVE 'BI905I' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-START-PHASE TO ED-VALUE (1)
               MOVE CTL-AUDIT-LASTKEY TO ED-VALUE (2)
               PERFORM WRITE-MESSAGE
           ELSE
               MOVE 1 TO WS-START-PHASE WS-PHASE
               MOVE ZERO TO WS-START-KEY WS-LAST-KEY
               SET CTL-AUDIT-RUNNING TO TRUE
               PERFORM SAVE-CONTROL
               IF NOT WS-STOPPED
                   MOVE 'BI904I' TO ED-MSG-ID
                   MOVE SPACES TO ED-VALUES
                   MOVE WS-BUS-ISO TO ED-VALUE (1)
                   PERFORM WRITE-MESSAGE
               END-IF
           END-IF.

      * Phase 1 (BR-17): each due booking becomes a no-show with a NOSH
      * line priced like the late cancellation fee of BR-16.
       MARK-NO-SHOWS.
           MOVE 1 TO WS-PHASE
           PERFORM POSITION-RESERVATIONS
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               IF RSV-ST-BOOKED AND RSV-ARRIVAL NOT > WS-BUS-DATE
                   PERFORM MARK-ONE-NO-SHOW
               END-IF
               PERFORM READ-NEXT-RESERVATION
           END-PERFORM
           IF NOT WS-STOPPED AND WS-OPEN-COUNT > ZERO
               PERFORM END-INTERVAL
           END-IF.

       MARK-ONE-NO-SHOW.
           MOVE 'N' TO WS-POSTED-FLAG
           MOVE RSV-NUMBER TO WS-ROW-KEY
           PERFORM READ-GUEST-NAME
           IF NOT WS-STOPPED
               MOVE RSV-ARRIVAL TO PR-FROM
               MOVE WS-NOSH-TAXRATE TO PR-TAXRATE
               PERFORM PRICE-NIGHT
           END-IF
           IF NOT WS-STOPPED
               MOVE WS-BUS-DATE TO FOL-DATE
               MOVE 'NOSH' TO FOL-CODE
               MOVE WS-NOSH-DESC TO FOL-DESC
               PERFORM WRITE-FOLIO-LINE
           END-IF
           IF NOT WS-STOPPED
               SET RSV-ST-NO-SHOW TO TRUE
               PERFORM REWRITE-RESERVATION
           END-IF
           IF NOT WS-STOPPED
               ADD 1 TO WS-NOSHOW-COUNT
               MOVE 'No-show' TO RL-D-ACTION
               MOVE SPACES TO RL-D-ROOM
               MOVE 'NOSH' TO RL-D-CODE
               PERFORM PRINT-POSTED-LINE
               PERFORM COUNT-PROCESSED
           END-IF.

      * Phase 2 (BR-19): night D for every checked-in stay departing
      * after D and not yet posted through D; a stay departing on or
      * before D is listed as overdue and left unchanged.
       POST-ROOM-NIGHTS.
           MOVE 2 TO WS-PHASE
           PERFORM POSITION-RESERVATIONS
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               IF RSV-ST-CHECKED-IN
                   PERFORM CHECK-ONE-STAY
               END-IF
               PERFORM READ-NEXT-RESERVATION
           END-PERFORM
           IF NOT WS-STOPPED AND WS-OPEN-COUNT > ZERO
               PERFORM END-INTERVAL
           END-IF.

       CHECK-ONE-STAY.
           MOVE RSV-ROOM TO WS-ROOM-NO
           IF RSV-DEPART NOT > WS-BUS-DATE
               PERFORM LIST-OVERDUE
           ELSE
               IF RSV-POSTED-THRU < WS-BUS-DATE
                   PERFORM POST-NIGHT
               END-IF
           END-IF.

       LIST-OVERDUE.
           PERFORM READ-GUEST-NAME
           IF NOT WS-STOPPED
               ADD 1 TO WS-OVERDUE-COUNT
               MOVE 'Overdue' TO RL-D-ACTION
               MOVE RSV-NUMBER TO RL-D-RESNO
               MOVE WS-ROOM-NO TO RL-D-ROOM
               MOVE SPACES TO RL-D-OVERDUE
               MOVE 'Departure' TO RL-D-LABEL
               MOVE RSV-DEPART TO ED-DATE
               SET ED-DATE-FROM-NUMBER TO TRUE
               CALL 'BIVR02' USING BIVCEDIT
               MOVE ED-DATE-TEXT TO RL-D-DEPART
               PERFORM PRINT-DETAIL
           END-IF.

       POST-NIGHT.
           MOVE RSV-NUMBER TO WS-ROW-KEY
           PERFORM READ-GUEST-NAME
           IF NOT WS-STOPPED
               MOVE WS-BUS-DATE TO PR-FROM
               MOVE WS-ROOM-TAXRATE TO PR-TAXRATE
               PERFORM PRICE-NIGHT
           END-IF
           IF NOT WS-STOPPED
               MOVE WS-BUS-DATE TO FOL-DATE
               MOVE 'ROOM' TO FOL-CODE
               MOVE SPACES TO FOL-DESC
               STRING 'Room ' WS-ROOM-NO ' night ' WS-BUS-ISO
                   DELIMITED BY SIZE INTO FOL-DESC
               END-STRING
               PERFORM WRITE-FOLIO-LINE
           END-IF
           IF NOT WS-STOPPED
               MOVE WS-BUS-DATE TO RSV-POSTED-THRU
               PERFORM REWRITE-RESERVATION
           END-IF
           IF NOT WS-STOPPED
               ADD 1 TO WS-NIGHT-COUNT
               MOVE 'Room night' TO RL-D-ACTION
               MOVE WS-ROOM-NO TO RL-D-ROOM
               MOVE 'ROOM' TO RL-D-CODE
               PERFORM PRINT-POSTED-LINE
               PERFORM COUNT-PROCESSED
           END-IF.

      * Phase 3: D plus one day becomes the business date and the
      * audit fields are cleared, in one control record rewrite.
       ADVANCE-BUSINESS-DATE.
           COMPUTE WS-NEXT-DATE = FUNCTION DATE-OF-INTEGER
               (FUNCTION INTEGER-OF-DATE (WS-BUS-DATE) + 1)
           MOVE WS-NEXT-DATE TO ED-DATE
           SET ED-DATE-FROM-NUMBER TO TRUE
           CALL 'BIVR02' USING BIVCEDIT
           MOVE ED-DATE-TEXT TO WS-NEXT-ISO
           MOVE WS-NEXT-DATE TO CTL-BUS-DATE
           SET CTL-AUDIT-IDLE TO TRUE
           MOVE ZERO TO WS-PHASE WS-LAST-KEY
           PERFORM SAVE-CONTROL
           IF NOT WS-STOPPED
               SET WS-FINISHED TO TRUE
               MOVE 'BI907I' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-NEXT-ISO TO ED-VALUE (1)
               PERFORM WRITE-MESSAGE
           END-IF.

      *---------------------------------------------------------------*
      * Reservation file access and intervals.
      *---------------------------------------------------------------*
      * Positions BIRSV after the restart key and reads the first
      * reservation; status 23 means no reservation follows the key.
       POSITION-RESERVATIONS.
           SET WS-NO-MORE-RECORDS TO TRUE
           MOVE WS-START-KEY TO RSV-NUMBER
           MOVE 'START BIRSV' TO WS-VSAM-WHERE
           START BIRSV-FILE KEY IS > RSV-NUMBER
           END-START
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   PERFORM READ-NEXT-RESERVATION
               WHEN '23'
                   CONTINUE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

       READ-NEXT-RESERVATION.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRSV' TO WS-VSAM-WHERE
               READ BIRSV-FILE NEXT RECORD
               EVALUATE WS-VSAM-STATUS
                   WHEN '00'
                       SET WS-RECORD-FOUND TO TRUE
                   WHEN '10'
                       CONTINUE
                   WHEN OTHER
                       PERFORM VSAM-FAILED
               END-EVALUATE
           END-IF.

      * The reservation just read takes the next line sequence and the
      * next change count, which wraps from 9999999 to zero. Batch
      * jobs do not check change counters. No alternate key changes.
       REWRITE-RESERVATION.
           ADD 1 TO RSV-NEXT-SEQ
           IF RSV-CHANGE-COUNT = 9999999
               MOVE ZERO TO RSV-CHANGE-COUNT
           ELSE
               ADD 1 TO RSV-CHANGE-COUNT
           END-IF
           MOVE 'REWRITE BIRSV' TO WS-VSAM-WHERE
           REWRITE BIRSV-REC
           IF WS-VSAM-STATUS NOT = '00'
               PERFORM VSAM-FAILED
           END-IF.

      * Writes the next folio line of the reservation just read, with
      * FOL-DATE, FOL-CODE and FOL-DESC set by the caller. A duplicate
      * key with the same date and code is the line a failed interval
      * wrote before its reservation REWRITE, so it is kept as is.
       WRITE-FOLIO-LINE.
           MOVE RSV-NUMBER TO FOL-RESNO
           MOVE RSV-NEXT-SEQ TO FOL-SEQ
           MOVE PR-NET TO FOL-AMOUNT
           MOVE PR-TAX TO FOL-TAX
           MOVE ZERO TO FOL-CHANGE-COUNT
           MOVE BIFOL-REC TO WS-FOL-SAVE
           MOVE 'WRITE BIFOL' TO WS-VSAM-WHERE
           WRITE BIFOL-REC
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   CONTINUE
               WHEN '22'
                   PERFORM CHECK-REPEATED-LINE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE
           IF NOT WS-STOPPED
               ADD PR-NET TO WS-TOTAL-NET
               ADD PR-TAX TO WS-TOTAL-TAX
           END-IF.

       CHECK-REPEATED-LINE.
           MOVE WS-FOL-SAVE TO BIFOL-REC
           MOVE 'READ BIFOL REPEAT' TO WS-VSAM-WHERE
           READ BIFOL-FILE KEY IS FOL-KEY
           END-READ
           IF WS-VSAM-STATUS NOT = '00'
               PERFORM VSAM-FAILED
           ELSE
               IF BIFOL-REC (1:22) NOT = WS-FOL-SAVE (1:22)
                   MOVE '22' TO WS-VSAM-STATUS
                   MOVE 'WRITE BIFOL OTHER LINE' TO WS-VSAM-WHERE
                   PERFORM VSAM-FAILED
               END-IF
           END-IF.

       COUNT-PROCESSED.
           ADD 1 TO WS-OPEN-COUNT
           MOVE WS-ROW-KEY TO WS-LAST-KEY
           IF WS-OPEN-COUNT NOT < WS-COMMIT-SIZE
               PERFORM END-INTERVAL
           END-IF.

      * An interval commit rewrites the control record with the phase
      * and last key after the interval's updates; STOPAFTER counts
      * only these commits.
       END-INTERVAL.
           PERFORM SAVE-CONTROL
           IF NOT WS-STOPPED
               MOVE ZERO TO WS-OPEN-COUNT
               ADD 1 TO WS-COMMITS
               IF WS-STOP-AFTER > ZERO
                  AND WS-COMMITS NOT < WS-STOP-AFTER
                   MOVE 'BI908S' TO ED-MSG-ID
                   MOVE SPACES TO ED-VALUES
                   MOVE WS-COMMITS TO WS-NUMBER-EDITED
                   PERFORM EDIT-NUMBER
                   MOVE WS-NUMBER-TEXT TO ED-VALUE (1)
                   PERFORM WRITE-MESSAGE
                   MOVE 16 TO WS-RC
                   SET WS-STOPPED TO TRUE
               END-IF
           END-IF.

      * Rewrites the control record with the audit fields, the
      * business date and the next change count. This rewrite is the
      * commit point of the interval.
       SAVE-CONTROL.
           MOVE WS-PHASE TO CTL-AUDIT-PHASE
           MOVE WS-LAST-KEY TO CTL-AUDIT-LASTKEY
           IF CTL-CHANGE-COUNT = 9999999
               MOVE ZERO TO CTL-CHANGE-COUNT
           ELSE
               ADD 1 TO CTL-CHANGE-COUNT
           END-IF
           MOVE 'REWRITE BICTL' TO WS-VSAM-WHERE
           REWRITE BICTL-FILE-REC FROM BICTL-REC
           IF WS-VSAM-STATUS NOT = '00'
               PERFORM VSAM-FAILED
           END-IF.

      * Prices night PR-FROM of the reservation just read through R01,
      * called dynamically so a pricing change needs no relink.
       PRICE-NIGHT.
           SET PR-PRICE-NIGHT TO TRUE
           MOVE RSV-RATE TO PR-RATE
           MOVE RSV-DISC TO PR-DISC
           MOVE ZERO TO PR-TO
           CALL WS-PRICER USING BIVCPRIC
           IF NOT PR-RC-OK
               DISPLAY 'BIVB02 R01 REJECTED RESERVATION ' RSV-NUMBER
               MOVE 16 TO WS-RC
               SET WS-FAILED TO TRUE
               SET WS-STOPPED TO TRUE
           END-IF.

      *---------------------------------------------------------------*
      * Report.
      *---------------------------------------------------------------*
      * A no-show or room night line with the amounts just posted; the
      * guest column was filled before the updates.
       PRINT-POSTED-LINE.
           MOVE WS-ROW-KEY TO RL-D-RESNO
           MOVE PR-NET TO RL-D-AMOUNT
           MOVE PR-TAX TO RL-D-TAX
           PERFORM PRINT-DETAIL.

      * The guest column shows the last name, a comma and the first
      * name, cut to the column width.
       READ-GUEST-NAME.
           MOVE RSV-GUEST TO GST-NUMBER
           MOVE 'READ BIGST' TO WS-VSAM-WHERE
           READ BIGST-FILE
           MOVE SPACES TO RL-D-GUEST
           IF WS-VSAM-STATUS = '00'
               STRING FUNCTION TRIM (GST-LAST TRAILING) ', '
                      FUNCTION TRIM (GST-FIRST TRAILING)
                   DELIMITED BY SIZE INTO RL-D-GUEST
               END-STRING
           ELSE
               PERFORM VSAM-FAILED
           END-IF.

       PRINT-DETAIL.
           IF WS-LINE-NO NOT < WS-PAGE-LINES
               PERFORM PRINT-HEADINGS
           END-IF
           WRITE REPORT-RECORD FROM RL-DETAIL AFTER ADVANCING 1 LINE
           ADD 1 TO WS-LINE-NO
           MOVE SPACES TO RL-DETAIL.

       PRINT-HEADINGS.
           ADD 1 TO WS-PAGE-NO
           MOVE WS-PAGE-NO TO RL-H-PAGE
           MOVE WS-BUS-ISO TO RL-H-DATE
           WRITE REPORT-RECORD FROM RL-HEADING AFTER ADVANCING PAGE
           MOVE SPACES TO REPORT-RECORD
           WRITE REPORT-RECORD AFTER ADVANCING 1 LINE
           WRITE REPORT-RECORD FROM RL-COLUMNS AFTER ADVANCING 1 LINE
           MOVE 3 TO WS-LINE-NO.

      * The totals of this run's own actions; a finished run adds the
      * new business date. A failed run prints no totals, since its
      * open interval is repeated by the next run.
       PRINT-TOTALS.
           IF WS-LINE-NO > WS-PAGE-LINES - 3
               PERFORM PRINT-HEADINGS
           END-IF
           MOVE WS-NOSHOW-COUNT TO RL-T-NOSHOWS
           MOVE WS-NIGHT-COUNT TO RL-T-NIGHTS
           MOVE WS-OVERDUE-COUNT TO RL-T-OVERDUE
           MOVE WS-TOTAL-NET TO RL-T-NET
           MOVE WS-TOTAL-TAX TO RL-T-TAX
           MOVE SPACES TO REPORT-RECORD
           WRITE REPORT-RECORD AFTER ADVANCING 1 LINE
           WRITE REPORT-RECORD FROM RL-TOTALS AFTER ADVANCING 1 LINE
           ADD 2 TO WS-LINE-NO
           IF WS-FINISHED
               MOVE WS-NEXT-ISO TO RL-N-DATE
               WRITE REPORT-RECORD FROM RL-NEW-DATE
                   AFTER ADVANCING 1 LINE
               ADD 1 TO WS-LINE-NO
           END-IF.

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

       CHECK-CLUSTER-OPEN.
           IF WS-VSAM-STATUS NOT = '00'
               DISPLAY 'BIVB02 ' WS-FILE-DETAIL
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * An unexpected file status stops the job with return code 16;
      * the details go to SYSOUT, since the job log holds messages
      * only. The updates of the open interval stay, and the next run
      * repeats that interval from the last committed key.
       VSAM-FAILED.
           DISPLAY 'BIVB02 ' WS-FILE-DETAIL
           MOVE 16 TO WS-RC
           SET WS-FAILED TO TRUE
           SET WS-STOPPED TO TRUE.
