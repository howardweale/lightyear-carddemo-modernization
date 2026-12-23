package inn;

// Arrival sort, occupancy counts and report breaks.
final class BIVB03 extends Batch {
    final Field PARM_RECORD = field(0, 80, "X", 0);
    final Field LOG_RECORD = field(80, 100, "X", 0);
    final Field REPORT_RECORD = field(180, 80, "X", 0);
    final Field BICTL_REC = field(260, 40, "X", 0);
    final Field CTL_KEY = field(260, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(261, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(269, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(276, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(282, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(283, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(284, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(291, 4, "P7", 0);
    final Field BIRTY_REC = field(300, 48, "X", 0);
    final Field RTY_CODE = field(300, 3, "X", 0);
    final Field RTY_DESC = field(303, 30, "X", 0);
    final Field RTY_BEDS = field(333, 1, "D1", 0);
    final Field RTY_MAXOCC = field(334, 1, "D1", 0);
    final Field RTY_RATE = field(335, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(339, 4, "P7", 0);
    final Field BIROM_REC = field(348, 24, "X", 0);
    final Field ROM_NUMBER = field(348, 3, "D3", 0);
    final Field ROM_P1_KEY = field(351, 6, "X", 0);
    final Field ROM_TYPE = field(351, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(354, 3, "D3", 0);
    final Field ROM_FLOOR = field(357, 1, "D1", 0);
    final Field ROM_STATUS = field(358, 1, "X", 0);
    final Field ROM_HKEEP = field(359, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(360, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(367, 4, "P7", 0);
    final Field BIGST_REC = field(372, 208, "X", 0);
    final Field GST_NUMBER = field(372, 6, "D6", 0);
    final Field GST_LAST = field(378, 25, "X", 0);
    final Field GST_FIRST = field(403, 20, "X", 0);
    final Field GST_ADDR1 = field(423, 30, "X", 0);
    final Field GST_ADDR2 = field(453, 30, "X", 0);
    final Field GST_CITY = field(483, 20, "X", 0);
    final Field GST_POSTAL = field(503, 10, "X", 0);
    final Field GST_COUNTRY = field(513, 2, "X", 0);
    final Field GST_PHONE = field(515, 16, "X", 0);
    final Field GST_EMAIL = field(531, 40, "X", 0);
    final Field GST_LOYALTY = field(571, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(572, 4, "P7", 0);
    final Field BIRSV_REC = field(580, 96, "X", 0);
    final Field RSV_NUMBER = field(580, 7, "D7", 0);
    final Field RSV_P3_KEY = field(587, 11, "X", 0);
    final Field RSV_TYPE = field(587, 3, "X", 0);
    final Field RSV_ARRIVAL = field(590, 8, "D8", 0);
    final Field RSV_P1_KEY = field(598, 21, "X", 0);
    final Field RSV_GUEST = field(598, 6, "D6", 0);
    final Field RSV_P2_KEY = field(604, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(604, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(612, 7, "D7", 0);
    final Field RSV_DEPART = field(619, 8, "D8", 0);
    final Field RSV_GUESTS = field(627, 1, "D1", 0);
    final Field RSV_STATUS = field(628, 1, "X", 0);
    final Field RSV_ROOM = field(629, 3, "D3", 0);
    final Field RSV_RATE = field(632, 4, "P7sv2", 0);
    final Field RSV_DISC = field(636, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(638, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(643, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(651, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(659, 3, "D3", 0);
    final Field RSV_INVOICED = field(662, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(663, 4, "P7", 0);
    final Field SORT_RECORD = field(676, 53, "X", 0);
    final Field SR_ARRIVAL = field(676, 8, "D8", 0);
    final Field SR_TYPE = field(684, 3, "X", 0);
    final Field SR_RESNO = field(687, 7, "D7", 0);
    final Field SR_GUEST = field(694, 30, "X", 0);
    final Field SR_NIGHTS = field(724, 3, "D3", 0);
    final Field SR_GUESTS = field(727, 1, "D1", 0);
    final Field SR_STATUS = field(728, 1, "X", 0);
    final Field WS_STATUS_CODES = field(729, 6, "X", 0);
    final Field WS_PARM_STATUS = field(729, 2, "X", 0);
    final Field WS_LOG_STATUS = field(731, 2, "X", 0);
    final Field WS_RPT_STATUS = field(733, 2, "X", 0);
    final Field WS_FLAGS = field(735, 8, "X", 0);
    final Field WS_STOP_FLAG = field(735, 1, "X", 0);
    final Field WS_RECORD_FLAG = field(736, 1, "X", 0);
    final Field WS_SORT_END_FLAG = field(737, 1, "X", 0);
    final Field WS_FROM_FLAG = field(738, 1, "X", 0);
    final Field WS_TO_FLAG = field(739, 1, "X", 0);
    final Field WS_CONT_FLAG = field(740, 1, "X", 0);
    final Field WS_OPEN_FLAG = field(741, 1, "X", 0);
    final Field WS_TYPE_FLAG = field(742, 1, "X", 0);
    final Field WS_RC = field(743, 2, "D2", 0);
    final Field WS_PARM_WORK = field(745, 301, "X", 0);
    final Field WS_PARM_TEXT = field(745, 80, "X", 0);
    final Field WS_PARM_INNER = field(825, 80, "X", 0);
    final Field WS_PARM_LEN = field(905, 3, "D3", 0);
    final Field WS_PARM_PTR = field(908, 3, "D3", 0);
    final Field WS_EQUALS = field(911, 3, "D3", 0);
    final Field WS_ITEM = field(914, 80, "X", 0);
    final Field WS_KEYWORD = field(994, 20, "X", 0);
    final Field WS_KEY_VALUE = field(1014, 20, "X", 0);
    final Field WS_VALUE_LEN = field(1034, 3, "D3", 0);
    final Field WS_VALUE_DATE = field(1037, 8, "D8", 0);
    final Field WS_VALUE_OK_FLAG = field(1045, 1, "X", 0);
    final Field WS_DATES = field(1046, 94, "X", 0);
    final Field WS_BUS_DATE = field(1046, 8, "D8", 0);
    final Field WS_BUS_ISO = field(1054, 10, "X", 0);
    final Field WS_FROM_DATE = field(1064, 8, "D8", 0);
    final Field WS_FROM_ISO = field(1072, 10, "X", 0);
    final Field WS_TO_DATE = field(1082, 8, "D8", 0);
    final Field WS_TO_ISO = field(1090, 10, "X", 0);
    final Field WS_NIGHT_DATE = field(1100, 8, "D8", 0);
    final Field WS_NIGHT_ISO = field(1108, 10, "X", 0);
    final Field WS_DATE_WORK = field(1118, 8, "D8", 0);
    final Field WS_DAY = field(1126, 7, "D7", 0);
    final Field WS_LAST_DAY = field(1133, 7, "D7", 0);
    final Field WS_LONGEST_STAY = field(1140, 2, "D2", 0);
    final Field WS_OCCUPIED = field(1142, 5, "D5", 0);
    final Field WS_TYPE_TABLE = field(1147, 806, "X", 0);
    final Field WS_TYPE_COUNT = field(1147, 3, "D3", 0);
    final Field WS_TYPE_MAX = field(1150, 3, "D3", 0);
    final Field WS_TYPE_ENTRY = field(1153, 8, "X", 8);
    final Field WS_TT_CODE = field(1153, 3, "X", 8);
    final Field WS_TT_CAPACITY = field(1156, 5, "D5", 8);
    final Field WS_TOTALS = field(1953, 60, "X", 0);
    final Field WS_TOTAL_SET = field(1953, 20, "X", 20);
    final Field WS_T_ARRIVALS = field(1953, 5, "D5", 20);
    final Field WS_T_GUESTS = field(1958, 5, "D5", 20);
    final Field WS_T_OCCUPIED = field(1963, 5, "D5", 20);
    final Field WS_T_CAPACITY = field(1968, 5, "D5", 20);
    final Field WS_TOTAL_INDEXES = field(2013, 4, "X", 0);
    final Field WS_TYPE_SET = field(2013, 1, "D1", 0);
    final Field WS_DATE_SET = field(2014, 1, "D1", 0);
    final Field WS_PERIOD_SET = field(2015, 1, "D1", 0);
    final Field WS_SET = field(2016, 1, "D1", 0);
    final Field WS_PERCENT = field(2017, 4, "D4v1", 0);
    final Field WS_PAGING = field(2021, 9, "X", 0);
    final Field WS_PAGE_NO = field(2021, 3, "D3", 0);
    final Field WS_LINE_NO = field(2024, 3, "D3", 0);
    final Field WS_PAGE_LINES = field(2027, 3, "D3", 0);
    final Field WS_PRINT_LINE = field(2030, 80, "X", 0);
    final Field RL_HEADING = field(2110, 80, "X", 0);
    final Field RL_H_DATE = field(2171, 10, "X", 0);
    final Field RL_H_PAGE = field(2187, 3, "ZZ9", 0);
    final Field RL_PERIOD = field(2190, 80, "X", 0);
    final Field RL_P_FROM = field(2197, 10, "X", 0);
    final Field RL_P_TO = field(2211, 10, "X", 0);
    final Field RL_DATE_LINE = field(2270, 80, "X", 0);
    final Field RL_DL_DATE = field(2275, 10, "X", 0);
    final Field RL_DL_CONT = field(2286, 11, "X", 0);
    final Field RL_COLUMNS = field(2350, 80, "X", 0);
    final Field RL_DETAIL = field(2430, 80, "X", 0);
    final Field RL_D_TYPE = field(2430, 3, "X", 0);
    final Field RL_D_RESNO = field(2435, 7, "D7", 0);
    final Field RL_D_GUEST = field(2443, 30, "X", 0);
    final Field RL_D_NIGHTS = field(2473, 7, "ZZZZZZ9", 0);
    final Field RL_D_GUESTS = field(2480, 7, "ZZZZZZ9", 0);
    final Field RL_D_STATUS = field(2488, 11, "X", 0);
    final Field RL_TOTAL = field(2510, 80, "X", 0);
    final Field RL_T_LABEL = field(2515, 13, "X", 0);
    final Field RL_T_ARRIVALS = field(2536, 4, "ZZZ9", 0);
    final Field RL_T_GUESTS = field(2547, 4, "ZZZ9", 0);
    final Field RL_T_OCCUPIED = field(2560, 4, "ZZZ9", 0);
    final Field RL_T_CAPACITY = field(2567, 4, "ZZZ9", 0);
    final Field RL_T_PERCENT = field(2582, 5, "ZZ9.9", 0);
    final Field WS_FILE_DETAIL = field(2590, 48, "X", 0);
    final Field WS_VSAM_STATUS = field(2602, 2, "X", 0);
    final Field WS_VSAM_WHERE = field(2608, 30, "X", 0);
    final Field BIVCEDIT = field(2638, 225, "X", 0);
    final Field ED_INPUT = field(2638, 88, "X", 0);
    final Field ED_FUNCTION = field(2638, 1, "X", 0);
    final Field ED_SIGN = field(2639, 1, "X", 0);
    final Field ED_MSG_ID = field(2640, 6, "X", 0);
    final Field ED_VALUES = field(2646, 80, "X", 0);
    final Field ED_VALUE = field(2646, 20, "X", 20);
    final Field ED_FIELDS = field(2726, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2726, 10, "X", 0);
    final Field ED_DATE = field(2736, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2744, 12, "X", 0);
    final Field ED_AMOUNT = field(2756, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2761, 102, "X", 0);
    final Field ED_MSG_LINE = field(2761, 100, "X", 0);
    final Field ED_RC = field(2861, 2, "D2", 0);
    final Field RETURN_CODE = field(2863, 4, "D4", 0);
    final Field SORT_RETURN = field(2867, 4, "D4", 0);
    final Field WS_TX = field(2871, 6, "D6", 0);
    final DD dd_PARM_FILE = new DD("BIPARM", PARM_RECORD, WS_PARM_STATUS);
    final DD dd_LOG_FILE = new DD("JOBLOG", LOG_RECORD, WS_LOG_STATUS);
    final DD dd_REPORT_FILE = new DD("ARRRPT", REPORT_RECORD, WS_RPT_STATUS);
    final DD dd_BICTL_FILE = new DD("BICTL", BICTL_REC, WS_VSAM_STATUS);
    final DD dd_BIRTY_FILE = new DD("BIRTY", BIRTY_REC, WS_VSAM_STATUS);
    final DD dd_BIROM_FILE = new DD("BIROM", BIROM_REC, WS_VSAM_STATUS);
    final DD dd_BIGST_FILE = new DD("BIGST", BIGST_REC, WS_VSAM_STATUS);
    final DD dd_BIRSV_FILE = new DD("BIRSV", BIRSV_REC, WS_VSAM_STATUS);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVB03() {
        super(2877);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
        zeros(RTY_BEDS, 1);
        zeros(RTY_MAXOCC, 1);
        zeros(RTY_RATE, 1);
        zeros(RTY_CHANGE_COUNT, 1);
        zeros(ROM_NUMBER, 1);
        zeros(ROM_P1_NUMBER, 1);
        zeros(ROM_FLOOR, 1);
        zeros(ROM_OCCUPIED_BY, 1);
        zeros(ROM_CHANGE_COUNT, 1);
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
        zeros(SR_ARRIVAL, 1);
        zeros(SR_RESNO, 1);
        zeros(SR_NIGHTS, 1);
        zeros(SR_GUESTS, 1);
        zeros(WS_RC, 1);
        zeros(WS_PARM_LEN, 1);
        zeros(WS_PARM_PTR, 1);
        zeros(WS_EQUALS, 1);
        zeros(WS_VALUE_LEN, 1);
        zeros(WS_VALUE_DATE, 1);
        zeros(WS_BUS_DATE, 1);
        zeros(WS_FROM_DATE, 1);
        zeros(WS_TO_DATE, 1);
        zeros(WS_NIGHT_DATE, 1);
        zeros(WS_DATE_WORK, 1);
        zeros(WS_DAY, 1);
        zeros(WS_LAST_DAY, 1);
        zeros(WS_LONGEST_STAY, 1);
        zeros(WS_OCCUPIED, 1);
        zeros(WS_TYPE_COUNT, 1);
        zeros(WS_TYPE_MAX, 1);
        zeros(WS_TT_CAPACITY, 100);
        zeros(WS_T_ARRIVALS, 3);
        zeros(WS_T_GUESTS, 3);
        zeros(WS_T_OCCUPIED, 3);
        zeros(WS_T_CAPACITY, 3);
        zeros(WS_TYPE_SET, 1);
        zeros(WS_DATE_SET, 1);
        zeros(WS_PERIOD_SET, 1);
        zeros(WS_SET, 1);
        zeros(WS_PERCENT, 1);
        zeros(WS_PAGE_NO, 1);
        zeros(WS_LINE_NO, 1);
        zeros(WS_PAGE_LINES, 1);
        zeros(RL_H_PAGE, 1);
        zeros(RL_D_RESNO, 1);
        zeros(RL_D_NIGHTS, 1);
        zeros(RL_D_GUESTS, 1);
        zeros(RL_T_ARRIVALS, 1);
        zeros(RL_T_GUESTS, 1);
        zeros(RL_T_OCCUPIED, 1);
        zeros(RL_T_CAPACITY, 1);
        zeros(RL_T_PERCENT, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        zeros(RETURN_CODE, 1);
        zeros(SORT_RETURN, 1);
        saveDefaults();
        move("N", WS_STOP_FLAG);
        move("N", WS_SORT_END_FLAG);
        move("N", WS_FROM_FLAG);
        move("N", WS_TO_FLAG);
        move("N", WS_CONT_FLAG);
        move("N", WS_OPEN_FLAG);
        move(14, WS_LONGEST_STAY);
        move(100, WS_TYPE_MAX);
        move(1, WS_TYPE_SET);
        move(2, WS_DATE_SET);
        move(3, WS_PERIOD_SET);
        move(60, WS_PAGE_LINES);
        move("BJ03  BIG IRON INN  ", field(2110, 20, "X", 0));
        move("ARRIVALS AND OCCUPANCY", field(2130, 27, "X", 0));
        move("Business date ", field(2157, 14, "X", 0));
        move("  Page", field(2181, 6, "X", 0));
        move("Period ", field(2190, 7, "X", 0));
        move(" to ", field(2207, 4, "X", 0));
        move("Date ", field(2270, 5, "X", 0));
        move("Type Res no  Guest", field(2350, 44, "X", 0));
        move("Nights Guests Status", field(2394, 36, "X", 0));
        move("Arrivals", field(2528, 8, "X", 0));
        move(" Guests", field(2540, 7, "X", 0));
        move(" Occupied", field(2551, 9, "X", 0));
        move(" of", field(2564, 3, "X", 0));
        move(" Occupancy ", field(2571, 11, "X", 0));
        move("%", field(2587, 3, "X", 0));
        move("FILE STATUS ", field(2590, 12, "X", 0));
        move(" AT ", field(2604, 4, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        dd_LOG_FILE.open("OUTPUT");
        if (!eq(WS_LOG_STATUS, "00")) {
            display("BIVB03 CANNOT OPEN JOBLOG, STATUS ", WS_LOG_STATUS);
            move(12, RETURN_CODE);
            stop(RETURN_CODE);
        }
        p_CHECK_PARAMETER();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_READ_CONTROL();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_PERIOD();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_ROOM_TYPES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_COUNT_CAPACITY();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_OPEN_READ_CLUSTERS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            dd_REPORT_FILE.open("OUTPUT");
            if (!eq(WS_RPT_STATUS, "00")) {
                display("BIVB03 CANNOT OPEN ARRRPT, STATUS ", WS_RPT_STATUS);
                move(12, WS_RC);
                move("Y", WS_STOP_FLAG);
            }
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_SELECT_ARRIVALS_RUN();
            sort(SORT_RECORD, SR_ARRIVAL, SR_TYPE, SR_RESNO);
            p_PRINT_REPORT_RUN();
            if (!eq(SORT_RETURN, ZERO)) {
                display("BIVB03 SORT ENDED WITH SORT-RETURN ", SORT_RETURN);
                move(16, WS_RC);
            }
            dd_REPORT_FILE.close();
        }
        if (eq(WS_OPEN_FLAG, "Y")) {
            dd_BIRSV_FILE.close();
            dd_BIGST_FILE.close();
        }
        dd_LOG_FILE.close();
        move(WS_RC, RETURN_CODE);
        stop(RETURN_CODE);
    }

    void p_SELECT_ARRIVALS_RUN() {
        move(WS_FROM_DATE, RSV_P2_ARRIVAL);
        move(ZERO, RSV_P2_NUMBER);
        move("START BIRSV BY P2", WS_VSAM_WHERE);
        dd_BIRSV_FILE.start("BIRSVP2", ">=", RSV_P2_KEY);
        p_CHECK_START();
        if (eq(WS_RECORD_FLAG, "Y")) {
            p_READ_NEXT_RESERVATION();
        }
        while (!(eq(WS_RECORD_FLAG, "N") || (cmp(RSV_P2_ARRIVAL, WS_TO_DATE) > 0))) {
            if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) || eq(RSV_STATUS, "N")) {
                p_RELEASE_ARRIVAL();
            }
            p_READ_NEXT_RESERVATION();
        }
    }

    void p_PRINT_REPORT_RUN() {
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_RETURN_ARRIVAL();
            move(WS_PERIOD_SET, WS_SET);
            p_CLEAR_TOTALS();
            move(day(WS_FROM_DATE), WS_DAY);
            move(day(WS_TO_DATE), WS_LAST_DAY);
            while (!((cmp(WS_DAY, WS_LAST_DAY) > 0) || eq(WS_STOP_FLAG, "Y"))) {
                p_PRINT_ONE_DATE();
            }
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(SPACE, WS_PRINT_LINE);
            p_PRINT_LINE();
            move("Period total", RL_T_LABEL);
            move(WS_PERIOD_SET, WS_SET);
            p_PRINT_TOTAL();
            move("*** End of report ***", WS_PRINT_LINE);
            p_PRINT_LINE();
        }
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
        p_CHECK_DATE_VALUE();
        if (!eq(WS_EQUALS, 1)) {
            move("N", WS_VALUE_OK_FLAG);
        }
        if (eq(WS_KEYWORD, "FROM")) {
            if (eq(WS_VALUE_OK_FLAG, "Y") && !eq(WS_FROM_FLAG, "Y")) {
                move(WS_VALUE_DATE, WS_FROM_DATE);
                move("Y", WS_FROM_FLAG);
            } else {
                p_REJECT_PARAMETER_ITEM();
            }
        } else if (eq(WS_KEYWORD, "TO")) {
            if (eq(WS_VALUE_OK_FLAG, "Y") && !eq(WS_TO_FLAG, "Y")) {
                move(WS_VALUE_DATE, WS_TO_DATE);
                move("Y", WS_TO_FLAG);
            } else {
                p_REJECT_PARAMETER_ITEM();
            }
        } else {
            p_REJECT_PARAMETER_ITEM();
        }
    }

    void p_CHECK_DATE_VALUE() {
        move("N", WS_VALUE_OK_FLAG);
        move(ZERO, WS_VALUE_LEN, WS_VALUE_DATE);
        if (!eq(WS_KEY_VALUE, SPACE)) {
            move(length(rtrim(WS_KEY_VALUE)), WS_VALUE_LEN);
        }
        if (eq(WS_VALUE_LEN, 8)) {
            if (digits(WS_KEY_VALUE.part(1, 8))) {
                move(WS_KEY_VALUE.part(1, 8), WS_VALUE_DATE);
                if (eq(testDate(WS_VALUE_DATE), ZERO)) {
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
                move(CTL_BUS_DATE, WS_BUS_DATE, WS_DATE_WORK);
                p_DATE_TO_ISO();
                move(ED_DATE_TEXT, WS_BUS_ISO);
            }
            dd_BICTL_FILE.close();
        }
    }

    void p_STORE_NOT_READY() {
        display("BIVB03 THE STORE LACKS ", WS_VSAM_WHERE);
        move(12, WS_RC);
        move("Y", WS_STOP_FLAG);
    }

    void p_CHECK_PERIOD() {
        if (!eq(WS_FROM_FLAG, "Y")) {
            move(WS_BUS_DATE, WS_FROM_DATE);
        }
        if (!eq(WS_TO_FLAG, "Y")) {
            move(date(plus(day(WS_FROM_DATE), 6)), WS_TO_DATE);
        }
        if ((cmp(WS_FROM_DATE, WS_BUS_DATE) < 0) || (cmp(WS_TO_DATE, WS_FROM_DATE) < 0)) {
            move("BI913E", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            p_WRITE_MESSAGE();
            move(8, WS_RC);
            move("Y", WS_STOP_FLAG);
        } else {
            move(WS_FROM_DATE, WS_DATE_WORK);
            p_DATE_TO_ISO();
            move(ED_DATE_TEXT, WS_FROM_ISO);
            move(WS_TO_DATE, WS_DATE_WORK);
            p_DATE_TO_ISO();
            move(ED_DATE_TEXT, WS_TO_ISO);
        }
    }

    void p_LOAD_ROOM_TYPES() {
        move("OPEN INPUT BIRTY", WS_VSAM_WHERE);
        dd_BIRTY_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIRTY", WS_VSAM_WHERE);
            dd_BIRTY_FILE.read(true, null);
            p_CHECK_READ();
            while (!(eq(WS_RECORD_FLAG, "N"))) {
                if (!(cmp(WS_TYPE_COUNT, WS_TYPE_MAX) < 0)) {
                    display("BIVB03 MORE ROOM TYPES THAN ", WS_TYPE_MAX);
                    move(12, WS_RC);
                    move("Y", WS_STOP_FLAG);
                    move("N", WS_RECORD_FLAG);
                } else {
                    move(plus(WS_TYPE_COUNT, 1), WS_TYPE_COUNT);
                    move(WS_TYPE_COUNT, WS_TX);
                    move(RTY_CODE, WS_TT_CODE.at(WS_TX));
                    move(ZERO, WS_TT_CAPACITY.at(WS_TX));
                    dd_BIRTY_FILE.read(true, null);
                    p_CHECK_READ();
                }
            }
            dd_BIRTY_FILE.close();
        }
    }

    void p_COUNT_CAPACITY() {
        move("OPEN INPUT BIROM", WS_VSAM_WHERE);
        dd_BIROM_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIROM", WS_VSAM_WHERE);
            dd_BIROM_FILE.read(true, null);
            p_CHECK_READ();
            while (!(eq(WS_RECORD_FLAG, "N"))) {
                if (eq(ROM_STATUS, "S")) {
                    move(1, WS_TX);
                    while (cmp(WS_TX, 100) <= 0) {
                        if ((cmp(WS_TX, WS_TYPE_COUNT) > 0)) {
                            break;
                        }
                        if (eq(WS_TT_CODE.at(WS_TX), ROM_TYPE)) {
                            move(plus(WS_TT_CAPACITY.at(WS_TX), 1), WS_TT_CAPACITY.at(WS_TX));
                            break;
                        }
                        move(plus(WS_TX, 1), WS_TX);
                    }
                }
                dd_BIROM_FILE.read(true, null);
                p_CHECK_READ();
            }
            dd_BIROM_FILE.close();
        }
    }

    void p_OPEN_READ_CLUSTERS() {
        move("OPEN INPUT BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("OPEN INPUT BIGST", WS_VSAM_WHERE);
            dd_BIGST_FILE.open("INPUT");
            if (eq(WS_VSAM_STATUS, "00")) {
                move("Y", WS_OPEN_FLAG);
            } else {
                dd_BIRSV_FILE.close();
                p_CHECK_CLUSTER_OPEN();
            }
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

    void p_RELEASE_ARRIVAL() {
        move(1, WS_TX);
        move("N", WS_TYPE_FLAG);
        while (cmp(WS_TX, 100) <= 0) {
            if ((cmp(WS_TX, WS_TYPE_COUNT) > 0)) {
                break;
            }
            if (eq(WS_TT_CODE.at(WS_TX), RSV_TYPE)) {
                move("Y", WS_TYPE_FLAG);
                break;
            }
            move(plus(WS_TX, 1), WS_TX);
        }
        if (eq(WS_TYPE_FLAG, "Y")) {
            move(RSV_GUEST, GST_NUMBER);
            move("READ BIGST", WS_VSAM_WHERE);
            dd_BIGST_FILE.read(false, null);
            if (eq(WS_VSAM_STATUS, "00")) {
                p_BUILD_SORT_RECORD();
                release(SORT_RECORD);
            } else if (eq(WS_VSAM_STATUS, "23")) {
                // CONTINUE
            } else {
                p_VSAM_FAILED();
            }
        }
    }

    void p_BUILD_SORT_RECORD() {
        move(RSV_ARRIVAL, SR_ARRIVAL);
        move(ZERO, SR_NIGHTS);
        if ((cmp(RSV_DEPART, RSV_ARRIVAL) > 0)) {
            move(minus(day(RSV_DEPART), day(RSV_ARRIVAL)), SR_NIGHTS);
        }
        move(RSV_TYPE, SR_TYPE);
        move(RSV_NUMBER, SR_RESNO);
        move(RSV_GUESTS, SR_GUESTS);
        move(RSV_STATUS, SR_STATUS);
        move(SPACE, SR_GUEST);
        appendTo(SR_GUEST, null, rtrim(GST_LAST), ", ", rtrim(GST_FIRST));
    }

    void p_RETURN_ARRIVAL() {
        if (!nextSorted(SORT_RECORD)) {
            move("Y", WS_SORT_END_FLAG);
        }
    }

    void p_PRINT_ONE_DATE() {
        move(date(WS_DAY), WS_NIGHT_DATE);
        move(WS_NIGHT_DATE, WS_DATE_WORK);
        p_DATE_TO_ISO();
        move(ED_DATE_TEXT, WS_NIGHT_ISO);
        move(WS_DATE_SET, WS_SET);
        p_CLEAR_TOTALS();
        move("N", WS_CONT_FLAG);
        p_START_PAGE();
        move(1, WS_TX);
        while (!((cmp(WS_TX, WS_TYPE_COUNT) > 0) || eq(WS_STOP_FLAG, "Y"))) {
            p_PRINT_TYPE_GROUP();
            move(plus(WS_TX, 1), WS_TX);
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("Date total", RL_T_LABEL);
            move(WS_DATE_SET, WS_SET);
            p_PRINT_TOTAL();
            move(plus(WS_T_ARRIVALS.at(WS_PERIOD_SET), WS_T_ARRIVALS.at(WS_DATE_SET)), WS_T_ARRIVALS.at(WS_PERIOD_SET));
            move(plus(WS_T_GUESTS.at(WS_PERIOD_SET), WS_T_GUESTS.at(WS_DATE_SET)), WS_T_GUESTS.at(WS_PERIOD_SET));
            move(plus(WS_T_OCCUPIED.at(WS_PERIOD_SET), WS_T_OCCUPIED.at(WS_DATE_SET)), WS_T_OCCUPIED.at(WS_PERIOD_SET));
            move(plus(WS_T_CAPACITY.at(WS_PERIOD_SET), WS_T_CAPACITY.at(WS_DATE_SET)), WS_T_CAPACITY.at(WS_PERIOD_SET));
        }
        move(plus(WS_DAY, 1), WS_DAY);
    }

    void p_PRINT_TYPE_GROUP() {
        move(WS_TYPE_SET, WS_SET);
        p_CLEAR_TOTALS();
        while (!(eq(WS_SORT_END_FLAG, "Y") || !eq(SR_ARRIVAL, WS_NIGHT_DATE) || !eq(SR_TYPE, WS_TT_CODE.at(WS_TX)))) {
            p_PRINT_ARRIVAL();
            p_RETURN_ARRIVAL();
        }
        p_COUNT_OCCUPIED();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(WS_OCCUPIED, WS_T_OCCUPIED.at(WS_TYPE_SET));
            move(WS_TT_CAPACITY.at(WS_TX), WS_T_CAPACITY.at(WS_TYPE_SET));
            move(SPACE, RL_T_LABEL);
            appendTo(RL_T_LABEL, null, "Type ", WS_TT_CODE.at(WS_TX));
            move(WS_TYPE_SET, WS_SET);
            p_PRINT_TOTAL();
            move(plus(WS_T_ARRIVALS.at(WS_DATE_SET), WS_T_ARRIVALS.at(WS_TYPE_SET)), WS_T_ARRIVALS.at(WS_DATE_SET));
            move(plus(WS_T_GUESTS.at(WS_DATE_SET), WS_T_GUESTS.at(WS_TYPE_SET)), WS_T_GUESTS.at(WS_DATE_SET));
            move(plus(WS_T_OCCUPIED.at(WS_DATE_SET), WS_T_OCCUPIED.at(WS_TYPE_SET)), WS_T_OCCUPIED.at(WS_DATE_SET));
            move(plus(WS_T_CAPACITY.at(WS_DATE_SET), WS_T_CAPACITY.at(WS_TYPE_SET)), WS_T_CAPACITY.at(WS_DATE_SET));
        }
    }

    void p_PRINT_ARRIVAL() {
        move(SPACE, RL_DETAIL);
        move(SR_TYPE, RL_D_TYPE);
        move(SR_RESNO, RL_D_RESNO);
        move(SR_GUEST, RL_D_GUEST);
        move(SR_NIGHTS, RL_D_NIGHTS);
        move(SR_GUESTS, RL_D_GUESTS);
        if (eq(SR_STATUS, "B")) {
            move("Booked", RL_D_STATUS);
        } else if (eq(SR_STATUS, "I")) {
            move("Checked in", RL_D_STATUS);
        } else if (eq(SR_STATUS, "N")) {
            move("No-show", RL_D_STATUS);
        } else {
            move(SR_STATUS, RL_D_STATUS);
        }
        move(RL_DETAIL, WS_PRINT_LINE);
        p_PRINT_LINE();
        move(plus(WS_T_ARRIVALS.at(WS_TYPE_SET), 1), WS_T_ARRIVALS.at(WS_TYPE_SET));
        move(plus(WS_T_GUESTS.at(WS_TYPE_SET), SR_GUESTS), WS_T_GUESTS.at(WS_TYPE_SET));
    }

    void p_COUNT_OCCUPIED() {
        move(ZERO, WS_OCCUPIED);
        move(WS_TT_CODE.at(WS_TX), RSV_TYPE);
        move(date(minus(WS_DAY, WS_LONGEST_STAY)), RSV_ARRIVAL);
        move("START BIRSV BY P3", WS_VSAM_WHERE);
        dd_BIRSV_FILE.start("BIRSVP3", ">=", RSV_P3_KEY);
        p_CHECK_START();
        if (eq(WS_RECORD_FLAG, "Y")) {
            p_READ_NEXT_RESERVATION();
        }
        while (!(eq(WS_RECORD_FLAG, "N") || !eq(RSV_TYPE, WS_TT_CODE.at(WS_TX)) || (cmp(RSV_ARRIVAL, WS_NIGHT_DATE) > 0))) {
            if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) && (cmp(RSV_DEPART, WS_NIGHT_DATE) > 0)) {
                move(plus(WS_OCCUPIED, 1), WS_OCCUPIED);
            }
            p_READ_NEXT_RESERVATION();
        }
    }

    void p_CLEAR_TOTALS() {
        move(ZERO, WS_T_ARRIVALS.at(WS_SET), WS_T_GUESTS.at(WS_SET), WS_T_OCCUPIED.at(WS_SET), WS_T_CAPACITY.at(WS_SET));
    }

    void p_PRINT_TOTAL() {
        move(WS_T_ARRIVALS.at(WS_SET), RL_T_ARRIVALS);
        move(WS_T_GUESTS.at(WS_SET), RL_T_GUESTS);
        move(WS_T_OCCUPIED.at(WS_SET), RL_T_OCCUPIED);
        move(WS_T_CAPACITY.at(WS_SET), RL_T_CAPACITY);
        if (eq(WS_T_CAPACITY.at(WS_SET), ZERO)) {
            move(ZERO, WS_PERCENT);
        } else {
            rounded(divide(times(WS_T_OCCUPIED.at(WS_SET), 100), WS_T_CAPACITY.at(WS_SET)), WS_PERCENT);
        }
        move(WS_PERCENT, RL_T_PERCENT);
        move(RL_TOTAL, WS_PRINT_LINE);
        p_PRINT_LINE();
    }

    void p_PRINT_LINE() {
        if (!(cmp(WS_LINE_NO, WS_PAGE_LINES) < 0)) {
            move("Y", WS_CONT_FLAG);
            p_START_PAGE();
        }
        move(WS_PRINT_LINE, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(plus(WS_LINE_NO, 1), WS_LINE_NO);
    }

    void p_START_PAGE() {
        move(plus(WS_PAGE_NO, 1), WS_PAGE_NO);
        move(WS_PAGE_NO, RL_H_PAGE);
        move(WS_BUS_ISO, RL_H_DATE);
        move(WS_FROM_ISO, RL_P_FROM);
        move(WS_TO_ISO, RL_P_TO);
        move(WS_NIGHT_ISO, RL_DL_DATE);
        move(SPACE, RL_DL_CONT);
        if (eq(WS_CONT_FLAG, "Y")) {
            move("(continued)", RL_DL_CONT);
        }
        move(RL_HEADING, REPORT_RECORD);
        dd_REPORT_FILE.write("1", false);
        move(RL_PERIOD, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(SPACE, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(RL_DATE_LINE, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(RL_COLUMNS, REPORT_RECORD);
        dd_REPORT_FILE.write(" ", false);
        move(5, WS_LINE_NO);
    }

    void p_DATE_TO_ISO() {
        move(WS_DATE_WORK, ED_DATE);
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
            display("BIVB03 ", WS_FILE_DETAIL);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_START() {
        move("N", WS_RECORD_FLAG);
        if (eq(WS_VSAM_STATUS, "00")) {
            move("Y", WS_RECORD_FLAG);
        } else if (eq(WS_VSAM_STATUS, "23")) {
            // CONTINUE
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_CHECK_READ() {
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "02")) {
            move("Y", WS_RECORD_FLAG);
        } else if (eq(WS_VSAM_STATUS, "10")) {
            move("N", WS_RECORD_FLAG);
        } else {
            move("N", WS_RECORD_FLAG);
            p_VSAM_FAILED();
        }
    }

    void p_VSAM_FAILED() {
        display("BIVB03 ", WS_FILE_DETAIL);
        move(16, WS_RC);
        move("Y", WS_STOP_FLAG);
    }
}
