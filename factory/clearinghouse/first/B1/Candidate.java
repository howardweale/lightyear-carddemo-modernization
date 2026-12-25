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

    private static final class Request {
        final String op;
        final int ac, mc, slot, ref, amount, day, code, serial;
        final char mode;

        Request(String line) {
            op = line.substring(0, 2);
            ac = Integer.parseInt(line, 2, 4, 10);
            mc = Integer.parseInt(line, 4, 6, 10);
            slot = Integer.parseInt(line, 6, 8, 10);
            ref = Integer.parseInt(line, 8, 10, 10);
            amount = Integer.parseInt(line, 10, 16, 10);
            day = Integer.parseInt(line, 16, 19, 10);
            code = Integer.parseInt(line, 19, 21, 10);
            mode = line.charAt(21);
            serial = Integer.parseInt(line, 22, 25, 10);
        }
    }

    private static final class Response {
        String status, flag;
        int count, base, fees, net, audit;

        void finish(String status, String flag) {
            this.status = status;
            this.flag = flag;
        }

        void add(int principal, int fee, int change) {
            count++;
            base += principal;
            fees += fee;
            net += change;
        }
    }

    // At most 40 financial rows of up to 400000 cents can contribute
    // to any balance. Intermediate products and the summary use long.
    private static final class Account {
        int tier, lock, free, held;
        int load, out, in, spend, ops;
    }

    private static final class Merchant {
        int category, book, pay, pending, gross, back;
        int sales, returns, items;
    }

    private static final class Entry {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy, limit;
        int amount, fee, expiry, left, reserved, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean empty() {
            return kind.equals("00");
        }

        boolean is(String type, String status) {
            return kind.equals(type) && state.equals(status);
        }

        boolean liveHold() {
            return kind.equals("AU") && (state.equals("OP") || state.equals("PT"));
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }
    }

    private int policy, limit, day, step, pending, posted, stop, ordinal;
    private final Account[] accounts = new Account[ACCOUNTS + 1];
    private final Merchant[] merchants = new Merchant[MERCHANTS + 1];
    private final Entry[] entries = new Entry[SLOTS + 1];
    private Request q;
    private Response r;

    private Candidate() {
        // Row zero supplies blank data for a missing key.
        for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
        for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
        for (int i = 0; i <= SLOTS; i++) entries[i] = new Entry();
    }

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            desk.restore(line.substring(1));
            line = input.readLine();
        }
        while (line != null && !line.equals(".") && !line.isEmpty()) {
            boolean checkpoint = line.equals("!");
            output.write(checkpoint ? desk.snapshot() : desk.handle(line));
            output.write('\n');
            output.flush();
            if (checkpoint) break;
            line = input.readLine();
        }
    }

    // A private, fixed-order list of decimal fields and two-letter codes.
    // The same image is used for rollback, excluding request and response.
    private static void put(StringBuilder b, int... values) {
        for (int value : values) b.append(value).append(',');
    }

    private String snapshot() {
        StringBuilder b = new StringBuilder(4096);
        put(b, policy, limit, day, step, pending, posted, stop, ordinal);
        for (int i = 1; i <= ACCOUNTS; i++) {
            Account a = accounts[i];
            put(b, a.tier, a.lock, a.free, a.held, a.load, a.out, a.in, a.spend, a.ops);
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            Merchant m = merchants[i];
            put(b, m.category, m.book, m.pay, m.pending, m.gross, m.back, m.sales, m.returns, m.items);
        }
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            b.append(t.kind).append(',').append(t.state).append(',');
            put(b, t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy, t.limit,
                t.amount, t.fee, t.expiry, t.left, t.reserved, t.back, t.open,
                t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
        }
        return b.toString();
    }

    private static int take(StringTokenizer fields) {
        return Integer.parseInt(fields.nextToken());
    }

    private void restore(String image) {
        StringTokenizer f = new StringTokenizer(image, ",");
        policy = take(f);
        limit = take(f);
        day = take(f);
        step = take(f);
        pending = take(f);
        posted = take(f);
        stop = take(f);
        ordinal = take(f);
        for (int i = 1; i <= ACCOUNTS; i++) {
            Account a = accounts[i];
            a.tier = take(f);
            a.lock = take(f);
            a.free = take(f);
            a.held = take(f);
            a.load = take(f);
            a.out = take(f);
            a.in = take(f);
            a.spend = take(f);
            a.ops = take(f);
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            Merchant m = merchants[i];
            m.category = take(f);
            m.book = take(f);
            m.pay = take(f);
            m.pending = take(f);
            m.gross = take(f);
            m.back = take(f);
            m.sales = take(f);
            m.returns = take(f);
            m.items = take(f);
        }
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            t.kind = f.nextToken();
            t.state = f.nextToken();
            t.seq = take(f);
            t.day = take(f);
            t.serial = take(f);
            t.ac = take(f);
            t.mc = take(f);
            t.ref = take(f);
            t.code = take(f);
            t.policy = take(f);
            t.limit = take(f);
            t.amount = take(f);
            t.fee = take(f);
            t.expiry = take(f);
            t.left = take(f);
            t.reserved = take(f);
            t.back = take(f);
            t.open = take(f);
            t.endDay = take(f);
            t.endSerial = take(f);
            t.endCode = take(f);
            t.endStep = take(f);
            t.ordinal = take(f);
        }
    }

    private long summary() {
        // The optional family marks remain at their initialized value of zero.
        long total = policy + limit + day + step + pending + posted + stop + ordinal;
        for (Account a : accounts) {
            total += a.tier + a.lock + a.free + a.held + a.load + a.out + a.in + a.spend + a.ops;
        }
        for (Merchant m : merchants) {
            total += m.category + m.book + m.pay + m.pending + m.gross + m.back + m.sales + m.returns + m.items;
        }
        for (Entry t : entries) {
            if (t.empty()) continue;
            total += 1 + t.seq + t.day + t.serial + t.ac + t.mc + t.ref + t.code + t.policy + t.limit
                    + t.amount + t.fee + t.expiry + t.left + t.reserved + t.back + t.open
                    + t.endDay + t.endSerial + t.endCode + t.endStep + t.ordinal;
            if (t.state.equals("OP") || t.state.equals("PT")) total++;
        }
        return total % 1_000_000_000L;
    }

    private static String digits(long value, int width) {
        String number = Long.toString(value);
        return "0".repeat(width - number.length()) + number;
    }

    private static String signed(int value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    private String response() {
        int key = q.slot == 0 ? q.ref : q.slot;
        Entry t = entries[key];
        int ac = q.ac == 0 ? t.ac : q.ac;
        int mc = q.mc == 0 ? t.mc : q.mc;
        Account a = accounts[ac];
        Merchant m = merchants[mc];
        return String.join("|",
            r.status, q.op, digits(q.serial, 3), r.flag, digits(policy, 2), digits(day, 3), digits(limit, 6),
            digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2),
            digits(a.free, 10), digits(a.held, 10), digits(a.spend, 10),
            digits(mc, 2), digits(m.category, 2), digits(m.book, 10), digits(m.pay, 10), digits(m.pending, 10),
            digits(key, 2), t.kind, t.state, digits(t.ref, 2), digits(t.amount, 6), digits(t.fee, 6),
            digits(t.left, 6), digits(t.reserved, 6), digits(t.back, 6), digits(t.open, 6),
            digits(t.expiry, 3), digits(t.endDay, 3), digits(t.ordinal, 2),
            digits(stop, 2), digits(pending, 2), digits(posted, 2),
            digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net), digits(r.audit, 9),
            digits(step, 3), digits(summary(), 9));
    }

    private static final class Rejection extends RuntimeException {
        Rejection(String status) {
            super(status, null, false, false);
        }
    }

    private static void require(boolean condition, String status) {
        if (!condition) throw new Rejection(status);
    }

    private String handle(String line) {
        q = new Request(line);
        r = new Response();
        String before = snapshot();
        try {
            dispatch();
        } catch (Rejection e) {
            r.finish(e.getMessage(), "E");
            r.count = r.base = r.fees = r.net = 0;
        }
        if (q.mode == 'F' && r.flag.equals("C")) r.finish("KUND", "U");
        if (r.flag.equals("C") || r.flag.equals("I")) {
            step++;
        } else {
            restore(before);
        }
        return response();
    }

    private void dispatch() {
        require(policy != 0 || q.op.equals("CF"), "KREQ");
        if (q.op.equals("DY")) {
            require(q.day > day, "KDAY");
        } else if (policy != 0) {
            require(q.day == day, "KDAY");
        }
        if (q.mode == 'R') {
            require(q.op.equals("BP"), "KMOD");
            require(stop != 0, "KNOR");
        } else if (stop != 0) {
            switch (q.op) {
                case "QA", "QM", "QT", "RC", "ST" -> { }
                default -> throw new Rejection("KBSY");
            }
        }
        switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> query();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> throw new Rejection("KUNK");
        }
    }

    private Entry insert(String state, int fee) {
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
        entries[q.slot] = t;
        return t;
    }

    private void close(Entry t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = step + 1;
    }

    private static int stamp(int seq, int day, int serial) {
        return seq * 1_000_000 + day * 1000 + serial;
    }

    private void seed() {
        require(q.slot == 0 && q.ref == 0, "KARG");
        require(q.code >= 1 && q.code <= 4, "KCOD");
        switch (q.op) {
            case "CF" -> {
                require(q.ac == 0 && q.mc == 0, "KARG");
                require(q.amount >= 20000 && q.amount <= 300000, "KAMT");
                if (policy == q.code && limit == q.amount) {
                    r.finish("KCFG", "S");
                    return;
                }
                policy = q.code;
                limit = q.amount;
                day = q.day;
                r.finish("KCFG", "C");
            }
            case "OA" -> {
                require(q.ac > 0 && q.mc == 0, "KARG");
                require(q.amount >= 10000 && q.amount <= 300000, "KAMT");
                Account a = accounts[q.ac];
                require(a.tier == 0, "KDUP");
                a.tier = q.code;
                a.free = r.net = q.amount;
                r.finish("KACT", "C");
            }
            case "OM" -> {
                require(q.mc > 0 && q.ac == 0, "KARG");
                require(q.amount == 0, "KAMT");
                Merchant m = merchants[q.mc];
                require(m.category == 0, "KDUP");
                m.category = q.code;
                r.finish("KMER", "C");
            }
        }
        r.count = 1;
        r.base = q.amount;
        r.audit = stamp(step + 1, q.day, q.serial);
    }

    private void query() {
        require(q.ref == 0 && q.amount == 0 && q.code == 0, "KARG");
        switch (q.op) {
            case "QA" -> {
                require(q.ac > 0 && q.mc == 0 && q.slot == 0, "KARG");
                Account a = accounts[q.ac];
                require(a.tier != 0, "KMIS");
                r.count = a.ops;
                r.base = a.load + a.in;
                for (Entry t : entries) {
                    if (t.ac == q.ac && t.day == day && t.funding()) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
            }
            case "QM" -> {
                require(q.mc > 0 && q.ac == 0 && q.slot == 0, "KARG");
                require(merchants[q.mc].category != 0, "KMIS");
                dailySales(q.mc);
            }
            case "QT" -> {
                require(q.slot > 0 && q.ac == 0 && q.mc == 0, "KARG");
                Entry t = entries[q.slot];
                require(!t.empty(), "KMIS");
                r.add(t.amount, t.fee, 0);
                r.audit = stamp(t.seq, t.day, t.serial);
            }
        }
        r.finish("KGET", "S");
    }

    // All policies, tiers and categories use the same one-based indexing.
    private static int pick(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private int cap(int percent) {
        return limit * percent / 100;
    }

    private void funding() {
        require(q.mc == 0 && q.ref == 0, "FARG");
        require(q.ac > 0, "FACC");
        Account a = accounts[q.ac];
        if (q.op.equals("LK")) {
            require(q.slot == 0 && q.amount == 0, "FARG");
            require(q.code <= 2, "FOPT");
            require(a.tier != 0, "FACC");
            r.audit = a.ops;
            if (a.lock == q.code) {
                r.finish("FSAM", "S");
            } else {
                a.lock = q.code;
                r.count = 1;
                r.finish("FLCK", "C");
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
        require(entries[q.slot].empty(), "FDUP");
        require(a.tier != 0, "FACC");
        Account recipient = transfer ? accounts[q.code] : a;
        if (transfer) require(recipient.tier != 0, "FREC");
        require(a.lock == 0 || (a.lock == 1 && load), "FBLK");
        if (transfer) require(recipient.lock < 2, "FFRZ");

        int withdrawals = fundingHistory(q.ac);
        senderLimits(a, load);
        if (transfer) fundingHistory(q.code);
        if (load || transfer) inflowLimits(recipient, transfer);
        int fee = switch (q.op) {
            case "LD" -> loadFee(a);
            case "WD" -> withdrawalFee(a, withdrawals);
            default -> transferFee(a, recipient);
        };
        if (load) {
            require(fee < q.amount, "FNET");
        } else {
            require(a.free >= q.amount + fee, "FBAL");
        }
        int net = (load ? q.amount : -q.amount) - fee;
        require(a.free + (long) net >= 0 && a.free + (long) net <= 9_999_999_999L, "FRNG");
        if (transfer) require(recipient.free + (long) q.amount <= 9_999_999_999L, "FRNG");

        int priorFree = a.free, priorOut = a.out, priorOps = a.ops;
        int priorReceipt = recipient.free, priorIn = recipient.in;
        int priorHeld = a.held, recipientHeld = recipient.held;
        Entry t = insert("OK", fee);
        a.free += net;
        a.ops++;
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
            r.finish("FLOD", "C");
        } else {
            a.out += q.amount;
            if (transfer) {
                recipient.free += q.amount;
                recipient.in += q.amount;
                require(t.is("TR", "OK") && t.seq == step + 1 && t.day == day && t.serial == q.serial
                        && t.ref == 0 && t.ac == q.ac && t.code == q.code && t.amount == q.amount
                        && t.fee == fee && a.free + t.amount + fee == priorFree
                        && recipient.free - t.amount == priorReceipt && a.out - t.amount == priorOut
                        && recipient.in - t.amount == priorIn && a.ops - 1 == priorOps
                        && a.held == priorHeld && recipient.held == recipientHeld, "FCHK");
            }
            r.audit = a.out;
            r.finish(transfer ? "FXFR" : "FWDR", "C");
        }
        r.add(q.amount, fee, net);
    }

    // Reconstruct each side independently. Only withdrawals affect the
    // weekday service charge, while all three kinds count as initiations.
    private int fundingHistory(int ac) {
        int loaded = 0, out = 0, in = 0, ops = 0, withdrawals = 0;
        for (Entry t : entries) {
            if (t.day != day || !t.funding()) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            require(t.state.equals("OK") && t.amount > 0 && t.ref == 0 && t.mc == 0
                    && t.seq > 0 && t.seq <= step, "FLED");
            if (t.ac != ac) {
                in += t.amount;
            } else {
                ops++;
                if (t.kind.equals("LD")) loaded += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        Account a = accounts[ac];
        require(a.load == loaded && a.out == out && a.in == in && a.ops == ops, "FLED");
        return withdrawals;
    }

    private void senderLimits(Account a, boolean load) {
        int maxOps = pick(a.tier, 5, 8, 12, 18) + pick(policy, 0, 0, 2, -1);
        require(a.ops < maxOps, "FOPS");
        if (load) {
            int percent = pick(a.tier, 100, 125, 150, 200) + pick(policy, 0, 20, 0, -15);
            require(a.load + q.amount <= cap(percent), "FLIM");
        } else {
            int percent = pick(a.tier, 75, 100, 125, 150) + pick(policy, 0, 0, 25, -15);
            require(a.out + q.amount <= cap(percent), "FOUT");
        }
    }

    private void inflowLimits(Account a, boolean transfer) {
        if (transfer) {
            int receipts = pick(a.tier, 75, 100, 125, 175) + pick(policy, 0, 0, 25, -15);
            require(a.in + q.amount <= cap(receipts), "FRCV");
        }
        int combined = pick(a.tier, 125, 160, 200, 250) + pick(policy, 0, 20, 25, -15);
        require(a.in + a.load + q.amount <= cap(combined), "FINC");
    }

    private int loadFee(Account a) {
        int rate = pick(policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycleDay = (day - 1) % 30 + 1;
        int waived = 0;
        if ((cycleDay == 1 || cycleDay == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        int billed = q.amount - waived;
        int lower = Math.min(billed, Math.max(0, limit / 3 - a.load - waived));
        long raw = (long) lower * rate + (long) (billed - lower) * (rate + 25);
        if (q.code == 1) return roundedFee(raw + 200000 + q.amount * 10L, 25, 1700);
        return roundedFee(raw, billed == 0 ? 0 : 2, 950);
    }

    private int withdrawalFee(Account a, int withdrawals) {
        int rate = pick(a.tier, 85, 70, 55, 40);
        int band = pick(a.tier, 10000, 20000, 35000, 50000);
        int service = pick(policy, 30, 50, 15, 70);
        if ((day - 1) % 7 >= 5) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + (long) q.amount * rate + Math.max(0, q.amount - band) * 30L;
        return q.code == 1 ? roundedFee(raw, 75, 2500) : roundedFee(raw, 10, 1800);
    }

    private int transferFee(Account a, Account recipient) {
        int sent = 0, received = 0;
        Entry latest = entries[0];
        for (Entry t : entries) {
            if (!t.kind.equals("TR") || t.day != day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int commonTier = Math.min(a.tier, recipient.tier);
        int pairPercent = pick(commonTier, 60, 80, 100, 125) + pick(policy, 0, 0, 15, -10);
        require(sent + q.amount <= cap(pairPercent), "FPRL");

        // All newly matched volume consumes the return allowance. Only
        // the part reversing the latest opposite leg earns the lower rate.
        int reversed = 0;
        if (received > sent) {
            int offset = Math.min(received - sent, q.amount);
            require(sent + offset <= cap(pick(policy, 30, 25, 50, 15)), "FREV");
            if (latest.ac == q.code && latest.code == q.ac) reversed = Math.min(offset, latest.amount);
        }
        int rate = pick(policy, 35, 45, 25, 55) - 2 * (a.tier + recipient.tier);
        if ((day - 1) % 7 >= 5) rate += 8;
        int ordinary = q.amount - reversed;
        long raw = (long) ordinary * rate + Math.max(0, ordinary - 30000) * 10L
                + reversed * 5L + (sent > 0 ? 80000 : 0);
        return roundedFee(raw, 1, 900);
    }

    private int roundedFee(long raw, int min, int max) {
        require(raw >= 0 && min >= 0 && min <= max && max <= 999999, "FFEE");
        long fee;
        if (!q.op.equals("TR") && q.code == 1) {
            fee = (raw + 49999) / 50000 * 5;
        } else {
            fee = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && fee % 2 == 1)) fee++;
        }
        return (int) Math.min(max, Math.max(min, fee));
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
        if (authorize || capture) require(entries[q.slot].empty(), "ADUP");
        if (authorize) {
            placeHold(a, m.category);
        } else {
            Entry h = entries[q.ref];
            require(h.kind.equals("AU"), "AREF");
            require(h.ac == q.ac && h.mc == q.mc, "AOWN");
            require(h.liveHold(), "ADON");
            if (h.state.equals("OP")) {
                require(h.left == h.amount && h.reserved == h.fee, "ABAL");
            } else {
                require(h.left < h.amount, "ABAL");
            }
            require(q.day < h.expiry, "ALAT");
            if (capture) {
                require(q.amount <= h.left, "AOVR");
                require(q.code == 0 || q.amount == h.left, "AFUL");
                captureHold(h, a, m);
            } else {
                release(h);
                r.finish("AVOI", "C");
            }
        }
        r.audit = a.held;
    }

    private int purchaseCap(Account a) {
        return cap(pick(a.tier, 100, 150, 200, 300));
    }

    private void placeHold(Account a, int category) {
        int count = 0, principal = 0, fees = 0;
        for (Entry h : entries) {
            if (h.ac != q.ac || !h.liveHold()) continue;
            require(h.left > 0 && h.left <= h.amount && h.reserved <= h.fee, "ABAL");
            count++;
            principal += h.left;
            fees += h.reserved;
        }
        require(principal + fees == a.held, "ABAL");
        require(q.amount <= limit, "ALIM");
        require(count < pick(a.tier, 3, 5, 7, 10), "ACNT");
        require(principal + q.amount <= purchaseCap(a), "ARSK");
        int expiry = expirationDay(category);
        int fee = purchaseFee(category);
        int debit = q.amount + fee;
        require(a.free >= debit, "AFND");
        Entry h = insert("OP", fee);
        h.expiry = expiry;
        h.left = q.amount;
        h.reserved = fee;
        a.free -= debit;
        a.held += debit;
        r.add(q.amount, fee, -debit);
        r.finish("AHLD", "C");
    }

    private int expirationDay(int category) {
        if (q.code == 1) return q.day + 1;
        require(q.code != 2 || category >= 3, "AOPT");
        int duration = pick(category, 2, 3, 5, 7);
        switch (policy) {
            case 2 -> duration = Math.min(duration, 3);
            case 3 -> duration = Math.max(duration, 4);
            case 4 -> duration++;
        }
        if (q.code == 2) duration += pick(policy, 3, 2, 5, 7);
        return q.day + duration;
    }

    private int purchaseFee(int category) {
        int rate = switch (policy) {
            case 1 -> pick(category, 65, 85, 120, 140);
            case 2 -> pick(category, 75, 120, 150, 175);
            case 3 -> pick(category, 40, 60, 95, 130);
            case 4 -> pick(category, 90, 100, 135, 125);
            default -> throw new Rejection("AARG");
        };
        int fee = (q.amount * rate + 5000) / 10000;
        fee = Math.max(fee, pick(policy, 5, 2, 10, 1));
        if (q.code == 2) fee += pick(policy, 25, 15, 40, 30);
        return Math.min(fee, pick(policy, 1800, 2400, 1200, 3000));
    }

    private void captureHold(Entry h, Account a, Merchant m) {
        int queueSize = 0, due = 0, spend = 0;
        for (Entry t : entries) {
            if (!t.kind.equals("CA") || t.state.equals("RJ")) continue;
            if (t.state.equals("QU")) {
                queueSize++;
                if (t.mc == q.mc) due += t.amount;
            } else {
                require(t.state.equals("PO"), "ABAL");
            }
            if (t.day == q.day && t.ac == q.ac) spend += t.amount;
        }
        require(queueSize == pending && due == m.pending && spend == a.spend, "ABAL");
        require(a.spend + q.amount <= purchaseCap(a), "ADAY");

        // Every prior child, including a rejected one, consumed an allocation.
        int priorBase = 0, priorFee = 0;
        for (Entry t : entries) {
            if (t.kind.equals("CA") && t.ref == q.ref) {
                require(t.ac == q.ac && t.mc == q.mc, "ABAL");
                priorBase += t.amount;
                priorFee += t.fee;
            }
        }
        require(h.amount > 0 && priorBase + h.left == h.amount && priorFee + h.reserved == h.fee, "ABAL");
        int through = priorBase + q.amount;
        int fee = through == h.amount ? h.reserved : (int) ((long) h.fee * through / h.amount) - priorFee;
        draw(h, q.amount, fee);
        insert("QU", fee);
        m.pending += q.amount;
        pending++;
        a.spend += q.amount;
        r.add(q.amount, fee, 0);
        r.finish("ACAP", "C");
    }

    private void draw(Entry h, int principal, int fee) {
        Account a = accounts[h.ac];
        require(h.left > 0 && h.left <= h.amount && h.reserved <= h.fee
                && a.held >= h.left + h.reserved, "ABAL");
        require(principal >= 1 && principal <= h.left, "AOVR");
        require(fee >= 0 && fee <= h.reserved, "ABAL");
        require(principal == h.left ? fee == h.reserved : q.op.equals("CA"), "ABAL");
        a.held -= principal + fee;
        h.left -= principal;
        h.reserved -= fee;
        if (h.left > 0) h.state = "PT";
        else close(h, q.op.equals("CA") ? "CL" : q.op);
    }

    private void release(Entry h) {
        int principal = h.left, fee = h.reserved;
        draw(h, principal, fee);
        accounts[h.ac].free += principal + fee;
        r.add(principal, fee, principal + fee);
    }

    private void expire() {
        for (Entry h : entries) {
            if (h.liveHold() && h.expiry <= q.day) {
                require(accounts[h.ac].tier != 0, "AACC");
                require(merchants[h.mc].category != 0, "AMER");
                release(h);
            }
        }
        for (Account a : accounts) r.audit += a.held;
        if (r.count == 0) r.finish("ANIL", "S");
        else r.finish("AEXP", "C");
    }

    // Settlement and aftercare cross-check the same stored totals.
    private void verifyWallet(int ac, String error) {
        Account a = accounts[ac];
        int held = 0, spend = 0, load = 0, out = 0, in = 0, ops = 0;
        for (Entry t : entries) {
            if (t.ac == ac && t.liveHold()) held += t.left + t.reserved;
            if (t.day != day) continue;
            if (t.kind.equals("TR") && t.code == ac) in += t.amount;
            if (t.ac != ac) continue;
            if (t.funding()) {
                ops++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
            } else if (t.kind.equals("CA") && !t.state.equals("RJ")) {
                spend += t.amount;
            }
        }
        require(a.held == held && a.spend == spend && a.load == load && a.out == out
                && a.in == in && a.ops == ops, error);
    }

    private void verifyMerchant(int mc, String error) {
        Merchant m = merchants[mc];
        int due = 0, gross = 0, returned = 0, reserved = 0, items = 0, sales = 0, returns = 0;
        for (Entry t : entries) {
            if (t.mc != mc) continue;
            if (t.is("CA", "QU")) {
                due += t.amount;
            } else if (t.is("CA", "PO")) {
                gross += t.amount;
                if (t.endDay == day) {
                    items++;
                    sales += t.amount;
                }
            } else if (t.is("DS", "OP")) {
                reserved += t.amount;
            } else if (t.is("DS", "AC") || t.is("RF", "OK")) {
                returned += t.amount;
                if ((t.kind.equals("DS") ? t.endDay : t.day) == day) returns += t.amount;
            }
        }
        require(m.pending == due && m.gross == gross && m.back == returned && m.book == gross - returned
                && m.pay == m.book - reserved && m.items == items && m.sales == sales && m.returns == returns,
                error);
    }

    private record Allocation(int principal, int fee) {}

    // Once a hold is released its recorded remainder is zero. Recover the
    // released amounts from all of its captures, in any settlement state.
    private Allocation allocation(int parent, String error) {
        Entry h = entries[parent];
        require(h.kind.equals("AU") && h.ref == 0 && h.seq > 0 && h.seq <= step
                && h.day <= day && accounts[h.ac].tier != 0 && merchants[h.mc].category != 0, error);
        int principal = h.amount, fee = h.fee, lastDraw = 0;
        for (Entry t : entries) {
            if (!t.kind.equals("CA") || t.ref != parent) continue;
            require(t.ac == h.ac && t.mc == h.mc && t.seq > h.seq && t.seq <= step
                    && t.day >= h.day && t.day < h.expiry && t.amount > 0
                    && t.amount <= principal && t.fee <= fee, error);
            principal -= t.amount;
            fee -= t.fee;
            lastDraw = Math.max(lastDraw, t.seq);
        }
        switch (h.state) {
            case "OP", "PT" -> {
                require(principal == h.left && principal > 0 && fee == h.reserved && h.endStep == 0, error);
                require((lastDraw == 0) == h.state.equals("OP"), error);
            }
            case "CL" -> require(principal == 0 && fee == 0 && lastDraw == h.endStep, error);
            case "VO", "EX" -> require(principal > 0 && lastDraw < h.endStep
                    && h.endStep > h.seq && h.endStep <= step, error);
            default -> throw new Rejection(error);
        }
        return new Allocation(principal, fee);
    }

    private record Claims(int available, int openCount, boolean conflict) {}

    private Claims claims(int saleKey, String error) {
        Entry sale = entries[saleKey];
        int realized = 0, disputed = 0, count = 0;
        boolean conflict = false;
        for (Entry t : entries) {
            if (t.ref != saleKey || t.empty()) continue;
            require(sale.state.equals("PO") && t.ac == sale.ac && t.mc == sale.mc
                    && t.day >= sale.endDay && t.day <= day && t.seq > sale.endStep && t.seq <= step
                    && t.amount > 0 && t.amount <= sale.amount && t.fee == 0, error);
            if (t.kind.equals("RF")) {
                require(t.state.equals("OK") && t.endStep == 0, error);
                realized += t.amount;
            } else {
                require(t.kind.equals("DS"), error);
                if (t.state.equals("OP")) {
                    require(t.endStep == 0 && t.endDay == 0, error);
                    count++;
                    disputed += t.amount;
                    if (t.code == q.code) conflict = true;
                } else {
                    require(t.endStep > t.seq && t.endStep <= step && t.endDay >= t.day && t.endDay <= day, error);
                    if (t.state.equals("AC")) {
                        realized += t.amount;
                    } else {
                        require(t.state.equals("MC"), error);
                        if (t.code == q.code) conflict = true;
                    }
                }
            }
        }
        require(sale.back == realized && sale.open == disputed && realized + disputed <= sale.amount, error);
        return new Claims(sale.amount - realized - disputed, count, conflict);
    }

    private void settlement() {
        require(q.amount == 0, "BARG");
        switch (q.op) {
            case "BP" -> {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0 && q.code == 0, "BARG");
                if (q.mode == 'F') require(q.slot > 0, "BSTP");
                else require(q.slot == 0, "BARG");
            }
            case "RJ" -> {
                require(q.slot == 0, "BARG");
                require(q.code <= 3, "BOPT");
                require(accounts[q.ac].tier != 0, "BACC");
                require(merchants[q.mc].category != 0, "BMER");
                rejectionReason();
            }
            case "RC" -> {
                require(q.ac == 0 && q.slot == 0 && q.ref == 0, "BARG");
                require(q.code <= 4, "BOPT");
                require(merchants[q.mc].category != 0, "BMER");
            }
            case "DY" -> require(q.ac == 0 && q.mc == 0 && q.slot == 0 && q.ref == 0 && q.code == 0, "BARG");
        }
        ArrayList<Integer> waiting = queue();
        for (int i = 1; i <= SLOTS; i++) {
            if (entries[i].kind.equals("AU")) allocation(i, "BSRC");
        }
        for (int i = 1; i <= SLOTS; i++) {
            if (entries[i].kind.equals("CA")) claims(i, "BADJ");
        }
        for (int i = 1; i <= MERCHANTS; i++) verifyMerchant(i, "BLED");
        switch (q.op) {
            case "BP" -> postBatch(waiting);
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            case "DY" -> closeDay();
        }
    }

    private void rejectionReason() {
        Entry t = entries[q.ref];
        require(t.kind.equals("CA"), "BREF");
        require(t.ac == q.ac && t.mc == q.mc, "BOWN");
        require(t.state.equals("QU"), "BDON");
        if (q.code == 1) require(t.day == day, "BAGE");
        if (q.code == 2) require(t.day < day, "BAGE");
        if (q.code == 3) {
            for (Entry other : entries) {
                if (other.kind.equals("CA") && other.ref == t.ref && other.seq < t.seq
                        && other.day == t.day && other.amount == t.amount
                        && (other.state.equals("QU") || other.state.equals("PO"))) return;
            }
            throw new Rejection("BTWN");
        }
    }

    private ArrayList<Integer> queue() {
        ArrayList<Integer> waiting = new ArrayList<>();
        Entry[] settled = new Entry[SLOTS + 1];
        int sales = 0, retired = 0;
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            if (!t.kind.equals("CA")) continue;
            Entry h = entries[t.ref];
            require(h.kind.equals("AU") && h.ac == t.ac && h.mc == t.mc
                    && t.seq > h.seq && t.seq <= step && t.day >= h.day && t.day <= day
                    && t.day < h.expiry && t.amount > 0 && t.amount <= h.amount && t.fee <= h.fee, "BSRC");
            if (t.state.equals("QU")) {
                waiting.add(i);
                require(t.ordinal == 0 && t.endStep == 0 && t.endDay == 0
                        && t.endCode == 0 && t.endSerial == 0, "BORD");
            } else {
                require(t.state.equals("PO") || t.state.equals("RJ"), "BQUE");
                if (t.state.equals("PO")) sales++;
                retired++;
                require(t.ordinal > 0 && t.ordinal <= ordinal && settled[t.ordinal] == null, "BORD");
                settled[t.ordinal] = t;
            }
        }
        require(waiting.size() == pending && sales == posted && retired == ordinal, "BQUE");
        for (int i = 1; i <= ordinal; i++) {
            Entry t = settled[i];
            require(t != null && t.endStep > t.seq && t.endStep <= step
                    && t.endDay >= t.day && t.endDay <= day && t.endSerial > 0, "BORD");
            if (i > 1) {
                Entry prior = settled[i - 1];
                require(t.endStep >= prior.endStep && t.endDay >= prior.endDay, "BORD");
                if (prior.endStep == t.endStep) {
                    require(t.state.equals("PO") && prior.state.equals("PO")
                            && t.endDay == prior.endDay && t.endSerial == prior.endSerial, "BORD");
                }
            }
        }
        if (stop != 0) require(!waiting.isEmpty() && waiting.get(0) == stop, "BCHK");
        if (q.op.equals("BP")) {
            if (q.mode == 'F') require(waiting.contains(q.slot), "BSTP");
            if (q.mode == 'R') require(stop != 0, "BCHK");
        }
        return waiting;
    }

    private void postBatch(ArrayList<Integer> waiting) {
        if (waiting.isEmpty()) {
            r.finish("BEMP", "S");
            return;
        }
        for (int key : waiting) {
            if (q.mode == 'F' && key == q.slot) {
                stop = key;
                r.finish("BINT", "I");
                return;
            }
            retire(entries[key], false);
        }
        stop = 0;
        r.finish(q.mode == 'R' ? "BRES" : "BPOS", "C");
    }

    private void retire(Entry t, boolean reject) {
        Merchant m = merchants[t.mc];
        require(t.is("CA", "QU") && pending > 0 && ordinal < SLOTS && m.pending >= t.amount, "BQUE");
        m.pending -= t.amount;
        pending--;
        t.ordinal = ++ordinal;
        close(t, reject ? "RJ" : "PO");
        r.add(t.amount, t.fee, reject ? t.amount + t.fee : t.amount);
        if (reject) {
            r.audit = m.pending;
        } else {
            posted++;
            m.items++;
            m.gross += t.amount;
            m.book += t.amount;
            m.pay += t.amount;
            m.sales += t.amount;
            if (t.day < day) r.audit += t.amount;
        }
    }

    private void rejectCapture() {
        verifyWallet(q.ac, "BWAL");
        Account a = accounts[q.ac];
        Entry t = entries[q.ref];
        require(a.free + (long) t.amount + t.fee <= 9_999_999_999L
                && (t.day != day || a.spend >= t.amount), "BWAL");
        retire(t, true);
        a.free += t.amount + t.fee;
        if (t.day == day) a.spend -= t.amount;
        r.finish("BREJ", "C");
    }

    private void reconcile() {
        if (q.code == 1) {
            dailySales(q.mc);
        } else {
            for (Entry t : entries) {
                if (t.mc != q.mc) continue;
                if (q.code == 0 && t.is("CA", "PO")) {
                    r.add(t.amount, t.fee, 0);
                } else if (q.code == 2 && t.is("CA", "QU")) {
                    r.add(t.amount, t.fee, t.amount + t.fee);
                    if (t.day < day) r.audit += t.amount;
                } else if (q.code == 3 && t.is("CA", "RJ")) {
                    r.add(t.amount, t.fee, t.amount + t.fee);
                    if (t.day == t.endDay) r.audit += t.amount;
                } else if (q.code == 4 && t.is("DS", "OP")) {
                    r.add(t.amount, 0, -t.amount);
                    if (t.day < day) r.audit += t.amount;
                }
            }
            if (q.code == 0) {
                r.net = merchants[q.mc].book;
                r.audit = merchants[q.mc].pay;
            }
        }
        r.finish("BREC", "S");
    }

    private void dailySales(int mc) {
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc != 0 && i != mc) continue;
            Merchant m = merchants[i];
            r.count += m.items;
            r.base += m.sales;
            r.net += m.sales - m.returns;
        }
        for (Entry t : entries) {
            if (!t.is("CA", "PO") || t.endDay != day || (mc != 0 && t.mc != mc)) continue;
            r.fees += t.fee;
            if (q.op.equals("RC") && t.day < day) r.audit += t.amount;
        }
    }

    private void closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) verifyWallet(i, "BWAL");
        dailySales(0);
        for (Merchant m : merchants) {
            r.audit += m.pending;
            m.items = m.sales = m.returns = 0;
        }
        for (Account a : accounts) a.load = a.out = a.in = a.spend = a.ops = 0;
        day = q.day;
        r.finish("BDAY", "C");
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
        require(accounts[q.ac].tier != 0, "DACC");
        if (q.op.equals("ST")) {
            verifyWallet(q.ac, "DLED");
            statement();
            return;
        }
        require(q.mc > 0 && q.ref > 0, "DARG");
        Merchant m = merchants[q.mc];
        require(m.category != 0, "DMRC");
        if (q.slot != 0) require(entries[q.slot].empty(), "DUSE");

        int saleKey = q.ref;
        if (q.op.equals("RV")) {
            Entry dispute = entries[q.ref];
            require(dispute.kind.equals("DS"), "DREF");
            require(dispute.ac == q.ac && dispute.mc == q.mc, "DOWN");
            require(dispute.state.equals("OP"), "DONE");
            saleKey = dispute.ref;
        }
        Entry sale = entries[saleKey];
        require(sale.kind.equals("CA"), "DREF");
        require(sale.ac == q.ac && sale.mc == q.mc, "DOWN");
        require(sale.state.equals("PO"), "DPOS");
        require(sale.ordinal > 0 && sale.ordinal <= ordinal && sale.endStep > sale.seq
                && sale.endStep <= step && sale.endDay >= sale.day && sale.endDay <= day, "DLED");
        Entry h = entries[sale.ref];
        require(h.kind.equals("AU") && h.ac == q.ac && h.ref == 0 && h.seq != 0, "DLED");
        require(h.mc == q.mc, "DOWN");
        allocation(sale.ref, "DLED");
        verifyWallet(q.ac, "DLED");
        verifyMerchant(q.mc, "DLED");
        Claims history = claims(saleKey, "DLED");
        // Once verified, available principal survives later business rejections.
        r.audit = history.available();
        if (q.op.equals("RV")) {
            resolve(sale, entries[q.ref], m);
        } else {
            adjust(sale, m, history);
        }
    }

    private void adjust(Entry sale, Merchant m, Claims history) {
        boolean dispute = q.op.equals("DS");
        int window = pick(sale.policy, 14, 21, 30, 45);
        if (m.category == 3) window += 7;
        if (m.category == 4) window -= 7;
        if (dispute) window += 14;
        if (q.code == 1) window = dispute ? 7 : 1;
        if (q.code == 2) window += 14;
        require(day - sale.endDay <= window, "DTIM");

        if (dispute) {
            require(!history.conflict(), "DCON");
            if (history.openCount() > 0) {
                require(policy != 1 && m.category != 4 && q.code != 1, "DCON");
            }
        } else if (q.code == 1) {
            require(history.openCount() == 0, "DCON");
        }
        require(q.amount <= history.available() && q.amount <= m.pay, "DAMT");
        if (q.code == 1) require(q.amount == (dispute ? sale.amount : history.available()), "DFUL");

        insert(dispute ? "OP" : "OK", 0);
        r.add(q.amount, 0, 0);
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            r.finish("DOPN", "C");
        } else {
            credit(sale, m, history.available());
            r.finish("DRFD", "C");
        }
    }

    private void resolve(Entry sale, Entry dispute, Merchant m) {
        if (q.code == 2) {
            int window = pick(dispute.policy, 5, 7, 14, 14);
            if (m.category == 3) window += 3;
            require(day - dispute.day <= window, "DLAT");
        }
        require(dispute.amount <= sale.open && m.pay + dispute.amount <= m.book, "DLED");
        r.add(dispute.amount, 0, 0);
        sale.open -= dispute.amount;
        if (q.code == 1) {
            close(dispute, "AC");
            credit(sale, m, r.audit);
            r.finish("DCRD", "C");
        } else {
            close(dispute, "MC");
            m.pay += dispute.amount;
            r.audit += dispute.amount;
            r.finish("DREL", "C");
        }
    }

    private void credit(Entry sale, Merchant m, int priorAvailable) {
        Account a = accounts[q.ac];
        int amount = r.base;
        if (m.book < m.pay + amount || sale.back + sale.open + amount > sale.amount
                || a.free + (long) amount > 9_999_999_999L || m.back + (long) amount > 9_999_999_999L
                || m.returns + (long) amount > 9_999_999_999L) {
            r.audit = priorAvailable;
            throw new Rejection("DLED");
        }
        m.book -= amount;
        sale.back += amount;
        m.back += amount;
        m.returns += amount;
        a.free += amount;
        r.net = amount;
    }

    private record Event(int step, int key, boolean closing) {}

    private void statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int key = 1; key <= SLOTS; key++) {
            Entry t = entries[key];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            require(t.seq > 0 && t.seq <= step && t.day > 0 && t.day <= day, "DLED");
            events.add(new Event(t.seq, key, false));
            if (t.endStep != 0) {
                require(t.endStep > t.seq && t.endStep <= step && t.endDay >= t.day && t.endDay <= day, "DLED");
                events.add(new Event(t.endStep, key, true));
            }
        }
        // Creation precedes closure at the same step. Batch closures use slot order.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.closing() ? 1 : 0)
                .thenComparingInt(Event::key));
        int firstDay = switch (q.code) {
            case 1 -> day;
            case 2 -> day - 6;
            case 3 -> day - 29;
            default -> 1;
        };
        int lifeNet = 0, lifeLow = 0, high = 0, worstDrop = 0, lastDay = 0;
        for (Event e : events) {
            Entry t = entries[e.key()];
            int eventDay = e.closing() ? t.endDay : t.day;
            require(eventDay >= lastDay, "DLED");
            lastDay = eventDay;
            Allocation movement = e.closing() ? closingEntry(e.key(), t) : openingEntry(t);
            int change = movement.principal() - movement.fee();
            lifeNet += change;
            lifeLow = Math.min(lifeLow, lifeNet);
            if (eventDay >= firstDay) {
                r.add(movement.principal(), movement.fee(), change);
                high = Math.max(high, r.net);
                worstDrop = Math.max(worstDrop, high - r.net);
            }
        }
        int opening = accounts[q.ac].free - lifeNet;
        require(opening >= 10000 && opening <= 300000 && opening + lifeLow >= 0, "DLED");
        r.audit = worstDrop;
        r.finish("DSTT", "S");
    }

    private Allocation openingEntry(Entry t) {
        return switch (t.kind) {
            case "LD" -> new Allocation(t.amount, t.fee);
            case "WD", "AU" -> new Allocation(-t.amount, t.fee);
            case "TR" -> t.ac == q.ac ? new Allocation(-t.amount, t.fee) : new Allocation(t.amount, 0);
            case "RF" -> new Allocation(t.amount, 0);
            case "CA", "DS" -> new Allocation(0, 0);
            default -> throw new Rejection("DLED");
        };
    }

    private Allocation closingEntry(int key, Entry t) {
        if (t.is("AU", "VO") || t.is("AU", "EX")) {
            Allocation released = allocation(key, "DLED");
            return new Allocation(released.principal(), -released.fee());
        }
        if (t.is("CA", "RJ")) return new Allocation(t.amount, -t.fee);
        if (t.is("DS", "AC")) return new Allocation(t.amount, 0);
        require(t.is("AU", "CL") || t.is("CA", "PO") || t.is("DS", "MC"), "DLED");
        return new Allocation(0, 0);
    }
}
