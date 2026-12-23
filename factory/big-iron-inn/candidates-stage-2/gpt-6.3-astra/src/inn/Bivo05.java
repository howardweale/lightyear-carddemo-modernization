package inn;

// BIVO05 - Folio and check-out
final class Bivo05 extends Program {

    final Field WS_ST_IX = display(6727, 3, 3, 0, false);

    final Field BI05AI = text(6730, 1179);
    final Field HDDATEI = text(6747, 10);
    final Field RESNOL = binary(6757, 2, 4, 0, true);
    final Field RESNOA = text(6759, 1);
    final Field RESNOI = text(6762, 7);
    final Field ROOMI = text(6774, 3);
    final Field GNAMEI = text(6782, 46);
    final Field ARRIVALI = text(6833, 10);
    final Field DEPARTI = text(6848, 10);
    final Field RSTATUSI = text(6863, 11);
    final Field POSTEDI = text(6879, 2);
    final Field CHARGESI = text(7678, 13);
    final Field TAXTOTI = text(7696, 13);
    final Field PAYMNTSI = text(7714, 13);
    final Field BALANCEI = text(7732, 13);
    final Field PCODEL = binary(7745, 2, 4, 0, true);
    final Field PCODEA = text(7747, 1);
    final Field PCODEI = text(7750, 4);
    final Field PAMOUNTL = binary(7754, 2, 4, 0, true);
    final Field PAMOUNTA = text(7756, 1);
    final Field PAMOUNTI = text(7759, 10);
    final Field PTEXTA = text(7771, 1);
    final Field PTEXTI = text(7774, 28);
    final Field PAYMETHL = binary(7802, 2, 4, 0, true);
    final Field PAYMETHA = text(7804, 1);
    final Field PAYMETHI = text(7807, 2);
    final Field PAYAMTL = binary(7809, 2, 4, 0, true);
    final Field PAYAMTA = text(7811, 1);
    final Field PAYAMTI = text(7814, 11);
    final Field MSGLINEI = text(7830, 79);

    final Field WS_PROGRAM = text(7909, 8);

    final Field WS_FUNCTION = text(7917, 3);

    final Field WS_SCREEN_ID = text(7920, 5);

    final Field WS_PAGE_SIZE = display(7925, 2, 2, 0, false);

    final Field WS_PRICER = text(7927, 8);

    final Field WS_TS_QUEUE = text(7935, 8);
    final Field WS_TS_PREFIX = text(7935, 4);
    final Field WS_TS_TERMID = text(7939, 4);

    final Field WS_TS_LENGTH = binary(7943, 2, 4, 0, true);

    final Field WS_TS_ITEM = binary(7945, 2, 4, 0, true);

    final Field WS_TS_RECORD = text(7947, 13);
    final Field TS_OWNER = text(7947, 3);
    final Field TS_RES_NO = display(7950, 7, 7, 0, false);
    final Field TS_FIRST_SEQ = display(7957, 3, 3, 0, false);

    final Field WS_FOLIO_INPUT = text(7960, 811);
    final Field FO_FIELDS = text(7960, 62);
    final Field FO_RESNO = text(7960, 7);
    final Field FO_PCODE = text(7967, 4);
    final Field FO_PAMOUNT = text(7971, 10);
    final Field FO_PTEXT = text(7981, 28);
    final Field FO_PAYMETH = text(8009, 2);
    final Field FO_PAYAMT = text(8011, 11);
    final Field FO_SHOWN = text(8022, 686);
    final Field FO_ROOM = text(8022, 3);
    final Field FO_GNAME = text(8025, 46);
    final Field FO_ARRIVAL = text(8071, 10);
    final Field FO_DEPART = text(8081, 10);
    final Field FO_STATUS = text(8091, 11);
    final Field FO_POSTED = text(8102, 2);
    final Field FO_LINE = text(8104, 69);
    final Field FL_SEQ = text(8104, 3);
    final Field FL_DATE = text(8107, 10);
    final Field FL_CODE = text(8117, 4);
    final Field FL_DESC = text(8121, 30);
    final Field FL_AMOUNT = text(8151, 11);
    final Field FL_TAX = text(8162, 11);
    final Field FO_CHARGES = text(8656, 13);
    final Field FO_TAXTOT = text(8669, 13);
    final Field FO_PAYMENTS = text(8682, 13);
    final Field FO_BALANCE = text(8695, 13);
    final Field FO_SHOWN_RESNO = display(8708, 7, 7, 0, false);
    final Field FO_LINES_SHOWN = display(8715, 2, 2, 0, false);
    final Field FO_LAST_SEQ = display(8717, 3, 3, 0, false);
    final Field FO_MORE = text(8720, 1);
    final Field FO_PENDING = text(8721, 1);
    final Field FO_P_CODE = text(8722, 4);
    final Field FO_P_DESC = text(8726, 30);
    final Field FO_P_AMOUNT = packed(8756, 5, 9, 2, true);
    final Field FO_P_TAXRATE = packed(8761, 3, 4, 2, true);
    final Field FO_C_NIGHTS = display(8764, 2, 2, 0, false);
    final Field FO_C_DUE = packed(8766, 5, 9, 2, true);
    final Field WS_SLOT_RSV = display(8771, 1, 1, 0, false);
    final Field WS_SLOT_ROM = display(8772, 1, 1, 0, false);
    final Field WS_STATUS_CODE = text(8773, 1);
    final Field WS_STATUS_NAME = text(8774, 11);
    final Field WS_BUSINESS_DATE = display(8833, 8, 8, 0, false);
    final Field WS_RES_NO = display(8841, 7, 7, 0, false);
    final Field WS_ROOM_NO = display(8848, 3, 3, 0, false);
    final Field WS_FIRST_SEQ = display(8851, 3, 3, 0, false);
    final Field WS_ROW = display(8854, 2, 2, 0, false);
    final Field WS_NEXT_SEQ = display(8856, 3, 3, 0, false);
    final Field WS_SEQ_EDIT = display(8859, 3, 3, 0, false);
    final Field WS_ROOM_EDIT = display(8862, 3, 3, 0, false);
    final Field WS_COUNT_EDIT = edited(8865, 2, "Z9");
    final Field WS_SEEN_RSV_COUNT = display(8867, 7, 7, 0, false);
    final Field WS_SEEN_ROM_COUNT = display(8874, 7, 7, 0, false);
    final Field WS_OLD_COUNT = packed(8881, 4, 7, 0, false);
    final Field WS_NEW_COUNT = packed(8885, 4, 7, 0, false);
    final Field WS_BUS_DAY = display(8889, 7, 7, 0, false);
    final Field WS_ARRIVAL_DAY = display(8896, 7, 7, 0, false);
    final Field WS_DEPART_DAY = display(8903, 7, 7, 0, false);
    final Field WS_START_DAY = display(8910, 7, 7, 0, false);
    final Field WS_END_DAY = display(8917, 7, 7, 0, false);
    final Field WS_NIGHT_DAY = display(8924, 7, 7, 0, false);
    final Field WS_NIGHT_DATE = display(8931, 8, 8, 0, false);
    final Field WS_NIGHTS_ADDED = display(8939, 2, 2, 0, false);
    final Field WS_ROOM_NIGHTS = display(8941, 3, 3, 0, false);
    final Field WS_CHARGES = packed(8944, 6, 11, 2, true);
    final Field WS_TAXES = packed(8950, 6, 11, 2, true);
    final Field WS_PAYMENTS = packed(8956, 6, 11, 2, true);
    final Field WS_BALANCE = packed(8962, 6, 11, 2, true);
    final Field WS_NIGHTS_NET = packed(8968, 5, 9, 2, true);
    final Field WS_NIGHTS_TAX = packed(8973, 5, 9, 2, true);
    final Field WS_DUE = packed(8978, 6, 11, 2, true);
    final Field WS_PAYMENT = packed(8984, 5, 9, 2, true);
    final Field WS_ROOM_TAXRATE = packed(8989, 3, 4, 2, true);
    final Field WS_LINE_EDIT = edited(8992, 11, "----,--9.99");
    final Field WS_TOTAL_EDIT = edited(9003, 13, "--,---,--9.99");
    final Field WS_DATE_NUMBER = display(9016, 8, 8, 0, false);
    final Field WS_DATE_YEAR = text(9016, 4);
    final Field WS_DATE_MONTH = text(9020, 2);
    final Field WS_DATE_DAY = text(9022, 2);
    final Field WS_DATE_SHOWN = text(9024, 10);
    final Field WS_NUM_TEXT = text(9034, 7);
    final Field WS_NUM_DIGITS = display(9041, 2, 2, 0, false);
    final Field WS_NUM_SPACES = display(9043, 2, 2, 0, false);
    final Field WS_NUM_VALUE = display(9045, 7, 7, 0, false);
    final Field WS_NUM_FLAG = text(9052, 1);
    final Field WS_SEND_MODE = text(9053, 1);
    final Field WS_ERROR_FIELD = text(9054, 1);
    final Field WS_RECORD_STATE = text(9055, 1);
    final Field WS_QUEUE_STATE = text(9056, 1);
    final Field WS_NIGHT_MODE = text(9057, 1);

