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

    private record Request(String op, int ac, int mc, int slot, int ref, int amount,
                           int day, int code, char mode, int serial) {
        static Request parse(String s) {
            return new Request(s.substring(0, 2), Integer.parseInt(s, 2, 4, 10),
                    Integer.parseInt(s, 4, 6, 10), Integer.parseInt(s, 6, 8, 10),
                    Integer.parseInt(s, 8, 10, 10), Integer.parseInt(s, 10, 16, 10),
                    Integer.parseInt(s, 16, 19, 10), Integer.parseInt(s, 19, 21, 10),
                    s.charAt(21), Integer.parseInt(s, 22, 25, 10));
        }
    }

    private static final class Reply {
        String status;
        char flag = 'C';
        int count;
        long base, fees, net, audit;

        String unchanged(String result) {
            flag = 'S';
            return result;
        }

        String single(String result, long principal, long fee, long change) {
            count = 1;
            base = principal;
            fees = fee;
            net = change;
            return result;
        }
    }

    private static final class Rejection extends RuntimeException {
        Rejection(String result) {
            super(result, null, false, false);
        }
    }

    private static void require(boolean ok, String result) {
        if (!ok) {
            throw new Rejection(result);
        }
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

    private static String digits(long value, int width) {
        String s = Long.toString(value);
        return "0".repeat(width - s.length()) + s;
    }

    private static String signed(long value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    // The 40 immutable slot assignments bound cumulative principal to 16 million
    // cents. Use long for products, running totals and the state summary.
    private static final class Account {
        int tier, lock, free, held;
        int load, out, in, spend, ops;

        void clearDay() {
            load = out = in = spend = ops = 0;
        }
    }

    private static final class Merchant {
        int category, book, pay, pending, gross, back;
        int sales, returns, items;

        void clearDay() {
            sales = returns = items = 0;
        }
    }

    private static final class Entry {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy, limit, amount, fee;
        int expiry, left, reserved, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean occupied() {
            return !kind.equals("00");
        }

        boolean liveHold() {
            return kind.equals("AU") && (state.equals("OP") || state.equals("PT"));
        }

        boolean matches(String type, String phase) {
            return kind.equals(type) && state.equals(phase);
        }
    }

    private int policy, limit, day, step, pending, posted, stop, ordinal;
    private int fundingMark, purchaseMark, settlementMark, careMark;
    private final Account[] accounts = new Account[ACCOUNTS + 1];
    private final Merchant[] merchants = new Merchant[MERCHANTS + 1];
    private final Entry[] entries = new Entry[SLOTS + 1];
    private Request q;
    private Reply r;

    private record Snapshot(String text, long summary) {}
    private Snapshot committed;

    // Reading and writing visit exactly the same fields. Text for a vacant slot
    // is 0000, so a checkpoint never contains spaces or requires escaping.
    private static final class Codec {
        final String input;
        final StringBuilder output;
        int pos;
        long sum;

        Codec(String source) {
            input = source;
            output = source == null ? new StringBuilder(4284) : null;
        }

        int number(int value, int width) {
            if (input == null) {
                output.append(digits(value, width));
            } else {
                value = Integer.parseInt(input, pos, pos + width, 10);
                pos += width;
            }
            sum += value;
            return value;
        }

        String tag(String value) {
            if (input == null) {
                output.append(value);
            } else {
                value = input.substring(pos, pos + 2);
                pos += 2;
            }
            return value;
        }
    }

    private Snapshot snapshot(String source) {
        Codec c = new Codec(source);
        policy = c.number(policy, 2);
        limit = c.number(limit, 6);
        day = c.number(day, 3);
        step = c.number(step, 3);
        pending = c.number(pending, 2);
        posted = c.number(posted, 2);
        stop = c.number(stop, 2);
        ordinal = c.number(ordinal, 2);
        fundingMark = c.number(fundingMark, 9);
        purchaseMark = c.number(purchaseMark, 9);
        settlementMark = c.number(settlementMark, 9);
        careMark = c.number(careMark, 9);
        for (int i = 1; i <= ACCOUNTS; i++) {
            Account a = accounts[i];
            a.tier = c.number(a.tier, 2);
            a.lock = c.number(a.lock, 2);
            a.free = c.number(a.free, 10);
            a.held = c.number(a.held, 10);
            a.load = c.number(a.load, 10);
            a.out = c.number(a.out, 10);
            a.in = c.number(a.in, 10);
            a.spend = c.number(a.spend, 10);
            a.ops = c.number(a.ops, 3);
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            Merchant m = merchants[i];
            m.category = c.number(m.category, 2);
            m.book = c.number(m.book, 10);
            m.pay = c.number(m.pay, 10);
            m.pending = c.number(m.pending, 10);
            m.gross = c.number(m.gross, 10);
            m.back = c.number(m.back, 10);
            m.sales = c.number(m.sales, 10);
            m.returns = c.number(m.returns, 10);
            m.items = c.number(m.items, 3);
        }
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            t.kind = c.tag(t.kind);
            t.state = c.tag(t.state);
            t.seq = c.number(t.seq, 3);
            t.day = c.number(t.day, 3);
            t.serial = c.number(t.serial, 3);
            t.ac = c.number(t.ac, 2);
            t.mc = c.number(t.mc, 2);
            t.ref = c.number(t.ref, 2);
            t.code = c.number(t.code, 2);
            t.policy = c.number(t.policy, 2);
            t.limit = c.number(t.limit, 6);
            t.amount = c.number(t.amount, 6);
            t.fee = c.number(t.fee, 6);
            t.expiry = c.number(t.expiry, 3);
            t.left = c.number(t.left, 6);
            t.reserved = c.number(t.reserved, 6);
            t.back = c.number(t.back, 6);
            t.open = c.number(t.open, 6);
            t.endDay = c.number(t.endDay, 3);
            t.endSerial = c.number(t.endSerial, 3);
            t.endCode = c.number(t.endCode, 2);
            t.endStep = c.number(t.endStep, 3);
            t.ordinal = c.number(t.ordinal, 2);
            if (t.occupied()) {
                c.sum++;
                if (t.state.equals("OP") || t.state.equals("PT")) {
                    c.sum++;
                }
            }
        }
        return new Snapshot(source == null ? c.output.toString() : source, c.sum % 1_000_000_000L);
    }

    private Candidate(String initial) {
        // Row zero stays empty and supplies the display values for absent keys.
        for (int i = 0; i <= ACCOUNTS; i++) {
            accounts[i] = new Account();
        }
        for (int i = 0; i <= MERCHANTS; i++) {
            merchants[i] = new Merchant();
        }
        for (int i = 0; i <= SLOTS; i++) {
            entries[i] = new Entry();
        }
        committed = snapshot(initial);
    }

    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line = reader.readLine();
        String initial = null;
        if (line != null && line.startsWith("@")) {
            initial = line.substring(1);
            line = reader.readLine();
        }
        Candidate desk = new Candidate(initial);
        while (line != null && !line.equals(".") && !line.isEmpty()) {
            if (line.equals("!")) {
                writer.write(desk.committed.text);
                writer.write('\n');
                writer.flush();
                return;
            }
            writer.write(desk.process(Request.parse(line)));
            writer.write('\n');
            writer.flush();
            line = reader.readLine();
        }
    }

    private String process(Request request) {
        q = request;
        r = new Reply();
        try {
            r.status = dispatch();
        } catch (Rejection rejection) {
            r.status = rejection.getMessage();
            r.flag = 'E';
            r.count = 0;
            r.base = r.fees = r.net = 0;
        }
        if (r.flag == 'C' && q.mode == 'F') {
            r.status = "KUND";
            r.flag = 'U';
        }
        if (r.flag == 'C' || r.flag == 'I') {
            step++;
            committed = snapshot(null);
        } else {
            // Preserve the attempted reply, including any audit on rejection.
            snapshot(committed.text);
        }
        return response();
    }

    private String response() {
        int slot = q.slot == 0 ? q.ref : q.slot;
        Entry t = entries[slotKey(slot) ? slot : 0];
        int ac = q.ac == 0 ? t.ac : q.ac;
        int mc = q.mc == 0 ? t.mc : q.mc;
        Account a = accounts[accountKey(ac) ? ac : 0];
        Merchant m = merchants[merchantKey(mc) ? mc : 0];
        return String.join("|",
                r.status, q.op, digits(q.serial, 3), String.valueOf(r.flag),
                digits(policy, 2), digits(day, 3), digits(limit, 6),
                digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2), digits(a.free, 10),
                digits(a.held, 10), digits(a.spend, 10),
                digits(mc, 2), digits(m.category, 2), digits(m.book, 10),
                digits(m.pay, 10), digits(m.pending, 10),
                digits(slot, 2), t.kind, t.state, digits(t.ref, 2), digits(t.amount, 6),
                digits(t.fee, 6), digits(t.left, 6), digits(t.reserved, 6),
                digits(t.back, 6), digits(t.open, 6), digits(t.expiry, 3),
                digits(t.endDay, 3), digits(t.ordinal, 2),
                digits(stop, 2), digits(pending, 2), digits(posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(step, 3), digits(committed.summary, 9));
    }

    private String dispatch() {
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
                case "QA", "QM", "QT", "RC", "ST" -> {}
                default -> throw new Rejection("KBSY");
            }
        }
        return switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> inspect();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchases();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> throw new Rejection("KUNK");
        };
    }

    private String seed() {
        require(q.slot == 0 && q.ref == 0, "KARG");
        require(q.code >= 1 && q.code <= 4, "KCOD");
        String result;
        switch (q.op) {
            case "CF" -> {
                require(q.ac == 0 && q.mc == 0, "KARG");
                require(q.amount >= 20000 && q.amount <= 300000, "KAMT");
                if (q.code == policy && q.amount == limit) {
                    return r.unchanged("KCFG");
                }
                policy = q.code;
                limit = q.amount;
                day = q.day;
                result = "KCFG";
            }
            case "OA" -> {
                require(accountKey(q.ac) && q.mc == 0, "KARG");
                require(q.amount >= 10000 && q.amount <= 300000, "KAMT");
                Account a = accounts[q.ac];
                require(a.tier == 0, "KDUP");
                a.tier = q.code;
                a.free = q.amount;
                result = "KACT";
            }
            default -> {
                require(merchantKey(q.mc) && q.ac == 0, "KARG");
                require(q.amount == 0, "KAMT");
                Merchant m = merchants[q.mc];
                require(m.category == 0, "KDUP");
                m.category = q.code;
                result = "KMER";
            }
        }
        r.audit = (step + 1) * 1_000_000L + q.day * 1000 + q.serial;
        return r.single(result, q.amount, 0, q.op.equals("OA") ? q.amount : 0);
    }

    private String inspect() {
        require(q.ref == 0 && q.amount == 0 && q.code == 0, "KARG");
        switch (q.op) {
            case "QA" -> {
                require(accountKey(q.ac) && q.mc == 0 && q.slot == 0, "KARG");
                Account a = accounts[q.ac];
                require(a.tier != 0, "KMIS");
                r.count = a.ops;
                r.base = a.load + a.in;
                for (Entry t : entries) {
                    if (t.ac == q.ac && t.day == day && isFunding(t)) {
                        r.fees += t.fee;
                    }
                }
                r.net = r.base - a.out - r.fees;
                r.audit = fundingMark;
            }
            case "QM" -> {
                require(merchantKey(q.mc) && q.ac == 0 && q.slot == 0, "KARG");
                require(merchants[q.mc].category != 0, "KMIS");
                dailySales();
                r.audit = settlementMark;
            }
            case "QT" -> {
                require(slotKey(q.slot) && q.ac == 0 && q.mc == 0, "KARG");
                Entry t = entries[q.slot];
                require(t.occupied(), "KMIS");
                r.single("KGET", t.amount, t.fee, 0);
                r.audit = t.seq * 1_000_000L + t.day * 1000 + t.serial;
            }
        }
        return r.unchanged("KGET");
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

    private void finish(Entry t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = step + 1;
    }

    // Funding and transfers

    private static boolean isFunding(Entry t) {
        return t.kind.equals("LD") || t.kind.equals("WD") || t.kind.equals("TR");
    }

    private static int level(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private int capacity(int percent) {
        return limit * percent / 100;
    }

    // Rebuild today's funding activity from immutable creation rows. The
    // withdrawal tariff needs the count of WD rows alone. Settlement and
    // aftercare also reconcile holds and purchases against the same wallet.
    private int checkWallet(int key, String error) {
        Account a = accounts[key];
        int load = 0, out = 0, in = 0, ops = 0, withdrawals = 0;
        int held = 0, spend = 0;
        for (Entry t : entries) {
            if (t.ac == key && t.liveHold()) {
                held += t.left + t.reserved;
            }
            if (t.day != day) {
                continue;
            }
            if (t.ac == key && t.kind.equals("CA") && !t.state.equals("RJ")) {
                spend += t.amount;
            }
            if (!isFunding(t) || (t.ac != key && !(t.kind.equals("TR") && t.code == key))) {
                continue;
            }
            require(t.state.equals("OK") && t.amount > 0 && t.ref == 0 && t.mc == 0
                    && t.seq >= 1 && t.seq <= step, error);
            if (t.ac == key) {
                ops++;
                if (t.kind.equals("LD")) {
                    load += t.amount;
                } else {
                    out += t.amount;
                    if (t.kind.equals("WD")) {
                        withdrawals++;
                    }
                }
            } else {
                in += t.amount;
            }
        }
        require(a.load == load && a.out == out && a.in == in && a.ops == ops, error);
        if (!error.equals("FLED")) {
            require(a.held == held && a.spend == spend, error);
        }
        return withdrawals;
    }

    private String funding() {
        require(q.mc == 0 && q.ref == 0, "FARG");
        require(accountKey(q.ac), "FACC");
        Account a = accounts[q.ac];
        if (q.op.equals("LK")) {
            require(q.slot == 0 && q.amount == 0, "FARG");
            require(q.code <= 2, "FOPT");
            require(a.tier != 0, "FACC");
            r.audit = a.ops;
            if (a.lock == q.code) {
                return r.unchanged("FSAM");
            }
            a.lock = q.code;
            return r.single("FLCK", 0, 0, 0);
        }
        boolean load = q.op.equals("LD");
        boolean transfer = q.op.equals("TR");
        if (transfer) {
            require(accountKey(q.code), "FREC");
            require(q.code != q.ac, "FSLF");
        } else {
            require(q.code <= 1, "FOPT");
        }
        require(q.amount > 0 && q.amount <= 400000, "FAMT");
        require(slotKey(q.slot), "FKEY");
        require(!entries[q.slot].occupied(), "FDUP");
        require(a.tier != 0, "FACC");
        Account receiver = transfer ? accounts[q.code] : a;
        require(!transfer || receiver.tier != 0, "FREC");
        require(a.lock == 0 || (a.lock == 1 && load), "FBLK");
        require(!transfer || receiver.lock < 2, "FFRZ");

        int withdrawals = checkWallet(q.ac, "FLED");
        checkSender(a, load);
        if (transfer) {
            checkWallet(q.code, "FLED");
        }
        if (load || transfer) {
            checkInflow(receiver, transfer);
        }
        int fee = switch (q.op) {
            case "LD" -> loadFee(a);
            case "WD" -> withdrawalFee(a, withdrawals);
            default -> transferFee(a, receiver);
        };
        if (load) {
            require(fee < q.amount, "FNET");
        } else {
            require(a.free >= q.amount + fee, "FBAL");
        }
        int net = (load ? q.amount : -q.amount) - fee;
        require(a.free + (long) net >= 0 && a.free + (long) net <= 9_999_999_999L, "FRNG");
        require(!transfer || receiver.free + (long) q.amount <= 9_999_999_999L, "FRNG");

        int oldFree = a.free, oldReceipt = receiver.free;
        int oldOut = a.out, oldIn = receiver.in, oldOps = a.ops;
        int held = a.held, otherHeld = receiver.held;
        Entry t = insert("OK", fee);
        a.free += net;
        a.ops++;
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
            return r.single("FLOD", q.amount, fee, net);
        }
        a.out += q.amount;
        if (transfer) {
            receiver.free += q.amount;
            receiver.in += q.amount;
            require(t.ac == q.ac && t.code == q.code && t.ref == 0 && t.seq == step + 1
                    && t.matches("TR", "OK") && t.day == day && t.serial == q.serial
                    && a.free + t.amount + t.fee == oldFree && receiver.free - t.amount == oldReceipt
                    && a.out - t.amount == oldOut && receiver.in - t.amount == oldIn
                    && a.ops == oldOps + 1 && a.held == held && receiver.held == otherHeld, "FCHK");
        }
        r.audit = a.out;
        return r.single(transfer ? "FXFR" : "FWDR", q.amount, fee, net);
    }

    private void checkSender(Account a, boolean load) {
        int count = level(a.tier, 5, 8, 12, 18);
        int loadPercent = level(a.tier, 100, 125, 150, 200);
        int outPercent = level(a.tier, 75, 100, 125, 150);
        switch (policy) {
            case 2 -> loadPercent += 20;
            case 3 -> {
                count += 2;
                outPercent += 25;
            }
            case 4 -> {
                count--;
                loadPercent -= 15;
                outPercent -= 15;
            }
        }
        require(a.ops < count, "FOPS");
        if (load) {
            require(a.load + q.amount <= capacity(loadPercent), "FLIM");
        } else {
            require(a.out + q.amount <= capacity(outPercent), "FOUT");
        }
    }

    private void checkInflow(Account a, boolean transfer) {
        int receipt = level(a.tier, 75, 100, 125, 175);
        int combined = level(a.tier, 125, 160, 200, 250);
        switch (policy) {
            case 2 -> combined += 20;
            case 3 -> {
                receipt += 25;
                combined += 25;
            }
            case 4 -> {
                receipt -= 15;
                combined -= 15;
            }
        }
        if (transfer) {
            require(a.in + q.amount <= capacity(receipt), "FRCV");
        }
        require(a.in + a.load + q.amount <= capacity(combined), "FINC");
    }

    // The raw wallet fee is in ten-thousandths of a cent. Ordinary fees
    // break ties to even. Express fees round up to a multiple of five cents.
    private int walletFee(long raw, int minimum, int maximum) {
        require(raw >= 0 && minimum >= 0 && maximum >= minimum && maximum <= 999999, "FFEE");
        long cents;
        if (!q.op.equals("TR") && q.code == 1) {
            cents = ((raw + 49999) / 50000) * 5;
        } else {
            cents = raw / 10000;
            long remainder = raw % 10000;
            if (remainder > 5000 || (remainder == 5000 && cents % 2 == 1)) {
                cents++;
            }
        }
        return (int) Math.min(maximum, Math.max(minimum, cents));
    }

    private int loadFee(Account a) {
        int bps = level(policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycle = (day - 1) % 30 + 1;
        int waived = 0;
        if ((cycle == 1 || cycle == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        int billable = q.amount - waived;
        int lower = Math.min(billable, Math.max(0, limit / 3 - a.load - waived));
        long raw = (long) lower * bps + (long) (billable - lower) * (bps + 25);
        if (q.code == 1) {
            return walletFee(raw + 200000 + q.amount * 10L, 25, 1700);
        }
        return walletFee(raw, billable > 0 ? 2 : 0, 950);
    }

    private int withdrawalFee(Account a, int previous) {
        int bps = level(a.tier, 85, 70, 55, 40);
        int band = level(a.tier, 10000, 20000, 35000, 50000);
        int service = level(policy, 30, 50, 15, 70);
        if ((day - 1) % 7 >= 5) {
            service += 20;
        } else if (previous == 0 && q.code == 0) {
            service = 0;
        }
        if (q.code == 1) {
            bps += 15;
            service += 40;
        }
        long raw = service * 10000L + (long) q.amount * bps + Math.max(0, q.amount - band) * 30L;
        return q.code == 1 ? walletFee(raw, 75, 2500) : walletFee(raw, 10, 1800);
    }

    private int transferFee(Account sender, Account receiver) {
        int sent = 0, received = 0;
        Entry latest = entries[0];
        for (Entry t : entries) {
            if (!t.kind.equals("TR") || t.day != day) {
                continue;
            }
            if (t.ac == q.ac && t.code == q.code) {
                sent += t.amount;
            } else if (t.ac == q.code && t.code == q.ac) {
                received += t.amount;
            } else {
                continue;
            }
            if (t.seq > latest.seq) {
                latest = t;
            }
        }
        int pair = level(Math.min(sender.tier, receiver.tier), 60, 80, 100, 125);
        pair += level(policy, 0, 0, 15, -10);
        require(sent + q.amount <= capacity(pair), "FPRL");
        int discounted = 0;
        if (received > sent) {
            int offset = Math.min(received - sent, q.amount);
            require(sent + offset <= capacity(level(policy, 30, 25, 50, 15)), "FREV");
            if (latest.ac == q.code && latest.code == q.ac) {
                discounted = Math.min(offset, latest.amount);
            }
        }
        int bps = level(policy, 35, 45, 25, 55) - 2 * (sender.tier + receiver.tier);
        if ((day - 1) % 7 >= 5) {
            bps += 8;
        }
        int ordinary = q.amount - discounted;
        long raw = (long) ordinary * bps + Math.max(ordinary - 30000, 0) * 10L
                + discounted * 5L + (sent == 0 ? 0 : 80000);
        return walletFee(raw, 1, 900);
    }

    // Holds, captures and releases

    private String purchases() {
        switch (q.op) {
            case "AU" -> {
                require(q.ref == 0, "AARG");
                require(q.code <= 2, "AOPT");
            }
            case "CA" -> require(q.code <= 1, "AOPT");
            case "VO", "EX" -> {
                require(q.slot == 0 && q.amount == 0 && q.code == 0, "AARG");
                if (q.op.equals("EX")) {
                    require(q.ac == 0 && q.mc == 0 && q.ref == 0, "AARG");
                    return expire();
                }
            }
        }
        boolean newSlot = !q.op.equals("VO");
        if (newSlot) {
            require(q.amount > 0, "AAMT");
            require(slotKey(q.slot), "ASLT");
        }
        checkParties(q.ac, q.mc);
        Account a = accounts[q.ac];
        boolean authorize = q.op.equals("AU");
        require(!authorize || a.lock == 0, "ALCK");
        require(!newSlot || !entries[q.slot].occupied(), "ADUP");
        String result;
        if (authorize) {
            result = hold(a, merchants[q.mc].category);
        } else {
            require(slotKey(q.ref) && entries[q.ref].kind.equals("AU"), "AREF");
            Entry parent = entries[q.ref];
            require(parent.ac == q.ac && parent.mc == q.mc, "AOWN");
            switch (parent.state) {
                case "OP" -> require(parent.left == parent.amount && parent.reserved == parent.fee, "ABAL");
                case "PT" -> require(parent.left < parent.amount, "ABAL");
                default -> throw new Rejection("ADON");
            }
            require(q.day < parent.expiry, "ALAT");
            if (q.op.equals("CA")) {
                require(q.amount <= parent.left, "AOVR");
                require(q.code != 1 || q.amount == parent.left, "AFUL");
                result = capture(a, parent);
            } else {
                release(parent);
                result = "AVOI";
            }
        }
        r.audit = a.held;
        return result;
    }

    private void checkParties(int ac, int mc) {
        require(accountKey(ac) && accounts[ac].tier != 0, "AACC");
        require(merchantKey(mc) && merchants[mc].category != 0, "AMER");
    }

    private int purchaseLimit(Account a) {
        return capacity(level(a.tier, 100, 150, 200, 300));
    }

    private String hold(Account a, int category) {
        int count = 0, principal = 0, fees = 0;
        for (Entry t : entries) {
            if (t.ac == q.ac && t.liveHold()) {
                require(t.left > 0 && t.left <= t.amount && t.reserved <= t.fee, "ABAL");
                count++;
                principal += t.left;
                fees += t.reserved;
            }
        }
        require(principal + fees == a.held, "ABAL");
        require(q.amount <= limit, "ALIM");
        require(count < level(a.tier, 3, 5, 7, 10), "ACNT");
        require(principal + q.amount <= purchaseLimit(a), "ARSK");
        int expiry = expiryDay(category);
        int fee = purchaseFee(category);
        int reservation = q.amount + fee;
        require(a.free >= reservation, "AFND");
        Entry t = insert("OP", fee);
        t.expiry = expiry;
        t.left = q.amount;
        t.reserved = fee;
        a.free -= reservation;
        a.held += reservation;
        return r.single("AHLD", q.amount, fee, -reservation);
    }

    private int expiryDay(int category) {
        if (q.code == 1) {
            return q.day + 1;
        }
        int days = level(category, 2, 3, 5, 7);
        require(q.code != 2 || category >= 3, "AOPT");
        switch (policy) {
            case 2 -> days = Math.min(days, 3);
            case 3 -> days = Math.max(days, 4);
            case 4 -> days++;
        }
        if (q.code == 2) {
            days += level(policy, 3, 2, 5, 7);
        }
        return q.day + days;
    }

    private int purchaseFee(int category) {
        int rate = switch (policy) {
            case 1 -> level(category, 65, 85, 120, 140);
            case 2 -> level(category, 75, 120, 150, 175);
            case 3 -> level(category, 40, 60, 95, 130);
            case 4 -> level(category, 90, 100, 135, 125);
            default -> throw new Rejection("AARG");
        };
        int fee = (int) (((long) q.amount * rate + 5000) / 10000);
        fee = Math.max(fee, level(policy, 5, 2, 10, 1));
        if (q.code == 2) {
            fee += level(policy, 25, 15, 40, 30);
        }
        return Math.min(fee, level(policy, 1800, 2400, 1200, 3000));
    }

    private String capture(Account a, Entry parent) {
        Merchant m = merchants[q.mc];
        int queued = 0, due = 0, spent = 0;
        int prior = 0, priorFee = 0;
        for (Entry t : entries) {
            if (!t.kind.equals("CA")) {
                continue;
            }
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) {
                    due += t.amount;
                }
            } else {
                require(t.state.equals("PO") || t.state.equals("RJ"), "ABAL");
            }
            if (!t.state.equals("RJ") && t.ac == q.ac && t.day == q.day) {
                spent += t.amount;
            }
            // A rejected capture still consumed its share of the hold.
            if (t.ref == q.ref) {
                require(t.ac == q.ac && t.mc == q.mc, "ABAL");
                prior += t.amount;
                priorFee += t.fee;
            }
        }
        require(queued == pending && due == m.pending && spent == a.spend, "ABAL");
        require(a.spend + q.amount <= purchaseLimit(a), "ADAY");
        require(parent.amount > 0 && prior + parent.left == parent.amount
                && priorFee + parent.reserved == parent.fee, "ABAL");
        int fee;
        if (prior + q.amount == parent.amount) {
            fee = parent.reserved;
        } else {
            int cumulative = (int) ((long) parent.fee * (prior + q.amount) / parent.amount);
            fee = cumulative - priorFee;
        }
        draw(parent, q.amount, fee);
        insert("QU", fee);
        m.pending += q.amount;
        pending++;
        a.spend += q.amount;
        return r.single("ACAP", q.amount, fee, 0);
    }

    private void draw(Entry parent, int amount, int fee) {
        Account a = accounts[parent.ac];
        require(parent.left > 0 && parent.left <= parent.amount && parent.reserved <= parent.fee
                && a.held >= parent.left + parent.reserved, "ABAL");
        require(amount >= 1 && amount <= parent.left, "AOVR");
        require(fee >= 0 && fee <= parent.reserved, "ABAL");
        require(amount == parent.left ? fee == parent.reserved : q.op.equals("CA"), "ABAL");
        a.held -= amount + fee;
        parent.left -= amount;
        parent.reserved -= fee;
        if (parent.left > 0) {
            parent.state = "PT";
        } else {
            finish(parent, q.op.equals("CA") ? "CL" : q.op);
        }
    }

    private void release(Entry parent) {
        int amount = parent.left;
        int fee = parent.reserved;
        draw(parent, amount, fee);
        accounts[parent.ac].free += amount + fee;
        r.count++;
        r.base += amount;
        r.fees += fee;
        r.net += amount + fee;
    }

    private String expire() {
        for (Entry t : entries) {
            if (t.liveHold() && q.day >= t.expiry) {
                checkParties(t.ac, t.mc);
                release(t);
            }
        }
        for (Account a : accounts) {
            r.audit += a.held;
        }
        return r.count == 0 ? r.unchanged("ANIL") : "AEXP";
    }

    // Settlement

    private String settlement() {
        require(q.amount == 0, "BARG");
        switch (q.op) {
            case "BP" -> {
                require(q.ac == 0 && q.mc == 0 && q.ref == 0 && q.code == 0, "BARG");
                if (q.mode == 'F') {
                    require(slotKey(q.slot), "BSTP");
                } else {
                    require(q.slot == 0, "BARG");
                }
            }
            case "RJ" -> {
                require(q.slot == 0, "BARG");
                require(q.code <= 3, "BOPT");
                require(accountKey(q.ac) && accounts[q.ac].tier != 0, "BACC");
                require(merchantKey(q.mc) && merchants[q.mc].category != 0, "BMER");
                checkReason();
            }
            case "RC" -> {
                require(q.ac == 0 && q.slot == 0 && q.ref == 0, "BARG");
                require(q.code <= 4, "BOPT");
                require(merchantKey(q.mc) && merchants[q.mc].category != 0, "BMER");
            }
            case "DY" -> require(q.ac == 0 && q.mc == 0 && q.slot == 0
                    && q.ref == 0 && q.code == 0, "BARG");
        }
        int[] queue = checkedQueue();
        for (int i = 1; i <= SLOTS; i++) {
            if (entries[i].kind.equals("AU")) {
                allocation(i, "BSRC");
            }
        }
        for (int i = 1; i <= SLOTS; i++) {
            if (entries[i].kind.equals("CA")) {
                checkClaims(i, "BADJ");
            }
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            checkMerchant(i, "BLED");
        }
        return switch (q.op) {
            case "BP" -> post(queue);
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private void checkReason() {
        require(slotKey(q.ref), "BREF");
        Entry sale = entries[q.ref];
        require(sale.kind.equals("CA"), "BREF");
        require(sale.ac == q.ac && sale.mc == q.mc, "BOWN");
        require(sale.state.equals("QU"), "BDON");
        switch (q.code) {
            case 1 -> require(sale.day == day, "BAGE");
            case 2 -> require(sale.day < day, "BAGE");
            case 3 -> {
                for (Entry other : entries) {
                    if (other.kind.equals("CA") && other.ref == sale.ref && other.seq < sale.seq
                            && other.day == sale.day && other.amount == sale.amount
                            && (other.state.equals("QU") || other.state.equals("PO"))) {
                        return;
                    }
                }
                throw new Rejection("BTWN");
            }
        }
    }

    // Validate the entire queue before posting any part of it. A retained
    // interruption always points at the first remaining pending slot.
    private int[] checkedQueue() {
        int[] queue = new int[SLOTS];
        Entry[] history = new Entry[SLOTS + 1];
        int waiting = 0, sales = 0, retired = 0;
        boolean found = false;
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            if (!t.kind.equals("CA")) {
                continue;
            }
            require(slotKey(t.ref), "BSRC");
            Entry hold = entries[t.ref];
            require(hold.kind.equals("AU") && t.ac == hold.ac && t.mc == hold.mc
                    && t.seq > hold.seq && t.seq <= step && t.day >= hold.day
                    && t.day < hold.expiry && t.day <= day && t.amount > 0
                    && t.amount <= hold.amount && t.fee <= hold.fee, "BSRC");
            if (t.state.equals("QU")) {
                queue[waiting++] = i;
                found |= i == q.slot;
                require(t.ordinal == 0 && t.endStep == 0 && t.endDay == 0
                        && t.endSerial == 0 && t.endCode == 0, "BORD");
            } else {
                require(t.state.equals("PO") || t.state.equals("RJ"), "BQUE");
                if (t.state.equals("PO")) {
                    sales++;
                }
                retired++;
                require(slotKey(t.ordinal) && history[t.ordinal] == null, "BORD");
                history[t.ordinal] = t;
            }
        }
        require(waiting == pending && sales == posted && retired == ordinal, "BQUE");
        int lastStep = 0, lastDay = 0;
        for (int i = 1; i <= ordinal; i++) {
            Entry t = history[i];
            require(t != null && t.endStep > t.seq && t.endStep <= step && t.endStep >= lastStep
                    && t.endDay >= t.day && t.endDay <= day && t.endDay >= lastDay, "BORD");
            lastStep = t.endStep;
            lastDay = t.endDay;
        }
        if (stop != 0) {
            require(waiting > 0 && queue[0] == stop, "BCHK");
        }
        if (q.op.equals("BP")) {
            require(q.mode != 'F' || found, "BSTP");
            require(q.mode != 'R' || stop != 0, "BCHK");
        }
        return queue;
    }

    private String post(int[] queue) {
        int size = pending;
        if (size == 0) {
            return r.unchanged("BEMP");
        }
        for (int i = 0; i < size; i++) {
            int key = queue[i];
            if (q.mode == 'F' && key == q.slot) {
                stop = key;
                r.flag = 'I';
                return "BINT";
            }
            retire(entries[key], false);
        }
        if (q.mode == 'R') {
            stop = 0;
            return "BRES";
        }
        return "BPOS";
    }

    private void retire(Entry t, boolean rejected) {
        require(merchantKey(t.mc), "BMER");
        Merchant m = merchants[t.mc];
        require(t.matches("CA", "QU") && pending > 0 && ordinal < SLOTS && m.pending >= t.amount, "BQUE");
        m.pending -= t.amount;
        pending--;
        t.ordinal = ++ordinal;
        finish(t, rejected ? "RJ" : "PO");
        r.count++;
        r.base += t.amount;
        r.fees += t.fee;
        if (rejected) {
            r.audit = m.pending;
            return;
        }
        posted++;
        m.items++;
        m.gross += t.amount;
        m.book += t.amount;
        m.pay += t.amount;
        m.sales += t.amount;
        r.net += t.amount;
        if (t.day < day) {
            r.audit += t.amount;
        }
    }

    private String rejectCapture() {
        checkWallet(q.ac, "BWAL");
        Entry sale = entries[q.ref];
        Account a = accounts[q.ac];
        int credit = sale.amount + sale.fee;
        require(a.free + (long) credit <= 9_999_999_999L, "BWAL");
        require(sale.day != day || a.spend >= sale.amount, "BWAL");
        retire(sale, true);
        a.free += credit;
        if (sale.day == day) {
            a.spend -= sale.amount;
        }
        r.net = credit;
        return "BREJ";
    }

    private String reconcile() {
        if (q.code == 1) {
            dailySales();
            return r.unchanged("BREC");
        }
        for (Entry t : entries) {
            if (t.mc != q.mc) {
                continue;
            }
            boolean include = switch (q.code) {
                case 0 -> t.matches("CA", "PO");
                case 2 -> t.matches("CA", "QU");
                case 3 -> t.matches("CA", "RJ");
                case 4 -> t.matches("DS", "OP");
                default -> false;
            };
            if (include) {
                r.count++;
                r.base += t.amount;
                if (q.code != 4) {
                    r.fees += t.fee;
                }
                if (((q.code == 2 || q.code == 4) && t.day < day)
                        || (q.code == 3 && t.day == t.endDay)) {
                    r.audit += t.amount;
                }
            }
        }
        switch (q.code) {
            case 0 -> {
                r.net = merchants[q.mc].book;
                r.audit = merchants[q.mc].pay;
            }
            case 2, 3 -> r.net = r.base + r.fees;
            case 4 -> r.net = -r.base;
        }
        return r.unchanged("BREC");
    }

    private void dailySales() {
        boolean all = q.op.equals("DY");
        int returned = 0;
        for (int i = 1; i <= MERCHANTS; i++) {
            if (all || i == q.mc) {
                Merchant m = merchants[i];
                r.count += m.items;
                r.base += m.sales;
                returned += m.returns;
            }
        }
        r.net = r.base - returned;
        for (Entry t : entries) {
            if (t.matches("CA", "PO") && t.endDay == day && (all || t.mc == q.mc)) {
                r.fees += t.fee;
                if (q.op.equals("RC") && t.day < day) {
                    r.audit += t.amount;
                }
            }
        }
    }

    private String closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) {
            checkWallet(i, "BWAL");
        }
        dailySales();
        for (Merchant m : merchants) {
            r.audit += m.pending;
            m.clearDay();
        }
        for (Account a : accounts) {
            a.clearDay();
        }
        day = q.day;
        return "BDAY";
    }

    // Controls shared by settlement, aftercare and statement reconstruction

    private record Amounts(int principal, int fee) {}

    // A released hold stores zero remaining balances. Its release movement is
    // the original reservation less every capture, including rejected ones.
    private Amounts allocation(int slot, String error) {
        require(slotKey(slot), error);
        Entry hold = entries[slot];
        require(hold.kind.equals("AU") && hold.ref == 0 && hold.seq > 0 && hold.seq <= step
                && accountKey(hold.ac) && merchantKey(hold.mc) && hold.day <= day, error);
        int principal = hold.amount, fee = hold.fee, last = 0;
        for (Entry t : entries) {
            if (!t.kind.equals("CA") || t.ref != slot) {
                continue;
            }
            require(t.ac == hold.ac && t.mc == hold.mc && t.seq > hold.seq && t.seq <= step
                    && t.day >= hold.day && t.day < hold.expiry && t.amount > 0
                    && t.amount <= principal && t.fee <= fee, error);
            principal -= t.amount;
            fee -= t.fee;
            last = Math.max(last, t.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> require(principal == hold.left && principal > 0
                    && fee == hold.reserved && hold.endStep == 0
                    && (last == 0) == hold.state.equals("OP"), error);
            case "CL" -> require(principal == 0 && fee == 0 && last == hold.endStep, error);
            case "VO", "EX" -> require(principal > 0 && last < hold.endStep
                    && hold.endStep > hold.seq && hold.endStep <= step, error);
            default -> throw new Rejection(error);
        }
        return new Amounts(principal, fee);
    }

    private void checkMerchant(int key, String error) {
        Merchant m = merchants[key];
        int due = 0, gross = 0, back = 0, open = 0, sales = 0, items = 0, returns = 0;
        for (Entry t : entries) {
            if (t.mc != key) {
                continue;
            }
            if (t.matches("CA", "QU")) {
                due += t.amount;
            } else if (t.matches("CA", "PO")) {
                gross += t.amount;
                back += t.back;
                open += t.open;
                if (t.endDay == day) {
                    items++;
                    sales += t.amount;
                }
            } else if ((t.kind.equals("RF") && t.day == day)
                    || (t.matches("DS", "AC") && t.endDay == day)) {
                returns += t.amount;
            }
        }
        require(due == m.pending && gross == m.gross && back == m.back
                && gross - back == m.book && m.book - open == m.pay
                && items == m.items && sales == m.sales && returns == m.returns, error);
    }

    private record Claims(int remaining, int count, boolean conflict) {}

    private Claims checkClaims(int slot, String error) {
        Entry sale = entries[slot];
        int returned = 0, disputed = 0, count = 0;
        boolean conflict = false;
        for (Entry t : entries) {
            if (!t.occupied() || t.ref != slot) {
                continue;
            }
            require(sale.state.equals("PO") && t.ac == sale.ac && t.mc == sale.mc
                    && t.day >= sale.endDay && t.day <= day && t.seq > sale.endStep
                    && t.seq <= step && t.amount > 0 && t.amount <= sale.amount && t.fee == 0, error);
            if (t.kind.equals("RF")) {
                require(t.state.equals("OK") && t.endStep == 0, error);
                returned += t.amount;
                continue;
            }
            require(t.kind.equals("DS"), error);
            if (t.state.equals("OP")) {
                require(t.endStep == 0 && t.endDay == 0, error);
                count++;
                disputed += t.amount;
                conflict |= t.code == q.code;
            } else {
                require(t.endStep > t.seq && t.endStep <= step
                        && t.endDay >= t.day && t.endDay <= day, error);
                if (t.state.equals("AC")) {
                    returned += t.amount;
                } else {
                    require(t.state.equals("MC"), error);
                    conflict |= t.code == q.code;
                }
            }
        }
        require(returned == sale.back && disputed == sale.open && returned + disputed <= sale.amount, error);
        return new Claims(sale.amount - returned - disputed, count, conflict);
    }

    // Refunds and disputes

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
        require(accounts[q.ac].tier != 0, "DACC");
        if (q.op.equals("ST")) {
            checkWallet(q.ac, "DLED");
            return statement();
        }
        require(merchantKey(q.mc) && slotKey(q.ref), "DARG");
        Merchant m = merchants[q.mc];
        require(m.category != 0, "DMRC");
        require(q.slot == 0 || !entries[q.slot].occupied(), "DUSE");
        int slot = locateSale();
        Entry sale = entries[slot];
        require(slotKey(sale.ref) && entries[sale.ref].ac == q.ac, "DLED");
        require(entries[sale.ref].mc == q.mc, "DOWN");
        allocation(sale.ref, "DLED");
        checkWallet(q.ac, "DLED");
        checkMerchant(q.mc, "DLED");
        Claims claims = checkClaims(slot, "DLED");
        // From here on, a rejection must still report the verified balance.
        r.audit = claims.remaining;
        if (q.op.equals("RV")) {
            return resolve(sale, entries[q.ref], m);
        }
        boolean dispute = q.op.equals("DS");
        int days = level(sale.policy, 14, 21, 30, 45);
        days += level(m.category, 0, 0, 7, -7);
        if (dispute) {
            days += 14;
        }
        if (q.code == 1) {
            days = dispute ? 7 : 1;
        } else if (q.code == 2) {
            days += 14;
        }
        require(day - sale.endDay <= days, "DTIM");
        if (dispute) {
            require(!claims.conflict, "DCON");
            require(claims.count == 0 || (policy != 1 && m.category != 4 && q.code != 1), "DCON");
        } else {
            require(q.code != 1 || claims.count == 0, "DCON");
        }
        require(q.amount <= claims.remaining && q.amount <= m.pay, "DAMT");
        if (q.code == 1) {
            require(q.amount == (dispute ? sale.amount : claims.remaining), "DFUL");
        }
        insert(dispute ? "OP" : "OK", 0);
        m.pay -= q.amount;
        if (dispute) {
            sale.open += q.amount;
        } else {
            credit(sale, m, q.amount);
        }
        r.audit -= q.amount;
        return r.single(dispute ? "DOPN" : "DRFD", q.amount, 0, dispute ? 0 : q.amount);
    }

    private int locateSale() {
        int slot = q.ref;
        if (q.op.equals("RV")) {
            Entry claim = entries[q.ref];
            require(claim.kind.equals("DS"), "DREF");
            require(claim.ac == q.ac && claim.mc == q.mc, "DOWN");
            require(claim.state.equals("OP"), "DONE");
            slot = claim.ref;
        }
        require(slotKey(slot), "DREF");
        Entry sale = entries[slot];
        require(sale.kind.equals("CA"), "DREF");
        require(sale.ac == q.ac && sale.mc == q.mc, "DOWN");
        require(sale.state.equals("PO"), "DPOS");
        require(sale.ordinal > 0 && sale.ordinal <= ordinal && sale.endStep > sale.seq
                && sale.endStep <= step && sale.endDay >= sale.day && sale.endDay <= day, "DLED");
        return slot;
    }

    private String resolve(Entry sale, Entry claim, Merchant m) {
        if (q.code == 2) {
            int days = level(claim.policy, 5, 7, 14, 14) + (m.category == 3 ? 3 : 0);
            require(day - claim.day <= days, "DLAT");
        }
        int amount = claim.amount;
        require(amount <= sale.open && m.pay + amount <= m.book, "DLED");
        sale.open -= amount;
        if (q.code == 1) {
            finish(claim, "AC");
            credit(sale, m, amount);
            return r.single("DCRD", amount, 0, amount);
        }
        finish(claim, "MC");
        m.pay += amount;
        r.audit += amount;
        return r.single("DREL", amount, 0, 0);
    }

    private void credit(Entry sale, Merchant m, int amount) {
        // The payable debit has already happened, either on RF or when the
        // dispute was opened. An account award uses that same reservation.
        Account a = accounts[q.ac];
        require(m.pay + amount <= m.book && sale.open + sale.back + amount <= sale.amount
                && a.free + (long) amount <= 9_999_999_999L
                && m.back + (long) amount <= 9_999_999_999L
                && m.returns + (long) amount <= 9_999_999_999L, "DLED");
        m.book -= amount;
        sale.back += amount;
        m.back += amount;
        m.returns += amount;
        a.free += amount;
    }

    // Statement events are ordered by committed step. The creation of the
    // final capture precedes the hold closure on that same step.
    private record Event(int step, int day, int slot, boolean closing) {}

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            Entry t = entries[i];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) {
                continue;
            }
            require(t.seq > 0 && t.seq <= step && t.day > 0 && t.day <= day, "DLED");
            events.add(new Event(t.seq, t.day, i, false));
            if (t.endStep != 0) {
                require(t.endStep > t.seq && t.endStep <= step && t.endDay >= t.day && t.endDay <= day, "DLED");
                events.add(new Event(t.endStep, t.endDay, i, true));
            }
        }
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.closing ? 1 : 0).thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> day;
            case 2 -> day - 6;
            case 3 -> day - 29;
            default -> 1;
        };
        int previousDay = 0;
        long lifetime = 0, low = 0, high = 0, drop = 0;
        for (Event event : events) {
            require(event.day >= previousDay, "DLED");
            previousDay = event.day;
            Amounts movement = movement(event);
            lifetime += movement.principal - movement.fee;
            low = Math.min(low, lifetime);
            if (event.day >= firstDay) {
                r.count++;
                r.base += movement.principal;
                r.fees += movement.fee;
                r.net = r.base - r.fees;
                high = Math.max(high, r.net);
                drop = Math.max(drop, high - r.net);
            }
        }
        long opening = accounts[q.ac].free - lifetime;
        require(opening >= 10000 && opening <= 300000 && opening + low >= 0, "DLED");
        r.audit = drop;
        return r.unchanged("DSTT");
    }

    private Amounts movement(Event event) {
        Entry t = entries[event.slot];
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
        if (t.matches("AU", "VO") || t.matches("AU", "EX")) {
            Amounts released = allocation(event.slot, "DLED");
            return new Amounts(released.principal, -released.fee);
        }
        if (t.matches("CA", "RJ")) {
            return new Amounts(t.amount, -t.fee);
        }
        if (t.matches("DS", "AC")) {
            return new Amounts(t.amount, 0);
        }
        require(t.matches("AU", "CL") || t.matches("CA", "PO") || t.matches("DS", "MC"), "DLED");
        return new Amounts(0, 0);
    }
}
