/** One payout decision over a private copy of the fixed-width records. */
public final class Candidate {
    private static final int MERCHANT = 34;
    private static final int ITEM = MERCHANT + 65;
    private static final int MAX_BALANCE = 99_999_999;
    private static final int MAX_ITEM_AMOUNT = 9_999_999;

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

    private final char[] image;
    private final char op, flag, fault;
    private final boolean batch;
    private final String merchantId, key;
    private final int day, ticket, expectedMerchant, expectedItem, amount;

    private final String account;
    private final char plan, gate, phase;
    private final int today, merchantRevision, free, held, pool, paid, limit;
    private final int batchTicket, batchBase;

    private final String owner, reference;
    private final char state, speed;
    private final int itemRevision, face, bond, stamp, itemTicket, itemBase;

    private int room, basis, rate, portion;
    private int total, next;
    private String status = "0000";
    private char writer = 'X';

    private Candidate(String input) {
        image = input.toCharArray();
        op = image[0];
        batch = op == 'S' || op == 'C';
        merchantId = input.substring(1, 4);
        key = input.substring(4, 8);
        day = decimal(8, 4);
        ticket = decimal(12, 5);
        expectedMerchant = decimal(17, 5);
        expectedItem = decimal(22, 3);
        amount = decimal(25, 7);
        flag = image[32];
        fault = image[33];

        account = input.substring(MERCHANT, MERCHANT + 3);
        plan = image[MERCHANT + 3];
        gate = image[MERCHANT + 4];
        today = decimal(MERCHANT + 5, 4);
        merchantRevision = decimal(MERCHANT + 9, 5);
        free = decimal(MERCHANT + 14, 8);
        held = decimal(MERCHANT + 22, 8);
        pool = decimal(MERCHANT + 30, 8);
        paid = decimal(MERCHANT + 38, 8);
        limit = decimal(MERCHANT + 46, 8);
        phase = image[MERCHANT + 54];
        batchTicket = decimal(MERCHANT + 55, 5);
        batchBase = decimal(MERCHANT + 60, 5);

        owner = input.substring(ITEM, ITEM + 3);
        reference = input.substring(ITEM + 3, ITEM + 7);
        state = image[ITEM + 7];
        itemRevision = decimal(ITEM + 8, 3);
        face = decimal(ITEM + 11, 7);
        bond = decimal(ITEM + 18, 7);
        speed = image[ITEM + 25];
        stamp = decimal(ITEM + 26, 4);
        itemTicket = decimal(ITEM + 30, 5);
        itemBase = decimal(ITEM + 35, 5);
    }

    // Keep malformed fields distinct from zero without changing their bytes.
    private int decimal(int start, int width) {
        int value = 0;
        for (int i = start; i < start + width; i++) {
            char digit = image[i];
            if (digit < '0' || digit > '9') return -1;
            value = value * 10 + (digit - '0');
        }
        return value;
    }

