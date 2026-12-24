       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVO05.
      *****************************************************************
      * BIVO05: Big Iron Inn folio and check-out F05, variant V.
      * Transaction BV05, screen BI05A in mapset BIVM05.
      *
      * Shows the folio of a stay, posts one extra or payment at a
      * time and checks the guest out. Pseudo-conversational: each
      * task ends with RETURN TRANSID and the context area BIVCCOMM,
      * whose CA-INPUT keeps the screen.
      * - Enter reads BIRSV and BIGST by key and shows the first page
      *   of eight folio lines. The totals of BR-12 come from a loop
      *   over a browse of BIFOL with the generic reservation key; the
      *   kind of each line comes from its BICHG record.
      * - Paging state: TS queue BIVQ plus EIBTRMID holds one item per
      *   page visited, the first sequence of that page. F8 starts the
      *   browse after the last line shown and F7 at the sequence kept
      *   for the page before, so every page shows current data.
      * - F6 checks a posting (BR-22) and enters the confirm state;
      *   F10 then writes the line to BIFOL and rewrites BIRSV with
      *   the next sequence.
      * - F10 outside the confirm state prices the nights still to
      *   post through BIVR01 (BR-20), shows the balance due and opens
      *   only the payment fields; F10 again writes the nights and the
      *   payment, closes the reservation and frees the room.
      * Every F10 update reads its records again with UPDATE, compares
      * each CHANGE-COUNT with the context area (BR-28), writes one
      * audit record to TD queue BVAU and commits with SYNCPOINT
      * (BR-27). It refuses while the night audit runs (BR-29): BICTL
      * shows it, or BIVJCLOS has switched the files to read-only and
      * an update fails with NOTAUTH, INVREQ or DISABLED; both show
      * BI004E. The files are recoverable, so SYNCPOINT ROLLBACK backs
      * out the lines of a failed action. Any other unexpected RESP
      * rolls back and passes control to the error handler BIVE00.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PROGRAM                  PIC X(8)  VALUE 'BIVO05'.
       01  WS-FUNCTION                 PIC X(3)  VALUE 'F05'.
       01  WS-SCREEN-ID                PIC X(5)  VALUE 'BI05A'.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
       01  WS-PAGE-SIZE                PIC 9(2)  VALUE 8.
      * R01 is called dynamically, so a pricing change needs no relink.
       01  WS-PRICER                   PIC X(8)  VALUE 'BIVR01'.
      * TS queue of this terminal: BIVQ and the terminal identifier.
       01  WS-TS-QUEUE.
           05  WS-TS-PREFIX            PIC X(4)  VALUE 'BIVQ'.
           05  WS-TS-TERMID            PIC X(4).
       01  WS-TS-LENGTH                PIC S9(4) COMP.
       01  WS-TS-ITEM                  PIC S9(4) COMP.
      * One item per page: the folio and the first sequence of the
      * page. The owner tells this program's items from other ones.
       01  WS-TS-RECORD.
           05  TS-OWNER                PIC X(3).
           05  TS-RES-NO               PIC 9(7).
           05  TS-FIRST-SEQ            PIC 9(3).
      * The screen, kept in CA-INPUT between tasks.
       01  WS-FOLIO-INPUT.
           05  FO-FIELDS.
               10  FO-RESNO            PIC X(7).
               10  FO-PCODE            PIC X(4).
               10  FO-PAMOUNT          PIC X(10).
               10  FO-PTEXT            PIC X(28).
               10  FO-PAYMETH          PIC X(2).
               10  FO-PAYAMT           PIC X(11).
           05  FO-SHOWN.
               10  FO-ROOM             PIC X(3).
               10  FO-GNAME            PIC X(46).
               10  FO-ARRIVAL          PIC X(10).
               10  FO-DEPART           PIC X(10).
               10  FO-STATUS           PIC X(11).
               10  FO-POSTED           PIC X(2).
               10  FO-LINE             OCCURS 8 TIMES.
                   15  FL-SEQ          PIC X(3).
                   15  FL-DATE         PIC X(10).
                   15  FL-CODE         PIC X(4).
                   15  FL-DESC         PIC X(30).
                   15  FL-AMOUNT       PIC X(11).
                   15  FL-TAX          PIC X(11).
               10  FO-CHARGES          PIC X(13).
               10  FO-TAXTOT           PIC X(13).
               10  FO-PAYMENTS         PIC X(13).
               10  FO-BALANCE          PIC X(13).
      *    The folio shown, its rows and whether more lines follow.
           05  FO-SHOWN-RESNO          PIC 9(7).
           05  FO-LINES-SHOWN          PIC 9(2).
           05  FO-LAST-SEQ             PIC 9(3).
           05  FO-MORE                 PIC X.
               88  FO-MORE-LINES               VALUE 'Y'.
               88  FO-NO-MORE-LINES            VALUE 'N'.
      *    The update waiting for F10 in the confirm state.
           05  FO-PENDING              PIC X.
               88  FO-PENDING-NONE             VALUE SPACE.
               88  FO-PENDING-POST             VALUE 'P'.
               88  FO-PENDING-CHECK-OUT        VALUE 'O'.
      *    The posting checked by F6.
           05  FO-P-CODE               PIC X(4).
           05  FO-P-DESC               PIC X(30).
           05  FO-P-AMOUNT             PIC S9(7)V99 COMP-3.
           05  FO-P-TAXRATE            PIC S9(2)V99 COMP-3.
      *    The check-out started by F10: nights to add and the due.
           05  FO-C-NIGHTS             PIC 9(2).
           05  FO-C-DUE                PIC S9(7)V99 COMP-3.
      * Slots of CA-COUNTER: the counters seen before F10.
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
           05  WS-FIRST-SEQ            PIC 9(3).
           05  WS-ROW                  PIC 9(2).
           05  WS-NEXT-SEQ             PIC 9(3).
           05  WS-SEQ-EDIT             PIC 9(3).
           05  WS-ROOM-EDIT            PIC 9(3).
           05  WS-COUNT-EDIT           PIC Z9.
           05  WS-SEEN-RSV-COUNT       PIC 9(7).
           05  WS-SEEN-ROM-COUNT       PIC 9(7).
           05  WS-OLD-COUNT            PIC 9(7) COMP-3.
           05  WS-NEW-COUNT            PIC 9(7) COMP-3.
      *    Day numbers of INTEGER-OF-DATE for the BR-20 night range.
           05  WS-BUS-DAY              PIC 9(7).
           05  WS-ARRIVAL-DAY          PIC 9(7).
           05  WS-DEPART-DAY           PIC 9(7).
           05  WS-START-DAY            PIC 9(7).
           05  WS-END-DAY              PIC 9(7).
           05  WS-NIGHT-DAY            PIC 9(7).
           05  WS-NIGHT-DATE           PIC 9(8).
           05  WS-NIGHTS-ADDED         PIC 9(2).
           05  WS-ROOM-NIGHTS          PIC 9(3).
       01  WS-AMOUNTS                  USAGE PACKED-DECIMAL.
           05  WS-CHARGES              PIC S9(9)V99.
           05  WS-TAXES                PIC S9(9)V99.
           05  WS-PAYMENTS             PIC S9(9)V99.
           05  WS-BALANCE              PIC S9(9)V99.
           05  WS-NIGHTS-NET           PIC S9(7)V99.
           05  WS-NIGHTS-TAX           PIC S9(7)V99.
           05  WS-DUE                  PIC S9(9)V99.
           05  WS-PAYMENT              PIC S9(7)V99.
           05  WS-ROOM-TAXRATE         PIC S9(2)V99.
      * Screen editing of amounts: a minus floats before the digits.
       01  WS-EDITS.
           05  WS-LINE-EDIT            PIC ----,--9.99.
           05  WS-TOTAL-EDIT           PIC --,---,--9.99.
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
               88  WS-ERROR-PCODE              VALUE 'C'.
               88  WS-ERROR-PAMOUNT            VALUE 'A'.
               88  WS-ERROR-PAYMETH            VALUE 'M'.
               88  WS-ERROR-PAYAMT             VALUE 'P'.
           05  WS-RECORD-STATE         PIC X.
               88  WS-RECORD-FOUND             VALUE 'F'.
               88  WS-RECORD-GONE              VALUE 'G'.
           05  WS-QUEUE-STATE          PIC X.
               88  WS-QUEUE-FOUND              VALUE 'F'.
               88  WS-QUEUE-MISSING            VALUE 'M'.
           05  WS-NIGHT-MODE           PIC X.
               88  WS-NIGHTS-PRICE-ONLY        VALUE 'P'.
               88  WS-NIGHTS-WRITE             VALUE 'W'.
       01  WS-DATE-TEXT                PIC X(10).
       01  WS-MESSAGE                  PIC X(79).
      * Browse of BIFOL: the whole key, or its reservation part alone
      * as a generic key.
       01  WS-BROWSE.
           05  WS-FOL-KEY.
               10  WS-FOL-RESNO        PIC 9(7).
               10  WS-FOL-SEQ          PIC 9(3).
           05  WS-BROWSE-OPEN          PIC X     VALUE 'N'.
               88  WS-BROWSE-STARTED           VALUE 'Y'.
               88  WS-BROWSE-CLOSED            VALUE 'N'.
           05  WS-BROWSE-END           PIC X     VALUE 'N'.
               88  WS-BROWSE-DONE              VALUE 'Y'.
               88  WS-BROWSE-MORE              VALUE 'N'.
       COPY BIVCCTL.
       COPY BIVCRSV.
       COPY BIVCGST.
       COPY BIVCROM.
       COPY BIVCFOL.
       COPY BIVCCHG.
       COPY BIVCCOMM.
       COPY BIVCATTR.
       COPY BIVCEDIT.
       COPY BIVCPRIC.
       COPY BIVCERR.
       COPY BIVM05.
      * The eight list rows of the symbolic map as one table; the
      * first filler covers the prefix and the fields of rows 1 to 7.
       01  BI05AR REDEFINES BI05AI.
           05  FILLER                  PIC X(151).
           05  MR-LINE                 OCCURS 8 TIMES.
               10  MR-SEQ-L            PIC S9(4) COMP.
               10  MR-SEQ-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-SEQ              PIC X(3).
               10  MR-DAT-L            PIC S9(4) COMP.
               10  MR-DAT-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-DAT              PIC X(10).
               10  MR-COD-L            PIC S9(4) COMP.
               10  MR-COD-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-COD              PIC X(4).
               10  MR-DSC-L            PIC S9(4) COMP.
               10  MR-DSC-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-DSC              PIC X(30).
               10  MR-AMT-L            PIC S9(4) COMP.
               10  MR-AMT-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-AMT              PIC X(11).
               10  MR-TAX-L            PIC S9(4) COMP.
               10  MR-TAX-A            PIC X.
               10  FILLER              PIC X(2).
               10  MR-TAX              PIC X(11).
           05  FILLER                  PIC X(236).
       COPY DFHAID.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(4096).
       PROCEDURE DIVISION.
       FOLIO-MAIN.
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
           IF EIBCALEN = 0 OR NOT CA-VALID
              OR CA-PROGRAM NOT = WS-PROGRAM
               PERFORM START-FOLIO
           ELSE
               MOVE CA-INPUT (1:LENGTH OF WS-FOLIO-INPUT)
                 TO WS-FOLIO-INPUT
               PERFORM SET-CONTEXT
               IF CA-STATE-CONFIRM
                   EVALUATE EIBAID
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF10
                           IF FO-PENDING-POST
                               PERFORM CONFIRM-POSTING
                           ELSE
                               PERFORM CONFIRM-CHECK-OUT
                           END-IF
                       WHEN DFHPF12
                           PERFORM LEAVE-CONFIRM
                       WHEN OTHER
                           PERFORM REJECT-KEY
                   END-EVALUATE
               ELSE
                   EVALUATE EIBAID
                       WHEN DFHENTER
                           PERFORM DISPLAY-FOLIO
                       WHEN DFHPF3
                           PERFORM RETURN-TO-MENU
                       WHEN DFHPF6
                           PERFORM CHECK-POSTING
                       WHEN DFHPF7
                           PERFORM PAGE-BACK
                       WHEN DFHPF8
                           PERFORM PAGE-FORWARD
                       WHEN DFHPF10
                           PERFORM START-CHECK-OUT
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
           EXEC CICS RETURN TRANSID('BV05')
                COMMAREA(BIVCCOMM)
                LENGTH(LENGTH OF BIVCCOMM)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'END-TASK' TO ER-PARAGRAPH
           MOVE 'RETURN TRANSID BV05' TO ER-COMMAND
           PERFORM CICS-FAILURE.

      *---------------------------------------------------------------*
      * Session handling: first entry, context, keys and screen I/O.
      *---------------------------------------------------------------*

       START-FOLIO.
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
           PERFORM DELETE-QUEUE
           MOVE SPACES TO CA-INPUT CA-NEXT-MSG-ID
           MOVE ZERO TO CA-PAGE-NO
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

      * F12 outside the confirm state: an empty screen and no pages.
       CLEAR-SCREEN.
           PERFORM DELETE-QUEUE
           INITIALIZE WS-FOLIO-INPUT
           SET FO-PENDING-NONE TO TRUE
           SET FO-NO-MORE-LINES TO TRUE
           SET CA-STATE-ENTRY TO TRUE
           MOVE ZERO TO CA-RES-NO CA-ROOM-NO CA-PAGE-NO
           INITIALIZE CA-COUNTERS
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * F12 in the confirm state: the inputs open again, unchanged.
       LEAVE-CONFIRM.
           PERFORM END-CONFIRM
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

       END-CONFIRM.
           SET CA-STATE-ENTRY TO TRUE
           SET FO-PENDING-NONE TO TRUE.

      * Clear and attention keys send no data, so the screen comes
      * back from the context area.
       REJECT-KEY.
           MOVE 'BI002E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-SEND-ERASE TO TRUE
           PERFORM SEND-SCREEN.

      * Inputs come back with underscores and nulls blanked, folded
      * to upper case; none of them is a name.
       RECEIVE-SCREEN.
           EXEC CICS RECEIVE MAP('BI05A') MAPSET('BIVM05')
                INTO(BI05AI)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   MOVE RESNOI TO FO-RESNO
                   MOVE PCODEI TO FO-PCODE
                   MOVE PAMOUNTI TO FO-PAMOUNT
                   MOVE PTEXTI TO FO-PTEXT
                   MOVE PAYMETHI TO FO-PAYMETH
                   MOVE PAYAMTI TO FO-PAYAMT
               WHEN DFHRESP(MAPFAIL)
                   MOVE SPACES TO FO-FIELDS
               WHEN OTHER
                   MOVE 'RECEIVE-SCREEN' TO ER-PARAGRAPH
                   MOVE 'RECEIVE MAP BI05A' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE
           INSPECT FO-FIELDS REPLACING ALL '_' BY SPACE
                                       ALL LOW-VALUE BY SPACE
           MOVE FUNCTION UPPER-CASE (FO-FIELDS) TO FO-FIELDS.

      * Builds BI05A from WS-FOLIO-INPUT and keeps that copy in the
      * context area.
       SEND-SCREEN.
           MOVE LOW-VALUES TO BI05AO
           MOVE WS-DATE-TEXT TO HDDATEO
           MOVE FO-RESNO TO RESNOO
           MOVE FO-ROOM TO ROOMO
           MOVE FO-GNAME TO GNAMEO
           MOVE FO-ARRIVAL TO ARRIVALO
           MOVE FO-DEPART TO DEPARTO
           MOVE FO-STATUS TO RSTATUSO
           MOVE FO-POSTED TO POSTEDO
           PERFORM VARYING WS-ROW FROM 1 BY 1
                   UNTIL WS-ROW > WS-PAGE-SIZE
               MOVE FL-SEQ (WS-ROW) TO MR-SEQ (WS-ROW)
               MOVE FL-DATE (WS-ROW) TO MR-DAT (WS-ROW)
               MOVE FL-CODE (WS-ROW) TO MR-COD (WS-ROW)
               MOVE FL-DESC (WS-ROW) TO MR-DSC (WS-ROW)
               MOVE FL-AMOUNT (WS-ROW) TO MR-AMT (WS-ROW)
               MOVE FL-TAX (WS-ROW) TO MR-TAX (WS-ROW)
      *        A DATAONLY send skips low-value attributes, and the
      *        terminal would keep a row dark from an earlier screen,
      *        so every row gets its attribute on each send.
               IF WS-ROW > FO-LINES-SHOWN
                   MOVE AT-ASKIP-DRK TO MR-SEQ-A (WS-ROW)
                                        MR-DAT-A (WS-ROW)
                                        MR-COD-A (WS-ROW)
                                        MR-DSC-A (WS-ROW)
                                        MR-AMT-A (WS-ROW)
                                        MR-TAX-A (WS-ROW)
               ELSE
                   MOVE AT-ASKIP TO MR-SEQ-A (WS-ROW)
                                    MR-DAT-A (WS-ROW)
                                    MR-COD-A (WS-ROW)
                                    MR-DSC-A (WS-ROW)
                                    MR-AMT-A (WS-ROW)
                                    MR-TAX-A (WS-ROW)
               END-IF
           END-PERFORM
           MOVE FO-CHARGES TO CHARGESO
           MOVE FO-TAXTOT TO TAXTOTO
           MOVE FO-PAYMENTS TO PAYMNTSO
           MOVE FO-BALANCE TO BALANCEO
           MOVE FO-PCODE TO PCODEO
           MOVE FO-PAMOUNT TO PAMOUNTO
           MOVE FO-PTEXT TO PTEXTO
           MOVE FO-PAYMETH TO PAYMETHO
           MOVE FO-PAYAMT TO PAYAMTO
           PERFORM SET-ATTRIBUTES
           MOVE WS-MESSAGE TO MSGLINEO
           MOVE WS-FOLIO-INPUT
             TO CA-INPUT (1:LENGTH OF WS-FOLIO-INPUT)
           IF WS-SEND-ERASE
               EXEC CICS SEND MAP('BI05A') MAPSET('BIVM05')
                    FROM(BI05AO)
                    ERASE
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           ELSE
               EXEC CICS SEND MAP('BI05A') MAPSET('BIVM05')
                    FROM(BI05AO)
                    DATAONLY
                    CURSOR
                    FREEKB
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SEND-SCREEN' TO ER-PARAGRAPH
               MOVE 'SEND MAP BI05A' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * A posting waiting for F10 protects every input; a check-out
      * waiting for F10 opens only the payment method and amount.
      * The field in error turns bright and takes the cursor;
      * otherwise the cursor rests on the first open input.
       SET-ATTRIBUTES.
           EVALUATE TRUE
               WHEN CA-STATE-CONFIRM AND FO-PENDING-CHECK-OUT
                   MOVE AT-ASKIP-FSET TO RESNOA PCODEA PAMOUNTA
                                         PTEXTA
                   MOVE AT-UNPROT-FSET TO PAYMETHA PAYAMTA
               WHEN CA-STATE-CONFIRM
                   MOVE AT-ASKIP-FSET TO RESNOA PCODEA PAMOUNTA
                                         PTEXTA PAYMETHA PAYAMTA
               WHEN OTHER
                   MOVE AT-UNPROT-FSET TO RESNOA PCODEA PAMOUNTA
                                          PTEXTA PAYMETHA PAYAMTA
           END-EVALUATE
           EVALUATE TRUE
               WHEN WS-ERROR-RESNO
                   MOVE AT-UNPROT-BRT-FSET TO RESNOA
                   MOVE AT-CURSOR-LENGTH TO RESNOL
               WHEN WS-ERROR-PCODE
                   MOVE AT-UNPROT-BRT-FSET TO PCODEA
                   MOVE AT-CURSOR-LENGTH TO PCODEL
               WHEN WS-ERROR-PAMOUNT
                   MOVE AT-UNPROT-BRT-FSET TO PAMOUNTA
                   MOVE AT-CURSOR-LENGTH TO PAMOUNTL
               WHEN WS-ERROR-PAYMETH
                   MOVE AT-UNPROT-BRT-FSET TO PAYMETHA
                   MOVE AT-CURSOR-LENGTH TO PAYMETHL
               WHEN WS-ERROR-PAYAMT
                   MOVE AT-UNPROT-BRT-FSET TO PAYAMTA
                   MOVE AT-CURSOR-LENGTH TO PAYAMTL
               WHEN CA-STATE-CONFIRM AND FO-PENDING-CHECK-OUT
                   MOVE AT-CURSOR-LENGTH TO PAYMETHL
               WHEN OTHER
                   MOVE AT-CURSOR-LENGTH TO RESNOL
           END-EVALUATE.

      *---------------------------------------------------------------*
      * Enter, F7 and F8: show the folio of a reservation.
      *---------------------------------------------------------------*

      * Enter: BI009E, BI025E, BI011E, else the first page and BI510I.
       DISPLAY-FOLIO.
           PERFORM RECEIVE-SCREEN
           MOVE ZERO TO CA-PAGE-NO
           PERFORM LOAD-FOLIO
           IF WS-NO-ERROR
               MOVE WS-BALANCE TO ED-AMOUNT
               PERFORM EDIT-AMOUNT
               MOVE SPACES TO ED-VALUES
               MOVE ED-AMOUNT-TEXT TO ED-VALUE (1)
               MOVE 'BI510I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE-VALUES
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Checks the typed number and shows that reservation, its
      * totals and the page of CA-PAGE-NO; F6 and F10 start here too.
      * A number other than the one shown restarts the paging.
       LOAD-FOLIO.
           PERFORM CHECK-RESERVATION-NUMBER
           IF WS-NO-ERROR
               PERFORM READ-RESERVATION
               IF WS-RECORD-GONE
                   PERFORM CLEAR-FOLIO
                   MOVE 'BI011E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-RESNO TO TRUE
               ELSE
                   IF WS-RES-NO NOT = FO-SHOWN-RESNO
                       PERFORM DELETE-QUEUE
                       MOVE ZERO TO CA-PAGE-NO
                   END-IF
                   PERFORM MOVE-RESERVATION
                   PERFORM READ-TOTALS
                   PERFORM SHOW-SAME-PAGE
               END-IF
           END-IF.

      * BI009E, BI025E: the number is required and numeric.
       CHECK-RESERVATION-NUMBER.
           MOVE FO-RESNO TO WS-NUM-TEXT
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
                   MOVE WS-RES-NO TO FO-RESNO
           END-EVALUATE.

      * The stay fields of the screen and the counter seen.
       MOVE-RESERVATION.
           MOVE WS-RES-NO TO FO-SHOWN-RESNO CA-RES-NO
           MOVE RSV-CHANGE-COUNT TO CA-CNT-VALUE (WS-SLOT-RSV)
           MOVE 'BIRSV' TO CA-CNT-FILE (WS-SLOT-RSV)
           MOVE FO-RESNO TO CA-CNT-KEY (WS-SLOT-RSV)
           MOVE 1 TO CA-COUNTER-USED
           IF RSV-ROOM = ZERO
               MOVE SPACES TO FO-ROOM
               MOVE ZERO TO CA-ROOM-NO
           ELSE
               MOVE RSV-ROOM TO WS-ROOM-EDIT CA-ROOM-NO
               MOVE WS-ROOM-EDIT TO FO-ROOM
           END-IF
           MOVE SPACES TO FO-GNAME
           STRING FUNCTION TRIM (GST-LAST) DELIMITED BY SIZE
                  ', ' DELIMITED BY SIZE
                  FUNCTION TRIM (GST-FIRST) DELIMITED BY SIZE
             INTO FO-GNAME
           END-STRING
           MOVE RSV-ARRIVAL TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO FO-ARRIVAL
           MOVE RSV-DEPART TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO FO-DEPART
           SET WS-ST-IX TO 1
           SEARCH WS-STATUS-ENTRY
               AT END
                   MOVE RSV-STATUS TO FO-STATUS
               WHEN WS-STATUS-CODE (WS-ST-IX) = RSV-STATUS
                   MOVE WS-STATUS-NAME (WS-ST-IX) TO FO-STATUS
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
       CLEAR-FOLIO.
           PERFORM DELETE-QUEUE
           INITIALIZE FO-SHOWN
           SET FO-NO-MORE-LINES TO TRUE
           MOVE ZERO TO FO-SHOWN-RESNO FO-LINES-SHOWN FO-LAST-SEQ
           MOVE ZERO TO CA-RES-NO CA-ROOM-NO CA-PAGE-NO
           INITIALIZE CA-COUNTERS.

      * BR-12 by looping over the folio: lines of kind C or S are
      * charges, lines of kind P or R payments, and every line adds
      * its tax. The ROOM lines count the nights posted.
       READ-TOTALS.
           MOVE ZERO TO WS-CHARGES WS-TAXES WS-PAYMENTS
                        WS-ROOM-NIGHTS
           MOVE WS-RES-NO TO WS-FOL-RESNO
           MOVE ZERO TO WS-FOL-SEQ
           EXEC CICS STARTBR FILE('BIFOL')
                RIDFLD(WS-FOL-KEY)
                KEYLENGTH(LENGTH OF WS-FOL-RESNO)
                GENERIC
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'READ-TOTALS' TO ER-PARAGRAPH
           PERFORM TEST-BROWSE-START
           PERFORM UNTIL WS-BROWSE-DONE
               PERFORM NEXT-FOLIO-LINE
               IF WS-BROWSE-MORE
                   PERFORM ADD-TOTAL-LINE
               END-IF
           END-PERFORM
           PERFORM END-FOLIO-BROWSE
           COMPUTE WS-BALANCE = WS-CHARGES + WS-TAXES + WS-PAYMENTS
           MOVE WS-CHARGES TO WS-TOTAL-EDIT
           MOVE WS-TOTAL-EDIT TO FO-CHARGES
           MOVE WS-TAXES TO WS-TOTAL-EDIT
           MOVE WS-TOTAL-EDIT TO FO-TAXTOT
           MOVE WS-PAYMENTS TO WS-TOTAL-EDIT
           MOVE WS-TOTAL-EDIT TO FO-PAYMENTS
           MOVE WS-BALANCE TO WS-TOTAL-EDIT
           MOVE WS-TOTAL-EDIT TO FO-BALANCE
           MOVE WS-ROOM-NIGHTS TO WS-COUNT-EDIT
           MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO FO-POSTED.

      * BR-12 for one line; a code missing from BICHG is a failure,
      * since folio lines only carry codes of the initial load.
       ADD-TOTAL-LINE.
           MOVE FOL-CODE TO CHG-CODE
           PERFORM READ-CHARGE-CODE
           IF WS-RECORD-GONE
               MOVE 'ADD-TOTAL-LINE' TO ER-PARAGRAPH
               MOVE 'READ BICHG' TO ER-COMMAND
               MOVE 'BICHG' TO ER-FILE
               MOVE CHG-CODE TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           EVALUATE TRUE
               WHEN CHG-KIND-CHARGE OR CHG-KIND-SYSTEM
                   ADD FOL-AMOUNT TO WS-CHARGES
               WHEN CHG-KIND-PAYMENT OR CHG-KIND-CREDIT
                   ADD FOL-AMOUNT TO WS-PAYMENTS
           END-EVALUATE
           ADD FOL-TAX TO WS-TAXES
           IF FOL-CODE = 'ROOM'
               ADD 1 TO WS-ROOM-NIGHTS
           END-IF.

      * F8: BI015W on the last page, else the lines after the last
      * one shown, as a new page item.
       PAGE-FORWARD.
           PERFORM RECEIVE-SCREEN
           IF FO-SHOWN-RESNO = ZERO OR NOT FO-MORE-LINES
               MOVE 'BI015W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM REFRESH-STAY
               IF WS-NO-ERROR
                   PERFORM SHOW-NEXT-PAGE
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * F7: BI014W on the first page, else the page before, from its
      * queue item.
       PAGE-BACK.
           PERFORM RECEIVE-SCREEN
           IF FO-SHOWN-RESNO = ZERO OR CA-PAGE-NO NOT > 1
               MOVE 'BI014W' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM REFRESH-STAY
               IF WS-NO-ERROR
                   SUBTRACT 1 FROM CA-PAGE-NO
                   PERFORM SHOW-SAME-PAGE
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * The folio shown, read again for current stay data and totals;
      * BI010E when another user removed it.
       REFRESH-STAY.
           MOVE FO-SHOWN-RESNO TO WS-RES-NO
           MOVE WS-RES-NO TO FO-RESNO
           PERFORM READ-RESERVATION
           IF WS-RECORD-GONE
               PERFORM CLEAR-FOLIO
               MOVE 'BI010E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-RESNO TO TRUE
           ELSE
               PERFORM MOVE-RESERVATION
               PERFORM READ-TOTALS
           END-IF.

      * Page 1 starts before the first line and is queue item 1.
       SHOW-FIRST-PAGE.
           PERFORM DELETE-QUEUE
           MOVE 1 TO CA-PAGE-NO
           MOVE ZERO TO WS-FIRST-SEQ
           PERFORM WRITE-PAGE-ITEM
           PERFORM FILL-PAGE.

      * The page of CA-PAGE-NO from its queue item; a missing item,
      * or one of another folio, falls back to the first page.
       SHOW-SAME-PAGE.
           IF CA-PAGE-NO = ZERO
               PERFORM SHOW-FIRST-PAGE
           ELSE
               PERFORM READ-PAGE-ITEM
               IF WS-QUEUE-FOUND
                   MOVE TS-FIRST-SEQ TO WS-FIRST-SEQ
                   PERFORM FILL-PAGE
               ELSE
                   PERFORM SHOW-FIRST-PAGE
               END-IF
           END-IF.

       SHOW-NEXT-PAGE.
           COMPUTE WS-FIRST-SEQ = FO-LAST-SEQ + 1
           ADD 1 TO CA-PAGE-NO
           PERFORM WRITE-PAGE-ITEM
           PERFORM FILL-PAGE.

      * After an update: pages forward until the one holding the
      * last line, so the new lines are in view.
       SHOW-LAST-PAGE.
           PERFORM SHOW-SAME-PAGE
           PERFORM UNTIL NOT FO-MORE-LINES
               PERFORM SHOW-NEXT-PAGE
           END-PERFORM.

      * Up to eight lines from WS-FIRST-SEQ on, browsed with the whole
      * key; a ninth line of the folio only tells that more follow.
       FILL-PAGE.
           PERFORM VARYING WS-ROW FROM 1 BY 1
                   UNTIL WS-ROW > WS-PAGE-SIZE
               INITIALIZE FO-LINE (WS-ROW)
           END-PERFORM
           MOVE ZERO TO FO-LINES-SHOWN FO-LAST-SEQ
           SET FO-NO-MORE-LINES TO TRUE
           MOVE WS-RES-NO TO WS-FOL-RESNO
           MOVE WS-FIRST-SEQ TO WS-FOL-SEQ
           EXEC CICS STARTBR FILE('BIFOL')
                RIDFLD(WS-FOL-KEY)
                GTEQ
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'FILL-PAGE' TO ER-PARAGRAPH
           PERFORM TEST-BROWSE-START
           PERFORM UNTIL WS-BROWSE-DONE
               PERFORM NEXT-FOLIO-LINE
               EVALUATE TRUE
                   WHEN WS-BROWSE-DONE
                       CONTINUE
                   WHEN FO-LINES-SHOWN = WS-PAGE-SIZE
                       SET FO-MORE-LINES TO TRUE
                       SET WS-BROWSE-DONE TO TRUE
                   WHEN OTHER
                       ADD 1 TO FO-LINES-SHOWN
                       PERFORM MOVE-FOLIO-LINE
               END-EVALUATE
           END-PERFORM
           PERFORM END-FOLIO-BROWSE.

       MOVE-FOLIO-LINE.
           MOVE FOL-SEQ TO WS-SEQ-EDIT FO-LAST-SEQ
           MOVE WS-SEQ-EDIT TO FL-SEQ (FO-LINES-SHOWN)
           MOVE FOL-DATE TO WS-DATE-NUMBER
           PERFORM FORMAT-DATE
           MOVE WS-DATE-SHOWN TO FL-DATE (FO-LINES-SHOWN)
           MOVE FOL-CODE TO FL-CODE (FO-LINES-SHOWN)
           MOVE FOL-DESC TO FL-DESC (FO-LINES-SHOWN)
           MOVE FOL-AMOUNT TO WS-LINE-EDIT
           MOVE WS-LINE-EDIT TO FL-AMOUNT (FO-LINES-SHOWN)
           MOVE FOL-TAX TO WS-LINE-EDIT
           MOVE WS-LINE-EDIT TO FL-TAX (FO-LINES-SHOWN).

      *---------------------------------------------------------------*
      * F6 and F10: post one line (BR-22).
      *---------------------------------------------------------------*

      * BI501E, then the code (BI009E, BI502E, BI503E), then the
      * amount (BI009E, BI008E, BI504E); BI511I enters the confirm
      * state with the line kept for F10.
       CHECK-POSTING.
           PERFORM RECEIVE-SCREEN
           PERFORM LOAD-FOLIO
           IF WS-NO-ERROR AND NOT RSV-ST-CHECKED-IN
               MOVE 'BI501E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-PCODE TO TRUE
           END-IF
           IF WS-NO-ERROR
               PERFORM CHECK-CHARGE-CODE
           END-IF
           IF WS-NO-ERROR
               PERFORM CHECK-POSTING-AMOUNT
           END-IF
           IF WS-NO-ERROR
               MOVE CHG-CODE TO FO-P-CODE
               MOVE CHG-TAXRATE TO FO-P-TAXRATE
               IF FO-PTEXT = SPACES
                   MOVE CHG-DESC TO FO-P-DESC
               ELSE
                   MOVE FO-PTEXT TO FO-P-DESC
               END-IF
               IF CHG-KIND-PAYMENT
                   COMPUTE FO-P-AMOUNT = ZERO - ED-AMOUNT
               ELSE
                   MOVE ED-AMOUNT TO FO-P-AMOUNT
               END-IF
               SET FO-PENDING-POST TO TRUE
               SET CA-STATE-CONFIRM TO TRUE
               MOVE 'BI511I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * Only kinds C and P are postable online.
       CHECK-CHARGE-CODE.
           IF FO-PCODE = SPACES
               MOVE 'BI009E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-PCODE TO TRUE
           ELSE
               MOVE FO-PCODE TO CHG-CODE
               PERFORM READ-CHARGE-CODE
               EVALUATE TRUE
                   WHEN WS-RECORD-GONE
                       MOVE 'BI502E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE
                       SET WS-ERROR-PCODE TO TRUE
                   WHEN NOT CHG-KIND-POSTABLE
                       MOVE SPACES TO ED-VALUES
                       MOVE CHG-CODE TO ED-VALUE (1)
                       MOVE 'BI503E' TO ED-MSG-ID
                       PERFORM FORMAT-MESSAGE-VALUES
                       SET WS-ERROR-PCODE TO TRUE
               END-EVALUATE
           END-IF.

      * BR-22: from 0.01 to 9999.99, typed without a sign.
       CHECK-POSTING-AMOUNT.
           MOVE FO-PAMOUNT TO ED-AMOUNT-TEXT
           MOVE SPACE TO ED-SIGN
           SET ED-CHECK-AMOUNT TO TRUE
           PERFORM CALL-EDIT-SERVICES
           EVALUATE TRUE
               WHEN ED-RC-EMPTY
                   MOVE 'BI009E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-PAMOUNT TO TRUE
               WHEN NOT ED-RC-OK
                   MOVE ED-MSG-LINE TO WS-MESSAGE
                   SET WS-ERROR-PAMOUNT TO TRUE
               WHEN ED-AMOUNT < 0.01 OR ED-AMOUNT > 9999.99
                   MOVE 'BI504E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-PAMOUNT TO TRUE
           END-EVALUATE.

      * F10 for a posting: BI004E while the night audit runs, else
      * the line on current data as one unit of work.
       CONFIRM-POSTING.
           IF CTL-AUDIT-RUNNING
               MOVE 'BI004E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           ELSE
               PERFORM APPLY-POSTING
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * BR-28: lock the reservation, recheck BR-22 and the counter,
      * then write the line with the next sequence. The confirm
      * state ends with the outcome, so a hold keeps it for F10.
       APPLY-POSTING.
           MOVE FO-SHOWN-RESNO TO WS-RES-NO
           MOVE CA-CNT-VALUE (WS-SLOT-RSV) TO WS-SEEN-RSV-COUNT
           PERFORM LOCK-RESERVATION
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   PERFORM SHOW-REMOVED
               WHEN NOT RSV-ST-CHECKED-IN
                   PERFORM ROLL-BACK
                   PERFORM END-CONFIRM
                   PERFORM REFRESH-STAY
                   PERFORM SHOW-SAME-PAGE
                   MOVE 'BI501E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RSV-CHANGE-COUNT NOT = WS-SEEN-RSV-COUNT
                   PERFORM SHOW-CHANGED-DATA
               WHEN OTHER
                   PERFORM POST-LINE
           END-EVALUATE.

      * BR-11: the tax at the rate kept from F6. The posting bumps
      * RSV-NEXT-SEQ and the counter of the reservation, so a check-
      * out started meanwhile stops with BI005E.
       POST-LINE.
           MOVE RSV-NEXT-SEQ TO WS-NEXT-SEQ WS-SEQ-EDIT
           MOVE SPACES TO BIFOL-REC
           MOVE FO-P-CODE TO FOL-CODE
           MOVE FO-P-DESC TO FOL-DESC
           MOVE FO-P-AMOUNT TO FOL-AMOUNT
           COMPUTE FOL-TAX ROUNDED =
               FO-P-AMOUNT * FO-P-TAXRATE / 100
           MOVE WS-BUSINESS-DATE TO FOL-DATE
           PERFORM WRITE-FOLIO-LINE
           MOVE WS-NEXT-SEQ TO RSV-NEXT-SEQ
           PERFORM REWRITE-RESERVATION
           INITIALIZE BIVCAUD
           MOVE 'P' TO AU-ACTION
           PERFORM WRITE-AUDIT
           PERFORM COMMIT-UPDATE
           PERFORM END-CONFIRM
           MOVE SPACES TO FO-PCODE FO-PAMOUNT FO-PTEXT
           PERFORM REFRESH-STAY
           PERFORM SHOW-LAST-PAGE
           MOVE WS-BALANCE TO ED-AMOUNT
           PERFORM EDIT-AMOUNT
           MOVE SPACES TO ED-VALUES
           MOVE WS-SEQ-EDIT TO ED-VALUE (1)
           MOVE ED-AMOUNT-TEXT TO ED-VALUE (2)
           MOVE 'BI505I' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE-VALUES.

      *---------------------------------------------------------------*
      * F10: check the guest out (BR-20).
      *---------------------------------------------------------------*

      * BI512E unless checked in; else the nights still to post, the
      * balance due after them (BI506I) and the payment fields open.
       START-CHECK-OUT.
           PERFORM RECEIVE-SCREEN
           PERFORM LOAD-FOLIO
           IF WS-NO-ERROR AND NOT RSV-ST-CHECKED-IN
               MOVE 'BI512E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-RESNO TO TRUE
           END-IF
           IF WS-NO-ERROR
               MOVE RSV-ROOM TO WS-ROOM-NO
               PERFORM READ-ROOM
               IF WS-RECORD-GONE
                   MOVE 'BI010E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
                   SET WS-ERROR-RESNO TO TRUE
               END-IF
           END-IF
           IF WS-NO-ERROR
               MOVE ROM-CHANGE-COUNT TO CA-CNT-VALUE (WS-SLOT-ROM)
               MOVE 'BIROM' TO CA-CNT-FILE (WS-SLOT-ROM)
               MOVE FO-ROOM TO CA-CNT-KEY (WS-SLOT-ROM)
               MOVE 2 TO CA-COUNTER-USED
               SET WS-NIGHTS-PRICE-ONLY TO TRUE
               PERFORM PRICE-REMAINING-NIGHTS
               COMPUTE WS-DUE =
                   WS-BALANCE + WS-NIGHTS-NET + WS-NIGHTS-TAX
               MOVE WS-NIGHTS-ADDED TO FO-C-NIGHTS
               MOVE WS-DUE TO FO-C-DUE
               SET FO-PENDING-CHECK-OUT TO TRUE
               SET CA-STATE-CONFIRM TO TRUE
               MOVE WS-NIGHTS-ADDED TO WS-COUNT-EDIT
               MOVE WS-DUE TO ED-AMOUNT
               PERFORM EDIT-AMOUNT
               MOVE SPACES TO ED-VALUES
               MOVE FUNCTION TRIM (WS-COUNT-EDIT) TO ED-VALUE (1)
               MOVE ED-AMOUNT-TEXT TO ED-VALUE (2)
               MOVE 'BI506I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE-VALUES
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * F10 in the check-out confirm state: BI507E unless the due is
      * zero, then BI008E or BI508E, then BI004E while the night
      * audit runs. A refused payment keeps the confirm state.
       CONFIRM-CHECK-OUT.
           PERFORM RECEIVE-SCREEN
           IF FO-C-DUE NOT = ZERO
              AND FO-PAYMETH NOT = 'CA' AND FO-PAYMETH NOT = 'CC'
               MOVE 'BI507E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
               SET WS-ERROR-PAYMETH TO TRUE
           END-IF
           IF WS-NO-ERROR
               PERFORM CHECK-PAYMENT-AMOUNT
           END-IF
           IF WS-NO-ERROR
               IF CTL-AUDIT-RUNNING
                   MOVE 'BI004E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               ELSE
                   PERFORM APPLY-CHECK-OUT
               END-IF
           END-IF
           SET WS-SEND-DATA TO TRUE
           PERFORM SEND-SCREEN.

      * The amount may start with a minus for a refund; a blank one
      * counts as zero, so it passes only when nothing is due.
       CHECK-PAYMENT-AMOUNT.
           MOVE FO-PAYAMT TO ED-AMOUNT-TEXT
           SET ED-SIGN-ALLOWED TO TRUE
           SET ED-CHECK-AMOUNT TO TRUE
           PERFORM CALL-EDIT-SERVICES
           IF ED-RC-REJECTED
               MOVE ED-MSG-LINE TO WS-MESSAGE
               SET WS-ERROR-PAYAMT TO TRUE
           ELSE
               MOVE ED-AMOUNT TO WS-PAYMENT
               IF WS-PAYMENT NOT = FO-C-DUE
                   MOVE FO-C-DUE TO ED-AMOUNT
                   PERFORM EDIT-AMOUNT
                   MOVE SPACES TO ED-VALUES
                   MOVE ED-AMOUNT-TEXT TO ED-VALUE (1)
                   MOVE 'BI508E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE-VALUES
                   SET WS-ERROR-PAYAMT TO TRUE
               END-IF
           END-IF.

      * BR-28: read the reservation and the room with UPDATE and
      * compare both counters; a posting or a night audit meanwhile
      * shows BI005E with the new balance.
       APPLY-CHECK-OUT.
           MOVE FO-SHOWN-RESNO TO WS-RES-NO
           MOVE CA-CNT-VALUE (WS-SLOT-RSV) TO WS-SEEN-RSV-COUNT
           MOVE CA-CNT-VALUE (WS-SLOT-ROM) TO WS-SEEN-ROM-COUNT
           PERFORM LOCK-RESERVATION
           EVALUATE TRUE
               WHEN WS-RECORD-GONE
                   PERFORM SHOW-REMOVED
               WHEN NOT RSV-ST-CHECKED-IN
                   PERFORM ROLL-BACK
                   PERFORM END-CONFIRM
                   PERFORM REFRESH-STAY
                   PERFORM SHOW-SAME-PAGE
                   MOVE 'BI512E' TO ED-MSG-ID
                   PERFORM FORMAT-MESSAGE
               WHEN RSV-CHANGE-COUNT NOT = WS-SEEN-RSV-COUNT
                   PERFORM SHOW-CHANGED-DATA
               WHEN OTHER
                   MOVE RSV-ROOM TO WS-ROOM-NO
                   PERFORM LOCK-ROOM
                   IF WS-RECORD-GONE
                      OR ROM-CHANGE-COUNT NOT = WS-SEEN-ROM-COUNT
                       PERFORM SHOW-CHANGED-DATA
                   ELSE
                       PERFORM CLOSE-STAY
                   END-IF
           END-EVALUATE.

      * Writes the nights and the payment, then closes the stay and
      * frees the room; all of it commits together (BR-27). The due
      * is computed again under the locks and must match F10 before.
       CLOSE-STAY.
           PERFORM READ-TOTALS
           MOVE RSV-NEXT-SEQ TO WS-NEXT-SEQ
           SET WS-NIGHTS-WRITE TO TRUE
           PERFORM PRICE-REMAINING-NIGHTS
           COMPUTE WS-DUE = WS-BALANCE + WS-NIGHTS-NET + WS-NIGHTS-TAX
           IF WS-DUE NOT = FO-C-DUE
               PERFORM SHOW-CHANGED-DATA
           ELSE
               IF FO-C-DUE NOT = ZERO
                   PERFORM POST-PAYMENT
               END-IF
               PERFORM CLOSE-RESERVATION
               PERFORM FREE-ROOM
               INITIALIZE BIVCAUD
           MOVE 'O' TO AU-ACTION
               PERFORM WRITE-AUDIT
               PERFORM COMMIT-UPDATE
               PERFORM END-CONFIRM
               MOVE SPACES TO FO-PAYMETH FO-PAYAMT
               PERFORM REFRESH-STAY
               PERFORM SHOW-LAST-PAGE
               MOVE WS-ROOM-NO TO WS-ROOM-EDIT
               MOVE SPACES TO ED-VALUES
               MOVE WS-ROOM-EDIT TO ED-VALUE (1)
               MOVE 'BI509I' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE-VALUES
           END-IF.

      * BR-20: the guest pays exactly the balance, so the CASH or CARD
      * line carries the negated due; a refund line is positive.
       POST-PAYMENT.
           IF FO-PAYMETH = 'CA'
               MOVE 'CASH' TO CHG-CODE
           ELSE
               MOVE 'CARD' TO CHG-CODE
           END-IF
           PERFORM READ-CHARGE-CODE
           IF WS-RECORD-GONE
               MOVE 'POST-PAYMENT' TO ER-PARAGRAPH
               MOVE 'READ BICHG' TO ER-COMMAND
               MOVE 'BICHG' TO ER-FILE
               MOVE CHG-CODE TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           MOVE SPACES TO BIFOL-REC
           MOVE CHG-CODE TO FOL-CODE
           MOVE CHG-DESC TO FOL-DESC
           COMPUTE FOL-AMOUNT = ZERO - FO-C-DUE
           COMPUTE FOL-TAX ROUNDED = FOL-AMOUNT * CHG-TAXRATE / 100
           MOVE WS-BUSINESS-DATE TO FOL-DATE
           PERFORM WRITE-FOLIO-LINE.

      * BR-20: end is the earlier of the business date and the
      * departure, but at least the day after arrival. R01 prices
      * every night after RSV-POSTED-THRU and before end; with
      * WS-NIGHTS-WRITE each one is also written as a ROOM line.
       PRICE-REMAINING-NIGHTS.
           MOVE ZERO TO WS-NIGHTS-ADDED WS-NIGHTS-NET WS-NIGHTS-TAX
           COMPUTE WS-BUS-DAY =
               FUNCTION INTEGER-OF-DATE (WS-BUSINESS-DATE)
           COMPUTE WS-ARRIVAL-DAY =
               FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
           COMPUTE WS-DEPART-DAY =
               FUNCTION INTEGER-OF-DATE (RSV-DEPART)
           IF WS-BUS-DAY < WS-DEPART-DAY
               MOVE WS-BUS-DAY TO WS-END-DAY
           ELSE
               MOVE WS-DEPART-DAY TO WS-END-DAY
           END-IF
           IF WS-END-DAY NOT > WS-ARRIVAL-DAY
               COMPUTE WS-END-DAY = WS-ARRIVAL-DAY + 1
           END-IF
           IF RSV-POSTED-THRU = ZERO
               MOVE WS-ARRIVAL-DAY TO WS-START-DAY
           ELSE
               COMPUTE WS-START-DAY =
                   FUNCTION INTEGER-OF-DATE (RSV-POSTED-THRU) + 1
           END-IF
           MOVE RSV-ROOM TO WS-ROOM-EDIT
           PERFORM READ-ROOM-TAXRATE
           PERFORM PRICE-ONE-NIGHT
               VARYING WS-NIGHT-DAY FROM WS-START-DAY BY 1
               UNTIL WS-NIGHT-DAY NOT < WS-END-DAY.

       PRICE-ONE-NIGHT.
           COMPUTE WS-NIGHT-DATE =
               FUNCTION DATE-OF-INTEGER (WS-NIGHT-DAY)
           SET PR-PRICE-NIGHT TO TRUE
           MOVE RSV-RATE TO PR-RATE
           MOVE RSV-DISC TO PR-DISC
           MOVE WS-ROOM-TAXRATE TO PR-TAXRATE
           MOVE WS-NIGHT-DATE TO PR-FROM
           MOVE ZERO TO PR-TO
           CALL WS-PRICER USING BIVCPRIC
           IF NOT PR-RC-OK
               MOVE 'PRICE-ONE-NIGHT' TO ER-PARAGRAPH
               MOVE 'CALL BIVR01' TO ER-COMMAND
               MOVE 'R01 REFUSED A NIGHT OF THE STAY' TO ER-DETAIL
               PERFORM LEAVE-FOR-ERROR-HANDLER
           END-IF
           ADD 1 TO WS-NIGHTS-ADDED
           ADD PR-NET TO WS-NIGHTS-NET
           ADD PR-TAX TO WS-NIGHTS-TAX
           IF WS-NIGHTS-WRITE
      *        BR-19: Room nnn night YYYY-MM-DD.
               MOVE WS-NIGHT-DATE TO WS-DATE-NUMBER
               PERFORM FORMAT-DATE
               MOVE SPACES TO BIFOL-REC
               MOVE WS-NIGHT-DATE TO FOL-DATE
               MOVE 'ROOM' TO FOL-CODE
               STRING 'Room ' DELIMITED BY SIZE
                      WS-ROOM-EDIT DELIMITED BY SIZE
                      ' night ' DELIMITED BY SIZE
                      WS-DATE-SHOWN DELIMITED BY SIZE
                 INTO FOL-DESC
               END-STRING
               MOVE PR-NET TO FOL-AMOUNT
               MOVE PR-TAX TO FOL-TAX
               PERFORM WRITE-FOLIO-LINE
           END-IF.

      * BR-20: status O; an early check-out moves the departure to
      * end; RSV-POSTED-THRU moves to the last night written.
       CLOSE-RESERVATION.
           SET RSV-ST-CHECKED-OUT TO TRUE
           MOVE WS-NEXT-SEQ TO RSV-NEXT-SEQ
           IF WS-END-DAY < WS-DEPART-DAY
               COMPUTE RSV-DEPART =
                   FUNCTION DATE-OF-INTEGER (WS-END-DAY)
           END-IF
           IF WS-NIGHTS-ADDED > ZERO
               COMPUTE RSV-POSTED-THRU =
                   FUNCTION DATE-OF-INTEGER (WS-END-DAY - 1)
           END-IF
           PERFORM REWRITE-RESERVATION.

      * BR-20: the room is vacant and dirty.
       FREE-ROOM.
           MOVE ZERO TO ROM-OCCUPIED-BY
           SET ROM-DIRTY TO TRUE
           MOVE ROM-CHANGE-COUNT TO WS-OLD-COUNT
           PERFORM NEXT-COUNT
           MOVE WS-NEW-COUNT TO ROM-CHANGE-COUNT
           EXEC CICS REWRITE FILE('BIROM')
                FROM(BIROM-REC)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'FREE-ROOM' TO ER-PARAGRAPH
           MOVE 'REWRITE BIROM' TO ER-COMMAND
           MOVE 'BIROM' TO ER-FILE
           MOVE ROM-NUMBER TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP.

      * The reservation read with UPDATE goes back with its counter
      * bumped; the caller has changed its fields.
       REWRITE-RESERVATION.
           MOVE RSV-CHANGE-COUNT TO WS-OLD-COUNT
           PERFORM NEXT-COUNT
           MOVE WS-NEW-COUNT TO RSV-CHANGE-COUNT
           EXEC CICS REWRITE FILE('BIRSV')
                FROM(BIRSV-REC)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'REWRITE-RESERVATION' TO ER-PARAGRAPH
           MOVE 'REWRITE BIRSV' TO ER-COMMAND
           MOVE 'BIRSV' TO ER-FILE
           MOVE RSV-NUMBER TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP.

      *---------------------------------------------------------------*
      * Outcomes shared by both updates, and the unit of work.
      *---------------------------------------------------------------*

      * BI010E: the reservation was removed meanwhile.
       SHOW-REMOVED.
           PERFORM ROLL-BACK
           PERFORM END-CONFIRM
           PERFORM CLEAR-FOLIO
           MOVE 'BI010E' TO ED-MSG-ID
           PERFORM FORMAT-MESSAGE
           SET WS-ERROR-RESNO TO TRUE.

      * BI005E with the current data; the confirm state ends.
       SHOW-CHANGED-DATA.
           PERFORM ROLL-BACK
           PERFORM END-CONFIRM
           PERFORM REFRESH-STAY
           IF WS-NO-ERROR
               PERFORM SHOW-SAME-PAGE
               MOVE 'BI005E' TO ED-MSG-ID
               PERFORM FORMAT-MESSAGE
           END-IF.

      * CHANGE-COUNT wraps from 9999999 to 0.
       NEXT-COUNT.
           IF WS-OLD-COUNT = 9999999
               MOVE ZERO TO WS-NEW-COUNT
           ELSE
               COMPUTE WS-NEW-COUNT = WS-OLD-COUNT + 1
           END-IF.

      * One 80-byte record per committed update, written inside the
      * unit of work so a rollback drops it too. The caller clears it
      * and sets the action letter first: P posting, O check-out.
       WRITE-AUDIT.
           MOVE WS-BUSINESS-DATE TO AU-BUSINESS-DATE
           MOVE EIBTRNID TO AU-TRANSID
           MOVE WS-FUNCTION TO AU-FUNCTION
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

      * BR-27: the lines, the rewrites and the audit record commit
      * together.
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

      * Backs out the lines written so far and releases the locks.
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
      * state and its pending update stay, so F10 works again once
      * BIVJOPEN has run.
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

      * The reservation by key, then its guest for the name.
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
                   PERFORM READ-GUEST
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-RESERVATION' TO ER-PARAGRAPH
                   MOVE 'READ BIRSV' TO ER-COMMAND
                   MOVE 'BIRSV' TO ER-FILE
                   MOVE RSV-NUMBER TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * F10: the reservation keeps its lock until SYNCPOINT, so a
      * posting and a check-out of one stay take turns.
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

      * BR-23 keeps the guest on file while a reservation names it,
      * so a missing one is a failure.
       READ-GUEST.
           MOVE RSV-GUEST TO GST-NUMBER
           EXEC CICS READ FILE('BIGST')
                INTO(BIGST-REC)
                RIDFLD(GST-NUMBER)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'READ-GUEST' TO ER-PARAGRAPH
               MOVE 'READ BIGST' TO ER-COMMAND
               MOVE 'BIGST' TO ER-FILE
               MOVE GST-NUMBER TO ER-RIDFLD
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

      * F10: the room keeps its lock until SYNCPOINT.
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

      * CHG-CODE in; WS-RECORD-GONE when the code does not exist.
       READ-CHARGE-CODE.
           EXEC CICS READ FILE('BICHG')
                INTO(BICHG-REC)
                RIDFLD(CHG-CODE)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-RECORD-FOUND TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-RECORD-GONE TO TRUE
               WHEN OTHER
                   MOVE 'READ-CHARGE-CODE' TO ER-PARAGRAPH
                   MOVE 'READ BICHG' TO ER-COMMAND
                   MOVE 'BICHG' TO ER-FILE
                   MOVE CHG-CODE TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * BR-11 and BR-13: room nights take the tax rate of ROOM in
      * force now.
       READ-ROOM-TAXRATE.
           MOVE 'ROOM' TO CHG-CODE
           PERFORM READ-CHARGE-CODE
           IF WS-RECORD-GONE
               MOVE 'READ-ROOM-TAXRATE' TO ER-PARAGRAPH
               MOVE 'READ BICHG' TO ER-COMMAND
               MOVE 'BICHG' TO ER-FILE
               MOVE CHG-CODE TO ER-RIDFLD
               PERFORM FILE-FAILURE
           END-IF
           MOVE CHG-TAXRATE TO WS-ROOM-TAXRATE.

      * FOL-DATE, FOL-CODE, FOL-DESC, FOL-AMOUNT and FOL-TAX in; the
      * line takes the next sequence of the reservation. Lines are
      * never rewritten, so a duplicate key is a failure.
       WRITE-FOLIO-LINE.
           MOVE WS-RES-NO TO FOL-RESNO
           MOVE WS-NEXT-SEQ TO FOL-SEQ
           MOVE ZERO TO FOL-CHANGE-COUNT
           EXEC CICS WRITE FILE('BIFOL')
                FROM(BIFOL-REC)
                RIDFLD(FOL-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           MOVE 'WRITE-FOLIO-LINE' TO ER-PARAGRAPH
           MOVE 'WRITE BIFOL' TO ER-COMMAND
           MOVE 'BIFOL' TO ER-FILE
           MOVE FOL-KEY TO ER-RIDFLD
           PERFORM CHECK-UPDATE-RESP
           ADD 1 TO WS-NEXT-SEQ.

      * The RESP of STARTBR BIFOL: no line from the key on ends the
      * browse before it starts.
       TEST-BROWSE-START.
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   SET WS-BROWSE-STARTED TO TRUE
                   SET WS-BROWSE-MORE TO TRUE
               WHEN DFHRESP(NOTFND)
                   SET WS-BROWSE-CLOSED TO TRUE
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'STARTBR BIFOL' TO ER-COMMAND
                   MOVE 'BIFOL' TO ER-FILE
                   MOVE WS-FOL-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

      * The next line of the folio of WS-RES-NO; a line of the next
      * reservation, or the end of the file, ends the browse.
       NEXT-FOLIO-LINE.
           EXEC CICS READNEXT FILE('BIFOL')
                INTO(BIFOL-REC)
                RIDFLD(WS-FOL-KEY)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           EVALUATE WS-RESP
               WHEN DFHRESP(NORMAL)
                   IF FOL-RESNO NOT = WS-RES-NO
                       SET WS-BROWSE-DONE TO TRUE
                   END-IF
               WHEN DFHRESP(ENDFILE)
                   SET WS-BROWSE-DONE TO TRUE
               WHEN OTHER
                   MOVE 'NEXT-FOLIO-LINE' TO ER-PARAGRAPH
                   MOVE 'READNEXT BIFOL' TO ER-COMMAND
                   MOVE 'BIFOL' TO ER-FILE
                   MOVE WS-FOL-KEY TO ER-RIDFLD
                   PERFORM FILE-FAILURE
           END-EVALUATE.

       END-FOLIO-BROWSE.
           IF WS-BROWSE-STARTED
               EXEC CICS ENDBR FILE('BIFOL')
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
               IF WS-RESP NOT = DFHRESP(NORMAL)
                   MOVE 'END-FOLIO-BROWSE' TO ER-PARAGRAPH
                   MOVE 'ENDBR BIFOL' TO ER-COMMAND
                   MOVE 'BIFOL' TO ER-FILE
                   PERFORM FILE-FAILURE
               END-IF
               SET WS-BROWSE-CLOSED TO TRUE
           END-IF.

      *---------------------------------------------------------------*
      * TS queue BIVQ plus EIBTRMID: one item per page visited.
      *---------------------------------------------------------------*

      * Item CA-PAGE-NO; found only when it belongs to this folio.
       READ-PAGE-ITEM.
           MOVE CA-PAGE-NO TO WS-TS-ITEM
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
                   IF TS-OWNER = WS-FUNCTION
                      AND TS-RES-NO = WS-RES-NO
                       SET WS-QUEUE-FOUND TO TRUE
                   ELSE
                       SET WS-QUEUE-MISSING TO TRUE
                   END-IF
               WHEN DFHRESP(QIDERR)
               WHEN DFHRESP(ITEMERR)
                   SET WS-QUEUE-MISSING TO TRUE
               WHEN OTHER
                   MOVE 'READ-PAGE-ITEM' TO ER-PARAGRAPH
                   MOVE 'READQ TS BIVQ' TO ER-COMMAND
                   PERFORM CICS-FAILURE
           END-EVALUATE.

      * Rewrites item CA-PAGE-NO, or adds it as the next item; pages
      * are visited in order, so the next item has that number.
       WRITE-PAGE-ITEM.
           MOVE CA-PAGE-NO TO WS-TS-ITEM
           MOVE WS-FUNCTION TO TS-OWNER
           MOVE WS-RES-NO TO TS-RES-NO
           MOVE WS-FIRST-SEQ TO TS-FIRST-SEQ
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
                    ITEM(WS-TS-ITEM)
                    MAIN
                    RESP(WS-RESP)
                    RESP2(WS-RESP2)
               END-EXEC
           END-IF
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'WRITE-PAGE-ITEM' TO ER-PARAGRAPH
               MOVE 'WRITEQ TS BIVQ' TO ER-COMMAND
               PERFORM CICS-FAILURE
           END-IF.

      * A missing queue is fine: no folio was paged.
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

      * ED-AMOUNT in, its message form out in ED-AMOUNT-TEXT.
       EDIT-AMOUNT.
           SET ED-EDIT-AMOUNT TO TRUE
           PERFORM CALL-EDIT-SERVICES.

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
