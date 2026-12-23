package inn;

// BIVO02 - Reservations
final class Bivo02 extends Program {

    final Field BI02AI = text(6727, 395);
    final Field HDDATEI = text(6744, 10);
    final Field ACTIONL = binary(6754, 2, 4, 0, true);
    final Field ACTIONA = text(6756, 1);
    final Field ACTIONI = text(6759, 1);
    final Field RESNOL = binary(6760, 2, 4, 0, true);
    final Field RESNOA = text(6762, 1);
    final Field RESNOI = text(6765, 7);
    final Field GUESTNOL = binary(6772, 2, 4, 0, true);
    final Field GUESTNOA = text(6774, 1);
    final Field GUESTNOI = text(6777, 6);
    final Field GNAMEI = text(6788, 46);
    final Field LOYALTYI = text(6839, 6);
    final Field RTYPEL = binary(6845, 2, 4, 0, true);
    final Field RTYPEA = text(6847, 1);
    final Field RTYPEI = text(6850, 3);
    final Field TDESCI = text(6858, 30);
    final Field ARRIVALL = binary(6888, 2, 4, 0, true);
    final Field ARRIVALA = text(6890, 1);
    final Field ARRIVALI = text(6893, 10);
    final Field DEPARTL = binary(6903, 2, 4, 0, true);
    final Field DEPARTA = text(6905, 1);
    final Field DEPARTI = text(6908, 10);
    final Field GUESTSL = binary(6918, 2, 4, 0, true);
    final Field GUESTSA = text(6920, 1);
    final Field GUESTSI = text(6923, 1);
    final Field NIGHTSI = text(6929, 2);
    final Field DEPOSITL = binary(6931, 2, 4, 0, true);
    final Field DEPOSITA = text(6933, 1);
    final Field DEPOSITI = text(6936, 10);
    final Field RSTATUSI = text(6951, 11);
    final Field ROOMI = text(6967, 3);
    final Field RATEI = text(6975, 9);
    final Field DISCI = text(6989, 3);
    final Field ESTIMATI = text(6997, 10);
    final Field ESTTAXI = text(7012, 10);
    final Field BALANCEI = text(7027, 11);
    final Field MSGLINEI = text(7043, 79);

    final Field WS_PROGRAM = text(7122, 8);

    final Field WS_FUNCTION = text(7130, 3);

    final Field WS_SCREEN_ID = text(7133, 5);

    final Field WS_PRICER = text(7138, 8);
    final Field WS_MAX_NIGHTS = display(7146, 2, 2, 0, false);
    final Field WS_MAX_LEAD_DAYS = display(7148, 3, 3, 0, false);
    final Field WS_FREE_CANCEL_DAYS = display(7151, 1, 1, 0, false);

    final Field WS_RES_INPUT = text(7152, 251);
    final Field RI_FIELDS = text(7152, 48);
    final Field RI_ACTION = text(7152, 1);
    final Field RI_RESNO = text(7153, 7);
    final Field RI_GUESTNO = text(7160, 6);
    final Field RI_TYPE = text(7166, 3);
    final Field RI_ARRIVAL = text(7169, 10);
    final Field RI_DEPART = text(7179, 10);
    final Field RI_GUESTS = text(7189, 1);
    final Field RI_DEPOSIT = text(7190, 10);
    final Field RI_SHOWN = text(7200, 121);
    final Field RI_GNAME = text(7200, 46);
    final Field RI_LOYALTY = text(7246, 6);
    final Field RI_TDESC = text(7252, 30);
    final Field RI_STATUS = text(7282, 11);
    final Field RI_ROOM = display(7293, 3, 3, 0, false);
    final Field RI_NIGHTS = display(7296, 2, 2, 0, false);
    final Field RI_RATE = packed(7298, 4, 7, 2, true);
    final Field RI_DISC = display(7302, 2, 2, 0, false);
    final Field RI_ESTIMATE = packed(7304, 5, 9, 2, true);
    final Field RI_ESTTAX = packed(7309, 5, 9, 2, true);
    final Field RI_BALANCE = packed(7314, 5, 9, 2, true);
    final Field RI_STAY_FLAG = text(7319, 1);
    final Field RI_RECORD_FLAG = text(7320, 1);
    final Field RI_MODE = text(7321, 1);
    final Field RI_LAST_ACTION = text(7322, 1);
    final Field RI_LAST_RESNO = text(7323, 7);
    final Field RI_CHECKED = text(7330, 47);
    final Field RC_GUEST = display(7330, 6, 6, 0, false);
    final Field RC_TYPE = text(7336, 3);
    final Field RC_ARRIVAL = display(7339, 8, 8, 0, false);
    final Field RC_DEPART = display(7347, 8, 8, 0, false);
    final Field RC_GUESTS = display(7355, 1, 1, 0, false);
    final Field RC_DEPOSIT = packed(7356, 5, 9, 2, true);
    final Field RC_RATE = packed(7361, 4, 7, 2, true);
    final Field RC_DISC = display(7365, 2, 2, 0, false);
    final Field RC_ESTIMATE = packed(7367, 5, 9, 2, true);
    final Field RC_FEE = packed(7372, 5, 9, 2, true);
    final Field RI_ORIGINAL = text(7377, 26);
    final Field RO_TYPE = text(7377, 3);
    final Field RO_ARRIVAL = display(7380, 8, 8, 0, false);
    final Field RO_DEPART = display(7388, 8, 8, 0, false);
    final Field RO_GUESTS = display(7396, 1, 1, 0, false);
    final Field RO_RATE = packed(7397, 4, 7, 2, true);
    final Field RO_DISC = display(7401, 2, 2, 0, false);
    final Field WS_SLOT_RSV = display(7403, 1, 1, 0, false);
    final Field WS_SLOT_RTY = display(7404, 1, 1, 0, false);
    final Field WS_SLOT_GST = display(7405, 1, 1, 0, false);
    final Field WS_BUSINESS_DATE = display(7406, 8, 8, 0, false);
    final Field WS_BUSINESS_DAY = display(7414, 7, 7, 0, false);
    final Field WS_ARRIVAL_DATE = display(7421, 8, 8, 0, false);
    final Field WS_ARRIVAL_DAY = display(7429, 7, 7, 0, false);
    final Field WS_DEPART_DATE = display(7436, 8, 8, 0, false);
    final Field WS_DEPART_DAY = display(7444, 7, 7, 0, false);
    final Field WS_NIGHTS = display(7451, 3, 3, 0, false);
    final Field WS_GUESTS = display(7454, 1, 1, 0, false);
    final Field WS_NIGHT_DAY = display(7455, 7, 7, 0, false);
    final Field WS_LEAD_DAYS = display(7470, 7, 7, 0, true);
    final Field WS_RES_NO = display(7477, 7, 7, 0, false);
    final Field WS_GUEST_NO = display(7484, 6, 6, 0, false);
    final Field WS_RATE = packed(7490, 4, 7, 2, true);
    final Field WS_DISC = display(7494, 2, 2, 0, false);
    final Field WS_MAXOCC = display(7496, 1, 1, 0, false);
    final Field WS_DEPOSIT = packed(7497, 5, 9, 2, true);
    final Field WS_ESTIMATE = packed(7502, 5, 9, 2, true);
    final Field WS_ESTTAX = packed(7507, 5, 9, 2, true);
    final Field WS_FEE = packed(7512, 5, 9, 2, true);
    final Field WS_ROOM_TAXRATE = packed(7517, 3, 4, 2, true);
    final Field WS_FREE = display(7520, 5, 5, 0, true);
    final Field WS_FREE_LOWEST = display(7525, 5, 5, 0, true);
    final Field WS_SEEN_GST_COUNT = display(7530, 7, 7, 0, false);
    final Field WS_SEEN_RTY_COUNT = display(7537, 7, 7, 0, false);
    final Field WS_NUM_TEXT = text(7544, 7);
    final Field WS_NUM_DIGITS = display(7551, 2, 2, 0, false);
    final Field WS_NUM_SPACES = display(7553, 2, 2, 0, false);
    final Field WS_NUM_VALUE = display(7555, 7, 7, 0, false);
    final Field WS_NUM_FLAG = text(7562, 1);
    final Field WS_SEND_MODE = text(7563, 1);
    final Field WS_ERROR_FIELD = text(7564, 1);
    final Field WS_CURSOR_FIELD = text(7565, 1);
    final Field WS_CHECK_PASS = text(7566, 1);
    final Field WS_RECORD_STATE = text(7567, 1);
    final Field WS_LEAD_CHECK = text(7568, 1);
    final Field WS_NIGHTS_EDIT = edited(7569, 2, "Z9");
    final Field WS_RATE_EDIT = edited(7571, 9, "ZZ,ZZ9.99");
    final Field WS_DISC_EDIT = text(7580, 3);
    final Field WS_DISC_DIGITS = edited(7580, 2, "Z9");
    final Field WS_TOTAL_EDIT = edited(7583, 10, "ZZZ,ZZ9.99");
    final Field WS_BALANCE_EDIT = edited(7593, 11, "-ZZZ,ZZ9.99");
    final Field WS_ROOM_EDIT = display(7604, 3, 3, 0, false);
    final Field WS_MAXOCC_EDIT = display(7607, 1, 1, 0, false);

