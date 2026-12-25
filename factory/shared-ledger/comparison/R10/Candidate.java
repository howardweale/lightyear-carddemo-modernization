public final class Candidate {
    private static final int MAX_BALANCE = 99_999_999;
    private static final int MAX_COMPONENT = 9_999_999;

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
        if (payout.batch) {
            payout.batchEntry();
        } else {
            payout.onlineEntry();
        }
        return payout.reply();
    }

    // One instance holds the command, images and scratch for one decision.
    private final String input;
    private final char op, flag, fault;
    private final String mid, key;
    private final int day, ticket, mwant, iwant, amount;
    private final boolean batch;

    private final String account;
    private final char plan, gate;
    private final int limit;
    private int today, mrev, free, held, pool, paid, bseq, bbase;
    private char phase;

    private final String owner, ref;
    private char state, speed;
    private int irev, face, bond, stamp, iseq, ibase;

    private int room, basis, portion;
    private int total, next;
    private String status = "0000";
    private char writer = 'X';

    private Candidate(String input) {
        this.input = input;
        op = input.charAt(0);
        mid = input.substring(1, 4);
        key = input.substring(4, 8);
        day = number(input, 8, 12);
        ticket = number(input, 12, 17);
        mwant = number(input, 17, 22);
        iwant = number(input, 22, 25);
        amount = number(input, 25, 32);
        flag = input.charAt(32);
        fault = input.charAt(33);
        batch = op == 'S' || op == 'C';

        String merchant = input.substring(34, 99);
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

        String item = input.substring(99);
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

    // A negative value marks a failed numeric class check. Validation rejects
    // such images before any prepared value can affect the decision.
    private static int number(String text, int start, int end) {
        int value = 0;
        for (int i = start; i < end; i++) {
            char digit = text.charAt(i);
            if (digit < '0' || digit > '9') {
                return -1;
            }
            value = value * 10 + (digit - '0');
        }
        return value;
    }

    private static String decimal(int value, int width) {
        String digits = Integer.toString(value);
        return "0".repeat(width - digits.length()) + digits;
    }

    private String reply() {
        if (writer == 'X') {
            return status + writer + input.substring(34);
        }
        String merchant = account + plan + gate + decimal(today, 4) + decimal(mrev, 5)
                + decimal(free, 8) + decimal(held, 8) + decimal(pool, 8) + decimal(paid, 8)
                + decimal(limit, 8) + phase + decimal(bseq, 5) + decimal(bbase, 5);
        String item = owner + ref + state + decimal(irev, 3) + decimal(face, 7)
                + decimal(bond, 7) + speed + decimal(stamp, 4) + decimal(iseq, 5)
                + decimal(ibase, 5);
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
        int rate = switch (plan) {
            case 'A' -> levelRate();
            case 'B' -> bandedRate();
            default -> levelRate();
        };
        portion = calculatePortion(rate);
    }

    private int levelRate() {
        return batch ? 2000 : 250;
    }

    private int bandedRate() {
        if (batch) {
            return held > room ? 1000 : 3000;
        }
        return 2L * basis > room ? 375 : 125;
    }

    private int calculatePortion(int rate) {
        if (batch) {
            return (int) ((long) basis * rate / 10_000);
        }
        char selectedSpeed = op == 'R' ? flag : speed;
        int extra = 0;
        if (selectedSpeed == 'E') {
            extra = held > room ? 125 : 75;
        }
        return (int) (((long) basis * (rate + extra) + 9_999) / 10_000);
    }

    private boolean clear() {
        return status.equals("0000");
    }

    private void onlineEntry() {
        validateInput();
        if (!clear()) {
            return;
        }
        if (op == 'I') {
            if (ticket != 0) {
                status = "TICK";
            }
        } else if (ticket == 0 || (op == 'R' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < iseq) {
            status = "PAST";
        } else if (ticket == iseq) {
            replayItem();
        }
        if (clear()) {
            validateCommand();
        }
        if (!clear()) {
            return;
        }
        if (op == 'I') {
            inquire();
        } else {
            checkWrite();
            if (clear()) {
                writeItem();
            }
        }
    }

    private void batchEntry() {
        validateInput();
        if (!clear()) {
            return;
        }
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < bseq) {
            status = "PAST";
        } else if (ticket == bseq) {
            replayBatch();
        }
        if (clear()) {
            validateCommand();
        }
        if (clear()) {
            checkWrite();
        }
        if (clear()) {
            writeBatch();
        }
    }

    private void validateInput() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) {
            status = "FORM";
        } else if (mid.equals("000") || (fault != '0' && fault != '1' && fault != '2')) {
            status = "FORM";
        } else if (op != 'R' && op != 'P' && op != 'V' && op != 'I' && !batch) {
            status = "OPER";
        } else {
            validateMerchant();
        }
        if (clear()) {
            validateItem();
        }
        if (clear()) {
            validateKeys();
        }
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
            if (phase != '0' || bbase != 0) {
                status = "MIMG";
            }
        } else if (bbase >= mrev) {
            status = "MIMG";
        } else if (phase == '1') {
            if (bseq == 99_999) {
                status = "MIMG";
            }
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
            if (irev % 2 != 1 || iseq == 99_999) {
                status = "IIMG";
            }
        } else if (irev % 2 != 0) {
            status = "IIMG";
        }
    }

    private void validateKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) {
            status = "KEYS";
        } else if (batch) {
            if (!key.equals("0000")) {
                status = "SLOT";
            }
        } else if (key.equals("0000")) {
            status = "SLOT";
        } else if (state != 'U') {
            validateHistoryLink();
        }
    }

    private void validateHistoryLink() {
        if (ibase >= mrev || stamp > today) {
            status = "LINK";
        } else if (bseq > 0 && ibase == bbase) {
            status = "LINK";
        } else if (bseq == 0 || ibase > bbase) {
            if (stamp != today) {
                status = "LINK";
            }
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (clear()) {
            validateBalanceLink();
        }
    }

    private void validateBalanceLink() {
        if (state == 'H') {
            // Both release and reversal consume this exact stored commitment.
            total = face + bond;
            if (total > held) {
                status = "LINK";
            }
        } else if (state == 'P') {
            if (stamp == today && face > paid) {
                status = "LINK";
            }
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
        char prior;
        int when;
        if (phase == '1') {
            prior = 'S';
            when = today;
        } else {
            prior = 'C';
            when = today - 1;
        }
        if (op == prior && day == when && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0') {
            status = "ECHO";
        } else {
            status = "CLSH";
        }
    }

    private void validateCommand() {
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
        if (clear()) {
            validateVersions();
        }
    }

    private void validateVersions() {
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
                if (gate == 'F' || basis > room || next > MAX_BALANCE) {
                    status = "TIED";
                } else {
                    status = "HELD";
                }
            }
        }
    }

    private void checkWrite() {
        if (mrev == 99_999) {
            status = "MEND";
        } else if (mrev == 99_998 && (op == 'R' || op == 'S')) {
            status = "MEND";
        } else if (batch) {
            checkBatch();
        } else {
            checkItem();
        }
        if (clear() && fault == '2') {
            status = "FAIL";
        }
    }

    private void checkBatch() {
        if (op == 'S' && phase == '1') {
            status = "DONE";
        } else if (op == 'C' && phase == '0') {
            status = "NEED";
        } else if (op == 'C' && today == 9999) {
            status = "LAST";
        } else if (op == 'S') {
            next = free + portion;
            if (next > MAX_BALANCE || portion > pool) {
                status = "OVER";
            }
        }
    }

    private void checkItem() {
        if (irev == 999 || (op == 'R' && irev == 998)) {
            status = "IEND";
        } else {
            checkTransition();
        }
        if (!clear()) {
            return;
        }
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
            if (next > MAX_BALANCE || basis > MAX_COMPONENT || portion > MAX_COMPONENT) {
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
                if (next > MAX_BALANCE) {
                    status = "OVER";
                }
            }
        } else {
            next = free + total;
            if (next > MAX_BALANCE) {
                status = "OVER";
            }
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
