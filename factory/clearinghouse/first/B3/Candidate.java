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
    private static final int ACCOUNTS = 8, MERCHANTS = 6, SLOTS = 40;
    private static final long MAX_BALANCE = 9_999_999_999L;

    private record Request(String op, int ac, int mc, int slot, int ref, long amount,
                           int day, int code, char mode, int serial) {
        static Request parse(String line) {
            return new Request(line.substring(0, 2), digits(line, 2, 4), digits(line, 4, 6),
                    digits(line, 6, 8), digits(line, 8, 10), digits(line, 10, 16),
                    digits(line, 16, 19), digits(line, 19, 21), line.charAt(21),
                    digits(line, 22, 25));
        }

        private static int digits(String line, int start, int end) {
            return Integer.parseInt(line, start, end, 10);
        }
    }

    private static final class Result {
        String status;
        char flag;
        int count;
        long base, fees, net, audit;

        void finish(String status, char flag) {
            this.status = status;
            this.flag = flag;
        }

        void include(Tx t) {
            count++;
            base += t.amount;
            fees += t.fee;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void clearDaily() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void clearDaily() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Tx {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy;
        long limit, amount, fee;
        int expiry;
        long left, reserve, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean vacant() {
            return kind.equals("00");
        }

        boolean is(String type, String phase) {
            return kind.equals(type) && state.equals(phase);
        }

        boolean active() {
            return state.equals("OP") || state.equals("PT");
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }
    }

    private static final class State {
        int policy, day, step, pending, posted, stop, ordinal;
        long limit, fMark, aMark, bMark, dMark;
        // Index zero provides blank fields when a key is omitted.
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] slots = new Tx[SLOTS + 1];

        State() {
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) slots[i] = new Tx();
        }
    }

    // Each numeric field contributes exactly once to the durable summary.
    // The slot position is implicit in the image and does not enter the sum.
    private static final class Checkpoint {
        private final StringBuilder text = new StringBuilder(4096);
        private long sum;

        private void numbers(long... fields) {
            for (long value : fields) {
                text.append(value).append(',');
                sum += value;
            }
        }

        Checkpoint(State s) {
            numbers(s.policy, s.limit, s.day, s.step, s.pending, s.posted, s.stop, s.ordinal,
                    s.fMark, s.aMark, s.bMark, s.dMark);
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = s.accounts[i];
                numbers(a.tier, a.lock, a.free, a.held, a.load, a.out, a.in, a.spend, a.ops);
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = s.merchants[i];
                numbers(m.category, m.book, m.pay, m.pending, m.gross, m.back,
                        m.sales, m.returns, m.items);
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = s.slots[i];
                text.append(t.kind).append(',');
                if (t.vacant()) continue;
                text.append(t.state).append(',');
                sum += t.active() ? 2 : 1;
                numbers(t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy, t.limit,
                        t.amount, t.fee, t.expiry, t.left, t.reserve, t.back, t.open,
                        t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
            }
            text.setLength(text.length() - 1);
            sum %= 1_000_000_000L;
        }

        private static int integer(StringTokenizer input) {
            return Integer.parseInt(input.nextToken());
        }

        private static long money(StringTokenizer input) {
            return Long.parseLong(input.nextToken());
        }

        static State read(String image) {
            State s = new State();
            StringTokenizer input = new StringTokenizer(image, ",");
            s.policy = integer(input);
            s.limit = money(input);
            s.day = integer(input);
            s.step = integer(input);
            s.pending = integer(input);
            s.posted = integer(input);
            s.stop = integer(input);
            s.ordinal = integer(input);
            s.fMark = money(input);
            s.aMark = money(input);
            s.bMark = money(input);
            s.dMark = money(input);
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = s.accounts[i];
                a.tier = integer(input);
                a.lock = integer(input);
                a.free = money(input);
                a.held = money(input);
                a.load = money(input);
                a.out = money(input);
                a.in = money(input);
                a.spend = money(input);
                a.ops = integer(input);
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = s.merchants[i];
                m.category = integer(input);
                m.book = money(input);
                m.pay = money(input);
                m.pending = money(input);
                m.gross = money(input);
                m.back = money(input);
                m.sales = money(input);
                m.returns = money(input);
                m.items = integer(input);
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = s.slots[i];
                t.kind = input.nextToken();
                if (t.vacant()) continue;
                t.state = input.nextToken();
                t.seq = integer(input);
                t.day = integer(input);
                t.serial = integer(input);
                t.ac = integer(input);
                t.mc = integer(input);
                t.ref = integer(input);
                t.code = integer(input);
                t.policy = integer(input);
                t.limit = money(input);
                t.amount = money(input);
                t.fee = money(input);
                t.expiry = integer(input);
                t.left = money(input);
                t.reserve = money(input);
                t.back = money(input);
                t.open = money(input);
                t.endDay = integer(input);
                t.endSerial = integer(input);
                t.endCode = integer(input);
                t.endStep = integer(input);
                t.ordinal = integer(input);
            }
            return s;
        }
    }

    private State s;
    private Checkpoint saved;
    private Request q;
    private Result r;

    private Candidate(State initial) {
        s = initial;
        saved = new Checkpoint(s);
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = input.readLine();
        State initial = new State();
        if (line != null && line.startsWith("@")) {
            initial = Checkpoint.read(line.substring(1));
            line = input.readLine();
        }
        Candidate desk = new Candidate(initial);
        while (line != null && !line.equals(".")) {
            boolean save = line.equals("!");
            output.write(save ? desk.saved.text.toString() : desk.process(Request.parse(line)));
            output.write('\n');
            output.flush();
            if (save) break;
            line = input.readLine();
        }
    }

    private static final class Rejected extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Rejected(String code) {
            super(code, null, false, false);
        }
    }

    private static void require(boolean ok, String code) {
        if (!ok) throw new Rejected(code);
    }

    private String process(Request request) {
        q = request;
        r = new Result();
        try {
            route();
        } catch (Rejected ex) {
            r.finish(ex.getMessage(), 'E');
            r.count = 0;
            r.base = r.fees = r.net = 0;
        }
        if (r.flag == 'C' && q.mode == 'F') r.finish("KUND", 'U');
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            saved = new Checkpoint(s);
        } else {
            // Audit and attempted totals belong to the response, outside the checkpoint.
            s = Checkpoint.read(saved.text.toString());
        }
        return response();
    }

    private void route() {
        require(s.policy != 0 || q.op.equals("CF"), "KREQ");
        if (q.op.equals("DY")) {
            require(q.day > s.day, "KDAY");
        } else if (s.policy != 0) {
            require(q.day == s.day, "KDAY");
        }
        if (q.mode == 'R') {
            require(q.op.equals("BP"), "KMOD");
            require(s.stop != 0, "KNOR");
        } else if (s.stop != 0) {
            switch (q.op) {
                case "QA", "QM", "QT", "RC", "ST" -> {}
                default -> throw new Rejected("KBSY");
            }
        }
        switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> query();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> throw new Rejected("KUNK");
        }
    }

    private Tx insert(String state, long fee) {
        Tx t = new Tx();
        t.kind = q.op;
        t.state = state;
        t.seq = s.step + 1;
        t.day = q.day;
        t.serial = q.serial;
        t.ac = q.ac;
        t.mc = q.mc;
        t.ref = q.ref;
        t.code = q.code;
        t.policy = s.policy;
        t.limit = s.limit;
        t.amount = q.amount;
        t.fee = fee;
        s.slots[q.slot] = t;
        return t;
    }

    private void close(Tx t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    private static long stamp(int step, int day, int serial) {
        return step * 1_000_000L + day * 1000L + serial;
    }

    private void seed() {
        require(q.slot == 0 && q.ref == 0, "KARG");
        require(q.code >= 1 && q.code <= 4, "KCOD");
        switch (q.op) {
            case "CF" -> {
                require(q.ac == 0 && q.mc == 0, "KARG");
                require(q.amount >= 20000 && q.amount <= 300000, "KAMT");
                if (q.code == s.policy && q.amount == s.limit) {
                    r.finish("KCFG", 'S');
                    return;
                }
                s.policy = q.code;
                s.limit = q.amount;
                s.day = q.day;
                r.finish("KCFG", 'C');
            }
            case "OA" -> {
                require(q.ac != 0 && q.mc == 0, "KARG");
                require(q.amount >= 10000 && q.amount <= 300000, "KAMT");
                Account a = s.accounts[q.ac];
                require(a.tier == 0, "KDUP");
                a.tier = q.code;
                a.free = r.net = q.amount;
                r.finish("KACT", 'C');
            }
            case "OM" -> {
                require(q.mc != 0 && q.ac == 0, "KARG");
                require(q.amount == 0, "KAMT");
                Merchant m = s.merchants[q.mc];
                require(m.category == 0, "KDUP");
                m.category = q.code;
                r.finish("KMER", 'C');
            }
        }
        r.count = 1;
        r.base = q.amount;
        r.audit = stamp(s.step + 1, q.day, q.serial);
    }

    private void query() {
        require(q.ref == 0 && q.amount == 0 && q.code == 0, "KARG");
        switch (q.op) {
            case "QA" -> {
                require(q.ac != 0 && q.mc == 0 && q.slot == 0, "KARG");
                Account a = s.accounts[q.ac];
                require(a.tier != 0, "KMIS");
                r.count = a.ops;
                r.base = a.load + a.in;
                for (Tx t : s.slots) {
                    if (t.ac == q.ac && t.day == s.day && t.funding()) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
                r.audit = s.fMark;
            }
            case "QM" -> {
                require(q.mc != 0 && q.ac == 0 && q.slot == 0, "KARG");
                Merchant m = s.merchants[q.mc];
                require(m.category != 0, "KMIS");
                r.count = m.items;
                r.base = m.sales;
                for (Tx t : s.slots) {
                    if (t.mc == q.mc && t.endDay == s.day && t.is("CA", "PO")) r.fees += t.fee;
                }
                r.net = r.base - m.returns;
                r.audit = s.bMark;
            }
            case "QT" -> {
                require(q.slot != 0 && q.ac == 0 && q.mc == 0, "KARG");
                Tx t = s.slots[q.slot];
                require(!t.vacant(), "KMIS");
                r.include(t);
                r.audit = stamp(t.seq, t.day, t.serial);
            }
        }
        r.finish("KGET", 'S');
    }

    private static String digits(long value, int width) {
        String number = Long.toString(value);
        return "0".repeat(width - number.length()) + number;
    }

    private static String signed(long value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    private String response() {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Tx t = s.slots[slot];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        return String.join("|", r.status, q.op, digits(q.serial, 3), String.valueOf(r.flag),
                digits(s.policy, 2), digits(s.day, 3), digits(s.limit, 6),
                digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2), digits(a.free, 10),
                digits(a.held, 10), digits(a.spend, 10),
                digits(mc, 2), digits(m.category, 2), digits(m.book, 10), digits(m.pay, 10),
                digits(m.pending, 10), digits(slot, 2), t.kind, t.state, digits(t.ref, 2),
                digits(t.amount, 6), digits(t.fee, 6), digits(t.left, 6), digits(t.reserve, 6),
                digits(t.back, 6), digits(t.open, 6), digits(t.expiry, 3), digits(t.endDay, 3),
                digits(t.ordinal, 2), digits(s.stop, 2), digits(s.pending, 2), digits(s.posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(s.step, 3), digits(saved.sum, 9));
    }

    // Rates and caps use the one-based tier, category or policy index.
    private static int pick(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private long cap(int percent) {
        return s.limit * percent / 100;
    }

    // Funding and wallet transfers

    private void funding() {
        require(q.mc == 0 && q.ref == 0, "FARG");
        require(q.ac != 0, "FACC");
        Account a = s.accounts[q.ac];
        if (q.op.equals("LK")) {
            require(q.slot == 0 && q.amount == 0, "FARG");
            require(q.code <= 2, "FOPT");
            require(a.tier != 0, "FACC");
            r.audit = a.ops;
            if (a.lock == q.code) {
                r.finish("FSAM", 'S');
            } else {
                a.lock = q.code;
                r.count = 1;
                r.finish("FLCK", 'C');
            }
            return;
        }

        boolean transfer = q.op.equals("TR");
        boolean load = q.op.equals("LD");
        if (transfer) {
            require(q.code >= 1 && q.code <= ACCOUNTS, "FREC");
            require(q.code != q.ac, "FSLF");
        } else {
            require(q.code <= 1, "FOPT");
        }
        require(q.amount > 0 && q.amount <= 400000, "FAMT");
        require(q.slot != 0, "FKEY");
        require(s.slots[q.slot].vacant(), "FDUP");
        require(a.tier != 0, "FACC");
        Account recipient = transfer ? s.accounts[q.code] : a;
        if (transfer) require(recipient.tier != 0, "FREC");
        require(a.lock == 0 || (a.lock == 1 && load), "FBLK");
        if (transfer) require(recipient.lock < 2, "FFRZ");

        int withdrawals = verifyFunding(q.ac, "FLED");
        checkSenderLimits(a, load);
        if (transfer) verifyFunding(q.code, "FLED");
        if (load || transfer) checkInflow(recipient, transfer);
        r.fees = switch (q.op) {
            case "LD" -> loadFee(a);
            case "WD" -> withdrawalFee(a, withdrawals);
            default -> transferFee(a, recipient);
        };
        if (load) {
            require(r.fees < q.amount, "FNET");
            r.net = q.amount - r.fees;
        } else {
            require(a.free >= q.amount + r.fees, "FBAL");
            r.net = -q.amount - r.fees;
        }
        require(a.free + r.net >= 0 && a.free + r.net <= MAX_BALANCE, "FRNG");
        if (transfer) require(recipient.free + q.amount <= MAX_BALANCE, "FRNG");

        long previousFunds = a.free + recipient.free;
        long previousFlow = a.out - recipient.in;
        long previousHeld = a.held + recipient.held;
        int previousOps = a.ops;
        Tx entry = insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
            r.finish("FLOD", 'C');
        } else {
            a.out += q.amount;
            if (transfer) {
                recipient.free += q.amount;
                recipient.in += q.amount;
                require(entry.is("TR", "OK") && entry.seq == s.step + 1
                        && entry.ac == q.ac && entry.code == q.code
                        && a.free + recipient.free + entry.fee == previousFunds
                        && a.out - recipient.in == previousFlow && a.ops == previousOps + 1
                        && a.held + recipient.held == previousHeld, "FCHK");
            }
            r.audit = a.out;
            r.finish(transfer ? "FXFR" : "FWDR", 'C');
        }
        r.base = q.amount;
        r.count = 1;
    }

    private int verifyFunding(int key, String error) {
        long loads = 0, outgoing = 0, incoming = 0;
        int ops = 0, withdrawals = 0;
        for (Tx t : s.slots) {
            if (t.day != s.day || !t.funding()) continue;
            if (t.ac != key && !(t.kind.equals("TR") && t.code == key)) continue;
            require(t.state.equals("OK") && t.amount > 0 && t.ref == 0 && t.mc == 0
                    && t.seq > 0 && t.seq <= s.step, error);
            if (t.ac != key) {
                incoming += t.amount;
            } else {
                ops++;
                if (t.kind.equals("LD")) loads += t.amount;
                else outgoing += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        Account a = s.accounts[key];
        require(loads == a.load && outgoing == a.out && incoming == a.in && ops == a.ops, error);
        return withdrawals;
    }

    private void checkSenderLimits(Account a, boolean load) {
        int maxOps = pick(a.tier, 5, 8, 12, 18) + pick(s.policy, 0, 0, 2, -1);
        require(a.ops < maxOps, "FOPS");
        if (load) {
            int percent = pick(a.tier, 100, 125, 150, 200) + pick(s.policy, 0, 20, 0, -15);
            require(a.load + q.amount <= cap(percent), "FLIM");
        } else {
            int percent = pick(a.tier, 75, 100, 125, 150) + pick(s.policy, 0, 0, 25, -15);
            require(a.out + q.amount <= cap(percent), "FOUT");
        }
    }

    private void checkInflow(Account a, boolean transfer) {
        if (transfer) {
            int receipt = pick(a.tier, 75, 100, 125, 175) + pick(s.policy, 0, 0, 25, -15);
            require(a.in + q.amount <= cap(receipt), "FRCV");
        }
        int combined = pick(a.tier, 125, 160, 200, 250) + pick(s.policy, 0, 20, 25, -15);
        require(a.in + a.load + q.amount <= cap(combined), "FINC");
    }

    // Funding quotes are in ten-thousandths of a cent. Apply bounds after
    // rounding up to a nickel (express) or rounding to even (ordinary).
    private long fundingFee(long raw, int minimum, int maximum) {
        require(raw >= 0 && minimum >= 0 && maximum >= minimum && maximum <= 999999, "FFEE");
        long cents;
        if (!q.op.equals("TR") && q.code == 1) {
            cents = (raw + 49999) / 50000 * 5;
        } else {
            cents = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && cents % 2 == 1)) cents++;
        }
        return Math.min(maximum, Math.max(minimum, cents));
    }

    private long loadFee(Account a) {
        int rate = pick(s.policy, 40, 25, 55, 65) - 5 * (a.tier - 1);
        int cycle = (s.day - 1) % 30 + 1;
        long waived = 0;
        if (cycle == 1 || cycle == 15) {
            waived = Math.min(q.amount, Math.max(0, 5000 - a.load));
        }
        long billed = q.amount - waived;
        long lower = Math.min(billed, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billed - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200000 + q.amount * 10, 25, 1700);
        return fundingFee(raw, billed > 0 ? 2 : 0, 950);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = pick(a.tier, 85, 70, 55, 40);
        int band = pick(a.tier, 10000, 20000, 35000, 50000);
        int service = pick(s.policy, 30, 50, 15, 70);
        if (weekend()) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return q.code == 1 ? fundingFee(raw, 75, 2500) : fundingFee(raw, 10, 1800);
    }

    private long transferFee(Account sender, Account recipient) {
        long sent = 0, received = 0;
        Tx latest = null;
        for (Tx t : s.slots) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (latest == null || t.seq > latest.seq) latest = t;
        }
        int pair = pick(Math.min(sender.tier, recipient.tier), 60, 80, 100, 125)
                + pick(s.policy, 0, 0, 15, -10);
        require(sent + q.amount <= cap(pair), "FPRL");

        // The daily return limit counts all newly offset volume. The special
        // tariff covers at most the latest transfer in the opposite direction.
        long discounted = 0;
        if (received > sent) {
            long offset = Math.min(received - sent, q.amount);
            require(sent + offset <= cap(pick(s.policy, 30, 25, 50, 15)), "FREV");
            if (latest != null && latest.ac == q.code) discounted = Math.min(offset, latest.amount);
        }
        int rate = pick(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + recipient.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        return fundingFee(raw, 1, 900);
    }

    // Purchase authorizations

    private void purchase() {
        boolean authorize = q.op.equals("AU");
        boolean capture = q.op.equals("CA");
        if (authorize || capture) {
            if (authorize) require(q.ref == 0, "AARG");
            require(q.code <= (authorize ? 2 : 1), "AOPT");
            require(q.amount > 0, "AAMT");
            require(q.slot != 0, "ASLT");
        } else {
            require(q.slot == 0 && q.amount == 0 && q.code == 0, "AARG");
            if (q.op.equals("EX")) {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0, "AARG");
                expire();
                return;
            }
        }

        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        require(a.tier != 0, "AACC");
        require(m.category != 0, "AMER");
        if (authorize) require(a.lock == 0, "ALCK");
        if (authorize || capture) require(s.slots[q.slot].vacant(), "ADUP");
        if (authorize) {
            hold(a, m);
        } else {
            Tx source = s.slots[q.ref];
            require(source.kind.equals("AU"), "AREF");
            require(source.ac == q.ac && source.mc == q.mc, "AOWN");
            switch (source.state) {
                case "OP" -> require(source.left == source.amount && source.reserve == source.fee, "ABAL");
                case "PT" -> require(source.left < source.amount, "ABAL");
                default -> throw new Rejected("ADON");
            }
            require(q.day < source.expiry, "ALAT");
            if (capture) {
                require(q.amount <= source.left, "AOVR");
                require(q.code != 1 || q.amount == source.left, "AFUL");
                capture(a, m, source);
            } else {
                release(a, source);
                r.finish("AVOI", 'C');
            }
        }
        r.audit = a.held;
    }

    private long purchaseCap(Account a) {
        return cap(pick(a.tier, 100, 150, 200, 300));
    }

    private void hold(Account a, Merchant m) {
        int count = 0;
        long principal = 0, fees = 0;
        for (Tx t : s.slots) {
            if (!t.kind.equals("AU") || t.ac != q.ac) continue;
            if (t.active()) {
                require(t.left > 0 && t.left <= t.amount && t.reserve <= t.fee, "ABAL");
                count++;
                principal += t.left;
                fees += t.reserve;
            } else {
                require(t.left == 0 && t.reserve == 0, "ABAL");
            }
        }
        require(principal + fees == a.held, "ABAL");
        require(q.amount <= s.limit, "ALIM");
        require(count < pick(a.tier, 3, 5, 7, 10), "ACNT");
        require(principal + q.amount <= purchaseCap(a), "ARSK");
        int expiry = expiryDay(m.category);
        long fee = purchaseFee(m.category);
        long cost = q.amount + fee;
        require(a.free >= cost, "AFND");
        require(a.held + cost <= MAX_BALANCE, "ABAL");

        Tx t = insert("OP", fee);
        t.left = t.amount;
        t.reserve = t.fee;
        t.expiry = expiry;
        a.free -= cost;
        a.held += cost;
        r.include(t);
        r.net = -cost;
        r.finish("AHLD", 'C');
    }

    private int expiryDay(int category) {
        if (q.code == 1) return q.day + 1;
        require(q.code != 2 || category >= 3, "AOPT");
        int days = pick(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> days = Math.min(days, 3);
            case 3 -> days = Math.max(days, 4);
            case 4 -> days++;
        }
        if (q.code == 2) days += pick(s.policy, 3, 2, 5, 7);
        return q.day + days;
    }

    private long purchaseFee(int category) {
        int rate = switch (s.policy) {
            case 1 -> pick(category, 65, 85, 120, 140);
            case 2 -> pick(category, 75, 120, 150, 175);
            case 3 -> pick(category, 40, 60, 95, 130);
            default -> pick(category, 90, 100, 135, 125);
        };
        long fee = (q.amount * rate + 5000) / 10000;
        fee = Math.max(fee, pick(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += pick(s.policy, 25, 15, 40, 30);
        return Math.min(fee, pick(s.policy, 1800, 2400, 1200, 3000));
    }

    private void capture(Account a, Merchant m, Tx hold) {
        long spent = 0, pending = 0;
        int queued = 0;
        for (Tx t : s.slots) {
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) pending += t.amount;
            }
            if (!t.state.equals("RJ") && t.ac == q.ac && t.day == q.day) spent += t.amount;
        }
        require(queued == s.pending && pending == m.pending && spent == a.spend, "ABAL");
        require(a.spend + q.amount <= purchaseCap(a), "ADAY");

        // All prior captures used a share of the original fee, including
        // captures later compensated by a rejection.
        long priorAmount = 0, priorFee = 0;
        for (Tx t : s.slots) {
            if (t.kind.equals("CA") && t.ref == q.ref) {
                require(t.ac == q.ac && t.mc == q.mc, "ABAL");
                priorAmount += t.amount;
                priorFee += t.fee;
            }
        }
        require(hold.amount > 0 && priorAmount + hold.left == hold.amount
                && priorFee + hold.reserve == hold.fee, "ABAL");
        long through = priorAmount + q.amount;
        long fee = through == hold.amount ? hold.reserve : hold.fee * through / hold.amount - priorFee;
        draw(a, hold, q.amount, fee);
        Tx t = insert("QU", fee);
        s.pending++;
        m.pending += q.amount;
        a.spend += q.amount;
        r.include(t);
        r.finish("ACAP", 'C');
    }

    private void draw(Account a, Tx hold, long principal, long fee) {
        require(hold.left > 0 && hold.left <= hold.amount && hold.reserve <= hold.fee
                && a.held >= hold.left + hold.reserve, "ABAL");
        require(principal > 0 && principal <= hold.left, "AOVR");
        require(fee >= 0 && fee <= hold.reserve, "ABAL");
        require(principal == hold.left ? fee == hold.reserve : q.op.equals("CA"), "ABAL");
        a.held -= principal + fee;
        hold.left -= principal;
        hold.reserve -= fee;
        if (hold.left > 0) hold.state = "PT";
        else close(hold, q.op.equals("CA") ? "CL" : q.op);
    }

    private void release(Account a, Tx hold) {
        long principal = hold.left, fee = hold.reserve;
        draw(a, hold, principal, fee);
        require(a.free + principal + fee <= MAX_BALANCE, "ABAL");
        a.free += principal + fee;
        r.count++;
        r.base += principal;
        r.fees += fee;
        r.net += principal + fee;
    }

    private void expire() {
        for (Tx t : s.slots) {
            if (t.kind.equals("AU") && t.active() && q.day >= t.expiry) {
                Account a = s.accounts[t.ac];
                require(a.tier != 0, "AACC");
                require(s.merchants[t.mc].category != 0, "AMER");
                release(a, t);
            }
        }
        for (Account a : s.accounts) r.audit += a.held;
        if (r.count == 0) r.finish("ANIL", 'S');
        else r.finish("AEXP", 'C');
    }

    // Settlement, reconciliation and business date rollover

    private void settlement() {
        require(q.amount == 0, "BARG");
        switch (q.op) {
            case "BP" -> {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0 && q.code == 0, "BARG");
                if (q.mode == 'F') require(q.slot != 0, "BSTP");
                else require(q.slot == 0, "BARG");
            }
            case "RJ" -> {
                require(q.slot == 0, "BARG");
                require(q.code <= 3, "BOPT");
                require(s.accounts[q.ac].tier != 0, "BACC");
                require(s.merchants[q.mc].category != 0, "BMER");
                checkReason(s.slots[q.ref]);
            }
            case "RC" -> {
                require(q.ac == 0 && q.slot == 0 && q.ref == 0, "BARG");
                require(q.code <= 4, "BOPT");
                require(s.merchants[q.mc].category != 0, "BMER");
            }
            case "DY" -> require(q.ac == 0 && q.mc == 0 && q.slot == 0
                    && q.ref == 0 && q.code == 0, "BARG");
        }
        ArrayList<Integer> queue = postingQueue();
        for (int i = 1; i <= SLOTS; i++) {
            if (s.slots[i].kind.equals("AU")) traceHold(i, "BSRC");
        }
        for (int i = 1; i <= SLOTS; i++) {
            if (s.slots[i].kind.equals("CA")) verifyClaims(i, "BADJ");
        }
        for (int i = 1; i <= MERCHANTS; i++) verifyMerchant(i, "BLED");
        switch (q.op) {
            case "BP" -> postBatch(queue);
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            case "DY" -> closeDay();
        }
    }

    private void checkReason(Tx t) {
        require(t.kind.equals("CA"), "BREF");
        require(t.ac == q.ac && t.mc == q.mc, "BOWN");
        require(t.state.equals("QU"), "BDON");
        if (q.code == 1) require(t.day == s.day, "BAGE");
        if (q.code == 2) require(t.day < s.day, "BAGE");
        if (q.code == 3) {
            for (Tx prior : s.slots) {
                if (prior.kind.equals("CA") && prior.ref == t.ref && prior.seq < t.seq
                        && prior.day == t.day && prior.amount == t.amount
                        && (prior.state.equals("QU") || prior.state.equals("PO"))) return;
            }
            throw new Rejected("BTWN");
        }
    }

    private ArrayList<Integer> postingQueue() {
        ArrayList<Integer> queue = new ArrayList<>();
        int[] history = new int[SLOTS + 1];
        int posted = 0, settled = 0;
        for (int key = 1; key <= SLOTS; key++) {
            Tx t = s.slots[key];
            if (!t.kind.equals("CA")) continue;
            Tx source = s.slots[t.ref];
            require(source.kind.equals("AU") && source.ac == t.ac && source.mc == t.mc
                    && t.seq > source.seq && t.seq <= s.step && t.day >= source.day
                    && t.day < source.expiry && t.day <= s.day && t.amount > 0
                    && t.amount <= source.amount && t.fee <= source.fee, "BSRC");
            switch (t.state) {
                case "QU" -> {
                    queue.add(key);
                    require(t.ordinal == 0 && t.endStep == 0 && t.endDay == 0
                            && t.endCode == 0 && t.endSerial == 0, "BORD");
                }
                case "PO", "RJ" -> {
                    if (t.state.equals("PO")) posted++;
                    settled++;
                    require(t.ordinal >= 1 && t.ordinal <= s.ordinal && history[t.ordinal] == 0
                            && t.endStep > t.seq && t.endStep <= s.step && t.endDay >= t.day
                            && t.endDay <= s.day, "BORD");
                    history[t.ordinal] = key;
                }
                default -> throw new Rejected("BQUE");
            }
        }
        require(queue.size() == s.pending && posted == s.posted && settled == s.ordinal, "BQUE");
        for (int i = 2; i <= settled; i++) {
            Tx before = s.slots[history[i - 1]];
            Tx after = s.slots[history[i]];
            require(after.endStep >= before.endStep && after.endDay >= before.endDay, "BORD");
            if (before.endStep == after.endStep) {
                require(before.state.equals("PO") && after.state.equals("PO")
                        && before.endDay == after.endDay && before.endSerial == after.endSerial
                        && history[i - 1] < history[i], "BORD");
            }
        }
        if (s.stop != 0) require(!queue.isEmpty() && queue.get(0) == s.stop, "BCHK");
        if (q.op.equals("BP") && q.mode == 'F') require(queue.contains(q.slot), "BSTP");
        return queue;
    }

    private void verifyWallet(int key, String error) {
        verifyFunding(key, error);
        Account a = s.accounts[key];
        long held = 0, spend = 0;
        for (Tx t : s.slots) {
            if (t.ac != key) continue;
            if (t.kind.equals("AU") && t.active()) held += t.left + t.reserve;
            if (t.kind.equals("CA") && t.day == s.day && !t.state.equals("RJ")) spend += t.amount;
        }
        require(held == a.held && spend == a.spend, error);
    }

    private void verifyMerchant(int key, String error) {
        Merchant m = s.merchants[key];
        long queued = 0, gross = 0, realized = 0, withheld = 0, sales = 0, returns = 0;
        int items = 0;
        for (Tx t : s.slots) {
            if (t.mc != key) continue;
            if (t.is("CA", "QU")) queued += t.amount;
            if (t.is("CA", "PO")) {
                gross += t.amount;
                realized += t.back;
                withheld += t.open;
                if (t.endDay == s.day) {
                    items++;
                    sales += t.amount;
                }
            }
            if ((t.kind.equals("RF") && t.day == s.day)
                    || (t.is("DS", "AC") && t.endDay == s.day)) returns += t.amount;
        }
        require(queued == m.pending && gross == m.gross && realized == m.back
                && gross - realized == m.book && m.book - withheld == m.pay
                && items == m.items && sales == m.sales && returns == m.returns, error);
    }

    private void postBatch(ArrayList<Integer> queue) {
        if (queue.isEmpty()) {
            r.finish("BEMP", 'S');
            return;
        }
        // Queue order is frozen before the first retirement. An interruption
        // commits just the prefix and leaves the named capture at the head.
        for (int key : queue) {
            if (q.mode == 'F' && key == q.slot) {
                s.stop = key;
                r.finish("BINT", 'I');
                return;
            }
            retire(s.slots[key]);
        }
        s.stop = 0;
        r.finish(q.mode == 'R' ? "BRES" : "BPOS", 'C');
    }

    private void retire(Tx t) {
        Merchant m = s.merchants[t.mc];
        require(t.is("CA", "QU") && s.pending > 0 && s.ordinal < SLOTS
                && m.pending >= t.amount, "BQUE");
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        r.include(t);
        if (q.op.equals("RJ")) {
            close(t, "RJ");
            r.audit = m.pending;
        } else {
            close(t, "PO");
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

    private void rejectCapture() {
        verifyWallet(q.ac, "BWAL");
        Tx t = s.slots[q.ref];
        Account a = s.accounts[q.ac];
        long credit = t.amount + t.fee;
        require(a.free + credit <= MAX_BALANCE && (t.day != s.day || a.spend >= t.amount), "BWAL");
        retire(t);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        r.finish("BREJ", 'C');
    }

    private void reconcile() {
        if (q.code == 1) {
            dailyTotals(q.mc);
        } else {
            for (Tx t : s.slots) {
                if (t.mc != q.mc) continue;
                if (q.code == 0 && t.is("CA", "PO")) {
                    r.include(t);
                } else if (q.code == 2 && t.is("CA", "QU")) {
                    r.include(t);
                    if (t.day < s.day) r.audit += t.amount;
                } else if (q.code == 3 && t.is("CA", "RJ")) {
                    r.include(t);
                    if (t.day == t.endDay) r.audit += t.amount;
                } else if (q.code == 4 && t.is("DS", "OP")) {
                    r.count++;
                    r.base += t.amount;
                    if (t.day < s.day) r.audit += t.amount;
                }
            }
            switch (q.code) {
                case 0 -> {
                    r.net = s.merchants[q.mc].book;
                    r.audit = s.merchants[q.mc].pay;
                }
                case 2, 3 -> r.net = r.base + r.fees;
                case 4 -> r.net = -r.base;
            }
        }
        r.finish("BREC", 'S');
    }

    private void dailyTotals(int merchant) {
        long returns = 0;
        for (int key = 1; key <= MERCHANTS; key++) {
            if (merchant != 0 && merchant != key) continue;
            Merchant m = s.merchants[key];
            r.count += m.items;
            r.base += m.sales;
            returns += m.returns;
        }
        r.net = r.base - returns;
        for (Tx t : s.slots) {
            if (t.is("CA", "PO") && t.endDay == s.day && (merchant == 0 || t.mc == merchant)) {
                r.fees += t.fee;
                if (merchant != 0 && t.day < s.day) r.audit += t.amount;
            }
        }
    }

    private void closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) verifyWallet(i, "BWAL");
        dailyTotals(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.clearDaily();
        }
        for (Account a : s.accounts) a.clearDaily();
        s.day = q.day;
        r.finish("BDAY", 'C');
    }

    // Adjustments and account history

    private record Remainder(long principal, long fee) {}
    private record Claims(long available, int openCount, boolean reasonBlocked) {}

    private Remainder traceHold(int key, String error) {
        require(key >= 1 && key <= SLOTS, error);
        Tx hold = s.slots[key];
        require(hold.kind.equals("AU") && hold.ref == 0 && hold.seq > 0
                && hold.seq <= s.step && hold.amount > 0 && hold.day <= s.day
                && s.accounts[hold.ac].tier != 0 && s.merchants[hold.mc].category != 0, error);
        long principal = hold.amount, fee = hold.fee;
        int last = 0;
        for (Tx t : s.slots) {
            if (!t.kind.equals("CA") || t.ref != key) continue;
            require(t.ac == hold.ac && t.mc == hold.mc && t.seq > hold.seq && t.seq <= s.step
                    && t.day >= hold.day && t.day < hold.expiry && t.amount > 0
                    && t.amount <= principal && t.fee <= fee, error);
            principal -= t.amount;
            fee -= t.fee;
            last = Math.max(last, t.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> require(principal > 0 && principal == hold.left
                    && fee == hold.reserve && hold.endStep == 0 && (last == 0) == hold.state.equals("OP"),
                    error);
            case "CL" -> require(principal == 0 && fee == 0 && last == hold.endStep, error);
            case "EX", "VO" -> require(principal > 0 && last < hold.endStep
                    && hold.endStep > hold.seq && hold.endStep <= s.step, error);
            default -> throw new Rejected(error);
        }
        return new Remainder(principal, fee);
    }

    private Claims verifyClaims(int capture, String error) {
        Tx sale = s.slots[capture];
        long realized = 0, disputed = 0;
        int openCount = 0;
        boolean reasonBlocked = false;
        for (Tx t : s.slots) {
            if (t.vacant() || t.ref != capture) continue;
            require(sale.state.equals("PO") && t.ac == sale.ac && t.mc == sale.mc
                    && t.day >= sale.endDay && t.day <= s.day && t.seq > sale.endStep
                    && t.seq <= s.step && t.amount > 0 && t.amount <= sale.amount && t.fee == 0, error);
            if (t.kind.equals("RF")) {
                require(t.state.equals("OK") && t.endStep == 0, error);
                realized += t.amount;
            } else {
                require(t.kind.equals("DS"), error);
                if (t.state.equals("OP")) {
                    require(t.endStep == 0 && t.endDay == 0, error);
                    openCount++;
                    disputed += t.amount;
                    if (t.code == q.code) reasonBlocked = true;
                } else {
                    require(t.endStep > t.seq && t.endStep <= s.step
                            && t.endDay >= t.day && t.endDay <= s.day, error);
                    if (t.state.equals("AC")) {
                        realized += t.amount;
                    } else {
                        require(t.state.equals("MC"), error);
                        if (t.code == q.code) reasonBlocked = true;
                    }
                }
            }
        }
        require(realized == sale.back && disputed == sale.open && realized + disputed <= sale.amount,
                error);
        return new Claims(sale.amount - realized - disputed, openCount, reasonBlocked);
    }

    private void aftercare() {
        require(q.ac != 0, "DARG");
        switch (q.op) {
            case "ST" -> {
                require(q.mc == 0 && q.slot == 0 && q.ref == 0 && q.amount == 0, "DARG");
                require(q.code <= 3, "DOPT");
            }
            case "RV" -> {
                require(q.slot == 0 && q.amount == 0, "DARG");
                require(q.code == 1 || q.code == 2, "DOPT");
            }
            case "RF", "DS" -> {
                require(q.slot != 0 && q.amount > 0, "DARG");
                require(q.code <= 2, "DOPT");
            }
        }
        require(s.accounts[q.ac].tier != 0, "DACC");
        if (q.op.equals("ST")) {
            verifyWallet(q.ac, "DLED");
            statement();
            return;
        }
        require(q.mc != 0 && q.ref != 0, "DARG");
        Merchant m = s.merchants[q.mc];
        require(m.category != 0, "DMRC");
        if (q.slot != 0) require(s.slots[q.slot].vacant(), "DUSE");

        int key = q.ref;
        if (q.op.equals("RV")) {
            Tx dispute = s.slots[q.ref];
            require(dispute.kind.equals("DS"), "DREF");
            require(dispute.ac == q.ac && dispute.mc == q.mc, "DOWN");
            require(dispute.state.equals("OP"), "DONE");
            key = dispute.ref;
        }
        require(key >= 1 && key <= SLOTS, "DREF");
        Tx sale = s.slots[key];
        require(sale.kind.equals("CA"), "DREF");
        require(sale.ac == q.ac && sale.mc == q.mc, "DOWN");
        require(sale.state.equals("PO"), "DPOS");
        require(sale.ordinal > 0 && sale.ordinal <= s.ordinal
                && sale.endStep > sale.seq && sale.endStep <= s.step
                && sale.endDay >= sale.day && sale.endDay <= s.day, "DLED");
        Tx hold = s.slots[sale.ref];
        require(hold.kind.equals("AU") && hold.ac == q.ac, "DLED");
        require(hold.mc == q.mc, "DOWN");
        traceHold(sale.ref, "DLED");
        verifyWallet(q.ac, "DLED");
        verifyMerchant(q.mc, "DLED");
        Claims claims = verifyClaims(key, "DLED");
        // Once the balance has been verified, even a refusal reports it.
        r.audit = claims.available;
        if (q.op.equals("RV")) resolve(sale, m, claims);
        else adjust(sale, m, claims);
    }

    private void adjust(Tx sale, Merchant m, Claims claims) {
        boolean dispute = q.op.equals("DS");
        int window = pick(sale.policy, 14, 21, 30, 45) + pick(m.category, 0, 0, 7, -7);
        if (dispute) window += 14;
        if (q.code == 1) window = dispute ? 7 : 1;
        if (q.code == 2) window += 14;
        require(s.day - sale.endDay <= window, "DTIM");

        if (dispute) {
            require(!claims.reasonBlocked, "DCON");
            if (claims.openCount > 0) {
                require(s.policy != 1 && m.category != 4 && q.code != 1, "DCON");
            }
        } else if (q.code == 1) {
            require(claims.openCount == 0, "DCON");
        }
        require(q.amount <= claims.available && q.amount <= m.pay, "DAMT");
        if (q.code == 1) require(q.amount == (dispute ? sale.amount : claims.available), "DFUL");

        insert(dispute ? "OP" : "OK", 0);
        r.count = 1;
        r.base = q.amount;
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            r.finish("DOPN", 'C');
        } else {
            credit(sale, m, claims);
            r.finish("DRFD", 'C');
        }
    }

    private void resolve(Tx sale, Merchant m, Claims claims) {
        Tx dispute = s.slots[q.ref];
        if (q.code == 2) {
            int window = pick(dispute.policy, 5, 7, 14, 14);
            if (m.category == 3) window += 3;
            require(s.day - dispute.day <= window, "DLAT");
        }
        require(dispute.amount <= sale.open && m.pay + dispute.amount <= m.book, "DLED");
        r.count = 1;
        r.base = dispute.amount;
        sale.open -= dispute.amount;
        if (q.code == 1) {
            close(dispute, "AC");
            credit(sale, m, claims);
            r.finish("DCRD", 'C');
        } else {
            close(dispute, "MC");
            m.pay += dispute.amount;
            r.audit += dispute.amount;
            r.finish("DREL", 'C');
        }
    }

    private void credit(Tx sale, Merchant m, Claims claims) {
        Account a = s.accounts[q.ac];
        if (m.pay + r.base > m.book || sale.open + sale.back + r.base > sale.amount
                || a.free + r.base > MAX_BALANCE || m.back + r.base > MAX_BALANCE
                || m.returns + r.base > MAX_BALANCE) {
            r.audit = claims.available;
            throw new Rejected("DLED");
        }
        // The payable was reduced when the refund or dispute was created.
        m.book -= r.base;
        sale.back += r.base;
        m.back += r.base;
        m.returns += r.base;
        a.free += r.base;
        r.net = r.base;
    }

    private record Event(int step, boolean closing, int slot, int day) {}
    private record Movement(long base, long fees) {}

    private void statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int key = 1; key <= SLOTS; key++) {
            Tx t = s.slots[key];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            require(t.seq > 0 && t.seq <= s.step && t.day > 0 && t.day <= s.day, "DLED");
            events.add(new Event(t.seq, false, key, t.day));
            if (t.endStep != 0) {
                require(t.endStep > t.seq && t.endStep <= s.step && t.endDay >= t.day
                        && t.endDay <= s.day, "DLED");
                events.add(new Event(t.endStep, true, key, t.endDay));
            }
        }
        // Creations precede closures at the same commit. Sweep and batch
        // events sharing that commit retain their ascending slot order.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.closing ? 1 : 0)
                .thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifeNet = 0, lifeLow = 0, periodHigh = 0, worstDrop = 0;
        for (Event e : events) {
            require(e.day >= lastDay, "DLED");
            lastDay = e.day;
            Movement movement = movement(e);
            lifeNet += movement.base - movement.fees;
            lifeLow = Math.min(lifeLow, lifeNet);
            if (e.day >= firstDay) {
                r.count++;
                r.base += movement.base;
                r.fees += movement.fees;
                r.net = r.base - r.fees;
                periodHigh = Math.max(periodHigh, r.net);
                worstDrop = Math.max(worstDrop, periodHigh - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifeNet;
        require(opening >= 10000 && opening <= 300000 && opening + lifeLow >= 0, "DLED");
        r.audit = worstDrop;
        r.finish("DSTT", 'S');
    }

    private Movement movement(Event e) {
        Tx t = s.slots[e.slot];
        if (!e.closing) {
            return switch (t.kind) {
                case "LD" -> new Movement(t.amount, t.fee);
                case "WD", "AU" -> new Movement(-t.amount, t.fee);
                case "TR" -> t.ac == q.ac ? new Movement(-t.amount, t.fee) : new Movement(t.amount, 0);
                case "RF" -> new Movement(t.amount, 0);
                case "CA", "DS" -> new Movement(0, 0);
                default -> throw new Rejected("DLED");
            };
        }
        if (t.is("AU", "VO") || t.is("AU", "EX")) {
            Remainder released = traceHold(e.slot, "DLED");
            return new Movement(released.principal, -released.fee);
        }
        if (t.is("CA", "RJ")) return new Movement(t.amount, -t.fee);
        if (t.is("DS", "AC")) return new Movement(t.amount, 0);
        require(t.is("AU", "CL") || t.is("CA", "PO") || t.is("DS", "MC"), "DLED");
        return new Movement(0, 0);
    }
}
