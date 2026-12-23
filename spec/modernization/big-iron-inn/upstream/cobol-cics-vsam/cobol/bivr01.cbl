       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVR01.
      *****************************************************************
      * BIVR01: Big Iron Inn stay pricing routine R01, variant V.
      *
      * Prices one night (PR-FUNCTION N) or a stay of 1 to 14 nights
      * (PR-FUNCTION S) from a locked base rate and discount:
      * - a night starting on a Friday or Saturday costs 20 percent
      *   more, rounded (BR-09);
      * - the discount percent applies to the surcharged price,
      *   rounded, and the night net is their difference (BR-09);
      * - each night's tax is its net times the tax percent / 100,
      *   rounded (BR-11); the stay sums nets and taxes (BR-13).
      * Every ROUNDED result rounds half away from zero (BR-10).
      * The routine reads no files, so online and batch callers get
      * the same results. PR-RC 0 means priced; PR-RC 8 means a bad
      * date, a stay outside BR-03 or an unknown function, and leaves
      * every output amount at zero.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-LIMITS.
           05  WS-MAX-NIGHTS           PIC 9(2)      VALUE 14.
           05  WS-WEEKEND-FACTOR       PIC 9V99      VALUE 1.20.
       01  WS-DAYS.
      *    Day numbers count from 1601-01-01, a Monday, as day 1.
           05  WS-FIRST-DAY            PIC S9(7)     COMP-3.
           05  WS-LAST-DAY             PIC S9(7)     COMP-3.
           05  WS-NIGHT-DAY            PIC S9(7)     COMP-3.
           05  WS-NIGHT-COUNT          PIC S9(7)     COMP-3.
           05  WS-WEEKDAY              PIC 9.
               88  WS-WEEKEND-NIGHT            VALUES 4 5.
       01  WS-NIGHT-PRICE.
           05  WS-SURCHARGED           PIC S9(7)V99  COMP-3.
           05  WS-DISC-AMOUNT          PIC S9(7)V99  COMP-3.
           05  WS-NIGHT-NET            PIC S9(7)V99  COMP-3.
           05  WS-NIGHT-TAX            PIC S9(7)V99  COMP-3.
       LINKAGE SECTION.
       COPY BIVCPRIC.
       PROCEDURE DIVISION USING BIVCPRIC.
       PRICE-REQUEST.
           PERFORM RESET-OUTPUT
           EVALUATE TRUE
               WHEN PR-PRICE-NIGHT
                   PERFORM CHECK-NIGHT-REQUEST
               WHEN PR-PRICE-STAY
                   PERFORM CHECK-STAY-REQUEST
               WHEN OTHER
                   SET PR-RC-REJECTED TO TRUE
           END-EVALUATE
           IF PR-RC-OK
               PERFORM PRICE-EACH-NIGHT
           END-IF
           GOBACK.

       RESET-OUTPUT.
           MOVE ZERO TO PR-NIGHTS PR-NET PR-TAX PR-TOTAL PR-FIRST-NET
           SET PR-RC-OK TO TRUE.

      * N: PR-FROM is the night to price; PR-TO is ignored.
       CHECK-NIGHT-REQUEST.
           IF FUNCTION TEST-DATE-YYYYMMDD (PR-FROM) NOT = ZERO
               SET PR-RC-REJECTED TO TRUE
           ELSE
               COMPUTE WS-FIRST-DAY = FUNCTION INTEGER-OF-DATE (PR-FROM)
               MOVE 1 TO WS-NIGHT-COUNT
           END-IF.

      * S: the nights run from PR-FROM up to the day before PR-TO
      * (BR-02), and there are 1 to 14 of them (BR-03).
       CHECK-STAY-REQUEST.
           IF FUNCTION TEST-DATE-YYYYMMDD (PR-FROM) NOT = ZERO
              OR FUNCTION TEST-DATE-YYYYMMDD (PR-TO) NOT = ZERO
               SET PR-RC-REJECTED TO TRUE
           ELSE
               COMPUTE WS-FIRST-DAY = FUNCTION INTEGER-OF-DATE (PR-FROM)
               COMPUTE WS-NIGHT-COUNT =
                   FUNCTION INTEGER-OF-DATE (PR-TO) - WS-FIRST-DAY
               IF WS-NIGHT-COUNT < 1 OR WS-NIGHT-COUNT > WS-MAX-NIGHTS
                   SET PR-RC-REJECTED TO TRUE
               END-IF
           END-IF.

       PRICE-EACH-NIGHT.
           COMPUTE WS-LAST-DAY = WS-FIRST-DAY + WS-NIGHT-COUNT - 1
           PERFORM PRICE-ONE-NIGHT
               VARYING WS-NIGHT-DAY FROM WS-FIRST-DAY BY 1
               UNTIL WS-NIGHT-DAY > WS-LAST-DAY
           MOVE WS-NIGHT-COUNT TO PR-NIGHTS
           COMPUTE PR-TOTAL = PR-NET + PR-TAX.

      * Weekday 0 is Monday, so 4 is Friday and 5 is Saturday.
       PRICE-ONE-NIGHT.
           COMPUTE WS-WEEKDAY = FUNCTION MOD (WS-NIGHT-DAY - 1, 7)
           IF WS-WEEKEND-NIGHT
               COMPUTE WS-SURCHARGED ROUNDED =
                   PR-RATE * WS-WEEKEND-FACTOR
           ELSE
               MOVE PR-RATE TO WS-SURCHARGED
           END-IF
           COMPUTE WS-DISC-AMOUNT ROUNDED =
               WS-SURCHARGED * PR-DISC / 100
           COMPUTE WS-NIGHT-NET = WS-SURCHARGED - WS-DISC-AMOUNT
           COMPUTE WS-NIGHT-TAX ROUNDED =
               WS-NIGHT-NET * PR-TAXRATE / 100
           IF WS-NIGHT-DAY = WS-FIRST-DAY
               MOVE WS-NIGHT-NET TO PR-FIRST-NET
           END-IF
           ADD WS-NIGHT-NET TO PR-NET
           ADD WS-NIGHT-TAX TO PR-TAX.
