package inn;

// BIVO03 - Reservation list
final class Bivo03 extends Program {

    final Field WS_ST_IX = display(6727, 3, 3, 0, false);

    final Field BI03AI = text(6730, 1588);
    final Field HDDATEI = text(6747, 10);
    final Field GUESTNOL = binary(6757, 2, 4, 0, true);
    final Field GUESTNOA = text(6759, 1);
    final Field GUESTNOI = text(6762, 6);
    final Field GNAMEI = text(6773, 46);
    final Field ARRIVALL = binary(6819, 2, 4, 0, true);
    final Field ARRIVALA = text(6821, 1);
    final Field ARRIVALI = text(6824, 10);
    final Field STATUSL = binary(6834, 2, 4, 0, true);
    final Field STATUSA = text(6836, 1);
    final Field STATUSI = text(6839, 1);
    final Field PAGENOI = text(8201, 8);
    final Field MOREI = text(8214, 20);
    final Field MSGLINEI = text(8239, 79);

    final Field WS_PROGRAM = text(8318, 8);

    final Field WS_FUNCTION = text(8326, 3);

    final Field WS_SCREEN_ID = text(8329, 5);

    final Field WS_PAGE_SIZE = display(8334, 2, 2, 0, false);

    final Field WS_TS_QUEUE = text(8336, 8);
    final Field WS_TS_PREFIX = text(8336, 4);
    final Field WS_TS_TERMID = text(8340, 4);

    final Field WS_TS_LENGTH = binary(8344, 2, 4, 0, true);

    final Field WS_TS_ITEM = binary(8346, 2, 4, 0, true);

    final Field WS_TS_RECORD = text(8348, 123);
    final Field TS_MODE = text(8348, 1);
    final Field TS_GUEST_NO = display(8349, 6, 6, 0, false);
    final Field TS_ARRIVAL = display(8355, 8, 8, 0, false);
    final Field TS_STATUS = text(8363, 1);
    final Field TS_TYPED_GUESTNO = text(8364, 6);
    final Field TS_TYPED_ARRIVAL = text(8370, 10);
    final Field TS_GNAME = text(8380, 46);
    final Field TS_PAGE_NO = display(8426, 3, 3, 0, false);
    final Field TS_FIRST_KEY = text(8429, 21);
    final Field TS_LAST_KEY = text(8450, 21);

    final Field WS_LIST_INPUT = text(8471, 926);
    final Field LI_FIELDS = text(8471, 29);
    final Field LI_GUESTNO = text(8471, 6);
    final Field LI_ARRIVAL = text(8477, 10);
    final Field LI_STATUS = text(8487, 1);
    final Field LI_SEL = text(8488, 1);
    final Field LI_LISTED = text(8500, 17);
    final Field LI_LISTED_GUESTNO = text(8500, 6);
    final Field LI_LISTED_ARRIVAL = text(8506, 10);
    final Field LI_LISTED_STATUS = text(8516, 1);
    final Field LI_GNAME = text(8517, 46);
    final Field LI_LINES = display(8563, 2, 2, 0, false);
    final Field LI_LINE = text(8565, 67);
    final Field LI_RESNO = text(8565, 7);
    final Field LI_NAME = text(8572, 22);
    final Field LI_TYPE = text(8594, 3);
    final Field LI_ARR = text(8597, 10);
    final Field LI_DEP = text(8607, 10);
    final Field LI_GUESTS = text(8617, 1);
    final Field LI_ROOM = text(8618, 3);
    final Field LI_STAT = text(8621, 11);
    final Field LI_PAGE = text(9369, 8);
    final Field LI_MORE = text(9377, 20);
    final Field WS_FETCH_COUNT = display(9397, 2, 2, 0, false);
    final Field FR_LINE = text(9399, 67);
    final Field FR_RESNO = text(9399, 7);
    final Field FR_NAME = text(9406, 22);
    final Field FR_TYPE = text(9428, 3);
    final Field FR_ARR = text(9431, 10);
    final Field FR_DEP = text(9441, 10);
    final Field FR_GUESTS = text(9451, 1);
    final Field FR_ROOM = text(9452, 3);
    final Field FR_STAT = text(9455, 11);
    final Field FR_KEY = text(9466, 21);
    final Field WS_STATUS_CODE = text(10543, 1);
    final Field WS_STATUS_NAME = text(10544, 11);
    final Field WS_BUSINESS_DATE = display(10603, 8, 8, 0, false);
    final Field WS_IX = display(10611, 2, 2, 0, false);
    final Field WS_FROM = display(10613, 2, 2, 0, false);
    final Field WS_SEL_COUNT = display(10615, 2, 2, 0, false);
    final Field WS_SEL_LINE = display(10617, 2, 2, 0, false);
    final Field WS_BAD_LINE = display(10619, 2, 2, 0, false);
    final Field WS_ERROR_LINE = display(10621, 2, 2, 0, false);
    final Field WS_PAGE_EDIT = edited(10623, 3, "ZZ9");
    final Field WS_RESNO_EDIT = display(10626, 7, 7, 0, false);
    final Field WS_ROOM_EDIT = display(10633, 3, 3, 0, false);
    final Field WS_GUESTS_EDIT = display(10636, 1, 1, 0, false);
    final Field WS_MORE_BACK = text(10637, 1);
    final Field WS_MORE_FORWARD = text(10638, 1);
    final Field WS_DATE_NUMBER = display(10639, 8, 8, 0, false);
    final Field WS_DATE_YEAR = text(10639, 4);
    final Field WS_DATE_MONTH = text(10643, 2);
    final Field WS_DATE_DAY = text(10645, 2);
    final Field WS_DATE_SHOWN = text(10647, 10);
    final Field WS_NUM_TEXT = text(10657, 7);
    final Field WS_NUM_DIGITS = display(10664, 2, 2, 0, false);
    final Field WS_NUM_SPACES = display(10666, 2, 2, 0, false);
    final Field WS_NUM_VALUE = display(10668, 7, 7, 0, false);
    final Field WS_NUM_FLAG = text(10675, 1);
    final Field WS_SEND_MODE = text(10676, 1);
    final Field WS_ERROR_FIELD = text(10677, 1);
    final Field WS_QUEUE_STATE = text(10678, 1);
    final Field WS_EDGE_RULE = text(10679, 1);
    final Field WS_ROW_SELECTED = text(10680, 1);

