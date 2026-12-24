package inn;

// Reservation entry, inquiry, change and cancellation.
final class BIVO02 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_PRICER = field(16, 8, "X", 0);
    final Field WS_RESP = field(24, 4, "B8s", 0);
    final Field WS_RESP2 = field(28, 4, "B8s", 0);
    final Field WS_LIMITS = field(32, 6, "X", 0);
    final Field WS_MAX_NIGHTS = field(32, 2, "D2", 0);
    final Field WS_MAX_LEAD_DAYS = field(34, 3, "D3", 0);
    final Field WS_FREE_CANCEL_DAYS = field(37, 1, "D1", 0);
    final Field WS_RES_INPUT = field(38, 251, "X", 0);
    final Field RI_FIELDS = field(38, 48, "X", 0);
    final Field RI_ACTION = field(38, 1, "X", 0);
    final Field RI_RESNO = field(39, 7, "X", 0);
    final Field RI_GUESTNO = field(46, 6, "X", 0);
    final Field RI_TYPE = field(52, 3, "X", 0);
    final Field RI_ARRIVAL = field(55, 10, "X", 0);
    final Field RI_DEPART = field(65, 10, "X", 0);
    final Field RI_GUESTS = field(75, 1, "X", 0);
    final Field RI_DEPOSIT = field(76, 10, "X", 0);
    final Field RI_SHOWN = field(86, 121, "X", 0);
    final Field RI_GNAME = field(86, 46, "X", 0);
    final Field RI_LOYALTY = field(132, 6, "X", 0);
    final Field RI_TDESC = field(138, 30, "X", 0);
    final Field RI_STATUS = field(168, 11, "X", 0);
    final Field RI_ROOM = field(179, 3, "D3", 0);
    final Field RI_NIGHTS = field(182, 2, "D2", 0);
    final Field RI_RATE = field(184, 4, "P7sv2", 0);
    final Field RI_DISC = field(188, 2, "D2", 0);
    final Field RI_ESTIMATE = field(190, 5, "P9sv2", 0);
    final Field RI_ESTTAX = field(195, 5, "P9sv2", 0);
    final Field RI_BALANCE = field(200, 5, "P9sv2", 0);
    final Field RI_STAY_FLAG = field(205, 1, "X", 0);
    final Field RI_RECORD_FLAG = field(206, 1, "X", 0);
    final Field RI_MODE = field(207, 1, "X", 0);
    final Field RI_LAST_ACTION = field(208, 1, "X", 0);
    final Field RI_LAST_RESNO = field(209, 7, "X", 0);
    final Field RI_CHECKED = field(216, 47, "X", 0);
    final Field RC_GUEST = field(216, 6, "D6", 0);
    final Field RC_TYPE = field(222, 3, "X", 0);
    final Field RC_ARRIVAL = field(225, 8, "D8", 0);
    final Field RC_DEPART = field(233, 8, "D8", 0);
    final Field RC_GUESTS = field(241, 1, "D1", 0);
    final Field RC_DEPOSIT = field(242, 5, "P9sv2", 0);
    final Field RC_RATE = field(247, 4, "P7sv2", 0);
    final Field RC_DISC = field(251, 2, "D2", 0);
    final Field RC_ESTIMATE = field(253, 5, "P9sv2", 0);
    final Field RC_FEE = field(258, 5, "P9sv2", 0);
    final Field RI_ORIGINAL = field(263, 26, "X", 0);
    final Field RO_TYPE = field(263, 3, "X", 0);
    final Field RO_ARRIVAL = field(266, 8, "D8", 0);
    final Field RO_DEPART = field(274, 8, "D8", 0);
    final Field RO_GUESTS = field(282, 1, "D1", 0);
    final Field RO_RATE = field(283, 4, "P7sv2", 0);
    final Field RO_DISC = field(287, 2, "D2", 0);
    final Field WS_SLOTS = field(289, 3, "X", 0);
    final Field WS_SLOT_RSV = field(289, 1, "D1", 0);
    final Field WS_SLOT_RTY = field(290, 1, "D1", 0);
    final Field WS_SLOT_GST = field(291, 1, "D1", 0);
    final Field WS_STAY = field(292, 71, "X", 0);
    final Field WS_BUSINESS_DATE = field(292, 8, "D8", 0);
    final Field WS_BUSINESS_DAY = field(300, 7, "D7", 0);
    final Field WS_ARRIVAL_DATE = field(307, 8, "D8", 0);
    final Field WS_ARRIVAL_DAY = field(315, 7, "D7", 0);
    final Field WS_DEPART_DATE = field(322, 8, "D8", 0);
    final Field WS_DEPART_DAY = field(330, 7, "D7", 0);
    final Field WS_NIGHTS = field(337, 3, "D3", 0);
    final Field WS_GUESTS = field(340, 1, "D1", 0);
    final Field WS_NIGHT_DAY = field(341, 7, "D7", 0);
    final Field WS_NIGHT_DATE = field(348, 8, "D8", 0);
    final Field WS_LEAD_DAYS = field(356, 7, "D7s", 0);
    final Field WS_VALUES = field(363, 67, "X", 0);
    final Field WS_RES_NO = field(363, 7, "D7", 0);
    final Field WS_GUEST_NO = field(370, 6, "D6", 0);
    final Field WS_RATE = field(376, 4, "P7sv2", 0);
    final Field WS_DISC = field(380, 2, "D2", 0);
    final Field WS_MAXOCC = field(382, 1, "D1", 0);
    final Field WS_DEPOSIT = field(383, 5, "P9sv2", 0);
    final Field WS_ESTIMATE = field(388, 5, "P9sv2", 0);
    final Field WS_ESTTAX = field(393, 5, "P9sv2", 0);
    final Field WS_FEE = field(398, 5, "P9sv2", 0);
    final Field WS_ROOM_TAXRATE = field(403, 3, "P4sv2", 0);
    final Field WS_FREE = field(406, 5, "D5s", 0);
    final Field WS_FREE_LOWEST = field(411, 5, "D5s", 0);
    final Field WS_SEEN_GST_COUNT = field(416, 7, "D7", 0);
    final Field WS_SEEN_RTY_COUNT = field(423, 7, "D7", 0);
    final Field WS_NUMBER_CHECK = field(430, 19, "X", 0);
    final Field WS_NUM_TEXT = field(430, 7, "X", 0);
    final Field WS_NUM_DIGITS = field(437, 2, "D2", 0);
    final Field WS_NUM_SPACES = field(439, 2, "D2", 0);
    final Field WS_NUM_VALUE = field(441, 7, "D7", 0);
    final Field WS_NUM_FLAG = field(448, 1, "X", 0);
    final Field WS_FLAGS = field(449, 6, "X", 0);
    final Field WS_SEND_MODE = field(449, 1, "X", 0);
    final Field WS_ERROR_FIELD = field(450, 1, "X", 0);
    final Field WS_CURSOR_FIELD = field(451, 1, "X", 0);
    final Field WS_CHECK_PASS = field(452, 1, "X", 0);
    final Field WS_RECORD_STATE = field(453, 1, "X", 0);
    final Field WS_LEAD_CHECK = field(454, 1, "X", 0);
    final Field WS_EDITS = field(455, 39, "X", 0);
    final Field WS_NIGHTS_EDIT = field(455, 2, "Z9", 0);
    final Field WS_RATE_EDIT = field(457, 9, "ZZ,ZZ9.99", 0);
    final Field WS_DISC_EDIT = field(466, 3, "X", 0);
    final Field WS_DISC_DIGITS = field(466, 2, "Z9", 0);
    final Field WS_TOTAL_EDIT = field(469, 10, "ZZZ,ZZ9.99", 0);
    final Field WS_BALANCE_EDIT = field(479, 11, "-ZZZ,ZZ9.99", 0);
    final Field WS_ROOM_EDIT = field(490, 3, "D3", 0);
    final Field WS_MAXOCC_EDIT = field(493, 1, "D1", 0);
    final Field WS_DATE_TEXT = field(494, 10, "X", 0);
    final Field WS_MESSAGE = field(504, 79, "X", 0);
    final Field WS_KEYS = field(583, 27, "X", 0);
    final Field WS_P1_KEY = field(583, 6, "X", 0);
    final Field WS_P1_TYPE = field(583, 3, "X", 0);
    final Field WS_P1_NUMBER = field(586, 3, "D3", 0);
    final Field WS_P3_KEY = field(589, 11, "X", 0);
    final Field WS_P3_TYPE = field(589, 3, "X", 0);
    final Field WS_P3_ARRIVAL = field(592, 8, "D8", 0);
    final Field WS_FOL_KEY = field(600, 10, "X", 0);
    final Field WS_FOL_RESNO = field(600, 7, "D7", 0);
    final Field WS_FOL_SEQ = field(607, 3, "D3", 0);
    final Field WS_BROWSE = field(610, 10, "X", 0);
    final Field WS_BROWSE_FILE = field(610, 8, "X", 0);
    final Field WS_BROWSE_OPEN = field(618, 1, "X", 0);
    final Field WS_BROWSE_END = field(619, 1, "X", 0);
    final Field WS_AVAILABILITY = field(620, 71, "X", 0);
    final Field WS_TYPE_CODE = field(620, 3, "X", 0);
    final Field WS_CAPACITY = field(623, 3, "P5s", 0);
    final Field WS_EXCLUDE_RESNO = field(626, 7, "D7", 0);
    final Field WS_COVER_FROM = field(633, 7, "D7", 0);
    final Field WS_COVER_TO = field(640, 7, "D7", 0);
    final Field WS_NIGHT_X = field(647, 2, "D2", 0);
    final Field WS_NIGHT_TABLE = field(649, 42, "X", 0);
    final Field WS_NIGHT_BOOKED = field(649, 3, "P5s", 3);
    final Field WS_UPDATE = field(691, 31, "X", 0);
    final Field WS_OLD_COUNT = field(691, 4, "P7", 0);
    final Field WS_NEW_COUNT = field(695, 4, "P7", 0);
    final Field WS_SEEN_RSV_COUNT = field(699, 4, "P7", 0);
    final Field WS_BALANCE_SUM = field(703, 6, "P11sv2", 0);
    final Field WS_LINE_SEQ = field(709, 3, "D3", 0);
    final Field WS_LINE_AMOUNT = field(712, 5, "P9sv2", 0);
    final Field WS_LINE_TAX = field(717, 5, "P9sv2", 0);
    final Field BICTL_REC = field(722, 40, "X", 0);
    final Field CTL_KEY = field(722, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(723, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(731, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(738, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(744, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(745, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(746, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(753, 4, "P7", 0);
    final Field BIRSV_REC = field(762, 96, "X", 0);
    final Field RSV_NUMBER = field(762, 7, "D7", 0);
    final Field RSV_P3_KEY = field(769, 11, "X", 0);
    final Field RSV_TYPE = field(769, 3, "X", 0);
    final Field RSV_ARRIVAL = field(772, 8, "D8", 0);
    final Field RSV_P1_KEY = field(780, 21, "X", 0);
    final Field RSV_GUEST = field(780, 6, "D6", 0);
    final Field RSV_P2_KEY = field(786, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(786, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(794, 7, "D7", 0);
    final Field RSV_DEPART = field(801, 8, "D8", 0);
    final Field RSV_GUESTS = field(809, 1, "D1", 0);
    final Field RSV_STATUS = field(810, 1, "X", 0);
    final Field RSV_ROOM = field(811, 3, "D3", 0);
    final Field RSV_RATE = field(814, 4, "P7sv2", 0);
    final Field RSV_DISC = field(818, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(820, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(825, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(833, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(841, 3, "D3", 0);
    final Field RSV_INVOICED = field(844, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(845, 4, "P7", 0);
    final Field BIGST_REC = field(858, 208, "X", 0);
    final Field GST_NUMBER = field(858, 6, "D6", 0);
    final Field GST_LAST = field(864, 25, "X", 0);
    final Field GST_FIRST = field(889, 20, "X", 0);
    final Field GST_ADDR1 = field(909, 30, "X", 0);
    final Field GST_ADDR2 = field(939, 30, "X", 0);
    final Field GST_CITY = field(969, 20, "X", 0);
    final Field GST_POSTAL = field(989, 10, "X", 0);
    final Field GST_COUNTRY = field(999, 2, "X", 0);
    final Field GST_PHONE = field(1001, 16, "X", 0);
    final Field GST_EMAIL = field(1017, 40, "X", 0);
    final Field GST_LOYALTY = field(1057, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(1058, 4, "P7", 0);
    final Field BIRTY_REC = field(1066, 48, "X", 0);
    final Field RTY_CODE = field(1066, 3, "X", 0);
    final Field RTY_DESC = field(1069, 30, "X", 0);
    final Field RTY_BEDS = field(1099, 1, "D1", 0);
    final Field RTY_MAXOCC = field(1100, 1, "D1", 0);
    final Field RTY_RATE = field(1101, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(1105, 4, "P7", 0);
    final Field BIFOL_REC = field(1114, 80, "X", 0);
    final Field FOL_KEY = field(1114, 10, "X", 0);
    final Field FOL_RESNO = field(1114, 7, "D7", 0);
    final Field FOL_SEQ = field(1121, 3, "D3", 0);
    final Field FOL_DATE = field(1124, 8, "D8", 0);
    final Field FOL_CODE = field(1132, 4, "X", 0);
    final Field FOL_DESC = field(1136, 30, "X", 0);
    final Field FOL_AMOUNT = field(1166, 5, "P9sv2", 0);
    final Field FOL_TAX = field(1171, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(1176, 4, "P7", 0);
    final Field BICHG_REC = field(1194, 48, "X", 0);
    final Field CHG_CODE = field(1194, 4, "X", 0);
    final Field CHG_DESC = field(1198, 30, "X", 0);
    final Field CHG_KIND = field(1228, 1, "X", 0);
    final Field CHG_TAXRATE = field(1229, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(1232, 4, "P7", 0);
    final Field BIROM_REC = field(1242, 24, "X", 0);
    final Field ROM_NUMBER = field(1242, 3, "D3", 0);
    final Field ROM_P1_KEY = field(1245, 6, "X", 0);
    final Field ROM_TYPE = field(1245, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(1248, 3, "D3", 0);
    final Field ROM_FLOOR = field(1251, 1, "D1", 0);
    final Field ROM_STATUS = field(1252, 1, "X", 0);
    final Field ROM_HKEEP = field(1253, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(1254, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(1261, 4, "P7", 0);
    final Field BIVCCOMM = field(1266, 1485, "X", 0);
    final Field CA_HEADER = field(1266, 38, "X", 0);
    final Field CA_EYECATCHER = field(1266, 4, "X", 0);
    final Field CA_PROGRAM = field(1270, 8, "X", 0);
    final Field CA_FUNCTION = field(1278, 3, "X", 0);
    final Field CA_SCREEN = field(1281, 5, "X", 0);
    final Field CA_STATE = field(1286, 1, "X", 0);
    final Field CA_ACTION = field(1287, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(1288, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(1296, 1, "X", 0);
    final Field CA_FILE_HOLD = field(1297, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(1298, 6, "X", 0);
    final Field CA_KEYS = field(1304, 27, "X", 0);
    final Field CA_RES_NO = field(1304, 7, "D7", 0);
    final Field CA_GUEST_NO = field(1311, 6, "D6", 0);
    final Field CA_ROOM_NO = field(1317, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(1320, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(1323, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(1327, 3, "D3", 0);
    final Field CA_FLOOR = field(1330, 1, "D1", 0);
    final Field CA_COUNTERS = field(1331, 89, "X", 0);
    final Field CA_COUNTER_USED = field(1331, 1, "D1", 0);
    final Field CA_COUNTER = field(1332, 22, "X", 22);
    final Field CA_CNT_FILE = field(1332, 8, "X", 22);
    final Field CA_CNT_KEY = field(1340, 10, "X", 22);
    final Field CA_CNT_VALUE = field(1350, 4, "P7", 22);
    final Field CA_LINK = field(1420, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(1420, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(1423, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(1426, 80, "X", 0);
    final Field CA_LINK_TYPE = field(1506, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(1509, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(1517, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(1525, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(1526, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(1527, 6, "X", 0);
    final Field CA_PAGING = field(1533, 18, "X", 0);
    final Field CA_PAGE_NO = field(1533, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(1536, 1, "X", 0);
    final Field CA_PAGE_PATH = field(1537, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(1545, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(1545, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(1547, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(1549, 2, "P3", 0);
    final Field CA_INPUT = field(1551, 1200, "X", 0);
    final Field BIVCAUD = field(2751, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(2751, 8, "D8", 0);
    final Field AU_TRANSID = field(2759, 4, "X", 0);
    final Field AU_FUNCTION = field(2763, 3, "X", 0);
    final Field AU_ACTION = field(2766, 1, "X", 0);
    final Field AU_FILE = field(2767, 3, "X", 0);
    final Field AU_KEY = field(2770, 10, "X", 0);
    final Field AU_TERMID = field(2780, 4, "X", 0);
    final Field BIVCATTR = field(2831, 34, "X", 0);
    final Field AT_INPUT = field(2831, 10, "X", 0);
    final Field AT_UNPROT = field(2831, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(2832, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(2833, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(2834, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(2835, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(2836, 1, "X", 0);
    final Field AT_NUM = field(2837, 1, "X", 0);
    final Field AT_NUM_FSET = field(2838, 1, "X", 0);
    final Field AT_NUM_BRT = field(2839, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(2840, 1, "X", 0);
    final Field AT_OUTPUT = field(2841, 10, "X", 0);
    final Field AT_PROT = field(2841, 1, "X", 0);
    final Field AT_PROT_FSET = field(2842, 1, "X", 0);
    final Field AT_PROT_BRT = field(2843, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(2844, 1, "X", 0);
    final Field AT_PROT_DRK = field(2845, 1, "X", 0);
    final Field AT_ASKIP = field(2846, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(2847, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(2848, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(2849, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(2850, 1, "X", 0);
    final Field AT_COLORS = field(2851, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(2851, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(2852, 1, "X", 0);
    final Field AT_COLOR_RED = field(2853, 1, "X", 0);
    final Field AT_COLOR_PINK = field(2854, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(2855, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(2856, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(2857, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(2858, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(2859, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(2859, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(2860, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(2861, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(2862, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(2863, 2, "B4s", 0);
    final Field BIVCEDIT = field(2865, 225, "X", 0);
    final Field ED_INPUT = field(2865, 88, "X", 0);
    final Field ED_FUNCTION = field(2865, 1, "X", 0);
    final Field ED_SIGN = field(2866, 1, "X", 0);
    final Field ED_MSG_ID = field(2867, 6, "X", 0);
    final Field ED_VALUES = field(2873, 80, "X", 0);
    final Field ED_VALUE = field(2873, 20, "X", 20);
    final Field ED_FIELDS = field(2953, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2953, 10, "X", 0);
    final Field ED_DATE = field(2963, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2971, 12, "X", 0);
    final Field ED_AMOUNT = field(2983, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2988, 102, "X", 0);
    final Field ED_MSG_LINE = field(2988, 100, "X", 0);
    final Field ED_RC = field(3088, 2, "D2", 0);
    final Field BIVCPRIC = field(3090, 50, "X", 0);
    final Field PR_INPUT = field(3090, 26, "X", 0);
    final Field PR_FUNCTION = field(3090, 1, "X", 0);
    final Field PR_RATE = field(3091, 4, "P7sv2", 0);
    final Field PR_DISC = field(3095, 2, "D2", 0);
    final Field PR_TAXRATE = field(3097, 3, "P4sv2", 0);
    final Field PR_FROM = field(3100, 8, "D8", 0);
    final Field PR_TO = field(3108, 8, "D8", 0);
    final Field PR_OUTPUT = field(3116, 24, "X", 0);
    final Field PR_NIGHTS = field(3116, 2, "D2", 0);
    final Field PR_AMOUNTS = field(3118, 20, "X", 0);
    final Field PR_NET = field(3118, 5, "P9sv2", 0);
    final Field PR_TAX = field(3123, 5, "P9sv2", 0);
    final Field PR_TOTAL = field(3128, 5, "P9sv2", 0);
    final Field PR_FIRST_NET = field(3133, 5, "P9sv2", 0);
    final Field PR_RC = field(3138, 2, "D2", 0);
    final Field BIVCERR = field(3140, 193, "X", 0);
    final Field ER_EYECATCHER = field(3140, 4, "X", 0);
    final Field ER_KIND = field(3144, 1, "X", 0);
    final Field ER_PROGRAM = field(3145, 8, "X", 0);
    final Field ER_PARAGRAPH = field(3153, 30, "X", 0);
    final Field ER_COMMAND = field(3183, 30, "X", 0);
    final Field ER_RESP = field(3213, 8, "D8s", 0);
    final Field ER_RESP2 = field(3221, 8, "D8s", 0);
    final Field ER_FILE = field(3229, 8, "X", 0);
    final Field ER_RIDFLD = field(3237, 10, "X", 0);
    final Field ER_ABCODE = field(3247, 4, "X", 0);
    final Field ER_TRANSID = field(3251, 4, "X", 0);
    final Field ER_TERMID = field(3255, 4, "X", 0);
    final Field ER_FUNCTION = field(3259, 3, "X", 0);
    final Field ER_ROLLBACK = field(3262, 1, "X", 0);
    final Field ER_DETAIL = field(3263, 70, "X", 0);
    final Field BI02AI = field(3333, 395, "X", 0);
    final Field BI02AO = field(3333, 395, "X", 0);
    final Field HDDATEO = field(3350, 10, "X", 0);
    final Field ACTIONL = field(3360, 2, "B4s", 0);
    final Field ACTIONA = field(3362, 1, "X", 0);
    final Field ACTIONI = field(3365, 1, "X", 0);
    final Field ACTIONO = field(3365, 1, "X", 0);
    final Field RESNOL = field(3366, 2, "B4s", 0);
    final Field RESNOA = field(3368, 1, "X", 0);
    final Field RESNOI = field(3371, 7, "X", 0);
    final Field RESNOO = field(3371, 7, "X", 0);
    final Field GUESTNOL = field(3378, 2, "B4s", 0);
    final Field GUESTNOA = field(3380, 1, "X", 0);
    final Field GUESTNOI = field(3383, 6, "X", 0);
    final Field GUESTNOO = field(3383, 6, "X", 0);
    final Field GNAMEO = field(3394, 46, "X", 0);
    final Field LOYALTYO = field(3445, 6, "X", 0);
    final Field RTYPEL = field(3451, 2, "B4s", 0);
    final Field RTYPEA = field(3453, 1, "X", 0);
    final Field RTYPEI = field(3456, 3, "X", 0);
    final Field RTYPEO = field(3456, 3, "X", 0);
    final Field TDESCO = field(3464, 30, "X", 0);
    final Field ARRIVALL = field(3494, 2, "B4s", 0);
    final Field ARRIVALA = field(3496, 1, "X", 0);
    final Field ARRIVALI = field(3499, 10, "X", 0);
    final Field ARRIVALO = field(3499, 10, "X", 0);
    final Field DEPARTL = field(3509, 2, "B4s", 0);
    final Field DEPARTA = field(3511, 1, "X", 0);
    final Field DEPARTI = field(3514, 10, "X", 0);
    final Field DEPARTO = field(3514, 10, "X", 0);
    final Field GUESTSL = field(3524, 2, "B4s", 0);
    final Field GUESTSA = field(3526, 1, "X", 0);
    final Field GUESTSI = field(3529, 1, "X", 0);
    final Field GUESTSO = field(3529, 1, "X", 0);
    final Field NIGHTSO = field(3535, 2, "X", 0);
    final Field DEPOSITL = field(3537, 2, "B4s", 0);
    final Field DEPOSITA = field(3539, 1, "X", 0);
    final Field DEPOSITI = field(3542, 10, "X", 0);
    final Field DEPOSITO = field(3542, 10, "X", 0);
    final Field RSTATUSO = field(3557, 11, "X", 0);
    final Field ROOMO = field(3573, 3, "X", 0);
    final Field RATEO = field(3581, 9, "X", 0);
    final Field DISCO = field(3595, 3, "X", 0);
    final Field ESTIMATO = field(3603, 10, "X", 0);
    final Field ESTTAXO = field(3618, 10, "X", 0);
    final Field BALANCEO = field(3633, 11, "X", 0);
    final Field MSGLINEO = field(3649, 79, "X", 0);
    final Field DFHCOMMAREA = field(3728, 4096, "X", 0);
    final Field EIBCALEN = field(7824, 5, "D5", 0);
    final Field EIBTRMID = field(7829, 4, "X", 0);
    final Field EIBTRNID = field(7833, 4, "X", 0);
    final Field EIBAID = field(7837, 5, "X", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO02() {
        super(7842);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_MAX_NIGHTS, 1);
        zeros(WS_MAX_LEAD_DAYS, 1);
        zeros(WS_FREE_CANCEL_DAYS, 1);
        zeros(RI_ROOM, 1);
        zeros(RI_NIGHTS, 1);
        zeros(RI_RATE, 1);
        zeros(RI_DISC, 1);
        zeros(RI_ESTIMATE, 1);
        zeros(RI_ESTTAX, 1);
        zeros(RI_BALANCE, 1);
        zeros(RC_GUEST, 1);
        zeros(RC_ARRIVAL, 1);
        zeros(RC_DEPART, 1);
        zeros(RC_GUESTS, 1);
        zeros(RC_DEPOSIT, 1);
        zeros(RC_RATE, 1);
        zeros(RC_DISC, 1);
        zeros(RC_ESTIMATE, 1);
        zeros(RC_FEE, 1);
        zeros(RO_ARRIVAL, 1);
        zeros(RO_DEPART, 1);
        zeros(RO_GUESTS, 1);
        zeros(RO_RATE, 1);
        zeros(RO_DISC, 1);
        zeros(WS_SLOT_RSV, 1);
        zeros(WS_SLOT_RTY, 1);
        zeros(WS_SLOT_GST, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_BUSINESS_DAY, 1);
        zeros(WS_ARRIVAL_DATE, 1);
        zeros(WS_ARRIVAL_DAY, 1);
        zeros(WS_DEPART_DATE, 1);
        zeros(WS_DEPART_DAY, 1);
        zeros(WS_NIGHTS, 1);
        zeros(WS_GUESTS, 1);
        zeros(WS_NIGHT_DAY, 1);
        zeros(WS_NIGHT_DATE, 1);
        zeros(WS_LEAD_DAYS, 1);
        zeros(WS_RES_NO, 1);
        zeros(WS_GUEST_NO, 1);
        zeros(WS_RATE, 1);
        zeros(WS_DISC, 1);
        zeros(WS_MAXOCC, 1);
        zeros(WS_DEPOSIT, 1);
        zeros(WS_ESTIMATE, 1);
        zeros(WS_ESTTAX, 1);
        zeros(WS_FEE, 1);
        zeros(WS_ROOM_TAXRATE, 1);
        zeros(WS_FREE, 1);
        zeros(WS_FREE_LOWEST, 1);
        zeros(WS_SEEN_GST_COUNT, 1);
        zeros(WS_SEEN_RTY_COUNT, 1);
        zeros(WS_NUM_DIGITS, 1);
        zeros(WS_NUM_SPACES, 1);
        zeros(WS_NUM_VALUE, 1);
        zeros(WS_NIGHTS_EDIT, 1);
        zeros(WS_RATE_EDIT, 1);
        zeros(WS_DISC_DIGITS, 1);
        zeros(WS_TOTAL_EDIT, 1);
        zeros(WS_BALANCE_EDIT, 1);
        zeros(WS_ROOM_EDIT, 1);
        zeros(WS_MAXOCC_EDIT, 1);
        zeros(WS_P1_NUMBER, 1);
        zeros(WS_P3_ARRIVAL, 1);
        zeros(WS_FOL_RESNO, 1);
        zeros(WS_FOL_SEQ, 1);
        zeros(WS_CAPACITY, 1);
        zeros(WS_EXCLUDE_RESNO, 1);
        zeros(WS_COVER_FROM, 1);
        zeros(WS_COVER_TO, 1);
        zeros(WS_NIGHT_X, 1);
        zeros(WS_NIGHT_BOOKED, 14);
        zeros(WS_OLD_COUNT, 1);
        zeros(WS_NEW_COUNT, 1);
        zeros(WS_SEEN_RSV_COUNT, 1);
        zeros(WS_BALANCE_SUM, 1);
        zeros(WS_LINE_SEQ, 1);
        zeros(WS_LINE_AMOUNT, 1);
        zeros(WS_LINE_TAX, 1);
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
        zeros(FOL_RESNO, 1);
        zeros(FOL_SEQ, 1);
        zeros(FOL_DATE, 1);
        zeros(FOL_AMOUNT, 1);
        zeros(FOL_TAX, 1);
        zeros(FOL_CHANGE_COUNT, 1);
        zeros(CHG_TAXRATE, 1);
        zeros(CHG_CHANGE_COUNT, 1);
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
        move("BIVO02", WS_PROGRAM);
        move("F02", WS_FUNCTION);
        move("BI02A", WS_SCREEN_ID);
        move("BIVR01", WS_PRICER);
        move(14, WS_MAX_NIGHTS);
        move(365, WS_MAX_LEAD_DAYS);
        move(2, WS_FREE_CANCEL_DAYS);
        move(1, WS_SLOT_RSV);
        move(2, WS_SLOT_RTY);
        move(3, WS_SLOT_GST);
        move("%", field(468, 1, "X", 0));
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
        p_RESERVATION_MAIN();
    }

    void p_RESERVATION_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        move(SPACE, WS_ERROR_FIELD);
        move(SPACE, WS_CURSOR_FIELD);
        move("F", WS_CHECK_PASS);
        move(SPACE, WS_MESSAGE);
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_RESERVATION();
        } else {
            move(CA_INPUT.part(1, WS_RES_INPUT.len), WS_RES_INPUT);
            p_SET_CONTEXT();
            if (eq(CA_STATE, "C")) {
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
                    p_GO_BACK();
                } else {
                    p_REJECT_KEY();
                }
            }
        }
        p_END_TASK();
    }

    void p_END_TASK() {
        finish("BV02", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV02", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_RESERVATION() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            initialize(BIVCCOMM);
            move("BIVC", CA_EYECATCHER);
        }
        p_SET_CONTEXT();
        move("E", CA_STATE);
        move(SPACE, CA_ACTION);
        initialize(CA_COUNTERS);
        move(SPACE, CA_INPUT);
        p_RESET_SCREEN();
        if (eq(CA_LINK_ACTION, "N")) {
            p_START_FROM_AVAILABILITY();
        } else if (eq(CA_LINK_ACTION, "I")) {
            move("I", RI_ACTION, RI_LAST_ACTION);
            move(CA_RES_NO, WS_RES_NO);
            move(WS_RES_NO, RI_RESNO, RI_LAST_RESNO);
            p_INQUIRE_RESERVATION();
        }
        move(SPACE, CA_LINK_TYPE, CA_LINK_ACTION, CA_LINK_MSG_ID);
        move(ZERO, CA_LINK_ARRIVAL, CA_LINK_DEPARTURE, CA_LINK_GUESTS);
        move(RI_ACTION, CA_ACTION);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_START_FROM_AVAILABILITY() {
        move("N", RI_ACTION, RI_LAST_ACTION);
        move(CA_LINK_TYPE, RI_TYPE);
        move(CA_LINK_ARRIVAL, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_DATE_TEXT, RI_ARRIVAL);
        move(CA_LINK_DEPARTURE, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_DATE_TEXT, RI_DEPART);
        if ((cmp(CA_LINK_GUESTS, ZERO) > 0)) {
            move(CA_LINK_GUESTS, RI_GUESTS);
        }
        move(CA_LINK_MSG_ID, ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("G", WS_CURSOR_FIELD);
    }

    void p_SET_CONTEXT() {
        move(WS_PROGRAM, CA_PROGRAM);
        move(WS_FUNCTION, CA_FUNCTION);
        move(WS_SCREEN_ID, CA_SCREEN);
        move(WS_BUSINESS_DATE, CA_BUSINESS_DATE);
        move(CTL_AUDIT_STATE, CA_AUDIT_STATE);
    }

    void p_RESET_SCREEN() {
        initialize(WS_RES_INPUT);
        move("N", RI_STAY_FLAG);
        move("N", RI_RECORD_FLAG);
        move(SPACE, RI_MODE);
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
        p_SET_BUSINESS_DATE();
    }

    void p_SET_BUSINESS_DATE() {
        move(CTL_BUS_DATE, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (!eq(ED_RC, 0) || eq(CTL_BUS_DATE, ZERO)) {
            move("SET-BUSINESS-DATE", ER_PARAGRAPH);
            move("READ BICTL", ER_COMMAND);
            move("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE", ER_DETAIL);
            p_LEAVE_FOR_ERROR_HANDLER();
        }
        move(ED_DATE_TEXT, WS_DATE_TEXT);
        move(CTL_BUS_DATE, WS_BUSINESS_DATE);
        move(day(WS_BUSINESS_DATE), WS_BUSINESS_DAY);
    }

    void p_RETURN_TO_MENU() {
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
        move("E", CA_STATE);
        transfer("BIVO00", BIVCCOMM);
        move("RETURN-TO-MENU", ER_PARAGRAPH);
        move("XCTL BIVO00", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_GO_BACK() {
        if (eq(CA_RETURN_FUNCTION, "F03")) {
            move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
            transfer("BIVO03", BIVCCOMM);
            move("GO-BACK", ER_PARAGRAPH);
            move("XCTL BIVO03", ER_COMMAND);
            p_CICS_FAILURE();
        }
        p_CLEAR_SCREEN();
    }

    void p_CLEAR_SCREEN() {
        p_RESET_SCREEN();
        move(SPACE, CA_ACTION);
        move("E", CA_STATE);
        initialize(CA_COUNTERS);
        move(SPACE, WS_MESSAGE);
        move("E", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_LEAVE_CONFIRM() {
        move("E", CA_STATE);
        if (eq(CA_ACTION, "C")) {
            move("T", WS_CURSOR_FIELD);
        }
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
        respond(receive(Maps.BI02A, BI02AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(ACTIONI, RI_ACTION);
            move(RESNOI, RI_RESNO);
            move(GUESTNOI, RI_GUESTNO);
            move(RTYPEI, RI_TYPE);
            move(ARRIVALI, RI_ARRIVAL);
            move(DEPARTI, RI_DEPART);
            move(GUESTSI, RI_GUESTS);
            move(DEPOSITI, RI_DEPOSIT);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, RI_FIELDS);
        } else {
            move("RECEIVE-SCREEN", ER_PARAGRAPH);
            move("RECEIVE MAP BI02A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(RI_FIELDS, "_", SPACE, false);
        replace(RI_FIELDS, LOW, SPACE, false);
        move(upper(RI_FIELDS), RI_FIELDS);
    }

    void p_SEND_SCREEN() {
        move(LOW, BI02AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(RI_ACTION, ACTIONO);
        move(RI_RESNO, RESNOO);
        move(RI_GUESTNO, GUESTNOO);
        move(RI_TYPE, RTYPEO);
        move(RI_ARRIVAL, ARRIVALO);
        move(RI_DEPART, DEPARTO);
        move(RI_GUESTS, GUESTSO);
        move(RI_DEPOSIT, DEPOSITO);
        move(RI_GNAME, GNAMEO);
        move(RI_LOYALTY, LOYALTYO);
        move(RI_TDESC, TDESCO);
        p_SHOW_STAY_FIELDS();
        p_SHOW_RECORD_FIELDS();
        p_SET_INPUT_ATTRIBUTES();
        p_SET_CURSOR();
        move(WS_MESSAGE, MSGLINEO);
        move(WS_RES_INPUT, CA_INPUT.part(1, WS_RES_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI02A, BI02AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI02A, BI02AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-SCREEN", ER_PARAGRAPH);
            move("SEND MAP BI02A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_SHOW_STAY_FIELDS() {
        if (eq(RI_STAY_FLAG, "Y")) {
            move(RI_NIGHTS, WS_NIGHTS_EDIT);
            move(WS_NIGHTS_EDIT, NIGHTSO);
            move(RI_RATE, WS_RATE_EDIT);
            move(WS_RATE_EDIT, RATEO);
            move(RI_DISC, WS_DISC_DIGITS);
            move(WS_DISC_EDIT, DISCO);
            move(RI_ESTIMATE, WS_TOTAL_EDIT);
            move(WS_TOTAL_EDIT, ESTIMATO);
            move(RI_ESTTAX, WS_TOTAL_EDIT);
            move(WS_TOTAL_EDIT, ESTTAXO);
        } else {
            move(SPACE, NIGHTSO, RATEO, DISCO, ESTIMATO, ESTTAXO);
        }
    }

    void p_SHOW_RECORD_FIELDS() {
        if (eq(RI_RECORD_FLAG, "Y")) {
            move(RI_STATUS, RSTATUSO);
            if (eq(RI_ROOM, ZERO)) {
                move(SPACE, ROOMO);
            } else {
                move(RI_ROOM, WS_ROOM_EDIT);
                move(WS_ROOM_EDIT, ROOMO);
            }
            move(RI_BALANCE, WS_BALANCE_EDIT);
            move(WS_BALANCE_EDIT, BALANCEO);
        } else {
            move(SPACE, RSTATUSO, ROOMO, BALANCEO);
        }
    }

    void p_SET_INPUT_ATTRIBUTES() {
        if (eq(CA_STATE, "C") || eq(RI_MODE, "D")) {
            move(AT_ASKIP_FSET, ACTIONA, RESNOA, GUESTNOA, RTYPEA, ARRIVALA, DEPARTA, GUESTSA, DEPOSITA);
        } else {
            move(AT_UNPROT_FSET, ACTIONA, RESNOA);
            if (eq(RI_MODE, SPACE)) {
                move(AT_UNPROT_FSET, GUESTNOA, RTYPEA, ARRIVALA, DEPARTA, GUESTSA, DEPOSITA);
            } else if (eq(RI_MODE, "C")) {
                move(AT_ASKIP_FSET, GUESTNOA, DEPOSITA);
                move(AT_UNPROT_FSET, RTYPEA, ARRIVALA, DEPARTA, GUESTSA);
            } else {
                move(AT_ASKIP_FSET, GUESTNOA, RTYPEA, ARRIVALA, DEPARTA, GUESTSA, DEPOSITA);
            }
        }
    }

    void p_SET_CURSOR() {
        if (eq(WS_ERROR_FIELD, "A")) {
            move(AT_UNPROT_BRT_FSET, ACTIONA);
            move(AT_CURSOR_LENGTH, ACTIONL);
        } else if (eq(WS_ERROR_FIELD, "R")) {
            move(AT_UNPROT_BRT_FSET, RESNOA);
            move(AT_CURSOR_LENGTH, RESNOL);
        } else if (eq(WS_ERROR_FIELD, "G")) {
            move(AT_UNPROT_BRT_FSET, GUESTNOA);
            move(AT_CURSOR_LENGTH, GUESTNOL);
        } else if (eq(WS_ERROR_FIELD, "T")) {
            move(AT_UNPROT_BRT_FSET, RTYPEA);
            move(AT_CURSOR_LENGTH, RTYPEL);
        } else if (eq(WS_ERROR_FIELD, "V")) {
            move(AT_UNPROT_BRT_FSET, ARRIVALA);
            move(AT_CURSOR_LENGTH, ARRIVALL);
        } else if (eq(WS_ERROR_FIELD, "D")) {
            move(AT_UNPROT_BRT_FSET, DEPARTA);
            move(AT_CURSOR_LENGTH, DEPARTL);
        } else if (eq(WS_ERROR_FIELD, "N")) {
            move(AT_UNPROT_BRT_FSET, GUESTSA);
            move(AT_CURSOR_LENGTH, GUESTSL);
        } else if (eq(WS_ERROR_FIELD, "P")) {
            move(AT_UNPROT_BRT_FSET, DEPOSITA);
            move(AT_CURSOR_LENGTH, DEPOSITL);
        } else if (eq(WS_CURSOR_FIELD, "G")) {
            move(AT_CURSOR_LENGTH, GUESTNOL);
        } else if (eq(WS_CURSOR_FIELD, "T")) {
            move(AT_CURSOR_LENGTH, RTYPEL);
        } else {
            move(AT_CURSOR_LENGTH, ACTIONL);
        }
    }

    void p_CHECK_ENTRIES() {
        p_RECEIVE_SCREEN();
        if (eq(RI_MODE, "D")) {
            p_CLEAR_SCREEN();
        } else {
            if (!eq(RI_ACTION, RI_LAST_ACTION) || !eq(RI_RESNO, RI_LAST_RESNO)) {
                p_RESTART_ACTION();
            }
            move(RI_ACTION, RI_LAST_ACTION, CA_ACTION);
            if (eq(RI_ACTION, "N")) {
                p_CHECK_NEW();
            } else if (eq(RI_ACTION, "C")) {
                if (eq(RI_MODE, "C")) {
                    p_CHECK_CHANGE();
                } else {
                    p_OPEN_CHANGE();
                }
            } else if (eq(RI_ACTION, "X")) {
                p_CHECK_CANCEL();
            } else if (eq(RI_ACTION, "I")) {
                p_INQUIRE_RESERVATION();
            } else {
                move("BI201E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("A", WS_ERROR_FIELD);
            }
            move(RI_RESNO, RI_LAST_RESNO);
            move("D", WS_SEND_MODE);
            p_SEND_SCREEN();
        }
    }

    void p_RESTART_ACTION() {
        if (!eq(RI_MODE, SPACE)) {
            move(SPACE, RI_GUESTNO, RI_TYPE, RI_ARRIVAL, RI_DEPART, RI_GUESTS, RI_DEPOSIT);
        }
        initialize(RI_SHOWN, RI_CHECKED, RI_ORIGINAL);
        move("N", RI_STAY_FLAG);
        move("N", RI_RECORD_FLAG);
        move(SPACE, RI_MODE);
        initialize(CA_COUNTERS);
    }

    void p_CHECK_NEW() {
        p_VALIDATE_NEW();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("C", CA_STATE);
            move("BI207I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_VALIDATE_NEW() {
        move(SPACE, WS_ERROR_FIELD);
        move("N", RI_STAY_FLAG);
        move("N", RI_RECORD_FLAG);
        p_CHECK_GUEST();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_ROOM_TYPE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(RTY_RATE, WS_RATE);
            move("Y", WS_LEAD_CHECK);
            p_CHECK_ARRIVAL();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_DEPARTURE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_GUESTS();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(ZERO, WS_EXCLUDE_RESNO);
            p_CHECK_AVAILABILITY();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_PRICE_STAY();
            p_CHECK_DEPOSIT();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(WS_GUEST_NO, RC_GUEST);
            move(RTY_CODE, RC_TYPE);
            move(WS_DEPOSIT, RC_DEPOSIT);
            p_KEEP_CHECKED_STAY();
            move("BIGST", CA_CNT_FILE.at(WS_SLOT_GST));
            move(RI_GUESTNO, CA_CNT_KEY.at(WS_SLOT_GST));
            move(GST_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_GST));
            move(WS_SLOT_GST, CA_COUNTER_USED);
        }
    }

    void p_OPEN_CHANGE() {
        p_FIND_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(RSV_STATUS, "B")) {
                move("C", RI_MODE);
                move(RSV_TYPE, RO_TYPE);
                move(WS_ARRIVAL_DATE, RO_ARRIVAL);
                move(WS_DEPART_DATE, RO_DEPART);
                move(RSV_GUESTS, RO_GUESTS);
                move(RSV_RATE, RO_RATE);
                move(RSV_DISC, RO_DISC);
                move("BI217I", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("T", WS_CURSOR_FIELD);
            } else {
                p_REFUSE_NOT_BOOKED();
            }
        }
    }

    void p_CHECK_CHANGE() {
        p_VALIDATE_CHANGE();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("C", CA_STATE);
            move("BI210I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_VALIDATE_CHANGE() {
        move(SPACE, WS_ERROR_FIELD);
        move(RI_RESNO, WS_RES_NO);
        move("N", RI_STAY_FLAG);
        p_CHECK_ROOM_TYPE();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(RTY_CODE, RO_TYPE)) {
                move(RO_RATE, WS_RATE);
            } else {
                move(RTY_RATE, WS_RATE);
            }
            move(RO_DISC, WS_DISC);
            move("N", WS_LEAD_CHECK);
            p_CHECK_ARRIVAL();
            if (eq(WS_ERROR_FIELD, SPACE) && !eq(WS_ARRIVAL_DATE, RO_ARRIVAL)) {
                move("Y", WS_LEAD_CHECK);
                p_CHECK_ARRIVAL();
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_DEPARTURE();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_CHECK_GUESTS();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(RTY_CODE, RO_TYPE) && eq(WS_ARRIVAL_DATE, RO_ARRIVAL) && eq(WS_DEPART_DATE, RO_DEPART) && eq(WS_GUESTS, RO_GUESTS)) {
                move("BI218E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("T", WS_ERROR_FIELD);
            }
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move(WS_RES_NO, WS_EXCLUDE_RESNO);
            p_CHECK_AVAILABILITY();
        }
        if (eq(WS_ERROR_FIELD, SPACE)) {
            p_PRICE_STAY();
            move(RTY_CODE, RC_TYPE);
            p_KEEP_CHECKED_STAY();
        }
    }

    void p_CHECK_CANCEL() {
        p_FIND_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(RSV_STATUS, "B")) {
                p_COMPUTE_CANCEL_FEE();
                move(WS_FEE, RC_FEE);
                move("C", CA_STATE);
                if (eq(WS_FEE, ZERO)) {
                    move("BI212I", ED_MSG_ID);
                    p_FORMAT_MESSAGE();
                } else {
                    move(SPACE, ED_VALUES);
                    move(WS_FEE, ED_AMOUNT);
                    p_EDIT_AMOUNT();
                    move(ED_AMOUNT_TEXT, ED_VALUE.at(1));
                    move("BI213W", ED_MSG_ID);
                    p_FORMAT_MESSAGE_VALUES();
                }
            } else {
                p_REFUSE_NOT_BOOKED();
            }
        }
    }

    void p_INQUIRE_RESERVATION() {
        p_FIND_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            move("BI216I", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_REFUSE_NOT_BOOKED() {
        move(SPACE, ED_VALUES);
        move(RI_STATUS, ED_VALUE.at(1));
        move("BI209E", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
        move("R", WS_ERROR_FIELD);
    }

    void p_FIND_RESERVATION() {
        move(SPACE, WS_ERROR_FIELD);
        move(RI_RESNO, WS_NUM_TEXT);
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
            move(WS_RES_NO, RI_RESNO, CA_RES_NO);
            p_READ_RESERVATION();
            if (eq(WS_RECORD_STATE, "G")) {
                move("BI011E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
                move("R", WS_ERROR_FIELD);
            } else {
                p_SHOW_RESERVATION();
            }
        }
    }

    void p_CHECK_GUEST() {
        move(SPACE, RI_GNAME, RI_LOYALTY);
        move(RI_GUESTNO, WS_NUM_TEXT);
        p_PARSE_NUMBER();
        if (eq(WS_NUM_FLAG, "E")) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else if (eq(WS_NUM_FLAG, "B")) {
            move("BI025E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("G", WS_ERROR_FIELD);
        } else {
            move(WS_NUM_VALUE, WS_GUEST_NO);
            move(WS_GUEST_NO, RI_GUESTNO);
            p_READ_GUEST();
            if (eq(WS_RECORD_STATE, "G")) {
                if (eq(WS_CHECK_PASS, "R")) {
                    move("BI010E", ED_MSG_ID);
                } else {
                    move("BI012E", ED_MSG_ID);
                }
                p_FORMAT_MESSAGE();
                move("G", WS_ERROR_FIELD);
            } else {
                p_SHOW_GUEST();
            }
        }
    }

    void p_CHECK_ROOM_TYPE() {
        move(SPACE, RI_TDESC);
        if (eq(RI_TYPE, SPACE)) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("T", WS_ERROR_FIELD);
        } else {
            move(RI_TYPE, RTY_CODE);
            p_READ_ROOM_TYPE();
            if (eq(WS_RECORD_STATE, "G")) {
                if (eq(WS_CHECK_PASS, "R")) {
                    move("BI010E", ED_MSG_ID);
                } else {
                    move("BI013E", ED_MSG_ID);
                }
                p_FORMAT_MESSAGE();
                move("T", WS_ERROR_FIELD);
            } else {
                move(RTY_DESC, RI_TDESC);
                move(RTY_MAXOCC, WS_MAXOCC);
            }
        }
    }

    void p_CHECK_ARRIVAL() {
        move(RI_ARRIVAL, ED_DATE_TEXT);
        move("T", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (!eq(ED_RC, 0)) {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("V", WS_ERROR_FIELD);
        } else {
            move(ED_DATE, WS_ARRIVAL_DATE);
            move(day(WS_ARRIVAL_DATE), WS_ARRIVAL_DAY);
            if (eq(WS_LEAD_CHECK, "Y")) {
                if ((cmp(WS_ARRIVAL_DAY, WS_BUSINESS_DAY) < 0)) {
                    move("BI020E", ED_MSG_ID);
                    p_FORMAT_MESSAGE();
                    move("V", WS_ERROR_FIELD);
                } else if ((cmp(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY), WS_MAX_LEAD_DAYS) > 0)) {
                    move("BI023E", ED_MSG_ID);
                    p_FORMAT_MESSAGE();
                    move("V", WS_ERROR_FIELD);
                }
            }
        }
    }

    void p_CHECK_DEPARTURE() {
        move(RI_DEPART, ED_DATE_TEXT);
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
        if (eq(RI_GUESTS, SPACE)) {
            move("BI009E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("N", WS_ERROR_FIELD);
        } else if (!digits(RI_GUESTS) || eq(RI_GUESTS, "0")) {
            move("BI024E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("N", WS_ERROR_FIELD);
        } else {
            move(RI_GUESTS, WS_GUESTS);
            if ((cmp(WS_GUESTS, WS_MAXOCC) > 0)) {
                move(SPACE, ED_VALUES);
                move(RTY_CODE, ED_VALUE.at(1));
                move(WS_MAXOCC, WS_MAXOCC_EDIT);
                move(WS_MAXOCC_EDIT, ED_VALUE.at(2));
                move("BI205E", ED_MSG_ID);
                p_FORMAT_MESSAGE_VALUES();
                move("N", WS_ERROR_FIELD);
            }
        }
    }

    void p_CHECK_AVAILABILITY() {
        move(RTY_CODE, WS_TYPE_CODE);
        p_COUNT_ROOMS_IN_SERVICE();
        p_COUNT_BOOKED_NIGHTS();
        move(WS_CAPACITY, WS_FREE_LOWEST);
        move(1, WS_NIGHT_X);
        while (!((cmp(WS_NIGHT_X, WS_NIGHTS) > 0))) {
            move(minus(WS_CAPACITY, WS_NIGHT_BOOKED.at(WS_NIGHT_X)), WS_FREE);
            if ((cmp(WS_FREE, WS_FREE_LOWEST) < 0)) {
                move(WS_FREE, WS_FREE_LOWEST);
            }
            move(plus(WS_NIGHT_X, 1), WS_NIGHT_X);
        }
        if ((cmp(WS_FREE_LOWEST, 1) < 0)) {
            move("BI206E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("T", WS_ERROR_FIELD);
        }
    }

    void p_CHECK_DEPOSIT() {
        move(RI_DEPOSIT, ED_AMOUNT_TEXT);
        move(SPACE, ED_SIGN);
        move("A", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        if (eq(ED_RC, 4)) {
            move(ZERO, WS_DEPOSIT);
        } else if (eq(ED_RC, 0)) {
            move(ED_AMOUNT, WS_DEPOSIT);
        } else {
            move(ED_MSG_LINE, WS_MESSAGE);
            move("P", WS_ERROR_FIELD);
        }
        if (eq(WS_ERROR_FIELD, SPACE) && (cmp(WS_DEPOSIT, WS_ESTIMATE) > 0)) {
            move(SPACE, ED_VALUES);
            move(WS_ESTIMATE, ED_AMOUNT);
            p_EDIT_AMOUNT();
            move(ED_AMOUNT_TEXT, ED_VALUE.at(1));
            move("BI215E", ED_MSG_ID);
            p_FORMAT_MESSAGE_VALUES();
            move("P", WS_ERROR_FIELD);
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

    void p_SHOW_GUEST() {
        move(SPACE, RI_GNAME);
        appendTo(RI_GNAME, null, trim(GST_LAST), ", ", trim(GST_FIRST));
        if (eq(GST_LOYALTY, "S")) {
            move("Silver", RI_LOYALTY);
            move(5, WS_DISC);
        } else if (eq(GST_LOYALTY, "G")) {
            move("Gold", RI_LOYALTY);
            move(10, WS_DISC);
        } else {
            move("None", RI_LOYALTY);
            move(ZERO, WS_DISC);
        }
    }

    void p_SHOW_RESERVATION() {
        move(RSV_GUEST, WS_GUEST_NO);
        move(WS_GUEST_NO, RI_GUESTNO);
        p_SHOW_GUEST();
        move(RSV_TYPE, RI_TYPE);
        move(RTY_DESC, RI_TDESC);
        move(RSV_ARRIVAL, WS_ARRIVAL_DATE, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_DATE_TEXT, RI_ARRIVAL);
        move(day(WS_ARRIVAL_DATE), WS_ARRIVAL_DAY);
        move(RSV_DEPART, WS_DEPART_DATE, ED_DATE);
        move("F", ED_FUNCTION);
        p_CALL_EDIT_SERVICES();
        move(ED_DATE_TEXT, RI_DEPART);
        move(RSV_GUESTS, WS_GUESTS);
        move(WS_GUESTS, RI_GUESTS);
        move(RSV_DEPOSIT, ED_AMOUNT);
        p_EDIT_AMOUNT();
        move(ED_AMOUNT_TEXT, RI_DEPOSIT);
        if (eq(RSV_STATUS, "B")) {
            move("Booked", RI_STATUS);
        } else if (eq(RSV_STATUS, "I")) {
            move("Checked in", RI_STATUS);
        } else if (eq(RSV_STATUS, "O")) {
            move("Checked out", RI_STATUS);
        } else if (eq(RSV_STATUS, "C")) {
            move("Canceled", RI_STATUS);
        } else {
            move("No-show", RI_STATUS);
        }
        move(RSV_ROOM, RI_ROOM);
        move(RSV_RATE, WS_RATE);
        move(RSV_DISC, WS_DISC);
        move(RSV_CHANGE_COUNT, WS_SEEN_RSV_COUNT);
        p_PRICE_STAY();
        p_READ_BALANCE();
        move("Y", RI_RECORD_FLAG);
        move("S", RI_MODE);
        move("BIRSV", CA_CNT_FILE.at(WS_SLOT_RSV));
        move(RI_RESNO, CA_CNT_KEY.at(WS_SLOT_RSV));
        move(WS_SEEN_RSV_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV));
        move(WS_SLOT_RSV, CA_COUNTER_USED);
    }

    void p_KEEP_CHECKED_STAY() {
        move(WS_ARRIVAL_DATE, RC_ARRIVAL);
        move(WS_DEPART_DATE, RC_DEPART);
        move(WS_GUESTS, RC_GUESTS);
        move(WS_RATE, RC_RATE);
        move(WS_DISC, RC_DISC);
        move(WS_ESTIMATE, RC_ESTIMATE);
        move("BIRTY", CA_CNT_FILE.at(WS_SLOT_RTY));
        move(RTY_CODE, CA_CNT_KEY.at(WS_SLOT_RTY));
        move(RTY_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RTY));
        if ((cmp(CA_COUNTER_USED, WS_SLOT_RTY) < 0)) {
            move(WS_SLOT_RTY, CA_COUNTER_USED);
        }
    }

    void p_PRICE_STAY() {
        move("ROOM", CHG_CODE);
        p_READ_CHARGE_CODE();
        move(CHG_TAXRATE, WS_ROOM_TAXRATE);
        initialize(BIVCPRIC);
        move("S", PR_FUNCTION);
        move(WS_RATE, PR_RATE);
        move(WS_DISC, PR_DISC);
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
        move(PR_TOTAL, WS_ESTIMATE, RI_ESTIMATE);
        move(PR_TAX, WS_ESTTAX, RI_ESTTAX);
        move(PR_NIGHTS, RI_NIGHTS);
        move(WS_RATE, RI_RATE);
        move(WS_DISC, RI_DISC);
        move("Y", RI_STAY_FLAG);
    }

    void p_COMPUTE_CANCEL_FEE() {
        move(minus(WS_ARRIVAL_DAY, WS_BUSINESS_DAY), WS_LEAD_DAYS);
        if (!(cmp(WS_LEAD_DAYS, WS_FREE_CANCEL_DAYS) < 0)) {
            move(ZERO, WS_FEE, PR_NET, PR_TAX);
        } else {
            move("CANX", CHG_CODE);
            p_READ_CHARGE_CODE();
            initialize(BIVCPRIC);
            move("N", PR_FUNCTION);
            move(RSV_RATE, PR_RATE);
            move(RSV_DISC, PR_DISC);
            move(CHG_TAXRATE, PR_TAXRATE);
            move(WS_ARRIVAL_DATE, PR_FROM);
            price(BIVCPRIC);
            if (!eq(PR_RC, 0)) {
                move("COMPUTE-CANCEL-FEE", ER_PARAGRAPH);
                move("CALL BIVR01", ER_COMMAND);
                move("THE PRICING ROUTINE REJECTED A FIRST NIGHT", ER_DETAIL);
                p_LEAVE_FOR_ERROR_HANDLER();
            }
            move(PR_NET, WS_FEE);
        }
    }

    void p_CONFIRM_UPDATE() {
        move("R", WS_CHECK_PASS);
        p_LOCK_CONTROL();
        if (eq(CTL_AUDIT_STATE, "R")) {
            move("BI004E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        } else {
            if (eq(CA_ACTION, "N")) {
                p_CONFIRM_NEW();
            } else if (eq(CA_ACTION, "C")) {
                p_CONFIRM_CHANGE();
            } else if (eq(CA_ACTION, "X")) {
                p_CONFIRM_CANCEL();
            } else {
                move("E", CA_STATE);
                move("BI019E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            }
        }
        move("D", WS_SEND_MODE);
        p_SEND_SCREEN();
    }

    void p_LOCK_CONTROL() {
        move(1, CTL_KEY);
        respond(read("BICTL", CTL_KEY, BICTL_REC, true), WS_RESP, WS_RESP2);
        move("LOCK-CONTROL", ER_PARAGRAPH);
        move("READ BICTL UPDATE", ER_COMMAND);
        move("BICTL", ER_FILE);
        move(CTL_KEY, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        p_SET_BUSINESS_DATE();
        move(CTL_AUDIT_STATE, CA_AUDIT_STATE);
    }

    void p_CONFIRM_NEW() {
        move("E", CA_STATE);
        move(CA_CNT_VALUE.at(WS_SLOT_GST), WS_SEEN_GST_COUNT);
        move(CA_CNT_VALUE.at(WS_SLOT_RTY), WS_SEEN_RTY_COUNT);
        p_VALIDATE_NEW();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (!eq(GST_CHANGE_COUNT, WS_SEEN_GST_COUNT) || !eq(RTY_CHANGE_COUNT, WS_SEEN_RTY_COUNT)) {
                move("BI005E", ED_MSG_ID);
                p_FORMAT_MESSAGE();
            } else {
                p_APPLY_NEW();
            }
        }
    }

    void p_APPLY_NEW() {
        move(CTL_NEXT_RESNO, WS_RES_NO);
        move(plus(CTL_NEXT_RESNO, 1), CTL_NEXT_RESNO);
        move(CTL_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, CTL_CHANGE_COUNT);
        respond(rewrite("BICTL", BICTL_REC), WS_RESP, WS_RESP2);
        move("APPLY-NEW", ER_PARAGRAPH);
        move("REWRITE BICTL", ER_COMMAND);
        move("BICTL", ER_FILE);
        move(CTL_KEY, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
        p_WRITE_RESERVATION();
        if ((cmp(RC_DEPOSIT, ZERO) > 0)) {
            p_WRITE_DEPOSIT_LINE();
        }
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        move(WS_RES_NO, RI_RESNO, RI_LAST_RESNO, CA_RES_NO);
        move("Booked", RI_STATUS);
        move(ZERO, RI_ROOM);
        p_READ_BALANCE();
        move("Y", RI_RECORD_FLAG);
        move("D", RI_MODE);
        move(SPACE, ED_VALUES);
        move(RI_RESNO, ED_VALUE.at(1));
        move(RC_ESTIMATE, ED_AMOUNT);
        p_EDIT_AMOUNT();
        move(ED_AMOUNT_TEXT, ED_VALUE.at(2));
        move("BI208I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_WRITE_RESERVATION() {
        move(SPACE, BIRSV_REC);
        initialize(BIRSV_REC);
        move(WS_RES_NO, RSV_NUMBER);
        move(RC_GUEST, RSV_GUEST);
        move(RC_TYPE, RSV_TYPE);
        p_SET_RESERVATION_DATES();
        move(RC_GUESTS, RSV_GUESTS);
        move("B", RSV_STATUS);
        move(ZERO, RSV_ROOM, RSV_POSTED_THRU);
        move(RC_RATE, RSV_RATE);
        move(RC_DISC, RSV_DISC);
        move(RC_DEPOSIT, RSV_DEPOSIT);
        move(WS_BUSINESS_DATE, RSV_BOOKED_ON);
        if ((cmp(RC_DEPOSIT, ZERO) > 0)) {
            move(2, RSV_NEXT_SEQ);
        } else {
            move(1, RSV_NEXT_SEQ);
        }
        move("N", RSV_INVOICED);
        move(ZERO, RSV_CHANGE_COUNT);
        respond(write("BIRSV", RSV_NUMBER, BIRSV_REC), WS_RESP, WS_RESP2);
        move("WRITE-RESERVATION", ER_PARAGRAPH);
        move("WRITE BIRSV", ER_COMMAND);
        move("BIRSV", ER_FILE);
        move(RSV_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
    }

    void p_WRITE_DEPOSIT_LINE() {
        move("DEPO", CHG_CODE);
        p_READ_CHARGE_CODE();
        move(1, WS_LINE_SEQ);
        move(minus(ZERO, RC_DEPOSIT), WS_LINE_AMOUNT);
        rounded(divide(times(WS_LINE_AMOUNT, CHG_TAXRATE), 100), WS_LINE_TAX);
        p_WRITE_FOLIO_LINE();
    }

    void p_CONFIRM_CHANGE() {
        move("E", CA_STATE);
        move(RI_RESNO, WS_RES_NO);
        p_READ_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_RECORD_GONE();
        } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV))) {
            p_SHOW_CHANGED_RESERVATION();
        } else {
            move(CA_CNT_VALUE.at(WS_SLOT_RTY), WS_SEEN_RTY_COUNT);
            p_VALIDATE_CHANGE();
            if (eq(WS_ERROR_FIELD, SPACE)) {
                if (!eq(RTY_CHANGE_COUNT, WS_SEEN_RTY_COUNT)) {
                    move("BI005E", ED_MSG_ID);
                    p_FORMAT_MESSAGE();
                } else {
                    p_LOCK_RESERVATION();
                    if (eq(WS_RECORD_STATE, "G")) {
                        p_SHOW_RECORD_GONE();
                    } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV))) {
                        p_UNLOCK_RESERVATION();
                        p_SHOW_CHANGED_RESERVATION();
                    } else {
                        p_APPLY_CHANGE();
                    }
                }
            }
        }
    }

    void p_APPLY_CHANGE() {
        move(RC_TYPE, RSV_TYPE);
        p_SET_RESERVATION_DATES();
        move(RC_GUESTS, RSV_GUESTS);
        move(RC_RATE, RSV_RATE);
        move(RSV_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, RSV_CHANGE_COUNT);
        p_REWRITE_RESERVATION();
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        p_REREAD_RESERVATION();
        move(SPACE, ED_VALUES);
        move(RI_RESNO, ED_VALUE.at(1));
        move("BI211I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_CONFIRM_CANCEL() {
        move("E", CA_STATE);
        p_LOCK_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_RECORD_GONE();
        } else if (!eq(RSV_CHANGE_COUNT, CA_CNT_VALUE.at(WS_SLOT_RSV))) {
            p_UNLOCK_RESERVATION();
            p_SHOW_CHANGED_RESERVATION();
        } else if (!eq(RSV_STATUS, "B")) {
            p_UNLOCK_RESERVATION();
            p_REREAD_RESERVATION();
            p_REFUSE_NOT_BOOKED();
        } else {
            p_APPLY_CANCEL();
        }
    }

    void p_APPLY_CANCEL() {
        move(RSV_ARRIVAL, WS_ARRIVAL_DATE);
        move(day(WS_ARRIVAL_DATE), WS_ARRIVAL_DAY);
        p_COMPUTE_CANCEL_FEE();
        move(RSV_NEXT_SEQ, WS_LINE_SEQ);
        if ((cmp(WS_FEE, ZERO) > 0)) {
            move(plus(RSV_NEXT_SEQ, 1), RSV_NEXT_SEQ);
        }
        move("C", RSV_STATUS);
        move(RSV_CHANGE_COUNT, WS_OLD_COUNT);
        p_NEXT_COUNT();
        move(WS_NEW_COUNT, RSV_CHANGE_COUNT);
        p_REWRITE_RESERVATION();
        if ((cmp(WS_FEE, ZERO) > 0)) {
            move(PR_NET, WS_LINE_AMOUNT);
            move(PR_TAX, WS_LINE_TAX);
            p_WRITE_FOLIO_LINE();
        }
        p_WRITE_AUDIT();
        p_COMMIT_UPDATE();
        p_REREAD_RESERVATION();
        move(SPACE, ED_VALUES);
        move(RI_RESNO, ED_VALUE.at(1));
        move(RI_BALANCE, ED_AMOUNT);
        p_EDIT_AMOUNT();
        move(ED_AMOUNT_TEXT, ED_VALUE.at(2));
        move("BI214I", ED_MSG_ID);
        p_FORMAT_MESSAGE_VALUES();
    }

    void p_REWRITE_RESERVATION() {
        respond(rewrite("BIRSV", BIRSV_REC), WS_RESP, WS_RESP2);
        move("REWRITE-RESERVATION", ER_PARAGRAPH);
        move("REWRITE BIRSV", ER_COMMAND);
        move("BIRSV", ER_FILE);
        move(RSV_NUMBER, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
    }

    void p_SHOW_CHANGED_RESERVATION() {
        p_REREAD_RESERVATION();
        if (eq(WS_ERROR_FIELD, SPACE)) {
            if (eq(CA_ACTION, "C") && eq(RSV_STATUS, "B")) {
                move("C", RI_MODE);
                move(RSV_TYPE, RO_TYPE);
                move(WS_ARRIVAL_DATE, RO_ARRIVAL);
                move(WS_DEPART_DATE, RO_DEPART);
                move(RSV_GUESTS, RO_GUESTS);
                move(RSV_RATE, RO_RATE);
                move(RSV_DISC, RO_DISC);
            }
            move("BI005E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
    }

    void p_SHOW_RECORD_GONE() {
        move(SPACE, RI_GUESTNO, RI_TYPE, RI_ARRIVAL, RI_DEPART, RI_GUESTS, RI_DEPOSIT);
        initialize(RI_SHOWN, RI_CHECKED, RI_ORIGINAL);
        move("N", RI_STAY_FLAG);
        move("N", RI_RECORD_FLAG);
        move(SPACE, RI_MODE);
        initialize(CA_COUNTERS);
        move("BI010E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
    }

    void p_REREAD_RESERVATION() {
        move(SPACE, WS_ERROR_FIELD);
        move(RI_RESNO, WS_RES_NO);
        p_READ_RESERVATION();
        if (eq(WS_RECORD_STATE, "G")) {
            p_SHOW_RECORD_GONE();
            move("R", WS_ERROR_FIELD);
        } else {
            p_SHOW_RESERVATION();
        }
    }

    void p_SET_RESERVATION_DATES() {
        move(RC_ARRIVAL, RSV_ARRIVAL, RSV_P2_ARRIVAL);
        move(RC_DEPART, RSV_DEPART);
        move(RSV_NUMBER, RSV_P2_NUMBER);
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
        move(CA_ACTION, AU_ACTION);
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

    void p_UPDATES_ON_HOLD() {
        respond(sync(true), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("UPDATES-ON-HOLD", ER_PARAGRAPH);
            move("SYNCPOINT ROLLBACK", ER_COMMAND);
            p_CICS_FAILURE();
        }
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
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-RESERVATION", ER_PARAGRAPH);
            move("READ BIRSV", ER_COMMAND);
            move("BIRSV", ER_FILE);
            move(RSV_NUMBER, ER_RIDFLD);
            p_FILE_FAILURE();
        }
        if (eq(WS_RECORD_STATE, "F")) {
            move(RSV_GUEST, WS_GUEST_NO);
            p_READ_GUEST();
            if (eq(WS_RECORD_STATE, "F")) {
                move(RSV_TYPE, RTY_CODE);
                p_READ_ROOM_TYPE();
            }
            if (eq(WS_RECORD_STATE, "G")) {
                move("READ-RESERVATION", ER_PARAGRAPH);
                move("READ BIGST OR BIRTY", ER_COMMAND);
                move("BIRSV", ER_FILE);
                move(RSV_NUMBER, ER_RIDFLD);
                move("GUEST OR ROOM TYPE OF RESERVATION IS MISSING", ER_DETAIL);
                p_LEAVE_FOR_ERROR_HANDLER();
            }
        }
    }

    void p_LOCK_RESERVATION() {
        move(RI_RESNO, WS_RES_NO);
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

    void p_UNLOCK_RESERVATION() {
        respond(unlock("BIRSV"), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("UNLOCK-RESERVATION", ER_PARAGRAPH);
            move("UNLOCK BIRSV", ER_COMMAND);
            move("BIRSV", ER_FILE);
            move(RSV_NUMBER, ER_RIDFLD);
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

    void p_READ_ROOM_TYPE() {
        respond(read("BIRTY", RTY_CODE, BIRTY_REC, false), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move("F", WS_RECORD_STATE);
        } else if (eq(WS_RESP, NOTFND)) {
            move("G", WS_RECORD_STATE);
        } else {
            move("READ-ROOM-TYPE", ER_PARAGRAPH);
            move("READ BIRTY", ER_COMMAND);
            move("BIRTY", ER_FILE);
            move(RTY_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_READ_CHARGE_CODE() {
        respond(read("BICHG", CHG_CODE, BICHG_REC, false), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("READ-CHARGE-CODE", ER_PARAGRAPH);
            move("READ BICHG", ER_COMMAND);
            move("BICHG", ER_FILE);
            move(CHG_CODE, ER_RIDFLD);
            p_FILE_FAILURE();
        }
    }

    void p_READ_BALANCE() {
        move(ZERO, WS_BALANCE_SUM);
        move(WS_RES_NO, WS_FOL_RESNO);
        move(ZERO, WS_FOL_SEQ);
        respond(beginBrowse("BIFOL", WS_FOL_KEY, WS_FOL_RESNO.len), WS_RESP, WS_RESP2);
        move("READ-BALANCE", ER_PARAGRAPH);
        move("BIFOL", ER_FILE);
        move(WS_FOL_KEY, ER_RIDFLD);
        if (eq(WS_RESP, NORMAL)) {
            move("Y", WS_BROWSE_OPEN);
            move("N", WS_BROWSE_END);
        } else if (eq(WS_RESP, NOTFND)) {
            move("N", WS_BROWSE_OPEN);
            move("Y", WS_BROWSE_END);
        } else {
            move("STARTBR BIFOL", ER_COMMAND);
            p_FILE_FAILURE();
        }
        while (!(eq(WS_BROWSE_END, "Y"))) {
            respond(fetch("BIFOL", WS_FOL_KEY, BIFOL_REC, false), WS_RESP, WS_RESP2);
            if (eq(WS_RESP, NORMAL)) {
                if (eq(FOL_RESNO, WS_RES_NO)) {
                    move(plus(WS_BALANCE_SUM, plus(FOL_AMOUNT, FOL_TAX)), WS_BALANCE_SUM);
                } else {
                    move("Y", WS_BROWSE_END);
                }
            } else if (eq(WS_RESP, ENDFILE)) {
                move("Y", WS_BROWSE_END);
            } else {
                move("READNEXT BIFOL", ER_COMMAND);
                p_FILE_FAILURE();
            }
        }
        if (eq(WS_BROWSE_OPEN, "Y")) {
            move("BIFOL", WS_BROWSE_FILE);
            p_END_BROWSE();
        }
        move(WS_BALANCE_SUM, RI_BALANCE);
    }

    void p_WRITE_FOLIO_LINE() {
        move(SPACE, BIFOL_REC);
        move(WS_RES_NO, FOL_RESNO);
        move(WS_LINE_SEQ, FOL_SEQ);
        move(WS_BUSINESS_DATE, FOL_DATE);
        move(CHG_CODE, FOL_CODE);
        move(CHG_DESC, FOL_DESC);
        move(WS_LINE_AMOUNT, FOL_AMOUNT);
        move(WS_LINE_TAX, FOL_TAX);
        move(ZERO, FOL_CHANGE_COUNT);
        respond(write("BIFOL", FOL_KEY, BIFOL_REC), WS_RESP, WS_RESP2);
        move("WRITE-FOLIO-LINE", ER_PARAGRAPH);
        move("WRITE BIFOL", ER_COMMAND);
        move("BIFOL", ER_FILE);
        move(FOL_KEY, ER_RIDFLD);
        p_CHECK_UPDATE_RESP();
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
        move(date(minus(WS_ARRIVAL_DAY, 13)), WS_P3_ARRIVAL);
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
        if ((eq(RSV_STATUS, "B") || eq(RSV_STATUS, "I")) && !eq(RSV_NUMBER, WS_EXCLUDE_RESNO)) {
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
