package inn;

// BIVO06 - Guest maintenance
final class Bivo06 extends Program {

    final Field BI06AI = text(6727, 388);
    final Field HDDATEI = text(6744, 10);
    final Field ACTIONL = binary(6754, 2, 4, 0, true);
    final Field ACTIONA = text(6756, 1);
    final Field ACTIONI = text(6759, 1);
    final Field GUESTNOL = binary(6760, 2, 4, 0, true);
    final Field GUESTNOA = text(6762, 1);
    final Field GUESTNOI = text(6765, 6);
    final Field GLASTL = binary(6771, 2, 4, 0, true);
    final Field GLASTA = text(6773, 1);
    final Field GLASTI = text(6776, 25);
    final Field GFIRSTL = binary(6801, 2, 4, 0, true);
    final Field GFIRSTA = text(6803, 1);
    final Field GFIRSTI = text(6806, 20);
    final Field ADDR1L = binary(6826, 2, 4, 0, true);
    final Field ADDR1A = text(6828, 1);
    final Field ADDR1I = text(6831, 30);
    final Field ADDR2A = text(6863, 1);
    final Field ADDR2I = text(6866, 30);
    final Field CITYL = binary(6896, 2, 4, 0, true);
    final Field CITYA = text(6898, 1);
    final Field CITYI = text(6901, 20);
    final Field POSTALL = binary(6921, 2, 4, 0, true);
    final Field POSTALA = text(6923, 1);
    final Field POSTALI = text(6926, 10);
    final Field COUNTRYL = binary(6936, 2, 4, 0, true);
    final Field COUNTRYA = text(6938, 1);
    final Field COUNTRYI = text(6941, 2);
    final Field PHONEL = binary(6943, 2, 4, 0, true);
    final Field PHONEA = text(6945, 1);
    final Field PHONEI = text(6948, 16);
    final Field EMAILL = binary(6964, 2, 4, 0, true);
    final Field EMAILA = text(6966, 1);
    final Field EMAILI = text(6969, 40);
    final Field LOYALTYL = binary(7009, 2, 4, 0, true);
    final Field LOYALTYA = text(7011, 1);
    final Field LOYALTYI = text(7014, 1);
    final Field OPENBKI = text(7020, 3);
    final Field TOTALBKI = text(7028, 3);
    final Field MSGLINEI = text(7036, 79);

    final Field WS_PROGRAM = text(7115, 8);

    final Field WS_FUNCTION = text(7123, 3);

    final Field WS_SCREEN_ID = text(7126, 5);

    final Field WS_GUEST_INPUT = text(7131, 408);
    final Field GM_ACTION = text(7131, 1);
    final Field GM_GUESTNO = text(7132, 6);
    final Field GM_GUEST = text(7138, 194);
    final Field GM_LAST = text(7138, 25);
    final Field GM_FIRST = text(7163, 20);
    final Field GM_ADDR1 = text(7183, 30);
    final Field GM_ADDR2 = text(7213, 30);
    final Field GM_CITY = text(7243, 20);
    final Field GM_POSTAL = text(7263, 10);
    final Field GM_COUNTRY = text(7273, 2);
    final Field GM_PHONE = text(7275, 16);
    final Field GM_EMAIL = text(7291, 40);
    final Field GM_LOYALTY = text(7331, 1);
    final Field GM_OPEN = text(7332, 3);
    final Field GM_TOTAL = text(7335, 3);
    final Field GM_MODE = text(7338, 1);
    final Field GM_SHOWN_GUESTNO = display(7339, 6, 6, 0, false);
    final Field GM_READ_GUEST = text(7345, 194);

    final Field WS_SLOT_GST = display(7539, 1, 1, 0, false);
    final Field WS_BUSINESS_DATE = display(7540, 8, 8, 0, false);
    final Field WS_GUEST_NO = display(7548, 6, 6, 0, false);
    final Field WS_OPEN_COUNT = display(7554, 5, 5, 0, false);
    final Field WS_TOTAL_COUNT = display(7559, 5, 5, 0, false);
    final Field WS_COUNT_EDIT = edited(7564, 3, "ZZ9");
    final Field WS_SEEN_GST_COUNT = display(7567, 7, 7, 0, false);
    final Field WS_OLD_COUNT = packed(7574, 4, 7, 0, false);
    final Field WS_NEW_COUNT = packed(7578, 4, 7, 0, false);

