import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;

public class Candidate {
    private static final int ACCOUNTS = 8;
    private static final int MERCHANTS = 6;
    private static final int SLOTS = 40;
    private static final long MAX_BALANCE = 9_999_999_999L;

    private record Request(String op, int ac, int mc, int slot, int ref, long amount,
                           int day, int code, char mode, int serial) {
        static Request parse(String line) {
            return new Request(line.substring(0, 2),
                    Integer.parseInt(line, 2, 4, 10), Integer.parseInt(line, 4, 6, 10),
                    Integer.parseInt(line, 6, 8, 10), Integer.parseInt(line, 8, 10, 10),
                    Integer.parseInt(line, 10, 16, 10), Integer.parseInt(line, 16, 19, 10),
                    Integer.parseInt(line, 19, 21, 10), line.charAt(21),
                    Integer.parseInt(line, 22, 25, 10));
        }
    }

    private static final class Reply {
        String status;
        char flag;
        int count;
        long base, fees, net, audit;

        void finish(String status, char flag) {
            this.status = status;
            this.flag = flag;
        }

        void include(long principal, long fee) {
            count++;
            base += principal;
            fees += fee;
        }
    }

    private static final class Rejection extends RuntimeException {
        Rejection(String status) {
            super(status, null, false, false);
        }
    }

    private static void require(boolean condition, String status) {
        if (!condition) throw new Rejection(status);
    }

    private static void decimal(StringBuilder dst, long amount, int width) {
        String digits = Long.toString(amount);
        for (int i = digits.length(); i < width; i++) dst.append('0');
        dst.append(digits);
    }

    // The same field walk saves and restores the durable tables. The numeric
    // values also contribute to the summary before conversion to decimal.
    private static final class Image {
        final String input;
        final StringBuilder output;
        int cursor;
        long total;

        Image(String input) {
            this.input = input;
            this.output = input == null ? new StringBuilder(4284) : null;
        }

        long number(long value, int width) {
            if (input == null) {
                decimal(output, value, width);
            } else {
                value = Long.parseLong(input, cursor, cursor + width, 10);
                cursor += width;
            }
            total += value;
            return value;
        }

        int number(int value, int width) {
            return (int) number((long) value, width);
        }

        String pair(String value) {
            if (input == null) {
                output.append(value);
            } else {
                value = input.substring(cursor, cursor + 2);
                cursor += 2;
            }
            return value;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, incoming, spend;

        void clearDay() {
            load = out = incoming = spend = 0;
            ops = 0;
        }

        void exchange(Image img) {
            tier = img.number(tier, 2);
            lock = img.number(lock, 2);
            free = img.number(free, 10);
            held = img.number(held, 10);
            load = img.number(load, 10);
            out = img.number(out, 10);
            incoming = img.number(incoming, 10);
            spend = img.number(spend, 10);
            ops = img.number(ops, 3);
        }
    }

    private static final class Merchant {
        int category, items;
        long book, payable, pending, gross, returned, sales, returns;

        void clearDay() {
            sales = returns = 0;
            items = 0;
        }

        void exchange(Image img) {
            category = img.number(category, 2);
            book = img.number(book, 10);
            payable = img.number(payable, 10);
            pending = img.number(pending, 10);
            gross = img.number(gross, 10);
            returned = img.number(returned, 10);
            sales = img.number(sales, 10);
            returns = img.number(returns, 10);
            items = img.number(items, 3);
        }
    }

    private static final class Entry {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy;
        long limit, amount, fee;
        int expiry;
        long left, reserve, back, open;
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

        boolean belongsTo(Request req) {
            return ac == req.ac && mc == req.mc;
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }

        void exchange(Image img) {
            kind = img.pair(kind);
            state = img.pair(state);
            seq = img.number(seq, 3);
            day = img.number(day, 3);
            serial = img.number(serial, 3);
            ac = img.number(ac, 2);
            mc = img.number(mc, 2);
            ref = img.number(ref, 2);
            code = img.number(code, 2);
            policy = img.number(policy, 2);
            limit = img.number(limit, 6);
            amount = img.number(amount, 6);
            fee = img.number(fee, 6);
            expiry = img.number(expiry, 3);
            left = img.number(left, 6);
            reserve = img.number(reserve, 6);
            back = img.number(back, 6);
            open = img.number(open, 6);
            endDay = img.number(endDay, 3);
            endSerial = img.number(endSerial, 3);
            endCode = img.number(endCode, 2);
            endStep = img.number(endStep, 3);
            ordinal = img.number(ordinal, 2);
            if (!empty()) img.total += active() ? 2 : 1;
        }
    }

    // Index zero supplies the blank row when a request omits a key.
    private final Account[] accounts = new Account[ACCOUNTS + 1];
    private final Merchant[] merchants = new Merchant[MERCHANTS + 1];
    private final Entry[] rows = new Entry[SLOTS + 1];
    private int policy, day, step, pending, posted, stop, ordinal;
    private long limit, fundingMark, holdMark, postingMark, adjustmentMark;
    private Request q;
    private Reply r;

    private Candidate() {
        for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
        for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
        for (int i = 0; i <= SLOTS; i++) rows[i] = new Entry();
    }

