public final class Candidate {
    public static String decide(String input) {
        return new Candidate(input).payout();
    }

    public static String apply(String command, Port port) {
        String fresh = port.lock();
        String reply = decide(command + fresh);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    // Positions are one-based within each group. Only writers change the raw image.
    private static final class Row {
        private final char[] data;

        Row(String raw) {
            data = raw.toCharArray();
        }

        char at(int position) {
            return data[position - 1];
        }

        String text(int position, int width) {
            return new String(data, position - 1, width);
        }

        int number(int position, int width) {
            int value = 0;
            for (int i = 0; i < width; i++) {
                char digit = at(position + i);
                if (digit < '0' || digit > '9') return -1;
                value = value * 10 + (digit - '0');
            }
            return value;
        }

        void put(int position, char value) {
            data[position - 1] = value;
        }

        void put(int position, int width, int value) {
            for (int i = width - 1; i >= 0; i--) {
                put(position + i, (char) ('0' + value % 10));
                value /= 10;
            }
        }

        @Override
        public String toString() {
            return new String(data);
        }
    }

    private static final int MAX_BALANCE = 99_999_999;
    private static final int MAX_ITEM_AMOUNT = 9_999_999;
    private final Row merchant, item;
    private final char op, flag, fault;
    private final String mid, key;
    private final int day, ticket, mwant, iwant, amount;
    private final String account, owner, ref;
    private final char plan, gate, phase, state, speed;
    private final int today, mrev, free, held, pool, paid, limit, bseq, bbase;
    private final int irev, face, bond, stamp, iseq, ibase;
    private final boolean batch;
    private int room, basis, portion;
    private int total, next;

    private Candidate(String input) {
        Row command = new Row(input.substring(0, 34));
        merchant = new Row(input.substring(34, 99));
        item = new Row(input.substring(99));

        op = command.at(1);
        mid = command.text(2, 3);
        key = command.text(5, 4);
        day = command.number(9, 4);
        ticket = command.number(13, 5);
        mwant = command.number(18, 5);
        iwant = command.number(23, 3);
        amount = command.number(26, 7);
        flag = command.at(33);
        fault = command.at(34);

        account = merchant.text(1, 3);
        plan = merchant.at(4);
        gate = merchant.at(5);
        today = merchant.number(6, 4);
        mrev = merchant.number(10, 5);
        free = merchant.number(15, 8);
        held = merchant.number(23, 8);
        pool = merchant.number(31, 8);
        paid = merchant.number(39, 8);
        limit = merchant.number(47, 8);
        phase = merchant.at(55);
        bseq = merchant.number(56, 5);
        bbase = merchant.number(61, 5);

        owner = item.text(1, 3);
        ref = item.text(4, 4);
        state = item.at(8);
        irev = item.number(9, 3);
        face = item.number(12, 7);
        bond = item.number(19, 7);
        speed = item.at(26);
        stamp = item.number(27, 4);
        iseq = item.number(31, 5);
        ibase = item.number(36, 5);
        batch = op == 'S' || op == 'C';
    }

    // A null status allows the next check. All terminal reads keep both images intact.
    private String payout() {
        prepare();
        String status = validate();
        if (status == null) status = batch ? batchTicket() : onlineTicket();
        if (status == null) status = checkTerms();
        if (status == null && op == 'I') status = inquire();
        if (status == null) status = checkWrite();
        if (status != null) return reply(status, 'X');
        return batch ? writeBatch() : writeItem();
    }

    private String reply(String status, char writer) {
        return status + writer + merchant + item;
    }

    private void prepare() {
        // Invalid numeric inputs are rejected before any derived value can be used.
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
            char requestedSpeed = op == 'R' ? flag : speed;
            int extra = requestedSpeed == 'E' ? (held > room ? 125 : 75) : 0;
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
        String status = validateMerchant();
        if (status == null) status = validateItem();
        if (status == null) status = checkKeys();
        return status;
    }

    private String validateMerchant() {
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
        if (bseq == 0) return phase != '0' || bbase != 0 ? "MIMG" : null;
        if (bbase >= mrev) return "MIMG";
        if (phase == '1') return bseq == 99_999 ? "MIMG" : null;
        if (today < 2 || bseq < 2 || bbase < 1) return "MIMG";
        if (mrev == bbase + 1 && paid != 0) return "MIMG";
        return null;
    }

    private String validateItem() {
        if (irev < 0 || face < 0 || bond < 0 || stamp < 0 || iseq < 0 || ibase < 0) return "IIMG";
        if (owner.equals("000")) return "IIMG";
        if (state == 'U') {
            if (irev != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || iseq != 0 || ibase != 0) return "IIMG";
            return null;
        }
        if (ref.equals("0000")) return "IIMG";
        if ("HPV".indexOf(state) < 0) return "IIMG";
        return checkItemHistory();
    }

    private String checkItemHistory() {
        if (irev == 0 || face == 0 || bond == 0 || stamp == 0) return "IIMG";
        if (bond > face || iseq < irev || ibase < irev - 1) return "IIMG";
        if (speed != 'N' && speed != 'E') return "IIMG";
        if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) return "IIMG";
        if (state == 'H') return irev % 2 != 1 || iseq == 99_999 ? "IIMG" : null;
        return irev % 2 != 0 ? "IIMG" : null;
    }

