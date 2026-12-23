package inn;

// BIVO01 - Room availability
final class Bivo01 extends Program {

    final Field BI01AI = text(6727, 1134);
    final Field HDDATEI = text(6744, 10);
    final Field ARRIVALL = binary(6754, 2, 4, 0, true);
    final Field ARRIVALA = text(6756, 1);
    final Field ARRIVALI = text(6759, 10);
    final Field DEPARTL = binary(6769, 2, 4, 0, true);
    final Field DEPARTA = text(6771, 1);
    final Field DEPARTI = text(6774, 10);
    final Field GUESTSL = binary(6784, 2, 4, 0, true);
    final Field GUESTSA = text(6786, 1);
    final Field GUESTSI = text(6789, 1);
    final Field NIGHTSA = text(6792, 1);
    final Field NIGHTSI = text(6795, 2);
    final Field MSGLINEI = text(7782, 79);

    final Field WS_PROGRAM = text(7861, 8);

    final Field WS_FUNCTION = text(7869, 3);

    final Field WS_SCREEN_ID = text(7872, 5);

    final Field WS_PRICER = text(7877, 8);
    final Field WS_MAX_LINES = display(7885, 2, 2, 0, false);
    final Field WS_MAX_NIGHTS = display(7887, 2, 2, 0, false);
    final Field WS_MAX_LEAD_DAYS = display(7889, 3, 3, 0, false);

    final Field WS_AVAIL_INPUT = text(7892, 522);
    final Field AI_ARRIVAL = text(7892, 10);
    final Field AI_DEPART = text(7902, 10);
    final Field AI_GUESTS = text(7912, 1);
    final Field AI_LIST_ARRIVAL = display(7913, 8, 8, 0, false);
    final Field AI_LIST_DEPART = display(7921, 8, 8, 0, false);
    final Field AI_LIST_GUESTS = display(7929, 1, 1, 0, false);
    final Field AI_NIGHTS = display(7930, 2, 2, 0, false);
    final Field AI_LINE_COUNT = display(7932, 2, 2, 0, false);
    final Field AI_LINE = text(7934, 48);
    final Field AL_SEL = text(7934, 1);
    final Field AL_TYPE = text(7935, 3);
    final Field AL_DESC = text(7938, 30);
    final Field AL_BEDS = display(7968, 1, 1, 0, false);
    final Field AL_MAXOCC = display(7969, 1, 1, 0, false);
    final Field AL_RATE = packed(7970, 4, 7, 2, true);
    final Field AL_FREE = display(7974, 3, 3, 0, false);
    final Field AL_TOTAL = packed(7977, 5, 9, 2, true);
    final Field WS_BUSINESS_DATE = display(8414, 8, 8, 0, false);
    final Field WS_BUSINESS_DAY = display(8422, 7, 7, 0, false);
    final Field WS_ARRIVAL_DATE = display(8429, 8, 8, 0, false);
    final Field WS_ARRIVAL_DAY = display(8437, 7, 7, 0, false);
    final Field WS_DEPART_DATE = display(8444, 8, 8, 0, false);
    final Field WS_DEPART_DAY = display(8452, 7, 7, 0, false);
    final Field WS_NIGHTS = display(8459, 3, 3, 0, false);
    final Field WS_GUESTS = display(8462, 1, 1, 0, false);
    final Field WS_NIGHT_DAY = display(8463, 7, 7, 0, false);
    final Field WS_LINE = display(8470, 2, 2, 0, false);
    final Field WS_FREE = display(8472, 5, 5, 0, true);
    final Field WS_FREE_LOWEST = display(8477, 5, 5, 0, true);
    final Field WS_FREE_TYPES = display(8482, 2, 2, 0, false);
    final Field WS_MARKED = display(8484, 2, 2, 0, false);
    final Field WS_MARKED_LINE = display(8486, 2, 2, 0, false);
    final Field WS_ROOM_TAXRATE = packed(8488, 3, 4, 2, true);
    final Field WS_TYPE_CODE = text(8491, 3);
    final Field WS_CAPACITY = packed(8494, 3, 5, 0, true);
    final Field WS_COVER_FROM = display(8497, 7, 7, 0, false);
    final Field WS_COVER_TO = display(8504, 7, 7, 0, false);
    final Field WS_NIGHT_X = display(8511, 2, 2, 0, false);
    final Field WS_NIGHT_TABLE = text(8513, 42);
    final Field WS_NIGHT_BOOKED = packed(8513, 3, 5, 0, true);
    final Field WS_RTY_KEY = text(8555, 3);
    final Field WS_P1_KEY = text(8558, 6);
    final Field WS_P1_TYPE = text(8558, 3);
    final Field WS_P1_NUMBER = display(8561, 3, 3, 0, false);
    final Field WS_P3_KEY = text(8564, 11);
    final Field WS_P3_TYPE = text(8564, 3);
    final Field WS_P3_ARRIVAL = display(8567, 8, 8, 0, false);
    final Field WS_BROWSE_FILE = text(8575, 8);
    final Field WS_BROWSE_OPEN = text(8583, 1);
    final Field WS_BROWSE_END = text(8584, 1);
    final Field WS_TYPES_OPEN = text(8585, 1);
    final Field WS_TYPES_END = text(8586, 1);
    final Field WS_SEND_MODE = text(8587, 1);
    final Field WS_ERROR_FIELD = text(8588, 1);
    final Field WS_ERROR_LINE = display(8589, 2, 2, 0, false);
    final Field WS_NIGHTS_EDIT = edited(8591, 2, "Z9");
    final Field WS_RATE_EDIT = edited(8593, 9, "ZZ,ZZ9.99");
    final Field WS_FREE_EDIT = edited(8602, 3, "ZZ9");
    final Field WS_TOTAL_EDIT = edited(8605, 10, "ZZZ,ZZ9.99");

