package inn;

// Invoice printing and reprinting.
final class BIVB04 extends Batch {
    final Field PARM_RECORD = field(0, 80, "X", 0);
    final Field LOG_RECORD = field(80, 100, "X", 0);
    final Field INVOICE_RECORD = field(180, 80, "X", 0);
    final Field BICTL_REC = field(260, 40, "X", 0);
    final Field CTL_KEY = field(260, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(261, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(269, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(276, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(282, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(283, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(284, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(291, 4, "P7", 0);
    final Field BIGST_REC = field(300, 208, "X", 0);
    final Field GST_NUMBER = field(300, 6, "D6", 0);
    final Field GST_LAST = field(306, 25, "X", 0);
    final Field GST_FIRST = field(331, 20, "X", 0);
    final Field GST_ADDR1 = field(351, 30, "X", 0);
    final Field GST_ADDR2 = field(381, 30, "X", 0);
    final Field GST_CITY = field(411, 20, "X", 0);
    final Field GST_POSTAL = field(431, 10, "X", 0);
    final Field GST_COUNTRY = field(441, 2, "X", 0);
    final Field GST_PHONE = field(443, 16, "X", 0);
    final Field GST_EMAIL = field(459, 40, "X", 0);
    final Field GST_LOYALTY = field(499, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(500, 4, "P7", 0);
    final Field BIRSV_REC = field(508, 96, "X", 0);
    final Field RSV_NUMBER = field(508, 7, "D7", 0);
    final Field RSV_P3_KEY = field(515, 11, "X", 0);
    final Field RSV_TYPE = field(515, 3, "X", 0);
    final Field RSV_ARRIVAL = field(518, 8, "D8", 0);
    final Field RSV_P1_KEY = field(526, 21, "X", 0);
    final Field RSV_GUEST = field(526, 6, "D6", 0);
    final Field RSV_P2_KEY = field(532, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(532, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(540, 7, "D7", 0);
    final Field RSV_DEPART = field(547, 8, "D8", 0);
    final Field RSV_GUESTS = field(555, 1, "D1", 0);
    final Field RSV_STATUS = field(556, 1, "X", 0);
    final Field RSV_ROOM = field(557, 3, "D3", 0);
    final Field RSV_RATE = field(560, 4, "P7sv2", 0);
    final Field RSV_DISC = field(564, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(566, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(571, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(579, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(587, 3, "D3", 0);
    final Field RSV_INVOICED = field(590, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(591, 4, "P7", 0);
    final Field BIFOL_REC = field(604, 80, "X", 0);
    final Field FOL_KEY = field(604, 10, "X", 0);
    final Field FOL_RESNO = field(604, 7, "D7", 0);
    final Field FOL_SEQ = field(611, 3, "D3", 0);
    final Field FOL_DATE = field(614, 8, "D8", 0);
    final Field FOL_CODE = field(622, 4, "X", 0);
    final Field FOL_DESC = field(626, 30, "X", 0);
    final Field FOL_AMOUNT = field(656, 5, "P9sv2", 0);
    final Field FOL_TAX = field(661, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(666, 4, "P7", 0);
    final Field BICHG_REC = field(684, 48, "X", 0);
    final Field CHG_CODE = field(684, 4, "X", 0);
    final Field CHG_DESC = field(688, 30, "X", 0);
    final Field CHG_KIND = field(718, 1, "X", 0);
    final Field CHG_TAXRATE = field(719, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(722, 4, "P7", 0);
    final Field WS_STATUS_CODES = field(732, 6, "X", 0);
    final Field WS_PARM_STATUS = field(732, 2, "X", 0);
    final Field WS_LOG_STATUS = field(734, 2, "X", 0);
    final Field WS_INV_STATUS = field(736, 2, "X", 0);
    final Field WS_FLAGS = field(738, 6, "X", 0);
    final Field WS_STOP_FLAG = field(738, 1, "X", 0);
    final Field WS_RECORD_FLAG = field(739, 1, "X", 0);
    final Field WS_REPRINT_FLAG = field(740, 1, "X", 0);
    final Field WS_OPEN_FLAG = field(741, 1, "X", 0);
    final Field WS_PRINTABLE_FLAG = field(742, 1, "X", 0);
    final Field WS_KIND_FLAG = field(743, 1, "X", 0);
    final Field WS_RC = field(744, 2, "D2", 0);
    final Field WS_PARM_WORK = field(746, 300, "X", 0);
    final Field WS_PARM_TEXT = field(746, 80, "X", 0);
    final Field WS_PARM_INNER = field(826, 80, "X", 0);
    final Field WS_PARM_LEN = field(906, 3, "D3", 0);
    final Field WS_PARM_PTR = field(909, 3, "D3", 0);
    final Field WS_EQUALS = field(912, 3, "D3", 0);
    final Field WS_ITEM = field(915, 80, "X", 0);
    final Field WS_KEYWORD = field(995, 20, "X", 0);
    final Field WS_KEY_VALUE = field(1015, 20, "X", 0);
    final Field WS_VALUE_LEN = field(1035, 3, "D3", 0);
    final Field WS_VALUE_DIGITS = field(1038, 7, "J", 0);
    final Field WS_VALUE_NUMBER = field(1038, 7, "D7", 0);
    final Field WS_VALUE_OK_FLAG = field(1045, 1, "X", 0);
    final Field WS_REPRINT_NO = field(1046, 7, "D7", 0);
    final Field WS_DATES = field(1053, 33, "X", 0);
    final Field WS_BUS_ISO = field(1053, 10, "X", 0);
    final Field WS_ARRIVAL_ISO = field(1063, 10, "X", 0);
    final Field WS_DEPART_ISO = field(1073, 10, "X", 0);
    final Field WS_NIGHTS = field(1083, 3, "D3", 0);
    final Field WS_COUNTS = field(1086, 16, "X", 0);
    final Field WS_INVOICES = field(1086, 7, "D7", 0);
    final Field WS_PAGE_NO = field(1093, 3, "D3", 0);
    final Field WS_PAGE_LINES = field(1096, 3, "D3", 0);
    final Field WS_LINES_PER_PAGE = field(1099, 3, "D3", 0);
    final Field WS_INVOICE_TOTALS = field(1102, 24, "X", 0);
    final Field WS_CHARGES = field(1102, 6, "P11sv2", 0);
    final Field WS_TAX = field(1108, 6, "P11sv2", 0);
    final Field WS_PAYMENTS = field(1114, 6, "P11sv2", 0);
    final Field WS_BALANCE = field(1120, 6, "P11sv2", 0);
    final Field WS_EDIT_WORK = field(1126, 49, "X", 0);
    final Field WS_NUMBER_EDITED = field(1126, 7, "ZZZZZZ9", 0);
    final Field WS_LEADING = field(1133, 3, "D3", 0);
    final Field WS_NUMBER_TEXT = field(1136, 20, "X", 0);
    final Field WS_RESNO_TEXT = field(1156, 7, "D7", 0);
    final Field WS_ROOM_TEXT = field(1163, 3, "D3", 0);
    final Field WS_GUEST_TEXT = field(1166, 6, "D6", 0);
    final Field WS_LINE_PTR = field(1172, 3, "D3", 0);
    final Field WS_PRINT_LINE = field(1175, 80, "X", 0);
    final Field RL_TITLE = field(1255, 80, "X", 0);
    final Field RL_T_INVOICE = field(1328, 7, "D7", 0);
    final Field RL_ADDRESS = field(1335, 80, "X", 0);
    final Field RL_A_DATE = field(1405, 10, "X", 0);
    final Field RL_PAGE = field(1415, 80, "X", 0);
    final Field RL_P_PAGE = field(1480, 15, "ZZZZZZZZZZZZZZ9", 0);
    final Field RL_COLUMNS = field(1495, 80, "X", 0);
    final Field RL_LINE = field(1575, 80, "X", 0);
    final Field RL_L_SEQ = field(1575, 3, "D3", 0);
    final Field RL_L_DATE = field(1580, 10, "X", 0);
    final Field RL_L_CODE = field(1591, 4, "X", 0);
    final Field RL_L_DESC = field(1597, 30, "X", 0);
    final Field RL_L_AMOUNT = field(1627, 12, "--------9.99", 0);
    final Field RL_L_TAX = field(1639, 12, "--------9.99", 0);
    final Field RL_SUM = field(1655, 80, "X", 0);
    final Field RL_S_LABEL = field(1696, 9, "X", 0);
    final Field RL_S_AMOUNT = field(1705, 14, "----------9.99", 0);
    final Field WS_FILE_DETAIL = field(1735, 48, "X", 0);
    final Field WS_VSAM_STATUS = field(1747, 2, "X", 0);
    final Field WS_VSAM_WHERE = field(1753, 30, "X", 0);
    final Field BIVCEDIT = field(1783, 225, "X", 0);
    final Field ED_INPUT = field(1783, 88, "X", 0);
    final Field ED_FUNCTION = field(1783, 1, "X", 0);
    final Field ED_SIGN = field(1784, 1, "X", 0);
    final Field ED_MSG_ID = field(1785, 6, "X", 0);
    final Field ED_VALUES = field(1791, 80, "X", 0);
    final Field ED_VALUE = field(1791, 20, "X", 20);
    final Field ED_FIELDS = field(1871, 35, "X", 0);
    final Field ED_DATE_TEXT = field(1871, 10, "X", 0);
    final Field ED_DATE = field(1881, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(1889, 12, "X", 0);
    final Field ED_AMOUNT = field(1901, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(1906, 102, "X", 0);
    final Field ED_MSG_LINE = field(1906, 100, "X", 0);
    final Field ED_RC = field(2006, 2, "D2", 0);
    final Field RETURN_CODE = field(2008, 4, "D4", 0);
    final Field SORT_RETURN = field(2012, 4, "D4", 0);
    final DD dd_PARM_FILE = new DD("BIPARM", PARM_RECORD, WS_PARM_STATUS);
    final DD dd_LOG_FILE = new DD("JOBLOG", LOG_RECORD, WS_LOG_STATUS);
    final DD dd_INVOICE_FILE = new DD("INVPRT", INVOICE_RECORD, WS_INV_STATUS);
    final DD dd_BICTL_FILE = new DD("BICTL", BICTL_REC, WS_VSAM_STATUS);
    final DD dd_BIGST_FILE = new DD("BIGST", BIGST_REC, WS_VSAM_STATUS);
    final DD dd_BIRSV_FILE = new DD("BIRSV", BIRSV_REC, WS_VSAM_STATUS);
    final DD dd_BIFOL_FILE = new DD("BIFOL", BIFOL_REC, WS_VSAM_STATUS);
    final DD dd_BICHG_FILE = new DD("BICHG", BICHG_REC, WS_VSAM_STATUS);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVB04() {
        super(2016);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
        zeros(GST_NUMBER, 1);
        zeros(GST_CHANGE_COUNT, 1);
        zeros(RSV_NUMBER, 1);
        zeros(RSV_ARRIVAL, 1);
        zeros(RSV_GUEST, 1);
        zeros(RSV_P2_ARRIVAL, 1);
        zeros(RSV_P2_NUMBER, 1);
        zeros(RSV_DEPART, 1);
        zeros(RSV_GUESTS, 1);
        zeros(RSV_ROOM, 1);
        zeros(RSV_RATE, 1);
        zeros(RSV_DISC, 1);
        zeros(RSV_DEPOSIT, 1);
        zeros(RSV_POSTED_THRU, 1);
        zeros(RSV_BOOKED_ON, 1);
        zeros(RSV_NEXT_SEQ, 1);
        zeros(RSV_CHANGE_COUNT, 1);
        zeros(FOL_RESNO, 1);
        zeros(FOL_SEQ, 1);
        zeros(FOL_DATE, 1);
        zeros(FOL_AMOUNT, 1);
        zeros(FOL_TAX, 1);
        zeros(FOL_CHANGE_COUNT, 1);
        zeros(CHG_TAXRATE, 1);
        zeros(CHG_CHANGE_COUNT, 1);
        zeros(WS_RC, 1);
        zeros(WS_PARM_LEN, 1);
        zeros(WS_PARM_PTR, 1);
        zeros(WS_EQUALS, 1);
        zeros(WS_VALUE_LEN, 1);
        zeros(WS_REPRINT_NO, 1);
        zeros(WS_NIGHTS, 1);
        zeros(WS_INVOICES, 1);
        zeros(WS_PAGE_NO, 1);
        zeros(WS_PAGE_LINES, 1);
        zeros(WS_LINES_PER_PAGE, 1);
        zeros(WS_CHARGES, 1);
        zeros(WS_TAX, 1);
        zeros(WS_PAYMENTS, 1);
        zeros(WS_BALANCE, 1);
        zeros(WS_NUMBER_EDITED, 1);
        zeros(WS_LEADING, 1);
        zeros(WS_RESNO_TEXT, 1);
        zeros(WS_ROOM_TEXT, 1);
        zeros(WS_GUEST_TEXT, 1);
        zeros(WS_LINE_PTR, 1);
        zeros(RL_T_INVOICE, 1);
        zeros(RL_P_PAGE, 1);
        zeros(RL_L_SEQ, 1);
        zeros(RL_L_AMOUNT, 1);
        zeros(RL_L_TAX, 1);
        zeros(RL_S_AMOUNT, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        zeros(RETURN_CODE, 1);
        zeros(SORT_RETURN, 1);
        saveDefaults();
        move("N", WS_STOP_FLAG);
        move("N", WS_REPRINT_FLAG);
        move("N", WS_OPEN_FLAG);
        move(30, WS_LINES_PER_PAGE);
        move("BIG IRON INN", field(1255, 64, "X", 0));
        move("INVOICE  ", field(1319, 9, "X", 0));
        move("1 Mainframe Way, Port Iron", field(1335, 61, "X", 0));
        move("Date     ", field(1396, 9, "X", 0));
        move("Page", field(1476, 4, "X", 0));
        move("Seq  Date       Code  Description", field(1495, 58, "X", 0));
        move("Amount         Tax", field(1553, 22, "X", 0));
        move("FILE STATUS ", field(1735, 12, "X", 0));
        move(" AT ", field(1749, 4, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        dd_LOG_FILE.open("OUTPUT");
        if (!eq(WS_LOG_STATUS, "00")) {
            display("BIVB04 CANNOT OPEN JOBLOG, STATUS ", WS_LOG_STATUS);
            move(12, RETURN_CODE);
            stop(RETURN_CODE);
        }
        p_CHECK_PARAMETER();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_READ_CONTROL();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_OPEN_CLUSTERS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            dd_INVOICE_FILE.open("OUTPUT");
            if (!eq(WS_INV_STATUS, "00")) {
                display("BIVB04 CANNOT OPEN INVPRT, STATUS ", WS_INV_STATUS);
                move(12, WS_RC);
                move("Y", WS_STOP_FLAG);
            }
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            if (eq(WS_REPRINT_FLAG, "Y")) {
                p_REPRINT_ONE_INVOICE();
            } else {
                p_PRINT_NEW_INVOICES();
            }
            dd_INVOICE_FILE.close();
        }
        if (eq(WS_OPEN_FLAG, "Y")) {
            dd_BIGST_FILE.close();
            dd_BIRSV_FILE.close();
            dd_BIFOL_FILE.close();
            dd_BICHG_FILE.close();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("BI910I", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_INVOICES, WS_NUMBER_EDITED);
            p_EDIT_NUMBER();
            move(WS_NUMBER_TEXT, ED_VALUE.at(1));
            p_WRITE_MESSAGE();
            if (eq(WS_INVOICES, ZERO)) {
                move(4, WS_RC);
            }
        }
        dd_LOG_FILE.close();
        move(WS_RC, RETURN_CODE);
        stop(RETURN_CODE);
    }

    void p_CHECK_PARAMETER() {
        move(SPACE, WS_PARM_TEXT);
        dd_PARM_FILE.open("INPUT");
        if (eq(WS_PARM_STATUS, "00") || eq(WS_PARM_STATUS, "05")) {
            if (!dd_PARM_FILE.read(false, WS_PARM_TEXT)) {
                move(SPACE, WS_PARM_TEXT);
            }
            dd_PARM_FILE.close();
        }
        p_MEASURE_PARAMETER();
        if ((cmp(WS_PARM_LEN, 1) > 0) && eq(WS_PARM_TEXT.part(1, 1), "'") && eq(WS_PARM_TEXT.part(WS_PARM_LEN, 1), "'")) {
            move(SPACE, WS_PARM_INNER);
            if ((cmp(WS_PARM_LEN, 2) > 0)) {
                move(WS_PARM_TEXT.part(2, minus(WS_PARM_LEN, 2)), WS_PARM_INNER);
            }
            move(WS_PARM_INNER, WS_PARM_TEXT);
            p_MEASURE_PARAMETER();
        }
        move(1, WS_PARM_PTR);
        while (!((cmp(WS_PARM_PTR, WS_PARM_LEN) > 0) || eq(WS_STOP_FLAG, "Y"))) {
            move(SPACE, WS_ITEM);
            splitInto(WS_PARM_TEXT.part(1, WS_PARM_LEN), ",", WS_PARM_PTR, null, null, WS_ITEM);
            p_CHECK_PARAMETER_ITEM();
        }
    }

    void p_MEASURE_PARAMETER() {
        if (eq(WS_PARM_TEXT, SPACE)) {
            move(ZERO, WS_PARM_LEN);
        } else {
            move(length(rtrim(WS_PARM_TEXT)), WS_PARM_LEN);
        }
    }

    void p_CHECK_PARAMETER_ITEM() {
        move(SPACE, WS_KEYWORD, WS_KEY_VALUE);
        move(ZERO, WS_EQUALS);
        tally(WS_EQUALS, WS_ITEM, "ALL", "=");
        splitInto(WS_ITEM, "=", null, null, null, WS_KEYWORD, WS_KEY_VALUE);
        p_CHECK_NUMBER_VALUE();
        if (!eq(WS_EQUALS, 1)) {
            move("N", WS_VALUE_OK_FLAG);
        }
        if (eq(WS_KEYWORD, "REPRINT")) {
            if (eq(WS_VALUE_OK_FLAG, "Y") && !eq(WS_REPRINT_FLAG, "Y")) {
                move(WS_VALUE_NUMBER, WS_REPRINT_NO);
                move("Y", WS_REPRINT_FLAG);
            } else {
                p_REJECT_PARAMETER_ITEM();
            }
        } else {
            p_REJECT_PARAMETER_ITEM();
        }
    }

    void p_CHECK_NUMBER_VALUE() {
        move("N", WS_VALUE_OK_FLAG);
        move(ZERO, WS_VALUE_LEN);
        if (!eq(WS_KEY_VALUE, SPACE)) {
            move(length(rtrim(WS_KEY_VALUE)), WS_VALUE_LEN);
        }
        if ((cmp(WS_VALUE_LEN, 0) > 0) && (cmp(WS_VALUE_LEN, 8) < 0)) {
            if (digits(WS_KEY_VALUE.part(1, WS_VALUE_LEN))) {
                move(ZERO, WS_VALUE_DIGITS);
                move(WS_KEY_VALUE.part(1, WS_VALUE_LEN), WS_VALUE_DIGITS);
                replace(WS_VALUE_DIGITS, SPACE, ZERO, true);
                if ((cmp(WS_VALUE_NUMBER, ZERO) > 0)) {
                    move("Y", WS_VALUE_OK_FLAG);
                }
            }
        }
    }

    void p_REJECT_PARAMETER_ITEM() {
        move("BI909E", ED_MSG_ID);
        move(SPACE, ED_VALUES);
        move(WS_ITEM, ED_VALUE.at(1));
        p_WRITE_MESSAGE();
        move(12, WS_RC);
        move("Y", WS_STOP_FLAG);
    }

    void p_READ_CONTROL() {
        move("OPEN INPUT BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(1, CTL_KEY);
            move("READ BICTL", WS_VSAM_WHERE);
            dd_BICTL_FILE.read(false, null);
            if (eq(WS_VSAM_STATUS, "23")) {
                p_STORE_NOT_READY();
            } else if (!eq(WS_VSAM_STATUS, "00")) {
                p_VSAM_FAILED();
            } else if (eq(CTL_BUS_DATE, ZERO)) {
                p_STORE_NOT_READY();
            } else {
                move(CTL_BUS_DATE, ED_DATE);
                p_DATE_TO_ISO();
                move(ED_DATE_TEXT, WS_BUS_ISO);
            }
            dd_BICTL_FILE.close();
        }
    }

    void p_STORE_NOT_READY() {
        display("BIVB04 THE STORE LACKS ", WS_VSAM_WHERE);
        move(12, WS_RC);
        move("Y", WS_STOP_FLAG);
    }

    void p_OPEN_CLUSTERS() {
        if (eq(WS_REPRINT_FLAG, "Y")) {
            move("OPEN INPUT BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.open("INPUT");
        } else {
            move("OPEN I-O BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.open("I-O");
        }
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN INPUT BIGST BIFOL BICHG", WS_VSAM_WHERE);
            dd_BIGST_FILE.open("INPUT");
            if (eq(WS_VSAM_STATUS, "00")) {
                dd_BIFOL_FILE.open("INPUT");
            }
            if (eq(WS_VSAM_STATUS, "00")) {
                dd_BICHG_FILE.open("INPUT");
            }
            if (eq(WS_VSAM_STATUS, "00")) {
                move("Y", WS_OPEN_FLAG);
            } else {
                p_CHECK_CLUSTER_OPEN();
            }
        }
    }

    void p_REPRINT_ONE_INVOICE() {
        move("N", WS_PRINTABLE_FLAG);
        move(WS_REPRINT_NO, RSV_NUMBER);
        move("READ BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.read(false, null);
        if (eq(WS_VSAM_STATUS, "00")) {
            if (eq(RSV_STATUS, "O")) {
                move("Y", WS_PRINTABLE_FLAG);
            }
        } else if (eq(WS_VSAM_STATUS, "23")) {
            // CONTINUE
        } else {
            p_VSAM_FAILED();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            if (eq(WS_PRINTABLE_FLAG, "Y")) {
                p_PRINT_INVOICE();
                if (!eq(WS_STOP_FLAG, "Y")) {
                    move(plus(WS_INVOICES, 1), WS_INVOICES);
                }
            } else {
                move("BI911E", ED_MSG_ID);
                move(SPACE, ED_VALUES);
                move(WS_REPRINT_NO, WS_RESNO_TEXT);
                move(WS_RESNO_TEXT, ED_VALUE.at(1));
                p_WRITE_MESSAGE();
                move(8, WS_RC);
                move("Y", WS_STOP_FLAG);
            }
        }
    }

    void p_PRINT_NEW_INVOICES() {
        p_READ_NEXT_RESERVATION();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            if (eq(RSV_STATUS, "O") && eq(RSV_INVOICED, "N")) {
                p_PRINT_NEW_INVOICE();
            }
            p_READ_NEXT_RESERVATION();
        }
    }

    void p_READ_NEXT_RESERVATION() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_PRINT_NEW_INVOICE() {
        p_PRINT_INVOICE();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("Y", RSV_INVOICED);
            if (eq(RSV_CHANGE_COUNT, 9999999)) {
                move(ZERO, RSV_CHANGE_COUNT);
            } else {
                move(plus(RSV_CHANGE_COUNT, 1), RSV_CHANGE_COUNT);
            }
            move("REWRITE BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.write("", true);
            if (eq(WS_VSAM_STATUS, "00")) {
                move(plus(WS_INVOICES, 1), WS_INVOICES);
            } else {
                p_VSAM_FAILED();
            }
        }
    }

    void p_PRINT_INVOICE() {
        move(ZERO, WS_PAGE_NO, WS_CHARGES, WS_TAX, WS_PAYMENTS);
        p_READ_GUEST();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_PRINT_PAGE_HEADINGS();
            p_PRINT_GUEST_ADDRESS();
            p_PRINT_BLANK_LINE();
            p_PRINT_STAY_LINE();
            p_PRINT_BLANK_LINE();
            move(RL_COLUMNS, INVOICE_RECORD);
            dd_INVOICE_FILE.write(" ", false);
            move(ZERO, WS_PAGE_LINES);
            p_PRINT_FOLIO_LINES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_PRINT_TOTALS();
        }
    }

    void p_READ_GUEST() {
        move(RSV_GUEST, GST_NUMBER);
        move("READ BIGST", WS_VSAM_WHERE);
        dd_BIGST_FILE.read(false, null);
        if (!eq(WS_VSAM_STATUS, "00")) {
            p_VSAM_FAILED();
        }
    }

    void p_PRINT_FOLIO_LINES() {
        move(RSV_NUMBER, FOL_RESNO);
        move("START BIFOL", WS_VSAM_WHERE);
        dd_BIFOL_FILE.start("", "=", FOL_RESNO);
        if (eq(WS_VSAM_STATUS, "00")) {
            p_READ_NEXT_FOLIO_LINE();
        } else if (eq(WS_VSAM_STATUS, "23")) {
            move("N", WS_RECORD_FLAG);
        } else {
            move("N", WS_RECORD_FLAG);
            p_VSAM_FAILED();
        }
        while (!(eq(WS_RECORD_FLAG, "N") || !eq(FOL_RESNO, RSV_NUMBER))) {
            p_READ_CHARGE_KIND();
            if (eq(WS_KIND_FLAG, "Y")) {
                p_PRINT_FOLIO_LINE();
            }
            p_READ_NEXT_FOLIO_LINE();
        }
    }

    void p_READ_NEXT_FOLIO_LINE() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIFOL", WS_VSAM_WHERE);
            dd_BIFOL_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_READ_CHARGE_KIND() {
        move("N", WS_KIND_FLAG);
        move(FOL_CODE, CHG_CODE);
        move("READ BICHG", WS_VSAM_WHERE);
        dd_BICHG_FILE.read(false, null);
        if (eq(WS_VSAM_STATUS, "00")) {
            move("Y", WS_KIND_FLAG);
        } else if (eq(WS_VSAM_STATUS, "23")) {
            // CONTINUE
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_PRINT_PAGE_HEADINGS() {
        move(plus(WS_PAGE_NO, 1), WS_PAGE_NO);
        move(RSV_NUMBER, RL_T_INVOICE);
        move(WS_BUS_ISO, RL_A_DATE);
        move(WS_PAGE_NO, RL_P_PAGE);
        move(RL_TITLE, INVOICE_RECORD);
        dd_INVOICE_FILE.write("1", false);
        move(RL_ADDRESS, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        move(RL_PAGE, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
    }

    void p_PRINT_GUEST_ADDRESS() {
        move(SPACE, WS_PRINT_LINE);
        appendTo(WS_PRINT_LINE, null, rtrim(GST_FIRST), " ", rtrim(GST_LAST));
        p_PRINT_TEXT_LINE();
        if (!eq(GST_ADDR1, SPACE)) {
            move(GST_ADDR1, WS_PRINT_LINE);
            p_PRINT_TEXT_LINE();
        }
        if (!eq(GST_ADDR2, SPACE)) {
            move(GST_ADDR2, WS_PRINT_LINE);
            p_PRINT_TEXT_LINE();
        }
        if (eq(GST_POSTAL, SPACE) && eq(GST_CITY, SPACE)) {
            // CONTINUE
        } else if (eq(GST_POSTAL, SPACE)) {
            move(GST_CITY, WS_PRINT_LINE);
            p_PRINT_TEXT_LINE();
        } else {
            move(SPACE, WS_PRINT_LINE);
            appendTo(WS_PRINT_LINE, null, rtrim(GST_POSTAL), " ", GST_CITY);
            p_PRINT_TEXT_LINE();
        }
        if (!eq(GST_COUNTRY, SPACE)) {
            move(SPACE, WS_PRINT_LINE);
            appendTo(WS_PRINT_LINE, null, "Country ", GST_COUNTRY);
            p_PRINT_TEXT_LINE();
        }
    }

    void p_PRINT_STAY_LINE() {
        move(RSV_ARRIVAL, ED_DATE);
        p_DATE_TO_ISO();
        move(ED_DATE_TEXT, WS_ARRIVAL_ISO);
        move(RSV_DEPART, ED_DATE);
        p_DATE_TO_ISO();
        move(ED_DATE_TEXT, WS_DEPART_ISO);
        move(ZERO, WS_NIGHTS);
        if ((cmp(RSV_DEPART, RSV_ARRIVAL) > 0)) {
            move(minus(day(RSV_DEPART), day(RSV_ARRIVAL)), WS_NIGHTS);
        }
        move(WS_NIGHTS, WS_NUMBER_EDITED);
        p_EDIT_NUMBER();
        move(RSV_ROOM, WS_ROOM_TEXT);
        move(RSV_GUEST, WS_GUEST_TEXT);
        move(SPACE, WS_PRINT_LINE);
        move(1, WS_LINE_PTR);
        appendTo(WS_PRINT_LINE, WS_LINE_PTR, "Stay ", WS_ARRIVAL_ISO, " to ", WS_DEPART_ISO, ", ", rtrim(WS_NUMBER_TEXT));
        if (eq(WS_NIGHTS, 1)) {
            appendTo(WS_PRINT_LINE, WS_LINE_PTR, " night, room ");
        } else {
            appendTo(WS_PRINT_LINE, WS_LINE_PTR, " nights, room ");
        }
        appendTo(WS_PRINT_LINE, WS_LINE_PTR, WS_ROOM_TEXT, ", guest ", WS_GUEST_TEXT);
        p_PRINT_TEXT_LINE();
    }

    void p_PRINT_FOLIO_LINE() {
        if (!(cmp(WS_PAGE_LINES, WS_LINES_PER_PAGE) < 0)) {
            p_PRINT_PAGE_HEADINGS();
            p_PRINT_BLANK_LINE();
            move(RL_COLUMNS, INVOICE_RECORD);
            dd_INVOICE_FILE.write(" ", false);
            move(ZERO, WS_PAGE_LINES);
        }
        move(SPACE, RL_LINE);
        move(FOL_SEQ, RL_L_SEQ);
        if (!eq(FOL_DATE, ZERO)) {
            move(FOL_DATE, ED_DATE);
            p_DATE_TO_ISO();
            move(ED_DATE_TEXT, RL_L_DATE);
        }
        move(FOL_CODE, RL_L_CODE);
        move(FOL_DESC, RL_L_DESC);
        move(FOL_AMOUNT, RL_L_AMOUNT);
        move(FOL_TAX, RL_L_TAX);
        move(RL_LINE, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        move(plus(WS_PAGE_LINES, 1), WS_PAGE_LINES);
        if (eq(CHG_KIND, "C") || eq(CHG_KIND, "S")) {
            move(plus(WS_CHARGES, FOL_AMOUNT), WS_CHARGES);
        } else if (eq(CHG_KIND, "P") || eq(CHG_KIND, "R")) {
            move(plus(WS_PAYMENTS, FOL_AMOUNT), WS_PAYMENTS);
        }
        move(plus(WS_TAX, FOL_TAX), WS_TAX);
    }

    void p_PRINT_TOTALS() {
        move(plus(plus(WS_CHARGES, WS_TAX), WS_PAYMENTS), WS_BALANCE);
        p_PRINT_BLANK_LINE();
        move("Charges", RL_S_LABEL);
        move(WS_CHARGES, RL_S_AMOUNT);
        move(RL_SUM, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        move("Tax", RL_S_LABEL);
        move(WS_TAX, RL_S_AMOUNT);
        move(RL_SUM, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        move("Payments", RL_S_LABEL);
        move(WS_PAYMENTS, RL_S_AMOUNT);
        move(RL_SUM, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        move("Balance", RL_S_LABEL);
        move(WS_BALANCE, RL_S_AMOUNT);
        move(RL_SUM, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
        p_PRINT_BLANK_LINE();
        move("Thank you for staying at Big Iron Inn.", WS_PRINT_LINE);
        p_PRINT_TEXT_LINE();
    }

    void p_PRINT_TEXT_LINE() {
        move(WS_PRINT_LINE, INVOICE_RECORD);
        dd_INVOICE_FILE.write(" ", false);
    }

    void p_PRINT_BLANK_LINE() {
        move(SPACE, WS_PRINT_LINE);
        p_PRINT_TEXT_LINE();
    }

    void p_EDIT_NUMBER() {
        move(ZERO, WS_LEADING);
        tally(WS_LEADING, WS_NUMBER_EDITED, "LEADING", SPACE);
        move(WS_NUMBER_EDITED.part(plus(WS_LEADING, 1)), WS_NUMBER_TEXT);
    }

    void p_DATE_TO_ISO() {
        move("F", ED_FUNCTION);
        edit(BIVCEDIT);
    }

    void p_WRITE_MESSAGE() {
        move("M", ED_FUNCTION);
        edit(BIVCEDIT);
        move(ED_MSG_LINE, LOG_RECORD);
        dd_LOG_FILE.write("", false);
    }

    void p_CHECK_CLUSTER_OPEN() {
        if (!eq(WS_VSAM_STATUS, "00")) {
            display("BIVB04 ", WS_FILE_DETAIL);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_READ() {
        if (eq(WS_VSAM_STATUS, "00")) {
            move("Y", WS_RECORD_FLAG);
        } else if (eq(WS_VSAM_STATUS, "10")) {
            move("N", WS_RECORD_FLAG);
        } else {
            move("N", WS_RECORD_FLAG);
            p_VSAM_FAILED();
        }
    }

    void p_VSAM_FAILED() {
        display("BIVB04 ", WS_FILE_DETAIL);
        move(16, WS_RC);
        move("Y", WS_STOP_FLAG);
    }
}
