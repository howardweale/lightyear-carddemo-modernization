/** A single payout decision owns its images and all working storage. */
public final class Candidate {
    public static String decide(String input) {
        return new Candidate(input).payout();
    }

    public static String apply(String command, Port port) {
        String images = port.lock();
        String reply = decide(command + images);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    private static final String CLEAR = "0000";
    private static final int MAX_BALANCE = 99_999_999;
    private static final int MAX_ITEM_VALUE = 9_999_999;

    private final char op, flag, fault;
    private final String mid, key;
    private final int day, ticket, mwant, iwant, amount;

    private final StringBuilder merchant;
    private final String account;
    private final char plan, gate, phase;
    private final int today, mrev, free, held, pool, paid, limit, bseq, bbase;

    private final StringBuilder item;
    private final String owner, ref;
    private final char state, speed;
    private final int irev, face, bond, stamp, iseq, ibase;

    private int room, basis, rate, portion;
    private int total, next;
    private String status = CLEAR;
    private char writer;

    private Candidate(String input) {
        String command = input.substring(0, 34);
        merchant = new StringBuilder(input.substring(34, 99));
        item = new StringBuilder(input.substring(99, 139));

        op = command.charAt(0);
        mid = command.substring(1, 4);
        key = command.substring(4, 8);
        day = number(command, 8, 12);
        ticket = number(command, 12, 17);
        mwant = number(command, 17, 22);
        iwant = number(command, 22, 25);
        amount = number(command, 25, 32);
        flag = command.charAt(32);
        fault = command.charAt(33);

        account = merchant.substring(0, 3);
        plan = merchant.charAt(3);
        gate = merchant.charAt(4);
        today = number(merchant, 5, 9);
        mrev = number(merchant, 9, 14);
        free = number(merchant, 14, 22);
        held = number(merchant, 22, 30);
        pool = number(merchant, 30, 38);
        paid = number(merchant, 38, 46);
        limit = number(merchant, 46, 54);
        phase = merchant.charAt(54);
        bseq = number(merchant, 55, 60);
        bbase = number(merchant, 60, 65);

        owner = item.substring(0, 3);
        ref = item.substring(3, 7);
        state = item.charAt(7);
        irev = number(item, 8, 11);
        face = number(item, 11, 18);
        bond = number(item, 18, 25);
        speed = item.charAt(25);
        stamp = number(item, 26, 30);
        iseq = number(item, 30, 35);
        ibase = number(item, 35, 40);
    }

    // All field spans are zero-based and end-exclusive. A non-digit marks
    // an invalid field without changing the input or preempting earlier checks.
    private static int number(CharSequence row, int from, int to) {
        int value = 0;
        for (int i = from; i < to; i++) {
            char digit = row.charAt(i);
            if (digit < '0' || digit > '9') return -1;
            value = value * 10 + (digit - '0');
        }
        return value;
    }

    private static void store(StringBuilder row, int from, int to, int value) {
        for (int i = to - 1; i >= from; i--) {
            row.setCharAt(i, (char) ('0' + value % 10));
            value /= 10;
        }
    }

    private boolean clear() {
        return CLEAR.equals(status);
    }

    private boolean isBatch() {
        return op == 'S' || op == 'C';
    }

    private String payout() {
        prepare();
        if (isBatch()) {
            batch();
        } else {
            online();
        }
        return status + writer + merchant + item;
    }

    private void prepare() {
        room = Math.max(0, limit - paid);
        basis = switch (op) {
            case 'R' -> amount;
            case 'P', 'V', 'I' -> face;
            case 'S', 'C' -> pool;
            default -> 0;
        };

        rate = switch (plan) {
            case 'A' -> levelRate();
            case 'B' -> bandedRate();
            default -> levelRate();
        };

        if (isBatch()) {
            portion = (int) ((long) basis * rate / 10_000);
        } else {
            char service = op == 'R' ? flag : speed;
            int extra = service == 'E' ? (held > room ? 125 : 75) : 0;
            portion = (int) (((long) basis * (rate + extra) + 9_999) / 10_000);
        }
    }

    private int levelRate() {
        return isBatch() ? 2_000 : 250;
    }

    private int bandedRate() {
        if (isBatch()) return held > room ? 1_000 : 3_000;
        return 2L * basis > room ? 375 : 125;
    }

    private void online() {
        writer = 'X';
        validateInput();
        if (!clear()) return;

        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < iseq) {
            status = "PAST";
        } else if (ticket == iseq) {
            replayItem();
        }

        if (clear()) validateTerms();
        if (!clear()) return;
        if (op == 'I') {
            inquire();
        } else {
            checkWrite();
            if (clear()) writeItem();
        }
    }

