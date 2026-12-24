       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO04.
      *****************************************************************
      * BIVO04: Big Iron Inn check-in F04, variant V.
      * Transaction BV04, screen BI04A in mapset BIVM04.
      *
      * Assigns a room to a guest arriving today (BR-18). Pseudo-
      * conversational: each task ends with RETURN TRANSID and the
      * context area BIVCCOMM, whose CA-INPUT keeps the screen.
      * - Enter with a new reservation number reads BIRSV, BIGST and
      *   BIRTY by key, requires status B and arrival on the business
      *   date, and browses path BIROMP1 with the generic type key for
      *   the clean free rooms. The lowest one is proposed; a proposal
      *   enters the confirm state with the room open for overtyping.
      * - Enter with a room typed reads BIROM and checks it: BI403E to
      *   BI407E in this order.
      * - F10 reads the reservation and the room again with UPDATE,
      *   rechecks every rule and compares each CHANGE-COUNT with the
      *   context area (BR-28). It then rewrites both records, writes
      *   one audit record to TD queue BVAU and commits with SYNCPOINT
      *   (BR-27). The locks hold until SYNCPOINT, so two check-ins to
      *   one room take turns, and the second sees the room occupied.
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
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO04'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F04'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI04A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
      * BI04A lists at most this many rooms, then a plus sign.
       01  WS-FREE-LIMIT               PIC 9(2)  VALUE 19.
      * The screen, kept in CA-INPUT between tasks.
       01  WS-CHECKIN-INPUT.
           05  CK-FIELDS.
               10  CK-RESNO            PIC X(7).
               10  CK-ROOM             PIC X(3).
           05  CK-SHOWN.
               10  CK-GNAME            PIC X(46).
               10  CK-TYPE             PIC X(3).
               10  CK-TDESC            PIC X(30).
               10  CK-ARRIVAL          PIC X(10).
               10  CK-DEPART           PIC X(10).
               10  CK-GUESTS           PIC X.
               10  CK-NIGHTS           PIC X(2).
               10  CK-STATUS           PIC X(11).
               10  CK-FREE             PIC X(79).
      *    What the screen shows and which inputs it opens.
           05  CK-MODE                 PIC X.
      *        Nothing shown: only the reservation number is open.
               88  CK-MODE-EMPTY               VALUE SPACE.
      *        A reservation that cannot check in now.
               88  CK-MODE-REFUSED             VALUE 'R'.
      *        A reservation ready to check in: the room is open.
               88  CK-MODE-READY               VALUE 'S'.
      *        Checked in by this screen: the room is protected.
               88  CK-MODE-DONE                VALUE 'D'.
           05  CK-SHOWN-RESNO          PIC 9(7).
      * Slots of CA-COUNTER: the counters seen at Enter.
       01  WS-SLOTS.
           05  WS-SLOT-RSV             PIC 9     VALUE 1.
           05  WS-SLOT-ROM             PIC 9     VALUE 2.
      * Status names of the functional specification.
       01  WS-STATUS-TABLE.
           05  FILLER                  PIC X(12) VALUE 'BBooked'.
           05  FILLER                  PIC X(12) VALUE 'IChecked in'.
           05  FILLER                  PIC X(12) VALUE 'OChecked out'.
           05  FILLER                  PIC X(12) VALUE 'CCanceled'.
           05  FILLER                  PIC X(12) VALUE 'NNo-show'.
       01  WS-STATUS-NAMES REDEFINES WS-STATUS-TABLE.
           05  WS-STATUS-ENTRY         OCCURS 5 TIMES
                                       INDEXED BY WS-ST-IX.
               10  WS-STATUS-CODE      PIC X.
               10  WS-STATUS-NAME      PIC X(11).
       01  WS-VALUES.
           05  WS-BUSINESS-DATE        PIC 9(8).
           05  WS-RES-NO               PIC 9(7).
           05  WS-ROOM-NO              PIC 9(3).
           05  WS-NIGHTS               PIC S9(7).
           05  WS-FREE-COUNT           PIC 9(2).
           05  WS-FREE-FIRST           PIC 9(3).
           05  WS-FREE-PTR             PIC 9(3).
           05  WS-ROOM-EDIT            PIC 9(3).
           05  WS-NIGHTS-EDIT          PIC Z9.
           05  WS-SEEN-RSV-COUNT       PIC 9(7).
           05  WS-SEEN-ROM-COUNT       PIC 9(7).
           05  WS-OLD-COUNT            PIC 9(7) COMP-3.
           05  WS-NEW-COUNT            PIC 9(7) COMP-3.
      * A CCYYMMDD date in, its screen form YYYY-MM-DD out.
       01  WS-DATE-FORMAT.
           05  WS-DATE-NUMBER          PIC 9(8).
           05  WS-DATE-PARTS REDEFINES WS-DATE-NUMBER.
               10  WS-DATE-YEAR        PIC X(4).
               10  WS-DATE-MONTH       PIC X(2).
               10  WS-DATE-DAY         PIC X(2).
           05  WS-DATE-SHOWN           PIC X(10).
      * A number field: text in, its value out.
       01  WS-NUMBER-CHECK.
           05  WS-NUM-TEXT             PIC X(7).
           05  WS-NUM-DIGITS           PIC 9(2).
           05  WS-NUM-SPACES           PIC 9(2).
           05  WS-NUM-VALUE            PIC 9(7).
           05  WS-NUM-FLAG             PIC X.
               88  WS-NUM-GOOD                 VALUE 'G'.
               88  WS-NUM-EMPTY                VALUE 'E'.
               88  WS-NUM-BAD                  VALUE 'B'.
       01  WS-FLAGS.
           05  WS-SEND-MODE            PIC X.
               88  WS-SEND-ERASE               VALUE 'E'.
               88  WS-SEND-DATA                VALUE 'D'.
           05  WS-ERROR-FIELD          PIC X.
               88  WS-NO-ERROR                 VALUE SPACE.
               88  WS-ERROR-RESNO              VALUE 'R'.
               88  WS-ERROR-ROOM               VALUE 'M'.
           05  WS-RECORD-STATE         PIC X.
               88  WS-RECORD-FOUND             VALUE 'F'.
               88  WS-RECORD-GONE              VALUE 'G'.
           05  WS-ROOM-STATE           PIC X.
               88  WS-ROOM-OK                  VALUE 'Y'.
               88  WS-ROOM-REFUSED             VALUE 'N'.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
      * Browse of path BIROMP1: type and number, the type generic.
       01  WS-BROWSE.
           05  WS-P1-KEY.
               10  WS-P1-TYPE          PIC X(3).
               10  WS-P1-NUMBER        PIC 9(3).
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
       COPY BIVCCTL.
       COPY BIVCRSV.
       COPY BIVCGST.
       COPY BIVCRTY.
       COPY BIVCROM.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM04.
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       CHECK-IN-MAIN.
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
               PERFORM START-CHECK-IN
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-CHECKIN-INPUT)
                 TO WS-CHECKIN-INPUT
               PERFORM SET-CONTEXT
               IF CA-STATE-CONFIRM
                   EVALUATE EIBAID
                       WHEN DFHENTER
                           PERFORM CHECK-TYPED-ROOM
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF10
                           PERFORM CONFIRM-CHECK-IN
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
           EXEC CICS RETURN TRANSID('BV04')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV04' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, context, keys and screen I/O.
      *---------------------------------------------------------------*

       START-CHECK-IN.
           IF EIBCALEN = 0 OR NOT CA-VALID
               INITIALIZE BIVCCOMM
               SET CA-VALID TO TRUE
           END-IF
           PERFORM SET-CONTEXT
           PERFORM CLEAR-SCREEN.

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

      * F12 outside the confirm state: an empty screen.
       CLEAR-SCREEN.
           INITIALIZE WS-CHECKIN-INPUT
           SET CK-MODE-EMPTY TO TRUE
           SET CA-STATE-ENTRY TO TRUE
           MOVE ZERO TO CA-RES-NO CA-ROOM-NO
           MOVE SPACES TO CA-ROOM-TYPE
           INITIALIZE CA-COUNTERS
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * F12 in the confirm state: the reservation number opens again.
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
      * back from the context area.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * Both inputs are numbers; underscores and nulls are blanks.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI04A') MAPSET('BIVM04')
                INTO(BI04AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE RESNOI TO CK-RESNO
                   MOVE ROOMI TO CK-ROOM
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO CK-FIELDS
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI04A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT CK-FIELDS REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE.

      * Builds BI04A from WS-CHECKIN-INPUT and keeps that copy in the
      * context area.
       SEND-SCREEN.
           MOVE LOW-VALUES TO BI04AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE CK-RESNO TO RESNOO
           MOVE CK-ROOM TO ROOMO
           MOVE CK-GNAME TO GNAMEO
           MOVE CK-TYPE TO RTYPEO
           MOVE CK-TDESC TO TDESCO
           MOVE CK-ARRIVAL TO ARRIVALO
           MOVE CK-DEPART TO DEPARTO
           MOVE CK-GUESTS TO GUESTSO
           MOVE CK-NIGHTS TO NIGHTSO
           MOVE CK-STATUS TO RSTATUSO
           MOVE CK-FREE TO FREEO
           PERFORM SET-ATTRIBUTES
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-CHECKIN-INPUT
             TO CA-INPUT (1:LENGTH OF WS-CHECKIN-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI04A') MAPSET('BIVM04')
                    FROM(BI04AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI04A') MAPSET('BIVM04')
                    FROM(BI04AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI04A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * The confirm state protects the number and keeps the room open;
      * the room is open only for a reservation ready to check in.
      * The field in error turns bright and takes the cursor;
      * otherwise the cursor rests on the first open input.
       SET-ATTRIBUTES.
           IF CA-STATE-CONFIRM
               MOVE AT-ASKIP-FSET TO RESNOA
           ELSE
               MOVE AT-UNPROT-FSET TO RESNOA
           END-IF
           IF CA-STATE-CONFIRM OR CK-MODE-READY
               MOVE AT-UNPROT-FSET TO ROOMA
           ELSE
               MOVE AT-ASKIP-FSET TO ROOMA
           END-IF
           EVALUATE TRUE
               WHEN WS-ERROR-RESNO
                   MOVE AT-UNPROT-BRT-FSET TO RESNOA
                   MOVE AT-CURSOR-LENGTH TO RESNOL
               WHEN WS-ERROR-ROOM
                   MOVE AT-UNPROT-BRT-FSET TO ROOMA
                   MOVE AT-CURSOR-LENGTH TO ROOML
               WHEN CA-STATE-CONFIRM OR CK-MODE-READY
                   MOVE AT-CURSOR-LENGTH TO ROOML
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO RESNOL
           END-EVALUATE.

      *---------------------------------------------------------------*
      * Enter: show a reservation, propose a room or check one.
      *---------------------------------------------------------------*

      * A new number, or a room left blank, shows the reservation and
      * proposes a room; the same number with a room checks that room.
       CHECK-ENTRIES.
           PERFORM RECEIVE-SCREEN
           PERFORM CHECK-RESERVATION-NUMBER
           IF WS-NO-ERROR
               IF WS-RES-NO NOT = CK-SHOWN-RESNO
                  OR NOT CK-MODE-READY
                  OR CK-ROOM = SPACES
                   PERFORM SHOW-AND-PROPOSE
               ELSE
                   PERFORM RECHECK-AND-CHECK-ROOM
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Enter in the confirm state: the room, possibly overtyped, is
      * checked again on current data.
       CHECK-TYPED-ROOM.
           PERFORM RECEIVE-SCREEN
           MOVE CK-SHOWN-RESNO TO WS-RES-NO
           MOVE WS-RES-NO TO CK-RESNO
           PERFORM RECHECK-AND-CHECK-ROOM
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BI009E, BI025E: the number is required and numeric.
       CHECK-RESERVATION-NUMBER.
           MOVE CK-RESNO TO WS-NUM-TEXT
           PERFORM PARSE-NUMBER
           EVALUATE TRUE
               WHEN WS-NUM-EMPTY
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-RESNO TO TRUE
               WHEN WS-NUM-BAD
                   MOVE 'BI025E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-RESNO TO TRUE
               WHEN OTHER
                   MOVE WS-NUM-VALUE TO WS-RES-NO
                   MOVE WS-RES-NO TO CK-RESNO
           END-EVALUATE.

      * First Enter of a reservation: BI011E, BI401E, BI402E, then the
      * free rooms and the proposal (BR-18), BI408W or BI409I.
       SHOW-AND-PROPOSE.
           SET CA-STATE-ENTRY TO TRUE
           MOVE SPACES TO CK-ROOM
           PERFORM SHOW-RESERVATION
           IF WS-NO-ERROR
               PERFORM LIST-FREE-ROOMS
               IF WS-FREE-COUNT = ZERO
                   SET CK-MODE-REFUSED TO TRUE
                   MOVE 'BI408W' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               ELSE
                   MOVE WS-FREE-FIRST TO WS-ROOM-EDIT
                   MOVE WS-ROOM-EDIT TO CK-ROOM
                   PERFORM CHECK-ROOM
               END-IF
           END-IF.

      * Same reservation, room typed: reread the reservation, refresh
      * the free rooms and check the room.
       RECHECK-AND-CHECK-ROOM.
           SET CA-STATE-ENTRY TO TRUE
           PERFORM SHOW-RESERVATION
           IF WS-NO-ERROR
               PERFORM LIST-FREE-ROOMS
               PERFORM CHECK-ROOM
           END-IF.

      * Reads and shows the reservation of WS-RES-NO and checks that
      * it can check in today. Keeps its counter for F10.
       SHOW-RESERVATION.
           PERFORM READ-RESERVATION
           IF WS-RECORD-GONE
               PERFORM CLEAR-RESERVATION
               MOVE 'BI011E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-RESNO TO TRUE
           ELSE
               PERFORM MOVE-RESERVATION
               PERFORM CHECK-CAN-CHECK-IN
           END-IF.

      * BR-18: status B (BI401E) and arrival today (BI402E).
       CHECK-CAN-CHECK-IN.
           EVALUATE TRUE
               WHEN NOT RSV-ST-BOOKED
                   SET CK-MODE-REFUSED TO TRUE
                   MOVE SPACES TO CK-ROOM CK-FREE
                   MOVE SPACES TO ED-VALUES
                   MOVE CK-STATUS TO ED-VALUE (1)
                   MOVE 'BI401E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE-VALUES
                   SET WS-ERROR-RESNO TO TRUE
               WHEN RSV-ARRIVAL NOT = WS-BUSINESS-DATE
                   SET CK-MODE-REFUSED TO TRUE
                   MOVE SPACES TO CK-ROOM CK-FREE
                   MOVE SPACES TO ED-VALUES
                   MOVE CK-ARRIVAL TO ED-VALUE (1)
                   MOVE 'BI402E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE-VALUES
                   SET WS-ERROR-RESNO TO TRUE
               WHEN OTHER
                   SET CK-MODE-READY TO TRUE
           END-EVALUATE.

      * The reservation fields of the screen and the counter seen.
       MOVE-RESERVATION.
           MOVE WS-RES-NO TO CK-SHOWN-RESNO CA-RES-NO
           MOVE RSV-CHANGE-COUNT TO CA-CNT-VALUE (WS-SLOT-RSV)
           MOVE 'BIRSV' TO CA-CNT-FILE (WS-SLOT-RSV)
           MOVE CK-RESNO TO CA-CNT-KEY (WS-SLOT-RSV)
           MOVE SPACES TO CK-GNAME
           STRING FUNCTION TRIM (GST-LAST) DELIMITED BY SIZE
                  ', ' DELIMITED BY SIZE
                  FUNCTION TRIM (GST-FIRST) DELIMITED BY SIZE
             INTO CK-GNAME
           END-STRING
           MOVE RSV-TYPE TO CK-TYPE CA-ROOM-TYPE
           MOVE RTY-DESC TO CK-TDESC
           MOVE RSV-ARRIVAL TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO CK-ARRIVAL
           MOVE RSV-DEPART TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO CK-DEPART
           MOVE RSV-GUESTS TO CK-GUESTS
      *    BR-02: the stay has departure minus arrival nights.
           COMPUTE WS-NIGHTS = FUNCTION INTEGER-OF-DATE (RSV-DEPART)
                             - FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
           MOVE WS-NIGHTS TO WS-NIGHTS-EDIT
           MOVE WS-NIGHTS-EDIT TO CK-NIGHTS
           SET WS-ST-IX TO 1
           SEARCH WS-STATUS-ENTRY
               AT END
                   MOVE RSV-STATUS TO CK-STATUS
               WHEN WS-STATUS-CODE (WS-ST-IX) = RSV-STATUS
                   MOVE WS-STATUS-NAME (WS-ST-IX) TO CK-STATUS
           END-SEARCH.

      * CCYYMMDD to YYYY-MM-DD; the zero date shows blank.
       FORMAT-DATE.
           MOVE SPACES TO WS-DATE-SHOWN
           IF WS-DATE-NUMBER NOT = ZERO
               STRING WS-DATE-YEAR '-' WS-DATE-MONTH '-' WS-DATE-DAY
                      DELIMITED BY SIZE
                 INTO WS-DATE-SHOWN
               END-STRING
           END-IF.

      * Everything below the reservation number goes blank.
       CLEAR-RESERVATION.
           MOVE SPACES TO CK-ROOM
           INITIALIZE CK-SHOWN
           MOVE ZERO TO CK-SHOWN-RESNO CA-RES-NO CA-ROOM-NO
           SET CK-MODE-EMPTY TO TRUE
           INITIALIZE CA-COUNTERS.

      * BI403E to BI407E in this order; a room that passes enters the
      * confirm state with its counter kept for F10 (BI409I).
       CHECK-ROOM.
           MOVE CK-ROOM TO WS-NUM-TEXT
           PERFORM PARSE-NUMBER
           EVALUATE TRUE
               WHEN WS-NUM-EMPTY
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-ROOM TO TRUE
               WHEN WS-NUM-BAD OR WS-NUM-VALUE > 999
                   MOVE 'BI025E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-ROOM TO TRUE
               WHEN OTHER
                   MOVE WS-NUM-VALUE TO WS-ROOM-NO WS-ROOM-EDIT
                   MOVE WS-ROOM-EDIT TO CK-ROOM
                   PERFORM READ-ROOM
                   PERFORM TEST-ROOM-RULES
                   IF WS-ROOM-OK
                       MOVE WS-ROOM-NO TO CA-ROOM-NO
                       MOVE ROM-CHANGE-COUNT
                         TO CA-CNT-VALUE (WS-SLOT-ROM)
                       MOVE 'BIROM' TO CA-CNT-FILE (WS-SLOT-ROM)
                       MOVE CK-ROOM TO CA-CNT-KEY (WS-SLOT-ROM)
                       MOVE 2 TO CA-COUNTER-USED
                       SET CA-STATE-CONFIRM TO TRUE
                       MOVE 'BI409I' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   END-IF
           END-EVALUATE.

      * The room just read against BR-18; sets the message on failure.
       TEST-ROOM-RULES.
           SET WS-ROOM-REFUSED TO TRUE
           MOVE SPACES TO ED-VALUES
           MOVE CK-ROOM TO ED-VALUE (1)
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   MOVE 'BI403E' TO ED-MSG-ID
               WHEN ROM-TYPE NOT = CA-ROOM-TYPE
                   MOVE CA-ROOM-TYPE TO ED-VALUE (2)
                   MOVE 'BI404E' TO ED-MSG-ID
               WHEN NOT ROM-IN-SERVICE
                   MOVE 'BI405E' TO ED-MSG-ID
               WHEN NOT ROM-VACANT
                   MOVE 'BI406E' TO ED-MSG-ID
               WHEN NOT ROM-CLEAN
                   MOVE 'BI407E' TO ED-MSG-ID
               WHEN OTHER
                   SET WS-ROOM-OK TO TRUE
           END-EVALUATE
           IF WS-ROOM-REFUSED
               PERFORM FORMAT-MESSAGE-VALUES
               SET WS-ERROR-ROOM TO TRUE
           END-IF.

      * Up to 19 clean free rooms of the type, each followed by a
      * space, and a plus sign when more exist; the first is kept.
      * Path BIROMP1 runs by type and number, so a browse with the
      * generic type key reads the rooms of the type in number order.
       LIST-FREE-ROOMS.
           MOVE SPACES TO CK-FREE
           MOVE ZERO TO WS-FREE-COUNT WS-FREE-FIRST
           MOVE 1 TO WS-FREE-PTR
           MOVE CA-ROOM-TYPE TO WS-P1-TYPE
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
                   MOVE 'LIST-FREE-ROOMS' TO ER-PARAGRAPH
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
                       IF ROM-TYPE NOT = CA-ROOM-TYPE
                           SET WS-BROWSE-DONE TO TRUE
                       ELSE
                           PERFORM ADD-FREE-ROOM
                       END-IF
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'LIST-FREE-ROOMS' TO ER-PARAGRAPH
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
                   MOVE 'LIST-FREE-ROOMS' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIROMP1' TO ER-COMMAND
                   MOVE 'BIROMP1' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      * A room in service, vacant and clean joins the list; the
      * twentieth such room only adds the plus sign and ends it.
       ADD-FREE-ROOM.
           IF ROM-IN-SERVICE AND ROM-VACANT AND ROM-CLEAN
               ADD 1 TO WS-FREE-COUNT
               IF WS-FREE-COUNT = 1
                   MOVE ROM-NUMBER TO WS-FREE-FIRST
               END-IF
               IF WS-FREE-COUNT > WS-FREE-LIMIT
                   STRING '+' DELIMITED BY SIZE
                     INTO CK-FREE WITH POINTER WS-FREE-PTR
                   END-STRING
                   SET WS-BROWSE-DONE TO TRUE
               ELSE
                   MOVE ROM-NUMBER TO WS-ROOM-EDIT
                   STRING WS-ROOM-EDIT DELIMITED BY SIZE
                          ' ' DELIMITED BY SIZE
                     INTO CK-FREE WITH POINTER WS-FREE-PTR
                   END-STRING
               END-IF
           END-IF.

      *---------------------------------------------------------------*
      * F10: check in on current data, as one unit of work.
      *---------------------------------------------------------------*

      * An overtyped room is checked first, never applied unchecked.
       CONFIRM-CHECK-IN.
           PERFORM RECEIVE-SCREEN
           MOVE CK-ROOM TO WS-NUM-TEXT
           PERFORM PARSE-NUMBER
           EVALUATE TRUE
               WHEN NOT WS-NUM-GOOD OR WS-NUM-VALUE NOT = CA-ROOM-NO
                   MOVE CK-SHOWN-RESNO TO WS-RES-NO
                   MOVE WS-RES-NO TO CK-RESNO
                   PERFORM RECHECK-AND-CHECK-ROOM
               WHEN CTL-AUDIT-RUNNING
                   MOVE 'BI004E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   PERFORM APPLY-CHECK-IN
           END-EVALUATE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BR-28: lock both records, recheck the rules, then the counters.
      * A rule that fails keeps its own message (BI406E for a room
      * taken meanwhile) and proposes the next free room.
       APPLY-CHECK-IN.
           SET CA-STATE-ENTRY TO TRUE
           MOVE CK-SHOWN-RESNO TO WS-RES-NO
           MOVE CA-CNT-VALUE (WS-SLOT-RSV) TO WS-SEEN-RSV-COUNT
           MOVE CA-CNT-VALUE (WS-SLOT-ROM) TO WS-SEEN-ROM-COUNT
           MOVE CA-ROOM-NO TO WS-ROOM-NO
           PERFORM LOCK-RESERVATION
           IF WS-RECORD-GONE
               PERFORM ROLL-BACK
               PERFORM CLEAR-RESERVATION
               MOVE 'BI010E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-RESNO TO TRUE
           ELSE
               PERFORM READ-GUEST-AND-TYPE
               PERFORM MOVE-RESERVATION
               PERFORM CHECK-CAN-CHECK-IN
               IF WS-NO-ERROR
                   MOVE WS-ROOM-NO TO WS-ROOM-EDIT
                   MOVE WS-ROOM-EDIT TO CK-ROOM
                   PERFORM LOCK-ROOM
                   PERFORM TEST-ROOM-RULES
               END-IF
               EVALUATE TRUE
                   WHEN NOT WS-NO-ERROR
                       PERFORM ROLL-BACK
                       PERFORM PROPOSE-AGAIN
                   WHEN RSV-CHANGE-COUNT NOT = WS-SEEN-RSV-COUNT
                     OR ROM-CHANGE-COUNT NOT = WS-SEEN-ROM-COUNT
                       PERFORM SHOW-CHANGED-DATA
                   WHEN OTHER
                       PERFORM REWRITE-RECORDS
               END-EVALUATE
           END-IF.

      * After a failed recheck: refreshed free rooms, a new proposal.
       PROPOSE-AGAIN.
           IF CK-MODE-READY
               PERFORM LIST-FREE-ROOMS
               IF WS-FREE-COUNT = ZERO
                   MOVE SPACES TO CK-ROOM
               ELSE
                   MOVE WS-FREE-FIRST TO WS-ROOM-EDIT
                   MOVE WS-ROOM-EDIT TO CK-ROOM
               END-IF
           END-IF.

      * BI005E with the current data; the confirm state ends.
       SHOW-CHANGED-DATA.
           PERFORM ROLL-BACK
           PERFORM PROPOSE-AGAIN
           MOVE 'BI005E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE.

      * BR-18: status I and the room in the reservation, the
      * reservation in the room; one audit record, then SYNCPOINT.
       REWRITE-RECORDS.
           SET RSV-ST-CHECKED-IN TO TRUE
           MOVE WS-ROOM-NO TO RSV-ROOM
           MOVE RSV-CHANGE-COUNT TO WS-OLD-COUNT
           PERFORM NEXT-COUNT
           MOVE WS-NEW-COUNT TO RSV-CHANGE-COUNT
           EXEC CICS REWRITE FILE('BIRSV')
                FROM(BIRSV-REC)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'REWRITE-RECORDS' TO ER-PARAGRAPH
           MOVE 'REWRITE BIRSV' TO ER-COMMAND
           MOVE 'BIRSV' TO ER-FILE
           MOVE RSV-NUMBER TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP
           MOVE WS-RES-NO TO ROM-OCCUPIED-BY
           MOVE ROM-CHANGE-COUNT TO WS-OLD-COUNT
           PERFORM NEXT-COUNT
           MOVE WS-NEW-COUNT TO ROM-CHANGE-COUNT
           EXEC CICS REWRITE FILE('BIROM')
                FROM(BIROM-REC)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'REWRITE BIROM' TO ER-COMMAND
           MOVE 'BIROM' TO ER-FILE
           MOVE ROM-NUMBER TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP
           PERFORM WRITE-AUDIT
           PERFORM COMMIT-UPDATE
           SET CK-MODE-DONE TO TRUE
           MOVE WS-STATUS-NAME (2) TO CK-STATUS
           PERFORM LIST-FREE-ROOMS
           INITIALIZE CA-COUNTERS
           MOVE SPACES TO ED-VALUES
           MOVE CK-ROOM TO ED-VALUE (1)
           MOVE 'BI410I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

      * CHANGE-COUNT wraps from 9999999 to 0.
       NEXT-COUNT.
           IF WS-OLD-COUNT = 9999999
               MOVE ZERO TO WS-NEW-COUNT
           ELSE
               COMPUTE WS-NEW-COUNT = WS-OLD-COUNT + 1
           END-IF.

      * One 80-byte record per committed update, written inside the
      * unit of work so a rollback drops it too. K means check-in.
       WRITE-AUDIT.
           INITIALIZE BIVCAUD
           MOVE WS-BUSINESS-DATE TO AU-BUSINESS-DATE
           MOVE EIBTRNID TO AU-TRANSID
           MOVE WS-FUNCTION TO AU-FUNCTION
           MOVE 'K' TO AU-ACTION
           MOVE 'RSV' TO AU-FILE
           MOVE WS-RES-NO TO AU-KEY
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

      * BR-27: both rewrites and the audit record commit together.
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

      * Releases the record locks of a check-in that does not apply.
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

      * BR-29 for VSAM: BIVJCLOS has switched the files to read-only
      * for a batch job. Nothing of this action stays; the confirm
      * state stays, so F10 works again once BIVJOPEN has run.
       UPDATES-ON-HOLD.
           PERFORM ROLL-BACK
           SET CA-FILES-HELD TO TRUE
           SET CA-STATE-CONFIRM TO TRUE
           MOVE 'BI004E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN
           PERFORM END-TASK.

      * The RESP of an update command: the caller has named the
      * paragraph, command, file and key for the error handler.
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
      * VSAM access.
      *---------------------------------------------------------------*

      * The reservation by key, then its guest and room type.
       READ-RESERVATION.
           MOVE WS-RES-NO TO RSV-NUMBER
           EXEC CICS READ FILE('BIRSV')
                INTO(BIRSV-REC)
                RIDFLD(RSV-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-RECORD-FOUND TO TRUE
                   PERFORM READ-GUEST-AND-TYPE
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-RESERVATION' TO ER-PARAGRAPH
                   MOVE 'READ BIRSV' TO ER-COMMAND
                   MOVE 'BIRSV' TO ER-FILE
                   MOVE RSV-NUMBER TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the reservation keeps its lock until SYNCPOINT.
       LOCK-RESERVATION.
           MOVE WS-RES-NO TO RSV-NUMBER
           EXEC CICS READ FILE('BIRSV')
                INTO(BIRSV-REC)
                RIDFLD(RSV-NUMBER)
                UPDATE
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(NOTFND)
               SET WS-RECORD-GONE TO TRUE
           ELSE
               MOVE 'LOCK-RESERVATION' TO ER-PARAGRAPH
               MOVE 'READ BIRSV UPDATE' TO ER-COMMAND
               MOVE 'BIRSV' TO ER-FILE
               MOVE RSV-NUMBER TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               SET WS-RECORD-FOUND TO TRUE
           END-IF.

      * BR-23 and BR-25 keep the guest and the room type on file while
      * a reservation names them, so a missing one is a failure.
       READ-GUEST-AND-TYPE.
           MOVE RSV-GUEST TO GST-NUMBER
           EXEC CICS READ FILE('BIGST')
                INTO(BIGST-REC)
                RIDFLD(GST-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'READ-GUEST-AND-TYPE' TO ER-PARAGRAPH
               MOVE 'READ BIGST' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           MOVE RSV-TYPE TO RTY-CODE
           EXEC CICS READ FILE('BIRTY')
                INTO(BIRTY-REC)
                RIDFLD(RTY-CODE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'READ-GUEST-AND-TYPE' TO ER-PARAGRAPH
               MOVE 'READ BIRTY' TO ER-COMMAND
               MOVE 'BIRTY' TO ER-FILE
               MOVE RTY-CODE TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF.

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
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-ROOM' TO ER-PARAGRAPH
                   MOVE 'READ BIROM' TO ER-COMMAND
                   MOVE 'BIROM' TO ER-FILE
                   MOVE ROM-NUMBER TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the room keeps its lock until SYNCPOINT, so two check-ins
      * to one room take turns.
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
           END-IF.

      *---------------------------------------------------------------*
      * Numbers, edit services, messages and failures.
      *---------------------------------------------------------------*

      * A number field: spaces around it are dropped; digits only,
      * so the text before the first space plus the spaces fill it.
       PARSE-NUMBER.
           MOVE FUNCTION TRIM (WS-NUM-TEXT) TO WS-NUM-TEXT
           MOVE ZERO TO WS-NUM-DIGITS WS-NUM-SPACES WS-NUM-VALUE
           INSPECT WS-NUM-TEXT TALLYING WS-NUM-DIGITS
               FOR CHARACTERS BEFORE INITIAL SPACE
           INSPECT WS-NUM-TEXT TALLYING WS-NUM-SPACES FOR ALL SPACE
           EVALUATE TRUE
               WHEN WS-NUM-DIGITS = ZERO
                   SET WS-NUM-EMPTY TO TRUE
               WHEN WS-NUM-DIGITS + WS-NUM-SPACES
                    NOT = LENGTH OF WS-NUM-TEXT
                   SET WS-NUM-BAD TO TRUE
               WHEN WS-NUM-TEXT (1:WS-NUM-DIGITS) IS NOT NUMERIC
                   SET WS-NUM-BAD TO TRUE
               WHEN OTHER
                   SET WS-NUM-GOOD TO TRUE
                   COMPUTE WS-NUM-VALUE =
                       FUNCTION NUMVAL (WS-NUM-TEXT (1:WS-NUM-DIGITS))
           END-EVALUATE.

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
