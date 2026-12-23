package inn;

// Folio display, posting, payment and check-out.
final class BIVO05 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_PAGE_SIZE = field(24, 2, "D2", 0);
    final Field WS_PRICER = field(26, 8, "X", 0);
    final Field WS_TS_QUEUE = field(34, 8, "X", 0);
    final Field WS_TS_PREFIX = field(34, 4, "X", 0);
    final Field WS_TS_TERMID = field(38, 4, "X", 0);
    final Field WS_TS_LENGTH = field(42, 2, "B4s", 0);
    final Field WS_TS_ITEM = field(44, 2, "B4s", 0);
    final Field WS_TS_RECORD = field(46, 13, "X", 0);
    final Field TS_OWNER = field(46, 3, "X", 0);
    final Field TS_RES_NO = field(49, 7, "D7", 0);
    final Field TS_FIRST_SEQ = field(56, 3, "D3", 0);
    final Field WS_FOLIO_INPUT = field(59, 811, "X", 0);
    final Field FO_FIELDS = field(59, 62, "X", 0);
    final Field FO_RESNO = field(59, 7, "X", 0);
    final Field FO_PCODE = field(66, 4, "X", 0);
    final Field FO_PAMOUNT = field(70, 10, "X", 0);
    final Field FO_PTEXT = field(80, 28, "X", 0);
    final Field FO_PAYMETH = field(108, 2, "X", 0);
    final Field FO_PAYAMT = field(110, 11, "X", 0);
    final Field FO_SHOWN = field(121, 686, "X", 0);
    final Field FO_ROOM = field(121, 3, "X", 0);
    final Field FO_GNAME = field(124, 46, "X", 0);
    final Field FO_ARRIVAL = field(170, 10, "X", 0);
    final Field FO_DEPART = field(180, 10, "X", 0);
    final Field FO_STATUS = field(190, 11, "X", 0);
    final Field FO_POSTED = field(201, 2, "X", 0);
    final Field FO_LINE = field(203, 69, "X", 69);
    final Field FL_SEQ = field(203, 3, "X", 69);
    final Field FL_DATE = field(206, 10, "X", 69);
    final Field FL_CODE = field(216, 4, "X", 69);
    final Field FL_DESC = field(220, 30, "X", 69);
    final Field FL_AMOUNT = field(250, 11, "X", 69);
    final Field FL_TAX = field(261, 11, "X", 69);
    final Field FO_CHARGES = field(755, 13, "X", 0);
    final Field FO_TAXTOT = field(768, 13, "X", 0);
    final Field FO_PAYMENTS = field(781, 13, "X", 0);
    final Field FO_BALANCE = field(794, 13, "X", 0);
    final Field FO_SHOWN_RESNO = field(807, 7, "D7", 0);
    final Field FO_LINES_SHOWN = field(814, 2, "D2", 0);
    final Field FO_LAST_SEQ = field(816, 3, "D3", 0);
    final Field FO_MORE = field(819, 1, "X", 0);
    final Field FO_PENDING = field(820, 1, "X", 0);
    final Field FO_P_CODE = field(821, 4, "X", 0);
    final Field FO_P_DESC = field(825, 30, "X", 0);
    final Field FO_P_AMOUNT = field(855, 5, "P9sv2", 0);
    final Field FO_P_TAXRATE = field(860, 3, "P4sv2", 0);
    final Field FO_C_NIGHTS = field(863, 2, "D2", 0);
    final Field FO_C_DUE = field(865, 5, "P9sv2", 0);
    final Field WS_SLOTS = field(870, 2, "X", 0);
    final Field WS_SLOT_RSV = field(870, 1, "D1", 0);
    final Field WS_SLOT_ROM = field(871, 1, "D1", 0);
    final Field WS_STATUS_TABLE = field(872, 60, "X", 0);
    final Field WS_STATUS_NAMES = field(872, 60, "X", 0);
    final Field WS_STATUS_ENTRY = field(872, 12, "X", 12);
    final Field WS_STATUS_CODE = field(872, 1, "X", 12);
    final Field WS_STATUS_NAME = field(873, 11, "X", 12);
    final Field WS_VALUES = field(932, 111, "X", 0);
    final Field WS_BUSINESS_DATE = field(932, 8, "D8", 0);
    final Field WS_RES_NO = field(940, 7, "D7", 0);
    final Field WS_ROOM_NO = field(947, 3, "D3", 0);
    final Field WS_FIRST_SEQ = field(950, 3, "D3", 0);
    final Field WS_ROW = field(953, 2, "D2", 0);
    final Field WS_NEXT_SEQ = field(955, 3, "D3", 0);
    final Field WS_SEQ_EDIT = field(958, 3, "D3", 0);
    final Field WS_ROOM_EDIT = field(961, 3, "D3", 0);
    final Field WS_COUNT_EDIT = field(964, 2, "Z9", 0);
    final Field WS_SEEN_RSV_COUNT = field(966, 7, "D7", 0);
    final Field WS_SEEN_ROM_COUNT = field(973, 7, "D7", 0);
    final Field WS_OLD_COUNT = field(980, 4, "P7", 0);
    final Field WS_NEW_COUNT = field(984, 4, "P7", 0);
    final Field WS_BUS_DAY = field(988, 7, "D7", 0);
    final Field WS_ARRIVAL_DAY = field(995, 7, "D7", 0);
    final Field WS_DEPART_DAY = field(1002, 7, "D7", 0);
    final Field WS_START_DAY = field(1009, 7, "D7", 0);
    final Field WS_END_DAY = field(1016, 7, "D7", 0);
    final Field WS_NIGHT_DAY = field(1023, 7, "D7", 0);
    final Field WS_NIGHT_DATE = field(1030, 8, "D8", 0);
    final Field WS_NIGHTS_ADDED = field(1038, 2, "D2", 0);
    final Field WS_ROOM_NIGHTS = field(1040, 3, "D3", 0);
    final Field WS_AMOUNTS = field(1043, 48, "X", 0);
    final Field WS_CHARGES = field(1043, 6, "P11sv2", 0);
    final Field WS_TAXES = field(1049, 6, "P11sv2", 0);
    final Field WS_PAYMENTS = field(1055, 6, "P11sv2", 0);
    final Field WS_BALANCE = field(1061, 6, "P11sv2", 0);
    final Field WS_NIGHTS_NET = field(1067, 5, "P9sv2", 0);
    final Field WS_NIGHTS_TAX = field(1072, 5, "P9sv2", 0);
    final Field WS_DUE = field(1077, 6, "P11sv2", 0);
    final Field WS_PAYMENT = field(1083, 5, "P9sv2", 0);
    final Field WS_ROOM_TAXRATE = field(1088, 3, "P4sv2", 0);
    final Field WS_EDITS = field(1091, 24, "X", 0);
    final Field WS_LINE_EDIT = field(1091, 11, "----,--9.99", 0);
    final Field WS_TOTAL_EDIT = field(1102, 13, "--,---,--9.99", 0);
    final Field WS_DATE_FORMAT = field(1115, 18, "X", 0);
    final Field WS_DATE_NUMBER = field(1115, 8, "D8", 0);
    final Field WS_DATE_PARTS = field(1115, 8, "X", 0);
    final Field WS_DATE_YEAR = field(1115, 4, "X", 0);
    final Field WS_DATE_MONTH = field(1119, 2, "X", 0);
    final Field WS_DATE_DAY = field(1121, 2, "X", 0);
    final Field WS_DATE_SHOWN = field(1123, 10, "X", 0);
    final Field WS_NUMBER_CHECK = field(1133, 19, "X", 0);
    final Field WS_NUM_TEXT = field(1133, 7, "X", 0);
    final Field WS_NUM_DIGITS = field(1140, 2, "D2", 0);
    final Field WS_NUM_SPACES = field(1142, 2, "D2", 0);
    final Field WS_NUM_VALUE = field(1144, 7, "D7", 0);
    final Field WS_NUM_FLAG = field(1151, 1, "X", 0);
    final Field WS_FLAGS = field(1152, 5, "X", 0);
    final Field WS_SEND_MODE = field(1152, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(1153, 1, "X", 0);
    final Field WS_RECORD_STATE = field(1154, 1, "X", 0);
    final Field WS_QUEUE_STATE = field(1155, 1, "X", 0);
    final Field WS_NIGHT_MODE = field(1156, 1, "X", 0);
    final Field WS_DATE_TEXT = field(1157, 10, "X", 0);
    final Field WS_MESSAGE = field(1167, 79, "X", 0);
    final Field WS_BROWSE = field(1246, 12, "X", 0);
    final Field WS_FOL_KEY = field(1246, 10, "X", 0);
    final Field WS_FOL_RESNO = field(1246, 7, "D7", 0);
    final Field WS_FOL_SEQ = field(1253, 3, "D3", 0);
    final Field WS_BROWSE_OPEN = field(1256, 1, "X", 0);
    final Field WS_BROWSE_END = field(1257, 1, "X", 0);
    final Field BICTL_REC = field(1258, 40, "X", 0);
    final Field CTL_KEY = field(1258, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(1259, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(1267, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(1274, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(1280, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(1281, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(1282, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(1289, 4, "P7", 0);
    final Field BIRSV_REC = field(1298, 96, "X", 0);
    final Field RSV_NUMBER = field(1298, 7, "D7", 0);
    final Field RSV_P3_KEY = field(1305, 11, "X", 0);
    final Field RSV_TYPE = field(1305, 3, "X", 0);
    final Field RSV_ARRIVAL = field(1308, 8, "D8", 0);
    final Field RSV_P1_KEY = field(1316, 21, "X", 0);
    final Field RSV_GUEST = field(1316, 6, "D6", 0);
    final Field RSV_P2_KEY = field(1322, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(1322, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(1330, 7, "D7", 0);
    final Field RSV_DEPART = field(1337, 8, "D8", 0);
    final Field RSV_GUESTS = field(1345, 1, "D1", 0);
    final Field RSV_STATUS = field(1346, 1, "X", 0);
    final Field RSV_ROOM = field(1347, 3, "D3", 0);
    final Field RSV_RATE = field(1350, 4, "P7sv2", 0);
    final Field RSV_DISC = field(1354, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(1356, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(1361, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(1369, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(1377, 3, "D3", 0);
    final Field RSV_INVOICED = field(1380, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(1381, 4, "P7", 0);
    final Field BIGST_REC = field(1394, 208, "X", 0);
    final Field GST_NUMBER = field(1394, 6, "D6", 0);
    final Field GST_LAST = field(1400, 25, "X", 0);
    final Field GST_FIRST = field(1425, 20, "X", 0);
    final Field GST_ADDR1 = field(1445, 30, "X", 0);
    final Field GST_ADDR2 = field(1475, 30, "X", 0);
    final Field GST_CITY = field(1505, 20, "X", 0);
    final Field GST_POSTAL = field(1525, 10, "X", 0);
    final Field GST_COUNTRY = field(1535, 2, "X", 0);
    final Field GST_PHONE = field(1537, 16, "X", 0);
    final Field GST_EMAIL = field(1553, 40, "X", 0);
    final Field GST_LOYALTY = field(1593, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(1594, 4, "P7", 0);
    final Field BIROM_REC = field(1602, 24, "X", 0);
    final Field ROM_NUMBER = field(1602, 3, "D3", 0);
    final Field ROM_P1_KEY = field(1605, 6, "X", 0);
    final Field ROM_TYPE = field(1605, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(1608, 3, "D3", 0);
    final Field ROM_FLOOR = field(1611, 1, "D1", 0);
    final Field ROM_STATUS = field(1612, 1, "X", 0);
    final Field ROM_HKEEP = field(1613, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(1614, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(1621, 4, "P7", 0);
    final Field BIFOL_REC = field(1626, 80, "X", 0);
    final Field FOL_KEY = field(1626, 10, "X", 0);
    final Field FOL_RESNO = field(1626, 7, "D7", 0);
    final Field FOL_SEQ = field(1633, 3, "D3", 0);
    final Field FOL_DATE = field(1636, 8, "D8", 0);
    final Field FOL_CODE = field(1644, 4, "X", 0);
    final Field FOL_DESC = field(1648, 30, "X", 0);
    final Field FOL_AMOUNT = field(1678, 5, "P9sv2", 0);
    final Field FOL_TAX = field(1683, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(1688, 4, "P7", 0);
    final Field BICHG_REC = field(1706, 48, "X", 0);
    final Field CHG_CODE = field(1706, 4, "X", 0);
    final Field CHG_DESC = field(1710, 30, "X", 0);
    final Field CHG_KIND = field(1740, 1, "X", 0);
    final Field CHG_TAXRATE = field(1741, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(1744, 4, "P7", 0);
    final Field BIVCCOMM = field(1754, 1485, "X", 0);
    final Field CA_HEADER = field(1754, 38, "X", 0);
    final Field CA_EYECATCHER = field(1754, 4, "X", 0);
    final Field CA_PROGRAM = field(1758, 8, "X", 0);
    final Field CA_FUNCTION = field(1766, 3, "X", 0);
    final Field CA_SCREEN = field(1769, 5, "X", 0);
    final Field CA_STATE = field(1774, 1, "X", 0);
    final Field CA_ACTION = field(1775, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(1776, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1784, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1785, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1786, 6, "X", 0);
    final Field CA_KEYS = field(1792, 27, "X", 0);
    final Field CA_RES_NO = field(1792, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1799, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1805, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1808, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1811, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1815, 3, "D3", 0);
    final Field CA_FLOOR = field(1818, 1, "D1", 0);
    final Field CA_COUNTERS = field(1819, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1819, 1, "D1", 0);
    final Field CA_COUNTER = field(1820, 22, "X", 22);
    final Field CA_CNT_FILE = field(1820, 8, "X", 22);
    final Field CA_CNT_KEY = field(1828, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1838, 4, "P7", 22);
    final Field CA_LINK = field(1908, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1908, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1911, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1914, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1994, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1997, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(2005, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(2013, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(2014, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(2015, 6, "X", 0);
    final Field CA_PAGING = field(2021, 18, "X", 0);
    final Field CA_PAGE_NO = field(2021, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(2024, 1, "X", 0);
    final Field CA_PAGE_PATH = field(2025, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(2033, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(2033, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(2035, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(2037, 2, "P3", 0);
    final Field CA_INPUT = field(2039, 1200, "X", 0);
    final Field BIVCAUD = field(3239, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(3239, 8, "D8", 0);
    final Field AU_TRANSID = field(3247, 4, "X", 0);
    final Field AU_FUNCTION = field(3251, 3, "X", 0);
    final Field AU_ACTION = field(3254, 1, "X", 0);
    final Field AU_FILE = field(3255, 3, "X", 0);
    final Field AU_KEY = field(3258, 10, "X", 0);
    final Field AU_TERMID = field(3268, 4, "X", 0);
    final Field BIVCATTR = field(3319, 34, "X", 0);
    final Field AT_INPUT = field(3319, 10, "X", 0);
    final Field AT_UNPROT = field(3319, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(3320, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(3321, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(3322, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(3323, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(3324, 1, "X", 0);
    final Field AT_NUM = field(3325, 1, "X", 0);
    final Field AT_NUM_FSET = field(3326, 1, "X", 0);
    final Field AT_NUM_BRT = field(3327, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(3328, 1, "X", 0);
    final Field AT_OUTPUT = field(3329, 10, "X", 0);
    final Field AT_PROT = field(3329, 1, "X", 0);
    final Field AT_PROT_FSET = field(3330, 1, "X", 0);
    final Field AT_PROT_BRT = field(3331, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(3332, 1, "X", 0);
    final Field AT_PROT_DRK = field(3333, 1, "X", 0);
    final Field AT_ASKIP = field(3334, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(3335, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(3336, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(3337, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(3338, 1, "X", 0);
    final Field AT_COLORS = field(3339, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(3339, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(3340, 1, "X", 0);
    final Field AT_COLOR_RED = field(3341, 1, "X", 0);
    final Field AT_COLOR_PINK = field(3342, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(3343, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(3344, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(3345, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(3346, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(3347, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(3347, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(3348, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(3349, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(3350, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(3351, 2, "B4s", 0);
    final Field BIVCEDIT = field(3353, 225, "X", 0);
    final Field ED_INPUT = field(3353, 88, "X", 0);
    final Field ED_FUNCTION = field(3353, 1, "X", 0);
    final Field ED_SIGN = field(3354, 1, "X", 0);
    final Field ED_MSG_ID = field(3355, 6, "X", 0);
    final Field ED_VALUES = field(3361, 80, "X", 0);
    final Field ED_VALUE = field(3361, 20, "X", 20);
    final Field ED_FIELDS = field(3441, 35, "X", 0);
    final Field ED_DATE_TEXT = field(3441, 10, "X", 0);
    final Field ED_DATE = field(3451, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(3459, 12, "X", 0);
    final Field ED_AMOUNT = field(3471, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(3476, 102, "X", 0);
    final Field ED_MSG_LINE = field(3476, 100, "X", 0);
    final Field ED_RC = field(3576, 2, "D2", 0);
    final Field BIVCPRIC = field(3578, 50, "X", 0);
    final Field PR_INPUT = field(3578, 26, "X", 0);
    final Field PR_FUNCTION = field(3578, 1, "X", 0);
    final Field PR_RATE = field(3579, 4, "P7sv2", 0);
    final Field PR_DISC = field(3583, 2, "D2", 0);
    final Field PR_TAXRATE = field(3585, 3, "P4sv2", 0);
    final Field PR_FROM = field(3588, 8, "D8", 0);
    final Field PR_TO = field(3596, 8, "D8", 0);
    final Field PR_OUTPUT = field(3604, 24, "X", 0);
    final Field PR_NIGHTS = field(3604, 2, "D2", 0);
    final Field PR_AMOUNTS = field(3606, 20, "X", 0);
    final Field PR_NET = field(3606, 5, "P9sv2", 0);
    final Field PR_TAX = field(3611, 5, "P9sv2", 0);
    final Field PR_TOTAL = field(3616, 5, "P9sv2", 0);
    final Field PR_FIRST_NET = field(3621, 5, "P9sv2", 0);
    final Field PR_RC = field(3626, 2, "D2", 0);
    final Field BIVCERR = field(3628, 193, "X", 0);
    final Field ER_EYECATCHER = field(3628, 4, "X", 0);
    final Field ER_KIND = field(3632, 1, "X", 0);
    final Field ER_PROGRAM = field(3633, 8, "X", 0);
    final Field ER_PARAGRAPH = field(3641, 30, "X", 0);
    final Field ER_COMMAND = field(3671, 30, "X", 0);
    final Field ER_RESP = field(3701, 8, "D8s", 0);
    final Field ER_RESP2 = field(3709, 8, "D8s", 0);
    final Field ER_FILE = field(3717, 8, "X", 0);
    final Field ER_RIDFLD = field(3725, 10, "X", 0);
    final Field ER_ABCODE = field(3735, 4, "X", 0);
    final Field ER_TRANSID = field(3739, 4, "X", 0);
    final Field ER_TERMID = field(3743, 4, "X", 0);
    final Field ER_FUNCTION = field(3747, 3, "X", 0);
    final Field ER_ROLLBACK = field(3750, 1, "X", 0);
    final Field ER_DETAIL = field(3751, 70, "X", 0);
    final Field BI05AI = field(3821, 1179, "X", 0);
    final Field BI05AO = field(3821, 1179, "X", 0);
    final Field HDDATEO = field(3838, 10, "X", 0);
    final Field RESNOL = field(3848, 2, "B4s", 0);
    final Field RESNOA = field(3850, 1, "X", 0);
    final Field RESNOI = field(3853, 7, "X", 0);
    final Field RESNOO = field(3853, 7, "X", 0);
    final Field ROOMO = field(3865, 3, "X", 0);
    final Field GNAMEO = field(3873, 46, "X", 0);
    final Field ARRIVALO = field(3924, 10, "X", 0);
    final Field DEPARTO = field(3939, 10, "X", 0);
    final Field RSTATUSO = field(3954, 11, "X", 0);
    final Field POSTEDO = field(3970, 2, "X", 0);
    final Field CHARGESO = field(4769, 13, "X", 0);
    final Field TAXTOTO = field(4787, 13, "X", 0);
    final Field PAYMNTSO = field(4805, 13, "X", 0);
    final Field BALANCEO = field(4823, 13, "X", 0);
    final Field PCODEL = field(4836, 2, "B4s", 0);
    final Field PCODEA = field(4838, 1, "X", 0);
    final Field PCODEI = field(4841, 4, "X", 0);
    final Field PCODEO = field(4841, 4, "X", 0);
    final Field PAMOUNTL = field(4845, 2, "B4s", 0);
    final Field PAMOUNTA = field(4847, 1, "X", 0);
    final Field PAMOUNTI = field(4850, 10, "X", 0);
    final Field PAMOUNTO = field(4850, 10, "X", 0);
    final Field PTEXTA = field(4862, 1, "X", 0);
    final Field PTEXTI = field(4865, 28, "X", 0);
    final Field PTEXTO = field(4865, 28, "X", 0);
    final Field PAYMETHL = field(4893, 2, "B4s", 0);
    final Field PAYMETHA = field(4895, 1, "X", 0);
    final Field PAYMETHI = field(4898, 2, "X", 0);
    final Field PAYMETHO = field(4898, 2, "X", 0);
    final Field PAYAMTL = field(4900, 2, "B4s", 0);
    final Field PAYAMTA = field(4902, 1, "X", 0);
    final Field PAYAMTI = field(4905, 11, "X", 0);
    final Field PAYAMTO = field(4905, 11, "X", 0);
    final Field MSGLINEO = field(4921, 79, "X", 0);
    final Field BI05AR = field(3821, 1179, "X", 0);
    final Field MR_LINE = field(3972, 99, "X", 99);
    final Field MR_SEQ_L = field(3972, 2, "B4s", 99);
    final Field MR_SEQ_A = field(3974, 1, "X", 99);
    final Field MR_SEQ = field(3977, 3, "X", 99);
    final Field MR_DAT_L = field(3980, 2, "B4s", 99);
    final Field MR_DAT_A = field(3982, 1, "X", 99);
    final Field MR_DAT = field(3985, 10, "X", 99);
    final Field MR_COD_L = field(3995, 2, "B4s", 99);
    final Field MR_COD_A = field(3997, 1, "X", 99);
    final Field MR_COD = field(4000, 4, "X", 99);
    final Field MR_DSC_L = field(4004, 2, "B4s", 99);
    final Field MR_DSC_A = field(4006, 1, "X", 99);
    final Field MR_DSC = field(4009, 30, "X", 99);
    final Field MR_AMT_L = field(4039, 2, "B4s", 99);
    final Field MR_AMT_A = field(4041, 1, "X", 99);
    final Field MR_AMT = field(4044, 11, "X", 99);
    final Field MR_TAX_L = field(4055, 2, "B4s", 99);
    final Field MR_TAX_A = field(4057, 1, "X", 99);
    final Field MR_TAX = field(4060, 11, "X", 99);
    final Field DFHCOMMAREA = field(5000, 4096, "X", 0);
    final Field EIBCALEN = field(9096, 5, "D5", 0);
    final Field EIBTRMID = field(9101, 4, "X", 0);
    final Field EIBTRNID = field(9105, 4, "X", 0);
    final Field EIBAID = field(9109, 5, "X", 0);
    final Field WS_ST_IX = field(9114, 6, "D6", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO05() {
        super(9120);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_PAGE_SIZE, 1);
        zeros(WS_TS_LENGTH, 1);
        zeros(WS_TS_ITEM, 1);
        zeros(TS_RES_NO, 1);
        zeros(TS_FIRST_SEQ, 1);
        zeros(FO_SHOWN_RESNO, 1);
        zeros(FO_LINES_SHOWN, 1);
        zeros(FO_LAST_SEQ, 1);
        zeros(FO_P_AMOUNT, 1);
        zeros(FO_P_TAXRATE, 1);
        zeros(FO_C_NIGHTS, 1);
        zeros(FO_C_DUE, 1);
        zeros(WS_SLOT_RSV, 1);
        zeros(WS_SLOT_ROM, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_RES_NO, 1);
        zeros(WS_ROOM_NO, 1);
        zeros(WS_FIRST_SEQ, 1);
        zeros(WS_ROW, 1);
        zeros(WS_NEXT_SEQ, 1);
        zeros(WS_SEQ_EDIT, 1);
        zeros(WS_ROOM_EDIT, 1);
        zeros(WS_COUNT_EDIT, 1);
        zeros(WS_SEEN_RSV_COUNT, 1);
        zeros(WS_SEEN_ROM_COUNT, 1);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_BUS_DAY, 1);
        zeros(WS_ARRIVAL_DAY, 1);
        zeros(WS_DEPART_DAY, 1);
        zeros(WS_START_DAY, 1);
        zeros(WS_END_DAY, 1);
        zeros(WS_NIGHT_DAY, 1);
        zeros(WS_NIGHT_DATE, 1);
        zeros(WS_NIGHTS_ADDED, 1);
        zeros(WS_ROOM_NIGHTS, 1);
        zeros(WS_CHARGES, 1);
        zeros(WS_TAXES, 1);
        zeros(WS_PAYMENTS, 1);
        zeros(WS_BALANCE, 1);
        zeros(WS_NIGHTS_NET, 1);
        zeros(WS_NIGHTS_TAX, 1);
        zeros(WS_DUE, 1);
        zeros(WS_PAYMENT, 1);
        zeros(WS_ROOM_TAXRATE, 1);
        zeros(WS_LINE_EDIT, 1);
        zeros(WS_TOTAL_EDIT, 1);
        zeros(WS_DATE_NUMBER, 1);
        zeros(WS_NUM_DIGITS, 1);
        zeros(WS_NUM_SPACES, 1);
        zeros(WS_NUM_VALUE, 1);
        zeros(WS_FOL_RESNO, 1);
        zeros(WS_FOL_SEQ, 1);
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
        zeros(ROM_NUMBER, 1);
        zeros(ROM_P1_NUMBER, 1);
        zeros(ROM_FLOOR, 1);
        zeros(ROM_OCCUPIED_BY, 1);
        zeros(ROM_CHANGE_COUNT, 1);
        zeros(FOL_RESNO, 1);
        zeros(FOL_SEQ, 1);
        zeros(FOL_DATE, 1);
        zeros(FOL_AMOUNT, 1);
        zeros(FOL_TAX, 1);
        zeros(FOL_CHANGE_COUNT, 1);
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
        move("BIVO05", WS_PROGRAM);
        move("F05", WS_FUNCTION);
        move("BI05A", WS_SCREEN_ID);
        move(8, WS_PAGE_SIZE);
        move("BIVR01", WS_PRICER);
        move("BIVQ", WS_TS_PREFIX);
        move(1, WS_SLOT_RSV);
        move(2, WS_SLOT_ROM);
        move("BBooked", field(872, 12, "X", 0));
        move("IChecked in", field(884, 12, "X", 0));
        move("OChecked out", field(896, 12, "X", 0));
        move("CCanceled", field(908, 12, "X", 0));
        move("NNo-show", field(920, 12, "X", 0));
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
        p_FOLIO_MAIN();
    }

    void p_FOLIO_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        move(EIBTRMID, WS_TS_TERMID);
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_FOLIO();
        } else {
            move(CA_INPUT.part(1, WS_FOLIO_INPUT.len), WS_FOLIO_INPUT);
            p_SET_CONTEXT();
            if (eq(CA_STATE, "C")) {
                if (eq(EIBAID, "F3")) {
                    p_RETURN_TO_MENU();
                } else if (eq(EIBAID, "F10")) {
                    if (eq(FO_PENDING, "P")) {
                        p_CONFIRM_POSTING();
                    } else {
                        p_CONFIRM_CHECK_OUT();
                    }
                } else if (eq(EIBAID, "F12")) {
                    p_LEAVE_CONFIRM();
                } else {
                    p_REJECT_KEY();
                }
            } else {
                if (eq(EIBAID, "ENTER")) {
                    p_DISPLAY_FOLIO();
                } else if (eq(EIBAID, "F3")) {
                    p_RETURN_TO_MENU();
                } else if (eq(EIBAID, "F6")) {
                    p_CHECK_POSTING();
                } else if (eq(EIBAID, "F7")) {
                    p_PAGE_BACK();
                } else if (eq(EIBAID, "F8")) {
                    p_PAGE_FORWARD();
                } else if (eq(EIBAID, "F10")) {
                    p_START_CHECK_OUT();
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
        finish("BV05", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV05", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_FOLIO() {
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
        p_DELETE_QUEUE();
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
        move(ZERO, CA_PAGE_NO);
        move("E", CA_STATE);
        transfer("BIVO00", BIVCCOMM);
        move("RETURN-TO-MENU", ER_PARAGRAPH);
        move("XCTL BIVO00", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_CLEAR_SCREEN() {
        p_DELETE_QUEUE();
        initialize(WS_FOLIO_INPUT);
        move(SPACE, FO_PENDING);
        move("N", FO_MORE);
        move("E", CA_STATE);
        move(ZERO, CA_RES_NO, CA_ROOM_NO, CA_PAGE_NO);
        initialize(CA_COUNTERS);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_LEAVE_CONFIRM() {
        p_END_CONFIRM();
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_END_CONFIRM() {
        move("E", CA_STATE);
        move(SPACE, FO_PENDING);
    }

    void p_REJECT_KEY() {
        move("BI002E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_RECEIVE_SCREEN() {
        respond(receive(Maps.BI05A, BI05AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(RESNOI, FO_RESNO);
            move(PCODEI, FO_PCODE);
            move(PAMOUNTI, FO_PAMOUNT);
            move(PTEXTI, FO_PTEXT);
            move(PAYMETHI, FO_PAYMETH);
            move(PAYAMTI, FO_PAYAMT);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, FO_FIELDS);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI05A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(FO_FIELDS, "_", SPACE, false);
        replace(FO_FIELDS, LOW, SPACE, false);
        move(upper(FO_FIELDS), FO_FIELDS);
    }

    void p_SEND_SCREEN() {
        move(LOW, BI05AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(FO_RESNO, RESNOO);
        move(FO_ROOM, ROOMO);
        move(FO_GNAME, GNAMEO);
        move(FO_ARRIVAL, ARRIVALO);
        move(FO_DEPART, DEPARTO);
        move(FO_STATUS, RSTATUSO);
        move(FO_POSTED, POSTEDO);
        move(1, WS_ROW);
        while (!((cmp(WS_ROW, WS_PAGE_SIZE) > 0))) {
            move(FL_SEQ.at(WS_ROW), MR_SEQ.at(WS_ROW));
            move(FL_DATE.at(WS_ROW), MR_DAT.at(WS_ROW));
            move(FL_CODE.at(WS_ROW), MR_COD.at(WS_ROW));
            move(FL_DESC.at(WS_ROW), MR_DSC.at(WS_ROW));
            move(FL_AMOUNT.at(WS_ROW), MR_AMT.at(WS_ROW));
            move(FL_TAX.at(WS_ROW), MR_TAX.at(WS_ROW));
            if ((cmp(WS_ROW, FO_LINES_SHOWN) > 0)) {
                move(AT_ASKIP_DRK, MR_SEQ_A.at(WS_ROW), MR_DAT_A.at(WS_ROW), MR_COD_A.at(WS_ROW), MR_DSC_A.at(WS_ROW), MR_AMT_A.at(WS_ROW), MR_TAX_A.at(WS_ROW));
            } else {
                move(AT_ASKIP, MR_SEQ_A.at(WS_ROW), MR_DAT_A.at(WS_ROW), MR_COD_A.at(WS_ROW), MR_DSC_A.at(WS_ROW), MR_AMT_A.at(WS_ROW), MR_TAX_A.at(WS_ROW));
            }
            move(plus(WS_ROW, 1), WS_ROW);
        }
        move(FO_CHARGES, CHARGESO);
        move(FO_TAXTOT, TAXTOTO);
        move(FO_PAYMENTS, PAYMNTSO);
        move(FO_BALANCE, BALANCEO);
        move(FO_PCODE, PCODEO);
        move(FO_PAMOUNT, PAMOUNTO);
        move(FO_PTEXT, PTEXTO);
        move(FO_PAYMETH, PAYMETHO);
        move(FO_PAYAMT, PAYAMTO);
        p_SET_ATTRIBUTES();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_FOLIO_INPUT, CA_INPUT.part(1, WS_FOLIO_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI05A, BI05AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI05A, BI05AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI05A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SET_ATTRIBUTES() {
        if (eq(CA_STATE, "C") && eq(FO_PENDING, "O")) {
            move(AT_ASKIP_FSET, RESNOA, PCODEA, PAMOUNTA, PTEXTA);
            move(AT_UNPROT_FSET, PAYMETHA, PAYAMTA);
        } else if (eq(CA_STATE, "C")) {
            move(AT_ASKIP_FSET, RESNOA, PCODEA, PAMOUNTA, PTEXTA, PAYMETHA, PAYAMTA);
        } else {
            move(AT_UNPROT_FSET, RESNOA, PCODEA, PAMOUNTA, PTEXTA, PAYMETHA, PAYAMTA);
        }
        if (eq(WS_ERROR_FIELD, "R")) {
            move(AT_UNPROT_BRT_FSET, RESNOA);
            move(AT_CURSOR_LENGTH, RESNOL);
        } else if (eq(WS_ERROR_FIELD, "C")) {
            move(AT_UNPROT_BRT_FSET, PCODEA);
            move(AT_CURSOR_LENGTH, PCODEL);
        } else if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, PAMOUNTA);
            move(AT_CURSOR_LENGTH, PAMOUNTL);
        } else if (eq(WS_ERROR_FIELD, "M")) {
            move(AT_UNPROT_BRT_FSET, PAYMETHA);
            move(AT_CURSOR_LENGTH, PAYMETHL);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            move(AT_UNPROT_BRT_FSET, PAYAMTA);
            move(AT_CURSOR_LENGTH, PAYAMTL);
        } else if (eq(CA_STATE, "C") && eq(FO_PENDING, "O")) {
            move(AT_CURSOR_LENGTH, PAYMETHL);
        } else {
            move(AT_CURSOR_LENGTH, RESNOL);
        }
    }

    void p_DISPLAY_FOLIO() {
        p_RECEIVE_SCREEN();
        move(ZERO, CA_PAGE_NO);
        p_LOAD_FOLIO();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(WS_BALANCE, ED_AMOUNT);
            p_EDIT_AMOUNT();
            move(SPACE, ED_VALUES);
            move(ED_AMOUNT_TEXT, ED_VALUE.at(1));
            move("BI510I", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_LOAD_FOLIO() {
        p_CHECK_RESERVATION_NUMBER();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_READ_RESERVATION();
            if (eq(WS_RECORD_STATE, "G")) {
                p_CLEAR_FOLIO();
                move("BI011E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("R", WS_ERROR_FIELD);
            } else {
                if (!eq(WS_RES_NO, FO_SHOWN_RESNO)) {
                    p_DELETE_QUEUE();
                    move(ZERO, CA_PAGE_NO);
                }
                p_MOVE_RESERVATION();
                p_READ_TOTALS();
                p_SHOW_SAME_PAGE();
            }
        }
    }

    void p_CHECK_RESERVATION_NUMBER() {
        move(FO_RESNO, WS_NUM_TEXT);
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
            move(WS_RES_NO, FO_RESNO);
        }
    }

    void p_MOVE_RESERVATION() {
        move(WS_RES_NO, FO_SHOWN_RESNO, CA_RES_NO);
        move(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV));
        move("BIRSV", CA_CNT_FILE.at(WS_SLOT_RSV));
        move(FO_RESNO, CA_CNT_KEY.at(WS_SLOT_RSV));
        move(1, CA_COUNTER_USED);
        if (eq(RSV_ROOM, ZERO)) {
            move(SPACE, FO_ROOM);
            move(ZERO, CA_ROOM_NO);
        } else {
            move(RSV_ROOM, WS_ROOM_EDIT, CA_ROOM_NO);
            move(WS_ROOM_EDIT, FO_ROOM);
        }
        move(SPACE, FO_GNAME);
        appendTo(FO_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        move(RSV_ARRIVAL, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, FO_ARRIVAL);
        move(RSV_DEPART, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, FO_DEPART);
        move(1, WS_ST_IX);
        while (cmp(WS_ST_IX, 5) <= 0) {
            if (eq(WS_STATUS_CODE.at(WS_ST_IX), RSV_STATUS)) {
                move(WS_STATUS_NAME.at(WS_ST_IX), FO_STATUS);
                break;
            }
            move(plus(WS_ST_IX, 1), WS_ST_IX);
        }
        if (cmp(WS_ST_IX, 5) > 0) {
            move(RSV_STATUS, FO_STATUS);
        }
    }

    void p_FORMAT_DATE() {
        move(SPACE, WS_DATE_SHOWN);
        if (!eq(WS_DATE_NUMBER, ZERO)) {
            appendTo(WS_DATE_SHOWN, null, WS_DATE_YEAR, "-", WS_DATE_MONTH, "-", WS_DATE_DAY);
        }
    }

    void p_CLEAR_FOLIO() {
        p_DELETE_QUEUE();
        initialize(FO_SHOWN);
        move("N", FO_MORE);
        move(ZERO, FO_SHOWN_RESNO, FO_LINES_SHOWN, FO_LAST_SEQ);
        move(ZERO, CA_RES_NO, CA_ROOM_NO, CA_PAGE_NO);
        initialize(CA_COUNTERS);
    }

    void p_READ_TOTALS() {
        move(ZERO, WS_CHARGES, WS_TAXES, WS_PAYMENTS, WS_ROOM_NIGHTS);
        move(WS_RES_NO, WS_FOL_RESNO);
        move(ZERO, WS_FOL_SEQ);
        respond(beginBrowse("BIFOL", WS_FOL_KEY, WS_FOL_RESNO.len), WS_RESP, WS_RESP2);
        move("READ-TOTALS", ER_PARAGRAPH);
        p_TEST_BROWSE_START();
        while (!(eq(WS_BROWSE_END, "Y"))) {
            p_NEXT_FOLIO_LINE();
            if (eq(WS_BROWSE_END, "N")) {
                p_ADD_TOTAL_LINE();
            }
        }
        p_END_FOLIO_BROWSE();
        move(plus(plus(WS_CHARGES, WS_TAXES), WS_PAYMENTS), WS_BALANCE);
        move(WS_CHARGES, WS_TOTAL_EDIT);
        move(WS_TOTAL_EDIT, FO_CHARGES);
        move(WS_TAXES, WS_TOTAL_EDIT);
        move(WS_TOTAL_EDIT, FO_TAXTOT);
        move(WS_PAYMENTS, WS_TOTAL_EDIT);
        move(WS_TOTAL_EDIT, FO_PAYMENTS);
        move(WS_BALANCE, WS_TOTAL_EDIT);
        move(WS_TOTAL_EDIT, FO_BALANCE);
        move(WS_ROOM_NIGHTS, WS_COUNT_EDIT);
        move(trim(WS_COUNT_EDIT), FO_POSTED);
    }

    void p_ADD_TOTAL_LINE() {
        move(FOL_CODE, CHG_CODE);
        p_READ_CHARGE_CODE();
        if (eq(WS_RECORD_STATE, "G")) {
            move("ADD-TOTAL-LINE", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        if (eq(CHG_KIND, "C") || eq(CHG_KIND, "S")) {
            move(plus(WS_CHARGES, FOL_AMOUNT), WS_CHARGES);
        } else if (eq(CHG_KIND, "P") || eq(CHG_KIND, "R")) {
            move(plus(WS_PAYMENTS, FOL_AMOUNT), WS_PAYMENTS);
        }
        move(plus(WS_TAXES, FOL_TAX), WS_TAXES);
        if (eq(FOL_CODE, "ROOM")) {
            move(plus(WS_ROOM_NIGHTS, 1), WS_ROOM_NIGHTS);
        }
    }

    void p_PAGE_FORWARD() {
        p_RECEIVE_SCREEN();
        if (eq(FO_SHOWN_RESNO, ZERO) || !eq(FO_MORE, "Y")) {
            move("BI015W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_REFRESH_STAY();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                p_SHOW_NEXT_PAGE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_PAGE_BACK() {
        p_RECEIVE_SCREEN();
        if (eq(FO_SHOWN_RESNO, ZERO) || !(cmp(CA_PAGE_NO, 1) > 0)) {
            move("BI014W", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_REFRESH_STAY();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                move(minus(CA_PAGE_NO, 1), CA_PAGE_NO);
                p_SHOW_SAME_PAGE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_REFRESH_STAY() {
        move(FO_SHOWN_RESNO, WS_RES_NO);
        move(WS_RES_NO, FO_RESNO);
        p_READ_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_CLEAR_FOLIO();
            move("BI010E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        } else {
            p_MOVE_RESERVATION();
            p_READ_TOTALS();
        }
    }

    void p_SHOW_FIRST_PAGE() {
        p_DELETE_QUEUE();
        move(1, CA_PAGE_NO);
        move(ZERO, WS_FIRST_SEQ);
        p_WRITE_PAGE_ITEM();
        p_FILL_PAGE();
    }

    void p_SHOW_SAME_PAGE() {
        if (eq(CA_PAGE_NO, ZERO)) {
            p_SHOW_FIRST_PAGE();
        } else {
            p_READ_PAGE_ITEM();
            if (eq(WS_QUEUE_STATE, "F")) {
                move(TS_FIRST_SEQ, WS_FIRST_SEQ);
                p_FILL_PAGE();
            } else {
                p_SHOW_FIRST_PAGE();
            }
        }
    }

    void p_SHOW_NEXT_PAGE() {
        move(plus(FO_LAST_SEQ, 1), WS_FIRST_SEQ);
        move(plus(CA_PAGE_NO, 1), CA_PAGE_NO);
        p_WRITE_PAGE_ITEM();
        p_FILL_PAGE();
    }

    void p_SHOW_LAST_PAGE() {
        p_SHOW_SAME_PAGE();
        while (!(!eq(FO_MORE, "Y"))) {
            p_SHOW_NEXT_PAGE();
        }
    }

    void p_FILL_PAGE() {
        move(1, WS_ROW);
        while (!((cmp(WS_ROW, WS_PAGE_SIZE) > 0))) {
            initialize(FO_LINE.at(WS_ROW));
            move(plus(WS_ROW, 1), WS_ROW);
        }
        move(ZERO, FO_LINES_SHOWN, FO_LAST_SEQ);
        move("N", FO_MORE);
        move(WS_RES_NO, WS_FOL_RESNO);
        move(WS_FIRST_SEQ, WS_FOL_SEQ);
        respond(beginBrowse("BIFOL", WS_FOL_KEY, 0), WS_RESP, WS_RESP2);
        move("FILL-PAGE", ER_PARAGRAPH);
        p_TEST_BROWSE_START();
        while (!(eq(WS_BROWSE_END, "Y"))) {
            p_NEXT_FOLIO_LINE();
            if (eq(WS_BROWSE_END, "Y")) {
                // CONTINUE
            } else if (eq(FO_LINES_SHOWN, WS_PAGE_SIZE)) {
                move("Y", FO_MORE);
                move("Y", WS_BROWSE_END);
            } else {
                move(plus(FO_LINES_SHOWN, 1), FO_LINES_SHOWN);
                p_MOVE_FOLIO_LINE();
            }
        }
        p_END_FOLIO_BROWSE();
    }

    void p_MOVE_FOLIO_LINE() {
        move(FOL_SEQ, WS_SEQ_EDIT, FO_LAST_SEQ);
        move(WS_SEQ_EDIT, FL_SEQ.at(FO_LINES_SHOWN));
        move(FOL_DATE, WS_DATE_NUMBER);
        p_FORMAT_DATE();
        move(WS_DATE_SHOWN, FL_DATE.at(FO_LINES_SHOWN));
        move(FOL_CODE, FL_CODE.at(FO_LINES_SHOWN));
        move(FOL_DESC, FL_DESC.at(FO_LINES_SHOWN));
        move(FOL_AMOUNT, WS_LINE_EDIT);
        move(WS_LINE_EDIT, FL_AMOUNT.at(FO_LINES_SHOWN));
        move(FOL_TAX, WS_LINE_EDIT);
        move(WS_LINE_EDIT, FL_TAX.at(FO_LINES_SHOWN));
    }

    void p_CHECK_POSTING() {
        p_RECEIVE_SCREEN();
        p_LOAD_FOLIO();
        if (eq(WS_ERROR_FIELD, SPACE) && !eq(RSV_STATUS, "I")) {
            move("BI501E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("C", WS_ERROR_FIELD);
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_CHARGE_CODE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_POSTING_AMOUNT();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(CHG_CODE, FO_P_CODE);
            move(CHG_TAXRATE, FO_P_TAXRATE);
            if (eq(FO_PTEXT, SPACE)) {
                move(CHG_DESC, FO_P_DESC);
            } else {
                move(FO_PTEXT, FO_P_DESC);
            }
            if (eq(CHG_KIND, "P")) {
                move(minus(ZERO, ED_AMOUNT), FO_P_AMOUNT);
            } else {
                move(ED_AMOUNT, FO_P_AMOUNT);
            }
            move("P", FO_PENDING);
            move("C", CA_STATE);
            move("BI511I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_CHARGE_CODE() {
        if (eq(FO_PCODE, SPACE)) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("C", WS_ERROR_FIELD);
        } else {
            move(FO_PCODE, CHG_CODE);
            p_READ_CHARGE_CODE();
            if (eq(WS_RECORD_STATE, "G")) {
                move("BI502E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("C", WS_ERROR_FIELD);
            } else if (!(eq(CHG_KIND, "C") || eq(CHG_KIND, "P"))) {
                move(SPACE, ED_VALUES);
                move(CHG_CODE, ED_VALUE.at(1));
                move("BI503E", ED_MSG_ID);
                p_FORMAT_MESSAGE_VALUES();
                move("C", WS_ERROR_FIELD);
            }
        }
    }

    void p_CHECK_POSTING_AMOUNT() {
        move(FO_PAMOUNT, ED_AMOUNT_TEXT);
        move(SPACE, ED_SIGN);
        move("A", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (eq(ED_RC, 4)) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("A", WS_ERROR_FIELD);
        } else if (!eq(ED_RC, 0)) {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("A", WS_ERROR_FIELD);
        } else if ((cmp(ED_AMOUNT, decimal("0.01")) < 0) || (cmp(ED_AMOUNT, decimal("9999.99")) > 0)) {
            move("BI504E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("A", WS_ERROR_FIELD);
        }
    }

    void p_CONFIRM_POSTING() {
        if (eq(CTL_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            p_APPLY_POSTING();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_APPLY_POSTING() {
        move(FO_SHOWN_RESNO, WS_RES_NO);
        move(CA_CNT_VALUE.at(WS_SLOT_RSV), WS_SEEN_RSV_COUNT);
        p_LOCK_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_REMOVED();
        } else if (!eq(RSV_STATUS, "I")) {
            p_ROLL_BACK();
            p_END_CONFIRM();
            p_REFRESH_STAY();
            p_SHOW_SAME_PAGE();
            move("BI501E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT)) {
            p_SHOW_CHANGED_DATA();
        } else {
            p_POST_LINE();
        }
    }

    void p_POST_LINE() {
        move(RSV_NEXT_SEQ, WS_NEXT_SEQ, WS_SEQ_EDIT);
        move(SPACE, BIFOL_REC);
        move(FO_P_CODE, FOL_CODE);
        move(FO_P_DESC, FOL_DESC);
        move(FO_P_AMOUNT, FOL_AMOUNT);
        rounded(divide(times(FO_P_AMOUNT, FO_P_TAXRATE), 100), FOL_TAX);
        move(WS_BUSINESS_DATE, FOL_DATE);
        p_WRITE_FOLIO_LINE();
        move(WS_NEXT_SEQ, RSV_NEXT_SEQ);
        p_REWRITE_RESERVATION();
        initialize(BIVCAUD);
        move("P", AU_ACTION);
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        p_END_CONFIRM();
        move(SPACE, FO_PCODE, FO_PAMOUNT, FO_PTEXT);
        p_REFRESH_STAY();
        p_SHOW_LAST_PAGE();
        move(WS_BALANCE, ED_AMOUNT);
        p_EDIT_AMOUNT();
        move(SPACE, ED_VALUES);
        move(WS_SEQ_EDIT, ED_VALUE.at(1));
        move(ED_AMOUNT_TEXT, ED_VALUE.at(2));
        move("BI505I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_START_CHECK_OUT() {
        p_RECEIVE_SCREEN();
        p_LOAD_FOLIO();
        if (eq(WS_ERROR_FIELD, SPACE) && !eq(RSV_STATUS, "I")) {
            move("BI512E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("R", WS_ERROR_FIELD);
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(RSV_ROOM, WS_ROOM_NO);
            p_READ_ROOM();
            if (eq(WS_RECORD_STATE, "G")) {
                move("BI010E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("R", WS_ERROR_FIELD);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(ROM_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_ROM));
            move("BIROM", CA_CNT_FILE.at(WS_SLOT_ROM));
            move(FO_ROOM, CA_CNT_KEY.at(WS_SLOT_ROM));
            move(2, CA_COUNTER_USED);
            move("P", WS_NIGHT_MODE);
            p_PRICE_REMAINING_NIGHTS();
            move(plus(plus(WS_BALANCE, WS_NIGHTS_NET), WS_NIGHTS_TAX), WS_DUE);
            move(WS_NIGHTS_ADDED, FO_C_NIGHTS);
            move(WS_DUE, FO_C_DUE);
            move("O", FO_PENDING);
            move("C", CA_STATE);
            move(WS_NIGHTS_ADDED, WS_COUNT_EDIT);
            move(WS_DUE, ED_AMOUNT);
            p_EDIT_AMOUNT();
            move(SPACE, ED_VALUES);
            move(trim(WS_COUNT_EDIT), ED_VALUE.at(1));
            move(ED_AMOUNT_TEXT, ED_VALUE.at(2));
            move("BI506I", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CONFIRM_CHECK_OUT() {
        p_RECEIVE_SCREEN();
        if (!eq(FO_C_DUE, ZERO) && !eq(FO_PAYMETH, "CA") && !eq(FO_PAYMETH, "CC")) {
            move("BI507E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("M", WS_ERROR_FIELD);
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_PAYMENT_AMOUNT();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(CTL_AUDIT_STATE, "R")) {
                move("BI004E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                p_APPLY_CHECK_OUT();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_CHECK_PAYMENT_AMOUNT() {
        move(FO_PAYAMT, ED_AMOUNT_TEXT);
        move("Y", ED_SIGN);
        move("A", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (eq(ED_RC, 8)) {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("P", WS_ERROR_FIELD);
        } else {
            move(ED_AMOUNT, WS_PAYMENT);
            if (!eq(WS_PAYMENT, FO_C_DUE)) {
                move(FO_C_DUE, ED_AMOUNT);
                p_EDIT_AMOUNT();
                move(SPACE, ED_VALUES);
                move(ED_AMOUNT_TEXT, ED_VALUE.at(1));
                move("BI508E", ED_MSG_ID);
                p_FORMAT_MESSAGE_VALUES();
                move("P", WS_ERROR_FIELD);
            }
        }
    }

    void p_APPLY_CHECK_OUT() {
        move(FO_SHOWN_RESNO, WS_RES_NO);
        move(CA_CNT_VALUE.at(WS_SLOT_RSV), WS_SEEN_RSV_COUNT);
        move(CA_CNT_VALUE.at(WS_SLOT_ROM), WS_SEEN_ROM_COUNT);
        p_LOCK_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_REMOVED();
        } else if (!eq(RSV_STATUS, "I")) {
            p_ROLL_BACK();
            p_END_CONFIRM();
            p_REFRESH_STAY();
            p_SHOW_SAME_PAGE();
            move("BI512E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else if (!eq(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT)) {
            p_SHOW_CHANGED_DATA();
        } else {
            move(RSV_ROOM, WS_ROOM_NO);
            p_LOCK_ROOM();
            if (eq(WS_RECORD_STATE, "G") || !eq(ROM_CHANGE_COUNT, WS_SEEN_ROM_COUNT)) {
                p_SHOW_CHANGED_DATA();
            } else {
                p_CLOSE_STAY();
            }
        }
    }

    void p_CLOSE_STAY() {
        p_READ_TOTALS();
        move(RSV_NEXT_SEQ, WS_NEXT_SEQ);
        move("W", WS_NIGHT_MODE);
        p_PRICE_REMAINING_NIGHTS();
        move(plus(plus(WS_BALANCE, WS_NIGHTS_NET), WS_NIGHTS_TAX), WS_DUE);
        if (!eq(WS_DUE, FO_C_DUE)) {
            p_SHOW_CHANGED_DATA();
        } else {
            if (!eq(FO_C_DUE, ZERO)) {
                p_POST_PAYMENT();
            }
            p_CLOSE_RESERVATION();
            p_FREE_ROOM();
            initialize(BIVCAUD);
            move("O", AU_ACTION);
            p_WRITE_AUDIT();
            p_COMMIT_UPDATE();
            p_END_CONFIRM();
            move(SPACE, FO_PAYMETH, FO_PAYAMT);
            p_REFRESH_STAY();
            p_SHOW_LAST_PAGE();
            move(WS_ROOM_NO, WS_ROOM_EDIT);
            move(SPACE, ED_VALUES);
            move(WS_ROOM_EDIT, ED_VALUE.at(1));
            move("BI509I", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
        }
    }

    void p_POST_PAYMENT() {
        if (eq(FO_PAYMETH, "CA")) {
            move("CASH", CHG_CODE);
        } else {
            move("CARD", CHG_CODE);
        }
        p_READ_CHARGE_CODE();
        if (eq(WS_RECORD_STATE, "G")) {
            move("POST-PAYMENT", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        move(SPACE, BIFOL_REC);
        move(CHG_CODE, FOL_CODE);
        move(CHG_DESC, FOL_DESC);
        move(minus(ZERO, FO_C_DUE), FOL_AMOUNT);
        rounded(divide(times(FOL_AMOUNT, CHG_TAXRATE), 100), FOL_TAX);
        move(WS_BUSINESS_DATE, FOL_DATE);
        p_WRITE_FOLIO_LINE();
    }

    void p_PRICE_REMAINING_NIGHTS() {
        move(ZERO, WS_NIGHTS_ADDED, WS_NIGHTS_NET, WS_NIGHTS_TAX);
        move(day(WS_BUSINESS_DATE), WS_BUS_DAY);
        move(day(RSV_ARRIVAL), WS_ARRIVAL_DAY);
        move(day(RSV_DEPART), WS_DEPART_DAY);
        if ((cmp(WS_BUS_DAY, WS_DEPART_DAY) < 0)) {
            move(WS_BUS_DAY, WS_END_DAY);
        } else {
            move(WS_DEPART_DAY, WS_END_DAY);
        }
        if (!(cmp(WS_END_DAY, WS_ARRIVAL_DAY) > 0)) {
            move(plus(WS_ARRIVAL_DAY, 1), WS_END_DAY);
        }
        if (eq(RSV_POSTED_THRU, ZERO)) {
            move(WS_ARRIVAL_DAY, WS_START_DAY);
        } else {
            move(plus(day(RSV_POSTED_THRU), 1), WS_START_DAY);
        }
        move(RSV_ROOM, WS_ROOM_EDIT);
        p_READ_ROOM_TAXRATE();
        move(WS_START_DAY, WS_NIGHT_DAY);
        while (!(!(cmp(WS_NIGHT_DAY, WS_END_DAY) < 0))) {
            p_PRICE_ONE_NIGHT();
            move(plus(WS_NIGHT_DAY, 1), WS_NIGHT_DAY);
        }
    }

    void p_PRICE_ONE_NIGHT() {
        move(date(WS_NIGHT_DAY), WS_NIGHT_DATE);
        move("N", PR_FUNCTION);
        move(RSV_RATE, PR_RATE);
        move(RSV_DISC, PR_DISC);
        move(WS_ROOM_TAXRATE, PR_TAXRATE);
        move(WS_NIGHT_DATE, PR_FROM);
        move(ZERO, PR_TO);
        price(BIVCPRIC);
        if (!eq(PR_RC, 0)) {
            move("PRICE-ONE-NIGHT", ER_PARAGRAPH);
            move("CALL BIVR01", ER_COMMAND);
            move("R01 REFUSED A NIGHT OF THE STAY", ER_DETAIL);
            p_LEAVE_FOR_ERROR_HANDLER();
        }
        move(plus(WS_NIGHTS_ADDED, 1), WS_NIGHTS_ADDED);
        move(plus(WS_NIGHTS_NET, PR_NET), WS_NIGHTS_NET);
        move(plus(WS_NIGHTS_TAX, PR_TAX), WS_NIGHTS_TAX);
        if (eq(WS_NIGHT_MODE, "W")) {
            move(WS_NIGHT_DATE, WS_DATE_NUMBER);
            p_FORMAT_DATE();
            move(SPACE, BIFOL_REC);
            move(WS_NIGHT_DATE, FOL_DATE);
            move("ROOM", FOL_CODE);
            appendTo(FOL_DESC, null, "Room ", WS_ROOM_EDIT, " night ", WS_DATE_SHOWN);
            move(PR_NET, FOL_AMOUNT);
            move(PR_TAX, FOL_TAX);
            p_WRITE_FOLIO_LINE();
        }
    }

    void p_CLOSE_RESERVATION() {
        move("O", RSV_STATUS);
        move(WS_NEXT_SEQ, RSV_NEXT_SEQ);
        if ((cmp(WS_END_DAY, WS_DEPART_DAY) < 0)) {
            move(date(WS_END_DAY), RSV_DEPART);
        }
        if ((cmp(WS_NIGHTS_ADDED, ZERO) > 0)) {
            move(date(minus(WS_END_DAY, 1)), RSV_POSTED_THRU);
        }
        p_REWRITE_RESERVATION();
    }

    void p_FREE_ROOM() {
        move(ZERO, ROM_OCCUPIED_BY);
        move("D", ROM_HKEEP);
        move(ROM_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, ROM_CHANGE_COUNT);
        respond(rewrite("BIROM", BIROM_REC), WS_RESP, WS_RESP2);
        move("FREE-ROOM", ER_PARAGRAPH);
        move("REWRITE BIROM", ER_COMMAND);
        move("BIROM", ER_FILE);
        move(ROM_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
    }

    void p_REWRITE_RESERVATION() {
        move(RSV_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, RSV_CHANGE_COUNT);
        respond(rewrite("BIRSV", BIRSV_REC), WS_RESP, WS_RESP2);
        move("REWRITE-RESERVATION", ER_PARAGRAPH);
        move("REWRITE BIRSV", ER_COMMAND);
        move("BIRSV", ER_FILE);
        move(RSV_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
    }

    void p_SHOW_REMOVED() {
        p_ROLL_BACK();
        p_END_CONFIRM();
        p_CLEAR_FOLIO();
        move("BI010E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("R", WS_ERROR_FIELD);
    }

    void p_SHOW_CHANGED_DATA() {
        p_ROLL_BACK();
        p_END_CONFIRM();
        p_REFRESH_STAY();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_SHOW_SAME_PAGE();
            move("BI005E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_NEXT_COUNT() {
        if (eq(WS_OLD_COUNT, 9999999)) {
            move(ZERO, WS_NEW_COUNT);
        } else {
            move(plus(WS_OLD_COUNT, 1), WS_NEW_COUNT);
        }
    }

    void p_WRITE_AUDIT() {
        move(WS_BUSINESS_DATE, AU_BUSINESS_DATE);
        move(EIBTRNID, AU_TRANSID);
        move(WS_FUNCTION, AU_FUNCTION);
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
            p_READ_GUEST();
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

    void p_READ_GUEST() {
        move(RSV_GUEST, GST_NUMBER);
        respond(read("BIGST", GST_NUMBER, BIGST_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-GUEST", ER_PARAGRAPH);
            move("READ BIGST", ER_COMMAND);
            move("BIGST", ER_FILE);
            move(GST_NUMBER, ER_RIDFLD);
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

    void p_READ_CHARGE_CODE() {
        respond(read("BICHG", CHG_CODE, BICHG_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-CHARGE-CODE", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_READ_ROOM_TAXRATE() {
        move("ROOM", CHG_CODE);
        p_READ_CHARGE_CODE();
        if (eq(WS_RECORD_STATE, "G")) {
            move("READ-ROOM-TAXRATE", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        move(CHG_TAXRATE, WS_ROOM_TAXRATE);
    }

    void p_WRITE_FOLIO_LINE() {
        move(WS_RES_NO, FOL_RESNO);
        move(WS_NEXT_SEQ, FOL_SEQ);
        move(ZERO, FOL_CHANGE_COUNT);
        respond(write("BIFOL", FOL_KEY, BIFOL_REC), WS_RESP, WS_RESP2);
        move("WRITE-FOLIO-LINE", ER_PARAGRAPH);
        move("WRITE BIFOL", ER_COMMAND);
        move("BIFOL", ER_FILE);
        move(FOL_KEY, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        move(plus(WS_NEXT_SEQ, 1), WS_NEXT_SEQ);
    }

    void p_TEST_BROWSE_START() {
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("STARTBR BIFOL", ER_COMMAND);
            move("BIFOL", ER_FILE);
            move(WS_FOL_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_NEXT_FOLIO_LINE() {
        respond(fetch("BIFOL", WS_FOL_KEY, BIFOL_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            if (!eq(FOL_RESNO, WS_RES_NO)) {
                move("Y", WS_BROWSE_END);
            }
        } else if (eq(WS_RESP, ENDFILE)) {
            move("Y", WS_BROWSE_END);
        } else {
            move("NEXT-FOLIO-LINE", ER_PARAGRAPH);
            move("READNEXT BIFOL", ER_COMMAND);
            move("BIFOL", ER_FILE);
            move(WS_FOL_KEY, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_END_FOLIO_BROWSE() {
        if (eq(WS_BROWSE_OPEN, "Y")) {
            respond(endBrowse("BIFOL"), WS_RESP, WS_RESP2);
            if (!eq(WS_RESP, NORMAL)) {
                move("END-FOLIO-BROWSE", ER_PARAGRAPH);
                move("ENDBR BIFOL", ER_COMMAND);
                move("BIFOL", ER_FILE);
                p_FILE_FAILURE();
            }
            move("N", WS_BROWSE_OPEN);
        }
    }

    void p_READ_PAGE_ITEM() {
        move(CA_PAGE_NO, WS_TS_ITEM);
        move(WS_TS_RECORD.len, WS_TS_LENGTH);
        respond(readQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_LENGTH, WS_TS_ITEM), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            if (eq(TS_OWNER, WS_FUNCTION) && eq(TS_RES_NO, WS_RES_NO)) {
                move("F", WS_QUEUE_STATE);
            } else {
                move("M", WS_QUEUE_STATE);
            }
        } else if (eq(WS_RESP, QIDERR) || eq(WS_RESP, ITEMERR)) {
            move("M", WS_QUEUE_STATE);
        } else {
            move("READ-PAGE-ITEM", ER_PARAGRAPH);
            move("READQ TS BIVQ", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_WRITE_PAGE_ITEM() {
        move(CA_PAGE_NO, WS_TS_ITEM);
        move(WS_FUNCTION, TS_OWNER);
        move(WS_RES_NO, TS_RES_NO);
        move(WS_FIRST_SEQ, TS_FIRST_SEQ);
        respond(writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, true), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, QIDERR) || eq(WS_RESP, ITEMERR)) {
            respond(writeQueue(WS_TS_QUEUE, WS_TS_RECORD, WS_TS_ITEM, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("WRITE-PAGE-ITEM", ER_PARAGRAPH);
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

    void p_EDIT_AMOUNT() {
        move("E", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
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
