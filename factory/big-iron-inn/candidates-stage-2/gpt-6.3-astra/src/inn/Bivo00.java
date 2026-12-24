package inn;

// BIVO00 - Main menu
final class Bivo00 extends Program {

    final Field PT_INDEX = display(6727, 3, 3, 0, false);

    final Field BI00AI = text(6730, 117);
    final Field HDDATEI = text(6747, 10);
    final Field MENUSELL = binary(6757, 2, 4, 0, true);
    final Field MENUSELA = text(6759, 1);
    final Field MENUSELI = text(6762, 1);
    final Field MSGLINEI = text(6768, 79);

    final Field WS_PROGRAM = text(6847, 8);

    final Field WS_FUNCTION = text(6855, 3);

    final Field WS_SCREEN_ID = text(6858, 5);
    final Field PT_KEY = text(6863, 1);
    final Field PT_PROGRAM = text(6864, 8);

    final Field WS_TARGET_PROGRAM = text(6935, 8);
    final Field FT_NAME = text(6943, 8);
    final Field FT_UPDATE = text(6951, 1);

    final Field WS_FILE_X = display(7006, 1, 1, 0, false);
    final Field WS_ENABLE_STATUS = binary(7007, 4, 8, 0, true);
    final Field WS_OPEN_STATUS = binary(7011, 4, 8, 0, true);
    final Field WS_UPDATE_STATUS = binary(7015, 4, 8, 0, true);

    final Field WS_MENU_INPUT = text(7019, 1);
    final Field MI_SELECTION = text(7019, 1);
    final Field WS_SEND_MODE = text(7020, 1);
    final Field WS_SELECTION_FLAG = text(7021, 1);

    final Field WS_DATE_TEXT = text(7022, 10);

    final Field WS_BUSINESS_DATE = display(7032, 8, 8, 0, false);

    final Field WS_MESSAGE = text(7040, 79);

    final Field WS_END_TEXT = text(7119, 79);

    final Field WS_END_LENGTH = binary(7198, 2, 4, 0, true);

