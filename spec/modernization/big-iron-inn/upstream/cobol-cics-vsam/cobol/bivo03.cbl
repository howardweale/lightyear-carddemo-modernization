       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO03.
      *****************************************************************
      * BIVO03: Big Iron Inn reservation list F03, variant V.
      * Transaction BV03, screen BI03A in mapset BIVM03.
      *
      * Lists the reservations of one guest or of one arrival date,
      * twelve lines a page. VSAM has no joins, so each line reads
      * its guest from BIGST by key.
      * - A guest list browses path BIRSVP1, whose key is guest,
      *   arrival and number; a date list browses path BIRSVP2, whose
      *   key is arrival and number. Both paths are unique, so the
      *   path key of a line marks its place in the list.
      * - Paging state: the selection and the path keys of the first
      *   and last line shown live in TS queue BIVQ plus EIBTRMID.
      *   F8 starts a browse at the last key and reads forward with
      *   READNEXT; F7 starts at the first key and reads backward with
      *   READPREV. Every page therefore shows current data.
      * - S beside a line passes control to BIVO02 with action I and
      *   CA-RETURN-FUNCTION F03; F12 there passes control back, and
      *   this program shows the same page again from the queue.
      * Pseudo-conversational: each task ends with RETURN TRANSID and
      * the context area BIVCCOMM, whose CA-INPUT keeps the screen, so
      * Clear and attention keys can rebuild it.
      * The list changes nothing. An unexpected RESP rolls back and
      * passes control to the error handler BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO03'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F03'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI03A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
       01  WS-PAGE-SIZE                PIC 9(2)  VALUE 12.
      * TS queue of this terminal: BIVQ and the terminal identifier.
       01  WS-TS-QUEUE.
           05  WS-TS-PREFIX            PIC X(4)  VALUE 'BIVQ'.
           05  WS-TS-TERMID            PIC X(4).
       01  WS-TS-LENGTH                PIC S9(4) COMP.
       01  WS-TS-ITEM                  PIC S9(4) COMP VALUE 1.
      * The one queue item: the selection and the page shown. A path
      * key is 21 bytes on BIRSVP1 and 15 on BIRSVP2; a shorter key is
      * kept left-justified and padded with spaces.
       01  WS-TS-RECORD.
           05  TS-MODE                 PIC X.
               88  TS-BY-GUEST                 VALUE 'G'.
               88  TS-BY-DATE                  VALUE 'D'.
           05  TS-GUEST-NO             PIC 9(6).
           05  TS-ARRIVAL              PIC 9(8).
           05  TS-STATUS               PIC X.
      *    The selection as typed, and the guest name shown.
           05  TS-TYPED-GUESTNO        PIC X(6).
           05  TS-TYPED-ARRIVAL        PIC X(10).
           05  TS-GNAME                PIC X(46).
           05  TS-PAGE-NO              PIC 9(3).
           05  TS-FIRST-KEY            PIC X(21).
           05  TS-LAST-KEY             PIC X(21).
      * The screen, kept in CA-INPUT between tasks.
       01  WS-LIST-INPUT.
           05  LI-FIELDS.
               10  LI-GUESTNO          PIC X(6).
               10  LI-ARRIVAL          PIC X(10).
               10  LI-STATUS           PIC X.
               10  LI-SEL              PIC X     OCCURS 12 TIMES.
      *    The selection of the list shown, as typed.
           05  LI-LISTED.
               10  LI-LISTED-GUESTNO   PIC X(6).
               10  LI-LISTED-ARRIVAL   PIC X(10).
               10  LI-LISTED-STATUS    PIC X.
           05  LI-GNAME                PIC X(46).
           05  LI-LINES                PIC 9(2).
           05  LI-LINE                 OCCURS 12 TIMES.
               10  LI-RESNO            PIC X(7).
               10  LI-NAME             PIC X(22).
               10  LI-TYPE             PIC X(3).
               10  LI-ARR              PIC X(10).
               10  LI-DEP              PIC X(10).
               10  LI-GUESTS           PIC X.
               10  LI-ROOM             PIC X(3).
               10  LI-STAT             PIC X(11).
           05  LI-PAGE                 PIC X(8).
           05  LI-MORE                 PIC X(20).
      * Lines read by one browse: a page and one line beyond it.
       01  WS-FETCHED.
           05  WS-FETCH-COUNT          PIC 9(2).
           05  WS-FETCH-ROW            OCCURS 13 TIMES.
               10  FR-LINE.
                   15  FR-RESNO        PIC X(7).
                   15  FR-NAME         PIC X(22).
                   15  FR-TYPE         PIC X(3).
                   15  FR-ARR          PIC X(10).
                   15  FR-DEP          PIC X(10).
                   15  FR-GUESTS       PIC X.
                   15  FR-ROOM         PIC X(3).
                   15  FR-STAT         PIC X(11).
               10  FR-KEY              PIC X(21).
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
           05  WS-IX                   PIC 9(2).
           05  WS-FROM                 PIC 9(2).
           05  WS-SEL-COUNT            PIC 9(2).
           05  WS-SEL-LINE             PIC 9(2).
           05  WS-BAD-LINE             PIC 9(2).
           05  WS-ERROR-LINE           PIC 9(2).
           05  WS-PAGE-EDIT            PIC ZZ9.
           05  WS-RESNO-EDIT           PIC 9(7).
           05  WS-ROOM-EDIT            PIC 9(3).
           05  WS-GUESTS-EDIT          PIC 9.
      *    Rows exist before or after the page shown.
           05  WS-MORE-BACK            PIC X.
               88  WS-HAS-PREVIOUS             VALUE 'Y'.
           05  WS-MORE-FORWARD         PIC X.
               88  WS-HAS-NEXT                 VALUE 'Y'.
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
               88  WS-ERROR-GUESTNO            VALUE 'G'.
               88  WS-ERROR-ARRIVAL            VALUE 'A'.
               88  WS-ERROR-STATUS             VALUE 'S'.
               88  WS-ERROR-SELECTION          VALUE 'L'.
           05  WS-QUEUE-STATE          PIC X.
               88  WS-QUEUE-FOUND              VALUE 'F'.
               88  WS-QUEUE-MISSING            VALUE 'M'.
      *    Whether a browse from the edge key keeps the edge line.
           05  WS-EDGE-RULE            PIC X.
               88  WS-EDGE-INCLUDED            VALUE 'I'.
               88  WS-EDGE-EXCLUDED            VALUE 'X'.
      *    Whether the record read belongs to the guest or date listed.
           05  WS-ROW-SELECTED         PIC X.
               88  WS-ROW-IN-SELECTION         VALUE 'Y'.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
      * Browse of a reservation path: its name, the key it starts at
      * and returns, the edge key and the path key of the line read.
       01  WS-BROWSE.
           05  WS-BROWSE-FILE          PIC X(8).
           05  WS-BROWSE-KEY           PIC X(21).
           05  WS-EDGE-KEY             PIC X(21).
           05  WS-ROW-KEY              PIC X(21).
      *    The first key of a selection: its prefix, then zeros.
           05  WS-START-P1.
               10  WS-START-P1-GUEST   PIC 9(6).
               10  FILLER              PIC 9(15) VALUE ZERO.
           05  WS-START-P2.
               10  WS-START-P2-ARRIVAL PIC 9(8).
               10  FILLER              PIC 9(7)  VALUE ZERO.
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
       COPY BIVCCTL.
       COPY BIVCRSV.
       COPY BIVCGST.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM03.
      * The twelve list lines of BI03A as a table. The symbolic map
      * gives each named field a 2-byte length, an attribute byte, a
      * color and a highlight byte, then its data; 110 bytes of prefix
      * and header fields come before line 1 (BIVM03 keeps the fields
      * of one line together and in this order).
       01  BI03AR REDEFINES BI03AI.
           05  FILLER                  PIC X(110).
           05  MR-LINE                 OCCURS 12 TIMES.
               10  MR-SEL-L            PIC S9(4) COMP.
               10  MR-SEL-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-SEL              PIC X.
               10  MR-RES-L            PIC S9(4) COMP.
               10  MR-RES-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-RES              PIC X(7).
               10  MR-NAM-L            PIC S9(4) COMP.
               10  MR-NAM-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-NAM              PIC X(22).
               10  MR-TYP-L            PIC S9(4) COMP.
               10  MR-TYP-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-TYP              PIC X(3).
               10  MR-ARR-L            PIC S9(4) COMP.
               10  MR-ARR-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-ARR              PIC X(10).
               10  MR-DEP-L            PIC S9(4) COMP.
               10  MR-DEP-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-DEP              PIC X(10).
               10  MR-GST-L            PIC S9(4) COMP.
               10  MR-GST-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-GST              PIC X.
               10  MR-ROM-L            PIC S9(4) COMP.
               10  MR-ROM-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-ROM              PIC X(3).
               10  MR-STA-L            PIC S9(4) COMP.
               10  MR-STA-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-STA              PIC X(11).
           05  FILLER                  PIC X(122).
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       LIST-MAIN.
           EXEC CICS HANDLE ABEND PROGRAM('BIVE00') END-EXEC
           IF EIBCALEN = LENGTH OF BIVCCOMM
               MOVE DFHCOMMAREA (1:LENGTH OF BIVCCOMM) TO BIVCCOMM
           ELSE
               INITIALIZE BIVCCOMM
           END-IF
           MOVE EIBTRMID TO WS-TS-TERMID
           PERFORM READ-CONTROL
           SET WS-NO-ERROR TO TRUE
           MOVE SPACES TO WS-MESSAGE
           EVALUATE TRUE
               WHEN EIBCALEN = 0 OR NOT CA-VALID
                   PERFORM START-LIST
               WHEN CA-PROGRAM = 'BIVO02'
                AND CA-RETURN-FUNCTION = WS-FUNCTION
                   PERFORM RESUME-LIST
               WHEN CA-PROGRAM NOT = WS-PROGRAM
                   PERFORM START-LIST
               WHEN OTHER
                   MOVE CA-INPUT (1:LENGTH OF WS-LIST-INPUT)
                     TO WS-LIST-INPUT
                   PERFORM SET-CONTEXT
                   EVALUATE EIBAID
                       WHEN DFHENTER
                           PERFORM CHECK-ENTRIES
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF7
                           PERFORM PAGE-BACK
                       WHEN DFHPF8
                           PERFORM PAGE-FORWARD
                       WHEN DFHPF12
                           PERFORM CLEAR-SCREEN
                       WHEN OTHER
                           PERFORM REJECT-KEY
                   END-EVALUATE
           END-EVALUATE
           EXEC CICS RETURN TRANSID('BV03')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'LIST-MAIN' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV03' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, return from F02, keys, screen.
      *---------------------------------------------------------------*

      * An empty screen; a queue left by an earlier list goes away.
       START-LIST.
           IF EIBCALEN = 0 OR NOT CA-VALID
               INITIALIZE BIVCCOMM
               SET CA-VALID TO TRUE
           END-IF
           PERFORM SET-CONTEXT
           PERFORM CLEAR-SCREEN.

      * F12 in F02: the page shown before S, read again from its first
      * path key, so the lines show current data.
       RESUME-LIST.
           PERFORM SET-CONTEXT
           MOVE SPACES TO CA-RETURN-FUNCTION CA-LINK-ACTION
           MOVE ZERO TO CA-RETURN-PAGE
           INITIALIZE WS-LIST-INPUT
           PERFORM READ-QUEUE
           IF WS-QUEUE-MISSING
               PERFORM CLEAR-SCREEN
           ELSE
               MOVE TS-TYPED-GUESTNO TO LI-GUESTNO LI-LISTED-GUESTNO
               MOVE TS-TYPED-ARRIVAL TO LI-ARRIVAL LI-LISTED-ARRIVAL
               MOVE TS-STATUS TO LI-STATUS LI-LISTED-STATUS
               MOVE TS-GNAME TO LI-GNAME
               MOVE TS-FIRST-KEY TO WS-EDGE-KEY
               SET WS-EDGE-INCLUDED TO TRUE
               PERFORM FETCH-FORWARD
               IF WS-FETCH-COUNT = ZERO
                   PERFORM LIST-FIRST-PAGE
               ELSE
                   PERFORM SHOW-FORWARD-PAGE
                   PERFORM WRITE-QUEUE
               END-IF
               SET WS-SEND-ERASE TO TRUE
               PERFORM SEND-SCREEN
           END-IF.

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
           MOVE CTL-BUS-DATE TO WS-BUSINESS-DATE.

       RETURN-TO-MENU.
           PERFORM DELETE-QUEUE
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID CA-PAGE-PATH
           MOVE ZERO TO CA-PAGE-NO
           EXEC CICS XCTL PROGRAM('BIVO00')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'RETURN-TO-MENU' TO ER-PARAGRAPH
           MOVE 'XCTL BIVO00' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * F12: an empty screen and no list.
       CLEAR-SCREEN.
           PERFORM DELETE-QUEUE
           INITIALIZE WS-LIST-INPUT
           MOVE ZERO TO CA-PAGE-NO CA-RES-NO
           MOVE SPACES TO CA-PAGE-PATH
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * Clear and attention keys send no data, so the screen comes
      * back from the context area.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * Inputs fold to upper case; underscores and nulls are blanks.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI03A') MAPSET('BIVM03')
                INTO(BI03AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE GUESTNOI TO LI-GUESTNO
                   MOVE ARRIVALI TO LI-ARRIVAL
                   MOVE STATUSI TO LI-STATUS
                   PERFORM VARYING WS-IX FROM 1 BY 1
                           UNTIL WS-IX > WS-PAGE-SIZE
                       MOVE MR-SEL (WS-IX) TO LI-SEL (WS-IX)
                   END-PERFORM
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO LI-FIELDS
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI03A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT LI-FIELDS REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (LI-FIELDS) TO LI-FIELDS.

      * Builds BI03A from WS-LIST-INPUT and keeps that copy in the
      * context area.
       SEND-SCREEN.
           MOVE LOW-VALUES TO BI03AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE LI-GUESTNO TO GUESTNOO
           MOVE LI-GNAME TO GNAMEO
           MOVE LI-ARRIVAL TO ARRIVALO
           MOVE LI-STATUS TO STATUSO
           MOVE AT-UNPROT-FSET TO GUESTNOA ARRIVALA STATUSA
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > WS-PAGE-SIZE
               PERFORM SEND-LINE
           END-PERFORM
           MOVE LI-PAGE TO PAGENOO
           MOVE LI-MORE TO MOREO
           PERFORM SET-CURSOR
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-LIST-INPUT TO CA-INPUT (1:LENGTH OF WS-LIST-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI03A') MAPSET('BIVM03')
                    FROM(BI03AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI03A') MAPSET('BIVM03')
                    FROM(BI03AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI03A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * DATAONLY sends no low-value attribute, so every line gets one:
      * unused lines go dark and protected, filled lines autoskip with
      * an open S column. No line stays dark or open from a page sent
      * earlier.
       SEND-LINE.
           IF WS-IX > LI-LINES
               MOVE SPACES TO MR-SEL (WS-IX) MR-RES (WS-IX)
                              MR-NAM (WS-IX) MR-TYP (WS-IX)
                              MR-ARR (WS-IX) MR-DEP (WS-IX)
                              MR-GST (WS-IX) MR-ROM (WS-IX)
                              MR-STA (WS-IX)
               MOVE AT-ASKIP-DRK TO MR-SEL-A (WS-IX) MR-RES-A (WS-IX)
                                    MR-NAM-A (WS-IX) MR-TYP-A (WS-IX)
                                    MR-ARR-A (WS-IX) MR-DEP-A (WS-IX)
                                    MR-GST-A (WS-IX) MR-ROM-A (WS-IX)
                                    MR-STA-A (WS-IX)
           ELSE
               MOVE LI-SEL (WS-IX) TO MR-SEL (WS-IX)
               MOVE LI-RESNO (WS-IX) TO MR-RES (WS-IX)
               MOVE LI-NAME (WS-IX) TO MR-NAM (WS-IX)
               MOVE LI-TYPE (WS-IX) TO MR-TYP (WS-IX)
               MOVE LI-ARR (WS-IX) TO MR-ARR (WS-IX)
               MOVE LI-DEP (WS-IX) TO MR-DEP (WS-IX)
               MOVE LI-GUESTS (WS-IX) TO MR-GST (WS-IX)
               MOVE LI-ROOM (WS-IX) TO MR-ROM (WS-IX)
               MOVE LI-STAT (WS-IX) TO MR-STA (WS-IX)
               MOVE AT-UNPROT-FSET TO MR-SEL-A (WS-IX)
               MOVE AT-ASKIP TO MR-RES-A (WS-IX) MR-NAM-A (WS-IX)
                                MR-TYP-A (WS-IX) MR-ARR-A (WS-IX)
                                MR-DEP-A (WS-IX) MR-GST-A (WS-IX)
                                MR-ROM-A (WS-IX) MR-STA-A (WS-IX)
           END-IF.

      * The field in error turns bright and takes the cursor; without
      * an error the cursor rests on the guest number.
       SET-CURSOR.
           EVALUATE TRUE
               WHEN WS-ERROR-ARRIVAL
                   MOVE AT-UNPROT-BRT-FSET TO ARRIVALA
                   MOVE AT-CURSOR-LENGTH TO ARRIVALL
               WHEN WS-ERROR-STATUS
                   MOVE AT-UNPROT-BRT-FSET TO STATUSA
                   MOVE AT-CURSOR-LENGTH TO STATUSL
               WHEN WS-ERROR-SELECTION
                   MOVE AT-UNPROT-BRT-FSET TO MR-SEL-A (WS-ERROR-LINE)
                   MOVE AT-CURSOR-LENGTH TO MR-SEL-L (WS-ERROR-LINE)
               WHEN WS-ERROR-GUESTNO
                   MOVE AT-UNPROT-BRT-FSET TO GUESTNOA
                   MOVE AT-CURSOR-LENGTH TO GUESTNOL
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO GUESTNOL
           END-EVALUATE.

      *---------------------------------------------------------------*
      * Enter: a new list, or the line marked S.
      *---------------------------------------------------------------*

      * With a list shown and its selection unchanged, Enter acts on
      * the S column; otherwise it lists afresh.
       CHECK-ENTRIES.
           PERFORM RECEIVE-SCREEN
           MOVE ZERO TO WS-SEL-COUNT
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > LI-LINES
               IF LI-SEL (WS-IX) NOT = SPACE
                   ADD 1 TO WS-SEL-COUNT
               END-IF
           END-PERFORM
           IF CA-PAGE-NO > ZERO
              AND WS-SEL-COUNT > ZERO
              AND LI-GUESTNO = LI-LISTED-GUESTNO
              AND LI-ARRIVAL = LI-LISTED-ARRIVAL
              AND LI-STATUS = LI-LISTED-STATUS
               PERFORM CHECK-SELECTION
           ELSE
               PERFORM CHECK-SELECTION-FIELDS
               IF WS-NO-ERROR
                   PERFORM START-NEW-LIST
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Top to bottom: BI301E, BI025E, BI012E, BI006E, BI302E.
       CHECK-SELECTION-FIELDS.
           EVALUATE TRUE
               WHEN LI-GUESTNO = SPACES AND LI-ARRIVAL = SPACES
               WHEN LI-GUESTNO NOT = SPACES AND LI-ARRIVAL NOT = SPACES
                   MOVE 'BI301E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
               WHEN LI-GUESTNO NOT = SPACES
                   PERFORM CHECK-GUEST
               WHEN OTHER
                   PERFORM CHECK-ARRIVAL
           END-EVALUATE
           IF WS-NO-ERROR
               IF LI-STATUS NOT = SPACE AND NOT = 'B' AND NOT = 'I'
                  AND NOT = 'O' AND NOT = 'C' AND NOT = 'N'
                   MOVE 'BI302E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-STATUS TO TRUE
               END-IF
           END-IF.

      * The guest must be on file; its name heads the list.
       CHECK-GUEST.
           MOVE LI-GUESTNO TO WS-NUM-TEXT
           PERFORM PARSE-NUMBER
           IF NOT WS-NUM-GOOD OR WS-NUM-VALUE > 999999
               MOVE 'BI025E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-GUESTNO TO TRUE
           ELSE
               MOVE WS-NUM-VALUE TO GST-NUMBER
               PERFORM READ-GUEST
               IF WS-RESP = DFHRESP(NOTFND)
                   MOVE 'BI012E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-GUESTNO TO TRUE
               ELSE
                   SET TS-BY-GUEST TO TRUE
                   MOVE GST-NUMBER TO TS-GUEST-NO
                   MOVE ZERO TO TS-ARRIVAL
                   MOVE SPACES TO TS-GNAME
                   STRING FUNCTION TRIM (GST-LAST) DELIMITED BY SIZE
                          ', ' DELIMITED BY SIZE
                          FUNCTION TRIM (GST-FIRST) DELIMITED BY SIZE
                     INTO TS-GNAME
                   END-STRING
               END-IF
           END-IF.

      * BI006E: a valid calendar date as YYYY-MM-DD.
       CHECK-ARRIVAL.
           MOVE LI-ARRIVAL TO ED-DATE-TEXT
           SET ED-DATE-TO-NUMBER TO TRUE
           PERFORM CALL-EDIT-SERVICES
           IF ED-RC-OK
               SET TS-BY-DATE TO TRUE
               MOVE ZERO TO TS-GUEST-NO
               MOVE ED-DATE TO TS-ARRIVAL
               MOVE SPACES TO TS-GNAME
           ELSE
               MOVE 'BI006E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-ARRIVAL TO TRUE
           END-IF.

      * Page 1 of a valid selection, BI304I, or BI303W for no match.
       START-NEW-LIST.
           MOVE LI-STATUS TO TS-STATUS
           MOVE LI-GUESTNO TO TS-TYPED-GUESTNO LI-LISTED-GUESTNO
           MOVE LI-ARRIVAL TO TS-TYPED-ARRIVAL LI-LISTED-ARRIVAL
           MOVE LI-STATUS TO LI-LISTED-STATUS
           MOVE TS-GNAME TO LI-GNAME
           MOVE ZERO TO TS-PAGE-NO
           PERFORM LIST-FIRST-PAGE.

      * Page 1 from the first key of the selection on its path; the
      * queue is written anew.
       LIST-FIRST-PAGE.
           PERFORM DELETE-QUEUE
           MOVE ZERO TO TS-PAGE-NO
           IF TS-BY-GUEST
               MOVE TS-GUEST-NO TO WS-START-P1-GUEST
               MOVE WS-START-P1 TO WS-EDGE-KEY
           ELSE
               MOVE TS-ARRIVAL TO WS-START-P2-ARRIVAL
               MOVE WS-START-P2 TO WS-EDGE-KEY
           END-IF
           SET WS-EDGE-INCLUDED TO TRUE
           PERFORM FETCH-FORWARD
           IF WS-FETCH-COUNT = ZERO
               PERFORM CLEAR-LINES
               MOVE ZERO TO CA-PAGE-NO
               MOVE 'BI303W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM SHOW-FORWARD-PAGE
               PERFORM WRITE-QUEUE
           END-IF.

      * BI306E for any mark but S, then BI305E for more than one S;
      * one S opens the reservation in F02 with action I.
       CHECK-SELECTION.
           MOVE ZERO TO WS-SEL-COUNT WS-SEL-LINE WS-BAD-LINE
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > LI-LINES
               EVALUATE LI-SEL (WS-IX)
                   WHEN SPACE
                       CONTINUE
                   WHEN 'S'
                       ADD 1 TO WS-SEL-COUNT
                       IF WS-SEL-LINE = ZERO
                           MOVE WS-IX TO WS-SEL-LINE
                       END-IF
                   WHEN OTHER
                       IF WS-BAD-LINE = ZERO
                           MOVE WS-IX TO WS-BAD-LINE
                       END-IF
               END-EVALUATE
           END-PERFORM
           EVALUATE TRUE
               WHEN WS-BAD-LINE > ZERO
                   MOVE 'BI306E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-SELECTION TO TRUE
                   MOVE WS-BAD-LINE TO WS-ERROR-LINE
               WHEN WS-SEL-COUNT > 1
                   MOVE 'BI305E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-SELECTION TO TRUE
                   MOVE WS-SEL-LINE TO WS-ERROR-LINE
               WHEN OTHER
                   PERFORM OPEN-RESERVATION
           END-EVALUATE.

      * The reservation opens with its current data in BI02A, even
      * when it no longer matches the selection.
       OPEN-RESERVATION.
           MOVE LI-RESNO (WS-SEL-LINE) TO WS-RESNO-EDIT
           MOVE WS-RESNO-EDIT TO CA-RES-NO
           MOVE 'I' TO CA-LINK-ACTION
           MOVE 'F03' TO CA-RETURN-FUNCTION
           MOVE CA-PAGE-NO TO CA-RETURN-PAGE
           MOVE LI-LISTED TO CA-RETURN-INPUT
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID
           EXEC CICS XCTL PROGRAM('BIVO02')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'OPEN-RESERVATION' TO ER-PARAGRAPH
           MOVE 'XCTL BIVO02' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * F7 and F8: one page back or forward from the edge keys.
      *---------------------------------------------------------------*

      * F8: the lines after the last path key; none means BI015W.
       PAGE-FORWARD.
           PERFORM RECEIVE-SCREEN
           PERFORM READ-QUEUE
           IF CA-PAGE-NO = ZERO OR WS-QUEUE-MISSING
               MOVE 'BI015W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM RESTORE-LISTED
               MOVE TS-LAST-KEY TO WS-EDGE-KEY
               SET WS-EDGE-EXCLUDED TO TRUE
               PERFORM FETCH-FORWARD
               IF WS-FETCH-COUNT = ZERO
                   MOVE 'BI015W' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               ELSE
                   ADD 1 TO TS-PAGE-NO
                   PERFORM SHOW-FORWARD-PAGE
                   PERFORM WRITE-QUEUE
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * F7: the lines before the first path key; none means BI014W.
      * Fewer lines than a page means the list start moved, so page 1
      * shows afresh.
       PAGE-BACK.
           PERFORM RECEIVE-SCREEN
           PERFORM READ-QUEUE
           IF CA-PAGE-NO = ZERO OR WS-QUEUE-MISSING
               MOVE 'BI014W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM RESTORE-LISTED
               MOVE TS-FIRST-KEY TO WS-EDGE-KEY
               PERFORM FETCH-BACKWARD
               EVALUATE TRUE
                   WHEN WS-FETCH-COUNT = ZERO
                       MOVE 'BI014W' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                   WHEN WS-FETCH-COUNT < WS-PAGE-SIZE
                       PERFORM LIST-FIRST-PAGE
                   WHEN OTHER
                       PERFORM SHOW-BACKWARD-PAGE
                       PERFORM WRITE-QUEUE
               END-EVALUATE
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * The page keys act on the selection listed, not on new typing.
       RESTORE-LISTED.
           MOVE LI-LISTED-GUESTNO TO LI-GUESTNO
           MOVE LI-LISTED-ARRIVAL TO LI-ARRIVAL
           MOVE LI-LISTED-STATUS TO LI-STATUS.

      * Lines 1 to 12 of a forward browse in order; a 13th means more.
       SHOW-FORWARD-PAGE.
           IF TS-PAGE-NO = ZERO
               MOVE 1 TO TS-PAGE-NO
           END-IF
           PERFORM CLEAR-LINES
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > WS-FETCH-COUNT
                      OR WS-IX > WS-PAGE-SIZE
               MOVE FR-LINE (WS-IX) TO LI-LINE (WS-IX)
               MOVE WS-IX TO LI-LINES
           END-PERFORM
           MOVE FR-KEY (1) TO TS-FIRST-KEY
           MOVE FR-KEY (LI-LINES) TO TS-LAST-KEY
           MOVE 'N' TO WS-MORE-BACK WS-MORE-FORWARD
           IF TS-PAGE-NO > 1
               SET WS-HAS-PREVIOUS TO TRUE
           END-IF
           IF WS-FETCH-COUNT > WS-PAGE-SIZE
               SET WS-HAS-NEXT TO TRUE
           END-IF
           PERFORM SHOW-PAGE-STATE.

      * Lines 12 down to 1 of a backward browse; a 13th means more
      * before.
       SHOW-BACKWARD-PAGE.
           PERFORM CLEAR-LINES
           MOVE WS-PAGE-SIZE TO WS-FROM
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > WS-PAGE-SIZE
               MOVE FR-LINE (WS-FROM) TO LI-LINE (WS-IX)
               SUBTRACT 1 FROM WS-FROM
           END-PERFORM
           MOVE WS-PAGE-SIZE TO LI-LINES
           MOVE FR-KEY (WS-PAGE-SIZE) TO TS-FIRST-KEY
           MOVE FR-KEY (1) TO TS-LAST-KEY
           SET WS-HAS-NEXT TO TRUE
           MOVE 'N' TO WS-MORE-BACK
           IF WS-FETCH-COUNT > WS-PAGE-SIZE
               SET WS-HAS-PREVIOUS TO TRUE
               IF TS-PAGE-NO > 2
                   SUBTRACT 1 FROM TS-PAGE-NO
               ELSE
                   MOVE 2 TO TS-PAGE-NO
               END-IF
           ELSE
               MOVE 1 TO TS-PAGE-NO
           END-IF
           PERFORM SHOW-PAGE-STATE.

      * Page n, the paging keys that lead further and BI304I.
       SHOW-PAGE-STATE.
           MOVE TS-PAGE-NO TO CA-PAGE-NO WS-PAGE-EDIT
           MOVE SPACES TO LI-PAGE LI-MORE
           STRING 'Page ' DELIMITED BY SIZE
                  FUNCTION TRIM (WS-PAGE-EDIT) DELIMITED BY SIZE
             INTO LI-PAGE
           END-STRING
           EVALUATE TRUE
               WHEN WS-HAS-PREVIOUS AND WS-HAS-NEXT
                   MOVE 'More: F7 F8' TO LI-MORE
               WHEN WS-HAS-PREVIOUS
                   MOVE 'More: F7' TO LI-MORE
               WHEN WS-HAS-NEXT
                   MOVE 'More: F8' TO LI-MORE
           END-EVALUATE
           MOVE SPACES TO ED-VALUES
           MOVE FUNCTION TRIM (WS-PAGE-EDIT) TO ED-VALUE (1)
           MOVE 'BI304I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

       CLEAR-LINES.
           MOVE SPACES TO LI-PAGE LI-MORE
           PERFORM VARYING WS-IX FROM 1 BY 1
                   UNTIL WS-IX > WS-PAGE-SIZE
               MOVE SPACES TO LI-LINE (WS-IX) LI-SEL (WS-IX)
           END-PERFORM
           MOVE ZERO TO LI-LINES.

      *---------------------------------------------------------------*
      * Keyed browses of BIRSVP1 or BIRSVP2: up to 13 lines after or
      * before the edge key, within the selection and status filter.
      *---------------------------------------------------------------*

      * The path of the selection in the queue record.
       CHOOSE-PATH.
           IF TS-BY-GUEST
               MOVE 'BIRSVP1' TO WS-BROWSE-FILE
           ELSE
               MOVE 'BIRSVP2' TO WS-BROWSE-FILE
           END-IF
           MOVE WS-BROWSE-FILE TO CA-PAGE-PATH.

      * STARTBR GTEQ at the edge key, then READNEXT. The edge line
      * itself counts only when WS-EDGE-INCLUDED; a key past the
      * selection ends the browse.
       FETCH-FORWARD.
           MOVE ZERO TO WS-FETCH-COUNT GST-NUMBER
           PERFORM CHOOSE-PATH
           MOVE WS-EDGE-KEY TO WS-BROWSE-KEY
           PERFORM START-BROWSE
           PERFORM UNTIL WS-BROWSE-DONE
               EXEC CICS READNEXT FILE(WS-BROWSE-FILE)
                    INTO(BIRSV-REC)
                    RIDFLD(WS-BROWSE-KEY)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                       PERFORM SET-ROW-KEY
                       EVALUATE TRUE
                           WHEN WS-ROW-KEY < WS-EDGE-KEY
                               CONTINUE
                           WHEN WS-ROW-KEY = WS-EDGE-KEY
                            AND WS-EDGE-EXCLUDED
                               CONTINUE
                           WHEN NOT WS-ROW-IN-SELECTION
                               SET WS-BROWSE-DONE TO TRUE
                           WHEN OTHER
                               PERFORM TAKE-ROW
                       END-EVALUATE
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'FETCH-FORWARD' TO ER-PARAGRAPH
                       MOVE 'READNEXT' TO ER-COMMAND
                       MOVE WS-BROWSE-FILE TO ER-FILE
                       MOVE WS-BROWSE-KEY TO ER-RIDFLD
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           PERFORM END-BROWSE.

      * STARTBR GTEQ at the edge key, then READPREV. The first READPREV
      * returns the record STARTBR found, at or above the edge, which
      * is skipped like every key not below the edge. Without such a
      * record the browse starts from the end of the path instead.
       FETCH-BACKWARD.
           MOVE ZERO TO WS-FETCH-COUNT GST-NUMBER
           PERFORM CHOOSE-PATH
           MOVE WS-EDGE-KEY TO WS-BROWSE-KEY
           PERFORM START-BROWSE
           IF WS-BROWSE-CLOSED
               MOVE HIGH-VALUES TO WS-BROWSE-KEY
               PERFORM START-BROWSE
           END-IF
           PERFORM UNTIL WS-BROWSE-DONE
               EXEC CICS READPREV FILE(WS-BROWSE-FILE)
                    INTO(BIRSV-REC)
                    RIDFLD(WS-BROWSE-KEY)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               EVALUATE WS-RESP
                   WHEN DFHRESP(NORMAL)
                       PERFORM SET-ROW-KEY
                       EVALUATE TRUE
                           WHEN WS-ROW-KEY NOT < WS-EDGE-KEY
                               CONTINUE
                           WHEN NOT WS-ROW-IN-SELECTION
                               SET WS-BROWSE-DONE TO TRUE
                           WHEN OTHER
                               PERFORM TAKE-ROW
                       END-EVALUATE
                   WHEN DFHRESP(ENDFILE)
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       MOVE 'FETCH-BACKWARD' TO ER-PARAGRAPH
                       MOVE 'READPREV' TO ER-COMMAND
                       MOVE WS-BROWSE-FILE TO ER-FILE
                       MOVE WS-BROWSE-KEY TO ER-RIDFLD
                       PERFORM FILE-FAILURE
               END-EVALUATE
           END-PERFORM
           PERFORM END-BROWSE.

      * NOTFND means no record at or after the key: nothing to read.
       START-BROWSE.
           EXEC CICS STARTBR FILE(WS-BROWSE-FILE)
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
                   MOVE 'START-BROWSE' TO ER-PARAGRAPH
                   MOVE 'STARTBR' TO ER-COMMAND
                   MOVE WS-BROWSE-FILE TO ER-FILE
                   MOVE WS-BROWSE-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

       END-BROWSE.
           IF WS-BROWSE-STARTED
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
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      * The path key of the record read, in the form of the edge keys,
      * and whether it belongs to the selection.
       SET-ROW-KEY.
           MOVE SPACES TO WS-ROW-KEY
           MOVE 'N' TO WS-ROW-SELECTED
           IF TS-BY-GUEST
               MOVE RSV-P1-KEY TO WS-ROW-KEY
               IF RSV-GUEST = TS-GUEST-NO
                   SET WS-ROW-IN-SELECTION TO TRUE
               END-IF
           ELSE
               MOVE RSV-P2-KEY TO WS-ROW-KEY
               IF RSV-ARRIVAL = TS-ARRIVAL
                   SET WS-ROW-IN-SELECTION TO TRUE
               END-IF
           END-IF.

      * A line of the selection that passes the status filter; the
      * browse ends with the line after a full page.
       TAKE-ROW.
           IF TS-STATUS = SPACE OR TS-STATUS = RSV-STATUS
               ADD 1 TO WS-FETCH-COUNT
               PERFORM KEEP-ROW
               IF WS-FETCH-COUNT > WS-PAGE-SIZE
                   SET WS-BROWSE-DONE TO TRUE
               END-IF
           END-IF.

      * One line in its screen format, with its path key. The guest is
      * read by key unless the line before had the same guest.
       KEEP-ROW.
           MOVE SPACES TO FR-LINE (WS-FETCH-COUNT)
           MOVE WS-ROW-KEY TO FR-KEY (WS-FETCH-COUNT)
           MOVE RSV-NUMBER TO WS-RESNO-EDIT
           MOVE WS-RESNO-EDIT TO FR-RESNO (WS-FETCH-COUNT)
           IF RSV-GUEST NOT = GST-NUMBER
               MOVE RSV-GUEST TO GST-NUMBER
               PERFORM READ-GUEST
               IF WS-RESP = DFHRESP(NOTFND)
                   MOVE 'KEEP-ROW' TO ER-PARAGRAPH
                   MOVE 'READ BIGST' TO ER-COMMAND
                   MOVE 'BIGST' TO ER-FILE
                   MOVE GST-NUMBER TO ER-RIDFLD
                   MOVE 'GUEST OF RESERVATION IS MISSING' TO ER-DETAIL
                   PERFORM LEAVE-FOR-ERROR-HANDLER
               END-IF
           END-IF
           STRING FUNCTION TRIM (GST-LAST) DELIMITED BY SIZE
                  ', ' DELIMITED BY SIZE
                  FUNCTION TRIM (GST-FIRST) DELIMITED BY SIZE
             INTO FR-NAME (WS-FETCH-COUNT)
           END-STRING
           MOVE RSV-TYPE TO FR-TYPE (WS-FETCH-COUNT)
           MOVE RSV-ARRIVAL TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO FR-ARR (WS-FETCH-COUNT)
           MOVE RSV-DEPART TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO FR-DEP (WS-FETCH-COUNT)
           MOVE RSV-GUESTS TO WS-GUESTS-EDIT
           MOVE WS-GUESTS-EDIT TO FR-GUESTS (WS-FETCH-COUNT)
           IF RSV-ROOM NOT = ZERO
               MOVE RSV-ROOM TO WS-ROOM-EDIT
               MOVE WS-ROOM-EDIT TO FR-ROOM (WS-FETCH-COUNT)
           END-IF
           SET WS-ST-IX TO 1
           SEARCH WS-STATUS-ENTRY
               AT END
                   MOVE RSV-STATUS TO FR-STAT (WS-FETCH-COUNT)
               WHEN WS-STATUS-CODE (WS-ST-IX) = RSV-STATUS
                   MOVE WS-STATUS-NAME (WS-ST-IX)
                     TO FR-STAT (WS-FETCH-COUNT)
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

      * NOTFND is left in WS-RESP for the caller.
       READ-GUEST.
           EXEC CICS READ FILE('BIGST')
                INTO(BIGST-REC)
                RIDFLD(GST-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
              AND WS-RESP NOT = DFHRESP(NOTFND)
               MOVE 'READ-GUEST' TO ER-PARAGRAPH
               MOVE 'READ BIGST' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF.

      *---------------------------------------------------------------*
      * TS queue BIVQ plus EIBTRMID: one item with the page shown.
      *---------------------------------------------------------------*

       READ-QUEUE.
           MOVE LENGTH OF WS-TS-RECORD TO WS-TS-LENGTH
           EXEC CICS READQ TS QUEUE(WS-TS-QUEUE)
                INTO(WS-TS-RECORD)
                LENGTH(WS-TS-LENGTH)
                ITEM(WS-TS-ITEM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-QUEUE-FOUND TO TRUE
               WHEN DFHRESP(QIDERR)
               WHEN DFHRESP(ITEMERR)
                   SET WS-QUEUE-MISSING TO TRUE
                   MOVE ZERO TO CA-PAGE-NO
               WHEN OTHER
                   MOVE 'READ-QUEUE' TO ER-PARAGRAPH
                   MOVE 'READQ TS BIVQ' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE.

      * Rewrites item 1, or writes it when the queue does not exist.
       WRITE-QUEUE.
           EXEC CICS WRITEQ TS QUEUE(WS-TS-QUEUE)
                FROM(WS-TS-RECORD)
                LENGTH(LENGTH OF WS-TS-RECORD)
                ITEM(WS-TS-ITEM)
                REWRITE
                MAIN
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(QIDERR) OR WS-RESP = DFHRESP(ITEMERR)
               EXEC CICS WRITEQ TS QUEUE(WS-TS-QUEUE)
                    FROM(WS-TS-RECORD)
                    LENGTH(LENGTH OF WS-TS-RECORD)
                    MAIN
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'WRITE-QUEUE' TO ER-PARAGRAPH
               MOVE 'WRITEQ TS BIVQ' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * A missing queue is fine: there was no list.
       DELETE-QUEUE.
           EXEC CICS DELETEQ TS QUEUE(WS-TS-QUEUE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
              AND WS-RESP NOT = DFHRESP(QIDERR)
               MOVE 'DELETE-QUEUE' TO ER-PARAGRAPH
               MOVE 'DELETEQ TS BIVQ' TO ER-COMMAND
               PERFORM CICS-FAILURE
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
