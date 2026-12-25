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

    private static final class Request {
        final String op;
        final int ac, mc, slot, ref, day, code, serial;
        final long amount;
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
    }

    // Checkpoints contain only primitive fields and two-character codes.
    // Each numeric field contributes exactly once to the state summary.
    private record Image(String text, long summary) {}

    private static final class Encoder {
        final StringBuilder text = new StringBuilder("C1");
        long sum;

        void numbers(long... values) {
            for (long value : values) {
                text.append(',').append(value);
                sum += value;
            }
        }

        Image finish() {
            return new Image(text.toString(), sum % 1_000_000_000L);
        }
    }

    private static final class Decoder {
        final StringTokenizer tokens;

        Decoder(String text) {
            tokens = new StringTokenizer(text, ",");
            tokens.nextToken();
        }

        int number() {
            return Integer.parseInt(tokens.nextToken());
        }

        long cents() {
            return Long.parseLong(tokens.nextToken());
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void resetDay() {
            load = out = in = spend = 0;
            ops = 0;
        }

        void write(Encoder e) {
            e.numbers(tier, lock, free, held, load, out, in, spend, ops);
        }

        void read(Decoder d) {
            tier = d.number();
            lock = d.number();
            free = d.cents();
            held = d.cents();
            load = d.cents();
            out = d.cents();
            in = d.cents();
            spend = d.cents();
            ops = d.number();
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void resetDay() {
            sales = returns = 0;
            items = 0;
        }

        void write(Encoder e) {
            e.numbers(category, book, pay, pending, gross, back, sales, returns, items);
        }

        void read(Decoder d) {
            category = d.number();
            book = d.cents();
            pay = d.cents();
            pending = d.cents();
            gross = d.cents();
            back = d.cents();
            sales = d.cents();
            returns = d.cents();
            items = d.number();
        }
    }

    private static final class Tx {
        String kind = "00", state = "00";
        int seq, day, serial, ac, mc, ref, code, policy;
        long limit, amount, fee;
        int expiry;
        long left, reserve, back, open;
        int endDay, endSerial, endCode, endStep, ordinal;

        boolean used() {
            return !kind.equals("00");
        }

        boolean activeHold() {
            return kind.equals("AU") && (state.equals("OP") || state.equals("PT"));
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }

        boolean belongsTo(Request request) {
            return ac == request.ac && mc == request.mc;
        }

        void write(Encoder e) {
            e.text.append(',').append(kind);
            if (!used()) return;
            e.text.append(',').append(state);
            e.sum++;
            if (state.equals("OP") || state.equals("PT")) e.sum++;
            e.numbers(seq, day, serial, ac, mc, ref, code, policy, limit, amount, fee,
                    expiry, left, reserve, back, open, endDay, endSerial, endCode, endStep, ordinal);
        }

        void read(Decoder d) {
            kind = d.tokens.nextToken();
            if (!used()) return;
            state = d.tokens.nextToken();
            seq = d.number();
            day = d.number();
            serial = d.number();
            ac = d.number();
            mc = d.number();
            ref = d.number();
            code = d.number();
            policy = d.number();
            limit = d.cents();
            amount = d.cents();
            fee = d.cents();
            expiry = d.number();
            left = d.cents();
            reserve = d.cents();
            back = d.cents();
            open = d.cents();
            endDay = d.number();
            endSerial = d.number();
            endCode = d.number();
            endStep = d.number();
            ordinal = d.number();
        }
    }

    private static final class State {
        int policy, day, step, pending, posted, stop, ordinal;
        long limit;
        // The optional family marks are initialized to zero and have no writers.
        long fMark, aMark, bMark, dMark;
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] tx = new Tx[SLOTS + 1];

        State() {
            // Row zero supplies the blank data used for an absent selection.
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) tx[i] = new Tx();
        }

        Image image() {
            Encoder e = new Encoder();
            e.numbers(policy, limit, day, step, pending, posted, stop, ordinal,
                    fMark, aMark, bMark, dMark);
            for (int i = 1; i <= ACCOUNTS; i++) accounts[i].write(e);
            for (int i = 1; i <= MERCHANTS; i++) merchants[i].write(e);
            for (int i = 1; i <= SLOTS; i++) tx[i].write(e);
            return e.finish();
        }

        static State restore(String text) {
            Decoder d = new Decoder(text);
            State restored = new State();
            restored.policy = d.number();
            restored.limit = d.cents();
            restored.day = d.number();
            restored.step = d.number();
            restored.pending = d.number();
            restored.posted = d.number();
            restored.stop = d.number();
            restored.ordinal = d.number();
            restored.fMark = d.cents();
            restored.aMark = d.cents();
            restored.bMark = d.cents();
            restored.dMark = d.cents();
            for (int i = 1; i <= ACCOUNTS; i++) restored.accounts[i].read(d);
            for (int i = 1; i <= MERCHANTS; i++) restored.merchants[i].read(d);
            for (int i = 1; i <= SLOTS; i++) restored.tx[i].read(d);
            return restored;
        }
    }

    private State s = new State();
    private Image saved = s.image();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        Candidate desk = new Candidate();
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s = State.restore(line.substring(1));
            desk.saved = desk.s.image();
            line = input.readLine();
        }
        while (line != null && !line.equals(".")) {
            boolean checkpoint = line.equals("!");
            output.write(checkpoint ? desk.saved.text() : desk.handle(line));
            output.write('\n');
            output.flush();
            if (checkpoint) return;
            line = input.readLine();
        }
    }

    private String handle(String line) {
        q = new Request(line);
        r = new Result();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            status = "KUND";
            r.flag = 'U';
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            saved = s.image();
        } else {
            s = State.restore(saved.text());
            if (r.flag == 'E') {
                r.count = 0;
                r.base = r.fees = r.net = 0;
            }
        }
        return response(status);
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

    private static String digits(long value, int width) {
        String text = Long.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private static String signed(long value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 11);
    }

    private String response(String status) {
        int slot = q.slot == 0 ? q.ref : q.slot;
        Tx t = s.tx[slot];
        int ac = q.ac == 0 ? t.ac : q.ac;
        int mc = q.mc == 0 ? t.mc : q.mc;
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
                digits(t.reserve, 6), digits(t.back, 6), digits(t.open, 6),
                digits(t.expiry, 3), digits(t.endDay, 3), digits(t.ordinal, 2),
                digits(s.stop, 2), digits(s.pending, 2), digits(s.posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(s.step, 3), digits(saved.summary(), 9));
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

    private String seed() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        if (q.op.equals("CF")) {
            if (q.ac != 0 || q.mc != 0) return "KARG";
            if (q.amount < 20_000 || q.amount > 300_000) return "KAMT";
            if (q.code == s.policy && q.amount == s.limit) return r.unchanged("KCFG");
            s.policy = q.code;
            s.limit = q.amount;
            s.day = q.day;
            status = "KCFG";
        } else if (q.op.equals("OA")) {
            if (q.ac == 0 || q.mc != 0) return "KARG";
            if (q.amount < 10_000 || q.amount > 300_000) return "KAMT";
            Account a = s.accounts[q.ac];
            if (a.tier != 0) return "KDUP";
            a.tier = q.code;
            a.free = r.net = q.amount;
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
        if (q.op.equals("QA")) {
            if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
            Account a = s.accounts[q.ac];
            if (a.tier == 0) return "KMIS";
            r.count = a.ops;
            r.base = a.load + a.in;
            for (Tx t : s.tx) {
                if (t.ac == q.ac && t.day == s.day && t.funding()) r.fees += t.fee;
            }
            r.net = r.base - a.out - r.fees;
            r.audit = s.fMark;
        } else if (q.op.equals("QM")) {
            if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
            if (s.merchants[q.mc].category == 0) return "KMIS";
            dailySales(q.mc);
            r.audit = s.bMark;
        } else {
            if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
            Tx t = s.tx[q.slot];
            if (!t.used()) return "KMIS";
            r.count = 1;
            r.base = t.amount;
            r.fees = t.fee;
            r.audit = stamp(t.seq, t.day, t.serial);
        }
        return r.unchanged("KGET");
    }

    // All policy, tier and category tables below have keys 1 through 4.
    private static int pick(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            default -> fourth;
        };
    }

    private long capacity(int percent) {
        return s.limit * percent / 100;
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
            if (q.code < 1 || q.code > ACCOUNTS) return "FREC";
            if (q.code == q.ac) return "FSLF";
        } else if (q.code > 1) {
            return "FOPT";
        }
        if (q.amount == 0 || q.amount > 400_000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (s.tx[q.slot].used()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account recipient = transfer ? s.accounts[q.code] : a;
        if (transfer && recipient.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && recipient.lock == 2) return "FFRZ";

        int withdrawals = fundingHistory(q.ac);
        if (withdrawals < 0) return "FLED";
        String error = fundingLimits(a, load);
        if (error != null) return error;
        if (transfer && fundingHistory(q.code) < 0) return "FLED";
        if (load || transfer) {
            error = inflowLimits(recipient, transfer);
            if (error != null) return error;
        }
        if (transfer) {
            error = quoteTransfer(a, recipient);
            if (error != null) return error;
        } else {
            r.fees = load ? loadFee(a) : withdrawalFee(a, withdrawals);
        }

        if (load && r.fees >= q.amount) return "FNET";
        if (!load && a.free < q.amount + r.fees) return "FBAL";
        r.net = (load ? q.amount : -q.amount) - r.fees;
        if (a.free + r.net > MAX_BALANCE) return "FRNG";
        if (transfer && recipient.free + q.amount > MAX_BALANCE) return "FRNG";

        long originalFunds = a.free + recipient.free;
        insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        if (load) {
            a.load += q.amount;
            r.audit = a.load;
        } else {
            a.out += q.amount;
            if (transfer) {
                recipient.in += q.amount;
                recipient.free += q.amount;
                if (a.free + recipient.free + r.fees != originalFunds) return "FCHK";
            }
            r.audit = a.out;
        }
        r.base = q.amount;
        r.count = 1;
        return r.commit(load ? "FLOD" : transfer ? "FXFR" : "FWDR");
    }

    // The ledger check also determines whether the first withdrawal is still available.
    private int fundingHistory(int ac) {
        long load = 0, out = 0, in = 0;
        int ops = 0, withdrawals = 0;
        for (Tx t : s.tx) {
            if (t.day != s.day || !t.funding()) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq == 0 || t.seq > s.step) return -1;
            if (t.ac == ac) {
                ops++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            } else {
                in += t.amount;
            }
        }
        Account a = s.accounts[ac];
        if (load != a.load || out != a.out || in != a.in || ops != a.ops) return -1;
        return withdrawals;
    }

    private String fundingLimits(Account a, boolean load) {
        int maxOps = pick(a.tier, 5, 8, 12, 18);
        int loadPercent = pick(a.tier, 100, 125, 150, 200);
        int outPercent = pick(a.tier, 75, 100, 125, 150);
        switch (s.policy) {
            case 2 -> loadPercent += 20;
            case 3 -> {
                maxOps += 2;
                outPercent += 25;
            }
            case 4 -> {
                maxOps--;
                loadPercent -= 15;
                outPercent -= 15;
            }
        }
        if (a.ops >= maxOps) return "FOPS";
        if (load) {
            if (a.load + q.amount > capacity(loadPercent)) return "FLIM";
        } else if (a.out + q.amount > capacity(outPercent)) {
            return "FOUT";
        }
        return null;
    }

    private String inflowLimits(Account target, boolean transfer) {
        int receipt = pick(target.tier, 75, 100, 125, 175);
        int combined = pick(target.tier, 125, 160, 200, 250);
        receipt += pick(s.policy, 0, 0, 25, -15);
        combined += pick(s.policy, 0, 20, 25, -15);
        if (transfer && target.in + q.amount > capacity(receipt)) return "FRCV";
        if (target.in + target.load + q.amount > capacity(combined)) return "FINC";
        return null;
    }

    // Raw fees are in ten-thousandths of a cent. Express cash service
    // rounds up to a nickel. Other funding fees round to nearest, ties to even.
    private long fundingFee(long raw, int minimum, int maximum) {
        long fee;
        if (!q.op.equals("TR") && q.code == 1) {
            fee = ((raw + 49_999) / 50_000) * 5;
        } else {
            fee = raw / 10_000;
            long fraction = raw % 10_000;
            if (fraction > 5000 || (fraction == 5000 && fee % 2 == 1)) fee++;
        }
        return Math.min(maximum, Math.max(minimum, fee));
    }

    private long loadFee(Account a) {
        int rate = pick(s.policy, 40, 25, 55, 65) - 5 * (a.tier - 1);
        int cycle = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((cycle == 1 || cycle == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billed = q.amount - waived;
        long lower = Math.min(billed, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billed - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200_000 + q.amount * 10, 25, 1700);
        return fundingFee(raw, billed > 0 ? 2 : 0, 950);
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = pick(a.tier, 85, 70, 55, 40);
        int band = pick(a.tier, 10_000, 20_000, 35_000, 50_000);
        int service = pick(s.policy, 30, 50, 15, 70);
        if ((s.day - 1) % 7 >= 5) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10_000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return q.code == 1 ? fundingFee(raw, 75, 2500) : fundingFee(raw, 10, 1800);
    }

    private String quoteTransfer(Account sender, Account recipient) {
        long sent = 0, received = 0;
        Tx latest = s.tx[0];
        for (Tx t : s.tx) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int pairPercent = pick(Math.min(sender.tier, recipient.tier), 60, 80, 100, 125);
        pairPercent += pick(s.policy, 0, 0, 15, -10);
        if (sent + q.amount > capacity(pairPercent)) return "FPRL";

        // The return limit uses all matching volume, while the discounted
        // price can only be earned against the most recent opposite leg.
        long discounted = 0;
        if (received > sent) {
            long matched = Math.min(received - sent, q.amount);
            if (sent + matched > capacity(pick(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest.ac == q.code && latest.code == q.ac) {
                discounted = Math.min(matched, latest.amount);
            }
        }
        int rate = pick(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + recipient.tier);
        if ((s.day - 1) % 7 >= 5) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30_000) * 10
                + discounted * 5 + (sent > 0 ? 80_000 : 0);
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
                return expireHolds();
            }
        }

        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        if (a.tier == 0) return "AACC";
        if (m.category == 0) return "AMER";
        if (hold && a.lock != 0) return "ALCK";
        if ((hold || capture) && s.tx[q.slot].used()) return "ADUP";
        if (hold) return authorize(a, m);

        Tx source = s.tx[q.ref];
        if (!source.kind.equals("AU")) return "AREF";
        if (!source.belongsTo(q)) return "AOWN";
        if (!source.activeHold()) return "ADON";
        if (source.state.equals("OP")) {
            if (source.left != source.amount || source.reserve != source.fee) return "ABAL";
        } else if (source.left >= source.amount) {
            return "ABAL";
        }
        if (q.day >= source.expiry) return "ALAT";
        if (capture) {
            if (q.amount > source.left) return "AOVR";
            if (q.code == 1 && q.amount < source.left) return "AFUL";
            return captureSale(a, m, source);
        }
        String error = release(source);
        if (error != null) return error;
        r.audit = a.held;
        return r.commit("AVOI");
    }

    private long purchaseLimit(Account a) {
        return capacity(pick(a.tier, 100, 150, 200, 300));
    }

    private String authorize(Account a, Merchant m) {
        int active = 0;
        long principal = 0, reservedFees = 0;
        for (Tx t : s.tx) {
            if (t.ac == q.ac && t.activeHold()) {
                active++;
                principal += t.left;
                reservedFees += t.reserve;
            }
        }
        if (principal + reservedFees != a.held) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (active >= pick(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (principal + q.amount > purchaseLimit(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";
        int expiry = firstExpiredDay(m.category);
        long fee = holdFee(m.category);
        long cost = q.amount + fee;
        if (a.free < cost) return "AFND";
        Tx t = insert("OP", fee);
        t.left = q.amount;
        t.reserve = fee;
        t.expiry = expiry;
        a.free -= cost;
        a.held += cost;
        r.count = 1;
        r.base = q.amount;
        r.fees = fee;
        r.net = -cost;
        r.audit = a.held;
        return r.commit("AHLD");
    }

    private int firstExpiredDay(int category) {
        if (q.code == 1) return q.day + 1;
        int days = pick(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> days = Math.min(days, 3);
            case 3 -> days = Math.max(days, 4);
            case 4 -> days++;
        }
        if (q.code == 2) days += pick(s.policy, 3, 2, 5, 7);
        return q.day + days;
    }

    private long holdFee(int category) {
        int rate = switch (s.policy) {
            case 1 -> pick(category, 65, 85, 120, 140);
            case 2 -> pick(category, 75, 120, 150, 175);
            case 3 -> pick(category, 40, 60, 95, 130);
            default -> pick(category, 90, 100, 135, 125);
        };
        long fee = Math.max((q.amount * rate + 5000) / 10_000, pick(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += pick(s.policy, 25, 15, 40, 30);
        return Math.min(fee, pick(s.policy, 1800, 2400, 1200, 3000));
    }

    private String captureSale(Account a, Merchant m, Tx source) {
        int queued = 0;
        long due = 0, spend = 0, used = 0, charged = 0;
        for (Tx t : s.tx) {
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) due += t.amount;
            }
            if (t.ac == q.ac && t.day == q.day && !t.state.equals("RJ")) spend += t.amount;
            // A rejected capture still used its share of the original hold.
            if (t.ref == q.ref) {
                if (!t.belongsTo(q)) return "ABAL";
                used += t.amount;
                charged += t.fee;
            }
        }
        if (queued != s.pending || due != m.pending || spend != a.spend) return "ABAL";
        if (a.spend + q.amount > purchaseLimit(a)) return "ADAY";
        if (used + source.left != source.amount || charged + source.reserve != source.fee) {
            return "ABAL";
        }
        long through = used + q.amount;
        long fee = through == source.amount ? source.reserve
                : source.fee * through / source.amount - charged;
        String error = draw(source, q.amount, fee);
        if (error != null) return error;
        insert("QU", fee);
        m.pending += q.amount;
        s.pending++;
        a.spend += q.amount;
        r.count = 1;
        r.base = q.amount;
        r.fees = fee;
        r.audit = a.held;
        return r.commit("ACAP");
    }

    private String draw(Tx source, long amount, long fee) {
        Account a = s.accounts[source.ac];
        if (source.left == 0 || source.left > source.amount || source.reserve > source.fee
                || a.held < source.left + source.reserve) return "ABAL";
        if (amount < 1 || amount > source.left) return "AOVR";
        if (fee < 0 || fee > source.reserve) return "ABAL";
        if (amount == source.left && fee != source.reserve) return "ABAL";
        a.held -= amount + fee;
        source.left -= amount;
        source.reserve -= fee;
        if (source.left > 0) source.state = "PT";
        else close(source, q.op.equals("CA") ? "CL" : q.op);
        return null;
    }

    private String release(Tx source) {
        long amount = source.left;
        long fee = source.reserve;
        String error = draw(source, amount, fee);
        if (error != null) return error;
        s.accounts[source.ac].free += amount + fee;
        r.count++;
        r.base += amount;
        r.fees += fee;
        r.net += amount + fee;
        return null;
    }

    private String expireHolds() {
        for (Tx t : s.tx) {
            if (t.activeHold() && q.day >= t.expiry) {
                String error = release(t);
                if (error != null) return error;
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
                    if (q.slot == 0) return "BSTP";
                } else if (q.slot != 0) return "BARG";
            }
            case "RJ" -> {
                if (q.slot != 0) return "BARG";
                if (q.code > 3) return "BOPT";
                if (s.accounts[q.ac].tier == 0) return "BACC";
                if (s.merchants[q.mc].category == 0) return "BMER";
                String error = rejectReason(s.tx[q.ref]);
                if (error != null) return error;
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

        // Build and validate the complete queue before applying any prefix.
        ArrayList<Integer> queue = new ArrayList<>();
        String error = checkQueue(queue);
        if (error != null) return error;
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (t.kind.equals("AU") && allocation(i) == null) return "BSRC";
            if (t.kind.equals("CA") && t.state.equals("PO") && claims(i) == null) return "BADJ";
        }
        for (int i = 1; i <= MERCHANTS; i++) {
            if (!merchantBalanced(i)) return "BLED";
        }
        return switch (q.op) {
            case "BP" -> post(queue);
            case "RJ" -> rejectSale(s.tx[q.ref]);
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private String rejectReason(Tx sale) {
        if (!sale.kind.equals("CA")) return "BREF";
        if (!sale.belongsTo(q)) return "BOWN";
        if (!sale.state.equals("QU")) return "BDON";
        if (q.code == 1 && sale.day != s.day) return "BAGE";
        if (q.code == 2 && sale.day >= s.day) return "BAGE";
        if (q.code == 3) {
            for (Tx t : s.tx) {
                if (t.kind.equals("CA") && t.ref == sale.ref && t.seq < sale.seq
                        && t.day == sale.day && t.amount == sale.amount
                        && (t.state.equals("QU") || t.state.equals("PO"))) return null;
            }
            return "BTWN";
        }
        return null;
    }

    private String checkQueue(ArrayList<Integer> queue) {
        int posted = 0, settled = 0;
        boolean[] seen = new boolean[SLOTS + 1];
        for (int i = 1; i <= SLOTS; i++) {
            Tx t = s.tx[i];
            if (!t.kind.equals("CA")) continue;
            Tx parent = s.tx[t.ref];
            if (!parent.kind.equals("AU") || t.ac != parent.ac || t.mc != parent.mc
                    || t.seq <= parent.seq || t.seq > s.step || t.day < parent.day
                    || t.day >= parent.expiry || t.day > s.day) return "BSRC";
            switch (t.state) {
                case "QU" -> {
                    if (t.ordinal != 0 || t.endStep != 0) return "BORD";
                    queue.add(i);
                }
                case "PO", "RJ" -> {
                    if (t.ordinal == 0 || t.ordinal > s.ordinal || seen[t.ordinal]
                            || t.endStep <= t.seq || t.endStep > s.step
                            || t.endDay < t.day || t.endDay > s.day) return "BORD";
                    seen[t.ordinal] = true;
                    settled++;
                    if (t.state.equals("PO")) posted++;
                }
                default -> { return "BQUE"; }
            }
        }
        if (queue.size() != s.pending || posted != s.posted || settled != s.ordinal) return "BQUE";
        if (s.stop != 0 && (queue.isEmpty() || queue.get(0) != s.stop)) return "BCHK";
        if (q.op.equals("BP") && q.mode == 'F' && !queue.contains(q.slot)) return "BSTP";
        return null;
    }

    private String post(ArrayList<Integer> queue) {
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
            return r.commit("BRES");
        }
        return r.commit("BPOS");
    }

    private void retire(Tx sale, boolean posted) {
        Merchant m = s.merchants[sale.mc];
        m.pending -= sale.amount;
        s.pending--;
        sale.ordinal = ++s.ordinal;
        close(sale, posted ? "PO" : "RJ");
        r.count++;
        r.base += sale.amount;
        r.fees += sale.fee;
        if (posted) {
            s.posted++;
            m.items++;
            m.gross += sale.amount;
            m.book += sale.amount;
            m.pay += sale.amount;
            m.sales += sale.amount;
            r.net += sale.amount;
            if (sale.day < s.day) r.audit += sale.amount;
        } else {
            r.audit = m.pending;
        }
    }

    private String rejectSale(Tx sale) {
        Account a = s.accounts[sale.ac];
        if (!walletBalanced(sale.ac)) return "BWAL";
        long credit = sale.amount + sale.fee;
        if (a.free + credit > MAX_BALANCE || (sale.day == s.day && a.spend < sale.amount)) {
            return "BWAL";
        }
        retire(sale, false);
        a.free += credit;
        if (sale.day == s.day) a.spend -= sale.amount;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        if (q.code == 1) {
            dailySales(q.mc);
            return r.unchanged("BREC");
        }
        String selected = switch (q.code) {
            case 0 -> "PO";
            case 2 -> "QU";
            case 3 -> "RJ";
            default -> "OP";
        };
        String kind = q.code == 4 ? "DS" : "CA";
        for (Tx t : s.tx) {
            if (t.mc != q.mc || !t.kind.equals(kind) || !t.state.equals(selected)) continue;
            r.count++;
            r.base += t.amount;
            if (q.code != 4) r.fees += t.fee;
            if ((q.code == 2 || q.code == 4) && t.day < s.day) r.audit += t.amount;
            if (q.code == 3 && t.day == t.endDay) r.audit += t.amount;
        }
        if (q.code == 0) {
            Merchant m = s.merchants[q.mc];
            r.net = m.book;
            r.audit = m.pay;
        } else {
            r.net = q.code == 4 ? -r.base : r.base + r.fees;
        }
        return r.unchanged("BREC");
    }

    // A zero merchant selects the entire outgoing day. Fees follow
    // the posting date even when the original capture was earlier.
    private void dailySales(int mc) {
        long returned = 0;
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc != 0 && i != mc) continue;
            Merchant m = s.merchants[i];
            r.count += m.items;
            r.base += m.sales;
            returned += m.returns;
        }
        r.net = r.base - returned;
        for (Tx t : s.tx) {
            if ((mc == 0 || t.mc == mc) && t.kind.equals("CA")
                    && t.state.equals("PO") && t.endDay == s.day) {
                r.fees += t.fee;
                if (q.op.equals("RC") && t.day < s.day) r.audit += t.amount;
            }
        }
    }

    private String closeDay() {
        for (int i = 1; i <= ACCOUNTS; i++) {
            if (!walletBalanced(i)) return "BWAL";
        }
        dailySales(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.resetDay();
        }
        for (Account a : s.accounts) a.resetDay();
        s.day = q.day;
        return r.commit("BDAY");
    }

    private boolean walletBalanced(int ac) {
        long held = 0, spent = 0;
        for (Tx t : s.tx) {
            if (t.ac != ac) continue;
            if (t.activeHold()) held += t.left + t.reserve;
            if (t.kind.equals("CA") && t.day == s.day && !t.state.equals("RJ")) spent += t.amount;
        }
        Account a = s.accounts[ac];
        return a.held == held && a.spend == spent && fundingHistory(ac) >= 0;
    }

    private boolean merchantBalanced(int mc) {
        long pending = 0, gross = 0, back = 0, open = 0, sales = 0, returns = 0;
        int items = 0;
        for (Tx t : s.tx) {
            if (t.mc != mc) continue;
            switch (t.kind) {
                case "CA" -> {
                    if (t.state.equals("QU")) pending += t.amount;
                    if (t.state.equals("PO")) {
                        gross += t.amount;
                        back += t.back;
                        open += t.open;
                        if (t.endDay == s.day) {
                            items++;
                            sales += t.amount;
                        }
                    }
                }
                case "RF" -> {
                    if (t.day == s.day) returns += t.amount;
                }
                case "DS" -> {
                    if (t.state.equals("AC") && t.endDay == s.day) returns += t.amount;
                }
            }
        }
        Merchant m = s.merchants[mc];
        return m.pending == pending && m.gross == gross && m.back == back
                && m.book == gross - back && m.pay == m.book - open
                && m.items == items && m.sales == sales && m.returns == returns;
    }

    private record Amounts(long base, long fees) {}

    // For a released hold, the live remaining fields have already been
    // cleared. Reconstruct the released amounts from the original draws.
    private Amounts allocation(int slot) {
        Tx hold = s.tx[slot];
        if (!hold.kind.equals("AU") || hold.ref != 0 || hold.seq == 0) return null;
        long left = hold.amount, reserve = hold.fee;
        int lastDraw = 0;
        for (Tx t : s.tx) {
            if (!t.kind.equals("CA") || t.ref != slot) continue;
            if (t.ac != hold.ac || t.mc != hold.mc || t.seq <= hold.seq || t.seq > s.step
                    || t.day < hold.day || t.day >= hold.expiry || t.amount == 0
                    || t.amount > left || t.fee > reserve) return null;
            left -= t.amount;
            reserve -= t.fee;
            lastDraw = Math.max(lastDraw, t.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> {
                if (left != hold.left || left <= 0 || reserve != hold.reserve
                        || hold.endStep != 0 || (lastDraw == 0) != hold.state.equals("OP")) return null;
            }
            case "CL" -> {
                if (left != 0 || reserve != 0 || lastDraw != hold.endStep) return null;
            }
            case "VO", "EX" -> {
                if (left <= 0 || lastDraw >= hold.endStep
                        || hold.endStep <= hold.seq || hold.endStep > s.step) return null;
            }
            default -> { return null; }
        }
        return new Amounts(left, reserve);
    }

    private record Claims(long available, int count, boolean conflict) {}

    private Claims claims(int slot) {
        Tx sale = s.tx[slot];
        long realized = 0, disputed = 0;
        int count = 0;
        boolean conflict = false;
        for (Tx t : s.tx) {
            if (!t.used() || t.ref != slot) continue;
            if (t.ac != sale.ac || t.mc != sale.mc || t.day < sale.endDay || t.day > s.day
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
                    if (t.endStep <= t.seq || t.endStep > s.step
                            || t.endDay < t.day || t.endDay > s.day) return null;
                    if (t.state.equals("AC")) realized += t.amount;
                    else if (t.state.equals("MC")) {
                        if (t.code == q.code) conflict = true;
                    } else return null;
                }
            } else return null;
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amount) {
            return null;
        }
        return new Claims(sale.amount - realized - disputed, count, conflict);
    }

    private String aftercare() {
        if (q.ac == 0) return "DARG";
        boolean resolve = q.op.equals("RV");
        boolean statement = q.op.equals("ST");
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
        if (statement) {
            if (!walletBalanced(q.ac)) return "DLED";
            return statement();
        }
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot != 0 && s.tx[q.slot].used()) return "DUSE";

        int saleSlot = q.ref;
        Tx reference = s.tx[q.ref];
        if (resolve) {
            if (!reference.kind.equals("DS")) return "DREF";
            if (!reference.belongsTo(q)) return "DOWN";
            if (!reference.state.equals("OP")) return "DONE";
            saleSlot = reference.ref;
        }
        Tx sale = s.tx[saleSlot];
        if (!sale.kind.equals("CA")) return "DREF";
        if (!sale.belongsTo(q)) return "DOWN";
        if (!sale.state.equals("PO")) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || sale.endStep <= sale.seq
                || sale.endStep > s.step || sale.endDay < sale.day || sale.endDay > s.day) return "DLED";
        if (s.tx[sale.ref].ac != q.ac || allocation(sale.ref) == null) return "DLED";
        if (s.tx[sale.ref].mc != q.mc) return "DOWN";
        if (!walletBalanced(q.ac) || !merchantBalanced(q.mc)) return "DLED";
        Claims prior = claims(saleSlot);
        if (prior == null) return "DLED";

        // A verified balance survives later timing, conflict and amount rejections.
        r.audit = prior.available();
        if (resolve) return resolveClaim(sale, reference, m);
        return adjustSale(sale, m, prior);
    }

    private String adjustSale(Tx sale, Merchant m, Claims prior) {
        boolean dispute = q.op.equals("DS");
        int window = pick(sale.policy, 14, 21, 30, 45);
        if (m.category == 3) window += 7;
        if (m.category == 4) window -= 7;
        if (dispute) window += 14;
        if (q.code == 1) window = dispute ? 7 : 1;
        if (q.code == 2) window += 14;
        if (s.day - sale.endDay > window) return "DTIM";

        if (dispute) {
            if (prior.conflict()) return "DCON";
            if (prior.count() > 0 && (s.policy == 1 || m.category == 4 || q.code == 1)) return "DCON";
        } else if (q.code == 1 && prior.count() > 0) {
            return "DCON";
        }
        if (q.amount > prior.available() || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : prior.available())) return "DFUL";

        insert(dispute ? "OP" : "OK", 0);
        r.count = 1;
        r.base = q.amount;
        m.pay -= q.amount;
        r.audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return r.commit("DOPN");
        }
        if (!credit(sale, m)) {
            r.audit = prior.available();
            return "DLED";
        }
        return r.commit("DRFD");
    }

    private String resolveClaim(Tx sale, Tx claim, Merchant m) {
        if (q.code == 2) {
            int window = pick(claim.policy, 5, 7, 14, 14);
            if (m.category == 3) window += 3;
            if (s.day - claim.day > window) return "DLAT";
        }
        if (claim.amount > sale.open || m.pay + claim.amount > m.book) return "DLED";
        r.count = 1;
        r.base = claim.amount;
        sale.open -= claim.amount;
        if (q.code == 1) {
            close(claim, "AC");
            if (!credit(sale, m)) return "DLED";
            return r.commit("DCRD");
        }
        close(claim, "MC");
        m.pay += claim.amount;
        r.audit += claim.amount;
        return r.commit("DREL");
    }

    private boolean credit(Tx sale, Merchant m) {
        // The principal has already been taken out of payable, either at
        // refund insertion or when the dispute was first opened.
        Account a = s.accounts[sale.ac];
        if (m.pay + r.base > m.book || sale.open + sale.back + r.base > sale.amount
                || a.free + r.base > MAX_BALANCE || m.back + r.base > MAX_BALANCE
                || m.returns + r.base > MAX_BALANCE) return false;
        m.book -= r.base;
        sale.back += r.base;
        m.back += r.base;
        m.returns += r.base;
        a.free += r.base;
        r.net = r.base;
        return true;
    }

    private record Event(int step, int day, int slot, boolean terminal) {}

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int slot = 1; slot <= SLOTS; slot++) {
            Tx t = s.tx[slot];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            if (t.seq < 1 || t.seq > s.step || t.day < 1 || t.day > s.day) return "DLED";
            events.add(new Event(t.seq, t.day, slot, false));
            if (t.endStep != 0) {
                if (t.endStep <= t.seq || t.endStep > s.step
                        || t.endDay < t.day || t.endDay > s.day) return "DLED";
                events.add(new Event(t.endStep, t.endDay, slot, true));
            }
        }
        // Creation precedes closure at a shared step. Sorting is stable
        // so a sweep or posting batch retains ascending slot order.
        events.sort(Comparator.comparingInt(Event::step).thenComparingInt(e -> e.terminal() ? 1 : 0));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifetime = 0, low = 0, peak = 0, drop = 0;
        for (Event event : events) {
            if (event.day() < lastDay) return "DLED";
            lastDay = event.day();
            Amounts movement = movement(event);
            if (movement == null) return "DLED";
            lifetime += movement.base() - movement.fees();
            low = Math.min(low, lifetime);
            if (event.day() >= firstDay) {
                r.count++;
                r.base += movement.base();
                r.fees += movement.fees();
                r.net = r.base - r.fees;
                peak = Math.max(peak, r.net);
                drop = Math.max(drop, peak - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifetime;
        if (opening < 10_000 || opening > 300_000 || opening + low < 0) return "DLED";
        r.audit = drop;
        return r.unchanged("DSTT");
    }

    private Amounts movement(Event event) {
        Tx t = s.tx[event.slot()];
        if (!event.terminal()) {
            return switch (t.kind) {
                case "LD" -> new Amounts(t.amount, t.fee);
                case "WD", "AU" -> new Amounts(-t.amount, t.fee);
                case "TR" -> t.ac == q.ac ? new Amounts(-t.amount, t.fee) : new Amounts(t.amount, 0);
                case "RF" -> new Amounts(t.amount, 0);
                case "CA", "DS" -> new Amounts(0, 0);
                default -> null;
            };
        }
        return switch (t.state) {
            case "VO", "EX" -> {
                Amounts released = allocation(event.slot());
                yield released == null ? null : new Amounts(released.base(), -released.fees());
            }
            case "RJ" -> new Amounts(t.amount, -t.fee);
            case "AC" -> new Amounts(t.amount, 0);
            case "CL", "PO", "MC" -> new Amounts(0, 0);
            default -> null;
        };
    }
}