    private void exchange(Image img) {
        policy = img.number(policy, 2);
        limit = img.number(limit, 6);
        day = img.number(day, 3);
        step = img.number(step, 3);
        pending = img.number(pending, 2);
        posted = img.number(posted, 2);
        stop = img.number(stop, 2);
        ordinal = img.number(ordinal, 2);
        fundingMark = img.number(fundingMark, 9);
        holdMark = img.number(holdMark, 9);
        postingMark = img.number(postingMark, 9);
        adjustmentMark = img.number(adjustmentMark, 9);
        for (int i = 1; i <= ACCOUNTS; i++) accounts[i].exchange(img);
        for (int i = 1; i <= MERCHANTS; i++) merchants[i].exchange(img);
        for (int i = 1; i <= SLOTS; i++) rows[i].exchange(img);
    }

    private record Snapshot(String data, long summary) {}

    private Snapshot save() {
        Image img = new Image(null);
        exchange(img);
        return new Snapshot(img.output.toString(), img.total % 1_000_000_000L);
    }

    private Entry insert(String state, long fee) {
        Entry t = new Entry();
        t.kind = q.op;
        t.state = state;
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
        rows[q.slot] = t;
        return t;
    }

    private void terminate(Entry t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = step + 1;
    }

    private static void field(StringBuilder line, long value, int width) {
        decimal(line.append('|'), value, width);
    }

    private static void signed(StringBuilder line, long value) {
        line.append('|').append(value < 0 ? '-' : '+');
        decimal(line, Math.abs(value), 11);
    }

    private String response(long summary) {
        int key = q.slot == 0 ? q.ref : q.slot;
        Entry t = rows[key];
        int ac = q.ac == 0 ? t.ac : q.ac;
        int mc = q.mc == 0 ? t.mc : q.mc;
        Account a = accounts[ac];
        Merchant m = merchants[mc];
        StringBuilder line = new StringBuilder(249);
        line.append(r.status).append('|').append(q.op);
        field(line, q.serial, 3);
        line.append('|').append(r.flag);
        field(line, policy, 2);
        field(line, day, 3);
        field(line, limit, 6);
        field(line, ac, 2);
        field(line, a.tier, 2);
        field(line, a.lock, 2);
        field(line, a.free, 10);
        field(line, a.held, 10);
        field(line, a.spend, 10);
        field(line, mc, 2);
        field(line, m.category, 2);
        field(line, m.book, 10);
        field(line, m.payable, 10);
        field(line, m.pending, 10);
        field(line, key, 2);
        line.append('|').append(t.kind).append('|').append(t.state);
        field(line, t.ref, 2);
        field(line, t.amount, 6);
        field(line, t.fee, 6);
        field(line, t.left, 6);
        field(line, t.reserve, 6);
        field(line, t.back, 6);
        field(line, t.open, 6);
        field(line, t.expiry, 3);
        field(line, t.endDay, 3);
        field(line, t.ordinal, 2);
        field(line, stop, 2);
        field(line, pending, 2);
        field(line, posted, 2);
        field(line, r.count, 3);
        signed(line, r.base);
        signed(line, r.fees);
        signed(line, r.net);
        field(line, r.audit, 9);
        field(line, step, 3);
        field(line, summary, 9);
        return line.toString();
    }

    public static void main(String[] args) throws IOException {
        new Candidate().run();
    }

