public final class Candidate {
    public static String apply(String command, Port port) {
        String images = port.lock();
        String reply = decide(command + images);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    public static String decide(String input) {
        Candidate payout = new Candidate(input);
        payout.prepare();
        if (payout.isBatch()) {
            payout.batch();
        } else {
            payout.online();
        }
        return payout.reply();
    }

    private static final long MAX_BALANCE = 99_999_999L;
    private final String originalImages;

    private final char op, flag, fault;
    private final String mid, key;
    private final long day, ticket, mwant, iwant, amount;

    private final String account;
    private final char plan, gate;
    private final long limit;
    private long today, mrev, free, held, pool, paid, bseq, bbase;
    private char phase;

    private final String owner, ref;
    private char state, speed;
    private long irev, face, bond, stamp, iseq, ibase;

    private long room, basis, rate, portion;
    private long total, next;
    private String status = "0000";
    private char writer;

    private Candidate(String input) {
        originalImages = input.substring(34);
        String merchant = input.substring(34, 99);
        String item = input.substring(99);

        op = input.charAt(0);
        mid = input.substring(1, 4);
        key = input.substring(4, 8);
        day = number(input, 9, 12);
        ticket = number(input, 13, 17);
        mwant = number(input, 18, 22);
        iwant = number(input, 23, 25);
        amount = number(input, 26, 32);
        flag = input.charAt(32);
        fault = input.charAt(33);

        account = merchant.substring(0, 3);
        plan = merchant.charAt(3);
        gate = merchant.charAt(4);
        today = number(merchant, 6, 9);
        mrev = number(merchant, 10, 14);
        free = number(merchant, 15, 22);
        held = number(merchant, 23, 30);
        pool = number(merchant, 31, 38);
        paid = number(merchant, 39, 46);
        limit = number(merchant, 47, 54);
        phase = merchant.charAt(54);
        bseq = number(merchant, 56, 60);
        bbase = number(merchant, 61, 65);

        owner = item.substring(0, 3);
        ref = item.substring(3, 7);
        state = item.charAt(7);
        irev = number(item, 9, 11);
        face = number(item, 12, 18);
        bond = number(item, 19, 25);
        speed = item.charAt(25);
        stamp = number(item, 27, 30);
        iseq = number(item, 31, 35);
        ibase = number(item, 36, 40);
    }

    // Positions are inclusive and one-based. A negative value marks a bad field.
    // Validation rejects it before any decision uses the prepared amounts.
    private static long number(String image, int first, int last) {
        long value = 0;
        for (int i = first - 1; i < last; i++) {
            char c = image.charAt(i);
            if (c < '0' || c > '9') return -1;
            value = value * 10 + (c - '0');
        }
        return value;
    }

    private static String digits(long value, int width) {
        String text = Long.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private String reply() {
        if (writer == 'X') return status + writer + originalImages;
        String merchant = account + plan + gate + digits(today, 4) + digits(mrev, 5)
                + digits(free, 8) + digits(held, 8) + digits(pool, 8) + digits(paid, 8)
                + digits(limit, 8) + phase + digits(bseq, 5) + digits(bbase, 5);
        String item = writer == 'B' ? originalImages.substring(65)
                : owner + ref + state + digits(irev, 3) + digits(face, 7) + digits(bond, 7)
                + speed + digits(stamp, 4) + digits(iseq, 5) + digits(ibase, 5);
        return status + writer + merchant + item;
    }

    private boolean isBatch() {
        return op == 'S' || op == 'C';
    }

    private void prepare() {
        room = Math.max(0L, limit - paid);
        basis = switch (op) {
            case 'R' -> amount;
            case 'P', 'V', 'I' -> face;
            case 'S', 'C' -> pool;
            default -> 0L;
        };
        rate = switch (plan) {
            case 'A' -> levelRate();
            case 'B' -> bandedRate();
            default -> levelRate();
        };
        portion = reservePortion();
    }

    private long levelRate() {
        return isBatch() ? 2000 : 250;
    }

    private long bandedRate() {
        if (isBatch()) return held > room ? 1000 : 3000;
        return 2 * basis > room ? 375 : 125;
    }

    private long reservePortion() {
        if (isBatch()) return basis * rate / 10_000;
        char service = op == 'R' ? flag : speed;
        long extra = service == 'E' ? (held > room ? 125 : 75) : 0;
        return (basis * (rate + extra) + 9_999) / 10_000;
    }

    private boolean pending() {
        return status.equals("0000");
    }

    private void online() {
        writer = 'X';
        validateInput();
        if (!pending()) return;
        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < iseq) {
            status = "PAST";
        } else if (ticket == iseq) {
            matchItemTicket();
        }
        if (pending()) validateArguments();
        if (!pending()) return;
        if (op == 'I') {
            inquire();
        } else {
            checkWrite();
            if (pending()) writeItem();
        }
    }

    private void batch() {
        writer = 'X';
        validateInput();
        if (!pending()) return;
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < bseq) {
            status = "PAST";
        } else if (ticket == bseq) {
            matchBatchTicket();
        }
        if (pending()) validateArguments();
        if (pending()) checkWrite();
        if (pending()) writeBatch();
    }