    final Field WS_DATE_TEXT = text(10681, 10);

    final Field WS_MESSAGE = text(10691, 79);
    final Field WS_BROWSE_FILE = text(10770, 8);
    final Field WS_BROWSE_KEY = text(10778, 21);
    final Field WS_EDGE_KEY = text(10799, 21);
    final Field WS_ROW_KEY = text(10820, 21);
    final Field WS_START_P1 = text(10841, 21);
    final Field WS_START_P1_GUEST = display(10841, 6, 6, 0, false);
    final Field WS_START_P2 = text(10862, 15);
    final Field WS_START_P2_ARRIVAL = display(10862, 8, 8, 0, false);
    final Field WS_BROWSE_OPEN = text(10877, 1);
    final Field WS_BROWSE_END = text(10878, 1);
    final Field MR_SEL_L = binary(6840, 2, 4, 0, true);
    final Field MR_SEL_A = text(6842, 1);
    final Field MR_SEL = text(6845, 1);
    final Field MR_RES_A = text(6848, 1);
    final Field MR_RES = text(6851, 7);
    final Field MR_NAM_A = text(6860, 1);
    final Field MR_NAM = text(6863, 22);
    final Field MR_TYP_A = text(6887, 1);
    final Field MR_TYP = text(6890, 3);
    final Field MR_ARR_A = text(6895, 1);
    final Field MR_ARR = text(6898, 10);
    final Field MR_DEP_A = text(6910, 1);
    final Field MR_DEP = text(6913, 10);
    final Field MR_GST_A = text(6925, 1);
    final Field MR_GST = text(6928, 1);
    final Field MR_ROM_A = text(6931, 1);
    final Field MR_ROM = text(6934, 3);
    final Field MR_STA_A = text(6939, 1);
    final Field MR_STA = text(6942, 11);

