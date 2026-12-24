package inn;

// Room and room type maintenance.
final class BIVO07 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_ROOM_SCREEN = field(11, 5, "X", 0);
    final Field WS_TYPE_SCREEN = field(16, 5, "X", 0);
    final Field WS_RESP = field(21, 4, "B8s", 0);
    final Field WS_RESP2 = field(25, 4, "B8s", 0);
    final Field WS_ROOM_INPUT = field(29, 55, "X", 0);
    final Field RM_ACTION = field(29, 1, "X", 0);
    final Field RM_ROOMNO = field(30, 3, "X", 0);
    final Field RM_DATA = field(33, 5, "X", 0);
    final Field RM_TYPE = field(33, 3, "X", 0);
    final Field RM_STATUS = field(36, 1, "X", 0);
    final Field RM_HKEEP = field(37, 1, "X", 0);
    final Field RM_TDESC = field(38, 30, "X", 0);
    final Field RM_FLOOR = field(68, 1, "X", 0);
    final Field RM_OCCUP = field(69, 7, "X", 0);
    final Field RM_SENT = field(76, 5, "X", 0);
    final Field RM_SHOWN_ROOMNO = field(81, 3, "D3", 0);
    final Field WS_TYPE_INPUT = field(84, 95, "X", 0);
    final Field RT_ACTION = field(84, 1, "X", 0);
    final Field RT_CODE = field(85, 3, "X", 0);
    final Field RT_DATA = field(88, 41, "X", 0);
    final Field RT_DESC = field(88, 30, "X", 0);
    final Field RT_BEDS = field(118, 1, "X", 0);
    final Field RT_MAXOCC = field(119, 1, "X", 0);
    final Field RT_RATE = field(120, 9, "X", 0);
    final Field RT_ROOMS = field(129, 3, "X", 0);
    final Field RT_INSERV = field(132, 3, "X", 0);
    final Field RT_SENT = field(135, 41, "X", 0);
    final Field RT_SENT_DESC = field(135, 30, "X", 0);
    final Field RT_SENT_BEDS = field(165, 1, "X", 0);
    final Field RT_SENT_MAXOCC = field(166, 1, "X", 0);
    final Field RT_SENT_RATE = field(167, 9, "X", 0);
    final Field RT_SHOWN_CODE = field(176, 3, "X", 0);
    final Field WS_ROOM_SENT = field(179, 5, "X", 0);
    final Field SN_TYPE = field(179, 3, "X", 0);
    final Field SN_STATUS = field(182, 1, "X", 0);
    final Field SN_HKEEP = field(183, 1, "X", 0);
    final Field WS_SLOT = field(184, 1, "D1", 0);
    final Field WS_VALUES = field(185, 128, "X", 0);
    final Field WS_BUSINESS_DATE = field(185, 8, "D8", 0);
    final Field WS_ROOM_NO = field(193, 3, "D3", 0);
    final Field WS_OCCUP_EDIT = field(196, 7, "D7", 0);
    final Field WS_COUNT_EDIT = field(203, 3, "ZZ9", 0);
    final Field WS_SEEN_COUNT = field(206, 7, "D7", 0);
    final Field WS_OLD_COUNT = field(213, 4, "P7", 0);
    final Field WS_NEW_COUNT = field(217, 4, "P7", 0);
    final Field WS_DIGIT = field(221, 1, "D1", 0);
    final Field WS_OLD_TYPE = field(222, 3, "X", 0);
    final Field WS_OLD_STATUS = field(225, 1, "X", 0);
    final Field WS_OLD_HKEEP = field(226, 1, "X", 0);
    final Field WS_OLD_OCCUPIED = field(227, 7, "D7", 0);
    final Field WS_READ_COUNT = field(234, 7, "D7", 0);
    final Field WS_OLD_DESC = field(241, 30, "X", 0);
    final Field WS_OLD_BEDS = field(271, 1, "D1", 0);
    final Field WS_OLD_MAXOCC = field(272, 1, "D1", 0);
    final Field WS_OLD_RATE = field(273, 4, "P7sv2", 0);
    final Field WS_NEW_DESC = field(277, 30, "X", 0);
    final Field WS_NEW_BEDS = field(307, 1, "D1", 0);
    final Field WS_NEW_MAXOCC = field(308, 1, "D1", 0);
    final Field WS_NEW_RATE = field(309, 4, "P7sv2", 0);
    final Field WS_COUNTS = field(313, 28, "X", 0);
    final Field WS_CHECK_TYPE = field(313, 3, "X", 0);
    final Field WS_ROOMS = field(316, 5, "D5", 0);
    final Field WS_IN_SERVICE = field(321, 5, "D5", 0);
    final Field WS_RESERVED = field(326, 5, "D5", 0);
    final Field WS_LARGER = field(331, 5, "D5", 0);
    final Field WS_CAPACITY = field(336, 5, "D5s", 0);
    final Field WS_NIGHT_LIMIT = field(341, 3, "D3", 0);
    final Field WS_NIGHT_TABLE = field(344, 760, "X", 0);
    final Field WS_NIGHT_BOOKED = field(344, 2, "B4", 2);
    final Field WS_NIGHT_LOOP = field(1104, 47, "X", 0);
    final Field WS_FIRST_DAY = field(1104, 7, "D7", 0);
    final Field WS_DAY = field(1111, 7, "D7", 0);
    final Field WS_STAY_FROM = field(1118, 7, "D7", 0);
    final Field WS_STAY_TO = field(1125, 7, "D7", 0);
    final Field WS_NX = field(1132, 7, "D7s", 0);
    final Field WS_OVERBOOK_NIGHT = field(1139, 10, "X", 0);
    final Field WS_OVERBOOK_FLAG = field(1149, 1, "X", 0);
    final Field WS_NIGHTS_FLAG = field(1150, 1, "X", 0);
    final Field WS_FLAGS = field(1151, 5, "X", 0);
    final Field WS_SEND_MODE = field(1151, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(1152, 1, "X", 0);
    final Field WS_RECORD_STATE = field(1153, 1, "X", 0);
    final Field WS_TYPE_STATE = field(1154, 1, "X", 0);
    final Field WS_KEY_STATE = field(1155, 1, "X", 0);
    final Field WS_INPUT_ATTR = field(1156, 1, "X", 0);
    final Field WS_SAVED_STATE = field(1157, 1, "X", 0);
    final Field WS_AUDIT_ACTION = field(1158, 1, "X", 0);
    final Field WS_AUDIT_FILE = field(1159, 3, "X", 0);
    final Field WS_AUDIT_KEY = field(1162, 10, "X", 0);
    final Field WS_DATE_TEXT = field(1172, 10, "X", 0);
    final Field WS_MESSAGE = field(1182, 79, "X", 0);
    final Field WS_BROWSE = field(1261, 19, "X", 0);
    final Field WS_P1_KEY = field(1261, 6, "X", 0);
    final Field WS_P1_TYPE = field(1261, 3, "X", 0);
    final Field WS_P1_NUMBER = field(1264, 3, "D3", 0);
    final Field WS_P3_KEY = field(1267, 11, "X", 0);
    final Field WS_P3_TYPE = field(1267, 3, "X", 0);
    final Field WS_P3_ARRIVAL = field(1270, 8, "D8", 0);
    final Field WS_BROWSE_OPEN = field(1278, 1, "X", 0);
    final Field WS_BROWSE_END = field(1279, 1, "X", 0);
    final Field BICTL_REC = field(1280, 40, "X", 0);
    final Field CTL_KEY = field(1280, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(1281, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(1289, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(1296, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(1302, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(1303, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(1304, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(1311, 4, "P7", 0);
    final Field BIRTY_REC = field(1320, 48, "X", 0);
    final Field RTY_CODE = field(1320, 3, "X", 0);
    final Field RTY_DESC = field(1323, 30, "X", 0);
    final Field RTY_BEDS = field(1353, 1, "D1", 0);
    final Field RTY_MAXOCC = field(1354, 1, "D1", 0);
    final Field RTY_RATE = field(1355, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(1359, 4, "P7", 0);
    final Field BIROM_REC = field(1368, 24, "X", 0);
    final Field ROM_NUMBER = field(1368, 3, "D3", 0);
    final Field ROM_P1_KEY = field(1371, 6, "X", 0);
    final Field ROM_TYPE = field(1371, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(1374, 3, "D3", 0);
    final Field ROM_FLOOR = field(1377, 1, "D1", 0);
    final Field ROM_STATUS = field(1378, 1, "X", 0);
    final Field ROM_HKEEP = field(1379, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(1380, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(1387, 4, "P7", 0);
    final Field BIRSV_REC = field(1392, 96, "X", 0);
    final Field RSV_NUMBER = field(1392, 7, "D7", 0);
    final Field RSV_P3_KEY = field(1399, 11, "X", 0);
    final Field RSV_TYPE = field(1399, 3, "X", 0);
    final Field RSV_ARRIVAL = field(1402, 8, "D8", 0);
    final Field RSV_P1_KEY = field(1410, 21, "X", 0);
    final Field RSV_GUEST = field(1410, 6, "D6", 0);
    final Field RSV_P2_KEY = field(1416, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(1416, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(1424, 7, "D7", 0);
    final Field RSV_DEPART = field(1431, 8, "D8", 0);
    final Field RSV_GUESTS = field(1439, 1, "D1", 0);
    final Field RSV_STATUS = field(1440, 1, "X", 0);
    final Field RSV_ROOM = field(1441, 3, "D3", 0);
    final Field RSV_RATE = field(1444, 4, "P7sv2", 0);
    final Field RSV_DISC = field(1448, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(1450, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(1455, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(1463, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(1471, 3, "D3", 0);
    final Field RSV_INVOICED = field(1474, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(1475, 4, "P7", 0);
    final Field BIVCCOMM = field(1488, 1485, "X", 0);
    final Field CA_HEADER = field(1488, 38, "X", 0);
    final Field CA_EYECATCHER = field(1488, 4, "X", 0);
    final Field CA_PROGRAM = field(1492, 8, "X", 0);
    final Field CA_FUNCTION = field(1500, 3, "X", 0);
    final Field CA_SCREEN = field(1503, 5, "X", 0);
    final Field CA_STATE = field(1508, 1, "X", 0);
    final Field CA_ACTION = field(1509, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(1510, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1518, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1519, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1520, 6, "X", 0);
    final Field CA_KEYS = field(1526, 27, "X", 0);
    final Field CA_RES_NO = field(1526, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1533, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1539, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1542, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1545, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1549, 3, "D3", 0);
    final Field CA_FLOOR = field(1552, 1, "D1", 0);
    final Field CA_COUNTERS = field(1553, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1553, 1, "D1", 0);
    final Field CA_COUNTER = field(1554, 22, "X", 22);
    final Field CA_CNT_FILE = field(1554, 8, "X", 22);
    final Field CA_CNT_KEY = field(1562, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1572, 4, "P7", 22);
    final Field CA_LINK = field(1642, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1642, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1645, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1648, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1728, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1731, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1739, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1747, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1748, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1749, 6, "X", 0);
    final Field CA_PAGING = field(1755, 18, "X", 0);
    final Field CA_PAGE_NO = field(1755, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1758, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1759, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1767, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1767, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1769, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1771, 2, "P3", 0);
    final Field CA_INPUT = field(1773, 1200, "X", 0);
    final Field BIVCAUD = field(2973, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2973, 8, "D8", 0);
    final Field AU_TRANSID = field(2981, 4, "X", 0);
    final Field AU_FUNCTION = field(2985, 3, "X", 0);
    final Field AU_ACTION = field(2988, 1, "X", 0);
    final Field AU_FILE = field(2989, 3, "X", 0);
    final Field AU_KEY = field(2992, 10, "X", 0);
    final Field AU_TERMID = field(3002, 4, "X", 0);
    final Field BIVCATTR = field(3053, 34, "X", 0);
    final Field AT_INPUT = field(3053, 10, "X", 0);
    final Field AT_UNPROT = field(3053, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(3054, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(3055, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(3056, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(3057, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(3058, 1, "X", 0);
    final Field AT_NUM = field(3059, 1, "X", 0);
    final Field AT_NUM_FSET = field(3060, 1, "X", 0);
    final Field AT_NUM_BRT = field(3061, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(3062, 1, "X", 0);
    final Field AT_OUTPUT = field(3063, 10, "X", 0);
    final Field AT_PROT = field(3063, 1, "X", 0);
    final Field AT_PROT_FSET = field(3064, 1, "X", 0);
    final Field AT_PROT_BRT = field(3065, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(3066, 1, "X", 0);
    final Field AT_PROT_DRK = field(3067, 1, "X", 0);
    final Field AT_ASKIP = field(3068, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(3069, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(3070, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(3071, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(3072, 1, "X", 0);
    final Field AT_COLORS = field(3073, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(3073, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(3074, 1, "X", 0);
    final Field AT_COLOR_RED = field(3075, 1, "X", 0);
    final Field AT_COLOR_PINK = field(3076, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(3077, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(3078, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(3079, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(3080, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(3081, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(3081, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(3082, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(3083, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(3084, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(3085, 2, "B4s", 0);
    final Field BIVCEDIT = field(3087, 225, "X", 0);
    final Field ED_INPUT = field(3087, 88, "X", 0);
    final Field ED_FUNCTION = field(3087, 1, "X", 0);
    final Field ED_SIGN = field(3088, 1, "X", 0);
    final Field ED_MSG_ID = field(3089, 6, "X", 0);
    final Field ED_VALUES = field(3095, 80, "X", 0);
    final Field ED_VALUE = field(3095, 20, "X", 20);
    final Field ED_FIELDS = field(3175, 35, "X", 0);
    final Field ED_DATE_TEXT = field(3175, 10, "X", 0);
    final Field ED_DATE = field(3185, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(3193, 12, "X", 0);
    final Field ED_AMOUNT = field(3205, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(3210, 102, "X", 0);
    final Field ED_MSG_LINE = field(3210, 100, "X", 0);
    final Field ED_RC = field(3310, 2, "D2", 0);
    final Field BIVCERR = field(3312, 193, "X", 0);
    final Field ER_EYECATCHER = field(3312, 4, "X", 0);
    final Field ER_KIND = field(3316, 1, "X", 0);
    final Field ER_PROGRAM = field(3317, 8, "X", 0);
    final Field ER_PARAGRAPH = field(3325, 30, "X", 0);
    final Field ER_COMMAND = field(3355, 30, "X", 0);
    final Field ER_RESP = field(3385, 8, "D8s", 0);
    final Field ER_RESP2 = field(3393, 8, "D8s", 0);
    final Field ER_FILE = field(3401, 8, "X", 0);
    final Field ER_RIDFLD = field(3409, 10, "X", 0);
    final Field ER_ABCODE = field(3419, 4, "X", 0);
    final Field ER_TRANSID = field(3423, 4, "X", 0);
    final Field ER_TERMID = field(3427, 4, "X", 0);
    final Field ER_FUNCTION = field(3431, 3, "X", 0);
    final Field ER_ROLLBACK = field(3434, 1, "X", 0);
    final Field ER_DETAIL = field(3435, 70, "X", 0);
    final Field BI07AI = field(3505, 198, "X", 0);
    final Field BI07AO = field(3505, 198, "X", 0);
    final Field ADATEO = field(3522, 10, "X", 0);
    final Field AACTIONL = field(3532, 2, "B4s", 0);
    final Field AACTIONA = field(3534, 1, "X", 0);
    final Field AACTIONI = field(3537, 1, "X", 0);
    final Field AACTIONO = field(3537, 1, "X", 0);
    final Field AROOMNOL = field(3538, 2, "B4s", 0);
    final Field AROOMNOA = field(3540, 1, "X", 0);
    final Field AROOMNOI = field(3543, 3, "X", 0);
    final Field AROOMNOO = field(3543, 3, "X", 0);
    final Field ATYPEL = field(3546, 2, "B4s", 0);
    final Field ATYPEA = field(3548, 1, "X", 0);
    final Field ATYPEI = field(3551, 3, "X", 0);
    final Field ATYPEO = field(3551, 3, "X", 0);
    final Field ATDESCO = field(3559, 30, "X", 0);
    final Field AFLOORO = field(3594, 1, "X", 0);
    final Field ASTATUSL = field(3595, 2, "B4s", 0);
    final Field ASTATUSA = field(3597, 1, "X", 0);
    final Field ASTATUSI = field(3600, 1, "X", 0);
    final Field ASTATUSO = field(3600, 1, "X", 0);
    final Field AHKEEPL = field(3601, 2, "B4s", 0);
    final Field AHKEEPA = field(3603, 1, "X", 0);
    final Field AHKEEPI = field(3606, 1, "X", 0);
    final Field AHKEEPO = field(3606, 1, "X", 0);
    final Field AOCCUPO = field(3612, 7, "X", 0);
    final Field AMSGO = field(3624, 79, "X", 0);
    final Field BI07BI = field(3703, 202, "X", 0);
    final Field BI07BO = field(3703, 202, "X", 0);
    final Field BDATEO = field(3720, 10, "X", 0);
    final Field BACTIONL = field(3730, 2, "B4s", 0);
    final Field BACTIONA = field(3732, 1, "X", 0);
    final Field BACTIONI = field(3735, 1, "X", 0);
    final Field BACTIONO = field(3735, 1, "X", 0);
    final Field BCODEL = field(3736, 2, "B4s", 0);
    final Field BCODEA = field(3738, 1, "X", 0);
    final Field BCODEI = field(3741, 3, "X", 0);
    final Field BCODEO = field(3741, 3, "X", 0);
    final Field BDESCL = field(3744, 2, "B4s", 0);
    final Field BDESCA = field(3746, 1, "X", 0);
    final Field BDESCI = field(3749, 30, "X", 0);
    final Field BDESCO = field(3749, 30, "X", 0);
    final Field BBEDSL = field(3779, 2, "B4s", 0);
    final Field BBEDSA = field(3781, 1, "X", 0);
    final Field BBEDSI = field(3784, 1, "X", 0);
    final Field BBEDSO = field(3784, 1, "X", 0);
    final Field BMAXOCCL = field(3785, 2, "B4s", 0);
    final Field BMAXOCCA = field(3787, 1, "X", 0);
    final Field BMAXOCCI = field(3790, 1, "X", 0);
    final Field BMAXOCCO = field(3790, 1, "X", 0);
    final Field BRATEL = field(3791, 2, "B4s", 0);
    final Field BRATEA = field(3793, 1, "X", 0);
    final Field BRATEI = field(3796, 9, "X", 0);
    final Field BRATEO = field(3796, 9, "X", 0);
    final Field BROOMSO = field(3810, 3, "X", 0);
    final Field BINSERVO = field(3818, 3, "X", 0);
    final Field BMSGO = field(3826, 79, "X", 0);
    final Field DFHCOMMAREA = field(3905, 4096, "X", 0);
    final Field EIBCALEN = field(8001, 5, "D5", 0);
    final Field EIBTRMID = field(8006, 4, "X", 0);
    final Field EIBTRNID = field(8010, 4, "X", 0);
    final Field EIBAID = field(8014, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO07() {
        super(8019);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(RM_SHOWN_ROOMNO, 1);
        zeros(WS_SLOT, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_ROOM_NO, 1);
        zeros(WS_OCCUP_EDIT, 1);
        zeros(WS_COUNT_EDIT, 1);
        zeros(WS_SEEN_COUNT, 1);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_DIGIT, 1);
        zeros(WS_OLD_OCCUPIED, 1);
        zeros(WS_READ_COUNT, 1);
        zeros(WS_OLD_BEDS, 1);
        zeros(WS_OLD_MAXOCC, 1);
        zeros(WS_OLD_RATE, 1);
        zeros(WS_NEW_BEDS, 1);
        zeros(WS_NEW_MAXOCC, 1);
        zeros(WS_NEW_RATE, 1);
        zeros(WS_ROOMS, 1);
        zeros(WS_IN_SERVICE, 1);
        zeros(WS_RESERVED, 1);
        zeros(WS_LARGER, 1);
        zeros(WS_CAPACITY, 1);
        zeros(WS_NIGHT_LIMIT, 1);
        zeros(WS_NIGHT_BOOKED, 380);
        zeros(WS_FIRST_DAY, 1);
        zeros(WS_DAY, 1);
        zeros(WS_STAY_FROM, 1);
        zeros(WS_STAY_TO, 1);
        zeros(WS_NX, 1);
        zeros(WS_P1_NUMBER, 1);
        zeros(WS_P3_ARRIVAL, 1);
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
        move("BIVO07", WS_PROGRAM);
        move("F07", WS_FUNCTION);
        move("BI07A", WS_ROOM_SCREEN);
        move("BI07B", WS_TYPE_SCREEN);
        move(1, WS_SLOT);
        move(9, WS_NEW_MAXOCC);
        move(380, WS_NIGHT_LIMIT);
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
        p_ROOMS_MAIN();
    }

    void p_ROOMS_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_ROOMS();
        } else {
            p_LOAD_INPUT();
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
                } else if (eq(EIBAID, "F4")) {
                    p_SWITCH_SCREEN();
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
        finish("BV07", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV07", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_ROOMS() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        move(WS_ROOM_SCREEN, CA_SCREEN);
        p_SET_CONTEXT();
        p_CLEAR_SCREEN();
    }

    void p_SET_CONTEXT() {
        move(WS_PROGRAM, CA_PROGRAM);
        move(WS_FUNCTION, CA_FUNCTION);
        move(WS_BUSINESS_DATE, CA_BUSINESS_DATE);
        move(CTL_AUDIT_STATE, CA_AUDIT_STATE);
    }

    void p_LOAD_INPUT() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            move(CA_INPUT.part(1, WS_TYPE_INPUT.len), WS_TYPE_INPUT);
        } else {
            move(WS_ROOM_SCREEN, CA_SCREEN);
            move(CA_INPUT.part(1, WS_ROOM_INPUT.len), WS_ROOM_INPUT);
        }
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

    void p_SWITCH_SCREEN() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            move(WS_ROOM_SCREEN, CA_SCREEN);
        } else {
            move(WS_TYPE_SCREEN, CA_SCREEN);
        }
        move(SPACE, CA_INPUT);
        p_CLEAR_SCREEN();
    }

    void p_CLEAR_SCREEN() {
        initialize(WS_ROOM_INPUT, WS_TYPE_INPUT);
        move("E", CA_STATE);
        move(ZERO, CA_ROOM_NO);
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
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            p_RECEIVE_TYPE_SCREEN();
        } else {
            p_RECEIVE_ROOM_SCREEN();
        }
    }

    void p_RECEIVE_ROOM_SCREEN() {
        respond(receive(Maps.BI07A, BI07AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(AACTIONI, RM_ACTION);
            move(AROOMNOI, RM_ROOMNO);
            move(ATYPEI, RM_TYPE);
            move(ASTATUSI, RM_STATUS);
            move(AHKEEPI, RM_HKEEP);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, RM_ACTION, RM_ROOMNO, RM_DATA);
        } else {
            move("RECEIVE-ROOM-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI07A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(RM_ACTION, "_", SPACE, false);
        replace(RM_ACTION, LOW, SPACE, false);
        replace(RM_ROOMNO, "_", SPACE, false);
        replace(RM_ROOMNO, LOW, SPACE, false);
        replace(RM_DATA, "_", SPACE, false);
        replace(RM_DATA, LOW, SPACE, false);
        move(upper(RM_ACTION), RM_ACTION);
        move(upper(RM_DATA), RM_DATA);
        move(ltrim(RM_TYPE), RM_TYPE);
    }

    void p_RECEIVE_TYPE_SCREEN() {
        respond(receive(Maps.BI07B, BI07BI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(BACTIONI, RT_ACTION);
            move(BCODEI, RT_CODE);
            move(BDESCI, RT_DESC);
            move(BBEDSI, RT_BEDS);
            move(BMAXOCCI, RT_MAXOCC);
            move(BRATEI, RT_RATE);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, RT_ACTION, RT_CODE, RT_DATA);
        } else {
            move("RECEIVE-TYPE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI07B", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(RT_ACTION, "_", SPACE, false);
        replace(RT_ACTION, LOW, SPACE, false);
        replace(RT_CODE, "_", SPACE, false);
        replace(RT_CODE, LOW, SPACE, false);
        replace(RT_DATA, "_", SPACE, false);
        replace(RT_DATA, LOW, SPACE, false);
        move(upper(RT_ACTION), RT_ACTION);
        move(upper(RT_CODE), RT_CODE);
        move(ltrim(RT_CODE), RT_CODE);
        move(ltrim(RT_DESC), RT_DESC);
    }

    void p_SEND_SCREEN() {
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            p_SEND_TYPE_SCREEN();
        } else {
            p_SEND_ROOM_SCREEN();
        }
    }

    void p_SEND_ROOM_SCREEN() {
        move(LOW, BI07AO);
        move(WS_DATE_TEXT, ADATEO);
        move(RM_ACTION, AACTIONO);
        move(RM_ROOMNO, AROOMNOO);
        move(RM_TYPE, ATYPEO);
        move(RM_TDESC, ATDESCO);
        move(RM_FLOOR, AFLOORO);
        move(RM_STATUS, ASTATUSO);
        move(RM_HKEEP, AHKEEPO);
        move(RM_OCCUP, AOCCUPO);
        p_SET_ROOM_ATTRIBUTES();
        move(WS_MESSAGE, AMSGO);
        move(RM_DATA, RM_SENT);
        move(WS_ROOM_INPUT, CA_INPUT.part(1, WS_ROOM_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI07A, BI07AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI07A, BI07AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-ROOM-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI07A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SEND_TYPE_SCREEN() {
        move(LOW, BI07BO);
        move(WS_DATE_TEXT, BDATEO);
        move(RT_ACTION, BACTIONO);
        move(RT_CODE, BCODEO);
        move(RT_DESC, BDESCO);
        move(RT_BEDS, BBEDSO);
        move(RT_MAXOCC, BMAXOCCO);
        move(RT_RATE, BRATEO);
        move(RT_ROOMS, BROOMSO);
        move(RT_INSERV, BINSERVO);
        p_SET_TYPE_ATTRIBUTES();
        move(WS_MESSAGE, BMSGO);
        move(RT_DATA, RT_SENT);
        move(WS_TYPE_INPUT, CA_INPUT.part(1, WS_TYPE_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI07B, BI07BO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI07B, BI07BO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-TYPE-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI07B", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SET_ROOM_ATTRIBUTES() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            move(AT_ASKIP_FSET, WS_INPUT_ATTR);
        } else {
            move(AT_UNPROT_FSET, WS_INPUT_ATTR);
        }
        move(WS_INPUT_ATTR, AACTIONA, AROOMNOA, ATYPEA, ASTATUSA, AHKEEPA);
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, AACTIONA);
            move(AT_CURSOR_LENGTH, AACTIONL);
        } else if (eq(WS_ERROR_FIELD, "K")) {
            move(AT_UNPROT_BRT_FSET, AROOMNOA);
            move(AT_CURSOR_LENGTH, AROOMNOL);
        } else if (eq(WS_ERROR_FIELD, "T")) {
            move(AT_UNPROT_BRT_FSET, ATYPEA);
            move(AT_CURSOR_LENGTH, ATYPEL);
        } else if (eq(WS_ERROR_FIELD, "S")) {
            move(AT_UNPROT_BRT_FSET, ASTATUSA);
            move(AT_CURSOR_LENGTH, ASTATUSL);
        } else if (eq(WS_ERROR_FIELD, "H")) {
            move(AT_UNPROT_BRT_FSET, AHKEEPA);
            move(AT_CURSOR_LENGTH, AHKEEPL);
        } else {
            move(AT_CURSOR_LENGTH, AACTIONL);
        }
    }

    void p_SET_TYPE_ATTRIBUTES() {
        if (eq(CA_STATE, "C") || eq(CA_STATE, "D")) {
            move(AT_ASKIP_FSET, WS_INPUT_ATTR);
        } else {
            move(AT_UNPROT_FSET, WS_INPUT_ATTR);
        }
        move(WS_INPUT_ATTR, BACTIONA, BCODEA, BDESCA, BBEDSA, BMAXOCCA, BRATEA);
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, BACTIONA);
            move(AT_CURSOR_LENGTH, BACTIONL);
        } else if (eq(WS_ERROR_FIELD, "K")) {
            move(AT_UNPROT_BRT_FSET, BCODEA);
            move(AT_CURSOR_LENGTH, BCODEL);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            move(AT_UNPROT_BRT_FSET, BDESCA);
            move(AT_CURSOR_LENGTH, BDESCL);
        } else if (eq(WS_ERROR_FIELD, "B")) {
            move(AT_UNPROT_BRT_FSET, BBEDSA);
            move(AT_CURSOR_LENGTH, BBEDSL);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            move(AT_UNPROT_BRT_FSET, BMAXOCCA);
            move(AT_CURSOR_LENGTH, BMAXOCCL);
        } else if (eq(WS_ERROR_FIELD, "R")) {
            move(AT_UNPROT_BRT_FSET, BRATEA);
            move(AT_CURSOR_LENGTH, BRATEL);
        } else {
            move(AT_CURSOR_LENGTH, BACTIONL);
        }
    }

    void p_CHECK_ENTRIES() {
        p_RECEIVE_SCREEN();
        initialize(CA_COUNTERS);
        if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
            p_CHECK_TYPE_ENTRIES();
        } else {
            p_CHECK_ROOM_ENTRIES();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_ROOM_ENTRIES() {
        if (!eq(RM_ACTION, "A") && !eq(RM_ACTION, "C") && !eq(RM_ACTION, "D") && !eq(RM_ACTION, "I")) {
            move("A", WS_ERROR_FIELD);
            move("BI016E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (eq(RM_ROOMNO, SPACE)) {
            move("K", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_CHECK_ROOM_NUMBER();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_READ_ROOM();
            if (eq(RM_ACTION, "A")) {
                p_CHECK_ROOM_ADD();
            } else if (eq(WS_RECORD_STATE, "G")) {
                p_CLEAR_ROOM();
                move("K", WS_ERROR_FIELD);
                move("BI704E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else if (eq(RM_ACTION, "C")) {
                p_CHECK_ROOM_CHANGE();
            } else if (eq(RM_ACTION, "D")) {
                p_CHECK_ROOM_DELETE();
            } else {
                p_SHOW_ROOM();
            }
        }
    }

    void p_CHECK_ROOM_NUMBER() {
        move(trim(RM_ROOMNO), RM_ROOMNO);
        if (digits(RM_ROOMNO) && !eq(RM_ROOMNO.part(1, 1), "0") && !eq(RM_ROOMNO.part(2, 2), "00")) {
            move(RM_ROOMNO, WS_ROOM_NO);
            move(RM_ROOMNO.part(1, 1), WS_DIGIT);
        } else {
            move("K", WS_ERROR_FIELD);
            move("BI702E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_ROOM_ADD() {
        move(SPACE, RM_TDESC, RM_OCCUP);
        move(WS_DIGIT, RM_FLOOR);
        move(WS_ROOM_NO, RM_SHOWN_ROOMNO);
        if (eq(RM_STATUS, SPACE)) {
            move("S", RM_STATUS);
        }
        if (eq(RM_HKEEP, SPACE)) {
            move("C", RM_HKEEP);
        }
        if (eq(WS_RECORD_STATE, "F")) {
            move("K", WS_ERROR_FIELD);
            move("BI703E", ED_MSG_ID);
            p_FORMAT_ROOM_MESSAGE();
        } else if (eq(RM_TYPE, SPACE)) {
            move("T", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_CHECK_ROOM_FIELDS();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("A", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_ROOM_FIELDS() {
        move(RM_TYPE, RTY_CODE);
        p_READ_TYPE();
        if (eq(WS_TYPE_STATE, "F")) {
            move(RTY_DESC, RM_TDESC);
        } else {
            move(SPACE, RM_TDESC);
        }
        if (eq(WS_TYPE_STATE, "G")) {
            move("T", WS_ERROR_FIELD);
            move("BI013E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!eq(RM_STATUS, "S") && !eq(RM_STATUS, "O")) {
            move("S", WS_ERROR_FIELD);
            move("BI705E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!eq(RM_HKEEP, "C") && !eq(RM_HKEEP, "D")) {
            move("H", WS_ERROR_FIELD);
            move("BI706E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_ROOM_CHANGE() {
        p_MERGE_ROOM_INPUT();
        p_SHOW_ROOM_DERIVED();
        p_CHECK_ROOM_FIELDS();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_TEST_ROOM_CHANGE_RULES();
        }
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            // CONTINUE
        } else if (eq(RM_TYPE, WS_OLD_TYPE) && eq(RM_STATUS, WS_OLD_STATUS) && eq(RM_HKEEP, WS_OLD_HKEEP)) {
            move("BI007I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_KEEP_ROOM_COUNTER();
            move("C", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_MERGE_ROOM_INPUT() {
        if (eq(WS_ROOM_NO, RM_SHOWN_ROOMNO)) {
            move("Y", WS_KEY_STATE);
        } else {
            move("N", WS_KEY_STATE);
        }
        move(RM_SENT, WS_ROOM_SENT);
        if (eq(RM_TYPE, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RM_TYPE, SN_TYPE))) {
            move(WS_OLD_TYPE, RM_TYPE);
        }
        if (eq(RM_STATUS, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RM_STATUS, SN_STATUS))) {
            move(WS_OLD_STATUS, RM_STATUS);
        }
        if (eq(RM_HKEEP, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RM_HKEEP, SN_HKEEP))) {
            move(WS_OLD_HKEEP, RM_HKEEP);
        }
        move(WS_ROOM_NO, RM_SHOWN_ROOMNO);
    }

    void p_TEST_ROOM_CHANGE_RULES() {
        if (eq(RM_STATUS, "O") && eq(WS_OLD_STATUS, "S")) {
            move("S", WS_ERROR_FIELD);
        } else {
            if (!eq(RM_TYPE, WS_OLD_TYPE)) {
                move("T", WS_ERROR_FIELD);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            // CONTINUE
        } else if (!eq(WS_OLD_OCCUPIED, ZERO)) {
            p_SET_OCCUPIED_MESSAGE();
        } else if (eq(WS_OLD_STATUS, "S")) {
            move(WS_OLD_TYPE, WS_CHECK_TYPE);
            p_CHECK_OVERBOOKING();
            if (eq(WS_OVERBOOK_FLAG, "Y")) {
                p_SET_OVERBOOKED_MESSAGE();
            } else {
                move(SPACE, WS_ERROR_FIELD);
            }
        } else {
            move(SPACE, WS_ERROR_FIELD);
        }
    }

    void p_SET_OCCUPIED_MESSAGE() {
        move("BI707E", ED_MSG_ID);
        p_FORMAT_ROOM_MESSAGE();
    }

    void p_SET_OVERBOOKED_MESSAGE() {
        move(SPACE, ED_VALUES);
        move(WS_CHECK_TYPE, ED_VALUE.at(1));
        move(WS_OVERBOOK_NIGHT, ED_VALUE.at(2));
        move("BI708E", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_CHECK_ROOM_DELETE() {
        p_SHOW_ROOM();
        p_TEST_ROOM_DELETE_RULES();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_KEEP_ROOM_COUNTER();
            move("D", CA_ACTION);
            move("D", CA_STATE);
            move("BI018W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_CLEAR_ROOM();
        }
    }

    void p_TEST_ROOM_DELETE_RULES() {
        if (!eq(WS_OLD_OCCUPIED, ZERO)) {
            move("K", WS_ERROR_FIELD);
            p_SET_OCCUPIED_MESSAGE();
        } else {
            p_COUNT_ROOM_RESERVATIONS();
            if ((cmp(WS_RESERVED, ZERO) > 0)) {
                move("K", WS_ERROR_FIELD);
                move("BI709E", ED_MSG_ID);
                p_FORMAT_ROOM_MESSAGE();
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE) && eq(WS_OLD_STATUS, "S")) {
            move(WS_OLD_TYPE, WS_CHECK_TYPE);
            p_CHECK_OVERBOOKING();
            if (eq(WS_OVERBOOK_FLAG, "Y")) {
                move("K", WS_ERROR_FIELD);
                p_SET_OVERBOOKED_MESSAGE();
            }
        }
    }

    void p_SHOW_ROOM() {
        move(WS_OLD_TYPE, RM_TYPE);
        move(WS_OLD_STATUS, RM_STATUS);
        move(WS_OLD_HKEEP, RM_HKEEP);
        move(WS_ROOM_NO, RM_SHOWN_ROOMNO);
        p_SHOW_ROOM_DERIVED();
        move(RM_TYPE, RTY_CODE);
        p_READ_TYPE();
        if (eq(WS_TYPE_STATE, "F")) {
            move(RTY_DESC, RM_TDESC);
        } else {
            move(SPACE, RM_TDESC);
        }
    }

    void p_SHOW_ROOM_DERIVED() {
        move(WS_DIGIT, RM_FLOOR);
        if (eq(WS_OLD_OCCUPIED, ZERO)) {
            move(SPACE, RM_OCCUP);
        } else {
            move(WS_OLD_OCCUPIED, WS_OCCUP_EDIT);
            move(WS_OCCUP_EDIT, RM_OCCUP);
        }
    }

    void p_KEEP_ROOM_COUNTER() {
        move(WS_ROOM_NO, CA_ROOM_NO);
        move(WS_READ_COUNT, CA_CNT_VALUE.at(WS_SLOT));
        move("BIROM", CA_CNT_FILE.at(WS_SLOT));
        move(RM_ROOMNO, CA_CNT_KEY.at(WS_SLOT));
        move(1, CA_COUNTER_USED);
    }

    void p_CLEAR_ROOM() {
        move(SPACE, RM_DATA, RM_TDESC, RM_FLOOR, RM_OCCUP);
        move(ZERO, RM_SHOWN_ROOMNO, CA_ROOM_NO);
        initialize(CA_COUNTERS);
    }

    void p_FORMAT_ROOM_MESSAGE() {
        move(SPACE, ED_VALUES);
        move(RM_ROOMNO, ED_VALUE.at(1));
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_CHECK_TYPE_ENTRIES() {
        if (!eq(RT_ACTION, "A") && !eq(RT_ACTION, "C") && !eq(RT_ACTION, "D") && !eq(RT_ACTION, "I")) {
            move("A", WS_ERROR_FIELD);
            move("BI016E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (eq(RT_CODE, SPACE)) {
            move("K", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!upperLetters(RT_CODE) || eq(RT_CODE.part(2, 1), SPACE) || eq(RT_CODE.part(3, 1), SPACE)) {
            move("K", WS_ERROR_FIELD);
            move("BI710E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(RT_CODE, RTY_CODE);
            p_READ_TYPE();
            if (eq(RT_ACTION, "A")) {
                p_CHECK_TYPE_ADD();
            } else if (eq(WS_TYPE_STATE, "G")) {
                p_CLEAR_TYPE();
                move("K", WS_ERROR_FIELD);
                move("BI013E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else if (eq(RT_ACTION, "C")) {
                p_CHECK_TYPE_CHANGE();
            } else if (eq(RT_ACTION, "D")) {
                p_CHECK_TYPE_DELETE();
            } else {
                p_SHOW_TYPE();
            }
        }
    }

    void p_CHECK_TYPE_ADD() {
        move(RT_CODE, RT_SHOWN_CODE);
        move(ZERO, WS_ROOMS, WS_IN_SERVICE);
        p_SHOW_TYPE_COUNTS();
        if (eq(WS_TYPE_STATE, "F")) {
            move("K", WS_ERROR_FIELD);
            move("BI711E", ED_MSG_ID);
            p_FORMAT_TYPE_MESSAGE();
        } else {
            p_CHECK_TYPE_FIELDS();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("A", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_CHECK_TYPE_FIELDS() {
        if (eq(RT_DESC, SPACE)) {
            move("D", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (eq(RT_BEDS, SPACE)) {
            move("B", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (!digits(RT_BEDS)) {
            move("B", WS_ERROR_FIELD);
            move("BI025E", ED_MSG_ID);
        } else if ((cmp(RT_BEDS, "1") < 0) || (cmp(RT_BEDS, "4") > 0)) {
            move("B", WS_ERROR_FIELD);
            move("BI712E", ED_MSG_ID);
        } else if (eq(RT_MAXOCC, SPACE)) {
            move("M", WS_ERROR_FIELD);
            move("BI009E", ED_MSG_ID);
        } else if (!digits(RT_MAXOCC)) {
            move("M", WS_ERROR_FIELD);
            move("BI025E", ED_MSG_ID);
        } else if ((cmp(RT_MAXOCC, RT_BEDS) < 0) || (cmp(RT_MAXOCC, "6") > 0)) {
            move("M", WS_ERROR_FIELD);
            move("BI712E", ED_MSG_ID);
        }
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            p_FORMAT_MESSAGE();
        } else {
            move(RT_RATE, ED_AMOUNT_TEXT);
            move(SPACE, ED_SIGN);
            move("A", ED_FUNCTION);
            p_CALL_EDIT_SERVICES();
            if (eq(ED_RC, 4)) {
                move("R", WS_ERROR_FIELD);
                move("BI009E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else if (!eq(ED_RC, 0)) {
                move("R", WS_ERROR_FIELD);
                move(ED_MSG_LINE, WS_MESSAGE);
            } else if ((cmp(ED_AMOUNT, decimal("1.00")) < 0) || (cmp(ED_AMOUNT, decimal("9999.99")) > 0)) {
                move("R", WS_ERROR_FIELD);
                move("BI713E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                move(ED_AMOUNT, WS_NEW_RATE);
                move(RT_DESC, WS_NEW_DESC);
                move(RT_BEDS, WS_NEW_BEDS);
                move(RT_MAXOCC, WS_NEW_MAXOCC);
                p_EDIT_RATE();
            }
        }
    }

    void p_EDIT_RATE() {
        move(WS_NEW_RATE, ED_AMOUNT);
        move("E", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_AMOUNT_TEXT, RT_RATE);
    }

    void p_CHECK_TYPE_CHANGE() {
        p_KEEP_OLD_TYPE();
        p_MERGE_TYPE_INPUT();
        move(RT_CODE, WS_CHECK_TYPE);
        p_COUNT_TYPE_ROOMS();
        p_SHOW_TYPE_COUNTS();
        p_CHECK_TYPE_FIELDS();
        if (eq(WS_ERROR_FIELD, SPACE) && (cmp(WS_NEW_MAXOCC, WS_OLD_MAXOCC) < 0)) {
            p_COUNT_ALL_TYPE_RESERVATIONS();
            if ((cmp(WS_LARGER, ZERO) > 0)) {
                move("M", WS_ERROR_FIELD);
                move("BI723E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            }
        }
        if (!eq(WS_ERROR_FIELD, SPACE)) {
            // CONTINUE
        } else if (eq(WS_NEW_DESC, WS_OLD_DESC) && eq(WS_NEW_BEDS, WS_OLD_BEDS) && eq(WS_NEW_MAXOCC, WS_OLD_MAXOCC) && eq(WS_NEW_RATE, WS_OLD_RATE)) {
            move("BI007I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_KEEP_TYPE_COUNTER();
            move("C", CA_ACTION);
            move("C", CA_STATE);
            move("BI017I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_KEEP_OLD_TYPE() {
        move(RTY_DESC, WS_OLD_DESC);
        move(RTY_BEDS, WS_OLD_BEDS);
        move(RTY_MAXOCC, WS_OLD_MAXOCC);
        move(RTY_RATE, WS_OLD_RATE);
    }

    void p_MERGE_TYPE_INPUT() {
        if (eq(RT_CODE, RT_SHOWN_CODE)) {
            move("Y", WS_KEY_STATE);
        } else {
            move("N", WS_KEY_STATE);
        }
        if (eq(RT_DESC, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RT_DESC, RT_SENT_DESC))) {
            move(WS_OLD_DESC, RT_DESC);
        }
        if (eq(RT_BEDS, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RT_BEDS, RT_SENT_BEDS))) {
            move(WS_OLD_BEDS, RT_BEDS);
        }
        if (eq(RT_MAXOCC, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RT_MAXOCC, RT_SENT_MAXOCC))) {
            move(WS_OLD_MAXOCC, RT_MAXOCC);
        }
        if (eq(RT_RATE, SPACE) || (eq(WS_KEY_STATE, "N") && eq(RT_RATE, RT_SENT_RATE))) {
            move(WS_OLD_RATE, WS_NEW_RATE);
            p_EDIT_RATE();
        }
        move(RT_CODE, RT_SHOWN_CODE);
    }

    void p_CHECK_TYPE_DELETE() {
        p_SHOW_TYPE();
        p_COUNT_ALL_TYPE_RESERVATIONS();
        if ((cmp(WS_ROOMS, ZERO) > 0) || (cmp(WS_RESERVED, ZERO) > 0)) {
            p_CLEAR_TYPE();
            move("K", WS_ERROR_FIELD);
            move("BI714E", ED_MSG_ID);
            p_FORMAT_TYPE_MESSAGE();
        } else {
            p_KEEP_TYPE_COUNTER();
            move("D", CA_ACTION);
            move("D", CA_STATE);
            move("BI018W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_SHOW_TYPE() {
        p_KEEP_OLD_TYPE();
        move(RTY_DESC, RT_DESC);
        move(WS_OLD_BEDS, RT_BEDS);
        move(WS_OLD_MAXOCC, RT_MAXOCC);
        move(WS_OLD_RATE, WS_NEW_RATE);
        p_EDIT_RATE();
        move(RT_CODE, RT_SHOWN_CODE, WS_CHECK_TYPE);
        p_COUNT_TYPE_ROOMS();
        p_SHOW_TYPE_COUNTS();
    }

    void p_SHOW_TYPE_COUNTS() {
        move(WS_ROOMS, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, RT_ROOMS);
        move(WS_IN_SERVICE, WS_COUNT_EDIT);
        move(WS_COUNT_EDIT, RT_INSERV);
    }

    void p_KEEP_TYPE_COUNTER() {
        move(RT_CODE, CA_ROOM_TYPE);
        move(RTY_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT));
        move("BIRTY", CA_CNT_FILE.at(WS_SLOT));
        move(RT_CODE, CA_CNT_KEY.at(WS_SLOT));
        move(1, CA_COUNTER_USED);
    }

    void p_CLEAR_TYPE() {
        move(SPACE, RT_DATA, RT_ROOMS, RT_INSERV, RT_SHOWN_CODE);
        move(SPACE, CA_ROOM_TYPE);
        initialize(CA_COUNTERS);
    }

    void p_FORMAT_TYPE_MESSAGE() {
        move(SPACE, ED_VALUES);
        move(RT_CODE, ED_VALUE.at(1));
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_COUNT_TYPE_ROOMS() {
        move(ZERO, WS_ROOMS, WS_IN_SERVICE);
        move(WS_CHECK_TYPE, WS_P1_TYPE);
        move(ZERO, WS_P1_NUMBER);
        respond(beginBrowse("BIROMP1", WS_P1_KEY, WS_P1_TYPE.len), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("COUNT-TYPE-ROOMS", ER_PARAGRAPH);
            move("STARTBR BIROMP1", ER_COMMAND);
            move("BIROMP1", ER_FILE);
            move(WS_P1_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIROMP1", WS_P1_KEY, BIROM_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                if (!eq(ROM_TYPE, WS_CHECK_TYPE)) {
                    move("Y", WS_BROWSE_END);
                } else {
                    move(plus(WS_ROOMS, 1), WS_ROOMS);
                    if (eq(ROM_STATUS, "S")) {
                        move(plus(WS_IN_SERVICE, 1), WS_IN_SERVICE);
                    }
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("COUNT-TYPE-ROOMS", ER_PARAGRAPH);
                move("READNEXT BIROMP1", ER_COMMAND);
                move("BIROMP1", ER_FILE);
                move(WS_P1_KEY, ER_RIDFLD);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse("BIROMP1"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("COUNT-TYPE-ROOMS", ER_PARAGRAPH);
                move("ENDBR BIROMP1", ER_COMMAND);
                move("BIROMP1", ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
    }

    void p_COUNT_ALL_TYPE_RESERVATIONS() {
        move(RT_CODE, WS_CHECK_TYPE);
        move(ZERO, WS_P3_ARRIVAL);
        move("N", WS_NIGHTS_FLAG);
        p_SCAN_TYPE_RESERVATIONS();
    }

    void p_SCAN_TYPE_RESERVATIONS() {
        move(ZERO, WS_RESERVED, WS_LARGER);
        if (eq(WS_NIGHTS_FLAG, "Y")) {
            initialize(WS_NIGHT_TABLE);
        }
        move(WS_CHECK_TYPE, WS_P3_TYPE);
        p_START_P3_BROWSE();
        if (eq(WS_BROWSE_END, "N")) {
            p_NEXT_P3_RECORD();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            if (!eq(RSV_TYPE, WS_CHECK_TYPE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move(plus(WS_RESERVED, 1), WS_RESERVED);
                if (eq(RSV_STATUS, "B") && (cmp(RSV_GUESTS, WS_NEW_MAXOCC) > 0)) {
                    move(plus(WS_LARGER, 1), WS_LARGER);
                }
                if (eq(WS_NIGHTS_FLAG, "Y")) {
                    if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) && (cmp(RSV_DEPART, WS_BUSINESS_DATE) > 0)) {
                        p_ADD_STAY_NIGHTS();
                    }
                }
                p_NEXT_P3_RECORD();
            }
        }
        p_END_P3_BROWSE();
    }

    void p_ADD_STAY_NIGHTS() {
        move(day(RSV_ARRIVAL), WS_STAY_FROM);
        if ((cmp(WS_STAY_FROM, WS_FIRST_DAY) < 0)) {
            move(WS_FIRST_DAY, WS_STAY_FROM);
        }
        move(day(RSV_DEPART), WS_STAY_TO);
        move(WS_STAY_FROM, WS_DAY);
        while (!(!(cmp(WS_DAY, WS_STAY_TO) < 0))) {
            move(plus(minus(WS_DAY, WS_FIRST_DAY), 1), WS_NX);
            if (!(cmp(WS_NX, WS_NIGHT_LIMIT) > 0)) {
                move(plus(WS_NIGHT_BOOKED.at(WS_NX), 1), WS_NIGHT_BOOKED.at(WS_NX));
            }
            move(plus(WS_DAY, 1), WS_DAY);
        }
    }

    void p_CHECK_OVERBOOKING() {
        move("N", WS_OVERBOOK_FLAG);
        move(SPACE, WS_OVERBOOK_NIGHT);
        p_COUNT_TYPE_ROOMS();
        move(minus(WS_IN_SERVICE, 1), WS_CAPACITY);
        move(day(WS_BUSINESS_DATE), WS_FIRST_DAY);
        move(date(minus(WS_FIRST_DAY, 14)), WS_P3_ARRIVAL);
        move(9, WS_NEW_MAXOCC);
        move("Y", WS_NIGHTS_FLAG);
        p_SCAN_TYPE_RESERVATIONS();
        move(1, WS_NX);
        while (!((cmp(WS_NX, WS_NIGHT_LIMIT) > 0) || eq(WS_OVERBOOK_FLAG, "Y"))) {
            if ((cmp(WS_NIGHT_BOOKED.at(WS_NX), WS_CAPACITY) > 0)) {
                move("Y", WS_OVERBOOK_FLAG);
                move(date(minus(plus(WS_FIRST_DAY, WS_NX), 1)), ED_DATE);
                move("F", ED_FUNCTION);
                p_CALL_EDIT_SERVICES();
                move(ED_DATE_TEXT, WS_OVERBOOK_NIGHT);
            }
            move(plus(WS_NX, 1), WS_NX);
        }
    }

    void p_COUNT_ROOM_RESERVATIONS() {
        move(ZERO, WS_RESERVED);
        move(LOW, WS_P3_KEY);
        p_START_P3_BROWSE();
        if (eq(WS_BROWSE_END, "N")) {
            p_NEXT_P3_RECORD();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            if (eq(RSV_ROOM, WS_ROOM_NO)) {
                move(plus(WS_RESERVED, 1), WS_RESERVED);
                move("Y", WS_BROWSE_END);
            } else {
                p_NEXT_P3_RECORD();
            }
        }
        p_END_P3_BROWSE();
    }

    void p_START_P3_BROWSE() {
        respond(beginBrowse("BIRSVP3", WS_P3_KEY, 0), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("START-P3-BROWSE", ER_PARAGRAPH);
            move("STARTBR BIRSVP3", ER_COMMAND);
            move("BIRSVP3", ER_FILE);
            move(WS_P3_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_NEXT_P3_RECORD() {
        respond(fetch("BIRSVP3", WS_P3_KEY, BIRSV_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL) || eq(WS_RESP, DUPKEY)) {
            // CONTINUE
        } else if (eq(WS_RESP, ENDFILE)) {
            move("Y", WS_BROWSE_END);
        } else {
            move("NEXT-P3-RECORD", ER_PARAGRAPH);
            move("READNEXT BIRSVP3", ER_COMMAND);
            move("BIRSVP3", ER_FILE);
            move(WS_P3_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_END_P3_BROWSE() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse("BIRSVP3"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("END-P3-BROWSE", ER_PARAGRAPH);
                move("ENDBR BIRSVP3", ER_COMMAND);
                move("BIRSVP3", ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
    }

    void p_CONFIRM_UPDATE() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move(CA_STATE, WS_SAVED_STATE);
            move("E", CA_STATE);
            if (eq(CA_SCREEN, WS_TYPE_SCREEN)) {
                p_APPLY_TYPE();
            } else {
                p_APPLY_ROOM();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_APPLY_ROOM() {
        move(RM_ROOMNO, WS_ROOM_NO);
        move(RM_ROOMNO.part(1, 1), WS_DIGIT);
        move("ROM", WS_AUDIT_FILE);
        move(RM_ROOMNO, WS_AUDIT_KEY);
        if (eq(CA_ACTION, "A")) {
            p_APPLY_ROOM_ADD();
        } else if (eq(CA_ACTION, "C")) {
            p_APPLY_ROOM_CHANGE();
        } else {
            p_APPLY_ROOM_DELETE();
        }
    }

    void p_APPLY_ROOM_ADD() {
        move(RM_TYPE, RTY_CODE);
        p_LOCK_TYPE();
        if (eq(WS_TYPE_STATE, "G")) {
            p_ROLL_BACK();
            move("T", WS_ERROR_FIELD);
            move("BI013E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move(RTY_DESC, RM_TDESC);
            move(SPACE, BIROM_REC);
            move(WS_ROOM_NO, ROM_NUMBER, ROM_P1_NUMBER);
            move(RM_TYPE, ROM_TYPE);
            move(WS_DIGIT, ROM_FLOOR);
            move(RM_STATUS, ROM_STATUS);
            move(RM_HKEEP, ROM_HKEEP);
            move(ZERO, ROM_OCCUPIED_BY, ROM_CHANGE_COUNT);
            respond(write("BIROM", ROM_NUMBER, BIROM_REC), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                move("A", WS_AUDIT_ACTION);
                p_FINISH_UPDATE();
                move("BI715I", ED_MSG_ID);
                p_FORMAT_ROOM_MESSAGE();
            } else if (eq(WS_RESP, DUPREC)) {
                p_ROLL_BACK();
                move("K", WS_ERROR_FIELD);
                move("BI703E", ED_MSG_ID);
                p_FORMAT_ROOM_MESSAGE();
            } else {
                move("APPLY-ROOM-ADD", ER_PARAGRAPH);
                move("WRITE BIROM", ER_COMMAND);
                move("BIROM", ER_FILE);
                move(ROM_NUMBER, ER_RIDFLD);
                p_CHECK_UPDATE_RESP();
            }
        }
    }

    void p_APPLY_ROOM_CHANGE() {
        p_CHECK_CURRENT_ROOM();
        if (eq(WS_RECORD_STATE, "F")) {
            if (!eq(RM_TYPE, WS_OLD_TYPE)) {
                move(RM_TYPE, RTY_CODE);
                p_READ_TYPE();
                if (eq(WS_TYPE_STATE, "G")) {
                    move("T", WS_ERROR_FIELD);
                    move("BI013E", ED_MSG_ID);
                    p_FORMAT_MESSAGE();
                }
            }
            if (eq(WS_ERROR_FIELD, SPACE)) {
                p_TEST_ROOM_CHANGE_RULES();
            }
            if (eq(WS_ERROR_FIELD, SPACE)) {
                p_LOCK_CURRENT_ROOM();
            }
            if (eq(WS_ERROR_FIELD, SPACE) && eq(WS_RECORD_STATE, "F")) {
                p_REWRITE_ROOM();
            }
        }
    }

    void p_REWRITE_ROOM() {
        if (!eq(RM_TYPE, WS_OLD_TYPE)) {
            move(RM_TYPE, RTY_CODE);
            p_LOCK_TYPE();
        } else {
            move("F", WS_TYPE_STATE);
        }
        if (eq(WS_TYPE_STATE, "G")) {
            p_ROLL_BACK();
            move("T", WS_ERROR_FIELD);
            move("BI013E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            move(RM_TYPE, ROM_TYPE);
            move(WS_ROOM_NO, ROM_P1_NUMBER);
            move(RM_STATUS, ROM_STATUS);
            move(RM_HKEEP, ROM_HKEEP);
            move(ROM_CHANGE_COUNT, WS_OLD_COUNT);
            p_NEXT_COUNT();
            move(WS_NEW_COUNT, ROM_CHANGE_COUNT);
            respond(rewrite("BIROM", BIROM_REC), WS_RESP, WS_RESP2);
            move("REWRITE-ROOM", ER_PARAGRAPH);
            move("REWRITE BIROM", ER_COMMAND);
            move("BIROM", ER_FILE);
            move(ROM_NUMBER, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("C", WS_AUDIT_ACTION);
            p_FINISH_UPDATE();
            move(ROM_TYPE, WS_OLD_TYPE);
            move(ROM_STATUS, WS_OLD_STATUS);
            move(ROM_HKEEP, WS_OLD_HKEEP);
            p_SHOW_ROOM();
            move("BI716I", ED_MSG_ID);
            p_FORMAT_ROOM_MESSAGE();
        }
    }

    void p_APPLY_ROOM_DELETE() {
        p_CHECK_CURRENT_ROOM();
        if (eq(WS_RECORD_STATE, "F")) {
            p_TEST_ROOM_DELETE_RULES();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                p_LOCK_CURRENT_ROOM();
            } else {
                p_CLEAR_ROOM();
            }
            if (eq(WS_ERROR_FIELD, SPACE) && eq(WS_RECORD_STATE, "F")) {
                respond(delete("BIROM"), WS_RESP, WS_RESP2);
                move("APPLY-ROOM-DELETE", ER_PARAGRAPH);
                move("DELETE BIROM", ER_COMMAND);
                move("BIROM", ER_FILE);
                move(WS_ROOM_NO, ER_RIDFLD);
                p_CHECK_UPDATE_RESP();
                move("D", WS_AUDIT_ACTION);
                p_FINISH_UPDATE();
                p_CLEAR_ROOM();
                move("BI717I", ED_MSG_ID);
                p_FORMAT_ROOM_MESSAGE();
            }
        }
    }

    void p_CHECK_CURRENT_ROOM() {
        move(CA_CNT_VALUE.at(WS_SLOT), WS_SEEN_COUNT);
        p_READ_ROOM();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_ROOM_GONE();
        } else if (!eq(WS_READ_COUNT, WS_SEEN_COUNT)) {
            p_SHOW_CHANGED_ROOM();
            move("G", WS_RECORD_STATE);
        }
    }

    void p_LOCK_CURRENT_ROOM() {
        p_LOCK_ROOM();
        if (eq(WS_RECORD_STATE, "G")) {
            p_ROLL_BACK();
            p_SHOW_ROOM_GONE();
        } else if (!eq(ROM_CHANGE_COUNT, WS_SEEN_COUNT)) {
            p_ROLL_BACK();
            p_SHOW_CHANGED_ROOM();
            move("G", WS_RECORD_STATE);
        }
    }

    void p_SHOW_ROOM_GONE() {
        p_CLEAR_ROOM();
        move("K", WS_ERROR_FIELD);
        move("BI010E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
    }

    void p_SHOW_CHANGED_ROOM() {
        p_SHOW_ROOM();
        move("BI005E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
    }

    void p_APPLY_TYPE() {
        move("RTY", WS_AUDIT_FILE);
        move(RT_CODE, WS_AUDIT_KEY);
        if (eq(CA_ACTION, "A")) {
            p_APPLY_TYPE_ADD();
        } else if (eq(CA_ACTION, "C")) {
            p_APPLY_TYPE_CHANGE();
        } else {
            p_APPLY_TYPE_DELETE();
        }
    }

    void p_APPLY_TYPE_ADD() {
        p_PARSE_SHOWN_TYPE();
        move(SPACE, BIRTY_REC);
        move(RT_CODE, RTY_CODE);
        p_MOVE_TYPE_FIELDS();
        move(ZERO, RTY_CHANGE_COUNT);
        respond(write("BIRTY", RTY_CODE, BIRTY_REC), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("A", WS_AUDIT_ACTION);
            p_FINISH_UPDATE();
            move("BI718I", ED_MSG_ID);
            p_FORMAT_TYPE_MESSAGE();
        } else if (eq(WS_RESP, DUPREC)) {
            p_ROLL_BACK();
            move("K", WS_ERROR_FIELD);
            move("BI711E", ED_MSG_ID);
            p_FORMAT_TYPE_MESSAGE();
        } else {
            move("APPLY-TYPE-ADD", ER_PARAGRAPH);
            move("WRITE BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(RTY_CODE, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
        }
    }

    void p_APPLY_TYPE_CHANGE() {
        p_LOCK_CURRENT_TYPE();
        if (eq(WS_TYPE_STATE, "F")) {
            p_PARSE_SHOWN_TYPE();
            move(ZERO, WS_LARGER);
            if ((cmp(WS_NEW_MAXOCC, RTY_MAXOCC) < 0)) {
                p_COUNT_ALL_TYPE_RESERVATIONS();
            }
            if ((cmp(WS_LARGER, ZERO) > 0)) {
                p_ROLL_BACK();
                move("M", WS_ERROR_FIELD);
                move("BI723E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                p_MOVE_TYPE_FIELDS();
                move(RTY_CHANGE_COUNT, WS_OLD_COUNT);
                p_NEXT_COUNT();
                move(WS_NEW_COUNT, RTY_CHANGE_COUNT);
                respond(rewrite("BIRTY", BIRTY_REC), WS_RESP, WS_RESP2);
                move("APPLY-TYPE-CHANGE", ER_PARAGRAPH);
                move("REWRITE BIRTY", ER_COMMAND);
                move("BIRTY", ER_FILE);
                move(RTY_CODE, ER_RIDFLD);
                p_CHECK_UPDATE_RESP();
                move("C", WS_AUDIT_ACTION);
                p_FINISH_UPDATE();
                move("BI719I", ED_MSG_ID);
                p_FORMAT_TYPE_MESSAGE();
            }
        }
    }

    void p_APPLY_TYPE_DELETE() {
        p_LOCK_CURRENT_TYPE();
        if (eq(WS_TYPE_STATE, "F")) {
            move(RT_CODE, WS_CHECK_TYPE);
            p_COUNT_TYPE_ROOMS();
            p_COUNT_ALL_TYPE_RESERVATIONS();
            if ((cmp(WS_ROOMS, ZERO) > 0) || (cmp(WS_RESERVED, ZERO) > 0)) {
                p_ROLL_BACK();
                p_CLEAR_TYPE();
                move("K", WS_ERROR_FIELD);
                move("BI714E", ED_MSG_ID);
                p_FORMAT_TYPE_MESSAGE();
            } else {
                respond(delete("BIRTY"), WS_RESP, WS_RESP2);
                move("APPLY-TYPE-DELETE", ER_PARAGRAPH);
                move("DELETE BIRTY", ER_COMMAND);
                move("BIRTY", ER_FILE);
                move(RT_CODE, ER_RIDFLD);
                p_CHECK_UPDATE_RESP();
                move("D", WS_AUDIT_ACTION);
                p_FINISH_UPDATE();
                p_CLEAR_TYPE();
                move("BI720I", ED_MSG_ID);
                p_FORMAT_TYPE_MESSAGE();
            }
        }
    }

    void p_LOCK_CURRENT_TYPE() {
        move(CA_CNT_VALUE.at(WS_SLOT), WS_SEEN_COUNT);
        move(RT_CODE, RTY_CODE);
        p_LOCK_TYPE();
        if (eq(WS_TYPE_STATE, "G")) {
            p_ROLL_BACK();
            p_CLEAR_TYPE();
            move("K", WS_ERROR_FIELD);
            move("BI010E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!eq(RTY_CHANGE_COUNT, WS_SEEN_COUNT)) {
            p_ROLL_BACK();
            p_SHOW_TYPE();
            move("BI005E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_TYPE_STATE);
        }
    }

    void p_PARSE_SHOWN_TYPE() {
        move(RT_DESC, WS_NEW_DESC);
        move(RT_BEDS, WS_NEW_BEDS);
        move(RT_MAXOCC, WS_NEW_MAXOCC);
        move(RT_RATE, ED_AMOUNT_TEXT);
        move(SPACE, ED_SIGN);
        move("A", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_AMOUNT, WS_NEW_RATE);
    }

    void p_MOVE_TYPE_FIELDS() {
        move(WS_NEW_DESC, RTY_DESC);
        move(WS_NEW_BEDS, RTY_BEDS);
        move(WS_NEW_MAXOCC, RTY_MAXOCC);
        move(WS_NEW_RATE, RTY_RATE);
    }

    void p_FINISH_UPDATE() {
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        initialize(CA_COUNTERS);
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
        if (eq(WS_AUDIT_FILE, "ROM")) {
            move("ROM", AU_FILE);
        } else {
            move("RTY", AU_FILE);
        }
        move(WS_AUDIT_KEY, AU_KEY);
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

    void p_READ_ROOM() {
        move(WS_ROOM_NO, ROM_NUMBER);
        respond(read("BIROM", ROM_NUMBER, BIROM_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
            p_KEEP_OLD_ROOM();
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
            p_KEEP_OLD_ROOM();
        }
    }

    void p_KEEP_OLD_ROOM() {
        move(ROM_TYPE, WS_OLD_TYPE);
        move(ROM_STATUS, WS_OLD_STATUS);
        move(ROM_HKEEP, WS_OLD_HKEEP);
        move(ROM_OCCUPIED_BY, WS_OLD_OCCUPIED);
        move(ROM_CHANGE_COUNT, WS_READ_COUNT);
    }

    void p_READ_TYPE() {
        respond(read("BIRTY", RTY_CODE, BIRTY_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_TYPE_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_TYPE_STATE);
        } else {
            move("READ-TYPE", ER_PARAGRAPH);
            move("READ BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(RTY_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_LOCK_TYPE() {
        respond(read("BIRTY", RTY_CODE, BIRTY_REC, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NOTFND)) {
            move("G", WS_TYPE_STATE);
        } else {
            move("LOCK-TYPE", ER_PARAGRAPH);
            move("READ BIRTY UPDATE", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(RTY_CODE, ER_RIDFLD);
            p_CHECK_UPDATE_RESP();
            move("F", WS_TYPE_STATE);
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
