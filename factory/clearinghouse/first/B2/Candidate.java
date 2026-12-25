import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.StringTokenizer;

public class Candidate {
    private static final int ACCOUNTS = 8;
    private static final int MERCHANTS = 6;
    private static final int SLOTS = 40;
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
        char flag = 'C';
        int count;
        long base, fees, net, audit;

        String unchanged(String status) {
            flag = 'S';
            return status;
        }

        void include(long amount, long fee) {
            count++;
            base += amount;
            fees += fee;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void clearDay() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void clearDay() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Tx {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy;
        long limit, amount, fee;
        int expiry;
        long left, reserved, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean empty() {
            return kind.equals("00");
        }

        boolean active() {
            return state.equals("OP") || state.equals("PT");
        }

        boolean is(String type, String status) {
            return kind.equals(type) && state.equals(status);
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }
    }

    // A checkpoint is a version tag followed by comma-separated ASCII scalars.
    // Each numeric field contributes once to the durable summary as it is saved.
    private static final class Image {
        final StringBuilder data = new StringBuilder("CH1");
        long sum;

        void numbers(long... fields) {
            for (long n : fields) {
                data.append(',').append(n);
                sum += n;
            }
        }

        long summary() {
            return sum % 1_000_000_000L;
        }
    }

    private static final class Reader {
        final StringTokenizer fields;

        Reader(String image) {
            fields = new StringTokenizer(image, ",");
            fields.nextToken();
        }

        int number() {
            return Integer.parseInt(fields.nextToken());
        }

        long money() {
            return Long.parseLong(fields.nextToken());
        }
    }

    private static final class State {
        int policy, day, step, pending, posted, stop, ordinal;
        long limit, fMark, aMark, bMark, dMark;
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] tx = new Tx[SLOTS + 1];

        State() {
            // Index zero is an empty row for absent keys in the response.
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) tx[i] = new Tx();
        }

        Image save() {
            Image image = new Image();
            image.numbers(policy, limit, day, step, pending, posted, stop, ordinal,
                    fMark, aMark, bMark, dMark);
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = accounts[i];
                image.numbers(a.tier, a.lock, a.free, a.held, a.load, a.out, a.in, a.spend, a.ops);
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = merchants[i];
                image.numbers(m.category, m.book, m.pay, m.pending, m.gross, m.back,
                        m.sales, m.returns, m.items);
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = tx[i];
                image.data.append(',').append(t.kind);
                if (t.empty()) continue;
                image.data.append(',').append(t.state);
                image.sum += t.active() ? 2 : 1;
                image.numbers(t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy,
                        t.limit, t.amount, t.fee, t.expiry, t.left, t.reserved, t.back, t.open,
                        t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
            }
            return image;
        }