    private void batch() {
        writer = 'X';
        validateInput();
        if (!clear()) return;

        if (ticket == 0 || (op == 'S' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < bseq) {
            status = "PAST";
        } else if (ticket == bseq) {
            replayBatch();
        }

        if (clear()) validateTerms();
        if (clear()) checkWrite();
        if (clear()) writeBatch();
    }

    private void validateInput() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) {
            status = "FORM";
        } else if (mid.equals("000") || (fault != '0' && fault != '1' && fault != '2')) {
            status = "FORM";
        } else if (op != 'R' && op != 'P' && op != 'V' && op != 'I' && !isBatch()) {
            status = "OPER";
        } else {
            validateMerchant();
        }
        if (clear()) validateItem();
        if (clear()) validateKeys();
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
            validateItemHistory();
        } else {
            status = "IIMG";
        }
    }

    private void validateItemHistory() {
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

    private void validateKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) {
            status = "KEYS";
        } else if (isBatch()) {
            if (!key.equals("0000")) status = "SLOT";
        } else if (key.equals("0000")) {
            status = "SLOT";
        } else if (state != 'U') {
            validateLink();
        }
    }

    private void validateLink() {
        if (ibase >= mrev || stamp > today) {
            status = "LINK";
        } else if (bseq > 0 && ibase == bbase) {
            status = "LINK";
        } else if (bseq == 0 || ibase > bbase) {
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (clear()) validateBalances();
    }

    private void validateBalances() {
        if (state == 'H') {
            // Retain the original combined hold for both release and reversal.
            total = face + bond;
            if (total > held) status = "LINK";
        } else if (state == 'P') {
            if (stamp == today && face > paid) status = "LINK";
        }
    }

    private void replayItem() {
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

    private void replayBatch() {
        char prior = phase == '1' ? 'S' : 'C';
        int priorDay = phase == '1' ? today : today - 1;
        if (op == prior && day == priorDay && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0') {
            status = "ECHO";
        } else {
            status = "CLSH";
        }
    }

    private void validateTerms() {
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
        if (clear()) validateSnapshot();
    }

    private void validateSnapshot() {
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
        if (clear() && fault == '2') status = "FAIL";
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
        if (!clear()) return;
        if ((op == 'R' || op == 'P') && basis > room) {
            status = "CAPX";
        } else if (op == 'R') {
            checkRequest();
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

    private void checkRequest() {
        total = basis + portion;
        if (free < total) {
            status = "CASH";
        } else {
            next = held + total;
            if (next > MAX_BALANCE || basis > MAX_ITEM_VALUE || portion > MAX_ITEM_VALUE) {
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
        store(item, 35, 40, mrev);
        store(item, 30, 35, ticket);
        store(item, 26, 30, today);
        store(item, 8, 11, irev + 1);
        store(merchant, 9, 14, mrev + 1);
        switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
        }
    }

    private void book() {
        store(merchant, 14, 22, free - total);
        store(merchant, 22, 30, next);
        item.setCharAt(7, 'H');
        store(item, 11, 18, basis);
        store(item, 18, 25, portion);
        item.setCharAt(25, flag);
        writer = 'R';
        status = "BOOK";
    }

    private void release() {
        store(merchant, 22, 30, held - total);
        store(merchant, 30, 38, pool + bond);
        store(merchant, 38, 46, next);
        item.setCharAt(7, 'P');
        writer = 'P';
        status = "PAID";
    }

    private void reverse() {
        store(merchant, 22, 30, held - total);
        store(merchant, 14, 22, next);
        item.setCharAt(7, 'V');
        writer = 'V';
        status = "BACK";
    }

    private void writeBatch() {
        store(merchant, 60, 65, mrev);
        store(merchant, 55, 60, ticket);
        store(merchant, 9, 14, mrev + 1);
        if (op == 'S') {
            sweep();
        } else {
            closeDay();
        }
    }

    private void sweep() {
        store(merchant, 30, 38, pool - portion);
        store(merchant, 14, 22, next);
        merchant.setCharAt(54, '1');
        writer = 'B';
        status = "SWPT";
    }

    private void closeDay() {
        store(merchant, 5, 9, today + 1);
        store(merchant, 38, 46, 0);
        merchant.setCharAt(54, '0');
        writer = 'B';
        status = "NEXT";
    }
}
