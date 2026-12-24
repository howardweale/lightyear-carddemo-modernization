package inn;

// BIVO07 - Room and room type maintenance
final class Bivo07 extends Program {

    final Field BI07AI = text(6727, 198);
    final Field ADATEI = text(6744, 10);
    final Field AACTIONL = binary(6754, 2, 4, 0, true);
    final Field AACTIONA = text(6756, 1);
    final Field AACTIONI = text(6759, 1);
    final Field AROOMNOL = binary(6760, 2, 4, 0, true);
    final Field AROOMNOA = text(6762, 1);
    final Field AROOMNOI = text(6765, 3);
    final Field ATYPEL = binary(6768, 2, 4, 0, true);
    final Field ATYPEA = text(6770, 1);
    final Field ATYPEI = text(6773, 3);
    final Field ATDESCI = text(6781, 30);
    final Field AFLOORI = text(6816, 1);
    final Field ASTATUSL = binary(6817, 2, 4, 0, true);
    final Field ASTATUSA = text(6819, 1);
    final Field ASTATUSI = text(6822, 1);
    final Field AHKEEPL = binary(6823, 2, 4, 0, true);
    final Field AHKEEPA = text(6825, 1);
    final Field AHKEEPI = text(6828, 1);
    final Field AOCCUPI = text(6834, 7);
    final Field AMSGI = text(6846, 79);

    final Field BI07BI = text(6925, 202);
    final Field BDATEI = text(6942, 10);
    final Field BACTIONL = binary(6952, 2, 4, 0, true);
    final Field BACTIONA = text(6954, 1);
    final Field BACTIONI = text(6957, 1);
    final Field BCODEL = binary(6958, 2, 4, 0, true);
    final Field BCODEA = text(6960, 1);
    final Field BCODEI = text(6963, 3);
    final Field BDESCL = binary(6966, 2, 4, 0, true);
    final Field BDESCA = text(6968, 1);
    final Field BDESCI = text(6971, 30);
    final Field BBEDSL = binary(7001, 2, 4, 0, true);
    final Field BBEDSA = text(7003, 1);
    final Field BBEDSI = text(7006, 1);
    final Field BMAXOCCL = binary(7007, 2, 4, 0, true);
    final Field BMAXOCCA = text(7009, 1);
    final Field BMAXOCCI = text(7012, 1);
    final Field BRATEL = binary(7013, 2, 4, 0, true);
    final Field BRATEA = text(7015, 1);
    final Field BRATEI = text(7018, 9);
    final Field BROOMSI = text(7032, 3);
    final Field BINSERVI = text(7040, 3);
    final Field BMSGI = text(7048, 79);

    final Field WS_PROGRAM = text(7127, 8);

    final Field WS_FUNCTION = text(7135, 3);

    final Field WS_ROOM_SCREEN = text(7138, 5);

    final Field WS_TYPE_SCREEN = text(7143, 5);

    final Field WS_ROOM_INPUT = text(7148, 55);
    final Field RM_ACTION = text(7148, 1);
    final Field RM_ROOMNO = text(7149, 3);
    final Field RM_DATA = text(7152, 5);
    final Field RM_TYPE = text(7152, 3);
    final Field RM_STATUS = text(7155, 1);
    final Field RM_HKEEP = text(7156, 1);
    final Field RM_TDESC = text(7157, 30);
    final Field RM_FLOOR = text(7187, 1);
    final Field RM_OCCUP = text(7188, 7);
    final Field RM_SENT = text(7195, 5);
    final Field RM_SHOWN_ROOMNO = display(7200, 3, 3, 0, false);

    final Field WS_TYPE_INPUT = text(7203, 95);
    final Field RT_ACTION = text(7203, 1);
    final Field RT_CODE = text(7204, 3);
    final Field RT_DATA = text(7207, 41);
    final Field RT_DESC = text(7207, 30);
    final Field RT_BEDS = text(7237, 1);
    final Field RT_MAXOCC = text(7238, 1);
    final Field RT_RATE = text(7239, 9);
    final Field RT_ROOMS = text(7248, 3);
    final Field RT_INSERV = text(7251, 3);
    final Field RT_SENT = text(7254, 41);
    final Field RT_SENT_DESC = text(7254, 30);
    final Field RT_SENT_BEDS = text(7284, 1);
    final Field RT_SENT_MAXOCC = text(7285, 1);
    final Field RT_SENT_RATE = text(7286, 9);
    final Field RT_SHOWN_CODE = text(7295, 3);

    final Field WS_ROOM_SENT = text(7298, 5);
    final Field SN_TYPE = text(7298, 3);
    final Field SN_STATUS = text(7301, 1);
    final Field SN_HKEEP = text(7302, 1);

    final Field WS_SLOT = display(7303, 1, 1, 0, false);
    final Field WS_BUSINESS_DATE = display(7304, 8, 8, 0, false);
    final Field WS_ROOM_NO = display(7312, 3, 3, 0, false);
    final Field WS_OCCUP_EDIT = display(7315, 7, 7, 0, false);
    final Field WS_COUNT_EDIT = edited(7322, 3, "ZZ9");
    final Field WS_SEEN_COUNT = display(7325, 7, 7, 0, false);
    final Field WS_OLD_COUNT = packed(7332, 4, 7, 0, false);
    final Field WS_NEW_COUNT = packed(7336, 4, 7, 0, false);
    final Field WS_DIGIT = display(7340, 1, 1, 0, false);
    final Field WS_OLD_TYPE = text(7341, 3);
    final Field WS_OLD_STATUS = text(7344, 1);
    final Field WS_OLD_HKEEP = text(7345, 1);
    final Field WS_OLD_OCCUPIED = display(7346, 7, 7, 0, false);
    final Field WS_READ_COUNT = display(7353, 7, 7, 0, false);
    final Field WS_OLD_DESC = text(7360, 30);
    final Field WS_OLD_BEDS = display(7390, 1, 1, 0, false);
    final Field WS_OLD_MAXOCC = display(7391, 1, 1, 0, false);
    final Field WS_OLD_RATE = packed(7392, 4, 7, 2, true);
    final Field WS_NEW_DESC = text(7396, 30);
    final Field WS_NEW_BEDS = display(7426, 1, 1, 0, false);
    final Field WS_NEW_MAXOCC = display(7427, 1, 1, 0, false);
    final Field WS_NEW_RATE = packed(7428, 4, 7, 2, true);
    final Field WS_CHECK_TYPE = text(7432, 3);
    final Field WS_ROOMS = display(7435, 5, 5, 0, false);
    final Field WS_IN_SERVICE = display(7440, 5, 5, 0, false);
    final Field WS_RESERVED = display(7445, 5, 5, 0, false);
    final Field WS_LARGER = display(7450, 5, 5, 0, false);
    final Field WS_CAPACITY = display(7455, 5, 5, 0, true);

    final Field WS_NIGHT_LIMIT = display(7460, 3, 3, 0, false);

