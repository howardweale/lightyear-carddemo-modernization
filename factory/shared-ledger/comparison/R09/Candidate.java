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

    // Positions are one-based within a group. Only a successful writer edits the images.
    private static final class Image {
        private final char[] data;

        Image(String raw) {
            data = raw.toCharArray();
        }

        char at(int position) {
            return data[position - 1];
        }

        String text(int first, int width) {
            return new String(data, first - 1, width);
        }

        int number(int first, int width) {
            int value = 0;
            for (int pos = first; pos < first + width; pos++) {
                char c = at(pos);
                if (c < '0' || c > '9') return -1;
                value = value * 10 + (c - '0');
            }
            return value;
        }

        void set(int position, char value) {
            data[position - 1] = value;
        }

        void put(int first, int width, int value) {
            String digits = Integer.toString(value);
            String field = "0".repeat(width - digits.length()) + digits;
            field.getChars(0, width, data, first - 1);
        }
    }

    private final Image merchant, item;
    private final char op, flag, fault, plan, gate, phase, state, speed;
    private final String mid, key, account, owner, ref;
    private final int day, ticket, expectedMerchant, expectedItem, amount;
    private final int today, merchantRevision, free, held, pool, paid, limit, batchSeq, batchBase;
    private final int itemRevision, face, bond, stamp, itemSeq, itemBase;
    private final boolean batch;

    // Scratch belongs to one call. A linked hold supplies total to both settlement paths.
    private int room, basis, portion;
    private int total, next;

    private Candidate(String input) {
        Image command = new Image(input.substring(0, 34));
        merchant = new Image(input.substring(34, 99));
        item = new Image(input.substring(99, 139));

        op = command.at(1);
        mid = command.text(2, 3);
        key = command.text(5, 4);
        day = command.number(9, 4);
        ticket = command.number(13, 5);
        expectedMerchant = command.number(18, 5);
        expectedItem = command.number(23, 3);
        amount = command.number(26, 7);
        flag = command.at(33);
        fault = command.at(34);

        account = merchant.text(1, 3);
        plan = merchant.at(4);
        gate = merchant.at(5);
        today = merchant.number(6, 4);
        merchantRevision = merchant.number(10, 5);
        free = merchant.number(15, 8);
        held = merchant.number(23, 8);
        pool = merchant.number(31, 8);
        paid = merchant.number(39, 8);
        limit = merchant.number(47, 8);
        phase = merchant.at(55);
        batchSeq = merchant.number(56, 5);
        batchBase = merchant.number(61, 5);

        owner = item.text(1, 3);
        ref = item.text(4, 4);
        state = item.at(8);
        itemRevision = item.number(9, 3);
        face = item.number(12, 7);
        bond = item.number(19, 7);
        speed = item.at(26);
        stamp = item.number(27, 4);
        itemSeq = item.number(31, 5);
        itemBase = item.number(36, 5);

        batch = op == 'S' || op == 'C';
    }

    private String reply(String status, char writer) {
        return status + writer + new String(merchant.data) + new String(item.data);
    }

    // A null check result continues the decision. Every other status is terminal.
    private String payout() {
        // Malformed numeric operands fail validation before any prepared value is read.
        if (amount >= 0 && limit >= 0 && paid >= 0 && pool >= 0 && held >= 0 && face >= 0) {
            prepare();
        }
        String status = validate();
        if (status == null) status = batch ? batchTicket() : onlineTicket();
        if (status == null) status = checkArguments();
        if (status != null) return reply(status, 'X');
        if (op == 'I') return reply(inquire(), 'X');

        status = checkWrite();
        if (status != null) return reply(status, 'X');
        return batch ? writeBatch() : writeItem();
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
        return 2 * basis > room ? 375 : 125;
    }

    private String validate() {
        if (day < 0 || ticket < 0 || expectedMerchant < 0 || expectedItem < 0 || amount < 0) {
            return "FORM";
        }
        if (mid.equals("000") || (fault != '0' && fault != '1' && fault != '2')) return "FORM";
        if (op != 'R' && op != 'P' && op != 'V' && op != 'I' && !batch) return "OPER";

        String status = validateMerchant();
        if (status == null) status = validateItem();
        if (status == null) status = validateLink();
        return status;
    }

    private String validateMerchant() {
        if (today < 0 || merchantRevision < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || batchSeq < 0 || batchBase < 0) return "MIMG";
        if (account.equals("000") || today == 0) return "MIMG";
        if (plan != 'A' && plan != 'B' && plan != 'C') return "MIMG";
        if (gate != 'O' && gate != 'D' && gate != 'F') return "MIMG";
        if (phase != '0' && phase != '1') return "MIMG";
        if (paid > limit) return "MIMG";
        if (merchantRevision == 0 && (held != 0 || paid != 0)) return "MIMG";
        return validateBatchHistory();
    }

    private String validateBatchHistory() {
        if (batchSeq == 0) {
            return phase != '0' || batchBase != 0 ? "MIMG" : null;
        }
        if (batchBase >= merchantRevision) return "MIMG";
        if (phase == '1') return batchSeq == 99_999 ? "MIMG" : null;
        if (today < 2 || batchSeq < 2 || batchBase < 1) return "MIMG";
        if (merchantRevision == batchBase + 1 && paid != 0) return "MIMG";
        return null;
    }

    private String validateItem() {
        if (itemRevision < 0 || face < 0 || bond < 0 || stamp < 0 || itemSeq < 0 || itemBase < 0) {
            return "IIMG";
        }
        if (owner.equals("000")) return "IIMG";
        if (state == 'U') {
            if (itemRevision != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || itemSeq != 0 || itemBase != 0) return "IIMG";
            return null;
        }
        if (ref.equals("0000")) return "IIMG";
        if (state == 'H' || state == 'P' || state == 'V') return validateUsedItem();
        return "IIMG";
    }

    private String validateUsedItem() {
        if (itemRevision == 0 || face == 0 || bond == 0 || stamp == 0) return "IIMG";
        if (bond > face || itemSeq < itemRevision || itemBase < itemRevision - 1) return "IIMG";
        if (speed != 'N' && speed != 'E') return "IIMG";
        if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) return "IIMG";
        if (state == 'H') {
            if (itemRevision % 2 != 1 || itemSeq == 99_999) return "IIMG";
        } else if (itemRevision % 2 != 0) {
            return "IIMG";
        }
        return null;
    }

    private String validateLink() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) return "KEYS";
        if (batch) return key.equals("0000") ? null : "SLOT";
        if (key.equals("0000")) return "SLOT";
        if (state == 'U') return null;
        return validateHistory();
    }

    private String validateHistory() {
        if (itemBase >= merchantRevision || stamp > today) return "LINK";
        if (batchSeq > 0 && itemBase == batchBase) return "LINK";
        if (batchSeq == 0 || itemBase > batchBase) {
            if (stamp != today) return "LINK";
        } else if (phase == '0' && stamp >= today) {
            return "LINK";
        }
        return validateBalances();
    }

    private String validateBalances() {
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
        if (ticket < itemSeq) return "PAST";
        if (ticket == itemSeq) return replayItem();
        return null;
    }

    private String replayItem() {
        if (day != stamp || expectedMerchant != itemBase || expectedItem != itemRevision - 1) {
            return "CLSH";
        }
        if (state == 'H' && op == 'R' && amount == face && flag == speed) return "ECHO";
        if (state == 'P' && op == 'P' && amount == face && flag == '0') return "ECHO";
        if (state == 'V' && op == 'V' && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
    }

    private String batchTicket() {
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) return "TICK";
        if (ticket < batchSeq) return "PAST";
        if (ticket == batchSeq) return replayBatch();
        return null;
    }

    private String replayBatch() {
        char prior = phase == '1' ? 'S' : 'C';
        int when = phase == '1' ? today : today - 1;
        if (op == prior && day == when && expectedMerchant == batchBase
                && expectedItem == 0 && amount == 0 && flag == '0') return "ECHO";
        return "CLSH";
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
        return checkCurrent();
    }

    private String checkCurrent() {
        if (day != today) return "DATE";
        if (fault == '1') return "BUSY";
        if (expectedMerchant != merchantRevision) return "MVER";
        if (expectedItem != itemRevision) return "IVER";
        return null;
    }

    private String inquire() {
        if (state == 'U') return "IDLE";
        if (state == 'P') return "SENT";
        if (state == 'V') return "VOID";
        next = pool + bond;
        if (gate == 'F' || basis > room || next > 99_999_999) return "TIED";
        return "HELD";
    }

    private String checkWrite() {
        if (merchantRevision == 99_999) return "MEND";
        if (merchantRevision == 99_998 && (op == 'R' || op == 'S')) return "MEND";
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
            if (next > 99_999_999 || portion > pool) return "OVER";
        }
        return null;
    }

    private String checkItemWrite() {
        if (itemRevision == 999 || (op == 'R' && itemRevision == 998)) return "IEND";
        String status = checkEligibility();
        if (status != null) return status;
        if ((op == 'R' || op == 'P') && basis > room) return "CAPX";
        return op == 'R' ? checkRequest() : checkSettlement();
    }

    private String checkEligibility() {
        if (op == 'R' && gate != 'O') return "GATE";
        if (op == 'P' && gate == 'F') return "GATE";
        if (op == 'R' && state == 'H') return "LIVE";
        if ((op == 'P' || op == 'V') && state != 'H') return "LIVE";
        if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) return "REST";
        if (op == 'P' && amount != face) return "FACE";
        return null;
    }

    private String checkRequest() {
        total = basis + portion;
        if (free < total) return "CASH";
        next = held + total;
        if (next > 99_999_999 || basis > 9_999_999 || portion > 9_999_999) return "OVER";
        return null;
    }

    private String checkSettlement() {
        if (op == 'P') {
            next = pool + bond;
            if (next > 99_999_999) return "OVER";
            next = paid + basis;
            if (next > 99_999_999) return "OVER";
        } else {
            next = free + total;
            if (next > 99_999_999) return "OVER";
        }
        return null;
    }

    private String writeItem() {
        item.put(36, 5, merchantRevision);
        item.put(31, 5, ticket);
        item.put(27, 4, today);
        item.put(9, 3, itemRevision + 1);
        merchant.put(10, 5, merchantRevision + 1);
        return switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
            default -> throw new AssertionError();
        };
    }

    private String book() {
        merchant.put(15, 8, free - total);
        merchant.put(23, 8, next);
        item.set(8, 'H');
        item.put(12, 7, basis);
        item.put(19, 7, portion);
        item.set(26, flag);
        return reply("BOOK", 'R');
    }

    private String release() {
        merchant.put(23, 8, held - total);
        merchant.put(31, 8, pool + bond);
        merchant.put(39, 8, next);
        item.set(8, 'P');
        return reply("PAID", 'P');
    }

    private String reverse() {
        merchant.put(23, 8, held - total);
        merchant.put(15, 8, next);
        item.set(8, 'V');
        return reply("BACK", 'V');
    }

    private String writeBatch() {
        merchant.put(61, 5, merchantRevision);
        merchant.put(56, 5, ticket);
        merchant.put(10, 5, merchantRevision + 1);
        if (op == 'S') return sweep();
        return closeDay();
    }

    private String sweep() {
        merchant.put(31, 8, pool - portion);
        merchant.put(15, 8, next);
        merchant.set(55, '1');
        return reply("SWPT", 'B');
    }

    private String closeDay() {
        merchant.put(6, 4, today + 1);
        merchant.put(39, 8, 0);
        merchant.set(55, '0');
        return reply("NEXT", 'B');
    }
}
