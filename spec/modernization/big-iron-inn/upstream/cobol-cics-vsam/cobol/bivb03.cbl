       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVB03.
      *****************************************************************
      * BIVB03: Big Iron Inn batch job BJ03 arrivals and occupancy
      * report, variant V.
      *
      * Lists the arrivals of a period and the occupancy of every room
      * type on every night of it. The room types and their capacity
      * come from one pass over BIRTY and BIROM. The input procedure
      * of the SORT starts BIRSV at the first arrival date through the
      * alternate key RSV-P2-KEY (path BIRSVP2), reads the arrivals
      * of the period in date order, reads the guest of each and
      * releases one sort record. The output procedure walks the dates
      * of the period and the room types in code order, prints the
      * arrivals returned for each pair and closes each type and date
      * with its totals:
      *   occupied   booked(T, D) of BR-07, counted by a browse of the
      *              non-unique key RSV-P3-KEY (path BIRSVP3) from
      *              type T and 14 days before night D;
      *   capacity   capacity(T), rooms of the type in service;
      *   occupancy  occupied over capacity in percent, one decimal.
      * Each date starts a page; a date continued on a new page repeats
      * the headings with (continued) on its date line.
      * Parameters: FROM=CCYYMMDD and TO=CCYYMMDD. FROM defaults to
      * the business date and TO to six days after FROM.
      * Return codes: 0 printed, 8 period out of range (BI913E), 12
      * parameter or environment error, 16 unexpected file status or
      * sort failure, with its details on SYSOUT. The job reads only.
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
           SELECT REPORT-FILE ASSIGN TO ARRRPT
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-RPT-STATUS.
           SELECT BICTL-FILE ASSIGN TO BICTL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS RANDOM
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
               ACCESS MODE IS RANDOM
               RECORD KEY IS GST-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
      * The alternate keys open the paths through DD names BIRSV1
      * (BIRSVP2) and BIRSV2 (BIRSVP3), in the order declared here.
           SELECT BIRSV-FILE ASSIGN TO BIRSV
               ORGANIZATION IS INDEXED
               ACCESS MODE IS DYNAMIC
               RECORD KEY IS RSV-NUMBER
               ALTERNATE RECORD KEY IS RSV-P2-KEY
               ALTERNATE RECORD KEY IS RSV-P3-KEY WITH DUPLICATES
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT SORT-FILE ASSIGN TO SORTWK01.
       DATA DIVISION.
       FILE SECTION.
       FD  PARM-FILE RECORDING MODE F.
       01  PARM-RECORD                 PIC X(80).
       FD  LOG-FILE RECORDING MODE F.
       01  LOG-RECORD                  PIC X(100).
      * 80 print positions; the WRITE ... ADVANCING statements add the
      * carriage control byte, so the data set has LRECL 81.
       FD  REPORT-FILE RECORDING MODE F.
       01  REPORT-RECORD               PIC X(80).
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
      * One arrival; the key fields hold only digits and upper-case
      * letters, so the order is the same in EBCDIC and ASCII.
       SD  SORT-FILE.
       01  SORT-RECORD.
           05  SR-ARRIVAL              PIC 9(8).
           05  SR-TYPE                 PIC X(3).
           05  SR-RESNO                PIC 9(7).
           05  SR-GUEST                PIC X(30).
           05  SR-NIGHTS               PIC 9(3).
           05  SR-GUESTS               PIC 9.
           05  SR-STATUS               PIC X.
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
           05  WS-SORT-END-FLAG        PIC X         VALUE 'N'.
               88  WS-SORT-END                 VALUE 'Y'.
           05  WS-FROM-FLAG            PIC X         VALUE 'N'.
               88  WS-FROM-GIVEN               VALUE 'Y'.
           05  WS-TO-FLAG              PIC X         VALUE 'N'.
               88  WS-TO-GIVEN                 VALUE 'Y'.
           05  WS-CONT-FLAG            PIC X         VALUE 'N'.
               88  WS-CONTINUED                VALUE 'Y'.
           05  WS-OPEN-FLAG            PIC X         VALUE 'N'.
               88  WS-CLUSTERS-OPEN            VALUE 'Y'.
           05  WS-TYPE-FLAG            PIC X.
               88  WS-TYPE-KNOWN               VALUE 'Y'.
       01  WS-RC                       PIC 9(2)      VALUE ZERO.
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
           05  WS-VALUE-DATE           PIC 9(8).
           05  WS-VALUE-OK-FLAG        PIC X.
               88  WS-VALUE-OK                 VALUE 'Y'.
      * Dates as CCYYMMDD numbers, ISO texts and day numbers.
       01  WS-DATES.
           05  WS-BUS-DATE             PIC 9(8).
           05  WS-BUS-ISO              PIC X(10).
           05  WS-FROM-DATE            PIC 9(8).
           05  WS-FROM-ISO             PIC X(10).
           05  WS-TO-DATE              PIC 9(8).
           05  WS-TO-ISO               PIC X(10).
           05  WS-NIGHT-DATE           PIC 9(8).
           05  WS-NIGHT-ISO            PIC X(10).
           05  WS-DATE-WORK            PIC 9(8).
           05  WS-DAY                  PIC 9(7).
           05  WS-LAST-DAY             PIC 9(7).
      * A stay lasts at most 14 nights (BR-03), so a stay including a
      * night arrived at most this many days before it.
       01  WS-LONGEST-STAY             PIC 9(2)      VALUE 14.
       01  WS-OCCUPIED                 PIC 9(5).
      * The room types in code order with their capacity.
       01  WS-TYPE-TABLE.
           05  WS-TYPE-COUNT           PIC 9(3)      VALUE ZERO.
           05  WS-TYPE-MAX             PIC 9(3)      VALUE 100.
           05  WS-TYPE-ENTRY OCCURS 100 TIMES INDEXED BY WS-TX.
               10  WS-TT-CODE          PIC X(3).
               10  WS-TT-CAPACITY      PIC 9(5).
      * Totals of the type group, the date and the period.
       01  WS-TOTALS.
           05  WS-TOTAL-SET OCCURS 3 TIMES.
               10  WS-T-ARRIVALS       PIC 9(5).
               10  WS-T-GUESTS         PIC 9(5).
               10  WS-T-OCCUPIED       PIC 9(5).
               10  WS-T-CAPACITY       PIC 9(5).
       01  WS-TOTAL-INDEXES.
           05  WS-TYPE-SET             PIC 9         VALUE 1.
           05  WS-DATE-SET             PIC 9         VALUE 2.
           05  WS-PERIOD-SET           PIC 9         VALUE 3.
           05  WS-SET                  PIC 9.
       01  WS-PERCENT                  PIC 9(3)V9.
       01  WS-PAGING.
           05  WS-PAGE-NO              PIC 9(3)      VALUE ZERO.
           05  WS-LINE-NO              PIC 9(3)      VALUE ZERO.
           05  WS-PAGE-LINES           PIC 9(3)      VALUE 60.
       01  WS-PRINT-LINE               PIC X(80).
      * Report lines of the BJ03 layout.
       01  RL-HEADING.
           05  FILLER                  PIC X(20)     VALUE
               'BJ03  BIG IRON INN  '.
           05  FILLER                  PIC X(27)     VALUE
               'ARRIVALS AND OCCUPANCY'.
           05  FILLER                  PIC X(14)     VALUE
               'Business date '.
           05  RL-H-DATE               PIC X(10).
           05  FILLER                  PIC X(6)      VALUE '  Page'.
           05  RL-H-PAGE               PIC ZZ9.
       01  RL-PERIOD.
           05  FILLER                  PIC X(7)      VALUE 'Period '.
           05  RL-P-FROM               PIC X(10).
           05  FILLER                  PIC X(4)      VALUE ' to '.
           05  RL-P-TO                 PIC X(10).
           05  FILLER                  PIC X(49)     VALUE SPACES.
       01  RL-DATE-LINE.
           05  FILLER                  PIC X(5)      VALUE 'Date '.
           05  RL-DL-DATE              PIC X(10).
           05  FILLER                  PIC X         VALUE SPACE.
           05  RL-DL-CONT              PIC X(11).
           05  FILLER                  PIC X(53)     VALUE SPACES.
       01  RL-COLUMNS.
           05  FILLER                  PIC X(44)     VALUE
               'Type Res no  Guest'.
           05  FILLER                  PIC X(36)     VALUE
               'Nights Guests Status'.
       01  RL-DETAIL.
           05  RL-D-TYPE               PIC X(3).
           05  FILLER                  PIC X(2).
           05  RL-D-RESNO              PIC 9(7).
           05  FILLER                  PIC X.
           05  RL-D-GUEST              PIC X(30).
           05  RL-D-NIGHTS             PIC Z(6)9.
           05  RL-D-GUESTS             PIC Z(6)9.
           05  FILLER                  PIC X.
           05  RL-D-STATUS             PIC X(11).
           05  FILLER                  PIC X(11).
       01  RL-TOTAL.
           05  FILLER                  PIC X(5)      VALUE SPACES.
           05  RL-T-LABEL              PIC X(13).
           05  FILLER                  PIC X(8)      VALUE 'Arrivals'.
           05  RL-T-ARRIVALS           PIC Z(3)9.
           05  FILLER                  PIC X(7)      VALUE ' Guests'.
           05  RL-T-GUESTS             PIC Z(3)9.
           05  FILLER                  PIC X(9)      VALUE ' Occupied'.
           05  RL-T-OCCUPIED           PIC Z(3)9.
           05  FILLER                  PIC X(3)      VALUE ' of'.
           05  RL-T-CAPACITY           PIC Z(3)9.
           05  FILLER                  PIC X(11)     VALUE
               ' Occupancy '.
           05  RL-T-PERCENT            PIC ZZ9.9.
           05  FILLER                  PIC X(3)      VALUE '%'.
       01  WS-FILE-DETAIL.
           05  FILLER                  PIC X(12)  VALUE 'FILE STATUS '.
           05  WS-VSAM-STATUS          PIC XX.
           05  FILLER                  PIC X(4)      VALUE ' AT '.
           05  WS-VSAM-WHERE           PIC X(30).
       COPY BIVCEDIT.
       PROCEDURE DIVISION.
       MAIN-CONTROL SECTION.
       MAIN-LINE.
           OPEN OUTPUT LOG-FILE
           IF WS-LOG-STATUS NOT = '00'
               DISPLAY 'BIVB03 CANNOT OPEN JOBLOG, STATUS '
                   WS-LOG-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           PERFORM CHECK-PARAMETER
           IF NOT WS-STOPPED
               PERFORM READ-CONTROL
           END-IF
           IF NOT WS-STOPPED
               PERFORM CHECK-PERIOD
           END-IF
           IF NOT WS-STOPPED
               PERFORM LOAD-ROOM-TYPES
           END-IF
           IF NOT WS-STOPPED
               PERFORM COUNT-CAPACITY
           END-IF
           IF NOT WS-STOPPED
               PERFORM OPEN-READ-CLUSTERS
           END-IF
           IF NOT WS-STOPPED
               OPEN OUTPUT REPORT-FILE
               IF WS-RPT-STATUS NOT = '00'
                   DISPLAY 'BIVB03 CANNOT OPEN ARRRPT, STATUS '
                       WS-RPT-STATUS
                   MOVE 12 TO WS-RC
                   SET WS-STOPPED TO TRUE
               END-IF
           END-IF
           IF NOT WS-STOPPED
               SORT SORT-FILE
                   ON ASCENDING KEY SR-ARRIVAL SR-TYPE SR-RESNO
                   INPUT PROCEDURE IS SELECT-ARRIVALS
                   OUTPUT PROCEDURE IS PRINT-REPORT
               IF SORT-RETURN NOT = ZERO
                   DISPLAY 'BIVB03 SORT ENDED WITH SORT-RETURN '
                       SORT-RETURN
                   MOVE 16 TO WS-RC
               END-IF
               CLOSE REPORT-FILE
           END-IF
           IF WS-CLUSTERS-OPEN
               CLOSE BIRSV-FILE BIGST-FILE
           END-IF
           CLOSE LOG-FILE
           MOVE WS-RC TO RETURN-CODE
           STOP RUN.

      *---------------------------------------------------------------*
      * Input procedure: one sort record per arrival of the period,
      * read in arrival date order through RSV-P2-KEY.
      *---------------------------------------------------------------*
       SELECT-ARRIVALS SECTION.
       SELECT-ARRIVALS-RUN.
           MOVE WS-FROM-DATE TO RSV-P2-ARRIVAL
           MOVE ZERO TO RSV-P2-NUMBER
           MOVE 'START BIRSV BY P2' TO WS-VSAM-WHERE
           START BIRSV-FILE KEY IS NOT < RSV-P2-KEY
           PERFORM CHECK-START
           IF WS-RECORD-FOUND
               PERFORM READ-NEXT-RESERVATION
           END-IF
           PERFORM UNTIL WS-NO-MORE-RECORDS
                      OR RSV-P2-ARRIVAL > WS-TO-DATE
               IF RSV-ST-OPEN OR RSV-ST-NO-SHOW
                   PERFORM RELEASE-ARRIVAL
               END-IF
               PERFORM READ-NEXT-RESERVATION
           END-PERFORM.

      *---------------------------------------------------------------*
      * Output procedure: dates, type groups and totals.
      *---------------------------------------------------------------*
       PRINT-REPORT SECTION.
       PRINT-REPORT-RUN.
           IF NOT WS-STOPPED
               PERFORM RETURN-ARRIVAL
               MOVE WS-PERIOD-SET TO WS-SET
               PERFORM CLEAR-TOTALS
               COMPUTE WS-DAY = FUNCTION INTEGER-OF-DATE (WS-FROM-DATE)
               COMPUTE WS-LAST-DAY =
                   FUNCTION INTEGER-OF-DATE (WS-TO-DATE)
               PERFORM PRINT-ONE-DATE
                   UNTIL WS-DAY > WS-LAST-DAY OR WS-STOPPED
           END-IF
           IF NOT WS-STOPPED
               MOVE SPACES TO WS-PRINT-LINE
               PERFORM PRINT-LINE
               MOVE 'Period total' TO RL-T-LABEL
               MOVE WS-PERIOD-SET TO WS-SET
               PERFORM PRINT-TOTAL
               MOVE '*** End of report ***' TO WS-PRINT-LINE
               PERFORM PRINT-LINE
           END-IF.

      *---------------------------------------------------------------*
      * Services of the main line and both procedures.
      *---------------------------------------------------------------*
       SERVICES SECTION.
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

      * FROM and TO, each at most once, with a valid CCYYMMDD date. An
      * item needs exactly one equal sign.
       CHECK-PARAMETER-ITEM.
           MOVE SPACES TO WS-KEYWORD WS-KEY-VALUE
           MOVE ZERO TO WS-EQUALS
           INSPECT WS-ITEM TALLYING WS-EQUALS FOR ALL '='
           UNSTRING WS-ITEM DELIMITED BY '='
               INTO WS-KEYWORD WS-KEY-VALUE
           END-UNSTRING
           PERFORM CHECK-DATE-VALUE
           IF WS-EQUALS NOT = 1
               MOVE 'N' TO WS-VALUE-OK-FLAG
           END-IF
           EVALUATE WS-KEYWORD
               WHEN 'FROM'
                   IF WS-VALUE-OK AND NOT WS-FROM-GIVEN
                       MOVE WS-VALUE-DATE TO WS-FROM-DATE
                       SET WS-FROM-GIVEN TO TRUE
                   ELSE
                       PERFORM REJECT-PARAMETER-ITEM
                   END-IF
               WHEN 'TO'
                   IF WS-VALUE-OK AND NOT WS-TO-GIVEN
                       MOVE WS-VALUE-DATE TO WS-TO-DATE
                       SET WS-TO-GIVEN TO TRUE
                   ELSE
                       PERFORM REJECT-PARAMETER-ITEM
                   END-IF
               WHEN OTHER
                   PERFORM REJECT-PARAMETER-ITEM
           END-EVALUATE.

      * Exactly eight digits forming a valid Gregorian date.
       CHECK-DATE-VALUE.
           MOVE 'N' TO WS-VALUE-OK-FLAG
           MOVE ZERO TO WS-VALUE-LEN WS-VALUE-DATE
           IF WS-KEY-VALUE NOT = SPACES
               COMPUTE WS-VALUE-LEN = FUNCTION LENGTH
                   (FUNCTION TRIM (WS-KEY-VALUE TRAILING))
           END-IF
           IF WS-VALUE-LEN = 8
               IF WS-KEY-VALUE (1:8) IS NUMERIC
                   MOVE WS-KEY-VALUE (1:8) TO WS-VALUE-DATE
                   IF FUNCTION TEST-DATE-YYYYMMDD (WS-VALUE-DATE)
                       = ZERO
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

      * The control record gives the business date; a missing record
      * or date is an environment error.
       READ-CONTROL.
           MOVE 'OPEN INPUT BICTL' TO WS-VSAM-WHERE
           OPEN INPUT BICTL-FILE
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 1 TO CTL-KEY
               MOVE 'READ BICTL' TO WS-VSAM-WHERE
               READ BICTL-FILE
               EVALUATE TRUE
                   WHEN WS-VSAM-STATUS = '23'
                       PERFORM STORE-NOT-READY
                   WHEN WS-VSAM-STATUS NOT = '00'
                       PERFORM VSAM-FAILED
                   WHEN CTL-BUS-DATE = ZERO
                       PERFORM STORE-NOT-READY
                   WHEN OTHER
                       MOVE CTL-BUS-DATE TO WS-BUS-DATE WS-DATE-WORK
                       PERFORM DATE-TO-ISO
                       MOVE ED-DATE-TEXT TO WS-BUS-ISO
               END-EVALUATE
               CLOSE BICTL-FILE
           END-IF.

       STORE-NOT-READY.
           DISPLAY 'BIVB03 THE STORE LACKS ' WS-VSAM-WHERE
           MOVE 12 TO WS-RC
           SET WS-STOPPED TO TRUE.

      * Applies the defaults, then checks that the period starts on or
      * after the business date and ends on or after its start.
       CHECK-PERIOD.
           IF NOT WS-FROM-GIVEN
               MOVE WS-BUS-DATE TO WS-FROM-DATE
           END-IF
           IF NOT WS-TO-GIVEN
               COMPUTE WS-TO-DATE = FUNCTION DATE-OF-INTEGER
                   (FUNCTION INTEGER-OF-DATE (WS-FROM-DATE) + 6)
           END-IF
           IF WS-FROM-DATE < WS-BUS-DATE OR WS-TO-DATE < WS-FROM-DATE
               MOVE 'BI913E' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               PERFORM WRITE-MESSAGE
               MOVE 8 TO WS-RC
               SET WS-STOPPED TO TRUE
           ELSE
               MOVE WS-FROM-DATE TO WS-DATE-WORK
               PERFORM DATE-TO-ISO
               MOVE ED-DATE-TEXT TO WS-FROM-ISO
               MOVE WS-TO-DATE TO WS-DATE-WORK
               PERFORM DATE-TO-ISO
               MOVE ED-DATE-TEXT TO WS-TO-ISO
           END-IF.

      * The room types in code order, each with zero capacity so far.
       LOAD-ROOM-TYPES.
           MOVE 'OPEN INPUT BIRTY' TO WS-VSAM-WHERE
           OPEN INPUT BIRTY-FILE
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRTY' TO WS-VSAM-WHERE
               READ BIRTY-FILE NEXT RECORD
               PERFORM CHECK-READ
               PERFORM UNTIL WS-NO-MORE-RECORDS
                   IF WS-TYPE-COUNT NOT < WS-TYPE-MAX
                       DISPLAY 'BIVB03 MORE ROOM TYPES THAN '
                           WS-TYPE-MAX
                       MOVE 12 TO WS-RC
                       SET WS-STOPPED TO TRUE
                       SET WS-NO-MORE-RECORDS TO TRUE
                   ELSE
                       ADD 1 TO WS-TYPE-COUNT
                       SET WS-TX TO WS-TYPE-COUNT
                       MOVE RTY-CODE TO WS-TT-CODE (WS-TX)
                       MOVE ZERO TO WS-TT-CAPACITY (WS-TX)
                       READ BIRTY-FILE NEXT RECORD
                       PERFORM CHECK-READ
                   END-IF
               END-PERFORM
               CLOSE BIRTY-FILE
           END-IF.

      * capacity(T) of BR-07: one pass over the rooms adds every room
      * in service to the capacity of its type.
       COUNT-CAPACITY.
           MOVE 'OPEN INPUT BIROM' TO WS-VSAM-WHERE
           OPEN INPUT BIROM-FILE
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIROM' TO WS-VSAM-WHERE
               READ BIROM-FILE NEXT RECORD
               PERFORM CHECK-READ
               PERFORM UNTIL WS-NO-MORE-RECORDS
                   IF ROM-IN-SERVICE
                       SET WS-TX TO 1
                       SEARCH WS-TYPE-ENTRY
                           AT END CONTINUE
                           WHEN WS-TX > WS-TYPE-COUNT
                               CONTINUE
                           WHEN WS-TT-CODE (WS-TX) = ROM-TYPE
                               ADD 1 TO WS-TT-CAPACITY (WS-TX)
                       END-SEARCH
                   END-IF
                   READ BIROM-FILE NEXT RECORD
                   PERFORM CHECK-READ
               END-PERFORM
               CLOSE BIROM-FILE
           END-IF.

      * The reservations and guests stay open through both procedures.
       OPEN-READ-CLUSTERS.
           MOVE 'OPEN INPUT BIRSV' TO WS-VSAM-WHERE
           OPEN INPUT BIRSV-FILE
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 'OPEN INPUT BIGST' TO WS-VSAM-WHERE
               OPEN INPUT BIGST-FILE
               IF WS-VSAM-STATUS = '00'
                   SET WS-CLUSTERS-OPEN TO TRUE
               ELSE
                   CLOSE BIRSV-FILE
                   PERFORM CHECK-CLUSTER-OPEN
               END-IF
           END-IF.

       READ-NEXT-RESERVATION.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRSV' TO WS-VSAM-WHERE
               READ BIRSV-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * The sort record of an arrival: the nights of the stay (BR-02)
      * and the display name of its guest. Arrivals of an unknown room
      * type or guest are left out, as the type walk could not place
      * them.
       RELEASE-ARRIVAL.
           SET WS-TX TO 1
           MOVE 'N' TO WS-TYPE-FLAG
           SEARCH WS-TYPE-ENTRY
               AT END CONTINUE
               WHEN WS-TX > WS-TYPE-COUNT
                   CONTINUE
               WHEN WS-TT-CODE (WS-TX) = RSV-TYPE
                   SET WS-TYPE-KNOWN TO TRUE
           END-SEARCH
           IF WS-TYPE-KNOWN
               MOVE RSV-GUEST TO GST-NUMBER
               MOVE 'READ BIGST' TO WS-VSAM-WHERE
               READ BIGST-FILE
               EVALUATE WS-VSAM-STATUS
                   WHEN '00'
                       PERFORM BUILD-SORT-RECORD
                       RELEASE SORT-RECORD
                   WHEN '23'
                       CONTINUE
                   WHEN OTHER
                       PERFORM VSAM-FAILED
               END-EVALUATE
           END-IF.

       BUILD-SORT-RECORD.
           MOVE RSV-ARRIVAL TO SR-ARRIVAL
           MOVE ZERO TO SR-NIGHTS
           IF RSV-DEPART > RSV-ARRIVAL
               COMPUTE SR-NIGHTS =
                   FUNCTION INTEGER-OF-DATE (RSV-DEPART)
                 - FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
           END-IF
           MOVE RSV-TYPE TO SR-TYPE
           MOVE RSV-NUMBER TO SR-RESNO
           MOVE RSV-GUESTS TO SR-GUESTS
           MOVE RSV-STATUS TO SR-STATUS
           MOVE SPACES TO SR-GUEST
           STRING FUNCTION TRIM (GST-LAST TRAILING) ', '
                  FUNCTION TRIM (GST-FIRST TRAILING)
               DELIMITED BY SIZE INTO SR-GUEST
           END-STRING.

       RETURN-ARRIVAL.
           RETURN SORT-FILE
               AT END SET WS-SORT-END TO TRUE
           END-RETURN.

      * One date: a new page, a group for every room type in code
      * order, and the date total, which adds to the period total.
       PRINT-ONE-DATE.
           COMPUTE WS-NIGHT-DATE = FUNCTION DATE-OF-INTEGER (WS-DAY)
           MOVE WS-NIGHT-DATE TO WS-DATE-WORK
           PERFORM DATE-TO-ISO
           MOVE ED-DATE-TEXT TO WS-NIGHT-ISO
           MOVE WS-DATE-SET TO WS-SET
           PERFORM CLEAR-TOTALS
           MOVE 'N' TO WS-CONT-FLAG
           PERFORM START-PAGE
           PERFORM PRINT-TYPE-GROUP
               VARYING WS-TX FROM 1 BY 1
               UNTIL WS-TX > WS-TYPE-COUNT OR WS-STOPPED
           IF NOT WS-STOPPED
               MOVE 'Date total' TO RL-T-LABEL
               MOVE WS-DATE-SET TO WS-SET
               PERFORM PRINT-TOTAL
               ADD WS-T-ARRIVALS (WS-DATE-SET)
                   TO WS-T-ARRIVALS (WS-PERIOD-SET)
               ADD WS-T-GUESTS (WS-DATE-SET)
                   TO WS-T-GUESTS (WS-PERIOD-SET)
               ADD WS-T-OCCUPIED (WS-DATE-SET)
                   TO WS-T-OCCUPIED (WS-PERIOD-SET)
               ADD WS-T-CAPACITY (WS-DATE-SET)
                   TO WS-T-CAPACITY (WS-PERIOD-SET)
           END-IF
           ADD 1 TO WS-DAY.

      * The arrivals of the date and type, then the type total, which
      * adds to the date total.
       PRINT-TYPE-GROUP.
           MOVE WS-TYPE-SET TO WS-SET
           PERFORM CLEAR-TOTALS
           PERFORM UNTIL WS-SORT-END
                      OR SR-ARRIVAL NOT = WS-NIGHT-DATE
                      OR SR-TYPE NOT = WS-TT-CODE (WS-TX)
               PERFORM PRINT-ARRIVAL
               PERFORM RETURN-ARRIVAL
           END-PERFORM
           PERFORM COUNT-OCCUPIED
           IF NOT WS-STOPPED
               MOVE WS-OCCUPIED TO WS-T-OCCUPIED (WS-TYPE-SET)
               MOVE WS-TT-CAPACITY (WS-TX)
                   TO WS-T-CAPACITY (WS-TYPE-SET)
               MOVE SPACES TO RL-T-LABEL
               STRING 'Type ' WS-TT-CODE (WS-TX)
                   DELIMITED BY SIZE INTO RL-T-LABEL
               END-STRING
               MOVE WS-TYPE-SET TO WS-SET
               PERFORM PRINT-TOTAL
               ADD WS-T-ARRIVALS (WS-TYPE-SET)
                   TO WS-T-ARRIVALS (WS-DATE-SET)
               ADD WS-T-GUESTS (WS-TYPE-SET)
                   TO WS-T-GUESTS (WS-DATE-SET)
               ADD WS-T-OCCUPIED (WS-TYPE-SET)
                   TO WS-T-OCCUPIED (WS-DATE-SET)
               ADD WS-T-CAPACITY (WS-TYPE-SET)
                   TO WS-T-CAPACITY (WS-DATE-SET)
           END-IF.

       PRINT-ARRIVAL.
           MOVE SPACES TO RL-DETAIL
           MOVE SR-TYPE TO RL-D-TYPE
           MOVE SR-RESNO TO RL-D-RESNO
           MOVE SR-GUEST TO RL-D-GUEST
           MOVE SR-NIGHTS TO RL-D-NIGHTS
           MOVE SR-GUESTS TO RL-D-GUESTS
           EVALUATE SR-STATUS
               WHEN 'B'
                   MOVE 'Booked' TO RL-D-STATUS
               WHEN 'I'
                   MOVE 'Checked in' TO RL-D-STATUS
               WHEN 'N'
                   MOVE 'No-show' TO RL-D-STATUS
               WHEN OTHER
                   MOVE SR-STATUS TO RL-D-STATUS
           END-EVALUATE
           MOVE RL-DETAIL TO WS-PRINT-LINE
           PERFORM PRINT-LINE
           ADD 1 TO WS-T-ARRIVALS (WS-TYPE-SET)
           ADD SR-GUESTS TO WS-T-GUESTS (WS-TYPE-SET).

      * booked(T, D) of BR-07: booked or checked-in reservations of
      * the type whose stay includes the night of the date. The browse
      * of RSV-P3-KEY starts at the earliest arrival such a stay can
      * have and ends after the arrivals of the night itself.
       COUNT-OCCUPIED.
           MOVE ZERO TO WS-OCCUPIED
           MOVE WS-TT-CODE (WS-TX) TO RSV-TYPE
           COMPUTE RSV-ARRIVAL = FUNCTION DATE-OF-INTEGER
               (WS-DAY - WS-LONGEST-STAY)
           MOVE 'START BIRSV BY P3' TO WS-VSAM-WHERE
           START BIRSV-FILE KEY IS NOT < RSV-P3-KEY
           PERFORM CHECK-START
           IF WS-RECORD-FOUND
               PERFORM READ-NEXT-RESERVATION
           END-IF
           PERFORM UNTIL WS-NO-MORE-RECORDS
                      OR RSV-TYPE NOT = WS-TT-CODE (WS-TX)
                      OR RSV-ARRIVAL > WS-NIGHT-DATE
               IF RSV-ST-OPEN AND RSV-DEPART > WS-NIGHT-DATE
                   ADD 1 TO WS-OCCUPIED
               END-IF
               PERFORM READ-NEXT-RESERVATION
           END-PERFORM.

       CLEAR-TOTALS.
           MOVE ZERO TO WS-T-ARRIVALS (WS-SET) WS-T-GUESTS (WS-SET)
                        WS-T-OCCUPIED (WS-SET) WS-T-CAPACITY (WS-SET).

      * A total line of set WS-SET under label RL-T-LABEL. Occupancy
      * rounds half away from zero to one decimal (BR-10); zero
      * capacity shows 0.0.
       PRINT-TOTAL.
           MOVE WS-T-ARRIVALS (WS-SET) TO RL-T-ARRIVALS
           MOVE WS-T-GUESTS (WS-SET) TO RL-T-GUESTS
           MOVE WS-T-OCCUPIED (WS-SET) TO RL-T-OCCUPIED
           MOVE WS-T-CAPACITY (WS-SET) TO RL-T-CAPACITY
           IF WS-T-CAPACITY (WS-SET) = ZERO
               MOVE ZERO TO WS-PERCENT
           ELSE
               COMPUTE WS-PERCENT ROUNDED =
                   WS-T-OCCUPIED (WS-SET) * 100
                   / WS-T-CAPACITY (WS-SET)
           END-IF
           MOVE WS-PERCENT TO RL-T-PERCENT
           MOVE RL-TOTAL TO WS-PRINT-LINE
           PERFORM PRINT-LINE.

      * Prints WS-PRINT-LINE; a full page continues the date on a new
      * page with repeated headings.
       PRINT-LINE.
           IF WS-LINE-NO NOT < WS-PAGE-LINES
               SET WS-CONTINUED TO TRUE
               PERFORM START-PAGE
           END-IF
           WRITE REPORT-RECORD FROM WS-PRINT-LINE
               AFTER ADVANCING 1 LINE
           ADD 1 TO WS-LINE-NO.

      * The page heading, the period, the date line and the column
      * headings.
       START-PAGE.
           ADD 1 TO WS-PAGE-NO
           MOVE WS-PAGE-NO TO RL-H-PAGE
           MOVE WS-BUS-ISO TO RL-H-DATE
           MOVE WS-FROM-ISO TO RL-P-FROM
           MOVE WS-TO-ISO TO RL-P-TO
           MOVE WS-NIGHT-ISO TO RL-DL-DATE
           MOVE SPACES TO RL-DL-CONT
           IF WS-CONTINUED
               MOVE '(continued)' TO RL-DL-CONT
           END-IF
           WRITE REPORT-RECORD FROM RL-HEADING AFTER ADVANCING PAGE
           WRITE REPORT-RECORD FROM RL-PERIOD AFTER ADVANCING 1 LINE
           MOVE SPACES TO REPORT-RECORD
           WRITE REPORT-RECORD AFTER ADVANCING 1 LINE
           WRITE REPORT-RECORD FROM RL-DATE-LINE
               AFTER ADVANCING 1 LINE
           WRITE REPORT-RECORD FROM RL-COLUMNS AFTER ADVANCING 1 LINE
           MOVE 5 TO WS-LINE-NO.

      * WS-DATE-WORK as YYYY-MM-DD in ED-DATE-TEXT.
       DATE-TO-ISO.
           MOVE WS-DATE-WORK TO ED-DATE
           SET ED-DATE-FROM-NUMBER TO TRUE
           CALL 'BIVR02' USING BIVCEDIT.

      * Formats ED-MSG-ID with ED-VALUES through R02 and writes the
      * line to the job log.
       WRITE-MESSAGE.
           SET ED-FORMAT-MESSAGE TO TRUE
           CALL 'BIVR02' USING BIVCEDIT
           WRITE LOG-RECORD FROM ED-MSG-LINE.

      * A cluster that cannot be opened is an environment error.
       CHECK-CLUSTER-OPEN.
           IF WS-VSAM-STATUS NOT = '00'
               DISPLAY 'BIVB03 ' WS-FILE-DETAIL
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * Status 23 on START means no record at or after the key.
       CHECK-START.
           SET WS-NO-MORE-RECORDS TO TRUE
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   SET WS-RECORD-FOUND TO TRUE
               WHEN '23'
                   CONTINUE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

      * Status 00 delivers a record, and so does 02, which announces a
      * duplicate of the alternate key read; 10 ends the cluster, and
      * any other status stops the job.
       CHECK-READ.
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
               WHEN '02'
                   SET WS-RECORD-FOUND TO TRUE
               WHEN '10'
                   SET WS-NO-MORE-RECORDS TO TRUE
               WHEN OTHER
                   SET WS-NO-MORE-RECORDS TO TRUE
                   PERFORM VSAM-FAILED
           END-EVALUATE.

      * An unexpected file status stops the report with return code
      * 16; the details go to SYSOUT, since the job log holds messages
      * only.
       VSAM-FAILED.
           DISPLAY 'BIVB03 ' WS-FILE-DETAIL
           MOVE 16 TO WS-RC
           SET WS-STOPPED TO TRUE.
