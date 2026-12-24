      * BIVCCOMM: CONTEXT AREA AND AUDIT RECORD OF VARIANT V.
      * The online programs of the VSAM variant pass BIVCCOMM as the
      * COMMAREA of RETURN TRANSID and XCTL. Each program copies it
      * into WORKING-STORAGE and moves DFHCOMMAREA in when EIBCALEN
      * equals LENGTH OF BIVCCOMM; a zero EIBCALEN starts a session.
      * Parts of the area:
      * - CA-HEADER: owning program and screen, state, business date.
      * - CA-KEYS: the record keys the current screen works on, in
      *   the digits of their VSAM keys.
      * - CA-COUNTERS: CHANGE-COUNT of each record shown at Enter.
      *   F10 reads the record again with READ UPDATE and compares
      *   the counter before REWRITE or DELETE (BR-28).
      * - CA-LINK: what one function hands to another, such as the
      *   F01 selection opening F02, and the way back for F12.
      * - CA-PAGING: the page shown; the page edge keys live in TS
      *   queue BIVQ plus the terminal identifier.
      * - CA-INPUT: the last screen input, laid out by the owning
      *   program, so Clear and attention keys can rebuild the screen.
      * BIVCAUD is the 80-byte audit record that every committed
      * online update writes to TD queue BVAU inside its unit of
      * work; BIVS00 copies it to the extrapartition log BVAL.
       01  BIVCCOMM.
           05  CA-HEADER.
               10  CA-EYECATCHER       PIC X(4).
                   88  CA-VALID                VALUE 'BIVC'.
               10  CA-PROGRAM          PIC X(8).
               10  CA-FUNCTION         PIC X(3).
               10  CA-SCREEN           PIC X(5).
               10  CA-STATE            PIC X.
                   88  CA-STATE-ENTRY          VALUE 'E'.
                   88  CA-STATE-CONFIRM        VALUE 'C'.
                   88  CA-STATE-DELETE         VALUE 'D'.
                   88  CA-STATE-LOOP           VALUE 'L'.
      *        Screen action letter, kept from Enter until F10.
               10  CA-ACTION           PIC X.
                   88  CA-ACTION-NEW           VALUE 'N'.
                   88  CA-ACTION-ADD           VALUE 'A'.
                   88  CA-ACTION-CHANGE        VALUE 'C'.
                   88  CA-ACTION-DELETE        VALUE 'D'.
                   88  CA-ACTION-CANCEL        VALUE 'X'.
                   88  CA-ACTION-INQUIRE       VALUE 'I'.
               10  CA-BUSINESS-DATE    PIC 9(8).
      *        Night audit state seen in BICTL at the last read.
               10  CA-AUDIT-STATE      PIC X.
                   88  CA-AUDIT-RUNNING        VALUE 'R'.
      *        File-level hold seen at the last update attempt:
      *        NOTAUTH, INVREQ or DISABLED while BIVJCLOS is in force.
               10  CA-FILE-HOLD        PIC X.
                   88  CA-FILES-HELD           VALUE 'H'.
                   88  CA-FILES-OPEN           VALUE SPACE.
      *        Message for the next screen; spaces show none.
               10  CA-NEXT-MSG-ID      PIC X(6).
           05  CA-KEYS.
               10  CA-RES-NO           PIC 9(7).
                   88  CA-NO-RESERVATION       VALUE ZERO.
               10  CA-GUEST-NO         PIC 9(6).
                   88  CA-NO-GUEST             VALUE ZERO.
               10  CA-ROOM-NO          PIC 9(3).
                   88  CA-NO-ROOM              VALUE ZERO.
               10  CA-ROOM-TYPE        PIC X(3).
                   88  CA-NO-ROOM-TYPE         VALUE SPACES.
               10  CA-CHARGE-CODE      PIC X(4).
               10  CA-FOLIO-SEQ        PIC 9(3).
               10  CA-FLOOR            PIC 9.
           05  CA-COUNTERS.
               10  CA-COUNTER-USED     PIC 9.
      *        One entry per record the screen will update: CICS
      *        file name, key as read, and CHANGE-COUNT as read.
               10  CA-COUNTER          OCCURS 4 TIMES.
                   15  CA-CNT-FILE     PIC X(8).
                   15  CA-CNT-KEY      PIC X(10).
                   15  CA-CNT-VALUE    PIC 9(7) USAGE PACKED-DECIMAL.
           05  CA-LINK.
      *        Function F12 resumes, with its page and its input.
               10  CA-RETURN-FUNCTION  PIC X(3).
                   88  CA-NO-RETURN            VALUE SPACES.
               10  CA-RETURN-PAGE      PIC 9(3).
               10  CA-RETURN-INPUT     PIC X(80).
      *        Stay handed from F01 or F03 to F02.
               10  CA-LINK-TYPE        PIC X(3).
               10  CA-LINK-ARRIVAL     PIC 9(8).
               10  CA-LINK-DEPARTURE   PIC 9(8).
               10  CA-LINK-GUESTS      PIC 9.
               10  CA-LINK-ACTION      PIC X.
               10  CA-LINK-MSG-ID      PIC X(6).
           05  CA-PAGING.
               10  CA-PAGE-NO          PIC 9(3).
               10  CA-PAGE-EDGE        PIC X.
                   88  CA-PAGE-FIRST           VALUE 'F'.
                   88  CA-PAGE-LAST            VALUE 'L'.
                   88  CA-PAGE-ONLY            VALUE 'O'.
                   88  CA-PAGE-MIDDLE          VALUE 'M'.
      *        Browse path of the list: BIRSVP1 by guest or BIRSVP2
      *        by arrival, chosen from the F03 input.
               10  CA-PAGE-PATH        PIC X(8).
      *        Counts of the F08 sweep, kept across its floors.
               10  CA-SWEEP-COUNTS.
                   15  CA-SWEEP-SKIPPED
                                       PIC 9(3) USAGE PACKED-DECIMAL.
                   15  CA-SWEEP-SERVICE
                                       PIC 9(3) USAGE PACKED-DECIMAL.
                   15  CA-SWEEP-CLEANED
                                       PIC 9(3) USAGE PACKED-DECIMAL.
      *    Last screen input; the owning program moves it to and from
      *    its own layout in WORKING-STORAGE.
           05  CA-INPUT                PIC X(1200).
       01  BIVCAUD.
           05  AU-BUSINESS-DATE        PIC 9(8).
           05  AU-TRANSID              PIC X(4).
           05  AU-FUNCTION             PIC X(3).
      *    Screen action letter in F02, F06 and F07; K check-in (F04),
      *    P posting and O check-out (F05), S sweep (F08).
           05  AU-ACTION               PIC X.
      *    Logical file code and canonical primary key of the record.
           05  AU-FILE                 PIC X(3).
           05  AU-KEY                  PIC X(10).
           05  AU-TERMID               PIC X(4).
           05  FILLER                  PIC X(47).
