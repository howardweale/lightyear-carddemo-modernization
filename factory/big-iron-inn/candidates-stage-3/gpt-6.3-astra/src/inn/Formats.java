package inn;

// External fixed-width layouts mapped to the internal VSAM records.
final class Formats extends Cobol {
    final Field BICTL_REC = field(180, 40, "X", 0);
    final Field SQ_CTL_REC = field(1553, 30, "X", 0);
    final Field CTL_CHANGE_COUNT = field(211, 4, "P7", 0);
    final Field CTL_BUS_DATE = field(181, 8, "D8", 0);
    final Field SQ_CTL_BUS_DATE = field(1553, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(189, 7, "D7", 0);
    final Field SQ_CTL_NEXT_RESNO = field(1561, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(196, 6, "D6", 0);
    final Field SQ_CTL_NEXT_GUESTNO = field(1568, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(202, 1, "X", 0);
    final Field SQ_CTL_AUDIT_STATE = field(1574, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(203, 1, "D1", 0);
    final Field SQ_CTL_AUDIT_PHASE = field(1575, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(204, 7, "D7", 0);
    final Field SQ_CTL_AUDIT_LASTKEY = field(1576, 7, "D7", 0);
    final Field BIRTY_REC = field(220, 48, "X", 0);
    final Field SQ_RTY_REC = field(1583, 44, "X", 0);
    final Field RTY_CHANGE_COUNT = field(259, 4, "P7", 0);
    final Field RTY_CODE = field(220, 3, "X", 0);
    final Field SQ_RTY_CODE = field(1583, 3, "X", 0);
    final Field RTY_DESC = field(223, 30, "X", 0);
    final Field SQ_RTY_DESC = field(1586, 30, "X", 0);
    final Field RTY_BEDS = field(253, 1, "D1", 0);
    final Field SQ_RTY_BEDS = field(1616, 1, "D1", 0);
    final Field RTY_MAXOCC = field(254, 1, "D1", 0);
    final Field SQ_RTY_MAXOCC = field(1617, 1, "D1", 0);
    final Field RTY_RATE = field(255, 4, "P7sv2", 0);
    final Field SQ_RTY_RATE_E = field(1618, 9, "+99999.99", 0);
    final Field BIROM_REC = field(268, 24, "X", 0);
    final Field SQ_ROM_REC = field(1627, 16, "X", 0);
    final Field ROM_CHANGE_COUNT = field(287, 4, "P7", 0);
    final Field ROM_NUMBER = field(268, 3, "D3", 0);
    final Field SQ_ROM_NUMBER = field(1627, 3, "D3", 0);
    final Field ROM_TYPE = field(271, 3, "X", 0);
    final Field SQ_ROM_TYPE = field(1630, 3, "X", 0);
    final Field ROM_FLOOR = field(277, 1, "D1", 0);
    final Field SQ_ROM_FLOOR = field(1633, 1, "D1", 0);
    final Field ROM_STATUS = field(278, 1, "X", 0);
    final Field SQ_ROM_STATUS = field(1634, 1, "X", 0);
    final Field ROM_HKEEP = field(279, 1, "X", 0);
    final Field SQ_ROM_HKEEP = field(1635, 1, "X", 0);
    final Field ROM_OCCUPIED_BY = field(280, 7, "D7", 0);
    final Field SQ_ROM_OCCUPIED_BY = field(1636, 7, "D7", 0);
    final Field BIGST_REC = field(292, 208, "X", 0);
    final Field SQ_GST_REC = field(1643, 200, "X", 0);
    final Field GST_CHANGE_COUNT = field(492, 4, "P7", 0);
    final Field GST_NUMBER = field(292, 6, "D6", 0);
    final Field SQ_GST_NUMBER = field(1643, 6, "D6", 0);
    final Field GST_LAST = field(298, 25, "X", 0);
    final Field SQ_GST_LAST = field(1649, 25, "X", 0);
    final Field GST_FIRST = field(323, 20, "X", 0);
    final Field SQ_GST_FIRST = field(1674, 20, "X", 0);
    final Field GST_ADDR1 = field(343, 30, "X", 0);
    final Field SQ_GST_ADDR1 = field(1694, 30, "X", 0);
    final Field GST_ADDR2 = field(373, 30, "X", 0);
    final Field SQ_GST_ADDR2 = field(1724, 30, "X", 0);
    final Field GST_CITY = field(403, 20, "X", 0);
    final Field SQ_GST_CITY = field(1754, 20, "X", 0);
    final Field GST_POSTAL = field(423, 10, "X", 0);
    final Field SQ_GST_POSTAL = field(1774, 10, "X", 0);
    final Field GST_COUNTRY = field(433, 2, "X", 0);
    final Field SQ_GST_COUNTRY = field(1784, 2, "X", 0);
    final Field GST_PHONE = field(435, 16, "X", 0);
    final Field SQ_GST_PHONE = field(1786, 16, "X", 0);
    final Field GST_EMAIL = field(451, 40, "X", 0);
    final Field SQ_GST_EMAIL = field(1802, 40, "X", 0);
    final Field GST_LOYALTY = field(491, 1, "X", 0);
    final Field SQ_GST_LOYALTY = field(1842, 1, "X", 0);
    final Field BIRSV_REC = field(500, 96, "X", 0);
    final Field SQ_RSV_REC = field(1843, 79, "X", 0);
    final Field RSV_CHANGE_COUNT = field(583, 4, "P7", 0);
    final Field RSV_NUMBER = field(500, 7, "D7", 0);
    final Field SQ_RSV_NUMBER = field(1843, 7, "D7", 0);
    final Field RSV_GUEST = field(518, 6, "D6", 0);
    final Field SQ_RSV_GUEST = field(1850, 6, "D6", 0);
    final Field RSV_TYPE = field(507, 3, "X", 0);
    final Field SQ_RSV_TYPE = field(1856, 3, "X", 0);
    final Field RSV_ARRIVAL = field(510, 8, "D8", 0);
    final Field SQ_RSV_ARRIVAL = field(1859, 8, "D8", 0);
    final Field RSV_DEPART = field(539, 8, "D8", 0);
    final Field SQ_RSV_DEPART = field(1867, 8, "D8", 0);
    final Field RSV_GUESTS = field(547, 1, "D1", 0);
    final Field SQ_RSV_GUESTS = field(1875, 1, "D1", 0);
    final Field RSV_STATUS = field(548, 1, "X", 0);
    final Field SQ_RSV_STATUS = field(1876, 1, "X", 0);
    final Field RSV_ROOM = field(549, 3, "D3", 0);
    final Field SQ_RSV_ROOM = field(1877, 3, "D3", 0);
    final Field RSV_RATE = field(552, 4, "P7sv2", 0);
    final Field SQ_RSV_RATE_E = field(1880, 9, "+99999.99", 0);
    final Field RSV_DISC = field(556, 2, "D2", 0);
    final Field SQ_RSV_DISC = field(1889, 2, "D2", 0);
    final Field RSV_DEPOSIT = field(558, 5, "P9sv2", 0);
    final Field SQ_RSV_DEPOSIT_E = field(1891, 11, "+9999999.99", 0);
    final Field RSV_POSTED_THRU = field(563, 8, "D8", 0);
    final Field SQ_RSV_POSTED_THRU = field(1902, 8, "D8", 0);
    final Field RSV_BOOKED_ON = field(571, 8, "D8", 0);
    final Field SQ_RSV_BOOKED_ON = field(1910, 8, "D8", 0);
    final Field RSV_NEXT_SEQ = field(579, 3, "D3", 0);
    final Field SQ_RSV_NEXT_SEQ = field(1918, 3, "D3", 0);
    final Field RSV_INVOICED = field(582, 1, "X", 0);
    final Field SQ_RSV_INVOICED = field(1921, 1, "X", 0);
    final Field BIFOL_REC = field(596, 80, "X", 0);
    final Field SQ_FOL_REC = field(1922, 74, "X", 0);
    final Field FOL_CHANGE_COUNT = field(658, 4, "P7", 0);
    final Field FOL_RESNO = field(596, 7, "D7", 0);
    final Field SQ_FOL_RESNO = field(1922, 7, "D7", 0);
    final Field FOL_SEQ = field(603, 3, "D3", 0);
    final Field SQ_FOL_SEQ = field(1929, 3, "D3", 0);
    final Field FOL_DATE = field(606, 8, "D8", 0);
    final Field SQ_FOL_DATE = field(1932, 8, "D8", 0);
    final Field FOL_CODE = field(614, 4, "X", 0);
    final Field SQ_FOL_CODE = field(1940, 4, "X", 0);
    final Field FOL_DESC = field(618, 30, "X", 0);
    final Field SQ_FOL_DESC = field(1944, 30, "X", 0);
    final Field FOL_AMOUNT = field(648, 5, "P9sv2", 0);
    final Field SQ_FOL_AMOUNT_E = field(1974, 11, "+9999999.99", 0);
    final Field FOL_TAX = field(653, 5, "P9sv2", 0);
    final Field SQ_FOL_TAX_E = field(1985, 11, "+9999999.99", 0);
    final Field BICHG_REC = field(676, 48, "X", 0);
    final Field SQ_CHG_REC = field(1996, 40, "X", 0);
    final Field CHG_CHANGE_COUNT = field(714, 4, "P7", 0);
    final Field CHG_CODE = field(676, 4, "X", 0);
    final Field SQ_CHG_CODE = field(1996, 4, "X", 0);
    final Field CHG_DESC = field(680, 30, "X", 0);
    final Field SQ_CHG_DESC = field(2000, 30, "X", 0);
    final Field CHG_KIND = field(710, 1, "X", 0);
    final Field SQ_CHG_KIND = field(2030, 1, "X", 0);
    final Field CHG_TAXRATE = field(711, 3, "P4sv2", 0);
    final Field SQ_CHG_TAXRATE_E = field(2031, 5, "99.99", 0);
    final Field CTL_KEY = field(180, 1, "D1", 0);
    final Field ROM_P1_NUMBER = field(274, 3, "D3", 0);
    final Field RSV_P2_ARRIVAL = field(524, 8, "D8", 0);
    final Field RSV_P2_NUMBER = field(532, 7, "D7", 0);
    Formats() { super(2269); }

    int width(String name) {
        return switch (name) {
            case "BICTL" -> SQ_CTL_REC.len;
            case "BIRTY" -> SQ_RTY_REC.len;
            case "BIROM" -> SQ_ROM_REC.len;
            case "BIGST" -> SQ_GST_REC.len;
            case "BIRSV" -> SQ_RSV_REC.len;
            case "BIFOL" -> SQ_FOL_REC.len;
            case "BICHG" -> SQ_CHG_REC.len;
            default -> throw new IllegalArgumentException(name);
        };
    }

    String decode(String name, String row) {
        switch (name) {
            case "BICTL":
                move(SPACE, BICTL_REC);
                move(0, CTL_CHANGE_COUNT);
                move(row, SQ_CTL_REC);
                move(SQ_CTL_BUS_DATE, CTL_BUS_DATE);
                move(SQ_CTL_NEXT_RESNO, CTL_NEXT_RESNO);
                move(SQ_CTL_NEXT_GUESTNO, CTL_NEXT_GUESTNO);
                move(SQ_CTL_AUDIT_STATE, CTL_AUDIT_STATE);
                move(SQ_CTL_AUDIT_PHASE, CTL_AUDIT_PHASE);
                move(SQ_CTL_AUDIT_LASTKEY, CTL_AUDIT_LASTKEY);
                move(1, CTL_KEY);
                return BICTL_REC.raw();
            case "BIRTY":
                move(SPACE, BIRTY_REC);
                move(0, RTY_CHANGE_COUNT);
                move(row, SQ_RTY_REC);
                move(SQ_RTY_CODE, RTY_CODE);
                move(SQ_RTY_DESC, RTY_DESC);
                move(SQ_RTY_BEDS, RTY_BEDS);
                move(SQ_RTY_MAXOCC, RTY_MAXOCC);
                move(SQ_RTY_RATE_E, RTY_RATE);
                return BIRTY_REC.raw();
            case "BIROM":
                move(SPACE, BIROM_REC);
                move(0, ROM_CHANGE_COUNT);
                move(row, SQ_ROM_REC);
                move(SQ_ROM_NUMBER, ROM_NUMBER);
                move(SQ_ROM_TYPE, ROM_TYPE);
                move(SQ_ROM_FLOOR, ROM_FLOOR);
                move(SQ_ROM_STATUS, ROM_STATUS);
                move(SQ_ROM_HKEEP, ROM_HKEEP);
                move(SQ_ROM_OCCUPIED_BY, ROM_OCCUPIED_BY);
                move(ROM_NUMBER, ROM_P1_NUMBER);
                return BIROM_REC.raw();
            case "BIGST":
                move(SPACE, BIGST_REC);
                move(0, GST_CHANGE_COUNT);
                move(row, SQ_GST_REC);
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
                return BIGST_REC.raw();
            case "BIRSV":
                move(SPACE, BIRSV_REC);
                move(0, RSV_CHANGE_COUNT);
                move(row, SQ_RSV_REC);
                move(SQ_RSV_NUMBER, RSV_NUMBER);
                move(SQ_RSV_GUEST, RSV_GUEST);
                move(SQ_RSV_TYPE, RSV_TYPE);
                move(SQ_RSV_ARRIVAL, RSV_ARRIVAL);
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
                move(RSV_NUMBER, RSV_P2_NUMBER);
                move(RSV_ARRIVAL, RSV_P2_ARRIVAL);
                return BIRSV_REC.raw();
            case "BIFOL":
                move(SPACE, BIFOL_REC);
                move(0, FOL_CHANGE_COUNT);
                move(row, SQ_FOL_REC);
                move(SQ_FOL_RESNO, FOL_RESNO);
                move(SQ_FOL_SEQ, FOL_SEQ);
                move(SQ_FOL_DATE, FOL_DATE);
                move(SQ_FOL_CODE, FOL_CODE);
                move(SQ_FOL_DESC, FOL_DESC);
                move(SQ_FOL_AMOUNT_E, FOL_AMOUNT);
                move(SQ_FOL_TAX_E, FOL_TAX);
                return BIFOL_REC.raw();
            case "BICHG":
                move(SPACE, BICHG_REC);
                move(0, CHG_CHANGE_COUNT);
                move(row, SQ_CHG_REC);
                move(SQ_CHG_CODE, CHG_CODE);
                move(SQ_CHG_DESC, CHG_DESC);
                move(SQ_CHG_KIND, CHG_KIND);
                move(SQ_CHG_TAXRATE_E, CHG_TAXRATE);
                return BICHG_REC.raw();
            default: throw new IllegalArgumentException(name);
        }
    }

    String encode(String name, String row) {
        switch (name) {
            case "BICTL":
                move(row, BICTL_REC);
                move(CTL_BUS_DATE, SQ_CTL_BUS_DATE);
                move(CTL_NEXT_RESNO, SQ_CTL_NEXT_RESNO);
                move(CTL_NEXT_GUESTNO, SQ_CTL_NEXT_GUESTNO);
                move(CTL_AUDIT_STATE, SQ_CTL_AUDIT_STATE);
                move(CTL_AUDIT_PHASE, SQ_CTL_AUDIT_PHASE);
                move(CTL_AUDIT_LASTKEY, SQ_CTL_AUDIT_LASTKEY);
                return SQ_CTL_REC.raw();
            case "BIRTY":
                move(row, BIRTY_REC);
                move(RTY_CODE, SQ_RTY_CODE);
                move(RTY_DESC, SQ_RTY_DESC);
                move(RTY_BEDS, SQ_RTY_BEDS);
                move(RTY_MAXOCC, SQ_RTY_MAXOCC);
                move(RTY_RATE, SQ_RTY_RATE_E);
                return SQ_RTY_REC.raw();
            case "BIROM":
                move(row, BIROM_REC);
                move(ROM_NUMBER, SQ_ROM_NUMBER);
                move(ROM_TYPE, SQ_ROM_TYPE);
                move(ROM_FLOOR, SQ_ROM_FLOOR);
                move(ROM_STATUS, SQ_ROM_STATUS);
                move(ROM_HKEEP, SQ_ROM_HKEEP);
                move(ROM_OCCUPIED_BY, SQ_ROM_OCCUPIED_BY);
                return SQ_ROM_REC.raw();
            case "BIGST":
                move(row, BIGST_REC);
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
                return SQ_GST_REC.raw();
            case "BIRSV":
                move(row, BIRSV_REC);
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
                move(RSV_POSTED_THRU, SQ_RSV_POSTED_THRU);
                move(RSV_BOOKED_ON, SQ_RSV_BOOKED_ON);
                move(RSV_NEXT_SEQ, SQ_RSV_NEXT_SEQ);
                move(RSV_INVOICED, SQ_RSV_INVOICED);
                return SQ_RSV_REC.raw();
            case "BIFOL":
                move(row, BIFOL_REC);
                move(FOL_RESNO, SQ_FOL_RESNO);
                move(FOL_SEQ, SQ_FOL_SEQ);
                move(FOL_DATE, SQ_FOL_DATE);
                move(FOL_CODE, SQ_FOL_CODE);
                move(FOL_DESC, SQ_FOL_DESC);
                move(FOL_AMOUNT, SQ_FOL_AMOUNT_E);
                move(FOL_TAX, SQ_FOL_TAX_E);
                return SQ_FOL_REC.raw();
            case "BICHG":
                move(row, BICHG_REC);
                move(CHG_CODE, SQ_CHG_CODE);
                move(CHG_DESC, SQ_CHG_DESC);
                move(CHG_KIND, SQ_CHG_KIND);
                move(CHG_TAXRATE, SQ_CHG_TAXRATE_E);
                return SQ_CHG_REC.raw();
            default: throw new IllegalArgumentException(name);
        }
    }
}
