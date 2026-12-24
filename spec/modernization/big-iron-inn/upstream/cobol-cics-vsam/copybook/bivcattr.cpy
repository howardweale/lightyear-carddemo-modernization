      * BIVCATTR: 3270 ATTRIBUTE AND COLOR CONSTANTS OF VARIANT V.
      * The BMS sources of BIVM00 to BIVM08 set the initial field
      * attributes; at run time the online programs move these
      * constants into the A, C and H bytes of the symbolic maps.
      * Each attribute value is the printable 3270 character for its
      * bit pattern, so no hexadecimal literal is needed.
      * Uses on the Big Iron Inn screens:
      * - Input fields: unprotected, modified-data tag on (FSET).
      * - The field in error: unprotected and bright.
      * - Protect-on-confirm: autoskip, tag kept.
      * - Unused list rows: autoskip and dark.
       01  BIVCATTR.
      *    Unprotected alphanumeric and numeric input fields.
           05  AT-INPUT.
               10  AT-UNPROT           PIC X     VALUE ' '.
               10  AT-UNPROT-FSET      PIC X     VALUE 'A'.
               10  AT-UNPROT-BRT       PIC X     VALUE 'H'.
               10  AT-UNPROT-BRT-FSET  PIC X     VALUE 'I'.
               10  AT-UNPROT-DRK       PIC X     VALUE '<'.
               10  AT-UNPROT-DRK-FSET  PIC X     VALUE '('.
               10  AT-NUM              PIC X     VALUE '&'.
               10  AT-NUM-FSET         PIC X     VALUE 'J'.
               10  AT-NUM-BRT          PIC X     VALUE 'Q'.
               10  AT-NUM-BRT-FSET     PIC X     VALUE 'R'.
      *    Protected and autoskip fields.
           05  AT-OUTPUT.
               10  AT-PROT             PIC X     VALUE '-'.
               10  AT-PROT-FSET        PIC X     VALUE '/'.
               10  AT-PROT-BRT         PIC X     VALUE 'Y'.
               10  AT-PROT-BRT-FSET    PIC X     VALUE 'Z'.
               10  AT-PROT-DRK         PIC X     VALUE '%'.
               10  AT-ASKIP            PIC X     VALUE '0'.
               10  AT-ASKIP-FSET       PIC X     VALUE '1'.
               10  AT-ASKIP-BRT        PIC X     VALUE '8'.
               10  AT-ASKIP-BRT-FSET   PIC X     VALUE '9'.
               10  AT-ASKIP-DRK        PIC X     VALUE '@'.
      *    Extended colors; LOW-VALUE keeps the map default.
           05  AT-COLORS.
               10  AT-COLOR-DEFAULT    PIC X     VALUE LOW-VALUE.
               10  AT-COLOR-BLUE       PIC X     VALUE '1'.
               10  AT-COLOR-RED        PIC X     VALUE '2'.
               10  AT-COLOR-PINK       PIC X     VALUE '3'.
               10  AT-COLOR-GREEN      PIC X     VALUE '4'.
               10  AT-COLOR-TURQUOISE  PIC X     VALUE '5'.
               10  AT-COLOR-YELLOW     PIC X     VALUE '6'.
               10  AT-COLOR-NEUTRAL    PIC X     VALUE '7'.
      *    Extended highlighting.
           05  AT-HIGHLIGHTS.
               10  AT-HILIGHT-DEFAULT  PIC X     VALUE LOW-VALUE.
               10  AT-HILIGHT-BLINK    PIC X     VALUE '1'.
               10  AT-HILIGHT-REVERSE  PIC X     VALUE '2'.
               10  AT-HILIGHT-UNDERLINE
                                       PIC X     VALUE '4'.
      *    Symbolic cursor positioning: move -1 to the length field
      *    of the field in error. Binary, like the BMS length fields.
           05  AT-CURSOR-LENGTH        PIC S9(4) COMP VALUE -1.
