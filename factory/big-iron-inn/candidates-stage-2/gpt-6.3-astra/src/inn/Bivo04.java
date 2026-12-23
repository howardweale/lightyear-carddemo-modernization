package inn;

// BIVO04 - Check-in
final class Bivo04 extends Program {

    final Field WS_ST_IX = display(6727, 3, 3, 0, false);

    final Field BI04AI = text(6730, 368);
    final Field HDDATEI = text(6747, 10);
    final Field RESNOL = binary(6757, 2, 4, 0, true);
    final Field RESNOA = text(6759, 1);
    final Field RESNOI = text(6762, 7);
    final Field GNAMEI = text(6774, 46);
    final Field RTYPEI = text(6825, 3);
    final Field TDESCI = text(6833, 30);
    final Field ARRIVALI = text(6868, 10);
    final Field DEPARTI = text(6883, 10);
    final Field GUESTSI = text(6898, 1);
    final Field NIGHTSI = text(6904, 2);
    final Field RSTATUSI = text(6911, 11);
    final Field ROOML = binary(6922, 2, 4, 0, true);
    final Field ROOMA = text(6924, 1);
    final Field ROOMI = text(6927, 3);
    final Field FREEI = text(6935, 79);
    final Field MSGLINEI = text(7019, 79);

    final Field WS_PROGRAM = text(7098, 8);

    final Field WS_FUNCTION = text(7106, 3);

    final Field WS_SCREEN_ID = text(7109, 5);

    final Field WS_FREE_LIMIT = display(7114, 2, 2, 0, false);

    final Field WS_CHECKIN_INPUT = text(7116, 210);
    final Field CK_FIELDS = text(7116, 10);
    final Field CK_RESNO = text(7116, 7);
    final Field CK_ROOM = text(7123, 3);
    final Field CK_SHOWN = text(7126, 192);
    final Field CK_GNAME = text(7126, 46);
    final Field CK_TYPE = text(7172, 3);
    final Field CK_TDESC = text(7175, 30);
    final Field CK_ARRIVAL = text(7205, 10);
    final Field CK_DEPART = text(7215, 10);
    final Field CK_GUESTS = text(7225, 1);
    final Field CK_NIGHTS = text(7226, 2);
    final Field CK_STATUS = text(7228, 11);
    final Field CK_FREE = text(7239, 79);
    final Field CK_MODE = text(7318, 1);
    final Field CK_SHOWN_RESNO = display(7319, 7, 7, 0, false);
    final Field WS_SLOT_RSV = display(7326, 1, 1, 0, false);
    final Field WS_SLOT_ROM = display(7327, 1, 1, 0, false);
    final Field WS_STATUS_CODE = text(7328, 1);
    final Field WS_STATUS_NAME = text(7329, 11);
    final Field WS_BUSINESS_DATE = display(7388, 8, 8, 0, false);
    final Field WS_RES_NO = display(7396, 7, 7, 0, false);
    final Field WS_ROOM_NO = display(7403, 3, 3, 0, false);
    final Field WS_NIGHTS = display(7406, 7, 7, 0, true);
    final Field WS_FREE_COUNT = display(7413, 2, 2, 0, false);
    final Field WS_FREE_FIRST = display(7415, 3, 3, 0, false);
    final Field WS_FREE_PTR = display(7418, 3, 3, 0, false);
    final Field WS_ROOM_EDIT = display(7421, 3, 3, 0, false);
    final Field WS_NIGHTS_EDIT = edited(7424, 2, "Z9");
    final Field WS_SEEN_RSV_COUNT = display(7426, 7, 7, 0, false);
    final Field WS_SEEN_ROM_COUNT = display(7433, 7, 7, 0, false);
    final Field WS_OLD_COUNT = packed(7440, 4, 7, 0, false);
    final Field WS_NEW_COUNT = packed(7444, 4, 7, 0, false);
    final Field WS_DATE_NUMBER = display(7448, 8, 8, 0, false);
    final Field WS_DATE_YEAR = text(7448, 4);
    final Field WS_DATE_MONTH = text(7452, 2);
    final Field WS_DATE_DAY = text(7454, 2);
    final Field WS_DATE_SHOWN = text(7456, 10);
    final Field WS_NUM_TEXT = text(7466, 7);
    final Field WS_NUM_DIGITS = display(7473, 2, 2, 0, false);
    final Field WS_NUM_SPACES = display(7475, 2, 2, 0, false);
    final Field WS_NUM_VALUE = display(7477, 7, 7, 0, false);
    final Field WS_NUM_FLAG = text(7484, 1);
    final Field WS_SEND_MODE = text(7485, 1);
    final Field WS_ERROR_FIELD = text(7486, 1);
    final Field WS_RECORD_STATE = text(7487, 1);
    final Field WS_ROOM_STATE = text(7488, 1);