    final Field WS_NIGHT_TABLE = text(7463, 760);
    final Field WS_NIGHT_BOOKED = binary(7463, 2, 4, 0, false);
    final Field WS_FIRST_DAY = display(8223, 7, 7, 0, false);
    final Field WS_DAY = display(8230, 7, 7, 0, false);
    final Field WS_STAY_FROM = display(8237, 7, 7, 0, false);
    final Field WS_STAY_TO = display(8244, 7, 7, 0, false);
    final Field WS_NX = display(8251, 7, 7, 0, true);
    final Field WS_OVERBOOK_NIGHT = text(8258, 10);
    final Field WS_OVERBOOK_FLAG = text(8268, 1);
    final Field WS_NIGHTS_FLAG = text(8269, 1);
    final Field WS_SEND_MODE = text(8270, 1);
    final Field WS_ERROR_FIELD = text(8271, 1);
    final Field WS_RECORD_STATE = text(8272, 1);
    final Field WS_TYPE_STATE = text(8273, 1);
    final Field WS_KEY_STATE = text(8274, 1);

    final Field WS_INPUT_ATTR = text(8275, 1);

    final Field WS_SAVED_STATE = text(8276, 1);

    final Field WS_AUDIT_ACTION = text(8277, 1);

    final Field WS_AUDIT_FILE = text(8278, 3);

    final Field WS_AUDIT_KEY = text(8281, 10);

    final Field WS_DATE_TEXT = text(8291, 10);

    final Field WS_MESSAGE = text(8301, 79);
    final Field WS_P1_KEY = text(8380, 6);
    final Field WS_P1_TYPE = text(8380, 3);
    final Field WS_P1_NUMBER = display(8383, 3, 3, 0, false);
    final Field WS_P3_KEY = text(8386, 11);
    final Field WS_P3_TYPE = text(8386, 3);
    final Field WS_P3_ARRIVAL = display(8389, 8, 8, 0, false);
    final Field WS_BROWSE_OPEN = text(8397, 1);
    final Field WS_BROWSE_END = text(8398, 1);