    final Field WS_DATE_TEXT = text(7608, 10);

    final Field WS_MESSAGE = text(7618, 79);
    final Field WS_P1_KEY = text(7697, 6);
    final Field WS_P1_TYPE = text(7697, 3);
    final Field WS_P1_NUMBER = display(7700, 3, 3, 0, false);
    final Field WS_P3_KEY = text(7703, 11);
    final Field WS_P3_TYPE = text(7703, 3);
    final Field WS_P3_ARRIVAL = display(7706, 8, 8, 0, false);
    final Field WS_FOL_KEY = text(7714, 10);
    final Field WS_FOL_RESNO = display(7714, 7, 7, 0, false);
    final Field WS_FOL_SEQ = display(7721, 3, 3, 0, false);
    final Field WS_BROWSE_FILE = text(7724, 8);
    final Field WS_BROWSE_OPEN = text(7732, 1);
    final Field WS_BROWSE_END = text(7733, 1);
    final Field WS_TYPE_CODE = text(7734, 3);
    final Field WS_CAPACITY = packed(7737, 3, 5, 0, true);
    final Field WS_EXCLUDE_RESNO = display(7740, 7, 7, 0, false);
    final Field WS_COVER_FROM = display(7747, 7, 7, 0, false);
    final Field WS_COVER_TO = display(7754, 7, 7, 0, false);
    final Field WS_NIGHT_X = display(7761, 2, 2, 0, false);
    final Field WS_NIGHT_TABLE = text(7763, 42);
    final Field WS_NIGHT_BOOKED = packed(7763, 3, 5, 0, true);
    final Field WS_OLD_COUNT = packed(7805, 4, 7, 0, false);
    final Field WS_NEW_COUNT = packed(7809, 4, 7, 0, false);
    final Field WS_SEEN_RSV_COUNT = packed(7813, 4, 7, 0, false);
    final Field WS_BALANCE_SUM = packed(7817, 6, 11, 2, true);
    final Field WS_LINE_SEQ = display(7823, 3, 3, 0, false);
    final Field WS_LINE_AMOUNT = packed(7826, 5, 9, 2, true);
    final Field WS_LINE_TAX = packed(7831, 5, 9, 2, true);

