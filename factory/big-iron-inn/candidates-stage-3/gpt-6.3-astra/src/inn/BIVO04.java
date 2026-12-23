package inn;

// Room selection and check-in.
final class BIVO04 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_FREE_LIMIT = field(24, 2, "D2", 0);
    final Field WS_CHECKIN_INPUT = field(26, 210, "X", 0);
    final Field CK_FIELDS = field(26, 10, "X", 0);
    final Field CK_RESNO = field(26, 7, "X", 0);
    final Field CK_ROOM = field(33, 3, "X", 0);
    final Field CK_SHOWN = field(36, 192, "X", 0);
    final Field CK_GNAME = field(36, 46, "X", 0);
    final Field CK_TYPE = field(82, 3, "X", 0);
    final Field CK_TDESC = field(85, 30, "X", 0);
    final Field CK_ARRIVAL = field(115, 10, "X", 0);
    final Field CK_DEPART = field(125, 10, "X", 0);
    final Field CK_GUESTS = field(135, 1, "X", 0);
    final Field CK_NIGHTS = field(136, 2, "X", 0);
    final Field CK_STATUS = field(138, 11, "X", 0);
    final Field CK_FREE = field(149, 79, "X", 0);
    final Field CK_MODE = field(228, 1, "X", 0);
    final Field CK_SHOWN_RESNO = field(229, 7, "D7", 0);
    final Field WS_SLOTS = field(236, 2, "X", 0);
    final Field WS_SLOT_RSV = field(236, 1, "D1", 0);
    final Field WS_SLOT_ROM = field(237, 1, "D1", 0);
    final Field WS_STATUS_TABLE = field(238, 60, "X", 0);
    final Field WS_STATUS_NAMES = field(238, 60, "X", 0);
    final Field WS_STATUS_ENTRY = field(238, 12, "X", 12);
    final Field WS_STATUS_CODE = field(238, 1, "X", 12);
    final Field WS_STATUS_NAME = field(239, 11, "X", 12);
    final Field WS_VALUES = field(298, 60, "X", 0);
    final Field WS_BUSINESS_DATE = field(298, 8, "D8", 0);
    final Field WS_RES_NO = field(306, 7, "D7", 0);
    final Field WS_ROOM_NO = field(313, 3, "D3", 0);
    final Field WS_NIGHTS = field(316, 7, "D7s", 0);
    final Field WS_FREE_COUNT = field(323, 2, "D2", 0);
    final Field WS_FREE_FIRST = field(325, 3, "D3", 0);
    final Field WS_FREE_PTR = field(328, 3, "D3", 0);
    final Field WS_ROOM_EDIT = field(331, 3, "D3", 0);
    final Field WS_NIGHTS_EDIT = field(334, 2, "Z9", 0);
    final Field WS_SEEN_RSV_COUNT = field(336, 7, "D7", 0);
    final Field WS_SEEN_ROM_COUNT = field(343, 7, "D7", 0);
    final Field WS_OLD_COUNT = field(350, 4, "P7", 0);
    final Field WS_NEW_COUNT = field(354, 4, "P7", 0);
    final Field WS_DATE_FORMAT = field(358, 18, "X", 0);
    final Field WS_DATE_NUMBER = field(358, 8, "D8", 0);
    final Field WS_DATE_PARTS = field(358, 8, "X", 0);
    final Field WS_DATE_YEAR = field(358, 4, "X", 0);
    final Field WS_DATE_MONTH = field(362, 2, "X", 0);
    final Field WS_DATE_DAY = field(364, 2, "X", 0);
    final Field WS_DATE_SHOWN = field(366, 10, "X", 0);
    final Field WS_NUMBER_CHECK = field(376, 19, "X", 0);
    final Field WS_NUM_TEXT = field(376, 7, "X", 0);
    final Field WS_NUM_DIGITS = field(383, 2, "D2", 0);
    final Field WS_NUM_SPACES = field(385, 2, "D2", 0);
    final Field WS_NUM_VALUE = field(387, 7, "D7", 0);
    final Field WS_NUM_FLAG = field(394, 1, "X", 0);
    final Field WS_FLAGS = field(395, 4, "X", 0);
    final Field WS_SEND_MODE = field(395, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(396, 1, "X", 0);
    final Field WS_RECORD_STATE = field(397, 1, "X", 0);
    final Field WS_ROOM_STATE = field(398, 1, "X", 0);
    final Field WS_DATE_TEXT = field(399, 10, "X", 0);
    final Field WS_MESSAGE = field(409, 79, "X", 0);
    final Field WS_BROWSE = field(488, 8, "X", 0);
    final Field WS_P1_KEY = field(488, 6, "X", 0);
    final Field WS_P1_TYPE = field(488, 3, "X", 0);
    final Field WS_P1_NUMBER = field(491, 3, "D3", 0);
    final Field WS_BROWSE_OPEN = field(494, 1, "X", 0);
    final Field WS_BROWSE_END = field(495, 1, "X", 0);
    final Field BICTL_REC = field(496, 40, "X", 0);
    final Field CTL_KEY = field(496, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(497, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(505, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(512, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(518, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(519, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(520, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(527, 4, "P7", 0);
    final Field BIRSV_REC = field(536, 96, "X", 0);
    final Field RSV_NUMBER = field(536, 7, "D7", 0);
    final Field RSV_P3_KEY = field(543, 11, "X", 0);
    final Field RSV_TYPE = field(543, 3, "X", 0);
    final Field RSV_ARRIVAL = field(546, 8, "D8", 0);
    final Field RSV_P1_KEY = field(554, 21, "X", 0);
    final Field RSV_GUEST = field(554, 6, "D6", 0);
    final Field RSV_P2_KEY = field(560, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(560, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(568, 7, "D7", 0);
    final Field RSV_DEPART = field(575, 8, "D8", 0);
    final Field RSV_GUESTS = field(583, 1, "D1", 0);
    final Field RSV_STATUS = field(584, 1, "X", 0);
    final Field RSV_ROOM = field(585, 3, "D3", 0);
    final Field RSV_RATE = field(588, 4, "P7sv2", 0);
    final Field RSV_DISC = field(592, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(594, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(599, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(607, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(615, 3, "D3", 0);
    final Field RSV_INVOICED = field(618, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(619, 4, "P7", 0);
    final Field BIGST_REC = field(632, 208, "X", 0);
    final Field GST_NUMBER = field(632, 6, "D6", 0);
    final Field GST_LAST = field(638, 25, "X", 0);
    final Field GST_FIRST = field(663, 20, "X", 0);
    final Field GST_ADDR1 = field(683, 30, "X", 0);
    final Field GST_ADDR2 = field(713, 30, "X", 0);
    final Field GST_CITY = field(743, 20, "X", 0);
    final Field GST_POSTAL = field(763, 10, "X", 0);
    final Field GST_COUNTRY = field(773, 2, "X", 0);
    final Field GST_PHONE = field(775, 16, "X", 0);
    final Field GST_EMAIL = field(791, 40, "X", 0);
    final Field GST_LOYALTY = field(831, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(832, 4, "P7", 0);
    final Field BIRTY_REC = field(840, 48, "X", 0);
    final Field RTY_CODE = field(840, 3, "X", 0);
    final Field RTY_DESC = field(843, 30, "X", 0);
    final Field RTY_BEDS = field(873, 1, "D1", 0);
    final Field RTY_MAXOCC = field(874, 1, "D1", 0);
    final Field RTY_RATE = field(875, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(879, 4, "P7", 0);
    final Field BIROM_REC = field(888, 24, "X", 0);
    final Field ROM_NUMBER = field(888, 3, "D3", 0);
    final Field ROM_P1_KEY = field(891, 6, "X", 0);
    final Field ROM_TYPE = field(891, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(894, 3, "D3", 0);
    final Field ROM_FLOOR = field(897, 1, "D1", 0);
    final Field ROM_STATUS = field(898, 1, "X", 0);
    final Field ROM_HKEEP = field(899, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(900, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(907, 4, "P7", 0);
    final Field BIVCCOMM = field(912, 1485, "X", 0);
    final Field CA_HEADER = field(912, 38, "X", 0);
    final Field CA_EYECATCHER = field(912, 4, "X", 0);
    final Field CA_PROGRAM = field(916, 8, "X", 0);
    final Field CA_FUNCTION = field(924, 3, "X", 0);
    final Field CA_SCREEN = field(927, 5, "X", 0);
    final Field CA_STATE = field(932, 1, "X", 0);
    final Field CA_ACTION = field(933, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(934, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(942, 1, "X", 0);
    final Field CA_FILE_HOLD = field(943, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(944, 6, "X", 0);
    final Field CA_KEYS = field(950, 27, "X", 0);
    final Field CA_RES_NO = field(950, 7, "D7", 0);
    final Field CA_GUEST_NO = field(957, 6, "D6", 0);
    final Field CA_ROOM_NO = field(963, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(966, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(969, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(973, 3, "D3", 0);
    final Field CA_FLOOR = field(976, 1, "D1", 0);
    final Field CA_COUNTERS = field(977, 89, "X", 0);
    final Field CA_COUNTER_USED = field(977, 1, "D1", 0);
    final Field CA_COUNTER = field(978, 22, "X", 22);
    final Field CA_CNT_FILE = field(978, 8, "X", 22);
    final Field CA_CNT_KEY = field(986, 10, "X", 22);
    final Field CA_CNT_VALUE = field(996, 4, "P7", 22);
    final Field CA_LINK = field(1066, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1066, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1069, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1072, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1152, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1155, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1163, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1171, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1172, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1173, 6, "X", 0);
    final Field CA_PAGING = field(1179, 18, "X", 0);
    final Field CA_PAGE_NO = field(1179, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1182, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1183, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1191, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1191, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1193, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1195, 2, "P3", 0);
    final Field CA_INPUT = field(1197, 1200, "X", 0);
    final Field BIVCAUD = field(2397, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2397, 8, "D8", 0);
    final Field AU_TRANSID = field(2405, 4, "X", 0);
    final Field AU_FUNCTION = field(2409, 3, "X", 0);
    final Field AU_ACTION = field(2412, 1, "X", 0);
    final Field AU_FILE = field(2413, 3, "X", 0);
    final Field AU_KEY = field(2416, 10, "X", 0);
    final Field AU_TERMID = field(2426, 4, "X", 0);
    final Field BIVCATTR = field(2477, 34, "X", 0);
    final Field AT_INPUT = field(2477, 10, "X", 0);
    final Field AT_UNPROT = field(2477, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(2478, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(2479, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(2480, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(2481, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(2482, 1, "X", 0);
    final Field AT_NUM = field(2483, 1, "X", 0);
    final Field AT_NUM_FSET = field(2484, 1, "X", 0);
    final Field AT_NUM_BRT = field(2485, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(2486, 1, "X", 0);
    final Field AT_OUTPUT = field(2487, 10, "X", 0);
    final Field AT_PROT = field(2487, 1, "X", 0);
    final Field AT_PROT_FSET = field(2488, 1, "X", 0);
    final Field AT_PROT_BRT = field(2489, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(2490, 1, "X", 0);
    final Field AT_PROT_DRK = field(2491, 1, "X", 0);
    final Field AT_ASKIP = field(2492, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(2493, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(2494, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(2495, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(2496, 1, "X", 0);
    final Field AT_COLORS = field(2497, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(2497, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(2498, 1, "X", 0);
    final Field AT_COLOR_RED = field(2499, 1, "X", 0);
    final Field AT_COLOR_PINK = field(2500, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(2501, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(2502, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(2503, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(2504, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(2505, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(2505, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(2506, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(2507, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(2508, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(2509, 2, "B4s", 0);
    final Field BIVCEDIT = field(2511, 225, "X", 0);
    final Field ED_INPUT = field(2511, 88, "X", 0);
    final Field ED_FUNCTION = field(2511, 1, "X", 0);
    final Field ED_SIGN = field(2512, 1, "X", 0);
    final Field ED_MSG_ID = field(2513, 6, "X", 0);
    final Field ED_VALUES = field(2519, 80, "X", 0);
    final Field ED_VALUE = field(2519, 20, "X", 20);
    final Field ED_FIELDS = field(2599, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2599, 10, "X", 0);
    final Field ED_DATE = field(2609, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2617, 12, "X", 0);
    final Field ED_AMOUNT = field(2629, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2634, 102, "X", 0);
    final Field ED_MSG_LINE = field(2634, 100, "X", 0);
    final Field ED_RC = field(2734, 2, "D2", 0);
    final Field BIVCERR = field(2736, 193, "X", 0);
    final Field ER_EYECATCHER = field(2736, 4, "X", 0);
    final Field ER_KIND = field(2740, 1, "X", 0);
    final Field ER_PROGRAM = field(2741, 8, "X", 0);
    final Field ER_PARAGRAPH = field(2749, 30, "X", 0);
    final Field ER_COMMAND = field(2779, 30, "X", 0);
    final Field ER_RESP = field(2809, 8, "D8s", 0);
    final Field ER_RESP2 = field(2817, 8, "D8s", 0);
    final Field ER_FILE = field(2825, 8, "X", 0);
    final Field ER_RIDFLD = field(2833, 10, "X", 0);
    final Field ER_ABCODE = field(2843, 4, "X", 0);
    final Field ER_TRANSID = field(2847, 4, "X", 0);
    final Field ER_TERMID = field(2851, 4, "X", 0);
    final Field ER_FUNCTION = field(2855, 3, "X", 0);
    final Field ER_ROLLBACK = field(2858, 1, "X", 0);
    final Field ER_DETAIL = field(2859, 70, "X", 0);
    final Field BI04AI = field(2929, 368, "X", 0);
    final Field BI04AO = field(2929, 368, "X", 0);
    final Field HDDATEO = field(2946, 10, "X", 0);
    final Field RESNOL = field(2956, 2, "B4s", 0);
    final Field RESNOA = field(2958, 1, "X", 0);
    final Field RESNOI = field(2961, 7, "X", 0);
    final Field RESNOO = field(2961, 7, "X", 0);
    final Field GNAMEO = field(2973, 46, "X", 0);
    final Field RTYPEO = field(3024, 3, "X", 0);
    final Field TDESCO = field(3032, 30, "X", 0);
    final Field ARRIVALO = field(3067, 10, "X", 0);
    final Field DEPARTO = field(3082, 10, "X", 0);
    final Field GUESTSO = field(3097, 1, "X", 0);
    final Field NIGHTSO = field(3103, 2, "X", 0);
    final Field RSTATUSO = field(3110, 11, "X", 0);
    final Field ROOML = field(3121, 2, "B4s", 0);
    final Field ROOMA = field(3123, 1, "X", 0);
    final Field ROOMI = field(3126, 3, "X", 0);
    final Field ROOMO = field(3126, 3, "X", 0);
    final Field FREEO = field(3134, 79, "X", 0);
    final Field MSGLINEO = field(3218, 79, "X", 0);
    final Field DFHCOMMAREA = field(3297, 4096, "X", 0);
    final Field EIBCALEN = field(7393, 5, "D5", 0);
    final Field EIBTRMID = field(7398, 4, "X", 0);
    final Field EIBTRNID = field(7402, 4, "X", 0);
    final Field EIBAID = field(7406, 5, "X", 0);
    final Field WS_ST_IX = field(7411, 6, "D6", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO04() {
        super(7417);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_FREE_LIMIT, 1);
        zeros(CK_SHOWN_RESNO, 1);
        zeros(WS_SLOT_RSV, 1);
        zeros(WS_SLOT_ROM, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_RES_NO, 1);
        zeros(WS_ROOM_NO, 1);
        zeros(WS_NIGHTS, 1);
        zeros(WS_FREE_COUNT, 1);
        zeros(WS_FREE_FIRST, 1);
        zeros(WS_FREE_PTR, 1);
        zeros(WS_ROOM_EDIT, 1);
        zeros(WS_NIGHTS_EDIT, 1);
        zeros(WS_SEEN_RSV_COUNT, 1);
        zeros(WS_SEEN_ROM_COUNT, 1);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_DATE_NUMBER, 1);
        zeros(WS_NUM_DIGITS, 1);
        zeros(WS_NUM_SPACES, 1);
        zeros(WS_NUM_VALUE, 1);
        zeros(WS_P1_NUMBER, 1);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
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
        zeros(GST_NUMBER, 1);
        zeros(GST_CHANGE_COUNT, 1);
        zeros(RTY_BEDS, 1);
        zeros(RTY_MAXOCC, 1);
        zeros(RTY_RATE, 1);
        zeros(RTY_CHANGE_COUNT, 1);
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
        move("BIVO04", WS_PROGRAM);
        move("F04", WS_FUNCTION);
        move("BI04A", WS_SCREEN_ID);
        move(19, WS_FREE_LIMIT);
        move(1, WS_SLOT_RSV);
        move(2, WS_SLOT_ROM);
        move("BBooked", field(238, 12, "X", 0));
        move("IChecked in", field(250, 12, "X", 0));
        move("OChecked out", field(262, 12, "X", 0));
        move("CCanceled", field(274, 12, "X", 0));
        move("NNo-show", field(286, 12, "X", 0));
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
        p_CHECK_IN_MAIN();
    }

    void p_CHECK_IN_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_CHECK_IN();
        } else {
            move(CA_INPUT.part(1, WS_CHECKIN_INPUT.len), WS_CHECKIN_INPUT);
            p_SET_CONTEXT();
            if (eq(CA_STATE, "C")) {
                if (eq(EIBAID, "ENTER")) {
                    p_CHECK_TYPED_ROOM();
                } else if (eq(EIBAID, "F3")) {
                    p_RETURN_TO_MENU();
                } else if (eq(EIBAID, "F10")) {
                    p_CONFIRM_CHECK_IN();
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
        finish("BV04", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV04", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_CHECK_IN() {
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
        initialize(WS_CHECKIN_INPUT);
        move(SPACE, CK_MODE);
        move("E", CA_STATE);
        move(ZERO, CA_RES_NO, CA_ROOM_NO);
        move(SPACE, CA_ROOM_TYPE);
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
        respond(receive(Maps.BI04A, BI04AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(RESNOI, CK_RESNO);
            move(ROOMI, CK_ROOM);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, CK_FIELDS);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI04A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(CK_FIELDS, "_", SPACE, false);
        replace(CK_FIELDS, LOW, SPACE, false);
    }

    void p_SEND_SCREEN() {
        move(LOW, BI04AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(CK_RESNO, RESNOO);
        move(CK_ROOM, ROOMO);
        move(CK_GNAME, GNAMEO);
        move(CK_TYPE, RTYPEO);
        move(CK_TDESC, TDESCO);
        move(CK_ARRIVAL, ARRIVALO);
        move(CK_DEPART, DEPARTO);
        move(CK_GUESTS, GUESTSO);
        move(CK_NIGHTS, NIGHTSO);
        move(CK_STATUS, RSTATUSO);
        move(CK_FREE, FREEO);
        p_SET_ATTRIBUTES();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_CHECKIN_INPUT, CA_INPUT.part(1, WS_CHECKIN_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI04A, BI04AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI04A, BI04AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI04A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SET_ATTRIBUTES() {
        if (eq(CA_STATE, "C")) {
            move(AT_ASKIP_FSET, RESNOA);
        } else {
            move(AT_UNPROT_FSET, RESNOA);
        }
        if (eq(CA_STATE, "C") || eq(CK_MODE, "S")) {
            move(AT_UNPROT_FSET, ROOMA);
        } else {
            move(AT_ASKIP_FSET, ROOMA);
        }
        if (eq(WS_ERROR_FIELD, "R")) {
            move(AT_UNPROT_BRT_FSET, RESNOA);
            move(AT_CURSOR_LENGTH, RESNOL);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            move(AT_UNPROT_BRT_FSET, ROOMA);
            move(AT_CURSOR_LENGTH, ROOML);
        } else if (eq(CA_STATE, "C") || eq(CK_MODE, "S")) {
            move(AT_CURSOR_LENGTH, ROOML);
        } else {
            move(AT_CURSOR_LENGTH, RESNOL);
        }
    }

    void p_CHECK_ENTRIES() {
        p_RECEIVE_SCREEN();
        p_CHECK_RESERVATION_NUMBER();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (!eq(WS_RES_NO, CK_SHOWN_RESNO) || !eq(CK_MODE, "S") || eq(CK_ROOM, SPACE)) {
                p_SHOW_AND_PROPOSE();
            } else {
                p_RECHECK_AND_CHECK_ROOM();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_TYPED_ROOM() {
        p_RECEIVE_SCREEN();
        move(CK_SHOWN_RESNO, WS_RES_NO);
        move(WS_RES_NO, CK_RESNO);
        p_RECHECK_AND_CHECK_ROOM();
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_RESERVATION_NUMBER() {
        move(CK_RESNO, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (eq(WS_NUM_FLAG, "E")) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        } else if (eq(WS_NUM_FLAG, "B")) {
            move("BI025E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        } else {
            move(WS_NUM_VALUE, WS_RES_NO);
            move(WS_RES_NO, CK_RESNO);
        }
    }

    void p_SHOW_AND_PROPOSE() {
        move("E", CA_STATE);
        move(SPACE, CK_ROOM);
        p_SHOW_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_LIST_FREE_ROOMS();
            if (eq(WS_FREE_COUNT, ZERO)) {
                move("R", CK_MODE);
                move("BI408W", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                move(WS_FREE_FIRST, WS_ROOM_EDIT);
                move(WS_ROOM_EDIT, CK_ROOM);
                p_CHECK_ROOM();
            }
        }
    }

    void p_RECHECK_AND_CHECK_ROOM() {
        move("E", CA_STATE);
        p_SHOW_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_LIST_FREE_ROOMS();
            p_CHECK_ROOM();
        }
    }

    void p_SHOW_RESERVATION() {
        p_READ_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_CLEAR_RESERVATION();
            move("BI011E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        } else {
            p_MOVE_RESERVATION();
            p_CHECK_CAN_CHECK_IN();
        }
    }

    void p_CHECK_CAN_CHECK_IN() {
        if (!eq(RSV_STATUS, "B")) {
            move("R", CK_MODE);
            move(SPACE, CK_ROOM, CK_FREE);
            move(SPACE, ED_VALUES);
            move(CK_STATUS, ED_VALUE.at(1));
            move("BI401E", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
            move("R", WS_ERROR_FIELD);
        } else if (!eq(RSV_ARRIVAL, WS_BUSINESS_DATE)) {
            move("R", CK_MODE);
            move(SPACE, CK_ROOM, CK_FREE);
            move(SPACE, ED_VALUES);
            move(CK_ARRIVAL, ED_VALUE.at(1));
            move("BI402E", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
            move("R", WS_ERROR_FIELD);
        } else {
            move("S", CK_MODE);
        }
    }

    void p_MOVE_RESERVATION() {
        move(WS_RES_NO, CK_SHOWN_RESNO, CA_RES_NO);
        move(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV));
        move("BIRSV", CA_CNT_FILE.at(WS_SLOT_RSV));
        move(CK_RESNO, CA_CNT_KEY.at(WS_SLOT_RSV));
        move(SPACE, CK_GNAME);
        appendTo(CK_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        move(RSV_TYPE, CK_TYPE, CA_ROOM_TYPE);
        move(RTY_DESC, CK_TDESC);
        move(RSV_ARRIVAL, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, CK_ARRIVAL);
        move(RSV_DEPART, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, CK_DEPART);
        move(RSV_GUESTS, CK_GUESTS);
        move(minus(day(RSV_DEPART), day(RSV_ARRIVAL)), WS_NIGHTS);
        move(WS_NIGHTS, WS_NIGHTS_EDIT);
        move(WS_NIGHTS_EDIT, CK_NIGHTS);
        move(1, WS_ST_IX);
        while (cmp(WS_ST_IX, 5) <= 0) {
            if (eq(WS_STATUS_CODE.at(WS_ST_IX), RSV_STATUS)) {
                move(WS_STATUS_NAME.at(WS_ST_IX), CK_STATUS);
                break;
            }
            move(plus(WS_ST_IX, 1), WS_ST_IX);
        }
        if (cmp(WS_ST_IX, 5) > 0) {
            move(RSV_STATUS, CK_STATUS);
        }
    }

    void p_FORMAT_DATE() {
        move(SPACE, WS_DATE_SHOWN);
        if (!eq(WS_DATE_NUMBER, ZERO)) {
            appendTo(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    void p_CLEAR_RESERVATION() {
        move(SPACE, CK_ROOM);
        initialize(CK_SHOWN);
        move(ZERO, CK_SHOWN_RESNO, CA_RES_NO, CA_ROOM_NO);
        move(SPACE, CK_MODE);
        initialize(CA_COUNTERS);
    }

    void p_CHECK_ROOM() {
        move(CK_ROOM, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (eq(WS_NUM_FLAG, "E")) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("M", WS_ERROR_FIELD);
        } else if (eq(WS_NUM_FLAG, "B") || (cmp(WS_NUM_VALUE, 999) > 0)) {
            move("BI025E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("M", WS_ERROR_FIELD);
        } else {
            move(WS_NUM_VALUE, WS_ROOM_NO, WS_ROOM_EDIT);
            move(WS_ROOM_EDIT, CK_ROOM);
            p_READ_ROOM();
            p_TEST_ROOM_RULES();
            if (eq(WS_ROOM_STATE, "Y")) {
                move(WS_ROOM_NO, CA_ROOM_NO);
                move(ROM_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_ROM));
                move("BIROM", CA_CNT_FILE.at(WS_SLOT_ROM));
                move(CK_ROOM, CA_CNT_KEY.at(WS_SLOT_ROM));
                move(2, CA_COUNTER_USED);
                move("C", CA_STATE);
                move("BI409I", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            }
        }
    }

    void p_TEST_ROOM_RULES() {
        move("N", WS_ROOM_STATE);
        move(SPACE, ED_VALUES);
        move(CK_ROOM, ED_VALUE.at(1));
        if (eq(WS_RECORD_STATE, "G")) {
            move("BI403E", ED_MSG_ID);
        } else if (!eq(ROM_TYPE, CA_ROOM_TYPE)) {
            move(CA_ROOM_TYPE, ED_VALUE.at(2));
            move("BI404E", ED_MSG_ID);
        } else if (!eq(ROM_STATUS, "S")) {
            move("BI405E", ED_MSG_ID);
        } else if (!eq(ROM_OCCUPIED_BY, ZERO)) {
            move("BI406E", ED_MSG_ID);
        } else if (!eq(ROM_HKEEP, "C")) {
            move("BI407E", ED_MSG_ID);
        } else {
            move("Y", WS_ROOM_STATE);
        }
        if (eq(WS_ROOM_STATE, "N")) {
            p_FORMAT_MESSAGE_VALUES();
            move("M", WS_ERROR_FIELD);
        }
    }

    void p_LIST_FREE_ROOMS() {
        move(SPACE, CK_FREE);
        move(ZERO, WS_FREE_COUNT, WS_FREE_FIRST);
        move(1, WS_FREE_PTR);
        move(CA_ROOM_TYPE, WS_P1_TYPE);
        move(ZERO, WS_P1_NUMBER);
        respond(beginBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.len), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("LIST-FREE-ROOMS", ER_PARAGRAPH);
            move("STARTBR BIROMP1", ER_COMMAND);
            move("BIROMP1", ER_FILE);
            move(WS_P1_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIROMP1", WS_P1_KEY, BIROM_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                if (!eq(ROM_TYPE, CA_ROOM_TYPE)) {
                    move("Y", WS_BROWSE_END);
                } else {
                    p_ADD_FREE_ROOM();
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("LIST-FREE-ROOMS", ER_PARAGRAPH);
                move("READNEXT BIROMP1", ER_COMMAND);
                move("BIROMP1", ER_FILE);
                move(WS_P1_KEY, ER_RIDFLD);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse("BIROMP1"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("LIST-FREE-ROOMS", ER_PARAGRAPH);
                move("ENDBR BIROMP1", ER_COMMAND);
                move("BIROMP1", ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
    }

    void p_ADD_FREE_ROOM() {
        if (eq(ROM_STATUS, "S") && eq(ROM_OCCUPIED_BY, ZERO) && eq(ROM_HKEEP, "C")) {
            move(plus(WS_FREE_COUNT, 1), WS_FREE_COUNT);
            if (eq(WS_FREE_COUNT, 1)) {
                move(ROM_NUMBER, WS_FREE_FIRST);
            }
            if ((cmp(WS_FREE_COUNT, WS_FREE_LIMIT) > 0)) {
                appendTo(CK_FREE, WS_FREE_PTR, "+");
                move("Y", WS_BROWSE_END);
            } else {
                move(ROM_NUMBER, WS_ROOM_EDIT);
                appendTo(CK_FREE, WS_FREE_PTR, WS_ROOM_EDIT, " ");
            }
        }
    }

    void p_CONFIRM_CHECK_IN() {
        p_RECEIVE_SCREEN();
        move(CK_ROOM, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (!eq(WS_NUM_FLAG, "G") || !eq(WS_NUM_VALUE, CA_ROOM_NO)) {
            move(CK_SHOWN_RESNO, WS_RES_NO);
            move(WS_RES_NO, CK_RESNO);
            p_RECHECK_AND_CHECK_ROOM();
        } else if (eq(CTL_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_APPLY_CHECK_IN();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_APPLY_CHECK_IN() {
        move("E", CA_STATE);
        move(CK_SHOWN_RESNO, WS_RES_NO);
        move(CA_CNT_VALUE.at(WS_SLOT_RSV), WS_SEEN_RSV_COUNT);
        move(CA_CNT_VALUE.at(WS_SLOT_ROM), WS_SEEN_ROM_COUNT);
        move(CA_ROOM_NO, WS_ROOM_NO);
        p_LOCK_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_ROLL_BACK();
            p_CLEAR_RESERVATION();
            move("BI010E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        } else {
            p_READ_GUEST_AND_TYPE();
            p_MOVE_RESERVATION();
            p_CHECK_CAN_CHECK_IN();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                move(WS_ROOM_NO, WS_ROOM_EDIT);
                move(WS_ROOM_EDIT, CK_ROOM);
                p_LOCK_ROOM();
                p_TEST_ROOM_RULES();
            }
            if (!eq(WS_ERROR_FIELD, SPACE)) {
                p_ROLL_BACK();
                p_PROPOSE_AGAIN();
            } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT) || !eq(ROM_CHANGE_COUNT, WS_SEEN_ROM_COUNT)) {
                p_SHOW_CHANGED_DATA();
            } else {
                p_REWRITE_RECORDS();
            }
        }
    }

    void p_PROPOSE_AGAIN() {
        if (eq(CK_MODE, "S")) {
            p_LIST_FREE_ROOMS();
            if (eq(WS_FREE_COUNT, ZERO)) {
                move(SPACE, CK_ROOM);
            } else {
                move(WS_FREE_FIRST, WS_ROOM_EDIT);
                move(WS_ROOM_EDIT, CK_ROOM);
            }
        }
    }

    void p_SHOW_CHANGED_DATA() {
        p_ROLL_BACK();
        p_PROPOSE_AGAIN();
        move("BI005E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
    }

    void p_REWRITE_RECORDS() {
        move("I", RSV_STATUS);
        move(WS_ROOM_NO, RSV_ROOM);
        move(RSV_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, RSV_CHANGE_COUNT);
        respond(rewrite("BIRSV", BIRSV_REC), WS_RESP, WS_RESP2);
        move("REWRITE-RECORDS", ER_PARAGRAPH);
        move("REWRITE BIRSV", ER_COMMAND);
        move("BIRSV", ER_FILE);
        move(RSV_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        move(WS_RES_NO, ROM_OCCUPIED_BY);
        move(ROM_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, ROM_CHANGE_COUNT);
        respond(rewrite("BIROM", BIROM_REC), WS_RESP, WS_RESP2);
        move("REWRITE BIROM", ER_COMMAND);
        move("BIROM", ER_FILE);
        move(ROM_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        move("D", CK_MODE);
        move(WS_STATUS_NAME.at(2), CK_STATUS);
        p_LIST_FREE_ROOMS();
        initialize(CA_COUNTERS);
        move(SPACE, ED_VALUES);
        move(CK_ROOM, ED_VALUE.at(1));
        move("BI410I", ED_MSG_ID);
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
        move("K", AU_ACTION);
        move("RSV", AU_FILE);
        move(WS_RES_NO, AU_KEY);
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
        move("C", CA_STATE);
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

    void p_READ_RESERVATION() {
        move(WS_RES_NO, RSV_NUMBER);
        respond(read("BIRSV", RSV_NUMBER, BIRSV_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
            p_READ_GUEST_AND_TYPE();
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-RESERVATION", ER_PARAGRAPH);
            move("READ BIRSV", ER_COMMAND);
            move("BIRSV", ER_FILE);
            move(RSV_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_LOCK_RESERVATION() {
        move(WS_RES_NO, RSV_NUMBER);
        respond(read("BIRSV", RSV_NUMBER, BIRSV_REC, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("LOCK-RESERVATION", ER_PARAGRAPH);
            move("READ BIRSV UPDATE", ER_COMMAND);
            move("BIRSV", ER_FILE);
            move(RSV_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("F", WS_RECORD_STATE);
        }
    }

    void p_READ_GUEST_AND_TYPE() {
        move(RSV_GUEST, GST_NUMBER);
        respond(read("BIGST", GST_NUMBER, BIGST_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-GUEST-AND-TYPE", ER_PARAGRAPH);
            move("READ BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        move(RSV_TYPE, RTY_CODE);
        respond(read("BIRTY", RTY_CODE, BIRTY_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-GUEST-AND-TYPE", ER_PARAGRAPH);
            move("READ BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(RTY_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_READ_ROOM() {
        move(WS_ROOM_NO, ROM_NUMBER);
        respond(read("BIROM", ROM_NUMBER, BIROM_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-ROOM", ER_PARAGRAPH);
            move("READ BIROM", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(ROM_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_LOCK_ROOM() {
        move(WS_ROOM_NO, ROM_NUMBER);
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