    private void run() throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            exchange(new Image(line.substring(1)));
            line = input.readLine();
        }
        Snapshot committed = save();
        while (line != null && !line.equals(".")) {
            if (line.equals("!")) {
                output.write(committed.data);
                output.write('\n');
                output.flush();
                return;
            }
            q = Request.parse(line);
            r = new Reply();
            committed = process(committed);
            output.write(response(committed.summary));
            output.write('\n');
            output.flush();
            line = input.readLine();
        }
    }

    private Snapshot process(Snapshot before) {
        try {
            dispatch();
        } catch (Rejection failure) {
            r.finish(failure.getMessage(), 'E');
            r.count = 0;
            r.base = r.fees = r.net = 0;
        }
        if (r.flag == 'C' && q.mode == 'F') r.finish("KUND", 'U');
        if (r.flag == 'C' || r.flag == 'I') {
            step++;
            return save();
        }
        // Keep the reply from the attempted operation, including its audit.
        exchange(new Image(before.data));
        return before;
    }

    private void dispatch() {
        require(policy != 0 || q.op.equals("CF"), "KREQ");
        if (q.op.equals("DY")) {
            require(q.day > day, "KDAY");
        } else {
            require(policy == 0 || q.day == day, "KDAY");
        }
        if (q.mode == 'R') {
            require(q.op.equals("BP"), "KMOD");
            require(stop != 0, "KNOR");
        } else if (stop != 0) {
            switch (q.op) {
                case "QA", "QM", "QT", "RC", "ST" -> {}
                default -> throw new Rejection("KBSY");
            }
        }
        switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> inspect();
            case "LD", "WD", "TR", "LK" -> fund();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settle();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> throw new Rejection("KUNK");
        }
    }

    private static long creationAudit(int seq, int date, int serial) {
        return seq * 1_000_000L + date * 1_000L + serial;
    }

    private void seed() {
        require(q.slot == 0 && q.ref == 0, "KARG");
        require(q.code >= 1 && q.code <= 4, "KCOD");
        switch (q.op) {
            case "CF" -> {
                require(q.ac == 0 && q.mc == 0, "KARG");
                require(q.amount >= 20000 && q.amount <= 300000, "KAMT");
                if (policy == q.code && limit == q.amount) {
                    r.finish("KCFG", 'S');
                    return;
                }
                policy = q.code;
                limit = q.amount;
                day = q.day;
                r.finish("KCFG", 'C');
            }
            case "OA" -> {
                require(q.ac > 0 && q.mc == 0, "KARG");
                require(q.amount >= 10000 && q.amount <= 300000, "KAMT");
                Account a = accounts[q.ac];
                require(a.tier == 0, "KDUP");
                a.tier = q.code;
                a.free = q.amount;
                r.net = q.amount;
                r.finish("KACT", 'C');
            }
            case "OM" -> {
                require(q.mc > 0 && q.ac == 0, "KARG");
                require(q.amount == 0, "KAMT");
                Merchant m = merchants[q.mc];
                require(m.category == 0, "KDUP");
                m.category = q.code;
                r.finish("KMER", 'C');
            }
        }
        r.include(q.amount, 0);
        r.audit = creationAudit(step + 1, q.day, q.serial);
    }

    private void inspect() {
        require(q.ref == 0 && q.amount == 0 && q.code == 0, "KARG");
        switch (q.op) {
            case "QA" -> {
                require(q.ac > 0 && q.mc == 0 && q.slot == 0, "KARG");
                Account a = accounts[q.ac];
                require(a.tier != 0, "KMIS");
                r.count = a.ops;
                r.base = a.load + a.incoming;
                for (Entry t : rows) {
                    if (t.ac == q.ac && t.day == day && t.funding()) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
                r.audit = fundingMark;
            }
            case "QM" -> {
                require(q.mc > 0 && q.ac == 0 && q.slot == 0, "KARG");
                Merchant m = merchants[q.mc];
                require(m.category != 0, "KMIS");
                r.count = m.items;
                r.base = m.sales;
                for (Entry t : rows) {
                    if (t.mc == q.mc && t.endDay == day && t.is("CA", "PO")) r.fees += t.fee;
                }
                r.net = r.base - m.returns;
                r.audit = postingMark;
            }
            case "QT" -> {
                require(q.slot > 0 && q.ac == 0 && q.mc == 0, "KARG");
                Entry t = rows[q.slot];
                require(!t.empty(), "KMIS");
                r.include(t.amount, t.fee);
                r.audit = creationAudit(t.seq, t.day, t.serial);
            }
        }
        r.finish("KGET", 'S');
    }

    // Four-column tables are indexed by policy, tier or merchant category.
    private static int select(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private void fund() {
        require(q.mc == 0 && q.ref == 0, "FARG");
        require(q.ac != 0, "FACC");
        Account a = accounts[q.ac];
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

        boolean load = q.op.equals("LD");
        boolean transfer = q.op.equals("TR");
        if (transfer) {
            require(q.code >= 1 && q.code <= ACCOUNTS, "FREC");
            require(q.code != q.ac, "FSLF");
        } else {
            require(q.code <= 1, "FOPT");
        }
        require(q.amount > 0 && q.amount <= 400000, "FAMT");
        require(q.slot != 0, "FKEY");
        require(rows[q.slot].empty(), "FDUP");
        require(a.tier != 0, "FACC");
        Account recipient = transfer ? accounts[q.code] : a;
        if (transfer) require(recipient.tier != 0, "FREC");
        require(a.lock == 0 || (a.lock == 1 && load), "FBLK");
        if (transfer) require(recipient.lock < 2, "FFRZ");

        int withdrawals = reconcileFunding(q.ac);
        checkInitiator(a, load);
        if (transfer) reconcileFunding(q.code);
        if (load || transfer) checkInflow(recipient, transfer);
        long fee;
        if (load) {
            fee = loadFee(a);
            require(fee < q.amount, "FNET");
            r.net = q.amount - fee;
        } else {
            fee = transfer ? transferFee(a, recipient) : withdrawalFee(a, withdrawals);
            require(a.free >= q.amount + fee, "FBAL");
            r.net = -q.amount - fee;
        }
        require(a.free + r.net >= 0 && a.free + r.net <= MAX_BALANCE, "FRNG");
        if (transfer) require(recipient.free + q.amount <= MAX_BALANCE, "FRNG");

        long oldTotal = a.free + recipient.free;
        insert("OK", fee);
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
                recipient.incoming += q.amount;
                require(a.free + recipient.free + fee == oldTotal, "FCHK");
            }
            r.audit = a.out;
            r.finish(transfer ? "FXFR" : "FWDR", 'C');
        }
        r.include(q.amount, fee);
    }

    private int reconcileFunding(int ac) {
        long loaded = 0, sent = 0, received = 0;
        int initiated = 0, withdrawals = 0;
        for (Entry t : rows) {
            if (t.day != day || !t.funding()) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            require(t.state.equals("OK") && t.amount > 0 && t.ref == 0 && t.mc == 0
                    && t.seq >= 1 && t.seq <= step, "FLED");
            if (t.ac != ac) {
                received += t.amount;
            } else {
                initiated++;
                if (t.kind.equals("LD")) loaded += t.amount;
                else sent += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        Account a = accounts[ac];
        require(loaded == a.load && sent == a.out && received == a.incoming && initiated == a.ops, "FLED");
        return withdrawals;
    }

    private void checkInitiator(Account a, boolean load) {
        int maxOps = select(a.tier, 5, 8, 12, 18) + select(policy, 0, 0, 2, -1);
        require(a.ops < maxOps, "FOPS");
        if (load) {
            int percent = select(a.tier, 100, 125, 150, 200) + select(policy, 0, 20, 0, -15);
            require(a.load + q.amount <= limit * percent / 100, "FLIM");
        } else {
            int percent = select(a.tier, 75, 100, 125, 150) + select(policy, 0, 0, 25, -15);
            require(a.out + q.amount <= limit * percent / 100, "FOUT");
        }
    }

    private void checkInflow(Account a, boolean transfer) {
        if (transfer) {
            int receipt = select(a.tier, 75, 100, 125, 175) + select(policy, 0, 0, 25, -15);
            require(a.incoming + q.amount <= limit * receipt / 100, "FRCV");
        }
        int combined = select(a.tier, 125, 160, 200, 250) + select(policy, 0, 20, 25, -15);
        require(a.incoming + a.load + q.amount <= limit * combined / 100, "FINC");
    }

    // Raw funding fees are measured in ten-thousandths of a cent.
    private static long roundedFee(long raw, int minimum, int maximum, boolean express) {
        require(raw >= 0 && minimum >= 0 && maximum >= minimum && maximum <= 999999, "FFEE");
        long cents;
        if (express) {
            cents = (raw + 49999) / 50000 * 5;
        } else {
            cents = raw / 10000;
            long remainder = raw % 10000;
            if (remainder > 5000 || (remainder == 5000 && cents % 2 != 0)) cents++;
        }
        return Math.min(maximum, Math.max(cents, minimum));
    }

    private long loadFee(Account a) {
        int rate = select(policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycleDay = (day - 1) % 30 + 1;
        long waived = 0;
        if ((cycleDay == 1 || cycleDay == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return roundedFee(raw + 200000 + q.amount * 10, 25, 1700, true);
        return roundedFee(raw, billable > 0 ? 2 : 0, 950, false);
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = select(a.tier, 85, 70, 55, 40);
        int band = select(a.tier, 10000, 20000, 35000, 50000);
        int service = select(policy, 30, 50, 15, 70);
        boolean express = q.code == 1;
        if ((day - 1) % 7 >= 5) service += 20;
        else if (withdrawals == 0 && !express) service = 0;
        if (express) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return roundedFee(raw, express ? 75 : 10, express ? 2500 : 1800, express);
    }

    private long transferFee(Account sender, Account recipient) {
        long forward = 0, reverse = 0;
        Entry latest = rows[0];
        for (Entry t : rows) {
            if (!t.kind.equals("TR") || t.day != day) continue;
            if (t.ac == q.ac && t.code == q.code) forward += t.amount;
            else if (t.ac == q.code && t.code == q.ac) reverse += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int commonTier = Math.min(sender.tier, recipient.tier);
        int pair = select(commonTier, 60, 80, 100, 125) + select(policy, 0, 0, 15, -10);
        require(forward + q.amount <= limit * pair / 100, "FPRL");

        // The cap applies to all newly matched volume. Only the most recent
        // opposite leg can qualify part of this transfer for the return rate.
        long discounted = 0;
        if (reverse > forward) {
            long matched = Math.min(reverse - forward, q.amount);
            long cap = limit * select(policy, 30, 25, 50, 15) / 100;
            require(forward + matched <= cap, "FREV");
            if (latest.ac == q.code) discounted = Math.min(matched, latest.amount);
        }
        int rate = select(policy, 35, 45, 25, 55) - 2 * (sender.tier + recipient.tier);
        if ((day - 1) % 7 >= 5) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10 + discounted * 5;
        if (forward > 0) raw += 80000;
        return roundedFee(raw, 1, 900, false);
    }

    private void purchase() {
        boolean authorize = q.op.equals("AU");
        boolean capture = q.op.equals("CA");
        if (authorize || capture) {
            if (authorize) require(q.ref == 0, "AARG");
            require(q.code <= (authorize ? 2 : 1), "AOPT");
            require(q.amount > 0, "AAMT");
            require(q.slot > 0, "ASLT");
        } else {
            require(q.slot == 0 && q.amount == 0 && q.code == 0, "AARG");
            if (q.op.equals("EX")) {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0, "AARG");
                expire();
                return;
            }
        }
        Account a = accounts[q.ac];
        Merchant m = merchants[q.mc];
        require(a.tier != 0, "AACC");
        require(m.category != 0, "AMER");
        if (authorize) require(a.lock == 0, "ALCK");
        if (authorize || capture) require(rows[q.slot].empty(), "ADUP");
        if (authorize) {
            placeHold(a, m);
        } else {
            Entry hold = rows[q.ref];
            require(hold.kind.equals("AU"), "AREF");
            require(hold.belongsTo(q), "AOWN");
            require(hold.active(), "ADON");
            if (hold.state.equals("OP")) {
                require(hold.left == hold.amount && hold.reserve == hold.fee, "ABAL");
            } else {
                require(hold.left < hold.amount, "ABAL");
            }
            require(day < hold.expiry, "ALAT");
            if (capture) {
                require(q.amount <= hold.left, "AOVR");
                require(q.code == 0 || q.amount == hold.left, "AFUL");
                capture(a, m, hold);
            } else {
                release(hold);
                r.finish("AVOI", 'C');
            }
        }
        r.audit = a.held;
    }

    private long purchaseLimit(Account a) {
        return limit * select(a.tier, 100, 150, 200, 300) / 100;
    }

    private void placeHold(Account a, Merchant m) {
        int count = 0;
        long principal = 0, fees = 0;
        for (Entry t : rows) {
            if (t.ac != q.ac || !t.kind.equals("AU")) continue;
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
        require(q.amount <= limit, "ALIM");
        require(count < select(a.tier, 3, 5, 7, 10), "ACNT");
        require(principal + q.amount <= purchaseLimit(a), "ARSK");
        int expiry = expiryDay(m.category);
        long fee = purchaseFee(m.category);
        long reservation = q.amount + fee;
        require(a.free >= reservation, "AFND");

        Entry hold = insert("OP", fee);
        hold.expiry = expiry;
        hold.left = q.amount;
        hold.reserve = fee;
        a.free -= reservation;
        a.held += reservation;
        r.include(q.amount, fee);
        r.net = -reservation;
        r.finish("AHLD", 'C');
    }

    private int expiryDay(int category) {
        if (q.code == 1) return day + 1;
        require(q.code != 2 || category >= 3, "AOPT");
        int duration = select(category, 2, 3, 5, 7);
        if (policy == 2) duration = Math.min(duration, 3);
        if (policy == 3) duration = Math.max(duration, 4);
        if (policy == 4) duration++;
        if (q.code == 2) duration += select(policy, 3, 2, 5, 7);
        return day + duration;
    }

    private long purchaseFee(int category) {
        int rate = switch (policy) {
            case 1 -> select(category, 65, 85, 120, 140);
            case 2 -> select(category, 75, 120, 150, 175);
            case 3 -> select(category, 40, 60, 95, 130);
            case 4 -> select(category, 90, 100, 135, 125);
            default -> throw new Rejection("AARG");
        };
        long quote = (q.amount * rate + 5000) / 10000;
        quote = Math.max(quote, select(policy, 5, 2, 10, 1));
        if (q.code == 2) quote += select(policy, 25, 15, 40, 30);
        return Math.min(quote, select(policy, 1800, 2400, 1200, 3000));
    }

    private void capture(Account a, Merchant m, Entry hold) {
        int queued = 0;
        long merchantDue = 0, spent = 0;
        long drawn = 0, charged = 0;
        for (Entry t : rows) {
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) merchantDue += t.amount;
            }
            if (t.day == day && t.ac == q.ac && !t.state.equals("RJ")) spent += t.amount;
            // Every capture consumes the parent's allocation, including one
            // that was subsequently rejected and credited to the account.
            if (t.ref == q.ref) {
                require(t.belongsTo(q), "ABAL");
                drawn += t.amount;
                charged += t.fee;
            }
        }
        require(queued == pending && merchantDue == m.pending && spent == a.spend, "ABAL");
        require(a.spend + q.amount <= purchaseLimit(a), "ADAY");
        require(drawn + hold.left == hold.amount && charged + hold.reserve == hold.fee, "ABAL");
        long fee = q.amount == hold.left
                ? hold.reserve : hold.fee * (drawn + q.amount) / hold.amount - charged;
        require(fee >= 0 && fee <= hold.reserve && a.held >= q.amount + fee, "ABAL");
        hold.left -= q.amount;
        hold.reserve -= fee;
        a.held -= q.amount + fee;
        if (hold.left == 0) terminate(hold, "CL");
        else hold.state = "PT";
        insert("QU", fee);
        m.pending += q.amount;
        pending++;
        a.spend += q.amount;
        r.include(q.amount, fee);
        r.finish("ACAP", 'C');
    }

    private void release(Entry hold) {
        Account a = accounts[hold.ac];
        long released = hold.left + hold.reserve;
        require(a.held >= released, "ABAL");
        a.held -= released;
        a.free += released;
        r.include(hold.left, hold.reserve);
        r.net += released;
        hold.left = hold.reserve = 0;
        terminate(hold, q.op);
    }

    private void expire() {
        for (Entry t : rows) {
            if (t.kind.equals("AU") && t.active() && day >= t.expiry) release(t);
        }
        for (Account a : accounts) r.audit += a.held;
        if (r.count == 0) r.finish("ANIL", 'S');
        else r.finish("AEXP", 'C');
    }

    private void settle() {
        require(q.amount == 0, "BARG");
        switch (q.op) {
            case "BP" -> {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0 && q.code == 0, "BARG");
                if (q.mode == 'F') require(q.slot > 0 && rows[q.slot].is("CA", "QU"), "BSTP");
                else require(q.slot == 0, "BARG");
            }
            case "RJ" -> {
                require(q.slot == 0, "BARG");
                require(q.code <= 3, "BOPT");
                require(accounts[q.ac].tier != 0, "BACC");
                require(merchants[q.mc].category != 0, "BMER");
                checkReason(rows[q.ref]);
            }
            case "RC" -> {
                require(q.ac == 0 && q.slot == 0 && q.ref == 0, "BARG");
                require(q.code <= 4, "BOPT");
                require(merchants[q.mc].category != 0, "BMER");
            }
            case "DY" -> require(q.ac == 0 && q.mc == 0 && q.slot == 0
                    && q.ref == 0 && q.code == 0, "BARG");
        }
        verifySettlement();
        switch (q.op) {
            case "BP" -> postBatch();
            case "RJ" -> rejectCapture(rows[q.ref]);
            case "RC" -> reconcileMerchant();
            case "DY" -> closeDay();
        }
    }

    private void checkReason(Entry t) {
        require(t.kind.equals("CA"), "BREF");
        require(t.belongsTo(q), "BOWN");
        require(t.state.equals("QU"), "BDON");
        if (q.code == 1) require(t.day == day, "BAGE");
        if (q.code == 2) require(t.day < day, "BAGE");
        if (q.code == 3) {
            for (Entry other : rows) {
                if (other.kind.equals("CA") && other.ref == t.ref && other.seq < t.seq
                        && other.day == t.day && other.amount == t.amount
                        && (other.state.equals("QU") || other.state.equals("PO"))) return;
            }
            throw new Rejection("BTWN");
        }
    }

    // Reconstruct settlement controls from the journal before changing any
    // queued item, even when the request is going to retain only a prefix.
    private void verifySettlement() {
        int first = 0, queued = 0, settled = 0, sales = 0;
        boolean[] seen = new boolean[SLOTS + 1];
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = rows[i];
            if (t.kind.equals("CA")) {
                Entry parent = rows[t.ref];
                require(parent.kind.equals("AU") && parent.ac == t.ac && parent.mc == t.mc
                        && parent.seq < t.seq && t.day >= parent.day && t.day < parent.expiry, "BSRC");
                if (t.state.equals("QU")) {
                    if (first == 0) first = i;
                    queued++;
                    require(t.ordinal == 0 && t.endStep == 0, "BQUE");
                } else {
                    require(t.state.equals("PO") || t.state.equals("RJ"), "BSRC");
                    require(t.ordinal > 0 && t.ordinal <= ordinal && !seen[t.ordinal], "BORD");
                    seen[t.ordinal] = true;
                    settled++;
                    if (t.state.equals("PO")) sales++;
                }
            } else if (t.kind.equals("RF") || t.kind.equals("DS")) {
                Entry parent = rows[t.ref];
                require(parent.is("CA", "PO") && parent.ac == t.ac && parent.mc == t.mc
                        && parent.endStep < t.seq, "BADJ");
            }
        }
        require(queued == pending, "BQUE");
        require(stop == 0 || stop == first, "BCHK");
        require(settled == ordinal && sales == posted, "BORD");
        for (int i = 1; i <= MERCHANTS; i++) verifyMerchant(i, "BLED");
    }

    private void verifyMerchant(int mc, String error) {
        Merchant m = merchants[mc];
        long gross = 0, returned = 0, reserved = 0, queued = 0, sales = 0, returns = 0;
        int items = 0;
        for (Entry t : rows) {
            if (t.mc != mc) continue;
            if (t.is("CA", "QU")) queued += t.amount;
            if (t.is("CA", "PO")) {
                gross += t.amount;
                if (t.endDay == day) {
                    sales += t.amount;
                    items++;
                }
            }
            if (t.is("DS", "OP")) reserved += t.amount;
            if (t.is("RF", "OK") || t.is("DS", "AC")) {
                returned += t.amount;
                if ((t.kind.equals("RF") ? t.day : t.endDay) == day) returns += t.amount;
            }
        }
        require(m.gross == gross && m.returned == returned && m.pending == queued
                && m.book == gross - returned && m.payable == m.book - reserved
                && m.sales == sales && m.items == items && m.returns == returns, error);
    }

    private void verifyWallet(int ac, String error) {
        Account a = accounts[ac];
        long held = 0, spend = 0;
        for (Entry t : rows) {
            if (t.ac != ac) continue;
            if (t.kind.equals("AU") && t.active()) held += t.left + t.reserve;
            if (t.kind.equals("CA") && t.day == day && !t.state.equals("RJ")) spend += t.amount;
        }
        require(held == a.held && spend == a.spend, error);
    }

    private void postBatch() {
        if (pending == 0) {
            r.finish("BEMP", 'S');
            return;
        }
        int start = q.mode == 'R' ? stop : 1;
        for (int i = start; i <= SLOTS; i++) {
            Entry t = rows[i];
            if (!t.is("CA", "QU")) continue;
            if (q.mode == 'F' && i == q.slot) {
                stop = i;
                r.finish("BINT", 'I');
                return;
            }
            retire(t, false);
        }
        stop = 0;
        r.finish(q.mode == 'R' ? "BRES" : "BPOS", 'C');
    }

    private void rejectCapture(Entry t) {
        verifyWallet(q.ac, "BWAL");
        Account a = accounts[q.ac];
        long credit = t.amount + t.fee;
        require(a.free + credit <= MAX_BALANCE && (t.day != day || a.spend >= t.amount), "BWAL");
        retire(t, true);
        a.free += credit;
        if (t.day == day) a.spend -= t.amount;
        r.net = credit;
        r.finish("BREJ", 'C');
    }

    private void retire(Entry t, boolean reject) {
        Merchant m = merchants[t.mc];
        require(t.is("CA", "QU") && pending > 0 && ordinal < SLOTS && m.pending >= t.amount, "BQUE");
        m.pending -= t.amount;
        pending--;
        t.ordinal = ++ordinal;
        terminate(t, reject ? "RJ" : "PO");
        r.include(t.amount, t.fee);
        if (reject) {
            r.audit = m.pending;
        } else {
            posted++;
            m.items++;
            m.gross += t.amount;
            m.book += t.amount;
            m.payable += t.amount;
            m.sales += t.amount;
            r.net += t.amount;
            if (t.day < day) r.audit += t.amount;
        }
    }

    private void reconcileMerchant() {
        Merchant m = merchants[q.mc];
        if (q.code == 1) {
            dailyActivity(q.mc);
        } else {
            for (Entry t : rows) {
                if (t.mc != q.mc) continue;
                boolean match = switch (q.code) {
                    case 0 -> t.is("CA", "PO");
                    case 2 -> t.is("CA", "QU");
                    case 3 -> t.is("CA", "RJ");
                    case 4 -> t.is("DS", "OP");
                    default -> false;
                };
                if (!match) continue;
                r.include(t.amount, q.code == 4 ? 0 : t.fee);
                if ((q.code == 2 || q.code == 4) && t.day < day) r.audit += t.amount;
                if (q.code == 3 && t.day == t.endDay) r.audit += t.amount;
            }
            switch (q.code) {
                case 0 -> {
                    r.net = m.book;
                    r.audit = m.payable;
                }
                case 2, 3 -> r.net = r.base + r.fees;
                case 4 -> r.net = -r.base;
            }
        }
        r.finish("BREC", 'S');
    }

    private void dailyActivity(int mc) {
        for (Entry t : rows) {
            if (mc != 0 && t.mc != mc) continue;
            if (t.is("CA", "PO") && t.endDay == day) {
                r.include(t.amount, t.fee);
                if (mc != 0 && t.day < day) r.audit += t.amount;
            }
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc == 0 || i == mc) r.net += merchants[i].sales - merchants[i].returns;
        }
    }

    private void closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) verifyWallet(i, "BWAL");
        dailyActivity(0);
        for (Merchant m : merchants) {
            r.audit += m.pending;
            m.clearDay();
        }
        for (Account a : accounts) a.clearDay();
        day = q.day;
        r.finish("BDAY", 'C');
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
                require(q.slot > 0 && q.amount > 0, "DARG");
                require(q.code <= 2, "DOPT");
            }
        }
        require(accounts[q.ac].tier > 0, "DACC");
        if (q.op.equals("ST")) {
            verifyWallet(q.ac, "DLED");
            statement();
            return;
        }
        require(q.mc > 0 && q.ref > 0, "DARG");
        Merchant m = merchants[q.mc];
        require(m.category != 0, "DMRC");
        require(q.slot == 0 || rows[q.slot].empty(), "DUSE");

        int saleKey = q.ref;
        boolean resolve = q.op.equals("RV");
        if (resolve) {
            Entry dispute = rows[q.ref];
            require(dispute.kind.equals("DS"), "DREF");
            require(dispute.belongsTo(q), "DOWN");
            require(dispute.state.equals("OP"), "DONE");
            saleKey = dispute.ref;
        }
        Entry sale = rows[saleKey];
        require(sale.kind.equals("CA"), "DREF");
        require(sale.belongsTo(q), "DOWN");
        require(sale.state.equals("PO"), "DPOS");
        require(sale.ordinal > 0 && sale.ordinal <= ordinal && validEnd(sale), "DLED");
        traceHold(sale.ref);
        verifyWallet(q.ac, "DLED");
        verifyMerchant(q.mc, "DLED");
        Claims claims = claimsOn(saleKey);
        // Once verified, the available principal survives any later rejection.
        r.audit = claims.available;
        if (resolve) {
            resolveDispute(sale, rows[q.ref], m);
        } else {
            fileAdjustment(sale, claims, m);
        }
    }

    private boolean validEnd(Entry t) {
        return t.endStep > t.seq && t.endStep <= step && t.endDay >= t.day && t.endDay <= day;
    }

    private record Amounts(long principal, long fee) {}

    // A released authorization has zero remaining balances in the table.
    // Recover its release amounts from all of its capture children.
    private Amounts traceHold(int key) {
        Entry hold = rows[key];
        require(hold.kind.equals("AU") && hold.ac == q.ac && hold.ref == 0 && hold.seq > 0, "DLED");
        require(q.op.equals("ST") || hold.mc == q.mc, "DOWN");
        long left = hold.amount, reserve = hold.fee;
        int lastDraw = 0;
        for (Entry t : rows) {
            if (!t.kind.equals("CA") || t.ref != key) continue;
            require(t.ac == hold.ac && t.mc == hold.mc && t.seq > hold.seq && t.seq <= step
                    && t.day >= hold.day && t.day < hold.expiry && t.amount > 0
                    && t.amount <= left && t.fee <= reserve, "DLED");
            left -= t.amount;
            reserve -= t.fee;
            lastDraw = Math.max(lastDraw, t.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> require(left == hold.left && left > 0 && reserve == hold.reserve
                    && hold.endStep == 0 && (lastDraw == 0) == hold.state.equals("OP"), "DLED");
            case "CL" -> require(left == 0 && reserve == 0 && lastDraw == hold.endStep, "DLED");
            case "VO", "EX" -> require(left > 0 && lastDraw < hold.endStep
                    && hold.endStep > hold.seq && hold.endStep <= step, "DLED");
            default -> throw new Rejection("DLED");
        }
        return new Amounts(left, reserve);
    }

    private record Claims(long available, int openCount, boolean blockedReason) {}

    private Claims claimsOn(int key) {
        Entry sale = rows[key];
        long realized = 0, disputed = 0;
        int openCount = 0;
        boolean blocked = false;
        for (Entry t : rows) {
            if (t.ref != key || t.empty()) continue;
            require(t.belongsTo(q) && t.day >= sale.endDay && t.day <= day
                    && t.seq > sale.endStep && t.seq <= step && t.amount > 0
                    && t.amount <= sale.amount && t.fee == 0, "DLED");
            if (t.kind.equals("RF")) {
                require(t.state.equals("OK") && t.endStep == 0, "DLED");
                realized += t.amount;
            } else {
                require(t.kind.equals("DS"), "DLED");
                if (t.state.equals("OP")) {
                    require(t.endStep == 0 && t.endDay == 0, "DLED");
                    openCount++;
                    disputed += t.amount;
                    if (t.code == q.code) blocked = true;
                } else {
                    require(validEnd(t), "DLED");
                    if (t.state.equals("AC")) {
                        realized += t.amount;
                    } else {
                        require(t.state.equals("MC"), "DLED");
                        if (t.code == q.code) blocked = true;
                    }
                }
            }
        }
        require(realized == sale.back && disputed == sale.open && realized + disputed <= sale.amount, "DLED");
        return new Claims(sale.amount - realized - disputed, openCount, blocked);
    }

    private void fileAdjustment(Entry sale, Claims claims, Merchant m) {
        boolean dispute = q.op.equals("DS");
        int window = select(sale.policy, 14, 21, 30, 45) + select(m.category, 0, 0, 7, -7);
        if (dispute) window += 14;
        if (q.code == 1) window = dispute ? 7 : 1;
        if (q.code == 2) window += 14;
        require(day - sale.endDay <= window, "DTIM");

        if (dispute) {
            require(!claims.blockedReason, "DCON");
            if (claims.openCount > 0) require(policy != 1 && m.category != 4 && q.code != 1, "DCON");
        } else if (q.code == 1) {
            require(claims.openCount == 0, "DCON");
        }
        require(q.amount <= claims.available && q.amount <= m.payable, "DAMT");
        if (q.code == 1) require(q.amount == (dispute ? sale.amount : claims.available), "DFUL");

        insert(dispute ? "OP" : "OK", 0);
        r.include(q.amount, 0);
        m.payable -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            r.finish("DOPN", 'C');
        } else {
            credit(sale, m, q.amount);
            r.finish("DRFD", 'C');
        }
    }

    private void resolveDispute(Entry sale, Entry dispute, Merchant m) {
        if (q.code == 2) {
            int days = select(dispute.policy, 5, 7, 14, 14);
            if (m.category == 3) days += 3;
            require(day - dispute.day <= days, "DLAT");
        }
        long amount = dispute.amount;
        require(amount <= sale.open && m.payable + amount <= m.book, "DLED");
        r.include(amount, 0);
        sale.open -= amount;
        if (q.code == 1) {
            terminate(dispute, "AC");
            credit(sale, m, amount);
            r.finish("DCRD", 'C');
        } else {
            terminate(dispute, "MC");
            m.payable += amount;
            r.audit += amount;
            r.finish("DREL", 'C');
        }
    }

    private void credit(Entry sale, Merchant m, long amount) {
        Account a = accounts[sale.ac];
        require(m.book >= amount && a.free + amount <= MAX_BALANCE
                && sale.back + sale.open + amount <= sale.amount, "DLED");
        a.free += amount;
        m.book -= amount;
        m.returned += amount;
        m.returns += amount;
        sale.back += amount;
        r.net = amount;
    }

    private record Event(int step, boolean closing, int slot, int day) {}

    private void statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = rows[i];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            require(t.seq > 0 && t.seq <= step && t.day > 0 && t.day <= day, "DLED");
            events.add(new Event(t.seq, false, i, t.day));
            if (t.endStep != 0) {
                require(validEnd(t), "DLED");
                events.add(new Event(t.endStep, true, i, t.endDay));
            }
        }
        // At a shared commit step, creation precedes closure. Multiple
        // closures at that step follow ascending slot order.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.closing ? 1 : 0)
                .thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> day;
            case 2 -> day - 6;
            case 3 -> day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifetime = 0, low = 0, high = 0, worstDrop = 0;
        for (Event event : events) {
            require(event.day >= lastDay, "DLED");
            lastDay = event.day;
            Amounts movement = priceEvent(event);
            lifetime += movement.principal - movement.fee;
            low = Math.min(low, lifetime);
            if (event.day >= firstDay) {
                r.include(movement.principal, movement.fee);
                r.net = r.base - r.fees;
                high = Math.max(high, r.net);
                worstDrop = Math.max(worstDrop, high - r.net);
            }
        }
        long opening = accounts[q.ac].free - lifetime;
        require(opening >= 10000 && opening <= 300000 && opening + low >= 0, "DLED");
        r.audit = worstDrop;
        r.finish("DSTT", 'S');
    }

    private Amounts priceEvent(Event event) {
        Entry t = rows[event.slot];
        if (!event.closing) {
            return switch (t.kind) {
                case "LD" -> new Amounts(t.amount, t.fee);
                case "WD", "AU" -> new Amounts(-t.amount, t.fee);
                case "TR" -> t.ac == q.ac ? new Amounts(-t.amount, t.fee) : new Amounts(t.amount, 0);
                case "RF" -> new Amounts(t.amount, 0);
                case "CA", "DS" -> new Amounts(0, 0);
                default -> throw new Rejection("DLED");
            };
        }
        if (t.is("AU", "VO") || t.is("AU", "EX")) {
            Amounts released = traceHold(event.slot);
            return new Amounts(released.principal, -released.fee);
        }
        if (t.is("CA", "RJ")) return new Amounts(t.amount, -t.fee);
        if (t.is("DS", "AC")) return new Amounts(t.amount, 0);
        require(t.is("AU", "CL") || t.is("CA", "PO") || t.is("DS", "MC"), "DLED");
        return new Amounts(0, 0);
    }
}