    Bivo02(Cics task) {
        super(task, 7836);
        WS_PROGRAM.set("BIVO02");
        WS_FUNCTION.set("F02");
        WS_SCREEN_ID.set("BI02A");
        WS_PRICER.set("BIVR01");
        zeroField(WS_MAX_NIGHTS);
        WS_MAX_NIGHTS.set(14);
        zeroField(WS_MAX_LEAD_DAYS);
        WS_MAX_LEAD_DAYS.set(365);
        zeroField(WS_FREE_CANCEL_DAYS);
        WS_FREE_CANCEL_DAYS.set(2);
        zeroField(RI_ROOM);
        zeroField(RI_NIGHTS);
        zeroField(RI_RATE);
        zeroField(RI_DISC);
        zeroField(RI_ESTIMATE);
        zeroField(RI_ESTTAX);
        zeroField(RI_BALANCE);
        zeroField(RC_GUEST);
        zeroField(RC_ARRIVAL);
        zeroField(RC_DEPART);
        zeroField(RC_GUESTS);
        zeroField(RC_DEPOSIT);
        zeroField(RC_RATE);
        zeroField(RC_DISC);
        zeroField(RC_ESTIMATE);
        zeroField(RC_FEE);
        zeroField(RO_ARRIVAL);
        zeroField(RO_DEPART);
        zeroField(RO_GUESTS);
        zeroField(RO_RATE);
        zeroField(RO_DISC);
        zeroField(WS_SLOT_RSV);
        WS_SLOT_RSV.set(1);
        zeroField(WS_SLOT_RTY);
        WS_SLOT_RTY.set(2);
        zeroField(WS_SLOT_GST);
        WS_SLOT_GST.set(3);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_BUSINESS_DAY);
        zeroField(WS_ARRIVAL_DATE);
        zeroField(WS_ARRIVAL_DAY);
        zeroField(WS_DEPART_DATE);
        zeroField(WS_DEPART_DAY);
        zeroField(WS_NIGHTS);
        zeroField(WS_GUESTS);
        zeroField(WS_NIGHT_DAY);
        zeroField(display(7462, 8, 8, 0, false));
        zeroField(WS_LEAD_DAYS);
        zeroField(WS_RES_NO);
        zeroField(WS_GUEST_NO);
        zeroField(WS_RATE);
        zeroField(WS_DISC);
        zeroField(WS_MAXOCC);
        zeroField(WS_DEPOSIT);
        zeroField(WS_ESTIMATE);
        zeroField(WS_ESTTAX);
        zeroField(WS_FEE);
        zeroField(WS_ROOM_TAXRATE);
        zeroField(WS_FREE);
        zeroField(WS_FREE_LOWEST);
        zeroField(WS_SEEN_GST_COUNT);
        zeroField(WS_SEEN_RTY_COUNT);
        zeroField(WS_NUM_DIGITS);
        zeroField(WS_NUM_SPACES);
        zeroField(WS_NUM_VALUE);
        text(7582, 1).set("%");
        zeroField(WS_ROOM_EDIT);
        zeroField(WS_MAXOCC_EDIT);
        zeroField(WS_P1_NUMBER);
        zeroField(WS_P3_ARRIVAL);
        zeroField(WS_FOL_RESNO);
        zeroField(WS_FOL_SEQ);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
        zeroField(WS_CAPACITY);
        zeroField(WS_EXCLUDE_RESNO);
        zeroField(WS_COVER_FROM);
        zeroField(WS_COVER_TO);
        zeroField(WS_NIGHT_X);
        zeroTable(WS_NIGHT_BOOKED, 14, 3);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_SEEN_RSV_COUNT);
        zeroField(WS_BALANCE_SUM);
        zeroField(WS_LINE_SEQ);
        zeroField(WS_LINE_AMOUNT);
        zeroField(WS_LINE_TAX);
    }

    @Override
    void run() {
        reservationMain();
    }

    private void reservationMain() {
        // The task boundary installs BIVE00 as the abend exit.
        if (eq(EIBCALEN, BIVCCOMM.width)) {
            BIVCCOMM.set(DFHCOMMAREA.part(1, BIVCCOMM.width));
        } else {
            BIVCCOMM.initialize();
        }
        readControl();
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_CURSOR_FIELD.set(" "); // WS-CURSOR-DEFAULT
        WS_CHECK_PASS.set("F"); // WS-FIRST-CHECK
        WS_MESSAGE.set(" ");
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            startReservation();
        } else {
            WS_RES_INPUT.set(CA_INPUT.part(1, WS_RES_INPUT.width));
            setContext();
            if (eq(CA_STATE, "C")) {
                if (eq(task.aid, "F3")) {
                    returnToMenu();
                } else if (eq(task.aid, "F10")) {
                    confirmUpdate();
                } else if (eq(task.aid, "F12")) {
                    leaveConfirm();
                } else {
                    rejectKey();
                }
            } else {
                if (eq(task.aid, "ENTER")) {
                    checkEntries();
                } else if (eq(task.aid, "F3")) {
                    returnToMenu();
                } else if (eq(task.aid, "F10")) {
                    nothingToConfirm();
                } else if (eq(task.aid, "F12")) {
                    goBack();
                } else {
                    rejectKey();
                }
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV02", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV02");
        cicsFailure();
    }

    private void startReservation() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        setContext();
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_ACTION.set(" ");
        CA_COUNTERS.initialize();
        CA_INPUT.set(" ");
        resetScreen();
        if (eq(CA_LINK_ACTION, "N")) {
            startFromAvailability();
        } else if (eq(CA_LINK_ACTION, "I")) {
            RI_ACTION.set("I");
            RI_LAST_ACTION.set("I");
            WS_RES_NO.set(CA_RES_NO);
            RI_RESNO.set(WS_RES_NO);
            RI_LAST_RESNO.set(WS_RES_NO);
            inquireReservation();
        }
        CA_LINK_TYPE.set(" ");
        CA_LINK_ACTION.set(" ");
        CA_LINK_MSG_ID.set(" ");
        CA_LINK_ARRIVAL.set(0);
        CA_LINK_DEPARTURE.set(0);
        CA_LINK_GUESTS.set(0);
        CA_ACTION.set(RI_ACTION);
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void startFromAvailability() {
        RI_ACTION.set("N");
        RI_LAST_ACTION.set("N");
        RI_TYPE.set(CA_LINK_TYPE);
        ED_DATE.set(CA_LINK_ARRIVAL);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        RI_ARRIVAL.set(ED_DATE_TEXT);
        ED_DATE.set(CA_LINK_DEPARTURE);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        RI_DEPART.set(ED_DATE_TEXT);
        if (cmp(CA_LINK_GUESTS, 0) > 0) {
            RI_GUESTS.set(CA_LINK_GUESTS);
        }
        ED_MSG_ID.set(CA_LINK_MSG_ID);
        formatMessage();
        WS_CURSOR_FIELD.set("G"); // WS-CURSOR-GUESTNO
    }

    private void setContext() {
        CA_PROGRAM.set(WS_PROGRAM);
        CA_FUNCTION.set(WS_FUNCTION);
        CA_SCREEN.set(WS_SCREEN_ID);
        CA_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
    }

    private void resetScreen() {
        WS_RES_INPUT.initialize();
        RI_STAY_FLAG.set("N"); // RI-STAY-HIDDEN
        RI_RECORD_FLAG.set("N"); // RI-RECORD-HIDDEN
        RI_MODE.set(" "); // RI-MODE-OPEN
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
        setBusinessDate();
    }

    private void setBusinessDate() {
        ED_DATE.set(CTL_BUS_DATE);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0) || eq(CTL_BUS_DATE, 0)) {
            ER_PARAGRAPH.set("SET-BUSINESS-DATE");
            ER_COMMAND.set("READ BICTL");
            ER_DETAIL.set("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
            leaveForErrorHandler();
        }
        WS_DATE_TEXT.set(ED_DATE_TEXT);
        WS_BUSINESS_DATE.set(CTL_BUS_DATE);
        WS_BUSINESS_DAY.set(integerOfDate(WS_BUSINESS_DATE));
    }

    private void returnToMenu() {
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        CA_STATE.set("E"); // CA-STATE-ENTRY
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void goBack() {
        if (eq(CA_RETURN_FUNCTION, "F03")) {
            CA_INPUT.set(" ");
            CA_NEXT_MSG_ID.set(" ");
            task.transfer("BIVO03", BIVCCOMM);
            ER_PARAGRAPH.set("GO-BACK");
            ER_COMMAND.set("XCTL BIVO03");
            cicsFailure();
        }
        clearScreen();
    }

    private void clearScreen() {
        resetScreen();
        CA_ACTION.set(" ");
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_COUNTERS.initialize();
        WS_MESSAGE.set(" ");
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void leaveConfirm() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        if (eq(CA_ACTION, "C")) {
            WS_CURSOR_FIELD.set("T"); // WS-CURSOR-TYPE
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void nothingToConfirm() {
        receiveScreen();
        ED_MSG_ID.set("BI019E");
        formatMessage();
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void receiveScreen() {
        respond(task.receive(Maps.BI02A, BI02AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            RI_ACTION.set(ACTIONI);
            RI_RESNO.set(RESNOI);
            RI_GUESTNO.set(GUESTNOI);
            RI_TYPE.set(RTYPEI);
            RI_ARRIVAL.set(ARRIVALI);
            RI_DEPART.set(DEPARTI);
            RI_GUESTS.set(GUESTSI);
            RI_DEPOSIT.set(DEPOSITI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            RI_FIELDS.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI02A");
            cicsFailure();
        }
        RI_FIELDS.cleanInput();
        RI_FIELDS.set(upperCase(RI_FIELDS));
    }

    private void sendScreen() {
        BI02AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        ACTIONI.set(RI_ACTION);
        RESNOI.set(RI_RESNO);
        GUESTNOI.set(RI_GUESTNO);
        RTYPEI.set(RI_TYPE);
        ARRIVALI.set(RI_ARRIVAL);
        DEPARTI.set(RI_DEPART);
        GUESTSI.set(RI_GUESTS);
        DEPOSITI.set(RI_DEPOSIT);
        GNAMEI.set(RI_GNAME);
        LOYALTYI.set(RI_LOYALTY);
        TDESCI.set(RI_TDESC);
        showStayFields();
        showRecordFields();
        setInputAttributes();
        setCursor();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_RES_INPUT.width).set(WS_RES_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI02A, BI02AI, true, false));
        } else {
            respond(task.send(Maps.BI02A, BI02AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI02A");
            cicsFailure();
        }
    }

    private void showStayFields() {
        if (eq(RI_STAY_FLAG, "Y")) {
            WS_NIGHTS_EDIT.set(RI_NIGHTS);
            NIGHTSI.set(WS_NIGHTS_EDIT);
            WS_RATE_EDIT.set(RI_RATE);
            RATEI.set(WS_RATE_EDIT);
            WS_DISC_DIGITS.set(RI_DISC);
            DISCI.set(WS_DISC_EDIT);
            WS_TOTAL_EDIT.set(RI_ESTIMATE);
            ESTIMATI.set(WS_TOTAL_EDIT);
            WS_TOTAL_EDIT.set(RI_ESTTAX);
            ESTTAXI.set(WS_TOTAL_EDIT);
        } else {
            NIGHTSI.set(" ");
            RATEI.set(" ");
            DISCI.set(" ");
            ESTIMATI.set(" ");
            ESTTAXI.set(" ");
        }
    }

    private void showRecordFields() {
        if (eq(RI_RECORD_FLAG, "Y")) {
            RSTATUSI.set(RI_STATUS);
            if (eq(RI_ROOM, 0)) {
                ROOMI.set(" ");
            } else {
                WS_ROOM_EDIT.set(RI_ROOM);
                ROOMI.set(WS_ROOM_EDIT);
            }
            WS_BALANCE_EDIT.set(RI_BALANCE);
            BALANCEI.set(WS_BALANCE_EDIT);
        } else {
            RSTATUSI.set(" ");
            ROOMI.set(" ");
            BALANCEI.set(" ");
        }
    }

    private void setInputAttributes() {
        if (eq(CA_STATE, "C") || eq(RI_MODE, "D")) {
            ACTIONA.set(AT_ASKIP_FSET);
            RESNOA.set(AT_ASKIP_FSET);
            GUESTNOA.set(AT_ASKIP_FSET);
            RTYPEA.set(AT_ASKIP_FSET);
            ARRIVALA.set(AT_ASKIP_FSET);
            DEPARTA.set(AT_ASKIP_FSET);
            GUESTSA.set(AT_ASKIP_FSET);
            DEPOSITA.set(AT_ASKIP_FSET);
        } else {
            ACTIONA.set(AT_UNPROT_FSET);
            RESNOA.set(AT_UNPROT_FSET);
            if (eq(RI_MODE, " ")) {
                GUESTNOA.set(AT_UNPROT_FSET);
                RTYPEA.set(AT_UNPROT_FSET);
                ARRIVALA.set(AT_UNPROT_FSET);
                DEPARTA.set(AT_UNPROT_FSET);
                GUESTSA.set(AT_UNPROT_FSET);
                DEPOSITA.set(AT_UNPROT_FSET);
            } else if (eq(RI_MODE, "C")) {
                GUESTNOA.set(AT_ASKIP_FSET);
                DEPOSITA.set(AT_ASKIP_FSET);
                RTYPEA.set(AT_UNPROT_FSET);
                ARRIVALA.set(AT_UNPROT_FSET);
                DEPARTA.set(AT_UNPROT_FSET);
                GUESTSA.set(AT_UNPROT_FSET);
            } else {
                GUESTNOA.set(AT_ASKIP_FSET);
                RTYPEA.set(AT_ASKIP_FSET);
                ARRIVALA.set(AT_ASKIP_FSET);
                DEPARTA.set(AT_ASKIP_FSET);
                GUESTSA.set(AT_ASKIP_FSET);
                DEPOSITA.set(AT_ASKIP_FSET);
            }
        }
    }

    private void setCursor() {
        if (eq(WS_ERROR_FIELD, "A")) {
            ACTIONA.set(AT_UNPROT_BRT_FSET);
            ACTIONL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "R")) {
            RESNOA.set(AT_UNPROT_BRT_FSET);
            RESNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            GUESTNOA.set(AT_UNPROT_BRT_FSET);
            GUESTNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "T")) {
            RTYPEA.set(AT_UNPROT_BRT_FSET);
            RTYPEL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "V")) {
            ARRIVALA.set(AT_UNPROT_BRT_FSET);
            ARRIVALL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            DEPARTA.set(AT_UNPROT_BRT_FSET);
            DEPARTL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "N")) {
            GUESTSA.set(AT_UNPROT_BRT_FSET);
            GUESTSL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            DEPOSITA.set(AT_UNPROT_BRT_FSET);
            DEPOSITL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_CURSOR_FIELD, "G")) {
            GUESTNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_CURSOR_FIELD, "T")) {
            RTYPEL.set(AT_CURSOR_LENGTH);
        } else {
            ACTIONL.set(AT_CURSOR_LENGTH);
        }
    }

    private void checkEntries() {
        receiveScreen();
        if (eq(RI_MODE, "D")) {
            clearScreen();
        } else {
            if (!eq(RI_ACTION, RI_LAST_ACTION) || !eq(RI_RESNO, RI_LAST_RESNO)) {
                restartAction();
            }
            RI_LAST_ACTION.set(RI_ACTION);
            CA_ACTION.set(RI_ACTION);
            if (eq(RI_ACTION, "N")) {
                checkNew();
            } else if (eq(RI_ACTION, "C")) {
                if (eq(RI_MODE, "C")) {
                    checkChange();
                } else {
                    openChange();
                }
            } else if (eq(RI_ACTION, "X")) {
                checkCancel();
            } else if (eq(RI_ACTION, "I")) {
                inquireReservation();
            } else {
                ED_MSG_ID.set("BI201E");
                formatMessage();
                WS_ERROR_FIELD.set("A"); // WS-ERROR-ACTION
            }
            RI_LAST_RESNO.set(RI_RESNO);
            WS_SEND_MODE.set("D"); // WS-SEND-DATA
            sendScreen();
        }
    }

    private void restartAction() {
        if (!eq(RI_MODE, " ")) {
            RI_GUESTNO.set(" ");
            RI_TYPE.set(" ");
            RI_ARRIVAL.set(" ");
            RI_DEPART.set(" ");
            RI_GUESTS.set(" ");
            RI_DEPOSIT.set(" ");
        }
        RI_SHOWN.initialize();
        RI_CHECKED.initialize();
        RI_ORIGINAL.initialize();
        RI_STAY_FLAG.set("N"); // RI-STAY-HIDDEN
        RI_RECORD_FLAG.set("N"); // RI-RECORD-HIDDEN
        RI_MODE.set(" "); // RI-MODE-OPEN
        CA_COUNTERS.initialize();
    }

    private void checkNew() {
        validateNew();
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI207I");
            formatMessage();
        }
    }

    private void validateNew() {
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        RI_STAY_FLAG.set("N"); // RI-STAY-HIDDEN
        RI_RECORD_FLAG.set("N"); // RI-RECORD-HIDDEN
        checkGuest();
        if (eq(WS_ERROR_FIELD, " ")) {
            checkRoomType();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            WS_RATE.set(RTY_RATE);
            WS_LEAD_CHECK.set("Y"); // WS-CHECK-LEAD
            checkArrival();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkDeparture();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkGuests();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            WS_EXCLUDE_RESNO.set(0);
            checkAvailability();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            priceStay();
            checkDeposit();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            RC_GUEST.set(WS_GUEST_NO);
            RC_TYPE.set(RTY_CODE);
            RC_DEPOSIT.set(WS_DEPOSIT);
            keepCheckedStay();
            CA_CNT_FILE.at(WS_SLOT_GST, 22).set("BIGST");
            CA_CNT_KEY.at(WS_SLOT_GST, 22).set(RI_GUESTNO);
            CA_CNT_VALUE.at(WS_SLOT_GST, 22).set(GST_CHANGE_COUNT);
            CA_COUNTER_USED.set(WS_SLOT_GST);
        }
    }

    private void openChange() {
        findReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(RSV_STATUS, "B")) {
                RI_MODE.set("C"); // RI-MODE-CHANGE
                RO_TYPE.set(RSV_TYPE);
                RO_ARRIVAL.set(WS_ARRIVAL_DATE);
                RO_DEPART.set(WS_DEPART_DATE);
                RO_GUESTS.set(RSV_GUESTS);
                RO_RATE.set(RSV_RATE);
                RO_DISC.set(RSV_DISC);
                ED_MSG_ID.set("BI217I");
                formatMessage();
                WS_CURSOR_FIELD.set("T"); // WS-CURSOR-TYPE
            } else {
                refuseNotBooked();
            }
        }
    }

    private void checkChange() {
        validateChange();
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI210I");
            formatMessage();
        }
    }

    private void validateChange() {
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_RES_NO.set(RI_RESNO);
        RI_STAY_FLAG.set("N"); // RI-STAY-HIDDEN
        checkRoomType();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(RTY_CODE, RO_TYPE)) {
                WS_RATE.set(RO_RATE);
            } else {
                WS_RATE.set(RTY_RATE);
            }
            WS_DISC.set(RO_DISC);
            WS_LEAD_CHECK.set("N"); // WS-SKIP-LEAD
            checkArrival();
            if (eq(WS_ERROR_FIELD, " ") && !eq(WS_ARRIVAL_DATE, RO_ARRIVAL)) {
                WS_LEAD_CHECK.set("Y"); // WS-CHECK-LEAD
                checkArrival();
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkDeparture();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkGuests();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(RTY_CODE, RO_TYPE) && eq(WS_ARRIVAL_DATE, RO_ARRIVAL) && eq(WS_DEPART_DATE, RO_DEPART) && eq(WS_GUESTS, RO_GUESTS)) {
                ED_MSG_ID.set("BI218E");
                formatMessage();
                WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            WS_EXCLUDE_RESNO.set(WS_RES_NO);
            checkAvailability();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            priceStay();
            RC_TYPE.set(RTY_CODE);
            keepCheckedStay();
        }
    }

    private void checkCancel() {
        findReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(RSV_STATUS, "B")) {
                computeCancelFee();
                RC_FEE.set(WS_FEE);
                CA_STATE.set("C"); // CA-STATE-CONFIRM
                if (eq(WS_FEE, 0)) {
                    ED_MSG_ID.set("BI212I");
                    formatMessage();
                } else {
                    ED_VALUES.set(" ");
                    ED_AMOUNT.set(WS_FEE);
                    editAmount();
                    ED_VALUE.at(1, 20).set(ED_AMOUNT_TEXT);
                    ED_MSG_ID.set("BI213W");
                    formatMessageValues();
                }
            } else {
                refuseNotBooked();
            }
        }
    }

    private void inquireReservation() {
        findReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            ED_MSG_ID.set("BI216I");
            formatMessage();
        }
    }

    private void refuseNotBooked() {
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RI_STATUS);
        ED_MSG_ID.set("BI209E");
        formatMessageValues();
        WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
    }

    private void findReservation() {
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_NUM_TEXT.set(RI_RESNO);
        parseNumber();
        if (eq(WS_NUM_FLAG, "E")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else if (eq(WS_NUM_FLAG, "B")) {
            ED_MSG_ID.set("BI025E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            WS_RES_NO.set(WS_NUM_VALUE);
            RI_RESNO.set(WS_RES_NO);
            CA_RES_NO.set(WS_RES_NO);
            readReservation();
            if (eq(WS_RECORD_STATE, "G")) {
                ED_MSG_ID.set("BI011E");
                formatMessage();
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
            } else {
                showReservation();
            }
        }
    }

    private void checkGuest() {
        RI_GNAME.set(" ");
        RI_LOYALTY.set(" ");
        WS_NUM_TEXT.set(RI_GUESTNO);
        parseNumber();
        if (eq(WS_NUM_FLAG, "E")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else if (eq(WS_NUM_FLAG, "B")) {
            ED_MSG_ID.set("BI025E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else {
            WS_GUEST_NO.set(WS_NUM_VALUE);
            RI_GUESTNO.set(WS_GUEST_NO);
            readGuest();
            if (eq(WS_RECORD_STATE, "G")) {
                if (eq(WS_CHECK_PASS, "R")) {
                    ED_MSG_ID.set("BI010E");
                } else {
                    ED_MSG_ID.set("BI012E");
                }
                formatMessage();
                WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
            } else {
                showGuest();
            }
        }
    }

    private void checkRoomType() {
        RI_TDESC.set(" ");
        if (eq(RI_TYPE, " ")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
        } else {
            RTY_CODE.set(RI_TYPE);
            readRoomType();
            if (eq(WS_RECORD_STATE, "G")) {
                if (eq(WS_CHECK_PASS, "R")) {
                    ED_MSG_ID.set("BI010E");
                } else {
                    ED_MSG_ID.set("BI013E");
                }
                formatMessage();
                WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            } else {
                RI_TDESC.set(RTY_DESC);
                WS_MAXOCC.set(RTY_MAXOCC);
            }
        }
    }

    private void checkArrival() {
        ED_DATE_TEXT.set(RI_ARRIVAL);
        ED_FUNCTION.set("T"); // ED-DATE-TO-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0)) {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("V"); // WS-ERROR-ARRIVAL
        } else {
            WS_ARRIVAL_DATE.set(ED_DATE);
            WS_ARRIVAL_DAY.set(integerOfDate(WS_ARRIVAL_DATE));
            if (eq(WS_LEAD_CHECK, "Y")) {
                if (cmp(WS_ARRIVAL_DAY, WS_BUSINESS_DAY) < 0) {
                    ED_MSG_ID.set("BI020E");
                    formatMessage();
                    WS_ERROR_FIELD.set("V"); // WS-ERROR-ARRIVAL
                } else if (cmp(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY), WS_MAX_LEAD_DAYS) > 0) {
                    ED_MSG_ID.set("BI023E");
                    formatMessage();
                    WS_ERROR_FIELD.set("V"); // WS-ERROR-ARRIVAL
                }
            }
        }
    }

    private void checkDeparture() {
        ED_DATE_TEXT.set(RI_DEPART);
        ED_FUNCTION.set("T"); // ED-DATE-TO-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0)) {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("D"); // WS-ERROR-DEPART
        } else {
            WS_DEPART_DATE.set(ED_DATE);
            WS_DEPART_DAY.set(integerOfDate(WS_DEPART_DATE));
            if (cmp(WS_DEPART_DAY, WS_ARRIVAL_DAY) <= 0) {
                ED_MSG_ID.set("BI021E");
                formatMessage();
                WS_ERROR_FIELD.set("D"); // WS-ERROR-DEPART
            } else if (cmp(minus(WS_DEPART_DAY, WS_ARRIVAL_DAY), WS_MAX_NIGHTS) > 0) {
                ED_MSG_ID.set("BI022E");
                formatMessage();
                WS_ERROR_FIELD.set("D"); // WS-ERROR-DEPART
            } else {
                WS_NIGHTS.set(minus(WS_DEPART_DAY, WS_ARRIVAL_DAY));
            }
        }
    }

    private void checkGuests() {
        if (eq(RI_GUESTS, " ")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("N"); // WS-ERROR-GUESTS
        } else if (!numeric(RI_GUESTS) || eq(RI_GUESTS, "0")) {
            ED_MSG_ID.set("BI024E");
            formatMessage();
            WS_ERROR_FIELD.set("N"); // WS-ERROR-GUESTS
        } else {
            WS_GUESTS.set(RI_GUESTS);
            if (cmp(WS_GUESTS, WS_MAXOCC) > 0) {
                ED_VALUES.set(" ");
                ED_VALUE.at(1, 20).set(RTY_CODE);
                WS_MAXOCC_EDIT.set(WS_MAXOCC);
                ED_VALUE.at(2, 20).set(WS_MAXOCC_EDIT);
                ED_MSG_ID.set("BI205E");
                formatMessageValues();
                WS_ERROR_FIELD.set("N"); // WS-ERROR-GUESTS
            }
        }
    }

    private void checkAvailability() {
        WS_TYPE_CODE.set(RTY_CODE);
        countRoomsInService();
        countBookedNights();
        WS_FREE_LOWEST.set(WS_CAPACITY);
        for (WS_NIGHT_X.set(1); cmp(WS_NIGHT_X, WS_NIGHTS) <= 0; WS_NIGHT_X.add(1)) {
            WS_FREE.set(minus(WS_CAPACITY, WS_NIGHT_BOOKED.at(WS_NIGHT_X, 3)));
            if (cmp(WS_FREE, WS_FREE_LOWEST) < 0) {
                WS_FREE_LOWEST.set(WS_FREE);
            }
        }
        if (cmp(WS_FREE_LOWEST, 1) < 0) {
            ED_MSG_ID.set("BI206E");
            formatMessage();
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
        }
    }

    private void checkDeposit() {
        ED_AMOUNT_TEXT.set(RI_DEPOSIT);
        ED_SIGN.set(" ");
        ED_FUNCTION.set("A"); // ED-CHECK-AMOUNT
        callEditServices();
        if (eq(ED_RC, 4)) {
            WS_DEPOSIT.set(0);
        } else if (eq(ED_RC, 0)) {
            WS_DEPOSIT.set(ED_AMOUNT);
        } else {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("P"); // WS-ERROR-DEPOSIT
        }
        if (eq(WS_ERROR_FIELD, " ") && cmp(WS_DEPOSIT, WS_ESTIMATE) > 0) {
            ED_VALUES.set(" ");
            ED_AMOUNT.set(WS_ESTIMATE);
            editAmount();
            ED_VALUE.at(1, 20).set(ED_AMOUNT_TEXT);
            ED_MSG_ID.set("BI215E");
            formatMessageValues();
            WS_ERROR_FIELD.set("P"); // WS-ERROR-DEPOSIT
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

    private void showGuest() {
        RI_GNAME.set(" ");
        concatenate(RI_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        if (eq(GST_LOYALTY, "S")) {
            RI_LOYALTY.set("Silver");
            WS_DISC.set(5);
        } else if (eq(GST_LOYALTY, "G")) {
            RI_LOYALTY.set("Gold");
            WS_DISC.set(10);
        } else {
            RI_LOYALTY.set("None");
            WS_DISC.set(0);
        }
    }

    private void showReservation() {
        WS_GUEST_NO.set(RSV_GUEST);
        RI_GUESTNO.set(WS_GUEST_NO);
        showGuest();
        RI_TYPE.set(RSV_TYPE);
        RI_TDESC.set(RTY_DESC);
        WS_ARRIVAL_DATE.set(RSV_ARRIVAL);
        ED_DATE.set(RSV_ARRIVAL);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        RI_ARRIVAL.set(ED_DATE_TEXT);
        WS_ARRIVAL_DAY.set(integerOfDate(WS_ARRIVAL_DATE));
        WS_DEPART_DATE.set(RSV_DEPART);
        ED_DATE.set(RSV_DEPART);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        RI_DEPART.set(ED_DATE_TEXT);
        WS_GUESTS.set(RSV_GUESTS);
        RI_GUESTS.set(WS_GUESTS);
        ED_AMOUNT.set(RSV_DEPOSIT);
        editAmount();
        RI_DEPOSIT.set(ED_AMOUNT_TEXT);
        if (eq(RSV_STATUS, "B")) {
            RI_STATUS.set("Booked");
        } else if (eq(RSV_STATUS, "I")) {
            RI_STATUS.set("Checked in");
        } else if (eq(RSV_STATUS, "O")) {
            RI_STATUS.set("Checked out");
        } else if (eq(RSV_STATUS, "C")) {
            RI_STATUS.set("Canceled");
        } else {
            RI_STATUS.set("No-show");
        }
        RI_ROOM.set(RSV_ROOM);
        WS_RATE.set(RSV_RATE);
        WS_DISC.set(RSV_DISC);
        WS_SEEN_RSV_COUNT.set(RSV_CHANGE_COUNT);
        priceStay();
        readBalance();
        RI_RECORD_FLAG.set("Y"); // RI-RECORD-SHOWN
        RI_MODE.set("S"); // RI-MODE-SHOWN
        CA_CNT_FILE.at(WS_SLOT_RSV, 22).set("BIRSV");
        CA_CNT_KEY.at(WS_SLOT_RSV, 22).set(RI_RESNO);
        CA_CNT_VALUE.at(WS_SLOT_RSV, 22).set(WS_SEEN_RSV_COUNT);
        CA_COUNTER_USED.set(WS_SLOT_RSV);
    }

    private void keepCheckedStay() {
        RC_ARRIVAL.set(WS_ARRIVAL_DATE);
        RC_DEPART.set(WS_DEPART_DATE);
        RC_GUESTS.set(WS_GUESTS);
        RC_RATE.set(WS_RATE);
        RC_DISC.set(WS_DISC);
        RC_ESTIMATE.set(WS_ESTIMATE);
        CA_CNT_FILE.at(WS_SLOT_RTY, 22).set("BIRTY");
        CA_CNT_KEY.at(WS_SLOT_RTY, 22).set(RTY_CODE);
        CA_CNT_VALUE.at(WS_SLOT_RTY, 22).set(RTY_CHANGE_COUNT);
        if (cmp(CA_COUNTER_USED, WS_SLOT_RTY) < 0) {
            CA_COUNTER_USED.set(WS_SLOT_RTY);
        }
    }

    private void priceStay() {
        CHG_CODE.set("ROOM");
        readChargeCode();
        WS_ROOM_TAXRATE.set(CHG_TAXRATE);
        BIVCPRIC.initialize();
        PR_FUNCTION.set("S"); // PR-PRICE-STAY
        PR_RATE.set(WS_RATE);
        PR_DISC.set(WS_DISC);
        PR_TAXRATE.set(WS_ROOM_TAXRATE);
        PR_FROM.set(WS_ARRIVAL_DATE);
        PR_TO.set(WS_DEPART_DATE);
        price();
        if (!eq(PR_RC, 0)) {
            ER_PARAGRAPH.set("PRICE-STAY");
            ER_COMMAND.set("CALL BIVR01");
            ER_DETAIL.set("THE PRICING ROUTINE REJECTED A CHECKED STAY");
            leaveForErrorHandler();
        }
        WS_ESTIMATE.set(PR_TOTAL);
        RI_ESTIMATE.set(PR_TOTAL);
        WS_ESTTAX.set(PR_TAX);
        RI_ESTTAX.set(PR_TAX);
        RI_NIGHTS.set(PR_NIGHTS);
        RI_RATE.set(WS_RATE);
        RI_DISC.set(WS_DISC);
        RI_STAY_FLAG.set("Y"); // RI-STAY-SHOWN
    }

    private void computeCancelFee() {
        WS_LEAD_DAYS.set(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY));
        if (cmp(WS_LEAD_DAYS, WS_FREE_CANCEL_DAYS) >= 0) {
            WS_FEE.set(0);
            PR_NET.set(0);
            PR_TAX.set(0);
        } else {
            CHG_CODE.set("CANX");
            readChargeCode();
            BIVCPRIC.initialize();
            PR_FUNCTION.set("N"); // PR-PRICE-NIGHT
            PR_RATE.set(RSV_RATE);
            PR_DISC.set(RSV_DISC);
            PR_TAXRATE.set(CHG_TAXRATE);
            PR_FROM.set(WS_ARRIVAL_DATE);
            price();
            if (!eq(PR_RC, 0)) {
                ER_PARAGRAPH.set("COMPUTE-CANCEL-FEE");
                ER_COMMAND.set("CALL BIVR01");
                ER_DETAIL.set("THE PRICING ROUTINE REJECTED A FIRST NIGHT");
                leaveForErrorHandler();
            }
            WS_FEE.set(PR_NET);
        }
    }

    private void confirmUpdate() {
        WS_CHECK_PASS.set("R"); // WS-RECHECK
        lockControl();
        if (eq(CTL_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            if (eq(CA_ACTION, "N")) {
                confirmNew();
            } else if (eq(CA_ACTION, "C")) {
                confirmChange();
            } else if (eq(CA_ACTION, "X")) {
                confirmCancel();
            } else {
                CA_STATE.set("E"); // CA-STATE-ENTRY
                ED_MSG_ID.set("BI019E");
                formatMessage();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void lockControl() {
        CTL_KEY.set(1); // CTL-KEY-FIXED
        respond(task.read("BICTL", BICTL_REC, CTL_KEY, true));
        ER_PARAGRAPH.set("LOCK-CONTROL");
        ER_COMMAND.set("READ BICTL UPDATE");
        ER_FILE.set("BICTL");
        ER_RIDFLD.set(CTL_KEY);
        checkUpdateResp();
        setBusinessDate();
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
    }

    // Save the original counts before validation refreshes the displayed values.
    private void confirmNew() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        WS_SEEN_GST_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_GST, 22));
        WS_SEEN_RTY_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_RTY, 22));
        validateNew();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (!eq(GST_CHANGE_COUNT, WS_SEEN_GST_COUNT) || !eq(RTY_CHANGE_COUNT, WS_SEEN_RTY_COUNT)) {
                ED_MSG_ID.set("BI005E");
                formatMessage();
            } else {
                applyNew();
            }
        }
    }

    // Keep number allocation, the booking and any deposit in one unit of work.
    private void applyNew() {
        WS_RES_NO.set(CTL_NEXT_RESNO);
        CTL_NEXT_RESNO.add(1);
        WS_OLD_COUNT.set(CTL_CHANGE_COUNT);
        nextCount();
        CTL_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BICTL", BICTL_REC));
        ER_PARAGRAPH.set("APPLY-NEW");
        ER_COMMAND.set("REWRITE BICTL");
        ER_FILE.set("BICTL");
        ER_RIDFLD.set(CTL_KEY);
        checkUpdateResp();
        writeReservation();
        if (cmp(RC_DEPOSIT, 0) > 0) {
            writeDepositLine();
        }
        writeAudit();
        commitUpdate();
        RI_RESNO.set(WS_RES_NO);
        RI_LAST_RESNO.set(WS_RES_NO);
        CA_RES_NO.set(WS_RES_NO);
        RI_STATUS.set("Booked");
        RI_ROOM.set(0);
        readBalance();
        RI_RECORD_FLAG.set("Y"); // RI-RECORD-SHOWN
        RI_MODE.set("D"); // RI-MODE-DONE
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RI_RESNO);
        ED_AMOUNT.set(RC_ESTIMATE);
        editAmount();
        ED_VALUE.at(2, 20).set(ED_AMOUNT_TEXT);
        ED_MSG_ID.set("BI208I");
        formatMessageValues();
    }

    private void writeReservation() {
        BIRSV_REC.set(" ");
        BIRSV_REC.initialize();
        RSV_NUMBER.set(WS_RES_NO);
        RSV_GUEST.set(RC_GUEST);
        RSV_TYPE.set(RC_TYPE);
        setReservationDates();
        RSV_GUESTS.set(RC_GUESTS);
        RSV_STATUS.set("B"); // RSV-ST-BOOKED
        RSV_ROOM.set(0);
        RSV_POSTED_THRU.set(0);
        RSV_RATE.set(RC_RATE);
        RSV_DISC.set(RC_DISC);
        RSV_DEPOSIT.set(RC_DEPOSIT);
        RSV_BOOKED_ON.set(WS_BUSINESS_DATE);
        if (cmp(RC_DEPOSIT, 0) > 0) {
            RSV_NEXT_SEQ.set(2);
        } else {
            RSV_NEXT_SEQ.set(1);
        }
        RSV_INVOICED.set("N"); // RSV-INV-NO
        RSV_CHANGE_COUNT.set(0);
        respond(task.write("BIRSV", BIRSV_REC));
        ER_PARAGRAPH.set("WRITE-RESERVATION");
        ER_COMMAND.set("WRITE BIRSV");
        ER_FILE.set("BIRSV");
        ER_RIDFLD.set(RSV_NUMBER);
        checkUpdateResp();
    }

    private void writeDepositLine() {
        CHG_CODE.set("DEPO");
        readChargeCode();
        WS_LINE_SEQ.set(1);
        WS_LINE_AMOUNT.set(minus(0, RC_DEPOSIT));
        WS_LINE_TAX.rounded(divide(times(WS_LINE_AMOUNT, CHG_TAXRATE), 100));
        writeFolioLine();
    }

    private void confirmChange() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        WS_RES_NO.set(RI_RESNO);
        readReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            showRecordGone();
        } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV, 22))) {
            showChangedReservation();
        } else {
            WS_SEEN_RTY_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_RTY, 22));
            validateChange();
            if (eq(WS_ERROR_FIELD, " ")) {
                if (!eq(RTY_CHANGE_COUNT, WS_SEEN_RTY_COUNT)) {
                    ED_MSG_ID.set("BI005E");
                    formatMessage();
                } else {
                    lockReservation();
                    if (eq(WS_RECORD_STATE, "G")) {
                        showRecordGone();
                    } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV, 22))) {
                        unlockReservation();
                        showChangedReservation();
                    } else {
                        applyChange();
                    }
                }
            }
        }
    }

    private void applyChange() {
        RSV_TYPE.set(RC_TYPE);
        setReservationDates();
        RSV_GUESTS.set(RC_GUESTS);
        RSV_RATE.set(RC_RATE);
        WS_OLD_COUNT.set(RSV_CHANGE_COUNT);
        nextCount();
        RSV_CHANGE_COUNT.set(WS_NEW_COUNT);
        rewriteReservation();
        writeAudit();
        commitUpdate();
        rereadReservation();
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RI_RESNO);
        ED_MSG_ID.set("BI211I");
        formatMessageValues();
    }

    private void confirmCancel() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        lockReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            showRecordGone();
        } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV, 22))) {
            unlockReservation();
            showChangedReservation();
        } else if (!eq(RSV_STATUS, "B")) {
            unlockReservation();
            rereadReservation();
            refuseNotBooked();
        } else {
            applyCancel();
        }
    }

    private void applyCancel() {
        WS_ARRIVAL_DATE.set(RSV_ARRIVAL);
        WS_ARRIVAL_DAY.set(integerOfDate(WS_ARRIVAL_DATE));
        computeCancelFee();
        WS_LINE_SEQ.set(RSV_NEXT_SEQ);
        if (cmp(WS_FEE, 0) > 0) {
            RSV_NEXT_SEQ.add(1);
        }
        RSV_STATUS.set("C"); // RSV-ST-CANCELED
        WS_OLD_COUNT.set(RSV_CHANGE_COUNT);
        nextCount();
        RSV_CHANGE_COUNT.set(WS_NEW_COUNT);
        rewriteReservation();
        if (cmp(WS_FEE, 0) > 0) {
            WS_LINE_AMOUNT.set(PR_NET);
            WS_LINE_TAX.set(PR_TAX);
            writeFolioLine();
        }
        writeAudit();
        commitUpdate();
        rereadReservation();
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RI_RESNO);
        ED_AMOUNT.set(RI_BALANCE);
        editAmount();
        ED_VALUE.at(2, 20).set(ED_AMOUNT_TEXT);
        ED_MSG_ID.set("BI214I");
        formatMessageValues();
    }

    private void rewriteReservation() {
        respond(task.rewrite("BIRSV", BIRSV_REC));
        ER_PARAGRAPH.set("REWRITE-RESERVATION");
        ER_COMMAND.set("REWRITE BIRSV");
        ER_FILE.set("BIRSV");
        ER_RIDFLD.set(RSV_NUMBER);
        checkUpdateResp();
    }

    private void showChangedReservation() {
        rereadReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(CA_ACTION, "C") && eq(RSV_STATUS, "B")) {
                RI_MODE.set("C"); // RI-MODE-CHANGE
                RO_TYPE.set(RSV_TYPE);
                RO_ARRIVAL.set(WS_ARRIVAL_DATE);
                RO_DEPART.set(WS_DEPART_DATE);
                RO_GUESTS.set(RSV_GUESTS);
                RO_RATE.set(RSV_RATE);
                RO_DISC.set(RSV_DISC);
            }
            ED_MSG_ID.set("BI005E");
            formatMessage();
        }
    }

    private void showRecordGone() {
        RI_GUESTNO.set(" ");
        RI_TYPE.set(" ");
        RI_ARRIVAL.set(" ");
        RI_DEPART.set(" ");
        RI_GUESTS.set(" ");
        RI_DEPOSIT.set(" ");
        RI_SHOWN.initialize();
        RI_CHECKED.initialize();
        RI_ORIGINAL.initialize();
        RI_STAY_FLAG.set("N"); // RI-STAY-HIDDEN
        RI_RECORD_FLAG.set("N"); // RI-RECORD-HIDDEN
        RI_MODE.set(" "); // RI-MODE-OPEN
        CA_COUNTERS.initialize();
        ED_MSG_ID.set("BI010E");
        formatMessage();
    }

    private void rereadReservation() {
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_RES_NO.set(RI_RESNO);
        readReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            showRecordGone();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            showReservation();
        }
    }

    // The guest and arrival paths share these copies of the date and number.
    private void setReservationDates() {
        RSV_ARRIVAL.set(RC_ARRIVAL);
        RSV_P2_ARRIVAL.set(RC_ARRIVAL);
        RSV_DEPART.set(RC_DEPART);
        RSV_P2_NUMBER.set(RSV_NUMBER);
    }

    private void nextCount() {
        if (eq(WS_OLD_COUNT, 9999999)) {
            WS_NEW_COUNT.set(0);
        } else {
            WS_NEW_COUNT.set(plus(WS_OLD_COUNT, 1));
        }
    }

    private void writeAudit() {
        BIVCAUD.initialize();
        AU_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        AU_TRANSID.set(EIBTRNID);
        AU_FUNCTION.set(WS_FUNCTION);
        AU_ACTION.set(CA_ACTION);
        AU_FILE.set("RSV");
        AU_KEY.set(WS_RES_NO);
        AU_TERMID.set(EIBTRMID);
        respond(task.audit(BIVCAUD));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("WRITE-AUDIT");
            ER_COMMAND.set("WRITEQ TD BVAU");
            cicsFailure();
        }
    }

    private void commitUpdate() {
        respond(task.commit());
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("COMMIT-UPDATE");
            ER_COMMAND.set("SYNCPOINT");
            cicsFailure();
        }
        CA_FILE_HOLD.set(" "); // CA-FILES-OPEN
    }

    private void updatesOnHold() {
        respond(task.rollback());
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("UPDATES-ON-HOLD");
            ER_COMMAND.set("SYNCPOINT ROLLBACK");
            cicsFailure();
        }
        CA_FILE_HOLD.set("H"); // CA-FILES-HELD
        CA_STATE.set("C"); // CA-STATE-CONFIRM
        ED_MSG_ID.set("BI004E");
        formatMessage();
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
        endTask();
    }

    private void checkUpdateResp() {
        if (eq(WS_RESP, Cics.NORMAL)) {
            // Continue.
        } else if (eq(WS_RESP, Cics.NOTAUTH) || eq(WS_RESP, Cics.INVREQ) || eq(WS_RESP, Cics.DISABLED)) {
            updatesOnHold();
        } else {
            fileFailure();
        }
    }

    private void readReservation() {
        RSV_NUMBER.set(WS_RES_NO);
        respond(task.read("BIRSV", BIRSV_REC, RSV_NUMBER, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-RESERVATION");
            ER_COMMAND.set("READ BIRSV");
            ER_FILE.set("BIRSV");
            ER_RIDFLD.set(RSV_NUMBER);
            fileFailure();
        }
        if (eq(WS_RECORD_STATE, "F")) {
            WS_GUEST_NO.set(RSV_GUEST);
            readGuest();
            if (eq(WS_RECORD_STATE, "F")) {
                RTY_CODE.set(RSV_TYPE);
                readRoomType();
            }
            if (eq(WS_RECORD_STATE, "G")) {
                ER_PARAGRAPH.set("READ-RESERVATION");
                ER_COMMAND.set("READ BIGST OR BIRTY");
                ER_FILE.set("BIRSV");
                ER_RIDFLD.set(RSV_NUMBER);
                ER_DETAIL.set("GUEST OR ROOM TYPE OF RESERVATION IS MISSING");
                leaveForErrorHandler();
            }
        }
    }

    private void lockReservation() {
        WS_RES_NO.set(RI_RESNO);
        RSV_NUMBER.set(WS_RES_NO);
        respond(task.read("BIRSV", BIRSV_REC, RSV_NUMBER, true));
        if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("LOCK-RESERVATION");
            ER_COMMAND.set("READ BIRSV UPDATE");
            ER_FILE.set("BIRSV");
            ER_RIDFLD.set(RSV_NUMBER);
            checkUpdateResp();
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        }
    }

    private void unlockReservation() {
        respond(task.unlock("BIRSV"));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("UNLOCK-RESERVATION");
            ER_COMMAND.set("UNLOCK BIRSV");
            ER_FILE.set("BIRSV");
            ER_RIDFLD.set(RSV_NUMBER);
            fileFailure();
        }
    }

    private void readGuest() {
        GST_NUMBER.set(WS_GUEST_NO);
        respond(task.read("BIGST", BIGST_REC, GST_NUMBER, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-GUEST");
            ER_COMMAND.set("READ BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            fileFailure();
        }
    }

    private void readRoomType() {
        respond(task.read("BIRTY", BIRTY_REC, RTY_CODE, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-ROOM-TYPE");
            ER_COMMAND.set("READ BIRTY");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(RTY_CODE);
            fileFailure();
        }
    }

    private void readChargeCode() {
        respond(task.read("BICHG", BICHG_REC, CHG_CODE, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-CHARGE-CODE");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
    }

    private void readBalance() {
        WS_BALANCE_SUM.set(0);
        WS_FOL_RESNO.set(WS_RES_NO);
        WS_FOL_SEQ.set(0);
        respond(task.startBrowse("BIFOL", WS_FOL_KEY, WS_FOL_RESNO.width));
        ER_PARAGRAPH.set("READ-BALANCE");
        ER_FILE.set("BIFOL");
        ER_RIDFLD.set(WS_FOL_KEY);
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_COMMAND.set("STARTBR BIFOL");
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIFOL", BIFOL_REC, WS_FOL_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                if (eq(FOL_RESNO, WS_RES_NO)) {
                    WS_BALANCE_SUM.add(plus(FOL_AMOUNT, FOL_TAX));
                } else {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_COMMAND.set("READNEXT BIFOL");
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            WS_BROWSE_FILE.set("BIFOL");
            endBrowse();
        }
        RI_BALANCE.set(WS_BALANCE_SUM);
    }

    private void writeFolioLine() {
        BIFOL_REC.set(" ");
        FOL_RESNO.set(WS_RES_NO);
        FOL_SEQ.set(WS_LINE_SEQ);
        FOL_DATE.set(WS_BUSINESS_DATE);
        FOL_CODE.set(CHG_CODE);
        FOL_DESC.set(CHG_DESC);
        FOL_AMOUNT.set(WS_LINE_AMOUNT);
        FOL_TAX.set(WS_LINE_TAX);
        FOL_CHANGE_COUNT.set(0);
        respond(task.write("BIFOL", BIFOL_REC));
        ER_PARAGRAPH.set("WRITE-FOLIO-LINE");
        ER_COMMAND.set("WRITE BIFOL");
        ER_FILE.set("BIFOL");
        ER_RIDFLD.set(FOL_KEY);
        checkUpdateResp();
    }

    private void countRoomsInService() {
        WS_CAPACITY.set(0);
        WS_P1_TYPE.set(WS_TYPE_CODE);
        WS_P1_NUMBER.set(0);
        respond(task.startBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.width));
        ER_PARAGRAPH.set("COUNT-ROOMS-IN-SERVICE");
        ER_FILE.set("BIROMP1");
        ER_RIDFLD.set(WS_P1_KEY);
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_COMMAND.set("STARTBR BIROMP1");
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIROMP1", BIROM_REC, WS_P1_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                if (!eq(ROM_TYPE, WS_TYPE_CODE)) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    if (eq(ROM_STATUS, "S")) {
                        WS_CAPACITY.add(1);
                    }
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_COMMAND.set("READNEXT BIROMP1");
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            WS_BROWSE_FILE.set("BIROMP1");
            endBrowse();
        }
    }

    private void countBookedNights() {
        WS_NIGHT_TABLE.initialize();
        WS_P3_TYPE.set(WS_TYPE_CODE);
        WS_P3_ARRIVAL.set(dateOfInteger(minus(WS_ARRIVAL_DAY, 13)));
        respond(task.startBrowse("BIRSVP3", WS_P3_KEY, 0));
        ER_PARAGRAPH.set("COUNT-BOOKED-NIGHTS");
        ER_FILE.set("BIRSVP3");
        ER_RIDFLD.set(WS_P3_KEY);
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_COMMAND.set("STARTBR BIRSVP3");
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIRSVP3", BIRSV_REC, WS_P3_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL) || eq(WS_RESP, Cics.DUPKEY)) {
                if (!eq(RSV_TYPE, WS_TYPE_CODE) || cmp(RSV_ARRIVAL, WS_DEPART_DATE) >= 0) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    countOneStay();
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_COMMAND.set("READNEXT BIRSVP3");
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            WS_BROWSE_FILE.set("BIRSVP3");
            endBrowse();
        }
    }

    private void countOneStay() {
        if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) && !eq(RSV_NUMBER, WS_EXCLUDE_RESNO)) {
            WS_COVER_FROM.set(integerOfDate(RSV_ARRIVAL));
            WS_COVER_TO.set(integerOfDate(RSV_DEPART));
            if (cmp(WS_COVER_FROM, WS_ARRIVAL_DAY) < 0) {
                WS_COVER_FROM.set(WS_ARRIVAL_DAY);
            }
            if (cmp(WS_COVER_TO, WS_DEPART_DAY) > 0) {
                WS_COVER_TO.set(WS_DEPART_DAY);
            }
            for (WS_NIGHT_DAY.set(WS_COVER_FROM); cmp(WS_NIGHT_DAY, WS_COVER_TO) < 0; WS_NIGHT_DAY.add(1)) {
                WS_NIGHT_X.set(plus(minus(WS_NIGHT_DAY, WS_ARRIVAL_DAY), 1));
                WS_NIGHT_BOOKED.at(WS_NIGHT_X, 3).add(1);
            }
        }
    }

    private void endBrowse() {
        respond(task.endBrowse(WS_BROWSE_FILE));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("END-BROWSE");
            ER_COMMAND.set("ENDBR");
            ER_FILE.set(WS_BROWSE_FILE);
            fileFailure();
        }
        WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
    }

    private void editAmount() {
        ED_FUNCTION.set("E"); // ED-EDIT-AMOUNT
        callEditServices();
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
