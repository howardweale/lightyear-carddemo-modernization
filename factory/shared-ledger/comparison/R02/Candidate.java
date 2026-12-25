public final class Candidate {
    private static final String CLEAR = "0000";
    private static final int MAX_BALANCE = 99_999_999;
    private static final int MAX_ITEM = 9_999_999;
    private static final int PHASE = 88;
    private static final int STATE = 106;
    private static final int SPEED = 124;

    public static String apply(String command, Port port) {
        String fresh = port.lock();
        String reply = decide(command + fresh);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    public static String decide(String input) {
        return new Candidate(input).run();
    }

    // Zero-based offsets into the complete input, shared by reads and writes.
    private enum Decimal {
        DAY(8, 4), TICKET(12, 5), MWANT(17, 5), IWANT(22, 3), AMOUNT(25, 7),
        TODAY(39, 4), MREV(43, 5), FREE(48, 8), HELD(56, 8), POOL(64, 8),
        PAID(72, 8), LIMIT(80, 8), BSEQ(89, 5), BBASE(94, 5),
        IREV(107, 3), FACE(110, 7), BOND(117, 7), STAMP(125, 4),
        ISEQ(129, 5), IBASE(134, 5);

        private final int start;
        private final int width;

        Decimal(int start, int width) {
            this.start = start;
            this.width = width;
        }

        int read(char[] image) {
            int value = 0;
            for (int i = start; i < start + width; i++) {
                char c = image[i];
                if (c < '0' || c > '9') return -1;
                value = value * 10 + (c - '0');
            }
            return value;
        }

        void put(char[] image, int value) {
            for (int i = start + width - 1; i >= start; i--) {
                image[i] = (char) ('0' + value % 10);
                value /= 10;
            }
        }
    }

    // Parsed values always refer to the original images. Only writers edit the copy.
    private final char[] image;
    private final char op, flag, fault, plan, gate, phase, state, speed;
    private final String mid, key, account, owner, ref;
    private final int day, ticket, mwant, iwant, amount;
    private final int today, mrev, free, held, pool, paid, limit, bseq, bbase;
    private final int irev, face, bond, stamp, iseq, ibase;
    private final boolean batch;

    private int room, basis, portion, total, next;
    private char writer;

    private Candidate(String input) {
        image = input.toCharArray();
        op = image[0];
        mid = input.substring(1, 4);
        key = input.substring(4, 8);
        day = Decimal.DAY.read(image);
        ticket = Decimal.TICKET.read(image);
        mwant = Decimal.MWANT.read(image);
        iwant = Decimal.IWANT.read(image);
        amount = Decimal.AMOUNT.read(image);
        flag = image[32];
        fault = image[33];

        account = input.substring(34, 37);
        plan = image[37];
        gate = image[38];
        today = Decimal.TODAY.read(image);
        mrev = Decimal.MREV.read(image);
        free = Decimal.FREE.read(image);
        held = Decimal.HELD.read(image);
        pool = Decimal.POOL.read(image);
        paid = Decimal.PAID.read(image);
        limit = Decimal.LIMIT.read(image);
        phase = image[PHASE];
        bseq = Decimal.BSEQ.read(image);
        bbase = Decimal.BBASE.read(image);

        owner = input.substring(99, 102);
        ref = input.substring(102, 106);
        state = image[STATE];
        irev = Decimal.IREV.read(image);
        face = Decimal.FACE.read(image);
        bond = Decimal.BOND.read(image);
        speed = image[SPEED];
        stamp = Decimal.STAMP.read(image);
        iseq = Decimal.ISEQ.read(image);
        ibase = Decimal.IBASE.read(image);
        batch = op == 'S' || op == 'C';
    }

    private String run() {
        prepare();
        writer = 'X';
        String status = validate();
        if (CLEAR.equals(status)) {
            status = batch ? batchTicket() : onlineTicket();
        }
        if (CLEAR.equals(status)) status = checkTerms();
        if (CLEAR.equals(status)) {
            if (op == 'I') {
                status = inquire();
            } else {
                status = checkWrite();
                if (CLEAR.equals(status)) {
                    status = batch ? writeBatch() : writeItem();
                }
            }
        }
        return status + writer + new String(image, 34, 105);
    }

    private void prepare() {
        // Invalid decimal arguments are rejected before any auxiliary value is read.
        if (limit < 0 || paid < 0 || amount < 0 || face < 0 || pool < 0 || held < 0) return;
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
        if (batch) {
            portion = (int) ((long) basis * rate / 10_000);
        } else {
            char service = op == 'R' ? flag : speed;
            int extra = service == 'E' ? (held > room ? 125 : 75) : 0;
            portion = (int) (((long) basis * (rate + extra) + 9_999) / 10_000);
        }
    }

    private int levelRate() {
        return batch ? 2_000 : 250;
    }

    private int bandedRate() {
        if (batch) return held > room ? 1_000 : 3_000;
        return 2L * basis > room ? 375 : 125;
    }

    private String validate() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) return "FORM";
        if (mid.equals("000") || "012".indexOf(fault) < 0) return "FORM";
        if ("RPVISC".indexOf(op) < 0) return "OPER";
        String status = checkMerchant();
        if (CLEAR.equals(status)) status = checkItem();
        if (CLEAR.equals(status)) status = checkKeys();
        return status;
    }

    private String checkMerchant() {
        if (today < 0 || mrev < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || bseq < 0 || bbase < 0) return "MIMG";
        if (account.equals("000") || today == 0) return "MIMG";
        if ("ABC".indexOf(plan) < 0) return "MIMG";
        if ("ODF".indexOf(gate) < 0) return "MIMG";
        if (phase != '0' && phase != '1') return "MIMG";
        if (paid > limit) return "MIMG";
        if (mrev == 0 && (held != 0 || paid != 0)) return "MIMG";
        return checkBatchHistory();
    }

    private String checkBatchHistory() {
        if (bseq == 0) {
            return phase != '0' || bbase != 0 ? "MIMG" : CLEAR;
        }
        if (bbase >= mrev) return "MIMG";
        if (phase == '1') return bseq == 99_999 ? "MIMG" : CLEAR;
        if (today < 2 || bseq < 2 || bbase < 1) return "MIMG";
        if (mrev == bbase + 1 && paid != 0) return "MIMG";
        return CLEAR;
    }

    private String checkItem() {
        if (irev < 0 || face < 0 || bond < 0 || stamp < 0 || iseq < 0 || ibase < 0) {
            return "IIMG";
        }
        if (owner.equals("000")) return "IIMG";
        if (state == 'U') {
            if (irev != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || iseq != 0 || ibase != 0) return "IIMG";
            return CLEAR;
        }
        if (ref.equals("0000")) return "IIMG";
        if (state == 'H' || state == 'P' || state == 'V') return checkUsedItem();
        return "IIMG";
    }

    private static boolean invalidExpedited(int principal) {
        return principal > 5_000_000 || principal % 5 != 0;
    }

    private String checkUsedItem() {
        if (irev == 0 || face == 0 || bond == 0 || stamp == 0) return "IIMG";
        if (bond > face || iseq < irev || ibase < irev - 1) return "IIMG";
        if (speed != 'N' && speed != 'E') return "IIMG";
        if (speed == 'E' && invalidExpedited(face)) return "IIMG";
        if (state == 'H') {
            if (irev % 2 != 1 || iseq == 99_999) return "IIMG";
        } else if (irev % 2 != 0) {
            return "IIMG";
        }
        return CLEAR;
    }

    private String checkKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) return "KEYS";
        if (batch) return key.equals("0000") ? CLEAR : "SLOT";
        if (key.equals("0000")) return "SLOT";
        return state == 'U' ? CLEAR : checkLink();
    }

    private String checkLink() {
        if (ibase >= mrev || stamp > today) return "LINK";
        if (bseq > 0 && ibase == bbase) return "LINK";
        if (bseq == 0 || ibase > bbase) {
            if (stamp != today) return "LINK";
        } else if (phase == '0' && stamp >= today) {
            return "LINK";
        }
        return checkBacking();
    }

    private String checkBacking() {
        if (state == 'H') {
            // Keep the original commitment for release and reversal even if rates changed.
            total = face + bond;
            if (total > held) return "LINK";
        } else if (state == 'P') {
            if (stamp == today && face > paid) return "LINK";
        }
        return CLEAR;
    }

    private String onlineTicket() {
        if (op == 'I') return ticket == 0 ? CLEAR : "TICK";
        if (ticket == 0 || (op == 'R' && ticket == 99_999)) return "TICK";
        if (ticket < iseq) return "PAST";
        if (ticket == iseq) return itemReplay();
        return CLEAR;
    }

    private String itemReplay() {
        if (day != stamp || mwant != ibase || iwant != irev - 1) return "CLSH";
        if (state == 'H' && op == 'R' && amount == face && flag == speed) return "ECHO";
        if (state == 'P' && op == 'P' && amount == face && flag == '0') return "ECHO";
        if (state == 'V' && op == 'V' && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String batchTicket() {
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) return "TICK";
        if (ticket < bseq) return "PAST";
        if (ticket == bseq) return batchReplay();
        return CLEAR;
    }

    private String batchReplay() {
        char prior = phase == '1' ? 'S' : 'C';
        int priorDay = phase == '1' ? today : today - 1;
        if (op == prior && day == priorDay && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String checkTerms() {
        if (op == 'R' && flag != 'N' && flag != 'E') return "FLAG";
        if (op != 'R' && flag != '0') return "FLAG";
        if (op == 'R' || op == 'P') {
            if (amount == 0 || (flag == 'E' && invalidExpedited(amount))) return "AMNT";
        } else if (amount != 0) {
            return "AMNT";
        }
        return checkSnapshot();
    }

    private String checkSnapshot() {
        if (day != today) return "DATE";
        if (fault == '1') return "BUSY";
        if (mwant != mrev) return "MVER";
        if (iwant != irev) return "IVER";
        return CLEAR;
    }

    private String inquire() {
        if (state == 'U') return "IDLE";
        if (state == 'P') return "SENT";
        if (state == 'V') return "VOID";
        next = pool + bond;
        if (gate == 'F' || basis > room || next > MAX_BALANCE) return "TIED";
        return "HELD";
    }

    private String checkWrite() {
        if (mrev == 99_999) return "MEND";
        if (mrev == 99_998 && (op == 'R' || op == 'S')) return "MEND";
        String status = batch ? checkBatchWrite() : checkItemWrite();
        if (CLEAR.equals(status) && fault == '2') return "FAIL";
        return status;
    }

    private String checkBatchWrite() {
        if (op == 'S' && phase == '1') return "DONE";
        if (op == 'C' && phase == '0') return "NEED";
        if (op == 'C' && today == 9_999) return "LAST";
        if (op == 'S') {
            next = free + portion;
            if (next > MAX_BALANCE || portion > pool) return "OVER";
        }
        return CLEAR;
    }

    private String checkItemWrite() {
        if (irev == 999 || (op == 'R' && irev == 998)) return "IEND";
        String status = checkTransition();
        if (!CLEAR.equals(status)) return status;
        if ((op == 'R' || op == 'P') && basis > room) return "CAPX";
        return op == 'R' ? checkRequest() : checkSettlement();
    }

    private String checkTransition() {
        if (op == 'R' && gate != 'O') return "GATE";
        if (op == 'P' && gate == 'F') return "GATE";
        if (op == 'R' && state == 'H') return "LIVE";
        if ((op == 'P' || op == 'V') && state != 'H') return "LIVE";
        if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) return "REST";
        if (op == 'P' && amount != face) return "FACE";
        return CLEAR;
    }

    private String checkRequest() {
        total = basis + portion;
        if (free < total) return "CASH";
        next = held + total;
        if (next > MAX_BALANCE || basis > MAX_ITEM || portion > MAX_ITEM) return "OVER";
        return CLEAR;
    }

    private String checkSettlement() {
        if (op == 'P') {
            next = pool + bond;
            if (next > MAX_BALANCE) return "OVER";
            next = paid + basis;
            if (next > MAX_BALANCE) return "OVER";
        } else {
            next = free + total;
            if (next > MAX_BALANCE) return "OVER";
        }
        return CLEAR;
    }

    private String writeItem() {
        Decimal.IBASE.put(image, mrev);
        Decimal.ISEQ.put(image, ticket);
        Decimal.STAMP.put(image, today);
        Decimal.IREV.put(image, irev + 1);
        Decimal.MREV.put(image, mrev + 1);
        if (op == 'R') return book();
        if (op == 'P') return release();
        return reverse();
    }

    private String book() {
        Decimal.FREE.put(image, free - total);
        Decimal.HELD.put(image, next);
        image[STATE] = 'H';
        Decimal.FACE.put(image, basis);
        Decimal.BOND.put(image, portion);
        image[SPEED] = flag;
        writer = 'R';
        return "BOOK";
    }

    private String release() {
        Decimal.HELD.put(image, held - total);
        Decimal.POOL.put(image, pool + bond);
        Decimal.PAID.put(image, next);
        image[STATE] = 'P';
        writer = 'P';
        return "PAID";
    }

    private String reverse() {
        Decimal.HELD.put(image, held - total);
        Decimal.FREE.put(image, next);
        image[STATE] = 'V';
        writer = 'V';
        return "BACK";
    }

    private String writeBatch() {
        Decimal.BBASE.put(image, mrev);
        Decimal.BSEQ.put(image, ticket);
        Decimal.MREV.put(image, mrev + 1);
        if (op == 'S') return sweep();
        return closeDay();
    }

    private String sweep() {
        Decimal.POOL.put(image, pool - portion);
        Decimal.FREE.put(image, next);
        image[PHASE] = '1';
        writer = 'B';
        return "SWPT";
    }

    private String closeDay() {
        Decimal.TODAY.put(image, today + 1);
        Decimal.PAID.put(image, 0);
        image[PHASE] = '0';
        writer = 'B';
        return "NEXT";
    }
}
