public final class Candidate {
    public static String apply(String command, Port port) {
        String locked = port.lock();
        String reply = decide(command + locked);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    public static String decide(String input) {
        return new Candidate(input).payout();
    }

    // Positions are one-based within each group. Only authorized writes touch the bytes.
    private static final class Image {
        private final StringBuilder bytes;

        Image(String original) {
            bytes = new StringBuilder(original);
        }

        char at(int position) {
            return bytes.charAt(position - 1);
        }

        String text(int first, int width) {
            return bytes.substring(first - 1, first - 1 + width);
        }

        // A negative value marks a failed numeric class check, preserving the raw field.
        int number(int first, int width) {
            int value = 0;
            for (int position = first; position < first + width; position++) {
                char digit = at(position);
                if (digit < '0' || digit > '9') return -1;
                value = value * 10 + (digit - '0');
            }
            return value;
        }

        void put(int position, char value) {
            bytes.setCharAt(position - 1, value);
        }

        void put(int first, int width, int value) {
            for (int position = first + width - 1; position >= first; position--) {
                put(position, (char) ('0' + value % 10));
                value /= 10;
            }
        }

        @Override
        public String toString() {
            return bytes.toString();
        }
    }

    private final char op, flag, fault;
    private final boolean batch;
    private final String mid, key;
    private final int day, ticket, mwant, iwant, amount;

    private final Image merchant;
    private final String account;
    private final char plan, gate, phase;
    private final int today, mrev, free, held, pool, paid, limit, bseq, bbase;

    private final Image item;
    private final String owner, ref;
    private final char state, speed;
    private final int irev, face, bond, stamp, iseq, ibase;

    private Candidate(String input) {
        Image command = new Image(input.substring(0, 34));
        op = command.at(1);
        batch = op == 'S' || op == 'C';
        mid = command.text(2, 3);
        key = command.text(5, 4);
        day = command.number(9, 4);
        ticket = command.number(13, 5);
        mwant = command.number(18, 5);
        iwant = command.number(23, 3);
        amount = command.number(26, 7);
        flag = command.at(33);
        fault = command.at(34);

        merchant = new Image(input.substring(34, 99));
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

        item = new Image(input.substring(99));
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
    }

    // One decision owns its images and all intermediate values.
    private int room, basis, rate, portion;
    private int total, next;
    private String status = "0000";
    private char writer = 'X';

    private boolean pending() {
        return status.equals("0000");
    }

    private String payout() {
        prepare();
        if (batch) {
            processBatch();
        } else {
            processOnline();
        }
        return status + writer + merchant + item;
    }

    private enum Tariff { LEVEL, BANDED }

    private void prepare() {
        // Malformed operands always fail validation before any prepared value is used.
        if (limit < 0 || paid < 0 || amount < 0 || face < 0 || pool < 0 || held < 0) return;

        room = Math.max(0, limit - paid);
        basis = switch (op) {
            case 'R' -> amount;
            case 'P', 'V', 'I' -> face;
            case 'S', 'C' -> pool;
            default -> 0;
        };

        Tariff tariff = switch (plan) {
            case 'A' -> Tariff.LEVEL;
            case 'B' -> Tariff.BANDED;
            default -> Tariff.LEVEL;
        };
        if (tariff == Tariff.LEVEL) {
            rate = batch ? 2000 : 250;
        } else if (batch) {
            rate = held > room ? 1000 : 3000;
        } else {
            rate = 2L * basis > room ? 375 : 125;
        }

        if (batch) {
            portion = (int) ((long) basis * rate / 10000);
        } else {
            char urgency = op == 'R' ? flag : speed;
            int extra = urgency == 'E' ? (held > room ? 125 : 75) : 0;
            portion = (int) (((long) basis * (rate + extra) + 9999) / 10000);
        }
    }

    private void processOnline() {
        validateInput();
        if (!pending()) return;
        if (op == 'I') {
            if (ticket != 0) status = "TICK";
        } else if (ticket == 0 || (op == 'R' && ticket == 99999)) {
            status = "TICK";
        } else if (ticket < iseq) {
            status = "PAST";
        } else if (ticket == iseq) {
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
        validateInput();
        if (!pending()) return;
        if (ticket == 0 || (op == 'S' && ticket == 99999)) {
            status = "TICK";
        } else if (ticket < bseq) {
            status = "PAST";
        } else if (ticket == bseq) {
            replayBatch();
        }
        if (pending()) validateTerms();
        if (pending()) checkWrite();
        if (pending()) writeBatch();
    }

    private void validateInput() {
        if (day < 0 || ticket < 0 || mwant < 0 || iwant < 0 || amount < 0) {
            status = "FORM";
        } else if (mid.equals("000") || "012".indexOf(fault) < 0) {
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
        if (today < 0 || mrev < 0 || free < 0 || held < 0 || pool < 0
                || paid < 0 || limit < 0 || bseq < 0 || bbase < 0) {
            status = "MIMG";
        } else if (account.equals("000") || today == 0) {
            status = "MIMG";
        } else if ("ABC".indexOf(plan) < 0 || "ODF".indexOf(gate) < 0) {
            status = "MIMG";
        } else if (phase != '0' && phase != '1') {
            status = "MIMG";
        } else if (paid > limit || (mrev == 0 && (held != 0 || paid != 0))) {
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
            if (bseq == 99999) status = "MIMG";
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
                    || stamp != 0 || iseq != 0 || ibase != 0) status = "IIMG";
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
        } else if (speed == 'E' && (face > 5000000 || face % 5 != 0)) {
            status = "IIMG";
        } else if (state == 'H') {
            if (irev % 2 != 1 || iseq == 99999) status = "IIMG";
        } else if (irev % 2 != 0) {
            status = "IIMG";
        }
    }

    private void validateKeys() {
        if (!mid.equals(account) || !owner.equals(account) || !key.equals(ref)) {
            status = "KEYS";
        } else if (batch) {
            if (!key.equals("0000")) status = "SLOT";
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
            if (stamp != today) status = "LINK";
        } else if (phase == '0' && stamp >= today) {
            status = "LINK";
        }
        if (pending()) validateBalances();
    }

    private void validateBalances() {
        if (state == 'H') {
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
        int when = phase == '1' ? today : today - 1;
        if (op == prior && day == when && mwant == bbase && iwant == 0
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
            if (amount == 0 || (flag == 'E' && (amount > 5000000 || amount % 5 != 0))) {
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
        else if (mwant != mrev) status = "MVER";
        else if (iwant != irev) status = "IVER";
    }

    private void inquire() {
        switch (state) {
            case 'U' -> status = "IDLE";
            case 'P' -> status = "SENT";
            case 'V' -> status = "VOID";
            case 'H' -> {
                next = pool + bond;
                status = gate == 'F' || basis > room || next > 99999999 ? "TIED" : "HELD";
            }
        }
    }

    private void checkWrite() {
        if (mrev == 99999) {
            status = "MEND";
        } else if (mrev == 99998 && (op == 'R' || op == 'S')) {
            status = "MEND";
        } else if (batch) {
            checkBatch();
        } else {
            checkItem();
        }
        if (pending() && fault == '2') status = "FAIL";
    }

    private void checkItem() {
        if (irev == 999 || (op == 'R' && irev == 998)) {
            status = "IEND";
        } else {
            checkTransition();
        }
        if (!pending()) return;
        if ((op == 'R' || op == 'P') && basis > room) {
            status = "CAPX";
        } else if (op == 'R') {
            checkRequest();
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

    private void checkRequest() {
        total = basis + portion;
        if (free < total) {
            status = "CASH";
        } else {
            next = held + total;
            if (next > 99999999 || basis > 9999999 || portion > 9999999) status = "OVER";
        }
    }

    private void checkSettlement() {
        if (op == 'P') {
            next = pool + bond;
            if (next > 99999999) {
                status = "OVER";
            } else {
                next = paid + basis;
                if (next > 99999999) status = "OVER";
            }
        } else {
            next = free + total;
            if (next > 99999999) status = "OVER";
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
            if (next > 99999999 || portion > pool) status = "OVER";
        }
    }

    private void writeItem() {
        item.put(36, 5, mrev);
        item.put(31, 5, ticket);
        item.put(27, 4, today);
        item.put(9, 3, irev + 1);
        merchant.put(10, 5, mrev + 1);
        switch (op) {
            case 'R' -> book();
            case 'P' -> release();
            case 'V' -> reverse();
        }
    }

    private void book() {
        merchant.put(15, 8, free - total);
        merchant.put(23, 8, next);
        item.put(8, 'H');
        item.put(12, 7, basis);
        item.put(19, 7, portion);
        item.put(26, flag);
        writer = 'R';
        status = "BOOK";
    }

    private void release() {
        merchant.put(23, 8, held - total);
        merchant.put(31, 8, pool + bond);
        merchant.put(39, 8, next);
        item.put(8, 'P');
        writer = 'P';
        status = "PAID";
    }

    private void reverse() {
        merchant.put(23, 8, held - total);
        merchant.put(15, 8, next);
        item.put(8, 'V');
        writer = 'V';
        status = "BACK";
    }

    private void writeBatch() {
        merchant.put(61, 5, mrev);
        merchant.put(56, 5, ticket);
        merchant.put(10, 5, mrev + 1);
        if (op == 'S') {
            sweep();
        } else {
            closeDay();
        }
    }

    private void sweep() {
        merchant.put(31, 8, pool - portion);
        merchant.put(15, 8, next);
        merchant.put(55, '1');
        writer = 'B';
        status = "SWPT";
    }

    private void closeDay() {
        merchant.put(6, 4, today + 1);
        merchant.put(39, 8, 0);
        merchant.put(55, '0');
        writer = 'B';
        status = "NEXT";
    }
}