    private void put(int start, int width, int value) {
        for (int i = start + width - 1; i >= start; i--) {
            image[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private boolean pending() {
        return status.equals("0000");
    }

    private String payout() {
        prepare();
        if (batch) processBatch();
        else processOnline();
        return status + writer + new String(image, MERCHANT, 105);
    }

    private void prepare() {
        // Invalid operands stop in validation before any auxiliary value is used.
        if (limit < 0 || paid < 0 || amount < 0 || face < 0 || pool < 0 || held < 0) return;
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
        if (batch) {
            portion = (int) ((long) basis * rate / 10_000);
        } else {
            char priority = op == 'R' ? flag : speed;
            int surcharge = priority == 'E' ? (held > room ? 125 : 75) : 0;
            portion = (int) (((long) basis * (rate + surcharge) + 9_999) / 10_000);
        }
    }

    private int levelRate() {
        return batch ? 2_000 : 250;
    }

    private int bandedRate() {
        if (batch) return held > room ? 1_000 : 3_000;
        return 2L * basis > room ? 375 : 125;
    }

    private void processOnline() {
        validate();
        if (!pending()) return;
        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < itemTicket) {
            status = "PAST";
        } else if (ticket == itemTicket) {
            replayItem();
        }
        if (pending()) checkCommand();
        if (!pending()) return;
        if (op == 'I') {
            inquire();
        } else {
            authorizeWrite();
            if (pending()) writeItem();
        }
    }

    private void processBatch() {
        validate();
        if (!pending()) return;
        if (ticket == 0 || (op == 'S' && ticket == 99_999)) {
            status = "TICK";
        } else if (ticket < batchTicket) {
            status = "PAST";
        } else if (ticket == batchTicket) {
            replayBatch();
        }
        if (pending()) checkCommand();
        if (pending()) authorizeWrite();
        if (pending()) writeBatch();
    }

    private void validate() {
        if (day < 0 || ticket < 0 || expectedMerchant < 0 || expectedItem < 0 || amount < 0) {
            status = "FORM";
        } else if (merchantId.equals("000") || "012".indexOf(fault) < 0) {
            status = "FORM";
        } else if ("RPVISC".indexOf(op) < 0) {
            status = "OPER";
        } else {
            validateMerchant();
        }
        if (pending()) validateItem();
        if (pending()) validateKeys();
    }

    private void validateMerchant() {
        if (today < 0 || merchantRevision < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || batchTicket < 0 || batchBase < 0) {
            status = "MIMG";
        } else if (account.equals("000") || today == 0) {
            status = "MIMG";
        } else if ("ABC".indexOf(plan) < 0 || "ODF".indexOf(gate) < 0) {
            status = "MIMG";
        } else if (phase != '0' && phase != '1') {
            status = "MIMG";
        } else if (paid > limit) {
            status = "MIMG";
        } else if (merchantRevision == 0 && (held != 0 || paid != 0)) {
            status = "MIMG";
        } else {
            validateBatchHistory();
        }
    }

    private void validateBatchHistory() {
        if (batchTicket == 0) {
            if (phase != '0' || batchBase != 0) status = "MIMG";
        } else if (batchBase >= merchantRevision) {
            status = "MIMG";
        } else if (phase == '1') {
            if (batchTicket == 99_999) status = "MIMG";
        } else if (today < 2 || batchTicket < 2 || batchBase < 1) {
            status = "MIMG";
        } else if (merchantRevision == batchBase + 1 && paid != 0) {
            status = "MIMG";
        }
    }

    private void validateItem() {
        if (itemRevision < 0 || face < 0 || bond < 0 || stamp < 0 || itemTicket < 0 || itemBase < 0) {
            status = "IIMG";
        } else if (owner.equals("000")) {
            status = "IIMG";
        } else if (state == 'U') {
            if (itemRevision != 0 || face != 0 || bond != 0 || speed != '0'
                    || stamp != 0 || itemTicket != 0 || itemBase != 0) status = "IIMG";
        } else if (reference.equals("0000")) {
            status = "IIMG";
        } else if (state == 'H' || state == 'P' || state == 'V') {
            validateUsedItem();
        } else {
            status = "IIMG";
        }
    }

    private void validateUsedItem() {
        if (itemRevision == 0 || face == 0 || bond == 0 || stamp == 0) {
            status = "IIMG";
        } else if (bond > face || itemTicket < itemRevision || itemBase < itemRevision - 1) {
            status = "IIMG";
        } else if (speed != 'N' && speed != 'E') {
            status = "IIMG";
        } else if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) {
            status = "IIMG";
        } else if (state == 'H') {
            if (itemRevision % 2 != 1 || itemTicket == 99_999) status = "IIMG";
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
        } else if (batchTicket > 0 && itemBase == batchBase) {
            status = "LINK";
        } else if (batchTicket == 0 || itemBase > batchBase) {
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (pending()) validateCoverage();
    }

    private void validateCoverage() {
        if (state == 'H') {
            // Settlement and reversal consume the original reserved total.
            total = face + bond;
            if (total > held) status = "LINK";
        } else if (state == 'P' && stamp == today && face > paid) {
            status = "LINK";
        }
    }

    private void replayItem() {
        if (day != stamp || expectedMerchant != itemBase || expectedItem != itemRevision - 1) {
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
        int when = phase == '1' ? today : today - 1;
        if (op == prior && day == when && expectedMerchant == batchBase && expectedItem == 0
                && amount == 0 && flag == '0') {
            status = "ECHO";
        } else {
            status = "CLSH";
        }
    }

    private void checkCommand() {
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
        if (pending()) checkSnapshot();
    }

    private void checkSnapshot() {
        if (day != today) status = "DATE";
        else if (fault == '1') status = "BUSY";
        else if (expectedMerchant != merchantRevision) status = "MVER";
        else if (expectedItem != itemRevision) status = "IVER";
    }

    private void inquire() {
        switch (state) {
            case 'U' -> status = "IDLE";
            case 'P' -> status = "SENT";
            case 'V' -> status = "VOID";
            case 'H' -> {
                next = pool + bond;
                if (gate == 'F' || basis > room || next > MAX_BALANCE) status = "TIED";
                else status = "HELD";
            }
        }
    }

    private void authorizeWrite() {
        if (merchantRevision == 99_999) {
            status = "MEND";
        } else if (merchantRevision == 99_998 && (op == 'R' || op == 'S')) {
            status = "MEND";
        } else if (batch) {
            checkBatch();
        } else {
            checkItem();
        }
        if (pending() && fault == '2') status = "FAIL";
    }

    private void checkBatch() {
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

    private void checkItem() {
        if (itemRevision == 999 || (op == 'R' && itemRevision == 998)) {
            status = "IEND";
        } else {
            checkTransition();
        }
        if (!pending()) return;
        if ((op == 'R' || op == 'P') && basis > room) {
            status = "CAPX";
        } else if (op == 'R') {
            checkReservation();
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

    private void checkReservation() {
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

    // All writes below use pre-write field values and touch only the selected columns.
    private void writeItem() {
        put(ITEM + 35, 5, merchantRevision);
        put(ITEM + 30, 5, ticket);
        put(ITEM + 26, 4, today);
        put(ITEM + 8, 3, itemRevision + 1);
        put(MERCHANT + 9, 5, merchantRevision + 1);
        switch (op) {
            case 'R' -> reserve();
            case 'P' -> release();
            case 'V' -> reverse();
        }
    }

    private void reserve() {
        put(MERCHANT + 14, 8, free - total);
        put(MERCHANT + 22, 8, next);
        image[ITEM + 7] = 'H';
        put(ITEM + 11, 7, basis);
        put(ITEM + 18, 7, portion);
        image[ITEM + 25] = flag;
        writer = 'R';
        status = "BOOK";
    }

    private void release() {
        put(MERCHANT + 22, 8, held - total);
        put(MERCHANT + 30, 8, pool + bond);
        put(MERCHANT + 38, 8, next);
        image[ITEM + 7] = 'P';
        writer = 'P';
        status = "PAID";
    }

    private void reverse() {
        put(MERCHANT + 22, 8, held - total);
        put(MERCHANT + 14, 8, next);
        image[ITEM + 7] = 'V';
        writer = 'V';
        status = "BACK";
    }

    private void writeBatch() {
        put(MERCHANT + 60, 5, merchantRevision);
        put(MERCHANT + 55, 5, ticket);
        put(MERCHANT + 9, 5, merchantRevision + 1);
        if (op == 'S') sweep();
        else closeDay();
    }

    private void sweep() {
        put(MERCHANT + 30, 8, pool - portion);
        put(MERCHANT + 14, 8, next);
        image[MERCHANT + 54] = '1';
        writer = 'B';
        status = "SWPT";
    }

    private void closeDay() {
        put(MERCHANT + 5, 4, today + 1);
        put(MERCHANT + 38, 8, 0);
        image[MERCHANT + 54] = '0';
        writer = 'B';
        status = "NEXT";
    }
}
