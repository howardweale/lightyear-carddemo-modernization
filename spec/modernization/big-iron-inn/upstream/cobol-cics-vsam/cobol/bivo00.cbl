       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO00.
      *****************************************************************
      * BIVO00: Big Iron Inn main menu F00, variant V. Transaction
      * BV00, screen BI00A in mapset BIVM00.
      *
      * A session starts on this menu, and each function returns to
      * it with F3. Pseudo-conversational: every task ends with
      * RETURN TRANSID BV00 and the context area BIVCCOMM.
      * - First entry (EIBCALEN zero, or an area that another program
      *   passed by XCTL): reads the business date from the VSAM
      *   control record BICTL, checks the seven base files with
      *   INQUIRE FILE and shows an empty selection.
      * - Enter: SEARCH finds the program of selection 1 to 8 in a
      *   table, and XCTL passes control to it; any other selection
      *   shows BI001E.
      * - F3: SEND TEXT ERASE shows BI003I alone, and a RETURN
      *   without TRANSID ends the session.
      * - Any other key, Clear and the attention keys included,
      *   rebuilds the screen from the context area with BI002E.
      * INQUIRE FILE is a system programming command, so the program
      * is translated with the CICS option SP. A file that is not
      * enabled is an environment failure. A file switched to
      * read-only by BIVJCLOS only sets CA-FILES-HELD, since
      * inquiries keep working while a batch job runs (BR-29).
      * An unexpected RESP rolls back and passes control to BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO00'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F00'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI00A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
      * Menu lines: the selection digit, then the program it starts.
       01  WS-PROGRAM-VALUES.
           05  FILLER                  PIC X(9)  VALUE '1BIVO01'.
           05  FILLER                  PIC X(9)  VALUE '2BIVO02'.
           05  FILLER                  PIC X(9)  VALUE '3BIVO03'.
           05  FILLER                  PIC X(9)  VALUE '4BIVO04'.
           05  FILLER                  PIC X(9)  VALUE '5BIVO05'.
           05  FILLER                  PIC X(9)  VALUE '6BIVO06'.
           05  FILLER                  PIC X(9)  VALUE '7BIVO07'.
           05  FILLER                  PIC X(9)  VALUE '8BIVO08'.
       01  WS-PROGRAM-TABLE REDEFINES WS-PROGRAM-VALUES.
           05  PT-ENTRY                OCCURS 8 TIMES
                                       INDEXED BY PT-INDEX.
               10  PT-KEY              PIC X.
               10  PT-PROGRAM          PIC X(8).
       01  WS-TARGET-PROGRAM           PIC X(8).
      * The base files, checked on every first display, each with U
      * when its CSD definition allows UPDATE; BIFOL and BICHG do not.
       01  WS-FILE-VALUES.
           05  FILLER                  PIC X(9)  VALUE 'BICTL   U'.
           05  FILLER                  PIC X(9)  VALUE 'BIRTY   U'.
           05  FILLER                  PIC X(9)  VALUE 'BIROM   U'.
           05  FILLER                  PIC X(9)  VALUE 'BIGST   U'.
           05  FILLER                  PIC X(9)  VALUE 'BIRSV   U'.
           05  FILLER                  PIC X(9)  VALUE 'BIFOL   N'.
           05  FILLER                  PIC X(9)  VALUE 'BICHG   N'.
       01  WS-FILE-TABLE REDEFINES WS-FILE-VALUES.
           05  FT-ENTRY                OCCURS 7 TIMES.
               10  FT-NAME             PIC X(8).
               10  FT-UPDATE           PIC X.
                   88  FT-UPDATABLE            VALUE 'U'.
       01  WS-FILE-X                   PIC 9.
      * CVDA values that INQUIRE FILE returns.
       01  WS-FILE-STATE.
           05  WS-ENABLE-STATUS        PIC S9(8) COMP.
           05  WS-OPEN-STATUS          PIC S9(8) COMP.
           05  WS-UPDATE-STATUS        PIC S9(8) COMP.
      * The menu input, kept in CA-INPUT between tasks.
       01  WS-MENU-INPUT.
           05  MI-SELECTION            PIC X.
       01  WS-FLAGS.
           05  WS-SEND-MODE            PIC X.
               88  WS-SEND-ERASE               VALUE 'E'.
               88  WS-SEND-DATA                VALUE 'D'.
           05  WS-SELECTION-FLAG       PIC X.
               88  WS-SELECTION-WRONG          VALUE 'W'.
               88  WS-SELECTION-RIGHT          VALUE 'R'.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-BUSINESS-DATE            PIC 9(8).
       01  WS-MESSAGE                  PIC X(79).
       01  WS-END-TEXT                 PIC X(79).
       01  WS-END-LENGTH               PIC S9(4) COMP.
       COPY BIVCCTL.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCERR.
       COPY BIVM00.
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       MENU-MAIN.
           EXEC CICS HANDLE ABEND PROGRAM('BIVE00') END-EXEC
           IF EIBCALEN = LENGTH OF BIVCCOMM
               MOVE DFHCOMMAREA (1:LENGTH OF BIVCCOMM) TO BIVCCOMM
           ELSE
               INITIALIZE BIVCCOMM
           END-IF
           PERFORM READ-CONTROL
           IF EIBCALEN = 0 OR NOT CA-VALID
              OR CA-PROGRAM NOT = WS-PROGRAM
               PERFORM START-MENU
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-MENU-INPUT)
                 TO WS-MENU-INPUT
               PERFORM SET-CONTEXT
               EVALUATE EIBAID
                   WHEN DFHENTER
                       PERFORM SELECT-FUNCTION
                   WHEN DFHPF3
                       PERFORM END-SESSION
                   WHEN OTHER
                       PERFORM REJECT-KEY
               END-EVALUATE
           END-IF
           PERFORM END-TASK.

      * The task ends here, waiting for the next key of the terminal.
       END-TASK.
           EXEC CICS RETURN TRANSID('BV00')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV00' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      * First display: a fresh context and an empty selection. A
      * message that a function left in CA-NEXT-MSG-ID shows at once.
       START-MENU.
           MOVE SPACES TO WS-MESSAGE
           IF CA-VALID AND CA-NEXT-MSG-ID NOT = SPACES
               MOVE CA-NEXT-MSG-ID TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF
           INITIALIZE BIVCCOMM
           SET CA-VALID TO TRUE
           PERFORM SET-CONTEXT
           PERFORM CHECK-FILES
           MOVE SPACES TO WS-MENU-INPUT
           SET WS-SELECTION-RIGHT TO TRUE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-MENU.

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

      * Every base file must be enabled. The files open on first
      * reference, so a closed file is fine. A file that is open
      * without update access means BIVJCLOS is in force.
       CHECK-FILES.
           SET CA-FILES-OPEN TO TRUE
           PERFORM VARYING WS-FILE-X FROM 1 BY 1 UNTIL WS-FILE-X > 7
               EXEC CICS INQUIRE FILE(FT-NAME (WS-FILE-X))
                    ENABLESTATUS(WS-ENABLE-STATUS)
                    OPENSTATUS(WS-OPEN-STATUS)
                    UPDATE(WS-UPDATE-STATUS)
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               MOVE 'CHECK-FILES' TO ER-PARAGRAPH
               MOVE 'INQUIRE FILE' TO ER-COMMAND
               MOVE FT-NAME (WS-FILE-X) TO ER-FILE
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   PERFORM FILE-FAILURE
               END-IF
               IF WS-ENABLE-STATUS NOT = DFHVALUE(ENABLED)
                   MOVE 'THE FILE IS NOT ENABLED IN THE REGION'
                     TO ER-DETAIL
                   PERFORM FILE-FAILURE
               END-IF
               IF WS-OPEN-STATUS = DFHVALUE(OPEN)
                  AND WS-UPDATE-STATUS = DFHVALUE(NOTUPDATABLE)
                  AND FT-UPDATABLE (WS-FILE-X)
                   SET CA-FILES-HELD TO TRUE
               END-IF
           END-PERFORM
           MOVE SPACES TO ER-PARAGRAPH ER-COMMAND ER-FILE ER-DETAIL.

      * Enter: the selection picks the program of its menu line.
       SELECT-FUNCTION.
           EXEC CICS RECEIVE MAP('BI00A') MAPSET('BIVM00')
                INTO(BI00AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE MENUSELI TO MI-SELECTION
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACE TO MI-SELECTION
               WHEN OTHER
                   MOVE 'SELECT-FUNCTION' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI00A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT MI-SELECTION REPLACING ALL '_' BY SPACE
                                          ALL LOW-VALUE BY SPACE
           SET PT-INDEX TO 1
           SEARCH PT-ENTRY
               AT END
                   MOVE 'BI001E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-SELECTION-WRONG TO TRUE
                   SET WS-SEND-DATA TO TRUE
                   PERFORM SEND-MENU
               WHEN PT-KEY (PT-INDEX) = MI-SELECTION
                   PERFORM START-FUNCTION
           END-SEARCH.

      * The chosen program finds another owner in CA-PROGRAM, so it
      * shows its first screen with empty input fields.
       START-FUNCTION.
           MOVE PT-PROGRAM (PT-INDEX) TO WS-TARGET-PROGRAM
           INITIALIZE CA-KEYS CA-COUNTERS CA-LINK CA-PAGING
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID
           EXEC CICS XCTL PROGRAM(WS-TARGET-PROGRAM)
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'START-FUNCTION' TO ER-PARAGRAPH
           STRING 'XCTL ' WS-TARGET-PROGRAM DELIMITED BY SIZE
               INTO ER-COMMAND
           END-STRING
           PERFORM CICS-FAILURE.

      * F3: BI003I alone on a cleared screen, and no next transaction.
       END-SESSION.
           MOVE 'BI003I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           MOVE WS-MESSAGE TO WS-END-TEXT
           COMPUTE WS-END-LENGTH =
               FUNCTION LENGTH (FUNCTION TRIM (WS-END-TEXT TRAILING))
           EXEC CICS SEND TEXT FROM(WS-END-TEXT)
                LENGTH(WS-END-LENGTH)
                ERASE
                FREEKB
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'END-SESSION' TO ER-PARAGRAPH
               MOVE 'SEND TEXT' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF
           EXEC CICS RETURN END-EXEC.

      * Clear and attention keys send no data, so the last selection
      * comes back from the context area.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SELECTION-RIGHT TO TRUE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-MENU.

      * ERASE sends the whole screen; after an Enter error, DATAONLY
      * sends the fields only. The cursor rests on the selection,
      * bright when it is wrong.
       SEND-MENU.
           MOVE LOW-VALUES TO BI00AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE MI-SELECTION TO MENUSELO
           MOVE WS-MESSAGE TO MSGLINEO
           IF WS-SELECTION-WRONG
               MOVE AT-UNPROT-BRT-FSET TO MENUSELA
           ELSE
               MOVE AT-UNPROT-FSET TO MENUSELA
           END-IF
           MOVE AT-CURSOR-LENGTH TO MENUSELL
           MOVE WS-MENU-INPUT TO CA-INPUT (1:LENGTH OF WS-MENU-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI00A') MAPSET('BIVM00')
                    FROM(BI00AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI00A') MAPSET('BIVM00')
                    FROM(BI00AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-MENU' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI00A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * ED-MSG-ID in, the formatted message line out in WS-MESSAGE.
       FORMAT-MESSAGE.
           MOVE SPACES TO ED-VALUES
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
