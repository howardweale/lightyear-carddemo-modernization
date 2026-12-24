package inn;

// Night and stay pricing.
final class BIVR01 extends Cobol {
    final Field WS_LIMITS = field(0, 5, "X", 0);
    final Field WS_MAX_NIGHTS = field(0, 2, "D2", 0);
    final Field WS_WEEKEND_FACTOR = field(2, 3, "D3v2", 0);
    final Field WS_DAYS = field(5, 17, "X", 0);
    final Field WS_FIRST_DAY = field(5, 4, "P7s", 0);
    final Field WS_LAST_DAY = field(9, 4, "P7s", 0);
    final Field WS_NIGHT_DAY = field(13, 4, "P7s", 0);
    final Field WS_NIGHT_COUNT = field(17, 4, "P7s", 0);
    final Field WS_WEEKDAY = field(21, 1, "D1", 0);
    final Field WS_NIGHT_PRICE = field(22, 20, "X", 0);
    final Field WS_SURCHARGED = field(22, 5, "P9sv2", 0);
    final Field WS_DISC_AMOUNT = field(27, 5, "P9sv2", 0);
    final Field WS_NIGHT_NET = field(32, 5, "P9sv2", 0);
    final Field WS_NIGHT_TAX = field(37, 5, "P9sv2", 0);
    final Field BIVCPRIC = field(42, 50, "X", 0);
    final Field PR_INPUT = field(42, 26, "X", 0);
    final Field PR_FUNCTION = field(42, 1, "X", 0);
    final Field PR_RATE = field(43, 4, "P7sv2", 0);
    final Field PR_DISC = field(47, 2, "D2", 0);
    final Field PR_TAXRATE = field(49, 3, "P4sv2", 0);
    final Field PR_FROM = field(52, 8, "D8", 0);
    final Field PR_TO = field(60, 8, "D8", 0);
    final Field PR_OUTPUT = field(68, 24, "X", 0);
    final Field PR_NIGHTS = field(68, 2, "D2", 0);
    final Field PR_AMOUNTS = field(70, 20, "X", 0);
    final Field PR_NET = field(70, 5, "P9sv2", 0);
    final Field PR_TAX = field(75, 5, "P9sv2", 0);
    final Field PR_TOTAL = field(80, 5, "P9sv2", 0);
    final Field PR_FIRST_NET = field(85, 5, "P9sv2", 0);
    final Field PR_RC = field(90, 2, "D2", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVR01() {
        super(92);
        zeros(WS_MAX_NIGHTS, 1);
        zeros(WS_WEEKEND_FACTOR, 1);
        zeros(WS_FIRST_DAY, 1);
        zeros(WS_LAST_DAY, 1);
        zeros(WS_NIGHT_DAY, 1);
        zeros(WS_NIGHT_COUNT, 1);
        zeros(WS_WEEKDAY, 1);
        zeros(WS_SURCHARGED, 1);
        zeros(WS_DISC_AMOUNT, 1);
        zeros(WS_NIGHT_NET, 1);
        zeros(WS_NIGHT_TAX, 1);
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
        saveDefaults();
        move(14, WS_MAX_NIGHTS);
        move(decimal("1.20"), WS_WEEKEND_FACTOR);
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_PRICE_REQUEST();
    }

    void p_PRICE_REQUEST() {
        p_RESET_OUTPUT();
        if (eq(PR_FUNCTION, "N")) {
            p_CHECK_NIGHT_REQUEST();
        } else if (eq(PR_FUNCTION, "S")) {
            p_CHECK_STAY_REQUEST();
        } else {
            move(8, PR_RC);
        }
        if (eq(PR_RC, 0)) {
            p_PRICE_EACH_NIGHT();
        }
        return;
    }

    void p_RESET_OUTPUT() {
        move(ZERO, PR_NIGHTS, PR_NET, PR_TAX, PR_TOTAL, PR_FIRST_NET);
        move(0, PR_RC);
    }

    void p_CHECK_NIGHT_REQUEST() {
        if (!eq(testDate(PR_FROM), ZERO)) {
            move(8, PR_RC);
        } else {
            move(day(PR_FROM), WS_FIRST_DAY);
            move(1, WS_NIGHT_COUNT);
        }
    }

    void p_CHECK_STAY_REQUEST() {
        if (!eq(testDate(PR_FROM), ZERO) || !eq(testDate(PR_TO), ZERO)) {
            move(8, PR_RC);
        } else {
            move(day(PR_FROM), WS_FIRST_DAY);
            move(minus(day(PR_TO), WS_FIRST_DAY), WS_NIGHT_COUNT);
            if ((cmp(WS_NIGHT_COUNT, 1) < 0) || (cmp(WS_NIGHT_COUNT, WS_MAX_NIGHTS) > 0)) {
                move(8, PR_RC);
            }
        }
    }

    void p_PRICE_EACH_NIGHT() {
        move(minus(plus(WS_FIRST_DAY, WS_NIGHT_COUNT), 1), WS_LAST_DAY);
        move(WS_FIRST_DAY, WS_NIGHT_DAY);
        while (!((cmp(WS_NIGHT_DAY, WS_LAST_DAY) > 0))) {
            p_PRICE_ONE_NIGHT();
            move(plus(WS_NIGHT_DAY, 1), WS_NIGHT_DAY);
        }
        move(WS_NIGHT_COUNT, PR_NIGHTS);
        move(plus(PR_NET, PR_TAX), PR_TOTAL);
    }

    void p_PRICE_ONE_NIGHT() {
        move(mod(minus(WS_NIGHT_DAY, 1), 7), WS_WEEKDAY);
        if ((eq(WS_WEEKDAY, 4) || eq(WS_WEEKDAY, 5))) {
            rounded(times(PR_RATE, WS_WEEKEND_FACTOR), WS_SURCHARGED);
        } else {
            move(PR_RATE, WS_SURCHARGED);
        }
        rounded(divide(times(WS_SURCHARGED, PR_DISC), 100), WS_DISC_AMOUNT);
        move(minus(WS_SURCHARGED, WS_DISC_AMOUNT), WS_NIGHT_NET);
        rounded(divide(times(WS_NIGHT_NET, PR_TAXRATE), 100), WS_NIGHT_TAX);
        if (eq(WS_NIGHT_DAY, WS_FIRST_DAY)) {
            move(WS_NIGHT_NET, PR_FIRST_NET);
        }
        move(plus(PR_NET, WS_NIGHT_NET), PR_NET);
        move(plus(PR_TAX, WS_NIGHT_TAX), PR_TAX);
    }
}
