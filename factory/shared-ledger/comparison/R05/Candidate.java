/** One independent payout decision per instance. */
public final class Candidate {
    public static String decide(String input) {
        return new Candidate(input).decidePayout();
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

    private static final long MAX_BALANCE = 99_999_999L;
    private static final long MAX_ITEM_AMOUNT = 9_999_999L;

    private final String images;
    private final char op, flag, fault;
    private final String mid, key;
    private final long day, ticket, mwant, iwant, amount;
    private final boolean batch;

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
    private char writer = 'X';

    private Candidate(String input) {
        String command = input.substring(0, 34);
        images = input.substring(34);
        String merchant = images.substring(0, 65);
        String item = images.substring(65);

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
        batch = op == 'S' || op == 'C';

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

    // A negative value records a failed numeric class check until its turn.
    private static long number(String image, int start, int end) {
        long value = 0;
        for (int i = start; i < end; i++) {
            char digit = image.charAt(i);
            if (digit < '0' || digit > '9') return -1;
            value = value * 10 + (digit - '0');
        }
        return value;
    }

    private static String digits(long value, int width) {
        String text = Long.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private String decidePayout() {
        prepare();
        String status = validateInput();
        if (status == null) {
            status = batch ? batchDecision() : onlineDecision();
        }
        if (writer == 'X') return status + writer + images;

        String merchant = account + plan + gate + digits(today, 4) + digits(mrev, 5)
                + digits(free, 8) + digits(held, 8) + digits(pool, 8) + digits(paid, 8)
                + digits(limit, 8) + phase + digits(bseq, 5) + digits(bbase, 5);
        String item = batch ? images.substring(65)
                : owner + ref + state + digits(irev, 3) + digits(face, 7) + digits(bond, 7)
                + speed + digits(stamp, 4) + digits(iseq, 5) + digits(ibase, 5);
        return status + writer + merchant + item;
    }

    private void prepare() {
        // Invalid numeric arguments always terminate in validation before auxiliary use.
        if (limit < 0 || paid < 0 || amount < 0 || face < 0 || pool < 0 || held < 0) return;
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

        if (batch) {
            portion = basis * rate / 10_000L;
        } else {
            char service = op == 'R' ? flag : speed;
            long extra = service == 'E' ? (held > room ? 125L : 75L) : 0L;
            portion = (basis * (rate + extra) + 9_999L) / 10_000L;
        }
    }

    private long levelRate() {
        return batch ? 2_000L : 250L;
    }

    private long bandedRate() {
        if (batch) return held > room ? 1_000L : 3_000L;
        return 2 * basis > room ? 375L : 125L;
    }

    // Validation returns the first terminal status, or null to continue.
    private String validateInput() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) return "FORM";
        if (mid.equals("000") || "012".indexOf(fault) < 0) return "FORM";
        if ("RPVISC".indexOf(op) < 0) return "OPER";
        if (!validMerchant()) return "MIMG";
        if (!validItem()) return "IIMG";
        return checkKeysAndLinks();
    }

    private boolean validMerchant() {
        if (today < 0 || mrev < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || bseq < 0 || bbase < 0) return false;
        if (account.equals("000") || today == 0) return false;
        if ("ABC".indexOf(plan) < 0 || "ODF".indexOf(gate) < 0) return false;
        if (phase != '0' && phase != '1') return false;
        if (paid > limit) return false;
        if (mrev == 0 && (held != 0 || paid != 0)) return false;
        return validBatchHistory();
    }

    private boolean validBatchHistory() {
        if (bseq == 0) return phase == '0' && bbase == 0;
        if (bbase >= mrev) return false;
        if (phase == '1') return bseq != 99_999;
        if (today < 2 || bseq < 2 || bbase < 1) return false;
        return mrev != bbase + 1 || paid == 0;
    }

    private boolean validItem() {
        if (irev < 0 || face < 0 || bond < 0 || stamp < 0 || iseq < 0 || ibase < 0) return false;
        if (owner.equals("000")) return false;
        if (state == 'U') {
            return irev == 0 && face == 0 && bond == 0 && speed == '0'
                    && stamp == 0 && iseq == 0 && ibase == 0;
        }
        if (ref.equals("0000")) return false;
        if ("HPV".indexOf(state) < 0) return false;
        return validItemHistory();
    }

    private boolean validItemHistory() {
        if (irev == 0 || face == 0 || bond == 0 || stamp == 0) return false;
        if (bond > face || iseq < irev || ibase < irev - 1) return false;
        if (speed != 'N' && speed != 'E') return false;
        if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) return false;
        if (state == 'H') return irev % 2 == 1 && iseq != 99_999;
        return irev % 2 == 0;
    }

