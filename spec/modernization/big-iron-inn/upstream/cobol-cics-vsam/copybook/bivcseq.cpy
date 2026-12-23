      * BIVCSEQ: CANONICAL SEQUENTIAL LAYOUTS OF THE SEVEN SEED AND
      * UNLOAD FILES, the same bytes in every variant.
      * Every field is text: digits are zoned, dates are CCYYMMDD or
      * zeros, and an amount or rate is a sign, digits, a point and
      * two decimals. BIVB01 loads the clusters from these records and
      * BIVB05 unloads the clusters into them.
      * Each amount has two redefinitions of its text: -E, an edited
      * picture that a MOVE fills from a packed field and de-edits
      * into one, and -P, its parts for the format check on load.
      *
      * CONTROL RECORD, 30 CHARACTERS.
       01  SQ-CTL-REC.
           05  SQ-CTL-BUS-DATE          PIC 9(8).
           05  SQ-CTL-NEXT-RESNO        PIC 9(7).
           05  SQ-CTL-NEXT-GUESTNO      PIC 9(6).
           05  SQ-CTL-AUDIT-STATE       PIC X(1).
           05  SQ-CTL-AUDIT-PHASE       PIC 9(1).
           05  SQ-CTL-AUDIT-LASTKEY     PIC 9(7).
      *
      * ROOM TYPES, 44 CHARACTERS. KEY RTY-CODE.
       01  SQ-RTY-REC.
           05  SQ-RTY-CODE              PIC X(3).
           05  SQ-RTY-DESC              PIC X(30).
           05  SQ-RTY-BEDS              PIC 9(1).
           05  SQ-RTY-MAXOCC            PIC 9(1).
           05  SQ-RTY-RATE              PIC X(9).
           05  SQ-RTY-RATE-E REDEFINES SQ-RTY-RATE
                                        PIC +9(5).99.
           05  SQ-RTY-RATE-P REDEFINES SQ-RTY-RATE.
               10  SQ-RTY-RATE-SIGN     PIC X.
                   88  SQ-RTY-RATE-SIGN-OK
                                        VALUE '+' '-'.
               10  SQ-RTY-RATE-INT      PIC 9(5).
               10  SQ-RTY-RATE-POINT    PIC X.
                   88  SQ-RTY-RATE-POINT-OK
                                        VALUE '.'.
               10  SQ-RTY-RATE-DEC      PIC 9(2).
      *
      * ROOMS, 16 CHARACTERS. KEY ROM-NUMBER.
       01  SQ-ROM-REC.
           05  SQ-ROM-NUMBER            PIC 9(3).
           05  SQ-ROM-TYPE              PIC X(3).
           05  SQ-ROM-FLOOR             PIC 9(1).
           05  SQ-ROM-STATUS            PIC X(1).
           05  SQ-ROM-HKEEP             PIC X(1).
           05  SQ-ROM-OCCUPIED-BY       PIC 9(7).
      *
      * GUESTS, 200 CHARACTERS. KEY GST-NUMBER.
       01  SQ-GST-REC.
           05  SQ-GST-NUMBER            PIC 9(6).
           05  SQ-GST-LAST              PIC X(25).
           05  SQ-GST-FIRST             PIC X(20).
           05  SQ-GST-ADDR1             PIC X(30).
           05  SQ-GST-ADDR2             PIC X(30).
           05  SQ-GST-CITY              PIC X(20).
           05  SQ-GST-POSTAL            PIC X(10).
           05  SQ-GST-COUNTRY           PIC X(2).
           05  SQ-GST-PHONE             PIC X(16).
           05  SQ-GST-EMAIL             PIC X(40).
           05  SQ-GST-LOYALTY           PIC X(1).
      *
      * RESERVATIONS, 79 CHARACTERS. KEY RSV-NUMBER.
       01  SQ-RSV-REC.
           05  SQ-RSV-NUMBER            PIC 9(7).
           05  SQ-RSV-GUEST             PIC 9(6).
           05  SQ-RSV-TYPE              PIC X(3).
           05  SQ-RSV-ARRIVAL           PIC 9(8).
           05  SQ-RSV-DEPART            PIC 9(8).
           05  SQ-RSV-GUESTS            PIC 9(1).
           05  SQ-RSV-STATUS            PIC X(1).
           05  SQ-RSV-ROOM              PIC 9(3).
           05  SQ-RSV-RATE              PIC X(9).
           05  SQ-RSV-RATE-E REDEFINES SQ-RSV-RATE
                                        PIC +9(5).99.
           05  SQ-RSV-RATE-P REDEFINES SQ-RSV-RATE.
               10  SQ-RSV-RATE-SIGN     PIC X.
                   88  SQ-RSV-RATE-SIGN-OK
                                        VALUE '+' '-'.
               10  SQ-RSV-RATE-INT      PIC 9(5).
               10  SQ-RSV-RATE-POINT    PIC X.
                   88  SQ-RSV-RATE-POINT-OK
                                        VALUE '.'.
               10  SQ-RSV-RATE-DEC      PIC 9(2).
           05  SQ-RSV-DISC              PIC 9(2).
           05  SQ-RSV-DEPOSIT           PIC X(11).
           05  SQ-RSV-DEPOSIT-E REDEFINES SQ-RSV-DEPOSIT
                                        PIC +9(7).99.
           05  SQ-RSV-DEPOSIT-P REDEFINES SQ-RSV-DEPOSIT.
               10  SQ-RSV-DEPOSIT-SIGN  PIC X.
                   88  SQ-RSV-DEPOSIT-SIGN-OK
                                        VALUE '+' '-'.
               10  SQ-RSV-DEPOSIT-INT   PIC 9(7).
               10  SQ-RSV-DEPOSIT-POINT PIC X.
                   88  SQ-RSV-DEPOSIT-POINT-OK
                                        VALUE '.'.
               10  SQ-RSV-DEPOSIT-DEC   PIC 9(2).
           05  SQ-RSV-POSTED-THRU       PIC 9(8).
           05  SQ-RSV-BOOKED-ON         PIC 9(8).
           05  SQ-RSV-NEXT-SEQ          PIC 9(3).
           05  SQ-RSV-INVOICED          PIC X(1).
      *
      * FOLIO LINES, 74 CHARACTERS. KEY FOL-RESNO, FOL-SEQ.
       01  SQ-FOL-REC.
           05  SQ-FOL-RESNO             PIC 9(7).
           05  SQ-FOL-SEQ               PIC 9(3).
           05  SQ-FOL-DATE              PIC 9(8).
           05  SQ-FOL-CODE              PIC X(4).
           05  SQ-FOL-DESC              PIC X(30).
           05  SQ-FOL-AMOUNT            PIC X(11).
           05  SQ-FOL-AMOUNT-E REDEFINES SQ-FOL-AMOUNT
                                        PIC +9(7).99.
           05  SQ-FOL-AMOUNT-P REDEFINES SQ-FOL-AMOUNT.
               10  SQ-FOL-AMOUNT-SIGN   PIC X.
                   88  SQ-FOL-AMOUNT-SIGN-OK
                                        VALUE '+' '-'.
               10  SQ-FOL-AMOUNT-INT    PIC 9(7).
               10  SQ-FOL-AMOUNT-POINT  PIC X.
                   88  SQ-FOL-AMOUNT-POINT-OK
                                        VALUE '.'.
               10  SQ-FOL-AMOUNT-DEC    PIC 9(2).
           05  SQ-FOL-TAX               PIC X(11).
           05  SQ-FOL-TAX-E REDEFINES SQ-FOL-TAX
                                        PIC +9(7).99.
           05  SQ-FOL-TAX-P REDEFINES SQ-FOL-TAX.
               10  SQ-FOL-TAX-SIGN      PIC X.
                   88  SQ-FOL-TAX-SIGN-OK
                                        VALUE '+' '-'.
               10  SQ-FOL-TAX-INT       PIC 9(7).
               10  SQ-FOL-TAX-POINT     PIC X.
                   88  SQ-FOL-TAX-POINT-OK
                                        VALUE '.'.
               10  SQ-FOL-TAX-DEC       PIC 9(2).
      *
      * CHARGE CODES, 40 CHARACTERS. KEY CHG-CODE.
       01  SQ-CHG-REC.
           05  SQ-CHG-CODE              PIC X(4).
           05  SQ-CHG-DESC              PIC X(30).
           05  SQ-CHG-KIND              PIC X(1).
           05  SQ-CHG-TAXRATE           PIC X(5).
           05  SQ-CHG-TAXRATE-E REDEFINES SQ-CHG-TAXRATE
                                        PIC 99.99.
           05  SQ-CHG-TAXRATE-P REDEFINES SQ-CHG-TAXRATE.
               10  SQ-CHG-TAXRATE-INT   PIC 9(2).
               10  SQ-CHG-TAXRATE-POINT PIC X.
                   88  SQ-CHG-TAXRATE-POINT-OK
                                        VALUE '.'.
               10  SQ-CHG-TAXRATE-DEC   PIC 9(2).
