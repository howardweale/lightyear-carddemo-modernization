package inn;

// Availability by room type and handoff to reservation entry.
final class BIVO01 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_PRICER = field(16, 8, "X", 0);
    final Field WS_RESP = field(24, 4, "B8s", 0);
    final Field WS_RESP2 = field(28, 4, "B8s", 0);
    final Field WS_LIMITS = field(32, 7, "X", 0);
    final Field WS_MAX_LINES = field(32, 2, "D2", 0);
    final Field WS_MAX_NIGHTS = field(34, 2, "D2", 0);
    final Field WS_MAX_LEAD_DAYS = field(36, 3, "D3", 0);
    final Field WS_AVAIL_INPUT = field(39, 522, "X", 0);
    final Field AI_ARRIVAL = field(39, 10, "X", 0);
    final Field AI_DEPART = field(49, 10, "X", 0);
    final Field AI_GUESTS = field(59, 1, "X", 0);
    final Field AI_LIST_ARRIVAL = field(60, 8, "D8", 0);
    final Field AI_LIST_DEPART = field(68, 8, "D8", 0);
    final Field AI_LIST_GUESTS = field(76, 1, "D1", 0);
    final Field AI_NIGHTS = field(77, 2, "D2", 0);
    final Field AI_LINE_COUNT = field(79, 2, "D2", 0);
    final Field AI_LINE = field(81, 48, "X", 48);
    final Field AL_SEL = field(81, 1, "X", 48);
    final Field AL_TYPE = field(82, 3, "X", 48);
    final Field AL_DESC = field(85, 30, "X", 48);
    final Field AL_BEDS = field(115, 1, "D1", 48);
    final Field AL_MAXOCC = field(116, 1, "D1", 48);
    final Field AL_RATE = field(117, 4, "P7sv2", 48);
    final Field AL_FREE = field(121, 3, "D3", 48);
    final Field AL_TOTAL = field(124, 5, "P9sv2", 48);
    final Field WS_STAY = field(561, 56, "X", 0);
    final Field WS_BUSINESS_DATE = field(561, 8, "D8", 0);
    final Field WS_BUSINESS_DAY = field(569, 7, "D7", 0);
    final Field WS_ARRIVAL_DATE = field(576, 8, "D8", 0);
    final Field WS_ARRIVAL_DAY = field(584, 7, "D7", 0);
    final Field WS_DEPART_DATE = field(591, 8, "D8", 0);
    final Field WS_DEPART_DAY = field(599, 7, "D7", 0);
    final Field WS_NIGHTS = field(606, 3, "D3", 0);
    final Field WS_GUESTS = field(609, 1, "D1", 0);
    final Field WS_NIGHT_DAY = field(610, 7, "D7", 0);
    final Field WS_COUNTS = field(617, 21, "X", 0);
    final Field WS_LINE = field(617, 2, "D2", 0);
    final Field WS_FREE = field(619, 5, "D5s", 0);
    final Field WS_FREE_LOWEST = field(624, 5, "D5s", 0);
    final Field WS_FREE_TYPES = field(629, 2, "D2", 0);
    final Field WS_MARKED = field(631, 2, "D2", 0);
    final Field WS_MARKED_LINE = field(633, 2, "D2", 0);
    final Field WS_ROOM_TAXRATE = field(635, 3, "P4sv2", 0);
    final Field WS_AVAILABILITY = field(638, 64, "X", 0);
    final Field WS_TYPE_CODE = field(638, 3, "X", 0);
    final Field WS_CAPACITY = field(641, 3, "P5s", 0);
    final Field WS_COVER_FROM = field(644, 7, "D7", 0);
    final Field WS_COVER_TO = field(651, 7, "D7", 0);
    final Field WS_NIGHT_X = field(658, 2, "D2", 0);
    final Field WS_NIGHT_TABLE = field(660, 42, "X", 0);
    final Field WS_NIGHT_BOOKED = field(660, 3, "P5s", 3);
    final Field WS_KEYS = field(702, 20, "X", 0);
    final Field WS_RTY_KEY = field(702, 3, "X", 0);
    final Field WS_P1_KEY = field(705, 6, "X", 0);
    final Field WS_P1_TYPE = field(705, 3, "X", 0);
    final Field WS_P1_NUMBER = field(708, 3, "D3", 0);
    final Field WS_P3_KEY = field(711, 11, "X", 0);
    final Field WS_P3_TYPE = field(711, 3, "X", 0);
    final Field WS_P3_ARRIVAL = field(714, 8, "D8", 0);
    final Field WS_FLAGS = field(722, 16, "X", 0);
    final Field WS_BROWSE_FILE = field(722, 8, "X", 0);
    final Field WS_BROWSE_OPEN = field(730, 1, "X", 0);
    final Field WS_BROWSE_END = field(731, 1, "X", 0);
    final Field WS_TYPES_OPEN = field(732, 1, "X", 0);
    final Field WS_TYPES_END = field(733, 1, "X", 0);
    final Field WS_SEND_MODE = field(734, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(735, 1, "X", 0);
    final Field WS_ERROR_LINE = field(736, 2, "D2", 0);
    final Field WS_EDITS = field(738, 24, "X", 0);
    final Field WS_NIGHTS_EDIT = field(738, 2, "Z9", 0);
    final Field WS_RATE_EDIT = field(740, 9, "ZZ,ZZ9.99", 0);
    final Field WS_FREE_EDIT = field(749, 3, "ZZ9", 0);
    final Field WS_TOTAL_EDIT = field(752, 10, "ZZZ,ZZ9.99", 0);
    final Field WS_DATE_TEXT = field(762, 10, "X", 0);
    final Field WS_MESSAGE = field(772, 79, "X", 0);
    final Field BICTL_REC = field(851, 40, "X", 0);
    final Field CTL_KEY = field(851, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(852, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(860, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(867, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(873, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(874, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(875, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(882, 4, "P7", 0);
    final Field BIRTY_REC = field(891, 48, "X", 0);
    final Field RTY_CODE = field(891, 3, "X", 0);
    final Field RTY_DESC = field(894, 30, "X", 0);
    final Field RTY_BEDS = field(924, 1, "D1", 0);
    final Field RTY_MAXOCC = field(925, 1, "D1", 0);
    final Field RTY_RATE = field(926, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(930, 4, "P7", 0);
    final Field BIROM_REC = field(939, 24, "X", 0);
    final Field ROM_NUMBER = field(939, 3, "D3", 0);
    final Field ROM_P1_KEY = field(942, 6, "X", 0);
    final Field ROM_TYPE = field(942, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(945, 3, "D3", 0);
    final Field ROM_FLOOR = field(948, 1, "D1", 0);
    final Field ROM_STATUS = field(949, 1, "X", 0);
    final Field ROM_HKEEP = field(950, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(951, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(958, 4, "P7", 0);
    final Field BIRSV_REC = field(963, 96, "X", 0);
    final Field RSV_NUMBER = field(963, 7, "D7", 0);
    final Field RSV_P3_KEY = field(970, 11, "X", 0);
    final Field RSV_TYPE = field(970, 3, "X", 0);
    final Field RSV_ARRIVAL = field(973, 8, "D8", 0);
    final Field RSV_P1_KEY = field(981, 21, "X", 0);
    final Field RSV_GUEST = field(981, 6, "D6", 0);
    final Field RSV_P2_KEY = field(987, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(987, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(995, 7, "D7", 0);
    final Field RSV_DEPART = field(1002, 8, "D8", 0);
    final Field RSV_GUESTS = field(1010, 1, "D1", 0);
    final Field RSV_STATUS = field(1011, 1, "X", 0);
    final Field RSV_ROOM = field(1012, 3, "D3", 0);
    final Field RSV_RATE = field(1015, 4, "P7sv2", 0);
    final Field RSV_DISC = field(1019, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(1021, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(1026, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(1034, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(1042, 3, "D3", 0);
    final Field RSV_INVOICED = field(1045, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(1046, 4, "P7", 0);
    final Field BICHG_REC = field(1059, 48, "X", 0);
    final Field CHG_CODE = field(1059, 4, "X", 0);
    final Field CHG_DESC = field(1063, 30, "X", 0);
    final Field CHG_KIND = field(1093, 1, "X", 0);
    final Field CHG_TAXRATE = field(1094, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(1097, 4, "P7", 0);
    final Field BIVCCOMM = field(1107, 1485, "X", 0);
    final Field CA_HEADER = field(1107, 38, "X", 0);
    final Field CA_EYECATCHER = field(1107, 4, "X", 0);
    final Field CA_PROGRAM = field(1111, 8, "X", 0);
    final Field CA_FUNCTION = field(1119, 3, "X", 0);
    final Field CA_SCREEN = field(1122, 5, "X", 0);
    final Field CA_STATE = field(1127, 1, "X", 0);
    final Field CA_ACTION = field(1128, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(1129, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1137, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1138, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1139, 6, "X", 0);
    final Field CA_KEYS = field(1145, 27, "X", 0);
    final Field CA_RES_NO = field(1145, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1152, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1158, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1161, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1164, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1168, 3, "D3", 0);
    final Field CA_FLOOR = field(1171, 1, "D1", 0);
    final Field CA_COUNTERS = field(1172, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1172, 1, "D1", 0);
    final Field CA_COUNTER = field(1173, 22, "X", 22);
    final Field CA_CNT_FILE = field(1173, 8, "X", 22);
    final Field CA_CNT_KEY = field(1181, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1191, 4, "P7", 22);
    final Field CA_LINK = field(1261, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1261, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1264, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1267, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1347, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1350, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1358, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1366, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1367, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1368, 6, "X", 0);
    final Field CA_PAGING = field(1374, 18, "X", 0);
    final Field CA_PAGE_NO = field(1374, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1377, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1378, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1386, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1386, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1388, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1390, 2, "P3", 0);
    final Field CA_INPUT = field(1392, 1200, "X", 0);
    final Field BIVCAUD = field(2592, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2592, 8, "D8", 0);
    final Field AU_TRANSID = field(2600, 4, "X", 0);
    final Field AU_FUNCTION = field(2604, 3, "X", 0);
    final Field AU_ACTION = field(2607, 1, "X", 0);
    final Field AU_FILE = field(2608, 3, "X", 0);
    final Field AU_KEY = field(2611, 10, "X", 0);
    final Field AU_TERMID = field(2621, 4, "X", 0);
    final Field BIVCATTR = field(2672, 34, "X", 0);
    final Field AT_INPUT = field(2672, 10, "X", 0);
    final Field AT_UNPROT = field(2672, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(2673, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(2674, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(2675, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(2676, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(2677, 1, "X", 0);
    final Field AT_NUM = field(2678, 1, "X", 0);
    final Field AT_NUM_FSET = field(2679, 1, "X", 0);
    final Field AT_NUM_BRT = field(2680, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(2681, 1, "X", 0);
    final Field AT_OUTPUT = field(2682, 10, "X", 0);
    final Field AT_PROT = field(2682, 1, "X", 0);
    final Field AT_PROT_FSET = field(2683, 1, "X", 0);
    final Field AT_PROT_BRT = field(2684, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(2685, 1, "X", 0);
    final Field AT_PROT_DRK = field(2686, 1, "X", 0);
    final Field AT_ASKIP = field(2687, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(2688, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(2689, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(2690, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(2691, 1, "X", 0);
    final Field AT_COLORS = field(2692, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(2692, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(2693, 1, "X", 0);
    final Field AT_COLOR_RED = field(2694, 1, "X", 0);
    final Field AT_COLOR_PINK = field(2695, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(2696, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(2697, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(2698, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(2699, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(2700, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(2700, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(2701, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(2702, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(2703, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(2704, 2, "B4s", 0);
    final Field BIVCEDIT = field(2706, 225, "X", 0);
    final Field ED_INPUT = field(2706, 88, "X", 0);
    final Field ED_FUNCTION = field(2706, 1, "X", 0);
    final Field ED_SIGN = field(2707, 1, "X", 0);
    final Field ED_MSG_ID = field(2708, 6, "X", 0);
    final Field ED_VALUES = field(2714, 80, "X", 0);
    final Field ED_VALUE = field(2714, 20, "X", 20);
    final Field ED_FIELDS = field(2794, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2794, 10, "X", 0);
    final Field ED_DATE = field(2804, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2812, 12, "X", 0);
    final Field ED_AMOUNT = field(2824, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2829, 102, "X", 0);
    final Field ED_MSG_LINE = field(2829, 100, "X", 0);
    final Field ED_RC = field(2929, 2, "D2", 0);
    final Field BIVCPRIC = field(2931, 50, "X", 0);
    final Field PR_INPUT = field(2931, 26, "X", 0);
    final Field PR_FUNCTION = field(2931, 1, "X", 0);
    final Field PR_RATE = field(2932, 4, "P7sv2", 0);
    final Field PR_DISC = field(2936, 2, "D2", 0);
    final Field PR_TAXRATE = field(2938, 3, "P4sv2", 0);
    final Field PR_FROM = field(2941, 8, "D8", 0);
    final Field PR_TO = field(2949, 8, "D8", 0);
    final Field PR_OUTPUT = field(2957, 24, "X", 0);
    final Field PR_NIGHTS = field(2957, 2, "D2", 0);
    final Field PR_AMOUNTS = field(2959, 20, "X", 0);
    final Field PR_NET = field(2959, 5, "P9sv2", 0);
    final Field PR_TAX = field(2964, 5, "P9sv2", 0);
    final Field PR_TOTAL = field(2969, 5, "P9sv2", 0);
    final Field PR_FIRST_NET = field(2974, 5, "P9sv2", 0);
    final Field PR_RC = field(2979, 2, "D2", 0);
    final Field BIVCERR = field(2981, 193, "X", 0);
    final Field ER_EYECATCHER = field(2981, 4, "X", 0);
    final Field ER_KIND = field(2985, 1, "X", 0);
    final Field ER_PROGRAM = field(2986, 8, "X", 0);
    final Field ER_PARAGRAPH = field(2994, 30, "X", 0);
    final Field ER_COMMAND = field(3024, 30, "X", 0);
    final Field ER_RESP = field(3054, 8, "D8s", 0);
    final Field ER_RESP2 = field(3062, 8, "D8s", 0);
    final Field ER_FILE = field(3070, 8, "X", 0);
    final Field ER_RIDFLD = field(3078, 10, "X", 0);
    final Field ER_ABCODE = field(3088, 4, "X", 0);
    final Field ER_TRANSID = field(3092, 4, "X", 0);
    final Field ER_TERMID = field(3096, 4, "X", 0);
    final Field ER_FUNCTION = field(3100, 3, "X", 0);
    final Field ER_ROLLBACK = field(3103, 1, "X", 0);
    final Field ER_DETAIL = field(3104, 70, "X", 0);
    final Field BI01AI = field(3174, 1134, "X", 0);
    final Field BI01AO = field(3174, 1134, "X", 0);
    final Field HDDATEO = field(3191, 10, "X", 0);
    final Field ARRIVALL = field(3201, 2, "B4s", 0);
    final Field ARRIVALA = field(3203, 1, "X", 0);
    final Field ARRIVALI = field(3206, 10, "X", 0);
    final Field ARRIVALO = field(3206, 10, "X", 0);
    final Field DEPARTL = field(3216, 2, "B4s", 0);
    final Field DEPARTA = field(3218, 1, "X", 0);
    final Field DEPARTI = field(3221, 10, "X", 0);
    final Field DEPARTO = field(3221, 10, "X", 0);
    final Field GUESTSL = field(3231, 2, "B4s", 0);
    final Field GUESTSA = field(3233, 1, "X", 0);
    final Field GUESTSI = field(3236, 1, "X", 0);
    final Field GUESTSO = field(3236, 1, "X", 0);
    final Field NIGHTSA = field(3239, 1, "X", 0);
    final Field NIGHTSO = field(3242, 2, "X", 0);
    final Field MSGLINEO = field(4229, 79, "X", 0);
    final Field BI01AR = field(3174, 1134, "X", 0);
    final Field MR_LINE = field(3244, 98, "X", 98);
    final Field MR_SEL_L = field(3244, 2, "B4s", 98);
    final Field MR_SEL_A = field(3246, 1, "X", 98);
    final Field MR_SEL = field(3249, 1, "X", 98);
    final Field MR_TYP_L = field(3250, 2, "B4s", 98);
    final Field MR_TYP_A = field(3252, 1, "X", 98);
    final Field MR_TYP = field(3255, 3, "X", 98);
    final Field MR_DSC_L = field(3258, 2, "B4s", 98);
    final Field MR_DSC_A = field(3260, 1, "X", 98);
    final Field MR_DSC = field(3263, 30, "X", 98);
    final Field MR_BED_L = field(3293, 2, "B4s", 98);
    final Field MR_BED_A = field(3295, 1, "X", 98);
    final Field MR_BED = field(3298, 1, "X", 98);
    final Field MR_MAX_L = field(3299, 2, "B4s", 98);
    final Field MR_MAX_A = field(3301, 1, "X", 98);
    final Field MR_MAX = field(3304, 1, "X", 98);
    final Field MR_RAT_L = field(3305, 2, "B4s", 98);
    final Field MR_RAT_A = field(3307, 1, "X", 98);
    final Field MR_RAT = field(3310, 9, "X", 98);
    final Field MR_FRE_L = field(3319, 2, "B4s", 98);
    final Field MR_FRE_A = field(3321, 1, "X", 98);
    final Field MR_FRE = field(3324, 3, "X", 98);
    final Field MR_TOT_L = field(3327, 2, "B4s", 98);
    final Field MR_TOT_A = field(3329, 1, "X", 98);
    final Field MR_TOT = field(3332, 10, "X", 98);
    final Field DFHCOMMAREA = field(4308, 4096, "X", 0);
    final Field EIBCALEN = field(8404, 5, "D5", 0);
    final Field EIBTRMID = field(8409, 4, "X", 0);
    final Field EIBTRNID = field(8413, 4, "X", 0);
    final Field EIBAID = field(8417, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO01() {
        super(8422);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_MAX_LINES, 1);
        zeros(WS_MAX_NIGHTS, 1);
        zeros(WS_MAX_LEAD_DAYS, 1);
        zeros(AI_LIST_ARRIVAL, 1);
        zeros(AI_LIST_DEPART, 1);
        zeros(AI_LIST_GUESTS, 1);
        zeros(AI_NIGHTS, 1);
        zeros(AI_LINE_COUNT, 1);
        zeros(AL_BEDS, 10);
        zeros(AL_MAXOCC, 10);
        zeros(AL_RATE, 10);
        zeros(AL_FREE, 10);
        zeros(AL_TOTAL, 10);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_BUSINESS_DAY, 1);
        zeros(WS_ARRIVAL_DATE, 1);
        zeros(WS_ARRIVAL_DAY, 1);
        zeros(WS_DEPART_DATE, 1);
        zeros(WS_DEPART_DAY, 1);
        zeros(WS_NIGHTS, 1);
        zeros(WS_GUESTS, 1);
        zeros(WS_NIGHT_DAY, 1);
        zeros(WS_LINE, 1);
        zeros(WS_FREE, 1);
        zeros(WS_FREE_LOWEST, 1);
        zeros(WS_FREE_TYPES, 1);
        zeros(WS_MARKED, 1);
        zeros(WS_MARKED_LINE, 1);
        zeros(WS_ROOM_TAXRATE, 1);
        zeros(WS_CAPACITY, 1);
        zeros(WS_COVER_FROM, 1);
        zeros(WS_COVER_TO, 1);
        zeros(WS_NIGHT_X, 1);
        zeros(WS_NIGHT_BOOKED, 14);
        zeros(WS_P1_NUMBER, 1);
        zeros(WS_P3_ARRIVAL, 1);
        zeros(WS_ERROR_LINE, 1);
        zeros(WS_NIGHTS_EDIT, 1);
        zeros(WS_RATE_EDIT, 1);
        zeros(WS_FREE_EDIT, 1);
        zeros(WS_TOTAL_EDIT, 1);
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
        zeros(CHG_TAXRATE, 1);
        zeros(CHG_CHANGE_COUNT, 1);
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
        zeros(ER_RESP, 1);
        zeros(ER_RESP2, 1);
        zeros(EIBCALEN, 1);
        saveDefaults();
        move("BIVO01", WS_PROGRAM);
        move("F01", WS_FUNCTION);
        move("BI01A", WS_SCREEN_ID);
        move("BIVR01", WS_PRICER);
        move(10, WS_MAX_LINES);
        move(14, WS_MAX_NIGHTS);
        move(365, WS_MAX_LEAD_DAYS);
        move("N", WS_BROWSE_OPEN);
        move("N", WS_BROWSE_END);
        move("N", WS_TYPES_OPEN);
        move("N", WS_TYPES_END);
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
        p_AVAILABILITY_MAIN();
    }

    void p_AVAILABILITY_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_AVAILABILITY();
        } else {
            move(CA_INPUT.part(1, WS_AVAIL_INPUT.len), WS_AVAIL_INPUT);
            p_SET_CONTEXT();
            if (eq(EIBAID, "ENTER")) {
                p_SEARCH_AVAILABILITY();
            } else if (eq(EIBAID, "F3")) {
                p_RETURN_TO_MENU();
            } else if (eq(EIBAID, "F6")) {
                p_BOOK_SELECTED_TYPE();
            } else if (eq(EIBAID, "F12")) {
                p_CLEAR_SCREEN();
            } else {
                p_REJECT_KEY();
            }
        }
        p_END_TASK();
    }

    void p_END_TASK() {
        finish("BV01", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV01", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_AVAILABILITY() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        p_SET_CONTEXT();
        initialize(CA_COUNTERS);
        move(SPACE, CA_INPUT);
        p_CLEAR_SCREEN();
    }

    void p_SET_CONTEXT() {
        move(WS_PROGRAM, CA_PROGRAM);
        move(WS_FUNCTION, CA_FUNCTION);
        move(WS_SCREEN_ID, CA_SCREEN);
        move(WS_BUSINESS_DATE, CA_BUSINESS_DATE);
        move(CTL_AUDIT_STATE, CA_AUDIT_STATE);
        move("E", CA_STATE);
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
        move(day(WS_BUSINESS_DATE), WS_BUSINESS_DAY);
    }

    void p_CLEAR_SCREEN() {
        initialize(WS_AVAIL_INPUT);
        move(SPACE, WS_MESSAGE);
        move(SPACE, WS_ERROR_FIELD);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RETURN_TO_MENU() {
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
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
        respond(receive(Maps.BI01A, BI01AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(ARRIVALI, AI_ARRIVAL);
            move(DEPARTI, AI_DEPART);
            move(GUESTSI, AI_GUESTS);
            move(1, WS_LINE);
            while (!((cmp(WS_LINE, AI_LINE_COUNT) > 0))) {
                move(MR_SEL.at(WS_LINE), AL_SEL.at(WS_LINE));
                move(plus(WS_LINE, 1), WS_LINE);
            }
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, AI_ARRIVAL, AI_DEPART, AI_GUESTS);
            move(1, WS_LINE);
            while (!((cmp(WS_LINE, AI_LINE_COUNT) > 0))) {
                move(SPACE, AL_SEL.at(WS_LINE));
                move(plus(WS_LINE, 1), WS_LINE);
            }
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI01A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(AI_ARRIVAL, "_", SPACE, false);
        replace(AI_ARRIVAL, LOW, SPACE, false);
        replace(AI_DEPART, "_", SPACE, false);
        replace(AI_DEPART, LOW, SPACE, false);
        replace(AI_GUESTS, "_", SPACE, false);
        replace(AI_GUESTS, LOW, SPACE, false);
        move(upper(AI_ARRIVAL), AI_ARRIVAL);
        move(upper(AI_DEPART), AI_DEPART);
        move(upper(AI_GUESTS), AI_GUESTS);
        move(1, WS_LINE);
        while (!((cmp(WS_LINE, AI_LINE_COUNT) > 0))) {
            replace(AL_SEL.at(WS_LINE), "_", SPACE, false);
            replace(AL_SEL.at(WS_LINE), LOW, SPACE, false);
            move(upper(AL_SEL.at(WS_LINE)), AL_SEL.at(WS_LINE));
            move(plus(WS_LINE, 1), WS_LINE);
        }
    }

    void p_SEARCH_AVAILABILITY() {
        p_RECEIVE_SCREEN();
        p_CHECK_ARRIVAL();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_DEPARTURE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_GUESTS();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_LIST_ROOM_TYPES();
        } else {
            move(ZERO, AI_LINE_COUNT, AI_NIGHTS);
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_ARRIVAL() {
        move(AI_ARRIVAL, ED_DATE_TEXT);
        move("T", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (!eq(ED_RC, 0)) {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("A", WS_ERROR_FIELD);
        } else {
            move(ED_DATE, WS_ARRIVAL_DATE);
            move(day(WS_ARRIVAL_DATE), WS_ARRIVAL_DAY);
            if ((cmp(WS_ARRIVAL_DAY, WS_BUSINESS_DAY) < 0)) {
                move("BI020E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("A", WS_ERROR_FIELD);
            } else if ((cmp(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY), WS_MAX_LEAD_DAYS) > 0)) {
                move("BI023E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("A", WS_ERROR_FIELD);
            }
        }
    }

    void p_CHECK_DEPARTURE() {
        move(AI_DEPART, ED_DATE_TEXT);
        move("T", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (!eq(ED_RC, 0)) {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("D", WS_ERROR_FIELD);
        } else {
            move(ED_DATE, WS_DEPART_DATE);
            move(day(WS_DEPART_DATE), WS_DEPART_DAY);
            if (!(cmp(WS_DEPART_DAY, WS_ARRIVAL_DAY) > 0)) {
                move("BI021E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("D", WS_ERROR_FIELD);
            } else if ((cmp(minus(WS_DEPART_DAY, WS_ARRIVAL_DAY), WS_MAX_NIGHTS) > 0)) {
                move("BI022E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("D", WS_ERROR_FIELD);
            } else {
                move(minus(WS_DEPART_DAY, WS_ARRIVAL_DAY), WS_NIGHTS);
            }
        }
    }

    void p_CHECK_GUESTS() {
        if (eq(AI_GUESTS, SPACE)) {
            move(ZERO, WS_GUESTS);
        } else if (digits(AI_GUESTS) && !eq(AI_GUESTS, "0")) {
            move(AI_GUESTS, WS_GUESTS);
        } else {
            move("BI024E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        }
    }

    void p_LIST_ROOM_TYPES() {
        move(1, WS_LINE);
        while (!((cmp(WS_LINE, WS_MAX_LINES) > 0))) {
            initialize(AI_LINE.at(WS_LINE));
            move(plus(WS_LINE, 1), WS_LINE);
        }
        move(ZERO, AI_LINE_COUNT, WS_FREE_TYPES);
        move(WS_ARRIVAL_DATE, AI_LIST_ARRIVAL);
        move(WS_DEPART_DATE, AI_LIST_DEPART);
        move(WS_GUESTS, AI_LIST_GUESTS);
        move(WS_NIGHTS, AI_NIGHTS);
        p_READ_ROOM_TAX_RATE();
        move(LOW, WS_RTY_KEY);
        respond(beginBrowse("BIRTY", WS_RTY_KEY, 0), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_TYPES_OPEN);
            move("N", WS_TYPES_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_TYPES_OPEN);
            move("Y", WS_TYPES_END);
        } else {
            move("LIST-ROOM-TYPES", ER_PARAGRAPH);
            move("STARTBR BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_TYPES_END, "Y") || eq(AI_LINE_COUNT, WS_MAX_LINES))) {
            p_READ_NEXT_ROOM_TYPE();
            if (eq(WS_TYPES_END, "N") && !(cmp(RTY_MAXOCC, WS_GUESTS) < 0)) {
                move(plus(AI_LINE_COUNT, 1), AI_LINE_COUNT);
                p_FILL_LINE();
            }
        }
        if (eq(WS_TYPES_OPEN, "Y")) {
            move("BIRTY", WS_BROWSE_FILE);
            p_END_BROWSE();
            move("N", WS_TYPES_OPEN);
        }
        if ((cmp(WS_FREE_TYPES, 0) > 0)) {
            move(AI_NIGHTS, WS_NIGHTS_EDIT);
            move("BI101I", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(trim(WS_NIGHTS_EDIT), ED_VALUE.at(1));
            p_FORMAT_MESSAGE_VALUES();
        } else {
            move("BI102W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_READ_NEXT_ROOM_TYPE() {
        respond(fetch("BIRTY", WS_RTY_KEY, BIRTY_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            // CONTINUE
        } else if (eq(WS_RESP, ENDFILE)) {
            move("Y", WS_TYPES_END);
        } else {
            move("READ-NEXT-ROOM-TYPE", ER_PARAGRAPH);
            move("READNEXT BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(WS_RTY_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_FILL_LINE() {
        move(AI_LINE_COUNT, WS_LINE);
        move(RTY_CODE, AL_TYPE.at(WS_LINE), WS_TYPE_CODE);
        move(RTY_DESC, AL_DESC.at(WS_LINE));
        move(RTY_BEDS, AL_BEDS.at(WS_LINE));
        move(RTY_MAXOCC, AL_MAXOCC.at(WS_LINE));
        move(RTY_RATE, AL_RATE.at(WS_LINE));
        p_COUNT_ROOMS_IN_SERVICE();
        move(WS_CAPACITY, WS_FREE_LOWEST);
        if ((cmp(WS_CAPACITY, ZERO) > 0)) {
            p_COUNT_BOOKED_NIGHTS();
            move(1, WS_NIGHT_X);
            while (!((cmp(WS_NIGHT_X, WS_NIGHTS) > 0))) {
                move(minus(WS_CAPACITY, WS_NIGHT_BOOKED.at(WS_NIGHT_X)), WS_FREE);
                if ((cmp(WS_FREE, WS_FREE_LOWEST) < 0)) {
                    move(WS_FREE, WS_FREE_LOWEST);
                }
                move(plus(WS_NIGHT_X, 1), WS_NIGHT_X);
            }
        }
        if ((cmp(WS_FREE_LOWEST, ZERO) > 0)) {
            move(WS_FREE_LOWEST, AL_FREE.at(WS_LINE));
            p_PRICE_STAY();
            move(plus(WS_FREE_TYPES, 1), WS_FREE_TYPES);
        } else {
            move(ZERO, AL_FREE.at(WS_LINE), AL_TOTAL.at(WS_LINE));
        }
    }

    void p_COUNT_ROOMS_IN_SERVICE() {
        move(ZERO, WS_CAPACITY);
        move(WS_TYPE_CODE, WS_P1_TYPE);
        move(ZERO, WS_P1_NUMBER);
        respond(beginBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.len), WS_RESP, WS_RESP2);
        move("COUNT-ROOMS-IN-SERVICE", ER_PARAGRAPH);
        move("BIROMP1", ER_FILE);
        move(WS_P1_KEY, ER_RIDFLD);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("STARTBR BIROMP1", ER_COMMAND);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIROMP1", WS_P1_KEY, BIROM_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                if (!eq(ROM_TYPE, WS_TYPE_CODE)) {
                    move("Y", WS_BROWSE_END);
                } else {
                    if (eq(ROM_STATUS, "S")) {
                        move(plus(WS_CAPACITY, 1), WS_CAPACITY);
                    }
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("READNEXT BIROMP1", ER_COMMAND);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            move("BIROMP1", WS_BROWSE_FILE);
            p_END_BROWSE();
        }
    }

    void p_COUNT_BOOKED_NIGHTS() {
        initialize(WS_NIGHT_TABLE);
        move(WS_TYPE_CODE, WS_P3_TYPE);
        move(date(minus(WS_ARRIVAL_DAY, 14)), WS_P3_ARRIVAL);
        respond(beginBrowse("BIRSVP3", WS_P3_KEY, 0), WS_RESP, WS_RESP2);
        move("COUNT-BOOKED-NIGHTS", ER_PARAGRAPH);
        move("BIRSVP3", ER_FILE);
        move(WS_P3_KEY, ER_RIDFLD);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("STARTBR BIRSVP3", ER_COMMAND);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIRSVP3", WS_P3_KEY, BIRSV_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL) || eq(WS_RESP, DUPKEY)) {
                if (!eq(RSV_TYPE, WS_TYPE_CODE) || !(cmp(RSV_ARRIVAL, WS_DEPART_DATE) < 0)) {
                    move("Y", WS_BROWSE_END);
                } else {
                    p_COUNT_ONE_STAY();
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("READNEXT BIRSVP3", ER_COMMAND);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            move("BIRSVP3", WS_BROWSE_FILE);
            p_END_BROWSE();
        }
    }

    void p_COUNT_ONE_STAY() {
        if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I"))) {
            move(day(RSV_ARRIVAL), WS_COVER_FROM);
            move(day(RSV_DEPART), WS_COVER_TO);
            if ((cmp(WS_COVER_FROM, WS_ARRIVAL_DAY) < 0)) {
                move(WS_ARRIVAL_DAY, WS_COVER_FROM);
            }
            if ((cmp(WS_COVER_TO, WS_DEPART_DAY) > 0)) {
                move(WS_DEPART_DAY, WS_COVER_TO);
            }
            move(WS_COVER_FROM, WS_NIGHT_DAY);
            while (!(!(cmp(WS_NIGHT_DAY, WS_COVER_TO) < 0))) {
                move(plus(minus(WS_NIGHT_DAY, WS_ARRIVAL_DAY), 1), WS_NIGHT_X);
                move(plus(WS_NIGHT_BOOKED.at(WS_NIGHT_X), 1), WS_NIGHT_BOOKED.at(WS_NIGHT_X));
                move(plus(WS_NIGHT_DAY, 1), WS_NIGHT_DAY);
            }
        }
    }

    void p_PRICE_STAY() {
        initialize(BIVCPRIC);
        move("S", PR_FUNCTION);
        move(RTY_RATE, PR_RATE);
        move(ZERO, PR_DISC);
        move(WS_ROOM_TAXRATE, PR_TAXRATE);
        move(WS_ARRIVAL_DATE, PR_FROM);
        move(WS_DEPART_DATE, PR_TO);
        price(BIVCPRIC);
        if (!eq(PR_RC, 0)) {
            move("PRICE-STAY", ER_PARAGRAPH);
            move("CALL BIVR01", ER_COMMAND);
            move("THE PRICING ROUTINE REJECTED A CHECKED STAY", ER_DETAIL);
            p_LEAVE_FOR_ERROR_HANDLER();
        }
        move(PR_TOTAL, AL_TOTAL.at(WS_LINE));
    }

    void p_READ_ROOM_TAX_RATE() {
        move("ROOM", CHG_CODE);
        respond(read("BICHG", CHG_CODE, BICHG_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-ROOM-TAX-RATE", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        move(CHG_TAXRATE, WS_ROOM_TAXRATE);
    }

    void p_END_BROWSE() {
        respond(endBrowse(WS_BROWSE_FILE), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("END-BROWSE", ER_PARAGRAPH);
            move("ENDBR", ER_COMMAND);
            move(WS_BROWSE_FILE, ER_FILE);
            p_FILE_FAILURE();
        }
        move("N", WS_BROWSE_OPEN);
    }

    void p_BOOK_SELECTED_TYPE() {
        p_RECEIVE_SCREEN();
        move(ZERO, WS_MARKED, WS_MARKED_LINE, WS_ERROR_LINE);
        move(1, WS_LINE);
        while (!((cmp(WS_LINE, AI_LINE_COUNT) > 0) || !eq(WS_ERROR_FIELD, SPACE))) {
            if (eq(AL_SEL.at(WS_LINE), SPACE)) {
                // CONTINUE
            } else if (eq(AL_SEL.at(WS_LINE), "S")) {
                move(plus(WS_MARKED, 1), WS_MARKED);
                if (eq(WS_MARKED_LINE, ZERO)) {
                    move(WS_LINE, WS_MARKED_LINE);
                }
            } else {
                move("BI104E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("S", WS_ERROR_FIELD);
                move(WS_LINE, WS_ERROR_LINE);
            }
            move(plus(WS_LINE, 1), WS_LINE);
        }
        if (eq(WS_ERROR_FIELD, SPACE) && !eq(WS_MARKED, 1)) {
            move("BI103E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("S", WS_ERROR_FIELD);
            move(WS_MARKED_LINE, WS_ERROR_LINE);
            if (eq(WS_ERROR_LINE, ZERO) && (cmp(AI_LINE_COUNT, 0) > 0)) {
                move(1, WS_ERROR_LINE);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(AL_FREE.at(WS_MARKED_LINE), ZERO)) {
                move("BI105E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("S", WS_ERROR_FIELD);
                move(WS_MARKED_LINE, WS_ERROR_LINE);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_START_RESERVATION();
        } else {
            move("D", WS_SEND_MODE);
            p_SEND_SCREEN();
        }
    }

    void p_START_RESERVATION() {
        move(AL_TYPE.at(WS_MARKED_LINE), CA_LINK_TYPE);
        move(AI_LIST_ARRIVAL, CA_LINK_ARRIVAL);
        move(AI_LIST_DEPART, CA_LINK_DEPARTURE);
        move(AI_LIST_GUESTS, CA_LINK_GUESTS);
        move("N", CA_LINK_ACTION);
        move("BI106I", CA_LINK_MSG_ID);
        move(SPACE, CA_RETURN_FUNCTION, CA_INPUT, CA_NEXT_MSG_ID);
        transfer("BIVO02", BIVCCOMM);
        move("START-RESERVATION", ER_PARAGRAPH);
        move("XCTL BIVO02", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_SEND_SCREEN() {
        move(LOW, BI01AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(AI_ARRIVAL, ARRIVALO);
        move(AI_DEPART, DEPARTO);
        move(AI_GUESTS, GUESTSO);
        move(AT_UNPROT_FSET, ARRIVALA, DEPARTA, GUESTSA);
        move(AT_ASKIP, NIGHTSA);
        if (eq(AI_LINE_COUNT, ZERO)) {
            move(SPACE, NIGHTSO);
        } else {
            move(AI_NIGHTS, WS_NIGHTS_EDIT);
            move(WS_NIGHTS_EDIT, NIGHTSO);
        }
        move(1, WS_LINE);
        while (!((cmp(WS_LINE, WS_MAX_LINES) > 0))) {
            if ((cmp(WS_LINE, AI_LINE_COUNT) > 0)) {
                p_SHOW_UNUSED_LINE();
            } else {
                p_SHOW_LINE();
            }
            move(plus(WS_LINE, 1), WS_LINE);
        }
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, ARRIVALA);
            move(AT_CURSOR_LENGTH, ARRIVALL);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            move(AT_UNPROT_BRT_FSET, DEPARTA);
            move(AT_CURSOR_LENGTH, DEPARTL);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            move(AT_UNPROT_BRT_FSET, GUESTSA);
            move(AT_CURSOR_LENGTH, GUESTSL);
        } else if (eq(WS_ERROR_FIELD, "S") && (cmp(WS_ERROR_LINE, ZERO) > 0)) {
            move(AT_UNPROT_BRT_FSET, MR_SEL_A.at(WS_ERROR_LINE));
            move(AT_CURSOR_LENGTH, MR_SEL_L.at(WS_ERROR_LINE));
        } else {
            move(AT_CURSOR_LENGTH, ARRIVALL);
        }
        move(WS_MESSAGE, MSGLINEO);
        move(WS_AVAIL_INPUT, CA_INPUT.part(1, WS_AVAIL_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI01A, BI01AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI01A, BI01AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI01A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SHOW_LINE() {
        move(AL_SEL.at(WS_LINE), MR_SEL.at(WS_LINE));
        move(AL_TYPE.at(WS_LINE), MR_TYP.at(WS_LINE));
        move(AL_DESC.at(WS_LINE), MR_DSC.at(WS_LINE));
        move(AL_BEDS.at(WS_LINE), MR_BED.at(WS_LINE));
        move(AL_MAXOCC.at(WS_LINE), MR_MAX.at(WS_LINE));
        move(AL_RATE.at(WS_LINE), WS_RATE_EDIT);
        move(WS_RATE_EDIT, MR_RAT.at(WS_LINE));
        move(AL_FREE.at(WS_LINE), WS_FREE_EDIT);
        move(WS_FREE_EDIT, MR_FRE.at(WS_LINE));
        if ((cmp(AL_FREE.at(WS_LINE), ZERO) > 0)) {
            move(AL_TOTAL.at(WS_LINE), WS_TOTAL_EDIT);
            move(WS_TOTAL_EDIT, MR_TOT.at(WS_LINE));
        } else {
            move(SPACE, MR_TOT.at(WS_LINE));
        }
        move(AT_UNPROT_FSET, MR_SEL_A.at(WS_LINE));
        move(AT_ASKIP, MR_TYP_A.at(WS_LINE), MR_DSC_A.at(WS_LINE), MR_BED_A.at(WS_LINE), MR_MAX_A.at(WS_LINE), MR_RAT_A.at(WS_LINE), MR_FRE_A.at(WS_LINE), MR_TOT_A.at(WS_LINE));
    }

    void p_SHOW_UNUSED_LINE() {
        move(SPACE, MR_SEL.at(WS_LINE), MR_TYP.at(WS_LINE), MR_DSC.at(WS_LINE), MR_BED.at(WS_LINE), MR_MAX.at(WS_LINE), MR_RAT.at(WS_LINE), MR_FRE.at(WS_LINE), MR_TOT.at(WS_LINE));
        move(AT_ASKIP_DRK, MR_SEL_A.at(WS_LINE), MR_TYP_A.at(WS_LINE), MR_DSC_A.at(WS_LINE), MR_BED_A.at(WS_LINE), MR_MAX_A.at(WS_LINE), MR_RAT_A.at(WS_LINE), MR_FRE_A.at(WS_LINE), MR_TOT_A.at(WS_LINE));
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