    Bivo00(Cics task) {
        super(task, 7200);
        zeroField(PT_INDEX);
        WS_PROGRAM.set("BIVO00");
        WS_FUNCTION.set("F00");
        WS_SCREEN_ID.set("BI00A");
        text(6863, 9).set("1BIVO01");
        text(6872, 9).set("2BIVO02");
        text(6881, 9).set("3BIVO03");
        text(6890, 9).set("4BIVO04");
        text(6899, 9).set("5BIVO05");
        text(6908, 9).set("6BIVO06");
        text(6917, 9).set("7BIVO07");
        text(6926, 9).set("8BIVO08");
        text(6943, 9).set("BICTL   U");
        text(6952, 9).set("BIRTY   U");
        text(6961, 9).set("BIROM   U");
        text(6970, 9).set("BIGST   U");
        text(6979, 9).set("BIRSV   U");
        text(6988, 9).set("BIFOL   N");
        text(6997, 9).set("BICHG   N");
        zeroField(WS_FILE_X);
        zeroField(WS_ENABLE_STATUS);
        zeroField(WS_OPEN_STATUS);
        zeroField(WS_UPDATE_STATUS);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_END_LENGTH);
    }

    @Override
    void run() {
        menuMain();
    }

    private void menuMain() {
        // The task boundary installs BIVE00 as the abend exit.
        if (eq(EIBCALEN, BIVCCOMM.width)) {
            BIVCCOMM.set(DFHCOMMAREA.part(1, BIVCCOMM.width));
        } else {
            BIVCCOMM.initialize();
        }
        readControl();
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            startMenu();
        } else {
            WS_MENU_INPUT.set(CA_INPUT.part(1, WS_MENU_INPUT.width));
            setContext();
            if (eq(task.aid, "ENTER")) {
                selectFunction();
            } else if (eq(task.aid, "F3")) {
                endSession();
            } else {
                rejectKey();
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV00", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV00");
        cicsFailure();
    }

    private void startMenu() {
        WS_MESSAGE.set(" ");
        if (eq(CA_EYECATCHER, "BIVC") && !eq(CA_NEXT_MSG_ID, " ")) {
            ED_MSG_ID.set(CA_NEXT_MSG_ID);
            formatMessage();
        }
        BIVCCOMM.initialize();
        CA_EYECATCHER.set("BIVC"); // CA-VALID
        setContext();
        checkFiles();
        WS_MENU_INPUT.set(" ");
        WS_SELECTION_FLAG.set("R"); // WS-SELECTION-RIGHT
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendMenu();
    }

    private void setContext() {
        CA_PROGRAM.set(WS_PROGRAM);
        CA_FUNCTION.set(WS_FUNCTION);
        CA_SCREEN.set(WS_SCREEN_ID);
        CA_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
        CA_STATE.set("E"); // CA-STATE-ENTRY
    }

    private void readControl() {
        CTL_KEY.set(1); // CTL-KEY-FIXED
        respond(task.read("BICTL", BICTL_REC, CTL_KEY, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-CONTROL");
            ER_COMMAND.set("READ BICTL");
            ER_FILE.set("BICTL");
            ER_RIDFLD.set(CTL_KEY);
            fileFailure();
        }
        ED_DATE.set(CTL_BUS_DATE);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0) || eq(CTL_BUS_DATE, 0)) {
            ER_PARAGRAPH.set("READ-CONTROL");
            ER_COMMAND.set("READ BICTL");
            ER_DETAIL.set("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
            leaveForErrorHandler();
        }
        WS_DATE_TEXT.set(ED_DATE_TEXT);
        WS_BUSINESS_DATE.set(CTL_BUS_DATE);
    }

    private void checkFiles() {
        CA_FILE_HOLD.set(" "); // CA-FILES-OPEN
        for (WS_FILE_X.set(1); cmp(WS_FILE_X, 7) <= 0; WS_FILE_X.add(1)) {
            inquire(WS_ENABLE_STATUS, WS_OPEN_STATUS, WS_UPDATE_STATUS);
            ER_PARAGRAPH.set("CHECK-FILES");
            ER_COMMAND.set("INQUIRE FILE");
            ER_FILE.set(FT_NAME.at(WS_FILE_X, 9));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                fileFailure();
            }
            if (!eq(WS_ENABLE_STATUS, Cics.ENABLED)) {
                ER_DETAIL.set("THE FILE IS NOT ENABLED IN THE REGION");
                fileFailure();
            }
            if (eq(WS_OPEN_STATUS, Cics.OPEN) && eq(WS_UPDATE_STATUS, Cics.NOTUPDATABLE) && eq(FT_UPDATE.at(WS_FILE_X, 9), "U")) {
                CA_FILE_HOLD.set("H"); // CA-FILES-HELD
            }
        }
        ER_PARAGRAPH.set(" ");
        ER_COMMAND.set(" ");
        ER_FILE.set(" ");
        ER_DETAIL.set(" ");
    }

    private void selectFunction() {
        respond(task.receive(Maps.BI00A, BI00AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            MI_SELECTION.set(MENUSELI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            MI_SELECTION.set(" ");
        } else {
            ER_PARAGRAPH.set("SELECT-FUNCTION");
            ER_COMMAND.set("RECEIVE MAP BI00A");
            cicsFailure();
        }
        MI_SELECTION.cleanInput();
        PT_INDEX.set(1);
        while (PT_INDEX.integer() <= 8 && !eq(PT_KEY.at(PT_INDEX, 9), MI_SELECTION)) {
            PT_INDEX.add(1);
        }
        if (PT_INDEX.integer() > 8) {
            ED_MSG_ID.set("BI001E");
            formatMessage();
            WS_SELECTION_FLAG.set("W"); // WS-SELECTION-WRONG
            WS_SEND_MODE.set("D"); // WS-SEND-DATA
            sendMenu();
        } else {
            startFunction();
        }
    }

    private void startFunction() {
        WS_TARGET_PROGRAM.set(PT_PROGRAM.at(PT_INDEX, 9));
        CA_KEYS.initialize();
        CA_COUNTERS.initialize();
        CA_LINK.initialize();
        CA_PAGING.initialize();
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        task.transfer(WS_TARGET_PROGRAM, BIVCCOMM);
        ER_PARAGRAPH.set("START-FUNCTION");
        concatenate(ER_COMMAND, null, "XCTL ", WS_TARGET_PROGRAM);
        cicsFailure();
    }

    private void endSession() {
        ED_MSG_ID.set("BI003I");
        formatMessage();
        WS_END_TEXT.set(WS_MESSAGE);
        WS_END_LENGTH.set(length(trimTrailing(WS_END_TEXT)));
        respond(task.sendText(WS_END_TEXT, WS_END_LENGTH));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("END-SESSION");
            ER_COMMAND.set("SEND TEXT");
            cicsFailure();
        }
        task.finish(null, null);
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SELECTION_FLAG.set("R"); // WS-SELECTION-RIGHT
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendMenu();
    }

    private void sendMenu() {
        BI00AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        MENUSELI.set(MI_SELECTION);
        MSGLINEI.set(WS_MESSAGE);
        if (eq(WS_SELECTION_FLAG, "W")) {
            MENUSELA.set(AT_UNPROT_BRT_FSET);
        } else {
            MENUSELA.set(AT_UNPROT_FSET);
        }
        MENUSELL.set(AT_CURSOR_LENGTH);
        CA_INPUT.part(1, WS_MENU_INPUT.width).set(WS_MENU_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI00A, BI00AI, true, false));
        } else {
            respond(task.send(Maps.BI00A, BI00AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-MENU");
            ER_COMMAND.set("SEND MAP BI00A");
            cicsFailure();
        }
    }

    private void formatMessage() {
        ED_VALUES.set(" ");
        ED_FUNCTION.set("M"); // ED-FORMAT-MESSAGE
        callEditServices();
        WS_MESSAGE.set(ED_MSG_LINE);
    }

    private void callEditServices() {
        edit();
    }

    private void cicsFailure() {
        ER_KIND.set("C"); // ER-KIND-CICS
        ER_RESP.set(WS_RESP);
        ER_RESP2.set(WS_RESP2);
        leaveForErrorHandler();
    }

    private void fileFailure() {
        ER_KIND.set("F"); // ER-KIND-FILE
        ER_RESP.set(WS_RESP);
        ER_RESP2.set(WS_RESP2);
        leaveForErrorHandler();
    }

    private void leaveForErrorHandler() {
        ER_PROGRAM.set(WS_PROGRAM);
        ER_FUNCTION.set(WS_FUNCTION);
        ER_TRANSID.set(EIBTRNID);
        ER_TERMID.set(EIBTRMID);
        respond(task.rollback());
        if (eq(WS_RESP, Cics.NORMAL)) {
            ER_ROLLBACK.set("Y"); // ER-ROLLED-BACK
        }
        task.transfer("BIVE00", BIVCERR);
    }
}
