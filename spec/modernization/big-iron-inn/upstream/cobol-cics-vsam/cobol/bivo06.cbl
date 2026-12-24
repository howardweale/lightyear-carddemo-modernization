       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO06.
      *****************************************************************
      * BIVO06: Big Iron Inn guest maintenance F06, variant V.
      * Transaction BV06, screen BI06A in mapset BIVM06.
      *
      * Adds, changes, deletes or shows one guest of the KSDS BIGST.
      * Pseudo-conversational: each task ends with RETURN TRANSID and
      * the context area BIVCCOMM, whose CA-INPUT keeps the screen.
      * - A checks the guest fields at once and enters the confirm
      *   state. F10 reads BICTL with UPDATE (BR-30), takes the next
      *   guest number, writes the guest and rewrites the control
      *   record with the number moved on.
      * - I, C and D read the guest by key and count its reservations
      *   through path BIRSVP1, whose key starts with the guest. C
      *   opens the guest fields, and the next Enter checks them. D
      *   refuses a guest with any reservation (BR-23).
      * - F10 reads the guest again with UPDATE and compares its
      *   CHANGE-COUNT with the context area (BR-28). D recounts the
      *   reservations under that lock. The update ends with REWRITE
      *   or DELETE, one audit record to TD queue BVAU and SYNCPOINT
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
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO06'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F06'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI06A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
      * The screen, kept in CA-INPUT between tasks.
       01  WS-GUEST-INPUT.
           05  GM-ACTION               PIC X.
           05  GM-GUESTNO              PIC X(6).
           05  GM-GUEST.
               10  GM-LAST             PIC X(25).
               10  GM-FIRST            PIC X(20).
               10  GM-ADDR1            PIC X(30).
               10  GM-ADDR2            PIC X(30).
               10  GM-CITY             PIC X(20).
               10  GM-POSTAL           PIC X(10).
               10  GM-COUNTRY          PIC X(2).
               10  GM-PHONE            PIC X(16).
               10  GM-EMAIL            PIC X(40).
               10  GM-LOYALTY          PIC X.
           05  GM-OPEN                 PIC X(3).
           05  GM-TOTAL                PIC X(3).
      *    What the screen shows and which inputs it opens.
           05  GM-MODE                 PIC X.
      *        Nothing shown: every input is open.
               88  GM-MODE-EMPTY               VALUE SPACE.
      *        A guest only shown: its fields are protected.
               88  GM-MODE-SHOWN               VALUE 'S'.
      *        A guest open for change, or just saved.
               88  GM-MODE-EDIT                VALUE 'E'.
      *        A new guest: the guest number is protected.
               88  GM-MODE-ADD                 VALUE 'A'.
           05  GM-SHOWN-GUESTNO        PIC 9(6).
      *    The guest fields as read, to tell a change from none.
           05  GM-READ-GUEST           PIC X(194).
      * Slot of CA-COUNTER: the guest counter seen at Enter.
       01  WS-SLOT-GST                 PIC 9     VALUE 1.
       01  WS-VALUES.
           05  WS-BUSINESS-DATE        PIC 9(8).
           05  WS-GUEST-NO             PIC 9(6).
           05  WS-OPEN-COUNT           PIC 9(5).
           05  WS-TOTAL-COUNT          PIC 9(5).
           05  WS-COUNT-EDIT           PIC ZZ9.
           05  WS-SEEN-GST-COUNT       PIC 9(7).
           05  WS-OLD-COUNT            PIC 9(7) COMP-3.
           05  WS-NEW-COUNT            PIC 9(7) COMP-3.
      * The state F10 started from, kept while the files are held.
       01  WS-SAVED-STATE              PIC X.
      * Character checks of the guest fields.
       01  WS-TEXT-CHECK.
           05  WS-POS                  PIC 9(2).
           05  WS-LENGTH               PIC 9(2).
           05  WS-AT-POS               PIC 9(2).
           05  WS-AT-COUNT             PIC 9(2).
           05  WS-DOT-COUNT            PIC 9(2).
           05  WS-SPACE-COUNT          PIC 9(2).
           05  WS-CHAR                 PIC X.
               88  WS-PHONE-CHAR               VALUE '0' THRU '9'
                                                     ' ' '+' '-'
                                                     '(' ')'.
           05  WS-TEXT-FLAG            PIC X.
               88  WS-TEXT-GOOD                VALUE 'G'.
               88  WS-TEXT-BAD                 VALUE 'B'.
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
               88  WS-ERROR-ACTION             VALUE 'A'.
               88  WS-ERROR-GUESTNO            VALUE 'G'.
               88  WS-ERROR-LAST               VALUE 'L'.
               88  WS-ERROR-FIRST              VALUE 'F'.
               88  WS-ERROR-ADDR1              VALUE '1'.
               88  WS-ERROR-CITY               VALUE 'C'.
               88  WS-ERROR-POSTAL             VALUE 'P'.
               88  WS-ERROR-COUNTRY            VALUE 'Y'.
               88  WS-ERROR-PHONE              VALUE 'H'.
               88  WS-ERROR-EMAIL              VALUE 'E'.
               88  WS-ERROR-LOYALTY            VALUE 'O'.
           05  WS-RECORD-STATE         PIC X.
               88  WS-RECORD-FOUND             VALUE 'F'.
               88  WS-RECORD-GONE              VALUE 'G'.
       01  WS-GUEST-ATTR               PIC X.
      * Audit action letter: A add, C change, D delete.
       01  WS-AUDIT-ACTION             PIC X.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
      * Browse of path BIRSVP1: guest, arrival and number, the guest
      * generic.
       01  WS-BROWSE.
           05  WS-P1-KEY.
               10  WS-P1-GUEST         PIC 9(6).
               10  WS-P1-ARRIVAL       PIC 9(8).
               10  WS-P1-NUMBER        PIC 9(7).
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
       COPY BIVCCTL.
       COPY BIVCGST.
       COPY BIVCRSV.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM06.
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       GUEST-MAIN.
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
               PERFORM START-GUEST
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-GUEST-INPUT)
                 TO WS-GUEST-INPUT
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
           EXEC CICS RETURN TRANSID('BV06')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV06' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, context, keys and screen I/O.
      *---------------------------------------------------------------*

       START-GUEST.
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
           INITIALIZE WS-GUEST-INPUT
           SET GM-MODE-EMPTY TO TRUE
           SET CA-STATE-ENTRY TO TRUE
           MOVE ZERO TO CA-GUEST-NO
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

      * Names, address lines, city and email keep their case; the
      * other inputs fold to upper case. Text starts in column one.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI06A') MAPSET('BIVM06')
                INTO(BI06AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE ACTIONI TO GM-ACTION
                   MOVE GUESTNOI TO GM-GUESTNO
                   MOVE GLASTI TO GM-LAST
                   MOVE GFIRSTI TO GM-FIRST
                   MOVE ADDR1I TO GM-ADDR1
                   MOVE ADDR2I TO GM-ADDR2
                   MOVE CITYI TO GM-CITY
                   MOVE POSTALI TO GM-POSTAL
                   MOVE COUNTRYI TO GM-COUNTRY
                   MOVE PHONEI TO GM-PHONE
                   MOVE EMAILI TO GM-EMAIL
                   MOVE LOYALTYI TO GM-LOYALTY
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO GM-ACTION GM-GUESTNO GM-GUEST
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI06A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT GM-ACTION REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           INSPECT GM-GUESTNO REPLACING ALL '_' BY SPACE
                                        ALL LOW-VALUE BY SPACE
           INSPECT GM-GUEST REPLACING ALL '_' BY SPACE
                                      ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (GM-ACTION) TO GM-ACTION
           MOVE FUNCTION UPPER-CASE (GM-POSTAL) TO GM-POSTAL
           MOVE FUNCTION UPPER-CASE (GM-COUNTRY) TO GM-COUNTRY
           MOVE FUNCTION UPPER-CASE (GM-PHONE) TO GM-PHONE
           MOVE FUNCTION UPPER-CASE (GM-LOYALTY) TO GM-LOYALTY
           MOVE FUNCTION TRIM (GM-LAST LEADING) TO GM-LAST
           MOVE FUNCTION TRIM (GM-FIRST LEADING) TO GM-FIRST
           MOVE FUNCTION TRIM (GM-ADDR1 LEADING) TO GM-ADDR1
           MOVE FUNCTION TRIM (GM-ADDR2 LEADING) TO GM-ADDR2
           MOVE FUNCTION TRIM (GM-CITY LEADING) TO GM-CITY
           MOVE FUNCTION TRIM (GM-POSTAL LEADING) TO GM-POSTAL
           MOVE FUNCTION TRIM (GM-COUNTRY LEADING) TO GM-COUNTRY
           MOVE FUNCTION TRIM (GM-PHONE LEADING) TO GM-PHONE
           MOVE FUNCTION TRIM (GM-EMAIL LEADING) TO GM-EMAIL.

      * Builds BI06A from WS-GUEST-INPUT and keeps that copy in the
      * context area. Every input gets an explicit attribute, since
      * DATAONLY leaves out the low-value ones.
       SEND-SCREEN.
           MOVE LOW-VALUES TO BI06AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE GM-ACTION TO ACTIONO
           MOVE GM-GUESTNO TO GUESTNOO
           MOVE GM-LAST TO GLASTO
           MOVE GM-FIRST TO GFIRSTO
           MOVE GM-ADDR1 TO ADDR1O
           MOVE GM-ADDR2 TO ADDR2O
           MOVE GM-CITY TO CITYO
           MOVE GM-POSTAL TO POSTALO
           MOVE GM-COUNTRY TO COUNTRYO
           MOVE GM-PHONE TO PHONEO
           MOVE GM-EMAIL TO EMAILO
           MOVE GM-LOYALTY TO LOYALTYO
           MOVE GM-OPEN TO OPENBKO
           MOVE GM-TOTAL TO TOTALBKO
           PERFORM SET-ATTRIBUTES
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-GUEST-INPUT
             TO CA-INPUT (1:LENGTH OF WS-GUEST-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI06A') MAPSET('BIVM06')
                    FROM(BI06AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI06A') MAPSET('BIVM06')
                    FROM(BI06AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI06A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * The confirm state protects every input. Otherwise a guest
      * only shown keeps its fields protected, and Add protects the
      * number F10 assigns. The field in error turns bright and takes
      * the cursor; otherwise the cursor rests on the action.
       SET-ATTRIBUTES.
           EVALUATE TRUE
               WHEN CA-STATE-CONFIRM OR CA-STATE-DELETE
                   MOVE AT-ASKIP-FSET TO ACTIONA GUESTNOA
                                         WS-GUEST-ATTR
               WHEN GM-MODE-SHOWN
                   MOVE AT-UNPROT-FSET TO ACTIONA GUESTNOA
                   MOVE AT-ASKIP-FSET TO WS-GUEST-ATTR
               WHEN GM-MODE-ADD
                   MOVE AT-UNPROT-FSET TO ACTIONA WS-GUEST-ATTR
                   MOVE AT-ASKIP-FSET TO GUESTNOA
               WHEN OTHER
                   MOVE AT-UNPROT-FSET TO ACTIONA GUESTNOA
                                          WS-GUEST-ATTR
           END-EVALUATE
           MOVE WS-GUEST-ATTR TO GLASTA GFIRSTA ADDR1A ADDR2A CITYA
                                 POSTALA COUNTRYA PHONEA EMAILA
                                 LOYALTYA
           EVALUATE TRUE
               WHEN WS-ERROR-ACTION
                   MOVE AT-UNPROT-BRT-FSET TO ACTIONA
                   MOVE AT-CURSOR-LENGTH TO ACTIONL
               WHEN WS-ERROR-GUESTNO
                   MOVE AT-UNPROT-BRT-FSET TO GUESTNOA
                   MOVE AT-CURSOR-LENGTH TO GUESTNOL
               WHEN WS-ERROR-LAST
                   MOVE AT-UNPROT-BRT-FSET TO GLASTA
                   MOVE AT-CURSOR-LENGTH TO GLASTL
               WHEN WS-ERROR-FIRST
                   MOVE AT-UNPROT-BRT-FSET TO GFIRSTA
                   MOVE AT-CURSOR-LENGTH TO GFIRSTL
               WHEN WS-ERROR-ADDR1
                   MOVE AT-UNPROT-BRT-FSET TO ADDR1A
                   MOVE AT-CURSOR-LENGTH TO ADDR1L
               WHEN WS-ERROR-CITY
                   MOVE AT-UNPROT-BRT-FSET TO CITYA
                   MOVE AT-CURSOR-LENGTH TO CITYL
               WHEN WS-ERROR-POSTAL
                   MOVE AT-UNPROT-BRT-FSET TO POSTALA
                   MOVE AT-CURSOR-LENGTH TO POSTALL
               WHEN WS-ERROR-COUNTRY
                   MOVE AT-UNPROT-BRT-FSET TO COUNTRYA
                   MOVE AT-CURSOR-LENGTH TO COUNTRYL
               WHEN WS-ERROR-PHONE
                   MOVE AT-UNPROT-BRT-FSET TO PHONEA
                   MOVE AT-CURSOR-LENGTH TO PHONEL
               WHEN WS-ERROR-EMAIL
                   MOVE AT-UNPROT-BRT-FSET TO EMAILA
                   MOVE AT-CURSOR-LENGTH TO EMAILL
               WHEN WS-ERROR-LOYALTY
                   MOVE AT-UNPROT-BRT-FSET TO LOYALTYA
                   MOVE AT-CURSOR-LENGTH TO LOYALTYL
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO ACTIONL
           END-EVALUATE.

      *---------------------------------------------------------------*
      * Enter: check an action, show a guest or check its fields.
      *---------------------------------------------------------------*

       CHECK-ENTRIES.
           PERFORM RECEIVE-SCREEN
           EVALUATE GM-ACTION
               WHEN 'A'
                   PERFORM CHECK-ADD
               WHEN 'C'
                   MOVE GM-GUESTNO TO WS-NUM-TEXT
                   PERFORM PARSE-NUMBER
                   IF GM-MODE-EDIT AND WS-NUM-GOOD
                      AND WS-NUM-VALUE = GM-SHOWN-GUESTNO
                       PERFORM CHECK-CHANGE
                   ELSE
                       PERFORM SHOW-GUEST
                   END-IF
               WHEN 'D'
               WHEN 'I'
                   PERFORM SHOW-GUEST
               WHEN OTHER
                   MOVE 'BI016E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-ACTION TO TRUE
           END-EVALUATE
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * A: the number comes at F10, so the guest fields are checked
      * at once and the guest number stays blank.
       CHECK-ADD.
           SET GM-MODE-ADD TO TRUE
           MOVE SPACES TO GM-GUESTNO GM-OPEN GM-TOTAL
           MOVE ZERO TO GM-SHOWN-GUESTNO CA-GUEST-NO
           INITIALIZE CA-COUNTERS
           PERFORM VALIDATE-GUEST
           IF WS-NO-ERROR
               SET CA-ACTION-ADD TO TRUE
               SET CA-STATE-CONFIRM TO TRUE
               MOVE 'BI017I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * C on the guest open for change: its fields as typed; BI007I
      * when they equal the guest as read.
       CHECK-CHANGE.
           PERFORM VALIDATE-GUEST
           EVALUATE TRUE
               WHEN NOT WS-NO-ERROR
                   CONTINUE
               WHEN GM-GUEST = GM-READ-GUEST
                   MOVE 'BI007I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN OTHER
                   SET CA-ACTION-CHANGE TO TRUE
                   SET CA-STATE-CONFIRM TO TRUE
                   MOVE 'BI017I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE.

      * I, C and D: BI009E, BI025E and BI012E for the number, then the
      * guest with BI615I; D checks BR-23 and asks for F10.
       SHOW-GUEST.
           MOVE GM-GUESTNO TO WS-NUM-TEXT
           PERFORM PARSE-NUMBER
           EVALUATE TRUE
               WHEN WS-NUM-EMPTY
                   PERFORM CLEAR-GUEST
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
               WHEN WS-NUM-BAD OR WS-NUM-VALUE > 999999
                   PERFORM CLEAR-GUEST
                   MOVE 'BI025E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
               WHEN OTHER
                   MOVE WS-NUM-VALUE TO WS-GUEST-NO
                   PERFORM READ-GUEST
                   IF WS-RECORD-GONE
                       PERFORM CLEAR-GUEST
                       MOVE WS-GUEST-NO TO GM-GUESTNO
                       MOVE 'BI012E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-GUESTNO TO TRUE
                   ELSE
                       PERFORM MOVE-GUEST
                       PERFORM COUNT-RESERVATIONS
                       PERFORM DECIDE-SHOWN-GUEST
                   END-IF
           END-EVALUATE.

       DECIDE-SHOWN-GUEST.
           EVALUATE GM-ACTION
               WHEN 'C'
                   SET GM-MODE-EDIT TO TRUE
                   MOVE 'BI615I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN 'D'
                   SET GM-MODE-SHOWN TO TRUE
                   PERFORM TEST-DELETE-RULES
                   IF WS-NO-ERROR
                       SET CA-ACTION-DELETE TO TRUE
                       SET CA-STATE-DELETE TO TRUE
                       MOVE 'BI018W' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   END-IF
               WHEN OTHER
                   SET GM-MODE-SHOWN TO TRUE
                   MOVE 'BI615I' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
           END-EVALUATE.

      * BR-23: open reservations (BI613E), then closed ones (BI614E).
       TEST-DELETE-RULES.
           EVALUATE TRUE
               WHEN WS-OPEN-COUNT > ZERO
                   MOVE 'BI613E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
               WHEN WS-TOTAL-COUNT > ZERO
                   MOVE 'BI614E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
           END-EVALUATE.

      * The guest just read onto the screen, with its counter for F10.
       MOVE-GUEST.
           MOVE WS-GUEST-NO TO GM-GUESTNO GM-SHOWN-GUESTNO CA-GUEST-NO
           MOVE GST-LAST TO GM-LAST
           MOVE GST-FIRST TO GM-FIRST
           MOVE GST-ADDR1 TO GM-ADDR1
           MOVE GST-ADDR2 TO GM-ADDR2
           MOVE GST-CITY TO GM-CITY
           MOVE GST-POSTAL TO GM-POSTAL
           MOVE GST-COUNTRY TO GM-COUNTRY
           MOVE GST-PHONE TO GM-PHONE
           MOVE GST-EMAIL TO GM-EMAIL
           MOVE GST-LOYALTY TO GM-LOYALTY
           MOVE GM-GUEST TO GM-READ-GUEST
           PERFORM KEEP-GUEST-COUNTER.

       KEEP-GUEST-COUNTER.
           MOVE GST-CHANGE-COUNT TO CA-CNT-VALUE (WS-SLOT-GST)
           MOVE 'BIGST' TO CA-CNT-FILE (WS-SLOT-GST)
           MOVE GM-GUESTNO TO CA-CNT-KEY (WS-SLOT-GST)
           MOVE 1 TO CA-COUNTER-USED.

      * Everything below the guest number goes blank.
       CLEAR-GUEST.
           MOVE SPACES TO GM-GUEST GM-OPEN GM-TOTAL GM-READ-GUEST
           MOVE ZERO TO GM-SHOWN-GUESTNO CA-GUEST-NO
           SET GM-MODE-EMPTY TO TRUE
           INITIALIZE CA-COUNTERS.

      * The guest fields in screen order; the first error stops.
       VALIDATE-GUEST.
           EVALUATE TRUE
               WHEN GM-LAST = SPACES
                   SET WS-ERROR-LAST TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN GM-LAST (1:1) NOT ALPHABETIC
                   SET WS-ERROR-LAST TO TRUE
                   MOVE 'BI603E' TO ED-MSG-ID
               WHEN GM-FIRST = SPACES
                   SET WS-ERROR-FIRST TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN GM-ADDR1 = SPACES
                   SET WS-ERROR-ADDR1 TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN GM-CITY = SPACES
                   SET WS-ERROR-CITY TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
               WHEN GM-POSTAL = SPACES
                   SET WS-ERROR-POSTAL TO TRUE
                   MOVE 'BI009E' TO ED-MSG-ID
      *        A blank country fails here too: it has no two letters.
               WHEN GM-COUNTRY NOT ALPHABETIC-UPPER
                 OR GM-COUNTRY (1:1) = SPACE
                 OR GM-COUNTRY (2:1) = SPACE
                   SET WS-ERROR-COUNTRY TO TRUE
                   MOVE 'BI604E' TO ED-MSG-ID
           END-EVALUATE
           IF WS-NO-ERROR
               PERFORM CHECK-PHONE
               IF WS-TEXT-BAD
                   SET WS-ERROR-PHONE TO TRUE
                   MOVE 'BI605E' TO ED-MSG-ID
               END-IF
           END-IF
           IF WS-NO-ERROR
               PERFORM CHECK-EMAIL
               IF WS-TEXT-BAD
                   SET WS-ERROR-EMAIL TO TRUE
                   MOVE 'BI606E' TO ED-MSG-ID
               END-IF
           END-IF
           IF WS-NO-ERROR
               IF GM-LOYALTY = SPACE
                   MOVE 'N' TO GM-LOYALTY
               END-IF
               IF GM-LOYALTY NOT = 'N' AND NOT = 'S' AND NOT = 'G'
                   SET WS-ERROR-LOYALTY TO TRUE
                   MOVE 'BI607E' TO ED-MSG-ID
               END-IF
           END-IF
           IF NOT WS-NO-ERROR
               PERFORM FORMAT-MESSAGE
           END-IF.

      * Optional; digits, spaces and + - ( ) only.
       CHECK-PHONE.
           SET WS-TEXT-GOOD TO TRUE
           PERFORM VARYING WS-POS FROM 1 BY 1
                   UNTIL WS-POS > LENGTH OF GM-PHONE
               MOVE GM-PHONE (WS-POS:1) TO WS-CHAR
               IF NOT WS-PHONE-CHAR
                   SET WS-TEXT-BAD TO TRUE
               END-IF
           END-PERFORM.

      * Optional; one @ after at least one character, no spaces, and
      * a domain holding a point, with no point at either end.
       CHECK-EMAIL.
           SET WS-TEXT-GOOD TO TRUE
           IF GM-EMAIL NOT = SPACES
               PERFORM VARYING WS-LENGTH FROM LENGTH OF GM-EMAIL
                       BY -1
                       UNTIL GM-EMAIL (WS-LENGTH:1) NOT = SPACE
                   CONTINUE
               END-PERFORM
               MOVE ZERO TO WS-AT-COUNT WS-SPACE-COUNT WS-AT-POS
               INSPECT GM-EMAIL (1:WS-LENGTH)
                   TALLYING WS-AT-COUNT FOR ALL '@'
                            WS-SPACE-COUNT FOR ALL SPACE
               PERFORM VARYING WS-POS FROM 1 BY 1
                       UNTIL WS-POS > WS-LENGTH OR WS-AT-POS > ZERO
                   IF GM-EMAIL (WS-POS:1) = '@'
                       MOVE WS-POS TO WS-AT-POS
                   END-IF
               END-PERFORM
               EVALUATE TRUE
                   WHEN WS-AT-COUNT NOT = 1
                     OR WS-SPACE-COUNT NOT = ZERO
                     OR WS-AT-POS = 1
                     OR WS-AT-POS = WS-LENGTH
                       SET WS-TEXT-BAD TO TRUE
                   WHEN GM-EMAIL (WS-AT-POS + 1:1) = '.'
                     OR GM-EMAIL (WS-LENGTH:1) = '.'
                       SET WS-TEXT-BAD TO TRUE
                   WHEN OTHER
                       MOVE ZERO TO WS-DOT-COUNT
                       INSPECT GM-EMAIL (WS-AT-POS + 1:
                                         WS-LENGTH - WS-AT-POS)
                           TALLYING WS-DOT-COUNT FOR ALL '.'
                       IF WS-DOT-COUNT = ZERO
                           SET WS-TEXT-BAD TO TRUE
                       END-IF
               END-EVALUATE
           END-IF.

      * BR-23: path BIRSVP1 starts with the guest, so a generic browse
      * from the guest number visits exactly its reservations. Open
      * means booked or checked in; the total counts every status.
       COUNT-RESERVATIONS.
           MOVE ZERO TO WS-OPEN-COUNT WS-TOTAL-COUNT
           MOVE WS-GUEST-NO TO WS-P1-GUEST
           MOVE ZERO TO WS-P1-ARRIVAL WS-P1-NUMBER
           EXEC CICS STARTBR FILE('BIRSVP1')
                RIDFLD(WS-P1-KEY)
                KEYLENGTH(LENGTH OF WS-P1-GUEST)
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
                   MOVE 'COUNT-RESERVATIONS' TO ER-PARAGRAPH
                   MOVE 'STARTBR BIRSVP1' TO ER-COMMAND
                   MOVE 'BIRSVP1' TO ER-FILE
                   MOVE WS-P1-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE
           PERFORM UNTIL WS-BROWSE-DONE
               EXEC CICS READNEXT FILE('BIRSVP1')
                    INTO(BIRSV-REC)
                    RIDFLD(WS-P1-KEY)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                       IF RSV-GUEST NOT = WS-GUEST-NO
                           SET WS-BROWSE-DONE TO TRUE
                       ELSE
                           ADD 1 TO WS-TOTAL-COUNT
                           IF RSV-ST-OPEN
                               ADD 1 TO WS-OPEN-COUNT
                           END-IF
                       END-IF
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'COUNT-RESERVATIONS' TO ER-PARAGRAPH
                       MOVE 'READNEXT BIRSVP1' TO ER-COMMAND
                       MOVE 'BIRSVP1' TO ER-FILE
                       MOVE WS-P1-KEY TO ER-RIDFLD
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           IF WS-BROWSE-STARTED
               EXEC CICS ENDBR FILE('BIRSVP1')
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   MOVE 'COUNT-RESERVATIONS' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIRSVP1' TO ER-COMMAND
                   MOVE 'BIRSVP1' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF
           PERFORM SHOW-COUNTS.

      * ZZ9 shows at most 999; a guest never comes near that.
       SHOW-COUNTS.
           MOVE WS-OPEN-COUNT TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO GM-OPEN
           MOVE WS-TOTAL-COUNT TO WS-COUNT-EDIT
           MOVE WS-COUNT-EDIT TO GM-TOTAL.

      *---------------------------------------------------------------*
      * F10: add, change or delete on current data, one unit of work.
      *---------------------------------------------------------------*

       CONFIRM-UPDATE.
           IF CTL-AUDIT-RUNNING
               MOVE 'BI004E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE CA-STATE TO WS-SAVED-STATE
               SET CA-STATE-ENTRY TO TRUE
               EVALUATE TRUE
                   WHEN CA-ACTION-ADD
                       PERFORM APPLY-ADD
                   WHEN CA-ACTION-CHANGE
                       PERFORM APPLY-CHANGE
                   WHEN OTHER
                       PERFORM APPLY-DELETE
               END-EVALUATE
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BR-30: BICTL, read with UPDATE, gives the number and is
      * rewritten in the same unit of work; the lock makes two users
      * adding guests take turns, so they never share a number.
       APPLY-ADD.
           PERFORM LOCK-CONTROL
           IF CTL-AUDIT-RUNNING
               PERFORM ROLL-BACK
               MOVE WS-SAVED-STATE TO CA-STATE
               MOVE 'BI004E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               MOVE CTL-NEXT-GUESTNO TO WS-GUEST-NO
               MOVE SPACES TO BIGST-REC
               PERFORM MOVE-GUEST-FIELDS
               MOVE ZERO TO GST-CHANGE-COUNT
               EXEC CICS WRITE FILE('BIGST')
                    FROM(BIGST-REC)
                    RIDFLD(GST-NUMBER)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               MOVE 'APPLY-ADD' TO ER-PARAGRAPH
               MOVE 'WRITE BIGST' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               ADD 1 TO CTL-NEXT-GUESTNO
               MOVE CTL-CHANGE-COUNT TO WS-OLD-COUNT
               PERFORM NEXT-COUNT
               MOVE WS-NEW-COUNT TO CTL-CHANGE-COUNT
               EXEC CICS REWRITE FILE('BICTL')
                    FROM(BICTL-REC)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               MOVE 'REWRITE BICTL' TO ER-COMMAND
               MOVE 'BICTL' TO ER-FILE
               MOVE CTL-KEY TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               MOVE 'A' TO WS-AUDIT-ACTION
               PERFORM WRITE-AUDIT
               PERFORM COMMIT-UPDATE
               PERFORM MOVE-SAVED-GUEST
               MOVE ZERO TO WS-OPEN-COUNT WS-TOTAL-COUNT
               PERFORM SHOW-COUNTS
               MOVE 'BI609I' TO ED-MSG-ID
               PERFORM FORMAT-GUEST-MESSAGE
           END-IF.

      * BR-28: the guest read with UPDATE, its counter compared first.
       APPLY-CHANGE.
           PERFORM LOCK-CURRENT-GUEST
           IF WS-RECORD-FOUND
               PERFORM MOVE-GUEST-FIELDS
               MOVE GST-CHANGE-COUNT TO WS-OLD-COUNT
               PERFORM NEXT-COUNT
               MOVE WS-NEW-COUNT TO GST-CHANGE-COUNT
               EXEC CICS REWRITE FILE('BIGST')
                    FROM(BIGST-REC)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               MOVE 'APPLY-CHANGE' TO ER-PARAGRAPH
               MOVE 'REWRITE BIGST' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               MOVE 'C' TO WS-AUDIT-ACTION
               PERFORM WRITE-AUDIT
               PERFORM COMMIT-UPDATE
               PERFORM MOVE-SAVED-GUEST
               MOVE 'BI610I' TO ED-MSG-ID
               PERFORM FORMAT-GUEST-MESSAGE
           END-IF.

      * BR-28, then BR-23 again under the lock of the guest, then a
      * DELETE of the record read for update.
       APPLY-DELETE.
           PERFORM LOCK-CURRENT-GUEST
           IF WS-RECORD-FOUND
               PERFORM COUNT-RESERVATIONS
               PERFORM TEST-DELETE-RULES
               IF WS-NO-ERROR
                   EXEC CICS DELETE FILE('BIGST')
                        RESP(WS-RESP)
                        RESP2(WS-RESP2)
                   END-EXEC
                   MOVE 'APPLY-DELETE' TO ER-PARAGRAPH
                   MOVE 'DELETE BIGST' TO ER-COMMAND
                   MOVE 'BIGST' TO ER-FILE
                   MOVE WS-GUEST-NO TO ER-RIDFLD
                   PERFORM CHECK-UPDATE-RESP
                   MOVE 'D' TO WS-AUDIT-ACTION
                   PERFORM WRITE-AUDIT
                   PERFORM COMMIT-UPDATE
                   PERFORM CLEAR-GUEST
                   MOVE 'BI612I' TO ED-MSG-ID
                   PERFORM FORMAT-GUEST-MESSAGE
               ELSE
                   PERFORM ROLL-BACK
               END-IF
           END-IF.

      * The guest of the confirm state read with UPDATE; a guest gone
      * shows BI010E, a changed counter BI005E with the current data.
       LOCK-CURRENT-GUEST.
           MOVE CA-GUEST-NO TO WS-GUEST-NO
           MOVE CA-CNT-VALUE (WS-SLOT-GST) TO WS-SEEN-GST-COUNT
           PERFORM LOCK-GUEST
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   PERFORM SHOW-GUEST-GONE
               WHEN GST-CHANGE-COUNT NOT = WS-SEEN-GST-COUNT
                   PERFORM SHOW-CHANGED-GUEST
                   SET WS-RECORD-GONE TO TRUE
           END-EVALUATE.

      * BI010E: another user removed the guest.
       SHOW-GUEST-GONE.
           PERFORM ROLL-BACK
           PERFORM CLEAR-GUEST
           MOVE 'BI010E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-ERROR-GUESTNO TO TRUE.

      * BI005E with the guest as it is now; the confirm state ends.
      * The rollback releases the lock, and the record just read is
      * the current one.
       SHOW-CHANGED-GUEST.
           PERFORM ROLL-BACK
           PERFORM MOVE-GUEST
           PERFORM COUNT-RESERVATIONS
           IF CA-ACTION-CHANGE
               SET GM-MODE-EDIT TO TRUE
           ELSE
               SET GM-MODE-SHOWN TO TRUE
           END-IF
           MOVE 'BI005E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE.

      * After A or C: the saved guest stays open for a change.
       MOVE-SAVED-GUEST.
           MOVE WS-GUEST-NO TO GM-GUESTNO GM-SHOWN-GUESTNO CA-GUEST-NO
           MOVE GM-GUEST TO GM-READ-GUEST
           PERFORM KEEP-GUEST-COUNTER
           SET GM-MODE-EDIT TO TRUE.

      * The screen fields into the record; the counter stays.
       MOVE-GUEST-FIELDS.
           MOVE WS-GUEST-NO TO GST-NUMBER
           MOVE GM-LAST TO GST-LAST
           MOVE GM-FIRST TO GST-FIRST
           MOVE GM-ADDR1 TO GST-ADDR1
           MOVE GM-ADDR2 TO GST-ADDR2
           MOVE GM-CITY TO GST-CITY
           MOVE GM-POSTAL TO GST-POSTAL
           MOVE GM-COUNTRY TO GST-COUNTRY
           MOVE GM-PHONE TO GST-PHONE
           MOVE GM-EMAIL TO GST-EMAIL
           MOVE GM-LOYALTY TO GST-LOYALTY.

       FORMAT-GUEST-MESSAGE.
           MOVE SPACES TO ED-VALUES
           MOVE WS-GUEST-NO TO GM-GUESTNO
           MOVE GM-GUESTNO TO ED-VALUE (1)
           PERFORM FORMAT-MESSAGE-VALUES.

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
           MOVE 'GST' TO AU-FILE
           MOVE WS-GUEST-NO TO AU-KEY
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

      * BR-27: the updates and the audit record commit together.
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
      * VSAM access.
      *---------------------------------------------------------------*

       READ-GUEST.
           MOVE WS-GUEST-NO TO GST-NUMBER
           EXEC CICS READ FILE('BIGST')
                INTO(BIGST-REC)
                RIDFLD(GST-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-RECORD-FOUND TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-GUEST' TO ER-PARAGRAPH
                   MOVE 'READ BIGST' TO ER-COMMAND
                   MOVE 'BIGST' TO ER-FILE
                   MOVE GST-NUMBER TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the record stays locked until SYNCPOINT or rollback, so
      * two users take turns.
       LOCK-GUEST.
           MOVE WS-GUEST-NO TO GST-NUMBER
           EXEC CICS READ FILE('BIGST')
                INTO(BIGST-REC)
                RIDFLD(GST-NUMBER)
                UPDATE
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(NOTFND)
               SET WS-RECORD-GONE TO TRUE
           ELSE
               MOVE 'LOCK-GUEST' TO ER-PARAGRAPH
               MOVE 'READ BIGST UPDATE' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
               PERFORM CHECK-UPDATE-RESP
               SET WS-RECORD-FOUND TO TRUE
           END-IF.

       LOCK-CONTROL.
           SET CTL-KEY-FIXED TO TRUE
           EXEC CICS READ FILE('BICTL')
                INTO(BICTL-REC)
                RIDFLD(CTL-KEY)
                UPDATE
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'LOCK-CONTROL' TO ER-PARAGRAPH
           MOVE 'READ BICTL UPDATE' TO ER-COMMAND
           MOVE 'BICTL' TO ER-FILE
           MOVE CTL-KEY TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP.

      *---------------------------------------------------------------*
      * Numbers, edit services, messages and failures.
      *---------------------------------------------------------------*

      * WS-NUM-TEXT in; leading and trailing spaces are ignored, and
      * the rest must be digits.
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
