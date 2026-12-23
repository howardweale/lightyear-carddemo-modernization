package inn;

// Technical error report and terminal shutdown.
final class BIVE00 extends Online {
    final Field BIVCERR = field(0, 193, "X", 0);
    final Field ER_EYECATCHER = field(0, 4, "X", 0);
    final Field ER_KIND = field(4, 1, "X", 0);
    final Field ER_PROGRAM = field(5, 8, "X", 0);
    final Field ER_PARAGRAPH = field(13, 30, "X", 0);
    final Field ER_COMMAND = field(43, 30, "X", 0);
    final Field ER_RESP = field(73, 8, "D8s", 0);
    final Field ER_RESP2 = field(81, 8, "D8s", 0);
    final Field ER_FILE = field(89, 8, "X", 0);
    final Field ER_RIDFLD = field(97, 10, "X", 0);
    final Field ER_ABCODE = field(107, 4, "X", 0);
    final Field ER_TRANSID = field(111, 4, "X", 0);
    final Field ER_TERMID = field(115, 4, "X", 0);
    final Field ER_FUNCTION = field(119, 3, "X", 0);
    final Field ER_ROLLBACK = field(122, 1, "X", 0);
    final Field ER_DETAIL = field(123, 70, "X", 0);
    final Field WS_RESP = field(193, 4, "B8s", 0);
    final Field WS_RESP2 = field(197, 4, "B8s", 0);
    final Field WS_CODE_EDITED = field(201, 10, "---------9", 0);
    final Field WS_LINE_NO = field(211, 2, "D2", 0);
    final Field WS_LABEL = field(213, 16, "X", 0);
    final Field WS_LABEL_LENGTH = field(229, 2, "D2", 0);
    final Field WS_LEADER = field(231, 17, "X", 0);
    final Field WS_VALUE = field(248, 60, "X", 0);
    final Field WS_SCREEN = field(308, 1920, "X", 0);
    final Field WS_ROW = field(308, 80, "X", 80);
    final Field WS_SCREEN_LENGTH = field(2228, 2, "B4s", 0);
    final Field DFHCOMMAREA = field(2230, 200, "X", 0);
    final Field EIBCALEN = field(2430, 5, "D5", 0);
    final Field EIBTRMID = field(2435, 4, "X", 0);
    final Field EIBTRNID = field(2439, 4, "X", 0);
    final Field EIBAID = field(2443, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVE00() {
        super(2448);
        zeros(ER_RESP, 1);
        zeros(ER_RESP2, 1);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_CODE_EDITED, 1);
        zeros(WS_LINE_NO, 1);
        zeros(WS_LABEL_LENGTH, 1);
        zeros(WS_SCREEN_LENGTH, 1);
        zeros(EIBCALEN, 1);
        saveDefaults();
        move("BIVE", ER_EYECATCHER);
        move("N", ER_ROLLBACK);
        move(". . . . . . . . :", WS_LEADER);
        move(1920, WS_SCREEN_LENGTH);
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        context(EIBCALEN, EIBTRMID, EIBTRNID, EIBAID, DFHCOMMAREA);
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        if ((cmp(EIBCALEN, 0) > 0)) {
            p_ACCEPT_ERROR_BLOCK();
        } else {
            p_COLLECT_ABEND_FACTS();
        }
        if (!eq(ER_ROLLBACK, "Y")) {
            p_BACK_OUT_UNIT_OF_WORK();
        }
        p_FORMAT_REPORT();
        p_SHOW_REPORT();
        finish(null, null);
    }

    void p_ACCEPT_ERROR_BLOCK() {
        if (!(cmp(EIBCALEN, BIVCERR.len) < 0)) {
            move(DFHCOMMAREA.part(1, BIVCERR.len), BIVCERR);
        }
        if (!eq(ER_EYECATCHER, "BIVE")) {
            initialize(BIVCERR);
            move("BIVE", ER_EYECATCHER);
            move("N", ER_ROLLBACK);
            move("The COMMAREA received is not an error block.", ER_DETAIL);
        }
        if (eq(ER_TRANSID, SPACE)) {
            move(EIBTRNID, ER_TRANSID);
        }
        if (eq(ER_TERMID, SPACE)) {
            move(EIBTRMID, ER_TERMID);
        }
    }

    void p_COLLECT_ABEND_FACTS() {
        move("A", ER_KIND);
        move("N", ER_ROLLBACK);
        move("HANDLE ABEND EXIT", ER_COMMAND);
        respond(assign(ER_ABCODE, ER_PROGRAM), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move(SPACE, ER_ABCODE);
            move(SPACE, ER_PROGRAM);
            move(WS_RESP, ER_RESP);
            move(WS_RESP2, ER_RESP2);
        }
        move(EIBTRNID, ER_TRANSID);
        move(EIBTRMID, ER_TERMID);
    }

    void p_BACK_OUT_UNIT_OF_WORK() {
        respond(sync(true), WS_RESP, null);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", ER_ROLLBACK);
        }
    }

    void p_FORMAT_REPORT() {
        move(SPACE, WS_SCREEN);
        move("BIE00   BIG IRON INN   TECHNICAL ERROR", WS_ROW.at(1).part(2));
        move("A technical problem stopped this transaction.", WS_ROW.at(3).part(2));
        if (eq(ER_ROLLBACK, "Y")) {
            move("The changes of the current action were undone.", WS_ROW.at(4).part(2));
        } else {
            move("The changes of the current action may be lost.", WS_ROW.at(4).part(2));
        }
        move(6, WS_LINE_NO);
        move("Program", WS_LABEL);
        move(ER_PROGRAM, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Paragraph", WS_LABEL);
        move(ER_PARAGRAPH, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Command", WS_LABEL);
        move(ER_COMMAND, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("File", WS_LABEL);
        move(ER_FILE, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Key", WS_LABEL);
        move(ER_RIDFLD, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("RESP", WS_LABEL);
        move(ER_RESP, WS_CODE_EDITED);
        move(WS_CODE_EDITED, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("RESP2", WS_LABEL);
        move(ER_RESP2, WS_CODE_EDITED);
        move(WS_CODE_EDITED, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Abend code", WS_LABEL);
        move(ER_ABCODE, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Transaction", WS_LABEL);
        move(ER_TRANSID, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Terminal", WS_LABEL);
        move(ER_TERMID, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Function", WS_LABEL);
        move(ER_FUNCTION, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Detail", WS_LABEL);
        move(ER_DETAIL, WS_VALUE);
        p_ADD_DETAIL_LINE();
        move("Please report the details above to system support.", WS_ROW.at(20).part(2));
        move("The session has ended; clear the screen to start over.", WS_ROW.at(21).part(2));
    }

    void p_ADD_DETAIL_LINE() {
        move(WS_LEADER, WS_ROW.at(WS_LINE_NO).part(2, 17));
        move(length(rtrim(WS_LABEL)), WS_LABEL_LENGTH);
        move(WS_LABEL.part(1, WS_LABEL_LENGTH), WS_ROW.at(WS_LINE_NO).part(2, WS_LABEL_LENGTH));
        if (eq(WS_VALUE, SPACE)) {
            move("(none)", WS_VALUE);
        }
        move(WS_VALUE, WS_ROW.at(WS_LINE_NO).part(21, 60));
        move(SPACE, WS_LABEL);
        move(SPACE, WS_VALUE);
        move(plus(WS_LINE_NO, 1), WS_LINE_NO);
    }

    void p_SHOW_REPORT() {
        respond(sendText(WS_SCREEN, WS_SCREEN_LENGTH), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            abend("BIER");
        }
    }
}