    final Field WS_DATE_TEXT = text(8615, 10);

    final Field WS_MESSAGE = text(8625, 79);
    final Field MR_SEL_L = binary(6797, 2, 4, 0, true);
    final Field MR_SEL_A = text(6799, 1);
    final Field MR_SEL = text(6802, 1);
    final Field MR_TYP_A = text(6805, 1);
    final Field MR_TYP = text(6808, 3);
    final Field MR_DSC_A = text(6813, 1);
    final Field MR_DSC = text(6816, 30);
    final Field MR_BED_A = text(6848, 1);
    final Field MR_BED = text(6851, 1);
    final Field MR_MAX_A = text(6854, 1);
    final Field MR_MAX = text(6857, 1);
    final Field MR_RAT_A = text(6860, 1);
    final Field MR_RAT = text(6863, 9);
    final Field MR_FRE_A = text(6874, 1);
    final Field MR_FRE = text(6877, 3);
    final Field MR_TOT_A = text(6882, 1);
    final Field MR_TOT = text(6885, 10);

    Bivo01(Cics task) {
        super(task, 8704);
        WS_PROGRAM.set("BIVO01");
        WS_FUNCTION.set("F01");
        WS_SCREEN_ID.set("BI01A");
        WS_PRICER.set("BIVR01");
        zeroField(WS_MAX_LINES);
        WS_MAX_LINES.set(10);
        zeroField(WS_MAX_NIGHTS);
        WS_MAX_NIGHTS.set(14);
        zeroField(WS_MAX_LEAD_DAYS);
        WS_MAX_LEAD_DAYS.set(365);
        zeroField(AI_LIST_ARRIVAL);
        zeroField(AI_LIST_DEPART);
        zeroField(AI_LIST_GUESTS);
        zeroField(AI_NIGHTS);
        zeroField(AI_LINE_COUNT);
        zeroTable(AL_BEDS, 10, 48);
        zeroTable(AL_MAXOCC, 10, 48);
        zeroTable(AL_RATE, 10, 48);
        zeroTable(AL_FREE, 10, 48);
        zeroTable(AL_TOTAL, 10, 48);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_BUSINESS_DAY);
        zeroField(WS_ARRIVAL_DATE);
        zeroField(WS_ARRIVAL_DAY);
        zeroField(WS_DEPART_DATE);
        zeroField(WS_DEPART_DAY);
        zeroField(WS_NIGHTS);
        zeroField(WS_GUESTS);
        zeroField(WS_NIGHT_DAY);
        zeroField(WS_LINE);
        zeroField(WS_FREE);
        zeroField(WS_FREE_LOWEST);
        zeroField(WS_FREE_TYPES);
        zeroField(WS_MARKED);
        zeroField(WS_MARKED_LINE);
        zeroField(WS_ROOM_TAXRATE);
        zeroField(WS_CAPACITY);
        zeroField(WS_COVER_FROM);
        zeroField(WS_COVER_TO);
        zeroField(WS_NIGHT_X);
        zeroTable(WS_NIGHT_BOOKED, 14, 3);
        zeroField(WS_P1_NUMBER);
        zeroField(WS_P3_ARRIVAL);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
        WS_TYPES_OPEN.set("N");
        WS_TYPES_END.set("N");
        zeroField(WS_ERROR_LINE);
    }

    @Override
    void run() {
        availabilityMain();
    }

    private void availabilityMain() {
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
            startAvailability();
        } else {
            WS_AVAIL_INPUT.set(CA_INPUT.part(1, WS_AVAIL_INPUT.width));
            setContext();
            if (eq(task.aid, "ENTER")) {
                searchAvailability();
            } else if (eq(task.aid, "F3")) {
                returnToMenu();
            } else if (eq(task.aid, "F6")) {
                bookSelectedType();
            } else if (eq(task.aid, "F12")) {
                clearScreen();
            } else {
                rejectKey();
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV01", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV01");
        cicsFailure();
    }

    private void startAvailability() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        setContext();
        CA_COUNTERS.initialize();
        CA_INPUT.set(" ");
        clearScreen();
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
        WS_BUSINESS_DAY.set(integerOfDate(WS_BUSINESS_DATE));
    }

    private void clearScreen() {
        WS_AVAIL_INPUT.initialize();
        WS_MESSAGE.set(" ");
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void returnToMenu() {
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void receiveScreen() {
        respond(task.receive(Maps.BI01A, BI01AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            AI_ARRIVAL.set(ARRIVALI);
            AI_DEPART.set(DEPARTI);
            AI_GUESTS.set(GUESTSI);
            for (WS_LINE.set(1); cmp(WS_LINE, AI_LINE_COUNT) <= 0; WS_LINE.add(1)) {
                AL_SEL.at(WS_LINE, 48).set(MR_SEL.at(WS_LINE, 98));
            }
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            AI_ARRIVAL.set(" ");
            AI_DEPART.set(" ");
            AI_GUESTS.set(" ");
            for (WS_LINE.set(1); cmp(WS_LINE, AI_LINE_COUNT) <= 0; WS_LINE.add(1)) {
                AL_SEL.at(WS_LINE, 48).set(" ");
            }
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI01A");
            cicsFailure();
        }
        AI_ARRIVAL.cleanInput();
        AI_DEPART.cleanInput();
        AI_GUESTS.cleanInput();
        AI_ARRIVAL.set(upperCase(AI_ARRIVAL));
        AI_DEPART.set(upperCase(AI_DEPART));
        AI_GUESTS.set(upperCase(AI_GUESTS));
        for (WS_LINE.set(1); cmp(WS_LINE, AI_LINE_COUNT) <= 0; WS_LINE.add(1)) {
            AL_SEL.at(WS_LINE, 48).cleanInput();
            AL_SEL.at(WS_LINE, 48).set(upperCase(AL_SEL.at(WS_LINE, 48)));
        }
    }

    private void searchAvailability() {
        receiveScreen();
        checkArrival();
        if (eq(WS_ERROR_FIELD, " ")) {
            checkDeparture();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkGuests();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            listRoomTypes();
        } else {
            AI_LINE_COUNT.set(0);
            AI_NIGHTS.set(0);
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkArrival() {
        ED_DATE_TEXT.set(AI_ARRIVAL);
        ED_FUNCTION.set("T"); // ED-DATE-TO-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0)) {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("A"); // WS-ERROR-ARRIVAL
        } else {
            WS_ARRIVAL_DATE.set(ED_DATE);
            WS_ARRIVAL_DAY.set(integerOfDate(WS_ARRIVAL_DATE));
            if (cmp(WS_ARRIVAL_DAY, WS_BUSINESS_DAY) < 0) {
                ED_MSG_ID.set("BI020E");
                formatMessage();
                WS_ERROR_FIELD.set("A"); // WS-ERROR-ARRIVAL
            } else if (cmp(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY), WS_MAX_LEAD_DAYS) > 0) {
                ED_MSG_ID.set("BI023E");
                formatMessage();
                WS_ERROR_FIELD.set("A"); // WS-ERROR-ARRIVAL
            }
        }
    }

    private void checkDeparture() {
        ED_DATE_TEXT.set(AI_DEPART);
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
        if (eq(AI_GUESTS, " ")) {
            WS_GUESTS.set(0);
        } else if (numeric(AI_GUESTS) && !eq(AI_GUESTS, "0")) {
            WS_GUESTS.set(AI_GUESTS);
        } else {
            ED_MSG_ID.set("BI024E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTS
        }
    }

    private void listRoomTypes() {
        for (WS_LINE.set(1); cmp(WS_LINE, WS_MAX_LINES) <= 0; WS_LINE.add(1)) {
            AI_LINE.at(WS_LINE, 48).initialize();
        }
        AI_LINE_COUNT.set(0);
        WS_FREE_TYPES.set(0);
        AI_LIST_ARRIVAL.set(WS_ARRIVAL_DATE);
        AI_LIST_DEPART.set(WS_DEPART_DATE);
        AI_LIST_GUESTS.set(WS_GUESTS);
        AI_NIGHTS.set(WS_NIGHTS);
        readRoomTaxRate();
        WS_RTY_KEY.set(LOW);
        respond(task.startBrowse("BIRTY", WS_RTY_KEY, 0));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_TYPES_OPEN.set("Y"); // WS-TYPES-STARTED
            WS_TYPES_END.set("N"); // WS-MORE-TYPES
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_TYPES_OPEN.set("N"); // WS-TYPES-CLOSED
            WS_TYPES_END.set("Y"); // WS-NO-MORE-TYPES
        } else {
            ER_PARAGRAPH.set("LIST-ROOM-TYPES");
            ER_COMMAND.set("STARTBR BIRTY");
            ER_FILE.set("BIRTY");
            fileFailure();
        }
        while (!(eq(WS_TYPES_END, "Y") || eq(AI_LINE_COUNT, WS_MAX_LINES))) {
            readNextRoomType();
            if (eq(WS_TYPES_END, "N") && cmp(RTY_MAXOCC, WS_GUESTS) >= 0) {
                AI_LINE_COUNT.add(1);
                fillLine();
            }
        }
        if (eq(WS_TYPES_OPEN, "Y")) {
            WS_BROWSE_FILE.set("BIRTY");
            endBrowse();
            WS_TYPES_OPEN.set("N"); // WS-TYPES-CLOSED
        }
        if (cmp(WS_FREE_TYPES, 0) > 0) {
            WS_NIGHTS_EDIT.set(AI_NIGHTS);
            ED_MSG_ID.set("BI101I");
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(trim(WS_NIGHTS_EDIT));
            formatMessageValues();
        } else {
            ED_MSG_ID.set("BI102W");
            formatMessage();
        }
    }

    private void readNextRoomType() {
        respond(task.browse("BIRTY", BIRTY_REC, WS_RTY_KEY, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            // Continue.
        } else if (eq(WS_RESP, Cics.ENDFILE)) {
            WS_TYPES_END.set("Y"); // WS-NO-MORE-TYPES
        } else {
            ER_PARAGRAPH.set("READ-NEXT-ROOM-TYPE");
            ER_COMMAND.set("READNEXT BIRTY");
            ER_FILE.set("BIRTY");
            ER_RIDFLD.set(WS_RTY_KEY);
            fileFailure();
        }
    }

    private void fillLine() {
        WS_LINE.set(AI_LINE_COUNT);
        AL_TYPE.at(WS_LINE, 48).set(RTY_CODE);
        WS_TYPE_CODE.set(RTY_CODE);
        AL_DESC.at(WS_LINE, 48).set(RTY_DESC);
        AL_BEDS.at(WS_LINE, 48).set(RTY_BEDS);
        AL_MAXOCC.at(WS_LINE, 48).set(RTY_MAXOCC);
        AL_RATE.at(WS_LINE, 48).set(RTY_RATE);
        countRoomsInService();
        WS_FREE_LOWEST.set(WS_CAPACITY);
        if (cmp(WS_CAPACITY, 0) > 0) {
            countBookedNights();
            for (WS_NIGHT_X.set(1); cmp(WS_NIGHT_X, WS_NIGHTS) <= 0; WS_NIGHT_X.add(1)) {
                WS_FREE.set(minus(WS_CAPACITY, WS_NIGHT_BOOKED.at(WS_NIGHT_X, 3)));
                if (cmp(WS_FREE, WS_FREE_LOWEST) < 0) {
                    WS_FREE_LOWEST.set(WS_FREE);
                }
            }
        }
        if (cmp(WS_FREE_LOWEST, 0) > 0) {
            AL_FREE.at(WS_LINE, 48).set(WS_FREE_LOWEST);
            priceStay();
            WS_FREE_TYPES.add(1);
        } else {
            AL_FREE.at(WS_LINE, 48).set(0);
            AL_TOTAL.at(WS_LINE, 48).set(0);
        }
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

    // This browse starts 14 days back. BIVO02 uses 13 days.
    private void countBookedNights() {
        WS_NIGHT_TABLE.initialize();
        WS_P3_TYPE.set(WS_TYPE_CODE);
        WS_P3_ARRIVAL.set(dateOfInteger(minus(WS_ARRIVAL_DAY, 14)));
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

    // Clip each open stay to the requested nights, excluding departure.
    private void countOneStay() {
        if (eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) {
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

    private void priceStay() {
        BIVCPRIC.initialize();
        PR_FUNCTION.set("S"); // PR-PRICE-STAY
        PR_RATE.set(RTY_RATE);
        PR_DISC.set(0);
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
        AL_TOTAL.at(WS_LINE, 48).set(PR_TOTAL);
    }

    private void readRoomTaxRate() {
        CHG_CODE.set("ROOM");
        respond(task.read("BICHG", BICHG_REC, CHG_CODE, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-ROOM-TAX-RATE");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
        WS_ROOM_TAXRATE.set(CHG_TAXRATE);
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

    private void bookSelectedType() {
        receiveScreen();
        WS_MARKED.set(0);
        WS_MARKED_LINE.set(0);
        WS_ERROR_LINE.set(0);
        for (WS_LINE.set(1); !(cmp(WS_LINE, AI_LINE_COUNT) > 0 || !eq(WS_ERROR_FIELD, " ")); WS_LINE.add(1)) {
            if (eq(AL_SEL.at(WS_LINE, 48), " ")) {
                // Continue.
            } else if (eq(AL_SEL.at(WS_LINE, 48), "S")) {
                WS_MARKED.add(1);
                if (eq(WS_MARKED_LINE, 0)) {
                    WS_MARKED_LINE.set(WS_LINE);
                }
            } else {
                ED_MSG_ID.set("BI104E");
                formatMessage();
                WS_ERROR_FIELD.set("S"); // WS-ERROR-SELECTION
                WS_ERROR_LINE.set(WS_LINE);
            }
        }
        if (eq(WS_ERROR_FIELD, " ") && !eq(WS_MARKED, 1)) {
            ED_MSG_ID.set("BI103E");
            formatMessage();
            WS_ERROR_FIELD.set("S"); // WS-ERROR-SELECTION
            WS_ERROR_LINE.set(WS_MARKED_LINE);
            if (eq(WS_ERROR_LINE, 0) && cmp(AI_LINE_COUNT, 0) > 0) {
                WS_ERROR_LINE.set(1);
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(AL_FREE.at(WS_MARKED_LINE, 48), 0)) {
                ED_MSG_ID.set("BI105E");
                formatMessage();
                WS_ERROR_FIELD.set("S"); // WS-ERROR-SELECTION
                WS_ERROR_LINE.set(WS_MARKED_LINE);
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            startReservation();
        } else {
            WS_SEND_MODE.set("D"); // WS-SEND-DATA
            sendScreen();
        }
    }

    private void startReservation() {
        CA_LINK_TYPE.set(AL_TYPE.at(WS_MARKED_LINE, 48));
        CA_LINK_ARRIVAL.set(AI_LIST_ARRIVAL);
        CA_LINK_DEPARTURE.set(AI_LIST_DEPART);
        CA_LINK_GUESTS.set(AI_LIST_GUESTS);
        CA_LINK_ACTION.set("N");
        CA_LINK_MSG_ID.set("BI106I");
        CA_RETURN_FUNCTION.set(" ");
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        task.transfer("BIVO02", BIVCCOMM);
        ER_PARAGRAPH.set("START-RESERVATION");
        ER_COMMAND.set("XCTL BIVO02");
        cicsFailure();
    }

    private void sendScreen() {
        BI01AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        ARRIVALI.set(AI_ARRIVAL);
        DEPARTI.set(AI_DEPART);
        GUESTSI.set(AI_GUESTS);
        ARRIVALA.set(AT_UNPROT_FSET);
        DEPARTA.set(AT_UNPROT_FSET);
        GUESTSA.set(AT_UNPROT_FSET);
        NIGHTSA.set(AT_ASKIP);
        if (eq(AI_LINE_COUNT, 0)) {
            NIGHTSI.set(" ");
        } else {
            WS_NIGHTS_EDIT.set(AI_NIGHTS);
            NIGHTSI.set(WS_NIGHTS_EDIT);
        }
        for (WS_LINE.set(1); cmp(WS_LINE, WS_MAX_LINES) <= 0; WS_LINE.add(1)) {
            if (cmp(WS_LINE, AI_LINE_COUNT) > 0) {
                showUnusedLine();
            } else {
                showLine();
            }
        }
        if (eq(WS_ERROR_FIELD, "A")) {
            ARRIVALA.set(AT_UNPROT_BRT_FSET);
            ARRIVALL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            DEPARTA.set(AT_UNPROT_BRT_FSET);
            DEPARTL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            GUESTSA.set(AT_UNPROT_BRT_FSET);
            GUESTSL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "S") && cmp(WS_ERROR_LINE, 0) > 0) {
            MR_SEL_A.at(WS_ERROR_LINE, 98).set(AT_UNPROT_BRT_FSET);
            MR_SEL_L.at(WS_ERROR_LINE, 98).set(AT_CURSOR_LENGTH);
        } else {
            ARRIVALL.set(AT_CURSOR_LENGTH);
        }
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_AVAIL_INPUT.width).set(WS_AVAIL_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI01A, BI01AI, true, false));
        } else {
            respond(task.send(Maps.BI01A, BI01AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI01A");
            cicsFailure();
        }
    }

    private void showLine() {
        MR_SEL.at(WS_LINE, 98).set(AL_SEL.at(WS_LINE, 48));
        MR_TYP.at(WS_LINE, 98).set(AL_TYPE.at(WS_LINE, 48));
        MR_DSC.at(WS_LINE, 98).set(AL_DESC.at(WS_LINE, 48));
        MR_BED.at(WS_LINE, 98).set(AL_BEDS.at(WS_LINE, 48));
        MR_MAX.at(WS_LINE, 98).set(AL_MAXOCC.at(WS_LINE, 48));
        WS_RATE_EDIT.set(AL_RATE.at(WS_LINE, 48));
        MR_RAT.at(WS_LINE, 98).set(WS_RATE_EDIT);
        WS_FREE_EDIT.set(AL_FREE.at(WS_LINE, 48));
        MR_FRE.at(WS_LINE, 98).set(WS_FREE_EDIT);
        if (cmp(AL_FREE.at(WS_LINE, 48), 0) > 0) {
            WS_TOTAL_EDIT.set(AL_TOTAL.at(WS_LINE, 48));
            MR_TOT.at(WS_LINE, 98).set(WS_TOTAL_EDIT);
        } else {
            MR_TOT.at(WS_LINE, 98).set(" ");
        }
        MR_SEL_A.at(WS_LINE, 98).set(AT_UNPROT_FSET);
        MR_TYP_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_DSC_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_BED_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_MAX_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_RAT_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_FRE_A.at(WS_LINE, 98).set(AT_ASKIP);
        MR_TOT_A.at(WS_LINE, 98).set(AT_ASKIP);
    }

    private void showUnusedLine() {
        MR_SEL.at(WS_LINE, 98).set(" ");
        MR_TYP.at(WS_LINE, 98).set(" ");
        MR_DSC.at(WS_LINE, 98).set(" ");
        MR_BED.at(WS_LINE, 98).set(" ");
        MR_MAX.at(WS_LINE, 98).set(" ");
        MR_RAT.at(WS_LINE, 98).set(" ");
        MR_FRE.at(WS_LINE, 98).set(" ");
        MR_TOT.at(WS_LINE, 98).set(" ");
        MR_SEL_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_TYP_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_DSC_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_BED_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_MAX_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_RAT_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_FRE_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
        MR_TOT_A.at(WS_LINE, 98).set(AT_ASKIP_DRK);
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
