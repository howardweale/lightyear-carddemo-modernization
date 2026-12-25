import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.StringTokenizer;

public class Candidate {
    private record Request(String op, int ac, int mc, int slot, int ref, int amount,
                           int day, int code, char mode, int serial) {
        private static int number(String line, int from, int to) {
            return Integer.parseInt(line, from, to, 10);
        }

        static Request parse(String line) {
            return new Request(line.substring(0, 2), number(line, 2, 4), number(line, 4, 6),
                    number(line, 6, 8), number(line, 8, 10), number(line, 10, 16),
                    number(line, 16, 19), number(line, 19, 21), line.charAt(21),
                    number(line, 22, 25));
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

        void add(long principal, long fee, long change) {
            count++;
            base += principal;
            fees += fee;
            net += change;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void resetDay() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void resetDay() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Txn {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy, limit;
        long amount, fee;
        int expiry;
        long left, reserved, back, open;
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

        boolean posted() {
            return kind.equals("CA") && state.equals("PO");
        }
    }

    // The numeric part of the summary follows exactly the checkpoint's numeric fields.
    private static final class Image {
        final StringBuilder text = new StringBuilder(4600);
        long sum;

        void numbers(long... values) {
            for (long value : values) {
                text.append(value).append(',');
                sum += value;
            }
        }

        void transaction(Txn t) {
            text.append(t.kind).append(t.state).append(',');
            if (t.empty()) return;
            sum += t.active() ? 2 : 1;
            numbers(t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy, t.limit,
                    t.amount, t.fee, t.expiry, t.left, t.reserved, t.back, t.open,
                    t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
        }
    }

    private static final class Tokens {
        final StringTokenizer fields;

        Tokens(String snapshot) {
            fields = new StringTokenizer(snapshot, ",");
        }

        int number() {
            return Integer.parseInt(fields.nextToken());
        }

        long money() {
            return Long.parseLong(fields.nextToken());
        }
    }

    private static final class State {
        int policy, limit, day, step, pending, posted, stop, ordinal;
        long fMark, aMark, bMark, dMark;
        // Index zero is a permanently empty row for absent request keys.
        final Account[] accounts = new Account[9];
        final Merchant[] merchants = new Merchant[7];
        final Txn[] tx = new Txn[41];

        State() {
            for (int i = 0; i < accounts.length; i++) accounts[i] = new Account();
            for (int i = 0; i < merchants.length; i++) merchants[i] = new Merchant();
            for (int i = 0; i < tx.length; i++) tx[i] = new Txn();
        }

        Image image() {
            Image output = new Image();
            output.numbers(policy, limit, day, step, pending, posted, stop, ordinal,
                    fMark, aMark, bMark, dMark);
            for (int i = 1; i < accounts.length; i++) {
                Account a = accounts[i];
                output.numbers(a.tier, a.lock, a.free, a.held, a.load, a.out, a.in, a.spend, a.ops);
            }
            for (int i = 1; i < merchants.length; i++) {
                Merchant m = merchants[i];
                output.numbers(m.category, m.book, m.pay, m.pending, m.gross, m.back,
                        m.sales, m.returns, m.items);
            }
            for (int i = 1; i < tx.length; i++) output.transaction(tx[i]);
            return output;
        }

        static State restore(String snapshot) {
            Tokens input = new Tokens(snapshot);
            State s = new State();
            s.policy = input.number();
            s.limit = input.number();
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
            for (int i = 1; i < s.accounts.length; i++) {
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
            for (int i = 1; i < s.merchants.length; i++) {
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
            for (int i = 1; i < s.tx.length; i++) {
                Txn t = s.tx[i];
                String tags = input.fields.nextToken();
                t.kind = tags.substring(0, 2);
                t.state = tags.substring(2);
                if (t.empty()) continue;
                t.seq = input.number();
                t.day = input.number();
                t.serial = input.number();
                t.ac = input.number();
                t.mc = input.number();
                t.ref = input.number();
                t.code = input.number();
                t.policy = input.number();
                t.limit = input.number();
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
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        Writer output = new OutputStreamWriter(System.out, StandardCharsets.US_ASCII);
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s = State.restore(line.substring(1));
            line = input.readLine();
        }
        while (line != null && !line.equals(".") && !line.isEmpty()) {
            boolean checkpoint = line.equals("!");
            output.write(checkpoint ? desk.s.image().text.toString() : desk.process(line));
            output.write('\n');
            output.flush();
            if (checkpoint) break;
            line = input.readLine();
        }
    }

    private String process(String line) {
        q = Request.parse(line);
        r = new Result();
        Image durable = s.image();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            r.flag = 'U';
            status = "KUND";
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            durable = s.image();
        } else {
            s = State.restore(durable.text.toString());
            if (r.flag == 'E') {
                r.count = 0;
                r.base = r.fees = r.net = 0;
            }
        }
        return response(status, durable.sum % 1_000_000_000L);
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
                case "QA", "QM", "QT", "RC", "ST" -> { }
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

    private static String digits(long value, int width) {
        String text = Long.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private static String signed(long value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    private String response(String status, long summary) {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Txn t = s.tx[slot];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        return String.join("|",
                status, q.op, digits(q.serial, 3), String.valueOf(r.flag),
                digits(s.policy, 2), digits(s.day, 3), digits(s.limit, 6),
                digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2),
                digits(a.free, 10), digits(a.held, 10), digits(a.spend, 10),
                digits(mc, 2), digits(m.category, 2), digits(m.book, 10),
                digits(m.pay, 10), digits(m.pending, 10),
                digits(slot, 2), t.kind, t.state, digits(t.ref, 2),
                digits(t.amount, 6), digits(t.fee, 6), digits(t.left, 6),
                digits(t.reserved, 6), digits(t.back, 6), digits(t.open, 6),
                digits(t.expiry, 3), digits(t.endDay, 3), digits(t.ordinal, 2),
                digits(s.stop, 2), digits(s.pending, 2), digits(s.posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(s.step, 3), digits(summary, 9));
    }

    private String seed() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        if (q.op.equals("CF")) {
            if (q.ac != 0 || q.mc != 0) return "KARG";
            if (q.amount < 20000 || q.amount > 300000) return "KAMT";
            if (q.code == s.policy && q.amount == s.limit) return r.unchanged("KCFG");
            s.policy = q.code;
            s.limit = q.amount;
            s.day = q.day;
            status = "KCFG";
        } else if (q.op.equals("OA")) {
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
        r.audit = (s.step + 1) * 1_000_000L + q.day * 1000 + q.serial;
        return r.commit(status);
    }

    private String query() {
        if (q.ref != 0 || q.amount != 0 || q.code != 0) return "KARG";
        if (q.op.equals("QA")) {
            if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
            Account a = s.accounts[q.ac];
            if (a.tier == 0) return "KMIS";
            r.count = a.ops;
            r.base = a.load + a.in;
            for (Txn t : s.tx) {
                if (t.ac == q.ac && t.day == s.day && isFunding(t.kind)) r.fees += t.fee;
            }
            r.net = r.base - a.out - r.fees;
            r.audit = s.fMark;
        } else if (q.op.equals("QM")) {
            if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
            Merchant m = s.merchants[q.mc];
            if (m.category == 0) return "KMIS";
            r.count = m.items;
            r.base = m.sales;
            for (Txn t : s.tx) {
                if (t.mc == q.mc && t.endDay == s.day && t.posted()) r.fees += t.fee;
            }
            r.net = r.base - m.returns;
            r.audit = s.bMark;
        } else {
            if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
            Txn t = s.tx[q.slot];
            if (t.empty()) return "KMIS";
            r.add(t.amount, t.fee, 0);
            r.audit = t.seq * 1_000_000L + t.day * 1000 + t.serial;
        }
        return r.unchanged("KGET");
    }

    private Txn insert(String state, long fee) {
        Txn t = s.tx[q.slot];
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

    private void finish(Txn t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    // All policy, category and tier tables have four entries, keyed from one.
    private static int lookup(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private long capacity(int percent) {
        return (long) s.limit * percent / 100;
    }

    private static boolean isFunding(String kind) {
        return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
    }

    private String funding() {
        if (q.mc != 0 || q.ref != 0) return "FARG";
        if (q.ac == 0) return "FACC";
        Account a = s.accounts[q.ac];
        if (q.op.equals("LK")) {
            if (q.slot != 0 || q.amount != 0) return "FARG";
            if (q.code > 2) return "FOPT";
            if (a.tier == 0) return "FACC";
            r.audit = a.ops;
            if (a.lock == q.code) return r.unchanged("FSAM");
            a.lock = q.code;
            r.count = 1;
            return r.commit("FLCK");
        }

        boolean transfer = q.op.equals("TR");
        boolean load = q.op.equals("LD");
        if (transfer) {
            if (q.code < 1 || q.code > 8) return "FREC";
            if (q.code == q.ac) return "FSLF";
        } else if (q.code > 1) {
            return "FOPT";
        }
        if (q.amount == 0 || q.amount > 400000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (!s.tx[q.slot].empty()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account target = transfer ? s.accounts[q.code] : a;
        if (transfer && target.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && target.lock >= 2) return "FFRZ";

        int withdrawals = checkFundingLedger(q.ac);
        if (withdrawals < 0) return "FLED";
        int maxOps = lookup(a.tier, 5, 8, 12, 18) + lookup(s.policy, 0, 0, 2, -1);
        if (a.ops >= maxOps) return "FOPS";
        if (load) {
            int percent = lookup(a.tier, 100, 125, 150, 200) + lookup(s.policy, 0, 20, 0, -15);
            if (a.load + q.amount > capacity(percent)) return "FLIM";
        } else {
            int percent = lookup(a.tier, 75, 100, 125, 150) + lookup(s.policy, 0, 0, 25, -15);
            if (a.out + q.amount > capacity(percent)) return "FOUT";
        }
        if (transfer) {
            if (checkFundingLedger(q.code) < 0) return "FLED";
            int percent = lookup(target.tier, 75, 100, 125, 175) + lookup(s.policy, 0, 0, 25, -15);
            if (target.in + q.amount > capacity(percent)) return "FRCV";
        }
        if (load || transfer) {
            int percent = lookup(target.tier, 125, 160, 200, 250) + lookup(s.policy, 0, 20, 25, -15);
            if (target.in + target.load + q.amount > capacity(percent)) return "FINC";
        }

        if (transfer) {
            String error = priceTransfer(a, target);
            if (error != null) return error;
        } else {
            r.fees = load ? loadFee(a) : withdrawalFee(a, withdrawals);
        }
        if (load && r.fees >= q.amount) return "FNET";
        if (!load && a.free < q.amount + r.fees) return "FBAL";
        r.net = (load ? q.amount : -q.amount) - r.fees;
        if (a.free + r.net < 0 || a.free + r.net > 9_999_999_999L) return "FRNG";
        if (transfer && target.free + q.amount > 9_999_999_999L) return "FRNG";

        long priorFree = a.free, priorReceipt = target.free;
        long priorOut = a.out, priorIn = target.in;
        Txn t = insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        if (load) a.load += q.amount;
        else a.out += q.amount;
        if (transfer) {
            target.free += q.amount;
            target.in += q.amount;
            if (a.free + t.amount + t.fee != priorFree || target.free - t.amount != priorReceipt
                    || a.out - t.amount != priorOut || target.in - t.amount != priorIn) {
                return "FCHK";
            }
        }
        r.audit = load ? a.load : a.out;
        r.count = 1;
        r.base = q.amount;
        return r.commit(load ? "FLOD" : transfer ? "FXFR" : "FWDR");
    }

    // Return today's withdrawal count for pricing, or -1 for an inconsistent ledger.
    private int checkFundingLedger(int key) {
        Account a = s.accounts[key];
        long load = 0, out = 0, in = 0;
        int initiated = 0, withdrawals = 0;
        for (Txn t : s.tx) {
            if (t.day != s.day || !isFunding(t.kind)) continue;
            if (t.ac != key && !(t.kind.equals("TR") && t.code == key)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq < 1 || t.seq > s.step) return -1;
            if (t.ac != key) {
                in += t.amount;
            } else {
                initiated++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        if (a.load != load || a.out != out || a.in != in || a.ops != initiated) return -1;
        return withdrawals;
    }

    // Funding fees are quoted in ten-thousandths of a cent. Standard service
    // rounds ties to even. Express service rounds up in five-cent units.
    private long fundingFee(long raw, int minimum, int maximum) {
        long cents;
        if (!q.op.equals("TR") && q.code == 1) {
            cents = ((raw + 49999) / 50000) * 5;
        } else {
            cents = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && cents % 2 == 1)) cents++;
        }
        return Math.min(maximum, Math.max(minimum, cents));
    }

    private long loadFee(Account a) {
        int rate = lookup(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycle = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((cycle == 1 || cycle == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200000 + q.amount * 10L, 25, 1700);
        return fundingFee(raw, billable > 0 ? 2 : 0, 950);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = lookup(a.tier, 85, 70, 55, 40);
        int band = lookup(a.tier, 10000, 20000, 35000, 50000);
        int service = lookup(s.policy, 30, 50, 15, 70);
        if (weekend()) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + (long) q.amount * rate + Math.max(0, q.amount - band) * 30L;
        return q.code == 1 ? fundingFee(raw, 75, 2500) : fundingFee(raw, 10, 1800);
    }

    private String priceTransfer(Account sender, Account recipient) {
        long sent = 0, received = 0;
        Txn latest = s.tx[0];
        for (Txn t : s.tx) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int commonTier = Math.min(sender.tier, recipient.tier);
        int percent = lookup(commonTier, 60, 80, 100, 125) + lookup(s.policy, 0, 0, 15, -10);
        if (sent + q.amount > capacity(percent)) return "FPRL";
        long discounted = 0;
        if (received > sent) {
            long offset = Math.min(received - sent, q.amount);
            if (sent + offset > capacity(lookup(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest.ac == q.code && latest.code == q.ac) {
                discounted = Math.min(offset, latest.amount);
            }
        }
        int rate = lookup(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + recipient.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        r.fees = fundingFee(raw, 1, 900);
        return null;
    }

    private String purchase() {
        boolean hold = q.op.equals("AU");
        boolean capture = q.op.equals("CA");
        if (hold || capture) {
            if (hold && q.ref != 0) return "AARG";
            if (q.code > (hold ? 2 : 1)) return "AOPT";
            if (q.amount == 0) return "AAMT";
            if (q.slot == 0) return "ASLT";
        } else {
            if (q.slot != 0 || q.amount != 0 || q.code != 0) return "AARG";
            if (q.op.equals("EX")) {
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
        String status;
        if (hold) {
            status = authorize(a, m);
        } else {
            Txn parent = s.tx[q.ref];
            if (!parent.kind.equals("AU")) return "AREF";
            if (parent.ac != q.ac || parent.mc != q.mc) return "AOWN";
            if (!parent.active()) return "ADON";
            if (parent.state.equals("OP")) {
                if (parent.left != parent.amount || parent.reserved != parent.fee) return "ABAL";
            } else if (parent.left >= parent.amount) {
                return "ABAL";
            }
            if (q.day >= parent.expiry) return "ALAT";
            if (capture) {
                if (q.amount > parent.left) return "AOVR";
                if (q.code == 1 && q.amount < parent.left) return "AFUL";
                status = capture(a, m, parent);
            } else {
                if (!release(parent)) return "ABAL";
                status = r.commit("AVOI");
            }
        }
        if (r.flag == 'C') r.audit = a.held;
        return status;
    }

    private long purchaseLimit(Account a) {
        return capacity(lookup(a.tier, 100, 150, 200, 300));
    }

    private String authorize(Account a, Merchant m) {
        int holds = 0;
        long principal = 0, fees = 0;
        for (Txn t : s.tx) {
            if (t.ac == q.ac && t.kind.equals("AU") && t.active()) {
                holds++;
                principal += t.left;
                fees += t.reserved;
            }
        }
        if (principal + fees != a.held) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (holds >= lookup(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (principal + q.amount > purchaseLimit(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";
        int term = lookup(m.category, 2, 3, 5, 7);
        if (s.policy == 2) term = Math.min(3, term);
        if (s.policy == 3) term = Math.max(4, term);
        if (s.policy == 4) term++;
        if (q.code == 1) term = 1;
        if (q.code == 2) term += lookup(s.policy, 3, 2, 5, 7);

        int rate = switch (s.policy) {
            case 1 -> lookup(m.category, 65, 85, 120, 140);
            case 2 -> lookup(m.category, 75, 120, 150, 175);
            case 3 -> lookup(m.category, 40, 60, 95, 130);
            default -> lookup(m.category, 90, 100, 135, 125);
        };
        long fee = ((long) q.amount * rate + 5000) / 10000;
        fee = Math.max(fee, lookup(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += lookup(s.policy, 25, 15, 40, 30);
        fee = Math.min(fee, lookup(s.policy, 1800, 2400, 1200, 3000));
        long total = q.amount + fee;
        if (a.free < total) return "AFND";

        Txn t = insert("OP", fee);
        t.expiry = q.day + term;
        t.left = t.amount;
        t.reserved = fee;
        a.free -= total;
        a.held += total;
        r.add(q.amount, fee, -total);
        return r.commit("AHLD");
    }

    private String capture(Account a, Merchant m, Txn parent) {
        int queued = 0;
        long merchantDue = 0, spent = 0, prior = 0, fees = 0;
        for (Txn t : s.tx) {
            if (!t.kind.equals("CA")) continue;
            if (t.queued()) {
                queued++;
                if (t.mc == q.mc) merchantDue += t.amount;
            }
            if (!t.state.equals("RJ") && t.day == q.day && t.ac == q.ac) spent += t.amount;
            // Rejected captures remain part of the cumulative fee allocation.
            if (t.ref == q.ref) {
                prior += t.amount;
                fees += t.fee;
            }
        }
        if (queued != s.pending || merchantDue != m.pending || spent != a.spend) return "ABAL";
        if (a.spend + q.amount > purchaseLimit(a)) return "ADAY";
        if (prior + parent.left != parent.amount || fees + parent.reserved != parent.fee) return "ABAL";
        long fee = q.amount == parent.left ? parent.reserved
                : parent.fee * (prior + q.amount) / parent.amount - fees;
        if (!draw(parent, q.amount, fee)) return "ABAL";
        insert("QU", fee);
        m.pending += q.amount;
        s.pending++;
        a.spend += q.amount;
        r.add(q.amount, fee, 0);
        return r.commit("ACAP");
    }

    private boolean draw(Txn hold, long amount, long fee) {
        Account a = s.accounts[hold.ac];
        if (hold.left == 0 || hold.left > hold.amount || hold.reserved > hold.fee
                || a.held < hold.left + hold.reserved) return false;
        if (amount < 1 || amount > hold.left || fee < 0 || fee > hold.reserved) return false;
        if (amount == hold.left && fee != hold.reserved) return false;
        a.held -= amount + fee;
        hold.left -= amount;
        hold.reserved -= fee;
        if (hold.left > 0) hold.state = "PT";
        else finish(hold, q.op.equals("CA") ? "CL" : q.op);
        return true;
    }

    private boolean release(Txn hold) {
        long amount = hold.left, fee = hold.reserved;
        if (!draw(hold, amount, fee)) return false;
        s.accounts[hold.ac].free += amount + fee;
        r.add(amount, fee, amount + fee);
        return true;
    }

    private String expire() {
        for (Txn t : s.tx) {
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
                    if (!s.tx[q.slot].queued()) return "BSTP";
                } else if (q.slot != 0) return "BARG";
            }
            case "RJ" -> {
                if (q.slot != 0) return "BARG";
                if (q.code > 3) return "BOPT";
                if (s.accounts[q.ac].tier == 0) return "BACC";
                if (s.merchants[q.mc].category == 0) return "BMER";
                Txn t = s.tx[q.ref];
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
                if (s.merchants[q.mc].category == 0) return "BMER";
            }
            case "DY" -> {
                if (q.ac != 0 || q.mc != 0 || q.slot != 0 || q.ref != 0 || q.code != 0) return "BARG";
            }
        }
        String error = verifySettlement();
        if (error != null) return error;
        return switch (q.op) {
            case "BP" -> postBatch();
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private boolean hasEarlierCapture(Txn t) {
        for (Txn other : s.tx) {
            if ((other.queued() || other.posted()) && other.ref == t.ref && other.seq < t.seq
                    && other.day == t.day && other.amount == t.amount) return true;
        }
        return false;
    }

    // Check the whole queue and the books before committing any part of a batch.
    private String verifySettlement() {
        int pending = 0, first = 0, posted = 0, retired = 0;
        boolean[] ordinals = new boolean[s.tx.length];
        long[] realized = new long[s.tx.length];
        long[] disputed = new long[s.tx.length];
        Merchant[] books = new Merchant[s.merchants.length];
        for (int i = 1; i < books.length; i++) books[i] = new Merchant();
        for (int i = 1; i < s.tx.length; i++) {
            Txn t = s.tx[i];
            if (t.kind.equals("CA")) {
                Txn hold = s.tx[t.ref];
                if (!hold.kind.equals("AU") || t.ac != hold.ac || t.mc != hold.mc
                        || t.seq <= hold.seq || t.day >= hold.expiry) return "BSRC";
                Merchant b = books[t.mc];
                if (t.queued()) {
                    if (first == 0) first = i;
                    pending++;
                    b.pending += t.amount;
                } else {
                    if (t.ordinal < 1 || t.ordinal > s.ordinal || ordinals[t.ordinal]) return "BORD";
                    ordinals[t.ordinal] = true;
                    retired++;
                    if (t.posted()) {
                        posted++;
                        b.gross += t.amount;
                        if (t.endDay == s.day) {
                            b.sales += t.amount;
                            b.items++;
                        }
                    } else if (!t.state.equals("RJ")) return "BQUE";
                }
            } else if (t.kind.equals("RF") || t.kind.equals("DS")) {
                Txn sale = s.tx[t.ref];
                if (!sale.posted() || t.ac != sale.ac || t.mc != sale.mc) return "BADJ";
                boolean refund = t.kind.equals("RF");
                if (refund || t.state.equals("AC")) {
                    realized[t.ref] += t.amount;
                    if ((refund ? t.day : t.endDay) == s.day) books[t.mc].returns += t.amount;
                } else if (t.state.equals("OP")) {
                    disputed[t.ref] += t.amount;
                }
            }
        }
        if (pending != s.pending) return "BQUE";
        if (s.stop != 0 && first != s.stop) return "BCHK";
        if (retired != s.ordinal || posted != s.posted) return "BORD";
        for (int i = 1; i < s.tx.length; i++) {
            Txn t = s.tx[i];
            if (!t.posted()) continue;
            if (t.back != realized[i] || t.open != disputed[i] || t.back + t.open > t.amount) return "BADJ";
            Merchant b = books[t.mc];
            b.back += t.back;
            b.book += t.amount - t.back;
            b.pay += t.amount - t.back - t.open;
        }
        for (int i = 1; i < books.length; i++) {
            Merchant b = books[i], m = s.merchants[i];
            if (b.pending != m.pending || b.gross != m.gross || b.back != m.back || b.book != m.book
                    || b.pay != m.pay || b.sales != m.sales || b.returns != m.returns
                    || b.items != m.items) return "BLED";
        }
        return null;
    }

    private void retire(Txn t, boolean rejected) {
        Merchant m = s.merchants[t.mc];
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        finish(t, rejected ? "RJ" : "PO");
        r.add(t.amount, t.fee, rejected ? 0 : t.amount);
        if (rejected) {
            r.audit = m.pending;
        } else {
            s.posted++;
            m.items++;
            m.gross += t.amount;
            m.book += t.amount;
            m.pay += t.amount;
            m.sales += t.amount;
            if (t.day < s.day) r.audit += t.amount;
        }
    }

    private String postBatch() {
        if (s.pending == 0) return r.unchanged("BEMP");
        int start = q.mode == 'R' ? s.stop : 1;
        for (int i = start; i < s.tx.length; i++) {
            Txn t = s.tx[i];
            if (!t.queued()) continue;
            if (q.mode == 'F' && i == q.slot) {
                s.stop = i;
                r.flag = 'I';
                return "BINT";
            }
            retire(t, false);
        }
        if (q.mode == 'R') {
            s.stop = 0;
            return r.commit("BRES");
        }
        return r.commit("BPOS");
    }

    private String rejectCapture() {
        Txn t = s.tx[q.ref];
        Account a = s.accounts[q.ac];
        long credit = t.amount + t.fee;
        if (a.free + credit > 9_999_999_999L || (t.day == s.day && a.spend < t.amount)) return "BWAL";
        retire(t, true);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        Merchant m = s.merchants[q.mc];
        if (q.code == 1) {
            dailySales(q.mc);
        } else {
            for (Txn t : s.tx) {
                if (t.mc != q.mc) continue;
                if (q.code == 0 && t.posted()) {
                    r.add(t.amount, t.fee, 0);
                } else if (q.code == 2 && t.queued()) {
                    r.add(t.amount, t.fee, t.amount + t.fee);
                    if (t.day < s.day) r.audit += t.amount;
                } else if (q.code == 3 && t.kind.equals("CA") && t.state.equals("RJ")) {
                    r.add(t.amount, t.fee, t.amount + t.fee);
                    if (t.day == t.endDay) r.audit += t.amount;
                } else if (q.code == 4 && t.kind.equals("DS") && t.state.equals("OP")) {
                    r.add(t.amount, 0, -t.amount);
                    if (t.day < s.day) r.audit += t.amount;
                }
            }
            if (q.code == 0) {
                r.net = m.book;
                r.audit = m.pay;
            }
        }
        return r.unchanged("BREC");
    }

    private void dailySales(int merchant) {
        for (Txn t : s.tx) {
            if (!t.posted() || t.endDay != s.day || (merchant != 0 && t.mc != merchant)) continue;
            r.add(t.amount, t.fee, t.amount);
            if (merchant != 0 && t.day < s.day) r.audit += t.amount;
        }
        for (int i = 1; i < s.merchants.length; i++) {
            if (merchant == 0 || merchant == i) r.net -= s.merchants[i].returns;
        }
    }

    private String closeDay() {
        dailySales(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.resetDay();
        }
        for (Account a : s.accounts) a.resetDay();
        s.day = q.day;
        return r.commit("BDAY");
    }

    private String aftercare() {
        if (q.ac == 0) return "DARG";
        boolean statement = q.op.equals("ST");
        boolean resolve = q.op.equals("RV");
        if (statement) {
            if (q.mc != 0 || q.slot != 0 || q.ref != 0 || q.amount != 0) return "DARG";
            if (q.code > 3) return "DOPT";
        } else if (resolve) {
            if (q.slot != 0 || q.amount != 0) return "DARG";
            if (q.code != 1 && q.code != 2) return "DOPT";
        } else {
            if (q.slot == 0 || q.amount == 0) return "DARG";
            if (q.code > 2) return "DOPT";
        }
        if (s.accounts[q.ac].tier == 0) return "DACC";
        if (statement) return statement();
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot != 0 && !s.tx[q.slot].empty()) return "DUSE";

        int saleKey = q.ref;
        if (resolve) {
            Txn dispute = s.tx[q.ref];
            if (!dispute.kind.equals("DS")) return "DREF";
            if (dispute.ac != q.ac || dispute.mc != q.mc) return "DOWN";
            if (!dispute.state.equals("OP")) return "DONE";
            saleKey = dispute.ref;
        }
        Txn sale = s.tx[saleKey];
        if (!sale.kind.equals("CA")) return "DREF";
        if (sale.ac != q.ac || sale.mc != q.mc) return "DOWN";
        if (!sale.posted()) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || sale.endStep <= sale.seq
                || sale.endStep > s.step || sale.endDay < sale.day || sale.endDay > s.day) return "DLED";
        Txn hold = s.tx[sale.ref];
        if (!hold.kind.equals("AU") || hold.ac != q.ac) return "DLED";
        if (hold.mc != q.mc) return "DOWN";
        if (unallocated(sale.ref) == null) return "DLED";

        Claims claims = claimsOn(saleKey);
        if (claims == null) return "DLED";
        // Later rejections retain the verified amount available before this request.
        r.audit = claims.available;
        if (resolve) return resolveDispute(sale, s.tx[q.ref], m);
        boolean dispute = q.op.equals("DS");
        int allowed = lookup(sale.policy, 14, 21, 30, 45) + lookup(m.category, 0, 0, 7, -7);
        if (dispute) allowed += 14;
        if (q.code == 1) allowed = dispute ? 7 : 1;
        if (q.code == 2) allowed += 14;
        if (s.day - sale.endDay > allowed) return "DTIM";
        if (dispute) {
            if (claims.conflict) return "DCON";
            if (claims.count > 0 && (s.policy == 1 || m.category == 4 || q.code == 1)) return "DCON";
        } else if (q.code == 1 && claims.count > 0) {
            return "DCON";
        }
        if (q.amount > claims.available || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : claims.available)) return "DFUL";

        insert(dispute ? "OP" : "OK", 0);
        r.add(q.amount, 0, 0);
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return r.commit("DOPN");
        }
        credit(sale, m, q.amount);
        return r.commit("DRFD");
    }

    private record Allocation(long amount, long fee) { }

    // Reconstruct the balance immediately before a release, even after the
    // hold's stored balances have been cleared.
    private Allocation unallocated(int slot) {
        Txn hold = s.tx[slot];
        if (!hold.kind.equals("AU") || hold.ac != q.ac || hold.ref != 0 || hold.seq == 0) return null;
        long amount = hold.amount, fee = hold.fee;
        int lastDraw = 0;
        for (Txn child : s.tx) {
            if (!child.kind.equals("CA") || child.ref != slot) continue;
            if (child.ac != hold.ac || child.mc != hold.mc || child.seq <= hold.seq
                    || child.seq > s.step || child.day < hold.day || child.day >= hold.expiry
                    || child.amount == 0 || child.amount > amount || child.fee > fee) return null;
            amount -= child.amount;
            fee -= child.fee;
            lastDraw = Math.max(lastDraw, child.seq);
        }
        boolean valid = switch (hold.state) {
            case "OP", "PT" -> amount == hold.left && amount > 0 && fee == hold.reserved
                    && hold.endStep == 0 && (lastDraw == 0) == hold.state.equals("OP");
            case "CL" -> amount == 0 && fee == 0 && lastDraw == hold.endStep;
            case "VO", "EX" -> amount > 0 && lastDraw < hold.endStep
                    && hold.endStep > hold.seq && hold.endStep <= s.step;
            default -> false;
        };
        return valid ? new Allocation(amount, fee) : null;
    }

    private record Claims(long available, int count, boolean conflict) { }

    private Claims claimsOn(int saleKey) {
        Txn sale = s.tx[saleKey];
        int count = 0;
        boolean conflict = false;
        long realized = 0, disputed = 0;
        for (Txn t : s.tx) {
            if (t.ref != saleKey || t.empty()) continue;
            if (t.ac != q.ac || t.mc != q.mc || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step || t.amount == 0
                    || t.amount > sale.amount || t.fee != 0) return null;
            if (t.kind.equals("RF")) {
                if (!t.state.equals("OK") || t.endStep != 0) return null;
                realized += t.amount;
            } else if (t.kind.equals("DS")) {
                if (t.state.equals("OP")) {
                    if (t.endStep != 0 || t.endDay != 0) return null;
                    count++;
                    disputed += t.amount;
                    if (t.code == q.code) conflict = true;
                } else {
                    if (t.endStep <= t.seq || t.endStep > s.step || t.endDay < t.day
                            || t.endDay > s.day) return null;
                    if (t.state.equals("AC")) realized += t.amount;
                    else if (t.state.equals("MC")) {
                        if (t.code == q.code) conflict = true;
                    } else return null;
                }
            } else return null;
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amount) return null;
        return new Claims(sale.amount - realized - disputed, count, conflict);
    }

    private String resolveDispute(Txn sale, Txn dispute, Merchant m) {
        if (q.code == 2) {
            int allowed = lookup(dispute.policy, 5, 7, 14, 14) + (m.category == 3 ? 3 : 0);
            if (s.day - dispute.day > allowed) return "DLAT";
        }
        if (dispute.amount > sale.open || m.pay + dispute.amount > m.book) return "DLED";
        r.add(dispute.amount, 0, 0);
        sale.open -= dispute.amount;
        if (q.code == 1) {
            finish(dispute, "AC");
            credit(sale, m, dispute.amount);
            return r.commit("DCRD");
        }
        finish(dispute, "MC");
        m.pay += dispute.amount;
        r.audit += dispute.amount;
        return r.commit("DREL");
    }

    private void credit(Txn sale, Merchant m, long amount) {
        s.accounts[q.ac].free += amount;
        sale.back += amount;
        m.book -= amount;
        m.back += amount;
        m.returns += amount;
        r.net = amount;
    }

    private record Event(int step, int day, boolean closing, long principal, long fee) { }

    private String statement() {
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        ArrayList<Event> history = new ArrayList<>();
        for (int slot = 1; slot < s.tx.length; slot++) {
            Txn t = s.tx[slot];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            long principal = 0, fee = 0;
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
                    principal = t.ac == q.ac ? -t.amount : t.amount;
                    fee = t.ac == q.ac ? t.fee : 0;
                }
                case "RF" -> principal = t.amount;
                case "CA", "DS" -> { }
                default -> { return "DLED"; }
            }
            history.add(new Event(t.seq, t.day, false, principal, fee));
            if (t.endStep == 0) continue;
            principal = fee = 0;
            switch (t.state) {
                case "VO", "EX" -> {
                    Allocation remaining = unallocated(slot);
                    if (remaining == null) return "DLED";
                    principal = remaining.amount;
                    fee = -remaining.fee;
                }
                case "RJ" -> {
                    principal = t.amount;
                    fee = -t.fee;
                }
                case "AC" -> principal = t.amount;
                case "CL", "PO", "MC" -> { }
                default -> { return "DLED"; }
            }
            history.add(new Event(t.endStep, t.endDay, true, principal, fee));
        }
        // A capture can create a new row and close its parent at the same step.
        history.sort(Comparator.comparingInt(Event::step).thenComparingInt(e -> e.closing ? 1 : 0));
        long lifeNet = 0, low = 0, high = 0, worstDrop = 0;
        int lastDay = 0;
        for (Event e : history) {
            if (e.day < lastDay) return "DLED";
            lastDay = e.day;
            long net = e.principal - e.fee;
            lifeNet += net;
            low = Math.min(low, lifeNet);
            if (e.day >= firstDay) {
                r.add(e.principal, e.fee, net);
                high = Math.max(high, r.net);
                worstDrop = Math.max(worstDrop, high - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifeNet;
        if (opening < 10000 || opening > 300000 || opening + low < 0) return "DLED";
        r.audit = worstDrop;
        return r.unchanged("DSTT");
    }
}
