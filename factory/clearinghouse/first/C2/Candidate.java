import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;

public final class Candidate {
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

        boolean is(String operation) {
            return op.equals(operation);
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

        void include(Tx t) {
            count++;
            base += t.amount;
            fees += t.fee;
        }
    }

    private static void digits(StringBuilder b, long value, int width) {
        String n = Long.toString(value);
        for (int i = n.length(); i < width; i++) b.append('0');
        b.append(n);
    }

    // The same field order is used in both directions. Each numeric field
    // contributes its value exactly once to the state summary on output.
    private static final class Image {
        final String input;
        final StringBuilder output = new StringBuilder(4284);
        int pos;
        long total;

        Image(String input) {
            this.input = input;
        }

        long number(long value, int width) {
            if (input == null) {
                total += value;
                digits(output, value, width);
                return value;
            }
            int start = pos;
            pos += width;
            return Long.parseLong(input, start, pos, 10);
        }

        int number(int value, int width) {
            return (int) number((long) value, width);
        }

        String code(String value) {
            if (input == null) {
                output.append(value);
                return value;
            }
            pos += 2;
            return input.substring(pos - 2, pos);
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void layout(Image f) {
            tier = f.number(tier, 2);
            lock = f.number(lock, 2);
            free = f.number(free, 10);
            held = f.number(held, 10);
            load = f.number(load, 10);
            out = f.number(out, 10);
            in = f.number(in, 10);
            spend = f.number(spend, 10);
            ops = f.number(ops, 3);
        }

        void resetDay() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void layout(Image f) {
            category = f.number(category, 2);
            book = f.number(book, 10);
            pay = f.number(pay, 10);
            pending = f.number(pending, 10);
            gross = f.number(gross, 10);
            back = f.number(back, 10);
            sales = f.number(sales, 10);
            returns = f.number(returns, 10);
            items = f.number(items, 3);
        }

        void resetDay() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Tx {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy, limit;
        long amount, fee, left, reserved, back, open;
        int expiry, endDay, endSerial, endCode, endStep, ordinal;

        void layout(Image f) {
            kind = f.code(kind);
            state = f.code(state);
            seq = f.number(seq, 3);
            day = f.number(day, 3);
            serial = f.number(serial, 3);
            ac = f.number(ac, 2);
            mc = f.number(mc, 2);
            ref = f.number(ref, 2);
            code = f.number(code, 2);
            policy = f.number(policy, 2);
            limit = f.number(limit, 6);
            amount = f.number(amount, 6);
            fee = f.number(fee, 6);
            expiry = f.number(expiry, 3);
            left = f.number(left, 6);
            reserved = f.number(reserved, 6);
            back = f.number(back, 6);
            open = f.number(open, 6);
            endDay = f.number(endDay, 3);
            endSerial = f.number(endSerial, 3);
            endCode = f.number(endCode, 2);
            endStep = f.number(endStep, 3);
            ordinal = f.number(ordinal, 2);
            if (!empty()) {
                f.total++;
                if (state.equals("OP") || state.equals("PT")) f.total++;
            }
        }

        boolean empty() {
            return kind.equals("00");
        }

        boolean activeHold() {
            return kind.equals("AU") && (state.equals("OP") || state.equals("PT"));
        }

        boolean ownedBy(Request request) {
            return ac == request.ac && mc == request.mc;
        }

        boolean queued() {
            return kind.equals("CA") && state.equals("QU");
        }

        boolean posted() {
            return kind.equals("CA") && state.equals("PO");
        }
    }

    private static final class State {
        int policy, limit, day, step, pending, posted, stop, ordinal;
        long fMark, aMark, bMark, dMark;
        // Index zero provides blank fields when a key is omitted.
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] tx = new Tx[SLOTS + 1];

        State() {
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) tx[i] = new Tx();
        }

        void layout(Image f) {
            policy = f.number(policy, 2);
            limit = f.number(limit, 6);
            day = f.number(day, 3);
            step = f.number(step, 3);
            pending = f.number(pending, 2);
            posted = f.number(posted, 2);
            stop = f.number(stop, 2);
            ordinal = f.number(ordinal, 2);
            fMark = f.number(fMark, 9);
            aMark = f.number(aMark, 9);
            bMark = f.number(bMark, 9);
            dMark = f.number(dMark, 9);
            for (int i = 1; i <= ACCOUNTS; i++) accounts[i].layout(f);
            for (int i = 1; i <= MERCHANTS; i++) merchants[i].layout(f);
            for (int i = 1; i <= SLOTS; i++) tx[i].layout(f);
        }

        Image save() {
            Image image = new Image(null);
            layout(image);
            return image;
        }

        void restore(String snapshot) {
            layout(new Image(snapshot));
        }
    }