    final Field WS_DATE_TEXT = text(9058, 10);

    final Field WS_MESSAGE = text(9068, 79);
    final Field WS_FOL_KEY = text(9147, 10);
    final Field WS_FOL_RESNO = display(9147, 7, 7, 0, false);
    final Field WS_FOL_SEQ = display(9154, 3, 3, 0, false);
    final Field WS_BROWSE_OPEN = text(9157, 1);
    final Field WS_BROWSE_END = text(9158, 1);
    final Field MR_SEQ_A = text(6883, 1);
    final Field MR_SEQ = text(6886, 3);
    final Field MR_DAT_A = text(6891, 1);
    final Field MR_DAT = text(6894, 10);
    final Field MR_COD_A = text(6906, 1);
    final Field MR_COD = text(6909, 4);
    final Field MR_DSC_A = text(6915, 1);
    final Field MR_DSC = text(6918, 30);
    final Field MR_AMT_A = text(6950, 1);
    final Field MR_AMT = text(6953, 11);
    final Field MR_TAX_A = text(6966, 1);
    final Field MR_TAX = text(6969, 11);

    Bivo05(Cics task) {
        super(task, 9159);
        zeroField(WS_ST_IX);
        WS_PROGRAM.set("BIVO05");
        WS_FUNCTION.set("F05");
        WS_SCREEN_ID.set("BI05A");
        zeroField(WS_PAGE_SIZE);
        WS_PAGE_SIZE.set(8);
        WS_PRICER.set("BIVR01");
        WS_TS_PREFIX.set("BIVQ");
        zeroField(WS_TS_LENGTH);
        zeroField(WS_TS_ITEM);
        zeroField(TS_RES_NO);
        zeroField(TS_FIRST_SEQ);
        zeroField(FO_SHOWN_RESNO);
        zeroField(FO_LINES_SHOWN);
        zeroField(FO_LAST_SEQ);
        zeroField(FO_P_AMOUNT);
        zeroField(FO_P_TAXRATE);
        zeroField(FO_C_NIGHTS);
        zeroField(FO_C_DUE);
        zeroField(WS_SLOT_RSV);
        WS_SLOT_RSV.set(1);
        zeroField(WS_SLOT_ROM);
        WS_SLOT_ROM.set(2);
        text(8773, 12).set("BBooked");
        text(8785, 12).set("IChecked in");
        text(8797, 12).set("OChecked out");
        text(8809, 12).set("CCanceled");
        text(8821, 12).set("NNo-show");
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_RES_NO);
        zeroField(WS_ROOM_NO);
        zeroField(WS_FIRST_SEQ);
        zeroField(WS_ROW);
        zeroField(WS_NEXT_SEQ);
        zeroField(WS_SEQ_EDIT);
        zeroField(WS_ROOM_EDIT);
        zeroField(WS_SEEN_RSV_COUNT);
        zeroField(WS_SEEN_ROM_COUNT);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_BUS_DAY);
        zeroField(WS_ARRIVAL_DAY);
        zeroField(WS_DEPART_DAY);
        zeroField(WS_START_DAY);
        zeroField(WS_END_DAY);
        zeroField(WS_NIGHT_DAY);
        zeroField(WS_NIGHT_DATE);
        zeroField(WS_NIGHTS_ADDED);
        zeroField(WS_ROOM_NIGHTS);
        zeroField(WS_CHARGES);
        zeroField(WS_TAXES);
        zeroField(WS_PAYMENTS);
        zeroField(WS_BALANCE);
        zeroField(WS_NIGHTS_NET);
        zeroField(WS_NIGHTS_TAX);
        zeroField(WS_DUE);
        zeroField(WS_PAYMENT);
        zeroField(WS_ROOM_TAXRATE);
        zeroField(WS_DATE_NUMBER);
        zeroField(WS_NUM_DIGITS);
        zeroField(WS_NUM_SPACES);
        zeroField(WS_NUM_VALUE);
        zeroField(WS_FOL_RESNO);
        zeroField(WS_FOL_SEQ);
        WS_BROWSE_OPEN.set("N");
        WS_BROWSE_END.set("N");
    }

    @Override
    void run() {
        folioMain();
    }

    private void folioMain() {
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
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            startFolio();
        } else {
            WS_FOLIO_INPUT.set(CA_INPUT.part(1, WS_FOLIO_INPUT.width));
            setContext();
            if (eq(CA_STATE, "C")) {
                if (eq(task.aid, "F3")) {
                    returnToMenu();
                } else if (eq(task.aid, "F10")) {
                    if (eq(FO_PENDING, "P")) {
                        confirmPosting();
                    } else {
                        confirmCheckOut();
                    }
                } else if (eq(task.aid, "F12")) {
                    leaveConfirm();
                } else {
                    rejectKey();
                }
            } else {
                if (eq(task.aid, "ENTER")) {
                    displayFolio();
                } else if (eq(task.aid, "F3")) {
                    returnToMenu();
                } else if (eq(task.aid, "F6")) {
                    checkPosting();
                } else if (eq(task.aid, "F7")) {
                    pageBack();
                } else if (eq(task.aid, "F8")) {
                    pageForward();
                } else if (eq(task.aid, "F10")) {
                    startCheckOut();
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
        task.finish("BV05", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV05");
        cicsFailure();
    }

    private void startFolio() {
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
        deleteQueue();
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        CA_PAGE_NO.set(0);
        CA_STATE.set("E"); // CA-STATE-ENTRY
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void clearScreen() {
        deleteQueue();
        WS_FOLIO_INPUT.initialize();
        FO_PENDING.set(" "); // FO-PENDING-NONE
        FO_MORE.set("N"); // FO-NO-MORE-LINES
        CA_STATE.set("E"); // CA-STATE-ENTRY
        CA_RES_NO.set(0);
        CA_ROOM_NO.set(0);
        CA_PAGE_NO.set(0);
        CA_COUNTERS.initialize();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void leaveConfirm() {
        endConfirm();
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void endConfirm() {
        CA_STATE.set("E"); // CA-STATE-ENTRY
        FO_PENDING.set(" "); // FO-PENDING-NONE
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void receiveScreen() {
        respond(task.receive(Maps.BI05A, BI05AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            FO_RESNO.set(RESNOI);
            FO_PCODE.set(PCODEI);
            FO_PAMOUNT.set(PAMOUNTI);
            FO_PTEXT.set(PTEXTI);
            FO_PAYMETH.set(PAYMETHI);
            FO_PAYAMT.set(PAYAMTI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            FO_FIELDS.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI05A");
            cicsFailure();
        }
        FO_FIELDS.cleanInput();
        FO_FIELDS.set(upperCase(FO_FIELDS));
    }

    private void sendScreen() {
        BI05AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        RESNOI.set(FO_RESNO);
        ROOMI.set(FO_ROOM);
        GNAMEI.set(FO_GNAME);
        ARRIVALI.set(FO_ARRIVAL);
        DEPARTI.set(FO_DEPART);
        RSTATUSI.set(FO_STATUS);
        POSTEDI.set(FO_POSTED);
        for (WS_ROW.set(1); cmp(WS_ROW, WS_PAGE_SIZE) <= 0; WS_ROW.add(1)) {
            MR_SEQ.at(WS_ROW, 99).set(FL_SEQ.at(WS_ROW, 69));
            MR_DAT.at(WS_ROW, 99).set(FL_DATE.at(WS_ROW, 69));
            MR_COD.at(WS_ROW, 99).set(FL_CODE.at(WS_ROW, 69));
            MR_DSC.at(WS_ROW, 99).set(FL_DESC.at(WS_ROW, 69));
            MR_AMT.at(WS_ROW, 99).set(FL_AMOUNT.at(WS_ROW, 69));
            MR_TAX.at(WS_ROW, 99).set(FL_TAX.at(WS_ROW, 69));
            if (cmp(WS_ROW, FO_LINES_SHOWN) > 0) {
                MR_SEQ_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
                MR_DAT_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
                MR_COD_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
                MR_DSC_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
                MR_AMT_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
                MR_TAX_A.at(WS_ROW, 99).set(AT_ASKIP_DRK);
            } else {
                MR_SEQ_A.at(WS_ROW, 99).set(AT_ASKIP);
                MR_DAT_A.at(WS_ROW, 99).set(AT_ASKIP);
                MR_COD_A.at(WS_ROW, 99).set(AT_ASKIP);
                MR_DSC_A.at(WS_ROW, 99).set(AT_ASKIP);
                MR_AMT_A.at(WS_ROW, 99).set(AT_ASKIP);
                MR_TAX_A.at(WS_ROW, 99).set(AT_ASKIP);
            }
        }
        CHARGESI.set(FO_CHARGES);
        TAXTOTI.set(FO_TAXTOT);
        PAYMNTSI.set(FO_PAYMENTS);
        BALANCEI.set(FO_BALANCE);
        PCODEI.set(FO_PCODE);
        PAMOUNTI.set(FO_PAMOUNT);
        PTEXTI.set(FO_PTEXT);
        PAYMETHI.set(FO_PAYMETH);
        PAYAMTI.set(FO_PAYAMT);
        setAttributes();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_FOLIO_INPUT.width).set(WS_FOLIO_INPUT);
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI05A, BI05AI, true, false));
        } else {
            respond(task.send(Maps.BI05A, BI05AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI05A");
            cicsFailure();
        }
    }

    private void setAttributes() {
        if (eq(CA_STATE, "C") && eq(FO_PENDING, "O")) {
            RESNOA.set(AT_ASKIP_FSET);
            PCODEA.set(AT_ASKIP_FSET);
            PAMOUNTA.set(AT_ASKIP_FSET);
            PTEXTA.set(AT_ASKIP_FSET);
            PAYMETHA.set(AT_UNPROT_FSET);
            PAYAMTA.set(AT_UNPROT_FSET);
        } else if (eq(CA_STATE, "C")) {
            RESNOA.set(AT_ASKIP_FSET);
            PCODEA.set(AT_ASKIP_FSET);
            PAMOUNTA.set(AT_ASKIP_FSET);
            PTEXTA.set(AT_ASKIP_FSET);
            PAYMETHA.set(AT_ASKIP_FSET);
            PAYAMTA.set(AT_ASKIP_FSET);
        } else {
            RESNOA.set(AT_UNPROT_FSET);
            PCODEA.set(AT_UNPROT_FSET);
            PAMOUNTA.set(AT_UNPROT_FSET);
            PTEXTA.set(AT_UNPROT_FSET);
            PAYMETHA.set(AT_UNPROT_FSET);
            PAYAMTA.set(AT_UNPROT_FSET);
        }
        if (eq(WS_ERROR_FIELD, "R")) {
            RESNOA.set(AT_UNPROT_BRT_FSET);
            RESNOL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "C")) {
            PCODEA.set(AT_UNPROT_BRT_FSET);
            PCODEL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "A")) {
            PAMOUNTA.set(AT_UNPROT_BRT_FSET);
            PAMOUNTL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            PAYMETHA.set(AT_UNPROT_BRT_FSET);
            PAYMETHL.set(AT_CURSOR_LENGTH);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            PAYAMTA.set(AT_UNPROT_BRT_FSET);
            PAYAMTL.set(AT_CURSOR_LENGTH);
        } else if (eq(CA_STATE, "C") && eq(FO_PENDING, "O")) {
            PAYMETHL.set(AT_CURSOR_LENGTH);
        } else {
            RESNOL.set(AT_CURSOR_LENGTH);
        }
    }

    private void displayFolio() {
        receiveScreen();
        CA_PAGE_NO.set(0);
        loadFolio();
        if (eq(WS_ERROR_FIELD, " ")) {
            ED_AMOUNT.set(WS_BALANCE);
            editAmount();
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(ED_AMOUNT_TEXT);
            ED_MSG_ID.set("BI510I");
            formatMessageValues();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void loadFolio() {
        checkReservationNumber();
        if (eq(WS_ERROR_FIELD, " ")) {
            readReservation();
            if (eq(WS_RECORD_STATE, "G")) {
                clearFolio();
                ED_MSG_ID.set("BI011E");
                formatMessage();
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
            } else {
                if (!eq(WS_RES_NO, FO_SHOWN_RESNO)) {
                    deleteQueue();
                    CA_PAGE_NO.set(0);
                }
                moveReservation();
                readTotals();
                showSamePage();
            }
        }
    }

    private void checkReservationNumber() {
        WS_NUM_TEXT.set(FO_RESNO);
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
            FO_RESNO.set(WS_RES_NO);
        }
    }

    private void moveReservation() {
        FO_SHOWN_RESNO.set(WS_RES_NO);
        CA_RES_NO.set(WS_RES_NO);
        CA_CNT_VALUE.at(WS_SLOT_RSV, 22).set(RSV_CHANGE_COUNT);
        CA_CNT_FILE.at(WS_SLOT_RSV, 22).set("BIRSV");
        CA_CNT_KEY.at(WS_SLOT_RSV, 22).set(FO_RESNO);
        CA_COUNTER_USED.set(1);
        if (eq(RSV_ROOM, 0)) {
            FO_ROOM.set(" ");
            CA_ROOM_NO.set(0);
        } else {
            WS_ROOM_EDIT.set(RSV_ROOM);
            CA_ROOM_NO.set(RSV_ROOM);
            FO_ROOM.set(WS_ROOM_EDIT);
        }
        FO_GNAME.set(" ");
        concatenate(FO_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        WS_DATE_NUMBER.set(RSV_ARRIVAL);
        formatDate();
        FO_ARRIVAL.set(WS_DATE_SHOWN);
        WS_DATE_NUMBER.set(RSV_DEPART);
        formatDate();
        FO_DEPART.set(WS_DATE_SHOWN);
        WS_ST_IX.set(1);
        while (WS_ST_IX.integer() <= 5 && !eq(WS_STATUS_CODE.at(WS_ST_IX, 12), RSV_STATUS)) {
            WS_ST_IX.add(1);
        }
        if (WS_ST_IX.integer() > 5) {
            FO_STATUS.set(RSV_STATUS);
        } else {
            FO_STATUS.set(WS_STATUS_NAME.at(WS_ST_IX, 12));
        }
    }

    private void formatDate() {
        WS_DATE_SHOWN.set(" ");
        if (!eq(WS_DATE_NUMBER, 0)) {
            concatenate(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    private void clearFolio() {
        deleteQueue();
        FO_SHOWN.initialize();
        FO_MORE.set("N"); // FO-NO-MORE-LINES
        FO_SHOWN_RESNO.set(0);
        FO_LINES_SHOWN.set(0);
        FO_LAST_SEQ.set(0);
        CA_RES_NO.set(0);
        CA_ROOM_NO.set(0);
        CA_PAGE_NO.set(0);
        CA_COUNTERS.initialize();
    }

    private void readTotals() {
        WS_CHARGES.set(0);
        WS_TAXES.set(0);
        WS_PAYMENTS.set(0);
        WS_ROOM_NIGHTS.set(0);
        WS_FOL_RESNO.set(WS_RES_NO);
        WS_FOL_SEQ.set(0);
        respond(task.startBrowse("BIFOL", WS_FOL_KEY, WS_FOL_RESNO.width));
        ER_PARAGRAPH.set("READ-TOTALS");
        testBrowseStart();
        while (!eq(WS_BROWSE_END, "Y")) {
            nextFolioLine();
            if (eq(WS_BROWSE_END, "N")) {
                addTotalLine();
            }
        }
        endFolioBrowse();
        WS_BALANCE.set(plus(plus(WS_CHARGES, WS_TAXES), WS_PAYMENTS));
        WS_TOTAL_EDIT.set(WS_CHARGES);
        FO_CHARGES.set(WS_TOTAL_EDIT);
        WS_TOTAL_EDIT.set(WS_TAXES);
        FO_TAXTOT.set(WS_TOTAL_EDIT);
        WS_TOTAL_EDIT.set(WS_PAYMENTS);
        FO_PAYMENTS.set(WS_TOTAL_EDIT);
        WS_TOTAL_EDIT.set(WS_BALANCE);
        FO_BALANCE.set(WS_TOTAL_EDIT);
        WS_COUNT_EDIT.set(WS_ROOM_NIGHTS);
        FO_POSTED.set(trim(WS_COUNT_EDIT));
    }

    private void addTotalLine() {
        CHG_CODE.set(FOL_CODE);
        readChargeCode();
        if (eq(WS_RECORD_STATE, "G")) {
            ER_PARAGRAPH.set("ADD-TOTAL-LINE");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
        if (eq(CHG_KIND, "C") || eq(CHG_KIND, "S")) {
            WS_CHARGES.add(FOL_AMOUNT);
        } else if (eq(CHG_KIND, "P") || eq(CHG_KIND, "R")) {
            WS_PAYMENTS.add(FOL_AMOUNT);
        }
        WS_TAXES.add(FOL_TAX);
        if (eq(FOL_CODE, "ROOM")) {
            WS_ROOM_NIGHTS.add(1);
        }
    }

    private void pageForward() {
        receiveScreen();
        if (eq(FO_SHOWN_RESNO, 0) || !eq(FO_MORE, "Y")) {
            ED_MSG_ID.set("BI015W");
            formatMessage();
        } else {
            refreshStay();
            if (eq(WS_ERROR_FIELD, " ")) {
                showNextPage();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void pageBack() {
        receiveScreen();
        if (eq(FO_SHOWN_RESNO, 0) || cmp(CA_PAGE_NO, 1) <= 0) {
            ED_MSG_ID.set("BI014W");
            formatMessage();
        } else {
            refreshStay();
            if (eq(WS_ERROR_FIELD, " ")) {
                CA_PAGE_NO.subtract(1);
                showSamePage();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void refreshStay() {
        WS_RES_NO.set(FO_SHOWN_RESNO);
        FO_RESNO.set(WS_RES_NO);
        readReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            clearFolio();
            ED_MSG_ID.set("BI010E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        } else {
            moveReservation();
            readTotals();
        }
    }

    private void showFirstPage() {
        deleteQueue();
        CA_PAGE_NO.set(1);
        WS_FIRST_SEQ.set(0);
        writePageItem();
        fillPage();
    }

    // Queue item numbers correspond to pages. Each item holds the first sequence.
    private void showSamePage() {
        if (eq(CA_PAGE_NO, 0)) {
            showFirstPage();
        } else {
            readPageItem();
            if (eq(WS_QUEUE_STATE, "F")) {
                WS_FIRST_SEQ.set(TS_FIRST_SEQ);
                fillPage();
            } else {
                showFirstPage();
            }
        }
    }

    private void showNextPage() {
        WS_FIRST_SEQ.set(plus(FO_LAST_SEQ, 1));
        CA_PAGE_NO.add(1);
        writePageItem();
        fillPage();
    }

    private void showLastPage() {
        showSamePage();
        while (eq(FO_MORE, "Y")) {
            showNextPage();
        }
    }

    private void fillPage() {
        for (WS_ROW.set(1); cmp(WS_ROW, WS_PAGE_SIZE) <= 0; WS_ROW.add(1)) {
            FO_LINE.at(WS_ROW, 69).initialize();
        }
        FO_LINES_SHOWN.set(0);
        FO_LAST_SEQ.set(0);
        FO_MORE.set("N"); // FO-NO-MORE-LINES
        WS_FOL_RESNO.set(WS_RES_NO);
        WS_FOL_SEQ.set(WS_FIRST_SEQ);
        respond(task.startBrowse("BIFOL", WS_FOL_KEY, 0));
        ER_PARAGRAPH.set("FILL-PAGE");
        testBrowseStart();
        while (!eq(WS_BROWSE_END, "Y")) {
            nextFolioLine();
            if (eq(WS_BROWSE_END, "Y")) {
                // Continue.
            } else if (eq(FO_LINES_SHOWN, WS_PAGE_SIZE)) {
                FO_MORE.set("Y"); // FO-MORE-LINES
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            } else {
                FO_LINES_SHOWN.add(1);
                moveFolioLine();
            }
        }
        endFolioBrowse();
    }

    private void moveFolioLine() {
        WS_SEQ_EDIT.set(FOL_SEQ);
        FO_LAST_SEQ.set(FOL_SEQ);
        FL_SEQ.at(FO_LINES_SHOWN, 69).set(WS_SEQ_EDIT);
        WS_DATE_NUMBER.set(FOL_DATE);
        formatDate();
        FL_DATE.at(FO_LINES_SHOWN, 69).set(WS_DATE_SHOWN);
        FL_CODE.at(FO_LINES_SHOWN, 69).set(FOL_CODE);
        FL_DESC.at(FO_LINES_SHOWN, 69).set(FOL_DESC);
        WS_LINE_EDIT.set(FOL_AMOUNT);
        FL_AMOUNT.at(FO_LINES_SHOWN, 69).set(WS_LINE_EDIT);
        WS_LINE_EDIT.set(FOL_TAX);
        FL_TAX.at(FO_LINES_SHOWN, 69).set(WS_LINE_EDIT);
    }

    private void checkPosting() {
        receiveScreen();
        loadFolio();
        if (eq(WS_ERROR_FIELD, " ") && !eq(RSV_STATUS, "I")) {
            ED_MSG_ID.set("BI501E");
            formatMessage();
            WS_ERROR_FIELD.set("C"); // WS-ERROR-PCODE
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkChargeCode();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkPostingAmount();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            FO_P_CODE.set(CHG_CODE);
            FO_P_TAXRATE.set(CHG_TAXRATE);
            if (eq(FO_PTEXT, " ")) {
                FO_P_DESC.set(CHG_DESC);
            } else {
                FO_P_DESC.set(FO_PTEXT);
            }
            if (eq(CHG_KIND, "P")) {
                FO_P_AMOUNT.set(minus(0, ED_AMOUNT));
            } else {
                FO_P_AMOUNT.set(ED_AMOUNT);
            }
            FO_PENDING.set("P"); // FO-PENDING-POST
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            ED_MSG_ID.set("BI511I");
            formatMessage();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkChargeCode() {
        if (eq(FO_PCODE, " ")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("C"); // WS-ERROR-PCODE
        } else {
            CHG_CODE.set(FO_PCODE);
            readChargeCode();
            if (eq(WS_RECORD_STATE, "G")) {
                ED_MSG_ID.set("BI502E");
                formatMessage();
                WS_ERROR_FIELD.set("C"); // WS-ERROR-PCODE
            } else if (!(eq(CHG_KIND, "C") || eq(CHG_KIND, "P"))) {
                ED_VALUES.set(" ");
                ED_VALUE.at(1, 20).set(CHG_CODE);
                ED_MSG_ID.set("BI503E");
                formatMessageValues();
                WS_ERROR_FIELD.set("C"); // WS-ERROR-PCODE
            }
        }
    }

    private void checkPostingAmount() {
        ED_AMOUNT_TEXT.set(FO_PAMOUNT);
        ED_SIGN.set(" ");
        ED_FUNCTION.set("A"); // ED-CHECK-AMOUNT
        callEditServices();
        if (eq(ED_RC, 4)) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("A"); // WS-ERROR-PAMOUNT
        } else if (!eq(ED_RC, 0)) {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("A"); // WS-ERROR-PAMOUNT
        } else if (cmp(ED_AMOUNT, decimal("0.01")) < 0 || cmp(ED_AMOUNT, decimal("9999.99")) > 0) {
            ED_MSG_ID.set("BI504E");
            formatMessage();
            WS_ERROR_FIELD.set("A"); // WS-ERROR-PAMOUNT
        }
    }

    private void confirmPosting() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else {
            applyPosting();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void applyPosting() {
        WS_RES_NO.set(FO_SHOWN_RESNO);
        WS_SEEN_RSV_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_RSV, 22));
        lockReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            showRemoved();
        } else if (!eq(RSV_STATUS, "I")) {
            rollBack();
            endConfirm();
            refreshStay();
            showSamePage();
            ED_MSG_ID.set("BI501E");
            formatMessage();
        } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT)) {
            showChangedData();
        } else {
            postLine();
        }
    }

    private void postLine() {
        WS_NEXT_SEQ.set(RSV_NEXT_SEQ);
        WS_SEQ_EDIT.set(RSV_NEXT_SEQ);
        BIFOL_REC.set(" ");
        FOL_CODE.set(FO_P_CODE);
        FOL_DESC.set(FO_P_DESC);
        FOL_AMOUNT.set(FO_P_AMOUNT);
        FOL_TAX.rounded(divide(times(FO_P_AMOUNT, FO_P_TAXRATE), 100));
        FOL_DATE.set(WS_BUSINESS_DATE);
        writeFolioLine();
        RSV_NEXT_SEQ.set(WS_NEXT_SEQ);
        rewriteReservation();
        BIVCAUD.initialize();
        AU_ACTION.set("P");
        writeAudit();
        commitUpdate();
        endConfirm();
        FO_PCODE.set(" ");
        FO_PAMOUNT.set(" ");
        FO_PTEXT.set(" ");
        refreshStay();
        showLastPage();
        ED_AMOUNT.set(WS_BALANCE);
        editAmount();
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(WS_SEQ_EDIT);
        ED_VALUE.at(2, 20).set(ED_AMOUNT_TEXT);
        ED_MSG_ID.set("BI505I");
        formatMessageValues();
    }

    private void startCheckOut() {
        receiveScreen();
        loadFolio();
        if (eq(WS_ERROR_FIELD, " ") && !eq(RSV_STATUS, "I")) {
            ED_MSG_ID.set("BI512E");
            formatMessage();
            WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            WS_ROOM_NO.set(RSV_ROOM);
            readRoom();
            if (eq(WS_RECORD_STATE, "G")) {
                ED_MSG_ID.set("BI010E");
                formatMessage();
                WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
            }
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            CA_CNT_VALUE.at(WS_SLOT_ROM, 22).set(ROM_CHANGE_COUNT);
            CA_CNT_FILE.at(WS_SLOT_ROM, 22).set("BIROM");
            CA_CNT_KEY.at(WS_SLOT_ROM, 22).set(FO_ROOM);
            CA_COUNTER_USED.set(2);
            WS_NIGHT_MODE.set("P"); // WS-NIGHTS-PRICE-ONLY
            priceRemainingNights();
            WS_DUE.set(plus(plus(WS_BALANCE, WS_NIGHTS_NET), WS_NIGHTS_TAX));
            FO_C_NIGHTS.set(WS_NIGHTS_ADDED);
            FO_C_DUE.set(WS_DUE);
            FO_PENDING.set("O"); // FO-PENDING-CHECK-OUT
            CA_STATE.set("C"); // CA-STATE-CONFIRM
            WS_COUNT_EDIT.set(WS_NIGHTS_ADDED);
            ED_AMOUNT.set(WS_DUE);
            editAmount();
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(trim(WS_COUNT_EDIT));
            ED_VALUE.at(2, 20).set(ED_AMOUNT_TEXT);
            ED_MSG_ID.set("BI506I");
            formatMessageValues();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void confirmCheckOut() {
        receiveScreen();
        if (!eq(FO_C_DUE, 0) && !eq(FO_PAYMETH, "CA") && !eq(FO_PAYMETH, "CC")) {
            ED_MSG_ID.set("BI507E");
            formatMessage();
            WS_ERROR_FIELD.set("M"); // WS-ERROR-PAYMETH
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            checkPaymentAmount();
        }
        if (eq(WS_ERROR_FIELD, " ")) {
            if (eq(CTL_AUDIT_STATE, "R")) {
                ED_MSG_ID.set("BI004E");
                formatMessage();
            } else {
                applyCheckOut();
            }
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void checkPaymentAmount() {
        ED_AMOUNT_TEXT.set(FO_PAYAMT);
        ED_SIGN.set("Y"); // ED-SIGN-ALLOWED
        ED_FUNCTION.set("A"); // ED-CHECK-AMOUNT
        callEditServices();
        if (eq(ED_RC, 8)) {
            WS_MESSAGE.set(ED_MSG_LINE);
            WS_ERROR_FIELD.set("P"); // WS-ERROR-PAYAMT
        } else {
            WS_PAYMENT.set(ED_AMOUNT);
            if (!eq(WS_PAYMENT, FO_C_DUE)) {
                ED_AMOUNT.set(FO_C_DUE);
                editAmount();
                ED_VALUES.set(" ");
                ED_VALUE.at(1, 20).set(ED_AMOUNT_TEXT);
                ED_MSG_ID.set("BI508E");
                formatMessageValues();
                WS_ERROR_FIELD.set("P"); // WS-ERROR-PAYAMT
            }
        }
    }

    private void applyCheckOut() {
        WS_RES_NO.set(FO_SHOWN_RESNO);
        WS_SEEN_RSV_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_RSV, 22));
        WS_SEEN_ROM_COUNT.set(CA_CNT_VALUE.at(WS_SLOT_ROM, 22));
        lockReservation();
        if (eq(WS_RECORD_STATE, "G")) {
            showRemoved();
        } else if (!eq(RSV_STATUS, "I")) {
            rollBack();
            endConfirm();
            refreshStay();
            showSamePage();
            ED_MSG_ID.set("BI512E");
            formatMessage();
        } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT)) {
            showChangedData();
        } else {
            WS_ROOM_NO.set(RSV_ROOM);
            lockRoom();
            if (eq(WS_RECORD_STATE, "G") || !eq(ROM_CHANGE_COUNT, WS_SEEN_ROM_COUNT)) {
                showChangedData();
            } else {
                closeStay();
            }
        }
    }

    // Recompute the balance under lock before closing the stay and freeing the room.
    private void closeStay() {
        readTotals();
        WS_NEXT_SEQ.set(RSV_NEXT_SEQ);
        WS_NIGHT_MODE.set("W"); // WS-NIGHTS-WRITE
        priceRemainingNights();
        WS_DUE.set(plus(plus(WS_BALANCE, WS_NIGHTS_NET), WS_NIGHTS_TAX));
        if (!eq(WS_DUE, FO_C_DUE)) {
            showChangedData();
        } else {
            if (!eq(FO_C_DUE, 0)) {
                postPayment();
            }
            closeReservation();
            freeRoom();
            BIVCAUD.initialize();
            AU_ACTION.set("O");
            writeAudit();
            commitUpdate();
            endConfirm();
            FO_PAYMETH.set(" ");
            FO_PAYAMT.set(" ");
            refreshStay();
            showLastPage();
            WS_ROOM_EDIT.set(WS_ROOM_NO);
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(WS_ROOM_EDIT);
            ED_MSG_ID.set("BI509I");
            formatMessageValues();
        }
    }

    private void postPayment() {
        if (eq(FO_PAYMETH, "CA")) {
            CHG_CODE.set("CASH");
        } else {
            CHG_CODE.set("CARD");
        }
        readChargeCode();
        if (eq(WS_RECORD_STATE, "G")) {
            ER_PARAGRAPH.set("POST-PAYMENT");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
        BIFOL_REC.set(" ");
        FOL_CODE.set(CHG_CODE);
        FOL_DESC.set(CHG_DESC);
        FOL_AMOUNT.set(minus(0, FO_C_DUE));
        FOL_TAX.rounded(divide(times(FOL_AMOUNT, CHG_TAXRATE), 100));
        FOL_DATE.set(WS_BUSINESS_DATE);
        writeFolioLine();
    }

    // Use the same interval for the preview and for writing the room lines.
    private void priceRemainingNights() {
        WS_NIGHTS_ADDED.set(0);
        WS_NIGHTS_NET.set(0);
        WS_NIGHTS_TAX.set(0);
        WS_BUS_DAY.set(integerOfDate(WS_BUSINESS_DATE));
        WS_ARRIVAL_DAY.set(integerOfDate(RSV_ARRIVAL));
        WS_DEPART_DAY.set(integerOfDate(RSV_DEPART));
        if (cmp(WS_BUS_DAY, WS_DEPART_DAY) < 0) {
            WS_END_DAY.set(WS_BUS_DAY);
        } else {
            WS_END_DAY.set(WS_DEPART_DAY);
        }
        if (cmp(WS_END_DAY, WS_ARRIVAL_DAY) <= 0) {
            WS_END_DAY.set(plus(WS_ARRIVAL_DAY, 1));
        }
        if (eq(RSV_POSTED_THRU, 0)) {
            WS_START_DAY.set(WS_ARRIVAL_DAY);
        } else {
            WS_START_DAY.set(plus(integerOfDate(RSV_POSTED_THRU), 1));
        }
        WS_ROOM_EDIT.set(RSV_ROOM);
        readRoomTaxrate();
        for (WS_NIGHT_DAY.set(WS_START_DAY); cmp(WS_NIGHT_DAY, WS_END_DAY) < 0; WS_NIGHT_DAY.add(1)) {
            priceOneNight();
        }
    }

    private void priceOneNight() {
        WS_NIGHT_DATE.set(dateOfInteger(WS_NIGHT_DAY));
        PR_FUNCTION.set("N"); // PR-PRICE-NIGHT
        PR_RATE.set(RSV_RATE);
        PR_DISC.set(RSV_DISC);
        PR_TAXRATE.set(WS_ROOM_TAXRATE);
        PR_FROM.set(WS_NIGHT_DATE);
        PR_TO.set(0);
        price();
        if (!eq(PR_RC, 0)) {
            ER_PARAGRAPH.set("PRICE-ONE-NIGHT");
            ER_COMMAND.set("CALL BIVR01");
            ER_DETAIL.set("R01 REFUSED A NIGHT OF THE STAY");
            leaveForErrorHandler();
        }
        WS_NIGHTS_ADDED.add(1);
        WS_NIGHTS_NET.add(PR_NET);
        WS_NIGHTS_TAX.add(PR_TAX);
        if (eq(WS_NIGHT_MODE, "W")) {
            WS_DATE_NUMBER.set(WS_NIGHT_DATE);
            formatDate();
            BIFOL_REC.set(" ");
            FOL_DATE.set(WS_NIGHT_DATE);
            FOL_CODE.set("ROOM");
            concatenate(FOL_DESC, null, "Room ", WS_ROOM_EDIT, " night ", WS_DATE_SHOWN);
            FOL_AMOUNT.set(PR_NET);
            FOL_TAX.set(PR_TAX);
            writeFolioLine();
        }
    }

    private void closeReservation() {
        RSV_STATUS.set("O"); // RSV-ST-CHECKED-OUT
        RSV_NEXT_SEQ.set(WS_NEXT_SEQ);
        if (cmp(WS_END_DAY, WS_DEPART_DAY) < 0) {
            RSV_DEPART.set(dateOfInteger(WS_END_DAY));
        }
        if (cmp(WS_NIGHTS_ADDED, 0) > 0) {
            RSV_POSTED_THRU.set(dateOfInteger(minus(WS_END_DAY, 1)));
        }
        rewriteReservation();
    }

    private void freeRoom() {
        ROM_OCCUPIED_BY.set(0);
        ROM_HKEEP.set("D"); // ROM-DIRTY
        WS_OLD_COUNT.set(ROM_CHANGE_COUNT);
        nextCount();
        ROM_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BIROM", BIROM_REC));
        ER_PARAGRAPH.set("FREE-ROOM");
        ER_COMMAND.set("REWRITE BIROM");
        ER_FILE.set("BIROM");
        ER_RIDFLD.set(ROM_NUMBER);
        checkUpdateResp();
    }

    private void rewriteReservation() {
        WS_OLD_COUNT.set(RSV_CHANGE_COUNT);
        nextCount();
        RSV_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BIRSV", BIRSV_REC));
        ER_PARAGRAPH.set("REWRITE-RESERVATION");
        ER_COMMAND.set("REWRITE BIRSV");
        ER_FILE.set("BIRSV");
        ER_RIDFLD.set(RSV_NUMBER);
        checkUpdateResp();
    }

    private void showRemoved() {
        rollBack();
        endConfirm();
        clearFolio();
        ED_MSG_ID.set("BI010E");
        formatMessage();
        WS_ERROR_FIELD.set("R"); // WS-ERROR-RESNO
    }

    private void showChangedData() {
        rollBack();
        endConfirm();
        refreshStay();
        if (eq(WS_ERROR_FIELD, " ")) {
            showSamePage();
            ED_MSG_ID.set("BI005E");
            formatMessage();
        }
    }

    private void nextCount() {
        if (eq(WS_OLD_COUNT, 9999999)) {
            WS_NEW_COUNT.set(0);
        } else {
            WS_NEW_COUNT.set(plus(WS_OLD_COUNT, 1));
        }
    }

    private void writeAudit() {
        AU_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        AU_TRANSID.set(EIBTRNID);
        AU_FUNCTION.set(WS_FUNCTION);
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
            readGuest();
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

    private void readGuest() {
        GST_NUMBER.set(RSV_GUEST);
        respond(task.read("BIGST", BIGST_REC, GST_NUMBER, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-GUEST");
            ER_COMMAND.set("READ BIGST");
            ER_FILE.set("BIGST");
            ER_RIDFLD.set(GST_NUMBER);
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

    private void readChargeCode() {
        respond(task.read("BICHG", BICHG_REC, CHG_CODE, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("READ-CHARGE-CODE");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
    }

    private void readRoomTaxrate() {
        CHG_CODE.set("ROOM");
        readChargeCode();
        if (eq(WS_RECORD_STATE, "G")) {
            ER_PARAGRAPH.set("READ-ROOM-TAXRATE");
            ER_COMMAND.set("READ BICHG");
            ER_FILE.set("BICHG");
            ER_RIDFLD.set(CHG_CODE);
            fileFailure();
        }
        WS_ROOM_TAXRATE.set(CHG_TAXRATE);
    }

    private void writeFolioLine() {
        FOL_RESNO.set(WS_RES_NO);
        FOL_SEQ.set(WS_NEXT_SEQ);
        FOL_CHANGE_COUNT.set(0);
        respond(task.write("BIFOL", BIFOL_REC));
        ER_PARAGRAPH.set("WRITE-FOLIO-LINE");
        ER_COMMAND.set("WRITE BIFOL");
        ER_FILE.set("BIFOL");
        ER_RIDFLD.set(FOL_KEY);
        checkUpdateResp();
        WS_NEXT_SEQ.add(1);
    }

    private void testBrowseStart() {
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("Y"); // WS-BROWSE-STARTED
            WS_BROWSE_END.set("N"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_COMMAND.set("STARTBR BIFOL");
            ER_FILE.set("BIFOL");
            ER_RIDFLD.set(WS_FOL_KEY);
            fileFailure();
        }
    }

    private void nextFolioLine() {
        respond(task.browse("BIFOL", BIFOL_REC, WS_FOL_KEY, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            if (!eq(FOL_RESNO, WS_RES_NO)) {
                WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
            }
        } else if (eq(WS_RESP, Cics.ENDFILE)) {
            WS_BROWSE_END.set("Y"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("NEXT-FOLIO-LINE");
            ER_COMMAND.set("READNEXT BIFOL");
            ER_FILE.set("BIFOL");
            ER_RIDFLD.set(WS_FOL_KEY);
            fileFailure();
        }
    }

    private void endFolioBrowse() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(task.endBrowse("BIFOL"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("END-FOLIO-BROWSE");
                ER_COMMAND.set("ENDBR BIFOL");
                ER_FILE.set("BIFOL");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("N"); // WS-BROWSE-CLOSED
        }
    }

    private void readPageItem() {
        WS_TS_ITEM.set(CA_PAGE_NO);
        WS_TS_LENGTH.set(WS_TS_RECORD.width);
        respond(task.readQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, WS_TS_LENGTH));
        if (eq(WS_RESP, Cics.NORMAL)) {
            if (eq(TS_OWNER, WS_FUNCTION) && eq(TS_RES_NO, WS_RES_NO)) {
                WS_QUEUE_STATE.set("F"); // WS-QUEUE-FOUND
            } else {
                WS_QUEUE_STATE.set("M"); // WS-QUEUE-MISSING
            }
        } else if (eq(WS_RESP, Cics.QIDERR) || eq(WS_RESP, Cics.ITEMERR)) {
            WS_QUEUE_STATE.set("M"); // WS-QUEUE-MISSING
        } else {
            ER_PARAGRAPH.set("READ-PAGE-ITEM");
            ER_COMMAND.set("READQ TS BIVQ");
            cicsFailure();
        }
    }

    private void writePageItem() {
        WS_TS_ITEM.set(CA_PAGE_NO);
        TS_OWNER.set(WS_FUNCTION);
        TS_RES_NO.set(WS_RES_NO);
        TS_FIRST_SEQ.set(WS_FIRST_SEQ);
        respond(task.writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, true));
        if (eq(WS_RESP, Cics.QIDERR) || eq(WS_RESP, Cics.ITEMERR)) {
            respond(task.writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("WRITE-PAGE-ITEM");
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
