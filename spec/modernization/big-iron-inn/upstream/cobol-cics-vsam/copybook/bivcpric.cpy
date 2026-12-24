      * BIVCPRIC: INTERFACE OF THE STAY PRICING ROUTINE R01 (BIVR01).
      * Callers fill PR-INPUT, then CALL the routine through a data
      * name holding 'BIVR01', passing this area; BIVR01 fills
      * PR-OUTPUT. Amounts are signed packed decimal; dates CCYYMMDD.
       01  BIVCPRIC.
           05  PR-INPUT.
      *        N prices the night PR-FROM; S prices the stay from
      *        arrival PR-FROM to departure PR-TO.
               10  PR-FUNCTION         PIC X.
                   88  PR-PRICE-NIGHT          VALUE 'N'.
                   88  PR-PRICE-STAY           VALUE 'S'.
               10  PR-RATE             PIC S9(5)V99
                                       USAGE PACKED-DECIMAL.
               10  PR-DISC             PIC 9(2).
               10  PR-TAXRATE          PIC S9(2)V99
                                       USAGE PACKED-DECIMAL.
               10  PR-FROM             PIC 9(8).
               10  PR-TO               PIC 9(8).
           05  PR-OUTPUT.
               10  PR-NIGHTS           PIC 9(2).
               10  PR-AMOUNTS          USAGE PACKED-DECIMAL.
                   15  PR-NET          PIC S9(7)V99.
                   15  PR-TAX          PIC S9(7)V99.
                   15  PR-TOTAL        PIC S9(7)V99.
                   15  PR-FIRST-NET    PIC S9(7)V99.
               10  PR-RC               PIC 9(2).
                   88  PR-RC-OK                VALUE 0.
                   88  PR-RC-REJECTED          VALUE 8.