    private void validateInput() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) {
            status = "FORM";
        } else if (mid.equals("000") || (fault != '0' && fault != '1' && fault != '2')) {
            status = "FORM";
        } else if ("RPVISC".indexOf(op) < 0) {
            status = "OPER";
        } else {
            validateMerchant();
        }
        if (pending()) validateItem();
        if (pending()) checkKeys();
    }

    private void validateMerchant() {
        if (today < 0 || mrev < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || bseq < 0 || bbase < 0) {
            status = "MIMG";
        } else if (account.equals("000") || today == 0) {
            status = "MIMG";
        } else if (plan != 'A' && plan != 'B' && plan != 'C') {
            status = "MIMG";
        } else if (gate != 'O' && gate != 'D' && gate != 'F') {
            status = "MIMG";
        } else if (phase != '0' && phase != '1') {
            status = "MIMG";
        } else if (paid > limit) {
            status = "MIMG";
        } else if (mrev == 0 && (held != 0 || paid != 0)) {
            status = "MIMG";
        } else {
            validateBatchHistory();
        }
    }

    private void validateBatchHistory() {
        if (bseq == 0) {
            if (phase != '0' || bbase != 0) status = "MIMG";
        } else if (bbase >= mrev) {
            status = "MIMG";
        } else if (phase == '1') {
            if (bseq == 99_999) status = "MIMG";
        } else if (today < 2 || bseq < 2 || bbase < 1) {
            status = "MIMG";
        } else if (mrev == bbase + 1 && paid != 0) {
            status = "MIMG";
        }
    }

    private void validateItem() {
        if (irev < 0 || face < 0 || bond < 0 || stamp < 0 || iseq < 0 || ibase < 0) {
            status = "IIMG";
        } else if (owner.equals("000")) {
            status = "IIMG";
        } else if (state == 'U') {
            if (irev != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || iseq != 0 || ibase != 0) {
                status = "IIMG";
            }
        } else if (ref.equals("0000")) {
            status = "IIMG";
        } else if (state == 'H' || state == 'P' || state == 'V') {
            validateUsedItem();
        } else {
            status = "IIMG";
        }
    }

    private void validateUsedItem() {
        if (irev == 0 || face == 0 || bond == 0 || stamp == 0) {
            status = "IIMG";
        } else if (bond > face || iseq < irev || ibase < irev - 1) {
            status = "IIMG";
        } else if (speed != 'N' && speed != 'E') {
            status = "IIMG";
        } else if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) {
            status = "IIMG";
        } else if (state == 'H') {
            if (irev % 2 != 1 || iseq == 99_999) status = "IIMG";
        } else if (irev % 2 != 0) {
            status = "IIMG";
        }
    }

    private void checkKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) {
            status = "KEYS";
        } else if (isBatch()) {
            if (!key.equals("0000")) status = "SLOT";
        } else if (key.equals("0000")) {
            status = "SLOT";
        } else if (state != 'U') {
            checkHistoryLink();
        }
    }

    private void checkHistoryLink() {
        if (ibase >= mrev || stamp > today) {
            status = "LINK";
        } else if (bseq > 0 && ibase == bbase) {
            status = "LINK";
        } else if (bseq == 0 || ibase > bbase) {
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (pending()) checkFundsLink();
    }

    private void checkFundsLink() {
        if (state == 'H') {
            total = face + bond;
            if (total > held) status = "LINK";
        } else if (state == 'P') {
            if (stamp == today && face > paid) status = "LINK";
        }
    }

    private void matchItemTicket() {
        if (day != stamp || mwant != ibase || iwant != irev - 1) {
            status = "CLSH";
        } else if (state == 'H' && op == 'R' && amount == face && flag == speed) {
            status = "ECHO";
        } else if (state == 'P' && op == 'P' && amount == face && flag == '0') {
            status = "ECHO";
        } else if (state == 'V' && op == 'V' && amount == 0 && flag == '0') {
            status = "ECHO";
        } else {
            status = "CLSH";
        }
    }

    private void matchBatchTicket() {
        char prior = phase == '1' ? 'S' : 'C';
        long priorDay = phase == '1' ? today : today - 1;
        if (op == prior && day == priorDay && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0') {
            status = "ECHO";
        } else {
            status = "CLSH";
        }
    }

    private void validateArguments() {
        if (op == 'R' && flag != 'N' && flag != 'E') {
            status = "FLAG";
        } else if (op != 'R' && flag != '0') {
            status = "FLAG";
        } else if (op == 'R' || op == 'P') {
            if (amount == 0 || (flag == 'E' && (amount > 5_000_000 || amount % 5 != 0))) {
                status = "AMNT";
            }
        } else if (amount != 0) {
            status = "AMNT";
        }
        if (pending()) checkVersions();
    }

    private void checkVersions() {
        if (day != today) {
            status = "DATE";
        } else if (fault == '1') {
            status = "BUSY";
        } else if (mwant != mrev) {
            status = "MVER";
        } else if (iwant != irev) {
            status = "IVER";
        }
    }

    private void inquire() {
        switch (state) {
            case 'U' -> status = "IDLE";
            case 'P' -> status = "SENT";
            case 'V' -> status = "VOID";
            case 'H' -> {
                next = pool + bond;
                status = gate == 'F' || basis > room || next > MAX_BALANCE ? "TIED" : "HELD";
            }
        }
    }

    private void checkWrite() {
        if (mrev == 99_999) {
            status = "MEND";
        } else if (mrev == 99_998 && (op == 'R' || op == 'S')) {
            status = "MEND";
        } else if (isBatch()) {
            checkBatchWrite();
        } else {
            checkItemWrite();
        }
        if (pending() && fault == '2') status = "FAIL";
    }

    private void checkBatchWrite() {
        if (op == 'S' && phase == '1') {
            status = "DONE";
        } else if (op == 'C' && phase == '0') {
            status = "NEED";
        } else if (op == 'C' && today == 9_999) {
            status = "LAST";
        } else if (op == 'S') {
            next = free + portion;
            if (next > MAX_BALANCE || portion > pool) status = "OVER";
        }
    }

    private void checkItemWrite() {
        if (irev == 999 || (op == 'R' && irev == 998)) {
            status = "IEND";
        } else {
            checkTransition();
        }
        if (!pending()) return;
        if ((op == 'R' || op == 'P') && basis > room) {
            status = "CAPX";
        } else if (op == 'R') {
            checkBooking();
        } else {
            checkSettlement();
        }
    }

    private void checkTransition() {
        if (op == 'R' && gate != 'O') {
            status = "GATE";
        } else if (op == 'P' && gate == 'F') {
            status = "GATE";
        } else if (op == 'R' && state == 'H') {
            status = "LIVE";
        } else if ((op == 'P' || op == 'V') && state != 'H') {
            status = "LIVE";
        } else if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) {
            status = "REST";
        } else if (op == 'P' && amount != face) {
            status = "FACE";
        }
    }

    private void checkBooking() {
        total = basis + portion;
        if (free < total) {
            status = "CASH";
        } else {
            next = held + total;
            if (next > MAX_BALANCE || basis > 9_999_999 || portion > 9_999_999) {
                status = "OVER";
            }
        }
    }

    private void checkSettlement() {
        if (op == 'P') {
            next = pool + bond;
            if (next > MAX_BALANCE) {
                status = "OVER";
            } else {
                next = paid + basis;
                if (next > MAX_BALANCE) status = "OVER";
            }
        } else {
            next = free + total;
            if (next > MAX_BALANCE) status = "OVER";
        }
    }

    private void writeItem() {
        ibase = mrev;
        iseq = ticket;
        stamp = today;
        irev++;
        mrev++;
        switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
        }
    }

    private void book() {
        free -= total;
        held = next;
        state = 'H';
        face = basis;
        bond = portion;
        speed = flag;
        writer = 'R';
        status = "BOOK";
    }

    private void release() {
        held -= total;
        pool += bond;
        paid = next;
        state = 'P';
        writer = 'P';
        status = "PAID";
    }

    private void reverse() {
        held -= total;
        free = next;
        state = 'V';
        writer = 'V';
        status = "BACK";
    }

    private void writeBatch() {
        bbase = mrev;
        bseq = ticket;
        mrev++;
        if (op == 'S') {
            sweep();
        } else {
            closeDay();
        }
    }

    private void sweep() {
        pool -= portion;
        free = next;
        phase = '1';
        writer = 'B';
        status = "SWPT";
    }

    private void closeDay() {
        today++;
        paid = 0;
        phase = '0';
        writer = 'B';
        status = "NEXT";
    }
}