    final Field WS_SAVED_STATE = text(7582, 1);
    final Field WS_POS = display(7583, 2, 2, 0, false);
    final Field WS_LENGTH = display(7585, 2, 2, 0, false);
    final Field WS_AT_POS = display(7587, 2, 2, 0, false);
    final Field WS_AT_COUNT = display(7589, 2, 2, 0, false);
    final Field WS_DOT_COUNT = display(7591, 2, 2, 0, false);
    final Field WS_SPACE_COUNT = display(7593, 2, 2, 0, false);
    final Field WS_CHAR = text(7595, 1);
    final Field WS_TEXT_FLAG = text(7596, 1);
    final Field WS_NUM_TEXT = text(7597, 7);
    final Field WS_NUM_DIGITS = display(7604, 2, 2, 0, false);
    final Field WS_NUM_SPACES = display(7606, 2, 2, 0, false);
    final Field WS_NUM_VALUE = display(7608, 7, 7, 0, false);
    final Field WS_NUM_FLAG = text(7615, 1);
    final Field WS_SEND_MODE = text(7616, 1);
    final Field WS_ERROR_FIELD = text(7617, 1);
    final Field WS_RECORD_STATE = text(7618, 1);

    final Field WS_GUEST_ATTR = text(7619, 1);

    final Field WS_AUDIT_ACTION = text(7620, 1);

    final Field WS_DATE_TEXT = text(7621, 10);

    final Field WS_MESSAGE = text(7631, 79);
    final Field WS_P1_KEY = text(7710, 21);
    final Field WS_P1_GUEST = display(7710, 6, 6, 0, false);
    final Field WS_P1_ARRIVAL = display(7716, 8, 8, 0, false);
    final Field WS_P1_NUMBER = display(7724, 7, 7, 0, false);
    final Field WS_BROWSE_OPEN = text(7731, 1);
    final Field WS_BROWSE_END = text(7732, 1);

