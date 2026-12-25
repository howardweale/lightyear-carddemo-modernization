import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.StringTokenizer;

public final class Candidate {
    private static final int ACCOUNTS = 8;
    private static final int MERCHANTS = 6;
    private static final int SLOTS = 40;

    private record Request(String op, int ac, int mc, int slot, int ref, int amount,
                           int day, int code, char mode, int serial) {
        static Request parse(String line) {
            return new Request(line.substring(0, 2), number(line, 2, 4), number(line, 4, 6),
                    number(line, 6, 8), number(line, 8, 10), number(line, 10, 16),
                    number(line, 16, 19), number(line, 19, 21), line.charAt(21),
                    number(line, 22, 25));
        }

        private static int number(String line, int first, int end) {
            return Integer.parseInt(line, first, end, 10);
        }
    }

    private static final class Result {
        char flag = 'E';
        int count;
        long base, fees, net, audit;

        String commit(String status) {
            flag = 'C';
            return status;
        }

        String unchanged(String status) {
            flag = 'S';
            return status;
        }

        void include(Entry t) {
            count++;
            base += t.amount;
            fees += t.fee;
        }
    }

    // There are at most 40 insertions of at most 400000 cents apiece.
    // Stored balances fit in int. Fee products and output totals use long.
    private static final class Account {
        int tier, lock, free, held;
        int load, out, incoming, spend, ops;

        void nextDay() {
            load = out = incoming = spend = ops = 0;
        }
    }

    private static final class Merchant {
        int category, book, pay, pending, gross, back;
        int sales, returns, items;

        void nextDay() {
            sales = returns = items = 0;
        }
    }

    private static final class Entry {
        String kind = "00";
        String state = "00";
        int seq, day, serial, ac, mc, ref, code, policy, limit, amount, fee;
        int expiry, left, reserve, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean empty() {
            return kind.equals("00");
        }

        boolean active() {
            return state.equals("OP") || state.equals("PT");
        }

        boolean queued() {
            return kind.equals("CA") && state.equals("QU");
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }

        void close(String nextState, Request q, int step) {
            state = nextState;
            endDay = q.day;
            endSerial = q.serial;
            endCode = q.code;
            endStep = step;
        }
    }

    // One traversal writes the checkpoint and sums the same durable numbers.
    private record Image(String text, long summary) {}

    private static final class Encoder {
        final StringBuilder line = new StringBuilder("C1");
        long sum;

        void put(int... values) {
            for (int v : values) {
                line.append(',').append(v);
                sum += v;
            }
        }

        void putEntry(Entry t) {
            line.append(',').append(t.kind).append(t.state);
            if (t.empty()) return;
            sum += t.active() ? 2 : 1;
            put(t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy, t.limit,
                    t.amount, t.fee, t.expiry, t.left, t.reserve, t.back, t.open,
                    t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
        }
    }

    private static final class Decoder {
        final StringTokenizer fields;

        Decoder(String text) {
            fields = new StringTokenizer(text, ",");
            fields.nextToken();
        }

        int next() {
            return Integer.parseInt(fields.nextToken());
        }

        void readEntry(Entry t) {
            String tag = fields.nextToken();
            t.kind = tag.substring(0, 2);
            t.state = tag.substring(2);
            if (t.empty()) return;
            t.seq = next();
            t.day = next();
            t.serial = next();
            t.ac = next();
            t.mc = next();
            t.ref = next();
            t.code = next();
            t.policy = next();
            t.limit = next();
            t.amount = next();
            t.fee = next();
            t.expiry = next();
            t.left = next();
            t.reserve = next();
            t.back = next();
            t.open = next();
            t.endDay = next();
            t.endSerial = next();
            t.endCode = next();
            t.endStep = next();
            t.ordinal = next();
        }
    }

    private static final class State {
        int policy, limit, day, step, pending, posted, stop, ordinal;
        int fMark, aMark, bMark, dMark;
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Entry[] entries = new Entry[SLOTS + 1];

        State() {
            // Index zero supplies empty values for absent output keys.
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) entries[i] = new Entry();
        }

        State(String text) {
            this();
            Decoder input = new Decoder(text);
            policy = input.next();
            limit = input.next();
            day = input.next();
            step = input.next();
            pending = input.next();
            posted = input.next();
            stop = input.next();
            ordinal = input.next();
            fMark = input.next();
            aMark = input.next();
            bMark = input.next();
            dMark = input.next();
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = accounts[i];
                a.tier = input.next();
                a.lock = input.next();
                a.free = input.next();
                a.held = input.next();
                a.load = input.next();
                a.out = input.next();
                a.incoming = input.next();
                a.spend = input.next();
                a.ops = input.next();
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = merchants[i];
                m.category = input.next();
                m.book = input.next();
                m.pay = input.next();
                m.pending = input.next();
                m.gross = input.next();
                m.back = input.next();
                m.sales = input.next();
                m.returns = input.next();
                m.items = input.next();
            }
            for (int i = 1; i <= SLOTS; i++) input.readEntry(entries[i]);
        }

