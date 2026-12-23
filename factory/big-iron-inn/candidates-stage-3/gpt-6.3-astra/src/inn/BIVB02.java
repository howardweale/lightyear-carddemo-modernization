package inn;

// Restartable night audit.
final class BIVB02 extends Batch {
    final Field PARM_RECORD = field(0, 80, "X", 0);
    final Field LOG_RECORD = field(80, 100, "X", 0);
    final Field REPORT_RECORD = field(180, 80, "X", 0);
    final Field BICTL_FILE_REC = field(260, 40, "X", 0);
    final Field CTL_FILE_KEY = field(260, 1, "D1", 0);
    final Field BIRSV_REC = field(300, 96, "X", 0);
    final Field RSV_NUMBER = field(300, 7, "D7", 0);
    final Field RSV_P3_KEY = field(307, 11, "X", 0);
    final Field RSV_TYPE = field(307, 3, "X", 0);
    final Field RSV_ARRIVAL = field(310, 8, "D8", 0);
    final Field RSV_P1_KEY = field(318, 21, "X", 0);
    final Field RSV_GUEST = field(318, 6, "D6", 0);
    final Field RSV_P2_KEY = field(324, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(324, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(332, 7, "D7", 0);
    final Field RSV_DEPART = field(339, 8, "D8", 0);
    final Field RSV_GUESTS = field(347, 1, "D1", 0);
    final Field RSV_STATUS = field(348, 1, "X", 0);
    final Field RSV_ROOM = field(349, 3, "D3", 0);
    final Field RSV_RATE = field(352, 4, "P7sv2", 0);
    final Field RSV_DISC = field(356, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(358, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(363, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(371, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(379, 3, "D3", 0);
    final Field RSV_INVOICED = field(382, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(383, 4, "P7", 0);
    final Field BIFOL_REC = field(396, 80, "X", 0);
    final Field FOL_KEY = field(396, 10, "X", 0);
    final Field FOL_RESNO = field(396, 7, "D7", 0);
    final Field FOL_SEQ = field(403, 3, "D3", 0);
    final Field FOL_DATE = field(406, 8, "D8", 0);
    final Field FOL_CODE = field(414, 4, "X", 0);
    final Field FOL_DESC = field(418, 30, "X", 0);
    final Field FOL_AMOUNT = field(448, 5, "P9sv2", 0);
    final Field FOL_TAX = field(453, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(458, 4, "P7", 0);
    final Field BIGST_REC = field(476, 208, "X", 0);
    final Field GST_NUMBER = field(476, 6, "D6", 0);
    final Field GST_LAST = field(482, 25, "X", 0);
    final Field GST_FIRST = field(507, 20, "X", 0);
    final Field GST_ADDR1 = field(527, 30, "X", 0);
    final Field GST_ADDR2 = field(557, 30, "X", 0);
    final Field GST_CITY = field(587, 20, "X", 0);
    final Field GST_POSTAL = field(607, 10, "X", 0);
    final Field GST_COUNTRY = field(617, 2, "X", 0);
    final Field GST_PHONE = field(619, 16, "X", 0);
    final Field GST_EMAIL = field(635, 40, "X", 0);
    final Field GST_LOYALTY = field(675, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(676, 4, "P7", 0);
    final Field BICHG_REC = field(684, 48, "X", 0);
    final Field CHG_CODE = field(684, 4, "X", 0);
    final Field CHG_DESC = field(688, 30, "X", 0);
    final Field CHG_KIND = field(718, 1, "X", 0);
    final Field CHG_TAXRATE = field(719, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(722, 4, "P7", 0);
    final Field WS_STATUS_CODES = field(732, 6, "X", 0);
    final Field WS_PARM_STATUS = field(732, 2, "X", 0);
    final Field WS_LOG_STATUS = field(734, 2, "X", 0);
    final Field WS_RPT_STATUS = field(736, 2, "X", 0);
    final Field WS_FLAGS = field(738, 8, "X", 0);
    final Field WS_STOP_FLAG = field(738, 1, "X", 0);
    final Field WS_RECORD_FLAG = field(739, 1, "X", 0);
    final Field WS_COMMIT_FLAG = field(740, 1, "X", 0);
    final Field WS_STOPAFTER_FLAG = field(741, 1, "X", 0);
    final Field WS_FINISHED_FLAG = field(742, 1, "X", 0);
    final Field WS_FAILED_FLAG = field(743, 1, "X", 0);
    final Field WS_OPENED_FLAG = field(744, 1, "X", 0);
    final Field WS_POSTED_FLAG = field(745, 1, "X", 0);
    final Field WS_RC = field(746, 2, "D2", 0);
    final Field WS_PRICER = field(748, 8, "X", 0);
    final Field WS_PARM_WORK = field(756, 296, "X", 0);
    final Field WS_PARM_TEXT = field(756, 80, "X", 0);
    final Field WS_PARM_INNER = field(836, 80, "X", 0);
    final Field WS_PARM_LEN = field(916, 3, "D3", 0);
    final Field WS_PARM_PTR = field(919, 3, "D3", 0);
    final Field WS_EQUALS = field(922, 3, "D3", 0);
    final Field WS_ITEM = field(925, 80, "X", 0);
    final Field WS_KEYWORD = field(1005, 20, "X", 0);
    final Field WS_KEY_VALUE = field(1025, 20, "X", 0);
    final Field WS_VALUE_LEN = field(1045, 3, "D3", 0);
    final Field WS_VALUE_DIGITS = field(1048, 3, "J", 0);
    final Field WS_VALUE_NUMBER = field(1048, 3, "D3", 0);
    final Field WS_VALUE_OK_FLAG = field(1051, 1, "X", 0);
    final Field WS_RUN = field(1052, 37, "X", 0);
    final Field WS_COMMIT_SIZE = field(1052, 3, "D3", 0);
    final Field WS_STOP_AFTER = field(1055, 3, "D3", 0);
    final Field WS_COMMITS = field(1058, 5, "D5", 0);
    final Field WS_OPEN_COUNT = field(1063, 3, "D3", 0);
    final Field WS_START_PHASE = field(1066, 1, "D1", 0);
    final Field WS_PHASE = field(1067, 1, "D1", 0);
    final Field WS_START_KEY = field(1068, 7, "D7", 0);
    final Field WS_LAST_KEY = field(1075, 7, "D7", 0);
    final Field WS_ROW_KEY = field(1082, 7, "D7", 0);
    final Field WS_DATES = field(1089, 36, "X", 0);
    final Field WS_BUS_DATE = field(1089, 8, "D8", 0);
    final Field WS_BUS_ISO = field(1097, 10, "X", 0);
    final Field WS_NEXT_DATE = field(1107, 8, "D8", 0);
    final Field WS_NEXT_ISO = field(1115, 10, "X", 0);
    final Field WS_CHARGES = field(1125, 36, "X", 0);
    final Field WS_NOSH_DESC = field(1125, 30, "X", 0);
    final Field WS_NOSH_TAXRATE = field(1155, 3, "P4sv2", 0);
    final Field WS_ROOM_TAXRATE = field(1158, 3, "P4sv2", 0);
    final Field WS_ROOM_NO = field(1161, 3, "D3", 0);
    final Field WS_FOL_SAVE = field(1164, 80, "X", 0);
    final Field WS_TOTALS = field(1244, 27, "X", 0);
    final Field WS_NOSHOW_COUNT = field(1244, 5, "D5", 0);
    final Field WS_NIGHT_COUNT = field(1249, 5, "D5", 0);
    final Field WS_OVERDUE_COUNT = field(1254, 5, "D5", 0);
    final Field WS_TOTAL_NET = field(1259, 6, "P11sv2", 0);
    final Field WS_TOTAL_TAX = field(1265, 6, "P11sv2", 0);
    final Field WS_EDIT_WORK = field(1271, 30, "X", 0);
    final Field WS_NUMBER_EDITED = field(1271, 7, "ZZZZZZ9", 0);
    final Field WS_LEADING = field(1278, 3, "D3", 0);
    final Field WS_NUMBER_TEXT = field(1281, 20, "X", 0);
    final Field WS_PAGING = field(1301, 9, "X", 0);
    final Field WS_PAGE_NO = field(1301, 3, "D3", 0);
    final Field WS_LINE_NO = field(1304, 3, "D3", 0);
    final Field WS_PAGE_LINES = field(1307, 3, "D3", 0);
    final Field RL_HEADING = field(1310, 80, "X", 0);
    final Field RL_H_DATE = field(1371, 10, "X", 0);
    final Field RL_H_PAGE = field(1387, 3, "ZZ9", 0);
    final Field RL_COLUMNS = field(1390, 80, "X", 0);
    final Field RL_DETAIL = field(1470, 80, "X", 0);
    final Field RL_D_ACTION = field(1470, 11, "X", 0);
    final Field RL_D_RESNO = field(1482, 7, "D7", 0);
    final Field RL_D_GUEST = field(1490, 26, "X", 0);
    final Field RL_D_ROOM = field(1517, 3, "X", 0);
    final Field RL_D_TAIL = field(1521, 29, "X", 0);
    final Field RL_D_CODE = field(1521, 4, "X", 0);
    final Field RL_D_AMOUNT = field(1528, 11, "-------9.99", 0);
    final Field RL_D_TAX = field(1539, 11, "-------9.99", 0);
    final Field RL_D_OVERDUE = field(1521, 29, "X", 0);
    final Field RL_D_LABEL = field(1521, 10, "X", 0);
    final Field RL_D_DEPART = field(1531, 10, "X", 0);
    final Field RL_TOTALS = field(1550, 78, "X", 0);
    final Field RL_T_NOSHOWS = field(1558, 4, "ZZZ9", 0);
    final Field RL_T_NIGHTS = field(1576, 4, "ZZZ9", 0);
    final Field RL_T_OVERDUE = field(1590, 4, "ZZZ9", 0);
    final Field RL_T_NET = field(1600, 11, "-------9.99", 0);
    final Field RL_T_TAX = field(1617, 11, "-------9.99", 0);
    final Field RL_NEW_DATE = field(1628, 28, "X", 0);
    final Field RL_N_DATE = field(1646, 10, "X", 0);
    final Field WS_FILE_DETAIL = field(1656, 48, "X", 0);
    final Field WS_VSAM_STATUS = field(1668, 2, "X", 0);
    final Field WS_VSAM_WHERE = field(1674, 30, "X", 0);
    final Field BICTL_REC = field(1704, 40, "X", 0);
    final Field CTL_KEY = field(1704, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(1705, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(1713, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(1720, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(1726, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(1727, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(1728, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(1735, 4, "P7", 0);
    final Field BIVCPRIC = field(1744, 50, "X", 0);
    final Field PR_INPUT = field(1744, 26, "X", 0);
    final Field PR_FUNCTION = field(1744, 1, "X", 0);
    final Field PR_RATE = field(1745, 4, "P7sv2", 0);
    final Field PR_DISC = field(1749, 2, "D2", 0);
    final Field PR_TAXRATE = field(1751, 3, "P4sv2", 0);
    final Field PR_FROM = field(1754, 8, "D8", 0);
    final Field PR_TO = field(1762, 8, "D8", 0);
    final Field PR_OUTPUT = field(1770, 24, "X", 0);
    final Field PR_NIGHTS = field(1770, 2, "D2", 0);
    final Field PR_AMOUNTS = field(1772, 20, "X", 0);
    final Field PR_NET = field(1772, 5, "P9sv2", 0);
    final Field PR_TAX = field(1777, 5, "P9sv2", 0);
    final Field PR_TOTAL = field(1782, 5, "P9sv2", 0);
    final Field PR_FIRST_NET = field(1787, 5, "P9sv2", 0);
    final Field PR_RC = field(1792, 2, "D2", 0);
    final Field BIVCEDIT = field(1794, 225, "X", 0);
    final Field ED_INPUT = field(1794, 88, "X", 0);
    final Field ED_FUNCTION = field(1794, 1, "X", 0);
    final Field ED_SIGN = field(1795, 1, "X", 0);
    final Field ED_MSG_ID = field(1796, 6, "X", 0);
    final Field ED_VALUES = field(1802, 80, "X", 0);
    final Field ED_VALUE = field(1802, 20, "X", 20);
    final Field ED_FIELDS = field(1882, 35, "X", 0);
    final Field ED_DATE_TEXT = field(1882, 10, "X", 0);
    final Field ED_DATE = field(1892, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(1900, 12, "X", 0);
    final Field ED_AMOUNT = field(1912, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(1917, 102, "X", 0);
    final Field ED_MSG_LINE = field(1917, 100, "X", 0);
    final Field ED_RC = field(2017, 2, "D2", 0);
    final Field RETURN_CODE = field(2019, 4, "D4", 0);
    final Field SORT_RETURN = field(2023, 4, "D4", 0);
    final DD dd_PARM_FILE = new DD("BIPARM", PARM_RECORD, WS_PARM_STATUS);
    final DD dd_LOG_FILE = new DD("JOBLOG", LOG_RECORD, WS_LOG_STATUS);
    final DD dd_REPORT_FILE = new DD("AUDRPT", REPORT_RECORD, WS_RPT_STATUS);
    final DD dd_BICTL_FILE = new DD("BICTL", BICTL_FILE_REC, WS_VSAM_STATUS);
    final DD dd_BIRSV_FILE = new DD("BIRSV", BIRSV_REC, WS_VSAM_STATUS);
    final DD dd_BIFOL_FILE = new DD("BIFOL", BIFOL_REC, WS_VSAM_STATUS);
    final DD dd_BIGST_FILE = new DD("BIGST", BIGST_REC, WS_VSAM_STATUS);
    final DD dd_BICHG_FILE = new DD("BICHG", BICHG_REC, WS_VSAM_STATUS);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVB02() {
        super(2027);
        zeros(CTL_FILE_KEY, 1);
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
        zeros(GST_NUMBER, 1);
        zeros(GST_CHANGE_COUNT, 1);
        zeros(CHG_TAXRATE, 1);
        zeros(CHG_CHANGE_COUNT, 1);
        zeros(WS_RC, 1);
        zeros(WS_PARM_LEN, 1);
        zeros(WS_PARM_PTR, 1);
        zeros(WS_EQUALS, 1);
        zeros(WS_VALUE_LEN, 1);
        zeros(WS_COMMIT_SIZE, 1);
        zeros(WS_STOP_AFTER, 1);
        zeros(WS_COMMITS, 1);
        zeros(WS_OPEN_COUNT, 1);
        zeros(WS_START_PHASE, 1);
        zeros(WS_PHASE, 1);
        zeros(WS_START_KEY, 1);
        zeros(WS_LAST_KEY, 1);
        zeros(WS_ROW_KEY, 1);
        zeros(WS_BUS_DATE, 1);
        zeros(WS_NEXT_DATE, 1);
        zeros(WS_NOSH_TAXRATE, 1);
        zeros(WS_ROOM_TAXRATE, 1);
        zeros(WS_ROOM_NO, 1);
        zeros(WS_NOSHOW_COUNT, 1);
        zeros(WS_NIGHT_COUNT, 1);
        zeros(WS_OVERDUE_COUNT, 1);
        zeros(WS_TOTAL_NET, 1);
        zeros(WS_TOTAL_TAX, 1);
        zeros(WS_NUMBER_EDITED, 1);
        zeros(WS_LEADING, 1);
        zeros(WS_PAGE_NO, 1);
        zeros(WS_LINE_NO, 1);
        zeros(WS_PAGE_LINES, 1);
        zeros(RL_H_PAGE, 1);
        zeros(RL_D_RESNO, 1);
        zeros(RL_D_AMOUNT, 1);
        zeros(RL_D_TAX, 1);
        zeros(RL_T_NOSHOWS, 1);
        zeros(RL_T_NIGHTS, 1);
        zeros(RL_T_OVERDUE, 1);
        zeros(RL_T_NET, 1);
        zeros(RL_T_TAX, 1);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
        zeros(PR_RATE, 1);
        zeros(PR_DISC, 1);
        zeros(PR_TAXRATE, 1);
        zeros(PR_FROM, 1);
        zeros(PR_TO, 1);
        zeros(PR_NIGHTS, 1);
        zeros(PR_NET, 1);
        zeros(PR_TAX, 1);
        zeros(PR_TOTAL, 1);
        zeros(PR_FIRST_NET, 1);
        zeros(PR_RC, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        zeros(RETURN_CODE, 1);
        zeros(SORT_RETURN, 1);
        saveDefaults();
        move("N", WS_STOP_FLAG);
        move("N", WS_COMMIT_FLAG);
        move("N", WS_STOPAFTER_FLAG);
        move("N", WS_FINISHED_FLAG);
        move("N", WS_FAILED_FLAG);
        move("N", WS_OPENED_FLAG);
        move("BIVR01", WS_PRICER);
        move(5, WS_COMMIT_SIZE);
        move(99, WS_LINE_NO);
        move(60, WS_PAGE_LINES);
        move("BJ02  BIG IRON INN  ", field(1310, 20, "X", 0));
        move("NIGHT AUDIT", field(1330, 27, "X", 0));
        move("Business date ", field(1357, 14, "X", 0));
        move("  Page", field(1381, 6, "X", 0));
        move("Action      Res no  ", field(1390, 20, "X", 0));
        move("Guest", field(1410, 26, "X", 0));
        move("Room Code        Amount", field(1436, 23, "X", 0));
        move("        Tax", field(1459, 11, "X", 0));
        move("No-shows", field(1550, 8, "X", 0));
        move("   Room nights", field(1562, 14, "X", 0));
        move("   Overdue", field(1580, 10, "X", 0));
        move("   Net", field(1594, 6, "X", 0));
        move("   Tax", field(1611, 6, "X", 0));
        move("New business date ", field(1628, 18, "X", 0));
        move("FILE STATUS ", field(1656, 12, "X", 0));
        move(" AT ", field(1670, 4, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        dd_LOG_FILE.open("OUTPUT");
        if (!eq(WS_LOG_STATUS, "00")) {
            display("BIVB02 CANNOT OPEN JOBLOG, STATUS ", WS_LOG_STATUS);
            move(12, RETURN_CODE);
            stop(RETURN_CODE);
        }
        p_CHECK_PARAMETER();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_OPEN_CLUSTERS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_READ_CONTROL();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_READ_CHARGE_CODES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            dd_REPORT_FILE.open("OUTPUT");
            if (!eq(WS_RPT_STATUS, "00")) {
                display("BIVB02 CANNOT OPEN AUDRPT, STATUS ", WS_RPT_STATUS);
                move(12, WS_RC);
                move("Y", WS_STOP_FLAG);
            }
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(SPACE, RL_DETAIL);
            p_START_OR_RESUME();
            if (!eq(WS_STOP_FLAG, "Y") && (cmp(WS_START_PHASE, 2) < 0)) {
                p_MARK_NO_SHOWS();
            }
            if (!eq(WS_STOP_FLAG, "Y") && (cmp(WS_START_PHASE, 3) < 0)) {
                if ((cmp(WS_START_PHASE, 2) < 0)) {
                    move(ZERO, WS_START_KEY);
                }
                p_POST_ROOM_NIGHTS();
            }
            if (!eq(WS_STOP_FLAG, "Y")) {
                p_ADVANCE_BUSINESS_DATE();
            }
            if (!eq(WS_FAILED_FLAG, "Y")) {
                p_PRINT_TOTALS();
            }
            dd_REPORT_FILE.close();
        }
        if (eq(WS_OPENED_FLAG, "Y")) {
            dd_BICTL_FILE.close();
            dd_BIRSV_FILE.close();
            dd_BIFOL_FILE.close();
            dd_BIGST_FILE.close();
            dd_BICHG_FILE.close();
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
        p_CHECK_COUNT_VALUE();
        if (!eq(WS_EQUALS, 1)) {
            move("N", WS_VALUE_OK_FLAG);
        }
        if (eq(WS_KEYWORD, "COMMIT")) {
            if (eq(WS_VALUE_OK_FLAG, "Y") && !eq(WS_COMMIT_FLAG, "Y")) {
                move(WS_VALUE_NUMBER, WS_COMMIT_SIZE);
                move("Y", WS_COMMIT_FLAG);
            } else {
                p_REJECT_PARAMETER_ITEM();
            }
        } else if (eq(WS_KEYWORD, "STOPAFTER")) {
            if (eq(WS_VALUE_OK_FLAG, "Y") && !eq(WS_STOPAFTER_FLAG, "Y")) {
                move(WS_VALUE_NUMBER, WS_STOP_AFTER);
                move("Y", WS_STOPAFTER_FLAG);
            } else {
                p_REJECT_PARAMETER_ITEM();
            }
        } else {
            p_REJECT_PARAMETER_ITEM();
        }
    }

    void p_CHECK_COUNT_VALUE() {
        move("N", WS_VALUE_OK_FLAG);
        move(ZERO, WS_VALUE_LEN);
        if (!eq(WS_KEY_VALUE, SPACE)) {
            move(length(rtrim(WS_KEY_VALUE)), WS_VALUE_LEN);
        }
        if ((cmp(WS_VALUE_LEN, 0) > 0) && (cmp(WS_VALUE_LEN, 4) < 0)) {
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

    void p_OPEN_CLUSTERS() {
        move("Y", WS_OPENED_FLAG);
        move("OPEN I-O BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.open("I-O");
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN I-O BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.open("I-O");
            p_CHECK_CLUSTER_OPEN();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN I-O BIFOL", WS_VSAM_WHERE);
            dd_BIFOL_FILE.open("I-O");
            p_CHECK_CLUSTER_OPEN();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN INPUT BIGST", WS_VSAM_WHERE);
            dd_BIGST_FILE.open("INPUT");
            p_CHECK_CLUSTER_OPEN();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN INPUT BICHG", WS_VSAM_WHERE);
            dd_BICHG_FILE.open("INPUT");
            p_CHECK_CLUSTER_OPEN();
        }
    }

    void p_READ_CONTROL() {
        move(1, CTL_FILE_KEY);
        move("READ BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.read(false, BICTL_REC);
        if (eq(WS_VSAM_STATUS, "00")) {
            if (eq(CTL_BUS_DATE, ZERO)) {
                p_STORE_NOT_READY();
            } else {
                move(CTL_BUS_DATE, WS_BUS_DATE);
                move(WS_BUS_DATE, ED_DATE);
                move("F", ED_FUNCTION);
                edit(BIVCEDIT);
                move(ED_DATE_TEXT, WS_BUS_ISO);
            }
        } else if (eq(WS_VSAM_STATUS, "23")) {
            p_STORE_NOT_READY();
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_READ_CHARGE_CODES() {
        move("NOSH", CHG_CODE);
        p_READ_CHARGE_CODE();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(CHG_DESC, WS_NOSH_DESC);
            move(CHG_TAXRATE, WS_NOSH_TAXRATE);
            move("ROOM", CHG_CODE);
            p_READ_CHARGE_CODE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(CHG_TAXRATE, WS_ROOM_TAXRATE);
        }
    }

    void p_READ_CHARGE_CODE() {
        move(SPACE, WS_VSAM_WHERE);
        appendTo(WS_VSAM_WHERE, null, "READ BICHG ", CHG_CODE);
        dd_BICHG_FILE.read(false, null);
        if (eq(WS_VSAM_STATUS, "00")) {
            // CONTINUE
        } else if (eq(WS_VSAM_STATUS, "23")) {
            p_STORE_NOT_READY();
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_STORE_NOT_READY() {
        display("BIVB02 THE STORE LACKS ", WS_VSAM_WHERE);
        move(12, WS_RC);
        move("Y", WS_STOP_FLAG);
    }

    void p_START_OR_RESUME() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            move(CTL_AUDIT_PHASE, WS_START_PHASE);
            if (eq(WS_START_PHASE, ZERO)) {
                move(1, WS_START_PHASE);
            }
            move(CTL_AUDIT_LASTKEY, WS_START_KEY, WS_LAST_KEY);
            move(WS_START_PHASE, WS_PHASE);
            move("BI905I", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_START_PHASE, ED_VALUE.at(1));
            move(CTL_AUDIT_LASTKEY, ED_VALUE.at(2));
            p_WRITE_MESSAGE();
        } else {
            move(1, WS_START_PHASE, WS_PHASE);
            move(ZERO, WS_START_KEY, WS_LAST_KEY);
            move("R", CTL_AUDIT_STATE);
            p_SAVE_CONTROL();
            if (!eq(WS_STOP_FLAG, "Y")) {
                move("BI904I", ED_MSG_ID);
                move(SPACE, ED_VALUES);
                move(WS_BUS_ISO, ED_VALUE.at(1));
                p_WRITE_MESSAGE();
            }
        }
    }

    void p_MARK_NO_SHOWS() {
        move(1, WS_PHASE);
        p_POSITION_RESERVATIONS();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            if (eq(RSV_STATUS, "B") && !(cmp(RSV_ARRIVAL, WS_BUS_DATE) > 0)) {
                p_MARK_ONE_NO_SHOW();
            }
            p_READ_NEXT_RESERVATION();
        }
        if (!eq(WS_STOP_FLAG, "Y") && (cmp(WS_OPEN_COUNT, ZERO) > 0)) {
            p_END_INTERVAL();
        }
    }

    void p_MARK_ONE_NO_SHOW() {
        move("N", WS_POSTED_FLAG);
        move(RSV_NUMBER, WS_ROW_KEY);
        p_READ_GUEST_NAME();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(RSV_ARRIVAL, PR_FROM);
            move(WS_NOSH_TAXRATE, PR_TAXRATE);
            p_PRICE_NIGHT();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(WS_BUS_DATE, FOL_DATE);
            move("NOSH", FOL_CODE);
            move(WS_NOSH_DESC, FOL_DESC);
            p_WRITE_FOLIO_LINE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", RSV_STATUS);
            p_REWRITE_RESERVATION();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(plus(WS_NOSHOW_COUNT, 1), WS_NOSHOW_COUNT);
            move("No-show", RL_D_ACTION);
            move(SPACE, RL_D_ROOM);
            move("NOSH", RL_D_CODE);
            p_PRINT_POSTED_LINE();
            p_COUNT_PROCESSED();
        }
    }

    void p_POST_ROOM_NIGHTS() {
        move(2, WS_PHASE);
        p_POSITION_RESERVATIONS();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            if (eq(RSV_STATUS, "I")) {
                p_CHECK_ONE_STAY();
            }
            p_READ_NEXT_RESERVATION();
        }
        if (!eq(WS_STOP_FLAG, "Y") && (cmp(WS_OPEN_COUNT, ZERO) > 0)) {
            p_END_INTERVAL();
        }
    }

    void p_CHECK_ONE_STAY() {
        move(RSV_ROOM, WS_ROOM_NO);
        if (!(cmp(RSV_DEPART, WS_BUS_DATE) > 0)) {
            p_LIST_OVERDUE();
        } else {
            if ((cmp(RSV_POSTED_THRU, WS_BUS_DATE) < 0)) {
                p_POST_NIGHT();
            }
        }
    }

    void p_LIST_OVERDUE() {
        p_READ_GUEST_NAME();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(plus(WS_OVERDUE_COUNT, 1), WS_OVERDUE_COUNT);
            move("Overdue", RL_D_ACTION);
            move(RSV_NUMBER, RL_D_RESNO);
            move(WS_ROOM_NO, RL_D_ROOM);
            move(SPACE, RL_D_OVERDUE);
            move("Departure", RL_D_LABEL);
            move(RSV_DEPART, ED_DATE);
            move("F", ED_FUNCTION);
            edit(BIVCEDIT);
            move(ED_DATE_TEXT, RL_D_DEPART);
            p_PRINT_DETAIL();
        }
    }

    void p_POST_NIGHT() {
        move(RSV_NUMBER, WS_ROW_KEY);
        p_READ_GUEST_NAME();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(WS_BUS_DATE, PR_FROM);
            move(WS_ROOM_TAXRATE, PR_TAXRATE);
            p_PRICE_NIGHT();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(WS_BUS_DATE, FOL_DATE);
            move("ROOM", FOL_CODE);
            move(SPACE, FOL_DESC);
            appendTo(FOL_DESC, null, "Room ", WS_ROOM_NO, " night ", WS_BUS_ISO);
            p_WRITE_FOLIO_LINE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(WS_BUS_DATE, RSV_POSTED_THRU);
            p_REWRITE_RESERVATION();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(plus(WS_NIGHT_COUNT, 1), WS_NIGHT_COUNT);
            move("Room night", RL_D_ACTION);
            move(WS_ROOM_NO, RL_D_ROOM);
            move("ROOM", RL_D_CODE);
            p_PRINT_POSTED_LINE();
            p_COUNT_PROCESSED();
        }
    }

    void p_ADVANCE_BUSINESS_DATE() {
        move(date(plus(day(WS_BUS_DATE), 1)), WS_NEXT_DATE);
        move(WS_NEXT_DATE, ED_DATE);
        move("F", ED_FUNCTION);
        edit(BIVCEDIT);
        move(ED_DATE_TEXT, WS_NEXT_ISO);
        move(WS_NEXT_DATE, CTL_BUS_DATE);
        move(SPACE, CTL_AUDIT_STATE);
        move(ZERO, WS_PHASE, WS_LAST_KEY);
        p_SAVE_CONTROL();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("Y", WS_FINISHED_FLAG);
            move("BI907I", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_NEXT_ISO, ED_VALUE.at(1));
            p_WRITE_MESSAGE();
        }
    }

    void p_POSITION_RESERVATIONS() {
        move("N", WS_RECORD_FLAG);
        move(WS_START_KEY, RSV_NUMBER);
        move("START BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.start("", ">", RSV_NUMBER);
        if (eq(WS_VSAM_STATUS, "00")) {
            p_READ_NEXT_RESERVATION();
        } else if (eq(WS_VSAM_STATUS, "23")) {
            // CONTINUE
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_READ_NEXT_RESERVATION() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.read(true, null);
            if (eq(WS_VSAM_STATUS, "00")) {
                move("Y", WS_RECORD_FLAG);
            } else if (eq(WS_VSAM_STATUS, "10")) {
                // CONTINUE
            } else {
                p_VSAM_FAILED();
            }
        }
    }

    void p_REWRITE_RESERVATION() {
        move(plus(RSV_NEXT_SEQ, 1), RSV_NEXT_SEQ);
        if (eq(RSV_CHANGE_COUNT, 9999999)) {
            move(ZERO, RSV_CHANGE_COUNT);
        } else {
            move(plus(RSV_CHANGE_COUNT, 1), RSV_CHANGE_COUNT);
        }
        move("REWRITE BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.write("", true);
        if (!eq(WS_VSAM_STATUS, "00")) {
            p_VSAM_FAILED();
        }
    }

    void p_WRITE_FOLIO_LINE() {
        move(RSV_NUMBER, FOL_RESNO);
        move(RSV_NEXT_SEQ, FOL_SEQ);
        move(PR_NET, FOL_AMOUNT);
        move(PR_TAX, FOL_TAX);
        move(ZERO, FOL_CHANGE_COUNT);
        move(BIFOL_REC, WS_FOL_SAVE);
        move("WRITE BIFOL", WS_VSAM_WHERE);
        dd_BIFOL_FILE.write("", false);
        if (eq(WS_VSAM_STATUS, "00")) {
            // CONTINUE
        } else if (eq(WS_VSAM_STATUS, "22")) {
            p_CHECK_REPEATED_LINE();
        } else {
            p_VSAM_FAILED();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(plus(WS_TOTAL_NET, PR_NET), WS_TOTAL_NET);
            move(plus(WS_TOTAL_TAX, PR_TAX), WS_TOTAL_TAX);
        }
    }

    void p_CHECK_REPEATED_LINE() {
        move(WS_FOL_SAVE, BIFOL_REC);
        move("READ BIFOL REPEAT", WS_VSAM_WHERE);
        dd_BIFOL_FILE.read(false, null);
        if (!eq(WS_VSAM_STATUS, "00")) {
            p_VSAM_FAILED();
        } else {
            if (!eq(BIFOL_REC.part(1, 22), WS_FOL_SAVE.part(1, 22))) {
                move("22", WS_VSAM_STATUS);
                move("WRITE BIFOL OTHER LINE", WS_VSAM_WHERE);
                p_VSAM_FAILED();
            }
        }
    }

    void p_COUNT_PROCESSED() {
        move(plus(WS_OPEN_COUNT, 1), WS_OPEN_COUNT);
        move(WS_ROW_KEY, WS_LAST_KEY);
        if (!(cmp(WS_OPEN_COUNT, WS_COMMIT_SIZE) < 0)) {
            p_END_INTERVAL();
        }
    }

    void p_END_INTERVAL() {
        p_SAVE_CONTROL();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(ZERO, WS_OPEN_COUNT);
            move(plus(WS_COMMITS, 1), WS_COMMITS);
            if ((cmp(WS_STOP_AFTER, ZERO) > 0) && !(cmp(WS_COMMITS, WS_STOP_AFTER) < 0)) {
                move("BI908S", ED_MSG_ID);
                move(SPACE, ED_VALUES);
                move(WS_COMMITS, WS_NUMBER_EDITED);
                p_EDIT_NUMBER();
                move(WS_NUMBER_TEXT, ED_VALUE.at(1));
                p_WRITE_MESSAGE();
                move(16, WS_RC);
                move("Y", WS_STOP_FLAG);
            }
        }
    }

    void p_SAVE_CONTROL() {
        move(WS_PHASE, CTL_AUDIT_PHASE);
        move(WS_LAST_KEY, CTL_AUDIT_LASTKEY);
        if (eq(CTL_CHANGE_COUNT, 9999999)) {
            move(ZERO, CTL_CHANGE_COUNT);
        } else {
            move(plus(CTL_CHANGE_COUNT, 1), CTL_CHANGE_COUNT);
        }
        move("REWRITE BICTL", WS_VSAM_WHERE);
        move(BICTL_REC, BICTL_FILE_REC);
        dd_BICTL_FILE.write("", true);
        if (!eq(WS_VSAM_STATUS, "00")) {
            p_VSAM_FAILED();
        }
    }

    void p_PRICE_NIGHT() {
        move("N", PR_FUNCTION);
        move(RSV_RATE, PR_RATE);
        move(RSV_DISC, PR_DISC);
        move(ZERO, PR_TO);
        price(BIVCPRIC);
        if (!eq(PR_RC, 0)) {
            display("BIVB02 R01 REJECTED RESERVATION ", RSV_NUMBER);
            move(16, WS_RC);
            move("Y", WS_FAILED_FLAG);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_PRINT_POSTED_LINE() {
        move(WS_ROW_KEY, RL_D_RESNO);
        move(PR_NET, RL_D_AMOUNT);
        move(PR_TAX, RL_D_TAX);
        p_PRINT_DETAIL();
    }

    void p_READ_GUEST_NAME() {
        move(RSV_GUEST, GST_NUMBER);
        move("READ BIGST", WS_VSAM_WHERE);
        dd_BIGST_FILE.read(false, null);
        move(SPACE, RL_D_GUEST);
        if (eq(WS_VSAM_STATUS, "00")) {
            appendTo(RL_D_GUEST, null, rtrim(GST_LAST), ", ", rtrim(GST_FIRST));
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_PRINT_DETAIL() {
        if (!(cmp(WS_LINE_NO, WS_PAGE_LINES) < 0)) {
            p_PRINT_HEADINGS();
        }
        move(RL_DETAIL, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(plus(WS_LINE_NO, 1), WS_LINE_NO);
        move(SPACE, RL_DETAIL);
    }

    void p_PRINT_HEADINGS() {
        move(plus(WS_PAGE_NO, 1), WS_PAGE_NO);
        move(WS_PAGE_NO, RL_H_PAGE);
        move(WS_BUS_ISO, RL_H_DATE);
        move(RL_HEADING, REPORT_RECORD);
        dd_REPORT_FILE.write("1", false);
        move(SPACE, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(RL_COLUMNS, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(3, WS_LINE_NO);
    }

    void p_PRINT_TOTALS() {
        if ((cmp(WS_LINE_NO, minus(WS_PAGE_LINES, 3)) > 0)) {
            p_PRINT_HEADINGS();
        }
        move(WS_NOSHOW_COUNT, RL_T_NOSHOWS);
        move(WS_NIGHT_COUNT, RL_T_NIGHTS);
        move(WS_OVERDUE_COUNT, RL_T_OVERDUE);
        move(WS_TOTAL_NET, RL_T_NET);
        move(WS_TOTAL_TAX, RL_T_TAX);
        move(SPACE, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(RL_TOTALS, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(plus(WS_LINE_NO, 2), WS_LINE_NO);
        if (eq(WS_FINISHED_FLAG, "Y")) {
            move(WS_NEXT_ISO, RL_N_DATE);
            move(RL_NEW_DATE, REPORT_RECORD);
            dd_REPORT_FILE.write(" ", false);
            move(plus(WS_LINE_NO, 1), WS_LINE_NO);
        }
    }

    void p_EDIT_NUMBER() {
        move(ZERO, WS_LEADING);
        tally(WS_LEADING, WS_NUMBER_EDITED, "LEADING", SPACE);
        move(WS_NUMBER_EDITED.part(plus(WS_LEADING, 1)), WS_NUMBER_TEXT);
    }

    void p_WRITE_MESSAGE() {
        move("M", ED_FUNCTION);
        edit(BIVCEDIT);
        move(ED_MSG_LINE, LOG_RECORD);
        dd_LOG_FILE.write("", false);
    }

    void p_CHECK_CLUSTER_OPEN() {
        if (!eq(WS_VSAM_STATUS, "00")) {
            display("BIVB02 ", WS_FILE_DETAIL);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_VSAM_FAILED() {
        display("BIVB02 ", WS_FILE_DETAIL);
        move(16, WS_RC);
        move("Y", WS_FAILED_FLAG);
        move("Y", WS_STOP_FLAG);
    }
}
