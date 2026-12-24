       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO08.
      *****************************************************************
      * BIVO08: Big Iron Inn housekeeping sweep F08, variant V.
      * Transaction BV08, screen BI08A in mapset BIVM08.
      *
      * Closes a housekeeping round on the KSDS BIROM, one floor at a
      * time, and shows how far it got. Between key presses the
      * program is pseudo-conversational: RETURN TRANSID with
      * BIVCCOMM, whose CA-INPUT holds the screen. Only the run after
      * Enter is conversational: the task loops over the floors.
      * - Enter checks the scope (BI009E, BI801E, BI802E). One browse
      *   of BIROM by room number counts the rooms of every floor in
      *   scope; the room number starts with its floor (BR-33). The
      *   night audit holds the sweep (BR-29, BI004E).
      * - Each step browses the rooms of its floor from key floor*100
      *   into a table and ends the browse. Then each room is read
      *   with UPDATE, BR-31 decides its housekeeping state, and
      *   REWRITE applies it with an audit record to TD queue BVAU.
      *   A room left unchanged is released with UNLOCK.
      * - SYNCPOINT ends each step (BR-32). No browse is open across
      *   it, and no record is read for update while a browse is open.
      *   A floor is taken from the table built at Enter, so no floor
      *   is visited twice. SEND MAP ... DATAONLY WAIT puts each step
      *   on the screen; the keyboard stays locked until the last
      *   send, so keys pressed during the run do nothing.
      * BR-31 gives the same result when repeated, so the sweep checks
      * no CHANGE-COUNT from an earlier task; each REWRITE still adds
      * one to it for the other functions.
      * BIVJCLOS may make the files read-only during the run: READ
      * UPDATE or REWRITE then fails with NOTAUTH, INVREQ or DISABLED.
      * The floor in progress rolls back, the committed floors stay
      * done and BI004E ends the run. Any other unexpected RESP rolls
      * back and passes control to the error handler BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO08'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F08'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI08A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
      * BI08A has nine floor lines, one per possible floor.
       01  WS-ROW-LIMIT                PIC 9     VALUE 9.
      * Fifty bar positions, so each one stands for 2 percent.
       01  WS-BAR-SIZE                 PIC 9(2)  VALUE 50.
       01  WS-BAR-DONE                 PIC X(50) VALUE ALL '#'.
       01  WS-BAR-OPEN                 PIC X(50) VALUE ALL '.'.
      * The screen contents, carried in CA-INPUT between tasks.
       01  WS-SWEEP-INPUT.
           05  SW-SCOPE                PIC X.
           05  SW-ROW-COUNT            PIC 9.
           05  SW-ROW                  OCCURS 9 TIMES.
               10  SW-FLOOR            PIC X.
               10  SW-ROOMS            PIC X(3).
               10  SW-CLEANED          PIC X(3).
               10  SW-SERVICE          PIC X(3).
               10  SW-SKIPPED          PIC X(3).
               10  SW-STATE            PIC X(11).
           05  SW-TOTALS.
               10  SW-TROOMS           PIC X(3).
               10  SW-TCLEANED         PIC X(3).
               10  SW-TSERVICE         PIC X(3).
               10  SW-TSKIPPED         PIC X(3).
           05  SW-BAR                  PIC X(50).
           05  SW-PCT                  PIC X(4).
      * The three line states the functional specification names.
       01  WS-STATE-NAMES.
           05  WS-STATE-WAITING        PIC X(11) VALUE 'Waiting'.
           05  WS-STATE-RUNNING        PIC X(11) VALUE 'In progress'.
           05  WS-STATE-DONE           PIC X(11) VALUE 'Done'.
      * Rooms counted per floor digit by the browse at Enter.
       01  WS-FLOOR-SEEN.
           05  WS-SEEN-ROOMS           PIC 9(3)  OCCURS 9 TIMES.
      * The floors in scope that have rooms, in floor order.
       01  WS-FLOOR-TABLE.
           05  WS-FLOOR-COUNT          PIC 9.
           05  WS-FLOOR-ENTRY          OCCURS 9 TIMES.
               10  WS-FLOOR-NO         PIC 9.
               10  WS-FLOOR-ROOMS      PIC 9(3).
      * The room numbers of the floor in progress; BR-33 allows 99.
       01  WS-ROOM-TABLE.
           05  WS-ROOM-COUNT           PIC 9(3).
           05  WS-ROOM-NO              PIC 9(3)  OCCURS 99 TIMES.
       01  WS-VALUES.
           05  WS-BUSINESS-DATE        PIC 9(8).
           05  WS-FLOOR-LOW            PIC 9.
           05  WS-FLOOR-HIGH           PIC 9.
           05  WS-BROWSE-KEY           PIC 9(3).
           05  WS-STEP                 PIC 9(2).
           05  WS-ROW                  PIC 9(2).
           05  WS-ROOM-IX              PIC 9(3).
           05  WS-ROOMS-IN-SCOPE       PIC 9(4).
           05  WS-ROOMS-DONE           PIC 9(4).
           05  WS-PERCENT              PIC 9(3).
           05  WS-BAR-LENGTH           PIC 9(2).
           05  WS-COUNT-EDIT           PIC ZZ9.
           05  WS-ROOM-EDIT            PIC 9(3).
           05  WS-PERCENT-EDIT         PIC ZZ9.
           05  WS-OLD-COUNT            PIC 9(7).
           05  WS-NEW-COUNT            PIC 9(7).
      *    Counts of the floor in progress.
           05  WS-STEP-COUNTS.
               10  WS-STEP-ROOMS       PIC 9(3).
               10  WS-STEP-CLEANED     PIC 9(3).
               10  WS-STEP-SERVICE     PIC 9(3).
               10  WS-STEP-SKIPPED     PIC 9(3).
       01  WS-FLAGS.
           05  WS-SEND-MODE            PIC X.
               88  WS-SEND-ERASE               VALUE 'E'.
               88  WS-SEND-DATA                VALUE 'D'.
           05  WS-ERROR-FIELD          PIC X.
               88  WS-NO-ERROR                 VALUE SPACE.
               88  WS-ERROR-SCOPE              VALUE 'S'.
           05  WS-BROWSE-STATE         PIC X.
               88  WS-BROWSE-MORE              VALUE 'M'.
               88  WS-BROWSE-DONE              VALUE 'E'.
           05  WS-BROWSE-OPEN          PIC X.
               88  WS-BROWSE-STARTED           VALUE 'S'.
               88  WS-BROWSE-CLOSED            VALUE 'C'.
           05  WS-RECORD-STATE         PIC X.
               88  WS-RECORD-FOUND             VALUE 'F'.
               88  WS-RECORD-GONE              VALUE 'G'.
           05  WS-ROOM-ACTION          PIC X.
               88  WS-ROOM-KEEP                VALUE 'K'.
               88  WS-ROOM-REWRITE             VALUE 'R'.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
       COPY BIVCCTL.
       COPY BIVCROM.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM08.
      * The nine floor lines of the symbolic map as one table; the
      * first filler covers the prefix, HDDATE and SCOPE.
       01  BI08AR REDEFINES BI08AI.
           05  FILLER                  PIC X(33).
           05  MR-LINE                 OCCURS 9 TIMES.
               10  MR-FLR-L            PIC S9(4) COMP.
               10  MR-FLR-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-FLR              PIC X.
               10  MR-RMS-L            PIC S9(4) COMP.
               10  MR-RMS-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-RMS              PIC X(3).
               10  MR-CLN-L            PIC S9(4) COMP.
               10  MR-CLN-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-CLN              PIC X(3).
               10  MR-SRV-L            PIC S9(4) COMP.
               10  MR-SRV-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-SRV              PIC X(3).
               10  MR-SKP-L            PIC S9(4) COMP.
               10  MR-SKP-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-SKP              PIC X(3).
               10  MR-STA-L            PIC S9(4) COMP.
               10  MR-STA-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-STA              PIC X(11).
           05  FILLER                  PIC X(180).
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       SWEEP-MAIN.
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
               PERFORM START-SWEEP
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-SWEEP-INPUT)
                 TO WS-SWEEP-INPUT
               PERFORM SET-CONTEXT
               EVALUATE EIBAID
                   WHEN DFHENTER
                       PERFORM CHECK-AND-RUN
                   WHEN DFHPF3
                       PERFORM RETURN-TO-MENU
                   WHEN OTHER
                       PERFORM REJECT-KEY
               END-EVALUATE
           END-IF
           PERFORM END-TASK.

      * The task ends here, waiting for the next key of the terminal.
       END-TASK.
           EXEC CICS RETURN TRANSID('BV08')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV08' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, context, keys and screen I/O.
      *---------------------------------------------------------------*

       START-SWEEP.
           IF EIBCALEN = 0 OR NOT CA-VALID
               INITIALIZE BIVCCOMM
               SET CA-VALID TO TRUE
           END-IF
           PERFORM SET-CONTEXT
           SET CA-STATE-ENTRY TO TRUE
           INITIALIZE WS-SWEEP-INPUT
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

       SET-CONTEXT.
           MOVE WS-PROGRAM TO CA-PROGRAM
           MOVE WS-FUNCTION TO CA-FUNCTION
           MOVE WS-SCREEN-ID TO CA-SCREEN
           MOVE WS-BUSINESS-DATE TO CA-BUSINESS-DATE
           MOVE CTL-AUDIT-STATE TO CA-AUDIT-STATE.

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
           MOVE CTL-BUS-DATE TO WS-BUSINESS-DATE.

       RETURN-TO-MENU.
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID
           SET CA-STATE-ENTRY TO TRUE
           EXEC CICS XCTL PROGRAM('BIVO00')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'RETURN-TO-MENU' TO ER-PARAGRAPH
           MOVE 'XCTL BIVO00' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * Enter and F3 are the only active keys. Clear and the attention
      * keys bring no data, so the screen is rebuilt from CA-INPUT.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * The scope folds to upper case; underscores and nulls become
      * blanks.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI08A') MAPSET('BIVM08')
                INTO(BI08AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE SCOPEI TO SW-SCOPE
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACE TO SW-SCOPE
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI08A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT SW-SCOPE REPLACING ALL '_' BY SPACE
                                      ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (SW-SCOPE) TO SW-SCOPE.

      * The last send of every task frees the keyboard.
       SEND-SCREEN.
           PERFORM BUILD-MAP
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI08A') MAPSET('BIVM08')
                    FROM(BI08AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI08A') MAPSET('BIVM08')
                    FROM(BI08AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI08A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * A step of the run: the keyboard stays locked, and WAIT shows
      * the screen on the terminal before the next step begins.
       SEND-PROGRESS.
           PERFORM BUILD-MAP
           EXEC CICS SEND MAP('BI08A') MAPSET('BIVM08')
                FROM(BI08AO)
                DATAONLY WAIT
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-PROGRESS' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI08A DATAONLY WAIT' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * Fills BI08A from WS-SWEEP-INPUT and keeps that copy in the
      * context area. DATAONLY does not send low-value attributes, so
      * each floor line gets one on every send: autoskip for a shown
      * line, autoskip dark for an unused one.
       BUILD-MAP.
           MOVE LOW-VALUES TO BI08AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE SW-SCOPE TO SCOPEO
           PERFORM VARYING WS-ROW FROM 1 BY 1
                   UNTIL WS-ROW > WS-ROW-LIMIT
               IF WS-ROW > SW-ROW-COUNT
                   MOVE SPACES TO MR-FLR (WS-ROW) MR-RMS (WS-ROW)
                                  MR-CLN (WS-ROW) MR-SRV (WS-ROW)
                                  MR-SKP (WS-ROW) MR-STA (WS-ROW)
                   MOVE AT-ASKIP-DRK TO MR-FLR-A (WS-ROW)
                                        MR-RMS-A (WS-ROW)
                                        MR-CLN-A (WS-ROW)
                                        MR-SRV-A (WS-ROW)
                                        MR-SKP-A (WS-ROW)
                                        MR-STA-A (WS-ROW)
               ELSE
                   MOVE SW-FLOOR (WS-ROW) TO MR-FLR (WS-ROW)
                   MOVE SW-ROOMS (WS-ROW) TO MR-RMS (WS-ROW)
                   MOVE SW-CLEANED (WS-ROW) TO MR-CLN (WS-ROW)
                   MOVE SW-SERVICE (WS-ROW) TO MR-SRV (WS-ROW)
                   MOVE SW-SKIPPED (WS-ROW) TO MR-SKP (WS-ROW)
                   MOVE SW-STATE (WS-ROW) TO MR-STA (WS-ROW)
                   MOVE AT-ASKIP TO MR-FLR-A (WS-ROW)
                                    MR-RMS-A (WS-ROW)
                                    MR-CLN-A (WS-ROW)
                                    MR-SRV-A (WS-ROW)
                                    MR-SKP-A (WS-ROW)
                                    MR-STA-A (WS-ROW)
               END-IF
           END-PERFORM
           MOVE SW-TROOMS TO TROOMSO
           MOVE SW-TCLEANED TO TCLEANO
           MOVE SW-TSERVICE TO TSERVO
           MOVE SW-TSKIPPED TO TSKIPO
           MOVE SW-BAR TO BARO
           MOVE SW-PCT TO PCTO
           PERFORM SET-ATTRIBUTES
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-SWEEP-INPUT
             TO CA-INPUT (1:LENGTH OF WS-SWEEP-INPUT).

      * A scope in error turns bright; the cursor rests on the scope.
       SET-ATTRIBUTES.
           IF WS-ERROR-SCOPE
               MOVE AT-UNPROT-BRT-FSET TO SCOPEA
           ELSE
               MOVE AT-UNPROT-FSET TO SCOPEA
           END-IF
           MOVE AT-CURSOR-LENGTH TO SCOPEL.

      *---------------------------------------------------------------*
      * Enter: check the scope, then run the sweep.
      *---------------------------------------------------------------*

       CHECK-AND-RUN.
           PERFORM RECEIVE-SCREEN
           PERFORM CLEAR-RESULTS
           PERFORM CHECK-SCOPE
           IF WS-NO-ERROR
               PERFORM COUNT-FLOORS
               PERFORM CHECK-FLOORS
           END-IF
           EVALUATE TRUE
               WHEN NOT WS-NO-ERROR
                   CONTINUE
               WHEN CA-AUDIT-RUNNING
                   MOVE 'BI004E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN WS-FLOOR-COUNT = ZERO
                   PERFORM FINISH-EMPTY
               WHEN OTHER
                   PERFORM RUN-SWEEP
           END-EVALUATE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Everything below the scope goes blank.
       CLEAR-RESULTS.
           MOVE ZERO TO SW-ROW-COUNT
           MOVE SPACES TO SW-TOTALS SW-BAR SW-PCT
           PERFORM VARYING WS-ROW FROM 1 BY 1
                   UNTIL WS-ROW > WS-ROW-LIMIT
               MOVE SPACES TO SW-ROW (WS-ROW)
           END-PERFORM.

      * BI009E, BI801E: A for all floors, or one floor digit.
       CHECK-SCOPE.
           EVALUATE TRUE
               WHEN SW-SCOPE = SPACE
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-SCOPE TO TRUE
               WHEN SW-SCOPE = 'A'
                   MOVE 1 TO WS-FLOOR-LOW
                   MOVE 9 TO WS-FLOOR-HIGH
               WHEN SW-SCOPE >= '1' AND SW-SCOPE <= '9'
                   MOVE SW-SCOPE TO WS-FLOOR-LOW
                   MOVE WS-FLOOR-LOW TO WS-FLOOR-HIGH
               WHEN OTHER
                   MOVE 'BI801E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-SCOPE TO TRUE
           END-EVALUATE.

      * VSAM has no aggregates: one browse of BIROM from the first
      * room of the lowest floor in scope counts the rooms of each
      * floor, and the floors with rooms go into WS-FLOOR-TABLE.
       COUNT-FLOORS.
           INITIALIZE WS-FLOOR-SEEN WS-FLOOR-TABLE
           MOVE ZERO TO WS-ROOMS-IN-SCOPE
           COMPUTE WS-BROWSE-KEY = WS-FLOOR-LOW * 100
           PERFORM START-ROOM-BROWSE
           PERFORM UNTIL WS-BROWSE-DONE
               PERFORM NEXT-ROOM
               IF WS-BROWSE-MORE
                   IF ROM-FLOOR > WS-FLOOR-HIGH
                       SET WS-BROWSE-DONE TO TRUE
                   ELSE
                       IF ROM-FLOOR >= WS-FLOOR-LOW
                           ADD 1 TO WS-SEEN-ROOMS (ROM-FLOOR)
                           ADD 1 TO WS-ROOMS-IN-SCOPE
                       END-IF
                   END-IF
               END-IF
           END-PERFORM
           PERFORM END-ROOM-BROWSE
           PERFORM VARYING WS-ROW FROM WS-FLOOR-LOW BY 1
                   UNTIL WS-ROW > WS-FLOOR-HIGH
               IF WS-SEEN-ROOMS (WS-ROW) > ZERO
                   ADD 1 TO WS-FLOOR-COUNT
                   MOVE WS-ROW TO WS-FLOOR-NO (WS-FLOOR-COUNT)
                   MOVE WS-SEEN-ROOMS (WS-ROW)
                     TO WS-FLOOR-ROOMS (WS-FLOOR-COUNT)
               END-IF
           END-PERFORM.

      * BI802E: a single floor must have rooms.
       CHECK-FLOORS.
           IF WS-FLOOR-COUNT = ZERO AND SW-SCOPE NOT = 'A'
               MOVE SPACES TO ED-VALUES
               MOVE SW-SCOPE TO ED-VALUE (1)
               MOVE 'BI802E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE-VALUES
               SET WS-ERROR-SCOPE TO TRUE
           END-IF.

      * With no room at all, the run of all floors ends at once with
      * zero totals.
       FINISH-EMPTY.
           MOVE ZERO TO WS-ROOMS-DONE CA-SWEEP-CLEANED
                        CA-SWEEP-SERVICE CA-SWEEP-SKIPPED
           PERFORM SHOW-TOTALS
           PERFORM FINISH-SWEEP.

      *---------------------------------------------------------------*
      * The run: one floor per step, one unit of work per floor.
      *---------------------------------------------------------------*

      * All floor lines start Waiting; the steps follow without a key
      * press, and BI804I closes the run.
       RUN-SWEEP.
           SET CA-STATE-LOOP TO TRUE
           MOVE WS-FLOOR-COUNT TO SW-ROW-COUNT
           PERFORM VARYING WS-STEP FROM 1 BY 1
                   UNTIL WS-STEP > WS-FLOOR-COUNT
               MOVE WS-FLOOR-NO (WS-STEP) TO SW-FLOOR (WS-STEP)
               MOVE WS-STATE-WAITING TO SW-STATE (WS-STEP)
           END-PERFORM
           MOVE ZERO TO WS-ROOMS-DONE CA-SWEEP-CLEANED
                        CA-SWEEP-SERVICE CA-SWEEP-SKIPPED
           PERFORM SHOW-TOTALS
           PERFORM SEND-PROGRESS
           PERFORM SWEEP-FLOOR
               VARYING WS-STEP FROM 1 BY 1
               UNTIL WS-STEP > WS-FLOOR-COUNT
           PERFORM FINISH-SWEEP
           SET CA-STATE-ENTRY TO TRUE.

      * The rooms of one floor come from a browse that ends before the
      * first READ UPDATE; BR-31 applies to each, then BR-32 commits
      * the floor and its line shows the counts.
       SWEEP-FLOOR.
           MOVE WS-FLOOR-NO (WS-STEP) TO CA-FLOOR
           MOVE WS-STATE-RUNNING TO SW-STATE (WS-STEP)
           MOVE SPACES TO WS-MESSAGE
           PERFORM SEND-PROGRESS
           MOVE ZERO TO WS-STEP-ROOMS WS-STEP-CLEANED
                        WS-STEP-SERVICE WS-STEP-SKIPPED
           PERFORM LOAD-FLOOR-ROOMS
           PERFORM SWEEP-ROOM
               VARYING WS-ROOM-IX FROM 1 BY 1
               UNTIL WS-ROOM-IX > WS-ROOM-COUNT
           PERFORM COMMIT-FLOOR
           PERFORM END-FLOOR
           PERFORM SEND-PROGRESS.

      * The floor line turns Done with its counts; the totals, bar,
      * percent and BI803I follow.
       END-FLOOR.
           MOVE WS-STATE-DONE TO SW-STATE (WS-STEP)
           MOVE WS-STEP-ROOMS TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-ROOMS (WS-STEP)
           MOVE WS-STEP-CLEANED TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-CLEANED (WS-STEP)
           MOVE WS-STEP-SERVICE TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-SERVICE (WS-STEP)
           MOVE WS-STEP-SKIPPED TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-SKIPPED (WS-STEP)
           ADD WS-STEP-ROOMS TO WS-ROOMS-DONE
           ADD WS-STEP-CLEANED TO CA-SWEEP-CLEANED
           ADD WS-STEP-SERVICE TO CA-SWEEP-SERVICE
           ADD WS-STEP-SKIPPED TO CA-SWEEP-SKIPPED
           PERFORM SHOW-TOTALS
           MOVE SPACES TO ED-VALUES
           MOVE CA-FLOOR TO ED-VALUE (1)
           MOVE WS-STEP TO WS-COUNT-EDIT
           MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO ED-VALUE (2)
           MOVE WS-FLOOR-COUNT TO ED-VALUE (3)
           MOVE 'BI803I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

      * The totals and the share of rooms processed, one # per 2
      * percent. Both round down and stop at full, because rooms may
      * be added or removed while the sweep runs.
       SHOW-TOTALS.
           MOVE WS-ROOMS-DONE TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-TROOMS
           MOVE CA-SWEEP-CLEANED TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-TCLEANED
           MOVE CA-SWEEP-SERVICE TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-TSERVICE
           MOVE CA-SWEEP-SKIPPED TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO SW-TSKIPPED
           EVALUATE TRUE
               WHEN WS-ROOMS-IN-SCOPE = ZERO
                   MOVE ZERO TO WS-PERCENT WS-BAR-LENGTH
               WHEN WS-ROOMS-DONE >= WS-ROOMS-IN-SCOPE
                   MOVE 100 TO WS-PERCENT
                   MOVE WS-BAR-SIZE TO WS-BAR-LENGTH
               WHEN OTHER
                   COMPUTE WS-PERCENT =
                       WS-ROOMS-DONE * 100 / WS-ROOMS-IN-SCOPE
                   COMPUTE WS-BAR-LENGTH =
                       WS-ROOMS-DONE * WS-BAR-SIZE / WS-ROOMS-IN-SCOPE
           END-EVALUATE
           PERFORM SHOW-PROGRESS.

       SHOW-PROGRESS.
           MOVE WS-BAR-OPEN TO SW-BAR
           IF WS-BAR-LENGTH > ZERO
               MOVE WS-BAR-DONE (1:WS-BAR-LENGTH)
                 TO SW-BAR (1:WS-BAR-LENGTH)
           END-IF
           MOVE WS-PERCENT TO WS-PERCENT-EDIT
           MOVE SPACES TO SW-PCT
           STRING WS-PERCENT-EDIT DELIMITED BY SIZE
                  '%' DELIMITED BY SIZE
             INTO SW-PCT
           END-STRING.

      * The run is complete even if a room was removed meanwhile, so
      * the bar ends full; BI804I sums the run up.
       FINISH-SWEEP.
           MOVE 100 TO WS-PERCENT
           MOVE WS-BAR-SIZE TO WS-BAR-LENGTH
           PERFORM SHOW-PROGRESS
           MOVE SPACES TO ED-VALUES
           MOVE WS-ROOMS-DONE TO WS-COUNT-EDIT
           MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO ED-VALUE (1)
           MOVE CA-SWEEP-CLEANED TO WS-COUNT-EDIT
           MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO ED-VALUE (2)
           MOVE CA-SWEEP-SERVICE TO WS-COUNT-EDIT
           MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO ED-VALUE (3)
           MOVE 'BI804I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

      * The room numbers of floor CA-FLOOR, in room number order. The
      * browse ends here, before any room is read for update.
       LOAD-FLOOR-ROOMS.
           MOVE ZERO TO WS-ROOM-COUNT
           COMPUTE WS-BROWSE-KEY = CA-FLOOR * 100
           PERFORM START-ROOM-BROWSE
           PERFORM UNTIL WS-BROWSE-DONE
               PERFORM NEXT-ROOM
               IF WS-BROWSE-MORE
                   IF ROM-FLOOR NOT = CA-FLOOR
                      OR WS-ROOM-COUNT = 99
                       SET WS-BROWSE-DONE TO TRUE
                   ELSE
                       ADD 1 TO WS-ROOM-COUNT
                       MOVE ROM-NUMBER TO WS-ROOM-NO (WS-ROOM-COUNT)
                   END-IF
               END-IF
           END-PERFORM
           PERFORM END-ROOM-BROWSE.

      * BR-31 on a room read again with UPDATE, so a check-in or a
      * check-out made since Enter counts. A room deleted since the
      * browse is passed over; an unchanged room is unlocked.
       SWEEP-ROOM.
           MOVE WS-ROOM-NO (WS-ROOM-IX) TO ROM-NUMBER
           PERFORM LOCK-ROOM
           IF WS-RECORD-FOUND
               ADD 1 TO WS-STEP-ROOMS
               SET WS-ROOM-KEEP TO TRUE
               EVALUATE TRUE
                   WHEN NOT ROM-IN-SERVICE
                       ADD 1 TO WS-STEP-SKIPPED
                   WHEN NOT ROM-VACANT AND ROM-CLEAN
                       SET ROM-DIRTY TO TRUE
                       SET WS-ROOM-REWRITE TO TRUE
                       ADD 1 TO WS-STEP-SERVICE
                   WHEN ROM-VACANT AND ROM-DIRTY
                       SET ROM-CLEAN TO TRUE
                       SET WS-ROOM-REWRITE TO TRUE
                       ADD 1 TO WS-STEP-CLEANED
                   WHEN OTHER
                       CONTINUE
               END-EVALUATE
               IF WS-ROOM-REWRITE
                   PERFORM REWRITE-ROOM
               ELSE
                   PERFORM UNLOCK-ROOM
               END-IF
           END-IF.

      * The audit record joins the same unit of work as the REWRITE.
       REWRITE-ROOM.
           MOVE ROM-CHANGE-COUNT TO WS-OLD-COUNT
           PERFORM NEXT-COUNT
           MOVE WS-NEW-COUNT TO ROM-CHANGE-COUNT
           EXEC CICS REWRITE FILE('BIROM')
                FROM(BIROM-REC)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'REWRITE-ROOM' TO ER-PARAGRAPH
           MOVE 'REWRITE BIROM' TO ER-COMMAND
           MOVE 'BIROM' TO ER-FILE
           MOVE ROM-NUMBER TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP
           PERFORM WRITE-AUDIT.

      * CHANGE-COUNT wraps from 9999999 to 0.
       NEXT-COUNT.
           IF WS-OLD-COUNT = 9999999
               MOVE ZERO TO WS-NEW-COUNT
           ELSE
               COMPUTE WS-NEW-COUNT = WS-OLD-COUNT + 1
           END-IF.

      * One 80-byte record per room the sweep changes; S stands for
      * sweep.
       WRITE-AUDIT.
           INITIALIZE BIVCAUD
           MOVE WS-BUSINESS-DATE TO AU-BUSINESS-DATE
           MOVE EIBTRNID TO AU-TRANSID
           MOVE WS-FUNCTION TO AU-FUNCTION
           MOVE 'S' TO AU-ACTION
           MOVE 'ROM' TO AU-FILE
           MOVE ROM-NUMBER TO WS-ROOM-EDIT
           MOVE WS-ROOM-EDIT TO AU-KEY
           MOVE EIBTRMID TO AU-TERMID
           EXEC CICS WRITEQ TD QUEUE('BVAU')
                FROM(BIVCAUD)
                LENGTH(LENGTH OF BIVCAUD)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'WRITE-AUDIT' TO ER-PARAGRAPH
               MOVE 'WRITEQ TD BVAU' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * BR-32: the rooms of the floor and their audit records commit
      * together, and every record lock of the floor is released.
       COMMIT-FLOOR.
           EXEC CICS SYNCPOINT
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'COMMIT-FLOOR' TO ER-PARAGRAPH
               MOVE 'SYNCPOINT' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF
           SET CA-FILES-OPEN TO TRUE.

      * BIVJCLOS has made the files read-only for a batch job: the
      * floor in progress rolls back and waits again, the floors done
      * stay committed, and the run ends with BI004E.
       UPDATES-ON-HOLD.
           EXEC CICS SYNCPOINT ROLLBACK
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'UPDATES-ON-HOLD' TO ER-PARAGRAPH
               MOVE 'SYNCPOINT ROLLBACK' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF
           SET CA-FILES-HELD TO TRUE
           SET CA-STATE-ENTRY TO TRUE
           MOVE WS-STATE-WAITING TO SW-STATE (WS-STEP)
           MOVE 'BI004E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN
           PERFORM END-TASK.

      * The RESP of an update command: held files end the run with
      * BI004E, any other failure goes to the error handler.
       CHECK-UPDATE-RESP.
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   CONTINUE
               WHEN DFHRESP(NOTAUTH)
               WHEN DFHRESP(INVREQ)
               WHEN DFHRESP(DISABLED)
                   PERFORM UPDATES-ON-HOLD
               WHEN OTHER
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      *---------------------------------------------------------------*
      * VSAM access to BIROM.
      *---------------------------------------------------------------*

      * WS-BROWSE-KEY in. NOTFND means no room at or after the key.
       START-ROOM-BROWSE.
           EXEC CICS STARTBR FILE('BIROM')
                RIDFLD(WS-BROWSE-KEY)
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-BROWSE-STARTED TO TRUE
                   SET WS-BROWSE-MORE TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-BROWSE-CLOSED TO TRUE
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'START-ROOM-BROWSE' TO ER-PARAGRAPH
                   MOVE 'STARTBR BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   MOVE WS-BROWSE-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * The next room into BIROM-REC; ENDFILE ends the browse.
       NEXT-ROOM.
           EXEC CICS READNEXT FILE('BIROM')
                INTO(BIROM-REC)
                RIDFLD(WS-BROWSE-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   CONTINUE
               WHEN DFHRESP(ENDFILE)
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'NEXT-ROOM' TO ER-PARAGRAPH
                   MOVE 'READNEXT BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   MOVE WS-BROWSE-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

       END-ROOM-BROWSE.
           IF WS-BROWSE-STARTED
               EXEC CICS ENDBR FILE('BIROM')
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   MOVE 'END-ROOM-BROWSE' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      * ROM-NUMBER in; the room stays locked until the floor commits.
       LOCK-ROOM.
           EXEC CICS READ FILE('BIROM')
                INTO(BIROM-REC)
                RIDFLD(ROM-NUMBER)
                UPDATE
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(NOTFND)
               SET WS-RECORD-GONE TO TRUE
           ELSE
               MOVE 'LOCK-ROOM' TO ER-PARAGRAPH
               MOVE 'READ BIROM UPDATE' TO ER-COMMAND
               MOVE 'BIROM' TO ER-FILE
               MOVE ROM-NUMBER TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               SET WS-RECORD-FOUND TO TRUE
           END-IF.

      * Ends the READ UPDATE of a room BR-31 leaves unchanged, so the
      * next room of the floor can be read for update.
       UNLOCK-ROOM.
           EXEC CICS UNLOCK FILE('BIROM')
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'UNLOCK-ROOM' TO ER-PARAGRAPH
               MOVE 'UNLOCK BIROM' TO ER-COMMAND
               MOVE 'BIROM' TO ER-FILE
               MOVE ROM-NUMBER TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF.

      *---------------------------------------------------------------*
      * Edit services, messages and failures.
      *---------------------------------------------------------------*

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