    private final State s = new State();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        Candidate desk = new Candidate();
        String line = in.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s.restore(line.substring(1));
            line = in.readLine();
        }
        while (line != null && !line.equals(".")) {
            if (line.equals("!")) {
                out.write(desk.s.save().output.toString());
                out.write('\n');
                out.flush();
                break;
            }
            out.write(desk.process(line));
            out.write('\n');
            out.flush();
            line = in.readLine();
        }
    }

    private String process(String line) {
        q = new Request(line);
        r = new Result();
        Image image = s.save();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            status = "KUND";
            r.flag = 'U';
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            image = s.save();
        } else {
            s.restore(image.output.toString());
            if (r.flag == 'E') {
                r.count = 0;
                r.base = r.fees = r.net = 0;
            }
        }
        return response(status, image.total % 1_000_000_000L);
    }

    private String dispatch() {
        if (s.policy == 0 && !q.is("CF")) return "KREQ";
        if (q.is("DY") ? q.day <= s.day : s.policy != 0 && q.day != s.day) return "KDAY";
        if (q.mode == 'R' && !q.is("BP")) return "KMOD";
        if (q.mode == 'R' && s.stop == 0) return "KNOR";
        if (s.stop != 0 && q.mode != 'R') {
            switch (q.op) {
                case "QA", "QM", "QT", "RC", "ST" -> {}
                default -> { return "KBSY"; }
            }
        }
        return switch (q.op) {
            case "CF", "OA", "OM" -> seed();
            case "QA", "QM", "QT" -> query();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchases();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> "KUNK";
        };
    }

    private Tx insert(String state, long fee) {
        Tx t = new Tx();
        s.tx[q.slot] = t;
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
        return t;
    }

    private void finish(Tx t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    private static void field(StringBuilder line, long value, int width) {
        line.append('|');
        digits(line, value, width);
    }

    private static void signed(StringBuilder line, long value) {
        line.append('|').append(value < 0 ? '-' : '+');
        digits(line, Math.abs(value), 11);
    }

    private String response(String status, long summary) {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Tx t = s.tx[slot];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        StringBuilder line = new StringBuilder(249);
        line.append(status).append('|').append(q.op);
        field(line, q.serial, 3);
        line.append('|').append(r.flag);
        field(line, s.policy, 2);
        field(line, s.day, 3);
        field(line, s.limit, 6);
        field(line, ac, 2);
        field(line, a.tier, 2);
        field(line, a.lock, 2);
        field(line, a.free, 10);
        field(line, a.held, 10);
        field(line, a.spend, 10);
        field(line, mc, 2);
        field(line, m.category, 2);
        field(line, m.book, 10);
        field(line, m.pay, 10);
        field(line, m.pending, 10);
        field(line, slot, 2);
        line.append('|').append(t.kind).append('|').append(t.state);
        field(line, t.ref, 2);
        field(line, t.amount, 6);
        field(line, t.fee, 6);
        field(line, t.left, 6);
        field(line, t.reserved, 6);
        field(line, t.back, 6);
        field(line, t.open, 6);
        field(line, t.expiry, 3);
        field(line, t.endDay, 3);
        field(line, t.ordinal, 2);
        field(line, s.stop, 2);
        field(line, s.pending, 2);
        field(line, s.posted, 2);
        field(line, r.count, 3);
        signed(line, r.base);
        signed(line, r.fees);
        signed(line, r.net);
        field(line, r.audit, 9);
        field(line, s.step, 3);
        field(line, summary, 9);
        return line.toString();
    }

    private static long stamp(int step, int day, int serial) {
        return step * 1_000_000L + day * 1000L + serial;
    }

    private String seed() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        if (q.is("CF")) {
            if (q.ac != 0 || q.mc != 0) return "KARG";
            if (q.amount < 20000 || q.amount > 300000) return "KAMT";
            if (q.code == s.policy && q.amount == s.limit) return r.unchanged("KCFG");
            s.policy = q.code;
            s.limit = q.amount;
            s.day = q.day;
            status = "KCFG";
        } else if (q.is("OA")) {
            if (q.ac == 0 || q.mc != 0) return "KARG";
            if (q.amount < 10000 || q.amount > 300000) return "KAMT";
            Account a = s.accounts[q.ac];
            if (a.tier != 0) return "KDUP";
            a.tier = q.code;
            a.free = q.amount;
            r.net = q.amount;
            status = "KACT";
        } else {
            if (q.mc == 0 || q.ac != 0) return "KARG";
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
        if (q.is("QA")) {
            if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
            Account a = s.accounts[q.ac];
            if (a.tier == 0) return "KMIS";
            r.count = a.ops;
            r.base = a.load + a.in;
            for (Tx t : s.tx) {
                if (t.ac == q.ac && t.day == s.day && fundingRow(t)) r.fees += t.fee;
            }
            r.net = r.base - a.out - r.fees;
            r.audit = s.fMark;
        } else if (q.is("QM")) {
            if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
            if (s.merchants[q.mc].category == 0) return "KMIS";
            dailySales(q.mc);
            r.audit = s.bMark;
        } else {
            if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
            Tx t = s.tx[q.slot];
            if (t.empty()) return "KMIS";
            r.include(t);
            r.audit = stamp(t.seq, t.day, t.serial);
        }
        return r.unchanged("KGET");
    }

    // All tariff and limit tables have keys 1 through 4.
    private static int lookup(int key, int one, int two, int three, int four) {
        return switch (key) {
            case 1 -> one;
            case 2 -> two;
            case 3 -> three;
            case 4 -> four;
            default -> 0;
        };
    }

    private long cap(int percent) {
        return (long) s.limit * percent / 100;
    }

    private static boolean fundingRow(Tx t) {
        return t.kind.equals("LD") || t.kind.equals("WD") || t.kind.equals("TR");
    }

    // Check the daily aggregates and recover the number of withdrawals
    // separately from the number of initiated funding operations.
    private int withdrawals(int ac) {
        Account a = s.accounts[ac];
        int ops = 0, count = 0;
        long load = 0, out = 0, in = 0;
        for (Tx t : s.tx) {
            if (t.day != s.day || !fundingRow(t)) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq < 1 || t.seq > s.step) return -1;
            if (t.ac == ac) {
                ops++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) count++;
            } else {
                in += t.amount;
            }
        }
        if (a.load != load || a.out != out || a.in != in || a.ops != ops) return -1;
        return count;
    }

    private String funding() {
        if (q.mc != 0 || q.ref != 0) return "FARG";
        if (q.ac == 0) return "FACC";
        Account a = s.accounts[q.ac];
        if (q.is("LK")) {
            if (q.slot != 0 || q.amount != 0) return "FARG";
            if (q.code > 2) return "FOPT";
            if (a.tier == 0) return "FACC";
            r.audit = a.ops;
            if (a.lock == q.code) return r.unchanged("FSAM");
            a.lock = q.code;
            r.count = 1;
            return r.commit("FLCK");
        }

        boolean transfer = q.is("TR"), load = q.is("LD");
        if (transfer) {
            if (q.code < 1 || q.code > ACCOUNTS) return "FREC";
            if (q.code == q.ac) return "FSLF";
        } else if (q.code > 1) {
            return "FOPT";
        }
        if (q.amount == 0 || q.amount > 400000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (!s.tx[q.slot].empty()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account receiver = transfer ? s.accounts[q.code] : a;
        if (transfer && receiver.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && receiver.lock >= 2) return "FFRZ";

        int cashCount = withdrawals(q.ac);
        if (cashCount < 0) return "FLED";
        int maxOps = lookup(a.tier, 5, 8, 12, 18) + lookup(s.policy, 0, 0, 2, -1);
        if (a.ops >= maxOps) return "FOPS";
        if (load) {
            int pct = lookup(a.tier, 100, 125, 150, 200) + lookup(s.policy, 0, 20, 0, -15);
            if (a.load + q.amount > cap(pct)) return "FLIM";
        } else {
            int pct = lookup(a.tier, 75, 100, 125, 150) + lookup(s.policy, 0, 0, 25, -15);
            if (a.out + q.amount > cap(pct)) return "FOUT";
        }
        if (transfer) {
            if (withdrawals(q.code) < 0) return "FLED";
            int pct = lookup(receiver.tier, 75, 100, 125, 175) + lookup(s.policy, 0, 0, 25, -15);
            if (receiver.in + q.amount > cap(pct)) return "FRCV";
        }
        if (load || transfer) {
            int pct = lookup(receiver.tier, 125, 160, 200, 250) + lookup(s.policy, 0, 20, 25, -15);
            if (receiver.in + receiver.load + q.amount > cap(pct)) return "FINC";
        }
        if (transfer) {
            String issue = transferQuote(a, receiver);
            if (issue != null) return issue;
        } else {
            r.fees = load ? loadFee(a) : withdrawalFee(a, cashCount);
        }

        if (load && r.fees >= q.amount) return "FNET";
        r.net = (load ? q.amount : -q.amount) - r.fees;
        if (a.free + r.net < 0) return "FBAL";
        if (a.free + r.net > 9_999_999_999L) return "FRNG";
        if (transfer && receiver.free + q.amount > 9_999_999_999L) return "FRNG";

        long before = a.free + receiver.free;
        insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        if (load) a.load += q.amount;
        else a.out += q.amount;
        if (transfer) {
            receiver.free += q.amount;
            receiver.in += q.amount;
            if (a.free + receiver.free + r.fees != before) return "FCHK";
        }
        r.base = q.amount;
        r.count = 1;
        r.audit = load ? a.load : a.out;
        return r.commit(load ? "FLOD" : transfer ? "FXFR" : "FWDR");
    }

    // Quotes are in ten-thousandths of a cent. Express service rounds up
    // to five cents, while ordinary service breaks exact half cents to even.
    private long roundFunding(long raw, int minimum, int maximum) {
        long cents;
        if (!q.is("TR") && q.code == 1) {
            cents = (raw + 49999) / 50000 * 5;
        } else {
            cents = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && cents % 2 == 1)) cents++;
        }
        return Math.min(maximum, Math.max(minimum, cents));
    }

    private long loadFee(Account a) {
        int rate = lookup(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycleDay = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((cycleDay == 1 || cycleDay == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return roundFunding(raw + 200000 + q.amount * 10L, 25, 1700);
        return roundFunding(raw, billable > 0 ? 2 : 0, 950);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int priorCount) {
        int rate = lookup(a.tier, 85, 70, 55, 40);
        int band = lookup(a.tier, 10000, 20000, 35000, 50000);
        int service = lookup(s.policy, 30, 50, 15, 70);
        if (weekend()) service += 20;
        else if (priorCount == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + (long) q.amount * rate + Math.max(0, q.amount - band) * 30L;
        return q.code == 1 ? roundFunding(raw, 75, 2500) : roundFunding(raw, 10, 1800);
    }

    private String transferQuote(Account from, Account to) {
        long sent = 0, received = 0;
        Tx latest = s.tx[0];
        for (Tx t : s.tx) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int pct = lookup(Math.min(from.tier, to.tier), 60, 80, 100, 125);
        pct += lookup(s.policy, 0, 0, 15, -10);
        if (sent + q.amount > cap(pct)) return "FPRL";

        long discounted = 0;
        if (received > sent) {
            long matched = Math.min(received - sent, q.amount);
            if (sent + matched > cap(lookup(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest.ac == q.code) discounted = Math.min(matched, latest.amount);
        }
        int rate = lookup(s.policy, 35, 45, 25, 55) - 2 * (from.tier + to.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        r.fees = roundFunding(raw, 1, 900);
        return null;
    }

    private String purchases() {
        boolean hold = q.is("AU"), capture = q.is("CA");
        if (hold || capture) {
            if (hold && q.ref != 0) return "AARG";
            if (q.code > (hold ? 2 : 1)) return "AOPT";
            if (q.amount == 0) return "AAMT";
            if (q.slot == 0) return "ASLT";
        } else {
            if (q.slot != 0 || q.amount != 0 || q.code != 0) return "AARG";
            if (q.is("EX")) {
                if (q.ac != 0 || q.mc != 0 || q.ref != 0) return "AARG";
                return expire();
            }
        }
        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        if (a.tier == 0) return "AACC";
        if (m.category == 0) return "AMER";
        if (hold && a.lock != 0) return "ALCK";
        if ((hold || capture) && !s.tx[q.slot].empty()) return "ADUP";
        if (hold) return authorize(a, m);

        Tx source = s.tx[q.ref];
        if (!source.kind.equals("AU")) return "AREF";
        if (!source.ownedBy(q)) return "AOWN";
        if (!source.activeHold()) return "ADON";
        if (source.state.equals("OP")) {
            if (source.left != source.amount || source.reserved != source.fee) return "ABAL";
        } else if (source.left >= source.amount) {
            return "ABAL";
        }
        if (q.day >= source.expiry) return "ALAT";
        if (capture) {
            if (q.amount > source.left) return "AOVR";
            if (q.code == 1 && q.amount < source.left) return "AFUL";
            return capture(a, m, source);
        }
        if (!release(source)) return "ABAL";
        r.audit = a.held;
        return r.commit("AVOI");
    }

    private long purchaseCap(Account a) {
        return cap(lookup(a.tier, 100, 150, 200, 300));
    }

    private String authorize(Account a, Merchant m) {
        int count = 0;
        long principal = 0, reserved = 0;
        for (Tx t : s.tx) {
            if (t.ac == q.ac && t.activeHold()) {
                count++;
                principal += t.left;
                reserved += t.reserved;
            }
        }
        if (principal + reserved != a.held) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (count >= lookup(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (principal + q.amount > purchaseCap(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";
        long fee = purchaseFee(m.category);
        long total = q.amount + fee;
        if (a.free < total) return "AFND";

        Tx t = insert("OP", fee);
        t.expiry = expiry(m.category);
        t.left = q.amount;
        t.reserved = fee;
        a.free -= total;
        a.held += total;
        r.include(t);
        r.net = -total;
        r.audit = a.held;
        return r.commit("AHLD");
    }

    private int expiry(int category) {
        if (q.code == 1) return q.day + 1;
        int duration = lookup(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> duration = Math.min(duration, 3);
            case 3 -> duration = Math.max(duration, 4);
            case 4 -> duration++;
        }
        if (q.code == 2) duration += lookup(s.policy, 3, 2, 5, 7);
        return q.day + duration;
    }

    private long purchaseFee(int category) {
        int rate = switch (s.policy) {
            case 1 -> lookup(category, 65, 85, 120, 140);
            case 2 -> lookup(category, 75, 120, 150, 175);
            case 3 -> lookup(category, 40, 60, 95, 130);
            default -> lookup(category, 90, 100, 135, 125);
        };
        long quote = (q.amount * (long) rate + 5000) / 10000;
        quote = Math.max(quote, lookup(s.policy, 5, 2, 10, 1));
        if (q.code == 2) quote += lookup(s.policy, 25, 15, 40, 30);
        return Math.min(quote, lookup(s.policy, 1800, 2400, 1200, 3000));
    }

    private record Balance(long principal, long fees) {}

    // A rejection compensates the wallet but still used the original hold.
    // This also reconstructs the amounts released after the hold was cleared.
    private Balance uncaptured(int slot) {
        Tx hold = s.tx[slot];
        long principal = hold.amount, fees = hold.fee;
        for (Tx t : s.tx) {
            if (t.kind.equals("CA") && t.ref == slot) {
                principal -= t.amount;
                fees -= t.fee;
            }
        }
        return new Balance(principal, fees);
    }

    private String capture(Account a, Merchant m, Tx hold) {
        long pending = 0, spend = 0;
        int count = 0;
        for (Tx t : s.tx) {
            if (!t.kind.equals("CA")) continue;
            if (t.queued()) {
                count++;
                if (t.mc == q.mc) pending += t.amount;
            } else if (t.state.equals("RJ")) {
                continue;
            } else if (!t.posted()) {
                return "ABAL";
            }
            if (t.ac == q.ac && t.day == q.day) spend += t.amount;
        }
        if (count != s.pending || pending != m.pending || spend != a.spend) return "ABAL";
        if (a.spend + q.amount > purchaseCap(a)) return "ADAY";
        Balance balance = uncaptured(q.ref);
        if (hold.left != balance.principal() || hold.reserved != balance.fees()) return "ABAL";

        // Allocate the difference between two cumulative fee amounts.
        long through = hold.amount - hold.left + q.amount;
        long priorFee = hold.fee - hold.reserved;
        long fee = through == hold.amount ? hold.reserved : hold.fee * through / hold.amount - priorFee;
        if (fee < 0 || fee > hold.reserved || a.held < q.amount + fee) return "ABAL";
        hold.left -= q.amount;
        hold.reserved -= fee;
        a.held -= q.amount + fee;
        if (hold.left == 0) finish(hold, "CL");
        else hold.state = "PT";
        Tx t = insert("QU", fee);
        m.pending += q.amount;
        a.spend += q.amount;
        s.pending++;
        r.include(t);
        r.audit = a.held;
        return r.commit("ACAP");
    }

    private boolean release(Tx hold) {
        Account a = s.accounts[hold.ac];
        long credit = hold.left + hold.reserved;
        if (a.held < credit) return false;
        a.free += credit;
        a.held -= credit;
        r.count++;
        r.base += hold.left;
        r.fees += hold.reserved;
        r.net += credit;
        hold.left = hold.reserved = 0;
        finish(hold, q.op);
        return true;
    }

    private String expire() {
        for (Tx t : s.tx) {
            if (t.activeHold() && t.expiry <= q.day && !release(t)) return "ABAL";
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
                    if (q.slot == 0) return "BSTP";
                } else if (q.slot != 0) {
                    return "BARG";
                }
            }
            case "RJ" -> {
                if (q.slot != 0) return "BARG";
                if (q.code > 3) return "BOPT";
                if (s.accounts[q.ac].tier == 0) return "BACC";
                if (s.merchants[q.mc].category == 0) return "BMER";
                String issue = rejectReason(s.tx[q.ref]);
                if (issue != null) return issue;
            }
            case "RC" -> {
                if (q.ac != 0 || q.slot != 0 || q.ref != 0) return "BARG";
                if (q.code > 4) return "BOPT";
                if (s.merchants[q.mc].category == 0) return "BMER";
            }
            case "DY" -> {
                if (q.ac != 0 || q.mc != 0 || q.slot != 0 || q.ref != 0 || q.code != 0) return "BARG";
            }
        }
        ArrayList<Integer> queue = new ArrayList<>();
        String issue = checkQueue(queue);
        if (issue != null) return issue;
        for (int mc = 1; mc <= MERCHANTS; mc++) {
            if (!merchantBalances(mc)) return "BLED";
        }
        return switch (q.op) {
            case "BP" -> post(queue);
            case "RJ" -> rejectCapture(s.tx[q.ref]);
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private String rejectReason(Tx t) {
        if (!t.kind.equals("CA")) return "BREF";
        if (!t.ownedBy(q)) return "BOWN";
        if (!t.queued()) return "BDON";
        if (q.code == 1 && t.day != s.day) return "BAGE";
        if (q.code == 2 && t.day >= s.day) return "BAGE";
        if (q.code == 3) {
            for (Tx other : s.tx) {
                if ((other.queued() || other.posted()) && other.ref == t.ref
                        && other.seq < t.seq && other.day == t.day && other.amount == t.amount) {
                    return null;
                }
            }
            return "BTWN";
        }
        return null;
    }

    private boolean validSource(Tx capture) {
        Tx hold = s.tx[capture.ref];
        return hold.kind.equals("AU") && hold.ac == capture.ac && hold.mc == capture.mc
                && hold.seq < capture.seq && hold.day <= capture.day && capture.day < hold.expiry;
    }

    // Validate the entire queue before an interruption can commit a prefix.
    private String checkQueue(ArrayList<Integer> queue) {
        int posted = 0, settled = 0;
        boolean[] seen = new boolean[SLOTS + 1];
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (!t.kind.equals("CA")) continue;
            if (!validSource(t)) return "BSRC";
            if (t.queued()) {
                queue.add(i);
            } else {
                if (t.posted()) posted++;
                else if (!t.state.equals("RJ")) return "BQUE";
                settled++;
                if (t.ordinal < 1 || t.ordinal > s.ordinal || seen[t.ordinal]) return "BORD";
                seen[t.ordinal] = true;
            }
        }
        if (queue.size() != s.pending || posted != s.posted || settled != s.ordinal) return "BQUE";
        if (s.stop != 0 && (queue.isEmpty() || queue.get(0) != s.stop)) return "BCHK";
        if (q.is("BP") && q.mode == 'F' && !s.tx[q.slot].queued()) return "BSTP";
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (t.kind.equals("AU")) {
                Balance balance = uncaptured(i);
                if (balance.principal() < 0 || balance.fees() < 0) return "BSRC";
                if ((t.activeHold() || t.state.equals("CL"))
                        && (t.left != balance.principal() || t.reserved != balance.fees())) return "BSRC";
            } else if (t.posted() && t.back + t.open > t.amount) {
                return "BADJ";
            }
        }
        return null;
    }

    private boolean merchantBalances(int mc) {
        Merchant m = s.merchants[mc];
        long gross = 0, pending = 0, returned = 0, reserved = 0, sales = 0, returns = 0;
        int items = 0;
        for (Tx t : s.tx) {
            if (t.mc != mc) continue;
            if (t.queued()) {
                pending += t.amount;
            } else if (t.posted()) {
                gross += t.amount;
                returned += t.back;
                reserved += t.open;
                if (t.endDay == s.day) {
                    sales += t.amount;
                    items++;
                }
            } else if (t.kind.equals("RF") && t.day == s.day) {
                returns += t.amount;
            } else if (t.kind.equals("DS") && t.state.equals("AC") && t.endDay == s.day) {
                returns += t.amount;
            }
        }
        return gross == m.gross && pending == m.pending && returned == m.back
                && gross - returned == m.book && m.book - reserved == m.pay
                && sales == m.sales && items == m.items && returns == m.returns;
    }

    private boolean walletBalances(int ac) {
        Account a = s.accounts[ac];
        long held = 0, spend = 0;
        for (Tx t : s.tx) {
            if (t.ac != ac) continue;
            if (t.activeHold()) held += t.left + t.reserved;
            if ((t.queued() || t.posted()) && t.day == s.day) spend += t.amount;
        }
        return held == a.held && spend == a.spend;
    }

    private String post(ArrayList<Integer> queue) {
        if (queue.isEmpty()) return r.unchanged("BEMP");
        for (int slot : queue) {
            if (q.mode == 'F' && q.slot == slot) {
                s.stop = slot;
                r.flag = 'I';
                return "BINT";
            }
            retire(s.tx[slot]);
        }
        if (q.mode == 'R') {
            s.stop = 0;
            return r.commit("BRES");
        }
        return r.commit("BPOS");
    }

    private void retire(Tx t) {
        Merchant m = s.merchants[t.mc];
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        r.include(t);
        if (q.is("RJ")) {
            finish(t, "RJ");
            r.audit = m.pending;
            return;
        }
        finish(t, "PO");
        s.posted++;
        m.items++;
        m.gross += t.amount;
        m.book += t.amount;
        m.pay += t.amount;
        m.sales += t.amount;
        r.net += t.amount;
        if (t.day < s.day) r.audit += t.amount;
    }

    private String rejectCapture(Tx t) {
        Account a = s.accounts[q.ac];
        if (!walletBalances(q.ac)) return "BWAL";
        long credit = t.amount + t.fee;
        if (a.free + credit > 9_999_999_999L || (t.day == s.day && a.spend < t.amount)) return "BWAL";
        retire(t);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        if (q.code == 1) {
            dailySales(q.mc);
            return r.unchanged("BREC");
        }
        for (Tx t : s.tx) {
            if (t.mc != q.mc) continue;
            switch (q.code) {
                case 0 -> {
                    if (t.posted()) r.include(t);
                }
                case 2 -> {
                    if (t.queued()) {
                        r.include(t);
                        if (t.day < s.day) r.audit += t.amount;
                    }
                }
                case 3 -> {
                    if (t.kind.equals("CA") && t.state.equals("RJ")) {
                        r.include(t);
                        if (t.day == t.endDay) r.audit += t.amount;
                    }
                }
                case 4 -> {
                    if (t.kind.equals("DS") && t.state.equals("OP")) {
                        r.count++;
                        r.base += t.amount;
                        if (t.day < s.day) r.audit += t.amount;
                    }
                }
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
        return r.unchanged("BREC");
    }

    // Merchant zero selects the complete outgoing day for DY.
    private void dailySales(int mc) {
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc != 0 && i != mc) continue;
            Merchant m = s.merchants[i];
            r.count += m.items;
            r.base += m.sales;
            r.net += m.sales - m.returns;
        }
        for (Tx t : s.tx) {
            if (t.posted() && t.endDay == s.day && (mc == 0 || mc == t.mc)) {
                r.fees += t.fee;
                if (q.is("RC") && t.day < s.day) r.audit += t.amount;
            }
        }
    }

    private String closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) {
            if (!walletBalances(i)) return "BWAL";
        }
        dailySales(0);
        for (int i = 1; i <= MERCHANTS; i++) {
            Merchant m = s.merchants[i];
            r.audit += m.pending;
            m.resetDay();
        }
        for (int i = 1; i <= ACCOUNTS; i++) s.accounts[i].resetDay();
        s.day = q.day;
        return r.commit("BDAY");
    }

    private String aftercare() {
        if (q.ac == 0) return "DARG";
        switch (q.op) {
            case "ST" -> {
                if (q.mc != 0 || q.slot != 0 || q.ref != 0 || q.amount != 0) return "DARG";
                if (q.code > 3) return "DOPT";
            }
            case "RV" -> {
                if (q.slot != 0 || q.amount != 0) return "DARG";
                if (q.code != 1 && q.code != 2) return "DOPT";
            }
            case "RF", "DS" -> {
                if (q.slot == 0 || q.amount == 0) return "DARG";
                if (q.code > 2) return "DOPT";
            }
        }
        if (s.accounts[q.ac].tier == 0) return "DACC";
        if (q.is("ST")) {
            if (!walletBalances(q.ac)) return "DLED";
            return statement();
        }
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot != 0 && !s.tx[q.slot].empty()) return "DUSE";

        int saleSlot = q.ref;
        if (q.is("RV")) {
            Tx claim = s.tx[q.ref];
            if (!claim.kind.equals("DS")) return "DREF";
            if (!claim.ownedBy(q)) return "DOWN";
            if (!claim.state.equals("OP")) return "DONE";
            saleSlot = claim.ref;
        }
        Tx sale = s.tx[saleSlot];
        if (!sale.kind.equals("CA")) return "DREF";
        if (!sale.ownedBy(q)) return "DOWN";
        if (!sale.posted()) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || !validEnd(sale)
                || !validSource(sale) || !walletBalances(q.ac) || !merchantBalances(q.mc)) return "DLED";
        return adjust(saleSlot, m);
    }

    private boolean validEnd(Tx t) {
        return t.endStep > t.seq && t.endStep <= s.step && t.endDay >= t.day && t.endDay <= s.day;
    }

    private String adjust(int slot, Merchant m) {
        Tx sale = s.tx[slot];
        long realized = 0, disputed = 0;
        int openClaims = 0;
        boolean conflict = false;
        for (Tx t : s.tx) {
            if (t.empty() || t.ref != slot) continue;
            if (!t.ownedBy(q) || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step
                    || t.amount == 0 || t.amount > sale.amount || t.fee != 0) return "DLED";
            if (t.kind.equals("RF")) {
                if (!t.state.equals("OK") || t.endStep != 0) return "DLED";
                realized += t.amount;
            } else if (t.kind.equals("DS")) {
                if (t.state.equals("OP")) {
                    if (t.endDay != 0 || t.endStep != 0) return "DLED";
                    openClaims++;
                    disputed += t.amount;
                    if (t.code == q.code) conflict = true;
                } else {
                    if (!validEnd(t)) return "DLED";
                    if (t.state.equals("AC")) realized += t.amount;
                    else if (t.state.equals("MC")) {
                        if (t.code == q.code) conflict = true;
                    } else {
                        return "DLED";
                    }
                }
            } else {
                return "DLED";
            }
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amount) {
            return "DLED";
        }
        // Once verified, the prior available principal survives a rejection.
        r.audit = sale.amount - realized - disputed;
        if (q.is("RV")) return resolve(sale, s.tx[q.ref], m);

        boolean dispute = q.is("DS");
        int window = lookup(sale.policy, 14, 21, 30, 45);
        window += lookup(m.category, 0, 0, 7, -7);
        if (dispute) window += 14;
        if (q.code == 1) window = dispute ? 7 : 1;
        if (q.code == 2) window += 14;
        if (s.day - sale.endDay > window) return "DTIM";

        if (dispute) {
            if (conflict) return "DCON";
            if (openClaims > 0 && (s.policy == 1 || m.category == 4 || q.code == 1)) return "DCON";
        } else if (q.code == 1 && openClaims > 0) {
            return "DCON";
        }
        if (q.amount > r.audit || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : r.audit)) return "DFUL";

        insert(dispute ? "OP" : "OK", 0);
        r.count = 1;
        r.base = q.amount;
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return r.commit("DOPN");
        }
        credit(sale, m, q.amount);
        return r.commit("DRFD");
    }

    private String resolve(Tx sale, Tx claim, Merchant m) {
        if (q.code == 2) {
            int responseDays = lookup(claim.policy, 5, 7, 14, 14);
            if (m.category == 3) responseDays += 3;
            if (s.day - claim.day > responseDays) return "DLAT";
        }
        if (claim.amount > sale.open || m.pay + claim.amount > m.book) return "DLED";
        r.count = 1;
        r.base = claim.amount;
        sale.open -= claim.amount;
        if (q.code == 1) {
            finish(claim, "AC");
            credit(sale, m, claim.amount);
            return r.commit("DCRD");
        }
        finish(claim, "MC");
        m.pay += claim.amount;
        r.audit += claim.amount;
        return r.commit("DREL");
    }

    private void credit(Tx sale, Merchant m, long amount) {
        s.accounts[sale.ac].free += amount;
        sale.back += amount;
        m.book -= amount;
        m.back += amount;
        m.returns += amount;
        r.net = amount;
    }

    private record Event(int step, boolean terminal, int slot) {}

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            if (t.seq == 0 || t.seq > s.step || t.day == 0 || t.day > s.day) return "DLED";
            events.add(new Event(t.seq, false, i));
            if (t.endStep != 0) {
                if (!validEnd(t)) return "DLED";
                events.add(new Event(t.endStep, true, i));
            }
        }
        // A capture and the exhaustion of its hold can have the same step.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.terminal() ? 1 : 0)
                .thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifetime = 0, low = 0, high = 0, drop = 0;
        for (Event event : events) {
            Tx t = s.tx[event.slot()];
            int day = event.terminal() ? t.endDay : t.day;
            if (day < lastDay) return "DLED";
            lastDay = day;
            Balance delta = movement(event, t);
            if (delta == null) return "DLED";
            lifetime += delta.principal() - delta.fees();
            low = Math.min(low, lifetime);
            if (day >= firstDay) {
                r.count++;
                r.base += delta.principal();
                r.fees += delta.fees();
                r.net = r.base - r.fees;
                high = Math.max(high, r.net);
                drop = Math.max(drop, high - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifetime;
        if (opening < 10000 || opening > 300000 || opening + low < 0) return "DLED";
        r.audit = drop;
        return r.unchanged("DSTT");
    }

    private Balance movement(Event event, Tx t) {
        if (!event.terminal()) {
            return switch (t.kind) {
                case "LD" -> new Balance(t.amount, t.fee);
                case "WD", "AU" -> new Balance(-t.amount, t.fee);
                case "TR" -> t.ac == q.ac ? new Balance(-t.amount, t.fee) : new Balance(t.amount, 0);
                case "RF" -> new Balance(t.amount, 0);
                case "CA", "DS" -> new Balance(0, 0);
                default -> null;
            };
        }
        return switch (t.kind + t.state) {
            case "AUVO", "AUEX" -> {
                Balance release = uncaptured(event.slot());
                yield new Balance(release.principal(), -release.fees());
            }
            case "CARJ" -> new Balance(t.amount, -t.fee);
            case "DSAC" -> new Balance(t.amount, 0);
            case "AUCL", "CAPO", "DSMC" -> new Balance(0, 0);
            default -> null;
        };
    }
}
