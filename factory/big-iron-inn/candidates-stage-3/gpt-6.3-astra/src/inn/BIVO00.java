package inn;

// Main menu and transaction selection.
final class BIVO00 extends Online {
    final Field WS_PROGRAM = field(0, 8, "X", 0);
    final Field WS_FUNCTION = field(8, 3, "X", 0);
    final Field WS_SCREEN_ID = field(11, 5, "X", 0);
    final Field WS_RESP = field(16, 4, "B8s", 0);
    final Field WS_RESP2 = field(20, 4, "B8s", 0);
    final Field WS_PROGRAM_VALUES = field(24, 72, "X", 0);
    final Field WS_PROGRAM_TABLE = field(24, 72, "X", 0);
    final Field PT_ENTRY = field(24, 9, "X", 9);
    final Field PT_KEY = field(24, 1, "X", 9);
    final Field PT_PROGRAM = field(25, 8, "X", 9);
    final Field WS_TARGET_PROGRAM = field(96, 8, "X", 0);
    final Field WS_FILE_VALUES = field(104, 63, "X", 0);
    final Field WS_FILE_TABLE = field(104, 63, "X", 0);
    final Field FT_ENTRY = field(104, 9, "X", 9);
    final Field FT_NAME = field(104, 8, "X", 9);
    final Field FT_UPDATE = field(112, 1, "X", 9);
    final Field WS_FILE_X = field(167, 1, "D1", 0);
    final Field WS_FILE_STATE = field(168, 12, "X", 0);
    final Field WS_ENABLE_STATUS = field(168, 4, "B8s", 0);
    final Field WS_OPEN_STATUS = field(172, 4, "B8s", 0);
    final Field WS_UPDATE_STATUS = field(176, 4, "B8s", 0);
    final Field WS_MENU_INPUT = field(180, 1, "X", 0);
    final Field MI_SELECTION = field(180, 1, "X", 0);
    final Field WS_FLAGS = field(181, 2, "X", 0);
    final Field WS_SEND_MODE = field(181, 1, "X", 0);
    final Field WS_SELECTION_FLAG = field(182, 1, "X", 0);
    final Field WS_DATE_TEXT = field(183, 10, "X", 0);
    final Field WS_BUSINESS_DATE = field(193, 8, "D8", 0);
    final Field WS_MESSAGE = field(201, 79, "X", 0);
    final Field WS_END_TEXT = field(280, 79, "X", 0);
    final Field WS_END_LENGTH = field(359, 2, "B4s", 0);
    final Field BICTL_REC = field(361, 40, "X", 0);
    final Field CTL_KEY = field(361, 1, "D1", 0);
    final Field CTL_BUS_DATE = field(362, 8, "D8", 0);
    final Field CTL_NEXT_RESNO = field(370, 7, "D7", 0);
    final Field CTL_NEXT_GUESTNO = field(377, 6, "D6", 0);
    final Field CTL_AUDIT_STATE = field(383, 1, "X", 0);
    final Field CTL_AUDIT_PHASE = field(384, 1, "D1", 0);
    final Field CTL_AUDIT_LASTKEY = field(385, 7, "D7", 0);
    final Field CTL_CHANGE_COUNT = field(392, 4, "P7", 0);
    final Field BIVCCOMM = field(401, 1485, "X", 0);
    final Field CA_HEADER = field(401, 38, "X", 0);
    final Field CA_EYECATCHER = field(401, 4, "X", 0);
    final Field CA_PROGRAM = field(405, 8, "X", 0);
    final Field CA_FUNCTION = field(413, 3, "X", 0);
    final Field CA_SCREEN = field(416, 5, "X", 0);
    final Field CA_STATE = field(421, 1, "X", 0);
    final Field CA_ACTION = field(422, 1, "X", 0);
    final Field CA_BUSINESS_DATE = field(423, 8, "D8", 0);
    final Field CA_AUDIT_STATE = field(431, 1, "X", 0);
    final Field CA_FILE_HOLD = field(432, 1, "X", 0);
    final Field CA_NEXT_MSG_ID = field(433, 6, "X", 0);
    final Field CA_KEYS = field(439, 27, "X", 0);
    final Field CA_RES_NO = field(439, 7, "D7", 0);
    final Field CA_GUEST_NO = field(446, 6, "D6", 0);
    final Field CA_ROOM_NO = field(452, 3, "D3", 0);
    final Field CA_ROOM_TYPE = field(455, 3, "X", 0);
    final Field CA_CHARGE_CODE = field(458, 4, "X", 0);
    final Field CA_FOLIO_SEQ = field(462, 3, "D3", 0);
    final Field CA_FLOOR = field(465, 1, "D1", 0);
    final Field CA_COUNTERS = field(466, 89, "X", 0);
    final Field CA_COUNTER_USED = field(466, 1, "D1", 0);
    final Field CA_COUNTER = field(467, 22, "X", 22);
    final Field CA_CNT_FILE = field(467, 8, "X", 22);
    final Field CA_CNT_KEY = field(475, 10, "X", 22);
    final Field CA_CNT_VALUE = field(485, 4, "P7", 22);
    final Field CA_LINK = field(555, 113, "X", 0);
    final Field CA_RETURN_FUNCTION = field(555, 3, "X", 0);
    final Field CA_RETURN_PAGE = field(558, 3, "D3", 0);
    final Field CA_RETURN_INPUT = field(561, 80, "X", 0);
    final Field CA_LINK_TYPE = field(641, 3, "X", 0);
    final Field CA_LINK_ARRIVAL = field(644, 8, "D8", 0);
    final Field CA_LINK_DEPARTURE = field(652, 8, "D8", 0);
    final Field CA_LINK_GUESTS = field(660, 1, "D1", 0);
    final Field CA_LINK_ACTION = field(661, 1, "X", 0);
    final Field CA_LINK_MSG_ID = field(662, 6, "X", 0);
    final Field CA_PAGING = field(668, 18, "X", 0);
    final Field CA_PAGE_NO = field(668, 3, "D3", 0);
    final Field CA_PAGE_EDGE = field(671, 1, "X", 0);
    final Field CA_PAGE_PATH = field(672, 8, "X", 0);
    final Field CA_SWEEP_COUNTS = field(680, 6, "X", 0);
    final Field CA_SWEEP_SKIPPED = field(680, 2, "P3", 0);
    final Field CA_SWEEP_SERVICE = field(682, 2, "P3", 0);
    final Field CA_SWEEP_CLEANED = field(684, 2, "P3", 0);
    final Field CA_INPUT = field(686, 1200, "X", 0);
    final Field BIVCAUD = field(1886, 80, "X", 0);
    final Field AU_BUSINESS_DATE = field(1886, 8, "D8", 0);
    final Field AU_TRANSID = field(1894, 4, "X", 0);
    final Field AU_FUNCTION = field(1898, 3, "X", 0);
    final Field AU_ACTION = field(1901, 1, "X", 0);
    final Field AU_FILE = field(1902, 3, "X", 0);
    final Field AU_KEY = field(1905, 10, "X", 0);
    final Field AU_TERMID = field(1915, 4, "X", 0);
    final Field BIVCATTR = field(1966, 34, "X", 0);
    final Field AT_INPUT = field(1966, 10, "X", 0);
    final Field AT_UNPROT = field(1966, 1, "X", 0);
    final Field AT_UNPROT_FSET = field(1967, 1, "X", 0);
    final Field AT_UNPROT_BRT = field(1968, 1, "X", 0);
    final Field AT_UNPROT_BRT_FSET = field(1969, 1, "X", 0);
    final Field AT_UNPROT_DRK = field(1970, 1, "X", 0);
    final Field AT_UNPROT_DRK_FSET = field(1971, 1, "X", 0);
    final Field AT_NUM = field(1972, 1, "X", 0);
    final Field AT_NUM_FSET = field(1973, 1, "X", 0);
    final Field AT_NUM_BRT = field(1974, 1, "X", 0);
    final Field AT_NUM_BRT_FSET = field(1975, 1, "X", 0);
    final Field AT_OUTPUT = field(1976, 10, "X", 0);
    final Field AT_PROT = field(1976, 1, "X", 0);
    final Field AT_PROT_FSET = field(1977, 1, "X", 0);
    final Field AT_PROT_BRT = field(1978, 1, "X", 0);
    final Field AT_PROT_BRT_FSET = field(1979, 1, "X", 0);
    final Field AT_PROT_DRK = field(1980, 1, "X", 0);
    final Field AT_ASKIP = field(1981, 1, "X", 0);
    final Field AT_ASKIP_FSET = field(1982, 1, "X", 0);
    final Field AT_ASKIP_BRT = field(1983, 1, "X", 0);
    final Field AT_ASKIP_BRT_FSET = field(1984, 1, "X", 0);
    final Field AT_ASKIP_DRK = field(1985, 1, "X", 0);
    final Field AT_COLORS = field(1986, 8, "X", 0);
    final Field AT_COLOR_DEFAULT = field(1986, 1, "X", 0);
    final Field AT_COLOR_BLUE = field(1987, 1, "X", 0);
    final Field AT_COLOR_RED = field(1988, 1, "X", 0);
    final Field AT_COLOR_PINK = field(1989, 1, "X", 0);
    final Field AT_COLOR_GREEN = field(1990, 1, "X", 0);
    final Field AT_COLOR_TURQUOISE = field(1991, 1, "X", 0);
    final Field AT_COLOR_YELLOW = field(1992, 1, "X", 0);
    final Field AT_COLOR_NEUTRAL = field(1993, 1, "X", 0);
    final Field AT_HIGHLIGHTS = field(1994, 4, "X", 0);
    final Field AT_HILIGHT_DEFAULT = field(1994, 1, "X", 0);
    final Field AT_HILIGHT_BLINK = field(1995, 1, "X", 0);
    final Field AT_HILIGHT_REVERSE = field(1996, 1, "X", 0);
    final Field AT_HILIGHT_UNDERLINE = field(1997, 1, "X", 0);
    final Field AT_CURSOR_LENGTH = field(1998, 2, "B4s", 0);
    final Field BIVCEDIT = field(2000, 225, "X", 0);
    final Field ED_INPUT = field(2000, 88, "X", 0);
    final Field ED_FUNCTION = field(2000, 1, "X", 0);
    final Field ED_SIGN = field(2001, 1, "X", 0);
    final Field ED_MSG_ID = field(2002, 6, "X", 0);
    final Field ED_VALUES = field(2008, 80, "X", 0);
    final Field ED_VALUE = field(2008, 20, "X", 20);
    final Field ED_FIELDS = field(2088, 35, "X", 0);
    final Field ED_DATE_TEXT = field(2088, 10, "X", 0);
    final Field ED_DATE = field(2098, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(2106, 12, "X", 0);
    final Field ED_AMOUNT = field(2118, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(2123, 102, "X", 0);
    final Field ED_MSG_LINE = field(2123, 100, "X", 0);
    final Field ED_RC = field(2223, 2, "D2", 0);
    final Field BIVCERR = field(2225, 193, "X", 0);
    final Field ER_EYECATCHER = field(2225, 4, "X", 0);
    final Field ER_KIND = field(2229, 1, "X", 0);
    final Field ER_PROGRAM = field(2230, 8, "X", 0);
    final Field ER_PARAGRAPH = field(2238, 30, "X", 0);
    final Field ER_COMMAND = field(2268, 30, "X", 0);
    final Field ER_RESP = field(2298, 8, "D8s", 0);
    final Field ER_RESP2 = field(2306, 8, "D8s", 0);
    final Field ER_FILE = field(2314, 8, "X", 0);
    final Field ER_RIDFLD = field(2322, 10, "X", 0);
    final Field ER_ABCODE = field(2332, 4, "X", 0);
    final Field ER_TRANSID = field(2336, 4, "X", 0);
    final Field ER_TERMID = field(2340, 4, "X", 0);
    final Field ER_FUNCTION = field(2344, 3, "X", 0);
    final Field ER_ROLLBACK = field(2347, 1, "X", 0);
    final Field ER_DETAIL = field(2348, 70, "X", 0);
    final Field BI00AI = field(2418, 117, "X", 0);
    final Field BI00AO = field(2418, 117, "X", 0);
    final Field HDDATEO = field(2435, 10, "X", 0);
    final Field MENUSELL = field(2445, 2, "B4s", 0);
    final Field MENUSELA = field(2447, 1, "X", 0);
    final Field MENUSELI = field(2450, 1, "X", 0);
    final Field MENUSELO = field(2450, 1, "X", 0);
    final Field MSGLINEO = field(2456, 79, "X", 0);
    final Field DFHCOMMAREA = field(2535, 4096, "X", 0);
    final Field EIBCALEN = field(6631, 5, "D5", 0);
    final Field EIBTRMID = field(6636, 4, "X", 0);
    final Field EIBTRNID = field(6640, 4, "X", 0);
    final Field EIBAID = field(6644, 5, "X", 0);
    final Field PT_INDEX = field(6649, 6, "D6", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVO00() {
        super(6655);
        zeros(WS_RESP, 1);
        zeros(WS_RESP2, 1);
        zeros(WS_FILE_X, 1);
        zeros(WS_ENABLE_STATUS, 1);
        zeros(WS_OPEN_STATUS, 1);
        zeros(WS_UPDATE_STATUS, 1);
        zeros(WS_BUSINESS_DATE, 1);
        zeros(WS_END_LENGTH, 1);
        zeros(CTL_KEY, 1);
        zeros(CTL_BUS_DATE, 1);
        zeros(CTL_NEXT_RESNO, 1);
        zeros(CTL_NEXT_GUESTNO, 1);
        zeros(CTL_AUDIT_PHASE, 1);
        zeros(CTL_AUDIT_LASTKEY, 1);
        zeros(CTL_CHANGE_COUNT, 1);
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
        move("BIVO00", WS_PROGRAM);
        move("F00", WS_FUNCTION);
        move("BI00A", WS_SCREEN_ID);
        move("1BIVO01", field(24, 9, "X", 0));
        move("2BIVO02", field(33, 9, "X", 0));
        move("3BIVO03", field(42, 9, "X", 0));
        move("4BIVO04", field(51, 9, "X", 0));
        move("5BIVO05", field(60, 9, "X", 0));
        move("6BIVO06", field(69, 9, "X", 0));
        move("7BIVO07", field(78, 9, "X", 0));
        move("8BIVO08", field(87, 9, "X", 0));
        move("BICTL   U", field(104, 9, "X", 0));
        move("BIRTY   U", field(113, 9, "X", 0));
        move("BIROM   U", field(122, 9, "X", 0));
        move("BIGST   U", field(131, 9, "X", 0));
        move("BIRSV   U", field(140, 9, "X", 0));
        move("BIFOL   N", field(149, 9, "X", 0));
        move("BICHG   N", field(158, 9, "X", 0));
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
        p_MENU_MAIN();
    }

    void p_MENU_MAIN() {
        if (eq(EIBCALEN, BIVCCOMM.len)) {
            move(DFHCOMMAREA.part(1, BIVCCOMM.len), BIVCCOMM);
        } else {
            initialize(BIVCCOMM);
        }
        p_READ_CONTROL();
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            p_START_MENU();
        } else {
            move(CA_INPUT.part(1, WS_MENU_INPUT.len), WS_MENU_INPUT);
            p_SET_CONTEXT();
            if (eq(EIBAID, "ENTER")) {
                p_SELECT_FUNCTION();
            } else if (eq(EIBAID, "F3")) {
                p_END_SESSION();
            } else {
                p_REJECT_KEY();
            }
        }
        p_END_TASK();
    }

    void p_END_TASK() {
        finish("BV00", BIVCCOMM);
        move("END-TASK", ER_PARAGRAPH);
        move("RETURN TRANSID BV00", ER_COMMAND);
        p_CICS_FAILURE();
    }

    void p_START_MENU() {
        move(SPACE, WS_MESSAGE);
        if (eq(CA_EYECATCHER, "BIVC") && !eq(CA_NEXT_MSG_ID, SPACE)) {
            move(CA_NEXT_MSG_ID, ED_MSG_ID);
            p_FORMAT_MESSAGE();
        }
        initialize(BIVCCOMM);
        move("BIVC", CA_EYECATCHER);
        p_SET_CONTEXT();
        p_CHECK_FILES();
        move(SPACE, WS_MENU_INPUT);
        move("R", WS_SELECTION_FLAG);
        move("E", WS_SEND_MODE);
        p_SEND_MENU();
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

    void p_CHECK_FILES() {
        move(SPACE, CA_FILE_HOLD);
        move(1, WS_FILE_X);
        while (!((cmp(WS_FILE_X, 7) > 0))) {
            respond(inquire(WS_ENABLE_STATUS, WS_OPEN_STATUS, WS_UPDATE_STATUS), WS_RESP, WS_RESP2);
            move("CHECK-FILES", ER_PARAGRAPH);
            move("INQUIRE FILE", ER_COMMAND);
            move(FT_NAME.at(WS_FILE_X), ER_FILE);
            if (!eq(WS_RESP, NORMAL)) {
                p_FILE_FAILURE();
            }
            if (!eq(WS_ENABLE_STATUS, ENABLED)) {
                move("THE FILE IS NOT ENABLED IN THE REGION", ER_DETAIL);
                p_FILE_FAILURE();
            }
            if (eq(WS_OPEN_STATUS, OPEN) && eq(WS_UPDATE_STATUS, NOTUPDATABLE) && eq(FT_UPDATE.at(WS_FILE_X), "U")) {
                move("H", CA_FILE_HOLD);
            }
            move(plus(WS_FILE_X, 1), WS_FILE_X);
        }
        move(SPACE, ER_PARAGRAPH, ER_COMMAND, ER_FILE, ER_DETAIL);
    }

    void p_SELECT_FUNCTION() {
        respond(receive(Maps.BI00A, BI00AI), WS_RESP, WS_RESP2);
        if (eq(WS_RESP, NORMAL)) {
            move(MENUSELI, MI_SELECTION);
        } else if (eq(WS_RESP, MAPFAIL)) {
            move(SPACE, MI_SELECTION);
        } else {
            move("SELECT-FUNCTION", ER_PARAGRAPH);
            move("RECEIVE MAP BI00A", ER_COMMAND);
            p_CICS_FAILURE();
        }
        replace(MI_SELECTION, "_", SPACE, false);
        replace(MI_SELECTION, LOW, SPACE, false);
        move(1, PT_INDEX);
        while (cmp(PT_INDEX, 8) <= 0) {
            if (eq(PT_KEY.at(PT_INDEX), MI_SELECTION)) {
                p_START_FUNCTION();
                break;
            }
            move(plus(PT_INDEX, 1), PT_INDEX);
        }
        if (cmp(PT_INDEX, 8) > 0) {
            move("BI001E", ED_MSG_ID);
            p_FORMAT_MESSAGE();
            move("W", WS_SELECTION_FLAG);
            move("D", WS_SEND_MODE);
            p_SEND_MENU();
        }
    }

    void p_START_FUNCTION() {
        move(PT_PROGRAM.at(PT_INDEX), WS_TARGET_PROGRAM);
        initialize(CA_KEYS, CA_COUNTERS, CA_LINK, CA_PAGING);
        move(SPACE, CA_INPUT, CA_NEXT_MSG_ID);
        transfer(WS_TARGET_PROGRAM, BIVCCOMM);
        move("START-FUNCTION", ER_PARAGRAPH);
        appendTo(ER_COMMAND, null, "XCTL ", WS_TARGET_PROGRAM);
        p_CICS_FAILURE();
    }

    void p_END_SESSION() {
        move("BI003I", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move(WS_MESSAGE, WS_END_TEXT);
        move(length(rtrim(WS_END_TEXT)), WS_END_LENGTH);
        respond(sendText(WS_END_TEXT, WS_END_LENGTH), WS_RESP, WS_RESP2);
        if (!eq(WS_RESP, NORMAL)) {
            move("END-SESSION", ER_PARAGRAPH);
            move("SEND TEXT", ER_COMMAND);
            p_CICS_FAILURE();
        }
        finish(null, null);
    }

    void p_REJECT_KEY() {
        move("BI002E", ED_MSG_ID);
        p_FORMAT_MESSAGE();
        move("R", WS_SELECTION_FLAG);
        move("E", WS_SEND_MODE);
        p_SEND_MENU();
    }

    void p_SEND_MENU() {
        move(LOW, BI00AO);
        move(WS_DATE_TEXT, HDDATEO);
        move(MI_SELECTION, MENUSELO);
        move(WS_MESSAGE, MSGLINEO);
        if (eq(WS_SELECTION_FLAG, "W")) {
            move(AT_UNPROT_BRT_FSET, MENUSELA);
        } else {
            move(AT_UNPROT_FSET, MENUSELA);
        }
        move(AT_CURSOR_LENGTH, MENUSELL);
        move(WS_MENU_INPUT, CA_INPUT.part(1, WS_MENU_INPUT.len));
        if (eq(WS_SEND_MODE, "E")) {
            respond(send(Maps.BI00A, BI00AO, true, false), WS_RESP, WS_RESP2);
        } else {
            respond(send(Maps.BI00A, BI00AO, false, false), WS_RESP, WS_RESP2);
        }
        if (!eq(WS_RESP, NORMAL)) {
            move("SEND-MENU", ER_PARAGRAPH);
            move("SEND MAP BI00A", ER_COMMAND);
            p_CICS_FAILURE();
        }
    }

    void p_FORMAT_MESSAGE() {
        move(SPACE, ED_VALUES);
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
