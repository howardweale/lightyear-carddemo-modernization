public final class Candidate {
    private Candidate() {}

    public static String decide(String input) {
        return new Payout(input).run();
    }

    public static String apply(String command, Port port) {
        String images = port.lock();
        String reply = decide(command.concat(images));
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    // One-based inclusive positions within the command, merchant or item.
    private enum Field {
        DAY(9, 12), TICKET(13, 17), MWANT(18, 22), IWANT(23, 25), AMOUNT(26, 32),
        TODAY(6, 9), MREV(10, 14), FREE(15, 22), HELD(23, 30), POOL(31, 38),
        PAID(39, 46), LIMIT(47, 54), BSEQ(56, 60), BBASE(61, 65),
        IREV(9, 11), FACE(12, 18), BOND(19, 25), STAMP(27, 30), ISEQ(31, 35), IBASE(36, 40);

        private final int start;
        private final int end;

        Field(int first, int last) {
            start = first - 1;
            end = last;
        }

        // Keep corrupt bytes in the row. A negative value fails the numeric test.
        int read(char[] row) {
            int value = 0;
            for (int i = start; i < end; i++) {
                if (row[i] < '0' || row[i] > '9') return -1;
                value = value * 10 + (row[i] - '0');
            }
            return value;
        }

        void write(char[] row, long value) {
            for (int i = end - 1; i >= start; i--) {
                row[i] = (char) ('0' + value % 10);
                value /= 10;
            }
        }
    }

    private static final class Payout {
        private static final int BALANCE_MAX = 99_999_999;
        private static final int ITEM_MAX = 9_999_999;

        private final char op, flag, fault;
        private final String merchantId, key;
        private final int day, ticket, wantedMerchant, wantedItem, amount;
        private final boolean batch;

        private final char[] merchant;
        private final String account;
        private final char plan, gate, phase;
        private final int today, merchantRevision, free, held, pool, paid, limit;
        private final int batchSequence, batchBase;

        private final char[] item;
        private final String owner, reference;
        private final char state, speed;
        private final int itemRevision, face, bond, stamp, itemSequence, itemBase;

        private long room, basis, portion;
        private long total, next;

        Payout(String input) {
            char[] command = input.substring(0, 34).toCharArray();
            op = command[0];
            merchantId = new String(command, 1, 3);
            key = new String(command, 4, 4);
            day = Field.DAY.read(command);
            ticket = Field.TICKET.read(command);
            wantedMerchant = Field.MWANT.read(command);
            wantedItem = Field.IWANT.read(command);
            amount = Field.AMOUNT.read(command);
            flag = command[32];
            fault = command[33];
            batch = op == 'S' || op == 'C';

            merchant = input.substring(34, 99).toCharArray();
            account = new String(merchant, 0, 3);
            plan = merchant[3];
            gate = merchant[4];
            today = Field.TODAY.read(merchant);
            merchantRevision = Field.MREV.read(merchant);
            free = Field.FREE.read(merchant);
            held = Field.HELD.read(merchant);
            pool = Field.POOL.read(merchant);
            paid = Field.PAID.read(merchant);
            limit = Field.LIMIT.read(merchant);
            phase = merchant[54];
            batchSequence = Field.BSEQ.read(merchant);
            batchBase = Field.BBASE.read(merchant);

            item = input.substring(99).toCharArray();
            owner = new String(item, 0, 3);
            reference = new String(item, 3, 4);
            state = item[7];
            itemRevision = Field.IREV.read(item);
            face = Field.FACE.read(item);
            bond = Field.BOND.read(item);
            speed = item[25];
            stamp = Field.STAMP.read(item);
            itemSequence = Field.ISEQ.read(item);
            itemBase = Field.IBASE.read(item);
        }

        // A null status lets the next decision run. Only the writers edit the rows.
        String run() {
            prepare();
            String status = validate();
            if (status == null) status = batch ? batchTicket() : onlineTicket();
            if (status == null) status = checkTerms();
            if (status != null) return reply(status, 'X');
            if (op == 'I') return reply(inquire(), 'X');

            status = authorizeWrite();
            if (status != null) return reply(status, 'X');
            return batch ? writeBatch() : writeOnline();
        }

        private String reply(String status, char writer) {
            return status + writer + new String(merchant) + new String(item);
        }

        private void prepare() {
            // Invalid numeric operands are rejected before any prepared value is used.
            if (limit < 0 || paid < 0 || amount < 0 || face < 0 || pool < 0 || held < 0) return;
            room = Math.max(0L, (long) limit - paid);
            basis = switch (op) {
                case 'R' -> amount;
                case 'P', 'V', 'I' -> face;
                case 'S', 'C' -> pool;
                default -> 0;
            };

            // The payout table maps A to level and B to banded. Its fallback is level.
            long rate;
            if (plan == 'B') {
                if (batch) rate = held > room ? 1000 : 3000;
                else rate = 2 * basis > room ? 375 : 125;
            } else {
                rate = batch ? 2000 : 250;
            }

            if (batch) {
                portion = basis * rate / 10_000;
            } else {
                char service = op == 'R' ? flag : speed;
                long extra = service == 'E' ? (held > room ? 125 : 75) : 0;
                portion = (basis * (rate + extra) + 9_999) / 10_000;
            }
        }

        private String validate() {
            if (day < 0 || ticket < 0 || wantedMerchant < 0 || wantedItem < 0 || amount < 0) {
                return "FORM";
            }
            if (merchantId.equals("000") || "012".indexOf(fault) < 0) return "FORM";
            if ("RPVISC".indexOf(op) < 0) return "OPER";

            String status = checkMerchant();
            if (status == null) status = checkItem();
            if (status == null) status = checkKeys();
            return status;
        }

        private String checkMerchant() {
            if (today < 0 || merchantRevision < 0 || free < 0 || held < 0 || pool < 0
                    || paid < 0 || limit < 0 || batchSequence < 0 || batchBase < 0) return "MIMG";
            if (account.equals("000") || today == 0) return "MIMG";
            if ("ABC".indexOf(plan) < 0) return "MIMG";
            if ("ODF".indexOf(gate) < 0) return "MIMG";
            if (phase != '0' && phase != '1') return "MIMG";
            if (paid > limit) return "MIMG";
            if (merchantRevision == 0 && (held != 0 || paid != 0)) return "MIMG";
            return checkBatchHistory();
        }

        private String checkBatchHistory() {
            if (batchSequence == 0) {
                return phase != '0' || batchBase != 0 ? "MIMG" : null;
            }
            if (batchBase >= merchantRevision) return "MIMG";
            if (phase == '1') return batchSequence == 99_999 ? "MIMG" : null;
            if (today < 2 || batchSequence < 2 || batchBase < 1) return "MIMG";
            if (merchantRevision == batchBase + 1 && paid != 0) return "MIMG";
            return null;
        }

        private String checkItem() {
            if (itemRevision < 0 || face < 0 || bond < 0 || stamp < 0
                    || itemSequence < 0 || itemBase < 0) return "IIMG";
            if (owner.equals("000")) return "IIMG";
            if (state == 'U') {
                if (itemRevision != 0 || face != 0 || bond != 0 || speed != '0'
                        || stamp != 0 || itemSequence != 0 || itemBase != 0) return "IIMG";
                return null;
            }
            if (reference.equals("0000")) return "IIMG";
            if ("HPV".indexOf(state) < 0) return "IIMG";
            return checkUsedItem();
        }

        private String checkUsedItem() {
            if (itemRevision == 0 || face == 0 || bond == 0 || stamp == 0) return "IIMG";
            if (bond > face || itemSequence < itemRevision || itemBase < itemRevision - 1) return "IIMG";
            if (speed != 'N' && speed != 'E') return "IIMG";
            if (speed == 'E' && (face > 5_000_000 || face % 5 != 0)) return "IIMG";
            if (state == 'H') {
                if (itemRevision % 2 != 1 || itemSequence == 99_999) return "IIMG";
            } else if (itemRevision % 2 != 0) {
                return "IIMG";
            }
            return null;
        }

        private String checkKeys() {
            if (!merchantId.equals(account) || !owner.equals(account) || !key.equals(reference)) {
                return "KEYS";
            }
            if (batch) return key.equals("0000") ? null : "SLOT";
            if (key.equals("0000")) return "SLOT";
            return state == 'U' ? null : checkLink();
        }

        private String checkLink() {
            if (itemBase >= merchantRevision || stamp > today) return "LINK";
            if (batchSequence > 0 && itemBase == batchBase) return "LINK";
            if (batchSequence == 0 || itemBase > batchBase) {
                if (stamp != today) return "LINK";
            } else if (phase == '0' && stamp >= today) {
                return "LINK";
            }

            if (state == 'H') {
                total = (long) face + bond;
                if (total > held) return "LINK";
            } else if (state == 'P' && stamp == today && face > paid) {
                return "LINK";
            }
            return null;
        }

        private String onlineTicket() {
            if (op == 'I') return ticket == 0 ? null : "TICK";
            if (ticket == 0 || (op == 'R' && ticket == 99_999)) return "TICK";
            if (ticket < itemSequence) return "PAST";
            return ticket == itemSequence ? itemReplay() : null;
        }

        private String itemReplay() {
            if (day != stamp || wantedMerchant != itemBase || wantedItem != itemRevision - 1) {
                return "CLSH";
            }
            if (state == 'H' && op == 'R' && amount == face && flag == speed) return "ECHO";
            if (state == 'P' && op == 'P' && amount == face && flag == '0') return "ECHO";
            if (state == 'V' && op == 'V' && amount == 0 && flag == '0') return "ECHO";
            return "CLSH";
        }

        private String batchTicket() {
            if (ticket == 0 || (op == 'S' && ticket == 99_999)) return "TICK";
            if (ticket < batchSequence) return "PAST";
            return ticket == batchSequence ? batchReplay() : null;
        }

        private String batchReplay() {
            char prior = phase == '1' ? 'S' : 'C';
            int priorDay = phase == '1' ? today : today - 1;
            if (op == prior && day == priorDay && wantedMerchant == batchBase
                    && wantedItem == 0 && amount == 0 && flag == '0') return "ECHO";
            return "CLSH";
        }

        private String checkTerms() {
            if (op == 'R') {
                if (flag != 'N' && flag != 'E') return "FLAG";
            } else if (flag != '0') {
                return "FLAG";
            }
            if (op == 'R' || op == 'P') {
                if (amount == 0 || (flag == 'E' && (amount > 5_000_000 || amount % 5 != 0))) {
                    return "AMNT";
                }
            } else if (amount != 0) {
                return "AMNT";
            }

            if (day != today) return "DATE";
            if (fault == '1') return "BUSY";
            if (wantedMerchant != merchantRevision) return "MVER";
            if (wantedItem != itemRevision) return "IVER";
            return null;
        }

        private String inquire() {
            if (state == 'U') return "IDLE";
            if (state == 'P') return "SENT";
            if (state == 'V') return "VOID";
            next = (long) pool + bond;
            if (gate == 'F' || basis > room || next > BALANCE_MAX) return "TIED";
            return "HELD";
        }

        private String authorizeWrite() {
            if (merchantRevision == 99_999) return "MEND";
            if (merchantRevision == 99_998 && (op == 'R' || op == 'S')) return "MEND";
            String status = batch ? checkBatchWrite() : checkOnlineWrite();
            if (status == null && fault == '2') return "FAIL";
            return status;
        }

        private String checkBatchWrite() {
            if (op == 'S' && phase == '1') return "DONE";
            if (op == 'C' && phase == '0') return "NEED";
            if (op == 'C' && today == 9_999) return "LAST";
            if (op == 'S') {
                next = free + portion;
                if (next > BALANCE_MAX || portion > pool) return "OVER";
            }
            return null;
        }

        private String checkOnlineWrite() {
            if (itemRevision == 999 || (op == 'R' && itemRevision == 998)) return "IEND";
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
            if (next > BALANCE_MAX || basis > ITEM_MAX || portion > ITEM_MAX) return "OVER";
            return null;
        }

        // The link check established total from the stored face and bond.
        private String checkSettlement() {
            if (op == 'P') {
                next = (long) pool + bond;
                if (next > BALANCE_MAX) return "OVER";
                next = paid + basis;
                if (next > BALANCE_MAX) return "OVER";
            } else {
                next = free + total;
                if (next > BALANCE_MAX) return "OVER";
            }
            return null;
        }

        private String writeOnline() {
            Field.IBASE.write(item, merchantRevision);
            Field.ISEQ.write(item, ticket);
            Field.STAMP.write(item, today);
            Field.IREV.write(item, itemRevision + 1);
            Field.MREV.write(merchant, merchantRevision + 1);

            if (op == 'R') {
                Field.FREE.write(merchant, free - total);
                Field.HELD.write(merchant, next);
                item[7] = 'H';
                Field.FACE.write(item, basis);
                Field.BOND.write(item, portion);
                item[25] = flag;
                return reply("BOOK", 'R');
            }
            if (op == 'P') {
                Field.HELD.write(merchant, held - total);
                Field.POOL.write(merchant, (long) pool + bond);
                Field.PAID.write(merchant, next);
                item[7] = 'P';
                return reply("PAID", 'P');
            }
            Field.HELD.write(merchant, held - total);
            Field.FREE.write(merchant, next);
            item[7] = 'V';
            return reply("BACK", 'V');
        }

        private String writeBatch() {
            Field.BBASE.write(merchant, merchantRevision);
            Field.BSEQ.write(merchant, ticket);
            Field.MREV.write(merchant, merchantRevision + 1);

            if (op == 'S') {
                Field.POOL.write(merchant, pool - portion);
                Field.FREE.write(merchant, next);
                merchant[54] = '1';
                return reply("SWPT", 'B');
            }
            Field.TODAY.write(merchant, today + 1);
            Field.PAID.write(merchant, 0);
            merchant[54] = '0';
            return reply("NEXT", 'B');
        }
    }
}
