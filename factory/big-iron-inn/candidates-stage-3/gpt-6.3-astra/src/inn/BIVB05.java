package inn;

// Sequential unload and control totals.
final class BIVB05 extends Batch {
    final Field PARM_RECORD = field(0, 80, "X", 0);
    final Field LOG_RECORD = field(80, 100, "X", 0);
    final Field BICTL_REC = field(180, 40, "X", 0);
    final Field CTL_KEY = field(180, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(181, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(189, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(196, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(202, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(203, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(204, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(211, 4, "P7", 0);
    final Field BIRTY_REC = field(220, 48, "X", 0);
    final Field RTY_CODE = field(220, 3, "X", 0);
    final Field RTY_DESC = field(223, 30, "X", 0);
    final Field RTY_BEDS = field(253, 1, "D1", 0);
    final Field RTY_MAXOCC = field(254, 1, "D1", 0);
    final Field RTY_RATE = field(255, 4, "P7sv2", 0);
    final Field RTY_CHANGE_COUNT = field(259, 4, "P7", 0);
    final Field BIROM_REC = field(268, 24, "X", 0);
    final Field ROM_NUMBER = field(268, 3, "D3", 0);
    final Field ROM_P1_KEY = field(271, 6, "X", 0);
    final Field ROM_TYPE = field(271, 3, "X", 0);
    final Field ROM_P1_NUMBER = field(274, 3, "D3", 0);
    final Field ROM_FLOOR = field(277, 1, "D1", 0);
    final Field ROM_STATUS = field(278, 1, "X", 0);
    final Field ROM_HKEEP = field(279, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(280, 7, "D7", 0);
    final Field ROM_CHANGE_COUNT = field(287, 4, "P7", 0);
    final Field BIGST_REC = field(292, 208, "X", 0);
    final Field GST_NUMBER = field(292, 6, "D6", 0);
    final Field GST_LAST = field(298, 25, "X", 0);
    final Field GST_FIRST = field(323, 20, "X", 0);
    final Field GST_ADDR1 = field(343, 30, "X", 0);
    final Field GST_ADDR2 = field(373, 30, "X", 0);
    final Field GST_CITY = field(403, 20, "X", 0);
    final Field GST_POSTAL = field(423, 10, "X", 0);
    final Field GST_COUNTRY = field(433, 2, "X", 0);
    final Field GST_PHONE = field(435, 16, "X", 0);
    final Field GST_EMAIL = field(451, 40, "X", 0);
    final Field GST_LOYALTY = field(491, 1, "X", 0);
    final Field GST_CHANGE_COUNT = field(492, 4, "P7", 0);
    final Field BIRSV_REC = field(500, 96, "X", 0);
    final Field RSV_NUMBER = field(500, 7, "D7", 0);
    final Field RSV_P3_KEY = field(507, 11, "X", 0);
    final Field RSV_TYPE = field(507, 3, "X", 0);
    final Field RSV_ARRIVAL = field(510, 8, "D8", 0);
    final Field RSV_P1_KEY = field(518, 21, "X", 0);
    final Field RSV_GUEST = field(518, 6, "D6", 0);
    final Field RSV_P2_KEY = field(524, 15, "X", 0);
    final Field RSV_P2_ARRIVAL = field(524, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(532, 7, "D7", 0);
    final Field RSV_DEPART = field(539, 8, "D8", 0);
    final Field RSV_GUESTS = field(547, 1, "D1", 0);
    final Field RSV_STATUS = field(548, 1, "X", 0);
    final Field RSV_ROOM = field(549, 3, "D3", 0);
    final Field RSV_RATE = field(552, 4, "P7sv2", 0);
    final Field RSV_DISC = field(556, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(558, 5, "P9sv2", 0);
    final Field RSV_POSTED_THRU = field(563, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(571, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(579, 3, "D3", 0);
    final Field RSV_INVOICED = field(582, 1, "X", 0);
    final Field RSV_CHANGE_COUNT = field(583, 4, "P7", 0);
    final Field BIFOL_REC = field(596, 80, "X", 0);
    final Field FOL_KEY = field(596, 10, "X", 0);
    final Field FOL_RESNO = field(596, 7, "D7", 0);
    final Field FOL_SEQ = field(603, 3, "D3", 0);
    final Field FOL_DATE = field(606, 8, "D8", 0);
    final Field FOL_CODE = field(614, 4, "X", 0);
    final Field FOL_DESC = field(618, 30, "X", 0);
    final Field FOL_AMOUNT = field(648, 5, "P9sv2", 0);
    final Field FOL_TAX = field(653, 5, "P9sv2", 0);
    final Field FOL_CHANGE_COUNT = field(658, 4, "P7", 0);
    final Field BICHG_REC = field(676, 48, "X", 0);
    final Field CHG_CODE = field(676, 4, "X", 0);
    final Field CHG_DESC = field(680, 30, "X", 0);
    final Field CHG_KIND = field(710, 1, "X", 0);
    final Field CHG_TAXRATE = field(711, 3, "P4sv2", 0);
    final Field CHG_CHANGE_COUNT = field(714, 4, "P7", 0);
    final Field CTL_OUT_REC = field(724, 30, "X", 0);
    final Field RTY_OUT_REC = field(754, 44, "X", 0);
    final Field ROM_OUT_REC = field(798, 16, "X", 0);
    final Field GST_OUT_REC = field(814, 200, "X", 0);
    final Field RSV_OUT_REC = field(1014, 79, "X", 0);
    final Field FOL_OUT_REC = field(1093, 74, "X", 0);
    final Field CHG_OUT_REC = field(1167, 40, "X", 0);
    final Field WS_STATUS_CODES = field(1207, 6, "X", 0);
    final Field WS_PARM_STATUS = field(1207, 2, "X", 0);
    final Field WS_LOG_STATUS = field(1209, 2, "X", 0);
    final Field WS_OUT_STATUS = field(1211, 2, "X", 0);
    final Field WS_FLAGS = field(1213, 2, "X", 0);
    final Field WS_STOP_FLAG = field(1213, 1, "X", 0);
    final Field WS_RECORD_FLAG = field(1214, 1, "X", 0);
    final Field WS_RC = field(1215, 2, "D2", 0);
    final Field WS_COUNTS = field(1217, 49, "X", 0);
    final Field WS_COUNT = field(1217, 7, "D7", 7);
    final Field WS_FILE_NAMES = field(1266, 84, "X", 0);
    final Field WS_FILE_TABLE = field(1266, 84, "X", 0);
    final Field WS_FILE_NAME = field(1266, 12, "X", 12);
    final Field WS_FILE_NO = field(1350, 2, "D2", 0);
    final Field WS_TOTALS = field(1352, 21, "X", 0);
    final Field WS_TOTAL_NET = field(1352, 7, "P13sv2", 0);
    final Field WS_TOTAL_TAX = field(1359, 7, "P13sv2", 0);
    final Field WS_TOTAL_DEPOSIT = field(1366, 7, "P13sv2", 0);
    final Field WS_TOTAL_WORK = field(1373, 52, "X", 0);
    final Field WS_TOTAL_IN = field(1373, 7, "P13sv2", 0);
    final Field WS_TOTAL_EDITED = field(1380, 15, "-----------9.99", 0);
    final Field WS_LEADING = field(1395, 3, "D3", 0);
    final Field WS_TOTAL_TEXT = field(1398, 20, "X", 0);
    final Field WS_COUNT_EDITED = field(1418, 7, "ZZZZZZ9", 0);
    final Field WS_PARM_TEXT = field(1425, 80, "X", 0);
    final Field WS_FILE_DETAIL = field(1505, 48, "X", 0);
    final Field WS_VSAM_STATUS = field(1517, 2, "X", 0);
    final Field WS_VSAM_WHERE = field(1523, 30, "X", 0);
    final Field SQ_CTL_REC = field(1553, 30, "X", 0);
    final Field SQ_CTL_BUS_DATE = field(1553, 8, "D8", 0);
    final Field SQ_CTL_NEXT_RESNO = field(1561, 7, "D7", 0);
    final Field SQ_CTL_NEXT_GUESTNO = field(1568, 6, "D6", 0);
    final Field SQ_CTL_AUDIT_STATE = field(1574, 1, "X", 0);
    final Field SQ_CTL_AUDIT_PHASE = field(1575, 1, "D1", 0);
    final Field SQ_CTL_AUDIT_LASTKEY = field(1576, 7, "D7", 0);
    final Field SQ_RTY_REC = field(1583, 44, "X", 0);
    final Field SQ_RTY_CODE = field(1583, 3, "X", 0);
    final Field SQ_RTY_DESC = field(1586, 30, "X", 0);
    final Field SQ_RTY_BEDS = field(1616, 1, "D1", 0);
    final Field SQ_RTY_MAXOCC = field(1617, 1, "D1", 0);
    final Field SQ_RTY_RATE = field(1618, 9, "X", 0);
    final Field SQ_RTY_RATE_E = field(1618, 9, "+99999.99", 0);
    final Field SQ_RTY_RATE_P = field(1618, 9, "X", 0);
    final Field SQ_RTY_RATE_SIGN = field(1618, 1, "X", 0);
    final Field SQ_RTY_RATE_INT = field(1619, 5, "D5", 0);
    final Field SQ_RTY_RATE_POINT = field(1624, 1, "X", 0);
    final Field SQ_RTY_RATE_DEC = field(1625, 2, "D2", 0);
    final Field SQ_ROM_REC = field(1627, 16, "X", 0);
    final Field SQ_ROM_NUMBER = field(1627, 3, "D3", 0);
    final Field SQ_ROM_TYPE = field(1630, 3, "X", 0);
    final Field SQ_ROM_FLOOR = field(1633, 1, "D1", 0);
    final Field SQ_ROM_STATUS = field(1634, 1, "X", 0);
    final Field SQ_ROM_HKEEP = field(1635, 1, "X", 0);
    final Field SQ_ROM_OCCUPIED_BY = field(1636, 7, "D7", 0);
    final Field SQ_GST_REC = field(1643, 200, "X", 0);
    final Field SQ_GST_NUMBER = field(1643, 6, "D6", 0);
    final Field SQ_GST_LAST = field(1649, 25, "X", 0);
    final Field SQ_GST_FIRST = field(1674, 20, "X", 0);
    final Field SQ_GST_ADDR1 = field(1694, 30, "X", 0);
    final Field SQ_GST_ADDR2 = field(1724, 30, "X", 0);
    final Field SQ_GST_CITY = field(1754, 20, "X", 0);
    final Field SQ_GST_POSTAL = field(1774, 10, "X", 0);
    final Field SQ_GST_COUNTRY = field(1784, 2, "X", 0);
    final Field SQ_GST_PHONE = field(1786, 16, "X", 0);
    final Field SQ_GST_EMAIL = field(1802, 40, "X", 0);
    final Field SQ_GST_LOYALTY = field(1842, 1, "X", 0);
    final Field SQ_RSV_REC = field(1843, 79, "X", 0);
    final Field SQ_RSV_NUMBER = field(1843, 7, "D7", 0);
    final Field SQ_RSV_GUEST = field(1850, 6, "D6", 0);
    final Field SQ_RSV_TYPE = field(1856, 3, "X", 0);
    final Field SQ_RSV_ARRIVAL = field(1859, 8, "D8", 0);
    final Field SQ_RSV_DEPART = field(1867, 8, "D8", 0);
    final Field SQ_RSV_GUESTS = field(1875, 1, "D1", 0);
    final Field SQ_RSV_STATUS = field(1876, 1, "X", 0);
    final Field SQ_RSV_ROOM = field(1877, 3, "D3", 0);
    final Field SQ_RSV_RATE = field(1880, 9, "X", 0);
    final Field SQ_RSV_RATE_E = field(1880, 9, "+99999.99", 0);
    final Field SQ_RSV_RATE_P = field(1880, 9, "X", 0);
    final Field SQ_RSV_RATE_SIGN = field(1880, 1, "X", 0);
    final Field SQ_RSV_RATE_INT = field(1881, 5, "D5", 0);
    final Field SQ_RSV_RATE_POINT = field(1886, 1, "X", 0);
    final Field SQ_RSV_RATE_DEC = field(1887, 2, "D2", 0);
    final Field SQ_RSV_DISC = field(1889, 2, "D2", 0);
    final Field SQ_RSV_DEPOSIT = field(1891, 11, "X", 0);
    final Field SQ_RSV_DEPOSIT_E = field(1891, 11, "+9999999.99", 0);
    final Field SQ_RSV_DEPOSIT_P = field(1891, 11, "X", 0);
    final Field SQ_RSV_DEPOSIT_SIGN = field(1891, 1, "X", 0);
    final Field SQ_RSV_DEPOSIT_INT = field(1892, 7, "D7", 0);
    final Field SQ_RSV_DEPOSIT_POINT = field(1899, 1, "X", 0);
    final Field SQ_RSV_DEPOSIT_DEC = field(1900, 2, "D2", 0);
    final Field SQ_RSV_POSTED_THRU = field(1902, 8, "D8", 0);
    final Field SQ_RSV_BOOKED_ON = field(1910, 8, "D8", 0);
    final Field SQ_RSV_NEXT_SEQ = field(1918, 3, "D3", 0);
    final Field SQ_RSV_INVOICED = field(1921, 1, "X", 0);
    final Field SQ_FOL_REC = field(1922, 74, "X", 0);
    final Field SQ_FOL_RESNO = field(1922, 7, "D7", 0);
    final Field SQ_FOL_SEQ = field(1929, 3, "D3", 0);
    final Field SQ_FOL_DATE = field(1932, 8, "D8", 0);
    final Field SQ_FOL_CODE = field(1940, 4, "X", 0);
    final Field SQ_FOL_DESC = field(1944, 30, "X", 0);
    final Field SQ_FOL_AMOUNT = field(1974, 11, "X", 0);
    final Field SQ_FOL_AMOUNT_E = field(1974, 11, "+9999999.99", 0);
    final Field SQ_FOL_AMOUNT_P = field(1974, 11, "X", 0);
    final Field SQ_FOL_AMOUNT_SIGN = field(1974, 1, "X", 0);
    final Field SQ_FOL_AMOUNT_INT = field(1975, 7, "D7", 0);
    final Field SQ_FOL_AMOUNT_POINT = field(1982, 1, "X", 0);
    final Field SQ_FOL_AMOUNT_DEC = field(1983, 2, "D2", 0);
    final Field SQ_FOL_TAX = field(1985, 11, "X", 0);
    final Field SQ_FOL_TAX_E = field(1985, 11, "+9999999.99", 0);
    final Field SQ_FOL_TAX_P = field(1985, 11, "X", 0);
    final Field SQ_FOL_TAX_SIGN = field(1985, 1, "X", 0);
    final Field SQ_FOL_TAX_INT = field(1986, 7, "D7", 0);
    final Field SQ_FOL_TAX_POINT = field(1993, 1, "X", 0);
    final Field SQ_FOL_TAX_DEC = field(1994, 2, "D2", 0);
    final Field SQ_CHG_REC = field(1996, 40, "X", 0);
    final Field SQ_CHG_CODE = field(1996, 4, "X", 0);
    final Field SQ_CHG_DESC = field(2000, 30, "X", 0);
    final Field SQ_CHG_KIND = field(2030, 1, "X", 0);
    final Field SQ_CHG_TAXRATE = field(2031, 5, "X", 0);
    final Field SQ_CHG_TAXRATE_E = field(2031, 5, "99.99", 0);
    final Field SQ_CHG_TAXRATE_P = field(2031, 5, "X", 0);
    final Field SQ_CHG_TAXRATE_INT = field(2031, 2, "D2", 0);
    final Field SQ_CHG_TAXRATE_POINT = field(2033, 1, "X", 0);
    final Field SQ_CHG_TAXRATE_DEC = field(2034, 2, "D2", 0);
    final Field BIVCEDIT = field(2036, 225, "X", 0);
    final Field ED_INPUT = field(2036, 88, "X", 0);
    final Field ED_FUNCTION = field(2036, 1, "X", 0);
    final Field ED_SIGN = field(2037, 1, "X", 0);
    final Field ED_MSG_ID = field(2038, 6, "X", 0);
    final Field ED_VALUES = field(2044, 80, "X", 0);
    final Field ED_VALUE = field(2044, 20, "X", 20);
    final Field ED_FIELDS = field(2124, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2124, 10, "X", 0);
    final Field ED_DATE = field(2134, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2142, 12, "X", 0);
    final Field ED_AMOUNT = field(2154, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2159, 102, "X", 0);
    final Field ED_MSG_LINE = field(2159, 100, "X", 0);
    final Field ED_RC = field(2259, 2, "D2", 0);
    final Field RETURN_CODE = field(2261, 4, "D4", 0);
    final Field SORT_RETURN = field(2265, 4, "D4", 0);
    final DD dd_PARM_FILE = new DD("BIPARM", PARM_RECORD, WS_PARM_STATUS);
    final DD dd_LOG_FILE = new DD("JOBLOG", LOG_RECORD, WS_LOG_STATUS);
    final DD dd_BICTL_FILE = new DD("BICTL", BICTL_REC, WS_VSAM_STATUS);
    final DD dd_BIRTY_FILE = new DD("BIRTY", BIRTY_REC, WS_VSAM_STATUS);
    final DD dd_BIROM_FILE = new DD("BIROM", BIROM_REC, WS_VSAM_STATUS);
    final DD dd_BIGST_FILE = new DD("BIGST", BIGST_REC, WS_VSAM_STATUS);
    final DD dd_BIRSV_FILE = new DD("BIRSV", BIRSV_REC, WS_VSAM_STATUS);
    final DD dd_BIFOL_FILE = new DD("BIFOL", BIFOL_REC, WS_VSAM_STATUS);
    final DD dd_BICHG_FILE = new DD("BICHG", BICHG_REC, WS_VSAM_STATUS);
    final DD dd_CTL_OUT = new DD("UNLDCTL", CTL_OUT_REC, WS_OUT_STATUS);
    final DD dd_RTY_OUT = new DD("UNLDRTY", RTY_OUT_REC, WS_OUT_STATUS);
    final DD dd_ROM_OUT = new DD("UNLDROM", ROM_OUT_REC, WS_OUT_STATUS);
    final DD dd_GST_OUT = new DD("UNLDGST", GST_OUT_REC, WS_OUT_STATUS);
    final DD dd_RSV_OUT = new DD("UNLDRSV", RSV_OUT_REC, WS_OUT_STATUS);
    final DD dd_FOL_OUT = new DD("UNLDFOL", FOL_OUT_REC, WS_OUT_STATUS);
    final DD dd_CHG_OUT = new DD("UNLDCHG", CHG_OUT_REC, WS_OUT_STATUS);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVB05() {
        super(2269);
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
        zeros(WS_COUNT, 7);
        zeros(WS_FILE_NO, 1);
        zeros(WS_TOTAL_NET, 1);
        zeros(WS_TOTAL_TAX, 1);
        zeros(WS_TOTAL_DEPOSIT, 1);
        zeros(WS_TOTAL_IN, 1);
        zeros(WS_TOTAL_EDITED, 1);
        zeros(WS_LEADING, 1);
        zeros(WS_COUNT_EDITED, 1);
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
        move("CONTROL", field(1266, 12, "X", 0));
        move("ROOMTYPE", field(1278, 12, "X", 0));
        move("ROOM", field(1290, 12, "X", 0));
        move("GUEST", field(1302, 12, "X", 0));
        move("RESERVATION", field(1314, 12, "X", 0));
        move("FOLIO", field(1326, 12, "X", 0));
        move("CHARGECODE", field(1338, 12, "X", 0));
        move("FILE STATUS ", field(1505, 12, "X", 0));
        move(" AT ", field(1519, 4, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_MAIN_LINE();
    }

    void p_MAIN_LINE() {
        dd_LOG_FILE.open("OUTPUT");
        if (!eq(WS_LOG_STATUS, "00")) {
            display("BIVB05 CANNOT OPEN JOBLOG, STATUS ", WS_LOG_STATUS);
            move(12, RETURN_CODE);
            stop(RETURN_CODE);
        }
        initialize(WS_COUNTS);
        p_CHECK_PARAMETER();
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_OPEN_UNLOAD_FILES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_CONTROL();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_ROOM_TYPES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_ROOMS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_GUESTS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_RESERVATIONS();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_FOLIO_LINES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            p_UNLOAD_CHARGE_CODES();
        }
        if (!eq(WS_STOP_FLAG, "Y")) {
            dd_CTL_OUT.close();
            dd_RTY_OUT.close();
            dd_ROM_OUT.close();
            dd_GST_OUT.close();
            dd_RSV_OUT.close();
            dd_FOL_OUT.close();
            dd_CHG_OUT.close();
            p_WRITE_CONTROL_TOTALS();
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
        if (!eq(WS_PARM_TEXT, SPACE)) {
            move("BI909E", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_PARM_TEXT, ED_VALUE.at(1));
            p_WRITE_MESSAGE();
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_OPEN_UNLOAD_FILES() {
        dd_CTL_OUT.open("OUTPUT");
        dd_RTY_OUT.open("OUTPUT");
        dd_ROM_OUT.open("OUTPUT");
        dd_GST_OUT.open("OUTPUT");
        dd_RSV_OUT.open("OUTPUT");
        dd_FOL_OUT.open("OUTPUT");
        dd_CHG_OUT.open("OUTPUT");
        if (!eq(WS_OUT_STATUS, "00")) {
            display("BIVB05 CANNOT OPEN AN UNLOAD FILE, STATUS ", WS_OUT_STATUS);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_UNLOAD_CONTROL() {
        move("OPEN INPUT BICTL", WS_VSAM_WHERE);
        dd_BICTL_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_CONTROL();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(CTL_BUS_DATE, SQ_CTL_BUS_DATE);
            move(CTL_NEXT_RESNO, SQ_CTL_NEXT_RESNO);
            move(CTL_NEXT_GUESTNO, SQ_CTL_NEXT_GUESTNO);
            move(CTL_AUDIT_STATE, SQ_CTL_AUDIT_STATE);
            move(CTL_AUDIT_PHASE, SQ_CTL_AUDIT_PHASE);
            move(CTL_AUDIT_LASTKEY, SQ_CTL_AUDIT_LASTKEY);
            move(SQ_CTL_REC, CTL_OUT_REC);
            dd_CTL_OUT.write("", false);
            move(plus(WS_COUNT.at(1), 1), WS_COUNT.at(1));
            p_READ_CONTROL();
        }
        dd_BICTL_FILE.close();
    }

    void p_READ_CONTROL() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BICTL", WS_VSAM_WHERE);
            dd_BICTL_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_ROOM_TYPES() {
        move("OPEN INPUT BIRTY", WS_VSAM_WHERE);
        dd_BIRTY_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_ROOM_TYPES();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(RTY_CODE, SQ_RTY_CODE);
            move(RTY_DESC, SQ_RTY_DESC);
            move(RTY_BEDS, SQ_RTY_BEDS);
            move(RTY_MAXOCC, SQ_RTY_MAXOCC);
            move(RTY_RATE, SQ_RTY_RATE_E);
            move(SQ_RTY_REC, RTY_OUT_REC);
            dd_RTY_OUT.write("", false);
            move(plus(WS_COUNT.at(2), 1), WS_COUNT.at(2));
            p_READ_ROOM_TYPES();
        }
        dd_BIRTY_FILE.close();
    }

    void p_READ_ROOM_TYPES() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIRTY", WS_VSAM_WHERE);
            dd_BIRTY_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_ROOMS() {
        move("OPEN INPUT BIROM", WS_VSAM_WHERE);
        dd_BIROM_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_ROOMS();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(ROM_NUMBER, SQ_ROM_NUMBER);
            move(ROM_TYPE, SQ_ROM_TYPE);
            move(ROM_FLOOR, SQ_ROM_FLOOR);
            move(ROM_STATUS, SQ_ROM_STATUS);
            move(ROM_HKEEP, SQ_ROM_HKEEP);
            move(ROM_OCCUPIED_BY, SQ_ROM_OCCUPIED_BY);
            move(SQ_ROM_REC, ROM_OUT_REC);
            dd_ROM_OUT.write("", false);
            move(plus(WS_COUNT.at(3), 1), WS_COUNT.at(3));
            p_READ_ROOMS();
        }
        dd_BIROM_FILE.close();
    }

    void p_READ_ROOMS() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIROM", WS_VSAM_WHERE);
            dd_BIROM_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_GUESTS() {
        move("OPEN INPUT BIGST", WS_VSAM_WHERE);
        dd_BIGST_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_GUESTS();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(GST_NUMBER, SQ_GST_NUMBER);
            move(GST_LAST, SQ_GST_LAST);
            move(GST_FIRST, SQ_GST_FIRST);
            move(GST_ADDR1, SQ_GST_ADDR1);
            move(GST_ADDR2, SQ_GST_ADDR2);
            move(GST_CITY, SQ_GST_CITY);
            move(GST_POSTAL, SQ_GST_POSTAL);
            move(GST_COUNTRY, SQ_GST_COUNTRY);
            move(GST_PHONE, SQ_GST_PHONE);
            move(GST_EMAIL, SQ_GST_EMAIL);
            move(GST_LOYALTY, SQ_GST_LOYALTY);
            move(SQ_GST_REC, GST_OUT_REC);
            dd_GST_OUT.write("", false);
            move(plus(WS_COUNT.at(4), 1), WS_COUNT.at(4));
            p_READ_GUESTS();
        }
        dd_BIGST_FILE.close();
    }

    void p_READ_GUESTS() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIGST", WS_VSAM_WHERE);
            dd_BIGST_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_RESERVATIONS() {
        move("OPEN INPUT BIRSV", WS_VSAM_WHERE);
        dd_BIRSV_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_RESERVATIONS();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(RSV_NUMBER, SQ_RSV_NUMBER);
            move(RSV_GUEST, SQ_RSV_GUEST);
            move(RSV_TYPE, SQ_RSV_TYPE);
            move(RSV_ARRIVAL, SQ_RSV_ARRIVAL);
            move(RSV_DEPART, SQ_RSV_DEPART);
            move(RSV_GUESTS, SQ_RSV_GUESTS);
            move(RSV_STATUS, SQ_RSV_STATUS);
            move(RSV_ROOM, SQ_RSV_ROOM);
            move(RSV_RATE, SQ_RSV_RATE_E);
            move(RSV_DISC, SQ_RSV_DISC);
            move(RSV_DEPOSIT, SQ_RSV_DEPOSIT_E);
            move(plus(WS_TOTAL_DEPOSIT, RSV_DEPOSIT), WS_TOTAL_DEPOSIT);
            move(RSV_POSTED_THRU, SQ_RSV_POSTED_THRU);
            move(RSV_BOOKED_ON, SQ_RSV_BOOKED_ON);
            move(RSV_NEXT_SEQ, SQ_RSV_NEXT_SEQ);
            move(RSV_INVOICED, SQ_RSV_INVOICED);
            move(SQ_RSV_REC, RSV_OUT_REC);
            dd_RSV_OUT.write("", false);
            move(plus(WS_COUNT.at(5), 1), WS_COUNT.at(5));
            p_READ_RESERVATIONS();
        }
        dd_BIRSV_FILE.close();
    }

    void p_READ_RESERVATIONS() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIRSV", WS_VSAM_WHERE);
            dd_BIRSV_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_FOLIO_LINES() {
        move("OPEN INPUT BIFOL", WS_VSAM_WHERE);
        dd_BIFOL_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_FOLIO_LINES();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(FOL_RESNO, SQ_FOL_RESNO);
            move(FOL_SEQ, SQ_FOL_SEQ);
            move(FOL_DATE, SQ_FOL_DATE);
            move(FOL_CODE, SQ_FOL_CODE);
            move(FOL_DESC, SQ_FOL_DESC);
            move(FOL_AMOUNT, SQ_FOL_AMOUNT_E);
            move(FOL_TAX, SQ_FOL_TAX_E);
            move(plus(WS_TOTAL_NET, FOL_AMOUNT), WS_TOTAL_NET);
            move(plus(WS_TOTAL_TAX, FOL_TAX), WS_TOTAL_TAX);
            move(SQ_FOL_REC, FOL_OUT_REC);
            dd_FOL_OUT.write("", false);
            move(plus(WS_COUNT.at(6), 1), WS_COUNT.at(6));
            p_READ_FOLIO_LINES();
        }
        dd_BIFOL_FILE.close();
    }

    void p_READ_FOLIO_LINES() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BIFOL", WS_VSAM_WHERE);
            dd_BIFOL_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_UNLOAD_CHARGE_CODES() {
        move("OPEN INPUT BICHG", WS_VSAM_WHERE);
        dd_BICHG_FILE.open("INPUT");
        p_CHECK_CLUSTER_OPEN();
        p_READ_CHARGE_CODES();
        while (!(eq(WS_RECORD_FLAG, "N") || eq(WS_STOP_FLAG, "Y"))) {
            move(CHG_CODE, SQ_CHG_CODE);
            move(CHG_DESC, SQ_CHG_DESC);
            move(CHG_KIND, SQ_CHG_KIND);
            move(CHG_TAXRATE, SQ_CHG_TAXRATE_E);
            move(SQ_CHG_REC, CHG_OUT_REC);
            dd_CHG_OUT.write("", false);
            move(plus(WS_COUNT.at(7), 1), WS_COUNT.at(7));
            p_READ_CHARGE_CODES();
        }
        dd_BICHG_FILE.close();
    }

    void p_READ_CHARGE_CODES() {
        move("N", WS_RECORD_FLAG);
        if (!eq(WS_STOP_FLAG, "Y")) {
            move("READ NEXT BICHG", WS_VSAM_WHERE);
            dd_BICHG_FILE.read(true, null);
            p_CHECK_READ();
        }
    }

    void p_WRITE_CONTROL_TOTALS() {
        move(1, WS_FILE_NO);
        while (!((cmp(WS_FILE_NO, 7) > 0))) {
            move("BI912I", ED_MSG_ID);
            move(SPACE, ED_VALUES);
            move(WS_COUNT.at(WS_FILE_NO), WS_COUNT_EDITED);
            p_EDIT_COUNT();
            move(WS_TOTAL_TEXT, ED_VALUE.at(1));
            move(WS_FILE_NAME.at(WS_FILE_NO), ED_VALUE.at(2));
            p_WRITE_MESSAGE();
            move(plus(WS_FILE_NO, 1), WS_FILE_NO);
        }
        move("BI914I", ED_MSG_ID);
        move(SPACE, ED_VALUES);
        move(WS_TOTAL_NET, WS_TOTAL_IN);
        p_EDIT_TOTAL();
        move(WS_TOTAL_TEXT, ED_VALUE.at(1));
        move(WS_TOTAL_TAX, WS_TOTAL_IN);
        p_EDIT_TOTAL();
        move(WS_TOTAL_TEXT, ED_VALUE.at(2));
        move(WS_TOTAL_DEPOSIT, WS_TOTAL_IN);
        p_EDIT_TOTAL();
        move(WS_TOTAL_TEXT, ED_VALUE.at(3));
        p_WRITE_MESSAGE();
    }

    void p_EDIT_TOTAL() {
        move(WS_TOTAL_IN, WS_TOTAL_EDITED);
        move(ZERO, WS_LEADING);
        tally(WS_LEADING, WS_TOTAL_EDITED, "LEADING", SPACE);
        move(WS_TOTAL_EDITED.part(plus(WS_LEADING, 1)), WS_TOTAL_TEXT);
    }

    void p_EDIT_COUNT() {
        move(ZERO, WS_LEADING);
        tally(WS_LEADING, WS_COUNT_EDITED, "LEADING", SPACE);
        move(WS_COUNT_EDITED.part(plus(WS_LEADING, 1)), WS_TOTAL_TEXT);
    }

    void p_WRITE_MESSAGE() {
        move("M", ED_FUNCTION);
        edit(BIVCEDIT);
        move(ED_MSG_LINE, LOG_RECORD);
        dd_LOG_FILE.write("", false);
    }

    void p_CHECK_CLUSTER_OPEN() {
        if (!eq(WS_VSAM_STATUS, "00")) {
            display("BIVB05 ", WS_FILE_DETAIL);
            move(12, WS_RC);
            move("Y", WS_STOP_FLAG);
        }
    }

    void p_CHECK_READ() {
        if (eq(WS_VSAM_STATUS, "00")) {
            move("Y", WS_RECORD_FLAG);
        } else if (eq(WS_VSAM_STATUS, "10")) {
            // CONTINUE
        } else {
            p_VSAM_FAILED();
        }
    }

    void p_VSAM_FAILED() {
        display("BIVB05 ", WS_FILE_DETAIL);
        move(16, WS_RC);
        move("Y", WS_STOP_FLAG);
    }
}
