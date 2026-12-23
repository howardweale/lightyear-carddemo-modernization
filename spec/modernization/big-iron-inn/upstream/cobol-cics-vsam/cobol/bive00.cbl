       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVE00.
      *****************************************************************
      * BIVE00: Big Iron Inn error handler, variant V.
      *
      * Reports an environment failure and ends the session. It is
      * entered in one of two ways:
      * - XCTL from a program whose CICS command returned an
      *   unexpected RESP, with the error block BIVCERR as COMMAREA.
      *   File commands also name the CICS file and the key.
      * - As the abend exit: every online program names BIVE00 in
      *   HANDLE ABEND PROGRAM, so CICS starts it without COMMAREA.
      * Any unit of work the caller left open is rolled back; the
      * VSAM files are recoverable, so their updates are backed out.
      * One technical screen then shows the program, command, file,
      * key, response codes and transaction, and the handler returns
      * without a TRANSID. When the screen cannot be sent, as in the
      * terminal-less audit writer, it abends with code BIER so that
      * the failure reaches the CICS log.
      * Acceptance scenarios never compare this screen.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       COPY BIVCERR.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
       01  WS-CODE-EDITED              PIC -(9)9.
       01  WS-LINE-NO                  PIC 99.
       01  WS-LABEL                    PIC X(16).
       01  WS-LABEL-LENGTH             PIC 99.
       01  WS-LEADER                   PIC X(17)
                                       VALUE '. . . . . . . . :'.
       01  WS-VALUE                    PIC X(60).
       01  WS-SCREEN.
           05  WS-ROW                  PIC X(80) OCCURS 24 TIMES.
       01  WS-SCREEN-LENGTH            PIC S9(4) COMP VALUE +1920.
       LINKAGE SECTION.
       01  DFHCOMMAREA                 PIC X(200).
       PROCEDURE DIVISION.
       MAIN-LINE.
           EXEC CICS HANDLE ABEND CANCEL END-EXEC
           IF EIBCALEN > 0
               PERFORM ACCEPT-ERROR-BLOCK
           ELSE
               PERFORM COLLECT-ABEND-FACTS
           END-IF
           IF NOT ER-ROLLED-BACK
               PERFORM BACK-OUT-UNIT-OF-WORK
           END-IF
           PERFORM FORMAT-REPORT
           PERFORM SHOW-REPORT
           EXEC CICS RETURN END-EXEC.

      * Entered by XCTL: keep the caller's block when it is one.
       ACCEPT-ERROR-BLOCK.
           IF EIBCALEN NOT < LENGTH OF BIVCERR
               MOVE DFHCOMMAREA (1:LENGTH OF BIVCERR) TO BIVCERR
           END-IF
           IF NOT ER-VALID
               INITIALIZE BIVCERR
               SET ER-VALID TO TRUE
               SET ER-NOT-ROLLED-BACK TO TRUE
               MOVE 'The COMMAREA received is not an error block.'
                    TO ER-DETAIL
           END-IF
           IF ER-TRANSID = SPACES
               MOVE EIBTRNID TO ER-TRANSID
           END-IF
           IF ER-TERMID = SPACES
               MOVE EIBTRMID TO ER-TERMID
           END-IF.

      * Entered as the abend exit: CICS knows the program and code.
       COLLECT-ABEND-FACTS.
           SET ER-KIND-ABEND TO TRUE
           SET ER-NOT-ROLLED-BACK TO TRUE
           MOVE 'HANDLE ABEND EXIT' TO ER-COMMAND
           EXEC CICS ASSIGN ABCODE(ER-ABCODE)
                            ABPROGRAM(ER-PROGRAM)
                            RESP(WS-RESP)
                            RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE SPACES TO ER-ABCODE
               MOVE SPACES TO ER-PROGRAM
               MOVE WS-RESP TO ER-RESP
               MOVE WS-RESP2 TO ER-RESP2
           END-IF
           MOVE EIBTRNID TO ER-TRANSID
           MOVE EIBTRMID TO ER-TERMID.

      * BR-27: no part of a failed action may stay in the files.
       BACK-OUT-UNIT-OF-WORK.
           EXEC CICS SYNCPOINT ROLLBACK
                RESP(WS-RESP)
           END-EXEC
           IF WS-RESP = DFHRESP(NORMAL)
               SET ER-ROLLED-BACK TO TRUE
           END-IF.

       FORMAT-REPORT.
           MOVE SPACES TO WS-SCREEN
           MOVE 'BIE00   BIG IRON INN   TECHNICAL ERROR'
                TO WS-ROW (1) (2:)
           MOVE 'A technical problem stopped this transaction.'
                TO WS-ROW (3) (2:)
           IF ER-ROLLED-BACK
               MOVE 'The changes of the current action were undone.'
                    TO WS-ROW (4) (2:)
           ELSE
               MOVE 'The changes of the current action may be lost.'
                    TO WS-ROW (4) (2:)
           END-IF
           MOVE 6 TO WS-LINE-NO
           MOVE 'Program'      TO WS-LABEL
           MOVE ER-PROGRAM     TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Paragraph'    TO WS-LABEL
           MOVE ER-PARAGRAPH   TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Command'      TO WS-LABEL
           MOVE ER-COMMAND     TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'File'         TO WS-LABEL
           MOVE ER-FILE        TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Key'          TO WS-LABEL
           MOVE ER-RIDFLD      TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'RESP'         TO WS-LABEL
           MOVE ER-RESP        TO WS-CODE-EDITED
           MOVE WS-CODE-EDITED TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'RESP2'        TO WS-LABEL
           MOVE ER-RESP2       TO WS-CODE-EDITED
           MOVE WS-CODE-EDITED TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Abend code'   TO WS-LABEL
           MOVE ER-ABCODE      TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Transaction'  TO WS-LABEL
           MOVE ER-TRANSID     TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Terminal'     TO WS-LABEL
           MOVE ER-TERMID      TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Function'     TO WS-LABEL
           MOVE ER-FUNCTION    TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Detail'       TO WS-LABEL
           MOVE ER-DETAIL      TO WS-VALUE
           PERFORM ADD-DETAIL-LINE
           MOVE 'Please report the details above to system support.'
                TO WS-ROW (20) (2:)
           MOVE 'The session has ended; clear the screen to start over.'
                TO WS-ROW (21) (2:).

      * One "label . . . : value" line; an empty value reads "none".
       ADD-DETAIL-LINE.
           MOVE WS-LEADER TO WS-ROW (WS-LINE-NO) (2:17)
           COMPUTE WS-LABEL-LENGTH =
               FUNCTION LENGTH (FUNCTION TRIM (WS-LABEL TRAILING))
           MOVE WS-LABEL (1:WS-LABEL-LENGTH)
                TO WS-ROW (WS-LINE-NO) (2:WS-LABEL-LENGTH)
           IF WS-VALUE = SPACES
               MOVE '(none)' TO WS-VALUE
           END-IF
           MOVE WS-VALUE TO WS-ROW (WS-LINE-NO) (21:60)
           MOVE SPACES TO WS-LABEL
           MOVE SPACES TO WS-VALUE
           ADD 1 TO WS-LINE-NO.

      * Without the screen the task abends, so the failure is logged.
       SHOW-REPORT.
           EXEC CICS SEND TEXT FROM(WS-SCREEN)
                LENGTH(WS-SCREEN-LENGTH)
                ERASE
                FREEKB
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               EXEC CICS ABEND ABCODE('BIER') END-EXEC
           END-IF.
