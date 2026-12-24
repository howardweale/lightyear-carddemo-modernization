       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVB04.
      *****************************************************************
      * BIVB04: Big Iron Inn batch job BJ04 guest invoice print,
      * variant V.
      *
      * Prints the invoice of every checked-out stay not yet invoiced,
      * in reservation order. BIRSV is opened I-O and read in primary
      * key order. Per invoice the program reads the guest, starts
      * BIFOL at the generic key of the reservation number, prints
      * every folio line with the charge kind read from BICHG, prints
      * the totals of BR-12, then sets RSV-INVOICED to Y and rewrites
      * the reservation. Plain VSAM batch has no rollback, so the
      * REWRITE is the commit of the invoice: an invoice printed but
      * not yet rewritten when the job fails prints again on the next
      * run, and a rewritten one never does.
      * The invoice number is the reservation number and the invoice
      * date the business date. An invoice starts on a new page; more
      * than 30 folio lines continue on a new page with the headings
      * repeated.
      * Parameter: REPRINT=nnnnnnn prints that one checked-out
      * reservation and changes nothing; BIRSV is then opened INPUT.
      * Return codes: 0 printed, 4 nothing to print, 8 REPRINT of a
      * stay not checked out (BI911E), 12 parameter or environment
      * error, 16 unexpected file status, with its details on SYSOUT.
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
           SELECT INVOICE-FILE ASSIGN TO INVPRT
               ORGANIZATION IS SEQUENTIAL
               FILE STATUS IS WS-INV-STATUS.
           SELECT BICTL-FILE ASSIGN TO BICTL
               ORGANIZATION IS INDEXED
               ACCESS MODE IS RANDOM
               RECORD KEY IS CTL-KEY
               FILE STATUS IS WS-VSAM-STATUS.
           SELECT BIGST-FILE ASSIGN TO BIGST
               ORGANIZATION IS INDEXED
               ACCESS MODE IS RANDOM
               RECORD KEY IS GST-NUMBER
               FILE STATUS IS WS-VSAM-STATUS.
      * Dynamic access: READ NEXT walks the reservations in key order,
      * and a REPRINT reads its one reservation by key.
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
      * 80 print positions; the WRITE ... ADVANCING statements add the
      * carriage control byte, so the data set has LRECL 81.
       FD  INVOICE-FILE RECORDING MODE F.
       01  INVOICE-RECORD              PIC X(80).
       FD  BICTL-FILE.
       COPY BIVCCTL.
       FD  BIGST-FILE.
       COPY BIVCGST.
       FD  BIRSV-FILE.
       COPY BIVCRSV.
       FD  BIFOL-FILE.
       COPY BIVCFOL.
       FD  BICHG-FILE.
       COPY BIVCCHG.
       WORKING-STORAGE SECTION.
       01  WS-STATUS-CODES.
           05  WS-PARM-STATUS          PIC XX.
           05  WS-LOG-STATUS           PIC XX.
           05  WS-INV-STATUS           PIC XX.
       01  WS-FLAGS.
           05  WS-STOP-FLAG            PIC X         VALUE 'N'.
               88  WS-STOPPED                  VALUE 'Y'.
           05  WS-RECORD-FLAG          PIC X.
               88  WS-RECORD-FOUND             VALUE 'Y'.
               88  WS-NO-MORE-RECORDS          VALUE 'N'.
           05  WS-REPRINT-FLAG         PIC X         VALUE 'N'.
               88  WS-REPRINT-GIVEN            VALUE 'Y'.
           05  WS-OPEN-FLAG            PIC X         VALUE 'N'.
               88  WS-CLUSTERS-OPEN            VALUE 'Y'.
           05  WS-PRINTABLE-FLAG       PIC X.
               88  WS-PRINTABLE                VALUE 'Y'.
           05  WS-KIND-FLAG            PIC X.
               88  WS-KIND-FOUND               VALUE 'Y'.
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
           05  WS-VALUE-DIGITS         PIC X(7)      JUSTIFIED RIGHT.
           05  WS-VALUE-NUMBER REDEFINES WS-VALUE-DIGITS
                                       PIC 9(7).
           05  WS-VALUE-OK-FLAG        PIC X.
               88  WS-VALUE-OK                 VALUE 'Y'.
       01  WS-REPRINT-NO               PIC 9(7)      VALUE ZERO.
      * The business date, the stay and the number of nights.
       01  WS-DATES.
           05  WS-BUS-ISO              PIC X(10).
           05  WS-ARRIVAL-ISO          PIC X(10).
           05  WS-DEPART-ISO           PIC X(10).
           05  WS-NIGHTS               PIC 9(3).
       01  WS-COUNTS.
           05  WS-INVOICES             PIC 9(7)      VALUE ZERO.
           05  WS-PAGE-NO              PIC 9(3).
           05  WS-PAGE-LINES           PIC 9(3).
           05  WS-LINES-PER-PAGE       PIC 9(3)      VALUE 30.
      * The folio totals of BR-12.
       01  WS-INVOICE-TOTALS.
           05  WS-CHARGES              PIC S9(9)V99  COMP-3.
           05  WS-TAX                  PIC S9(9)V99  COMP-3.
           05  WS-PAYMENTS             PIC S9(9)V99  COMP-3.
           05  WS-BALANCE              PIC S9(9)V99  COMP-3.
       01  WS-EDIT-WORK.
           05  WS-NUMBER-EDITED        PIC Z(6)9.
           05  WS-LEADING              PIC 9(3).
           05  WS-NUMBER-TEXT          PIC X(20).
           05  WS-RESNO-TEXT           PIC 9(7).
           05  WS-ROOM-TEXT            PIC 9(3).
           05  WS-GUEST-TEXT           PIC 9(6).
           05  WS-LINE-PTR             PIC 9(3).
       01  WS-PRINT-LINE               PIC X(80).
      * Invoice lines of the BJ04 layout.
       01  RL-TITLE.
           05  FILLER                  PIC X(64)     VALUE
               'BIG IRON INN'.
           05  FILLER                  PIC X(9)      VALUE
               'INVOICE  '.
           05  RL-T-INVOICE            PIC 9(7).
       01  RL-ADDRESS.
           05  FILLER                  PIC X(61)     VALUE
               '1 Mainframe Way, Port Iron'.
           05  FILLER                  PIC X(9)      VALUE
               'Date     '.
           05  RL-A-DATE               PIC X(10).
       01  RL-PAGE.
           05  FILLER                  PIC X(61)     VALUE SPACES.
           05  FILLER                  PIC X(4)      VALUE 'Page'.
           05  RL-P-PAGE               PIC Z(14)9.
       01  RL-COLUMNS.
           05  FILLER                  PIC X(58)     VALUE
               'Seq  Date       Code  Description'.
           05  FILLER                  PIC X(22)     VALUE
               'Amount         Tax'.
       01  RL-LINE.
           05  RL-L-SEQ                PIC 9(3).
           05  FILLER                  PIC X(2).
           05  RL-L-DATE               PIC X(10).
           05  FILLER                  PIC X.
           05  RL-L-CODE               PIC X(4).
           05  FILLER                  PIC X(2).
           05  RL-L-DESC               PIC X(30).
           05  RL-L-AMOUNT             PIC -(8)9.99.
           05  RL-L-TAX                PIC -(8)9.99.
           05  FILLER                  PIC X(4).
       01  RL-SUM.
           05  FILLER                  PIC X(41)     VALUE SPACES.
           05  RL-S-LABEL              PIC X(9).
           05  RL-S-AMOUNT             PIC -(10)9.99.
           05  FILLER                  PIC X(16)     VALUE SPACES.
       01  WS-FILE-DETAIL.
           05  FILLER                  PIC X(12)  VALUE 'FILE STATUS '.
           05  WS-VSAM-STATUS          PIC XX.
           05  FILLER                  PIC X(4)      VALUE ' AT '.
           05  WS-VSAM-WHERE           PIC X(30).
       COPY BIVCEDIT.
       PROCEDURE DIVISION.
       MAIN-LINE.
           OPEN OUTPUT LOG-FILE
           IF WS-LOG-STATUS NOT = '00'
               DISPLAY 'BIVB04 CANNOT OPEN JOBLOG, STATUS '
                   WS-LOG-STATUS
               MOVE 12 TO RETURN-CODE
               STOP RUN
           END-IF
           PERFORM CHECK-PARAMETER
           IF NOT WS-STOPPED
               PERFORM READ-CONTROL
           END-IF
           IF NOT WS-STOPPED
               PERFORM OPEN-CLUSTERS
           END-IF
           IF NOT WS-STOPPED
               OPEN OUTPUT INVOICE-FILE
               IF WS-INV-STATUS NOT = '00'
                   DISPLAY 'BIVB04 CANNOT OPEN INVPRT, STATUS '
                       WS-INV-STATUS
                   MOVE 12 TO WS-RC
                   SET WS-STOPPED TO TRUE
               END-IF
           END-IF
           IF NOT WS-STOPPED
               IF WS-REPRINT-GIVEN
                   PERFORM REPRINT-ONE-INVOICE
               ELSE
                   PERFORM PRINT-NEW-INVOICES
               END-IF
               CLOSE INVOICE-FILE
           END-IF
           IF WS-CLUSTERS-OPEN
               CLOSE BIGST-FILE BIRSV-FILE BIFOL-FILE BICHG-FILE
           END-IF
           IF NOT WS-STOPPED
               MOVE 'BI910I' TO ED-MSG-ID
               MOVE SPACES TO ED-VALUES
               MOVE WS-INVOICES TO WS-NUMBER-EDITED
               PERFORM EDIT-NUMBER
               MOVE WS-NUMBER-TEXT TO ED-VALUE (1)
               PERFORM WRITE-MESSAGE
               IF WS-INVOICES = ZERO
                   MOVE 4 TO WS-RC
               END-IF
           END-IF
           CLOSE LOG-FILE
           MOVE WS-RC TO RETURN-CODE
           STOP RUN.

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

      * REPRINT at most once, with a reservation number of one to
      * seven digits above zero. An item needs exactly one equal sign.
       CHECK-PARAMETER-ITEM.
           MOVE SPACES TO WS-KEYWORD WS-KEY-VALUE
           MOVE ZERO TO WS-EQUALS
           INSPECT WS-ITEM TALLYING WS-EQUALS FOR ALL '='
           UNSTRING WS-ITEM DELIMITED BY '='
               INTO WS-KEYWORD WS-KEY-VALUE
           END-UNSTRING
           PERFORM CHECK-NUMBER-VALUE
           IF WS-EQUALS NOT = 1
               MOVE 'N' TO WS-VALUE-OK-FLAG
           END-IF
           EVALUATE WS-KEYWORD
               WHEN 'REPRINT'
                   IF WS-VALUE-OK AND NOT WS-REPRINT-GIVEN
                       MOVE WS-VALUE-NUMBER TO WS-REPRINT-NO
                       SET WS-REPRINT-GIVEN TO TRUE
                   ELSE
                       PERFORM REJECT-PARAMETER-ITEM
                   END-IF
               WHEN OTHER
                   PERFORM REJECT-PARAMETER-ITEM
           END-EVALUATE.

       CHECK-NUMBER-VALUE.
           MOVE 'N' TO WS-VALUE-OK-FLAG
           MOVE ZERO TO WS-VALUE-LEN
           IF WS-KEY-VALUE NOT = SPACES
               COMPUTE WS-VALUE-LEN = FUNCTION LENGTH
                   (FUNCTION TRIM (WS-KEY-VALUE TRAILING))
           END-IF
           IF WS-VALUE-LEN > 0 AND WS-VALUE-LEN < 8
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
                       MOVE CTL-BUS-DATE TO ED-DATE
                       PERFORM DATE-TO-ISO
                       MOVE ED-DATE-TEXT TO WS-BUS-ISO
               END-EVALUATE
               CLOSE BICTL-FILE
           END-IF.

       STORE-NOT-READY.
           DISPLAY 'BIVB04 THE STORE LACKS ' WS-VSAM-WHERE
           MOVE 12 TO WS-RC
           SET WS-STOPPED TO TRUE.

      * A REPRINT changes nothing, so it opens the reservations INPUT.
       OPEN-CLUSTERS.
           IF WS-REPRINT-GIVEN
               MOVE 'OPEN INPUT BIRSV' TO WS-VSAM-WHERE
               OPEN INPUT BIRSV-FILE
           ELSE
               MOVE 'OPEN I-O BIRSV' TO WS-VSAM-WHERE
               OPEN I-O BIRSV-FILE
           END-IF
           PERFORM CHECK-CLUSTER-OPEN
           IF NOT WS-STOPPED
               MOVE 'OPEN INPUT BIGST BIFOL BICHG' TO WS-VSAM-WHERE
               OPEN INPUT BIGST-FILE
               IF WS-VSAM-STATUS = '00'
                   OPEN INPUT BIFOL-FILE
               END-IF
               IF WS-VSAM-STATUS = '00'
                   OPEN INPUT BICHG-FILE
               END-IF
               IF WS-VSAM-STATUS = '00'
                   SET WS-CLUSTERS-OPEN TO TRUE
               ELSE
                   PERFORM CHECK-CLUSTER-OPEN
               END-IF
           END-IF.

      * The one reservation of REPRINT; a missing one, or one in
      * another status than O, is reported with BI911E.
       REPRINT-ONE-INVOICE.
           MOVE 'N' TO WS-PRINTABLE-FLAG
           MOVE WS-REPRINT-NO TO RSV-NUMBER
           MOVE 'READ BIRSV' TO WS-VSAM-WHERE
           READ BIRSV-FILE
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   IF RSV-ST-CHECKED-OUT
                       SET WS-PRINTABLE TO TRUE
                   END-IF
               WHEN '23'
                   CONTINUE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE
           IF NOT WS-STOPPED
               IF WS-PRINTABLE
                   PERFORM PRINT-INVOICE
                   IF NOT WS-STOPPED
                       ADD 1 TO WS-INVOICES
                   END-IF
               ELSE
                   MOVE 'BI911E' TO ED-MSG-ID
                   MOVE SPACES TO ED-VALUES
                   MOVE WS-REPRINT-NO TO WS-RESNO-TEXT
                   MOVE WS-RESNO-TEXT TO ED-VALUE (1)
                   PERFORM WRITE-MESSAGE
                   MOVE 8 TO WS-RC
                   SET WS-STOPPED TO TRUE
               END-IF
           END-IF.

      * Every reservation in key order; the checked-out ones not yet
      * invoiced are printed, flagged and rewritten one by one.
       PRINT-NEW-INVOICES.
           PERFORM READ-NEXT-RESERVATION
           PERFORM UNTIL WS-NO-MORE-RECORDS OR WS-STOPPED
               IF RSV-ST-CHECKED-OUT AND RSV-INV-NO
                   PERFORM PRINT-NEW-INVOICE
               END-IF
               PERFORM READ-NEXT-RESERVATION
           END-PERFORM.

       READ-NEXT-RESERVATION.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIRSV' TO WS-VSAM-WHERE
               READ BIRSV-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * Batch updates do not check change counters, but every update
      * still counts one, wrapping after 9999999.
       PRINT-NEW-INVOICE.
           PERFORM PRINT-INVOICE
           IF NOT WS-STOPPED
               SET RSV-INV-YES TO TRUE
               IF RSV-CHANGE-COUNT = 9999999
                   MOVE ZERO TO RSV-CHANGE-COUNT
               ELSE
                   ADD 1 TO RSV-CHANGE-COUNT
               END-IF
               MOVE 'REWRITE BIRSV' TO WS-VSAM-WHERE
               REWRITE BIRSV-REC
               IF WS-VSAM-STATUS = '00'
                   ADD 1 TO WS-INVOICES
               ELSE
                   PERFORM VSAM-FAILED
               END-IF
           END-IF.

      * One invoice: headings, address, stay, folio lines and totals.
       PRINT-INVOICE.
           MOVE ZERO TO WS-PAGE-NO WS-CHARGES WS-TAX WS-PAYMENTS
           PERFORM READ-GUEST
           IF NOT WS-STOPPED
               PERFORM PRINT-PAGE-HEADINGS
               PERFORM PRINT-GUEST-ADDRESS
               PERFORM PRINT-BLANK-LINE
               PERFORM PRINT-STAY-LINE
               PERFORM PRINT-BLANK-LINE
               WRITE INVOICE-RECORD FROM RL-COLUMNS
                   AFTER ADVANCING 1 LINE
               MOVE ZERO TO WS-PAGE-LINES
               PERFORM PRINT-FOLIO-LINES
           END-IF
           IF NOT WS-STOPPED
               PERFORM PRINT-TOTALS
           END-IF.

       READ-GUEST.
           MOVE RSV-GUEST TO GST-NUMBER
           MOVE 'READ BIGST' TO WS-VSAM-WHERE
           READ BIGST-FILE
           IF WS-VSAM-STATUS NOT = '00'
               PERFORM VSAM-FAILED
           END-IF.

      * The folio lines of the reservation, from a START at the
      * generic key FOL-RESNO up to the first line of another one.
       PRINT-FOLIO-LINES.
           MOVE RSV-NUMBER TO FOL-RESNO
           MOVE 'START BIFOL' TO WS-VSAM-WHERE
           START BIFOL-FILE KEY IS = FOL-RESNO
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   PERFORM READ-NEXT-FOLIO-LINE
               WHEN '23'
                   SET WS-NO-MORE-RECORDS TO TRUE
               WHEN OTHER
                   SET WS-NO-MORE-RECORDS TO TRUE
                   PERFORM VSAM-FAILED
           END-EVALUATE
           PERFORM UNTIL WS-NO-MORE-RECORDS
                      OR FOL-RESNO NOT = RSV-NUMBER
               PERFORM READ-CHARGE-KIND
               IF WS-KIND-FOUND
                   PERFORM PRINT-FOLIO-LINE
               END-IF
               PERFORM READ-NEXT-FOLIO-LINE
           END-PERFORM.

       READ-NEXT-FOLIO-LINE.
           SET WS-NO-MORE-RECORDS TO TRUE
           IF NOT WS-STOPPED
               MOVE 'READ NEXT BIFOL' TO WS-VSAM-WHERE
               READ BIFOL-FILE NEXT RECORD
               PERFORM CHECK-READ
           END-IF.

      * The kind of the line's charge code decides its total; a line
      * whose code is unknown has no kind and is left out, as in every
      * variant.
       READ-CHARGE-KIND.
           MOVE 'N' TO WS-KIND-FLAG
           MOVE FOL-CODE TO CHG-CODE
           MOVE 'READ BICHG' TO WS-VSAM-WHERE
           READ BICHG-FILE
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   SET WS-KIND-FOUND TO TRUE
               WHEN '23'
                   CONTINUE
               WHEN OTHER
                   PERFORM VSAM-FAILED
           END-EVALUATE.

       PRINT-PAGE-HEADINGS.
           ADD 1 TO WS-PAGE-NO
           MOVE RSV-NUMBER TO RL-T-INVOICE
           MOVE WS-BUS-ISO TO RL-A-DATE
           MOVE WS-PAGE-NO TO RL-P-PAGE
           WRITE INVOICE-RECORD FROM RL-TITLE AFTER ADVANCING PAGE
           WRITE INVOICE-RECORD FROM RL-ADDRESS AFTER ADVANCING 1 LINE
           WRITE INVOICE-RECORD FROM RL-PAGE AFTER ADVANCING 1 LINE.

      * GST-FIRST, a space and GST-LAST, then the address lines that
      * are not blank.
       PRINT-GUEST-ADDRESS.
           MOVE SPACES TO WS-PRINT-LINE
           STRING FUNCTION TRIM (GST-FIRST TRAILING) ' '
                  FUNCTION TRIM (GST-LAST TRAILING)
               DELIMITED BY SIZE INTO WS-PRINT-LINE
           END-STRING
           PERFORM PRINT-TEXT-LINE
           IF GST-ADDR1 NOT = SPACES
               MOVE GST-ADDR1 TO WS-PRINT-LINE
               PERFORM PRINT-TEXT-LINE
           END-IF
           IF GST-ADDR2 NOT = SPACES
               MOVE GST-ADDR2 TO WS-PRINT-LINE
               PERFORM PRINT-TEXT-LINE
           END-IF
           EVALUATE TRUE
               WHEN GST-POSTAL = SPACES AND GST-CITY = SPACES
                   CONTINUE
               WHEN GST-POSTAL = SPACES
                   MOVE GST-CITY TO WS-PRINT-LINE
                   PERFORM PRINT-TEXT-LINE
               WHEN OTHER
                   MOVE SPACES TO WS-PRINT-LINE
                   STRING FUNCTION TRIM (GST-POSTAL TRAILING) ' '
                          GST-CITY
                       DELIMITED BY SIZE INTO WS-PRINT-LINE
                   END-STRING
                   PERFORM PRINT-TEXT-LINE
           END-EVALUATE
           IF GST-COUNTRY NOT = SPACES
               MOVE SPACES TO WS-PRINT-LINE
               STRING 'Country ' GST-COUNTRY
                   DELIMITED BY SIZE INTO WS-PRINT-LINE
               END-STRING
               PERFORM PRINT-TEXT-LINE
           END-IF.

      * Stay A to D, n nights (BR-02), room and guest.
       PRINT-STAY-LINE.
           MOVE RSV-ARRIVAL TO ED-DATE
           PERFORM DATE-TO-ISO
           MOVE ED-DATE-TEXT TO WS-ARRIVAL-ISO
           MOVE RSV-DEPART TO ED-DATE
           PERFORM DATE-TO-ISO
           MOVE ED-DATE-TEXT TO WS-DEPART-ISO
           MOVE ZERO TO WS-NIGHTS
           IF RSV-DEPART > RSV-ARRIVAL
               COMPUTE WS-NIGHTS =
                   FUNCTION INTEGER-OF-DATE (RSV-DEPART)
                 - FUNCTION INTEGER-OF-DATE (RSV-ARRIVAL)
           END-IF
           MOVE WS-NIGHTS TO WS-NUMBER-EDITED
           PERFORM EDIT-NUMBER
           MOVE RSV-ROOM TO WS-ROOM-TEXT
           MOVE RSV-GUEST TO WS-GUEST-TEXT
           MOVE SPACES TO WS-PRINT-LINE
           MOVE 1 TO WS-LINE-PTR
           STRING 'Stay ' WS-ARRIVAL-ISO ' to ' WS-DEPART-ISO ', '
                  FUNCTION TRIM (WS-NUMBER-TEXT TRAILING)
               DELIMITED BY SIZE INTO WS-PRINT-LINE
               WITH POINTER WS-LINE-PTR
           END-STRING
           IF WS-NIGHTS = 1
               STRING ' night, room ' DELIMITED BY SIZE
                   INTO WS-PRINT-LINE WITH POINTER WS-LINE-PTR
               END-STRING
           ELSE
               STRING ' nights, room ' DELIMITED BY SIZE
                   INTO WS-PRINT-LINE WITH POINTER WS-LINE-PTR
               END-STRING
           END-IF
           STRING WS-ROOM-TEXT ', guest ' WS-GUEST-TEXT
               DELIMITED BY SIZE INTO WS-PRINT-LINE
               WITH POINTER WS-LINE-PTR
           END-STRING
           PERFORM PRINT-TEXT-LINE.

      * One folio line; after 30 lines the invoice continues on a new
      * page with the headings repeated. The line adds to the totals
      * of BR-12 by the kind of its charge code.
       PRINT-FOLIO-LINE.
           IF WS-PAGE-LINES NOT < WS-LINES-PER-PAGE
               PERFORM PRINT-PAGE-HEADINGS
               PERFORM PRINT-BLANK-LINE
               WRITE INVOICE-RECORD FROM RL-COLUMNS
                   AFTER ADVANCING 1 LINE
               MOVE ZERO TO WS-PAGE-LINES
           END-IF
           MOVE SPACES TO RL-LINE
           MOVE FOL-SEQ TO RL-L-SEQ
           IF FOL-DATE NOT = ZERO
               MOVE FOL-DATE TO ED-DATE
               PERFORM DATE-TO-ISO
               MOVE ED-DATE-TEXT TO RL-L-DATE
           END-IF
           MOVE FOL-CODE TO RL-L-CODE
           MOVE FOL-DESC TO RL-L-DESC
           MOVE FOL-AMOUNT TO RL-L-AMOUNT
           MOVE FOL-TAX TO RL-L-TAX
           WRITE INVOICE-RECORD FROM RL-LINE AFTER ADVANCING 1 LINE
           ADD 1 TO WS-PAGE-LINES
           EVALUATE TRUE
               WHEN CHG-KIND-CHARGE
               WHEN CHG-KIND-SYSTEM
                   ADD FOL-AMOUNT TO WS-CHARGES
               WHEN CHG-KIND-PAYMENT
               WHEN CHG-KIND-CREDIT
                   ADD FOL-AMOUNT TO WS-PAYMENTS
           END-EVALUATE
           ADD FOL-TAX TO WS-TAX.

       PRINT-TOTALS.
           COMPUTE WS-BALANCE = WS-CHARGES + WS-TAX + WS-PAYMENTS
           PERFORM PRINT-BLANK-LINE
           MOVE 'Charges' TO RL-S-LABEL
           MOVE WS-CHARGES TO RL-S-AMOUNT
           WRITE INVOICE-RECORD FROM RL-SUM AFTER ADVANCING 1 LINE
           MOVE 'Tax' TO RL-S-LABEL
           MOVE WS-TAX TO RL-S-AMOUNT
           WRITE INVOICE-RECORD FROM RL-SUM AFTER ADVANCING 1 LINE
           MOVE 'Payments' TO RL-S-LABEL
           MOVE WS-PAYMENTS TO RL-S-AMOUNT
           WRITE INVOICE-RECORD FROM RL-SUM AFTER ADVANCING 1 LINE
           MOVE 'Balance' TO RL-S-LABEL
           MOVE WS-BALANCE TO RL-S-AMOUNT
           WRITE INVOICE-RECORD FROM RL-SUM AFTER ADVANCING 1 LINE
           PERFORM PRINT-BLANK-LINE
           MOVE 'Thank you for staying at Big Iron Inn.'
               TO WS-PRINT-LINE
           PERFORM PRINT-TEXT-LINE.

       PRINT-TEXT-LINE.
           WRITE INVOICE-RECORD FROM WS-PRINT-LINE
               AFTER ADVANCING 1 LINE.

       PRINT-BLANK-LINE.
           MOVE SPACES TO WS-PRINT-LINE
           PERFORM PRINT-TEXT-LINE.

      * A count without leading spaces or zeros.
       EDIT-NUMBER.
           MOVE ZERO TO WS-LEADING
           INSPECT WS-NUMBER-EDITED TALLYING WS-LEADING
               FOR LEADING SPACE
           MOVE WS-NUMBER-EDITED (WS-LEADING + 1:) TO WS-NUMBER-TEXT.

      * ED-DATE as YYYY-MM-DD in ED-DATE-TEXT.
       DATE-TO-ISO.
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
               DISPLAY 'BIVB04 ' WS-FILE-DETAIL
               MOVE 12 TO WS-RC
               SET WS-STOPPED TO TRUE
           END-IF.

      * Status 00 delivers a record and 10 ends the cluster; any other
      * status stops the job.
       CHECK-READ.
           EVALUATE WS-VSAM-STATUS
               WHEN '00'
                   SET WS-RECORD-FOUND TO TRUE
               WHEN '10'
                   SET WS-NO-MORE-RECORDS TO TRUE
               WHEN OTHER
                   SET WS-NO-MORE-RECORDS TO TRUE
                   PERFORM VSAM-FAILED
           END-EVALUATE.

      * An unexpected file status stops the job with return code 16;
      * the details go to SYSOUT, since the job log holds messages
      * only. Invoices already rewritten keep their flag.
       VSAM-FAILED.
           DISPLAY 'BIVB04 ' WS-FILE-DETAIL
           MOVE 16 TO WS-RC
           SET WS-STOPPED TO TRUE.
