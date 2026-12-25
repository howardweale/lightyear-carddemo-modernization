public final class Candidate {
    public static String decide(String input) {
        return new Candidate(input).payout();
    }

    public static String apply(String command, Port port) {
        String records = port.lock();
        String reply = decide(command + records);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    // Offsets are zero-based in the complete command, merchant and item image.
    private static final int COMMAND_SIZE = 34;
    private static final long MAX_BALANCE = 99_999_999L;
    private static final long MAX_ITEM_AMOUNT = 9_999_999L;

    private record Decimal(int start, int width) {
        long read(char[] image) {
            long value = 0;
            for (int i = start; i < start + width; i++) {
                char digit = image[i];
                if (digit < '0' || digit > '9') return -1;
                value = value * 10 + (digit - '0');
            }
            return value;
        }

        void write(char[] image, long value) {
            for (int i = start + width - 1; i >= start; i--) {
                image[i] = (char) ('0' + value % 10);
                value /= 10;
            }
        }
    }

    private static final Decimal DAY = new Decimal(8, 4);
    private static final Decimal TICKET = new Decimal(12, 5);
    private static final Decimal MWANT = new Decimal(17, 5);
    private static final Decimal IWANT = new Decimal(22, 3);
    private static final Decimal AMOUNT = new Decimal(25, 7);

    private static final Decimal TODAY = new Decimal(39, 4);
    private static final Decimal MREV = new Decimal(43, 5);
    private static final Decimal FREE = new Decimal(48, 8);
    private static final Decimal HELD = new Decimal(56, 8);
    private static final Decimal POOL = new Decimal(64, 8);
    private static final Decimal PAID = new Decimal(72, 8);
    private static final Decimal LIMIT = new Decimal(80, 8);
    private static final int PHASE = 88;
    private static final Decimal BSEQ = new Decimal(89, 5);
    private static final Decimal BBASE = new Decimal(94, 5);

    private static final int STATE = 106;
    private static final Decimal IREV = new Decimal(107, 3);
    private static final Decimal FACE = new Decimal(110, 7);
    private static final Decimal BOND = new Decimal(117, 7);
    private static final int SPEED = 124;
    private static final Decimal STAMP = new Decimal(125, 4);
    private static final Decimal ISEQ = new Decimal(129, 5);
    private static final Decimal IBASE = new Decimal(134, 5);

    // Fields below retain the original values even while a writer patches the image.
    private final char[] image;
    private final char op, flag, fault, plan, gate, phase, state, speed;
    private final String merchantId, key, account, owner, reference;
    private final long day, ticket, wantedMerchant, wantedItem, amount;
    private final long today, merchantRevision, free, held, pool, paid, limit;
    private final long batchSequence, batchBase;
    private final long itemRevision, face, bond, stamp, itemSequence, itemBase;
    private final boolean batch;

    private long room, basis, rate, portion;
    private long total, next;
    private String status = "0000";
    private char writer = '0';

    private Candidate(String input) {
        image = input.toCharArray();
        op = image[0];
        merchantId = input.substring(1, 4);
        key = input.substring(4, 8);
        day = DAY.read(image);
        ticket = TICKET.read(image);
        wantedMerchant = MWANT.read(image);
        wantedItem = IWANT.read(image);
        amount = AMOUNT.read(image);
        flag = image[32];
        fault = image[33];

        account = input.substring(34, 37);
        plan = image[37];
        gate = image[38];
        today = TODAY.read(image);
        merchantRevision = MREV.read(image);
        free = FREE.read(image);
        held = HELD.read(image);
        pool = POOL.read(image);
        paid = PAID.read(image);
        limit = LIMIT.read(image);
        phase = image[PHASE];
        batchSequence = BSEQ.read(image);
        batchBase = BBASE.read(image);

        owner = input.substring(99, 102);
        reference = input.substring(102, 106);
        state = image[STATE];
        itemRevision = IREV.read(image);
        face = FACE.read(image);
        bond = BOND.read(image);
        speed = image[SPEED];
        stamp = STAMP.read(image);
        itemSequence = ISEQ.read(image);
        itemBase = IBASE.read(image);
        batch = op == 'S' || op == 'C';
    }

    private String payout() {
        prepare();
        if (batch) {
            runBatch();
        } else {
            runOnline();
        }
        return status + writer + new String(image, COMMAND_SIZE, image.length - COMMAND_SIZE);
    }

    private void prepare() {
        // Malformed decimal operands always fail validation before any auxiliary is read.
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
        portion = calculatePortion();
    }

    private long levelRate() {
        return batch ? 2000 : 250;
    }

    private long bandedRate() {
        if (batch) return held > room ? 1000 : 3000;
        return 2 * basis > room ? 375 : 125;
    }

    private long calculatePortion() {
        if (batch) return basis * rate / 10_000;
        char effectiveSpeed = op == 'R' ? flag : speed;
        long extra = 0;
        if (effectiveSpeed == 'E') extra = held > room ? 125 : 75;
        return (basis * (rate + extra) + 9_999) / 10_000;
    }

    private boolean clear() {
        return status.equals("0000");
    }

    private void runOnline() {
        writer = 'X';
        validateInput();
        if (!clear()) return;
        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < itemSequence) {
            status = "PAST";
        } else if (ticket == itemSequence) {
            replayItem();
        }
        if (clear()) validateCommand();
        if (!clear()) return;
        if (op == 'I') {
            inquire();
        } else {
            checkWrite();
            if (clear()) writeItem();
        }
    }

    private void runBatch() {
        writer = 'X';
        validateInput();
        if (!clear()) return;
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < batchSequence) {
            status = "PAST";
        } else if (ticket == batchSequence) {
            replayBatch();
        }
        if (clear()) validateCommand();
        if (clear()) checkWrite();
        if (clear()) writeBatch();
    }

    private void validateInput() {
        if (day < 0 || ticket < 0 || wantedMerchant < 0 || wantedItem < 0 || amount < 0) {
            status = "FORM";
        } else if (merchantId.equals("000") || "012".indexOf(fault) < 0) {
            status = "FORM";
        } else if ("RPVISC".indexOf(op) < 0) {
            status = "OPER";
        } else {
            validateMerchant();
        }
        if (clear()) validateItem();
        if (clear()) validateKeys();
    }

    private void validateMerchant() {
        if (today < 0 || merchantRevision < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || batchSequence < 0 || batchBase < 0) {
            status = "MIMG";
        } else if (account.equals("000") || today == 0) {
            status = "MIMG";
        } else if ("ABC".indexOf(plan) < 0 || "ODF".indexOf(gate) < 0) {
            status = "MIMG";
        } else if (phase != '0' && phase != '1') {
            status = "MIMG";
        } else if (paid > limit || (merchantRevision == 0 && (held != 0 || paid != 0))) {
            status = "MIMG";
        } else {
            validateBatchHistory();
        }
    }

    private void validateBatchHistory() {
        if (batchSequence == 0) {
            if (phase != '0' || batchBase != 0) status = "MIMG";
        } else if (batchBase >= merchantRevision) {
            status = "MIMG";
        } else if (phase == '1') {
            if (batchSequence == 99_999) status = "MIMG";
        } else if (today < 2 || batchSequence < 2 || batchBase < 1) {
            status = "MIMG";
        } else if (merchantRevision == batchBase + 1 && paid != 0) {
            status = "MIMG";
        }
    }

    private void validateItem() {
        if (itemRevision < 0 || face < 0 || bond < 0 || stamp < 0 || itemSequence < 0 || itemBase < 0) {
            status = "IIMG";
        } else if (owner.equals("000")) {
            status = "IIMG";
        } else if (state == 'U') {
            if (itemRevision != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || itemSequence != 0 || itemBase != 0) {
                status = "IIMG";
            }
        } else if (reference.equals("0000")) {
            status = "IIMG";
        } else if ("HPV".indexOf(state) >= 0) {
            validateUsedItem();
        } else {
            status = "IIMG";
        }
    }

    private void validateUsedItem() {
        if (itemRevision == 0 || face == 0 || bond == 0 || stamp == 0) {
            status = "IIMG";
        } else if (bond > face || itemSequence < itemRevision || itemBase < itemRevision - 1) {
            status = "IIMG";
        } else if (speed != 'N' && speed != 'E') {
            status = "IIMG";
        } else if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) {
            status = "IIMG";
        } else if (state == 'H') {
            if (itemRevision % 2 != 1 || itemSequence == 99_999) status = "IIMG";
        } else if (itemRevision % 2 != 0) {
            status = "IIMG";
        }
    }

    private void validateKeys() {
        if (!merchantId.equals(account) || !owner.equals(account) || !key.equals(reference)) {
            status = "KEYS";
        } else if (batch) {
            if (!key.equals("0000")) status = "SLOT";
        } else if (key.equals("0000")) {
            status = "SLOT";
        } else if (state != 'U') {
            validateLink();
        }
    }

    private void validateLink() {
        if (itemBase >= merchantRevision || stamp > today) {
            status = "LINK";
        } else if (batchSequence > 0 && itemBase == batchBase) {
            status = "LINK";
        } else if (batchSequence == 0 || itemBase > batchBase) {
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (clear()) validateCoverage();
    }

    private void validateCoverage() {
        if (state == 'H') {
            total = face + bond;
            if (total > held) status = "LINK";
        } else if (state == 'P') {
            if (stamp == today && face > paid) status = "LINK";
        }
    }

    private void replayItem() {
        if (day != stamp || wantedMerchant != itemBase || wantedItem != itemRevision - 1) {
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
        long priorDay = phase == '1' ? today : today - 1;
        if (op == prior && day == priorDay && wantedMerchant == batchBase
                && wantedItem == 0 && amount == 0 && flag == '0') {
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
        if (clear()) validateCurrent();
    }

    private void validateCurrent() {
        if (day != today) status = "DATE";
        else if (fault == '1') status = "BUSY";
        else if (wantedMerchant != merchantRevision) status = "MVER";
        else if (wantedItem != itemRevision) status = "IVER";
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
        if (merchantRevision == 99_999) {
            status = "MEND";
        } else if (merchantRevision == 99_998 && (op == 'R' || op == 'S')) {
            status = "MEND";
        } else if (batch) {
            checkBatch();
        } else {
            checkItem();
        }
        if (clear() && fault == '2') status = "FAIL";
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
            if (next > MAX_BALANCE || portion > pool) status = "OVER";
        }
    }

    private void checkItem() {
        if (itemRevision == 999 || (op == 'R' && itemRevision == 998)) {
            status = "IEND";
        } else {
            checkTransition();
        }
        if (!clear()) return;
        if ((op == 'R' || op == 'P') && basis > room) {
            status = "CAPX";
        } else if (op == 'R') {
            checkBooking();
        } else {
            checkSettlement();
        }
    }

    private void checkTransition() {
        if (op == 'R' && gate != 'O') status = "GATE";
        else if (op == 'P' && gate == 'F') status = "GATE";
        else if (op == 'R' && state == 'H') status = "LIVE";
        else if ((op == 'P' || op == 'V') && state != 'H') status = "LIVE";
        else if (op == 'R' && (state == 'P' || state == 'V') && stamp == today) status = "REST";
        else if (op == 'P' && amount != face) status = "FACE";
    }

    private void checkBooking() {
        total = basis + portion;
        if (free < total) {
            status = "CASH";
        } else {
            next = held + total;
            if (next > MAX_BALANCE || basis > MAX_ITEM_AMOUNT || portion > MAX_ITEM_AMOUNT) {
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
        IBASE.write(image, merchantRevision);
        ISEQ.write(image, ticket);
        STAMP.write(image, today);
        IREV.write(image, itemRevision + 1);
        MREV.write(image, merchantRevision + 1);
        switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
        }
    }

    private void book() {
        FREE.write(image, free - total);
        HELD.write(image, next);
        image[STATE] = 'H';
        FACE.write(image, basis);
        BOND.write(image, portion);
        image[SPEED] = flag;
        writer = 'R';
        status = "BOOK";
    }

    private void release() {
        HELD.write(image, held - total);
        POOL.write(image, pool + bond);
        PAID.write(image, next);
        image[STATE] = 'P';
        writer = 'P';
        status = "PAID";
    }

    private void reverse() {
        HELD.write(image, held - total);
        FREE.write(image, next);
        image[STATE] = 'V';
        writer = 'V';
        status = "BACK";
    }

    private void writeBatch() {
        BBASE.write(image, merchantRevision);
        BSEQ.write(image, ticket);
        MREV.write(image, merchantRevision + 1);
        if (op == 'S') {
            sweep();
        } else {
            closeDay();
        }
    }

    private void sweep() {
        POOL.write(image, pool - portion);
        FREE.write(image, next);
        image[PHASE] = '1';
        writer = 'B';
        status = "SWPT";
    }

    private void closeDay() {
        TODAY.write(image, today + 1);
        PAID.write(image, 0);
        image[PHASE] = '0';
        writer = 'B';
        status = "NEXT";
    }
}
