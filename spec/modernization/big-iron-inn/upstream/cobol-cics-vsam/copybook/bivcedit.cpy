      * BIVCEDIT: INTERFACE OF THE EDIT SERVICES ROUTINE R02 (BIVR02).
      * Callers set ED-FUNCTION and the fields it reads, then CALL
      * 'BIVR02' statically, passing this area. Every request sets
      * ED-RC and ED-MSG-LINE; on an input error ED-MSG-LINE holds the
      * formatted message to show on the message line.
      *   D  check the date text ED-DATE-TEXT (YYYY-MM-DD).
      *   T  check ED-DATE-TEXT and convert it to ED-DATE (CCYYMMDD).
      *   F  convert ED-DATE to ED-DATE-TEXT; zero gives spaces.
      *   A  check the amount text ED-AMOUNT-TEXT and parse it into
      *      ED-AMOUNT; ED-SIGN Y lets it start with + or -.
      *   E  edit ED-AMOUNT into ED-AMOUNT-TEXT for display.
      *   M  format message ED-MSG-ID: ED-VALUE (1) to (4) replace
      *      its placeholders in order of appearance.
       01  BIVCEDIT.
           05  ED-INPUT.
               10  ED-FUNCTION         PIC X.
                   88  ED-CHECK-DATE           VALUE 'D'.
                   88  ED-DATE-TO-NUMBER       VALUE 'T'.
                   88  ED-DATE-FROM-NUMBER     VALUE 'F'.
                   88  ED-CHECK-AMOUNT         VALUE 'A'.
                   88  ED-EDIT-AMOUNT          VALUE 'E'.
                   88  ED-FORMAT-MESSAGE       VALUE 'M'.
               10  ED-SIGN             PIC X.
                   88  ED-SIGN-ALLOWED         VALUE 'Y'.
               10  ED-MSG-ID           PIC X(6).
      *        Values in their screen format; trailing spaces are
      *        dropped when a value replaces its placeholder.
               10  ED-VALUES.
                   15  ED-VALUE        PIC X(20) OCCURS 4 TIMES.
           05  ED-FIELDS.
               10  ED-DATE-TEXT        PIC X(10).
               10  ED-DATE             PIC 9(8).
               10  ED-AMOUNT-TEXT      PIC X(12).
               10  ED-AMOUNT           PIC S9(7)V99
                                       USAGE PACKED-DECIMAL.
           05  ED-OUTPUT.
      *        Identifier, a space and the text with its values;
      *        a longer result is cut at 100 characters.
               10  ED-MSG-LINE         PIC X(100).
               10  ED-RC               PIC 9(2).
                   88  ED-RC-OK                VALUE 0.
                   88  ED-RC-EMPTY             VALUE 4.
                   88  ED-RC-REJECTED          VALUE 8.