    Bivo03(Cics task) {
        super(task, 10879);
        zeroField(WS_ST_IX);
        WS_PROGRAM.set("BIVO03");
        WS_FUNCTION.set("F03");
        WS_SCREEN_ID.set("BI03A");
        zeroField(WS_PAGE_SIZE);
        WS_PAGE_SIZE.set(12);
        WS_TS_PREFIX.set("BIVQ");
        zeroField(WS_TS_LENGTH);
        zeroField(WS_TS_ITEM);
        WS_TS_ITEM.set(1);
        zeroField(TS_GUEST_NO);
        zeroField(TS_ARRIVAL);
        zeroField(TS_PAGE_NO);
        zeroField(LI_LINES);
        zeroField(WS_FETCH_COUNT);
        text(10543, 12).set("BBooked");
        text(10555, 12).set("IChecked in");
        text(10567, 12).set("OChecked out");
        text(10579, 12).set("CCanceled");
        text(10591, 12).set("NNo-show");
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_IX);
        zeroField(WS_FROM);
        zeroField(WS_SEL_COUNT);
        zeroField(WS_SEL_LINE);
        zeroField(WS_BAD_LINE);
        zeroField(WS_ERROR_LINE);
        zeroField(WS_RESNO_EDIT);
        zeroField(WS_ROOM_EDIT);
        zeroField(WS_GUESTS_EDIT);
        zeroField(WS_DATE_NUMBER);
        zeroField(WS_NUM_DIGITS);
        zeroField(WS_NUM_SPACES);
        zeroField(WS_NUM_VALUE);
        zeroField(WS_START_P1_GUEST);
        zeroField(display(10847, 15, 15, 0, false));
        display(10847, 15, 15, 0, false).set(0);
        zeroField(WS_START_P2_ARRIVAL);
        zeroField(display(10870, 7, 7, 0, false));
        display(10870, 7, 7, 0, false).set(0);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
    }

    @Override
    void run() {
        listMain();
    }

    private void listMain() {
        // The task boundary installs BIVE00 as the abend exit.
        if (eq(EIBCALEN, BIVCCOMM.width)) {
            BIVCCOMM.set(DFHCOMMAREA.part(1, BIVCCOMM.width));
        } else {
            BIVCCOMM.initialize();
        }
        WS_TS_TERMID.set(EIBTRMID);
        readControl();
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_MESSAGE.set(" ");
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            startList();
        } else if (eq(CA_PROGRAM, "BIVO02") && eq(CA_RETURN_FUNCTION, WS_FUNCTION)) {
            resumeList();
        } else if (!eq(CA_PROGRAM, WS_PROGRAM)) {
            startList();
        } else {
            WS_LIST_INPUT.set(CA_INPUT.part(1, WS_LIST_INPUT.width));
            setContext();
            if (eq(task.aid, "ENTER")) {
                checkEntries();
            } else if (eq(task.aid, "F3")) {
                returnToMenu();
            } else if (eq(task.aid, "F7")) {
                pageBack();
            } else if (eq(task.aid, "F8")) {
                pageForward();
            } else if (eq(task.aid, "F12")) {
                clearScreen();
            } else {
                rejectKey();
            }
        }
        task.finish("BV03", BIVCCOMM);
        ER_PARAGRAPH.set("LIST-MAIN");
        ER_COMMAND.set("RETURN TRANSID BV03");
        cicsFailure();
    }

    private void startList() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        setContext();
        clearScreen();
    }

    // Reload the selection and its page edge from BIVQ after the F02 inquiry.
    private void resumeList() {
        setContext();
        CA_RETURN_FUNCTION.set(" ");
        CA_LINK_ACTION.set(" ");
        CA_RETURN_PAGE.set(0);
        WS_LIST_INPUT.initialize();
        readQueue();
        if (eq(WS_QUEUE_STATE, "M")) {
            clearScreen();
        } else {
            LI_GUESTNO.set(TS_TYPED_GUESTNO);
            LI_LISTED_GUESTNO.set(TS_TYPED_GUESTNO);
            LI_ARRIVAL.set(TS_TYPED_ARRIVAL);
            LI_LISTED_ARRIVAL.set(TS_TYPED_ARRIVAL);
            LI_STATUS.set(TS_STATUS);
            LI_LISTED_STATUS.set(TS_STATUS);
            LI_GNAME.set(TS_GNAME);
            WS_EDGE_KEY.set(TS_FIRST_KEY);
            WS_EDGE_RULE.set("I"); // WS-EDGE-INCLUDED
            fetchForward();
            if (eq(WS_FETCH_COUNT, 0)) {
                listFirstPage();
            } else {
                showForwardPage();
                writeQueue();
            }
            WS_SEND_MODE.set("E"); // WS-SEND-ERASE
            sendScreen();
        }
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

    private void returnToMenu() {
        deleteQueue();
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        CA_PAGE_PATH.set(" ");
        CA_PAGE_NO.set(0);
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void clearScreen() {
        deleteQueue();
        WS_LIST_INPUT.initialize();
        CA_PAGE_NO.set(0);
        CA_RES_NO.set(0);
        CA_PAGE_PATH.set(" ");
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void receiveScreen() {
        respond(task.receive(Maps.BI03A, BI03AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            LI_GUESTNO.set(GUESTNOI);
            LI_ARRIVAL.set(ARRIVALI);
            LI_STATUS.set(STATUSI);
            for (WS_IX.set(1); cmp(WS_IX, WS_PAGE_SIZE) <= 0; WS_IX.add(1)) {
                LI_SEL.at(WS_IX, 1).set(MR_SEL.at(WS_IX, 113));
            }
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            LI_FIELDS.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI03A");
            cicsFailure();
        }
        LI_FIELDS.cleanInput();
        LI_FIELDS.set(upperCase(LI_FIELDS));
    }

    private void sendScreen() {
        BI03AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        GUESTNOI.set(LI_GUESTNO);
        GNAMEI.set(LI_GNAME);
        ARRIVALI.set(LI_ARRIVAL);
        STATUSI.set(LI_STATUS);
        GUESTNOA.set(AT_UNPROT_FSET);
        ARRIVALA.set(AT_UNPROT_FSET);
        STATUSA.set(AT_UNPROT_FSET);
        for (WS_IX.set(1); cmp(WS_IX, WS_PAGE_SIZE) <= 0; WS_IX.add(1)) {
            sendLine();
        }
        PAGENOI.set(LI_PAGE);
        MOREI.set(LI_MORE);
        setCursor();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_LIST_INPUT.width).set(WS_LIST_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI03A, BI03AI, true, false));
        } else {
            respond(task.send(Maps.BI03A, BI03AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI03A");
            cicsFailure();
        }
    }

    private void sendLine() {
        if (cmp(WS_IX, LI_LINES) > 0) {
            MR_SEL.at(WS_IX, 113).set(" ");
            MR_RES.at(WS_IX, 113).set(" ");
            MR_NAM.at(WS_IX, 113).set(" ");
            MR_TYP.at(WS_IX, 113).set(" ");
            MR_ARR.at(WS_IX, 113).set(" ");
            MR_DEP.at(WS_IX, 113).set(" ");
            MR_GST.at(WS_IX, 113).set(" ");
            MR_ROM.at(WS_IX, 113).set(" ");
            MR_STA.at(WS_IX, 113).set(" ");
            MR_SEL_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_RES_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_NAM_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_TYP_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_ARR_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_DEP_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_GST_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_ROM_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
            MR_STA_A.at(WS_IX, 113).set(AT_ASKIP_DRK);
        } else {
            MR_SEL.at(WS_IX, 113).set(LI_SEL.at(WS_IX, 1));
            MR_RES.at(WS_IX, 113).set(LI_RESNO.at(WS_IX, 67));
            MR_NAM.at(WS_IX, 113).set(LI_NAME.at(WS_IX, 67));
            MR_TYP.at(WS_IX, 113).set(LI_TYPE.at(WS_IX, 67));
            MR_ARR.at(WS_IX, 113).set(LI_ARR.at(WS_IX, 67));
            MR_DEP.at(WS_IX, 113).set(LI_DEP.at(WS_IX, 67));
            MR_GST.at(WS_IX, 113).set(LI_GUESTS.at(WS_IX, 67));
            MR_ROM.at(WS_IX, 113).set(LI_ROOM.at(WS_IX, 67));
            MR_STA.at(WS_IX, 113).set(LI_STAT.at(WS_IX, 67));
            MR_SEL_A.at(WS_IX, 113).set(AT_UNPROT_FSET);
            MR_RES_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_NAM_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_TYP_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_ARR_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_DEP_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_GST_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_ROM_A.at(WS_IX, 113).set(AT_ASKIP);
            MR_STA_A.at(WS_IX, 113).set(AT_ASKIP);
        }
    }

    private void setCursor() {
        if (eq(WS_ERROR_FIELD, "A")) {
            ARRIVALA.set(AT_UNPROT_BRT_FSET);
            ARRIVALL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "S")) {
            STATUSA.set(AT_UNPROT_BRT_FSET);
            STATUSL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "L")) {
            MR_SEL_A.at(WS_ERROR_LINE, 113).set(AT_UNPROT_BRT_FSET);
            MR_SEL_L.at(WS_ERROR_LINE, 113).set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            GUESTNOA.set(AT_UNPROT_BRT_FSET);
            GUESTNOL.set(AT_CURSOR_LENGTH);
        } else {
            GUESTNOL.set(AT_CURSOR_LENGTH);
        }
    }

    private void checkEntries() {
        receiveScreen();
        WS_SEL_COUNT.set(0);
        for (WS_IX.set(1); cmp(WS_IX, LI_LINES) <= 0; WS_IX.add(1)) {
            if (!eq(LI_SEL.at(WS_IX, 1), " ")) {
                WS_SEL_COUNT.add(1);
            }
        }
        if (cmp(CA_PAGE_NO, 0) > 0 && cmp(WS_SEL_COUNT, 0) > 0 && eq(LI_GUESTNO, LI_LISTED_GUESTNO) && eq(LI_ARRIVAL, LI_LISTED_ARRIVAL) && eq(LI_STATUS, LI_LISTED_STATUS)) {
            checkSelection();
        } else {
            checkSelectionFields();
            if (eq(WS_ERROR_FIELD, " ")) {
                startNewList();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkSelectionFields() {
        if (eq(LI_GUESTNO, " ") == eq(LI_ARRIVAL, " ")) {
            ED_MSG_ID.set("BI301E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else if (!eq(LI_GUESTNO, " ")) {
            checkGuest();
        } else {
            checkArrival();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            if (!eq(LI_STATUS, " ") && !eq(LI_STATUS, "B") && !eq(LI_STATUS, "I") && !eq(LI_STATUS, "O") && !eq(LI_STATUS, "C") && !eq(LI_STATUS, "N")) {
                ED_MSG_ID.set("BI302E");
                formatMessage();
                WS_ERROR_FIELD.set("S"); // WS-ERROR-STATUS
            }
        }
    }

    private void checkGuest() {
        WS_NUM_TEXT.set(LI_GUESTNO);
        parseNumber();
        if (!eq(WS_NUM_FLAG, "G") || cmp(WS_NUM_VALUE, 999999) > 0) {
            ED_MSG_ID.set("BI025E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else {
            GST_NUMBER.set(WS_NUM_VALUE);
            readGuest();
            if (eq(WS_RESP, Cics.NOTFND)) {
                ED_MSG_ID.set("BI012E");
                formatMessage();
                WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
            } else {
                TS_MODE.set("G"); // TS-BY-GUEST
                TS_GUEST_NO.set(GST_NUMBER);
                TS_ARRIVAL.set(0);
                TS_GNAME.set(" ");
                concatenate(TS_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
            }
        }
    }

    private void checkArrival() {
        ED_DATE_TEXT.set(LI_ARRIVAL);
        ED_FUNCTION.set("T"); // ED-DATE-TO-NUMBER
        callEditServices();
        if (eq(ED_RC, 0)) {
            TS_MODE.set("D"); // TS-BY-DATE
            TS_GUEST_NO.set(0);
            TS_ARRIVAL.set(ED_DATE);
            TS_GNAME.set(" ");
        } else {
            ED_MSG_ID.set("BI006E");
            formatMessage();
            WS_ERROR_FIELD.set("A"); // WS-ERROR-ARRIVAL
        }
    }

    private void startNewList() {
        TS_STATUS.set(LI_STATUS);
        TS_TYPED_GUESTNO.set(LI_GUESTNO);
        LI_LISTED_GUESTNO.set(LI_GUESTNO);
        TS_TYPED_ARRIVAL.set(LI_ARRIVAL);
        LI_LISTED_ARRIVAL.set(LI_ARRIVAL);
        LI_LISTED_STATUS.set(LI_STATUS);
        LI_GNAME.set(TS_GNAME);
        TS_PAGE_NO.set(0);
        listFirstPage();
    }

    private void listFirstPage() {
        deleteQueue();
        TS_PAGE_NO.set(0);
        if (eq(TS_MODE, "G")) {
            WS_START_P1_GUEST.set(TS_GUEST_NO);
            WS_EDGE_KEY.set(WS_START_P1);
        } else {
            WS_START_P2_ARRIVAL.set(TS_ARRIVAL);
            WS_EDGE_KEY.set(WS_START_P2);
        }
        WS_EDGE_RULE.set("I"); // WS-EDGE-INCLUDED
        fetchForward();
        if (eq(WS_FETCH_COUNT, 0)) {
            clearLines();
            CA_PAGE_NO.set(0);
            ED_MSG_ID.set("BI303W");
            formatMessage();
        } else {
            showForwardPage();
            writeQueue();
        }
    }

    private void checkSelection() {
        WS_SEL_COUNT.set(0);
        WS_SEL_LINE.set(0);
        WS_BAD_LINE.set(0);
        for (WS_IX.set(1); cmp(WS_IX, LI_LINES) <= 0; WS_IX.add(1)) {
            if (eq(LI_SEL.at(WS_IX, 1), " ")) {
                // Continue.
            } else if (eq(LI_SEL.at(WS_IX, 1), "S")) {
                WS_SEL_COUNT.add(1);
                if (eq(WS_SEL_LINE, 0)) {
                    WS_SEL_LINE.set(WS_IX);
                }
            } else {
                if (eq(WS_BAD_LINE, 0)) {
                    WS_BAD_LINE.set(WS_IX);
                }
            }
        }
        if (cmp(WS_BAD_LINE, 0) > 0) {
            ED_MSG_ID.set("BI306E");
            formatMessage();
            WS_ERROR_FIELD.set("L"); // WS-ERROR-SELECTION
            WS_ERROR_LINE.set(WS_BAD_LINE);
        } else if (cmp(WS_SEL_COUNT, 1) > 0) {
            ED_MSG_ID.set("BI305E");
            formatMessage();
            WS_ERROR_FIELD.set("L"); // WS-ERROR-SELECTION
            WS_ERROR_LINE.set(WS_SEL_LINE);
        } else {
            openReservation();
        }
    }

    private void openReservation() {
        WS_RESNO_EDIT.set(LI_RESNO.at(WS_SEL_LINE, 67));
        CA_RES_NO.set(WS_RESNO_EDIT);
        CA_LINK_ACTION.set("I");
        CA_RETURN_FUNCTION.set("F03");
        CA_RETURN_PAGE.set(CA_PAGE_NO);
        CA_RETURN_INPUT.set(LI_LISTED);
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        task.transfer("BIVO02", BIVCCOMM);
        ER_PARAGRAPH.set("OPEN-RESERVATION");
        ER_COMMAND.set("XCTL BIVO02");
        cicsFailure();
    }

    private void pageForward() {
        receiveScreen();
        readQueue();
        if (eq(CA_PAGE_NO, 0) || eq(WS_QUEUE_STATE, "M")) {
            ED_MSG_ID.set("BI015W");
            formatMessage();
        } else {
            restoreListed();
            WS_EDGE_KEY.set(TS_LAST_KEY);
            WS_EDGE_RULE.set("X"); // WS-EDGE-EXCLUDED
            fetchForward();
            if (eq(WS_FETCH_COUNT, 0)) {
                ED_MSG_ID.set("BI015W");
                formatMessage();
            } else {
                TS_PAGE_NO.add(1);
                showForwardPage();
                writeQueue();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void pageBack() {
        receiveScreen();
        readQueue();
        if (eq(CA_PAGE_NO, 0) || eq(WS_QUEUE_STATE, "M")) {
            ED_MSG_ID.set("BI014W");
            formatMessage();
        } else {
            restoreListed();
            WS_EDGE_KEY.set(TS_FIRST_KEY);
            fetchBackward();
            if (eq(WS_FETCH_COUNT, 0)) {
                ED_MSG_ID.set("BI014W");
                formatMessage();
            } else if (cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) < 0) {
                listFirstPage();
            } else {
                showBackwardPage();
                writeQueue();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void restoreListed() {
        LI_GUESTNO.set(LI_LISTED_GUESTNO);
        LI_ARRIVAL.set(LI_LISTED_ARRIVAL);
        LI_STATUS.set(LI_LISTED_STATUS);
    }

    private void showForwardPage() {
        if (eq(TS_PAGE_NO, 0)) {
            TS_PAGE_NO.set(1);
        }
        clearLines();
        for (WS_IX.set(1); !(cmp(WS_IX, WS_FETCH_COUNT) > 0 || cmp(WS_IX, WS_PAGE_SIZE) > 0); WS_IX.add(1)) {
            LI_LINE.at(WS_IX, 67).set(FR_LINE.at(WS_IX, 88));
            LI_LINES.set(WS_IX);
        }
        TS_FIRST_KEY.set(FR_KEY.at(1, 88));
        TS_LAST_KEY.set(FR_KEY.at(LI_LINES, 88));
        WS_MORE_BACK.set("N");
        WS_MORE_FORWARD.set("N");
        if (cmp(TS_PAGE_NO, 1) > 0) {
            WS_MORE_BACK.set("Y"); // WS-HAS-PREVIOUS
        }
        if (cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0) {
            WS_MORE_FORWARD.set("Y"); // WS-HAS-NEXT
        }
        showPageState();
    }

    private void showBackwardPage() {
        clearLines();
        WS_FROM.set(WS_PAGE_SIZE);
        for (WS_IX.set(1); cmp(WS_IX, WS_PAGE_SIZE) <= 0; WS_IX.add(1)) {
            LI_LINE.at(WS_IX, 67).set(FR_LINE.at(WS_FROM, 88));
            WS_FROM.subtract(1);
        }
        LI_LINES.set(WS_PAGE_SIZE);
        TS_FIRST_KEY.set(FR_KEY.at(WS_PAGE_SIZE, 88));
        TS_LAST_KEY.set(FR_KEY.at(1, 88));
        WS_MORE_FORWARD.set("Y"); // WS-HAS-NEXT
        WS_MORE_BACK.set("N");
        if (cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0) {
            WS_MORE_BACK.set("Y"); // WS-HAS-PREVIOUS
            if (cmp(TS_PAGE_NO, 2) > 0) {
                TS_PAGE_NO.subtract(1);
            } else {
                TS_PAGE_NO.set(2);
            }
        } else {
            TS_PAGE_NO.set(1);
        }
        showPageState();
    }

    private void showPageState() {
        CA_PAGE_NO.set(TS_PAGE_NO);
        WS_PAGE_EDIT.set(TS_PAGE_NO);
        LI_PAGE.set(" ");
        LI_MORE.set(" ");
        concatenate(LI_PAGE, null, "Page ", trim(WS_PAGE_EDIT));
        if (eq(WS_MORE_BACK, "Y") && eq(WS_MORE_FORWARD, "Y")) {
            LI_MORE.set("More: F7 F8");
        } else if (eq(WS_MORE_BACK, "Y")) {
            LI_MORE.set("More: F7");
        } else if (eq(WS_MORE_FORWARD, "Y")) {
            LI_MORE.set("More: F8");
        }
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(trim(WS_PAGE_EDIT));
        ED_MSG_ID.set("BI304I");
        formatMessageValues();
    }

    private void clearLines() {
        LI_PAGE.set(" ");
        LI_MORE.set(" ");
        for (WS_IX.set(1); cmp(WS_IX, WS_PAGE_SIZE) <= 0; WS_IX.add(1)) {
            LI_LINE.at(WS_IX, 67).set(" ");
            LI_SEL.at(WS_IX, 1).set(" ");
        }
        LI_LINES.set(0);
    }

    private void choosePath() {
        if (eq(TS_MODE, "G")) {
            WS_BROWSE_FILE.set("BIRSVP1");
        } else {
            WS_BROWSE_FILE.set("BIRSVP2");
        }
        CA_PAGE_PATH.set(WS_BROWSE_FILE);
    }

    private void fetchForward() {
        WS_FETCH_COUNT.set(0);
        GST_NUMBER.set(0);
        choosePath();
        WS_BROWSE_KEY.set(WS_EDGE_KEY);
        startBrowse();
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse(WS_BROWSE_FILE, BIRSV_REC, WS_BROWSE_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                setRowKey();
                if (cmp(WS_ROW_KEY, WS_EDGE_KEY) < 0) {
                    // Continue.
                } else if (eq(WS_ROW_KEY, WS_EDGE_KEY) && eq(WS_EDGE_RULE, "X")) {
                    // Continue.
                } else if (!eq(WS_ROW_SELECTED, "Y")) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    takeRow();
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_PARAGRAPH.set("FETCH-FORWARD");
                ER_COMMAND.set("READNEXT");
                ER_FILE.set(WS_BROWSE_FILE);
                ER_RIDFLD.set(WS_BROWSE_KEY);
                fileFailure();
            }
        }
        endBrowse();
    }

    // The edge itself belongs to the current page. Skip it and any later key.
    private void fetchBackward() {
        WS_FETCH_COUNT.set(0);
        GST_NUMBER.set(0);
        choosePath();
        WS_BROWSE_KEY.set(WS_EDGE_KEY);
        startBrowse();
        if (eq(WS_BROWSE_OPEN, "N")) {
            WS_BROWSE_KEY.set(HIGH);
            startBrowse();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse(WS_BROWSE_FILE, BIRSV_REC, WS_BROWSE_KEY, true));
            if (eq(WS_RESP, Cics.NORMAL)) {
                setRowKey();
                if (cmp(WS_ROW_KEY, WS_EDGE_KEY) >= 0) {
                    // Continue.
                } else if (!eq(WS_ROW_SELECTED, "Y")) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    takeRow();
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_PARAGRAPH.set("FETCH-BACKWARD");
                ER_COMMAND.set("READPREV");
                ER_FILE.set(WS_BROWSE_FILE);
                ER_RIDFLD.set(WS_BROWSE_KEY);
                fileFailure();
            }
        }
        endBrowse();
    }

    private void startBrowse() {
        respond(task.startBrowse(WS_BROWSE_FILE, WS_BROWSE_KEY, 0));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("START-BROWSE");
            ER_COMMAND.set("STARTBR");
            ER_FILE.set(WS_BROWSE_FILE);
            ER_RIDFLD.set(WS_BROWSE_KEY);
            fileFailure();
        }
    }

    private void endBrowse() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse(WS_BROWSE_FILE));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("END-BROWSE");
                ER_COMMAND.set("ENDBR");
                ER_FILE.set(WS_BROWSE_FILE);
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
    }

    private void setRowKey() {
        WS_ROW_KEY.set(" ");
        WS_ROW_SELECTED.set("N");
        if (eq(TS_MODE, "G")) {
            WS_ROW_KEY.set(RSV_P1_KEY);
            if (eq(RSV_GUEST, TS_GUEST_NO)) {
                WS_ROW_SELECTED.set("Y"); // WS-ROW-IN-SELECTION
            }
        } else {
            WS_ROW_KEY.set(RSV_P2_KEY);
            if (eq(RSV_ARRIVAL, TS_ARRIVAL)) {
                WS_ROW_SELECTED.set("Y"); // WS-ROW-IN-SELECTION
            }
        }
    }

    private void takeRow() {
        if (eq(TS_STATUS, " ") || eq(TS_STATUS, RSV_STATUS)) {
            WS_FETCH_COUNT.add(1);
            keepRow();
            if (cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            }
        }
    }

    private void keepRow() {
        FR_LINE.at(WS_FETCH_COUNT, 88).set(" ");
        FR_KEY.at(WS_FETCH_COUNT, 88).set(WS_ROW_KEY);
        WS_RESNO_EDIT.set(RSV_NUMBER);
        FR_RESNO.at(WS_FETCH_COUNT, 88).set(WS_RESNO_EDIT);
        if (!eq(RSV_GUEST, GST_NUMBER)) {
            GST_NUMBER.set(RSV_GUEST);
            readGuest();
            if (eq(WS_RESP, Cics.NOTFND)) {
                ER_PARAGRAPH.set("KEEP-ROW");
                ER_COMMAND.set("READ BIGST");
                ER_FILE.set("BIGST");
                ER_RIDFLD.set(GST_NUMBER);
                ER_DETAIL.set("GUEST OF RESERVATION IS MISSING");
                leaveForErrorHandler();
            }
        }
        concatenate(FR_NAME.at(WS_FETCH_COUNT, 88), null, trim(GST_LAST), ", ", trim(GST_FIRST));
        FR_TYPE.at(WS_FETCH_COUNT, 88).set(RSV_TYPE);
        WS_DATE_NUMBER.set(RSV_ARRIVAL);
        formatDate();
        FR_ARR.at(WS_FETCH_COUNT, 88).set(WS_DATE_SHOWN);
        WS_DATE_NUMBER.set(RSV_DEPART);
        formatDate();
        FR_DEP.at(WS_FETCH_COUNT, 88).set(WS_DATE_SHOWN);
        WS_GUESTS_EDIT.set(RSV_GUESTS);
        FR_GUESTS.at(WS_FETCH_COUNT, 88).set(WS_GUESTS_EDIT);
        if (!eq(RSV_ROOM, 0)) {
            WS_ROOM_EDIT.set(RSV_ROOM);
            FR_ROOM.at(WS_FETCH_COUNT, 88).set(WS_ROOM_EDIT);
        }
        WS_ST_IX.set(1);
        while (WS_ST_IX.integer() <= 5 && !eq(WS_STATUS_CODE.at(WS_ST_IX, 12), RSV_STATUS)) {
            WS_ST_IX.add(1);
        }
        if (WS_ST_IX.integer() > 5) {
            FR_STAT.at(WS_FETCH_COUNT, 88).set(RSV_STATUS);
        } else {
            FR_STAT.at(WS_FETCH_COUNT, 88).set(WS_STATUS_NAME.at(WS_ST_IX, 12));
        }
    }

    private void formatDate() {
        WS_DATE_SHOWN.set(" ");
        if (!eq(WS_DATE_NUMBER, 0)) {
            concatenate(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    private void readGuest() {
        respond(task.read("BIGST", BIGST_REC, GST_NUMBER, false));
        if (!eq(WS_RESP, Cics.NORMAL) && !eq(WS_RESP, Cics.NOTFND)) {
            ER_PARAGRAPH.set("READ-GUEST");
            ER_COMMAND.set("READ BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            fileFailure();
        }
    }

    private void readQueue() {
        WS_TS_LENGTH.set(WS_TS_RECORD.width);
        respond(task.readQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, WS_TS_LENGTH));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_QUEUE_STATE.set("F"); // WS-QUEUE-FOUND
        } else if (eq(WS_RESP, Cics.QIDERR) || eq(WS_RESP, Cics.ITEMERR)) {
            WS_QUEUE_STATE.set("M"); // WS-QUEUE-MISSING
            CA_PAGE_NO.set(0);
        } else {
            ER_PARAGRAPH.set("READ-QUEUE");
            ER_COMMAND.set("READQ TS BIVQ");
            cicsFailure();
        }
    }

    private void writeQueue() {
        respond(task.writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, true));
        if (eq(WS_RESP, Cics.QIDERR) || eq(WS_RESP, Cics.ITEMERR)) {
            respond(task.writeQueue(WS_TS_QUEUE, WS_TS_RECORD, null, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("WRITE-QUEUE");
            ER_COMMAND.set("WRITEQ TS BIVQ");
            cicsFailure();
        }
    }

    private void deleteQueue() {
        respond(task.deleteQueue(WS_TS_QUEUE));
        if (!eq(WS_RESP, Cics.NORMAL) && !eq(WS_RESP, Cics.QIDERR)) {
            ER_PARAGRAPH.set("DELETE-QUEUE");
            ER_COMMAND.set("DELETEQ TS BIVQ");
            cicsFailure();
        }
    }

    private void parseNumber() {
        WS_NUM_TEXT.set(trim(WS_NUM_TEXT));
        WS_NUM_DIGITS.set(0);
        WS_NUM_SPACES.set(0);
        WS_NUM_VALUE.set(0);
        WS_NUM_DIGITS.add(beforeSpace(WS_NUM_TEXT));
        WS_NUM_SPACES.add(count(WS_NUM_TEXT, " "));
        if (eq(WS_NUM_DIGITS, 0)) {
            WS_NUM_FLAG.set("E"); // WS-NUM-EMPTY
        } else if (!eq(plus(WS_NUM_DIGITS, WS_NUM_SPACES), WS_NUM_TEXT.width)) {
            WS_NUM_FLAG.set("B"); // WS-NUM-BAD
        } else if (!numeric(WS_NUM_TEXT.part(1, WS_NUM_DIGITS))) {
            WS_NUM_FLAG.set("B"); // WS-NUM-BAD
        } else {
            WS_NUM_FLAG.set("G"); // WS-NUM-GOOD
            WS_NUM_VALUE.set(numval(WS_NUM_TEXT.part(1, WS_NUM_DIGITS)));
        }
    }

    private void formatMessage() {
        ED_VALUES.set(" ");
        formatMessageValues();
    }

    private void formatMessageValues() {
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
