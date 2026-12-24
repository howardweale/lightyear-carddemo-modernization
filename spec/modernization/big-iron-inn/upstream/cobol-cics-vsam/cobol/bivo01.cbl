       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO01.
      *****************************************************************
      * BIVO01: Big Iron Inn room availability F01, variant V.
      * Transaction BV01, screen BI01A in mapset BIVM01.
      *
      * Lists the room types with a free room on every night of a
      * stay, and starts a booking from the list. Pseudo-
      * conversational: every task ends with RETURN TRANSID BV01 and
      * the context area BIVCCOMM; CA-INPUT keeps the last input and
      * the list on the screen.
      * - First entry (EIBCALEN zero, or an area that another program
      *   passed by XCTL): the screen comes up empty.
      * - Enter: checks the stay (BR-03 to BR-05) and the guests, then
      *   browses BIRTY in code order and lists up to ten room types
      *   that take that many guests. Per type, the rooms in service
      *   come from a browse of path BIROMP1 with the generic type
      *   key, and the open stays from one browse of path BIRSVP3
      *   from the type and the arrival minus 14 days (BR-07). Free
      *   types show the stay total of BIVR01, called through a data
      *   name (BR-13).
      * - F6: exactly one line marked S, with a free room, opens F02:
      *   XCTL to BIVO02 with the type and the stay in CA-LINK.
      * - F3 returns to the menu BIVO00; F12 clears the screen.
      * - Any other key, Clear and the attention keys included,
      *   rebuilds the screen from the context area with BI002E.
      * The function only reads, so it keeps working while BIVJCLOS
      * holds the files read-only for a batch job (BR-29).
      * An unexpected RESP rolls back and passes control to BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO01'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F01'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI01A'.
      * BIVR01 is called dynamically through this name.
       01  WS-PRICER                   PIC X(8)  VALUE 'BIVR01'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
       01  WS-LIMITS.
           05  WS-MAX-LINES            PIC 9(2)  VALUE 10.
           05  WS-MAX-NIGHTS           PIC 9(2)  VALUE 14.
           05  WS-MAX-LEAD-DAYS        PIC 9(3)  VALUE 365.
      * The screen input and the list, kept in CA-INPUT between tasks.
       01  WS-AVAIL-INPUT.
           05  AI-ARRIVAL              PIC X(10).
           05  AI-DEPART               PIC X(10).
           05  AI-GUESTS               PIC X.
      *    The stay of the list on the screen; no lines, no list.
           05  AI-LIST-ARRIVAL         PIC 9(8).
           05  AI-LIST-DEPART          PIC 9(8).
           05  AI-LIST-GUESTS          PIC 9.
           05  AI-NIGHTS               PIC 9(2).
           05  AI-LINE-COUNT           PIC 9(2).
           05  AI-LINE                 OCCURS 10 TIMES.
               10  AL-SEL              PIC X.
               10  AL-TYPE             PIC X(3).
               10  AL-DESC             PIC X(30).
               10  AL-BEDS             PIC 9.
               10  AL-MAXOCC           PIC 9.
               10  AL-RATE             PIC S9(5)V99 COMP-3.
               10  AL-FREE             PIC 9(3).
               10  AL-TOTAL            PIC S9(7)V99 COMP-3.
      * The checked stay: dates as CCYYMMDD and as day numbers.
       01  WS-STAY.
           05  WS-BUSINESS-DATE        PIC 9(8).
           05  WS-BUSINESS-DAY         PIC 9(7).
           05  WS-ARRIVAL-DATE         PIC 9(8).
           05  WS-ARRIVAL-DAY          PIC 9(7).
           05  WS-DEPART-DATE          PIC 9(8).
           05  WS-DEPART-DAY           PIC 9(7).
           05  WS-NIGHTS               PIC 9(3).
           05  WS-GUESTS               PIC 9.
           05  WS-NIGHT-DAY            PIC 9(7).
       01  WS-COUNTS.
           05  WS-LINE                 PIC 9(2).
           05  WS-FREE                 PIC S9(5).
           05  WS-FREE-LOWEST          PIC S9(5).
           05  WS-FREE-TYPES           PIC 9(2).
           05  WS-MARKED               PIC 9(2).
           05  WS-MARKED-LINE          PIC 9(2).
           05  WS-ROOM-TAXRATE         PIC S9(2)V99 COMP-3.
      * Rooms in service of one type and its open stays per night.
       01  WS-AVAILABILITY.
           05  WS-TYPE-CODE            PIC X(3).
           05  WS-CAPACITY             PIC S9(5) COMP-3.
           05  WS-COVER-FROM           PIC 9(7).
           05  WS-COVER-TO             PIC 9(7).
           05  WS-NIGHT-X              PIC 9(2).
           05  WS-NIGHT-TABLE.
               10  WS-NIGHT-BOOKED     PIC S9(5) COMP-3
                                       OCCURS 14 TIMES.
      * Record keys of the browses; READNEXT returns each key here.
       01  WS-KEYS.
           05  WS-RTY-KEY              PIC X(3).
           05  WS-P1-KEY.
               10  WS-P1-TYPE          PIC X(3).
               10  WS-P1-NUMBER        PIC 9(3).
           05  WS-P3-KEY.
               10  WS-P3-TYPE          PIC X(3).
               10  WS-P3-ARRIVAL       PIC 9(8).
       01  WS-FLAGS.
           05  WS-BROWSE-FILE          PIC X(8).
      *    Started: STARTBR found a record, so ENDBR is due.
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
      *    The room type browse stays open while each line browses
      *    the paths, so it keeps flags of its own.
           05  WS-TYPES-OPEN           PIC X     VALUE 'N'.
               88  WS-TYPES-STARTED            VALUE 'Y'.
               88  WS-TYPES-CLOSED             VALUE 'N'.
           05  WS-TYPES-END            PIC X     VALUE 'N'.
               88  WS-NO-MORE-TYPES            VALUE 'Y'.
               88  WS-MORE-TYPES               VALUE 'N'.
           05  WS-SEND-MODE            PIC X.
               88  WS-SEND-ERASE               VALUE 'E'.
               88  WS-SEND-DATA                VALUE 'D'.
      *    The field in error; a list line also sets WS-ERROR-LINE.
           05  WS-ERROR-FIELD          PIC X.
               88  WS-NO-ERROR                 VALUE SPACE.
               88  WS-ERROR-ARRIVAL            VALUE 'A'.
               88  WS-ERROR-DEPART             VALUE 'D'.
               88  WS-ERROR-GUESTS             VALUE 'G'.
               88  WS-ERROR-SELECTION          VALUE 'S'.
           05  WS-ERROR-LINE           PIC 9(2).
       01  WS-EDITS.
           05  WS-NIGHTS-EDIT          PIC Z9.
           05  WS-RATE-EDIT            PIC ZZ,ZZ9.99.
           05  WS-FREE-EDIT            PIC ZZ9.
           05  WS-TOTAL-EDIT           PIC ZZZ,ZZ9.99.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
       COPY BIVCCTL.
       COPY BIVCRTY.
       COPY BIVCROM.
       COPY BIVCRSV.
       COPY BIVCCHG.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCPRIC.
       COPY BIVCERR.
       COPY BIVM01.
      * The ten list lines of BI01A as a table. The symbolic map holds
      * the fields of one line together, SEL to TOT, after the prefix
      * and the named fields of rows 1 to 5; MSGLINE comes last.
       01  BI01AR REDEFINES BI01AI.
           05  FILLER                  PIC X(70).
           05  MR-LINE                 OCCURS 10 TIMES.
               10  MR-SEL-L            PIC S9(4) COMP.
               10  MR-SEL-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-SEL              PIC X.
               10  MR-TYP-L            PIC S9(4) COMP.
               10  MR-TYP-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-TYP              PIC X(3).
               10  MR-DSC-L            PIC S9(4) COMP.
               10  MR-DSC-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-DSC              PIC X(30).
               10  MR-BED-L            PIC S9(4) COMP.
               10  MR-BED-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-BED              PIC X.
               10  MR-MAX-L            PIC S9(4) COMP.
               10  MR-MAX-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-MAX              PIC X.
               10  MR-RAT-L            PIC S9(4) COMP.
               10  MR-RAT-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-RAT              PIC X(9).
               10  MR-FRE-L            PIC S9(4) COMP.
               10  MR-FRE-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-FRE              PIC X(3).
               10  MR-TOT-L            PIC S9(4) COMP.
               10  MR-TOT-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-TOT              PIC X(10).
           05  FILLER                  PIC X(84).
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       AVAILABILITY-MAIN.
           EXEC CICS HANDLE ABEND PROGRAM('BIVE00') END-EXEC
           IF EIBCALEN = LENGTH OF BIVCCOMM
               MOVE DFHCOMMAREA (1:LENGTH OF BIVCCOMM) TO BIVCCOMM
           ELSE
               INITIALIZE BIVCCOMM
           END-IF
           PERFORM READ-CONTROL
           SET WS-NO-ERROR TO TRUE
           MOVE SPACES TO WS-MESSAGE
           IF EIBCALEN = 0 OR NOT CA-VALID
              OR CA-PROGRAM NOT = WS-PROGRAM
               PERFORM START-AVAILABILITY
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-AVAIL-INPUT)
                 TO WS-AVAIL-INPUT
               PERFORM SET-CONTEXT
               EVALUATE EIBAID
                   WHEN DFHENTER
                       PERFORM SEARCH-AVAILABILITY
                   WHEN DFHPF3
                       PERFORM RETURN-TO-MENU
                   WHEN DFHPF6
                       PERFORM BOOK-SELECTED-TYPE
                   WHEN DFHPF12
                       PERFORM CLEAR-SCREEN
                   WHEN OTHER
                       PERFORM REJECT-KEY
               END-EVALUATE
           END-IF
           PERFORM END-TASK.

      * The task ends here, waiting for the next key of the terminal.
       END-TASK.
           EXEC CICS RETURN TRANSID('BV01')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV01' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * First display: a fresh context and an empty screen. The menu
      * has already reset CA-LINK and CA-PAGING.
       START-AVAILABILITY.
           IF EIBCALEN = 0 OR NOT CA-VALID
               INITIALIZE BIVCCOMM
               SET CA-VALID TO TRUE
           END-IF
           PERFORM SET-CONTEXT
           INITIALIZE CA-COUNTERS
           MOVE SPACES TO CA-INPUT
           PERFORM CLEAR-SCREEN.

       SET-CONTEXT.
           MOVE WS-PROGRAM TO CA-PROGRAM
           MOVE WS-FUNCTION TO CA-FUNCTION
           MOVE WS-SCREEN-ID TO CA-SCREEN
           MOVE WS-BUSINESS-DATE TO CA-BUSINESS-DATE
           MOVE CTL-AUDIT-STATE TO CA-AUDIT-STATE
           SET CA-STATE-ENTRY TO TRUE.

      * BR-01: the business date comes from the control record only.
       READ-CONTROL.
           SET CTL-KEY-FIXED TO TRUE
           EXEC CICS READ FILE('BICTL')
                INTO(BICTL-REC)
                RIDFLD(CTL-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'READ-CONTROL' TO ER-PARAGRAPH
               MOVE 'READ BICTL' TO ER-COMMAND
               MOVE 'BICTL' TO ER-FILE
               MOVE CTL-KEY TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           MOVE CTL-BUS-DATE TO ED-DATE
           SET ED-DATE-FROM-NUMBER TO TRUE
           PERFORM CALL-EDIT-SERVICES
           IF NOT ED-RC-OK OR CTL-BUS-DATE = ZERO
               MOVE 'READ-CONTROL' TO ER-PARAGRAPH
               MOVE 'READ BICTL' TO ER-COMMAND
               MOVE 'CTL-BUS-DATE IS NOT A VALID BUSINESS DATE'
                 TO ER-DETAIL
               PERFORM LEAVE-FOR-ERROR-HANDLER
           END-IF
           MOVE ED-DATE-TEXT TO WS-DATE-TEXT
           MOVE CTL-BUS-DATE TO WS-BUSINESS-DATE
           COMPUTE WS-BUSINESS-DAY =
               FUNCTION INTEGER-OF-DATE (WS-BUSINESS-DATE).

      * F12, and the first display: empty inputs and no list.
       CLEAR-SCREEN.
           INITIALIZE WS-AVAIL-INPUT
           MOVE SPACES TO WS-MESSAGE
           SET WS-NO-ERROR TO TRUE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

       RETURN-TO-MENU.
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID
           EXEC CICS XCTL PROGRAM('BIVO00')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'RETURN-TO-MENU' TO ER-PARAGRAPH
           MOVE 'XCTL BIVO00' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * Clear and attention keys send no data, so the last input and
      * the list come back from the context area.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * The map sends every input with the modified-data tag set, so
      * the inputs return with each key but Clear and the attention
      * keys. Dates, guests and the S column fold to upper case.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI01A') MAPSET('BIVM01')
                INTO(BI01AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE ARRIVALI TO AI-ARRIVAL
                   MOVE DEPARTI TO AI-DEPART
                   MOVE GUESTSI TO AI-GUESTS
                   PERFORM VARYING WS-LINE FROM 1 BY 1
                           UNTIL WS-LINE > AI-LINE-COUNT
                       MOVE MR-SEL (WS-LINE) TO AL-SEL (WS-LINE)
                   END-PERFORM
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO AI-ARRIVAL AI-DEPART AI-GUESTS
                   PERFORM VARYING WS-LINE FROM 1 BY 1
                           UNTIL WS-LINE > AI-LINE-COUNT
                       MOVE SPACE TO AL-SEL (WS-LINE)
                   END-PERFORM
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI01A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT AI-ARRIVAL REPLACING ALL '_' BY SPACE
                                        ALL LOW-VALUE BY SPACE
           INSPECT AI-DEPART REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           INSPECT AI-GUESTS REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (AI-ARRIVAL) TO AI-ARRIVAL
           MOVE FUNCTION UPPER-CASE (AI-DEPART) TO AI-DEPART
           MOVE FUNCTION UPPER-CASE (AI-GUESTS) TO AI-GUESTS
           PERFORM VARYING WS-LINE FROM 1 BY 1
                   UNTIL WS-LINE > AI-LINE-COUNT
               INSPECT AL-SEL (WS-LINE)
                   REPLACING ALL '_' BY SPACE ALL LOW-VALUE BY SPACE
               MOVE FUNCTION UPPER-CASE (AL-SEL (WS-LINE))
                 TO AL-SEL (WS-LINE)
           END-PERFORM.

      * Enter: check the stay, then list the room types. An error
      * drops the list, since it no longer matches the input.
       SEARCH-AVAILABILITY.
           PERFORM RECEIVE-SCREEN
           PERFORM CHECK-ARRIVAL
           IF WS-NO-ERROR
               PERFORM CHECK-DEPARTURE
           END-IF
           IF WS-NO-ERROR
               PERFORM CHECK-GUESTS
           END-IF
           IF WS-NO-ERROR
               PERFORM LIST-ROOM-TYPES
           ELSE
               MOVE ZERO TO AI-LINE-COUNT AI-NIGHTS
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BI009E and BI006E from BIVR02, then BR-04: from the business
      * date up to 365 days after it.
       CHECK-ARRIVAL.
           MOVE AI-ARRIVAL TO ED-DATE-TEXT
           SET ED-DATE-TO-NUMBER TO TRUE
           PERFORM CALL-EDIT-SERVICES
           IF NOT ED-RC-OK
               MOVE ED-MSG-LINE TO WS-MESSAGE
               SET WS-ERROR-ARRIVAL TO TRUE
           ELSE
               MOVE ED-DATE TO WS-ARRIVAL-DATE
               COMPUTE WS-ARRIVAL-DAY =
                   FUNCTION INTEGER-OF-DATE (WS-ARRIVAL-DATE)
               EVALUATE TRUE
                   WHEN WS-ARRIVAL-DAY < WS-BUSINESS-DAY
                       MOVE 'BI020E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-ARRIVAL TO TRUE
                   WHEN WS-ARRIVAL-DAY - WS-BUSINESS-DAY
                        > WS-MAX-LEAD-DAYS
                       MOVE 'BI023E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-ARRIVAL TO TRUE
               END-EVALUATE
           END-IF.

      * BI009E and BI006E, then BR-05 and BR-03: 1 to 14 nights.
       CHECK-DEPARTURE.
           MOVE AI-DEPART TO ED-DATE-TEXT
           SET ED-DATE-TO-NUMBER TO TRUE
           PERFORM CALL-EDIT-SERVICES
           IF NOT ED-RC-OK
               MOVE ED-MSG-LINE TO WS-MESSAGE
               SET WS-ERROR-DEPART TO TRUE
           ELSE
               MOVE ED-DATE TO WS-DEPART-DATE
               COMPUTE WS-DEPART-DAY =
                   FUNCTION INTEGER-OF-DATE (WS-DEPART-DATE)
               EVALUATE TRUE
                   WHEN WS-DEPART-DAY NOT > WS-ARRIVAL-DAY
                       MOVE 'BI021E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-DEPART TO TRUE
                   WHEN WS-DEPART-DAY - WS-ARRIVAL-DAY > WS-MAX-NIGHTS
                       MOVE 'BI022E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-DEPART TO TRUE
                   WHEN OTHER
                       COMPUTE WS-NIGHTS = WS-DEPART-DAY
                                         - WS-ARRIVAL-DAY
               END-EVALUATE
           END-IF.

      * Guests are optional; when given, a digit from 1 to 9.
       CHECK-GUESTS.
           EVALUATE TRUE
               WHEN AI-GUESTS = SPACE
                   MOVE ZERO TO WS-GUESTS
               WHEN AI-GUESTS IS NUMERIC AND AI-GUESTS NOT = '0'
                   MOVE AI-GUESTS TO WS-GUESTS
               WHEN OTHER
                   MOVE 'BI024E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTS TO TRUE
           END-EVALUATE.

      * Up to ten room types in code order, each with its free count
      * and, when free, its stay total; then BI101I or BI102W. The
      * BIRTY browse stays open while each line browses the paths.
       LIST-ROOM-TYPES.
           PERFORM VARYING WS-LINE FROM 1 BY 1
                   UNTIL WS-LINE > WS-MAX-LINES
               INITIALIZE AI-LINE (WS-LINE)
           END-PERFORM
           MOVE ZERO TO AI-LINE-COUNT WS-FREE-TYPES
           MOVE WS-ARRIVAL-DATE TO AI-LIST-ARRIVAL
           MOVE WS-DEPART-DATE TO AI-LIST-DEPART
           MOVE WS-GUESTS TO AI-LIST-GUESTS
           MOVE WS-NIGHTS TO AI-NIGHTS
           PERFORM READ-ROOM-TAX-RATE
           MOVE LOW-VALUES TO WS-RTY-KEY
           EXEC CICS STARTBR FILE('BIRTY')
                RIDFLD(WS-RTY-KEY)
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-TYPES-STARTED TO TRUE
                   SET WS-MORE-TYPES TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-TYPES-CLOSED TO TRUE
                   SET WS-NO-MORE-TYPES TO TRUE
               WHEN OTHER
                   MOVE 'LIST-ROOM-TYPES' TO ER-PARAGRAPH
                   MOVE 'STARTBR BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   PERFORM FILE-FAILURE
           END-EVALUATE
           PERFORM UNTIL WS-NO-MORE-TYPES
                      OR AI-LINE-COUNT = WS-MAX-LINES
               PERFORM READ-NEXT-ROOM-TYPE
               IF WS-MORE-TYPES AND RTY-MAXOCC NOT < WS-GUESTS
                   ADD 1 TO AI-LINE-COUNT
                   PERFORM FILL-LINE
               END-IF
           END-PERFORM
           IF WS-TYPES-STARTED
               MOVE 'BIRTY' TO WS-BROWSE-FILE
               PERFORM END-BROWSE
               SET WS-TYPES-CLOSED TO TRUE
           END-IF
           IF WS-FREE-TYPES > 0
               MOVE AI-NIGHTS TO WS-NIGHTS-EDIT
               MOVE 'BI101I' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE FUNCTION TRIM (WS-NIGHTS-EDIT) TO ED-VALUE (1)
               PERFORM FORMAT-MESSAGE-VALUES
           ELSE
               MOVE 'BI102W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

       READ-NEXT-ROOM-TYPE.
           EXEC CICS READNEXT FILE('BIRTY')
                INTO(BIRTY-REC)
                RIDFLD(WS-RTY-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   CONTINUE
               WHEN DFHRESP(ENDFILE)
                   SET WS-NO-MORE-TYPES TO TRUE
               WHEN OTHER
                   MOVE 'READ-NEXT-ROOM-TYPE' TO ER-PARAGRAPH
                   MOVE 'READNEXT BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   MOVE WS-RTY-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * BR-07: free(T, n) is the rooms of the type in service less
      * the open stays of the type on night n; the line shows the
      * lowest over the stay, never below zero.
       FILL-LINE.
           MOVE AI-LINE-COUNT TO WS-LINE
           MOVE RTY-CODE TO AL-TYPE (WS-LINE) WS-TYPE-CODE
           MOVE RTY-DESC TO AL-DESC (WS-LINE)
           MOVE RTY-BEDS TO AL-BEDS (WS-LINE)
           MOVE RTY-MAXOCC TO AL-MAXOCC (WS-LINE)
           MOVE RTY-RATE TO AL-RATE (WS-LINE)
           PERFORM COUNT-ROOMS-IN-SERVICE
           MOVE WS-CAPACITY TO WS-FREE-LOWEST
           IF WS-CAPACITY > ZERO
               PERFORM COUNT-BOOKED-NIGHTS
               PERFORM VARYING WS-NIGHT-X FROM 1 BY 1
                       UNTIL WS-NIGHT-X > WS-NIGHTS
                   COMPUTE WS-FREE = WS-CAPACITY
                                   - WS-NIGHT-BOOKED (WS-NIGHT-X)
                   IF WS-FREE < WS-FREE-LOWEST
                       MOVE WS-FREE TO WS-FREE-LOWEST
                   END-IF
               END-PERFORM
           END-IF
           IF WS-FREE-LOWEST > ZERO
               MOVE WS-FREE-LOWEST TO AL-FREE (WS-LINE)
               PERFORM PRICE-STAY
               ADD 1 TO WS-FREE-TYPES
           ELSE
               MOVE ZERO TO AL-FREE (WS-LINE) AL-TOTAL (WS-LINE)
           END-IF.

      * Rooms of the type with status S, read through path BIROMP1
      * with the generic type key.
       COUNT-ROOMS-IN-SERVICE.
           MOVE ZERO TO WS-CAPACITY
           MOVE WS-TYPE-CODE TO WS-P1-TYPE
           MOVE ZERO TO WS-P1-NUMBER
           EXEC CICS STARTBR FILE('BIROMP1')
                RIDFLD(WS-P1-KEY)
                KEYLENGTH(LENGTH OF WS-P1-TYPE)
                GENERIC
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'COUNT-ROOMS-IN-SERVICE' TO ER-PARAGRAPH
           MOVE 'BIROMP1' TO ER-FILE
           MOVE WS-P1-KEY TO ER-RIDFLD
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-BROWSE-STARTED TO TRUE
                   SET WS-BROWSE-MORE TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-BROWSE-CLOSED TO TRUE
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'STARTBR BIROMP1' TO ER-COMMAND
                   PERFORM FILE-FAILURE
           END-EVALUATE
           PERFORM UNTIL WS-BROWSE-DONE
               EXEC CICS READNEXT FILE('BIROMP1')
                    INTO(BIROM-REC)
                    RIDFLD(WS-P1-KEY)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                       IF ROM-TYPE NOT = WS-TYPE-CODE
                           SET WS-BROWSE-DONE TO TRUE
                       ELSE
                           IF ROM-IN-SERVICE
                               ADD 1 TO WS-CAPACITY
                           END-IF
                       END-IF
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'READNEXT BIROMP1' TO ER-COMMAND
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           IF WS-BROWSE-STARTED
               MOVE 'BIROMP1' TO WS-BROWSE-FILE
               PERFORM END-BROWSE
           END-IF.

      * A stay covers night n when it arrives on or before n and
      * departs after n. A stay lasts at most 14 nights (BR-03), so
      * no stay arriving 14 days or more before the first night
      * covers it. One browse of path BIRSVP3 from the type and that
      * date, up to the departure, counts the open stays of every
      * night. The path is not unique, so DUPKEY is a normal read.
       COUNT-BOOKED-NIGHTS.
           INITIALIZE WS-NIGHT-TABLE
           MOVE WS-TYPE-CODE TO WS-P3-TYPE
           COMPUTE WS-P3-ARRIVAL =
               FUNCTION DATE-OF-INTEGER (WS-ARRIVAL-DAY - 14)
           EXEC CICS STARTBR FILE('BIRSVP3')
                RIDFLD(WS-P3-KEY)
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'COUNT-BOOKED-NIGHTS' TO ER-PARAGRAPH
           MOVE 'BIRSVP3' TO ER-FILE
           MOVE WS-P3-KEY TO ER-RIDFLD
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-BROWSE-STARTED TO TRUE
                   SET WS-BROWSE-MORE TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-BROWSE-CLOSED TO TRUE
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'STARTBR BIRSVP3' TO ER-COMMAND
                   PERFORM FILE-FAILURE
           END-EVALUATE
           PERFORM UNTIL WS-BROWSE-DONE
               EXEC CICS READNEXT FILE('BIRSVP3')
                    INTO(BIRSV-REC)
                    RIDFLD(WS-P3-KEY)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                   WHEN DFHRESP(DUPKEY)
                       IF RSV-TYPE NOT = WS-TYPE-CODE
                          OR RSV-ARRIVAL NOT < WS-DEPART-DATE
                           SET WS-BROWSE-DONE TO TRUE
                       ELSE
                           PERFORM COUNT-ONE-STAY
                       END-IF
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'READNEXT BIRSVP3' TO ER-COMMAND
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           IF WS-BROWSE-STARTED
               MOVE 'BIRSVP3' TO WS-BROWSE-FILE
               PERFORM END-BROWSE
           END-IF.

      * Booked and checked-in stays hold a room on each night they
      * share with the checked stay; other statuses hold none.
       COUNT-ONE-STAY.
           IF RSV-ST-OPEN
               COMPUTE WS-COVER-FROM =
                   FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
               COMPUTE WS-COVER-TO =
                   FUNCTION INTEGER-OF-DATE (RSV-DEPART)
               IF WS-COVER-FROM < WS-ARRIVAL-DAY
                   MOVE WS-ARRIVAL-DAY TO WS-COVER-FROM
               END-IF
               IF WS-COVER-TO > WS-DEPART-DAY
                   MOVE WS-DEPART-DAY TO WS-COVER-TO
               END-IF
               PERFORM VARYING WS-NIGHT-DAY FROM WS-COVER-FROM BY 1
                       UNTIL WS-NIGHT-DAY NOT < WS-COVER-TO
                   COMPUTE WS-NIGHT-X = WS-NIGHT-DAY - WS-ARRIVAL-DAY
                                      + 1
                   ADD 1 TO WS-NIGHT-BOOKED (WS-NIGHT-X)
               END-PERFORM
           END-IF.

      * BR-13 without loyalty discount: BIVR01 prices the stay with
      * the tax rate of charge code ROOM.
       PRICE-STAY.
           INITIALIZE BIVCPRIC
           SET PR-PRICE-STAY TO TRUE
           MOVE RTY-RATE TO PR-RATE
           MOVE ZERO TO PR-DISC
           MOVE WS-ROOM-TAXRATE TO PR-TAXRATE
           MOVE WS-ARRIVAL-DATE TO PR-FROM
           MOVE WS-DEPART-DATE TO PR-TO
           CALL WS-PRICER USING BIVCPRIC
           IF NOT PR-RC-OK
               MOVE 'PRICE-STAY' TO ER-PARAGRAPH
               MOVE 'CALL BIVR01' TO ER-COMMAND
               MOVE 'THE PRICING ROUTINE REJECTED A CHECKED STAY'
                 TO ER-DETAIL
               PERFORM LEAVE-FOR-ERROR-HANDLER
           END-IF
           MOVE PR-TOTAL TO AL-TOTAL (WS-LINE).

       READ-ROOM-TAX-RATE.
           MOVE 'ROOM' TO CHG-CODE
           EXEC CICS READ FILE('BICHG')
                INTO(BICHG-REC)
                RIDFLD(CHG-CODE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'READ-ROOM-TAX-RATE' TO ER-PARAGRAPH
               MOVE 'READ BICHG' TO ER-COMMAND
               MOVE 'BICHG' TO ER-FILE
               MOVE CHG-CODE TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           MOVE CHG-TAXRATE TO WS-ROOM-TAXRATE.

      * Ends the browse of WS-BROWSE-FILE.
       END-BROWSE.
           EXEC CICS ENDBR FILE(WS-BROWSE-FILE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'END-BROWSE' TO ER-PARAGRAPH
               MOVE 'ENDBR' TO ER-COMMAND
               MOVE WS-BROWSE-FILE TO ER-FILE
               PERFORM FILE-FAILURE
           END-IF
           SET WS-BROWSE-CLOSED TO TRUE.

      * F6: exactly one line marked S (BI103E), nothing but S in the
      * column (BI104E), and a free room for the type (BI105E).
       BOOK-SELECTED-TYPE.
           PERFORM RECEIVE-SCREEN
           MOVE ZERO TO WS-MARKED WS-MARKED-LINE WS-ERROR-LINE
           PERFORM VARYING WS-LINE FROM 1 BY 1
                   UNTIL WS-LINE > AI-LINE-COUNT
                      OR NOT WS-NO-ERROR
               EVALUATE AL-SEL (WS-LINE)
                   WHEN SPACE
                       CONTINUE
                   WHEN 'S'
                       ADD 1 TO WS-MARKED
                       IF WS-MARKED-LINE = ZERO
                           MOVE WS-LINE TO WS-MARKED-LINE
                       END-IF
                   WHEN OTHER
                       MOVE 'BI104E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-SELECTION TO TRUE
                       MOVE WS-LINE TO WS-ERROR-LINE
               END-EVALUATE
           END-PERFORM
           IF WS-NO-ERROR AND WS-MARKED NOT = 1
               MOVE 'BI103E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-SELECTION TO TRUE
               MOVE WS-MARKED-LINE TO WS-ERROR-LINE
               IF WS-ERROR-LINE = ZERO AND AI-LINE-COUNT > 0
                   MOVE 1 TO WS-ERROR-LINE
               END-IF
           END-IF
           IF WS-NO-ERROR
               IF AL-FREE (WS-MARKED-LINE) = ZERO
                   MOVE 'BI105E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-SELECTION TO TRUE
                   MOVE WS-MARKED-LINE TO WS-ERROR-LINE
               END-IF
           END-IF
           IF WS-NO-ERROR
               PERFORM START-RESERVATION
           ELSE
               SET WS-SEND-DATA TO TRUE
               PERFORM SEND-SCREEN
           END-IF.

      * F02 starts with action N, the marked type, the stay of the
      * list and BI106I, all passed in CA-LINK.
       START-RESERVATION.
           MOVE AL-TYPE (WS-MARKED-LINE) TO CA-LINK-TYPE
           MOVE AI-LIST-ARRIVAL TO CA-LINK-ARRIVAL
           MOVE AI-LIST-DEPART TO CA-LINK-DEPARTURE
           MOVE AI-LIST-GUESTS TO CA-LINK-GUESTS
           MOVE 'N' TO CA-LINK-ACTION
           MOVE 'BI106I' TO CA-LINK-MSG-ID
           MOVE SPACES TO CA-RETURN-FUNCTION CA-INPUT CA-NEXT-MSG-ID
           EXEC CICS XCTL PROGRAM('BIVO02')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'START-RESERVATION' TO ER-PARAGRAPH
           MOVE 'XCTL BIVO02' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * Builds BI01A from WS-AVAIL-INPUT and keeps that copy in the
      * context area. Every line field gets an explicit attribute,
      * since DATAONLY does not send low-value attributes.
       SEND-SCREEN.
           MOVE LOW-VALUES TO BI01AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE AI-ARRIVAL TO ARRIVALO
           MOVE AI-DEPART TO DEPARTO
           MOVE AI-GUESTS TO GUESTSO
           MOVE AT-UNPROT-FSET TO ARRIVALA DEPARTA GUESTSA
           MOVE AT-ASKIP TO NIGHTSA
           IF AI-LINE-COUNT = ZERO
               MOVE SPACES TO NIGHTSO
           ELSE
               MOVE AI-NIGHTS TO WS-NIGHTS-EDIT
               MOVE WS-NIGHTS-EDIT TO NIGHTSO
           END-IF
           PERFORM VARYING WS-LINE FROM 1 BY 1
                   UNTIL WS-LINE > WS-MAX-LINES
               IF WS-LINE > AI-LINE-COUNT
                   PERFORM SHOW-UNUSED-LINE
               ELSE
                   PERFORM SHOW-LINE
               END-IF
           END-PERFORM
           EVALUATE TRUE
               WHEN WS-ERROR-ARRIVAL
                   MOVE AT-UNPROT-BRT-FSET TO ARRIVALA
                   MOVE AT-CURSOR-LENGTH TO ARRIVALL
               WHEN WS-ERROR-DEPART
                   MOVE AT-UNPROT-BRT-FSET TO DEPARTA
                   MOVE AT-CURSOR-LENGTH TO DEPARTL
               WHEN WS-ERROR-GUESTS
                   MOVE AT-UNPROT-BRT-FSET TO GUESTSA
                   MOVE AT-CURSOR-LENGTH TO GUESTSL
               WHEN WS-ERROR-SELECTION AND WS-ERROR-LINE > ZERO
                   MOVE AT-UNPROT-BRT-FSET TO MR-SEL-A (WS-ERROR-LINE)
                   MOVE AT-CURSOR-LENGTH TO MR-SEL-L (WS-ERROR-LINE)
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO ARRIVALL
           END-EVALUATE
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-AVAIL-INPUT TO CA-INPUT (1:LENGTH OF WS-AVAIL-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI01A') MAPSET('BIVM01')
                    FROM(BI01AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI01A') MAPSET('BIVM01')
                    FROM(BI01AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI01A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * A filled line: the S column open for input, the rest
      * protected; the total stays blank when no room is free.
       SHOW-LINE.
           MOVE AL-SEL (WS-LINE) TO MR-SEL (WS-LINE)
           MOVE AL-TYPE (WS-LINE) TO MR-TYP (WS-LINE)
           MOVE AL-DESC (WS-LINE) TO MR-DSC (WS-LINE)
           MOVE AL-BEDS (WS-LINE) TO MR-BED (WS-LINE)
           MOVE AL-MAXOCC (WS-LINE) TO MR-MAX (WS-LINE)
           MOVE AL-RATE (WS-LINE) TO WS-RATE-EDIT
           MOVE WS-RATE-EDIT TO MR-RAT (WS-LINE)
           MOVE AL-FREE (WS-LINE) TO WS-FREE-EDIT
           MOVE WS-FREE-EDIT TO MR-FRE (WS-LINE)
           IF AL-FREE (WS-LINE) > ZERO
               MOVE AL-TOTAL (WS-LINE) TO WS-TOTAL-EDIT
               MOVE WS-TOTAL-EDIT TO MR-TOT (WS-LINE)
           ELSE
               MOVE SPACES TO MR-TOT (WS-LINE)
           END-IF
           MOVE AT-UNPROT-FSET TO MR-SEL-A (WS-LINE)
           MOVE AT-ASKIP TO MR-TYP-A (WS-LINE) MR-DSC-A (WS-LINE)
                            MR-BED-A (WS-LINE) MR-MAX-A (WS-LINE)
                            MR-RAT-A (WS-LINE) MR-FRE-A (WS-LINE)
                            MR-TOT-A (WS-LINE).

      * An unused line: blank, dark and protected.
       SHOW-UNUSED-LINE.
           MOVE SPACES TO MR-SEL (WS-LINE) MR-TYP (WS-LINE)
                          MR-DSC (WS-LINE) MR-BED (WS-LINE)
                          MR-MAX (WS-LINE) MR-RAT (WS-LINE)
                          MR-FRE (WS-LINE) MR-TOT (WS-LINE)
           MOVE AT-ASKIP-DRK TO MR-SEL-A (WS-LINE) MR-TYP-A (WS-LINE)
                                MR-DSC-A (WS-LINE) MR-BED-A (WS-LINE)
                                MR-MAX-A (WS-LINE) MR-RAT-A (WS-LINE)
                                MR-FRE-A (WS-LINE) MR-TOT-A (WS-LINE).

      * ED-MSG-ID in, the formatted message line out in WS-MESSAGE.
       FORMAT-MESSAGE.
           MOVE SPACES TO ED-VALUES
           PERFORM FORMAT-MESSAGE-VALUES.

      * The same with the values the caller put in ED-VALUES.
       FORMAT-MESSAGE-VALUES.
           SET ED-FORMAT-MESSAGE TO TRUE
           PERFORM CALL-EDIT-SERVICES
           MOVE ED-MSG-LINE TO WS-MESSAGE.

       CALL-EDIT-SERVICES.
           CALL 'BIVR02' USING BIVCEDIT.

       CICS-FAILURE.
           SET ER-KIND-CICS TO TRUE
           MOVE WS-RESP TO ER-RESP
           MOVE WS-RESP2 TO ER-RESP2
           PERFORM LEAVE-FOR-ERROR-HANDLER.

       FILE-FAILURE.
           SET ER-KIND-FILE TO TRUE
           MOVE WS-RESP TO ER-RESP
           MOVE WS-RESP2 TO ER-RESP2
           PERFORM LEAVE-FOR-ERROR-HANDLER.

      * Roll back first, so the handler finds no open unit of work.
       LEAVE-FOR-ERROR-HANDLER.
           MOVE WS-PROGRAM TO ER-PROGRAM
           MOVE WS-FUNCTION TO ER-FUNCTION
           MOVE EIBTRNID TO ER-TRANSID
           MOVE EIBTRMID TO ER-TERMID
           EXEC CICS SYNCPOINT ROLLBACK
                RESP(WS-RESP)
           END-EXEC
           IF WS-RESP = DFHRESP(NORMAL)
               SET ER-ROLLED-BACK TO TRUE
           END-IF
           EXEC CICS XCTL PROGRAM('BIVE00')
                COMMAREA(BIVCERR)
                LENGTH(LENGTH OF BIVCERR)
           END-EXEC.
