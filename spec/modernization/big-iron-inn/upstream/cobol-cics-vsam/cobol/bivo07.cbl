       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO07.
      *****************************************************************
      * BIVO07: Big Iron Inn rooms and room types F07, variant V.
      * Transaction BV07, screens BI07A and BI07B in mapset BIVM07.
      *
      * BI07A maintains the rooms of the KSDS BIROM and BI07B the room
      * types of BIRTY; F4 switches between them outside the confirm
      * state. Pseudo-conversational: each task ends with RETURN
      * TRANSID and the context area BIVCCOMM, whose CA-SCREEN names
      * the screen shown and whose CA-INPUT keeps its fields.
      * - Enter checks the action and key, then the fields. C reads
      *   the record and takes typed fields as changes; blank fields
      *   keep their values.
      * - VSAM has no aggregates, so loops over browses count:
      *   path BIROMP1 with the generic type key gives the rooms of a
      *   type, and path BIRSVP3 (type, arrival; not unique, so DUPKEY
      *   is a normal read) gives the reservations of a type.
      * - BR-24: a room in service that leaves service or its type
      *   must not overbook the type. One BIRSVP3 browse from the
      *   business date minus 14 days, the longest stay, fills a table
      *   with the open stays of every night; each night is compared
      *   with the rooms left in service.
      * - BR-25: no path leads from a room to its reservations, so a
      *   full BIRSVP3 browse looks for any reservation naming it.
      * - BR-26 guards a type delete and a lower maximum occupancy.
      * - F10 rechecks every rule, then reads the record with UPDATE
      *   and compares CHANGE-COUNT with the context area (BR-28). The
      *   BR-24 browses of BIROMP1 run before the room is read for
      *   update, so the task never browses a cluster in which it
      *   holds a record lock. The update ends with WRITE, REWRITE or
      *   DELETE, one audit record to TD queue BVAU and SYNCPOINT
      *   (BR-27).
      * F10 refuses while the night audit runs (BR-29): BICTL shows it,
      * or BIVJCLOS has switched the files to read-only, so an update
      * command fails with NOTAUTH, INVREQ or DISABLED. Both show
      * BI004E. The files are recoverable, so SYNCPOINT ROLLBACK backs
      * out a failed action. Any other unexpected RESP rolls back and
      * passes control to the error handler BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO07'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F07'.
       01  WS-ROOM-SCREEN              PIC X(5)  VALUE 'BI07A'.
       01  WS-TYPE-SCREEN              PIC X(5)  VALUE 'BI07B'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
      * BI07A, kept in CA-INPUT between tasks.
       01  WS-ROOM-INPUT.
           05  RM-ACTION               PIC X.
           05  RM-ROOMNO               PIC X(3).
           05  RM-DATA.
               10  RM-TYPE             PIC X(3).
               10  RM-STATUS           PIC X.
               10  RM-HKEEP            PIC X.
           05  RM-TDESC                PIC X(30).
           05  RM-FLOOR                PIC X.
           05  RM-OCCUP                PIC X(7).
      *    The input fields as last sent, to tell typed values from
      *    those left over from another room.
           05  RM-SENT                 PIC X(5).
           05  RM-SHOWN-ROOMNO         PIC 9(3).
      * BI07B, kept in CA-INPUT between tasks.
       01  WS-TYPE-INPUT.
           05  RT-ACTION               PIC X.
           05  RT-CODE                 PIC X(3).
           05  RT-DATA.
               10  RT-DESC             PIC X(30).
               10  RT-BEDS             PIC X.
               10  RT-MAXOCC           PIC X.
               10  RT-RATE             PIC X(9).
           05  RT-ROOMS                PIC X(3).
           05  RT-INSERV               PIC X(3).
           05  RT-SENT.
               10  RT-SENT-DESC        PIC X(30).
               10  RT-SENT-BEDS        PIC X.
               10  RT-SENT-MAXOCC      PIC X.
               10  RT-SENT-RATE        PIC X(9).
           05  RT-SHOWN-CODE           PIC X(3).
      * The sent copy of the BI07A input fields, laid out like RM-DATA.
       01  WS-ROOM-SENT.
           05  SN-TYPE                 PIC X(3).
           05  SN-STATUS               PIC X.
           05  SN-HKEEP                PIC X.
      * Slot of CA-COUNTER: the counter seen at Enter.
       01  WS-SLOT                     PIC 9     VALUE 1.
       01  WS-VALUES.
           05  WS-BUSINESS-DATE        PIC 9(8).
           05  WS-ROOM-NO              PIC 9(3).
           05  WS-OCCUP-EDIT           PIC 9(7).
           05  WS-COUNT-EDIT           PIC ZZ9.
           05  WS-SEEN-COUNT           PIC 9(7).
           05  WS-OLD-COUNT            PIC 9(7) COMP-3.
           05  WS-NEW-COUNT            PIC 9(7) COMP-3.
           05  WS-DIGIT                PIC 9.
      *    The room as read: what BR-24 compares the change with. A
      *    browse of BIROMP1 reuses BIROM-REC, so the counter is kept.
           05  WS-OLD-TYPE             PIC X(3).
           05  WS-OLD-STATUS           PIC X.
           05  WS-OLD-HKEEP            PIC X.
           05  WS-OLD-OCCUPIED         PIC 9(7).
           05  WS-READ-COUNT           PIC 9(7).
      *    The room type as read, and the values checked at Enter.
           05  WS-OLD-DESC             PIC X(30).
           05  WS-OLD-BEDS             PIC 9.
           05  WS-OLD-MAXOCC           PIC 9.
           05  WS-OLD-RATE             PIC S9(5)V99 COMP-3.
           05  WS-NEW-DESC             PIC X(30).
           05  WS-NEW-BEDS             PIC 9.
           05  WS-NEW-MAXOCC           PIC 9     VALUE 9.
           05  WS-NEW-RATE             PIC S9(5)V99 COMP-3.
      * Counts of the browses.
       01  WS-COUNTS.
           05  WS-CHECK-TYPE           PIC X(3).
           05  WS-ROOMS                PIC 9(5).
           05  WS-IN-SERVICE           PIC 9(5).
           05  WS-RESERVED             PIC 9(5).
           05  WS-LARGER               PIC 9(5).
           05  WS-CAPACITY             PIC S9(5).
      * BR-24: open stays of one type per night, night 1 being the
      * business date. A stay arrives at most 365 days ahead and lasts
      * at most 14 nights, so 380 nights cover every booking.
       01  WS-NIGHT-LIMIT              PIC 9(3)  VALUE 380.
       01  WS-NIGHT-TABLE.
           05  WS-NIGHT-BOOKED         PIC 9(4) COMP
                                       OCCURS 380 TIMES.
       01  WS-NIGHT-LOOP.
           05  WS-FIRST-DAY            PIC 9(7).
           05  WS-DAY                  PIC 9(7).
           05  WS-STAY-FROM            PIC 9(7).
           05  WS-STAY-TO              PIC 9(7).
           05  WS-NX                   PIC S9(7).
           05  WS-OVERBOOK-NIGHT       PIC X(10).
           05  WS-OVERBOOK-FLAG        PIC X.
               88  WS-OVERBOOKED               VALUE 'Y'.
               88  WS-NOT-OVERBOOKED           VALUE 'N'.
           05  WS-NIGHTS-FLAG          PIC X.
               88  WS-COUNT-NIGHTS             VALUE 'Y'.
               88  WS-SKIP-NIGHTS              VALUE 'N'.
       01  WS-FLAGS.
           05  WS-SEND-MODE            PIC X.
               88  WS-SEND-ERASE               VALUE 'E'.
               88  WS-SEND-DATA                VALUE 'D'.
      *    Field in error: action and key on both screens, then the
      *    fields of BI07A (T, S, H) or BI07B (D, B, M, R).
           05  WS-ERROR-FIELD          PIC X.
               88  WS-NO-ERROR                 VALUE SPACE.
               88  WS-ERROR-ACTION             VALUE 'A'.
               88  WS-ERROR-KEY                VALUE 'K'.
               88  WS-ERROR-TYPE               VALUE 'T'.
               88  WS-ERROR-STATUS             VALUE 'S'.
               88  WS-ERROR-HKEEP              VALUE 'H'.
               88  WS-ERROR-DESC               VALUE 'D'.
               88  WS-ERROR-BEDS               VALUE 'B'.
               88  WS-ERROR-MAXOCC             VALUE 'M'.
               88  WS-ERROR-RATE               VALUE 'R'.
           05  WS-RECORD-STATE         PIC X.
               88  WS-RECORD-FOUND             VALUE 'F'.
               88  WS-RECORD-GONE              VALUE 'G'.
           05  WS-TYPE-STATE           PIC X.
               88  WS-TYPE-FOUND               VALUE 'F'.
               88  WS-TYPE-GONE                VALUE 'G'.
           05  WS-KEY-STATE            PIC X.
               88  WS-SAME-KEY                 VALUE 'Y'.
               88  WS-OTHER-KEY                VALUE 'N'.
       01  WS-INPUT-ATTR               PIC X.
      * The state F10 started from, kept while the files are held.
       01  WS-SAVED-STATE              PIC X.
      * Audit action letter A, C or D and the record it names.
       01  WS-AUDIT-ACTION             PIC X.
       01  WS-AUDIT-FILE               PIC X(3).
       01  WS-AUDIT-KEY                PIC X(10).
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
      * Browses of path BIROMP1 (type, number) and BIRSVP3 (type,
      * arrival).
       01  WS-BROWSE.
           05  WS-P1-KEY.
               10  WS-P1-TYPE          PIC X(3).
               10  WS-P1-NUMBER        PIC 9(3).
           05  WS-P3-KEY.
               10  WS-P3-TYPE          PIC X(3).
               10  WS-P3-ARRIVAL       PIC 9(8).
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
       COPY BIVCCTL.
       COPY BIVCRTY.
       COPY BIVCROM.
       COPY BIVCRSV.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM07.
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       ROOMS-MAIN.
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
               PERFORM START-ROOMS
           ELSE
               PERFORM LOAD-INPUT
               PERFORM SET-CONTEXT
               IF CA-STATE-CONFIRM OR CA-STATE-DELETE
                   EVALUATE EIBAID
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF10
                           PERFORM CONFIRM-UPDATE
                       WHEN DFHPF12
                           PERFORM LEAVE-CONFIRM
                       WHEN OTHER
                           PERFORM REJECT-KEY
                   END-EVALUATE
               ELSE
                   EVALUATE EIBAID
                       WHEN DFHENTER
                           PERFORM CHECK-ENTRIES
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF4
                           PERFORM SWITCH-SCREEN
                       WHEN DFHPF10
                           PERFORM NOTHING-TO-CONFIRM
                       WHEN DFHPF12
                           PERFORM CLEAR-SCREEN
                       WHEN OTHER
                           PERFORM REJECT-KEY
                   END-EVALUATE
               END-IF
           END-IF
           PERFORM END-TASK.

      * The task ends here, waiting for the next key of the terminal.
       END-TASK.
           EXEC CICS RETURN TRANSID('BV07')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV07' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, context, keys and screen I/O.
      *---------------------------------------------------------------*

      * The menu opens the room screen.
       START-ROOMS.
           IF EIBCALEN = 0 OR NOT CA-VALID
               INITIALIZE BIVCCOMM
               SET CA-VALID TO TRUE
           END-IF
           MOVE WS-ROOM-SCREEN TO CA-SCREEN
           PERFORM SET-CONTEXT
           PERFORM CLEAR-SCREEN.

       SET-CONTEXT.
           MOVE WS-PROGRAM TO CA-PROGRAM
           MOVE WS-FUNCTION TO CA-FUNCTION
           MOVE WS-BUSINESS-DATE TO CA-BUSINESS-DATE
           MOVE CTL-AUDIT-STATE TO CA-AUDIT-STATE.

       LOAD-INPUT.
           IF CA-SCREEN = WS-TYPE-SCREEN
               MOVE CA-INPUT (1:LENGTH OF WS-TYPE-INPUT)
                 TO WS-TYPE-INPUT
           ELSE
               MOVE WS-ROOM-SCREEN TO CA-SCREEN
               MOVE CA-INPUT (1:LENGTH OF WS-ROOM-INPUT)
                 TO WS-ROOM-INPUT
           END-IF.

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

      * F4: the other screen, empty.
       SWITCH-SCREEN.
           IF CA-SCREEN = WS-TYPE-SCREEN
               MOVE WS-ROOM-SCREEN TO CA-SCREEN
           ELSE
               MOVE WS-TYPE-SCREEN TO CA-SCREEN
           END-IF
           MOVE SPACES TO CA-INPUT
           PERFORM CLEAR-SCREEN.

      * F12 outside the confirm state: an empty screen.
       CLEAR-SCREEN.
           INITIALIZE WS-ROOM-INPUT WS-TYPE-INPUT
           SET CA-STATE-ENTRY TO TRUE
           MOVE ZERO TO CA-ROOM-NO
           MOVE SPACES TO CA-ROOM-TYPE
           INITIALIZE CA-COUNTERS
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * F12 in the confirm state: the inputs open again.
       LEAVE-CONFIRM.
           SET CA-STATE-ENTRY TO TRUE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

       NOTHING-TO-CONFIRM.
           PERFORM RECEIVE-SCREEN
           MOVE 'BI019E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Clear and attention keys send no data, so the screen comes
      * back from the context area; so do other keys while confirming.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

       RECEIVE-SCREEN.
           IF CA-SCREEN = WS-TYPE-SCREEN
               PERFORM RECEIVE-TYPE-SCREEN
           ELSE
               PERFORM RECEIVE-ROOM-SCREEN
           END-IF.

      * Every BI07A input folds to upper case.
       RECEIVE-ROOM-SCREEN.
           EXEC CICS RECEIVE MAP('BI07A') MAPSET('BIVM07')
                INTO(BI07AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE AACTIONI TO RM-ACTION
                   MOVE AROOMNOI TO RM-ROOMNO
                   MOVE ATYPEI TO RM-TYPE
                   MOVE ASTATUSI TO RM-STATUS
                   MOVE AHKEEPI TO RM-HKEEP
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO RM-ACTION RM-ROOMNO RM-DATA
               WHEN OTHER
                   MOVE 'RECEIVE-ROOM-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI07A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT RM-ACTION REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           INSPECT RM-ROOMNO REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           INSPECT RM-DATA REPLACING ALL '_' BY SPACE
                                     ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (RM-ACTION) TO RM-ACTION
           MOVE FUNCTION UPPER-CASE (RM-DATA) TO RM-DATA
           MOVE FUNCTION TRIM (RM-TYPE LEADING) TO RM-TYPE.

      * The description keeps its case; the other inputs fold.
       RECEIVE-TYPE-SCREEN.
           EXEC CICS RECEIVE MAP('BI07B') MAPSET('BIVM07')
                INTO(BI07BI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE BACTIONI TO RT-ACTION
                   MOVE BCODEI TO RT-CODE
                   MOVE BDESCI TO RT-DESC
                   MOVE BBEDSI TO RT-BEDS
                   MOVE BMAXOCCI TO RT-MAXOCC
                   MOVE BRATEI TO RT-RATE
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO RT-ACTION RT-CODE RT-DATA
               WHEN OTHER
                   MOVE 'RECEIVE-TYPE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI07B' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT RT-ACTION REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           INSPECT RT-CODE REPLACING ALL '_' BY SPACE
                                     ALL LOW-VALUE BY SPACE
           INSPECT RT-DATA REPLACING ALL '_' BY SPACE
                                     ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (RT-ACTION) TO RT-ACTION
           MOVE FUNCTION UPPER-CASE (RT-CODE) TO RT-CODE
           MOVE FUNCTION TRIM (RT-CODE LEADING) TO RT-CODE
           MOVE FUNCTION TRIM (RT-DESC LEADING) TO RT-DESC.

       SEND-SCREEN.
           IF CA-SCREEN = WS-TYPE-SCREEN
               PERFORM SEND-TYPE-SCREEN
           ELSE
               PERFORM SEND-ROOM-SCREEN
           END-IF.

      * Builds BI07A from WS-ROOM-INPUT and keeps that copy, with the
      * input fields as sent, in the context area.
       SEND-ROOM-SCREEN.
           MOVE LOW-VALUES TO BI07AO
           MOVE WS-DATE-TEXT TO ADATEO
           MOVE RM-ACTION TO AACTIONO
           MOVE RM-ROOMNO TO AROOMNOO
           MOVE RM-TYPE TO ATYPEO
           MOVE RM-TDESC TO ATDESCO
           MOVE RM-FLOOR TO AFLOORO
           MOVE RM-STATUS TO ASTATUSO
           MOVE RM-HKEEP TO AHKEEPO
           MOVE RM-OCCUP TO AOCCUPO
           PERFORM SET-ROOM-ATTRIBUTES
           MOVE WS-MESSAGE TO AMSGO
           MOVE RM-DATA TO RM-SENT
           MOVE WS-ROOM-INPUT
             TO CA-INPUT (1:LENGTH OF WS-ROOM-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI07A') MAPSET('BIVM07')
                    FROM(BI07AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI07A') MAPSET('BIVM07')
                    FROM(BI07AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-ROOM-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI07A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

       SEND-TYPE-SCREEN.
           MOVE LOW-VALUES TO BI07BO
           MOVE WS-DATE-TEXT TO BDATEO
           MOVE RT-ACTION TO BACTIONO
           MOVE RT-CODE TO BCODEO
           MOVE RT-DESC TO BDESCO
           MOVE RT-BEDS TO BBEDSO
           MOVE RT-MAXOCC TO BMAXOCCO
           MOVE RT-RATE TO BRATEO
           MOVE RT-ROOMS TO BROOMSO
           MOVE RT-INSERV TO BINSERVO
           PERFORM SET-TYPE-ATTRIBUTES
           MOVE WS-MESSAGE TO BMSGO
           MOVE RT-DATA TO RT-SENT
           MOVE WS-TYPE-INPUT
             TO CA-INPUT (1:LENGTH OF WS-TYPE-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI07B') MAPSET('BIVM07')
                    FROM(BI07BO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI07B') MAPSET('BIVM07')
                    FROM(BI07BO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-TYPE-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI07B' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * The confirm state protects every input; leaving it restores
      * them. Every input gets an explicit attribute, since DATAONLY
      * leaves out the low-value ones. The field in error turns bright
      * and takes the cursor; otherwise the cursor rests on the action.
       SET-ROOM-ATTRIBUTES.
           IF CA-STATE-CONFIRM OR CA-STATE-DELETE
               MOVE AT-ASKIP-FSET TO WS-INPUT-ATTR
           ELSE
               MOVE AT-UNPROT-FSET TO WS-INPUT-ATTR
           END-IF
           MOVE WS-INPUT-ATTR TO AACTIONA AROOMNOA ATYPEA ASTATUSA
                                 AHKEEPA
           EVALUATE TRUE
               WHEN WS-ERROR-ACTION
                   MOVE AT-UNPROT-BRT-FSET TO AACTIONA
                   MOVE AT-CURSOR-LENGTH TO AACTIONL
               WHEN WS-ERROR-KEY
                   MOVE AT-UNPROT-BRT-FSET TO AROOMNOA
                   MOVE AT-CURSOR-LENGTH TO AROOMNOL
               WHEN WS-ERROR-TYPE
                   MOVE AT-UNPROT-BRT-FSET TO ATYPEA
                   MOVE AT-CURSOR-LENGTH TO ATYPEL
               WHEN WS-ERROR-STATUS
                   MOVE AT-UNPROT-BRT-FSET TO ASTATUSA
                   MOVE AT-CURSOR-LENGTH TO ASTATUSL
               WHEN WS-ERROR-HKEEP
                   MOVE AT-UNPROT-BRT-FSET TO AHKEEPA
                   MOVE AT-CURSOR-LENGTH TO AHKEEPL
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO AACTIONL
           END-EVALUATE.

       SET-TYPE-ATTRIBUTES.
           IF CA-STATE-CONFIRM OR CA-STATE-DELETE
               MOVE AT-ASKIP-FSET TO WS-INPUT-ATTR
           ELSE
               MOVE AT-UNPROT-FSET TO WS-INPUT-ATTR
           END-IF
           MOVE WS-INPUT-ATTR TO BACTIONA BCODEA BDESCA BBEDSA
                                 BMAXOCCA BRATEA
           EVALUATE TRUE
               WHEN WS-ERROR-ACTION
                   MOVE AT-UNPROT-BRT-FSET TO BACTIONA
                   MOVE AT-CURSOR-LENGTH TO BACTIONL
               WHEN WS-ERROR-KEY
                   MOVE AT-UNPROT-BRT-FSET TO BCODEA
                   MOVE AT-CURSOR-LENGTH TO BCODEL
               WHEN WS-ERROR-DESC
                   MOVE AT-UNPROT-BRT-FSET TO BDESCA
                   MOVE AT-CURSOR-LENGTH TO BDESCL
               WHEN WS-ERROR-BEDS
                   MOVE AT-UNPROT-BRT-FSET TO BBEDSA
                   MOVE AT-CURSOR-LENGTH TO BBEDSL
               WHEN WS-ERROR-MAXOCC
                   MOVE AT-UNPROT-BRT-FSET TO BMAXOCCA
                   MOVE AT-CURSOR-LENGTH TO BMAXOCCL
               WHEN WS-ERROR-RATE
                   MOVE AT-UNPROT-BRT-FSET TO BRATEA
                   MOVE AT-CURSOR-LENGTH TO BRATEL
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO BACTIONL
           END-EVALUATE.

      *---------------------------------------------------------------*
      * Enter on BI07A: the action, the room number, then the fields.
      *---------------------------------------------------------------*

       CHECK-ENTRIES.
           PERFORM RECEIVE-SCREEN
           INITIALIZE CA-COUNTERS
           IF CA-SCREEN = WS-TYPE-SCREEN
               PERFORM CHECK-TYPE-ENTRIES
           ELSE
               PERFORM CHECK-ROOM-ENTRIES
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BI016E, then BR-33 for the room number (BI009E, BI702E), then
      * the action: A needs a new number, the others one on file.
       CHECK-ROOM-ENTRIES.
           EVALUATE TRUE
               WHEN RM-ACTION NOT = 'A' AND NOT = 'C'
                                    AND NOT = 'D' AND NOT = 'I'
                   SET WS-ERROR-ACTION TO TRUE
                   MOVE 'BI016E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RM-ROOMNO = SPACES
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   PERFORM CHECK-ROOM-NUMBER
           END-EVALUATE
           IF WS-NO-ERROR
               PERFORM READ-ROOM
               EVALUATE TRUE
                   WHEN RM-ACTION = 'A'
                       PERFORM CHECK-ROOM-ADD
                   WHEN WS-RECORD-GONE
                       PERFORM CLEAR-ROOM
                       SET WS-ERROR-KEY TO TRUE
                       MOVE 'BI704E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   WHEN RM-ACTION = 'C'
                       PERFORM CHECK-ROOM-CHANGE
                   WHEN RM-ACTION = 'D'
                       PERFORM CHECK-ROOM-DELETE
                   WHEN OTHER
                       PERFORM SHOW-ROOM
               END-EVALUATE
           END-IF.

      * BR-33: three digits, floor 1 to 9, room 01 to 99.
       CHECK-ROOM-NUMBER.
           MOVE FUNCTION TRIM (RM-ROOMNO) TO RM-ROOMNO
           IF RM-ROOMNO IS NUMERIC
              AND RM-ROOMNO (1:1) NOT = '0'
              AND RM-ROOMNO (2:2) NOT = '00'
               MOVE RM-ROOMNO TO WS-ROOM-NO
               MOVE RM-ROOMNO (1:1) TO WS-DIGIT
           ELSE
               SET WS-ERROR-KEY TO TRUE
               MOVE 'BI702E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * A: BI703E, then the room type (BI009E, BI013E), status and
      * housekeeping state with their defaults S and C.
       CHECK-ROOM-ADD.
           MOVE SPACES TO RM-TDESC RM-OCCUP
           MOVE WS-DIGIT TO RM-FLOOR
           MOVE WS-ROOM-NO TO RM-SHOWN-ROOMNO
           IF RM-STATUS = SPACE
               MOVE 'S' TO RM-STATUS
           END-IF
           IF RM-HKEEP = SPACE
               MOVE 'C' TO RM-HKEEP
           END-IF
           EVALUATE TRUE
               WHEN WS-RECORD-FOUND
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI703E' TO ED-MSG-ID
                   PERFORM FORMAT-ROOM-MESSAGE
               WHEN RM-TYPE = SPACES
                   SET WS-ERROR-TYPE TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   PERFORM CHECK-ROOM-FIELDS
           END-EVALUATE
           IF WS-NO-ERROR
               SET CA-ACTION-ADD TO TRUE
               SET CA-STATE-CONFIRM TO TRUE
               MOVE 'BI017I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * The type must be on file (BI013E); status S or O (BI705E);
      * housekeeping C or D (BI706E).
       CHECK-ROOM-FIELDS.
           MOVE RM-TYPE TO RTY-CODE
           PERFORM READ-TYPE
           IF WS-TYPE-FOUND
               MOVE RTY-DESC TO RM-TDESC
           ELSE
               MOVE SPACES TO RM-TDESC
           END-IF
           EVALUATE TRUE
               WHEN WS-TYPE-GONE
                   SET WS-ERROR-TYPE TO TRUE
                   MOVE 'BI013E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RM-STATUS NOT = 'S' AND NOT = 'O'
                   SET WS-ERROR-STATUS TO TRUE
                   MOVE 'BI705E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RM-HKEEP NOT = 'C' AND NOT = 'D'
                   SET WS-ERROR-HKEEP TO TRUE
                   MOVE 'BI706E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE.

      * C: typed fields change the room, blank ones keep its values;
      * then BR-24 (BI707E, BI708E), or BI007I when nothing changes.
       CHECK-ROOM-CHANGE.
           PERFORM MERGE-ROOM-INPUT
           PERFORM SHOW-ROOM-DERIVED
           PERFORM CHECK-ROOM-FIELDS
           IF WS-NO-ERROR
               PERFORM TEST-ROOM-CHANGE-RULES
           END-IF
           EVALUATE TRUE
               WHEN NOT WS-NO-ERROR
                   CONTINUE
               WHEN RM-TYPE = WS-OLD-TYPE AND RM-STATUS = WS-OLD-STATUS
                AND RM-HKEEP = WS-OLD-HKEEP
                   MOVE 'BI007I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   PERFORM KEEP-ROOM-COUNTER
                   SET CA-ACTION-CHANGE TO TRUE
                   SET CA-STATE-CONFIRM TO TRUE
                   MOVE 'BI017I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE.

      * Same room as shown: every non-blank field counts as typed.
      * Another room: a field still holding what the screen showed
      * belongs to the old room, so the new room's value replaces it.
       MERGE-ROOM-INPUT.
           IF WS-ROOM-NO = RM-SHOWN-ROOMNO
               SET WS-SAME-KEY TO TRUE
           ELSE
               SET WS-OTHER-KEY TO TRUE
           END-IF
           MOVE RM-SENT TO WS-ROOM-SENT
           IF RM-TYPE = SPACES
              OR (WS-OTHER-KEY AND RM-TYPE = SN-TYPE)
               MOVE WS-OLD-TYPE TO RM-TYPE
           END-IF
           IF RM-STATUS = SPACE
              OR (WS-OTHER-KEY AND RM-STATUS = SN-STATUS)
               MOVE WS-OLD-STATUS TO RM-STATUS
           END-IF
           IF RM-HKEEP = SPACE
              OR (WS-OTHER-KEY AND RM-HKEEP = SN-HKEEP)
               MOVE WS-OLD-HKEEP TO RM-HKEEP
           END-IF
           MOVE WS-ROOM-NO TO RM-SHOWN-ROOMNO.

      * BR-24 on the room as read (WS-OLD-*) and the values on screen.
      * An occupied room keeps its service and type (BI707E); a room
      * in service that leaves service or its type must not overbook
      * its old type on any night (BI708E).
       TEST-ROOM-CHANGE-RULES.
           IF RM-STATUS = 'O' AND WS-OLD-STATUS = 'S'
               SET WS-ERROR-STATUS TO TRUE
           ELSE
               IF RM-TYPE NOT = WS-OLD-TYPE
                   SET WS-ERROR-TYPE TO TRUE
               END-IF
           END-IF
           EVALUATE TRUE
               WHEN WS-NO-ERROR
                   CONTINUE
               WHEN WS-OLD-OCCUPIED NOT = ZERO
                   PERFORM SET-OCCUPIED-MESSAGE
               WHEN WS-OLD-STATUS = 'S'
                   MOVE WS-OLD-TYPE TO WS-CHECK-TYPE
                   PERFORM CHECK-OVERBOOKING
                   IF WS-OVERBOOKED
                       PERFORM SET-OVERBOOKED-MESSAGE
                   ELSE
                       SET WS-NO-ERROR TO TRUE
                   END-IF
               WHEN OTHER
                   SET WS-NO-ERROR TO TRUE
           END-EVALUATE.

       SET-OCCUPIED-MESSAGE.
           MOVE 'BI707E' TO ED-MSG-ID
           PERFORM FORMAT-ROOM-MESSAGE.

       SET-OVERBOOKED-MESSAGE.
           MOVE SPACES TO ED-VALUES
           MOVE WS-CHECK-TYPE TO ED-VALUE (1)
           MOVE WS-OVERBOOK-NIGHT TO ED-VALUE (2)
           MOVE 'BI708E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

      * D: BR-24 (BI707E, and BI708E for a room in service) and BR-25
      * (BI709E). A refused delete clears the fields below the key,
      * so none of them is taken for typed input later.
       CHECK-ROOM-DELETE.
           PERFORM SHOW-ROOM
           PERFORM TEST-ROOM-DELETE-RULES
           IF WS-NO-ERROR
               PERFORM KEEP-ROOM-COUNTER
               SET CA-ACTION-DELETE TO TRUE
               SET CA-STATE-DELETE TO TRUE
               MOVE 'BI018W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM CLEAR-ROOM
           END-IF.

       TEST-ROOM-DELETE-RULES.
           IF WS-OLD-OCCUPIED NOT = ZERO
               SET WS-ERROR-KEY TO TRUE
               PERFORM SET-OCCUPIED-MESSAGE
           ELSE
               PERFORM COUNT-ROOM-RESERVATIONS
               IF WS-RESERVED > ZERO
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI709E' TO ED-MSG-ID
                   PERFORM FORMAT-ROOM-MESSAGE
               END-IF
           END-IF
           IF WS-NO-ERROR AND WS-OLD-STATUS = 'S'
               MOVE WS-OLD-TYPE TO WS-CHECK-TYPE
               PERFORM CHECK-OVERBOOKING
               IF WS-OVERBOOKED
                   SET WS-ERROR-KEY TO TRUE
                   PERFORM SET-OVERBOOKED-MESSAGE
               END-IF
           END-IF.

      * The room as read onto the screen.
       SHOW-ROOM.
           MOVE WS-OLD-TYPE TO RM-TYPE
           MOVE WS-OLD-STATUS TO RM-STATUS
           MOVE WS-OLD-HKEEP TO RM-HKEEP
           MOVE WS-ROOM-NO TO RM-SHOWN-ROOMNO
           PERFORM SHOW-ROOM-DERIVED
           MOVE RM-TYPE TO RTY-CODE
           PERFORM READ-TYPE
           IF WS-TYPE-FOUND
               MOVE RTY-DESC TO RM-TDESC
           ELSE
               MOVE SPACES TO RM-TDESC
           END-IF.

      * Floor from the room number; occupant blank when vacant.
       SHOW-ROOM-DERIVED.
           MOVE WS-DIGIT TO RM-FLOOR
           IF WS-OLD-OCCUPIED = ZERO
               MOVE SPACES TO RM-OCCUP
           ELSE
               MOVE WS-OLD-OCCUPIED TO WS-OCCUP-EDIT
               MOVE WS-OCCUP-EDIT TO RM-OCCUP
           END-IF.

       KEEP-ROOM-COUNTER.
           MOVE WS-ROOM-NO TO CA-ROOM-NO
           MOVE WS-READ-COUNT TO CA-CNT-VALUE (WS-SLOT)
           MOVE 'BIROM' TO CA-CNT-FILE (WS-SLOT)
           MOVE RM-ROOMNO TO CA-CNT-KEY (WS-SLOT)
           MOVE 1 TO CA-COUNTER-USED.

      * Everything below the room number goes blank.
       CLEAR-ROOM.
           MOVE SPACES TO RM-DATA RM-TDESC RM-FLOOR RM-OCCUP
           MOVE ZERO TO RM-SHOWN-ROOMNO CA-ROOM-NO
           INITIALIZE CA-COUNTERS.

       FORMAT-ROOM-MESSAGE.
           MOVE SPACES TO ED-VALUES
           MOVE RM-ROOMNO TO ED-VALUE (1)
           PERFORM FORMAT-MESSAGE-VALUES.

      *---------------------------------------------------------------*
      * Enter on BI07B: the action, the code, then the fields.
      *---------------------------------------------------------------*

      * BI016E, then the code (BI009E, BI710E), then the action.
       CHECK-TYPE-ENTRIES.
           EVALUATE TRUE
               WHEN RT-ACTION NOT = 'A' AND NOT = 'C'
                                    AND NOT = 'D' AND NOT = 'I'
                   SET WS-ERROR-ACTION TO TRUE
                   MOVE 'BI016E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RT-CODE = SPACES
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RT-CODE NOT ALPHABETIC-UPPER
                 OR RT-CODE (2:1) = SPACE OR RT-CODE (3:1) = SPACE
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI710E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE
           IF WS-NO-ERROR
               MOVE RT-CODE TO RTY-CODE
               PERFORM READ-TYPE
               EVALUATE TRUE
                   WHEN RT-ACTION = 'A'
                       PERFORM CHECK-TYPE-ADD
                   WHEN WS-TYPE-GONE
                       PERFORM CLEAR-TYPE
                       SET WS-ERROR-KEY TO TRUE
                       MOVE 'BI013E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   WHEN RT-ACTION = 'C'
                       PERFORM CHECK-TYPE-CHANGE
                   WHEN RT-ACTION = 'D'
                       PERFORM CHECK-TYPE-DELETE
                   WHEN OTHER
                       PERFORM SHOW-TYPE
               END-EVALUATE
           END-IF.

      * A: BI711E, then every field as typed.
       CHECK-TYPE-ADD.
           MOVE RT-CODE TO RT-SHOWN-CODE
           MOVE ZERO TO WS-ROOMS WS-IN-SERVICE
           PERFORM SHOW-TYPE-COUNTS
           IF WS-TYPE-FOUND
               SET WS-ERROR-KEY TO TRUE
               MOVE 'BI711E' TO ED-MSG-ID
               PERFORM FORMAT-TYPE-MESSAGE
           ELSE
               PERFORM CHECK-TYPE-FIELDS
           END-IF
           IF WS-NO-ERROR
               SET CA-ACTION-ADD TO TRUE
               SET CA-STATE-CONFIRM TO TRUE
               MOVE 'BI017I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * The description is required (BI009E); beds and occupancy are
      * digits (BI025E) in range (BI712E); the rate is an amount
      * (BI008E) from 1.00 to 9999.99 (BI713E). Sets WS-NEW-*.
       CHECK-TYPE-FIELDS.
           EVALUATE TRUE
               WHEN RT-DESC = SPACES
                   SET WS-ERROR-DESC TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN RT-BEDS = SPACE
                   SET WS-ERROR-BEDS TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN RT-BEDS NOT NUMERIC
                   SET WS-ERROR-BEDS TO TRUE
                   MOVE 'BI025E' TO ED-MSG-ID
               WHEN RT-BEDS < '1' OR RT-BEDS > '4'
                   SET WS-ERROR-BEDS TO TRUE
                   MOVE 'BI712E' TO ED-MSG-ID
               WHEN RT-MAXOCC = SPACE
                   SET WS-ERROR-MAXOCC TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN RT-MAXOCC NOT NUMERIC
                   SET WS-ERROR-MAXOCC TO TRUE
                   MOVE 'BI025E' TO ED-MSG-ID
               WHEN RT-MAXOCC < RT-BEDS OR RT-MAXOCC > '6'
                   SET WS-ERROR-MAXOCC TO TRUE
                   MOVE 'BI712E' TO ED-MSG-ID
           END-EVALUATE
           IF NOT WS-NO-ERROR
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE RT-RATE TO ED-AMOUNT-TEXT
               MOVE SPACE TO ED-SIGN
               SET ED-CHECK-AMOUNT TO TRUE
               PERFORM CALL-EDIT-SERVICES
               EVALUATE TRUE
                   WHEN ED-RC-EMPTY
                       SET WS-ERROR-RATE TO TRUE
                       MOVE 'BI009E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   WHEN NOT ED-RC-OK
                       SET WS-ERROR-RATE TO TRUE
                       MOVE ED-MSG-LINE TO WS-MESSAGE
                   WHEN ED-AMOUNT < 1.00 OR ED-AMOUNT > 9999.99
                       SET WS-ERROR-RATE TO TRUE
                       MOVE 'BI713E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   WHEN OTHER
                       MOVE ED-AMOUNT TO WS-NEW-RATE
                       MOVE RT-DESC TO WS-NEW-DESC
                       MOVE RT-BEDS TO WS-NEW-BEDS
                       MOVE RT-MAXOCC TO WS-NEW-MAXOCC
                       PERFORM EDIT-RATE
               END-EVALUATE
           END-IF.

      * WS-NEW-RATE in its screen form, such as 92.00.
       EDIT-RATE.
           MOVE WS-NEW-RATE TO ED-AMOUNT
           SET ED-EDIT-AMOUNT TO TRUE
           PERFORM CALL-EDIT-SERVICES
           MOVE ED-AMOUNT-TEXT TO RT-RATE.

      * C: typed fields change the type, blank ones keep its values;
      * then BR-26 for a lower occupancy (BI723E).
       CHECK-TYPE-CHANGE.
           PERFORM KEEP-OLD-TYPE
           PERFORM MERGE-TYPE-INPUT
           MOVE RT-CODE TO WS-CHECK-TYPE
           PERFORM COUNT-TYPE-ROOMS
           PERFORM SHOW-TYPE-COUNTS
           PERFORM CHECK-TYPE-FIELDS
           IF WS-NO-ERROR AND WS-NEW-MAXOCC < WS-OLD-MAXOCC
               PERFORM COUNT-ALL-TYPE-RESERVATIONS
               IF WS-LARGER > ZERO
                   SET WS-ERROR-MAXOCC TO TRUE
                   MOVE 'BI723E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               END-IF
           END-IF
           EVALUATE TRUE
               WHEN NOT WS-NO-ERROR
                   CONTINUE
               WHEN WS-NEW-DESC = WS-OLD-DESC
                AND WS-NEW-BEDS = WS-OLD-BEDS
                AND WS-NEW-MAXOCC = WS-OLD-MAXOCC
                AND WS-NEW-RATE = WS-OLD-RATE
                   MOVE 'BI007I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   PERFORM KEEP-TYPE-COUNTER
                   SET CA-ACTION-CHANGE TO TRUE
                   SET CA-STATE-CONFIRM TO TRUE
                   MOVE 'BI017I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE.

       KEEP-OLD-TYPE.
           MOVE RTY-DESC TO WS-OLD-DESC
           MOVE RTY-BEDS TO WS-OLD-BEDS
           MOVE RTY-MAXOCC TO WS-OLD-MAXOCC
           MOVE RTY-RATE TO WS-OLD-RATE.

      * The same rule as MERGE-ROOM-INPUT, for the room type fields.
       MERGE-TYPE-INPUT.
           IF RT-CODE = RT-SHOWN-CODE
               SET WS-SAME-KEY TO TRUE
           ELSE
               SET WS-OTHER-KEY TO TRUE
           END-IF
           IF RT-DESC = SPACES
              OR (WS-OTHER-KEY AND RT-DESC = RT-SENT-DESC)
               MOVE WS-OLD-DESC TO RT-DESC
           END-IF
           IF RT-BEDS = SPACE
              OR (WS-OTHER-KEY AND RT-BEDS = RT-SENT-BEDS)
               MOVE WS-OLD-BEDS TO RT-BEDS
           END-IF
           IF RT-MAXOCC = SPACE
              OR (WS-OTHER-KEY AND RT-MAXOCC = RT-SENT-MAXOCC)
               MOVE WS-OLD-MAXOCC TO RT-MAXOCC
           END-IF
           IF RT-RATE = SPACES
              OR (WS-OTHER-KEY AND RT-RATE = RT-SENT-RATE)
               MOVE WS-OLD-RATE TO WS-NEW-RATE
               PERFORM EDIT-RATE
           END-IF
           MOVE RT-CODE TO RT-SHOWN-CODE.

      * D: BR-26, no rooms and no reservations (BI714E). A refused
      * delete clears the fields below the key.
       CHECK-TYPE-DELETE.
           PERFORM SHOW-TYPE
           PERFORM COUNT-ALL-TYPE-RESERVATIONS
           IF WS-ROOMS > ZERO OR WS-RESERVED > ZERO
               PERFORM CLEAR-TYPE
               SET WS-ERROR-KEY TO TRUE
               MOVE 'BI714E' TO ED-MSG-ID
               PERFORM FORMAT-TYPE-MESSAGE
           ELSE
               PERFORM KEEP-TYPE-COUNTER
               SET CA-ACTION-DELETE TO TRUE
               SET CA-STATE-DELETE TO TRUE
               MOVE 'BI018W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * The room type as read onto the screen, with its room counts.
       SHOW-TYPE.
           PERFORM KEEP-OLD-TYPE
           MOVE RTY-DESC TO RT-DESC
           MOVE WS-OLD-BEDS TO RT-BEDS
           MOVE WS-OLD-MAXOCC TO RT-MAXOCC
           MOVE WS-OLD-RATE TO WS-NEW-RATE
           PERFORM EDIT-RATE
           MOVE RT-CODE TO RT-SHOWN-CODE WS-CHECK-TYPE
           PERFORM COUNT-TYPE-ROOMS
           PERFORM SHOW-TYPE-COUNTS.

       SHOW-TYPE-COUNTS.
           MOVE WS-ROOMS TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO RT-ROOMS
           MOVE WS-IN-SERVICE TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO RT-INSERV.

       KEEP-TYPE-COUNTER.
           MOVE RT-CODE TO CA-ROOM-TYPE
           MOVE RTY-CHANGE-COUNT TO CA-CNT-VALUE (WS-SLOT)
           MOVE 'BIRTY' TO CA-CNT-FILE (WS-SLOT)
           MOVE RT-CODE TO CA-CNT-KEY (WS-SLOT)
           MOVE 1 TO CA-COUNTER-USED.

      * Everything below the code goes blank.
       CLEAR-TYPE.
           MOVE SPACES TO RT-DATA RT-ROOMS RT-INSERV RT-SHOWN-CODE
           MOVE SPACES TO CA-ROOM-TYPE
           INITIALIZE CA-COUNTERS.

       FORMAT-TYPE-MESSAGE.
           MOVE SPACES TO ED-VALUES
           MOVE RT-CODE TO ED-VALUE (1)
           PERFORM FORMAT-MESSAGE-VALUES.

      *---------------------------------------------------------------*
      * Loops over browses: rooms and reservations of one type, the
      * BR-24 night table and the BR-25 room search.
      *---------------------------------------------------------------*

      * WS-CHECK-TYPE in; its rooms, all and in service, out. Path
      * BIROMP1 starts with the type, so the generic browse visits
      * exactly those rooms.
       COUNT-TYPE-ROOMS.
           MOVE ZERO TO WS-ROOMS WS-IN-SERVICE
           MOVE WS-CHECK-TYPE TO WS-P1-TYPE
           MOVE ZERO TO WS-P1-NUMBER
           EXEC CICS STARTBR FILE('BIROMP1')
                RIDFLD(WS-P1-KEY)
                KEYLENGTH(LENGTH OF WS-P1-TYPE)
                GENERIC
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
                   MOVE 'COUNT-TYPE-ROOMS' TO ER-PARAGRAPH
                   MOVE 'STARTBR BIROMP1' TO ER-COMMAND
                   MOVE 'BIROMP1' TO ER-FILE
                   MOVE WS-P1-KEY TO ER-RIDFLD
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
                       IF ROM-TYPE NOT = WS-CHECK-TYPE
                           SET WS-BROWSE-DONE TO TRUE
                       ELSE
                           ADD 1 TO WS-ROOMS
                           IF ROM-IN-SERVICE
                               ADD 1 TO WS-IN-SERVICE
                           END-IF
                       END-IF
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'COUNT-TYPE-ROOMS' TO ER-PARAGRAPH
                       MOVE 'READNEXT BIROMP1' TO ER-COMMAND
                       MOVE 'BIROMP1' TO ER-FILE
                       MOVE WS-P1-KEY TO ER-RIDFLD
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           IF WS-BROWSE-STARTED
               EXEC CICS ENDBR FILE('BIROMP1')
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   MOVE 'COUNT-TYPE-ROOMS' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIROMP1' TO ER-COMMAND
                   MOVE 'BIROMP1' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      * BR-26: every reservation of WS-CHECK-TYPE, from the earliest
      * arrival on; WS-LARGER counts the booked ones with more guests
      * than WS-NEW-MAXOCC.
       COUNT-ALL-TYPE-RESERVATIONS.
           MOVE RT-CODE TO WS-CHECK-TYPE
           MOVE ZERO TO WS-P3-ARRIVAL
           SET WS-SKIP-NIGHTS TO TRUE
           PERFORM SCAN-TYPE-RESERVATIONS.

      * WS-CHECK-TYPE and WS-P3-ARRIVAL in. One browse of BIRSVP3 from
      * that key to the last reservation of the type counts them all
      * (WS-RESERVED) and the booked ones over WS-NEW-MAXOCC
      * (WS-LARGER); with WS-COUNT-NIGHTS, it also fills the night
      * table with the open stays.
       SCAN-TYPE-RESERVATIONS.
           MOVE ZERO TO WS-RESERVED WS-LARGER
           IF WS-COUNT-NIGHTS
               INITIALIZE WS-NIGHT-TABLE
           END-IF
           MOVE WS-CHECK-TYPE TO WS-P3-TYPE
           PERFORM START-P3-BROWSE
           IF WS-BROWSE-MORE
               PERFORM NEXT-P3-RECORD
           END-IF
           PERFORM UNTIL WS-BROWSE-DONE
               IF RSV-TYPE NOT = WS-CHECK-TYPE
                   SET WS-BROWSE-DONE TO TRUE
               ELSE
                   ADD 1 TO WS-RESERVED
                   IF RSV-ST-BOOKED AND RSV-GUESTS > WS-NEW-MAXOCC
                       ADD 1 TO WS-LARGER
                   END-IF
                   IF WS-COUNT-NIGHTS
                       IF RSV-ST-OPEN
                          AND RSV-DEPART > WS-BUSINESS-DATE
                           PERFORM ADD-STAY-NIGHTS
                       END-IF
                   END-IF
                   PERFORM NEXT-P3-RECORD
               END-IF
           END-PERFORM
           PERFORM END-P3-BROWSE.

      * BR-07: a stay holds night n when it arrives on or before n and
      * departs after it. Nights before the business date are past.
       ADD-STAY-NIGHTS.
           COMPUTE WS-STAY-FROM = FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
           IF WS-STAY-FROM < WS-FIRST-DAY
               MOVE WS-FIRST-DAY TO WS-STAY-FROM
           END-IF
           COMPUTE WS-STAY-TO = FUNCTION INTEGER-OF-DATE (RSV-DEPART)
           PERFORM VARYING WS-DAY FROM WS-STAY-FROM BY 1
                   UNTIL WS-DAY NOT < WS-STAY-TO
               COMPUTE WS-NX = WS-DAY - WS-FIRST-DAY + 1
               IF WS-NX NOT > WS-NIGHT-LIMIT
                   ADD 1 TO WS-NIGHT-BOOKED (WS-NX)
               END-IF
           END-PERFORM.

      * BR-24: WS-CHECK-TYPE in; WS-OVERBOOKED and the first night
      * with booked(T, n) > capacity(T) out. The room that leaves is
      * still counted in service, so the capacity is one less.
       CHECK-OVERBOOKING.
           SET WS-NOT-OVERBOOKED TO TRUE
           MOVE SPACES TO WS-OVERBOOK-NIGHT
           PERFORM COUNT-TYPE-ROOMS
           COMPUTE WS-CAPACITY = WS-IN-SERVICE - 1
           COMPUTE WS-FIRST-DAY =
               FUNCTION INTEGER-OF-DATE (WS-BUSINESS-DATE)
      *    A stay lasts at most 14 nights, so no open stay that holds
      *    the business date arrived earlier than this.
           COMPUTE WS-P3-ARRIVAL =
               FUNCTION DATE-OF-INTEGER (WS-FIRST-DAY - 14)
           MOVE 9 TO WS-NEW-MAXOCC
           SET WS-COUNT-NIGHTS TO TRUE
           PERFORM SCAN-TYPE-RESERVATIONS
           PERFORM VARYING WS-NX FROM 1 BY 1
                   UNTIL WS-NX > WS-NIGHT-LIMIT OR WS-OVERBOOKED
               IF WS-NIGHT-BOOKED (WS-NX) > WS-CAPACITY
                   SET WS-OVERBOOKED TO TRUE
                   COMPUTE ED-DATE = FUNCTION DATE-OF-INTEGER
                                     (WS-FIRST-DAY + WS-NX - 1)
                   SET ED-DATE-FROM-NUMBER TO TRUE
                   PERFORM CALL-EDIT-SERVICES
                   MOVE ED-DATE-TEXT TO WS-OVERBOOK-NIGHT
               END-IF
           END-PERFORM.

      * BR-25: no path leads from a room to its reservations, and a
      * room may have served other types before, so the browse covers
      * all of BIRSVP3 and stops at the first reservation naming it.
       COUNT-ROOM-RESERVATIONS.
           MOVE ZERO TO WS-RESERVED
           MOVE LOW-VALUES TO WS-P3-KEY
           PERFORM START-P3-BROWSE
           IF WS-BROWSE-MORE
               PERFORM NEXT-P3-RECORD
           END-IF
           PERFORM UNTIL WS-BROWSE-DONE
               IF RSV-ROOM = WS-ROOM-NO
                   ADD 1 TO WS-RESERVED
                   SET WS-BROWSE-DONE TO TRUE
               ELSE
                   PERFORM NEXT-P3-RECORD
               END-IF
           END-PERFORM
           PERFORM END-P3-BROWSE.

       START-P3-BROWSE.
           EXEC CICS STARTBR FILE('BIRSVP3')
                RIDFLD(WS-P3-KEY)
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
                   MOVE 'START-P3-BROWSE' TO ER-PARAGRAPH
                   MOVE 'STARTBR BIRSVP3' TO ER-COMMAND
                   MOVE 'BIRSVP3' TO ER-FILE
                   MOVE WS-P3-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * The path is not unique, so DUPKEY is a normal read.
       NEXT-P3-RECORD.
           EXEC CICS READNEXT FILE('BIRSVP3')
                INTO(BIRSV-REC)
                RIDFLD(WS-P3-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
               WHEN DFHRESP(DUPKEY)
                   CONTINUE
               WHEN DFHRESP(ENDFILE)
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'NEXT-P3-RECORD' TO ER-PARAGRAPH
                   MOVE 'READNEXT BIRSVP3' TO ER-COMMAND
                   MOVE 'BIRSVP3' TO ER-FILE
                   MOVE WS-P3-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

       END-P3-BROWSE.
           IF WS-BROWSE-STARTED
               EXEC CICS ENDBR FILE('BIRSVP3')
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   MOVE 'END-P3-BROWSE' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIRSVP3' TO ER-COMMAND
                   MOVE 'BIRSVP3' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      *---------------------------------------------------------------*
      * F10: recheck, read for update, apply, as one unit of work.
      *---------------------------------------------------------------*

       CONFIRM-UPDATE.
           IF CTL-AUDIT-RUNNING
               MOVE 'BI004E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE CA-STATE TO WS-SAVED-STATE
               SET CA-STATE-ENTRY TO TRUE
               IF CA-SCREEN = WS-TYPE-SCREEN
                   PERFORM APPLY-TYPE
               ELSE
                   PERFORM APPLY-ROOM
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

       APPLY-ROOM.
           MOVE RM-ROOMNO TO WS-ROOM-NO
           MOVE RM-ROOMNO (1:1) TO WS-DIGIT
           MOVE 'ROM' TO WS-AUDIT-FILE
           MOVE RM-ROOMNO TO WS-AUDIT-KEY
           EVALUATE TRUE
               WHEN CA-ACTION-ADD
                   PERFORM APPLY-ROOM-ADD
               WHEN CA-ACTION-CHANGE
                   PERFORM APPLY-ROOM-CHANGE
               WHEN OTHER
                   PERFORM APPLY-ROOM-DELETE
           END-EVALUATE.

      * The room type, read for update, cannot go meanwhile; DUPREC
      * means another user added the room since Enter.
       APPLY-ROOM-ADD.
           MOVE RM-TYPE TO RTY-CODE
           PERFORM LOCK-TYPE
           IF WS-TYPE-GONE
               PERFORM ROLL-BACK
               SET WS-ERROR-TYPE TO TRUE
               MOVE 'BI013E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE RTY-DESC TO RM-TDESC
               MOVE SPACES TO BIROM-REC
               MOVE WS-ROOM-NO TO ROM-NUMBER ROM-P1-NUMBER
               MOVE RM-TYPE TO ROM-TYPE
               MOVE WS-DIGIT TO ROM-FLOOR
               MOVE RM-STATUS TO ROM-STATUS
               MOVE RM-HKEEP TO ROM-HKEEP
               MOVE ZERO TO ROM-OCCUPIED-BY ROM-CHANGE-COUNT
               EXEC CICS WRITE FILE('BIROM')
                    FROM(BIROM-REC)
                    RIDFLD(ROM-NUMBER)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                       MOVE 'A' TO WS-AUDIT-ACTION
                       PERFORM FINISH-UPDATE
                       MOVE 'BI715I' TO ED-MSG-ID
                       PERFORM FORMAT-ROOM-MESSAGE
                   WHEN DFHRESP(DUPREC)
                       PERFORM ROLL-BACK
                       SET WS-ERROR-KEY TO TRUE
                       MOVE 'BI703E' TO ED-MSG-ID
                       PERFORM FORMAT-ROOM-MESSAGE
                   WHEN OTHER
                       MOVE 'APPLY-ROOM-ADD' TO ER-PARAGRAPH
                       MOVE 'WRITE BIROM' TO ER-COMMAND
                       MOVE 'BIROM' TO ER-FILE
                       MOVE ROM-NUMBER TO ER-RIDFLD
                       PERFORM CHECK-UPDATE-RESP
               END-EVALUATE
           END-IF.

      * BR-28 on the room as read, BR-24 again, then the room read for
      * update with its counter compared once more, and REWRITE.
       APPLY-ROOM-CHANGE.
           PERFORM CHECK-CURRENT-ROOM
           IF WS-RECORD-FOUND
               IF RM-TYPE NOT = WS-OLD-TYPE
                   MOVE RM-TYPE TO RTY-CODE
                   PERFORM READ-TYPE
                   IF WS-TYPE-GONE
                       SET WS-ERROR-TYPE TO TRUE
                       MOVE 'BI013E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   END-IF
               END-IF
               IF WS-NO-ERROR
                   PERFORM TEST-ROOM-CHANGE-RULES
               END-IF
               IF WS-NO-ERROR
                   PERFORM LOCK-CURRENT-ROOM
               END-IF
               IF WS-NO-ERROR AND WS-RECORD-FOUND
                   PERFORM REWRITE-ROOM
               END-IF
           END-IF.

      * A new type is read for update, so it cannot go meanwhile.
       REWRITE-ROOM.
           IF RM-TYPE NOT = WS-OLD-TYPE
               MOVE RM-TYPE TO RTY-CODE
               PERFORM LOCK-TYPE
           ELSE
               SET WS-TYPE-FOUND TO TRUE
           END-IF
           IF WS-TYPE-GONE
               PERFORM ROLL-BACK
               SET WS-ERROR-TYPE TO TRUE
               MOVE 'BI013E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE RM-TYPE TO ROM-TYPE
               MOVE WS-ROOM-NO TO ROM-P1-NUMBER
               MOVE RM-STATUS TO ROM-STATUS
               MOVE RM-HKEEP TO ROM-HKEEP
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
               MOVE 'C' TO WS-AUDIT-ACTION
               PERFORM FINISH-UPDATE
               MOVE ROM-TYPE TO WS-OLD-TYPE
               MOVE ROM-STATUS TO WS-OLD-STATUS
               MOVE ROM-HKEEP TO WS-OLD-HKEEP
               PERFORM SHOW-ROOM
               MOVE 'BI716I' TO ED-MSG-ID
               PERFORM FORMAT-ROOM-MESSAGE
           END-IF.

      * BR-28, then BR-24 and BR-25 again, then a DELETE of the room
      * read for update.
       APPLY-ROOM-DELETE.
           PERFORM CHECK-CURRENT-ROOM
           IF WS-RECORD-FOUND
               PERFORM TEST-ROOM-DELETE-RULES
               IF WS-NO-ERROR
                   PERFORM LOCK-CURRENT-ROOM
               ELSE
                   PERFORM CLEAR-ROOM
               END-IF
               IF WS-NO-ERROR AND WS-RECORD-FOUND
                   EXEC CICS DELETE FILE('BIROM')
                        RESP(WS-RESP)
                        RESP2(WS-RESP2)
                   END-EXEC
                   MOVE 'APPLY-ROOM-DELETE' TO ER-PARAGRAPH
                   MOVE 'DELETE BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   MOVE WS-ROOM-NO TO ER-RIDFLD
                   PERFORM CHECK-UPDATE-RESP
                   MOVE 'D' TO WS-AUDIT-ACTION
                   PERFORM FINISH-UPDATE
                   PERFORM CLEAR-ROOM
                   MOVE 'BI717I' TO ED-MSG-ID
                   PERFORM FORMAT-ROOM-MESSAGE
               END-IF
           END-IF.

      * The room of the confirm state as it is now: a room gone shows
      * BI010E, a changed counter BI005E with the current data; both
      * leave WS-RECORD-GONE set, so the update stops.
       CHECK-CURRENT-ROOM.
           MOVE CA-CNT-VALUE (WS-SLOT) TO WS-SEEN-COUNT
           PERFORM READ-ROOM
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   PERFORM SHOW-ROOM-GONE
               WHEN WS-READ-COUNT NOT = WS-SEEN-COUNT
                   PERFORM SHOW-CHANGED-ROOM
                   SET WS-RECORD-GONE TO TRUE
           END-EVALUATE.

      * The same under the update lock, which holds until SYNCPOINT.
       LOCK-CURRENT-ROOM.
           PERFORM LOCK-ROOM
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   PERFORM ROLL-BACK
                   PERFORM SHOW-ROOM-GONE
               WHEN ROM-CHANGE-COUNT NOT = WS-SEEN-COUNT
                   PERFORM ROLL-BACK
                   PERFORM SHOW-CHANGED-ROOM
                   SET WS-RECORD-GONE TO TRUE
           END-EVALUATE.

       SHOW-ROOM-GONE.
           PERFORM CLEAR-ROOM
           SET WS-ERROR-KEY TO TRUE
           MOVE 'BI010E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE.

      * BI005E: the room as just read replaces the input; the confirm
      * state ends.
       SHOW-CHANGED-ROOM.
           PERFORM SHOW-ROOM
           MOVE 'BI005E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE.

       APPLY-TYPE.
           MOVE 'RTY' TO WS-AUDIT-FILE
           MOVE RT-CODE TO WS-AUDIT-KEY
           EVALUATE TRUE
               WHEN CA-ACTION-ADD
                   PERFORM APPLY-TYPE-ADD
               WHEN CA-ACTION-CHANGE
                   PERFORM APPLY-TYPE-CHANGE
               WHEN OTHER
                   PERFORM APPLY-TYPE-DELETE
           END-EVALUATE.

      * DUPREC means another user added the room type since Enter.
       APPLY-TYPE-ADD.
           PERFORM PARSE-SHOWN-TYPE
           MOVE SPACES TO BIRTY-REC
           MOVE RT-CODE TO RTY-CODE
           PERFORM MOVE-TYPE-FIELDS
           MOVE ZERO TO RTY-CHANGE-COUNT
           EXEC CICS WRITE FILE('BIRTY')
                FROM(BIRTY-REC)
                RIDFLD(RTY-CODE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE 'A' TO WS-AUDIT-ACTION
                   PERFORM FINISH-UPDATE
                   MOVE 'BI718I' TO ED-MSG-ID
                   PERFORM FORMAT-TYPE-MESSAGE
               WHEN DFHRESP(DUPREC)
                   PERFORM ROLL-BACK
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI711E' TO ED-MSG-ID
                   PERFORM FORMAT-TYPE-MESSAGE
               WHEN OTHER
                   MOVE 'APPLY-TYPE-ADD' TO ER-PARAGRAPH
                   MOVE 'WRITE BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   MOVE RTY-CODE TO ER-RIDFLD
                   PERFORM CHECK-UPDATE-RESP
           END-EVALUATE.

      * BR-28 on the type read for update, BR-26 again, then REWRITE.
      * A new rate reaches later bookings only: reservations keep the
      * rate they were booked with.
       APPLY-TYPE-CHANGE.
           PERFORM LOCK-CURRENT-TYPE
           IF WS-TYPE-FOUND
               PERFORM PARSE-SHOWN-TYPE
               MOVE ZERO TO WS-LARGER
               IF WS-NEW-MAXOCC < RTY-MAXOCC
                   PERFORM COUNT-ALL-TYPE-RESERVATIONS
               END-IF
               IF WS-LARGER > ZERO
                   PERFORM ROLL-BACK
                   SET WS-ERROR-MAXOCC TO TRUE
                   MOVE 'BI723E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               ELSE
                   PERFORM MOVE-TYPE-FIELDS
                   MOVE RTY-CHANGE-COUNT TO WS-OLD-COUNT
                   PERFORM NEXT-COUNT
                   MOVE WS-NEW-COUNT TO RTY-CHANGE-COUNT
                   EXEC CICS REWRITE FILE('BIRTY')
                        FROM(BIRTY-REC)
                        RESP(WS-RESP)
                        RESP2(WS-RESP2)
                   END-EXEC
                   MOVE 'APPLY-TYPE-CHANGE' TO ER-PARAGRAPH
                   MOVE 'REWRITE BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   MOVE RTY-CODE TO ER-RIDFLD
                   PERFORM CHECK-UPDATE-RESP
                   MOVE 'C' TO WS-AUDIT-ACTION
                   PERFORM FINISH-UPDATE
                   MOVE 'BI719I' TO ED-MSG-ID
                   PERFORM FORMAT-TYPE-MESSAGE
               END-IF
           END-IF.

      * BR-28, then BR-26 again under the lock, then a DELETE of the
      * type read for update.
       APPLY-TYPE-DELETE.
           PERFORM LOCK-CURRENT-TYPE
           IF WS-TYPE-FOUND
               MOVE RT-CODE TO WS-CHECK-TYPE
               PERFORM COUNT-TYPE-ROOMS
               PERFORM COUNT-ALL-TYPE-RESERVATIONS
               IF WS-ROOMS > ZERO OR WS-RESERVED > ZERO
                   PERFORM ROLL-BACK
                   PERFORM CLEAR-TYPE
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI714E' TO ED-MSG-ID
                   PERFORM FORMAT-TYPE-MESSAGE
               ELSE
                   EXEC CICS DELETE FILE('BIRTY')
                        RESP(WS-RESP)
                        RESP2(WS-RESP2)
                   END-EXEC
                   MOVE 'APPLY-TYPE-DELETE' TO ER-PARAGRAPH
                   MOVE 'DELETE BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   MOVE RT-CODE TO ER-RIDFLD
                   PERFORM CHECK-UPDATE-RESP
                   MOVE 'D' TO WS-AUDIT-ACTION
                   PERFORM FINISH-UPDATE
                   PERFORM CLEAR-TYPE
                   MOVE 'BI720I' TO ED-MSG-ID
                   PERFORM FORMAT-TYPE-MESSAGE
               END-IF
           END-IF.

      * The type of the confirm state read for update: a type gone
      * shows BI010E, a changed counter BI005E with the current data;
      * both leave WS-TYPE-GONE set, so the update stops.
       LOCK-CURRENT-TYPE.
           MOVE CA-CNT-VALUE (WS-SLOT) TO WS-SEEN-COUNT
           MOVE RT-CODE TO RTY-CODE
           PERFORM LOCK-TYPE
           EVALUATE TRUE
               WHEN WS-TYPE-GONE
                   PERFORM ROLL-BACK
                   PERFORM CLEAR-TYPE
                   SET WS-ERROR-KEY TO TRUE
                   MOVE 'BI010E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RTY-CHANGE-COUNT NOT = WS-SEEN-COUNT
                   PERFORM ROLL-BACK
                   PERFORM SHOW-TYPE
                   MOVE 'BI005E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-TYPE-GONE TO TRUE
           END-EVALUATE.

      * The values checked at Enter, back from their screen form.
       PARSE-SHOWN-TYPE.
           MOVE RT-DESC TO WS-NEW-DESC
           MOVE RT-BEDS TO WS-NEW-BEDS
           MOVE RT-MAXOCC TO WS-NEW-MAXOCC
           MOVE RT-RATE TO ED-AMOUNT-TEXT
           MOVE SPACE TO ED-SIGN
           SET ED-CHECK-AMOUNT TO TRUE
           PERFORM CALL-EDIT-SERVICES
           MOVE ED-AMOUNT TO WS-NEW-RATE.

       MOVE-TYPE-FIELDS.
           MOVE WS-NEW-DESC TO RTY-DESC
           MOVE WS-NEW-BEDS TO RTY-BEDS
           MOVE WS-NEW-MAXOCC TO RTY-MAXOCC
           MOVE WS-NEW-RATE TO RTY-RATE.

      * BR-27: audit record and commit; the record stays shown.
       FINISH-UPDATE.
           PERFORM WRITE-AUDIT
           PERFORM COMMIT-UPDATE
           INITIALIZE CA-COUNTERS.

      * CHANGE-COUNT wraps from 9999999 to 0.
       NEXT-COUNT.
           IF WS-OLD-COUNT = 9999999
               MOVE ZERO TO WS-NEW-COUNT
           ELSE
               COMPUTE WS-NEW-COUNT = WS-OLD-COUNT + 1
           END-IF.

      * One 80-byte record per committed update, written inside the
      * unit of work so a rollback drops it too.
       WRITE-AUDIT.
           INITIALIZE BIVCAUD
           MOVE WS-BUSINESS-DATE TO AU-BUSINESS-DATE
           MOVE EIBTRNID TO AU-TRANSID
           MOVE WS-FUNCTION TO AU-FUNCTION
           MOVE WS-AUDIT-ACTION TO AU-ACTION
           IF WS-AUDIT-FILE = 'ROM'
               MOVE 'ROM' TO AU-FILE
           ELSE
               MOVE 'RTY' TO AU-FILE
           END-IF
           MOVE WS-AUDIT-KEY TO AU-KEY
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

       COMMIT-UPDATE.
           EXEC CICS SYNCPOINT
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'COMMIT-UPDATE' TO ER-PARAGRAPH
               MOVE 'SYNCPOINT' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF
           SET CA-FILES-OPEN TO TRUE.

      * Releases the locks of an update that does not apply.
       ROLL-BACK.
           EXEC CICS SYNCPOINT ROLLBACK
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'ROLL-BACK' TO ER-PARAGRAPH
               MOVE 'SYNCPOINT ROLLBACK' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * BIVJCLOS has made the files read-only for a batch job: the
      * action rolls back and the confirm state stays for a retry.
       UPDATES-ON-HOLD.
           PERFORM ROLL-BACK
           SET CA-FILES-HELD TO TRUE
           MOVE WS-SAVED-STATE TO CA-STATE
           MOVE 'BI004E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN
           PERFORM END-TASK.

      * The RESP of an update command: held files show BI004E, any
      * other failure goes to the error handler.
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
      * VSAM access by key.
      *---------------------------------------------------------------*

      * WS-ROOM-NO in; the room into WS-OLD-* and WS-READ-COUNT.
       READ-ROOM.
           MOVE WS-ROOM-NO TO ROM-NUMBER
           EXEC CICS READ FILE('BIROM')
                INTO(BIROM-REC)
                RIDFLD(ROM-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-RECORD-FOUND TO TRUE
                   PERFORM KEEP-OLD-ROOM
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-ROOM' TO ER-PARAGRAPH
                   MOVE 'READ BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   MOVE ROM-NUMBER TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the room stays locked until SYNCPOINT or rollback.
       LOCK-ROOM.
           MOVE WS-ROOM-NO TO ROM-NUMBER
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
               PERFORM KEEP-OLD-ROOM
           END-IF.

       KEEP-OLD-ROOM.
           MOVE ROM-TYPE TO WS-OLD-TYPE
           MOVE ROM-STATUS TO WS-OLD-STATUS
           MOVE ROM-HKEEP TO WS-OLD-HKEEP
           MOVE ROM-OCCUPIED-BY TO WS-OLD-OCCUPIED
           MOVE ROM-CHANGE-COUNT TO WS-READ-COUNT.

      * RTY-CODE in; the room type into BIRTY-REC.
       READ-TYPE.
           EXEC CICS READ FILE('BIRTY')
                INTO(BIRTY-REC)
                RIDFLD(RTY-CODE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-TYPE-FOUND TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-TYPE-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-TYPE' TO ER-PARAGRAPH
                   MOVE 'READ BIRTY' TO ER-COMMAND
                   MOVE 'BIRTY' TO ER-FILE
                   MOVE RTY-CODE TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the room type stays locked until SYNCPOINT or rollback.
       LOCK-TYPE.
           EXEC CICS READ FILE('BIRTY')
                INTO(BIRTY-REC)
                RIDFLD(RTY-CODE)
                UPDATE
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(NOTFND)
               SET WS-TYPE-GONE TO TRUE
           ELSE
               MOVE 'LOCK-TYPE' TO ER-PARAGRAPH
               MOVE 'READ BIRTY UPDATE' TO ER-COMMAND
               MOVE 'BIRTY' TO ER-FILE
               MOVE RTY-CODE TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               SET WS-TYPE-FOUND TO TRUE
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
