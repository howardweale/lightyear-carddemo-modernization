/** One private working block per payout. Only the reply crosses the transaction boundary. */
public final class Candidate {
    public static String decide(String input) {
        Candidate payout = new Candidate(input);
        payout.prepare();
        if (payout.isBatch()) {
            payout.processBatch();
        } else {
            payout.processOnline();
        }
        return payout.reply();
    }

    public static String apply(String command, Port port) {
        String rows = port.lock();
        String reply = decide(command + rows);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    private final String originalRows;
    private final char op, flag, fault;
    private final String merchantId, key;
    private final int day, ticket, expectedMerchant, expectedItem, amount;

    private final String account, owner, ref;
    private final char plan, gate;
    private final int limit;
    private int today, merchantRevision, free, held, pool, paid;
    private char phase;
    private int batchTicket, batchBase;

    private char state, speed;
    private int itemRevision, face, bond, stamp, itemTicket, itemBase;

    private int room, basis, portion;
    private int total, next;
    private String status = "0000";
    private char writer;

    private Candidate(String input) {
        originalRows = input.substring(34);
        String command = input.substring(0, 34);
        op = command.charAt(0);
        merchantId = command.substring(1, 4);
        key = command.substring(4, 8);
        day = number(command, 9, 12);
        ticket = number(command, 13, 17);
        expectedMerchant = number(command, 18, 22);
        expectedItem = number(command, 23, 25);
        amount = number(command, 26, 32);
        flag = command.charAt(32);
        fault = command.charAt(33);

        String merchant = originalRows.substring(0, 65);
        account = merchant.substring(0, 3);
        plan = merchant.charAt(3);
        gate = merchant.charAt(4);
        today = number(merchant, 6, 9);
        merchantRevision = number(merchant, 10, 14);
        free = number(merchant, 15, 22);
        held = number(merchant, 23, 30);
        pool = number(merchant, 31, 38);
        paid = number(merchant, 39, 46);
        limit = number(merchant, 47, 54);
        phase = merchant.charAt(54);
        batchTicket = number(merchant, 56, 60);
        batchBase = number(merchant, 61, 65);

        String item = originalRows.substring(65);
        owner = item.substring(0, 3);
        ref = item.substring(3, 7);
        state = item.charAt(7);
        itemRevision = number(item, 9, 11);
        face = number(item, 12, 18);
        bond = number(item, 19, 25);
        speed = item.charAt(25);
        stamp = number(item, 27, 30);
        itemTicket = number(item, 31, 35);
        itemBase = number(item, 36, 40);
    }

    // One-based inclusive positions. Defer malformed digits to the appropriate validation step.
    private static int number(String row, int first, int last) {
        int value = 0;
        for (int i = first - 1; i < last; i++) {
            char c = row.charAt(i);
            if (c < '0' || c > '9') return -1;
            value = value * 10 + (c - '0');
        }
        return value;
    }

    private static String digits(int value, int width) {
        String decimal = Integer.toString(value);
        return "0".repeat(width - decimal.length()) + decimal;
    }

    private String reply() {
        if (writer == 'X') return status + writer + originalRows;
        return status + writer + account + plan + gate + digits(today, 4)
                + digits(merchantRevision, 5) + digits(free, 8) + digits(held, 8)
                + digits(pool, 8) + digits(paid, 8) + digits(limit, 8) + phase
                + digits(batchTicket, 5) + digits(batchBase, 5)
                + owner + ref + state + digits(itemRevision, 3) + digits(face, 7)
                + digits(bond, 7) + speed + digits(stamp, 4)
                + digits(itemTicket, 5) + digits(itemBase, 5);
    }

    private boolean isBatch() {
        return op == 'S' || op == 'C';
    }

    private boolean pending() {
        return status.equals("0000");
    }

    private void prepare() {
        // Bad numeric operands always terminate validation before an auxiliary value is read.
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
        portion = calculatePortion(rate);
    }

    private int levelRate() {
        return isBatch() ? 2000 : 250;
    }

    private int bandedRate() {
        if (isBatch()) return held > room ? 1000 : 3000;
        return 2L * basis > room ? 375 : 125;
    }

    private int calculatePortion(int rate) {
        if (isBatch()) return (int) ((long) basis * rate / 10_000);
        char service = op == 'R' ? flag : speed;
        int extra = service == 'E' ? (held > room ? 125 : 75) : 0;
        return (int) (((long) basis * (rate + extra) + 9999) / 10_000);
    }

    private void processOnline() {
        writer = 'X';
        validateInput();
        if (!pending()) return;
        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99999)) {
            status = "TICK";
        } else if (ticket < itemTicket) {
            status = "PAST";
        } else if (ticket == itemTicket) {
            replayItem();
        }
        if (pending()) validateTerms();
        if (!pending()) return;
        if (op == 'I') {
            inquire();
        } else {
            checkWrite();
            if (pending()) writeItem();
        }
    }

    private void processBatch() {
        writer = 'X';
        validateInput();
        if (!pending()) return;
        if (ticket == 0 || (op == 'S' && ticket == 99999)) {
            status = "TICK";
        } else if (ticket < batchTicket) {
            status = "PAST";
        } else if (ticket == batchTicket) {
            replayBatch();
        }
        if (pending()) validateTerms();
        if (pending()) checkWrite();
        if (pending()) writeBatch();
    }

    private void validateInput() {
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
            if (batchTicket == 99999) status = "MIMG";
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
        } else if (ref.equals("0000")) {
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
            if (itemRevision % 2 != 1 || itemTicket == 99999) status = "IIMG";
        } else if (itemRevision % 2 != 0) {
            status = "IIMG";
        }
    }

    private void validateKeys() {
        if (!merchantId.equals(account) || !owner.equals(account) || !key.equals(ref)) {
            status = "KEYS";
        } else if (isBatch()) {
            if (!key.equals("0000")) status = "SLOT";
        } else if (key.equals("0000")) {
            status = "SLOT";
        } else if (state != 'U') {
            validateHistoryLink();
        }
    }

    private void validateHistoryLink() {
        if (itemBase >= merchantRevision || stamp > today) {
            status = "LINK";
        } else if (batchTicket > 0 && itemBase == batchBase) {
            status = "LINK";
        } else if (batchTicket == 0 || itemBase > batchBase) {
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (pending()) validateBalanceLink();
    }

    private void validateBalanceLink() {
        if (state == 'H') {
            total = face + bond;
            if (total > held) status = "LINK";
        } else if (state == 'P') {
            if (stamp == today && face > paid) status = "LINK";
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
        char prior;
        int priorDay;
        if (phase == '1') {
            prior = 'S';
            priorDay = today;
        } else {
            prior = 'C';
            priorDay = today - 1;
        }
        if (op == prior && day == priorDay && expectedMerchant == batchBase
                && expectedItem == 0 && amount == 0 && flag == '0') {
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
        if (pending()) checkVersions();
    }

    private void checkVersions() {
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
                status = gate == 'F' || basis > room || next > 99_999_999 ? "TIED" : "HELD";
            }
        }
    }

    private void checkWrite() {
        if (merchantRevision == 99999) {
            status = "MEND";
        } else if (merchantRevision == 99998 && (op == 'R' || op == 'S')) {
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
        } else if (op == 'C' && today == 9999) {
            status = "LAST";
        } else if (op == 'S') {
            next = free + portion;
            if (next > 99_999_999 || portion > pool) status = "OVER";
        }
    }

    private void checkItemWrite() {
        if (itemRevision == 999 || (op == 'R' && itemRevision == 998)) {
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
            if (next > 99_999_999 || basis > 9_999_999 || portion > 9_999_999) status = "OVER";
        }
    }

    private void checkSettlement() {
        if (op == 'P') {
            next = pool + bond;
            if (next > 99_999_999) {
                status = "OVER";
            } else {
                next = paid + basis;
                if (next > 99_999_999) status = "OVER";
            }
        } else {
            next = free + total;
            if (next > 99_999_999) status = "OVER";
        }
    }

    private void writeItem() {
        itemBase = merchantRevision;
        itemTicket = ticket;
        stamp = today;
        itemRevision++;
        merchantRevision++;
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
        batchBase = merchantRevision;
        batchTicket = ticket;
        merchantRevision++;
        if (op == 'S') sweep();
        else closeDay();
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
