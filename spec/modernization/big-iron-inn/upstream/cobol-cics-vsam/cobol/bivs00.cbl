       IDENTIFICATION DIVISION.
       PROGRAM-ID. BIVS00.
      *****************************************************************
      * BIVS00: Big Iron Inn audit writer, variant V.
      *
      * Transaction BVAU runs this program without a terminal. CICS
      * starts it when the intrapartition TD queue BVAU reaches its
      * trigger level of 1, that is once a committed online update
      * has written its 80-byte audit record BIVCAUD.
      * The writer drains BVAU and copies every record unchanged to
      * the extrapartition queue BVAL, the technical audit log.
      * A SYNCPOINT follows each copy, so after a failure the log
      * repeats at most one record.
      * Any other response fills BIVCERR, rolls back, and transfers
      * to BIVE00; without a terminal BIVE00 abends with code BIER.
      *****************************************************************
       ENVIRONMENT DIVISION.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       COPY BIVCCOMM.
       COPY BIVCERR.
       01  WS-RESP                     PIC S9(8) COMP.
       01  WS-RESP2                    PIC S9(8) COMP.
       01  WS-LENGTH                   PIC S9(4) COMP.
       01  WS-DRAIN-STATE              PIC X     VALUE 'R'.
           88  WS-DRAINING                     VALUE 'R'.
           88  WS-DRAINED                      VALUE 'D'.
       01  WS-RECORDS-COPIED           PIC 9(7)  VALUE ZERO.
       PROCEDURE DIVISION.
       MAIN-LINE.
           PERFORM TRANSFER-NEXT-RECORD
               UNTIL WS-DRAINED
           EXEC CICS RETURN END-EXEC.

      * QZERO ends the run; the next trigger starts a new one.
       TRANSFER-NEXT-RECORD.
           MOVE LENGTH OF BIVCAUD TO WS-LENGTH
           EXEC CICS READQ TD QUEUE('BVAU')
                INTO(BIVCAUD)
                LENGTH(WS-LENGTH)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP = DFHRESP(QZERO)
               SET WS-DRAINED TO TRUE
           ELSE
               IF WS-RESP = DFHRESP(NORMAL)
                   PERFORM APPEND-TO-LOG
                   PERFORM COMMIT-ONE-RECORD
               ELSE
                   MOVE 'READQ TD BVAU' TO ER-COMMAND
                   MOVE 'TRANSFER-NEXT-RECORD' TO ER-PARAGRAPH
                   PERFORM ABANDON-RUN
               END-IF
           END-IF.

       APPEND-TO-LOG.
           EXEC CICS WRITEQ TD QUEUE('BVAL')
                FROM(BIVCAUD)
                LENGTH(LENGTH OF BIVCAUD)
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'WRITEQ TD BVAL' TO ER-COMMAND
               MOVE 'APPEND-TO-LOG' TO ER-PARAGRAPH
               PERFORM ABANDON-RUN
           END-IF.

      * Commit the read from BVAU together with the copy to BVAL.
       COMMIT-ONE-RECORD.
           EXEC CICS SYNCPOINT
                RESP(WS-RESP)
                RESP2(WS-RESP2)
           END-EXEC
           IF WS-RESP NOT = DFHRESP(NORMAL)
               MOVE 'SYNCPOINT' TO ER-COMMAND
               MOVE 'COMMIT-ONE-RECORD' TO ER-PARAGRAPH
               PERFORM ABANDON-RUN
           END-IF
           ADD 1 TO WS-RECORDS-COPIED.

      * The rollback leaves the current record on BVAU, since the
      * queue is logically recoverable; BIVE00 then reports.
       ABANDON-RUN.
           SET ER-KIND-CICS TO TRUE
           MOVE 'BIVS00' TO ER-PROGRAM
           MOVE WS-RESP TO ER-RESP
           MOVE WS-RESP2 TO ER-RESP2
           MOVE EIBTRNID TO ER-TRANSID
           MOVE 'AUD' TO ER-FUNCTION
           STRING 'Audit records copied before the failure: '
                  WS-RECORDS-COPIED
                  DELIMITED BY SIZE
                  INTO ER-DETAIL
           END-STRING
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