        static State restore(String image) {
            Reader input = new Reader(image);
            State s = new State();
            s.policy = input.number();
            s.limit = input.money();
            s.day = input.number();
            s.step = input.number();
            s.pending = input.number();
            s.posted = input.number();
            s.stop = input.number();
            s.ordinal = input.number();
            s.fMark = input.money();
            s.aMark = input.money();
            s.bMark = input.money();
            s.dMark = input.money();
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = s.accounts[i];
                a.tier = input.number();
                a.lock = input.number();
                a.free = input.money();
                a.held = input.money();
                a.load = input.money();
                a.out = input.money();
                a.in = input.money();
                a.spend = input.money();
                a.ops = input.number();
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = s.merchants[i];
                m.category = input.number();
                m.book = input.money();
                m.pay = input.money();
                m.pending = input.money();
                m.gross = input.money();
                m.back = input.money();
                m.sales = input.money();
                m.returns = input.money();
                m.items = input.number();
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = s.tx[i];
                t.kind = input.fields.nextToken();
                if (t.empty()) continue;
                t.state = input.fields.nextToken();
                t.seq = input.number();
                t.day = input.number();
                t.serial = input.number();
                t.ac = input.number();
                t.mc = input.number();
                t.ref = input.number();
                t.code = input.number();
                t.policy = input.number();
                t.limit = input.money();
                t.amount = input.money();
                t.fee = input.money();
                t.expiry = input.number();
                t.left = input.money();
                t.reserved = input.money();
                t.back = input.money();
                t.open = input.money();
                t.endDay = input.number();
                t.endSerial = input.number();
                t.endCode = input.number();
                t.endStep = input.number();
                t.ordinal = input.number();
            }
            return s;
        }
    }

    private State s = new State();
    private Image durable = s.save();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = in.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s = State.restore(line.substring(1));
            desk.durable = desk.s.save();
            line = in.readLine();
        }
        while (line != null && !line.equals(".")) {
            if (line.equals("!")) {
                out.write(desk.durable.data.toString());
                out.write('\n');
                out.flush();
                return;
            }
            out.write(desk.process(Request.parse(line)));
            out.write('\n');
            out.flush();
            line = in.readLine();
        }
    }

    private static final class Rejection extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Rejection(String status) {
            super(status, null, false, false);
        }
    }

    private static void require(boolean condition, String status) {
        if (!condition) throw new Rejection(status);
    }

    private String process(Request request) {
        q = request;
        r = new Result();
        String status;
        try {
            status = dispatch();
        } catch (Rejection error) {
            status = error.getMessage();
            r.flag = 'E';
            r.count = 0;
            r.base = r.fees = r.net = 0;
        }
        if (r.flag == 'C' && q.mode == 'F') {
            r.flag = 'U';
            status = "KUND";
        }
        // Only the business state rolls back. Attempted figures and audit
        // remain available to the reply, including an audit on rejection.
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            durable = s.save();
        } else {
            s = State.restore(durable.data.toString());
        }
        return response(status);
    }

    private String dispatch() {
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
                case "QA", "QM", "QT", "RC", "ST" -> { }
                default -> throw new Rejection("KBSY");
            }
        }
        return switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> query();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> throw new Rejection("KUNK");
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

    private boolean hasAccount(int key) {
        return accountKey(key) && s.accounts[key].tier != 0;
    }

    private boolean hasMerchant(int key) {
        return merchantKey(key) && s.merchants[key].category != 0;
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
        s.tx[q.slot] = t;
        return t;
    }

    private void finish(Tx t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    private static long stamp(int step, int day, int serial) {
        return step * 1_000_000L + day * 1000L + serial;
    }

    private String seed() {
        require(q.slot == 0 && q.ref == 0, "KARG");
        require(q.code >= 1 && q.code <= 4, "KCOD");
        String status;
        if (q.op.equals("CF")) {
            require(q.ac == 0 && q.mc == 0, "KARG");
            require(q.amount >= 20_000 && q.amount <= 300_000, "KAMT");
            if (q.code == s.policy && q.amount == s.limit) return r.unchanged("KCFG");
            s.policy = q.code;
            s.limit = q.amount;
            s.day = q.day;
            status = "KCFG";
        } else if (q.op.equals("OA")) {
            require(accountKey(q.ac) && q.mc == 0, "KARG");
            require(q.amount >= 10_000 && q.amount <= 300_000, "KAMT");
            Account a = s.accounts[q.ac];
            require(a.tier == 0, "KDUP");
            a.tier = q.code;
            a.free = r.net = q.amount;
            status = "KACT";
        } else {
            require(merchantKey(q.mc) && q.ac == 0, "KARG");
            require(q.amount == 0, "KAMT");
            Merchant m = s.merchants[q.mc];
            require(m.category == 0, "KDUP");
            m.category = q.code;
            status = "KMER";
        }
        r.include(q.amount, 0);
        r.audit = stamp(s.step + 1, q.day, q.serial);
        return status;
    }

    private String query() {
        require(q.ref == 0 && q.amount == 0 && q.code == 0, "KARG");
        switch (q.op) {
            case "QA" -> {
                require(accountKey(q.ac) && q.mc == 0 && q.slot == 0, "KARG");
                Account a = s.accounts[q.ac];
                require(a.tier != 0, "KMIS");
                r.count = a.ops;
                r.base = a.load + a.in;
                for (Tx t : s.tx) {
                    if (t.ac == q.ac && t.day == s.day && t.funding()) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
                r.audit = s.fMark;
            }
            case "QM" -> {
                require(merchantKey(q.mc) && q.ac == 0 && q.slot == 0, "KARG");
                require(hasMerchant(q.mc), "KMIS");
                dailySales(q.mc);
                r.audit = s.bMark;
            }
            case "QT" -> {
                require(slotKey(q.slot) && q.ac == 0 && q.mc == 0, "KARG");
                Tx t = s.tx[q.slot];
                require(!t.empty(), "KMIS");
                r.include(t.amount, t.fee);
                r.audit = stamp(t.seq, t.day, t.serial);
            }
        }
        return r.unchanged("KGET");
    }

    private static final class Fields {
        final StringBuilder line = new StringBuilder(249);

        void text(String value) {
            if (line.length() != 0) line.append('|');
            line.append(value);
        }

        void number(long value, int width) {
            line.append('|');
            digits(value, width);
        }

        void signed(long value) {
            line.append('|').append(value < 0 ? '-' : '+');
            digits(Math.abs(value), 11);
        }

        private void digits(long value, int width) {
            String digits = Long.toString(value);
            line.append("00000000000", 0, width - digits.length()).append(digits);
        }
    }

    private String response(String status) {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Tx t = s.tx[slotKey(slot) ? slot : 0];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[hasAccount(ac) ? ac : 0];
        Merchant m = s.merchants[hasMerchant(mc) ? mc : 0];
        Fields f = new Fields();
        f.text(status);
        f.text(q.op);
        f.number(q.serial, 3);
        f.text(String.valueOf(r.flag));
        f.number(s.policy, 2);
        f.number(s.day, 3);
        f.number(s.limit, 6);
        f.number(ac, 2);
        f.number(a.tier, 2);
        f.number(a.lock, 2);
        f.number(a.free, 10);
        f.number(a.held, 10);
        f.number(a.spend, 10);
        f.number(mc, 2);
        f.number(m.category, 2);
        f.number(m.book, 10);
        f.number(m.pay, 10);
        f.number(m.pending, 10);
        f.number(slot, 2);
        f.text(t.kind);
        f.text(t.state);
        f.number(t.ref, 2);
        f.number(t.amount, 6);
        f.number(t.fee, 6);
        f.number(t.left, 6);
        f.number(t.reserved, 6);
        f.number(t.back, 6);
        f.number(t.open, 6);
        f.number(t.expiry, 3);
        f.number(t.endDay, 3);
        f.number(t.ordinal, 2);
        f.number(s.stop, 2);
        f.number(s.pending, 2);
        f.number(s.posted, 2);
        f.number(r.count, 3);
        f.signed(r.base);
        f.signed(r.fees);
        f.signed(r.net);
        f.number(r.audit, 9);
        f.number(s.step, 3);
        f.number(durable.summary(), 9);
        return f.line.toString();
    }

    // All pricing and limit tables have one-based keys.
    private static int lookup(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private long percent(int rate) {
        return s.limit * rate / 100;
    }

    // Rebuild daily wallet activity from occupied slots. Returned capture
    // principal does not change spend unless the capture itself was rejected.
    private int checkWallet(int key, String error) {
        Account a = s.accounts[key];
        long loads = 0, outgoing = 0, incoming = 0, held = 0, spend = 0;
        int initiated = 0, withdrawals = 0;
        for (Tx t : s.tx) {
            if (t.ac == key && t.kind.equals("AU") && t.active()) held += t.left + t.reserved;
            if (t.day != s.day) continue;
            if (t.ac == key && t.kind.equals("CA") && !t.state.equals("RJ")) spend += t.amount;
            if (!t.funding()) continue;
            boolean receiving = t.kind.equals("TR") && t.code == key;
            if (t.ac != key && !receiving) continue;
            require(t.state.equals("OK") && t.amount > 0 && t.ref == 0 && t.mc == 0
                    && t.seq > 0 && t.seq <= s.step, error);
            if (receiving) {
                incoming += t.amount;
            } else {
                initiated++;
                if (t.kind.equals("LD")) loads += t.amount;
                else outgoing += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        require(a.load == loads && a.out == outgoing && a.in == incoming && a.ops == initiated, error);
        require(a.held == held && a.spend == spend, error);
        return withdrawals;
    }

    private String funding() {
        require(q.mc == 0 && q.ref == 0, "FARG");
        require(accountKey(q.ac), "FACC");
        Account a = s.accounts[q.ac];
        if (q.op.equals("LK")) {
            require(q.slot == 0 && q.amount == 0, "FARG");
            require(q.code <= 2, "FOPT");
            require(a.tier != 0, "FACC");
            r.audit = a.ops;
            if (a.lock == q.code) return r.unchanged("FSAM");
            a.lock = q.code;
            r.count = 1;
            return "FLCK";
        }

        boolean transfer = q.op.equals("TR");
        boolean load = q.op.equals("LD");
        if (transfer) {
            require(accountKey(q.code), "FREC");
            require(q.code != q.ac, "FSLF");
        } else {
            require(q.code <= 1, "FOPT");
        }
        require(q.amount > 0 && q.amount <= 400_000, "FAMT");
        require(slotKey(q.slot), "FKEY");
        require(s.tx[q.slot].empty(), "FDUP");
        require(a.tier != 0, "FACC");
        Account recipient = transfer ? s.accounts[q.code] : a;
        if (transfer) require(recipient.tier != 0, "FREC");
        require(a.lock == 0 || (a.lock == 1 && load), "FBLK");
        if (transfer) require(recipient.lock < 2, "FFRZ");

        int withdrawals = checkWallet(q.ac, "FLED");
        int maxOps = lookup(a.tier, 5, 8, 12, 18) + lookup(s.policy, 0, 0, 2, -1);
        require(a.ops < maxOps, "FOPS");
        if (load) {
            int rate = lookup(a.tier, 100, 125, 150, 200) + lookup(s.policy, 0, 20, 0, -15);
            require(a.load + q.amount <= percent(rate), "FLIM");
        } else {
            int rate = lookup(a.tier, 75, 100, 125, 150) + lookup(s.policy, 0, 0, 25, -15);
            require(a.out + q.amount <= percent(rate), "FOUT");
        }
        if (transfer) {
            checkWallet(q.code, "FLED");
            int rate = lookup(recipient.tier, 75, 100, 125, 175) + lookup(s.policy, 0, 0, 25, -15);
            require(recipient.in + q.amount <= percent(rate), "FRCV");
        }
        if (transfer || load) {
            int rate = lookup(recipient.tier, 125, 160, 200, 250) + lookup(s.policy, 0, 20, 25, -15);
            require(recipient.in + recipient.load + q.amount <= percent(rate), "FINC");
        }

        long fee = switch (q.op) {
            case "LD" -> loadFee(a);
            case "WD" -> withdrawalFee(a, withdrawals);
            default -> transferFee(a, recipient);
        };
        if (load) {
            require(q.amount > fee, "FNET");
            r.net = q.amount - fee;
        } else {
            require(a.free >= q.amount + fee, "FBAL");
            r.net = -q.amount - fee;
        }
        require(a.free + r.net >= 0 && a.free + r.net <= MAX_BALANCE, "FRNG");
        if (transfer) require(recipient.free + q.amount <= MAX_BALANCE, "FRNG");

        long priorFree = a.free, priorReceipt = recipient.free;
        long priorOut = a.out, priorIn = recipient.in;
        Tx t = insert("OK", fee);
        a.free += r.net;
        a.ops++;
        r.include(q.amount, fee);
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
            return "FLOD";
        }
        a.out += q.amount;
        if (transfer) {
            recipient.free += q.amount;
            recipient.in += q.amount;
            require(a.free + t.amount + t.fee == priorFree
                    && recipient.free - t.amount == priorReceipt
                    && a.out - t.amount == priorOut && recipient.in - t.amount == priorIn, "FCHK");
        }
        r.audit = a.out;
        return transfer ? "FXFR" : "FWDR";
    }

    // Raw funding charges are ten-thousandths of a cent. Express service
    // rounds up to a nickel. Standard service rounds cent ties to even.
    private long fundingFee(long raw, int minimum, int maximum) {
        require(raw >= 0 && minimum >= 0 && minimum <= maximum && maximum <= 999_999, "FFEE");
        long fee;
        if (!q.op.equals("TR") && q.code == 1) {
            fee = ((raw + 49_999) / 50_000) * 5;
        } else {
            fee = raw / 10_000;
            long fraction = raw % 10_000;
            if (fraction > 5000 || (fraction == 5000 && fee % 2 == 1)) fee++;
        }
        return Math.min(maximum, Math.max(fee, minimum));
    }

    private long loadFee(Account a) {
        int rate = lookup(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int day = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((day == 1 || day == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200_000 + q.amount * 10, 25, 1700);
        return fundingFee(raw, billable > 0 ? 2 : 0, 950);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = lookup(a.tier, 85, 70, 55, 40);
        int band = lookup(a.tier, 10_000, 20_000, 35_000, 50_000);
        int service = lookup(s.policy, 30, 50, 15, 70);
        if (weekend()) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10_000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return q.code == 1 ? fundingFee(raw, 75, 2500) : fundingFee(raw, 10, 1800);
    }

    private long transferFee(Account sender, Account recipient) {
        long sent = 0, received = 0;
        Tx latest = null;
        for (Tx t : s.tx) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (latest == null || t.seq > latest.seq) latest = t;
        }
        int tier = Math.min(sender.tier, recipient.tier);
        int pairRate = lookup(tier, 60, 80, 100, 125) + lookup(s.policy, 0, 0, 15, -10);
        require(sent + q.amount <= percent(pairRate), "FPRL");

        // The return limit applies to all newly matched principal. The
        // reduced charge covers only the part matching the latest transfer.
        long discounted = 0;
        if (received > sent) {
            long offset = Math.min(received - sent, q.amount);
            require(sent + offset <= percent(lookup(s.policy, 30, 25, 50, 15)), "FREV");
            if (latest != null && latest.ac == q.code && latest.code == q.ac) {
                discounted = Math.min(offset, latest.amount);
            }
        }
        int rate = lookup(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + recipient.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30_000) * 10
                + discounted * 5 + (sent > 0 ? 80_000 : 0);
        return fundingFee(raw, 1, 900);
    }

    private String purchase() {
        boolean authorize = q.op.equals("AU");
        boolean capture = q.op.equals("CA");
        if (authorize || capture) {
            if (authorize) require(q.ref == 0, "AARG");
            require(q.code <= (authorize ? 2 : 1), "AOPT");
            require(q.amount != 0, "AAMT");
            require(slotKey(q.slot), "ASLT");
        } else {
            require(q.slot == 0 && q.amount == 0 && q.code == 0, "AARG");
            if (q.op.equals("EX")) {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0, "AARG");
                return sweep();
            }
        }
        require(hasAccount(q.ac), "AACC");
        require(hasMerchant(q.mc), "AMER");
        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        if (authorize) require(a.lock == 0, "ALCK");
        if (authorize || capture) require(s.tx[q.slot].empty(), "ADUP");
        if (authorize) {
            placeHold(a, m.category);
        } else {
            require(slotKey(q.ref) && s.tx[q.ref].kind.equals("AU"), "AREF");
            Tx parent = s.tx[q.ref];
            require(parent.ac == q.ac && parent.mc == q.mc, "AOWN");
            require(parent.active(), "ADON");
            if (parent.state.equals("OP")) {
                require(parent.left == parent.amount && parent.reserved == parent.fee, "ABAL");
            } else {
                require(parent.left < parent.amount, "ABAL");
            }
            require(q.day < parent.expiry, "ALAT");
            if (capture) {
                require(q.amount <= parent.left, "AOVR");
                require(q.code != 1 || q.amount == parent.left, "AFUL");
                captureHold(a, m, parent);
            } else {
                release(parent);
            }
        }
        r.audit = a.held;
        return authorize ? "AHLD" : capture ? "ACAP" : "AVOI";
    }

    private long purchaseLimit(Account a) {
        return percent(lookup(a.tier, 100, 150, 200, 300));
    }

    private void placeHold(Account a, int category) {
        int count = 0;
        long principal = 0, reserved = 0;
        for (Tx t : s.tx) {
            if (!t.kind.equals("AU") || t.ac != q.ac) continue;
            if (t.active()) {
                require(t.left > 0 && t.left <= t.amount && t.reserved <= t.fee, "ABAL");
                count++;
                principal += t.left;
                reserved += t.reserved;
            } else {
                require(t.left == 0 && t.reserved == 0, "ABAL");
            }
        }
        require(principal + reserved == a.held, "ABAL");
        require(q.amount <= s.limit, "ALIM");
        require(count < lookup(a.tier, 3, 5, 7, 10), "ACNT");
        require(principal + q.amount <= purchaseLimit(a), "ARSK");
        int expiry = expiryDay(category);
        long fee = holdFee(category);
        long total = q.amount + fee;
        require(a.free >= total, "AFND");
        Tx hold = insert("OP", fee);
        hold.expiry = expiry;
        hold.left = hold.amount;
        hold.reserved = fee;
        a.free -= total;
        a.held += total;
        require(a.held <= MAX_BALANCE, "ABAL");
        r.include(q.amount, fee);
        r.net = -total;
    }

    private int expiryDay(int category) {
        if (q.code == 1) return q.day + 1;
        require(q.code != 2 || category >= 3, "AOPT");
        int days = lookup(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> days = Math.min(days, 3);
            case 3 -> days = Math.max(days, 4);
            case 4 -> days++;
        }
        if (q.code == 2) days += lookup(s.policy, 3, 2, 5, 7);
        return q.day + days;
    }

    private long holdFee(int category) {
        int rate = switch (s.policy) {
            case 1 -> lookup(category, 65, 85, 120, 140);
            case 2 -> lookup(category, 75, 120, 150, 175);
            case 3 -> lookup(category, 40, 60, 95, 130);
            case 4 -> lookup(category, 90, 100, 135, 125);
            default -> throw new Rejection("AARG");
        };
        long fee = (q.amount * rate + 5000) / 10_000;
        fee = Math.max(fee, lookup(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += lookup(s.policy, 25, 15, 40, 30);
        return Math.min(fee, lookup(s.policy, 1800, 2400, 1200, 3000));
    }

    private void captureHold(Account a, Merchant m, Tx parent) {
        int queued = 0;
        long due = 0, spent = 0;
        for (Tx t : s.tx) {
            if (!t.kind.equals("CA") || t.state.equals("RJ")) continue;
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) due += t.amount;
            } else {
                require(t.state.equals("PO"), "ABAL");
            }
            if (t.day == q.day && t.ac == q.ac) spent += t.amount;
        }
        require(queued == s.pending && due == m.pending && spent == a.spend, "ABAL");
        require(a.spend + q.amount <= purchaseLimit(a), "ADAY");

        // Prorate the cumulative amount, so a sequence of partial captures
        // cannot lose a cent each time. All captures consume their shares.
        Amounts remaining = allocation(q.ref, "ABAL");
        long through = parent.amount - remaining.base + q.amount;
        long priorFee = parent.fee - remaining.fee;
        long fee = through == parent.amount ? remaining.fee
                : parent.fee * through / parent.amount - priorFee;
        draw(parent, q.amount, fee);
        insert("QU", fee);
        m.pending += q.amount;
        s.pending++;
        a.spend += q.amount;
        r.include(q.amount, fee);
    }

    private void draw(Tx hold, long amount, long fee) {
        Account a = s.accounts[hold.ac];
        require(hold.left > 0 && hold.left <= hold.amount && hold.reserved <= hold.fee
                && a.held >= hold.left + hold.reserved, "ABAL");
        require(amount > 0 && amount <= hold.left, "AOVR");
        require(fee >= 0 && fee <= hold.reserved, "ABAL");
        require(amount == hold.left ? fee == hold.reserved : q.op.equals("CA"), "ABAL");
        a.held -= amount + fee;
        hold.left -= amount;
        hold.reserved -= fee;
        if (hold.left > 0) hold.state = "PT";
        else finish(hold, q.op.equals("CA") ? "CL" : q.op);
    }

    private void release(Tx hold) {
        long amount = hold.left, fee = hold.reserved;
        draw(hold, amount, fee);
        Account a = s.accounts[hold.ac];
        a.free += amount + fee;
        require(a.free <= MAX_BALANCE, "ABAL");
        r.include(amount, fee);
        r.net += amount + fee;
    }

    private String sweep() {
        for (Tx t : s.tx) {
            if (t.kind.equals("AU") && t.active() && t.expiry <= q.day) {
                require(hasAccount(t.ac), "AACC");
                require(hasMerchant(t.mc), "AMER");
                release(t);
            }
        }
        for (Account a : s.accounts) r.audit += a.held;
        return r.count == 0 ? r.unchanged("ANIL") : "AEXP";
    }

    private record Amounts(long base, long fee) { }

    // Reconstruct the undrawn portion even after a release zeroed both
    // counters. Statements need this amount on the terminal event.
    private Amounts allocation(int slot, String error) {
        require(slotKey(slot), error);
        Tx h = s.tx[slot];
        require(h.kind.equals("AU") && h.ref == 0 && h.seq > 0 && h.amount > 0, error);
        long base = h.amount, fee = h.fee;
        int last = 0;
        for (Tx child : s.tx) {
            if (!child.kind.equals("CA") || child.ref != slot) continue;
            require(child.ac == h.ac && child.mc == h.mc && child.seq > h.seq && child.seq <= s.step
                    && child.day >= h.day && child.day < h.expiry && child.amount > 0
                    && child.amount <= base && child.fee <= fee, error);
            base -= child.amount;
            fee -= child.fee;
            last = Math.max(last, child.seq);
        }
        switch (h.state) {
            case "OP", "PT" -> {
                require(base == h.left && base > 0 && fee == h.reserved && h.endStep == 0, error);
                require((last == 0) == h.state.equals("OP"), error);
            }
            case "CL" -> require(base == 0 && fee == 0 && last == h.endStep, error);
            case "VO", "EX" -> require(base > 0 && last < h.endStep
                    && h.endStep > h.seq && h.endStep <= s.step, error);
            default -> throw new Rejection(error);
        }
        return new Amounts(base, fee);
    }

    private String settlement() {
        require(q.amount == 0, "BARG");
        switch (q.op) {
            case "BP" -> {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0 && q.code == 0, "BARG");
                if (q.mode == 'F') require(slotKey(q.slot), "BSTP");
                else require(q.slot == 0, "BARG");
            }
            case "RJ" -> {
                require(q.slot == 0, "BARG");
                require(q.code <= 3, "BOPT");
                require(hasAccount(q.ac), "BACC");
                require(hasMerchant(q.mc), "BMER");
                checkReason();
            }
            case "RC" -> {
                require(q.ac == 0 && q.slot == 0 && q.ref == 0, "BARG");
                require(q.code <= 4, "BOPT");
                require(hasMerchant(q.mc), "BMER");
            }
            case "DY" -> require(q.ac == 0 && q.mc == 0 && q.slot == 0
                    && q.ref == 0 && q.code == 0, "BARG");
        }
        ArrayList<Integer> queue = settlementQueue();
        for (int i = 1; i <= SLOTS; i++) {
            if (s.tx[i].kind.equals("AU")) allocation(i, "BSRC");
        }
        for (int i = 1; i <= SLOTS; i++) {
            if (s.tx[i].is("CA", "PO")) claims(i, "BADJ");
        }
        for (int i = 1; i <= MERCHANTS; i++) checkMerchant(i, "BLED");
        return switch (q.op) {
            case "BP" -> postBatch(queue);
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private void checkReason() {
        require(slotKey(q.ref) && s.tx[q.ref].kind.equals("CA"), "BREF");
        Tx t = s.tx[q.ref];
        require(t.ac == q.ac && t.mc == q.mc, "BOWN");
        require(t.state.equals("QU"), "BDON");
        if (q.code == 1) require(t.day == s.day, "BAGE");
        if (q.code == 2) require(t.day < s.day, "BAGE");
        if (q.code == 3) {
            for (Tx earlier : s.tx) {
                if (earlier.kind.equals("CA") && earlier.ref == t.ref && earlier.seq < t.seq
                        && earlier.day == t.day && earlier.amount == t.amount
                        && (earlier.state.equals("QU") || earlier.state.equals("PO"))) return;
            }
            throw new Rejection("BTWN");
        }
    }

    // Freeze and validate the complete queue before any prefix is posted.
    private ArrayList<Integer> settlementQueue() {
        ArrayList<Integer> queue = new ArrayList<>();
        Tx[] settled = new Tx[SLOTS + 1];
        int posted = 0, count = 0;
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (!t.kind.equals("CA")) continue;
            require(slotKey(t.ref) && s.tx[t.ref].kind.equals("AU"), "BSRC");
            Tx h = s.tx[t.ref];
            require(t.ac == h.ac && t.mc == h.mc && t.seq > h.seq && t.seq <= s.step
                    && t.day >= h.day && t.day < h.expiry && t.day <= s.day, "BSRC");
            if (t.state.equals("QU")) {
                queue.add(i);
                require(t.ordinal == 0 && t.endStep == 0 && t.endDay == 0
                        && t.endSerial == 0 && t.endCode == 0, "BORD");
            } else {
                require(t.state.equals("PO") || t.state.equals("RJ"), "BQUE");
                if (t.state.equals("PO")) posted++;
                count++;
                require(slotKey(t.ordinal) && settled[t.ordinal] == null, "BORD");
                settled[t.ordinal] = t;
            }
        }
        require(queue.size() == s.pending && posted == s.posted && count == s.ordinal, "BQUE");
        int previous = 0;
        for (int i = 1; i <= count; i++) {
            Tx t = settled[i];
            require(t != null && t.endStep > t.seq && t.endStep <= s.step && t.endStep >= previous
                    && t.endDay >= t.day && t.endDay <= s.day && t.endSerial > 0, "BORD");
            previous = t.endStep;
        }
        if (s.stop != 0) require(!queue.isEmpty() && queue.get(0) == s.stop, "BCHK");
        if (q.op.equals("BP")) {
            if (q.mode == 'F') require(queue.contains(q.slot), "BSTP");
            if (q.mode == 'R') require(s.stop != 0, "BCHK");
        }
        return queue;
    }

    private void checkMerchant(int key, String error) {
        Merchant m = s.merchants[key];
        long pending = 0, gross = 0, back = 0, open = 0, sales = 0, returns = 0;
        int items = 0;
        for (Tx t : s.tx) {
            if (t.mc != key) continue;
            if (t.is("CA", "QU")) pending += t.amount;
            if (t.is("CA", "PO")) {
                gross += t.amount;
                back += t.back;
                open += t.open;
                if (t.endDay == s.day) {
                    sales += t.amount;
                    items++;
                }
            }
            if (t.kind.equals("RF") && t.day == s.day) returns += t.amount;
            if (t.is("DS", "AC") && t.endDay == s.day) returns += t.amount;
        }
        require(pending == m.pending && gross == m.gross && back == m.back
                && gross - back == m.book && m.book - open == m.pay
                && items == m.items && sales == m.sales && returns == m.returns, error);
    }

    private String postBatch(ArrayList<Integer> queue) {
        if (queue.isEmpty()) return r.unchanged("BEMP");
        for (int slot : queue) {
            if (q.mode == 'F' && slot == q.slot) {
                s.stop = slot;
                r.flag = 'I';
                return "BINT";
            }
            retire(s.tx[slot], true);
        }
        if (q.mode == 'R') {
            s.stop = 0;
            return "BRES";
        }
        return "BPOS";
    }

    private void retire(Tx t, boolean post) {
        require(merchantKey(t.mc), "BMER");
        Merchant m = s.merchants[t.mc];
        require(t.is("CA", "QU") && s.pending > 0 && s.ordinal < SLOTS
                && m.pending >= t.amount, "BQUE");
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        finish(t, post ? "PO" : "RJ");
        r.include(t.amount, t.fee);
        if (!post) {
            r.audit = m.pending;
            return;
        }
        s.posted++;
        m.items++;
        m.gross += t.amount;
        m.book += t.amount;
        m.pay += t.amount;
        m.sales += t.amount;
        r.net += t.amount;
        if (t.day < s.day) r.audit += t.amount;
    }

    private String rejectCapture() {
        checkWallet(q.ac, "BWAL");
        Tx t = s.tx[q.ref];
        Account a = s.accounts[q.ac];
        long credit = t.amount + t.fee;
        require(a.free + credit <= MAX_BALANCE && (t.day != s.day || a.spend >= t.amount), "BWAL");
        retire(t, false);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        return "BREJ";
    }

    private String reconcile() {
        if (q.code == 1) {
            dailySales(q.mc);
        } else {
            for (Tx t : s.tx) {
                if (t.mc != q.mc) continue;
                if (q.code == 0 && t.is("CA", "PO")) {
                    r.include(t.amount, t.fee);
                } else if (q.code == 2 && t.is("CA", "QU")) {
                    r.include(t.amount, t.fee);
                    if (t.day < s.day) r.audit += t.amount;
                } else if (q.code == 3 && t.is("CA", "RJ")) {
                    r.include(t.amount, t.fee);
                    if (t.day == t.endDay) r.audit += t.amount;
                } else if (q.code == 4 && t.is("DS", "OP")) {
                    r.include(t.amount, 0);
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
        return r.unchanged("BREC");
    }

    private void dailySales(int key) {
        long returns = 0;
        for (int i = 1; i <= MERCHANTS; i++) {
            if (key != 0 && i != key) continue;
            Merchant m = s.merchants[i];
            r.count += m.items;
            r.base += m.sales;
            returns += m.returns;
        }
        r.net = r.base - returns;
        for (Tx t : s.tx) {
            if (key != 0 && t.mc != key) continue;
            if (t.is("CA", "PO") && t.endDay == s.day) {
                r.fees += t.fee;
                if (q.op.equals("RC") && t.day < s.day) r.audit += t.amount;
            }
        }
    }

    private String closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) checkWallet(i, "BWAL");
        dailySales(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.clearDay();
        }
        for (Account a : s.accounts) a.clearDay();
        s.day = q.day;
        return "BDAY";
    }

    private String aftercare() {
        require(accountKey(q.ac), "DARG");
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
                require(slotKey(q.slot) && q.amount != 0, "DARG");
                require(q.code <= 2, "DOPT");
            }
        }
        require(hasAccount(q.ac), "DACC");
        if (q.op.equals("ST")) {
            checkWallet(q.ac, "DLED");
            return statement();
        }
        require(merchantKey(q.mc) && slotKey(q.ref), "DARG");
        require(hasMerchant(q.mc), "DMRC");
        if (q.slot != 0) require(s.tx[q.slot].empty(), "DUSE");

        int slot = postedSale();
        Tx sale = s.tx[slot];
        require(slotKey(sale.ref) && s.tx[sale.ref].ac == q.ac, "DLED");
        require(s.tx[sale.ref].mc == q.mc, "DOWN");
        allocation(sale.ref, "DLED");
        checkWallet(q.ac, "DLED");
        checkMerchant(q.mc, "DLED");
        Claims prior = claims(slot, "DLED");
        // Later business rejections retain the verified balance.
        r.audit = prior.available;
        Merchant m = s.merchants[q.mc];
        if (q.op.equals("RV")) return resolve(sale, m);

        boolean dispute = q.op.equals("DS");
        checkFilingWindow(sale, m.category, dispute);
        if (dispute) {
            require(!prior.conflict, "DCON");
            if (prior.openCount > 0) {
                require(s.policy != 1 && m.category != 4 && q.code != 1, "DCON");
            }
        } else if (q.code == 1) {
            require(prior.openCount == 0, "DCON");
        }
        require(q.amount <= prior.available && q.amount <= m.pay, "DAMT");
        if (q.code == 1) require(q.amount == (dispute ? sale.amount : prior.available), "DFUL");

        insert(dispute ? "OP" : "OK", 0);
        r.include(q.amount, 0);
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return "DOPN";
        }
        credit(sale, m);
        return "DRFD";
    }

    private int postedSale() {
        int slot = q.ref;
        if (q.op.equals("RV")) {
            Tx dispute = s.tx[slot];
            require(dispute.kind.equals("DS"), "DREF");
            require(dispute.ac == q.ac && dispute.mc == q.mc, "DOWN");
            require(dispute.state.equals("OP"), "DONE");
            slot = dispute.ref;
        }
        require(slotKey(slot) && s.tx[slot].kind.equals("CA"), "DREF");
        Tx sale = s.tx[slot];
        require(sale.ac == q.ac && sale.mc == q.mc, "DOWN");
        require(sale.state.equals("PO"), "DPOS");
        require(sale.ordinal > 0 && sale.ordinal <= s.ordinal && sale.endStep > sale.seq
                && sale.endStep <= s.step && sale.endDay >= sale.day && sale.endDay <= s.day, "DLED");
        return slot;
    }

    private record Claims(long available, int openCount, boolean conflict) { }

    private Claims claims(int slot, String error) {
        Tx sale = s.tx[slot];
        long realized = 0, disputed = 0;
        int count = 0;
        boolean conflict = false;
        for (Tx child : s.tx) {
            if (child.ref != slot || child.empty()) continue;
            require(child.ac == sale.ac && child.mc == sale.mc && child.day >= sale.endDay
                    && child.day <= s.day && child.seq > sale.endStep && child.seq <= s.step
                    && child.amount > 0 && child.amount <= sale.amount && child.fee == 0, error);
            if (child.kind.equals("RF")) {
                require(child.state.equals("OK") && child.endStep == 0, error);
                realized += child.amount;
                continue;
            }
            require(child.kind.equals("DS"), error);
            if (child.state.equals("OP")) {
                require(child.endStep == 0 && child.endDay == 0, error);
                count++;
                disputed += child.amount;
                if (child.code == q.code) conflict = true;
            } else {
                require(child.endStep > child.seq && child.endStep <= s.step
                        && child.endDay >= child.day && child.endDay <= s.day, error);
                if (child.state.equals("AC")) realized += child.amount;
                else {
                    require(child.state.equals("MC"), error);
                    if (child.code == q.code) conflict = true;
                }
            }
        }
        require(realized == sale.back && disputed == sale.open && realized + disputed <= sale.amount, error);
        return new Claims(sale.amount - realized - disputed, count, conflict);
    }

    private void checkFilingWindow(Tx sale, int category, boolean dispute) {
        int days = lookup(sale.policy, 14, 21, 30, 45);
        if (category == 3) days += 7;
        if (category == 4) days -= 7;
        if (dispute) days += 14;
        if (q.code == 1) days = dispute ? 7 : 1;
        if (q.code == 2) days += 14;
        require(s.day - sale.endDay <= days, "DTIM");
    }

    private String resolve(Tx sale, Merchant m) {
        Tx dispute = s.tx[q.ref];
        if (q.code == 2) {
            int days = lookup(dispute.policy, 5, 7, 14, 14);
            if (m.category == 3) days += 3;
            require(s.day - dispute.day <= days, "DLAT");
        }
        require(dispute.amount <= sale.open && m.pay + dispute.amount <= m.book, "DLED");
        r.include(dispute.amount, 0);
        sale.open -= dispute.amount;
        if (q.code == 1) {
            finish(dispute, "AC");
            credit(sale, m);
            return "DCRD";
        }
        finish(dispute, "MC");
        m.pay += dispute.amount;
        r.audit += dispute.amount;
        return "DREL";
    }

    // The payable was debited at refund time or when the dispute opened.
    private void credit(Tx sale, Merchant m) {
        Account a = s.accounts[q.ac];
        require(m.pay + r.base <= m.book && sale.back + sale.open + r.base <= sale.amount
                && a.free + r.base <= MAX_BALANCE && m.back + r.base <= MAX_BALANCE
                && m.returns + r.base <= MAX_BALANCE, "DLED");
        m.book -= r.base;
        sale.back += r.base;
        m.back += r.base;
        m.returns += r.base;
        a.free += r.base;
        r.net = r.base;
    }

    private record Event(int step, boolean closing, int slot) { }

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            require(t.seq > 0 && t.seq <= s.step && t.day > 0 && t.day <= s.day, "DLED");
            events.add(new Event(t.seq, false, i));
            if (t.endStep != 0) {
                require(t.endStep > t.seq && t.endStep <= s.step
                        && t.endDay >= t.day && t.endDay <= s.day, "DLED");
                events.add(new Event(t.endStep, true, i));
            }
        }
        // At the same step, creations precede closures. Within each set,
        // ascending slot numbers preserve the order of sweeps and postings.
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
        for (Event event : events) {
            Tx t = s.tx[event.slot];
            int day = event.closing ? t.endDay : t.day;
            require(day >= lastDay, "DLED");
            lastDay = day;
            Amounts move = event.closing ? terminalMovement(event.slot) : initialMovement(t);
            lifeNet += move.base - move.fee;
            lifeLow = Math.min(lifeLow, lifeNet);
            if (day >= firstDay) {
                r.include(move.base, move.fee);
                r.net = r.base - r.fees;
                periodHigh = Math.max(periodHigh, r.net);
                worstDrop = Math.max(worstDrop, periodHigh - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifeNet;
        require(opening >= 10_000 && opening <= 300_000 && opening + lifeLow >= 0, "DLED");
        r.audit = worstDrop;
        return r.unchanged("DSTT");
    }

    private Amounts initialMovement(Tx t) {
        return switch (t.kind) {
            case "LD" -> new Amounts(t.amount, t.fee);
            case "WD", "AU" -> new Amounts(-t.amount, t.fee);
            case "TR" -> t.ac == q.ac ? new Amounts(-t.amount, t.fee) : new Amounts(t.amount, 0);
            case "RF" -> new Amounts(t.amount, 0);
            case "CA", "DS" -> new Amounts(0, 0);
            default -> throw new Rejection("DLED");
        };
    }

    private Amounts terminalMovement(int slot) {
        Tx t = s.tx[slot];
        if (t.is("AU", "VO") || t.is("AU", "EX")) {
            Amounts released = allocation(slot, "DLED");
            return new Amounts(released.base, -released.fee);
        }
        if (t.is("CA", "RJ")) return new Amounts(t.amount, -t.fee);
        if (t.is("DS", "AC")) return new Amounts(t.amount, 0);
        require(t.is("AU", "CL") || t.is("CA", "PO") || t.is("DS", "MC"), "DLED");
        return new Amounts(0, 0);
    }
}
