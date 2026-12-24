package inn;

// Reservation lists by guest or arrival date.
final class BIVO03 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_PAGE_SIZE = field(24, 2, "D2", 0);
    final Field WS_TS_QUEUE = field(26, 8, "X", 0);
    final Field WS_TS_PREFIX = field(26, 4, "X", 0);
    final Field WS_TS_TERMID = field(30, 4, "X", 0);
    final Field WS_TS_LENGTH = field(34, 2, "B4s", 0);
    final Field WS_TS_ITEM = field(36, 2, "B4s", 0);
    final Field WS_TS_RECORD = field(38, 123, "X", 0);
    final Field TS_MODE = field(38, 1, "X", 0);
    final Field TS_GUEST_NO = field(39, 6, "D6", 0);
    final Field TS_ARRIVAL = field(45, 8, "D8", 0);
    final Field TS_STATUS = field(53, 1, "X", 0);
    final Field TS_TYPED_GUESTNO = field(54, 6, "X", 0);
    final Field TS_TYPED_ARRIVAL = field(60, 10, "X", 0);
    final Field TS_GNAME = field(70, 46, "X", 0);
    final Field TS_PAGE_NO = field(116, 3, "D3", 0);
    final Field TS_FIRST_KEY = field(119, 21, "X", 0);
    final Field TS_LAST_KEY = field(140, 21, "X", 0);
    final Field WS_LIST_INPUT = field(161, 926, "X", 0);
    final Field LI_FIELDS = field(161, 29, "X", 0);
    final Field LI_GUESTNO = field(161, 6, "X", 0);
    final Field LI_ARRIVAL = field(167, 10, "X", 0);
    final Field LI_STATUS = field(177, 1, "X", 0);
    final Field LI_SEL = field(178, 1, "X", 1);
    final Field LI_LISTED = field(190, 17, "X", 0);
    final Field LI_LISTED_GUESTNO = field(190, 6, "X", 0);
    final Field LI_LISTED_ARRIVAL = field(196, 10, "X", 0);
    final Field LI_LISTED_STATUS = field(206, 1, "X", 0);
    final Field LI_GNAME = field(207, 46, "X", 0);
    final Field LI_LINES = field(253, 2, "D2", 0);
    final Field LI_LINE = field(255, 67, "X", 67);
    final Field LI_RESNO = field(255, 7, "X", 67);
    final Field LI_NAME = field(262, 22, "X", 67);
    final Field LI_TYPE = field(284, 3, "X", 67);
    final Field LI_ARR = field(287, 10, "X", 67);
    final Field LI_DEP = field(297, 10, "X", 67);
    final Field LI_GUESTS = field(307, 1, "X", 67);
    final Field LI_ROOM = field(308, 3, "X", 67);
    final Field LI_STAT = field(311, 11, "X", 67);
    final Field LI_PAGE = field(1059, 8, "X", 0);
    final Field LI_MORE = field(1067, 20, "X", 0);
    final Field WS_FETCHED = field(1087, 1146, "X", 0);
    final Field WS_FETCH_COUNT = field(1087, 2, "D2", 0);
    final Field WS_FETCH_ROW = field(1089, 88, "X", 88);
    final Field FR_LINE = field(1089, 67, "X", 88);
    final Field FR_RESNO = field(1089, 7, "X", 88);
    final Field FR_NAME = field(1096, 22, "X", 88);
    final Field FR_TYPE = field(1118, 3, "X", 88);
    final Field FR_ARR = field(1121, 10, "X", 88);
    final Field FR_DEP = field(1131, 10, "X", 88);
    final Field FR_GUESTS = field(1141, 1, "X", 88);
    final Field FR_ROOM = field(1142, 3, "X", 88);
    final Field FR_STAT = field(1145, 11, "X", 88);
    final Field FR_KEY = field(1156, 21, "X", 88);
    final Field WS_STATUS_TABLE = field(2233, 60, "X", 0);
    final Field WS_STATUS_NAMES = field(2233, 60, "X", 0);
    final Field WS_STATUS_ENTRY = field(2233, 12, "X", 12);
    final Field WS_STATUS_CODE = field(2233, 1, "X", 12);
    final Field WS_STATUS_NAME = field(2234, 11, "X", 12);
    final Field WS_VALUES = field(2293, 36, "X", 0);
    final Field WS_BUSINESS_DATE = field(2293, 8, "D8", 0);
    final Field WS_IX = field(2301, 2, "D2", 0);
    final Field WS_FROM = field(2303, 2, "D2", 0);
    final Field WS_SEL_COUNT = field(2305, 2, "D2", 0);
    final Field WS_SEL_LINE = field(2307, 2, "D2", 0);
    final Field WS_BAD_LINE = field(2309, 2, "D2", 0);
    final Field WS_ERROR_LINE = field(2311, 2, "D2", 0);
    final Field WS_PAGE_EDIT = field(2313, 3, "ZZ9", 0);
    final Field WS_RESNO_EDIT = field(2316, 7, "D7", 0);
    final Field WS_ROOM_EDIT = field(2323, 3, "D3", 0);
    final Field WS_GUESTS_EDIT = field(2326, 1, "D1", 0);
    final Field WS_MORE_BACK = field(2327, 1, "X", 0);
    final Field WS_MORE_FORWARD = field(2328, 1, "X", 0);
    final Field WS_DATE_FORMAT = field(2329, 18, "X", 0);
    final Field WS_DATE_NUMBER = field(2329, 8, "D8", 0);
    final Field WS_DATE_PARTS = field(2329, 8, "X", 0);
    final Field WS_DATE_YEAR = field(2329, 4, "X", 0);
    final Field WS_DATE_MONTH = field(2333, 2, "X", 0);
    final Field WS_DATE_DAY = field(2335, 2, "X", 0);
    final Field WS_DATE_SHOWN = field(2337, 10, "X", 0);
    final Field WS_NUMBER_CHECK = field(2347, 19, "X", 0);
    final Field WS_NUM_TEXT = field(2347, 7, "X", 0);
    final Field WS_NUM_DIGITS = field(2354, 2, "D2", 0);
    final Field WS_NUM_SPACES = field(2356, 2, "D2", 0);
    final Field WS_NUM_VALUE = field(2358, 7, "D7", 0);
    final Field WS_NUM_FLAG = field(2365, 1, "X", 0);
    final Field WS_FLAGS = field(2366, 5, "X", 0);
    final Field WS_SEND_MODE = field(2366, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(2367, 1, "X", 0);
    final Field WS_QUEUE_STATE = field(2368, 1, "X", 0);
    final Field WS_EDGE_RULE = field(2369, 1, "X", 0);
    final Field WS_ROW_SELECTED = field(2370, 1, "X", 0);
    final Field WS_DATE_TEXT = field(2371, 10, "X", 0);
    final Field WS_MESSAGE = field(2381, 79, "X", 0);
    final Field WS_BROWSE = field(2460, 109, "X", 0);
    final Field WS_BROWSE_FILE = field(2460, 8, "X", 0);
    final Field WS_BROWSE_KEY = field(2468, 21, "X", 0);
    final Field WS_EDGE_KEY = field(2489, 21, "X", 0);
    final Field WS_ROW_KEY = field(2510, 21, "X", 0);
    final Field WS_START_P1 = field(2531, 21, "X", 0);
    final Field WS_START_P1_GUEST = field(2531, 6, "D6", 0);
    final Field WS_START_P2 = field(2552, 15, "X", 0);
    final Field WS_START_P2_ARRIVAL = field(2552, 8, "D8", 0);
    final Field WS_BROWSE_OPEN = field(2567, 1, "X", 0);
    final Field WS_BROWSE_END = field(2568, 1, "X", 0);
    final Field BICTL_REC = field(2569, 40, "X", 0);
    final Field CTL_KEY = field(2569, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(2570, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(2578, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(2585, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(2591, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(2592, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(2593, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(2600, 4, "P7", 0);
    final Field BIRSV_REC = field(2609, 96, "X", 0);
    final Field RSV_NUMBER = field(2609, 7, "D7", 0);
    final Field RSV_P3_KEY = field(2616, 11, "X", 0);
    final Field RSV_TYPE = field(2616, 3, "X", 0);
    final Field RSV_ARRIVAL = field(2619, 8, "D8", 0);
    final Field RSV_P1_KEY = field(2627, 21, "X", 0);
    final Field RSV_GUEST = field(2627, 6, "D6", 0);
    final Field RSV_P2_KEY = field(2633, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(2633, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(2641, 7, "D7", 0);
    final Field RSV_DEPART = field(2648, 8, "D8", 0);
    final Field RSV_GUESTS = field(2656, 1, "D1", 0);
    final Field RSV_STATUS = field(2657, 1, "X", 0);
    final Field RSV_ROOM = field(2658, 3, "D3", 0);
    final Field RSV_RATE = field(2661, 4, "P7sv2", 0);
    final Field RSV_DISC = field(2665, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(2667, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(2672, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(2680, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(2688, 3, "D3", 0);
    final Field RSV_INVOICED = field(2691, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(2692, 4, "P7", 0);
    final Field BIGST_REC = field(2705, 208, "X", 0);
    final Field GST_NUMBER = field(2705, 6, "D6", 0);
    final Field GST_LAST = field(2711, 25, "X", 0);
    final Field GST_FIRST = field(2736, 20, "X", 0);
    final Field GST_ADDR1 = field(2756, 30, "X", 0);
    final Field GST_ADDR2 = field(2786, 30, "X", 0);
    final Field GST_CITY = field(2816, 20, "X", 0);
    final Field GST_POSTAL = field(2836, 10, "X", 0);
    final Field GST_COUNTRY = field(2846, 2, "X", 0);
    final Field GST_PHONE = field(2848, 16, "X", 0);
    final Field GST_EMAIL = field(2864, 40, "X", 0);
    final Field GST_LOYALTY = field(2904, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(2905, 4, "P7", 0);
    final Field BIVCCOMM = field(2913, 1485, "X", 0);
    final Field CA_HEADER = field(2913, 38, "X", 0);
    final Field CA_EYECATCHER = field(2913, 4, "X", 0);
    final Field CA_PROGRAM = field(2917, 8, "X", 0);
    final Field CA_FUNCTION = field(2925, 3, "X", 0);
    final Field CA_SCREEN = field(2928, 5, "X", 0);
    final Field CA_STATE = field(2933, 1, "X", 0);
    final Field CA_ACTION = field(2934, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(2935, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(2943, 1, "X", 0);
    final Field CA_FILE_HOLD = field(2944, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(2945, 6, "X", 0);
    final Field CA_KEYS = field(2951, 27, "X", 0);
    final Field CA_RES_NO = field(2951, 7, "D7", 0);
    final Field CA_GUEST_NO = field(2958, 6, "D6", 0);
    final Field CA_ROOM_NO = field(2964, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(2967, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(2970, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(2974, 3, "D3", 0);
    final Field CA_FLOOR = field(2977, 1, "D1", 0);
    final Field CA_COUNTERS = field(2978, 89, "X", 0);
    final Field CA_COUNTER_USED = field(2978, 1, "D1", 0);
    final Field CA_COUNTER = field(2979, 22, "X", 22);
    final Field CA_CNT_FILE = field(2979, 8, "X", 22);
    final Field CA_CNT_KEY = field(2987, 10, "X", 22);
    final Field CA_CNT_VALUE = field(2997, 4, "P7", 22);
    final Field CA_LINK = field(3067, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(3067, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(3070, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(3073, 80, "X", 0);
    final Field CA_LINK_TYPE = field(3153, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(3156, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(3164, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(3172, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(3173, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(3174, 6, "X", 0);
    final Field CA_PAGING = field(3180, 18, "X", 0);
    final Field CA_PAGE_NO = field(3180, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(3183, 1, "X", 0);
    final Field CA_PAGE_PATH = field(3184, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(3192, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(3192, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(3194, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(3196, 2, "P3", 0);
    final Field CA_INPUT = field(3198, 1200, "X", 0);
    final Field BIVCAUD = field(4398, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(4398, 8, "D8", 0);
    final Field AU_TRANSID = field(4406, 4, "X", 0);
    final Field AU_FUNCTION = field(4410, 3, "X", 0);
    final Field AU_ACTION = field(4413, 1, "X", 0);
    final Field AU_FILE = field(4414, 3, "X", 0);
    final Field AU_KEY = field(4417, 10, "X", 0);
    final Field AU_TERMID = field(4427, 4, "X", 0);
    final Field BIVCATTR = field(4478, 34, "X", 0);
    final Field AT_INPUT = field(4478, 10, "X", 0);
    final Field AT_UNPROT = field(4478, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(4479, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(4480, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(4481, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(4482, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(4483, 1, "X", 0);
    final Field AT_NUM = field(4484, 1, "X", 0);
    final Field AT_NUM_FSET = field(4485, 1, "X", 0);
    final Field AT_NUM_BRT = field(4486, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(4487, 1, "X", 0);
    final Field AT_OUTPUT = field(4488, 10, "X", 0);
    final Field AT_PROT = field(4488, 1, "X", 0);
    final Field AT_PROT_FSET = field(4489, 1, "X", 0);
    final Field AT_PROT_BRT = field(4490, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(4491, 1, "X", 0);
    final Field AT_PROT_DRK = field(4492, 1, "X", 0);
    final Field AT_ASKIP = field(4493, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(4494, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(4495, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(4496, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(4497, 1, "X", 0);
    final Field AT_COLORS = field(4498, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(4498, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(4499, 1, "X", 0);
    final Field AT_COLOR_RED = field(4500, 1, "X", 0);
    final Field AT_COLOR_PINK = field(4501, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(4502, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(4503, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(4504, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(4505, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(4506, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(4506, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(4507, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(4508, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(4509, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(4510, 2, "B4s", 0);
    final Field BIVCEDIT = field(4512, 225, "X", 0);
    final Field ED_INPUT = field(4512, 88, "X", 0);
    final Field ED_FUNCTION = field(4512, 1, "X", 0);
    final Field ED_SIGN = field(4513, 1, "X", 0);
    final Field ED_MSG_ID = field(4514, 6, "X", 0);
    final Field ED_VALUES = field(4520, 80, "X", 0);
    final Field ED_VALUE = field(4520, 20, "X", 20);
    final Field ED_FIELDS = field(4600, 35, "X", 0);
    final Field ED_DATE_TEXT = field(4600, 10, "X", 0);
    final Field ED_DATE = field(4610, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(4618, 12, "X", 0);
    final Field ED_AMOUNT = field(4630, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(4635, 102, "X", 0);
    final Field ED_MSG_LINE = field(4635, 100, "X", 0);
    final Field ED_RC = field(4735, 2, "D2", 0);
    final Field BIVCERR = field(4737, 193, "X", 0);
    final Field ER_EYECATCHER = field(4737, 4, "X", 0);
    final Field ER_KIND = field(4741, 1, "X", 0);
    final Field ER_PROGRAM = field(4742, 8, "X", 0);
    final Field ER_PARAGRAPH = field(4750, 30, "X", 0);
    final Field ER_COMMAND = field(4780, 30, "X", 0);
    final Field ER_RESP = field(4810, 8, "D8s", 0);
    final Field ER_RESP2 = field(4818, 8, "D8s", 0);
    final Field ER_FILE = field(4826, 8, "X", 0);
    final Field ER_RIDFLD = field(4834, 10, "X", 0);
    final Field ER_ABCODE = field(4844, 4, "X", 0);
    final Field ER_TRANSID = field(4848, 4, "X", 0);
    final Field ER_TERMID = field(4852, 4, "X", 0);
    final Field ER_FUNCTION = field(4856, 3, "X", 0);
    final Field ER_ROLLBACK = field(4859, 1, "X", 0);
    final Field ER_DETAIL = field(4860, 70, "X", 0);
    final Field BI03AI = field(4930, 1588, "X", 0);
    final Field BI03AO = field(4930, 1588, "X", 0);
    final Field HDDATEO = field(4947, 10, "X", 0);
    final Field GUESTNOL = field(4957, 2, "B4s", 0);
    final Field GUESTNOA = field(4959, 1, "X", 0);
    final Field GUESTNOI = field(4962, 6, "X", 0);
    final Field GUESTNOO = field(4962, 6, "X", 0);
    final Field GNAMEO = field(4973, 46, "X", 0);
    final Field ARRIVALL = field(5019, 2, "B4s", 0);
    final Field ARRIVALA = field(5021, 1, "X", 0);
    final Field ARRIVALI = field(5024, 10, "X", 0);
    final Field ARRIVALO = field(5024, 10, "X", 0);
    final Field STATUSL = field(5034, 2, "B4s", 0);
    final Field STATUSA = field(5036, 1, "X", 0);
    final Field STATUSI = field(5039, 1, "X", 0);
    final Field STATUSO = field(5039, 1, "X", 0);
    final Field PAGENOO = field(6401, 8, "X", 0);
    final Field MOREO = field(6414, 20, "X", 0);
    final Field MSGLINEO = field(6439, 79, "X", 0);
    final Field BI03AR = field(4930, 1588, "X", 0);
    final Field MR_LINE = field(5040, 113, "X", 113);
    final Field MR_SEL_L = field(5040, 2, "B4s", 113);
    final Field MR_SEL_A = field(5042, 1, "X", 113);
    final Field MR_SEL = field(5045, 1, "X", 113);
    final Field MR_RES_L = field(5046, 2, "B4s", 113);
    final Field MR_RES_A = field(5048, 1, "X", 113);
    final Field MR_RES = field(5051, 7, "X", 113);
    final Field MR_NAM_L = field(5058, 2, "B4s", 113);
    final Field MR_NAM_A = field(5060, 1, "X", 113);
    final Field MR_NAM = field(5063, 22, "X", 113);
    final Field MR_TYP_L = field(5085, 2, "B4s", 113);
    final Field MR_TYP_A = field(5087, 1, "X", 113);
    final Field MR_TYP = field(5090, 3, "X", 113);
    final Field MR_ARR_L = field(5093, 2, "B4s", 113);
    final Field MR_ARR_A = field(5095, 1, "X", 113);
    final Field MR_ARR = field(5098, 10, "X", 113);
    final Field MR_DEP_L = field(5108, 2, "B4s", 113);
    final Field MR_DEP_A = field(5110, 1, "X", 113);
    final Field MR_DEP = field(5113, 10, "X", 113);
    final Field MR_GST_L = field(5123, 2, "B4s", 113);
    final Field MR_GST_A = field(5125, 1, "X", 113);
    final Field MR_GST = field(5128, 1, "X", 113);
    final Field MR_ROM_L = field(5129, 2, "B4s", 113);
    final Field MR_ROM_A = field(5131, 1, "X", 113);
    final Field MR_ROM = field(5134, 3, "X", 113);
    final Field MR_STA_L = field(5137, 2, "B4s", 113);
    final Field MR_STA_A = field(5139, 1, "X", 113);
    final Field MR_STA = field(5142, 11, "X", 113);
    final Field DFHCOMMAREA = field(6518, 4096, "X", 0);
    final Field EIBCALEN = field(10614, 5, "D5", 0);
    final Field EIBTRMID = field(10619, 4, "X", 0);
    final Field EIBTRNID = field(10623, 4, "X", 0);
    final Field EIBAID = field(10627, 5, "X", 0);
    final Field WS_ST_IX = field(10632, 6, "D6", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO03() {
        super(10638);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_PAGE_SIZE, 1);
        zeros(WS_TS_LENGTH, 1);
        zeros(WS_TS_ITEM, 1);
        zeros(TS_GUEST_NO, 1);
        zeros(TS_ARRIVAL, 1);
        zeros(TS_PAGE_NO, 1);
        zeros(LI_LINES, 1);
        zeros(WS_FETCH_COUNT, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_IX, 1);
        zeros(WS_FROM, 1);
        zeros(WS_SEL_COUNT, 1);
        zeros(WS_SEL_LINE, 1);
        zeros(WS_BAD_LINE, 1);
        zeros(WS_ERROR_LINE, 1);
        zeros(WS_PAGE_EDIT, 1);
        zeros(WS_RESNO_EDIT, 1);
        zeros(WS_ROOM_EDIT, 1);
        zeros(WS_GUESTS_EDIT, 1);
        zeros(WS_DATE_NUMBER, 1);
        zeros(WS_NUM_DIGITS, 1);
        zeros(WS_NUM_SPACES, 1);
        zeros(WS_NUM_VALUE, 1);
        zeros(WS_START_P1_GUEST, 1);
        zeros(field(2537, 15, "D15", 0), 1);
        zeros(WS_START_P2_ARRIVAL, 1);
        zeros(field(2560, 7, "D7", 0), 1);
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
        move("BIVO03", WS_PROGRAM);
        move("F03", WS_FUNCTION);
        move("BI03A", WS_SCREEN_ID);
        move(12, WS_PAGE_SIZE);
        move("BIVQ", WS_TS_PREFIX);
        move(1, WS_TS_ITEM);
        move("BBooked", field(2233, 12, "X", 0));
        move("IChecked in", field(2245, 12, "X", 0));
        move("OChecked out", field(2257, 12, "X", 0));
        move("CCanceled", field(2269, 12, "X", 0));
        move("NNo-show", field(2281, 12, "X", 0));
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
        p_LIST_MAIN();
    }

    void p_LIST_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        move(EIBTRMID, WS_TS_TERMID);
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            p_START_LIST();
        } else if (eq(CA_PROGRAM, "BIVO02") && eq(CA_RETURN_FUNCTION, WS_FUNCTION)) {
            p_RESUME_LIST();
        } else if (!eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_LIST();
        } else {
            move(CA_INPUT.part(1, WS_LIST_INPUT.len), WS_LIST_INPUT);
            p_SET_CONTEXT();
            if (eq(EIBAID, "ENTER")) {
                p_CHECK_ENTRIES();
            } else if (eq(EIBAID, "F3")) {
                p_RETURN_TO_MENU();
            } else if (eq(EIBAID, "F7")) {
                p_PAGE_BACK();
            } else if (eq(EIBAID, "F8")) {
                p_PAGE_FORWARD();
            } else if (eq(EIBAID, "F12")) {
                p_CLEAR_SCREEN();
            } else {
                p_REJECT_KEY();
            }
        }
        finish("BV03", BIVCCOMM);
        move("LIST-MAIN", ER_PARAGRAPH);
        move("RETURN TRANSID BV03", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_LIST() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        p_SET_CONTEXT();
        p_CLEAR_SCREEN();
    }

    void p_RESUME_LIST() {
        p_SET_CONTEXT();
        move(SPACE, CA_RETURN_FUNCTION, CA_LINK_ACTION);
        move(ZERO, CA_RETURN_PAGE);
        initialize(WS_LIST_INPUT);
        p_READ_QUEUE();
        if (eq(WS_QUEUE_STATE, "M")) {
            p_CLEAR_SCREEN();
        } else {
            move(TS_TYPED_GUESTNO, LI_GUESTNO, LI_LISTED_GUESTNO);
            move(TS_TYPED_ARRIVAL, LI_ARRIVAL, LI_LISTED_ARRIVAL);
            move(TS_STATUS, LI_STATUS, LI_LISTED_STATUS);
            move(TS_GNAME, LI_GNAME);
            move(TS_FIRST_KEY, WS_EDGE_KEY);
            move("I", WS_EDGE_RULE);
            p_FETCH_FORWARD();
            if (eq(WS_FETCH_COUNT, ZERO)) {
                p_LIST_FIRST_PAGE();
            } else {
                p_SHOW_FORWARD_PAGE();
                p_WRITE_QUEUE();
            }
            move("E", WS_SEND_MODE);
            p_SEND_SCREEN();
        }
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
    }

    void p_RETURN_TO_MENU() {
        p_DELETE_QUEUE();
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID, CA_PAGE_PATH);
        move(ZERO, CA_PAGE_NO);
        transfer("BIVO00", BIVCCOMM);
        move("RETURN-TO-MENU", ER_PARAGRAPH);
        move("XCTL BIVO00", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_CLEAR_SCREEN() {
        p_DELETE_QUEUE();
        initialize(WS_LIST_INPUT);
        move(ZERO, CA_PAGE_NO, CA_RES_NO);
        move(SPACE, CA_PAGE_PATH);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_REJECT_KEY() {
        move("BI002E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RECEIVE_SCREEN() {
        respond(receive(Maps.BI03A, BI03AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(GUESTNOI, LI_GUESTNO);
            move(ARRIVALI, LI_ARRIVAL);
            move(STATUSI, LI_STATUS);
            move(1, WS_IX);
            while (!((cmp(WS_IX, WS_PAGE_SIZE) > 0))) {
                move(MR_SEL.at(WS_IX), LI_SEL.at(WS_IX));
                move(plus(WS_IX, 1), WS_IX);
            }
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, LI_FIELDS);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI03A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(LI_FIELDS, "_", SPACE, false);
        replace(LI_FIELDS, LOW, SPACE, false);
        move(upper(LI_FIELDS), LI_FIELDS);
    }

    void p_SEND_SCREEN() {
        move(LOW, BI03AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(LI_GUESTNO, GUESTNOO);
        move(LI_GNAME, GNAMEO);
        move(LI_ARRIVAL, ARRIVALO);
        move(LI_STATUS, STATUSO);
        move(AT_UNPROT_FSET, GUESTNOA, ARRIVALA, STATUSA);
        move(1, WS_IX);
        while (!((cmp(WS_IX, WS_PAGE_SIZE) > 0))) {
            p_SEND_LINE();
            move(plus(WS_IX, 1), WS_IX);
        }
        move(LI_PAGE, PAGENOO);
        move(LI_MORE, MOREO);
        p_SET_CURSOR();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_LIST_INPUT, CA_INPUT.part(1, WS_LIST_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI03A, BI03AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI03A, BI03AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI03A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SEND_LINE() {
        if ((cmp(WS_IX, LI_LINES) > 0)) {
            move(SPACE, MR_SEL.at(WS_IX), MR_RES.at(WS_IX), MR_NAM.at(WS_IX), MR_TYP.at(WS_IX), MR_ARR.at(WS_IX), MR_DEP.at(WS_IX), MR_GST.at(WS_IX), MR_ROM.at(WS_IX), MR_STA.at(WS_IX));
            move(AT_ASKIP_DRK, MR_SEL_A.at(WS_IX), MR_RES_A.at(WS_IX), MR_NAM_A.at(WS_IX), MR_TYP_A.at(WS_IX), MR_ARR_A.at(WS_IX), MR_DEP_A.at(WS_IX), MR_GST_A.at(WS_IX), MR_ROM_A.at(WS_IX), MR_STA_A.at(WS_IX));
        } else {
            move(LI_SEL.at(WS_IX), MR_SEL.at(WS_IX));
            move(LI_RESNO.at(WS_IX), MR_RES.at(WS_IX));
            move(LI_NAME.at(WS_IX), MR_NAM.at(WS_IX));
            move(LI_TYPE.at(WS_IX), MR_TYP.at(WS_IX));
            move(LI_ARR.at(WS_IX), MR_ARR.at(WS_IX));
            move(LI_DEP.at(WS_IX), MR_DEP.at(WS_IX));
            move(LI_GUESTS.at(WS_IX), MR_GST.at(WS_IX));
            move(LI_ROOM.at(WS_IX), MR_ROM.at(WS_IX));
            move(LI_STAT.at(WS_IX), MR_STA.at(WS_IX));
            move(AT_UNPROT_FSET, MR_SEL_A.at(WS_IX));
            move(AT_ASKIP, MR_RES_A.at(WS_IX), MR_NAM_A.at(WS_IX), MR_TYP_A.at(WS_IX), MR_ARR_A.at(WS_IX), MR_DEP_A.at(WS_IX), MR_GST_A.at(WS_IX), MR_ROM_A.at(WS_IX), MR_STA_A.at(WS_IX));
        }
    }

    void p_SET_CURSOR() {
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, ARRIVALA);
            move(AT_CURSOR_LENGTH, ARRIVALL);
        } else if (eq(WS_ERROR_FIELD, "S")) {
            move(AT_UNPROT_BRT_FSET, STATUSA);
            move(AT_CURSOR_LENGTH, STATUSL);
        } else if (eq(WS_ERROR_FIELD, "L")) {
            move(AT_UNPROT_BRT_FSET, MR_SEL_A.at(WS_ERROR_LINE));
            move(AT_CURSOR_LENGTH, MR_SEL_L.at(WS_ERROR_LINE));
        } else if (eq(WS_ERROR_FIELD, "G")) {
            move(AT_UNPROT_BRT_FSET, GUESTNOA);
            move(AT_CURSOR_LENGTH, GUESTNOL);
        } else {
            move(AT_CURSOR_LENGTH, GUESTNOL);
        }
    }

    void p_CHECK_ENTRIES() {
        p_RECEIVE_SCREEN();
        move(ZERO, WS_SEL_COUNT);
        move(1, WS_IX);
        while (!((cmp(WS_IX, LI_LINES) > 0))) {
            if (!eq(LI_SEL.at(WS_IX), SPACE)) {
                move(plus(WS_SEL_COUNT, 1), WS_SEL_COUNT);
            }
            move(plus(WS_IX, 1), WS_IX);
        }
        if ((cmp(CA_PAGE_NO, ZERO) > 0) && (cmp(WS_SEL_COUNT, ZERO) > 0) && eq(LI_GUESTNO, LI_LISTED_GUESTNO) && eq(LI_ARRIVAL, LI_LISTED_ARRIVAL) && eq(LI_STATUS, LI_LISTED_STATUS)) {
            p_CHECK_SELECTION();
        } else {
            p_CHECK_SELECTION_FIELDS();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                p_START_NEW_LIST();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_SELECTION_FIELDS() {
        if (eq(LI_GUESTNO, SPACE) && eq(LI_ARRIVAL, SPACE) || !eq(LI_GUESTNO, SPACE) && !eq(LI_ARRIVAL, SPACE)) {
            move("BI301E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else if (!eq(LI_GUESTNO, SPACE)) {
            p_CHECK_GUEST();
        } else {
            p_CHECK_ARRIVAL();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (!eq(LI_STATUS, SPACE) && !eq(LI_STATUS, "B") && !eq(LI_STATUS, "I") && !eq(LI_STATUS, "O") && !eq(LI_STATUS, "C") && !eq(LI_STATUS, "N")) {
                move("BI302E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("S", WS_ERROR_FIELD);
            }
        }
    }

    void p_CHECK_GUEST() {
        move(LI_GUESTNO, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (!eq(WS_NUM_FLAG, "G") || (cmp(WS_NUM_VALUE, 999999) > 0)) {
            move("BI025E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else {
            move(WS_NUM_VALUE, GST_NUMBER);
            p_READ_GUEST();
            if (eq(WS_RESP, NOTFND)) {
                move("BI012E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("G", WS_ERROR_FIELD);
            } else {
                move("G", TS_MODE);
                move(GST_NUMBER, TS_GUEST_NO);
                move(ZERO, TS_ARRIVAL);
                move(SPACE, TS_GNAME);
                appendTo(TS_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
            }
        }
    }

    void p_CHECK_ARRIVAL() {
        move(LI_ARRIVAL, ED_DATE_TEXT);
        move("T", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (eq(ED_RC, 0)) {
            move("D", TS_MODE);
            move(ZERO, TS_GUEST_NO);
            move(ED_DATE, TS_ARRIVAL);
            move(SPACE, TS_GNAME);
        } else {
            move("BI006E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("A", WS_ERROR_FIELD);
        }
    }

    void p_START_NEW_LIST() {
        move(LI_STATUS, TS_STATUS);
        move(LI_GUESTNO, TS_TYPED_GUESTNO, LI_LISTED_GUESTNO);
        move(LI_ARRIVAL, TS_TYPED_ARRIVAL, LI_LISTED_ARRIVAL);
        move(LI_STATUS, LI_LISTED_STATUS);
        move(TS_GNAME, LI_GNAME);
        move(ZERO, TS_PAGE_NO);
        p_LIST_FIRST_PAGE();
    }

    void p_LIST_FIRST_PAGE() {
        p_DELETE_QUEUE();
        move(ZERO, TS_PAGE_NO);
        if (eq(TS_MODE, "G")) {
            move(TS_GUEST_NO, WS_START_P1_GUEST);
            move(WS_START_P1, WS_EDGE_KEY);
        } else {
            move(TS_ARRIVAL, WS_START_P2_ARRIVAL);
            move(WS_START_P2, WS_EDGE_KEY);
        }
        move("I", WS_EDGE_RULE);
        p_FETCH_FORWARD();
        if (eq(WS_FETCH_COUNT, ZERO)) {
            p_CLEAR_LINES();
            move(ZERO, CA_PAGE_NO);
            move("BI303W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_SHOW_FORWARD_PAGE();
            p_WRITE_QUEUE();
        }
    }

    void p_CHECK_SELECTION() {
        move(ZERO, WS_SEL_COUNT, WS_SEL_LINE, WS_BAD_LINE);
        move(1, WS_IX);
        while (!((cmp(WS_IX, LI_LINES) > 0))) {
            if (eq(LI_SEL.at(WS_IX), SPACE)) {
                // CONTINUE
            } else if (eq(LI_SEL.at(WS_IX), "S")) {
                move(plus(WS_SEL_COUNT, 1), WS_SEL_COUNT);
                if (eq(WS_SEL_LINE, ZERO)) {
                    move(WS_IX, WS_SEL_LINE);
                }
            } else {
                if (eq(WS_BAD_LINE, ZERO)) {
                    move(WS_IX, WS_BAD_LINE);
                }
            }
            move(plus(WS_IX, 1), WS_IX);
        }
        if ((cmp(WS_BAD_LINE, ZERO) > 0)) {
            move("BI306E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("L", WS_ERROR_FIELD);
            move(WS_BAD_LINE, WS_ERROR_LINE);
        } else if ((cmp(WS_SEL_COUNT, 1) > 0)) {
            move("BI305E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("L", WS_ERROR_FIELD);
            move(WS_SEL_LINE, WS_ERROR_LINE);
        } else {
            p_OPEN_RESERVATION();
        }
    }

    void p_OPEN_RESERVATION() {
        move(LI_RESNO.at(WS_SEL_LINE), WS_RESNO_EDIT);
        move(WS_RESNO_EDIT, CA_RES_NO);
        move("I", CA_LINK_ACTION);
        move("F03", CA_RETURN_FUNCTION);
        move(CA_PAGE_NO, CA_RETURN_PAGE);
        move(LI_LISTED, CA_RETURN_INPUT);
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
        transfer("BIVO02", BIVCCOMM);
        move("OPEN-RESERVATION", ER_PARAGRAPH);
        move("XCTL BIVO02", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_PAGE_FORWARD() {
        p_RECEIVE_SCREEN();
        p_READ_QUEUE();
        if (eq(CA_PAGE_NO, ZERO) || eq(WS_QUEUE_STATE, "M")) {
            move("BI015W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_RESTORE_LISTED();
            move(TS_LAST_KEY, WS_EDGE_KEY);
            move("X", WS_EDGE_RULE);
            p_FETCH_FORWARD();
            if (eq(WS_FETCH_COUNT, ZERO)) {
                move("BI015W", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                move(plus(TS_PAGE_NO, 1), TS_PAGE_NO);
                p_SHOW_FORWARD_PAGE();
                p_WRITE_QUEUE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_PAGE_BACK() {
        p_RECEIVE_SCREEN();
        p_READ_QUEUE();
        if (eq(CA_PAGE_NO, ZERO) || eq(WS_QUEUE_STATE, "M")) {
            move("BI014W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_RESTORE_LISTED();
            move(TS_FIRST_KEY, WS_EDGE_KEY);
            p_FETCH_BACKWARD();
            if (eq(WS_FETCH_COUNT, ZERO)) {
                move("BI014W", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else if ((cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) < 0)) {
                p_LIST_FIRST_PAGE();
            } else {
                p_SHOW_BACKWARD_PAGE();
                p_WRITE_QUEUE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RESTORE_LISTED() {
        move(LI_LISTED_GUESTNO, LI_GUESTNO);
        move(LI_LISTED_ARRIVAL, LI_ARRIVAL);
        move(LI_LISTED_STATUS, LI_STATUS);
    }

    void p_SHOW_FORWARD_PAGE() {
        if (eq(TS_PAGE_NO, ZERO)) {
            move(1, TS_PAGE_NO);
        }
        p_CLEAR_LINES();
        move(1, WS_IX);
        while (!((cmp(WS_IX, WS_FETCH_COUNT) > 0) || (cmp(WS_IX, WS_PAGE_SIZE) > 0))) {
            move(FR_LINE.at(WS_IX), LI_LINE.at(WS_IX));
            move(WS_IX, LI_LINES);
            move(plus(WS_IX, 1), WS_IX);
        }
        move(FR_KEY.at(1), TS_FIRST_KEY);
        move(FR_KEY.at(LI_LINES), TS_LAST_KEY);
        move("N", WS_MORE_BACK, WS_MORE_FORWARD);
        if ((cmp(TS_PAGE_NO, 1) > 0)) {
            move("Y", WS_MORE_BACK);
        }
        if ((cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0)) {
            move("Y", WS_MORE_FORWARD);
        }
        p_SHOW_PAGE_STATE();
    }

    void p_SHOW_BACKWARD_PAGE() {
        p_CLEAR_LINES();
        move(WS_PAGE_SIZE, WS_FROM);
        move(1, WS_IX);
        while (!((cmp(WS_IX, WS_PAGE_SIZE) > 0))) {
            move(FR_LINE.at(WS_FROM), LI_LINE.at(WS_IX));
            move(minus(WS_FROM, 1), WS_FROM);
            move(plus(WS_IX, 1), WS_IX);
        }
        move(WS_PAGE_SIZE, LI_LINES);
        move(FR_KEY.at(WS_PAGE_SIZE), TS_FIRST_KEY);
        move(FR_KEY.at(1), TS_LAST_KEY);
        move("Y", WS_MORE_FORWARD);
        move("N", WS_MORE_BACK);
        if ((cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0)) {
            move("Y", WS_MORE_BACK);
            if ((cmp(TS_PAGE_NO, 2) > 0)) {
                move(minus(TS_PAGE_NO, 1), TS_PAGE_NO);
            } else {
                move(2, TS_PAGE_NO);
            }
        } else {
            move(1, TS_PAGE_NO);
        }
        p_SHOW_PAGE_STATE();
    }

    void p_SHOW_PAGE_STATE() {
        move(TS_PAGE_NO, CA_PAGE_NO, WS_PAGE_EDIT);
        move(SPACE, LI_PAGE, LI_MORE);
        appendTo(LI_PAGE, null, "Page ", trim(WS_PAGE_EDIT));
        if (eq(WS_MORE_BACK, "Y") && eq(WS_MORE_FORWARD, "Y")) {
            move("More: F7 F8", LI_MORE);
        } else if (eq(WS_MORE_BACK, "Y")) {
            move("More: F7", LI_MORE);
        } else if (eq(WS_MORE_FORWARD, "Y")) {
            move("More: F8", LI_MORE);
        }
        move(SPACE, ED_VALUES);
        move(trim(WS_PAGE_EDIT), ED_VALUE.at(1));
        move("BI304I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_CLEAR_LINES() {
        move(SPACE, LI_PAGE, LI_MORE);
        move(1, WS_IX);
        while (!((cmp(WS_IX, WS_PAGE_SIZE) > 0))) {
            move(SPACE, LI_LINE.at(WS_IX), LI_SEL.at(WS_IX));
            move(plus(WS_IX, 1), WS_IX);
        }
        move(ZERO, LI_LINES);
    }

    void p_CHOOSE_PATH() {
        if (eq(TS_MODE, "G")) {
            move("BIRSVP1", WS_BROWSE_FILE);
        } else {
            move("BIRSVP2", WS_BROWSE_FILE);
        }
        move(WS_BROWSE_FILE, CA_PAGE_PATH);
    }

    void p_FETCH_FORWARD() {
        move(ZERO, WS_FETCH_COUNT, GST_NUMBER);
        p_CHOOSE_PATH();
        move(WS_EDGE_KEY, WS_BROWSE_KEY);
        p_START_BROWSE();
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch(WS_BROWSE_FILE, WS_BROWSE_KEY, BIRSV_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                p_SET_ROW_KEY();
                if ((cmp(WS_ROW_KEY, WS_EDGE_KEY) < 0)) {
                    // CONTINUE
                } else if (eq(WS_ROW_KEY, WS_EDGE_KEY) && eq(WS_EDGE_RULE, "X")) {
                    // CONTINUE
                } else if (!eq(WS_ROW_SELECTED, "Y")) {
                    move("Y", WS_BROWSE_END);
                } else {
                    p_TAKE_ROW();
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("FETCH-FORWARD", ER_PARAGRAPH);
                move("READNEXT", ER_COMMAND);
                move(WS_BROWSE_FILE, ER_FILE);
                move(WS_BROWSE_KEY, ER_RIDFLD);
                p_FILE_FAILURE();
            }
        }
        p_END_BROWSE();
    }

    void p_FETCH_BACKWARD() {
        move(ZERO, WS_FETCH_COUNT, GST_NUMBER);
        p_CHOOSE_PATH();
        move(WS_EDGE_KEY, WS_BROWSE_KEY);
        p_START_BROWSE();
        if (eq(WS_BROWSE_OPEN, "N")) {
            move(HIGH, WS_BROWSE_KEY);
            p_START_BROWSE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch(WS_BROWSE_FILE, WS_BROWSE_KEY, BIRSV_REC, true), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                p_SET_ROW_KEY();
                if (!(cmp(WS_ROW_KEY, WS_EDGE_KEY) < 0)) {
                    // CONTINUE
                } else if (!eq(WS_ROW_SELECTED, "Y")) {
                    move("Y", WS_BROWSE_END);
                } else {
                    p_TAKE_ROW();
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("FETCH-BACKWARD", ER_PARAGRAPH);
                move("READPREV", ER_COMMAND);
                move(WS_BROWSE_FILE, ER_FILE);
                move(WS_BROWSE_KEY, ER_RIDFLD);
                p_FILE_FAILURE();
            }
        }
        p_END_BROWSE();
    }

    void p_START_BROWSE() {
        respond(beginBrowse(WS_BROWSE_FILE, WS_BROWSE_KEY, 0), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("START-BROWSE", ER_PARAGRAPH);
            move("STARTBR", ER_COMMAND);
            move(WS_BROWSE_FILE, ER_FILE);
            move(WS_BROWSE_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_END_BROWSE() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse(WS_BROWSE_FILE), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("END-BROWSE", ER_PARAGRAPH);
                move("ENDBR", ER_COMMAND);
                move(WS_BROWSE_FILE, ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
    }

    void p_SET_ROW_KEY() {
        move(SPACE, WS_ROW_KEY);
        move("N", WS_ROW_SELECTED);
        if (eq(TS_MODE, "G")) {
            move(RSV_P1_KEY, WS_ROW_KEY);
            if (eq(RSV_GUEST, TS_GUEST_NO)) {
                move("Y", WS_ROW_SELECTED);
            }
        } else {
            move(RSV_P2_KEY, WS_ROW_KEY);
            if (eq(RSV_ARRIVAL, TS_ARRIVAL)) {
                move("Y", WS_ROW_SELECTED);
            }
        }
    }

    void p_TAKE_ROW() {
        if (eq(TS_STATUS, SPACE) || eq(TS_STATUS, RSV_STATUS)) {
            move(plus(WS_FETCH_COUNT, 1), WS_FETCH_COUNT);
            p_KEEP_ROW();
            if ((cmp(WS_FETCH_COUNT, WS_PAGE_SIZE) > 0)) {
                move("Y", WS_BROWSE_END);
            }
        }
    }

    void p_KEEP_ROW() {
        move(SPACE, FR_LINE.at(WS_FETCH_COUNT));
        move(WS_ROW_KEY, FR_KEY.at(WS_FETCH_COUNT));
        move(RSV_NUMBER, WS_RESNO_EDIT);
        move(WS_RESNO_EDIT, FR_RESNO.at(WS_FETCH_COUNT));
        if (!eq(RSV_GUEST, GST_NUMBER)) {
            move(RSV_GUEST, GST_NUMBER);
            p_READ_GUEST();
            if (eq(WS_RESP, NOTFND)) {
                move("KEEP-ROW", ER_PARAGRAPH);
                move("READ BIGST", ER_COMMAND);
                move("BIGST", ER_FILE);
                move(GST_NUMBER, ER_RIDFLD);
                move("GUEST OF RESERVATION IS MISSING", ER_DETAIL);
                p_LEAVE_FOR_ERROR_HANDLER();
            }
        }
        appendTo(FR_NAME.at(WS_FETCH_COUNT), null, trim(GST_LAST), ", ", trim(GST_FIRST));
        move(RSV_TYPE, FR_TYPE.at(WS_FETCH_COUNT));
        move(RSV_ARRIVAL, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, FR_ARR.at(WS_FETCH_COUNT));
        move(RSV_DEPART, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, FR_DEP.at(WS_FETCH_COUNT));
        move(RSV_GUESTS, WS_GUESTS_EDIT);
        move(WS_GUESTS_EDIT, FR_GUESTS.at(WS_FETCH_COUNT));
        if (!eq(RSV_ROOM, ZERO)) {
            move(RSV_ROOM, WS_ROOM_EDIT);
            move(WS_ROOM_EDIT, FR_ROOM.at(WS_FETCH_COUNT));
        }
        move(1, WS_ST_IX);
        while (cmp(WS_ST_IX, 5) <= 0) {
            if (eq(WS_STATUS_CODE.at(WS_ST_IX), RSV_STATUS)) {
                move(WS_STATUS_NAME.at(WS_ST_IX), FR_STAT.at(WS_FETCH_COUNT));
                break;
            }
            move(plus(WS_ST_IX, 1), WS_ST_IX);
        }
        if (cmp(WS_ST_IX, 5) > 0) {
            move(RSV_STATUS, FR_STAT.at(WS_FETCH_COUNT));
        }
    }

    void p_FORMAT_DATE() {
        move(SPACE, WS_DATE_SHOWN);
        if (!eq(WS_DATE_NUMBER, ZERO)) {
            appendTo(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    void p_READ_GUEST() {
        respond(read("BIGST", GST_NUMBER, BIGST_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL) && !eq(WS_RESP, NOTFND)) {
            move("READ-GUEST", ER_PARAGRAPH);
            move("READ BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_READ_QUEUE() {
        move(WS_TS_RECORD.len, WS_TS_LENGTH);
        respond(readQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_LENGTH, WS_TS_ITEM), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_QUEUE_STATE);
        } else if (eq(WS_RESP, QIDERR) || eq(WS_RESP, ITEMERR)) {
            move("M", WS_QUEUE_STATE);
            move(ZERO, CA_PAGE_NO);
        } else {
            move("READ-QUEUE", ER_PARAGRAPH);
            move("READQ TS BIVQ", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_WRITE_QUEUE() {
        respond(writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, QIDERR) || eq(WS_RESP, ITEMERR)) {
            respond(writeQueue(WS_TS_QUEUE, WS_TS_RECORD, null, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("WRITE-QUEUE", ER_PARAGRAPH);
            move("WRITEQ TS BIVQ", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_DELETE_QUEUE() {
        respond(deleteQueue(WS_TS_QUEUE), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL) && !eq(WS_RESP, QIDERR)) {
            move("DELETE-QUEUE", ER_PARAGRAPH);
            move("DELETEQ TS BIVQ", ER_COMMAND);
            p_CICS_FAILURE();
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