    private String checkKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) return "KEYS";
        if (batch) return key.equals("0000") ? null : "SLOT";
        if (key.equals("0000")) return "SLOT";
        return state == 'U' ? null : checkLink();
    }

    private String checkLink() {
        if (ibase >= mrev || stamp > today) return "LINK";
        if (bseq > 0 && ibase == bbase) return "LINK";
        if (bseq == 0 || ibase > bbase) {
            if (stamp != today) return "LINK";
        } else if (phase == '0' && stamp >= today) {
            return "LINK";
        }
        if (state == 'H') {
            total = face + bond;
            if (total > held) return "LINK";
        } else if (state == 'P' && stamp == today && face > paid) {
            return "LINK";
        }
        return null;
    }

    private String onlineTicket() {
        if (op == 'I') return ticket == 0 ? null : "TICK";
        if (ticket == 0 || (op == 'R' && ticket == 99_999)) return "TICK";
        if (ticket < iseq) return "PAST";
        if (ticket == iseq) return replayItem();
        return null;
    }

    private String replayItem() {
        if (day != stamp || mwant != ibase || iwant != irev - 1) return "CLSH";
        if (state == 'H' && op == 'R' && amount == face && flag == speed) return "ECHO";
        if (state == 'P' && op == 'P' && amount == face && flag == '0') return "ECHO";
        if (state == 'V' && op == 'V' && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String batchTicket() {
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) return "TICK";
        if (ticket < bseq) return "PAST";
        if (ticket == bseq) return replayBatch();
        return null;
    }

    private String replayBatch() {
        char prior = phase == '1' ? 'S' : 'C';
        int when = phase == '1' ? today : today - 1;
        if (op == prior && day == when && mwant == bbase && iwant == 0
                && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String checkTerms() {
        if (op == 'R' && flag != 'N' && flag != 'E') return "FLAG";
        if (op != 'R' && flag != '0') return "FLAG";
        if (op == 'R' || op == 'P') {
            if (amount == 0 || (flag == 'E' && (amount > 5_000_000 || amount % 5 != 0))) return "AMNT";
        } else if (amount != 0) {
            return "AMNT";
        }
        if (day != today) return "DATE";
        if (fault == '1') return "BUSY";
        if (mwant != mrev) return "MVER";
        if (iwant != irev) return "IVER";
        return null;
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
        if (status == null && fault == '2') return "FAIL";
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
        return null;
    }

    private String checkItemWrite() {
        if (irev == 999 || (op == 'R' && irev == 998)) return "IEND";
        if (op == 'R' && gate != 'O') return "GATE";
        if (op == 'P' && gate == 'F') return "GATE";
        if (op == 'R' && state == 'H') return "LIVE";
        if ((op == 'P' || op == 'V') && state != 'H') return "LIVE";
        if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) return "REST";
        if (op == 'P' && amount != face) return "FACE";
        if ((op == 'R' || op == 'P') && basis > room) return "CAPX";
        return op == 'R' ? checkBooking() : checkSettlement();
    }

    private String checkBooking() {
        total = basis + portion;
        if (free < total) return "CASH";
        next = held + total;
        if (next > MAX_BALANCE || basis > MAX_ITEM_AMOUNT || portion > MAX_ITEM_AMOUNT) return "OVER";
        return null;
    }

    private String checkSettlement() {
        // The link check has already established the full held amount for this item.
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

    private String writeItem() {
        item.put(36, 5, mrev);
        item.put(31, 5, ticket);
        item.put(27, 4, today);
        item.put(9, 3, irev + 1);
        merchant.put(10, 5, mrev + 1);
        if (op == 'R') {
            merchant.put(15, 8, free - total);
            merchant.put(23, 8, next);
            item.put(8, 'H');
            item.put(12, 7, basis);
            item.put(19, 7, portion);
            item.put(26, flag);
            return reply("BOOK", 'R');
        }
        if (op == 'P') {
            merchant.put(23, 8, held - total);
            merchant.put(31, 8, pool + bond);
            merchant.put(39, 8, next);
            item.put(8, 'P');
            return reply("PAID", 'P');
        }
        merchant.put(23, 8, held - total);
        merchant.put(15, 8, next);
        item.put(8, 'V');
        return reply("BACK", 'V');
    }

    private String writeBatch() {
        merchant.put(61, 5, mrev);
        merchant.put(56, 5, ticket);
        merchant.put(10, 5, mrev + 1);
        if (op == 'S') {
            merchant.put(31, 8, pool - portion);
            merchant.put(15, 8, next);
            merchant.put(55, '1');
            return reply("SWPT", 'B');
        }
        merchant.put(6, 4, today + 1);
        merchant.put(39, 8, 0);
        merchant.put(55, '0');
        return reply("NEXT", 'B');
    }
}
