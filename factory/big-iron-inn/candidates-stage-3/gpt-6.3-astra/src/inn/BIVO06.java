package inn;

// Guest maintenance.
final class BIVO06 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_GUEST_INPUT = field(24, 408, "X", 0);
    final Field GM_ACTION = field(24, 1, "X", 0);
    final Field GM_GUESTNO = field(25, 6, "X", 0);
    final Field GM_GUEST = field(31, 194, "X", 0);
    final Field GM_LAST = field(31, 25, "X", 0);
    final Field GM_FIRST = field(56, 20, "X", 0);
    final Field GM_ADDR1 = field(76, 30, "X", 0);
    final Field GM_ADDR2 = field(106, 30, "X", 0);
    final Field GM_CITY = field(136, 20, "X", 0);
    final Field GM_POSTAL = field(156, 10, "X", 0);
    final Field GM_COUNTRY = field(166, 2, "X", 0);
    final Field GM_PHONE = field(168, 16, "X", 0);
    final Field GM_EMAIL = field(184, 40, "X", 0);
    final Field GM_LOYALTY = field(224, 1, "X", 0);
    final Field GM_OPEN = field(225, 3, "X", 0);
    final Field GM_TOTAL = field(228, 3, "X", 0);
    final Field GM_MODE = field(231, 1, "X", 0);
    final Field GM_SHOWN_GUESTNO = field(232, 6, "D6", 0);
    final Field GM_READ_GUEST = field(238, 194, "X", 0);
    final Field WS_SLOT_GST = field(432, 1, "D1", 0);
    final Field WS_VALUES = field(433, 42, "X", 0);
    final Field WS_BUSINESS_DATE = field(433, 8, "D8", 0);
    final Field WS_GUEST_NO = field(441, 6, "D6", 0);
    final Field WS_OPEN_COUNT = field(447, 5, "D5", 0);
    final Field WS_TOTAL_COUNT = field(452, 5, "D5", 0);
    final Field WS_COUNT_EDIT = field(457, 3, "ZZ9", 0);
    final Field WS_SEEN_GST_COUNT = field(460, 7, "D7", 0);
    final Field WS_OLD_COUNT = field(467, 4, "P7", 0);
    final Field WS_NEW_COUNT = field(471, 4, "P7", 0);
    final Field WS_SAVED_STATE = field(475, 1, "X", 0);
    final Field WS_TEXT_CHECK = field(476, 14, "X", 0);
    final Field WS_POS = field(476, 2, "D2", 0);
    final Field WS_LENGTH = field(478, 2, "D2", 0);
    final Field WS_AT_POS = field(480, 2, "D2", 0);
    final Field WS_AT_COUNT = field(482, 2, "D2", 0);
    final Field WS_DOT_COUNT = field(484, 2, "D2", 0);
    final Field WS_SPACE_COUNT = field(486, 2, "D2", 0);
    final Field WS_CHAR = field(488, 1, "X", 0);
    final Field WS_TEXT_FLAG = field(489, 1, "X", 0);
    final Field WS_NUMBER_CHECK = field(490, 19, "X", 0);
    final Field WS_NUM_TEXT = field(490, 7, "X", 0);
    final Field WS_NUM_DIGITS = field(497, 2, "D2", 0);
    final Field WS_NUM_SPACES = field(499, 2, "D2", 0);
    final Field WS_NUM_VALUE = field(501, 7, "D7", 0);
    final Field WS_NUM_FLAG = field(508, 1, "X", 0);
    final Field WS_FLAGS = field(509, 3, "X", 0);
    final Field WS_SEND_MODE = field(509, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(510, 1, "X", 0);
    final Field WS_RECORD_STATE = field(511, 1, "X", 0);
    final Field WS_GUEST_ATTR = field(512, 1, "X", 0);
    final Field WS_AUDIT_ACTION = field(513, 1, "X", 0);
    final Field WS_DATE_TEXT = field(514, 10, "X", 0);
    final Field WS_MESSAGE = field(524, 79, "X", 0);
    final Field WS_BROWSE = field(603, 23, "X", 0);
    final Field WS_P1_KEY = field(603, 21, "X", 0);
    final Field WS_P1_GUEST = field(603, 6, "D6", 0);
    final Field WS_P1_ARRIVAL = field(609, 8, "D8", 0);
    final Field WS_P1_NUMBER = field(617, 7, "D7", 0);
    final Field WS_BROWSE_OPEN = field(624, 1, "X", 0);
    final Field WS_BROWSE_END = field(625, 1, "X", 0);
    final Field BICTL_REC = field(626, 40, "X", 0);
    final Field CTL_KEY = field(626, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(627, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(635, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(642, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(648, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(649, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(650, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(657, 4, "P7", 0);
    final Field BIGST_REC = field(666, 208, "X", 0);
    final Field GST_NUMBER = field(666, 6, "D6", 0);
    final Field GST_LAST = field(672, 25, "X", 0);
    final Field GST_FIRST = field(697, 20, "X", 0);
    final Field GST_ADDR1 = field(717, 30, "X", 0);
    final Field GST_ADDR2 = field(747, 30, "X", 0);
    final Field GST_CITY = field(777, 20, "X", 0);
    final Field GST_POSTAL = field(797, 10, "X", 0);
    final Field GST_COUNTRY = field(807, 2, "X", 0);
    final Field GST_PHONE = field(809, 16, "X", 0);
    final Field GST_EMAIL = field(825, 40, "X", 0);
    final Field GST_LOYALTY = field(865, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(866, 4, "P7", 0);
    final Field BIRSV_REC = field(874, 96, "X", 0);
    final Field RSV_NUMBER = field(874, 7, "D7", 0);
    final Field RSV_P3_KEY = field(881, 11, "X", 0);
    final Field RSV_TYPE = field(881, 3, "X", 0);
    final Field RSV_ARRIVAL = field(884, 8, "D8", 0);
    final Field RSV_P1_KEY = field(892, 21, "X", 0);
    final Field RSV_GUEST = field(892, 6, "D6", 0);
    final Field RSV_P2_KEY = field(898, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(898, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(906, 7, "D7", 0);
    final Field RSV_DEPART = field(913, 8, "D8", 0);
    final Field RSV_GUESTS = field(921, 1, "D1", 0);
    final Field RSV_STATUS = field(922, 1, "X", 0);
    final Field RSV_ROOM = field(923, 3, "D3", 0);
    final Field RSV_RATE = field(926, 4, "P7sv2", 0);
    final Field RSV_DISC = field(930, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(932, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(937, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(945, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(953, 3, "D3", 0);
    final Field RSV_INVOICED = field(956, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(957, 4, "P7", 0);
    final Field BIVCCOMM = field(970, 1485, "X", 0);
    final Field CA_HEADER = field(970, 38, "X", 0);
    final Field CA_EYECATCHER = field(970, 4, "X", 0);
    final Field CA_PROGRAM = field(974, 8, "X", 0);
    final Field CA_FUNCTION = field(982, 3, "X", 0);
    final Field CA_SCREEN = field(985, 5, "X", 0);
    final Field CA_STATE = field(990, 1, "X", 0);
    final Field CA_ACTION = field(991, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(992, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1000, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1001, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1002, 6, "X", 0);
    final Field CA_KEYS = field(1008, 27, "X", 0);
    final Field CA_RES_NO = field(1008, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1015, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1021, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1024, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1027, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1031, 3, "D3", 0);
    final Field CA_FLOOR = field(1034, 1, "D1", 0);
    final Field CA_COUNTERS = field(1035, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1035, 1, "D1", 0);
    final Field CA_COUNTER = field(1036, 22, "X", 22);
    final Field CA_CNT_FILE = field(1036, 8, "X", 22);
    final Field CA_CNT_KEY = field(1044, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1054, 4, "P7", 22);
    final Field CA_LINK = field(1124, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1124, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1127, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1130, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1210, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1213, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1221, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1229, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1230, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1231, 6, "X", 0);
    final Field CA_PAGING = field(1237, 18, "X", 0);
    final Field CA_PAGE_NO = field(1237, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1240, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1241, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1249, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1249, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1251, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1253, 2, "P3", 0);
    final Field CA_INPUT = field(1255, 1200, "X", 0);
    final Field BIVCAUD = field(2455, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2455, 8, "D8", 0);
    final Field AU_TRANSID = field(2463, 4, "X", 0);
    final Field AU_FUNCTION = field(2467, 3, "X", 0);
    final Field AU_ACTION = field(2470, 1, "X", 0);
    final Field AU_FILE = field(2471, 3, "X", 0);
    final Field AU_KEY = field(2474, 10, "X", 0);
    final Field AU_TERMID = field(2484, 4, "X", 0);
    final Field BIVCATTR = field(2535, 34, "X", 0);
    final Field AT_INPUT = field(2535, 10, "X", 0);
    final Field AT_UNPROT = field(2535, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(2536, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(2537, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(2538, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(2539, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(2540, 1, "X", 0);
    final Field AT_NUM = field(2541, 1, "X", 0);
    final Field AT_NUM_FSET = field(2542, 1, "X", 0);
    final Field AT_NUM_BRT = field(2543, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(2544, 1, "X", 0);
    final Field AT_OUTPUT = field(2545, 10, "X", 0);
    final Field AT_PROT = field(2545, 1, "X", 0);
    final Field AT_PROT_FSET = field(2546, 1, "X", 0);
    final Field AT_PROT_BRT = field(2547, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(2548, 1, "X", 0);
    final Field AT_PROT_DRK = field(2549, 1, "X", 0);
    final Field AT_ASKIP = field(2550, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(2551, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(2552, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(2553, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(2554, 1, "X", 0);
    final Field AT_COLORS = field(2555, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(2555, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(2556, 1, "X", 0);
    final Field AT_COLOR_RED = field(2557, 1, "X", 0);
    final Field AT_COLOR_PINK = field(2558, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(2559, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(2560, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(2561, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(2562, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(2563, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(2563, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(2564, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(2565, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(2566, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(2567, 2, "B4s", 0);
    final Field BIVCEDIT = field(2569, 225, "X", 0);
    final Field ED_INPUT = field(2569, 88, "X", 0);
    final Field ED_FUNCTION = field(2569, 1, "X", 0);
    final Field ED_SIGN = field(2570, 1, "X", 0);
    final Field ED_MSG_ID = field(2571, 6, "X", 0);
    final Field ED_VALUES = field(2577, 80, "X", 0);
    final Field ED_VALUE = field(2577, 20, "X", 20);
    final Field ED_FIELDS = field(2657, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2657, 10, "X", 0);
    final Field ED_DATE = field(2667, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2675, 12, "X", 0);
    final Field ED_AMOUNT = field(2687, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2692, 102, "X", 0);
    final Field ED_MSG_LINE = field(2692, 100, "X", 0);
    final Field ED_RC = field(2792, 2, "D2", 0);
    final Field BIVCERR = field(2794, 193, "X", 0);
    final Field ER_EYECATCHER = field(2794, 4, "X", 0);
    final Field ER_KIND = field(2798, 1, "X", 0);
    final Field ER_PROGRAM = field(2799, 8, "X", 0);
    final Field ER_PARAGRAPH = field(2807, 30, "X", 0);
    final Field ER_COMMAND = field(2837, 30, "X", 0);
    final Field ER_RESP = field(2867, 8, "D8s", 0);
    final Field ER_RESP2 = field(2875, 8, "D8s", 0);
    final Field ER_FILE = field(2883, 8, "X", 0);
    final Field ER_RIDFLD = field(2891, 10, "X", 0);
    final Field ER_ABCODE = field(2901, 4, "X", 0);
    final Field ER_TRANSID = field(2905, 4, "X", 0);
    final Field ER_TERMID = field(2909, 4, "X", 0);
    final Field ER_FUNCTION = field(2913, 3, "X", 0);
    final Field ER_ROLLBACK = field(2916, 1, "X", 0);
    final Field ER_DETAIL = field(2917, 70, "X", 0);
    final Field BI06AI = field(2987, 388, "X", 0);
    final Field BI06AO = field(2987, 388, "X", 0);
    final Field HDDATEO = field(3004, 10, "X", 0);
    final Field ACTIONL = field(3014, 2, "B4s", 0);
    final Field ACTIONA = field(3016, 1, "X", 0);
    final Field ACTIONI = field(3019, 1, "X", 0);
    final Field ACTIONO = field(3019, 1, "X", 0);
    final Field GUESTNOL = field(3020, 2, "B4s", 0);
    final Field GUESTNOA = field(3022, 1, "X", 0);
    final Field GUESTNOI = field(3025, 6, "X", 0);
    final Field GUESTNOO = field(3025, 6, "X", 0);
    final Field GLASTL = field(3031, 2, "B4s", 0);
    final Field GLASTA = field(3033, 1, "X", 0);
    final Field GLASTI = field(3036, 25, "X", 0);
    final Field GLASTO = field(3036, 25, "X", 0);
    final Field GFIRSTL = field(3061, 2, "B4s", 0);
    final Field GFIRSTA = field(3063, 1, "X", 0);
    final Field GFIRSTI = field(3066, 20, "X", 0);
    final Field GFIRSTO = field(3066, 20, "X", 0);
    final Field ADDR1L = field(3086, 2, "B4s", 0);
    final Field ADDR1A = field(3088, 1, "X", 0);
    final Field ADDR1I = field(3091, 30, "X", 0);
    final Field ADDR1O = field(3091, 30, "X", 0);
    final Field ADDR2A = field(3123, 1, "X", 0);
    final Field ADDR2I = field(3126, 30, "X", 0);
    final Field ADDR2O = field(3126, 30, "X", 0);
    final Field CITYL = field(3156, 2, "B4s", 0);
    final Field CITYA = field(3158, 1, "X", 0);
    final Field CITYI = field(3161, 20, "X", 0);
    final Field CITYO = field(3161, 20, "X", 0);
    final Field POSTALL = field(3181, 2, "B4s", 0);
    final Field POSTALA = field(3183, 1, "X", 0);
    final Field POSTALI = field(3186, 10, "X", 0);
    final Field POSTALO = field(3186, 10, "X", 0);
    final Field COUNTRYL = field(3196, 2, "B4s", 0);
    final Field COUNTRYA = field(3198, 1, "X", 0);
    final Field COUNTRYI = field(3201, 2, "X", 0);
    final Field COUNTRYO = field(3201, 2, "X", 0);
    final Field PHONEL = field(3203, 2, "B4s", 0);
    final Field PHONEA = field(3205, 1, "X", 0);
    final Field PHONEI = field(3208, 16, "X", 0);
    final Field PHONEO = field(3208, 16, "X", 0);
    final Field EMAILL = field(3224, 2, "B4s", 0);
    final Field EMAILA = field(3226, 1, "X", 0);
    final Field EMAILI = field(3229, 40, "X", 0);
    final Field EMAILO = field(3229, 40, "X", 0);
    final Field LOYALTYL = field(3269, 2, "B4s", 0);
    final Field LOYALTYA = field(3271, 1, "X", 0);
    final Field LOYALTYI = field(3274, 1, "X", 0);
    final Field LOYALTYO = field(3274, 1, "X", 0);
    final Field OPENBKO = field(3280, 3, "X", 0);
    final Field TOTALBKO = field(3288, 3, "X", 0);
    final Field MSGLINEO = field(3296, 79, "X", 0);
    final Field DFHCOMMAREA = field(3375, 4096, "X", 0);
    final Field EIBCALEN = field(7471, 5, "D5", 0);
    final Field EIBTRMID = field(7476, 4, "X", 0);
    final Field EIBTRNID = field(7480, 4, "X", 0);
    final Field EIBAID = field(7484, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO06() {
        super(7489);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(GM_SHOWN_GUESTNO, 1);
        zeros(WS_SLOT_GST, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_GUEST_NO, 1);
        zeros(WS_OPEN_COUNT, 1);
        zeros(WS_TOTAL_COUNT, 1);
        zeros(WS_COUNT_EDIT, 1);
        zeros(WS_SEEN_GST_COUNT, 1);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_POS, 1);
        zeros(WS_LENGTH, 1);
        zeros(WS_AT_POS, 1);
        zeros(WS_AT_COUNT, 1);
        zeros(WS_DOT_COUNT, 1);
        zeros(WS_SPACE_COUNT, 1);
        zeros(WS_NUM_DIGITS, 1);
        zeros(WS_NUM_SPACES, 1);
        zeros(WS_NUM_VALUE, 1);
        zeros(WS_P1_GUEST, 1);
        zeros(WS_P1_ARRIVAL, 1);
        zeros(WS_P1_NUMBER, 1);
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
        move("BIVO06", WS_PROGRAM);
        move("F06", WS_FUNCTION);
        move("BI06A", WS_SCREEN_ID);
        move(1, WS_SLOT_GST);
        move("N", WS_BROWSE_OPEN);
        move("N", WS_BROWSE_END);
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
        p_GUEST_MAIN();
    }

    void p_GUEST_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_GUEST();
        } else {
            move(CA_INPUT.part(1, WS_GUEST_INPUT.len), WS_GUEST_INPUT);
            p_SET_CONTEXT();
            if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
                if (eq(EIBAID, "F3")) {
                    p_RETURN_TO_MENU();
                } else if (eq(EIBAID, "F10")) {
                    p_CONFIRM_UPDATE();
                } else if (eq(EIBAID, "F12")) {
                    p_LEAVE_CONFIRM();
                } else {
                    p_REJECT_KEY();
                }
            } else {
                if (eq(EIBAID, "ENTER")) {
                    p_CHECK_ENTRIES();
                } else if (eq(EIBAID, "F3")) {
                    p_RETURN_TO_MENU();
                } else if (eq(EIBAID, "F10")) {
                    p_NOTHING_TO_CONFIRM();
                } else if (eq(EIBAID, "F12")) {
                    p_CLEAR_SCREEN();
                } else {
                    p_REJECT_KEY();
                }
            }
        }
        p_END_TASK();
    }

    void p_END_TASK() {
        finish("BV06", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV06", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_GUEST() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        p_SET_CONTEXT();
        p_CLEAR_SCREEN();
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

    void p_CLEAR_SCREEN() {
        initialize(WS_GUEST_INPUT);
        move(SPACE, GM_MODE);
        move("E", CA_STATE);
        move(ZERO, CA_GUEST_NO);
        initialize(CA_COUNTERS);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_LEAVE_CONFIRM() {
        move("E", CA_STATE);
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_NOTHING_TO_CONFIRM() {
        p_RECEIVE_SCREEN();
        move("BI019E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_REJECT_KEY() {
        move("BI002E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RECEIVE_SCREEN() {
        respond(receive(Maps.BI06A, BI06AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(ACTIONI, GM_ACTION);
            move(GUESTNOI, GM_GUESTNO);
            move(GLASTI, GM_LAST);
            move(GFIRSTI, GM_FIRST);
            move(ADDR1I, GM_ADDR1);
            move(ADDR2I, GM_ADDR2);
            move(CITYI, GM_CITY);
            move(POSTALI, GM_POSTAL);
            move(COUNTRYI, GM_COUNTRY);
            move(PHONEI, GM_PHONE);
            move(EMAILI, GM_EMAIL);
            move(LOYALTYI, GM_LOYALTY);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, GM_ACTION, GM_GUESTNO, GM_GUEST);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI06A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(GM_ACTION, "_", SPACE, false);
        replace(GM_ACTION, LOW, SPACE, false);
        replace(GM_GUESTNO, "_", SPACE, false);
        replace(GM_GUESTNO, LOW, SPACE, false);
        replace(GM_GUEST, "_", SPACE, false);
        replace(GM_GUEST, LOW, SPACE, false);
        move(upper(GM_ACTION), GM_ACTION);
        move(upper(GM_POSTAL), GM_POSTAL);
        move(upper(GM_COUNTRY), GM_COUNTRY);
        move(upper(GM_PHONE), GM_PHONE);
        move(upper(GM_LOYALTY), GM_LOYALTY);
        move(ltrim(GM_LAST), GM_LAST);
        move(ltrim(GM_FIRST), GM_FIRST);
        move(ltrim(GM_ADDR1), GM_ADDR1);
        move(ltrim(GM_ADDR2), GM_ADDR2);
        move(ltrim(GM_CITY), GM_CITY);
        move(ltrim(GM_POSTAL), GM_POSTAL);
        move(ltrim(GM_COUNTRY), GM_COUNTRY);
        move(ltrim(GM_PHONE), GM_PHONE);
        move(ltrim(GM_EMAIL), GM_EMAIL);
    }

    void p_SEND_SCREEN() {
        move(LOW, BI06AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(GM_ACTION, ACTIONO);
        move(GM_GUESTNO, GUESTNOO);
        move(GM_LAST, GLASTO);
        move(GM_FIRST, GFIRSTO);
        move(GM_ADDR1, ADDR1O);
        move(GM_ADDR2, ADDR2O);
        move(GM_CITY, CITYO);
        move(GM_POSTAL, POSTALO);
        move(GM_COUNTRY, COUNTRYO);
        move(GM_PHONE, PHONEO);
        move(GM_EMAIL, EMAILO);
        move(GM_LOYALTY, LOYALTYO);
        move(GM_OPEN, OPENBKO);
        move(GM_TOTAL, TOTALBKO);
        p_SET_ATTRIBUTES();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_GUEST_INPUT, CA_INPUT.part(1, WS_GUEST_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI06A, BI06AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI06A, BI06AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI06A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SET_ATTRIBUTES() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            move(AT_ASKIP_FSET, ACTIONA, GUESTNOA, WS_GUEST_ATTR);
        } else if (eq(GM_MODE, "S")) {
            move(AT_UNPROT_FSET, ACTIONA, GUESTNOA);
            move(AT_ASKIP_FSET, WS_GUEST_ATTR);
        } else if (eq(GM_MODE, "A")) {
            move(AT_UNPROT_FSET, ACTIONA, WS_GUEST_ATTR);
            move(AT_ASKIP_FSET, GUESTNOA);
        } else {
            move(AT_UNPROT_FSET, ACTIONA, GUESTNOA, WS_GUEST_ATTR);
        }
        move(WS_GUEST_ATTR, GLASTA, GFIRSTA, ADDR1A, ADDR2A, CITYA, POSTALA, COUNTRYA, PHONEA, EMAILA, LOYALTYA);
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, ACTIONA);
            move(AT_CURSOR_LENGTH, ACTIONL);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            move(AT_UNPROT_BRT_FSET, GUESTNOA);
            move(AT_CURSOR_LENGTH, GUESTNOL);
        } else if (eq(WS_ERROR_FIELD, "L")) {
            move(AT_UNPROT_BRT_FSET, GLASTA);
            move(AT_CURSOR_LENGTH, GLASTL);
        } else if (eq(WS_ERROR_FIELD, "F")) {
            move(AT_UNPROT_BRT_FSET, GFIRSTA);
            move(AT_CURSOR_LENGTH, GFIRSTL);
        } else if (eq(WS_ERROR_FIELD, "1")) {
            move(AT_UNPROT_BRT_FSET, ADDR1A);
            move(AT_CURSOR_LENGTH, ADDR1L);
        } else if (eq(WS_ERROR_FIELD, "C")) {
            move(AT_UNPROT_BRT_FSET, CITYA);
            move(AT_CURSOR_LENGTH, CITYL);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            move(AT_UNPROT_BRT_FSET, POSTALA);
            move(AT_CURSOR_LENGTH, POSTALL);
        } else if (eq(WS_ERROR_FIELD, "Y")) {
            move(AT_UNPROT_BRT_FSET, COUNTRYA);
            move(AT_CURSOR_LENGTH, COUNTRYL);
        } else if (eq(WS_ERROR_FIELD, "H")) {
            move(AT_UNPROT_BRT_FSET, PHONEA);
            move(AT_CURSOR_LENGTH, PHONEL);
        } else if (eq(WS_ERROR_FIELD, "E")) {
            move(AT_UNPROT_BRT_FSET, EMAILA);
            move(AT_CURSOR_LENGTH, EMAILL);
        } else if (eq(WS_ERROR_FIELD, "O")) {
            move(AT_UNPROT_BRT_FSET, LOYALTYA);
            move(AT_CURSOR_LENGTH, LOYALTYL);
        } else {
            move(AT_CURSOR_LENGTH, ACTIONL);
        }
    }

    void p_CHECK_ENTRIES() {
        p_RECEIVE_SCREEN();
        if (eq(GM_ACTION, "A")) {
            p_CHECK_ADD();
        } else if (eq(GM_ACTION, "C")) {
            move(GM_GUESTNO, WS_NUM_TEXT);
            p_PARSE_NUMBER();
            if (eq(GM_MODE, "E") && eq(WS_NUM_FLAG, "G") && eq(WS_NUM_VALUE, GM_SHOWN_GUESTNO)) {
                p_CHECK_CHANGE();
            } else {
                p_SHOW_GUEST();
            }
        } else if (eq(GM_ACTION, "D") || eq(GM_ACTION, "I")) {
            p_SHOW_GUEST();
        } else {
            move("BI016E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("A", WS_ERROR_FIELD);
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_ADD() {
        move("A", GM_MODE);
        move(SPACE, GM_GUESTNO, GM_OPEN, GM_TOTAL);
        move(ZERO, GM_SHOWN_GUESTNO, CA_GUEST_NO);
        initialize(CA_COUNTERS);
        p_VALIDATE_GUEST();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("A", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_CHANGE() {
        p_VALIDATE_GUEST();
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            // CONTINUE
        } else if (eq(GM_GUEST, GM_READ_GUEST)) {
            move("BI007I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move("C", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_SHOW_GUEST() {
        move(GM_GUESTNO, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (eq(WS_NUM_FLAG, "E")) {
            p_CLEAR_GUEST();
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else if (eq(WS_NUM_FLAG, "B") || (cmp(WS_NUM_VALUE, 999999) > 0)) {
            p_CLEAR_GUEST();
            move("BI025E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else {
            move(WS_NUM_VALUE, WS_GUEST_NO);
            p_READ_GUEST();
            if (eq(WS_RECORD_STATE, "G")) {
                p_CLEAR_GUEST();
                move(WS_GUEST_NO, GM_GUESTNO);
                move("BI012E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("G", WS_ERROR_FIELD);
            } else {
                p_MOVE_GUEST();
                p_COUNT_RESERVATIONS();
                p_DECIDE_SHOWN_GUEST();
            }
        }
    }

    void p_DECIDE_SHOWN_GUEST() {
        if (eq(GM_ACTION, "C")) {
            move("E", GM_MODE);
            move("BI615I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (eq(GM_ACTION, "D")) {
            move("S", GM_MODE);
            p_TEST_DELETE_RULES();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                move("D", CA_ACTION);
                move("D", CA_STATE);
                move("BI018W", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            }
        } else {
            move("S", GM_MODE);
            move("BI615I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_TEST_DELETE_RULES() {
        if ((cmp(WS_OPEN_COUNT, ZERO) > 0)) {
            move("BI613E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else if ((cmp(WS_TOTAL_COUNT, ZERO) > 0)) {
            move("BI614E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        }
    }

    void p_MOVE_GUEST() {
        move(WS_GUEST_NO, GM_GUESTNO, GM_SHOWN_GUESTNO, CA_GUEST_NO);
        move(GST_LAST, GM_LAST);
        move(GST_FIRST, GM_FIRST);
        move(GST_ADDR1, GM_ADDR1);
        move(GST_ADDR2, GM_ADDR2);
        move(GST_CITY, GM_CITY);
        move(GST_POSTAL, GM_POSTAL);
        move(GST_COUNTRY, GM_COUNTRY);
        move(GST_PHONE, GM_PHONE);
        move(GST_EMAIL, GM_EMAIL);
        move(GST_LOYALTY, GM_LOYALTY);
        move(GM_GUEST, GM_READ_GUEST);
        p_KEEP_GUEST_COUNTER();
    }

    void p_KEEP_GUEST_COUNTER() {
        move(GST_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_GST));
        move("BIGST", CA_CNT_FILE.at(WS_SLOT_GST));
        move(GM_GUESTNO, CA_CNT_KEY.at(WS_SLOT_GST));
        move(1, CA_COUNTER_USED);
    }

    void p_CLEAR_GUEST() {
        move(SPACE, GM_GUEST, GM_OPEN, GM_TOTAL, GM_READ_GUEST);
        move(ZERO, GM_SHOWN_GUESTNO, CA_GUEST_NO);
        move(SPACE, GM_MODE);
        initialize(CA_COUNTERS);
    }

    void p_VALIDATE_GUEST() {
        if (eq(GM_LAST, SPACE)) {
            move("L", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (!letters(GM_LAST.part(1, 1))) {
            move("L", WS_ERROR_FIELD);
            move("BI603E", ED_MSG_ID);
        } else if (eq(GM_FIRST, SPACE)) {
            move("F", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (eq(GM_ADDR1, SPACE)) {
            move("1", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (eq(GM_CITY, SPACE)) {
            move("C", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (eq(GM_POSTAL, SPACE)) {
            move("P", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (!upperLetters(GM_COUNTRY) || eq(GM_COUNTRY.part(1, 1), SPACE) || eq(GM_COUNTRY.part(2, 1), SPACE)) {
            move("Y", WS_ERROR_FIELD);
            move("BI604E", ED_MSG_ID);
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_PHONE();
            if (eq(WS_TEXT_FLAG, "B")) {
                move("H", WS_ERROR_FIELD);
                move("BI605E", ED_MSG_ID);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_EMAIL();
            if (eq(WS_TEXT_FLAG, "B")) {
                move("E", WS_ERROR_FIELD);
                move("BI606E", ED_MSG_ID);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(GM_LOYALTY, SPACE)) {
                move("N", GM_LOYALTY);
            }
            if (!eq(GM_LOYALTY, "N") && !eq(GM_LOYALTY, "S") && !eq(GM_LOYALTY, "G")) {
                move("O", WS_ERROR_FIELD);
                move("BI607E", ED_MSG_ID);
            }
        }
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_PHONE() {
        move("G", WS_TEXT_FLAG);
        move(1, WS_POS);
        while (!((cmp(WS_POS, GM_PHONE.len) > 0))) {
            move(GM_PHONE.part(WS_POS, 1), WS_CHAR);
            if (!((cmp(WS_CHAR, "0") >= 0 && cmp(WS_CHAR, "9") <= 0) || eq(WS_CHAR, " ") || eq(WS_CHAR, "+") || eq(WS_CHAR, "-") || eq(WS_CHAR, "(") || eq(WS_CHAR, ")"))) {
                move("B", WS_TEXT_FLAG);
            }
            move(plus(WS_POS, 1), WS_POS);
        }
    }

    void p_CHECK_EMAIL() {
        move("G", WS_TEXT_FLAG);
        if (!eq(GM_EMAIL, SPACE)) {
            move(GM_EMAIL.len, WS_LENGTH);
            while (!(!eq(GM_EMAIL.part(WS_LENGTH, 1), SPACE))) {
                move(plus(WS_LENGTH, -1), WS_LENGTH);
            }
            move(ZERO, WS_AT_COUNT, WS_SPACE_COUNT, WS_AT_POS);
            tally(WS_AT_COUNT, GM_EMAIL.part(1, WS_LENGTH), "ALL", "@");
            tally(WS_SPACE_COUNT, GM_EMAIL.part(1, WS_LENGTH), "ALL", SPACE);
            move(1, WS_POS);
            while (!((cmp(WS_POS, WS_LENGTH) > 0) || (cmp(WS_AT_POS, ZERO) > 0))) {
                if (eq(GM_EMAIL.part(WS_POS, 1), "@")) {
                    move(WS_POS, WS_AT_POS);
                }
                move(plus(WS_POS, 1), WS_POS);
            }
            if (!eq(WS_AT_COUNT, 1) || !eq(WS_SPACE_COUNT, ZERO) || eq(WS_AT_POS, 1) || eq(WS_AT_POS, WS_LENGTH)) {
                move("B", WS_TEXT_FLAG);
            } else if (eq(GM_EMAIL.part(plus(WS_AT_POS, 1), 1), ".") || eq(GM_EMAIL.part(WS_LENGTH, 1), ".")) {
                move("B", WS_TEXT_FLAG);
            } else {
                move(ZERO, WS_DOT_COUNT);
                tally(WS_DOT_COUNT, GM_EMAIL.part(plus(WS_AT_POS, 1), minus(WS_LENGTH, WS_AT_POS)), "ALL", ".");
                if (eq(WS_DOT_COUNT, ZERO)) {
                    move("B", WS_TEXT_FLAG);
                }
            }
        }
    }

    void p_COUNT_RESERVATIONS() {
        move(ZERO, WS_OPEN_COUNT, WS_TOTAL_COUNT);
        move(WS_GUEST_NO, WS_P1_GUEST);
        move(ZERO, WS_P1_ARRIVAL, WS_P1_NUMBER);
        respond(beginBrowse("BIRSVP1", WS_P1_KEY, WS_P1_GUEST.len), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("COUNT-RESERVATIONS", ER_PARAGRAPH);
            move("STARTBR BIRSVP1", ER_COMMAND);
            move("BIRSVP1", ER_FILE);
            move(WS_P1_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIRSVP1", WS_P1_KEY, BIRSV_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                if (!eq(RSV_GUEST, WS_GUEST_NO)) {
                    move("Y", WS_BROWSE_END);
                } else {
                    move(plus(WS_TOTAL_COUNT, 1), WS_TOTAL_COUNT);
                    if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I"))) {
                        move(plus(WS_OPEN_COUNT, 1), WS_OPEN_COUNT);
                    }
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("COUNT-RESERVATIONS", ER_PARAGRAPH);
                move("READNEXT BIRSVP1", ER_COMMAND);
                move("BIRSVP1", ER_FILE);
                move(WS_P1_KEY, ER_RIDFLD);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse("BIRSVP1"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("COUNT-RESERVATIONS", ER_PARAGRAPH);
                move("ENDBR BIRSVP1", ER_COMMAND);
                move("BIRSVP1", ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
        p_SHOW_COUNTS();
    }

    void p_SHOW_COUNTS() {
        move(WS_OPEN_COUNT, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, GM_OPEN);
        move(WS_TOTAL_COUNT, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, GM_TOTAL);
    }

    void p_CONFIRM_UPDATE() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move(CA_STATE, WS_SAVED_STATE);
            move("E", CA_STATE);
            if (eq(CA_ACTION, "A")) {
                p_APPLY_ADD();
            } else if (eq(CA_ACTION, "C")) {
                p_APPLY_CHANGE();
            } else {
                p_APPLY_DELETE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_APPLY_ADD() {
        p_LOCK_CONTROL();
        if (eq(CTL_AUDIT_STATE, "R")) {
            p_ROLL_BACK();
            move(WS_SAVED_STATE, CA_STATE);
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move(CTL_NEXT_GUESTNO, WS_GUEST_NO);
            move(SPACE, BIGST_REC);
            p_MOVE_GUEST_FIELDS();
            move(ZERO, GST_CHANGE_COUNT);
            respond(write("BIGST", GST_NUMBER, BIGST_REC), WS_RESP, WS_RESP2);
            move("APPLY-ADD", ER_PARAGRAPH);
            move("WRITE BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move(plus(CTL_NEXT_GUESTNO, 1), CTL_NEXT_GUESTNO);
            move(CTL_CHANGE_COUNT, WS_OLD_COUNT);
            p_NEXT_COUNT();
            move(WS_NEW_COUNT, CTL_CHANGE_COUNT);
            respond(rewrite("BICTL", BICTL_REC), WS_RESP, WS_RESP2);
            move("REWRITE BICTL", ER_COMMAND);
            move("BICTL", ER_FILE);
            move(CTL_KEY, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("A", WS_AUDIT_ACTION);
            p_WRITE_AUDIT();
            p_COMMIT_UPDATE();
            p_MOVE_SAVED_GUEST();
            move(ZERO, WS_OPEN_COUNT, WS_TOTAL_COUNT);
            p_SHOW_COUNTS();
            move("BI609I", ED_MSG_ID);
            p_FORMAT_GUEST_MESSAGE();
        }
    }

    void p_APPLY_CHANGE() {
        p_LOCK_CURRENT_GUEST();
        if (eq(WS_RECORD_STATE, "F")) {
            p_MOVE_GUEST_FIELDS();
            move(GST_CHANGE_COUNT, WS_OLD_COUNT);
            p_NEXT_COUNT();
            move(WS_NEW_COUNT, GST_CHANGE_COUNT);
            respond(rewrite("BIGST", BIGST_REC), WS_RESP, WS_RESP2);
            move("APPLY-CHANGE", ER_PARAGRAPH);
            move("REWRITE BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("C", WS_AUDIT_ACTION);
            p_WRITE_AUDIT();
            p_COMMIT_UPDATE();
            p_MOVE_SAVED_GUEST();
            move("BI610I", ED_MSG_ID);
            p_FORMAT_GUEST_MESSAGE();
        }
    }

    void p_APPLY_DELETE() {
        p_LOCK_CURRENT_GUEST();
        if (eq(WS_RECORD_STATE, "F")) {
            p_COUNT_RESERVATIONS();
            p_TEST_DELETE_RULES();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                respond(delete("BIGST"), WS_RESP, WS_RESP2);
                move("APPLY-DELETE", ER_PARAGRAPH);
                move("DELETE BIGST", ER_COMMAND);
                move("BIGST", ER_FILE);
                move(WS_GUEST_NO, ER_RIDFLD);
                p_CHECK_UPDATE_RESP();
                move("D", WS_AUDIT_ACTION);
                p_WRITE_AUDIT();
                p_COMMIT_UPDATE();
                p_CLEAR_GUEST();
                move("BI612I", ED_MSG_ID);
                p_FORMAT_GUEST_MESSAGE();
            } else {
                p_ROLL_BACK();
            }
        }
    }

    void p_LOCK_CURRENT_GUEST() {
        move(CA_GUEST_NO, WS_GUEST_NO);
        move(CA_CNT_VALUE.at(WS_SLOT_GST), WS_SEEN_GST_COUNT);
        p_LOCK_GUEST();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_GUEST_GONE();
        } else if (!eq(GST_CHANGE_COUNT, WS_SEEN_GST_COUNT)) {
            p_SHOW_CHANGED_GUEST();
            move("G", WS_RECORD_STATE);
        }
    }

    void p_SHOW_GUEST_GONE() {
        p_ROLL_BACK();
        p_CLEAR_GUEST();
        move("BI010E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("G", WS_ERROR_FIELD);
    }

    void p_SHOW_CHANGED_GUEST() {
        p_ROLL_BACK();
        p_MOVE_GUEST();
        p_COUNT_RESERVATIONS();
        if (eq(CA_ACTION, "C")) {
            move("E", GM_MODE);
        } else {
            move("S", GM_MODE);
        }
        move("BI005E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
    }

    void p_MOVE_SAVED_GUEST() {
        move(WS_GUEST_NO, GM_GUESTNO, GM_SHOWN_GUESTNO, CA_GUEST_NO);
        move(GM_GUEST, GM_READ_GUEST);
        p_KEEP_GUEST_COUNTER();
        move("E", GM_MODE);
    }

    void p_MOVE_GUEST_FIELDS() {
        move(WS_GUEST_NO, GST_NUMBER);
        move(GM_LAST, GST_LAST);
        move(GM_FIRST, GST_FIRST);
        move(GM_ADDR1, GST_ADDR1);
        move(GM_ADDR2, GST_ADDR2);
        move(GM_CITY, GST_CITY);
        move(GM_POSTAL, GST_POSTAL);
        move(GM_COUNTRY, GST_COUNTRY);
        move(GM_PHONE, GST_PHONE);
        move(GM_EMAIL, GST_EMAIL);
        move(GM_LOYALTY, GST_LOYALTY);
    }

    void p_FORMAT_GUEST_MESSAGE() {
        move(SPACE, ED_VALUES);
        move(WS_GUEST_NO, GM_GUESTNO);
        move(GM_GUESTNO, ED_VALUE.at(1));
        p_FORMAT_MESSAGE_VALUES();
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
        move(WS_AUDIT_ACTION, AU_ACTION);
        move("GST", AU_FILE);
        move(WS_GUEST_NO, AU_KEY);
        move(EIBTRMID, AU_TERMID);
        respond(audit(BIVCAUD), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("WRITE-AUDIT", ER_PARAGRAPH);
            move("WRITEQ TD BVAU", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_COMMIT_UPDATE() {
        respond(sync(false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("COMMIT-UPDATE", ER_PARAGRAPH);
            move("SYNCPOINT", ER_COMMAND);
            p_CICS_FAILURE();
        }
        move(SPACE, CA_FILE_HOLD);
    }

    void p_ROLL_BACK() {
        respond(sync(true), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("ROLL-BACK", ER_PARAGRAPH);
            move("SYNCPOINT ROLLBACK", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_UPDATES_ON_HOLD() {
        p_ROLL_BACK();
        move("H", CA_FILE_HOLD);
        move(WS_SAVED_STATE, CA_STATE);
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

    void p_READ_GUEST() {
        move(WS_GUEST_NO, GST_NUMBER);
        respond(read("BIGST", GST_NUMBER, BIGST_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-GUEST", ER_PARAGRAPH);
            move("READ BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_LOCK_GUEST() {
        move(WS_GUEST_NO, GST_NUMBER);
        respond(read("BIGST", GST_NUMBER, BIGST_REC, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("LOCK-GUEST", ER_PARAGRAPH);
            move("READ BIGST UPDATE", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("F", WS_RECORD_STATE);
        }
    }

    void p_LOCK_CONTROL() {
        move(1, CTL_KEY);
        respond(read("BICTL", CTL_KEY, BICTL_REC, true), WS_RESP, WS_RESP2);
        move("LOCK-CONTROL", ER_PARAGRAPH);
        move("READ BICTL UPDATE", ER_COMMAND);
        move("BICTL", ER_FILE);
        move(CTL_KEY, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
    }

    void p_PARSE_NUMBER() {
        move(trim(WS_NUM_TEXT), WS_NUM_TEXT);
        move(ZERO, WS_NUM_DIGITS, WS_NUM_SPACES, WS_NUM_VALUE);
        tally(WS_NUM_DIGITS, WS_NUM_TEXT, "CHARACTERS", SPACE);
        tally(WS_NUM_SPACES, WS_NUM_TEXT, "ALL", SPACE);
        if (eq(WS_NUM_DIGITS, ZERO)) {
            move("E", WS_NUM_FLAG);
        } else if (!eq(plus(WS_NUM_DIGITS, WS_NUM_SPACES), WS_NUM_TEXT.len)) {
            move("B", WS_NUM_FLAG);
        } else if (!digits(WS_NUM_TEXT.part(1, WS_NUM_DIGITS))) {
            move("B", WS_NUM_FLAG);
        } else {
            move("G", WS_NUM_FLAG);
            move(numval(WS_NUM_TEXT.part(1, WS_NUM_DIGITS)), WS_NUM_VALUE);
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
