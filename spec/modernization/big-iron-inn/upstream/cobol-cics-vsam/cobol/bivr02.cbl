       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVR02.
      *****************************************************************
      * BIVR02: Big Iron Inn edit services routine R02, variant V.
      *
      * Checks and edits what users type and what screens show, so
      * every online and batch program treats dates, amounts and
      * messages alike. The request codes and fields are in BIVCEDIT.
      * - Dates: a screen date is YYYY-MM-DD and must be a valid
      *   Gregorian calendar date; a stored date is CCYYMMDD, zero
      *   meaning no date.
      * - Amounts: up to 7 integer digits, an optional point and up
      *   to 2 decimals, surrounded by optional spaces; a sign only
      *   when the caller allows one; never a comma.
      * - Displayed amounts have no leading spaces or zeros, two
      *   decimals and a leading minus when negative.
      * - Messages come from the table BIVCMSGS; each {{name}} in a
      *   text takes the next caller value.
      * ED-RC 0 means done, 4 an empty input (BI009E), 8 a rejected
      * input (BI006E or BI008E), an unknown message or an unknown
      * request. The routine uses no CICS or VSAM statements.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-MESSAGE-IDS.
           05  WS-MSG-BAD-DATE         PIC X(6)      VALUE 'BI006E'.
           05  WS-MSG-BAD-AMOUNT       PIC X(6)      VALUE 'BI008E'.
           05  WS-MSG-EMPTY            PIC X(6)      VALUE 'BI009E'.
       01  WS-SCREEN-DATE.
           05  WS-SD-YEAR              PIC X(4).
           05  WS-SD-DASH-1            PIC X.
           05  WS-SD-MONTH             PIC X(2).
           05  WS-SD-DASH-2            PIC X.
           05  WS-SD-DAY               PIC X(2).
       01  WS-DATE-DIGITS              PIC X(8).
       01  WS-DATE-NUMBER              PIC 9(8).
       01  WS-STORED-DATE.
           05  WS-ST-YEAR              PIC 9(4).
           05  WS-ST-MONTH             PIC 9(2).
           05  WS-ST-DAY               PIC 9(2).
       01  WS-AMOUNT-SCAN.
           05  WS-LEADING              PIC 9(3)      COMP.
           05  WS-TRAILING             PIC 9(3)      COMP.
           05  WS-SCAN-POS             PIC 9(3)      COMP.
           05  WS-SCAN-END             PIC 9(3)      COMP.
           05  WS-WHOLE-DIGITS         PIC 9(3)      COMP.
           05  WS-CENT-DIGITS          PIC 9(3)      COMP.
           05  WS-POINTS               PIC 9(3)      COMP.
           05  WS-SCAN-CHAR            PIC X.
               88  WS-SCAN-DIGIT               VALUES '0' THRU '9'.
               88  WS-SCAN-POINT               VALUE '.'.
               88  WS-SCAN-SIGN                VALUES '+' '-'.
           05  WS-AMOUNT-FLAG          PIC X.
               88  WS-AMOUNT-GOOD              VALUE 'G'.
               88  WS-AMOUNT-BAD               VALUE 'B'.
       01  WS-AMOUNT-EDITED            PIC -(7)9.99.
       01  WS-MESSAGE-WORK.
           05  WS-MSG-ID               PIC X(6).
           05  WS-MSG-TEXT             PIC X(84).
           05  WS-MSG-FLAG             PIC X.
               88  WS-MSG-FOUND                VALUE 'Y'.
               88  WS-MSG-MISSING              VALUE 'N'.
           05  WS-TEXT-LEN             PIC 9(3)      COMP.
           05  WS-TEXT-PTR             PIC 9(3)      COMP.
           05  WS-LINE-PTR             PIC 9(3)      COMP.
           05  WS-PIECE                PIC X(84).
           05  WS-PIECE-LEN            PIC 9(3)      COMP.
           05  WS-PIECE-END            PIC X(2).
           05  WS-NAME                 PIC X(84).
           05  WS-VALUE-NO             PIC 9(3)      COMP.
           05  WS-VALUE-LEN            PIC 9(3)      COMP.
       01  WS-VALUE-COUNT              PIC 9(3)      COMP VALUE 4.
       COPY BIVCMSGS.
       LINKAGE SECTION.
       COPY BIVCEDIT.
       PROCEDURE DIVISION USING BIVCEDIT.
       EDIT-REQUEST.
           MOVE SPACES TO ED-MSG-LINE
           SET ED-RC-OK TO TRUE
           EVALUATE TRUE
               WHEN ED-CHECK-DATE
                   PERFORM CHECK-SCREEN-DATE
               WHEN ED-DATE-TO-NUMBER
                   PERFORM CHECK-SCREEN-DATE
                   IF ED-RC-OK
                       MOVE WS-DATE-NUMBER TO ED-DATE
                   ELSE
                       MOVE ZERO TO ED-DATE
                   END-IF
               WHEN ED-DATE-FROM-NUMBER
                   PERFORM SHOW-STORED-DATE
               WHEN ED-CHECK-AMOUNT
                   PERFORM CHECK-AMOUNT-TEXT
               WHEN ED-EDIT-AMOUNT
                   PERFORM SHOW-AMOUNT
               WHEN ED-FORMAT-MESSAGE
                   MOVE ED-MSG-ID TO WS-MSG-ID
                   PERFORM BUILD-MESSAGE-LINE
                   IF WS-MSG-MISSING
                       SET ED-RC-REJECTED TO TRUE
                   END-IF
               WHEN OTHER
                   SET ED-RC-REJECTED TO TRUE
           END-EVALUATE
           GOBACK.

      * D and T: the dashes sit in columns 5 and 8, the rest are
      * digits, and the digits form a valid CCYYMMDD date.
       CHECK-SCREEN-DATE.
           IF ED-DATE-TEXT = SPACES
               SET ED-RC-EMPTY TO TRUE
               MOVE WS-MSG-EMPTY TO WS-MSG-ID
               PERFORM BUILD-MESSAGE-LINE
           ELSE
               MOVE ED-DATE-TEXT TO WS-SCREEN-DATE
               IF WS-SD-DASH-1 = '-' AND WS-SD-DASH-2 = '-'
                  AND WS-SD-YEAR IS NUMERIC
                  AND WS-SD-MONTH IS NUMERIC
                  AND WS-SD-DAY IS NUMERIC
                   STRING WS-SD-YEAR WS-SD-MONTH WS-SD-DAY
                       DELIMITED BY SIZE INTO WS-DATE-DIGITS
                   END-STRING
                   MOVE WS-DATE-DIGITS TO WS-DATE-NUMBER
                   IF FUNCTION TEST-DATE-YYYYMMDD (WS-DATE-NUMBER)
                      NOT = ZERO
                       PERFORM REJECT-DATE
                   END-IF
               ELSE
                   PERFORM REJECT-DATE
               END-IF
           END-IF.

       REJECT-DATE.
           SET ED-RC-REJECTED TO TRUE
           MOVE WS-MSG-BAD-DATE TO WS-MSG-ID
           PERFORM BUILD-MESSAGE-LINE.

      * F: a stored date is program data, so a bad one gets no
      * user message, only ED-RC 8.
       SHOW-STORED-DATE.
           MOVE SPACES TO ED-DATE-TEXT
           IF ED-DATE NOT = ZERO
               IF FUNCTION TEST-DATE-YYYYMMDD (ED-DATE) = ZERO
                   MOVE ED-DATE TO WS-STORED-DATE
                   STRING WS-ST-YEAR '-' WS-ST-MONTH '-' WS-ST-DAY
                       DELIMITED BY SIZE INTO ED-DATE-TEXT
                   END-STRING
               ELSE
                   SET ED-RC-REJECTED TO TRUE
               END-IF
           END-IF.

      * A: scan the text between its leading and trailing spaces
      * before NUMVAL sees it, since NUMVAL needs a valid number.
       CHECK-AMOUNT-TEXT.
           MOVE ZERO TO ED-AMOUNT
           IF ED-AMOUNT-TEXT = SPACES
               SET ED-RC-EMPTY TO TRUE
               MOVE WS-MSG-EMPTY TO WS-MSG-ID
               PERFORM BUILD-MESSAGE-LINE
           ELSE
               PERFORM SCAN-AMOUNT-TEXT
               IF WS-AMOUNT-GOOD
                   COMPUTE ED-AMOUNT = FUNCTION NUMVAL (ED-AMOUNT-TEXT)
               ELSE
                   SET ED-RC-REJECTED TO TRUE
                   MOVE WS-MSG-BAD-AMOUNT TO WS-MSG-ID
                   PERFORM BUILD-MESSAGE-LINE
               END-IF
           END-IF.

       SCAN-AMOUNT-TEXT.
           MOVE ZERO TO WS-LEADING WS-TRAILING
               WS-WHOLE-DIGITS WS-CENT-DIGITS WS-POINTS
           SET WS-AMOUNT-GOOD TO TRUE
           INSPECT ED-AMOUNT-TEXT TALLYING WS-LEADING FOR LEADING SPACE
           INSPECT FUNCTION REVERSE (ED-AMOUNT-TEXT)
               TALLYING WS-TRAILING FOR LEADING SPACE
           COMPUTE WS-SCAN-POS = WS-LEADING + 1
           COMPUTE WS-SCAN-END =
               LENGTH OF ED-AMOUNT-TEXT - WS-TRAILING
           MOVE ED-AMOUNT-TEXT (WS-SCAN-POS:1) TO WS-SCAN-CHAR
           IF WS-SCAN-SIGN AND ED-SIGN-ALLOWED
               ADD 1 TO WS-SCAN-POS
           END-IF
           PERFORM SCAN-AMOUNT-CHAR
               VARYING WS-SCAN-POS FROM WS-SCAN-POS BY 1
               UNTIL WS-SCAN-POS > WS-SCAN-END OR WS-AMOUNT-BAD
           IF WS-POINTS > 1 OR WS-WHOLE-DIGITS > 7
              OR WS-CENT-DIGITS > 2
              OR WS-WHOLE-DIGITS + WS-CENT-DIGITS = ZERO
               SET WS-AMOUNT-BAD TO TRUE
           END-IF.

       SCAN-AMOUNT-CHAR.
           MOVE ED-AMOUNT-TEXT (WS-SCAN-POS:1) TO WS-SCAN-CHAR
           EVALUATE TRUE
               WHEN WS-SCAN-DIGIT AND WS-POINTS = ZERO
                   ADD 1 TO WS-WHOLE-DIGITS
               WHEN WS-SCAN-DIGIT
                   ADD 1 TO WS-CENT-DIGITS
               WHEN WS-SCAN-POINT
                   ADD 1 TO WS-POINTS
               WHEN OTHER
                   SET WS-AMOUNT-BAD TO TRUE
           END-EVALUATE.

      * E: the edit mask floats the minus; the spaces before the
      * first character are then dropped.
       SHOW-AMOUNT.
           MOVE ED-AMOUNT TO WS-AMOUNT-EDITED
           MOVE ZERO TO WS-LEADING
           INSPECT WS-AMOUNT-EDITED TALLYING WS-LEADING
               FOR LEADING SPACE
           MOVE WS-AMOUNT-EDITED (WS-LEADING + 1:) TO ED-AMOUNT-TEXT.

      * Looks up WS-MSG-ID and writes the identifier, a space and the
      * text into ED-MSG-LINE, a value in place of each placeholder.
       BUILD-MESSAGE-LINE.
           SET WS-MSG-MISSING TO TRUE
           SEARCH ALL BIVCMSGS-E
               AT END
                   CONTINUE
               WHEN BIVCMSGS-ID (BIVCMSGS-X) = WS-MSG-ID
                   SET WS-MSG-FOUND TO TRUE
                   MOVE BIVCMSGS-TEXT (BIVCMSGS-X) TO WS-MSG-TEXT
           END-SEARCH
           MOVE SPACES TO ED-MSG-LINE
           IF WS-MSG-FOUND
               MOVE 1 TO WS-LINE-PTR WS-TEXT-PTR
               MOVE ZERO TO WS-VALUE-NO WS-TRAILING
               STRING WS-MSG-ID ' ' DELIMITED BY SIZE
                   INTO ED-MSG-LINE WITH POINTER WS-LINE-PTR
               END-STRING
               INSPECT FUNCTION REVERSE (WS-MSG-TEXT)
                   TALLYING WS-TRAILING FOR LEADING SPACE
               COMPUTE WS-TEXT-LEN =
                   LENGTH OF WS-MSG-TEXT - WS-TRAILING
               PERFORM COPY-TEXT-PIECE
                   UNTIL WS-TEXT-PTR > WS-TEXT-LEN
           END-IF.

      * Copies the text up to the next {{, then skips the name up to
      * its }} and copies the next value in its place.
       COPY-TEXT-PIECE.
           MOVE SPACES TO WS-PIECE-END
           MOVE ZERO TO WS-PIECE-LEN
           UNSTRING WS-MSG-TEXT (1:WS-TEXT-LEN) DELIMITED BY '{{'
               INTO WS-PIECE DELIMITER IN WS-PIECE-END
                   COUNT IN WS-PIECE-LEN
               WITH POINTER WS-TEXT-PTR
           END-UNSTRING
           IF WS-PIECE-LEN > ZERO
               STRING WS-PIECE (1:WS-PIECE-LEN) DELIMITED BY SIZE
                   INTO ED-MSG-LINE WITH POINTER WS-LINE-PTR
               END-STRING
           END-IF
           IF WS-PIECE-END = '{{'
               UNSTRING WS-MSG-TEXT (1:WS-TEXT-LEN) DELIMITED BY '}}'
                   INTO WS-NAME
                   WITH POINTER WS-TEXT-PTR
               END-UNSTRING
               ADD 1 TO WS-VALUE-NO
               IF WS-VALUE-NO NOT > WS-VALUE-COUNT
                   PERFORM COPY-VALUE
               END-IF
           END-IF.

       COPY-VALUE.
           MOVE ZERO TO WS-TRAILING
           INSPECT FUNCTION REVERSE (ED-VALUE (WS-VALUE-NO))
               TALLYING WS-TRAILING FOR LEADING SPACE
           COMPUTE WS-VALUE-LEN =
               LENGTH OF ED-VALUE (WS-VALUE-NO) - WS-TRAILING
           IF WS-VALUE-LEN > ZERO
               STRING ED-VALUE (WS-VALUE-NO) (1:WS-VALUE-LEN)
                   DELIMITED BY SIZE
                   INTO ED-MSG-LINE WITH POINTER WS-LINE-PTR
               END-STRING
           END-IF.