        Image save() {
            Encoder output = new Encoder();
            output.put(policy, limit, day, step, pending, posted, stop, ordinal,
                    fMark, aMark, bMark, dMark);
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = accounts[i];
                output.put(a.tier, a.lock, a.free, a.held, a.load, a.out, a.incoming, a.spend, a.ops);
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = merchants[i];
                output.put(m.category, m.book, m.pay, m.pending, m.gross, m.back, m.sales,
                        m.returns, m.items);
            }
            for (int i = 1; i <= SLOTS; i++) output.putEntry(entries[i]);
            return new Image(output.line.toString(), output.sum % 1_000_000_000L);
        }

        Entry insert(Request q, String initial, int fee) {
            Entry t = new Entry();
            t.kind = q.op;
            t.state = initial;
            t.seq = step + 1;
            t.day = q.day;
            t.serial = q.serial;
            t.ac = q.ac;
            t.mc = q.mc;
            t.ref = q.ref;
            t.code = q.code;
            t.policy = policy;
            t.limit = limit;
            t.amount = q.amount;
            t.fee = fee;
            entries[q.slot] = t;
            return t;
        }
    }

    private State s = new State();
    private Image saved = s.save();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s = new State(line.substring(1));
            desk.saved = desk.s.save();
            line = input.readLine();
        }
        while (line != null && !line.equals(".")) {
            boolean checkpoint = line.equals("!");
            output.write(checkpoint ? desk.saved.text : desk.respond(Request.parse(line)));
            output.write('\n');
            output.flush();
            if (checkpoint) break;
            line = input.readLine();
        }
    }

    private String respond(Request request) {
        q = request;
        r = new Result();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            r.flag = 'U';
            status = "KUND";
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            saved = s.save();
        } else {
            s = new State(saved.text);
            if (r.flag == 'E') {
                r.count = 0;
                r.base = r.fees = r.net = 0;
            }
        }
        return format(status);
    }

    private String dispatch() {
        if (s.policy == 0 && !q.op.equals("CF")) return "KREQ";
        if (q.op.equals("DY")) {
            if (q.day <= s.day) return "KDAY";
        } else if (s.policy != 0 && q.day != s.day) {
            return "KDAY";
        }
        if (q.mode == 'R') {
            if (!q.op.equals("BP")) return "KMOD";
            if (s.stop == 0) return "KNOR";
        } else if (s.stop != 0) {
            switch (q.op) {
                case "QA", "QM", "QT", "RC", "ST" -> {}
                default -> { return "KBSY"; }
            }
        }
        return switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> query();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> "KUNK";
        };
    }

    private static boolean accountKey(int key) {
        return key >= 1 && key <= ACCOUNTS;
    }

    private static boolean merchantKey(int key) {
        return key >= 1 && key <= MERCHANTS;
    }

    private static boolean slotKey(int key) {
        return key >= 1 && key <= SLOTS;
    }

    private static long stamp(int step, int day, int serial) {
        return step * 1_000_000L + day * 1000L + serial;
    }

    private String seed() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        if (q.op.equals("CF")) {
            if (q.ac != 0 || q.mc != 0) return "KARG";
            if (q.amount < 20000 || q.amount > 300000) return "KAMT";
            if (s.policy == q.code && s.limit == q.amount) return r.unchanged("KCFG");
            s.policy = q.code;
            s.limit = q.amount;
            s.day = q.day;
            status = "KCFG";
        } else if (q.op.equals("OA")) {
            if (!accountKey(q.ac) || q.mc != 0) return "KARG";
            if (q.amount < 10000 || q.amount > 300000) return "KAMT";
            Account a = s.accounts[q.ac];
            if (a.tier != 0) return "KDUP";
            a.tier = q.code;
            a.free = q.amount;
            r.net = q.amount;
            status = "KACT";
        } else {
            if (!merchantKey(q.mc) || q.ac != 0) return "KARG";
            if (q.amount != 0) return "KAMT";
            Merchant m = s.merchants[q.mc];
            if (m.category != 0) return "KDUP";
            m.category = q.code;
            status = "KMER";
        }
        r.count = 1;
        r.base = q.amount;
        r.audit = stamp(s.step + 1, q.day, q.serial);
        return r.commit(status);
    }

    private String query() {
        if (q.ref != 0 || q.amount != 0 || q.code != 0) return "KARG";
        if (q.op.equals("QA")) {
            if (!accountKey(q.ac) || q.mc != 0 || q.slot != 0) return "KARG";
            Account a = s.accounts[q.ac];
            if (a.tier == 0) return "KMIS";
            r.count = a.ops;
            r.base = a.load + a.incoming;
            for (Entry t : s.entries) {
                if (t.ac == q.ac && t.day == s.day && t.funding()) r.fees += t.fee;
            }
            r.net = r.base - a.out - r.fees;
            r.audit = s.fMark;
        } else if (q.op.equals("QM")) {
            if (!merchantKey(q.mc) || q.ac != 0 || q.slot != 0) return "KARG";
            Merchant m = s.merchants[q.mc];
            if (m.category == 0) return "KMIS";
            r.count = m.items;
            r.base = m.sales;
            for (Entry t : s.entries) {
                if (t.mc == q.mc && t.endDay == s.day && t.kind.equals("CA")
                        && t.state.equals("PO")) r.fees += t.fee;
            }
            r.net = r.base - m.returns;
            r.audit = s.bMark;
        } else {
            if (!slotKey(q.slot) || q.ac != 0 || q.mc != 0) return "KARG";
            Entry t = s.entries[q.slot];
            if (t.empty()) return "KMIS";
            r.include(t);
            r.audit = stamp(t.seq, t.day, t.serial);
        }
        return r.unchanged("KGET");
    }

    private static String digits(long value, int width) {
        String text = Long.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private static String signed(long value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    private String format(String status) {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Entry t = s.entries[slotKey(slot) ? slot : 0];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[accountKey(ac) ? ac : 0];
        Merchant m = s.merchants[merchantKey(mc) ? mc : 0];
        return String.join("|", status, q.op, digits(q.serial, 3), Character.toString(r.flag),
                digits(s.policy, 2), digits(s.day, 3), digits(s.limit, 6),
                digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2),
                digits(a.free, 10), digits(a.held, 10), digits(a.spend, 10),
                digits(mc, 2), digits(m.category, 2), digits(m.book, 10),
                digits(m.pay, 10), digits(m.pending, 10),
                digits(slot, 2), t.kind, t.state, digits(t.ref, 2),
                digits(t.amount, 6), digits(t.fee, 6), digits(t.left, 6), digits(t.reserve, 6),
                digits(t.back, 6), digits(t.open, 6), digits(t.expiry, 3),
                digits(t.endDay, 3), digits(t.ordinal, 2),
                digits(s.stop, 2), digits(s.pending, 2), digits(s.posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(s.step, 3), digits(saved.summary, 9));
    }

    // Funding. Each table has an unused zero index for the missing tier or policy.
    private static final int[] MAX_OPS = {0, 5, 8, 12, 18};
    private static final int[] LOAD_PERCENT = {0, 100, 125, 150, 200};
    private static final int[] OUT_PERCENT = {0, 75, 100, 125, 150};
    private static final int[] RECEIPT_PERCENT = {0, 75, 100, 125, 175};
    private static final int[] COMBINED_PERCENT = {0, 125, 160, 200, 250};
    private static final int[] PAIR_PERCENT = {0, 60, 80, 100, 125};
    private static final int[] RETURN_PERCENT = {0, 30, 25, 50, 15};
    private static final int[] LOAD_RATE = {0, 40, 25, 55, 65};
    private static final int[] CASH_RATE = {0, 85, 70, 55, 40};
    private static final int[] CASH_BAND = {0, 10000, 20000, 35000, 50000};
    private static final int[] CASH_SERVICE = {0, 30, 50, 15, 70};
    private static final int[] SEND_RATE = {0, 35, 45, 25, 55};

    private String funding() {
        if (q.mc != 0 || q.ref != 0) return "FARG";
        if (!accountKey(q.ac)) return "FACC";
        boolean load = q.op.equals("LD");
        boolean transfer = q.op.equals("TR");
        boolean restrict = q.op.equals("LK");
        if (restrict) {
            if (q.slot != 0 || q.amount != 0) return "FARG";
            if (q.code > 2) return "FOPT";
        } else {
            if (transfer) {
                if (!accountKey(q.code)) return "FREC";
                if (q.code == q.ac) return "FSLF";
            } else if (q.code > 1) {
                return "FOPT";
            }
            if (q.amount == 0 || q.amount > 400000) return "FAMT";
            if (!slotKey(q.slot)) return "FKEY";
            if (!s.entries[q.slot].empty()) return "FDUP";
        }

        Account a = s.accounts[q.ac];
        if (a.tier == 0) return "FACC";
        if (restrict) {
            r.audit = a.ops;
            if (a.lock == q.code) return r.unchanged("FSAM");
            a.lock = q.code;
            r.count = 1;
            return r.commit("FLCK");
        }
        Account receiver = transfer ? s.accounts[q.code] : a;
        if (transfer && receiver.tier == 0) return "FREC";
        if (a.lock >= 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && receiver.lock >= 2) return "FFRZ";

        int withdrawals = fundingLedger(q.ac);
        if (withdrawals < 0) return "FLED";
        int maxOps = MAX_OPS[a.tier] + (s.policy == 3 ? 2 : s.policy == 4 ? -1 : 0);
        if (a.ops >= maxOps) return "FOPS";
        int adjustment = s.policy == 4 ? -15 : 0;
        if (load) {
            int pct = LOAD_PERCENT[a.tier] + adjustment + (s.policy == 2 ? 20 : 0);
            if (a.load + q.amount > capacity(pct)) return "FLIM";
        } else {
            int pct = OUT_PERCENT[a.tier] + adjustment + (s.policy == 3 ? 25 : 0);
            if (a.out + q.amount > capacity(pct)) return "FOUT";
        }
        if (transfer && fundingLedger(q.code) < 0) return "FLED";
        if (load || transfer) {
            int shift = adjustment + (s.policy == 3 ? 25 : 0);
            int receipts = RECEIPT_PERCENT[receiver.tier] + shift;
            int total = COMBINED_PERCENT[receiver.tier] + shift + (s.policy == 2 ? 20 : 0);
            if (transfer && receiver.incoming + q.amount > capacity(receipts)) return "FRCV";
            if (receiver.load + receiver.incoming + q.amount > capacity(total)) return "FINC";
        }

        if (transfer) {
            String error = transferFee(a, receiver);
            if (error != null) return error;
        } else {
            r.fees = load ? loadFee(a) : withdrawalFee(a, withdrawals);
        }
        if (r.fees < 0) return "FFEE";
        r.net = (load ? q.amount : -q.amount) - r.fees;
        if (load && r.net <= 0) return "FNET";
        if (a.free + r.net < 0) return "FBAL";
        if (a.free + r.net > 9_999_999_999L
                || (transfer && (long) receiver.free + q.amount > 9_999_999_999L)) return "FRNG";

        long before = (long) a.free + receiver.free;
        Entry booked = s.insert(q, "OK", (int) r.fees);
        a.free += (int) r.net;
        a.ops++;
        r.count = 1;
        r.base = q.amount;
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
            return r.commit("FLOD");
        }
        a.out += q.amount;
        if (transfer) {
            receiver.free += q.amount;
            receiver.incoming += q.amount;
            // The principal stays within the pair. Only the fee leaves it.
            if ((long) a.free + receiver.free + booked.fee != before
                    || booked.ac != q.ac || booked.code != q.code
                    || booked.amount != q.amount || booked.seq != s.step + 1) return "FCHK";
        }
        r.audit = a.out;
        return r.commit(transfer ? "FXFR" : "FWDR");
    }

    private long capacity(int percent) {
        return (long) s.limit * percent / 100;
    }

    // Only withdrawals count toward today's first-withdrawal service waiver.
    private int fundingLedger(int ac) {
        int load = 0, out = 0, incoming = 0, ops = 0, withdrawals = 0;
        for (Entry t : s.entries) {
            if (t.day != s.day || !t.funding()) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq < 1 || t.seq > s.step) return -1;
            if (t.ac == ac) {
                ops++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            } else {
                incoming += t.amount;
            }
        }
        Account a = s.accounts[ac];
        if (load != a.load || out != a.out || incoming != a.incoming || ops != a.ops) return -1;
        return withdrawals;
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    // Rates produce ten-thousandths of a cent. Standard service rounds ties to even.
    private static int fundingFee(long raw, int min, int max, boolean express) {
        if (raw < 0 || min < 0 || max < min || max > 999999) return -1;
        long cents;
        if (express) {
            cents = (raw + 49999) / 50000 * 5;
        } else {
            cents = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && cents % 2 == 1)) cents++;
        }
        return (int) Math.min(max, Math.max(min, cents));
    }

    private int loadFee(Account a) {
        int rate = LOAD_RATE[s.policy] - 5 * (a.tier - 1);
        int cycle = (s.day - 1) % 30 + 1;
        int waived = 0;
        if (cycle == 1 || cycle == 15) waived = Math.min(q.amount, Math.max(0, 5000 - a.load));
        int billable = q.amount - waived;
        int lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = (long) lower * rate + (long) (billable - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200000L + q.amount * 10L, 25, 1700, true);
        return fundingFee(raw, billable > 0 ? 2 : 0, 950, false);
    }

    private int withdrawalFee(Account a, int withdrawals) {
        int service = CASH_SERVICE[s.policy];
        int rate = CASH_RATE[a.tier];
        int excess = Math.max(0, q.amount - CASH_BAND[a.tier]);
        boolean express = q.code == 1;
        if (weekend()) service += 20;
        else if (withdrawals == 0 && !express) service = 0;
        if (express) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + (long) q.amount * rate + excess * 30L;
        return fundingFee(raw, express ? 75 : 10, express ? 2500 : 1800, express);
    }

    private String transferFee(Account from, Account to) {
        int sent = 0, received = 0;
        Entry latest = null;
        for (Entry t : s.entries) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (latest == null || t.seq > latest.seq) latest = t;
        }
        int percent = PAIR_PERCENT[Math.min(from.tier, to.tier)];
        if (s.policy == 3) percent += 15;
        if (s.policy == 4) percent -= 10;
        if (sent + q.amount > capacity(percent)) return "FPRL";

        int discounted = 0;
        if (received > sent) {
            int matched = Math.min(received - sent, q.amount);
            if (sent + matched > capacity(RETURN_PERCENT[s.policy])) return "FREV";
            if (latest != null && latest.ac == q.code) discounted = Math.min(matched, latest.amount);
        }
        int rate = SEND_RATE[s.policy] - 2 * (from.tier + to.tier) + (weekend() ? 8 : 0);
        int ordinary = q.amount - discounted;
        long raw = (long) ordinary * rate + Math.max(0, ordinary - 30000) * 10L
                + discounted * 5L + (sent > 0 ? 80000 : 0);
        r.fees = fundingFee(raw, 1, 900, false);
        return null;
    }

    private static final int[] HOLD_COUNT = {0, 3, 5, 7, 10};
    private static final int[] PURCHASE_PERCENT = {0, 100, 150, 200, 300};
    private static final int[] TERM = {0, 2, 3, 5, 7};
    private static final int[] EXTRA_DAYS = {0, 3, 2, 5, 7};
    private static final int[][] PURCHASE_RATE = {
        {},
        {0, 65, 85, 120, 140},
        {0, 75, 120, 150, 175},
        {0, 40, 60, 95, 130},
        {0, 90, 100, 135, 125}
    };
    private static final int[] PURCHASE_MIN = {0, 5, 2, 10, 1};
    private static final int[] PURCHASE_MAX = {0, 1800, 2400, 1200, 3000};
    private static final int[] EXTENSION_FEE = {0, 25, 15, 40, 30};

    private String purchase() {
        boolean hold = q.op.equals("AU");
        boolean isCapture = q.op.equals("CA");
        if (hold || isCapture) {
            if (hold && q.ref != 0) return "AARG";
            if (q.code > (hold ? 2 : 1)) return "AOPT";
            if (q.amount == 0) return "AAMT";
            if (!slotKey(q.slot)) return "ASLT";
        } else {
            if (q.slot != 0 || q.amount != 0 || q.code != 0) return "AARG";
            if (q.op.equals("EX")) {
                if (q.ac != 0 || q.mc != 0 || q.ref != 0) return "AARG";
                return expire();
            }
        }
        if (!accountKey(q.ac) || s.accounts[q.ac].tier == 0) return "AACC";
        if (!merchantKey(q.mc) || s.merchants[q.mc].category == 0) return "AMER";
        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        if (hold && a.lock != 0) return "ALCK";
        if ((hold || isCapture) && !s.entries[q.slot].empty()) return "ADUP";
        if (hold) return authorize(a, m);

        if (!slotKey(q.ref)) return "AREF";
        Entry parent = s.entries[q.ref];
        if (!parent.kind.equals("AU")) return "AREF";
        if (parent.ac != q.ac || parent.mc != q.mc) return "AOWN";
        if (!parent.active()) return "ADON";
        if (parent.state.equals("OP") && (parent.left != parent.amount || parent.reserve != parent.fee))
            return "ABAL";
        if (parent.state.equals("PT") && parent.left >= parent.amount) return "ABAL";
        if (q.day >= parent.expiry) return "ALAT";
        if (isCapture) {
            if (q.amount > parent.left) return "AOVR";
            if (q.code == 1 && q.amount < parent.left) return "AFUL";
            return capture(a, m, parent);
        }
        if (!release(parent)) return "ABAL";
        r.audit = a.held;
        return r.commit("AVOI");
    }

    private String authorize(Account a, Merchant m) {
        int count = 0, principal = 0, reserved = 0;
        for (Entry t : s.entries) {
            if (t.kind.equals("AU") && t.ac == q.ac && t.active()) {
                count++;
                principal += t.left;
                reserved += t.reserve;
            }
        }
        if (a.held != principal + reserved) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (count >= HOLD_COUNT[a.tier]) return "ACNT";
        if (principal + q.amount > capacity(PURCHASE_PERCENT[a.tier])) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";

        int days = TERM[m.category];
        if (s.policy == 2) days = Math.min(days, 3);
        if (s.policy == 3) days = Math.max(days, 4);
        if (s.policy == 4) days++;
        if (q.code == 1) days = 1;
        if (q.code == 2) days += EXTRA_DAYS[s.policy];
        int rate = PURCHASE_RATE[s.policy][m.category];
        int quote = (int) (((long) q.amount * rate + 5000) / 10000);
        quote = Math.max(quote, PURCHASE_MIN[s.policy]);
        if (q.code == 2) quote += EXTENSION_FEE[s.policy];
        int fee = Math.min(quote, PURCHASE_MAX[s.policy]);
        int total = q.amount + fee;
        if (a.free < total) return "AFND";

        Entry t = s.insert(q, "OP", fee);
        t.expiry = q.day + days;
        t.left = q.amount;
        t.reserve = fee;
        a.free -= total;
        a.held += total;
        r.include(t);
        r.net = -total;
        r.audit = a.held;
        return r.commit("AHLD");
    }

    private String capture(Account a, Merchant m, Entry parent) {
        int queued = 0, due = 0, spent = 0;
        int priorBase = 0, priorFee = 0;
        for (Entry t : s.entries) {
            if (!t.kind.equals("CA")) continue;
            if (t.queued()) {
                queued++;
                if (t.mc == q.mc) due += t.amount;
            }
            if (t.ac == q.ac && t.day == q.day && !t.state.equals("RJ")) spent += t.amount;
            // Rejection credits the wallet but leaves the original allocation consumed.
            if (t.ref == q.ref) {
                priorBase += t.amount;
                priorFee += t.fee;
            }
        }
        if (queued != s.pending || m.pending != due || a.spend != spent) return "ABAL";
        if (a.spend + q.amount > capacity(PURCHASE_PERCENT[a.tier])) return "ADAY";
        if (priorBase + parent.left != parent.amount || priorFee + parent.reserve != parent.fee
                || parent.amount == 0) return "ABAL";
        int fee = q.amount == parent.left ? parent.reserve
                : (int) ((long) parent.fee * (priorBase + q.amount) / parent.amount) - priorFee;
        if (!draw(parent, q.amount, fee)) return "ABAL";
        Entry child = s.insert(q, "QU", fee);
        m.pending += q.amount;
        s.pending++;
        a.spend += q.amount;
        r.include(child);
        r.audit = a.held;
        return r.commit("ACAP");
    }

    private boolean draw(Entry parent, int amount, int fee) {
        Account a = s.accounts[parent.ac];
        if (parent.left < 1 || parent.left > parent.amount || parent.reserve > parent.fee
                || a.held < parent.left + parent.reserve) return false;
        if (amount < 1 || amount > parent.left || fee < 0 || fee > parent.reserve) return false;
        if (amount == parent.left && fee != parent.reserve) return false;
        a.held -= amount + fee;
        parent.left -= amount;
        parent.reserve -= fee;
        if (parent.left > 0) {
            parent.state = "PT";
        } else {
            parent.close(q.op.equals("CA") ? "CL" : q.op, q, s.step + 1);
        }
        return true;
    }

    private boolean release(Entry parent) {
        int amount = parent.left, fee = parent.reserve;
        if (!draw(parent, amount, fee)) return false;
        s.accounts[parent.ac].free += amount + fee;
        r.count++;
        r.base += amount;
        r.fees += fee;
        r.net += amount + fee;
        return true;
    }

    private String expire() {
        for (Entry t : s.entries) {
            if (t.kind.equals("AU") && t.active() && q.day >= t.expiry) {
                if (!release(t)) return "ABAL";
            }
        }
        for (Account a : s.accounts) r.audit += a.held;
        return r.count == 0 ? r.unchanged("ANIL") : r.commit("AEXP");
    }

    private String settlement() {
        if (q.amount != 0) return "BARG";
        switch (q.op) {
            case "BP" -> {
                if (q.ac != 0 || q.mc != 0 || q.ref != 0 || q.code != 0) return "BARG";
                if (q.mode == 'F') {
                    if (!slotKey(q.slot) || !s.entries[q.slot].queued()) return "BSTP";
                } else if (q.slot != 0) {
                    return "BARG";
                }
            }
            case "RJ" -> {
                if (q.slot != 0) return "BARG";
                if (q.code > 3) return "BOPT";
                if (!accountKey(q.ac) || s.accounts[q.ac].tier == 0) return "BACC";
                if (!merchantKey(q.mc) || s.merchants[q.mc].category == 0) return "BMER";
                if (!slotKey(q.ref)) return "BREF";
                Entry t = s.entries[q.ref];
                if (!t.kind.equals("CA")) return "BREF";
                if (t.ac != q.ac || t.mc != q.mc) return "BOWN";
                if (!t.queued()) return "BDON";
                if (q.code == 1 && t.day != s.day) return "BAGE";
                if (q.code == 2 && t.day >= s.day) return "BAGE";
                if (q.code == 3 && !hasEarlierCapture(t)) return "BTWN";
            }
            case "RC" -> {
                if (q.ac != 0 || q.slot != 0 || q.ref != 0) return "BARG";
                if (q.code > 4) return "BOPT";
                if (!merchantKey(q.mc) || s.merchants[q.mc].category == 0) return "BMER";
            }
            case "DY" -> {
                if (q.ac != 0 || q.mc != 0 || q.slot != 0 || q.ref != 0 || q.code != 0)
                    return "BARG";
            }
        }
        String issue = checkSettlement();
        if (issue != null) return issue;
        return switch (q.op) {
            case "BP" -> postQueue();
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private boolean hasEarlierCapture(Entry item) {
        for (Entry t : s.entries) {
            if (t.kind.equals("CA") && t.ref == item.ref && t.seq < item.seq
                    && t.day == item.day && t.amount == item.amount
                    && (t.state.equals("QU") || t.state.equals("PO"))) return true;
        }
        return false;
    }

    // Reconstruct the queue and merchant positions before touching a posting prefix.
    private String checkSettlement() {
        int queued = 0, posted = 0, settled = 0, first = 0;
        boolean[] ordinals = new boolean[SLOTS + 1];
        int[] due = new int[MERCHANTS + 1];
        int[] gross = new int[MERCHANTS + 1];
        int[] back = new int[MERCHANTS + 1];
        int[] open = new int[MERCHANTS + 1];
        int[] spent = new int[ACCOUNTS + 1];
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = s.entries[i];
            if (!t.kind.equals("CA")) continue;
            if (!slotKey(t.ref)) return "BSRC";
            Entry parent = s.entries[t.ref];
            if (!parent.kind.equals("AU") || parent.ac != t.ac || parent.mc != t.mc
                    || parent.seq >= t.seq || t.day >= parent.expiry) return "BSRC";
            if (t.day == s.day && !t.state.equals("RJ")) spent[t.ac] += t.amount;
            if (t.queued()) {
                if (first == 0) first = i;
                queued++;
                due[t.mc] += t.amount;
            } else {
                if (!slotKey(t.ordinal) || t.ordinal > s.ordinal || ordinals[t.ordinal]) return "BORD";
                ordinals[t.ordinal] = true;
                settled++;
                if (t.state.equals("PO")) {
                    if (t.back + t.open > t.amount) return "BADJ";
                    posted++;
                    gross[t.mc] += t.amount;
                    back[t.mc] += t.back;
                    open[t.mc] += t.open;
                } else if (!t.state.equals("RJ")) {
                    return "BQUE";
                }
            }
        }
        if (queued != s.pending) return "BQUE";
        if (s.stop != 0 && first != s.stop) return "BCHK";
        if (settled != s.ordinal || posted != s.posted) return "BORD";
        for (int i = 1; i <= MERCHANTS; i++) {
            Merchant m = s.merchants[i];
            if (m.pending != due[i]) return "BQUE";
            if (gross[i] != m.gross || back[i] != m.back || m.book != m.gross - m.back
                    || m.pay != m.book - open[i]) return "BLED";
        }
        for (int i = 1; i <= ACCOUNTS; i++) {
            if ((q.op.equals("DY") || (q.op.equals("RJ") && i == q.ac))
                    && spent[i] != s.accounts[i].spend) return "BWAL";
        }
        return null;
    }

    private String postQueue() {
        if (s.pending == 0) return r.unchanged("BEMP");
        for (int i = q.mode == 'R' ? s.stop : 1; i <= SLOTS; i++) {
            Entry t = s.entries[i];
            if (!t.queued()) continue;
            if (q.mode == 'F' && i == q.slot) {
                s.stop = i;
                r.flag = 'I';
                return "BINT";
            }
            retire(t, false);
        }
        s.stop = 0;
        return r.commit(q.mode == 'R' ? "BRES" : "BPOS");
    }

    private void retire(Entry t, boolean rejection) {
        Merchant m = s.merchants[t.mc];
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        t.close(rejection ? "RJ" : "PO", q, s.step + 1);
        r.include(t);
        if (rejection) {
            r.audit = m.pending;
        } else {
            s.posted++;
            m.items++;
            m.gross += t.amount;
            m.book += t.amount;
            m.pay += t.amount;
            m.sales += t.amount;
            r.net += t.amount;
            if (t.day < s.day) r.audit += t.amount;
        }
    }

    private String rejectCapture() {
        Account a = s.accounts[q.ac];
        Entry t = s.entries[q.ref];
        int credit = t.amount + t.fee;
        if (t.day == s.day && a.spend < t.amount) return "BWAL";
        retire(t, true);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        if (q.code == 1) {
            daily(q.mc);
            return r.unchanged("BREC");
        }
        for (Entry t : s.entries) {
            if (t.mc != q.mc) continue;
            if (q.code == 4) {
                if (t.kind.equals("DS") && t.state.equals("OP")) {
                    r.count++;
                    r.base += t.amount;
                    if (t.day < s.day) r.audit += t.amount;
                }
            } else if (t.kind.equals("CA")) {
                if (q.code == 0 && t.state.equals("PO")) {
                    r.include(t);
                } else if (q.code == 2 && t.queued()) {
                    r.include(t);
                    if (t.day < s.day) r.audit += t.amount;
                } else if (q.code == 3 && t.state.equals("RJ")) {
                    r.include(t);
                    if (t.day == t.endDay) r.audit += t.amount;
                }
            }
        }
        if (q.code == 0) {
            r.net = s.merchants[q.mc].book;
            r.audit = s.merchants[q.mc].pay;
        } else if (q.code == 4) {
            r.net = -r.base;
        } else {
            r.net = r.base + r.fees;
        }
        return r.unchanged("BREC");
    }

    // A zero merchant selects the previous business day's totals at rollover.
    private void daily(int mc) {
        for (Entry t : s.entries) {
            if (mc != 0 && t.mc != mc) continue;
            if (t.kind.equals("CA") && t.state.equals("PO") && t.endDay == s.day) {
                r.include(t);
                if (mc != 0 && t.day < s.day) r.audit += t.amount;
            }
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc != 0 && i != mc) continue;
            Merchant m = s.merchants[i];
            r.net += m.sales - m.returns;
        }
    }

    private String closeDay() {
        daily(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.nextDay();
        }
        for (Account a : s.accounts) a.nextDay();
        s.day = q.day;
        return r.commit("BDAY");
    }

    private static final int[] FILING_DAYS = {0, 14, 21, 30, 45};
    private static final int[] RESPONSE_DAYS = {0, 5, 7, 14, 14};

    private String aftercare() {
        if (!accountKey(q.ac)) return "DARG";
        boolean isStatement = q.op.equals("ST");
        boolean resolution = q.op.equals("RV");
        if (isStatement) {
            if (q.mc != 0 || q.slot != 0 || q.ref != 0 || q.amount != 0) return "DARG";
            if (q.code > 3) return "DOPT";
        } else if (resolution) {
            if (q.slot != 0 || q.amount != 0) return "DARG";
            if (q.code != 1 && q.code != 2) return "DOPT";
        } else {
            if (!slotKey(q.slot) || q.amount == 0) return "DARG";
            if (q.code > 2) return "DOPT";
        }
        if (s.accounts[q.ac].tier == 0) return "DACC";
        if (isStatement) return statement();
        if (!merchantKey(q.mc) || !slotKey(q.ref)) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot > 0 && !s.entries[q.slot].empty()) return "DUSE";

        int saleKey = q.ref;
        if (resolution) {
            Entry claim = s.entries[q.ref];
            if (!claim.kind.equals("DS")) return "DREF";
            if (claim.ac != q.ac || claim.mc != q.mc) return "DOWN";
            if (!claim.state.equals("OP")) return "DONE";
            saleKey = claim.ref;
        }
        if (!slotKey(saleKey)) return "DREF";
        Entry sale = s.entries[saleKey];
        if (!sale.kind.equals("CA")) return "DREF";
        if (sale.ac != q.ac || sale.mc != q.mc) return "DOWN";
        if (!sale.state.equals("PO")) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || !validEnd(sale)) return "DLED";
        if (!slotKey(sale.ref)) return "DLED";
        Entry parent = s.entries[sale.ref];
        if (!parent.kind.equals("AU") || parent.ac != q.ac) return "DLED";
        if (parent.mc != q.mc) return "DOWN";
        if (allocation(sale.ref) == null) return "DLED";
        if (!positionsAgree(m)) return "DLED";
        Claims claims = claims(saleKey, sale);
        if (claims == null) return "DLED";

        // Once verified, this amount survives a later rejection or an undo.
        r.audit = claims.available;
        if (resolution) return resolve(sale, s.entries[q.ref], m);
        return adjust(sale, m, claims);
    }

    private boolean validEnd(Entry t) {
        return t.endStep > t.seq && t.endStep <= s.step && t.endDay >= t.day && t.endDay <= s.day;
    }

    private record Remainder(int principal, int fee) {}

    // Rebuild the unused portion even for a hold whose release zeroed both fields.
    private Remainder allocation(int slot) {
        Entry hold = s.entries[slot];
        if (!hold.kind.equals("AU") || hold.ac != q.ac || hold.ref != 0 || hold.seq == 0) return null;
        int amount = hold.amount, fee = hold.fee, last = 0;
        for (Entry child : s.entries) {
            if (!child.kind.equals("CA") || child.ref != slot) continue;
            if (child.ac != hold.ac || child.mc != hold.mc || child.seq <= hold.seq
                    || child.seq > s.step || child.day < hold.day || child.day >= hold.expiry
                    || child.amount == 0 || child.amount > amount || child.fee > fee) return null;
            amount -= child.amount;
            fee -= child.fee;
            last = Math.max(last, child.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> {
                if (amount != hold.left || amount <= 0 || fee != hold.reserve
                        || hold.endStep != 0 || (last == 0) != hold.state.equals("OP")) return null;
            }
            case "CL" -> {
                if (amount != 0 || fee != 0 || last != hold.endStep) return null;
            }
            case "VO", "EX" -> {
                if (amount <= 0 || last >= hold.endStep || !validEnd(hold)) return null;
            }
            default -> { return null; }
        }
        return new Remainder(amount, fee);
    }

    private boolean positionsAgree(Merchant m) {
        int held = 0, spent = 0, gross = 0, back = 0, open = 0;
        for (Entry t : s.entries) {
            if (t.ac == q.ac) {
                if (t.kind.equals("AU") && t.active()) held += t.left + t.reserve;
                if (t.kind.equals("CA") && t.day == s.day && !t.state.equals("RJ"))
                    spent += t.amount;
            }
            if (t.mc == q.mc && t.kind.equals("CA") && t.state.equals("PO")) {
                gross += t.amount;
                back += t.back;
                open += t.open;
            }
        }
        Account a = s.accounts[q.ac];
        return held == a.held && spent == a.spend && gross == m.gross && back == m.back
                && m.book == gross - back && m.pay == m.book - open;
    }

    private record Claims(int available, int pending, boolean sameReason) {}

    private Claims claims(int saleKey, Entry sale) {
        int returned = 0, disputed = 0, count = 0;
        boolean conflict = false;
        for (Entry t : s.entries) {
            if (t.ref != saleKey || t.empty()) continue;
            if (t.ac != q.ac || t.mc != q.mc || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step || t.amount == 0
                    || t.amount > sale.amount || t.fee != 0) return null;
            if (t.kind.equals("RF")) {
                if (!t.state.equals("OK") || t.endStep != 0) return null;
                returned += t.amount;
            } else if (t.kind.equals("DS")) {
                if (t.state.equals("OP")) {
                    if (t.endStep != 0 || t.endDay != 0) return null;
                    count++;
                    disputed += t.amount;
                    if (t.code == q.code) conflict = true;
                } else {
                    if (!validEnd(t)) return null;
                    if (t.state.equals("AC")) returned += t.amount;
                    else if (t.state.equals("MC")) {
                        if (t.code == q.code) conflict = true;
                    } else return null;
                }
            } else return null;
        }
        if (returned != sale.back || disputed != sale.open || returned + disputed > sale.amount)
            return null;
        return new Claims(sale.amount - returned - disputed, count, conflict);
    }

    private String adjust(Entry sale, Merchant m, Claims claims) {
        boolean dispute = q.op.equals("DS");
        int days = FILING_DAYS[sale.policy];
        if (m.category == 3) days += 7;
        if (m.category == 4) days -= 7;
        if (dispute) days += 14;
        if (q.code == 1) days = dispute ? 7 : 1;
        if (q.code == 2) days += 14;
        if (s.day - sale.endDay > days) return "DTIM";

        if (dispute) {
            if (claims.sameReason) return "DCON";
            if (claims.pending > 0 && (s.policy == 1 || m.category == 4 || q.code == 1))
                return "DCON";
        } else if (q.code == 1 && claims.pending > 0) {
            return "DCON";
        }
        if (q.amount > claims.available || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : claims.available)) return "DFUL";

        Entry item = s.insert(q, dispute ? "OP" : "OK", 0);
        r.include(item);
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return r.commit("DOPN");
        }
        credit(sale, m, q.amount);
        return r.commit("DRFD");
    }

    private String resolve(Entry sale, Entry claim, Merchant m) {
        if (q.code == 2) {
            int days = RESPONSE_DAYS[claim.policy] + (m.category == 3 ? 3 : 0);
            if (s.day - claim.day > days) return "DLAT";
        }
        if (claim.amount > sale.open || m.pay + claim.amount > m.book) return "DLED";
        r.count = 1;
        r.base = claim.amount;
        sale.open -= claim.amount;
        claim.close(q.code == 1 ? "AC" : "MC", q, s.step + 1);
        if (q.code == 1) {
            credit(sale, m, claim.amount);
            return r.commit("DCRD");
        }
        m.pay += claim.amount;
        r.audit += claim.amount;
        return r.commit("DREL");
    }

    private void credit(Entry sale, Merchant m, int amount) {
        s.accounts[q.ac].free += amount;
        m.book -= amount;
        m.back += amount;
        m.returns += amount;
        sale.back += amount;
        r.net = amount;
    }

    private record Event(int step, int phase, int slot, int day, int principal, int fee) {}

    private Event creation(int slot, Entry t) {
        int principal = 0, fee = 0;
        switch (t.kind) {
            case "LD" -> {
                principal = t.amount;
                fee = t.fee;
            }
            case "WD", "AU" -> {
                principal = -t.amount;
                fee = t.fee;
            }
            case "TR" -> {
                if (t.ac == q.ac) {
                    principal = -t.amount;
                    fee = t.fee;
                } else {
                    principal = t.amount;
                }
            }
            case "RF" -> principal = t.amount;
            case "CA", "DS" -> {}
            default -> { return null; }
        }
        return new Event(t.seq, 0, slot, t.day, principal, fee);
    }

    private Event terminal(int slot, Entry t) {
        int principal = 0, fee = 0;
        switch (t.state) {
            case "VO", "EX" -> {
                Remainder unused = allocation(slot);
                if (unused == null) return null;
                principal = unused.principal;
                fee = -unused.fee;
            }
            case "RJ" -> {
                principal = t.amount;
                fee = -t.fee;
            }
            case "AC" -> principal = t.amount;
            case "CL", "PO", "MC" -> {}
            default -> { return null; }
        }
        return new Event(t.endStep, 1, slot, t.endDay, principal, fee);
    }

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = s.entries[i];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            if (t.seq == 0 || t.seq > s.step || t.day == 0 || t.day > s.day) return "DLED";
            Event start = creation(i, t);
            if (start == null) return "DLED";
            events.add(start);
            if (t.endStep != 0) {
                if (!validEnd(t)) return "DLED";
                Event end = terminal(i, t);
                if (end == null) return "DLED";
                events.add(end);
            }
        }
        // A creation at a given step precedes all closures at that step.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(Event::phase).thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifetime = 0, lowest = 0, high = 0, drop = 0;
        for (Event e : events) {
            if (e.day < lastDay) return "DLED";
            lastDay = e.day;
            lifetime += e.principal - e.fee;
            lowest = Math.min(lowest, lifetime);
            if (e.day < firstDay) continue;
            r.count++;
            r.base += e.principal;
            r.fees += e.fee;
            r.net = r.base - r.fees;
            high = Math.max(high, r.net);
            drop = Math.max(drop, high - r.net);
        }
        long initial = s.accounts[q.ac].free - lifetime;
        if (initial < 10000 || initial > 300000 || initial + lowest < 0) return "DLED";
        r.audit = drop;
        return r.unchanged("DSTT");
    }
}