    Bivo07(Cics task) {
        super(task, 8399);
        WS_PROGRAM.set("BIVO07");
        WS_FUNCTION.set("F07");
        WS_ROOM_SCREEN.set("BI07A");
        WS_TYPE_SCREEN.set("BI07B");
        zeroField(RM_SHOWN_ROOMNO);
        zeroField(WS_SLOT);
        WS_SLOT.set(1);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_ROOM_NO);
        zeroField(WS_OCCUP_EDIT);
        zeroField(WS_SEEN_COUNT);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_DIGIT);
        zeroField(WS_OLD_OCCUPIED);
        zeroField(WS_READ_COUNT);
        zeroField(WS_OLD_BEDS);
        zeroField(WS_OLD_MAXOCC);
        zeroField(WS_OLD_RATE);
        zeroField(WS_NEW_BEDS);
        zeroField(WS_NEW_MAXOCC);
        WS_NEW_MAXOCC.set(9);
        zeroField(WS_NEW_RATE);
        zeroField(WS_ROOMS);
        zeroField(WS_IN_SERVICE);
        zeroField(WS_RESERVED);
        zeroField(WS_LARGER);
        zeroField(WS_CAPACITY);
        zeroField(WS_NIGHT_LIMIT);
        WS_NIGHT_LIMIT.set(380);
        zeroTable(WS_NIGHT_BOOKED, 380, 2);
        zeroField(WS_FIRST_DAY);
        zeroField(WS_DAY);
        zeroField(WS_STAY_FROM);
        zeroField(WS_STAY_TO);
        zeroField(WS_NX);
        zeroField(WS_P1_NUMBER);
        zeroField(WS_P3_ARRIVAL);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
    }

    @Override
    void run() {
        roomsMain();
    }

    private void roomsMain() {
        // The task boundary installs BIVE00 as the abend exit.
        if (eq(EIBCALEN, BIVCCOMM.width)) {
            BIVCCOMM.set(DFHCOMMAREA.part(1, BIVCCOMM.width));
        } else {
            BIVCCOMM.initialize();
        }
        readControl();
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_MESSAGE.set(" ");
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            startRooms();
        } else {
            loadInput();
            setContext();
            if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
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
                } else if (eq(task.aid, "F4")) {
                    switchScreen();
                } else if (eq(task.aid, "F10")) {
                    nothingToConfirm();
                } else if (eq(task.aid, "F12")) {
                    clearScreen();
                } else {
                    rejectKey();
                }
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV07", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV07");
        cicsFailure();
    }

    private void startRooms() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        CA_SCREEN.set(WS_ROOM_SCREEN);
        setContext();
        clearScreen();
    }

    private void setContext() {
        CA_PROGRAM.set(WS_PROGRAM);
        CA_FUNCTION.set(WS_FUNCTION);
        CA_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
    }

    private void loadInput() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            WS_TYPE_INPUT.set(CA_INPUT.part(1, WS_TYPE_INPUT.width));
        } else {
            CA_SCREEN.set(WS_ROOM_SCREEN);
            WS_ROOM_INPUT.set(CA_INPUT.part(1, WS_ROOM_INPUT.width));
        }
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
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        CA_STATE.set("E"); // CA-STATE-ENTRY
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void switchScreen() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            CA_SCREEN.set(WS_ROOM_SCREEN);
        } else {
            CA_SCREEN.set(WS_TYPE_SCREEN);
        }
        CA_INPUT.set(" ");
        clearScreen();
    }

    private void clearScreen() {
        WS_ROOM_INPUT.initialize();
        WS_TYPE_INPUT.initialize();
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_ROOM_NO.set(0);
        CA_ROOM_TYPE.set(" ");
        CA_COUNTERS.initialize();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void leaveConfirm() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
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
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            receiveTypeScreen();
        } else {
            receiveRoomScreen();
        }
    }

    private void receiveRoomScreen() {
        respond(task.receive(Maps.BI07A, BI07AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            RM_ACTION.set(AACTIONI);
            RM_ROOMNO.set(AROOMNOI);
            RM_TYPE.set(ATYPEI);
            RM_STATUS.set(ASTATUSI);
            RM_HKEEP.set(AHKEEPI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            RM_ACTION.set(" ");
            RM_ROOMNO.set(" ");
            RM_DATA.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-ROOM-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI07A");
            cicsFailure();
        }
        RM_ACTION.cleanInput();
        RM_ROOMNO.cleanInput();
        RM_DATA.cleanInput();
        RM_ACTION.set(upperCase(RM_ACTION));
        RM_DATA.set(upperCase(RM_DATA));
        RM_TYPE.set(trimLeading(RM_TYPE));
    }

    private void receiveTypeScreen() {
        respond(task.receive(Maps.BI07B, BI07BI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            RT_ACTION.set(BACTIONI);
            RT_CODE.set(BCODEI);
            RT_DESC.set(BDESCI);
            RT_BEDS.set(BBEDSI);
            RT_MAXOCC.set(BMAXOCCI);
            RT_RATE.set(BRATEI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            RT_ACTION.set(" ");
            RT_CODE.set(" ");
            RT_DATA.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-TYPE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI07B");
            cicsFailure();
        }
        RT_ACTION.cleanInput();
        RT_CODE.cleanInput();
        RT_DATA.cleanInput();
        RT_ACTION.set(upperCase(RT_ACTION));
        RT_CODE.set(upperCase(RT_CODE));
        RT_CODE.set(trimLeading(RT_CODE));
        RT_DESC.set(trimLeading(RT_DESC));
    }

    private void sendScreen() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            sendTypeScreen();
        } else {
            sendRoomScreen();
        }
    }

    private void sendRoomScreen() {
        BI07AI.set(LOW);
        ADATEI.set(WS_DATE_TEXT);
        AACTIONI.set(RM_ACTION);
        AROOMNOI.set(RM_ROOMNO);
        ATYPEI.set(RM_TYPE);
        ATDESCI.set(RM_TDESC);
        AFLOORI.set(RM_FLOOR);
        ASTATUSI.set(RM_STATUS);
        AHKEEPI.set(RM_HKEEP);
        AOCCUPI.set(RM_OCCUP);
        setRoomAttributes();
        AMSGI.set(WS_MESSAGE);
        RM_SENT.set(RM_DATA);
        CA_INPUT.part(1, WS_ROOM_INPUT.width).set(WS_ROOM_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI07A, BI07AI, true, false));
        } else {
            respond(task.send(Maps.BI07A, BI07AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-ROOM-SCREEN");
            ER_COMMAND.set("SEND MAP BI07A");
            cicsFailure();
        }
    }

    private void sendTypeScreen() {
        BI07BI.set(LOW);
        BDATEI.set(WS_DATE_TEXT);
        BACTIONI.set(RT_ACTION);
        BCODEI.set(RT_CODE);
        BDESCI.set(RT_DESC);
        BBEDSI.set(RT_BEDS);
        BMAXOCCI.set(RT_MAXOCC);
        BRATEI.set(RT_RATE);
        BROOMSI.set(RT_ROOMS);
        BINSERVI.set(RT_INSERV);
        setTypeAttributes();
        BMSGI.set(WS_MESSAGE);
        RT_SENT.set(RT_DATA);
        CA_INPUT.part(1, WS_TYPE_INPUT.width).set(WS_TYPE_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI07B, BI07BI, true, false));
        } else {
            respond(task.send(Maps.BI07B, BI07BI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-TYPE-SCREEN");
            ER_COMMAND.set("SEND MAP BI07B");
            cicsFailure();
        }
    }

    private void setRoomAttributes() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            WS_INPUT_ATTR.set(AT_ASKIP_FSET);
        } else {
            WS_INPUT_ATTR.set(AT_UNPROT_FSET);
        }
        AACTIONA.set(WS_INPUT_ATTR);
        AROOMNOA.set(WS_INPUT_ATTR);
        ATYPEA.set(WS_INPUT_ATTR);
        ASTATUSA.set(WS_INPUT_ATTR);
        AHKEEPA.set(WS_INPUT_ATTR);
        if (eq(WS_ERROR_FIELD, "A")) {
            AACTIONA.set(AT_UNPROT_BRT_FSET);
            AACTIONL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "K")) {
            AROOMNOA.set(AT_UNPROT_BRT_FSET);
            AROOMNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "T")) {
            ATYPEA.set(AT_UNPROT_BRT_FSET);
            ATYPEL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "S")) {
            ASTATUSA.set(AT_UNPROT_BRT_FSET);
            ASTATUSL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "H")) {
            AHKEEPA.set(AT_UNPROT_BRT_FSET);
            AHKEEPL.set(AT_CURSOR_LENGTH);
        } else {
            AACTIONL.set(AT_CURSOR_LENGTH);
        }
    }

    private void setTypeAttributes() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            WS_INPUT_ATTR.set(AT_ASKIP_FSET);
        } else {
            WS_INPUT_ATTR.set(AT_UNPROT_FSET);
        }
        BACTIONA.set(WS_INPUT_ATTR);
        BCODEA.set(WS_INPUT_ATTR);
        BDESCA.set(WS_INPUT_ATTR);
        BBEDSA.set(WS_INPUT_ATTR);
        BMAXOCCA.set(WS_INPUT_ATTR);
        BRATEA.set(WS_INPUT_ATTR);
        if (eq(WS_ERROR_FIELD, "A")) {
            BACTIONA.set(AT_UNPROT_BRT_FSET);
            BACTIONL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "K")) {
            BCODEA.set(AT_UNPROT_BRT_FSET);
            BCODEL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            BDESCA.set(AT_UNPROT_BRT_FSET);
            BDESCL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "B")) {
            BBEDSA.set(AT_UNPROT_BRT_FSET);
            BBEDSL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            BMAXOCCA.set(AT_UNPROT_BRT_FSET);
            BMAXOCCL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "R")) {
            BRATEA.set(AT_UNPROT_BRT_FSET);
            BRATEL.set(AT_CURSOR_LENGTH);
        } else {
            BACTIONL.set(AT_CURSOR_LENGTH);
        }
    }

    private void checkEntries() {
        receiveScreen();
        CA_COUNTERS.initialize();
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            checkTypeEntries();
        } else {
            checkRoomEntries();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkRoomEntries() {
        if (!eq(RM_ACTION, "A") && !eq(RM_ACTION, "C") && !eq(RM_ACTION, "D") && !eq(RM_ACTION, "I")) {
            WS_ERROR_FIELD.set("A"); // WS-ERROR-ACTION
            ED_MSG_ID.set("BI016E");
            formatMessage();
        } else if (eq(RM_ROOMNO, " ")) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI009E");
            formatMessage();
        } else {
            checkRoomNumber();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            readRoom();
            if (eq(RM_ACTION, "A")) {
                checkRoomAdd();
            } else if (eq(WS_RECORD_STATE, "G")) {
                clearRoom();
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                ED_MSG_ID.set("BI704E");
                formatMessage();
            } else if (eq(RM_ACTION, "C")) {
                checkRoomChange();
            } else if (eq(RM_ACTION, "D")) {
                checkRoomDelete();
            } else {
                showRoom();
            }
        }
    }

    private void checkRoomNumber() {
        RM_ROOMNO.set(trim(RM_ROOMNO));
        if (numeric(RM_ROOMNO) && !eq(RM_ROOMNO.part(1, 1), "0") && !eq(RM_ROOMNO.part(2, 2), "00")) {
            WS_ROOM_NO.set(RM_ROOMNO);
            WS_DIGIT.set(RM_ROOMNO.part(1, 1));
        } else {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI702E");
            formatMessage();
        }
    }

    private void checkRoomAdd() {
        RM_TDESC.set(" ");
        RM_OCCUP.set(" ");
        RM_FLOOR.set(WS_DIGIT);
        RM_SHOWN_ROOMNO.set(WS_ROOM_NO);
        if (eq(RM_STATUS, " ")) {
            RM_STATUS.set("S");
        }
        if (eq(RM_HKEEP, " ")) {
            RM_HKEEP.set("C");
        }
        if (eq(WS_RECORD_STATE, "F")) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI703E");
            formatRoomMessage();
        } else if (eq(RM_TYPE, " ")) {
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            ED_MSG_ID.set("BI009E");
            formatMessage();
        } else {
            checkRoomFields();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_ACTION.set("A"); // CA-ACTION-ADD
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void checkRoomFields() {
        RTY_CODE.set(RM_TYPE);
        readType();
        if (eq(WS_TYPE_STATE, "F")) {
            RM_TDESC.set(RTY_DESC);
        } else {
            RM_TDESC.set(" ");
        }
        if (eq(WS_TYPE_STATE, "G")) {
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            ED_MSG_ID.set("BI013E");
            formatMessage();
        } else if (!eq(RM_STATUS, "S") && !eq(RM_STATUS, "O")) {
            WS_ERROR_FIELD.set("S"); // WS-ERROR-STATUS
            ED_MSG_ID.set("BI705E");
            formatMessage();
        } else if (!eq(RM_HKEEP, "C") && !eq(RM_HKEEP, "D")) {
            WS_ERROR_FIELD.set("H"); // WS-ERROR-HKEEP
            ED_MSG_ID.set("BI706E");
            formatMessage();
        }
    }

    private void checkRoomChange() {
        mergeRoomInput();
        showRoomDerived();
        checkRoomFields();
        if (eq(WS_ERROR_FIELD, " ")) {
            testRoomChangeRules();
        }
        if (!eq(WS_ERROR_FIELD, " ")) {
            // Continue.
        } else if (eq(RM_TYPE, WS_OLD_TYPE) && eq(RM_STATUS, WS_OLD_STATUS) && eq(RM_HKEEP, WS_OLD_HKEEP)) {
            ED_MSG_ID.set("BI007I");
            formatMessage();
        } else {
            keepRoomCounter();
            CA_ACTION.set("C"); // CA-ACTION-CHANGE
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void mergeRoomInput() {
        if (eq(WS_ROOM_NO, RM_SHOWN_ROOMNO)) {
            WS_KEY_STATE.set("Y"); // WS-SAME-KEY
        } else {
            WS_KEY_STATE.set("N"); // WS-OTHER-KEY
        }
        WS_ROOM_SENT.set(RM_SENT);
        if (eq(RM_TYPE, " ") || (eq(WS_KEY_STATE, "N") && eq(RM_TYPE, SN_TYPE))) {
            RM_TYPE.set(WS_OLD_TYPE);
        }
        if (eq(RM_STATUS, " ") || (eq(WS_KEY_STATE, "N") && eq(RM_STATUS, SN_STATUS))) {
            RM_STATUS.set(WS_OLD_STATUS);
        }
        if (eq(RM_HKEEP, " ") || (eq(WS_KEY_STATE, "N") && eq(RM_HKEEP, SN_HKEEP))) {
            RM_HKEEP.set(WS_OLD_HKEEP);
        }
        RM_SHOWN_ROOMNO.set(WS_ROOM_NO);
    }

    private void testRoomChangeRules() {
        if (eq(RM_STATUS, "O") && eq(WS_OLD_STATUS, "S")) {
            WS_ERROR_FIELD.set("S"); // WS-ERROR-STATUS
        } else {
            if (!eq(RM_TYPE, WS_OLD_TYPE)) {
                WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            // Continue.
        } else if (!eq(WS_OLD_OCCUPIED, 0)) {
            setOccupiedMessage();
        } else if (eq(WS_OLD_STATUS, "S")) {
            WS_CHECK_TYPE.set(WS_OLD_TYPE);
            checkOverbooking();
            if (eq(WS_OVERBOOK_FLAG, "Y")) {
                setOverbookedMessage();
            } else {
                WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
            }
        } else {
            WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        }
    }

    private void setOccupiedMessage() {
        ED_MSG_ID.set("BI707E");
        formatRoomMessage();
    }

    private void setOverbookedMessage() {
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(WS_CHECK_TYPE);
        ED_VALUE.at(2, 20).set(WS_OVERBOOK_NIGHT);
        ED_MSG_ID.set("BI708E");
        formatMessageValues();
    }

    private void checkRoomDelete() {
        showRoom();
        testRoomDeleteRules();
        if (eq(WS_ERROR_FIELD, " ")) {
            keepRoomCounter();
            CA_ACTION.set("D"); // CA-ACTION-DELETE
            CA_STATE.set("D"); // CA-STATE-DELETE
            ED_MSG_ID.set("BI018W");
            formatMessage();
        } else {
            clearRoom();
        }
    }

    private void testRoomDeleteRules() {
        if (!eq(WS_OLD_OCCUPIED, 0)) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            setOccupiedMessage();
        } else {
            countRoomReservations();
            if (cmp(WS_RESERVED, 0) > 0) {
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                ED_MSG_ID.set("BI709E");
                formatRoomMessage();
            }
        }
        if (eq(WS_ERROR_FIELD, " ") && eq(WS_OLD_STATUS, "S")) {
            WS_CHECK_TYPE.set(WS_OLD_TYPE);
            checkOverbooking();
            if (eq(WS_OVERBOOK_FLAG, "Y")) {
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                setOverbookedMessage();
            }
        }
    }

    private void showRoom() {
        RM_TYPE.set(WS_OLD_TYPE);
        RM_STATUS.set(WS_OLD_STATUS);
        RM_HKEEP.set(WS_OLD_HKEEP);
        RM_SHOWN_ROOMNO.set(WS_ROOM_NO);
        showRoomDerived();
        RTY_CODE.set(RM_TYPE);
        readType();
        if (eq(WS_TYPE_STATE, "F")) {
            RM_TDESC.set(RTY_DESC);
        } else {
            RM_TDESC.set(" ");
        }
    }

    private void showRoomDerived() {
        RM_FLOOR.set(WS_DIGIT);
        if (eq(WS_OLD_OCCUPIED, 0)) {
            RM_OCCUP.set(" ");
        } else {
            WS_OCCUP_EDIT.set(WS_OLD_OCCUPIED);
            RM_OCCUP.set(WS_OCCUP_EDIT);
        }
    }

    private void keepRoomCounter() {
        CA_ROOM_NO.set(WS_ROOM_NO);
        CA_CNT_VALUE.at(WS_SLOT, 22).set(WS_READ_COUNT);
        CA_CNT_FILE.at(WS_SLOT, 22).set("BIROM");
        CA_CNT_KEY.at(WS_SLOT, 22).set(RM_ROOMNO);
        CA_COUNTER_USED.set(1);
    }

    private void clearRoom() {
        RM_DATA.set(" ");
        RM_TDESC.set(" ");
        RM_FLOOR.set(" ");
        RM_OCCUP.set(" ");
        RM_SHOWN_ROOMNO.set(0);
        CA_ROOM_NO.set(0);
        CA_COUNTERS.initialize();
    }

    private void formatRoomMessage() {
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RM_ROOMNO);
        formatMessageValues();
    }

    private void checkTypeEntries() {
        if (!eq(RT_ACTION, "A") && !eq(RT_ACTION, "C") && !eq(RT_ACTION, "D") && !eq(RT_ACTION, "I")) {
            WS_ERROR_FIELD.set("A"); // WS-ERROR-ACTION
            ED_MSG_ID.set("BI016E");
            formatMessage();
        } else if (eq(RT_CODE, " ")) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI009E");
            formatMessage();
        } else if (!alphabeticUpper(RT_CODE) || eq(RT_CODE.part(2, 1), " ") || eq(RT_CODE.part(3, 1), " ")) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI710E");
            formatMessage();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            RTY_CODE.set(RT_CODE);
            readType();
            if (eq(RT_ACTION, "A")) {
                checkTypeAdd();
            } else if (eq(WS_TYPE_STATE, "G")) {
                clearType();
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                ED_MSG_ID.set("BI013E");
                formatMessage();
            } else if (eq(RT_ACTION, "C")) {
                checkTypeChange();
            } else if (eq(RT_ACTION, "D")) {
                checkTypeDelete();
            } else {
                showType();
            }
        }
    }

    private void checkTypeAdd() {
        RT_SHOWN_CODE.set(RT_CODE);
        WS_ROOMS.set(0);
        WS_IN_SERVICE.set(0);
        showTypeCounts();
        if (eq(WS_TYPE_STATE, "F")) {
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI711E");
            formatTypeMessage();
        } else {
            checkTypeFields();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_ACTION.set("A"); // CA-ACTION-ADD
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void checkTypeFields() {
        if (eq(RT_DESC, " ")) {
            WS_ERROR_FIELD.set("D"); // WS-ERROR-DESC
            ED_MSG_ID.set("BI009E");
        } else if (eq(RT_BEDS, " ")) {
            WS_ERROR_FIELD.set("B"); // WS-ERROR-BEDS
            ED_MSG_ID.set("BI009E");
        } else if (!numeric(RT_BEDS)) {
            WS_ERROR_FIELD.set("B"); // WS-ERROR-BEDS
            ED_MSG_ID.set("BI025E");
        } else if (cmp(RT_BEDS, "1") < 0 || cmp(RT_BEDS, "4") > 0) {
            WS_ERROR_FIELD.set("B"); // WS-ERROR-BEDS
            ED_MSG_ID.set("BI712E");
        } else if (eq(RT_MAXOCC, " ")) {
            WS_ERROR_FIELD.set("M"); // WS-ERROR-MAXOCC
            ED_MSG_ID.set("BI009E");
        } else if (!numeric(RT_MAXOCC)) {
            WS_ERROR_FIELD.set("M"); // WS-ERROR-MAXOCC
            ED_MSG_ID.set("BI025E");
        } else if (cmp(RT_MAXOCC, RT_BEDS) < 0 || cmp(RT_MAXOCC, "6") > 0) {
            WS_ERROR_FIELD.set("M"); // WS-ERROR-MAXOCC
            ED_MSG_ID.set("BI712E");
        }
        if (!eq(WS_ERROR_FIELD, " ")) {
            formatMessage();
        } else {
            ED_AMOUNT_TEXT.set(RT_RATE);
            ED_SIGN.set(" ");
            ED_FUNCTION.set("A"); // ED-CHECK-AMOUNT
            callEditServices();
            if (eq(ED_RC, 4)) {
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RATE
                ED_MSG_ID.set("BI009E");
                formatMessage();
            } else if (!eq(ED_RC, 0)) {
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RATE
                WS_MESSAGE.set(ED_MSG_LINE);
            } else if (cmp(ED_AMOUNT, decimal("1.00")) < 0 || cmp(ED_AMOUNT, decimal("9999.99")) > 0) {
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RATE
                ED_MSG_ID.set("BI713E");
                formatMessage();
            } else {
                WS_NEW_RATE.set(ED_AMOUNT);
                WS_NEW_DESC.set(RT_DESC);
                WS_NEW_BEDS.set(RT_BEDS);
                WS_NEW_MAXOCC.set(RT_MAXOCC);
                editRate();
            }
        }
    }

    private void editRate() {
        ED_AMOUNT.set(WS_NEW_RATE);
        ED_FUNCTION.set("E"); // ED-EDIT-AMOUNT
        callEditServices();
        RT_RATE.set(ED_AMOUNT_TEXT);
    }

    private void checkTypeChange() {
        keepOldType();
        mergeTypeInput();
        WS_CHECK_TYPE.set(RT_CODE);
        countTypeRooms();
        showTypeCounts();
        checkTypeFields();
        if (eq(WS_ERROR_FIELD, " ") && cmp(WS_NEW_MAXOCC, WS_OLD_MAXOCC) < 0) {
            countAllTypeReservations();
            if (cmp(WS_LARGER, 0) > 0) {
                WS_ERROR_FIELD.set("M"); // WS-ERROR-MAXOCC
                ED_MSG_ID.set("BI723E");
                formatMessage();
            }
        }
        if (!eq(WS_ERROR_FIELD, " ")) {
            // Continue.
        } else if (eq(WS_NEW_DESC, WS_OLD_DESC) && eq(WS_NEW_BEDS, WS_OLD_BEDS) && eq(WS_NEW_MAXOCC, WS_OLD_MAXOCC) && eq(WS_NEW_RATE, WS_OLD_RATE)) {
            ED_MSG_ID.set("BI007I");
            formatMessage();
        } else {
            keepTypeCounter();
            CA_ACTION.set("C"); // CA-ACTION-CHANGE
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void keepOldType() {
        WS_OLD_DESC.set(RTY_DESC);
        WS_OLD_BEDS.set(RTY_BEDS);
        WS_OLD_MAXOCC.set(RTY_MAXOCC);
        WS_OLD_RATE.set(RTY_RATE);
    }

    private void mergeTypeInput() {
        if (eq(RT_CODE, RT_SHOWN_CODE)) {
            WS_KEY_STATE.set("Y"); // WS-SAME-KEY
        } else {
            WS_KEY_STATE.set("N"); // WS-OTHER-KEY
        }
        if (eq(RT_DESC, " ") || (eq(WS_KEY_STATE, "N") && eq(RT_DESC, RT_SENT_DESC))) {
            RT_DESC.set(WS_OLD_DESC);
        }
        if (eq(RT_BEDS, " ") || (eq(WS_KEY_STATE, "N") && eq(RT_BEDS, RT_SENT_BEDS))) {
            RT_BEDS.set(WS_OLD_BEDS);
        }
        if (eq(RT_MAXOCC, " ") || (eq(WS_KEY_STATE, "N") && eq(RT_MAXOCC, RT_SENT_MAXOCC))) {
            RT_MAXOCC.set(WS_OLD_MAXOCC);
        }
        if (eq(RT_RATE, " ") || (eq(WS_KEY_STATE, "N") && eq(RT_RATE, RT_SENT_RATE))) {
            WS_NEW_RATE.set(WS_OLD_RATE);
            editRate();
        }
        RT_SHOWN_CODE.set(RT_CODE);
    }

    private void checkTypeDelete() {
        showType();
        countAllTypeReservations();
        if (cmp(WS_ROOMS, 0) > 0 || cmp(WS_RESERVED, 0) > 0) {
            clearType();
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI714E");
            formatTypeMessage();
        } else {
            keepTypeCounter();
            CA_ACTION.set("D"); // CA-ACTION-DELETE
            CA_STATE.set("D"); // CA-STATE-DELETE
            ED_MSG_ID.set("BI018W");
            formatMessage();
        }
    }

    private void showType() {
        keepOldType();
        RT_DESC.set(RTY_DESC);
        RT_BEDS.set(WS_OLD_BEDS);
        RT_MAXOCC.set(WS_OLD_MAXOCC);
        WS_NEW_RATE.set(WS_OLD_RATE);
        editRate();
        RT_SHOWN_CODE.set(RT_CODE);
        WS_CHECK_TYPE.set(RT_CODE);
        countTypeRooms();
        showTypeCounts();
    }

    private void showTypeCounts() {
        WS_COUNT_EDIT.set(WS_ROOMS);
        RT_ROOMS.set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(WS_IN_SERVICE);
        RT_INSERV.set(WS_COUNT_EDIT);
    }

    private void keepTypeCounter() {
        CA_ROOM_TYPE.set(RT_CODE);
        CA_CNT_VALUE.at(WS_SLOT, 22).set(RTY_CHANGE_COUNT);
        CA_CNT_FILE.at(WS_SLOT, 22).set("BIRTY");
        CA_CNT_KEY.at(WS_SLOT, 22).set(RT_CODE);
        CA_COUNTER_USED.set(1);
    }

    private void clearType() {
        RT_DATA.set(" ");
        RT_ROOMS.set(" ");
        RT_INSERV.set(" ");
        RT_SHOWN_CODE.set(" ");
        CA_ROOM_TYPE.set(" ");
        CA_COUNTERS.initialize();
    }

    private void formatTypeMessage() {
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(RT_CODE);
        formatMessageValues();
    }

    private void countTypeRooms() {
        WS_ROOMS.set(0);
        WS_IN_SERVICE.set(0);
        WS_P1_TYPE.set(WS_CHECK_TYPE);
        WS_P1_NUMBER.set(0);
        respond(task.startBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.width));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("COUNT-TYPE-ROOMS");
            ER_COMMAND.set("STARTBR BIROMP1");
            ER_FILE.set("BIROMP1");
            ER_RIDFLD.set(WS_P1_KEY);
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIROMP1", BIROM_REC, WS_P1_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                if (!eq(ROM_TYPE, WS_CHECK_TYPE)) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    WS_ROOMS.add(1);
                    if (eq(ROM_STATUS, "S")) {
                        WS_IN_SERVICE.add(1);
                    }
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_PARAGRAPH.set("COUNT-TYPE-ROOMS");
                ER_COMMAND.set("READNEXT BIROMP1");
                ER_FILE.set("BIROMP1");
                ER_RIDFLD.set(WS_P1_KEY);
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse("BIROMP1"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("COUNT-TYPE-ROOMS");
                ER_COMMAND.set("ENDBR BIROMP1");
                ER_FILE.set("BIROMP1");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
    }

    private void countAllTypeReservations() {
        WS_CHECK_TYPE.set(RT_CODE);
        WS_P3_ARRIVAL.set(0);
        WS_NIGHTS_FLAG.set("N"); // WS-SKIP-NIGHTS
        scanTypeReservations();
    }

    // The type and arrival path can have several reservations at one key.
    private void scanTypeReservations() {
        WS_RESERVED.set(0);
        WS_LARGER.set(0);
        if (eq(WS_NIGHTS_FLAG, "Y")) {
            WS_NIGHT_TABLE.initialize();
        }
        WS_P3_TYPE.set(WS_CHECK_TYPE);
        startP3Browse();
        if (eq(WS_BROWSE_END, "N")) {
            nextP3Record();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            if (!eq(RSV_TYPE, WS_CHECK_TYPE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                WS_RESERVED.add(1);
                if (eq(RSV_STATUS, "B") && cmp(RSV_GUESTS, WS_NEW_MAXOCC) > 0) {
                    WS_LARGER.add(1);
                }
                if (eq(WS_NIGHTS_FLAG, "Y")) {
                    if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) && cmp(RSV_DEPART, WS_BUSINESS_DATE) > 0) {
                        addStayNights();
                    }
                }
                nextP3Record();
            }
        }
        endP3Browse();
    }

    private void addStayNights() {
        WS_STAY_FROM.set(integerOfDate(RSV_ARRIVAL));
        if (cmp(WS_STAY_FROM, WS_FIRST_DAY) < 0) {
            WS_STAY_FROM.set(WS_FIRST_DAY);
        }
        WS_STAY_TO.set(integerOfDate(RSV_DEPART));
        for (WS_DAY.set(WS_STAY_FROM); cmp(WS_DAY, WS_STAY_TO) < 0; WS_DAY.add(1)) {
            WS_NX.set(plus(minus(WS_DAY, WS_FIRST_DAY), 1));
            if (cmp(WS_NX, WS_NIGHT_LIMIT) <= 0) {
                WS_NIGHT_BOOKED.at(WS_NX, 2).add(1);
            }
        }
    }

    // Test each night with one fewer in-service room.
    private void checkOverbooking() {
        WS_OVERBOOK_FLAG.set("N"); // WS-NOT-OVERBOOKED
        WS_OVERBOOK_NIGHT.set(" ");
        countTypeRooms();
        WS_CAPACITY.set(minus(WS_IN_SERVICE, 1));
        WS_FIRST_DAY.set(integerOfDate(WS_BUSINESS_DATE));
        WS_P3_ARRIVAL.set(dateOfInteger(minus(WS_FIRST_DAY, 14)));
        WS_NEW_MAXOCC.set(9);
        WS_NIGHTS_FLAG.set("Y"); // WS-COUNT-NIGHTS
        scanTypeReservations();
        for (WS_NX.set(1); !(cmp(WS_NX, WS_NIGHT_LIMIT) > 0 || eq(WS_OVERBOOK_FLAG, "Y")); WS_NX.add(1)) {
            if (cmp(WS_NIGHT_BOOKED.at(WS_NX, 2), WS_CAPACITY) > 0) {
                WS_OVERBOOK_FLAG.set("Y"); // WS-OVERBOOKED
                ED_DATE.set(dateOfInteger(minus(plus(WS_FIRST_DAY, WS_NX), 1)));
                ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
                callEditServices();
                WS_OVERBOOK_NIGHT.set(ED_DATE_TEXT);
            }
        }
    }

    private void countRoomReservations() {
        WS_RESERVED.set(0);
        WS_P3_KEY.set(LOW);
        startP3Browse();
        if (eq(WS_BROWSE_END, "N")) {
            nextP3Record();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            if (eq(RSV_ROOM, WS_ROOM_NO)) {
                WS_RESERVED.add(1);
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                nextP3Record();
            }
        }
        endP3Browse();
    }

    private void startP3Browse() {
        respond(task.startBrowse("BIRSVP3", WS_P3_KEY, 0));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("START-P3-BROWSE");
            ER_COMMAND.set("STARTBR BIRSVP3");
            ER_FILE.set("BIRSVP3");
            ER_RIDFLD.set(WS_P3_KEY);
            fileFailure();
        }
    }

    private void nextP3Record() {
        respond(task.browse("BIRSVP3", BIRSV_REC, WS_P3_KEY, false));
        if (eq(WS_RESP, Cics.NORMAL) || eq(WS_RESP, Cics.DUPKEY)) {
            // Continue.
        } else if (eq(WS_RESP, Cics.ENDFILE)) {
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("NEXT-P3-RECORD");
            ER_COMMAND.set("READNEXT BIRSVP3");
            ER_FILE.set("BIRSVP3");
            ER_RIDFLD.set(WS_P3_KEY);
            fileFailure();
        }
    }

    private void endP3Browse() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse("BIRSVP3"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("END-P3-BROWSE");
                ER_COMMAND.set("ENDBR BIRSVP3");
                ER_FILE.set("BIRSVP3");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
    }

    private void confirmUpdate() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            WS_SAVED_STATE.set(CA_STATE);
            CA_STATE.set("E"); // CA-STATE-ENTRY
            if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
                applyType();
            } else {
                applyRoom();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void applyRoom() {
        WS_ROOM_NO.set(RM_ROOMNO);
        WS_DIGIT.set(RM_ROOMNO.part(1, 1));
        WS_AUDIT_FILE.set("ROM");
        WS_AUDIT_KEY.set(RM_ROOMNO);
        if (eq(CA_ACTION, "A")) {
            applyRoomAdd();
        } else if (eq(CA_ACTION, "C")) {
            applyRoomChange();
        } else {
            applyRoomDelete();
        }
    }

    private void applyRoomAdd() {
        RTY_CODE.set(RM_TYPE);
        lockType();
        if (eq(WS_TYPE_STATE, "G")) {
            rollBack();
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            ED_MSG_ID.set("BI013E");
            formatMessage();
        } else {
            RM_TDESC.set(RTY_DESC);
            BIROM_REC.set(" ");
            ROM_NUMBER.set(WS_ROOM_NO);
            ROM_P1_NUMBER.set(WS_ROOM_NO);
            ROM_TYPE.set(RM_TYPE);
            ROM_FLOOR.set(WS_DIGIT);
            ROM_STATUS.set(RM_STATUS);
            ROM_HKEEP.set(RM_HKEEP);
            ROM_OCCUPIED_BY.set(0);
            ROM_CHANGE_COUNT.set(0);
            respond(task.write("BIROM", BIROM_REC));
            if (eq(WS_RESP, Cics.NORMAL)) {
                WS_AUDIT_ACTION.set("A");
                finishUpdate();
                ED_MSG_ID.set("BI715I");
                formatRoomMessage();
            } else if (eq(WS_RESP, Cics.DUPREC)) {
                rollBack();
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                ED_MSG_ID.set("BI703E");
                formatRoomMessage();
            } else {
                ER_PARAGRAPH.set("APPLY-ROOM-ADD");
                ER_COMMAND.set("WRITE BIROM");
                ER_FILE.set("BIROM");
                ER_RIDFLD.set(ROM_NUMBER);
                checkUpdateResp();
            }
        }
    }

    private void applyRoomChange() {
        checkCurrentRoom();
        if (eq(WS_RECORD_STATE, "F")) {
            if (!eq(RM_TYPE, WS_OLD_TYPE)) {
                RTY_CODE.set(RM_TYPE);
                readType();
                if (eq(WS_TYPE_STATE, "G")) {
                    WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
                    ED_MSG_ID.set("BI013E");
                    formatMessage();
                }
            }
            if (eq(WS_ERROR_FIELD, " ")) {
                testRoomChangeRules();
            }
            if (eq(WS_ERROR_FIELD, " ")) {
                lockCurrentRoom();
            }
            if (eq(WS_ERROR_FIELD, " ") && eq(WS_RECORD_STATE, "F")) {
                rewriteRoom();
            }
        }
    }

    private void rewriteRoom() {
        if (!eq(RM_TYPE, WS_OLD_TYPE)) {
            RTY_CODE.set(RM_TYPE);
            lockType();
        } else {
            WS_TYPE_STATE.set("F"); // WS-TYPE-FOUND
        }
        if (eq(WS_TYPE_STATE, "G")) {
            rollBack();
            WS_ERROR_FIELD.set("T"); // WS-ERROR-TYPE
            ED_MSG_ID.set("BI013E");
            formatMessage();
        } else {
            ROM_TYPE.set(RM_TYPE);
            ROM_P1_NUMBER.set(WS_ROOM_NO);
            ROM_STATUS.set(RM_STATUS);
            ROM_HKEEP.set(RM_HKEEP);
            WS_OLD_COUNT.set(ROM_CHANGE_COUNT);
            nextCount();
            ROM_CHANGE_COUNT.set(WS_NEW_COUNT);
            respond(task.rewrite("BIROM", BIROM_REC));
            ER_PARAGRAPH.set("REWRITE-ROOM");
            ER_COMMAND.set("REWRITE BIROM");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(ROM_NUMBER);
            checkUpdateResp();
            WS_AUDIT_ACTION.set("C");
            finishUpdate();
            WS_OLD_TYPE.set(ROM_TYPE);
            WS_OLD_STATUS.set(ROM_STATUS);
            WS_OLD_HKEEP.set(ROM_HKEEP);
            showRoom();
            ED_MSG_ID.set("BI716I");
            formatRoomMessage();
        }
    }

    private void applyRoomDelete() {
        checkCurrentRoom();
        if (eq(WS_RECORD_STATE, "F")) {
            testRoomDeleteRules();
            if (eq(WS_ERROR_FIELD, " ")) {
                lockCurrentRoom();
            } else {
                clearRoom();
            }
            if (eq(WS_ERROR_FIELD, " ") && eq(WS_RECORD_STATE, "F")) {
                respond(task.delete("BIROM"));
                ER_PARAGRAPH.set("APPLY-ROOM-DELETE");
                ER_COMMAND.set("DELETE BIROM");
                ER_FILE.set("BIROM");
                ER_RIDFLD.set(WS_ROOM_NO);
                checkUpdateResp();
                WS_AUDIT_ACTION.set("D");
                finishUpdate();
                clearRoom();
                ED_MSG_ID.set("BI717I");
                formatRoomMessage();
            }
        }
    }

    private void checkCurrentRoom() {
        WS_SEEN_COUNT.set(CA_CNT_VALUE.at(WS_SLOT, 22));
        readRoom();
        if (eq(WS_RECORD_STATE, "G")) {
            showRoomGone();
        } else if (!eq(WS_READ_COUNT, WS_SEEN_COUNT)) {
            showChangedRoom();
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        }
    }

    private void lockCurrentRoom() {
        lockRoom();
        if (eq(WS_RECORD_STATE, "G")) {
            rollBack();
            showRoomGone();
        } else if (!eq(ROM_CHANGE_COUNT, WS_SEEN_COUNT)) {
            rollBack();
            showChangedRoom();
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        }
    }

    private void showRoomGone() {
        clearRoom();
        WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
        ED_MSG_ID.set("BI010E");
        formatMessage();
    }

    private void showChangedRoom() {
        showRoom();
        ED_MSG_ID.set("BI005E");
        formatMessage();
    }

    private void applyType() {
        WS_AUDIT_FILE.set("RTY");
        WS_AUDIT_KEY.set(RT_CODE);
        if (eq(CA_ACTION, "A")) {
            applyTypeAdd();
        } else if (eq(CA_ACTION, "C")) {
            applyTypeChange();
        } else {
            applyTypeDelete();
        }
    }

    private void applyTypeAdd() {
        parseShownType();
        BIRTY_REC.set(" ");
        RTY_CODE.set(RT_CODE);
        moveTypeFields();
        RTY_CHANGE_COUNT.set(0);
        respond(task.write("BIRTY", BIRTY_REC));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_AUDIT_ACTION.set("A");
            finishUpdate();
            ED_MSG_ID.set("BI718I");
            formatTypeMessage();
        } else if (eq(WS_RESP, Cics.DUPREC)) {
            rollBack();
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI711E");
            formatTypeMessage();
        } else {
            ER_PARAGRAPH.set("APPLY-TYPE-ADD");
            ER_COMMAND.set("WRITE BIRTY");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(RTY_CODE);
            checkUpdateResp();
        }
    }

    private void applyTypeChange() {
        lockCurrentType();
        if (eq(WS_TYPE_STATE, "F")) {
            parseShownType();
            WS_LARGER.set(0);
            if (cmp(WS_NEW_MAXOCC, RTY_MAXOCC) < 0) {
                countAllTypeReservations();
            }
            if (cmp(WS_LARGER, 0) > 0) {
                rollBack();
                WS_ERROR_FIELD.set("M"); // WS-ERROR-MAXOCC
                ED_MSG_ID.set("BI723E");
                formatMessage();
            } else {
                moveTypeFields();
                WS_OLD_COUNT.set(RTY_CHANGE_COUNT);
                nextCount();
                RTY_CHANGE_COUNT.set(WS_NEW_COUNT);
                respond(task.rewrite("BIRTY", BIRTY_REC));
                ER_PARAGRAPH.set("APPLY-TYPE-CHANGE");
                ER_COMMAND.set("REWRITE BIRTY");
                ER_FILE.set("BIRTY");
                ER_RIDFLD.set(RTY_CODE);
                checkUpdateResp();
                WS_AUDIT_ACTION.set("C");
                finishUpdate();
                ED_MSG_ID.set("BI719I");
                formatTypeMessage();
            }
        }
    }

    private void applyTypeDelete() {
        lockCurrentType();
        if (eq(WS_TYPE_STATE, "F")) {
            WS_CHECK_TYPE.set(RT_CODE);
            countTypeRooms();
            countAllTypeReservations();
            if (cmp(WS_ROOMS, 0) > 0 || cmp(WS_RESERVED, 0) > 0) {
                rollBack();
                clearType();
                WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
                ED_MSG_ID.set("BI714E");
                formatTypeMessage();
            } else {
                respond(task.delete("BIRTY"));
                ER_PARAGRAPH.set("APPLY-TYPE-DELETE");
                ER_COMMAND.set("DELETE BIRTY");
                ER_FILE.set("BIRTY");
                ER_RIDFLD.set(RT_CODE);
                checkUpdateResp();
                WS_AUDIT_ACTION.set("D");
                finishUpdate();
                clearType();
                ED_MSG_ID.set("BI720I");
                formatTypeMessage();
            }
        }
    }

    private void lockCurrentType() {
        WS_SEEN_COUNT.set(CA_CNT_VALUE.at(WS_SLOT, 22));
        RTY_CODE.set(RT_CODE);
        lockType();
        if (eq(WS_TYPE_STATE, "G")) {
            rollBack();
            clearType();
            WS_ERROR_FIELD.set("K"); // WS-ERROR-KEY
            ED_MSG_ID.set("BI010E");
            formatMessage();
        } else if (!eq(RTY_CHANGE_COUNT, WS_SEEN_COUNT)) {
            rollBack();
            showType();
            ED_MSG_ID.set("BI005E");
            formatMessage();
            WS_TYPE_STATE.set("G"); // WS-TYPE-GONE
        }
    }

    private void parseShownType() {
        WS_NEW_DESC.set(RT_DESC);
        WS_NEW_BEDS.set(RT_BEDS);
        WS_NEW_MAXOCC.set(RT_MAXOCC);
        ED_AMOUNT_TEXT.set(RT_RATE);
        ED_SIGN.set(" ");
        ED_FUNCTION.set("A"); // ED-CHECK-AMOUNT
        callEditServices();
        WS_NEW_RATE.set(ED_AMOUNT);
    }

    private void moveTypeFields() {
        RTY_DESC.set(WS_NEW_DESC);
        RTY_BEDS.set(WS_NEW_BEDS);
        RTY_MAXOCC.set(WS_NEW_MAXOCC);
        RTY_RATE.set(WS_NEW_RATE);
    }

    private void finishUpdate() {
        writeAudit();
        commitUpdate();
        CA_COUNTERS.initialize();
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
        AU_ACTION.set(WS_AUDIT_ACTION);
        if (eq(WS_AUDIT_FILE, "ROM")) {
            AU_FILE.set("ROM");
        } else {
            AU_FILE.set("RTY");
        }
        AU_KEY.set(WS_AUDIT_KEY);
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

    private void rollBack() {
        respond(task.rollback());
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("ROLL-BACK");
            ER_COMMAND.set("SYNCPOINT ROLLBACK");
            cicsFailure();
        }
    }

    private void updatesOnHold() {
        rollBack();
        CA_FILE_HOLD.set("H"); // CA-FILES-HELD
        CA_STATE.set(WS_SAVED_STATE);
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

    private void readRoom() {
        ROM_NUMBER.set(WS_ROOM_NO);
        respond(task.read("BIROM", BIROM_REC, ROM_NUMBER, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
            keepOldRoom();
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-ROOM");
            ER_COMMAND.set("READ BIROM");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(ROM_NUMBER);
            fileFailure();
        }
    }

    private void lockRoom() {
        ROM_NUMBER.set(WS_ROOM_NO);
        respond(task.read("BIROM", BIROM_REC, ROM_NUMBER, true));
        if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("LOCK-ROOM");
            ER_COMMAND.set("READ BIROM UPDATE");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(ROM_NUMBER);
            checkUpdateResp();
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
            keepOldRoom();
        }
    }

    private void keepOldRoom() {
        WS_OLD_TYPE.set(ROM_TYPE);
        WS_OLD_STATUS.set(ROM_STATUS);
        WS_OLD_HKEEP.set(ROM_HKEEP);
        WS_OLD_OCCUPIED.set(ROM_OCCUPIED_BY);
        WS_READ_COUNT.set(ROM_CHANGE_COUNT);
    }

    private void readType() {
        respond(task.read("BIRTY", BIRTY_REC, RTY_CODE, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_TYPE_STATE.set("F"); // WS-TYPE-FOUND
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_TYPE_STATE.set("G"); // WS-TYPE-GONE
        } else {
            ER_PARAGRAPH.set("READ-TYPE");
            ER_COMMAND.set("READ BIRTY");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(RTY_CODE);
            fileFailure();
        }
    }

    private void lockType() {
        respond(task.read("BIRTY", BIRTY_REC, RTY_CODE, true));
        if (eq(WS_RESP, Cics.NOTFND)) {
            WS_TYPE_STATE.set("G"); // WS-TYPE-GONE
        } else {
            ER_PARAGRAPH.set("LOCK-TYPE");
            ER_COMMAND.set("READ BIRTY UPDATE");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(RTY_CODE);
            checkUpdateResp();
            WS_TYPE_STATE.set("F"); // WS-TYPE-FOUND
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