    private String checkKeysAndLinks() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) return "KEYS";
        if (batch) return key.equals("0000") ? null : "SLOT";
        if (key.equals("0000")) return "SLOT";
        return state == 'U' ? null : checkHistoryLink();
    }

    private String checkHistoryLink() {
        if (ibase >= mrev || stamp > today) return "LINK";
        if (bseq > 0 && ibase == bbase) return "LINK";
        if (bseq == 0 || ibase > bbase) {
            if (stamp != today) return "LINK";
        } else if (phase == '0' && stamp >= today) {
            return "LINK";
        }
        return checkBalanceLink();
    }

    private String checkBalanceLink() {
        if (state == 'H') {
            // Release and reversal carry this original total through to the writer.
            total = face + bond;
            if (total > held) return "LINK";
        } else if (state == 'P' && stamp == today && face > paid) {
            return "LINK";
        }
        return null;
    }

    private String onlineDecision() {
        if (op == 'I') {
            if (ticket != 0) return "TICK";
        } else {
            if (ticket == 0 || (op == 'R' && ticket == 99_999)) return "TICK";
            if (ticket < iseq) return "PAST";
            if (ticket == iseq) return itemReplay();
        }
        String status = checkArguments();
        if (status != null) return status;
        if (op == 'I') return inquiry();
        status = checkWrite();
        if (status != null) return status;
        return writeItem();
    }

    private String batchDecision() {
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) return "TICK";
        if (ticket < bseq) return "PAST";
        if (ticket == bseq) return batchReplay();
        String status = checkArguments();
        if (status != null) return status;
        status = checkWrite();
        if (status != null) return status;
        return writeBatch();
    }

    private String itemReplay() {
        if (day != stamp || mwant != ibase || iwant != irev - 1) return "CLSH";
        if (state == 'H' && op == 'R' && amount == face && flag == speed) return "ECHO";
        if (state == 'P' && op == 'P' && amount == face && flag == '0') return "ECHO";
        if (state == 'V' && op == 'V' && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String batchReplay() {
        char prior = phase == '1' ? 'S' : 'C';
        long when = phase == '1' ? today : today - 1;
        boolean matches = op == prior && day == when && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0';
        return matches ? "ECHO" : "CLSH";
    }

    private String checkArguments() {
        if (op == 'R' && flag != 'N' && flag != 'E') return "FLAG";
        if (op != 'R' && flag != '0') return "FLAG";
        if (op == 'R' || op == 'P') {
            if (amount == 0 || (flag == 'E' && (amount > 5_000_000 || amount % 5 != 0))) {
                return "AMNT";
            }
        } else if (amount != 0) {
            return "AMNT";
        }
        return checkVersions();
    }

    private String checkVersions() {
        if (day != today) return "DATE";
        if (fault == '1') return "BUSY";
        if (mwant != mrev) return "MVER";
        if (iwant != irev) return "IVER";
        return null;
    }

    private String inquiry() {
        return switch (state) {
            case 'U' -> "IDLE";
            case 'P' -> "SENT";
            case 'V' -> "VOID";
            case 'H' -> {
                next = pool + bond;
                yield gate == 'F' || basis > room || next > MAX_BALANCE ? "TIED" : "HELD";
            }
            default -> throw new IllegalStateException();
        };
    }

    private String checkWrite() {
        if (mrev == 99_999) return "MEND";
        if (mrev == 99_998 && (op == 'R' || op == 'S')) return "MEND";
        String status = batch ? checkBatchWrite() : checkItemWrite();
        if (status != null) return status;
        return fault == '2' ? "FAIL" : null;
    }

    private String checkItemWrite() {
        if (irev == 999 || (op == 'R' && irev == 998)) return "IEND";
        String status = checkTransition();
        if (status != null) return status;
        if ((op == 'R' || op == 'P') && basis > room) return "CAPX";
        return op == 'R' ? checkBooking() : checkSettlement();
    }

    private String checkTransition() {
        if (op == 'R' && gate != 'O') return "GATE";
        if (op == 'P' && gate == 'F') return "GATE";
        if (op == 'R' && state == 'H') return "LIVE";
        if ((op == 'P' || op == 'V') && state != 'H') return "LIVE";
        if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) return "REST";
        if (op == 'P' && amount != face) return "FACE";
        return null;
    }

    private String checkBooking() {
        total = basis + portion;
        if (free < total) return "CASH";
        next = held + total;
        if (next > MAX_BALANCE || basis > MAX_ITEM_AMOUNT || portion > MAX_ITEM_AMOUNT) {
            return "OVER";
        }
        return null;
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
        return null;
    }

    private String checkBatchWrite() {
        if (op == 'S' && phase == '1') return "DONE";
        if (op == 'C' && phase == '0') return "NEED";
        if (op == 'C' && today == 9_999) return "LAST";
        if (op == 'S') {
            next = free + portion;
            if (next > MAX_BALANCE || portion > pool) return "OVER";
        }
        return null;
    }

    private String writeItem() {
        ibase = mrev;
        iseq = ticket;
        stamp = today;
        irev++;
        mrev++;
        return switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
            default -> throw new IllegalStateException();
        };
    }

    private String book() {
        free -= total;
        held = next;
        state = 'H';
        face = basis;
        bond = portion;
        speed = flag;
        writer = 'R';
        return "BOOK";
    }

    private String release() {
        held -= total;
        pool += bond;
        paid = next;
        state = 'P';
        writer = 'P';
        return "PAID";
    }

    private String reverse() {
        held -= total;
        free = next;
        state = 'V';
        writer = 'V';
        return "BACK";
    }

    private String writeBatch() {
        bbase = mrev;
        bseq = ticket;
        mrev++;
        return op == 'S' ? sweep() : closeDay();
    }

    private String sweep() {
        pool -= portion;
        free = next;
        phase = '1';
        writer = 'B';
        return "SWPT";
    }

    private String closeDay() {
        today++;
        paid = 0;
        phase = '0';
        writer = 'B';
        return "NEXT";
    }
}
