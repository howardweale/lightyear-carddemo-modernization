package inn;

// Housekeeping sweep with a syncpoint per floor.
final class BIVO08 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_ROW_LIMIT = field(24, 1, "D1", 0);
    final Field WS_BAR_SIZE = field(25, 2, "D2", 0);
    final Field WS_BAR_DONE = field(27, 50, "X", 0);
    final Field WS_BAR_OPEN = field(77, 50, "X", 0);
    final Field WS_SWEEP_INPUT = field(127, 284, "X", 0);
    final Field SW_SCOPE = field(127, 1, "X", 0);
    final Field SW_ROW_COUNT = field(128, 1, "D1", 0);
    final Field SW_ROW = field(129, 24, "X", 24);
    final Field SW_FLOOR = field(129, 1, "X", 24);
    final Field SW_ROOMS = field(130, 3, "X", 24);
    final Field SW_CLEANED = field(133, 3, "X", 24);
    final Field SW_SERVICE = field(136, 3, "X", 24);
    final Field SW_SKIPPED = field(139, 3, "X", 24);
    final Field SW_STATE = field(142, 11, "X", 24);
    final Field SW_TOTALS = field(345, 12, "X", 0);
    final Field SW_TROOMS = field(345, 3, "X", 0);
    final Field SW_TCLEANED = field(348, 3, "X", 0);
    final Field SW_TSERVICE = field(351, 3, "X", 0);
    final Field SW_TSKIPPED = field(354, 3, "X", 0);
    final Field SW_BAR = field(357, 50, "X", 0);
    final Field SW_PCT = field(407, 4, "X", 0);
    final Field WS_STATE_NAMES = field(411, 33, "X", 0);
    final Field WS_STATE_WAITING = field(411, 11, "X", 0);
    final Field WS_STATE_RUNNING = field(422, 11, "X", 0);
    final Field WS_STATE_DONE = field(433, 11, "X", 0);
    final Field WS_FLOOR_SEEN = field(444, 27, "X", 0);
    final Field WS_SEEN_ROOMS = field(444, 3, "D3", 3);
    final Field WS_FLOOR_TABLE = field(471, 37, "X", 0);
    final Field WS_FLOOR_COUNT = field(471, 1, "D1", 0);
    final Field WS_FLOOR_ENTRY = field(472, 4, "X", 4);
    final Field WS_FLOOR_NO = field(472, 1, "D1", 4);
    final Field WS_FLOOR_ROOMS = field(473, 3, "D3", 4);
    final Field WS_ROOM_TABLE = field(508, 300, "X", 0);
    final Field WS_ROOM_COUNT = field(508, 3, "D3", 0);
    final Field WS_ROOM_NO = field(511, 3, "D3", 3);
    final Field WS_VALUES = field(808, 68, "X", 0);
    final Field WS_BUSINESS_DATE = field(808, 8, "D8", 0);
    final Field WS_FLOOR_LOW = field(816, 1, "D1", 0);
    final Field WS_FLOOR_HIGH = field(817, 1, "D1", 0);
    final Field WS_BROWSE_KEY = field(818, 3, "D3", 0);
    final Field WS_STEP = field(821, 2, "D2", 0);
    final Field WS_ROW = field(823, 2, "D2", 0);
    final Field WS_ROOM_IX = field(825, 3, "D3", 0);
    final Field WS_ROOMS_IN_SCOPE = field(828, 4, "D4", 0);
    final Field WS_ROOMS_DONE = field(832, 4, "D4", 0);
    final Field WS_PERCENT = field(836, 3, "D3", 0);
    final Field WS_BAR_LENGTH = field(839, 2, "D2", 0);
    final Field WS_COUNT_EDIT = field(841, 3, "ZZ9", 0);
    final Field WS_ROOM_EDIT = field(844, 3, "D3", 0);
    final Field WS_PERCENT_EDIT = field(847, 3, "ZZ9", 0);
    final Field WS_OLD_COUNT = field(850, 7, "D7", 0);
    final Field WS_NEW_COUNT = field(857, 7, "D7", 0);
    final Field WS_STEP_COUNTS = field(864, 12, "X", 0);
    final Field WS_STEP_ROOMS = field(864, 3, "D3", 0);
    final Field WS_STEP_CLEANED = field(867, 3, "D3", 0);
    final Field WS_STEP_SERVICE = field(870, 3, "D3", 0);
    final Field WS_STEP_SKIPPED = field(873, 3, "D3", 0);
    final Field WS_FLAGS = field(876, 6, "X", 0);
    final Field WS_SEND_MODE = field(876, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(877, 1, "X", 0);
    final Field WS_BROWSE_STATE = field(878, 1, "X", 0);
    final Field WS_BROWSE_OPEN = field(879, 1, "X", 0);
    final Field WS_RECORD_STATE = field(880, 1, "X", 0);
    final Field WS_ROOM_ACTION = field(881, 1, "X", 0);
    final Field WS_DATE_TEXT = field(882, 10, "X", 0);
    final Field WS_MESSAGE = field(892, 79, "X", 0);
    final Field BICTL_REC = field(971, 40, "X", 0);
    final Field CTL_KEY = field(971, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(972, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(980, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(987, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(993, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(994, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(995, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(1002, 4, "P7", 0);
    final Field BIROM_REC = field(1011, 24, "X", 0);
    final Field ROM_NUMBER = field(1011, 3, "D3", 0);
    final Field ROM_P1_KEY = field(1014, 6, "X", 0);
    final Field ROM_TYPE = field(1014, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(1017, 3, "D3", 0);
    final Field ROM_FLOOR = field(1020, 1, "D1", 0);
    final Field ROM_STATUS = field(1021, 1, "X", 0);
    final Field ROM_HKEEP = field(1022, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(1023, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(1030, 4, "P7", 0);
    final Field BIVCCOMM = field(1035, 1485, "X", 0);
    final Field CA_HEADER = field(1035, 38, "X", 0);
    final Field CA_EYECATCHER = field(1035, 4, "X", 0);
    final Field CA_PROGRAM = field(1039, 8, "X", 0);
    final Field CA_FUNCTION = field(1047, 3, "X", 0);
    final Field CA_SCREEN = field(1050, 5, "X", 0);
    final Field CA_STATE = field(1055, 1, "X", 0);
    final Field CA_ACTION = field(1056, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(1057, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1065, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1066, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1067, 6, "X", 0);
    final Field CA_KEYS = field(1073, 27, "X", 0);
    final Field CA_RES_NO = field(1073, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1080, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1086, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1089, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1092, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1096, 3, "D3", 0);
    final Field CA_FLOOR = field(1099, 1, "D1", 0);
    final Field CA_COUNTERS = field(1100, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1100, 1, "D1", 0);
    final Field CA_COUNTER = field(1101, 22, "X", 22);
    final Field CA_CNT_FILE = field(1101, 8, "X", 22);
    final Field CA_CNT_KEY = field(1109, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1119, 4, "P7", 22);
    final Field CA_LINK = field(1189, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1189, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1192, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1195, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1275, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1278, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1286, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1294, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1295, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1296, 6, "X", 0);
    final Field CA_PAGING = field(1302, 18, "X", 0);
    final Field CA_PAGE_NO = field(1302, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1305, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1306, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1314, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1314, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1316, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1318, 2, "P3", 0);
    final Field CA_INPUT = field(1320, 1200, "X", 0);
    final Field BIVCAUD = field(2520, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2520, 8, "D8", 0);
    final Field AU_TRANSID = field(2528, 4, "X", 0);
    final Field AU_FUNCTION = field(2532, 3, "X", 0);
    final Field AU_ACTION = field(2535, 1, "X", 0);
    final Field AU_FILE = field(2536, 3, "X", 0);
    final Field AU_KEY = field(2539, 10, "X", 0);
    final Field AU_TERMID = field(2549, 4, "X", 0);
    final Field BIVCATTR = field(2600, 34, "X", 0);
    final Field AT_INPUT = field(2600, 10, "X", 0);
    final Field AT_UNPROT = field(2600, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(2601, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(2602, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(2603, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(2604, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(2605, 1, "X", 0);
    final Field AT_NUM = field(2606, 1, "X", 0);
    final Field AT_NUM_FSET = field(2607, 1, "X", 0);
    final Field AT_NUM_BRT = field(2608, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(2609, 1, "X", 0);
    final Field AT_OUTPUT = field(2610, 10, "X", 0);
    final Field AT_PROT = field(2610, 1, "X", 0);
    final Field AT_PROT_FSET = field(2611, 1, "X", 0);
    final Field AT_PROT_BRT = field(2612, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(2613, 1, "X", 0);
    final Field AT_PROT_DRK = field(2614, 1, "X", 0);
    final Field AT_ASKIP = field(2615, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(2616, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(2617, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(2618, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(2619, 1, "X", 0);
    final Field AT_COLORS = field(2620, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(2620, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(2621, 1, "X", 0);
    final Field AT_COLOR_RED = field(2622, 1, "X", 0);
    final Field AT_COLOR_PINK = field(2623, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(2624, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(2625, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(2626, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(2627, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(2628, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(2628, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(2629, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(2630, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(2631, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(2632, 2, "B4s", 0);
    final Field BIVCEDIT = field(2634, 225, "X", 0);
    final Field ED_INPUT = field(2634, 88, "X", 0);
    final Field ED_FUNCTION = field(2634, 1, "X", 0);
    final Field ED_SIGN = field(2635, 1, "X", 0);
    final Field ED_MSG_ID = field(2636, 6, "X", 0);
    final Field ED_VALUES = field(2642, 80, "X", 0);
    final Field ED_VALUE = field(2642, 20, "X", 20);
    final Field ED_FIELDS = field(2722, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2722, 10, "X", 0);
    final Field ED_DATE = field(2732, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2740, 12, "X", 0);
    final Field ED_AMOUNT = field(2752, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2757, 102, "X", 0);
    final Field ED_MSG_LINE = field(2757, 100, "X", 0);
    final Field ED_RC = field(2857, 2, "D2", 0);
    final Field BIVCERR = field(2859, 193, "X", 0);
    final Field ER_EYECATCHER = field(2859, 4, "X", 0);
    final Field ER_KIND = field(2863, 1, "X", 0);
    final Field ER_PROGRAM = field(2864, 8, "X", 0);
    final Field ER_PARAGRAPH = field(2872, 30, "X", 0);
    final Field ER_COMMAND = field(2902, 30, "X", 0);
    final Field ER_RESP = field(2932, 8, "D8s", 0);
    final Field ER_RESP2 = field(2940, 8, "D8s", 0);
    final Field ER_FILE = field(2948, 8, "X", 0);
    final Field ER_RIDFLD = field(2956, 10, "X", 0);
    final Field ER_ABCODE = field(2966, 4, "X", 0);
    final Field ER_TRANSID = field(2970, 4, "X", 0);
    final Field ER_TERMID = field(2974, 4, "X", 0);
    final Field ER_FUNCTION = field(2978, 3, "X", 0);
    final Field ER_ROLLBACK = field(2981, 1, "X", 0);
    final Field ER_DETAIL = field(2982, 70, "X", 0);
    final Field BI08AI = field(3052, 699, "X", 0);
    final Field BI08AO = field(3052, 699, "X", 0);
    final Field HDDATEO = field(3069, 10, "X", 0);
    final Field SCOPEL = field(3079, 2, "B4s", 0);
    final Field SCOPEA = field(3081, 1, "X", 0);
    final Field SCOPEI = field(3084, 1, "X", 0);
    final Field SCOPEO = field(3084, 1, "X", 0);
    final Field TROOMSO = field(3576, 3, "X", 0);
    final Field TCLEANO = field(3584, 3, "X", 0);
    final Field TSERVO = field(3592, 3, "X", 0);
    final Field TSKIPO = field(3600, 3, "X", 0);
    final Field BARO = field(3608, 50, "X", 0);
    final Field PCTO = field(3663, 4, "X", 0);
    final Field MSGLINEO = field(3672, 79, "X", 0);
    final Field BI08AR = field(3052, 699, "X", 0);
    final Field MR_LINE = field(3085, 54, "X", 54);
    final Field MR_FLR_L = field(3085, 2, "B4s", 54);
    final Field MR_FLR_A = field(3087, 1, "X", 54);
    final Field MR_FLR = field(3090, 1, "X", 54);
    final Field MR_RMS_L = field(3091, 2, "B4s", 54);
    final Field MR_RMS_A = field(3093, 1, "X", 54);
    final Field MR_RMS = field(3096, 3, "X", 54);
    final Field MR_CLN_L = field(3099, 2, "B4s", 54);
    final Field MR_CLN_A = field(3101, 1, "X", 54);
    final Field MR_CLN = field(3104, 3, "X", 54);
    final Field MR_SRV_L = field(3107, 2, "B4s", 54);
    final Field MR_SRV_A = field(3109, 1, "X", 54);
    final Field MR_SRV = field(3112, 3, "X", 54);
    final Field MR_SKP_L = field(3115, 2, "B4s", 54);
    final Field MR_SKP_A = field(3117, 1, "X", 54);
    final Field MR_SKP = field(3120, 3, "X", 54);
    final Field MR_STA_L = field(3123, 2, "B4s", 54);
    final Field MR_STA_A = field(3125, 1, "X", 54);
    final Field MR_STA = field(3128, 11, "X", 54);
    final Field DFHCOMMAREA = field(3751, 4096, "X", 0);
    final Field EIBCALEN = field(7847, 5, "D5", 0);
    final Field EIBTRMID = field(7852, 4, "X", 0);
    final Field EIBTRNID = field(7856, 4, "X", 0);
    final Field EIBAID = field(7860, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO08() {
        super(7865);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_ROW_LIMIT, 1);
        zeros(WS_BAR_SIZE, 1);
        zeros(SW_ROW_COUNT, 1);
        zeros(WS_SEEN_ROOMS, 9);
        zeros(WS_FLOOR_COUNT, 1);
        zeros(WS_FLOOR_NO, 9);
        zeros(WS_FLOOR_ROOMS, 9);
        zeros(WS_ROOM_COUNT, 1);
        zeros(WS_ROOM_NO, 99);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_FLOOR_LOW, 1);
        zeros(WS_FLOOR_HIGH, 1);
        zeros(WS_BROWSE_KEY, 1);
        zeros(WS_STEP, 1);
        zeros(WS_ROW, 1);
        zeros(WS_ROOM_IX, 1);
        zeros(WS_ROOMS_IN_SCOPE, 1);
        zeros(WS_ROOMS_DONE, 1);
        zeros(WS_PERCENT, 1);
        zeros(WS_BAR_LENGTH, 1);
        zeros(WS_COUNT_EDIT, 1);
        zeros(WS_ROOM_EDIT, 1);
        zeros(WS_PERCENT_EDIT, 1);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_STEP_ROOMS, 1);
        zeros(WS_STEP_CLEANED, 1);
        zeros(WS_STEP_SERVICE, 1);
        zeros(WS_STEP_SKIPPED, 1);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
        zeros(ROM_NUMBER, 1);
        zeros(ROM_P1_NUMBER, 1);
        zeros(ROM_FLOOR, 1);
        zeros(ROM_OCCUPIED_BY, 1);
        zeros(ROM_CHANGE_COUNT, 1);
        zeros(CA_BUSINESS_DATE, 1);
        zeros(CA_RES_NO, 1);
        zeros(CA_GUEST_NO, 1);
        zeros(CA_ROOM_NO, 1);
        zeros(CA_FOLIO_SEQ, 1);
        zeros(CA_FLOOR, 1);
        zeros(CA_COUNTER_USED, 1);
        zeros(CA_CNT_VALUE, 4);
        zeros(CA_RETURN_PAGE, 1);
        zeros(CA_LINK_ARRIVAL, 1);
        zeros(CA_LINK_DEPARTURE, 1);
        zeros(CA_LINK_GUESTS, 1);
        zeros(CA_PAGE_NO, 1);
        zeros(CA_SWEEP_SKIPPED, 1);
        zeros(CA_SWEEP_SERVICE, 1);
        zeros(CA_SWEEP_CLEANED, 1);
        zeros(AU_BUSINESS_DATE, 1);
        zeros(AT_CURSOR_LENGTH, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        zeros(ER_RESP, 1);
        zeros(ER_RESP2, 1);
        zeros(EIBCALEN, 1);
        saveDefaults();
        move("BIVO08", WS_PROGRAM);
        move("F08", WS_FUNCTION);
        move("BI08A", WS_SCREEN_ID);
        move(9, WS_ROW_LIMIT);
        move(50, WS_BAR_SIZE);
        move("#".repeat(50), WS_BAR_DONE);
        move(".".repeat(50), WS_BAR_OPEN);
        move("Waiting", WS_STATE_WAITING);
        move("In progress", WS_STATE_RUNNING);
        move("Done", WS_STATE_DONE);
        move(" ", AT_UNPROT);
        move("A", AT_UNPROT_FSET);
        move("H", AT_UNPROT_BRT);
        move("I", AT_UNPROT_BRT_FSET);
        move("<", AT_UNPROT_DRK);
        move("(", AT_UNPROT_DRK_FSET);
        move("&", AT_NUM);
        move("J", AT_NUM_FSET);
        move("Q", AT_NUM_BRT);
        move("R", AT_NUM_BRT_FSET);
        move("-", AT_PROT);
        move("/", AT_PROT_FSET);
        move("Y", AT_PROT_BRT);
        move("Z", AT_PROT_BRT_FSET);
        move("%", AT_PROT_DRK);
        move("0", AT_ASKIP);
        move("1", AT_ASKIP_FSET);
        move("8", AT_ASKIP_BRT);
        move("9", AT_ASKIP_BRT_FSET);
        move("@", AT_ASKIP_DRK);
        move(LOW, AT_COLOR_DEFAULT);
        move("1", AT_COLOR_BLUE);
        move("2", AT_COLOR_RED);
        move("3", AT_COLOR_PINK);
        move("4", AT_COLOR_GREEN);
        move("5", AT_COLOR_TURQUOISE);
        move("6", AT_COLOR_YELLOW);
        move("7", AT_COLOR_NEUTRAL);
        move(LOW, AT_HILIGHT_DEFAULT);
        move("1", AT_HILIGHT_BLINK);
        move("2", AT_HILIGHT_REVERSE);
        move("4", AT_HILIGHT_UNDERLINE);
        move(-1, AT_CURSOR_LENGTH);
        move("BIVE", ER_EYECATCHER);
        move("N", ER_ROLLBACK);
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        context(EIBCALEN, EIBTRMID, EIBTRNID, EIBAID, DFHCOMMAREA);
        p_SWEEP_MAIN();
    }

    void p_SWEEP_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_SWEEP();
        } else {
            move(CA_INPUT.part(1, WS_SWEEP_INPUT.len), WS_SWEEP_INPUT);
            p_SET_CONTEXT();
            if (eq(EIBAID, "ENTER")) {
                p_CHECK_AND_RUN();
            } else if (eq(EIBAID, "F3")) {
                p_RETURN_TO_MENU();
            } else {
                p_REJECT_KEY();
            }
        }
        p_END_TASK();
    }

    void p_END_TASK() {
        finish("BV08", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV08", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_SWEEP() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        p_SET_CONTEXT();
        move("E", CA_STATE);
        initialize(WS_SWEEP_INPUT);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_SET_CONTEXT() {
        move(WS_PROGRAM, CA_PROGRAM);
        move(WS_FUNCTION, CA_FUNCTION);
        move(WS_SCREEN_ID, CA_SCREEN);
        move(WS_BUSINESS_DATE, CA_BUSINESS_DATE);
        move(CTL_AUDIT_STATE, CA_AUDIT_STATE);
    }

    void p_READ_CONTROL() {
        move(1, CTL_KEY);
        respond(read("BICTL", CTL_KEY, BICTL_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-CONTROL", ER_PARAGRAPH);
            move("READ BICTL", ER_COMMAND);
            move("BICTL", ER_FILE);
            move(CTL_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        move(CTL_BUS_DATE, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (!eq(ED_RC, 0) || eq(CTL_BUS_DATE, ZERO)) {
            move("READ-CONTROL", ER_PARAGRAPH);
            move("READ BICTL", ER_COMMAND);
            move("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE", ER_DETAIL);
            p_LEAVE_FOR_ERROR_HANDLER();
        }
        move(ED_DATE_TEXT, WS_DATE_TEXT);
        move(CTL_BUS_DATE, WS_BUSINESS_DATE);
    }

    void p_RETURN_TO_MENU() {
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
        move("E", CA_STATE);
        transfer("BIVO00", BIVCCOMM);
        move("RETURN-TO-MENU", ER_PARAGRAPH);
        move("XCTL BIVO00", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_REJECT_KEY() {
        move("BI002E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RECEIVE_SCREEN() {
        respond(receive(Maps.BI08A, BI08AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(SCOPEI, SW_SCOPE);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, SW_SCOPE);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI08A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(SW_SCOPE, "_", SPACE, false);
        replace(SW_SCOPE, LOW, SPACE, false);
        move(upper(SW_SCOPE), SW_SCOPE);
    }

    void p_SEND_SCREEN() {
        p_BUILD_MAP();
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI08A, BI08AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI08A, BI08AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI08A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SEND_PROGRESS() {
        p_BUILD_MAP();
        respond(send(Maps.BI08A, BI08AO, false, true), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-PROGRESS", ER_PARAGRAPH);
            move("SEND MAP BI08A DATAONLY WAIT", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_BUILD_MAP() {
        move(LOW, BI08AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(SW_SCOPE, SCOPEO);
        move(1, WS_ROW);
        while (!((cmp(WS_ROW, WS_ROW_LIMIT) > 0))) {
            if ((cmp(WS_ROW, SW_ROW_COUNT) > 0)) {
                move(SPACE, MR_FLR.at(WS_ROW), MR_RMS.at(WS_ROW), MR_CLN.at(WS_ROW), MR_SRV.at(WS_ROW), MR_SKP.at(WS_ROW), MR_STA.at(WS_ROW));
                move(AT_ASKIP_DRK, MR_FLR_A.at(WS_ROW), MR_RMS_A.at(WS_ROW), MR_CLN_A.at(WS_ROW), MR_SRV_A.at(WS_ROW), MR_SKP_A.at(WS_ROW), MR_STA_A.at(WS_ROW));
            } else {
                move(SW_FLOOR.at(WS_ROW), MR_FLR.at(WS_ROW));
                move(SW_ROOMS.at(WS_ROW), MR_RMS.at(WS_ROW));
                move(SW_CLEANED.at(WS_ROW), MR_CLN.at(WS_ROW));
                move(SW_SERVICE.at(WS_ROW), MR_SRV.at(WS_ROW));
                move(SW_SKIPPED.at(WS_ROW), MR_SKP.at(WS_ROW));
                move(SW_STATE.at(WS_ROW), MR_STA.at(WS_ROW));
                move(AT_ASKIP, MR_FLR_A.at(WS_ROW), MR_RMS_A.at(WS_ROW), MR_CLN_A.at(WS_ROW), MR_SRV_A.at(WS_ROW), MR_SKP_A.at(WS_ROW), MR_STA_A.at(WS_ROW));
            }
            move(plus(WS_ROW, 1), WS_ROW);
        }
        move(SW_TROOMS, TROOMSO);
        move(SW_TCLEANED, TCLEANO);
        move(SW_TSERVICE, TSERVO);
        move(SW_TSKIPPED, TSKIPO);
        move(SW_BAR, BARO);
        move(SW_PCT, PCTO);
        p_SET_ATTRIBUTES();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_SWEEP_INPUT, CA_INPUT.part(1, WS_SWEEP_INPUT.len));
    }

    void p_SET_ATTRIBUTES() {
        if (eq(WS_ERROR_FIELD, "S")) {
            move(AT_UNPROT_BRT_FSET, SCOPEA);
        } else {
            move(AT_UNPROT_FSET, SCOPEA);
        }
        move(AT_CURSOR_LENGTH, SCOPEL);
    }

    void p_CHECK_AND_RUN() {
        p_RECEIVE_SCREEN();
        p_CLEAR_RESULTS();
        p_CHECK_SCOPE();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_COUNT_FLOORS();
            p_CHECK_FLOORS();
        }
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            // CONTINUE
        } else if (eq(CA_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (eq(WS_FLOOR_COUNT, ZERO)) {
            p_FINISH_EMPTY();
        } else {
            p_RUN_SWEEP();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CLEAR_RESULTS() {
        move(ZERO, SW_ROW_COUNT);
        move(SPACE, SW_TOTALS, SW_BAR, SW_PCT);
        move(1, WS_ROW);
        while (!((cmp(WS_ROW, WS_ROW_LIMIT) > 0))) {
            move(SPACE, SW_ROW.at(WS_ROW));
            move(plus(WS_ROW, 1), WS_ROW);
        }
    }

    void p_CHECK_SCOPE() {
        if (eq(SW_SCOPE, SPACE)) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("S", WS_ERROR_FIELD);
        } else if (eq(SW_SCOPE, "A")) {
            move(1, WS_FLOOR_LOW);
            move(9, WS_FLOOR_HIGH);
        } else if ((cmp(SW_SCOPE, "1") >= 0) && (cmp(SW_SCOPE, "9") <= 0)) {
            move(SW_SCOPE, WS_FLOOR_LOW);
            move(WS_FLOOR_LOW, WS_FLOOR_HIGH);
        } else {
            move("BI801E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("S", WS_ERROR_FIELD);
        }
    }

    void p_COUNT_FLOORS() {
        initialize(WS_FLOOR_SEEN, WS_FLOOR_TABLE);
        move(ZERO, WS_ROOMS_IN_SCOPE);
        move(times(WS_FLOOR_LOW, 100), WS_BROWSE_KEY);
        p_START_ROOM_BROWSE();
        while (!(eq(WS_BROWSE_STATE, "E"))) {
            p_NEXT_ROOM();
            if (eq(WS_BROWSE_STATE, "M")) {
                if ((cmp(ROM_FLOOR, WS_FLOOR_HIGH) > 0)) {
                    move("E", WS_BROWSE_STATE);
                } else {
                    if ((cmp(ROM_FLOOR, WS_FLOOR_LOW) >= 0)) {
                        move(plus(WS_SEEN_ROOMS.at(ROM_FLOOR), 1), WS_SEEN_ROOMS.at(ROM_FLOOR));
                        move(plus(WS_ROOMS_IN_SCOPE, 1), WS_ROOMS_IN_SCOPE);
                    }
                }
            }
        }
        p_END_ROOM_BROWSE();
        move(WS_FLOOR_LOW, WS_ROW);
        while (!((cmp(WS_ROW, WS_FLOOR_HIGH) > 0))) {
            if ((cmp(WS_SEEN_ROOMS.at(WS_ROW), ZERO) > 0)) {
                move(plus(WS_FLOOR_COUNT, 1), WS_FLOOR_COUNT);
                move(WS_ROW, WS_FLOOR_NO.at(WS_FLOOR_COUNT));
                move(WS_SEEN_ROOMS.at(WS_ROW), WS_FLOOR_ROOMS.at(WS_FLOOR_COUNT));
            }
            move(plus(WS_ROW, 1), WS_ROW);
        }
    }

    void p_CHECK_FLOORS() {
        if (eq(WS_FLOOR_COUNT, ZERO) && !eq(SW_SCOPE, "A")) {
            move(SPACE, ED_VALUES);
            move(SW_SCOPE, ED_VALUE.at(1));
            move("BI802E", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
            move("S", WS_ERROR_FIELD);
        }
    }

    void p_FINISH_EMPTY() {
        move(ZERO, WS_ROOMS_DONE, CA_SWEEP_CLEANED, CA_SWEEP_SERVICE, CA_SWEEP_SKIPPED);
        p_SHOW_TOTALS();
        p_FINISH_SWEEP();
    }

    void p_RUN_SWEEP() {
        move("L", CA_STATE);
        move(WS_FLOOR_COUNT, SW_ROW_COUNT);
        move(1, WS_STEP);
        while (!((cmp(WS_STEP, WS_FLOOR_COUNT) > 0))) {
            move(WS_FLOOR_NO.at(WS_STEP), SW_FLOOR.at(WS_STEP));
            move(WS_STATE_WAITING, SW_STATE.at(WS_STEP));
            move(plus(WS_STEP, 1), WS_STEP);
        }
        move(ZERO, WS_ROOMS_DONE, CA_SWEEP_CLEANED, CA_SWEEP_SERVICE, CA_SWEEP_SKIPPED);
        p_SHOW_TOTALS();
        p_SEND_PROGRESS();
        move(1, WS_STEP);
        while (!((cmp(WS_STEP, WS_FLOOR_COUNT) > 0))) {
            p_SWEEP_FLOOR();
            move(plus(WS_STEP, 1), WS_STEP);
        }
        p_FINISH_SWEEP();
        move("E", CA_STATE);
    }

    void p_SWEEP_FLOOR() {
        move(WS_FLOOR_NO.at(WS_STEP), CA_FLOOR);
        move(WS_STATE_RUNNING, SW_STATE.at(WS_STEP));
        move(SPACE, WS_MESSAGE);
        p_SEND_PROGRESS();
        move(ZERO, WS_STEP_ROOMS, WS_STEP_CLEANED, WS_STEP_SERVICE, WS_STEP_SKIPPED);
        p_LOAD_FLOOR_ROOMS();
        move(1, WS_ROOM_IX);
        while (!((cmp(WS_ROOM_IX, WS_ROOM_COUNT) > 0))) {
            p_SWEEP_ROOM();
            move(plus(WS_ROOM_IX, 1), WS_ROOM_IX);
        }
        p_COMMIT_FLOOR();
        p_END_FLOOR();
        p_SEND_PROGRESS();
    }

    void p_END_FLOOR() {
        move(WS_STATE_DONE, SW_STATE.at(WS_STEP));
        move(WS_STEP_ROOMS, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_ROOMS.at(WS_STEP));
        move(WS_STEP_CLEANED, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_CLEANED.at(WS_STEP));
        move(WS_STEP_SERVICE, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_SERVICE.at(WS_STEP));
        move(WS_STEP_SKIPPED, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_SKIPPED.at(WS_STEP));
        move(plus(WS_ROOMS_DONE, WS_STEP_ROOMS), WS_ROOMS_DONE);
        move(plus(CA_SWEEP_CLEANED, WS_STEP_CLEANED), CA_SWEEP_CLEANED);
        move(plus(CA_SWEEP_SERVICE, WS_STEP_SERVICE), CA_SWEEP_SERVICE);
        move(plus(CA_SWEEP_SKIPPED, WS_STEP_SKIPPED), CA_SWEEP_SKIPPED);
        p_SHOW_TOTALS();
        move(SPACE, ED_VALUES);
        move(CA_FLOOR, ED_VALUE.at(1));
        move(WS_STEP, WS_COUNT_EDIT);
        move(trim(WS_COUNT_EDIT), ED_VALUE.at(2));
        move(WS_FLOOR_COUNT, ED_VALUE.at(3));
        move("BI803I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_SHOW_TOTALS() {
        move(WS_ROOMS_DONE, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_TROOMS);
        move(CA_SWEEP_CLEANED, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_TCLEANED);
        move(CA_SWEEP_SERVICE, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_TSERVICE);
        move(CA_SWEEP_SKIPPED, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, SW_TSKIPPED);
        if (eq(WS_ROOMS_IN_SCOPE, ZERO)) {
            move(ZERO, WS_PERCENT, WS_BAR_LENGTH);
        } else if ((cmp(WS_ROOMS_DONE, WS_ROOMS_IN_SCOPE) >= 0)) {
            move(100, WS_PERCENT);
            move(WS_BAR_SIZE, WS_BAR_LENGTH);
        } else {
            move(divide(times(WS_ROOMS_DONE, 100), WS_ROOMS_IN_SCOPE), WS_PERCENT);
            move(divide(times(WS_ROOMS_DONE, WS_BAR_SIZE), WS_ROOMS_IN_SCOPE), WS_BAR_LENGTH);
        }
        p_SHOW_PROGRESS();
    }

    void p_SHOW_PROGRESS() {
        move(WS_BAR_OPEN, SW_BAR);
        if ((cmp(WS_BAR_LENGTH, ZERO) > 0)) {
            move(WS_BAR_DONE.part(1, WS_BAR_LENGTH), SW_BAR.part(1, WS_BAR_LENGTH));
        }
        move(WS_PERCENT, WS_PERCENT_EDIT);
        move(SPACE, SW_PCT);
        appendTo(SW_PCT, null, WS_PERCENT_EDIT, "%");
    }

    void p_FINISH_SWEEP() {
        move(100, WS_PERCENT);
        move(WS_BAR_SIZE, WS_BAR_LENGTH);
        p_SHOW_PROGRESS();
        move(SPACE, ED_VALUES);
        move(WS_ROOMS_DONE, WS_COUNT_EDIT);
        move(trim(WS_COUNT_EDIT), ED_VALUE.at(1));
        move(CA_SWEEP_CLEANED, WS_COUNT_EDIT);
        move(trim(WS_COUNT_EDIT), ED_VALUE.at(2));
        move(CA_SWEEP_SERVICE, WS_COUNT_EDIT);
        move(trim(WS_COUNT_EDIT), ED_VALUE.at(3));
        move("BI804I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_LOAD_FLOOR_ROOMS() {
        move(ZERO, WS_ROOM_COUNT);
        move(times(CA_FLOOR, 100), WS_BROWSE_KEY);
        p_START_ROOM_BROWSE();
        while (!(eq(WS_BROWSE_STATE, "E"))) {
            p_NEXT_ROOM();
            if (eq(WS_BROWSE_STATE, "M")) {
                if (!eq(ROM_FLOOR, CA_FLOOR) || eq(WS_ROOM_COUNT, 99)) {
                    move("E", WS_BROWSE_STATE);
                } else {
                    move(plus(WS_ROOM_COUNT, 1), WS_ROOM_COUNT);
                    move(ROM_NUMBER, WS_ROOM_NO.at(WS_ROOM_COUNT));
                }
            }
        }
        p_END_ROOM_BROWSE();
    }

    void p_SWEEP_ROOM() {
        move(WS_ROOM_NO.at(WS_ROOM_IX), ROM_NUMBER);
        p_LOCK_ROOM();
        if (eq(WS_RECORD_STATE, "F")) {
            move(plus(WS_STEP_ROOMS, 1), WS_STEP_ROOMS);
            move("K", WS_ROOM_ACTION);
            if (!eq(ROM_STATUS, "S")) {
                move(plus(WS_STEP_SKIPPED, 1), WS_STEP_SKIPPED);
            } else if (!eq(ROM_OCCUPIED_BY, ZERO) && eq(ROM_HKEEP, "C")) {
                move("D", ROM_HKEEP);
                move("R", WS_ROOM_ACTION);
                move(plus(WS_STEP_SERVICE, 1), WS_STEP_SERVICE);
            } else if (eq(ROM_OCCUPIED_BY, ZERO) && eq(ROM_HKEEP, "D")) {
                move("C", ROM_HKEEP);
                move("R", WS_ROOM_ACTION);
                move(plus(WS_STEP_CLEANED, 1), WS_STEP_CLEANED);
            } else {
            }
            if (eq(WS_ROOM_ACTION, "R")) {
                p_REWRITE_ROOM();
            } else {
                p_UNLOCK_ROOM();
            }
        }
    }

    void p_REWRITE_ROOM() {
        move(ROM_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, ROM_CHANGE_COUNT);
        respond(rewrite("BIROM", BIROM_REC), WS_RESP, WS_RESP2);
        move("REWRITE-ROOM", ER_PARAGRAPH);
        move("REWRITE BIROM", ER_COMMAND);
        move("BIROM", ER_FILE);
        move(ROM_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        p_WRITE_AUDIT();
    }

    void p_NEXT_COUNT() {
        if (eq(WS_OLD_COUNT, 9999999)) {
            move(ZERO, WS_NEW_COUNT);
        } else {
            move(plus(WS_OLD_COUNT, 1), WS_NEW_COUNT);
        }
    }

    void p_WRITE_AUDIT() {
        initialize(BIVCAUD);
        move(WS_BUSINESS_DATE, AU_BUSINESS_DATE);
        move(EIBTRNID, AU_TRANSID);
        move(WS_FUNCTION, AU_FUNCTION);
        move("S", AU_ACTION);
        move("ROM", AU_FILE);
        move(ROM_NUMBER, WS_ROOM_EDIT);
        move(WS_ROOM_EDIT, AU_KEY);
        move(EIBTRMID, AU_TERMID);
        respond(audit(BIVCAUD), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("WRITE-AUDIT", ER_PARAGRAPH);
            move("WRITEQ TD BVAU", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_COMMIT_FLOOR() {
        respond(sync(false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("COMMIT-FLOOR", ER_PARAGRAPH);
            move("SYNCPOINT", ER_COMMAND);
            p_CICS_FAILURE();
        }
        move(SPACE, CA_FILE_HOLD);
    }

    void p_UPDATES_ON_HOLD() {
        respond(sync(true), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("UPDATES-ON-HOLD", ER_PARAGRAPH);
            move("SYNCPOINT ROLLBACK", ER_COMMAND);
            p_CICS_FAILURE();
        }
        move("H", CA_FILE_HOLD);
        move("E", CA_STATE);
        move(WS_STATE_WAITING, SW_STATE.at(WS_STEP));
        move("BI004E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
        p_END_TASK();
    }

    void p_CHECK_UPDATE_RESP() {
        if (eq(WS_RESP, NORMAL)) {
            // CONTINUE
        } else if (eq(WS_RESP, NOTAUTH) || eq(WS_RESP, INVREQ) || eq(WS_RESP, DISABLED)) {
            p_UPDATES_ON_HOLD();
        } else {
            p_FILE_FAILURE();
        }
    }

    void p_START_ROOM_BROWSE() {
        respond(beginBrowse("BIROM", WS_BROWSE_KEY, 0), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("S", WS_BROWSE_OPEN);
            move("M", WS_BROWSE_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("C", WS_BROWSE_OPEN);
            move("E", WS_BROWSE_STATE);
        } else {
            move("START-ROOM-BROWSE", ER_PARAGRAPH);
            move("STARTBR BIROM", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(WS_BROWSE_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_NEXT_ROOM() {
        respond(fetch("BIROM", WS_BROWSE_KEY, BIROM_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            // CONTINUE
        } else if (eq(WS_RESP, ENDFILE)) {
            move("E", WS_BROWSE_STATE);
        } else {
            move("NEXT-ROOM", ER_PARAGRAPH);
            move("READNEXT BIROM", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(WS_BROWSE_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_END_ROOM_BROWSE() {
        if (eq(WS_BROWSE_OPEN, "S")) {
            respond(endBrowse("BIROM"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("END-ROOM-BROWSE", ER_PARAGRAPH);
                move("ENDBR BIROM", ER_COMMAND);
                move("BIROM", ER_FILE);
                p_FILE_FAILURE();
            }
            move("C", WS_BROWSE_OPEN);
        }
    }

    void p_LOCK_ROOM() {
        respond(read("BIROM", ROM_NUMBER, BIROM_REC, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("LOCK-ROOM", ER_PARAGRAPH);
            move("READ BIROM UPDATE", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(ROM_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("F", WS_RECORD_STATE);
        }
    }

    void p_UNLOCK_ROOM() {
        respond(unlock("BIROM"), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("UNLOCK-ROOM", ER_PARAGRAPH);
            move("UNLOCK BIROM", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(ROM_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_FORMAT_MESSAGE() {
        move(SPACE, ED_VALUES);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_FORMAT_MESSAGE_VALUES() {
        move("M", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_MSG_LINE, WS_MESSAGE);
    }

    void p_CALL_EDIT_SERVICES() {
        edit(BIVCEDIT);
    }

    void p_CICS_FAILURE() {
        move("C", ER_KIND);
        move(WS_RESP, ER_RESP);
        move(WS_RESP2, ER_RESP2);
        p_LEAVE_FOR_ERROR_HANDLER();
    }

    void p_FILE_FAILURE() {
        move("F", ER_KIND);
        move(WS_RESP, ER_RESP);
        move(WS_RESP2, ER_RESP2);
        p_LEAVE_FOR_ERROR_HANDLER();
    }

    void p_LEAVE_FOR_ERROR_HANDLER() {
        move(WS_PROGRAM, ER_PROGRAM);
        move(WS_FUNCTION, ER_FUNCTION);
        move(EIBTRNID, ER_TRANSID);
        move(EIBTRMID, ER_TERMID);
        respond(sync(true), WS_RESP, null);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", ER_ROLLBACK);
        }
        transfer("BIVE00", BIVCERR);
    }
}