    Bivo06(Cics task) {
        super(task, 7733);
        WS_PROGRAM.set("BIVO06");
        WS_FUNCTION.set("F06");
        WS_SCREEN_ID.set("BI06A");
        zeroField(GM_SHOWN_GUESTNO);
        zeroField(WS_SLOT_GST);
        WS_SLOT_GST.set(1);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_GUEST_NO);
        zeroField(WS_OPEN_COUNT);
        zeroField(WS_TOTAL_COUNT);
        zeroField(WS_SEEN_GST_COUNT);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_POS);
        zeroField(WS_LENGTH);
        zeroField(WS_AT_POS);
        zeroField(WS_AT_COUNT);
        zeroField(WS_DOT_COUNT);
        zeroField(WS_SPACE_COUNT);
        zeroField(WS_NUM_DIGITS);
        zeroField(WS_NUM_SPACES);
        zeroField(WS_NUM_VALUE);
        zeroField(WS_P1_GUEST);
        zeroField(WS_P1_ARRIVAL);
        zeroField(WS_P1_NUMBER);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
    }

    @Override
    void run() {
        guestMain();
    }

    private void guestMain() {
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
            startGuest();
        } else {
            WS_GUEST_INPUT.set(CA_INPUT.part(1, WS_GUEST_INPUT.width));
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
        task.finish("BV06", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV06");
        cicsFailure();
    }

    private void startGuest() {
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
        WS_GUEST_INPUT.initialize();
        GM_MODE.set(" "); // GM-MODE-EMPTY
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_GUEST_NO.set(0);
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
        respond(task.receive(Maps.BI06A, BI06AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            GM_ACTION.set(ACTIONI);
            GM_GUESTNO.set(GUESTNOI);
            GM_LAST.set(GLASTI);
            GM_FIRST.set(GFIRSTI);
            GM_ADDR1.set(ADDR1I);
            GM_ADDR2.set(ADDR2I);
            GM_CITY.set(CITYI);
            GM_POSTAL.set(POSTALI);
            GM_COUNTRY.set(COUNTRYI);
            GM_PHONE.set(PHONEI);
            GM_EMAIL.set(EMAILI);
            GM_LOYALTY.set(LOYALTYI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            GM_ACTION.set(" ");
            GM_GUESTNO.set(" ");
            GM_GUEST.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI06A");
            cicsFailure();
        }
        GM_ACTION.cleanInput();
        GM_GUESTNO.cleanInput();
        GM_GUEST.cleanInput();
        GM_ACTION.set(upperCase(GM_ACTION));
        GM_POSTAL.set(upperCase(GM_POSTAL));
        GM_COUNTRY.set(upperCase(GM_COUNTRY));
        GM_PHONE.set(upperCase(GM_PHONE));
        GM_LOYALTY.set(upperCase(GM_LOYALTY));
        GM_LAST.set(trimLeading(GM_LAST));
        GM_FIRST.set(trimLeading(GM_FIRST));
        GM_ADDR1.set(trimLeading(GM_ADDR1));
        GM_ADDR2.set(trimLeading(GM_ADDR2));
        GM_CITY.set(trimLeading(GM_CITY));
        GM_POSTAL.set(trimLeading(GM_POSTAL));
        GM_COUNTRY.set(trimLeading(GM_COUNTRY));
        GM_PHONE.set(trimLeading(GM_PHONE));
        GM_EMAIL.set(trimLeading(GM_EMAIL));
    }

    private void sendScreen() {
        BI06AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        ACTIONI.set(GM_ACTION);
        GUESTNOI.set(GM_GUESTNO);
        GLASTI.set(GM_LAST);
        GFIRSTI.set(GM_FIRST);
        ADDR1I.set(GM_ADDR1);
        ADDR2I.set(GM_ADDR2);
        CITYI.set(GM_CITY);
        POSTALI.set(GM_POSTAL);
        COUNTRYI.set(GM_COUNTRY);
        PHONEI.set(GM_PHONE);
        EMAILI.set(GM_EMAIL);
        LOYALTYI.set(GM_LOYALTY);
        OPENBKI.set(GM_OPEN);
        TOTALBKI.set(GM_TOTAL);
        setAttributes();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_GUEST_INPUT.width).set(WS_GUEST_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI06A, BI06AI, true, false));
        } else {
            respond(task.send(Maps.BI06A, BI06AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI06A");
            cicsFailure();
        }
    }

    private void setAttributes() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            ACTIONA.set(AT_ASKIP_FSET);
            GUESTNOA.set(AT_ASKIP_FSET);
            WS_GUEST_ATTR.set(AT_ASKIP_FSET);
        } else if (eq(GM_MODE, "S")) {
            ACTIONA.set(AT_UNPROT_FSET);
            GUESTNOA.set(AT_UNPROT_FSET);
            WS_GUEST_ATTR.set(AT_ASKIP_FSET);
        } else if (eq(GM_MODE, "A")) {
            ACTIONA.set(AT_UNPROT_FSET);
            WS_GUEST_ATTR.set(AT_UNPROT_FSET);
            GUESTNOA.set(AT_ASKIP_FSET);
        } else {
            ACTIONA.set(AT_UNPROT_FSET);
            GUESTNOA.set(AT_UNPROT_FSET);
            WS_GUEST_ATTR.set(AT_UNPROT_FSET);
        }
        GLASTA.set(WS_GUEST_ATTR);
        GFIRSTA.set(WS_GUEST_ATTR);
        ADDR1A.set(WS_GUEST_ATTR);
        ADDR2A.set(WS_GUEST_ATTR);
        CITYA.set(WS_GUEST_ATTR);
        POSTALA.set(WS_GUEST_ATTR);
        COUNTRYA.set(WS_GUEST_ATTR);
        PHONEA.set(WS_GUEST_ATTR);
        EMAILA.set(WS_GUEST_ATTR);
        LOYALTYA.set(WS_GUEST_ATTR);
        if (eq(WS_ERROR_FIELD, "A")) {
            ACTIONA.set(AT_UNPROT_BRT_FSET);
            ACTIONL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            GUESTNOA.set(AT_UNPROT_BRT_FSET);
            GUESTNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "L")) {
            GLASTA.set(AT_UNPROT_BRT_FSET);
            GLASTL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "F")) {
            GFIRSTA.set(AT_UNPROT_BRT_FSET);
            GFIRSTL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "1")) {
            ADDR1A.set(AT_UNPROT_BRT_FSET);
            ADDR1L.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "C")) {
            CITYA.set(AT_UNPROT_BRT_FSET);
            CITYL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            POSTALA.set(AT_UNPROT_BRT_FSET);
            POSTALL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "Y")) {
            COUNTRYA.set(AT_UNPROT_BRT_FSET);
            COUNTRYL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "H")) {
            PHONEA.set(AT_UNPROT_BRT_FSET);
            PHONEL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "E")) {
            EMAILA.set(AT_UNPROT_BRT_FSET);
            EMAILL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "O")) {
            LOYALTYA.set(AT_UNPROT_BRT_FSET);
            LOYALTYL.set(AT_CURSOR_LENGTH);
        } else {
            ACTIONL.set(AT_CURSOR_LENGTH);
        }
    }

    private void checkEntries() {
        receiveScreen();
        if (eq(GM_ACTION, "A")) {
            checkAdd();
        } else if (eq(GM_ACTION, "C")) {
            WS_NUM_TEXT.set(GM_GUESTNO);
            parseNumber();
            if (eq(GM_MODE, "E") && eq(WS_NUM_FLAG, "G") && eq(WS_NUM_VALUE, GM_SHOWN_GUESTNO)) {
                checkChange();
            } else {
                showGuest();
            }
        } else if (eq(GM_ACTION, "D") || eq(GM_ACTION, "I")) {
            showGuest();
        } else {
            ED_MSG_ID.set("BI016E");
            formatMessage();
            WS_ERROR_FIELD.set("A"); // WS-ERROR-ACTION
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkAdd() {
        GM_MODE.set("A"); // GM-MODE-ADD
        GM_GUESTNO.set(" ");
        GM_OPEN.set(" ");
        GM_TOTAL.set(" ");
        GM_SHOWN_GUESTNO.set(0);
        CA_GUEST_NO.set(0);
        CA_COUNTERS.initialize();
        validateGuest();
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_ACTION.set("A"); // CA-ACTION-ADD
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void checkChange() {
        validateGuest();
        if (!eq(WS_ERROR_FIELD, " ")) {
            // Continue.
        } else if (eq(GM_GUEST, GM_READ_GUEST)) {
            ED_MSG_ID.set("BI007I");
            formatMessage();
        } else {
            CA_ACTION.set("C"); // CA-ACTION-CHANGE
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI017I");
            formatMessage();
        }
    }

    private void showGuest() {
        WS_NUM_TEXT.set(GM_GUESTNO);
        parseNumber();
        if (eq(WS_NUM_FLAG, "E")) {
            clearGuest();
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else if (eq(WS_NUM_FLAG, "B") || cmp(WS_NUM_VALUE, 999999) > 0) {
            clearGuest();
            ED_MSG_ID.set("BI025E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else {
            WS_GUEST_NO.set(WS_NUM_VALUE);
            readGuest();
            if (eq(WS_RECORD_STATE, "G")) {
                clearGuest();
                GM_GUESTNO.set(WS_GUEST_NO);
                ED_MSG_ID.set("BI012E");
                formatMessage();
                WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
            } else {
                moveGuest();
                countReservations();
                decideShownGuest();
            }
        }
    }

    private void decideShownGuest() {
        if (eq(GM_ACTION, "C")) {
            GM_MODE.set("E"); // GM-MODE-EDIT
            ED_MSG_ID.set("BI615I");
            formatMessage();
        } else if (eq(GM_ACTION, "D")) {
            GM_MODE.set("S"); // GM-MODE-SHOWN
            testDeleteRules();
            if (eq(WS_ERROR_FIELD, " ")) {
                CA_ACTION.set("D"); // CA-ACTION-DELETE
                CA_STATE.set("D"); // CA-STATE-DELETE
                ED_MSG_ID.set("BI018W");
                formatMessage();
            }
        } else {
            GM_MODE.set("S"); // GM-MODE-SHOWN
            ED_MSG_ID.set("BI615I");
            formatMessage();
        }
    }

    private void testDeleteRules() {
        if (cmp(WS_OPEN_COUNT, 0) > 0) {
            ED_MSG_ID.set("BI613E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        } else if (cmp(WS_TOTAL_COUNT, 0) > 0) {
            ED_MSG_ID.set("BI614E");
            formatMessage();
            WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
        }
    }

    private void moveGuest() {
        GM_GUESTNO.set(WS_GUEST_NO);
        GM_SHOWN_GUESTNO.set(WS_GUEST_NO);
        CA_GUEST_NO.set(WS_GUEST_NO);
        GM_LAST.set(GST_LAST);
        GM_FIRST.set(GST_FIRST);
        GM_ADDR1.set(GST_ADDR1);
        GM_ADDR2.set(GST_ADDR2);
        GM_CITY.set(GST_CITY);
        GM_POSTAL.set(GST_POSTAL);
        GM_COUNTRY.set(GST_COUNTRY);
        GM_PHONE.set(GST_PHONE);
        GM_EMAIL.set(GST_EMAIL);
        GM_LOYALTY.set(GST_LOYALTY);
        GM_READ_GUEST.set(GM_GUEST);
        keepGuestCounter();
    }

    private void keepGuestCounter() {
        CA_CNT_VALUE.at(WS_SLOT_GST, 22).set(GST_CHANGE_COUNT);
        CA_CNT_FILE.at(WS_SLOT_GST, 22).set("BIGST");
        CA_CNT_KEY.at(WS_SLOT_GST, 22).set(GM_GUESTNO);
        CA_COUNTER_USED.set(1);
    }

    private void clearGuest() {
        GM_GUEST.set(" ");
        GM_OPEN.set(" ");
        GM_TOTAL.set(" ");
        GM_READ_GUEST.set(" ");
        GM_SHOWN_GUESTNO.set(0);
        CA_GUEST_NO.set(0);
        GM_MODE.set(" "); // GM-MODE-EMPTY
        CA_COUNTERS.initialize();
    }

    private void validateGuest() {
        if (eq(GM_LAST, " ")) {
            WS_ERROR_FIELD.set("L"); // WS-ERROR-LAST
            ED_MSG_ID.set("BI009E");
        } else if (!alphabetic(GM_LAST.part(1, 1))) {
            WS_ERROR_FIELD.set("L"); // WS-ERROR-LAST
            ED_MSG_ID.set("BI603E");
        } else if (eq(GM_FIRST, " ")) {
            WS_ERROR_FIELD.set("F"); // WS-ERROR-FIRST
            ED_MSG_ID.set("BI009E");
        } else if (eq(GM_ADDR1, " ")) {
            WS_ERROR_FIELD.set("1"); // WS-ERROR-ADDR1
            ED_MSG_ID.set("BI009E");
        } else if (eq(GM_CITY, " ")) {
            WS_ERROR_FIELD.set("C"); // WS-ERROR-CITY
            ED_MSG_ID.set("BI009E");
        } else if (eq(GM_POSTAL, " ")) {
            WS_ERROR_FIELD.set("P"); // WS-ERROR-POSTAL
            ED_MSG_ID.set("BI009E");
        } else if (!alphabeticUpper(GM_COUNTRY) || eq(GM_COUNTRY.part(1, 1), " ") || eq(GM_COUNTRY.part(2, 1), " ")) {
            WS_ERROR_FIELD.set("Y"); // WS-ERROR-COUNTRY
            ED_MSG_ID.set("BI604E");
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkPhone();
            if (eq(WS_TEXT_FLAG, "B")) {
                WS_ERROR_FIELD.set("H"); // WS-ERROR-PHONE
                ED_MSG_ID.set("BI605E");
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkEmail();
            if (eq(WS_TEXT_FLAG, "B")) {
                WS_ERROR_FIELD.set("E"); // WS-ERROR-EMAIL
                ED_MSG_ID.set("BI606E");
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(GM_LOYALTY, " ")) {
                GM_LOYALTY.set("N");
            }
            if (!eq(GM_LOYALTY, "N") && !eq(GM_LOYALTY, "S") && !eq(GM_LOYALTY, "G")) {
                WS_ERROR_FIELD.set("O"); // WS-ERROR-LOYALTY
                ED_MSG_ID.set("BI607E");
            }
        }
        if (!eq(WS_ERROR_FIELD, " ")) {
            formatMessage();
        }
    }

    private void checkPhone() {
        WS_TEXT_FLAG.set("G"); // WS-TEXT-GOOD
        for (WS_POS.set(1); cmp(WS_POS, GM_PHONE.width) <= 0; WS_POS.add(1)) {
            WS_CHAR.set(GM_PHONE.part(WS_POS, 1));
            if (!((cmp(WS_CHAR, "0") >= 0 && cmp(WS_CHAR, "9") <= 0) || eq(WS_CHAR, " ") || eq(WS_CHAR, "+") || eq(WS_CHAR, "-") || eq(WS_CHAR, "(") || eq(WS_CHAR, ")"))) {
                WS_TEXT_FLAG.set("B"); // WS-TEXT-BAD
            }
        }
    }

    // The scan stops at the last non-space character of the fixed-width field.
    private void checkEmail() {
        WS_TEXT_FLAG.set("G"); // WS-TEXT-GOOD
        if (!eq(GM_EMAIL, " ")) {
            for (WS_LENGTH.set(GM_EMAIL.width); eq(GM_EMAIL.part(WS_LENGTH, 1), " "); WS_LENGTH.subtract(1)) {
                // Continue.
            }
            WS_AT_COUNT.set(0);
            WS_SPACE_COUNT.set(0);
            WS_AT_POS.set(0);
            WS_AT_COUNT.add(count(GM_EMAIL.part(1, WS_LENGTH), "@"));
            WS_SPACE_COUNT.add(count(GM_EMAIL.part(1, WS_LENGTH), " "));
            for (WS_POS.set(1); !(cmp(WS_POS, WS_LENGTH) > 0 || cmp(WS_AT_POS, 0) > 0); WS_POS.add(1)) {
                if (eq(GM_EMAIL.part(WS_POS, 1), "@")) {
                    WS_AT_POS.set(WS_POS);
                }
            }
            if (!eq(WS_AT_COUNT, 1) || !eq(WS_SPACE_COUNT, 0) || eq(WS_AT_POS, 1) || eq(WS_AT_POS, WS_LENGTH)) {
                WS_TEXT_FLAG.set("B"); // WS-TEXT-BAD
            } else if (eq(GM_EMAIL.part(plus(WS_AT_POS, 1), 1), ".") || eq(GM_EMAIL.part(WS_LENGTH, 1), ".")) {
                WS_TEXT_FLAG.set("B"); // WS-TEXT-BAD
            } else {
                WS_DOT_COUNT.set(0);
                WS_DOT_COUNT.add(count(GM_EMAIL.part(plus(WS_AT_POS, 1), minus(WS_LENGTH, WS_AT_POS)), "."));
                if (eq(WS_DOT_COUNT, 0)) {
                    WS_TEXT_FLAG.set("B"); // WS-TEXT-BAD
                }
            }
        }
    }

    private void countReservations() {
        WS_OPEN_COUNT.set(0);
        WS_TOTAL_COUNT.set(0);
        WS_P1_GUEST.set(WS_GUEST_NO);
        WS_P1_ARRIVAL.set(0);
        WS_P1_NUMBER.set(0);
        respond(task.startBrowse("BIRSVP1", WS_P1_KEY, WS_P1_GUEST.width));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("COUNT-RESERVATIONS");
            ER_COMMAND.set("STARTBR BIRSVP1");
            ER_FILE.set("BIRSVP1");
            ER_RIDFLD.set(WS_P1_KEY);
            fileFailure();
        }
        while (!eq(WS_BROWSE_END, "Y")) {
            respond(task.browse("BIRSVP1", BIRSV_REC, WS_P1_KEY, false));
            if (eq(WS_RESP, Cics.NORMAL)) {
                if (!eq(RSV_GUEST, WS_GUEST_NO)) {
                    WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
                } else {
                    WS_TOTAL_COUNT.add(1);
                    if (eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) {
                        WS_OPEN_COUNT.add(1);
                    }
                }
            } else if (eq(WS_RESP, Cics.ENDFILE)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                ER_PARAGRAPH.set("COUNT-RESERVATIONS");
                ER_COMMAND.set("READNEXT BIRSVP1");
                ER_FILE.set("BIRSVP1");
                ER_RIDFLD.set(WS_P1_KEY);
                fileFailure();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse("BIRSVP1"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("COUNT-RESERVATIONS");
                ER_COMMAND.set("ENDBR BIRSVP1");
                ER_FILE.set("BIRSVP1");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
        showCounts();
    }

    private void showCounts() {
        WS_COUNT_EDIT.set(WS_OPEN_COUNT);
        GM_OPEN.set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(WS_TOTAL_COUNT);
        GM_TOTAL.set(WS_COUNT_EDIT);
    }

    private void confirmUpdate() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            WS_SAVED_STATE.set(CA_STATE);
            CA_STATE.set("E"); // CA-STATE-ENTRY
            if (eq(CA_ACTION, "A")) {
                applyAdd();
            } else if (eq(CA_ACTION, "C")) {
                applyChange();
            } else {
                applyDelete();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void applyAdd() {
        lockControl();
        if (eq(CTL_AUDIT_STATE, "R")) {
            rollBack();
            CA_STATE.set(WS_SAVED_STATE);
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            WS_GUEST_NO.set(CTL_NEXT_GUESTNO);
            BIGST_REC.set(" ");
            moveGuestFields();
            GST_CHANGE_COUNT.set(0);
            respond(task.write("BIGST", BIGST_REC));
            ER_PARAGRAPH.set("APPLY-ADD");
            ER_COMMAND.set("WRITE BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            checkUpdateResp();
            CTL_NEXT_GUESTNO.add(1);
            WS_OLD_COUNT.set(CTL_CHANGE_COUNT);
            nextCount();
            CTL_CHANGE_COUNT.set(WS_NEW_COUNT);
            respond(task.rewrite("BICTL", BICTL_REC));
            ER_COMMAND.set("REWRITE BICTL");
            ER_FILE.set("BICTL");
            ER_RIDFLD.set(CTL_KEY);
            checkUpdateResp();
            WS_AUDIT_ACTION.set("A");
            writeAudit();
            commitUpdate();
            moveSavedGuest();
            WS_OPEN_COUNT.set(0);
            WS_TOTAL_COUNT.set(0);
            showCounts();
            ED_MSG_ID.set("BI609I");
            formatGuestMessage();
        }
    }

    private void applyChange() {
        lockCurrentGuest();
        if (eq(WS_RECORD_STATE, "F")) {
            moveGuestFields();
            WS_OLD_COUNT.set(GST_CHANGE_COUNT);
            nextCount();
            GST_CHANGE_COUNT.set(WS_NEW_COUNT);
            respond(task.rewrite("BIGST", BIGST_REC));
            ER_PARAGRAPH.set("APPLY-CHANGE");
            ER_COMMAND.set("REWRITE BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            checkUpdateResp();
            WS_AUDIT_ACTION.set("C");
            writeAudit();
            commitUpdate();
            moveSavedGuest();
            ED_MSG_ID.set("BI610I");
            formatGuestMessage();
        }
    }

    private void applyDelete() {
        lockCurrentGuest();
        if (eq(WS_RECORD_STATE, "F")) {
            countReservations();
            testDeleteRules();
            if (eq(WS_ERROR_FIELD, " ")) {
                respond(task.delete("BIGST"));
                ER_PARAGRAPH.set("APPLY-DELETE");
                ER_COMMAND.set("DELETE BIGST");
                ER_FILE.set("BIGST");
                ER_RIDFLD.set(WS_GUEST_NO);
                checkUpdateResp();
                WS_AUDIT_ACTION.set("D");
                writeAudit();
                commitUpdate();
                clearGuest();
                ED_MSG_ID.set("BI612I");
                formatGuestMessage();
            } else {
                rollBack();
            }
        }
    }

    // Use the count from the original display when checking the locked guest.
    private void lockCurrentGuest() {
        WS_GUEST_NO.set(CA_GUEST_NO);
        WS_SEEN_GST_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_GST, 22));
        lockGuest();
        if (eq(WS_RECORD_STATE, "G")) {
            showGuestGone();
        } else if (!eq(GST_CHANGE_COUNT, WS_SEEN_GST_COUNT)) {
            showChangedGuest();
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        }
    }

    private void showGuestGone() {
        rollBack();
        clearGuest();
        ED_MSG_ID.set("BI010E");
        formatMessage();
        WS_ERROR_FIELD.set("G"); // WS-ERROR-GUESTNO
    }

    private void showChangedGuest() {
        rollBack();
        moveGuest();
        countReservations();
        if (eq(CA_ACTION, "C")) {
            GM_MODE.set("E"); // GM-MODE-EDIT
        } else {
            GM_MODE.set("S"); // GM-MODE-SHOWN
        }
        ED_MSG_ID.set("BI005E");
        formatMessage();
    }

    private void moveSavedGuest() {
        GM_GUESTNO.set(WS_GUEST_NO);
        GM_SHOWN_GUESTNO.set(WS_GUEST_NO);
        CA_GUEST_NO.set(WS_GUEST_NO);
        GM_READ_GUEST.set(GM_GUEST);
        keepGuestCounter();
        GM_MODE.set("E"); // GM-MODE-EDIT
    }

    private void moveGuestFields() {
        GST_NUMBER.set(WS_GUEST_NO);
        GST_LAST.set(GM_LAST);
        GST_FIRST.set(GM_FIRST);
        GST_ADDR1.set(GM_ADDR1);
        GST_ADDR2.set(GM_ADDR2);
        GST_CITY.set(GM_CITY);
        GST_POSTAL.set(GM_POSTAL);
        GST_COUNTRY.set(GM_COUNTRY);
        GST_PHONE.set(GM_PHONE);
        GST_EMAIL.set(GM_EMAIL);
        GST_LOYALTY.set(GM_LOYALTY);
    }

    private void formatGuestMessage() {
        ED_VALUES.set(" ");
        GM_GUESTNO.set(WS_GUEST_NO);
        ED_VALUE.at(1, 20).set(GM_GUESTNO);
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
        AU_ACTION.set(WS_AUDIT_ACTION);
        AU_FILE.set("GST");
        AU_KEY.set(WS_GUEST_NO);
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

    private void lockGuest() {
        GST_NUMBER.set(WS_GUEST_NO);
        respond(task.read("BIGST", BIGST_REC, GST_NUMBER, true));
        if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("LOCK-GUEST");
            ER_COMMAND.set("READ BIGST UPDATE");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
            checkUpdateResp();
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        }
    }

    private void lockControl() {
        CTL_KEY.set(1); // CTL-KEY-FIXED
        respond(task.read("BICTL", BICTL_REC, CTL_KEY, true));
        ER_PARAGRAPH.set("LOCK-CONTROL");
        ER_COMMAND.set("READ BICTL UPDATE");
        ER_FILE.set("BICTL");
        ER_RIDFLD.set(CTL_KEY);
        checkUpdateResp();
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