    final Field WS_DATE_TEXT = text(7489, 10);

    final Field WS_MESSAGE = text(7499, 79);
    final Field WS_P1_KEY = text(7578, 6);
    final Field WS_P1_TYPE = text(7578, 3);
    final Field WS_P1_NUMBER = display(7581, 3, 3, 0, false);
    final Field WS_BROWSE_OPEN = text(7584, 1);
    final Field WS_BROWSE_END = text(7585, 1);

    Bivo04(Cics task) {
        super(task, 7586);
        zeroField(WS_ST_IX);
        WS_PROGRAM.set("BIVO04");
        WS_FUNCTION.set("F04");
        WS_SCREEN_ID.set("BI04A");
        zeroField(WS_FREE_LIMIT);
        WS_FREE_LIMIT.set(19);
        zeroField(CK_SHOWN_RESNO);
        zeroField(WS_SLOT_RSV);
        WS_SLOT_RSV.set(1);
        zeroField(WS_SLOT_ROM);
        WS_SLOT_ROM.set(2);
        text(7328, 12).set("BBooked");
        text(7340, 12).set("IChecked in");
        text(7352, 12).set("OChecked out");
        text(7364, 12).set("CCanceled");
        text(7376, 12).set("NNo-show");
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_RES_NO);
        zeroField(WS_ROOM_NO);
        zeroField(WS_NIGHTS);
        zeroField(WS_FREE_COUNT);
        zeroField(WS_FREE_FIRST);
        zeroField(WS_FREE_PTR);
        zeroField(WS_ROOM_EDIT);
        zeroField(WS_SEEN_RSV_COUNT);
        zeroField(WS_SEEN_ROM_COUNT);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_DATE_NUMBER);
        zeroField(WS_NUM_DIGITS);
        zeroField(WS_NUM_SPACES);
        zeroField(WS_NUM_VALUE);
        zeroField(WS_P1_NUMBER);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
    }

    @Override
    void run() {
        checkInMain();
    }

    private void checkInMain() {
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
            startCheckIn();
        } else {
            WS_CHECKIN_INPUT.set(CA_INPUT.part(1, WS_CHECKIN_INPUT.width));
            setContext();
            if (eq(CA_STATE, "C")) {
                if (eq(task.aid, "ENTER")) {
                    checkTypedRoom();
                } else if (eq(task.aid, "F3")) {
                    returnToMenu();
                } else if (eq(task.aid, "F10")) {
                    confirmCheckIn();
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
                    clearScreen();
                } else {
                    rejectKey();
                }
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV04", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV04");
        cicsFailure();
    }

    private void startCheckIn() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        setContext();
        clearScreen();
    }

    private void setContext() {
        CA_PROGRAM.set(WS_PROGRAM);
        CA_FUNCTION.set(WS_FUNCTION);
        CA_SCREEN.set(WS_SCREEN_ID);
        CA_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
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

    private void clearScreen() {
        WS_CHECKIN_INPUT.initialize();
        CK_MODE.set(" "); // CK-MODE-EMPTY
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_RES_NO.set(0);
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
        respond(task.receive(Maps.BI04A, BI04AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            CK_RESNO.set(RESNOI);
            CK_ROOM.set(ROOMI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            CK_FIELDS.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI04A");
            cicsFailure();
        }
        CK_FIELDS.cleanInput();
    }

    private void sendScreen() {
        BI04AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        RESNOI.set(CK_RESNO);
        ROOMI.set(CK_ROOM);
        GNAMEI.set(CK_GNAME);
        RTYPEI.set(CK_TYPE);
        TDESCI.set(CK_TDESC);
        ARRIVALI.set(CK_ARRIVAL);
        DEPARTI.set(CK_DEPART);
        GUESTSI.set(CK_GUESTS);
        NIGHTSI.set(CK_NIGHTS);
        RSTATUSI.set(CK_STATUS);
        FREEI.set(CK_FREE);
        setAttributes();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_CHECKIN_INPUT.width).set(WS_CHECKIN_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI04A, BI04AI, true, false));
        } else {
            respond(task.send(Maps.BI04A, BI04AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI04A");
            cicsFailure();
        }
    }

    private void setAttributes() {
        if (eq(CA_STATE, "C")) {
            RESNOA.set(AT_ASKIP_FSET);
        } else {
            RESNOA.set(AT_UNPROT_FSET);
        }
        if (eq(CA_STATE, "C") || eq(CK_MODE, "S")) {
            ROOMA.set(AT_UNPROT_FSET);
        } else {
            ROOMA.set(AT_ASKIP_FSET);
        }
        if (eq(WS_ERROR_FIELD, "R")) {
            RESNOA.set(AT_UNPROT_BRT_FSET);
            RESNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            ROOMA.set(AT_UNPROT_BRT_FSET);
            ROOML.set(AT_CURSOR_LENGTH);
        } else if (eq(CA_STATE, "C") || eq(CK_MODE, "S")) {
            ROOML.set(AT_CURSOR_LENGTH);
        } else {
            RESNOL.set(AT_CURSOR_LENGTH);
        }
    }

    private void checkEntries() {
        receiveScreen();
        checkReservationNumber();
        if (eq(WS_ERROR_FIELD, " ")) {
            if (!eq(WS_RES_NO, CK_SHOWN_RESNO) || !eq(CK_MODE, "S") || eq(CK_ROOM, " ")) {
                showAndPropose();
            } else {
                recheckAndCheckRoom();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkTypedRoom() {
        receiveScreen();
        WS_RES_NO.set(CK_SHOWN_RESNO);
        CK_RESNO.set(WS_RES_NO);
        recheckAndCheckRoom();
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkReservationNumber() {
        WS_NUM_TEXT.set(CK_RESNO);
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
            CK_RESNO.set(WS_RES_NO);
        }
    }

    private void showAndPropose() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CK_ROOM.set(" ");
        showReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            listFreeRooms();
            if (eq(WS_FREE_COUNT, 0)) {
                CK_MODE.set("R"); // CK-MODE-REFUSED
                ED_MSG_ID.set("BI408W");
                formatMessage();
            } else {
                WS_ROOM_EDIT.set(WS_FREE_FIRST);
                CK_ROOM.set(WS_ROOM_EDIT);
                checkRoom();
            }
        }
    }

    private void recheckAndCheckRoom() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        showReservation();
        if (eq(WS_ERROR_FIELD, " ")) {
            listFreeRooms();
            checkRoom();
        }
    }

    private void showReservation() {
        readReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            clearReservation();
            ED_MSG_ID.set("BI011E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            moveReservation();
            checkCanCheckIn();
        }
    }

    private void checkCanCheckIn() {
        if (!eq(RSV_STATUS, "B")) {
            CK_MODE.set("R"); // CK-MODE-REFUSED
            CK_ROOM.set(" ");
            CK_FREE.set(" ");
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(CK_STATUS);
            ED_MSG_ID.set("BI401E");
            formatMessageValues();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else if (!eq(RSV_ARRIVAL, WS_BUSINESS_DATE)) {
            CK_MODE.set("R"); // CK-MODE-REFUSED
            CK_ROOM.set(" ");
            CK_FREE.set(" ");
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(CK_ARRIVAL);
            ED_MSG_ID.set("BI402E");
            formatMessageValues();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            CK_MODE.set("S"); // CK-MODE-READY
        }
    }

    private void moveReservation() {
        CK_SHOWN_RESNO.set(WS_RES_NO);
        CA_RES_NO.set(WS_RES_NO);
        CA_CNT_VALUE.at(WS_SLOT_RSV, 22).set(RSV_CHANGE_COUNT);
        CA_CNT_FILE.at(WS_SLOT_RSV, 22).set("BIRSV");
        CA_CNT_KEY.at(WS_SLOT_RSV, 22).set(CK_RESNO);
        CK_GNAME.set(" ");
        concatenate(CK_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        CK_TYPE.set(RSV_TYPE);
        CA_ROOM_TYPE.set(RSV_TYPE);
        CK_TDESC.set(RTY_DESC);
        WS_DATE_NUMBER.set(RSV_ARRIVAL);
        formatDate();
        CK_ARRIVAL.set(WS_DATE_SHOWN);
        WS_DATE_NUMBER.set(RSV_DEPART);
        formatDate();
        CK_DEPART.set(WS_DATE_SHOWN);
        CK_GUESTS.set(RSV_GUESTS);
        WS_NIGHTS.set(minus(integerOfDate(RSV_DEPART), integerOfDate(RSV_ARRIVAL)));
        WS_NIGHTS_EDIT.set(WS_NIGHTS);
        CK_NIGHTS.set(WS_NIGHTS_EDIT);
        WS_ST_IX.set(1);
        while (WS_ST_IX.integer() <= 5 && !eq(WS_STATUS_CODE.at(WS_ST_IX, 12), RSV_STATUS)) {
            WS_ST_IX.add(1);
        }
        if (WS_ST_IX.integer() > 5) {
            CK_STATUS.set(RSV_STATUS);
        } else {
            CK_STATUS.set(WS_STATUS_NAME.at(WS_ST_IX, 12));
        }
    }

    private void formatDate() {
        WS_DATE_SHOWN.set(" ");
        if (!eq(WS_DATE_NUMBER, 0)) {
            concatenate(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    private void clearReservation() {
        CK_ROOM.set(" ");
        CK_SHOWN.initialize();
        CK_SHOWN_RESNO.set(0);
        CA_RES_NO.set(0);
        CA_ROOM_NO.set(0);
        CK_MODE.set(" "); // CK-MODE-EMPTY
        CA_COUNTERS.initialize();
    }

    private void checkRoom() {
        WS_NUM_TEXT.set(CK_ROOM);
        parseNumber();
        if (eq(WS_NUM_FLAG, "E")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("M"); // WS-ERROR-ROOM
        } else if (eq(WS_NUM_FLAG, "B") || cmp(WS_NUM_VALUE, 999) > 0) {
            ED_MSG_ID.set("BI025E");
            formatMessage();
            WS_ERROR_FIELD.set("M"); // WS-ERROR-ROOM
        } else {
            WS_ROOM_NO.set(WS_NUM_VALUE);
            WS_ROOM_EDIT.set(WS_NUM_VALUE);
            CK_ROOM.set(WS_ROOM_EDIT);
            readRoom();
            testRoomRules();
            if (eq(WS_ROOM_STATE, "Y")) {
                CA_ROOM_NO.set(WS_ROOM_NO);
                CA_CNT_VALUE.at(WS_SLOT_ROM, 22).set(ROM_CHANGE_COUNT);
                CA_CNT_FILE.at(WS_SLOT_ROM, 22).set("BIROM");
                CA_CNT_KEY.at(WS_SLOT_ROM, 22).set(CK_ROOM);
                CA_COUNTER_USED.set(2);
                CA_STATE.set("C"); // CA-STATE-CONFIRM
                ED_MSG_ID.set("BI409I");
                formatMessage();
            }
        }
    }

    private void testRoomRules() {
        WS_ROOM_STATE.set("N"); // WS-ROOM-REFUSED
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(CK_ROOM);
        if (eq(WS_RECORD_STATE, "G")) {
            ED_MSG_ID.set("BI403E");
        } else if (!eq(ROM_TYPE, CA_ROOM_TYPE)) {
            ED_VALUE.at(2, 20).set(CA_ROOM_TYPE);
            ED_MSG_ID.set("BI404E");
        } else if (!eq(ROM_STATUS, "S")) {
            ED_MSG_ID.set("BI405E");
        } else if (!eq(ROM_OCCUPIED_BY, 0)) {
            ED_MSG_ID.set("BI406E");
        } else if (!eq(ROM_HKEEP, "C")) {
            ED_MSG_ID.set("BI407E");
        } else {
            WS_ROOM_STATE.set("Y"); // WS-ROOM-OK
        }
        if (eq(WS_ROOM_STATE, "N")) {
            formatMessageValues();
            WS_ERROR_FIELD.set("M"); // WS-ERROR-ROOM
        }
    }

    private void listFreeRooms() {
        CK_FREE.set(" ");
        WS_FREE_COUNT.set(0);
        WS_FREE_FIRST.set(0);
        WS_FREE_PTR.set(1);
        WS_P1_TYPE.set(CA_ROOM_TYPE);
        WS_P1_NUMBER.set(0);
        respond(task.startBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.width));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("LIST-FREE-ROOMS");
            ER_COMMAND.set("STARTBR BIROMP1");
            ER_FILE.set("BIROMP1");
            ER_RIDFLD.set(WS_P1_KEY);
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIROMP1", BIROM_REC, WS_P1_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                if (!eq(ROM_TYPE, CA_ROOM_TYPE)) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    addFreeRoom();
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_PARAGRAPH.set("LIST-FREE-ROOMS");
                ER_COMMAND.set("READNEXT BIROMP1");
                ER_FILE.set("BIROMP1");
                ER_RIDFLD.set(WS_P1_KEY);
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse("BIROMP1"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("LIST-FREE-ROOMS");
                ER_COMMAND.set("ENDBR BIROMP1");
                ER_FILE.set("BIROMP1");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
    }

    private void addFreeRoom() {
        if (eq(ROM_STATUS, "S") && eq(ROM_OCCUPIED_BY, 0) && eq(ROM_HKEEP, "C")) {
            WS_FREE_COUNT.add(1);
            if (eq(WS_FREE_COUNT, 1)) {
                WS_FREE_FIRST.set(ROM_NUMBER);
            }
            if (cmp(WS_FREE_COUNT, WS_FREE_LIMIT) > 0) {
                concatenate(CK_FREE, WS_FREE_PTR, "+");
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                WS_ROOM_EDIT.set(ROM_NUMBER);
                concatenate(CK_FREE, WS_FREE_PTR, WS_ROOM_EDIT, " ");
            }
        }
    }

    // The room field stays editable during confirmation. A new choice requires rechecking.
    private void confirmCheckIn() {
        receiveScreen();
        WS_NUM_TEXT.set(CK_ROOM);
        parseNumber();
        if (!eq(WS_NUM_FLAG, "G") || !eq(WS_NUM_VALUE, CA_ROOM_NO)) {
            WS_RES_NO.set(CK_SHOWN_RESNO);
            CK_RESNO.set(WS_RES_NO);
            recheckAndCheckRoom();
        } else if (eq(CTL_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            applyCheckIn();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    // Recheck the room rules before reporting a counter conflict.
    private void applyCheckIn() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        WS_RES_NO.set(CK_SHOWN_RESNO);
        WS_SEEN_RSV_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_RSV, 22));
        WS_SEEN_ROM_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_ROM, 22));
        WS_ROOM_NO.set(CA_ROOM_NO);
        lockReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            rollBack();
            clearReservation();
            ED_MSG_ID.set("BI010E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            readGuestAndType();
            moveReservation();
            checkCanCheckIn();
            if (eq(WS_ERROR_FIELD, " ")) {
                WS_ROOM_EDIT.set(WS_ROOM_NO);
                CK_ROOM.set(WS_ROOM_EDIT);
                lockRoom();
                testRoomRules();
            }
            if (!eq(WS_ERROR_FIELD, " ")) {
                rollBack();
                proposeAgain();
            } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT) || !eq(ROM_CHANGE_COUNT, WS_SEEN_ROM_COUNT)) {
                showChangedData();
            } else {
                rewriteRecords();
            }
        }
    }

    private void proposeAgain() {
        if (eq(CK_MODE, "S")) {
            listFreeRooms();
            if (eq(WS_FREE_COUNT, 0)) {
                CK_ROOM.set(" ");
            } else {
                WS_ROOM_EDIT.set(WS_FREE_FIRST);
                CK_ROOM.set(WS_ROOM_EDIT);
            }
        }
    }

    private void showChangedData() {
        rollBack();
        proposeAgain();
        ED_MSG_ID.set("BI005E");
        formatMessage();
    }

    private void rewriteRecords() {
        RSV_STATUS.set("I"); // RSV-ST-CHECKED-IN
        RSV_ROOM.set(WS_ROOM_NO);
        WS_OLD_COUNT.set(RSV_CHANGE_COUNT);
        nextCount();
        RSV_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BIRSV", BIRSV_REC));
        ER_PARAGRAPH.set("REWRITE-RECORDS");
        ER_COMMAND.set("REWRITE BIRSV");
        ER_FILE.set("BIRSV");
        ER_RIDFLD.set(RSV_NUMBER);
        checkUpdateResp();
        ROM_OCCUPIED_BY.set(WS_RES_NO);
        WS_OLD_COUNT.set(ROM_CHANGE_COUNT);
        nextCount();
        ROM_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BIROM", BIROM_REC));
        ER_COMMAND.set("REWRITE BIROM");
        ER_FILE.set("BIROM");
        ER_RIDFLD.set(ROM_NUMBER);
        checkUpdateResp();
        writeAudit();
        commitUpdate();
        CK_MODE.set("D"); // CK-MODE-DONE
        CK_STATUS.set(WS_STATUS_NAME.at(2, 12));
        listFreeRooms();
        CA_COUNTERS.initialize();
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(CK_ROOM);
        ED_MSG_ID.set("BI410I");
        formatMessageValues();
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
        AU_ACTION.set("K");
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
            readGuestAndType();
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-RESERVATION");
            ER_COMMAND.set("READ BIRSV");
            ER_FILE.set("BIRSV");
            ER_RIDFLD.set(RSV_NUMBER);
            fileFailure();
        }
    }

    private void lockReservation() {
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

    private void readGuestAndType() {
        GST_NUMBER.set(RSV_GUEST);
        respond(task.read("BIGST", BIGST_REC, GST_NUMBER, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-GUEST-AND-TYPE");
            ER_COMMAND.set("READ BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            fileFailure();
        }
        RTY_CODE.set(RSV_TYPE);
        respond(task.read("BIRTY", BIRTY_REC, RTY_CODE, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-GUEST-AND-TYPE");
            ER_COMMAND.set("READ BIRTY");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(RTY_CODE);
            fileFailure();
        }
    }

    private void readRoom() {
        ROM_NUMBER.set(WS_ROOM_NO);
        respond(task.read("BIROM", BIROM_REC, ROM_NUMBER, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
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
