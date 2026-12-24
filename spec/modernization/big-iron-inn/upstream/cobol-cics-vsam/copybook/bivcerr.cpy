      * BIVCERR: ERROR BLOCK PASSED TO THE ERROR HANDLER BIVE00.
      * A program that meets an unexpected RESP fills this block,
      * names the CICS file and key of a failed file command, rolls
      * the unit of work back with SYNCPOINT ROLLBACK, sets
      * ER-ROLLED-BACK and transfers with
      *   EXEC CICS XCTL PROGRAM('BIVE00') COMMAREA(BIVCERR)
      *        LENGTH(LENGTH OF BIVCERR) END-EXEC.
      * The files are recoverable, so the rollback also backs out
      * every WRITE, REWRITE and DELETE of the failed action.
      * As the abend exit named by HANDLE ABEND PROGRAM, BIVE00 runs
      * with EIBCALEN zero and fills the block itself.
       01  BIVCERR.
           05  ER-EYECATCHER           PIC X(4)  VALUE 'BIVE'.
               88  ER-VALID                    VALUE 'BIVE'.
           05  ER-KIND                 PIC X     VALUE SPACE.
               88  ER-KIND-FILE                VALUE 'F'.
               88  ER-KIND-CICS                VALUE 'C'.
               88  ER-KIND-ABEND               VALUE 'A'.
           05  ER-PROGRAM              PIC X(8)  VALUE SPACES.
           05  ER-PARAGRAPH            PIC X(30) VALUE SPACES.
      *    The failing command, such as READ UPDATE or WRITEQ TD BVAU.
           05  ER-COMMAND              PIC X(30) VALUE SPACES.
           05  ER-RESP                 PIC S9(8) VALUE ZERO.
           05  ER-RESP2                PIC S9(8) VALUE ZERO.
      *    CICS file or path and the key of a failed file command.
           05  ER-FILE                 PIC X(8)  VALUE SPACES.
           05  ER-RIDFLD               PIC X(10) VALUE SPACES.
           05  ER-ABCODE               PIC X(4)  VALUE SPACES.
           05  ER-TRANSID              PIC X(4)  VALUE SPACES.
           05  ER-TERMID               PIC X(4)  VALUE SPACES.
           05  ER-FUNCTION             PIC X(3)  VALUE SPACES.
           05  ER-ROLLBACK             PIC X     VALUE 'N'.
               88  ER-ROLLED-BACK              VALUE 'Y'.
               88  ER-NOT-ROLLED-BACK          VALUE 'N'.
      *    Free text for support, such as a record count.
           05  ER-DETAIL               PIC X(70) VALUE SPACES.
