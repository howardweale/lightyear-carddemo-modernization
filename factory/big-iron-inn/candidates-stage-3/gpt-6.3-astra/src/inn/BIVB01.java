package inn;

// Two-pass seed validation and initial load.
final class BIVB01 extends Batch {
    final Field PARM_RECORD = field(0, 80, "X", 0);
    final Field LOG_RECORD = field(80, 100, "X", 0);
    final Field CTL_SEED_REC = field(180, 30, "X", 0);
    final Field RTY_SEED_REC = field(210, 44, "X", 0);
    final Field ROM_SEED_REC = field(254, 16, "X", 0);
    final Field GST_SEED_REC = field(270, 200, "X", 0);
    final Field RSV_SEED_REC = field(470, 79, "X", 0);
    final Field FOL_SEED_REC = field(549, 74, "X", 0);
    final Field CHG_SEED_REC = field(623, 40, "X", 0);
    final Field BICTL_REC = field(663, 40, "X", 0);
    final Field CTL_KEY = field(663, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(664, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(672, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(679, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(685, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(686, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(687, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(694, 4, "P7", 0);
    final Field BIRTY_REC = field(703, 48, "X", 0);
    final Field RTY_CODE = field(703, 3, "X", 0);
    final Field RTY_DESC = field(706, 30, "X", 0);
    final Field RTY_BEDS = field(736, 1, "D1", 0);
    final Field RTY_MAXOCC = field(737, 1, "D1", 0);
    final Field RTY_RATE = field(738, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(742, 4, "P7", 0);
    final Field BIROM_REC = field(751, 24, "X", 0);
    final Field ROM_NUMBER = field(751, 3, "D3", 0);
    final Field ROM_P1_KEY = field(754, 6, "X", 0);
    final Field ROM_TYPE = field(754, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(757, 3, "D3", 0);
    final Field ROM_FLOOR = field(760, 1, "D1", 0);
    final Field ROM_STATUS = field(761, 1, "X", 0);
    final Field ROM_HKEEP = field(762, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(763, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(770, 4, "P7", 0);
    final Field BIGST_REC = field(775, 208, "X", 0);
    final Field GST_NUMBER = field(775, 6, "D6", 0);
    final Field GST_LAST = field(781, 25, "X", 0);
    final Field GST_FIRST = field(806, 20, "X", 0);
    final Field GST_ADDR1 = field(826, 30, "X", 0);
    final Field GST_ADDR2 = field(856, 30, "X", 0);
    final Field GST_CITY = field(886, 20, "X", 0);
    final Field GST_POSTAL = field(906, 10, "X", 0);
    final Field GST_COUNTRY = field(916, 2, "X", 0);
    final Field GST_PHONE = field(918, 16, "X", 0);
    final Field GST_EMAIL = field(934, 40, "X", 0);
    final Field GST_LOYALTY = field(974, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(975, 4, "P7", 0);
    final Field BIRSV_REC = field(983, 96, "X", 0);
    final Field RSV_NUMBER = field(983, 7, "D7", 0);
    final Field RSV_P3_KEY = field(990, 11, "X", 0);
    final Field RSV_TYPE = field(990, 3, "X", 0);
    final Field RSV_ARRIVAL = field(993, 8, "D8", 0);
    final Field RSV_P1_KEY = field(1001, 21, "X", 0);
    final Field RSV_GUEST = field(1001, 6, "D6", 0);
    final Field RSV_P2_KEY = field(1007, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(1007, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(1015, 7, "D7", 0);
    final Field RSV_DEPART = field(1022, 8, "D8", 0);
    final Field RSV_GUESTS = field(1030, 1, "D1", 0);
    final Field RSV_STATUS = field(1031, 1, "X", 0);
    final Field RSV_ROOM = field(1032, 3, "D3", 0);
    final Field RSV_RATE = field(1035, 4, "P7sv2", 0);
    final Field RSV_DISC = field(1039, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(1041, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(1046, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(1054, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(1062, 3, "D3", 0);
    final Field RSV_INVOICED = field(1065, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(1066, 4, "P7", 0);
    final Field BIFOL_REC = field(1079, 80, "X", 0);
    final Field FOL_KEY = field(1079, 10, "X", 0);
    final Field FOL_RESNO = field(1079, 7, "D7", 0);
    final Field FOL_SEQ = field(1086, 3, "D3", 0);
    final Field FOL_DATE = field(1089, 8, "D8", 0);
    final Field FOL_CODE = field(1097, 4, "X", 0);
    final Field FOL_DESC = field(1101, 30, "X", 0);
    final Field FOL_AMOUNT = field(1131, 5, "P9sv2", 0);
    final Field FOL_TAX = field(1136, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(1141, 4, "P7", 0);
    final Field BICHG_REC = field(1159, 48, "X", 0);
    final Field CHG_CODE = field(1159, 4, "X", 0);
    final Field CHG_DESC = field(1163, 30, "X", 0);
    final Field CHG_KIND = field(1193, 1, "X", 0);
    final Field CHG_TAXRATE = field(1194, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(1197, 4, "P7", 0);
    final Field WS_STATUS_CODES = field(1207, 6, "X", 0);
    final Field WS_PARM_STATUS = field(1207, 2, "X", 0);
    final Field WS_LOG_STATUS = field(1209, 2, "X", 0);
    final Field WS_SEED_STATUS = field(1211, 2, "X", 0);
    final Field WS_FLAGS = field(1213, 7, "X", 0);
    final Field WS_STOP_FLAG = field(1213, 1, "X", 0);
    final Field WS_EOF_FLAG = field(1214, 1, "X", 0);
    final Field WS_FOUND_FLAG = field(1215, 1, "X", 0);
    final Field WS_DATE_FLAG = field(1216, 1, "X", 0);
    final Field WS_ZERO_DATE_FLAG = field(1217, 1, "X", 0);
    final Field WS_CTL_FLAG = field(1218, 1, "X", 0);
    final Field WS_BUSDATE_FLAG = field(1219, 1, "X", 0);
    final Field WS_RC = field(1220, 2, "D2", 0);
    final Field WS_ERRORS = field(1222, 7, "D7", 0);
    final Field WS_RECORD_NO = field(1229, 7, "D7", 0);
    final Field WS_REASON = field(1236, 20, "X", 0);
    final Field WS_NEXT_RESNO = field(1256, 7, "D7", 0);
    final Field WS_NEXT_GUESTNO = field(1263, 6, "D6", 0);
    final Field WS_KEY = field(1269, 10, "X", 0);
    final Field WS_PREV_KEY = field(1279, 10, "X", 0);
    final Field WS_COUNTS = field(1289, 49, "X", 0);
    final Field WS_COUNT = field(1289, 7, "D7", 7);
    final Field WS_FILE_NAMES = field(1338, 84, "X", 0);
    final Field WS_FILE_TABLE = field(1338, 84, "X", 0);
    final Field WS_FILE_NAME = field(1338, 12, "X", 12);
    final Field WS_FILE_NO = field(1422, 2, "D2", 0);
    final Field WS_EDIT_WORK = field(1424, 30, "X", 0);
    final Field WS_NUMBER_EDITED = field(1424, 7, "ZZZZZZ9", 0);
    final Field WS_LEADING = field(1431, 3, "D3", 0);
    final Field WS_NUMBER_TEXT = field(1434, 20, "X", 0);
    final Field WS_PARM_WORK = field(1454, 297, "X", 0);
    final Field WS_PARM_TEXT = field(1454, 80, "X", 0);
    final Field WS_PARM_INNER = field(1534, 80, "X", 0);
    final Field WS_PARM_LEN = field(1614, 3, "D3", 0);
    final Field WS_PARM_PTR = field(1617, 3, "D3", 0);
    final Field WS_TRAILING = field(1620, 3, "D3", 0);
    final Field WS_ITEM = field(1623, 80, "X", 0);
    final Field WS_KEYWORD = field(1703, 20, "X", 0);
    final Field WS_KEY_VALUE = field(1723, 20, "X", 0);
    final Field WS_BUSDATE = field(1743, 8, "X", 0);
    final Field WS_CHECK_DATE = field(1751, 8, "X", 0);
    final Field WS_CHECK_DATE_N = field(1751, 8, "D8", 0);
    final Field WS_AMOUNT = field(1759, 5, "P9sv2", 0);
    final Field WS_RTY_COUNT = field(1764, 3, "D3", 0);
    final Field WS_RTY_TABLE = field(1767, 800, "X", 0);
    final Field WS_RTY_ENTRY = field(1767, 4, "X", 4);
    final Field WS_RTY_KEY = field(1767, 3, "X", 4);
    final Field WS_RTY_MAXOCC = field(1770, 1, "D1", 4);
    final Field WS_CHG_COUNT = field(2567, 3, "D3", 0);
    final Field WS_CHG_TABLE = field(2570, 800, "X", 0);
    final Field WS_CHG_ENTRY = field(2570, 4, "X", 4);
    final Field WS_CHG_KEY = field(2570, 4, "X", 4);
    final Field WS_ROM_TABLE = field(3370, 18981, "X", 0);
    final Field WS_ROM_ENTRY = field(3370, 19, "X", 19);
    final Field WS_ROM_PRESENT = field(3370, 1, "X", 19);
    final Field WS_ROM_REJECTED = field(3371, 1, "X", 19);
    final Field WS_ROM_TYPE = field(3372, 3, "X", 19);
    final Field WS_ROM_OCCUPIED_BY = field(3375, 7, "D7", 19);
    final Field WS_ROM_RECORD_NO = field(3382, 7, "D7", 19);
    final Field WS_ROOM_NO = field(22351, 3, "D3", 0);
    final Field WS_ROOM_IX = field(22354, 4, "D4", 0);
    final Field WS_GST_COUNT = field(22358, 4, "D4", 0);
    final Field WS_GST_TABLE = field(22362, 59994, "X", 0);
    final Field WS_GST_ENTRY = field(22362, 6, "X", 6);
    final Field WS_GST_KEY = field(22362, 6, "D6", 6);
    final Field WS_RSV_COUNT = field(82356, 4, "D4", 0);
    final Field WS_RSV_TABLE = field(82360, 139986, "X", 0);
    final Field WS_RSV_ENTRY = field(82360, 14, "X", 14);
    final Field WS_RSV_KEY = field(82360, 7, "D7", 14);
    final Field WS_RSV_STATUS = field(82367, 1, "X", 14);
    final Field WS_RSV_ROOM = field(82368, 3, "D3", 14);
    final Field WS_RSV_NEXT_SEQ = field(82371, 3, "D3", 14);
    final Field WS_FIND_RSV = field(222346, 7, "D7", 0);
    final Field WS_FILE_DETAIL = field(222353, 48, "X", 0);
    final Field WS_VSAM_STATUS = field(222365, 2, "X", 0);
    final Field WS_VSAM_WHERE = field(222371, 30, "X", 0);
    final Field SQ_CTL_REC = field(222401, 30, "X", 0);
    final Field SQ_CTL_BUS_DATE = field(222401, 8, "D8", 0);
    final Field SQ_CTL_NEXT_RESNO = field(222409, 7, "D7", 0);
    final Field SQ_CTL_NEXT_GUESTNO = field(222416, 6, "D6", 0);
    final Field SQ_CTL_AUDIT_STATE = field(222422, 1, "X", 0);
    final Field SQ_CTL_AUDIT_PHASE = field(222423, 1, "D1", 0);
    final Field SQ_CTL_AUDIT_LASTKEY = field(222424, 7, "D7", 0);
    final Field SQ_RTY_REC = field(222431, 44, "X", 0);
    final Field SQ_RTY_CODE = field(222431, 3, "X", 0);
    final Field SQ_RTY_DESC = field(222434, 30, "X", 0);
    final Field SQ_RTY_BEDS = field(222464, 1, "D1", 0);
    final Field SQ_RTY_MAXOCC = field(222465, 1, "D1", 0);
    final Field SQ_RTY_RATE = field(222466, 9, "X", 0);
    final Field SQ_RTY_RATE_E = field(222466, 9, "+99999.99", 0);
    final Field SQ_RTY_RATE_P = field(222466, 9, "X", 0);
    final Field SQ_RTY_RATE_SIGN = field(222466, 1, "X", 0);
    final Field SQ_RTY_RATE_INT = field(222467, 5, "D5", 0);
    final Field SQ_RTY_RATE_POINT = field(222472, 1, "X", 0);
    final Field SQ_RTY_RATE_DEC = field(222473, 2, "D2", 0);
    final Field SQ_ROM_REC = field(222475, 16, "X", 0);
    final Field SQ_ROM_NUMBER = field(222475, 3, "D3", 0);
    final Field SQ_ROM_TYPE = field(222478, 3, "X", 0);
    final Field SQ_ROM_FLOOR = field(222481, 1, "D1", 0);
    final Field SQ_ROM_STATUS = field(222482, 1, "X", 0);
    final Field SQ_ROM_HKEEP = field(222483, 1, "X", 0);
    final Field SQ_ROM_OCCUPIED_BY = field(222484, 7, "D7", 0);
    final Field SQ_GST_REC = field(222491, 200, "X", 0);
    final Field SQ_GST_NUMBER = field(222491, 6, "D6", 0);
    final Field SQ_GST_LAST = field(222497, 25, "X", 0);
    final Field SQ_GST_FIRST = field(222522, 20, "X", 0);
    final Field SQ_GST_ADDR1 = field(222542, 30, "X", 0);
    final Field SQ_GST_ADDR2 = field(222572, 30, "X", 0);
    final Field SQ_GST_CITY = field(222602, 20, "X", 0);
    final Field SQ_GST_POSTAL = field(222622, 10, "X", 0);
    final Field SQ_GST_COUNTRY = field(222632, 2, "X", 0);
    final Field SQ_GST_PHONE = field(222634, 16, "X", 0);
    final Field SQ_GST_EMAIL = field(222650, 40, "X", 0);
    final Field SQ_GST_LOYALTY = field(222690, 1, "X", 0);
    final Field SQ_RSV_REC = field(222691, 79, "X", 0);
    final Field SQ_RSV_NUMBER = field(222691, 7, "D7", 0);
    final Field SQ_RSV_GUEST = field(222698, 6, "D6", 0);
    final Field SQ_RSV_TYPE = field(222704, 3, "X", 0);
    final Field SQ_RSV_ARRIVAL = field(222707, 8, "D8", 0);
    final Field SQ_RSV_DEPART = field(222715, 8, "D8", 0);
    final Field SQ_RSV_GUESTS = field(222723, 1, "D1", 0);
    final Field SQ_RSV_STATUS = field(222724, 1, "X", 0);
    final Field SQ_RSV_ROOM = field(222725, 3, "D3", 0);
    final Field SQ_RSV_RATE = field(222728, 9, "X", 0);
    final Field SQ_RSV_RATE_E = field(222728, 9, "+99999.99", 0);
    final Field SQ_RSV_RATE_P = field(222728, 9, "X", 0);
    final Field SQ_RSV_RATE_SIGN = field(222728, 1, "X", 0);
    final Field SQ_RSV_RATE_INT = field(222729, 5, "D5", 0);
    final Field SQ_RSV_RATE_POINT = field(222734, 1, "X", 0);
    final Field SQ_RSV_RATE_DEC = field(222735, 2, "D2", 0);
    final Field SQ_RSV_DISC = field(222737, 2, "D2", 0);
    final Field SQ_RSV_DEPOSIT = field(222739, 11, "X", 0);
    final Field SQ_RSV_DEPOSIT_E = field(222739, 11, "+9999999.99", 0);
    final Field SQ_RSV_DEPOSIT_P = field(222739, 11, "X", 0);
    final Field SQ_RSV_DEPOSIT_SIGN = field(222739, 1, "X", 0);
    final Field SQ_RSV_DEPOSIT_INT = field(222740, 7, "D7", 0);
    final Field SQ_RSV_DEPOSIT_POINT = field(222747, 1, "X", 0);
    final Field SQ_RSV_DEPOSIT_DEC = field(222748, 2, "D2", 0);
    final Field SQ_RSV_POSTED_THRU = field(222750, 8, "D8", 0);
    final Field SQ_RSV_BOOKED_ON = field(222758, 8, "D8", 0);
    final Field SQ_RSV_NEXT_SEQ = field(222766, 3, "D3", 0);
    final Field SQ_RSV_INVOICED = field(222769, 1, "X", 0);
    final Field SQ_FOL_REC = field(222770, 74, "X", 0);
    final Field SQ_FOL_RESNO = field(222770, 7, "D7", 0);
    final Field SQ_FOL_SEQ = field(222777, 3, "D3", 0);
    final Field SQ_FOL_DATE = field(222780, 8, "D8", 0);
    final Field SQ_FOL_CODE = field(222788, 4, "X", 0);
    final Field SQ_FOL_DESC = field(222792, 30, "X", 0);
    final Field SQ_FOL_AMOUNT = field(222822, 11, "X", 0);
    final Field SQ_FOL_AMOUNT_E = field(222822, 11, "+9999999.99", 0);
    final Field SQ_FOL_AMOUNT_P = field(222822, 11, "X", 0);
    final Field SQ_FOL_AMOUNT_SIGN = field(222822, 1, "X", 0);
    final Field SQ_FOL_AMOUNT_INT = field(222823, 7, "D7", 0);
    final Field SQ_FOL_AMOUNT_POINT = field(222830, 1, "X", 0);
    final Field SQ_FOL_AMOUNT_DEC = field(222831, 2, "D2", 0);
    final Field SQ_FOL_TAX = field(222833, 11, "X", 0);
    final Field SQ_FOL_TAX_E = field(222833, 11, "+9999999.99", 0);
    final Field SQ_FOL_TAX_P = field(222833, 11, "X", 0);
    final Field SQ_FOL_TAX_SIGN = field(222833, 1, "X", 0);
    final Field SQ_FOL_TAX_INT = field(222834, 7, "D7", 0);
    final Field SQ_FOL_TAX_POINT = field(222841, 1, "X", 0);
    final Field SQ_FOL_TAX_DEC = field(222842, 2, "D2", 0);
    final Field SQ_CHG_REC = field(222844, 40, "X", 0);
    final Field SQ_CHG_CODE = field(222844, 4, "X", 0);
    final Field SQ_CHG_DESC = field(222848, 30, "X", 0);
    final Field SQ_CHG_KIND = field(222878, 1, "X", 0);
    final Field SQ_CHG_TAXRATE = field(222879, 5, "X", 0);
    final Field SQ_CHG_TAXRATE_E = field(222879, 5, "99.99", 0);
    final Field SQ_CHG_TAXRATE_P = field(222879, 5, "X", 0);
    final Field SQ_CHG_TAXRATE_INT = field(222879, 2, "D2", 0);
    final Field SQ_CHG_TAXRATE_POINT = field(222881, 1, "X", 0);
    final Field SQ_CHG_TAXRATE_DEC = field(222882, 2, "D2", 0);
    final Field BIVCEDIT = field(222884, 225, "X", 0);
    final Field ED_INPUT = field(222884, 88, "X", 0);
    final Field ED_FUNCTION = field(222884, 1, "X", 0);
    final Field ED_SIGN = field(222885, 1, "X", 0);
    final Field ED_MSG_ID = field(222886, 6, "X", 0);
    final Field ED_VALUES = field(222892, 80, "X", 0);
    final Field ED_VALUE = field(222892, 20, "X", 20);
    final Field ED_FIELDS = field(222972, 35, "X", 0);
    final Field ED_DATE_TEXT = field(222972, 10, "X", 0);
    final Field ED_DATE = field(222982, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(222990, 12, "X", 0);
    final Field ED_AMOUNT = field(223002, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(223007, 102, "X", 0);
    final Field ED_MSG_LINE = field(223007, 100, "X", 0);
    final Field ED_RC = field(223107, 2, "D2", 0);
    final Field RETURN_CODE = field(223109, 4, "D4", 0);
    final Field SORT_RETURN = field(223113, 4, "D4", 0);
    final Field WS_RTY_X = field(223117, 6, "D6", 0);
    final Field WS_CHG_X = field(223123, 6, "D6", 0);
    final Field WS_GST_X = field(223129, 6, "D6", 0);
    final Field WS_RSV_X = field(223135, 6, "D6", 0);
    final DD dd_PARM_FILE = new DD("BIPARM", PARM_RECORD, WS_PARM_STATUS);
    final DD dd_LOG_FILE = new DD("JOBLOG", LOG_RECORD, WS_LOG_STATUS);
    final DD dd_CTL_SEED = new DD("SEEDCTL", CTL_SEED_REC, WS_SEED_STATUS);
    final DD dd_RTY_SEED = new DD("SEEDRTY", RTY_SEED_REC, WS_SEED_STATUS);
    final DD dd_ROM_SEED = new DD("SEEDROM", ROM_SEED_REC, WS_SEED_STATUS);
    final DD dd_GST_SEED = new DD("SEEDGST", GST_SEED_REC, WS_SEED_STATUS);
    final DD dd_RSV_SEED = new DD("SEEDRSV", RSV_SEED_REC, WS_SEED_STATUS);
    final DD dd_FOL_SEED = new DD("SEEDFOL", FOL_SEED_REC, WS_SEED_STATUS);
    final DD dd_CHG_SEED = new DD("SEEDCHG", CHG_SEED_REC, WS_SEED_STATUS);
    final DD dd_BICTL_FILE = new DD("BICTL", BICTL_REC, WS_VSAM_STATUS);
    final DD dd_BIRTY_FILE = new DD("BIRTY", BIRTY_REC, WS_VSAM_STATUS);
    final DD dd_BIROM_FILE = new DD("BIROM", BIROM_REC, WS_VSAM_STATUS);
    final DD dd_BIGST_FILE = new DD("BIGST", BIGST_REC, WS_VSAM_STATUS);
    final DD dd_BIRSV_FILE = new DD("BIRSV", BIRSV_REC, WS_VSAM_STATUS);
    final DD dd_BIFOL_FILE = new DD("BIFOL", BIFOL_REC, WS_VSAM_STATUS);
    final DD dd_BICHG_FILE = new DD("BICHG", BICHG_REC, WS_VSAM_STATUS);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVB01() {
        super(223141);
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
        zeros(FOL_RESNO, 1);
        zeros(FOL_SEQ, 1);
        zeros(FOL_DATE, 1);
        zeros(FOL_AMOUNT, 1);
        zeros(FOL_TAX, 1);
        zeros(FOL_CHANGE_COUNT, 1);
        zeros(CHG_TAXRATE, 1);
        zeros(CHG_CHANGE_COUNT, 1);
        zeros(WS_RC, 1);
        zeros(WS_ERRORS, 1);
        zeros(WS_RECORD_NO, 1);
        zeros(WS_NEXT_RESNO, 1);
        zeros(WS_NEXT_GUESTNO, 1);
        zeros(WS_COUNT, 7);
        zeros(WS_FILE_NO, 1);
        zeros(WS_NUMBER_EDITED, 1);
        zeros(WS_LEADING, 1);
        zeros(WS_PARM_LEN, 1);
        zeros(WS_PARM_PTR, 1);
        zeros(WS_TRAILING, 1);
        zeros(WS_AMOUNT, 1);
        zeros(WS_RTY_COUNT, 1);
        zeros(WS_RTY_MAXOCC, 200);
        zeros(WS_CHG_COUNT, 1);
        zeros(WS_ROM_OCCUPIED_BY, 999);
        zeros(WS_ROM_RECORD_NO, 999);
        zeros(WS_ROOM_NO, 1);
        zeros(WS_ROOM_IX, 1);
        zeros(WS_GST_COUNT, 1);
        zeros(WS_GST_KEY, 9999);
        zeros(WS_RSV_COUNT, 1);
        zeros(WS_RSV_KEY, 9999);
        zeros(WS_RSV_ROOM, 9999);
        zeros(WS_RSV_NEXT_SEQ, 9999);
        zeros(WS_FIND_RSV, 1);
        zeros(SQ_CTL_BUS_DATE, 1);
        zeros(SQ_CTL_NEXT_RESNO, 1);
        zeros(SQ_CTL_NEXT_GUESTNO, 1);
        zeros(SQ_CTL_AUDIT_PHASE, 1);
        zeros(SQ_CTL_AUDIT_LASTKEY, 1);
        zeros(SQ_RTY_BEDS, 1);
        zeros(SQ_RTY_MAXOCC, 1);
        zeros(SQ_ROM_NUMBER, 1);
        zeros(SQ_ROM_FLOOR, 1);
        zeros(SQ_ROM_OCCUPIED_BY, 1);
        zeros(SQ_GST_NUMBER, 1);
        zeros(SQ_RSV_NUMBER, 1);
        zeros(SQ_RSV_GUEST, 1);
        zeros(SQ_RSV_ARRIVAL, 1);
        zeros(SQ_RSV_DEPART, 1);
        zeros(SQ_RSV_GUESTS, 1);
        zeros(SQ_RSV_ROOM, 1);
        zeros(SQ_RSV_DISC, 1);
        zeros(SQ_RSV_POSTED_THRU, 1);
        zeros(SQ_RSV_BOOKED_ON, 1);
        zeros(SQ_RSV_NEXT_SEQ, 1);
        zeros(SQ_FOL_RESNO, 1);
        zeros(SQ_FOL_SEQ, 1);
        zeros(SQ_FOL_DATE, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        zeros(RETURN_CODE, 1);
        zeros(SORT_RETURN, 1);
        saveDefaults();
        move("N", WS_STOP_FLAG);
        move("N", WS_CTL_FLAG);
        move("N", WS_BUSDATE_FLAG);
        move("CONTROL", field(1338, 12, "X", 0));
        move("ROOMTYPE", field(1350, 12, "X", 0));
        move("ROOM", field(1362, 12, "X", 0));
        move("GUEST", field(1374, 12, "X", 0));
        move("RESERVATION", field(1386, 12, "X", 0));
        move("FOLIO", field(1398, 12, "X", 0));
        move("CHARGECODE", field(1410, 12, "X", 0));
        move("FILE STATUS ", field(222353, 12, "X", 0));
        move(" AT ", field(222367, 4, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        dd_LOG_FILE.open("OUTPUT");
        if (!eq(WS_LOG_STATUS, "00")) {
            display("BIVB01 CANNOT OPEN JOBLOG, STATUS ", WS_LOG_STATUS);
            move(12, RETURN_CODE);
            stop(RETURN_CODE);
        }
        initialize(WS_COUNTS, WS_ROM_TABLE);
        p_CHECK_PARAMETER();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_STORE_EMPTY();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_SEED_FILES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            if ((cmp(WS_ERRORS, ZERO) > 0)) {
                move(8, WS_RC);
            } else {
                p_LOAD_SEED_FILES();
            }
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
        move(ZERO, WS_TRAILING);
        tally(WS_TRAILING, reverse(WS_PARM_TEXT), "LEADING", SPACE);
        move(minus(WS_PARM_TEXT.len, WS_TRAILING), WS_PARM_LEN);
    }

    void p_CHECK_PARAMETER_ITEM() {
        move(SPACE, WS_KEYWORD, WS_KEY_VALUE);
        splitInto(WS_ITEM, "=", null, null, null, WS_KEYWORD, WS_KEY_VALUE);
        move(WS_KEY_VALUE.part(1, 8), WS_CHECK_DATE);
        move("N", WS_ZERO_DATE_FLAG);
        p_CHECK_DATE();
        if (eq(WS_KEYWORD, "BUSDATE") && !eq(WS_BUSDATE_FLAG, "Y") && eq(WS_KEY_VALUE.part(9), SPACE) && eq(WS_DATE_FLAG, "Y")) {
            move(WS_CHECK_DATE, WS_BUSDATE);
            move("Y", WS_BUSDATE_FLAG);
        } else {
            move("BI909E", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_ITEM, ED_VALUE.at(1));
            p_WRITE_MESSAGE();
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_STORE_EMPTY() {
        move("OPEN INPUT BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BICTL_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BICTL_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BIRTY", WS_VSAM_WHERE);
        dd_BIRTY_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BIRTY_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BIRTY_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BIROM", WS_VSAM_WHERE);
        dd_BIROM_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BIROM_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BIROM_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BIGST", WS_VSAM_WHERE);
        dd_BIGST_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BIGST_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BIGST_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BIRSV_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BIRSV_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BIFOL", WS_VSAM_WHERE);
        dd_BIFOL_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BIFOL_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BIFOL_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        move("OPEN INPUT BICHG", WS_VSAM_WHERE);
        dd_BICHG_FILE.open("INPUT");
        if (eq(WS_VSAM_STATUS, "00") || eq(WS_VSAM_STATUS, "05")) {
            dd_BICHG_FILE.read(true, null);
            p_CHECK_FIRST_READ();
            dd_BICHG_FILE.close();
        } else {
            p_CHECK_EMPTY_OPEN();
        }
        if (!eq(WS_STOP_FLAG, "Y") && (cmp(WS_RC, ZERO) > 0)) {
            move("BI903S", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            p_WRITE_MESSAGE();
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_FIRST_READ() {
        if (!eq(WS_STOP_FLAG, "Y")) {
            if (eq(WS_VSAM_STATUS, "00")) {
                move(12, WS_RC);
            } else if (eq(WS_VSAM_STATUS, "10")) {
                // CONTINUE
            } else {
                p_VSAM_FAILED();
            }
        }
    }

    void p_CHECK_EMPTY_OPEN() {
        if (!eq(WS_STOP_FLAG, "Y") && !eq(WS_VSAM_STATUS, "35")) {
            p_VSAM_FAILED();
        }
    }

    void p_CHECK_SEED_FILES() {
        p_READ_AHEAD_CHARGE_CODES();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_CONTROL_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_ROOM_TYPE_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_ROOM_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_GUEST_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_RESERVATION_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_ROOM_OCCUPANCY();
            p_CHECK_CONTROL_NUMBERS();
            p_CHECK_FOLIO_FILE();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_CHECK_CHARGE_CODE_FILE();
        }
    }

    void p_READ_AHEAD_CHARGE_CODES() {
        dd_CHG_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_CHG_SEED.read(false, SQ_CHG_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    if ((cmp(WS_CHG_COUNT, 200) < 0)) {
                        move(plus(WS_CHG_COUNT, 1), WS_CHG_COUNT);
                        move(SQ_CHG_CODE, WS_CHG_KEY.at(WS_CHG_COUNT));
                    }
                }
            }
            dd_CHG_SEED.close();
        }
    }

    void p_CHECK_CONTROL_FILE() {
        move(1, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        dd_CTL_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_CTL_SEED.read(false, SQ_CTL_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_CONTROL();
                    p_END_RECORD_CHECK();
                    if (eq(WS_RECORD_NO, 1)) {
                        if (eq(WS_REASON, SPACE)) {
                            move(SQ_CTL_NEXT_RESNO, WS_NEXT_RESNO);
                            move(SQ_CTL_NEXT_GUESTNO, WS_NEXT_GUESTNO);
                        } else {
                            move("Y", WS_CTL_FLAG);
                        }
                    }
                }
            }
            dd_CTL_SEED.close();
            if (eq(WS_RECORD_NO, ZERO)) {
                move(1, WS_RECORD_NO);
                move("missing record", WS_REASON);
                move("Y", WS_CTL_FLAG);
                p_END_RECORD_CHECK();
            }
        }
    }

    void p_CHECK_ONE_CONTROL() {
        move(SPACE, WS_REASON);
        if ((cmp(WS_RECORD_NO, 1) > 0)) {
            move("extra record", WS_REASON);
        }
        move(SQ_CTL_BUS_DATE, WS_CHECK_DATE);
        move("N", WS_ZERO_DATE_FLAG);
        p_CHECK_DATE();
        if (eq(WS_REASON, SPACE) && eq(WS_DATE_FLAG, "N")) {
            move("bad business date", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (!digits(SQ_CTL_NEXT_RESNO) || !digits(SQ_CTL_NEXT_GUESTNO) || !digits(SQ_CTL_AUDIT_LASTKEY))) {
            move("bad number", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_CTL_AUDIT_STATE, SPACE) && !eq(SQ_CTL_AUDIT_STATE, "R")) {
            move("bad audit state", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (!digits(SQ_CTL_AUDIT_PHASE) || (cmp(SQ_CTL_AUDIT_PHASE, 3) > 0))) {
            move("bad audit phase", WS_REASON);
        }
    }

    void p_CHECK_ROOM_TYPE_FILE() {
        move(2, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_RTY_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_RTY_SEED.read(false, SQ_RTY_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_ROOM_TYPE();
                    p_END_RECORD_CHECK();
                }
            }
            dd_RTY_SEED.close();
        }
    }

    void p_CHECK_ONE_ROOM_TYPE() {
        move(SPACE, WS_REASON);
        if (!upperLetters(SQ_RTY_CODE) || eq(SQ_RTY_CODE.part(1, 1), SPACE) || eq(SQ_RTY_CODE.part(2, 1), SPACE) || eq(SQ_RTY_CODE.part(3, 1), SPACE)) {
            move("bad room type code", WS_REASON);
        } else {
            move(SQ_RTY_CODE, WS_KEY);
            p_CHECK_KEY_ORDER();
            if (eq(WS_REASON, SPACE) && (cmp(WS_RTY_COUNT, 200) < 0)) {
                move(plus(WS_RTY_COUNT, 1), WS_RTY_COUNT);
                move(SQ_RTY_CODE, WS_RTY_KEY.at(WS_RTY_COUNT));
                move(ZERO, WS_RTY_MAXOCC.at(WS_RTY_COUNT));
                if (digits(SQ_RTY_MAXOCC)) {
                    move(SQ_RTY_MAXOCC, WS_RTY_MAXOCC.at(WS_RTY_COUNT));
                }
            }
        }
        if (eq(WS_REASON, SPACE) && !biText(SQ_RTY_DESC)) {
            move("bad description", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (!digits(SQ_RTY_BEDS) || (cmp(SQ_RTY_BEDS, 1) < 0) || (cmp(SQ_RTY_BEDS, 4) > 0))) {
            move("bad beds", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (!digits(SQ_RTY_MAXOCC) || (cmp(SQ_RTY_MAXOCC, SQ_RTY_BEDS) < 0) || (cmp(SQ_RTY_MAXOCC, 6) > 0))) {
            move("bad occupancy", WS_REASON);
        }
        if (eq(WS_REASON, SPACE)) {
            if ((eq(SQ_RTY_RATE_SIGN, "+") || eq(SQ_RTY_RATE_SIGN, "-")) && digits(SQ_RTY_RATE_INT) && eq(SQ_RTY_RATE_POINT, ".") && digits(SQ_RTY_RATE_DEC)) {
                move(SQ_RTY_RATE_E, WS_AMOUNT);
                if ((cmp(WS_AMOUNT, 1) < 0) || (cmp(WS_AMOUNT, decimal("9999.99")) > 0)) {
                    move("bad rate", WS_REASON);
                }
            } else {
                move("bad rate", WS_REASON);
            }
        }
    }

    void p_CHECK_ROOM_FILE() {
        move(3, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_ROM_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_ROM_SEED.read(false, SQ_ROM_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_ROOM();
                    p_END_RECORD_CHECK();
                }
            }
            dd_ROM_SEED.close();
        }
    }

    void p_CHECK_ONE_ROOM() {
        move(SPACE, WS_REASON);
        if (!digits(SQ_ROM_NUMBER) || (cmp(SQ_ROM_NUMBER, 100) < 0)) {
            move("bad room number", WS_REASON);
        } else {
            move(SQ_ROM_NUMBER, WS_KEY);
            p_CHECK_KEY_ORDER();
        }
        if (eq(WS_REASON, SPACE)) {
            move(SQ_ROM_NUMBER, WS_ROOM_NO);
            move("Y", WS_ROM_PRESENT.at(WS_ROOM_NO));
            move(SQ_ROM_TYPE, WS_ROM_TYPE.at(WS_ROOM_NO));
            move(WS_RECORD_NO, WS_ROM_RECORD_NO.at(WS_ROOM_NO));
            if (digits(SQ_ROM_OCCUPIED_BY)) {
                move(SQ_ROM_OCCUPIED_BY, WS_ROM_OCCUPIED_BY.at(WS_ROOM_NO));
            }
            if (locate(WS_RTY_X, WS_RTY_COUNT, WS_RTY_KEY, SQ_ROM_TYPE)) {
                // CONTINUE
            } else {
                move("unknown room type", WS_REASON);
            }
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_ROM_FLOOR, SQ_ROM_NUMBER.part(1, 1))) {
            move("bad floor", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_ROM_STATUS, "S") && !eq(SQ_ROM_STATUS, "O")) {
            move("bad room status", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_ROM_HKEEP, "C") && !eq(SQ_ROM_HKEEP, "D")) {
            move("bad housekeeping", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !digits(SQ_ROM_OCCUPIED_BY)) {
            move("bad occupant", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (cmp(SQ_ROM_OCCUPIED_BY, ZERO) > 0) && eq(SQ_ROM_STATUS, "O")) {
            move("occupied and closed", WS_REASON);
        }
        if (!eq(WS_REASON, SPACE) && digits(SQ_ROM_NUMBER) && (cmp(SQ_ROM_NUMBER, ZERO) > 0)) {
            move(SQ_ROM_NUMBER, WS_ROOM_NO);
            move("Y", WS_ROM_REJECTED.at(WS_ROOM_NO));
        }
    }

    void p_CHECK_GUEST_FILE() {
        move(4, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_GST_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_GST_SEED.read(false, SQ_GST_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_GUEST();
                    p_END_RECORD_CHECK();
                }
            }
            dd_GST_SEED.close();
        }
    }

    void p_CHECK_ONE_GUEST() {
        move(SPACE, WS_REASON);
        if (!digits(SQ_GST_NUMBER) || eq(SQ_GST_NUMBER, ZERO)) {
            move("bad guest number", WS_REASON);
        } else {
            move(SQ_GST_NUMBER, WS_KEY);
            p_CHECK_KEY_ORDER();
            if (eq(WS_REASON, SPACE)) {
                p_ADD_GUEST_KEY();
            }
        }
        if (eq(WS_REASON, SPACE) && (!biText(SQ_GST_LAST) || !biText(SQ_GST_FIRST) || !biText(SQ_GST_ADDR1) || !biText(SQ_GST_ADDR2) || !biText(SQ_GST_CITY) || !biText(SQ_GST_POSTAL) || !biText(SQ_GST_PHONE) || !biText(SQ_GST_EMAIL))) {
            move("bad text", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && (!upperLetters(SQ_GST_COUNTRY) || eq(SQ_GST_COUNTRY.part(1, 1), SPACE) || eq(SQ_GST_COUNTRY.part(2, 1), SPACE))) {
            move("bad country", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_GST_LOYALTY, "N") && !eq(SQ_GST_LOYALTY, "S") && !eq(SQ_GST_LOYALTY, "G")) {
            move("bad loyalty level", WS_REASON);
        }
    }

    void p_ADD_GUEST_KEY() {
        if ((cmp(WS_GST_COUNT, 9999) < 0)) {
            move(plus(WS_GST_COUNT, 1), WS_GST_COUNT);
            move(SQ_GST_NUMBER, WS_GST_KEY.at(WS_GST_COUNT));
        } else {
            move("too many records", WS_REASON);
        }
    }

    void p_CHECK_RESERVATION_FILE() {
        move(5, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_RSV_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_RSV_SEED.read(false, SQ_RSV_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_RESERVATION();
                    p_END_RECORD_CHECK();
                }
            }
            dd_RSV_SEED.close();
        }
    }

    void p_CHECK_ONE_RESERVATION() {
        move(SPACE, WS_REASON);
        if (!digits(SQ_RSV_NUMBER) || eq(SQ_RSV_NUMBER, ZERO)) {
            move("bad reservation no", WS_REASON);
        } else {
            move(SQ_RSV_NUMBER, WS_KEY);
            p_CHECK_KEY_ORDER();
            if (eq(WS_REASON, SPACE)) {
                p_ADD_RESERVATION_KEY();
            }
        }
        if (eq(WS_REASON, SPACE)) {
            move("N", WS_FOUND_FLAG);
            if (digits(SQ_RSV_GUEST)) {
                if (locate(WS_GST_X, WS_GST_COUNT, WS_GST_KEY, SQ_RSV_GUEST)) {
                    move("Y", WS_FOUND_FLAG);
                }
            }
            if (eq(WS_FOUND_FLAG, "N")) {
                move("unknown guest", WS_REASON);
            }
        }
        if (eq(WS_REASON, SPACE)) {
            if (locate(WS_RTY_X, WS_RTY_COUNT, WS_RTY_KEY, SQ_RSV_TYPE)) {
                if (!digits(SQ_RSV_GUESTS) || (cmp(SQ_RSV_GUESTS, 1) < 0) || (cmp(SQ_RSV_GUESTS, WS_RTY_MAXOCC.at(WS_RTY_X)) > 0)) {
                    move("bad number of guests", WS_REASON);
                }
            } else {
                move("unknown room type", WS_REASON);
            }
        }
        if (eq(WS_REASON, SPACE)) {
            p_CHECK_RESERVATION_DATES();
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_RSV_STATUS, "B") && !eq(SQ_RSV_STATUS, "I") && !eq(SQ_RSV_STATUS, "O") && !eq(SQ_RSV_STATUS, "C") && !eq(SQ_RSV_STATUS, "N")) {
            move("bad status", WS_REASON);
        }
        if (eq(WS_REASON, SPACE)) {
            p_CHECK_RESERVATION_ROOM();
        }
        if (eq(WS_REASON, SPACE)) {
            p_CHECK_RESERVATION_AMOUNTS();
        }
        if (eq(WS_REASON, SPACE) && (!digits(SQ_RSV_NEXT_SEQ) || eq(SQ_RSV_NEXT_SEQ, ZERO))) {
            move("bad next sequence", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_RSV_INVOICED, "Y") && !eq(SQ_RSV_INVOICED, "N")) {
            move("bad invoiced flag", WS_REASON);
        }
    }

    void p_ADD_RESERVATION_KEY() {
        if ((cmp(WS_RSV_COUNT, 9999) < 0)) {
            move(plus(WS_RSV_COUNT, 1), WS_RSV_COUNT);
            move(SQ_RSV_NUMBER, WS_RSV_KEY.at(WS_RSV_COUNT));
            move(SQ_RSV_STATUS, WS_RSV_STATUS.at(WS_RSV_COUNT));
            move(ZERO, WS_RSV_ROOM.at(WS_RSV_COUNT), WS_RSV_NEXT_SEQ.at(WS_RSV_COUNT));
            if (digits(SQ_RSV_ROOM)) {
                move(SQ_RSV_ROOM, WS_RSV_ROOM.at(WS_RSV_COUNT));
            }
            if (digits(SQ_RSV_NEXT_SEQ)) {
                move(SQ_RSV_NEXT_SEQ, WS_RSV_NEXT_SEQ.at(WS_RSV_COUNT));
            }
        } else {
            move("too many records", WS_REASON);
        }
    }

    void p_CHECK_RESERVATION_DATES() {
        move("N", WS_ZERO_DATE_FLAG);
        move(SQ_RSV_ARRIVAL, WS_CHECK_DATE);
        p_CHECK_DATE();
        if (eq(WS_DATE_FLAG, "Y")) {
            move(SQ_RSV_DEPART, WS_CHECK_DATE);
            p_CHECK_DATE();
        }
        if (eq(WS_DATE_FLAG, "Y")) {
            move(SQ_RSV_BOOKED_ON, WS_CHECK_DATE);
            p_CHECK_DATE();
        }
        if (eq(WS_DATE_FLAG, "Y")) {
            move("Y", WS_ZERO_DATE_FLAG);
            move(SQ_RSV_POSTED_THRU, WS_CHECK_DATE);
            p_CHECK_DATE();
        }
        if (eq(WS_DATE_FLAG, "N")) {
            move("bad date", WS_REASON);
        } else {
            if (!(cmp(SQ_RSV_DEPART, SQ_RSV_ARRIVAL) > 0)) {
                move("departure too early", WS_REASON);
            }
        }
    }

    void p_CHECK_RESERVATION_ROOM() {
        if (!digits(SQ_RSV_ROOM)) {
            move("bad room number", WS_REASON);
        } else if (eq(SQ_RSV_STATUS, "B") || eq(SQ_RSV_STATUS, "C") || eq(SQ_RSV_STATUS, "N")) {
            if (!eq(SQ_RSV_ROOM, ZERO)) {
                move("room not expected", WS_REASON);
            }
        } else if (eq(SQ_RSV_ROOM, ZERO)) {
            move("room missing", WS_REASON);
        } else {
            move(SQ_RSV_ROOM, WS_ROOM_NO);
            if (!eq(WS_ROM_PRESENT.at(WS_ROOM_NO), "Y")) {
                move("unknown room", WS_REASON);
            } else {
                if (eq(SQ_RSV_STATUS, "I") && !eq(WS_ROM_TYPE.at(WS_ROOM_NO), SQ_RSV_TYPE)) {
                    move("wrong room type", WS_REASON);
                }
                if (eq(SQ_RSV_STATUS, "I") && eq(WS_REASON, SPACE) && !eq(WS_ROM_OCCUPIED_BY.at(WS_ROOM_NO), SQ_RSV_NUMBER)) {
                    move("room not occupied", WS_REASON);
                }
            }
        }
    }

    void p_CHECK_RESERVATION_AMOUNTS() {
        if ((eq(SQ_RSV_RATE_SIGN, "+") || eq(SQ_RSV_RATE_SIGN, "-")) && digits(SQ_RSV_RATE_INT) && eq(SQ_RSV_RATE_POINT, ".") && digits(SQ_RSV_RATE_DEC)) {
            move(SQ_RSV_RATE_E, WS_AMOUNT);
            if ((cmp(WS_AMOUNT, 1) < 0) || (cmp(WS_AMOUNT, decimal("9999.99")) > 0)) {
                move("bad rate", WS_REASON);
            }
        } else {
            move("bad rate", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !digits(SQ_RSV_DISC)) {
            move("bad discount", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !((eq(SQ_RSV_DEPOSIT_SIGN, "+") || eq(SQ_RSV_DEPOSIT_SIGN, "-")) && digits(SQ_RSV_DEPOSIT_INT) && eq(SQ_RSV_DEPOSIT_POINT, ".") && digits(SQ_RSV_DEPOSIT_DEC))) {
            move("bad deposit", WS_REASON);
        }
    }

    void p_CHECK_ROOM_OCCUPANCY() {
        move(3, WS_FILE_NO);
        move(1, WS_ROOM_IX);
        while (!((cmp(WS_ROOM_IX, 999) > 0))) {
            move(WS_ROOM_IX, WS_ROOM_NO);
            if (eq(WS_ROM_PRESENT.at(WS_ROOM_NO), "Y") && !eq(WS_ROM_REJECTED.at(WS_ROOM_NO), "Y") && (cmp(WS_ROM_OCCUPIED_BY.at(WS_ROOM_NO), ZERO) > 0)) {
                move(WS_ROM_OCCUPIED_BY.at(WS_ROOM_NO), WS_FIND_RSV);
                p_FIND_RESERVATION();
                move(SPACE, WS_REASON);
                if (eq(WS_FOUND_FLAG, "N")) {
                    move("no checked-in guest", WS_REASON);
                } else {
                    if (!eq(WS_RSV_STATUS.at(WS_RSV_X), "I") || !eq(WS_RSV_ROOM.at(WS_RSV_X), WS_ROOM_NO)) {
                        move("no checked-in guest", WS_REASON);
                    }
                }
                move(WS_ROM_RECORD_NO.at(WS_ROOM_NO), WS_RECORD_NO);
                p_END_RECORD_CHECK();
            }
            move(plus(WS_ROOM_IX, 1), WS_ROOM_IX);
        }
    }

    void p_CHECK_CONTROL_NUMBERS() {
        if (!eq(WS_CTL_FLAG, "Y")) {
            move(1, WS_FILE_NO, WS_RECORD_NO);
            move(SPACE, WS_REASON);
            if ((cmp(WS_RSV_COUNT, ZERO) > 0) && !(cmp(WS_NEXT_RESNO, WS_RSV_KEY.at(WS_RSV_COUNT)) > 0)) {
                move("next number too low", WS_REASON);
            }
            if ((cmp(WS_GST_COUNT, ZERO) > 0) && !(cmp(WS_NEXT_GUESTNO, WS_GST_KEY.at(WS_GST_COUNT)) > 0)) {
                move("next number too low", WS_REASON);
            }
            p_END_RECORD_CHECK();
        }
    }

    void p_CHECK_FOLIO_FILE() {
        move(6, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_FOL_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_FOL_SEED.read(false, SQ_FOL_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_FOLIO_LINE();
                    p_END_RECORD_CHECK();
                }
            }
            dd_FOL_SEED.close();
        }
    }

    void p_CHECK_ONE_FOLIO_LINE() {
        move(SPACE, WS_REASON);
        if (!digits(SQ_FOL_RESNO) || !digits(SQ_FOL_SEQ) || eq(SQ_FOL_SEQ, ZERO)) {
            move("bad key", WS_REASON);
        } else {
            move(SQ_FOL_REC.part(1, 10), WS_KEY);
            p_CHECK_KEY_ORDER();
        }
        if (eq(WS_REASON, SPACE)) {
            move(SQ_FOL_RESNO, WS_FIND_RSV);
            p_FIND_RESERVATION();
            if (eq(WS_FOUND_FLAG, "N")) {
                move("unknown reservation", WS_REASON);
            } else {
                if (!(cmp(SQ_FOL_SEQ, WS_RSV_NEXT_SEQ.at(WS_RSV_X)) < 0)) {
                    move("sequence too high", WS_REASON);
                }
            }
        }
        if (eq(WS_REASON, SPACE)) {
            move(SQ_FOL_DATE, WS_CHECK_DATE);
            move("N", WS_ZERO_DATE_FLAG);
            p_CHECK_DATE();
            if (eq(WS_DATE_FLAG, "N")) {
                move("bad date", WS_REASON);
            }
        }
        if (eq(WS_REASON, SPACE)) {
            move(1, WS_CHG_X);
            while (cmp(WS_CHG_X, WS_CHG_COUNT) <= 0) {
                if (eq(WS_CHG_KEY.at(WS_CHG_X), SQ_FOL_CODE)) {
                    break;
                }
                move(plus(WS_CHG_X, 1), WS_CHG_X);
            }
            if (cmp(WS_CHG_X, WS_CHG_COUNT) > 0) {
                move("unknown charge code", WS_REASON);
            }
        }
        if (eq(WS_REASON, SPACE) && !biText(SQ_FOL_DESC)) {
            move("bad description", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !((eq(SQ_FOL_AMOUNT_SIGN, "+") || eq(SQ_FOL_AMOUNT_SIGN, "-")) && digits(SQ_FOL_AMOUNT_INT) && eq(SQ_FOL_AMOUNT_POINT, ".") && digits(SQ_FOL_AMOUNT_DEC))) {
            move("bad amount", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !((eq(SQ_FOL_TAX_SIGN, "+") || eq(SQ_FOL_TAX_SIGN, "-")) && digits(SQ_FOL_TAX_INT) && eq(SQ_FOL_TAX_POINT, ".") && digits(SQ_FOL_TAX_DEC))) {
            move("bad tax", WS_REASON);
        }
    }

    void p_CHECK_CHARGE_CODE_FILE() {
        move(7, WS_FILE_NO);
        move(ZERO, WS_RECORD_NO);
        move(LOW, WS_PREV_KEY);
        dd_CHG_SEED.open("INPUT");
        p_CHECK_OPEN();
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("N", WS_EOF_FLAG);
            while (!(eq(WS_EOF_FLAG, "Y"))) {
                if (!dd_CHG_SEED.read(false, SQ_CHG_REC)) {
                    move("Y", WS_EOF_FLAG);
                } else {
                    move(plus(WS_RECORD_NO, 1), WS_RECORD_NO);
                    p_CHECK_ONE_CHARGE_CODE();
                    p_END_RECORD_CHECK();
                }
            }
            dd_CHG_SEED.close();
        }
    }

    void p_CHECK_ONE_CHARGE_CODE() {
        move(SPACE, WS_REASON);
        if (eq(SQ_CHG_CODE, SPACE) || !biText(SQ_CHG_CODE)) {
            move("bad charge code", WS_REASON);
        } else {
            move(SQ_CHG_CODE, WS_KEY);
            p_CHECK_KEY_ORDER();
        }
        if ((cmp(WS_RECORD_NO, 200) > 0) && eq(WS_REASON, SPACE)) {
            move("too many records", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !biText(SQ_CHG_DESC)) {
            move("bad description", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !eq(SQ_CHG_KIND, "C") && !eq(SQ_CHG_KIND, "P") && !eq(SQ_CHG_KIND, "S") && !eq(SQ_CHG_KIND, "R")) {
            move("bad kind", WS_REASON);
        }
        if (eq(WS_REASON, SPACE) && !(digits(SQ_CHG_TAXRATE_INT) && eq(SQ_CHG_TAXRATE_POINT, ".") && digits(SQ_CHG_TAXRATE_DEC))) {
            move("bad tax rate", WS_REASON);
        }
    }

    void p_CHECK_KEY_ORDER() {
        if (eq(WS_KEY, WS_PREV_KEY)) {
            move("duplicate key", WS_REASON);
        } else if ((cmp(WS_KEY, WS_PREV_KEY) < 0)) {
            move("key out of order", WS_REASON);
        } else {
            move(WS_KEY, WS_PREV_KEY);
        }
    }

    void p_FIND_RESERVATION() {
        move("N", WS_FOUND_FLAG);
        if (locate(WS_RSV_X, WS_RSV_COUNT, WS_RSV_KEY, WS_FIND_RSV)) {
            move("Y", WS_FOUND_FLAG);
        }
    }

    void p_CHECK_DATE() {
        move("N", WS_DATE_FLAG);
        if (digits(WS_CHECK_DATE)) {
            if (eq(WS_CHECK_DATE_N, ZERO)) {
                if (eq(WS_ZERO_DATE_FLAG, "Y")) {
                    move("Y", WS_DATE_FLAG);
                }
            } else {
                if (eq(testDate(WS_CHECK_DATE_N), ZERO)) {
                    move("Y", WS_DATE_FLAG);
                }
            }
        }
    }

    void p_END_RECORD_CHECK() {
        if (!eq(WS_REASON, SPACE)) {
            move(plus(WS_ERRORS, 1), WS_ERRORS);
            move("BI902E", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_RECORD_NO, WS_NUMBER_EDITED);
            p_EDIT_NUMBER();
            move(WS_NUMBER_TEXT, ED_VALUE.at(1));
            move(WS_FILE_NAME.at(WS_FILE_NO), ED_VALUE.at(2));
            move(WS_REASON, ED_VALUE.at(3));
            p_WRITE_MESSAGE();
        }
    }

    void p_LOAD_SEED_FILES() {
        p_LOAD_CONTROL();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_ROOM_TYPES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_ROOMS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_GUESTS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_RESERVATIONS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_FOLIO_LINES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_LOAD_CHARGE_CODES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            move(1, WS_FILE_NO);
            while (!((cmp(WS_FILE_NO, 7) > 0))) {
                move("BI901I", ED_MSG_ID);
                move(SPACE, ED_VALUES);
                move(WS_COUNT.at(WS_FILE_NO), WS_NUMBER_EDITED);
                p_EDIT_NUMBER();
                move(WS_NUMBER_TEXT, ED_VALUE.at(1));
                move(WS_FILE_NAME.at(WS_FILE_NO), ED_VALUE.at(2));
                p_WRITE_MESSAGE();
                move(plus(WS_FILE_NO, 1), WS_FILE_NO);
            }
        }
    }

    void p_LOAD_CONTROL() {
        dd_CTL_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        if (!eq(WS_STOP_FLAG, "Y")) {
            dd_CTL_SEED.read(false, SQ_CTL_REC);
            move(SPACE, BICTL_REC);
            move(1, CTL_KEY);
            if (eq(WS_BUSDATE_FLAG, "Y")) {
                move(WS_BUSDATE, CTL_BUS_DATE);
            } else {
                move(SQ_CTL_BUS_DATE, CTL_BUS_DATE);
            }
            move(SQ_CTL_NEXT_RESNO, CTL_NEXT_RESNO);
            move(SQ_CTL_NEXT_GUESTNO, CTL_NEXT_GUESTNO);
            move(SQ_CTL_AUDIT_STATE, CTL_AUDIT_STATE);
            move(SQ_CTL_AUDIT_PHASE, CTL_AUDIT_PHASE);
            move(SQ_CTL_AUDIT_LASTKEY, CTL_AUDIT_LASTKEY);
            move(ZERO, CTL_CHANGE_COUNT);
            move("WRITE BICTL", WS_VSAM_WHERE);
            dd_BICTL_FILE.write("", false);
            p_CHECK_VSAM();
            move(1, WS_COUNT.at(1));
            dd_CTL_SEED.close();
            dd_BICTL_FILE.close();
        }
    }

    void p_LOAD_ROOM_TYPES() {
        dd_RTY_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BIRTY", WS_VSAM_WHERE);
        dd_BIRTY_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_RTY_SEED.read(false, SQ_RTY_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                move(SPACE, BIRTY_REC);
                move(SQ_RTY_CODE, RTY_CODE);
                move(SQ_RTY_DESC, RTY_DESC);
                move(SQ_RTY_BEDS, RTY_BEDS);
                move(SQ_RTY_MAXOCC, RTY_MAXOCC);
                move(SQ_RTY_RATE_E, RTY_RATE);
                move(ZERO, RTY_CHANGE_COUNT);
                move("WRITE BIRTY", WS_VSAM_WHERE);
                dd_BIRTY_FILE.write("", false);
                p_CHECK_VSAM();
                move(plus(WS_COUNT.at(2), 1), WS_COUNT.at(2));
            }
        }
        dd_RTY_SEED.close();
        dd_BIRTY_FILE.close();
    }

    void p_LOAD_ROOMS() {
        dd_ROM_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BIROM", WS_VSAM_WHERE);
        dd_BIROM_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_ROM_SEED.read(false, SQ_ROM_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                move(SPACE, BIROM_REC);
                move(SQ_ROM_NUMBER, ROM_NUMBER);
                move(SQ_ROM_TYPE, ROM_TYPE);
                move(ROM_NUMBER, ROM_P1_NUMBER);
                move(SQ_ROM_FLOOR, ROM_FLOOR);
                move(SQ_ROM_STATUS, ROM_STATUS);
                move(SQ_ROM_HKEEP, ROM_HKEEP);
                move(SQ_ROM_OCCUPIED_BY, ROM_OCCUPIED_BY);
                move(ZERO, ROM_CHANGE_COUNT);
                move("WRITE BIROM", WS_VSAM_WHERE);
                dd_BIROM_FILE.write("", false);
                p_CHECK_VSAM();
                move(plus(WS_COUNT.at(3), 1), WS_COUNT.at(3));
            }
        }
        dd_ROM_SEED.close();
        dd_BIROM_FILE.close();
    }

    void p_LOAD_GUESTS() {
        dd_GST_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BIGST", WS_VSAM_WHERE);
        dd_BIGST_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_GST_SEED.read(false, SQ_GST_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                move(SPACE, BIGST_REC);
                move(SQ_GST_NUMBER, GST_NUMBER);
                move(SQ_GST_LAST, GST_LAST);
                move(SQ_GST_FIRST, GST_FIRST);
                move(SQ_GST_ADDR1, GST_ADDR1);
                move(SQ_GST_ADDR2, GST_ADDR2);
                move(SQ_GST_CITY, GST_CITY);
                move(SQ_GST_POSTAL, GST_POSTAL);
                move(SQ_GST_COUNTRY, GST_COUNTRY);
                move(SQ_GST_PHONE, GST_PHONE);
                move(SQ_GST_EMAIL, GST_EMAIL);
                move(SQ_GST_LOYALTY, GST_LOYALTY);
                move(ZERO, GST_CHANGE_COUNT);
                move("WRITE BIGST", WS_VSAM_WHERE);
                dd_BIGST_FILE.write("", false);
                p_CHECK_VSAM();
                move(plus(WS_COUNT.at(4), 1), WS_COUNT.at(4));
            }
        }
        dd_GST_SEED.close();
        dd_BIGST_FILE.close();
    }

    void p_LOAD_RESERVATIONS() {
        dd_RSV_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_RSV_SEED.read(false, SQ_RSV_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                p_WRITE_RESERVATION();
            }
        }
        dd_RSV_SEED.close();
        dd_BIRSV_FILE.close();
    }

    void p_WRITE_RESERVATION() {
        move(SPACE, BIRSV_REC);
        move(SQ_RSV_NUMBER, RSV_NUMBER);
        move(SQ_RSV_TYPE, RSV_TYPE);
        move(SQ_RSV_ARRIVAL, RSV_ARRIVAL);
        move(SQ_RSV_GUEST, RSV_GUEST);
        move(RSV_ARRIVAL, RSV_P2_ARRIVAL);
        move(RSV_NUMBER, RSV_P2_NUMBER);
        move(SQ_RSV_DEPART, RSV_DEPART);
        move(SQ_RSV_GUESTS, RSV_GUESTS);
        move(SQ_RSV_STATUS, RSV_STATUS);
        move(SQ_RSV_ROOM, RSV_ROOM);
        move(SQ_RSV_RATE_E, RSV_RATE);
        move(SQ_RSV_DISC, RSV_DISC);
        move(SQ_RSV_DEPOSIT_E, RSV_DEPOSIT);
        move(SQ_RSV_POSTED_THRU, RSV_POSTED_THRU);
        move(SQ_RSV_BOOKED_ON, RSV_BOOKED_ON);
        move(SQ_RSV_NEXT_SEQ, RSV_NEXT_SEQ);
        move(SQ_RSV_INVOICED, RSV_INVOICED);
        move(ZERO, RSV_CHANGE_COUNT);
        move("WRITE BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.write("", false);
        p_CHECK_VSAM();
        move(plus(WS_COUNT.at(5), 1), WS_COUNT.at(5));
    }

    void p_LOAD_FOLIO_LINES() {
        dd_FOL_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BIFOL", WS_VSAM_WHERE);
        dd_BIFOL_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_FOL_SEED.read(false, SQ_FOL_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                move(SPACE, BIFOL_REC);
                move(SQ_FOL_RESNO, FOL_RESNO);
                move(SQ_FOL_SEQ, FOL_SEQ);
                move(SQ_FOL_DATE, FOL_DATE);
                move(SQ_FOL_CODE, FOL_CODE);
                move(SQ_FOL_DESC, FOL_DESC);
                move(SQ_FOL_AMOUNT_E, FOL_AMOUNT);
                move(SQ_FOL_TAX_E, FOL_TAX);
                move(ZERO, FOL_CHANGE_COUNT);
                move("WRITE BIFOL", WS_VSAM_WHERE);
                dd_BIFOL_FILE.write("", false);
                p_CHECK_VSAM();
                move(plus(WS_COUNT.at(6), 1), WS_COUNT.at(6));
            }
        }
        dd_FOL_SEED.close();
        dd_BIFOL_FILE.close();
    }

    void p_LOAD_CHARGE_CODES() {
        dd_CHG_SEED.open("INPUT");
        p_CHECK_OPEN();
        move("OPEN OUTPUT BICHG", WS_VSAM_WHERE);
        dd_BICHG_FILE.open("OUTPUT");
        p_CHECK_VSAM();
        move("N", WS_EOF_FLAG);
        while (!(eq(WS_EOF_FLAG, "Y") || eq(WS_STOP_FLAG, "Y"))) {
            if (!dd_CHG_SEED.read(false, SQ_CHG_REC)) {
                move("Y", WS_EOF_FLAG);
            } else {
                move(SPACE, BICHG_REC);
                move(SQ_CHG_CODE, CHG_CODE);
                move(SQ_CHG_DESC, CHG_DESC);
                move(SQ_CHG_KIND, CHG_KIND);
                move(SQ_CHG_TAXRATE_E, CHG_TAXRATE);
                move(ZERO, CHG_CHANGE_COUNT);
                move("WRITE BICHG", WS_VSAM_WHERE);
                dd_BICHG_FILE.write("", false);
                p_CHECK_VSAM();
                move(plus(WS_COUNT.at(7), 1), WS_COUNT.at(7));
            }
        }
        dd_CHG_SEED.close();
        dd_BICHG_FILE.close();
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

    void p_CHECK_OPEN() {
        if (!eq(WS_SEED_STATUS, "00") && !eq(WS_STOP_FLAG, "Y")) {
            display("BIVB01 CANNOT OPEN A SEED FILE, STATUS ", WS_SEED_STATUS);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_VSAM() {
        if (!eq(WS_VSAM_STATUS, "00") && !eq(WS_STOP_FLAG, "Y")) {
            p_VSAM_FAILED();
        }
    }

    void p_VSAM_FAILED() {
        display("BIVB01 ", WS_FILE_DETAIL);
        move(16, WS_RC);
        move("Y", WS_STOP_FLAG);
    }
}
