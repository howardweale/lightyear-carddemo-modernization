import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringTokenizer;

public final class Candidate {
    private static final int ACCOUNTS = 8;
    private static final int MERCHANTS = 6;
    private static final int SLOTS = 40;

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

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, incoming, spend;

        void resetDaily() {
            load = out = incoming = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void resetDaily() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Tx {
        String kind = "00";
        String state = "00";
        int seq, day, serial, ac, mc, ref, code, policy;
        long limit, amount, fee;
        int expiry;
        long left, reserved, back, open;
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

        boolean belongsTo(Request request) {
            return ac == request.ac && mc == request.mc;
        }
    }

    // The checkpoint visits each durable number once, in the same groups used by KSUM.
    // Four letters or digits identify a slot. Empty slots have no numeric payload.
    private static final class Snapshot {
        final StringBuilder data = new StringBuilder(4096);
        long total;

        void numbers(long... values) {
            for (long value : values) {
                data.append(value).append(',');
                total += value;
            }
        }

        long summary() {
            return total % 1_000_000_000L;
        }
    }

    private static final class Reader {
        final StringTokenizer fields;

        Reader(String text) {
            fields = new StringTokenizer(text, ",");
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
        // Index zero supplies the zero-filled row used for an omitted key.
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] slots = new Tx[SLOTS + 1];

        State() {
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) slots[i] = new Tx();
        }

        Snapshot save() {
            Snapshot out = new Snapshot();
            out.numbers(policy, limit, day, step, pending, posted, stop, ordinal,
                    fMark, aMark, bMark, dMark);
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = accounts[i];
                out.numbers(a.tier, a.lock, a.free, a.held, a.load, a.out, a.incoming, a.spend, a.ops);
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = merchants[i];
                out.numbers(m.category, m.book, m.pay, m.pending, m.gross, m.back,
                        m.sales, m.returns, m.items);
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = slots[i];
                out.data.append(t.kind).append(t.state).append(',');
                if (t.empty()) continue;
                out.total++;
                if (t.state.equals("OP") || t.state.equals("PT")) out.total++;
                out.numbers(t.seq, t.day, t.serial, t.ac, t.mc, t.ref, t.code, t.policy,
                        t.limit, t.amount, t.fee, t.expiry, t.left, t.reserved, t.back, t.open,
                        t.endDay, t.endSerial, t.endCode, t.endStep, t.ordinal);
            }
            return out;
        }

        static State restore(String text) {
            State s = new State();
            Reader in = new Reader(text);
            s.policy = in.number();
            s.limit = in.money();
            s.day = in.number();
            s.step = in.number();
            s.pending = in.number();
            s.posted = in.number();
            s.stop = in.number();
            s.ordinal = in.number();
            s.fMark = in.money();
            s.aMark = in.money();
            s.bMark = in.money();
            s.dMark = in.money();
            for (int i = 1; i <= ACCOUNTS; i++) {
                Account a = s.accounts[i];
                a.tier = in.number();
                a.lock = in.number();
                a.free = in.money();
                a.held = in.money();
                a.load = in.money();
                a.out = in.money();
                a.incoming = in.money();
                a.spend = in.money();
                a.ops = in.number();
            }
            for (int i = 1; i <= MERCHANTS; i++) {
                Merchant m = s.merchants[i];
                m.category = in.number();
                m.book = in.money();
                m.pay = in.money();
                m.pending = in.money();
                m.gross = in.money();
                m.back = in.money();
                m.sales = in.money();
                m.returns = in.money();
                m.items = in.number();
            }
            for (int i = 1; i <= SLOTS; i++) {
                Tx t = s.slots[i];
                String types = in.fields.nextToken();
                t.kind = types.substring(0, 2);
                t.state = types.substring(2);
                if (t.empty()) continue;
                t.seq = in.number();
                t.day = in.number();
                t.serial = in.number();
                t.ac = in.number();
                t.mc = in.number();
                t.ref = in.number();
                t.code = in.number();
                t.policy = in.number();
                t.limit = in.money();
                t.amount = in.money();
                t.fee = in.money();
                t.expiry = in.number();
                t.left = in.money();
                t.reserved = in.money();
                t.back = in.money();
                t.open = in.money();
                t.endDay = in.number();
                t.endSerial = in.number();
                t.endCode = in.number();
                t.endStep = in.number();
                t.ordinal = in.number();
            }
            return s;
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

    private State s = new State();
    private Snapshot durable = s.save();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        Writer output = new OutputStreamWriter(System.out, StandardCharsets.US_ASCII);
        Candidate app = new Candidate();
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            app.s = State.restore(line.substring(1));
            app.durable = app.s.save();
            line = input.readLine();
        }
        while (line != null && !line.isEmpty() && !line.equals(".")) {
            if (line.equals("!")) {
                output.write(app.durable.data.toString());
                output.write('\n');
                output.flush();
                break;
            }
            output.write(app.handle(Request.parse(line)));
            output.write('\n');
            output.flush();
            line = input.readLine();
        }
    }

    private String handle(Request request) {
        q = request;
        r = new Result();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            r.flag = 'U';
            status = "KUND";
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            durable = s.save();
        } else {
            // The attempted result is separate from the durable image. Even an
            // error can return an audit once the source balance has been verified.
            s = State.restore(durable.data.toString());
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
        return step * 1_000_000L + day * 1_000L + serial;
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
        switch (q.op) {
            case "QA" -> {
                if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
                Account a = s.accounts[q.ac];
                if (a.tier == 0) return "KMIS";
                r.count = a.ops;
                r.base = a.load + a.incoming;
                for (Tx t : s.slots) {
                    if (t.ac == q.ac && t.day == s.day && isFunding(t)) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
                r.audit = s.fMark;
            }
            case "QM" -> {
                if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
                Merchant m = s.merchants[q.mc];
                if (m.category == 0) return "KMIS";
                r.count = m.items;
                r.base = m.sales;
                for (Tx t : s.slots) {
                    if (t.mc == q.mc && t.endDay == s.day && t.is("CA", "PO")) r.fees += t.fee;
                }
                r.net = r.base - m.returns;
                r.audit = s.bMark;
            }
            case "QT" -> {
                if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
                Tx t = s.slots[q.slot];
                if (t.empty()) return "KMIS";
                r.include(t);
                r.audit = stamp(t.seq, t.day, t.serial);
            }
        }
        return r.unchanged("KGET");
    }

    private static final class Line {
        final StringBuilder text = new StringBuilder(249);

        Line(String status) {
            text.append(status);
        }

        Line code(String value) {
            text.append('|').append(value);
            return this;
        }

        Line number(long value, int width) {
            text.append('|');
            return pad(value, width);
        }

        Line signed(long value) {
            text.append('|').append(value < 0 ? '-' : '+');
            return pad(Math.abs(value), 11);
        }

        private Line pad(long value, int width) {
            String digits = Long.toString(value);
            for (int i = digits.length(); i < width; i++) text.append('0');
            text.append(digits);
            return this;
        }
    }

    private String response(String status) {
        int slot = q.slot == 0 ? q.ref : q.slot;
        Tx t = s.slots[slot];
        int ac = q.ac == 0 ? t.ac : q.ac;
        int mc = q.mc == 0 ? t.mc : q.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        Line line = new Line(status);
        line.code(q.op).number(q.serial, 3).code(String.valueOf(r.flag))
                .number(s.policy, 2).number(s.day, 3).number(s.limit, 6)
                .number(ac, 2).number(a.tier, 2).number(a.lock, 2)
                .number(a.free, 10).number(a.held, 10).number(a.spend, 10)
                .number(mc, 2).number(m.category, 2).number(m.book, 10)
                .number(m.pay, 10).number(m.pending, 10)
                .number(slot, 2).code(t.kind).code(t.state).number(t.ref, 2)
                .number(t.amount, 6).number(t.fee, 6).number(t.left, 6)
                .number(t.reserved, 6).number(t.back, 6).number(t.open, 6)
                .number(t.expiry, 3).number(t.endDay, 3).number(t.ordinal, 2)
                .number(s.stop, 2).number(s.pending, 2).number(s.posted, 2)
                .number(r.count, 3).signed(r.base).signed(r.fees).signed(r.net)
                .number(r.audit, 9).number(s.step, 3).number(durable.summary(), 9);
        return line.text.toString();
    }

    // All schedules below are indexed by one-based, validated policy or tier.
    private static int choice(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> throw new IllegalArgumentException();
        };
    }

    private long capacity(int percentage) {
        return s.limit * percentage / 100;
    }

    private static boolean isFunding(Tx t) {
        return t.kind.equals("LD") || t.kind.equals("WD") || t.kind.equals("TR");
    }

    private int withdrawalsToday(int ac) {
        long load = 0, out = 0, incoming = 0;
        int ops = 0, withdrawals = 0;
        for (Tx t : s.slots) {
            if (t.day != s.day || !isFunding(t)) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq < 1 || t.seq > s.step) return -1;
            if (t.ac != ac) {
                incoming += t.amount;
            } else {
                ops++;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) withdrawals++;
            }
        }
        Account a = s.accounts[ac];
        if (a.load != load || a.out != out || a.incoming != incoming || a.ops != ops) return -1;
        return withdrawals;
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
        boolean loading = q.op.equals("LD");
        if (transfer) {
            if (q.code < 1 || q.code > ACCOUNTS) return "FREC";
            if (q.code == q.ac) return "FSLF";
        } else if (q.code > 1) {
            return "FOPT";
        }
        if (q.amount == 0 || q.amount > 400000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (!s.slots[q.slot].empty()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account recipient = transfer ? s.accounts[q.code] : a;
        if (transfer && recipient.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !loading)) return "FBLK";
        if (transfer && recipient.lock == 2) return "FFRZ";

        int withdrawals = withdrawalsToday(q.ac);
        if (withdrawals < 0) return "FLED";
        int operations = choice(a.tier, 5, 8, 12, 18) + choice(s.policy, 0, 0, 2, -1);
        if (a.ops >= operations) return "FOPS";
        if (loading) {
            int loadPct = choice(a.tier, 100, 125, 150, 200) + choice(s.policy, 0, 20, 0, -15);
            if (a.load + q.amount > capacity(loadPct)) return "FLIM";
        } else {
            int outPct = choice(a.tier, 75, 100, 125, 150) + choice(s.policy, 0, 0, 25, -15);
            if (a.out + q.amount > capacity(outPct)) return "FOUT";
        }
        if (transfer) {
            if (withdrawalsToday(q.code) < 0) return "FLED";
            int receiptPct = choice(recipient.tier, 75, 100, 125, 175) + choice(s.policy, 0, 0, 25, -15);
            if (recipient.incoming + q.amount > capacity(receiptPct)) return "FRCV";
        }
        if (loading || transfer) {
            int combinedPct = choice(recipient.tier, 125, 160, 200, 250)
                    + choice(s.policy, 0, 20, 25, -15);
            if (recipient.incoming + recipient.load + q.amount > capacity(combinedPct)) return "FINC";
        }

        if (transfer) {
            String error = priceTransfer(a, recipient);
            if (error != null) return error;
        } else if (loading) {
            r.fees = loadFee(a);
        } else {
            r.fees = withdrawalFee(a, withdrawals);
        }
        if (r.fees < 0 || r.fees > 999999) return "FFEE";
        if (loading && r.fees >= q.amount) return "FNET";
        if (!loading && a.free < q.amount + r.fees) return "FBAL";
        r.net = (loading ? q.amount : -q.amount) - r.fees;
        if (a.free + r.net < 0 || a.free + r.net > 9_999_999_999L) return "FRNG";
        if (transfer && recipient.free + q.amount > 9_999_999_999L) return "FRNG";

        long senderFree = a.free, receiverFree = recipient.free;
        long outgoing = a.out, incoming = recipient.incoming;
        Tx entry = insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        r.base = q.amount;
        r.count = 1;
        if (loading) {
            a.load += q.amount;
            r.audit = a.load;
            return r.commit("FLOD");
        }
        a.out += q.amount;
        if (transfer) {
            recipient.free += q.amount;
            recipient.incoming += q.amount;
            // Applying the inverse transfer must recover both sides of the booking.
            if (a.free + entry.amount + entry.fee != senderFree
                    || recipient.free - entry.amount != receiverFree
                    || a.out - entry.amount != outgoing
                    || recipient.incoming - entry.amount != incoming) return "FCHK";
        }
        r.audit = a.out;
        return r.commit(transfer ? "FXFR" : "FWDR");
    }

    // Funding tariffs are quoted in ten-thousandths of a cent. Standard
    // service uses ties to even. Express service rounds up to a nickel.
    private static long fundingFee(long raw, long minimum, long maximum, boolean express) {
        long fee;
        if (express) {
            fee = ((raw + 49999) / 50000) * 5;
        } else {
            fee = raw / 10000;
            long remainder = raw % 10000;
            if (remainder > 5000 || (remainder == 5000 && fee % 2 == 1)) fee++;
        }
        return Math.min(maximum, Math.max(minimum, fee));
    }

    private long loadFee(Account a) {
        int rate = choice(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycle = (s.day - 1) % 30 + 1;
        long waived = 0;
        if (cycle == 1 || cycle == 15) waived = Math.min(q.amount, Math.max(0, 5000 - a.load));
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200000 + q.amount * 10, 25, 1700, true);
        return fundingFee(raw, billable > 0 ? 2 : 0, 950, false);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = choice(a.tier, 85, 70, 55, 40);
        int band = choice(a.tier, 10000, 20000, 35000, 50000);
        int service = choice(s.policy, 30, 50, 15, 70);
        if (weekend()) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        boolean express = q.code == 1;
        if (express) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return fundingFee(raw, express ? 75 : 10, express ? 2500 : 1800, express);
    }

    private String priceTransfer(Account sender, Account receiver) {
        long sent = 0, received = 0;
        Tx latest = s.slots[0];
        for (Tx t : s.slots) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (t.seq > latest.seq) latest = t;
        }
        int pairPct = choice(Math.min(sender.tier, receiver.tier), 60, 80, 100, 125)
                + choice(s.policy, 0, 0, 15, -10);
        if (sent + q.amount > capacity(pairPct)) return "FPRL";

        long discounted = 0;
        if (received > sent) {
            long offset = Math.min(received - sent, q.amount);
            if (sent + offset > capacity(choice(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest.ac == q.code) discounted = Math.min(offset, latest.amount);
        }
        int rate = choice(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + receiver.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        r.fees = fundingFee(raw, 1, 900, false);
        return null;
    }

    private String purchase() {
        boolean creating = q.op.equals("AU");
        boolean drawing = q.op.equals("CA");
        if (creating || drawing) {
            if (creating && q.ref != 0) return "AARG";
            if (q.code > (creating ? 2 : 1)) return "AOPT";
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
        if (creating && a.lock != 0) return "ALCK";
        if ((creating || drawing) && !s.slots[q.slot].empty()) return "ADUP";
        if (creating) return authorize(a, m);

        Tx hold = s.slots[q.ref];
        if (!hold.kind.equals("AU")) return "AREF";
        if (!hold.belongsTo(q)) return "AOWN";
        if (!hold.liveHold()) return "ADON";
        if (hold.state.equals("OP") && (hold.left != hold.amount || hold.reserved != hold.fee)) {
            return "ABAL";
        }
        if (hold.state.equals("PT") && hold.left >= hold.amount) return "ABAL";
        if (q.day >= hold.expiry) return "ALAT";
        if (drawing) {
            if (q.amount > hold.left) return "AOVR";
            if (q.code == 1 && q.amount < hold.left) return "AFUL";
            return capture(a, m, hold);
        }
        release(hold);
        r.audit = a.held;
        return r.commit("AVOI");
    }

    private long purchaseLimit(Account a) {
        return capacity(choice(a.tier, 100, 150, 200, 300));
    }

    private String authorize(Account a, Merchant m) {
        int count = 0;
        long principal = 0, reserved = 0;
        for (Tx t : s.slots) {
            if (t.ac != q.ac || !t.kind.equals("AU")) continue;
            if (t.liveHold()) {
                if (t.left == 0 || t.left > t.amount || t.reserved > t.fee) return "ABAL";
                count++;
                principal += t.left;
                reserved += t.reserved;
            } else if (t.left != 0 || t.reserved != 0) {
                return "ABAL";
            }
        }
        if (principal + reserved != a.held) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (count >= choice(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (principal + q.amount > purchaseLimit(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";

        long fee = purchaseFee(m.category);
        long reservation = q.amount + fee;
        if (a.free < reservation) return "AFND";
        Tx hold = insert("OP", fee);
        hold.left = q.amount;
        hold.reserved = fee;
        hold.expiry = expiry(m.category);
        a.free -= reservation;
        a.held += reservation;
        r.include(hold);
        r.net = -reservation;
        r.audit = a.held;
        return r.commit("AHLD");
    }

    private int expiry(int category) {
        if (q.code == 1) return q.day + 1;
        int days = choice(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> days = Math.min(days, 3);
            case 3 -> days = Math.max(days, 4);
            case 4 -> days++;
        }
        if (q.code == 2) days += choice(s.policy, 3, 2, 5, 7);
        return q.day + days;
    }

    private long purchaseFee(int category) {
        int rate = switch (s.policy) {
            case 1 -> choice(category, 65, 85, 120, 140);
            case 2 -> choice(category, 75, 120, 150, 175);
            case 3 -> choice(category, 40, 60, 95, 130);
            case 4 -> choice(category, 90, 100, 135, 125);
            default -> throw new IllegalArgumentException();
        };
        long fee = Math.max((q.amount * rate + 5000) / 10000, choice(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += choice(s.policy, 25, 15, 40, 30);
        return Math.min(fee, choice(s.policy, 1800, 2400, 1200, 3000));
    }

    private record Allocation(long principal, long fees) { }

    // Every child consumes its share permanently. This reconstruction also
    // supplies the release event after a void or expiry has zeroed the hold.
    private Allocation unallocated(int slot) {
        Tx hold = s.slots[slot];
        long amount = hold.amount, fee = hold.fee;
        for (Tx t : s.slots) {
            if (t.kind.equals("CA") && t.ref == slot) {
                amount -= t.amount;
                fee -= t.fee;
            }
        }
        return new Allocation(amount, fee);
    }

    private String capture(Account a, Merchant m, Tx hold) {
        int queued = 0;
        long due = 0, spent = 0;
        for (Tx t : s.slots) {
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                queued++;
                if (t.mc == q.mc) due += t.amount;
            } else if (t.state.equals("RJ")) {
                continue;
            } else if (!t.state.equals("PO")) {
                return "ABAL";
            }
            if (t.ac == q.ac && t.day == q.day) spent += t.amount;
        }
        if (queued != s.pending || due != m.pending || spent != a.spend) return "ABAL";
        if (a.spend + q.amount > purchaseLimit(a)) return "ADAY";
        Allocation remaining = unallocated(q.ref);
        if (remaining.principal != hold.left || remaining.fees != hold.reserved) return "ABAL";

        long through = hold.amount - hold.left + q.amount;
        long priorFee = hold.fee - hold.reserved;
        long fee = through == hold.amount ? hold.reserved : hold.fee * through / hold.amount - priorFee;
        if (fee < 0 || fee > hold.reserved || a.held < q.amount + fee) return "ABAL";
        hold.left -= q.amount;
        hold.reserved -= fee;
        a.held -= q.amount + fee;
        if (hold.left == 0) close(hold, "CL");
        else hold.state = "PT";
        Tx child = insert("QU", fee);
        s.pending++;
        m.pending += q.amount;
        a.spend += q.amount;
        r.include(child);
        r.audit = a.held;
        return r.commit("ACAP");
    }

    private void release(Tx hold) {
        Account a = s.accounts[hold.ac];
        long credit = hold.left + hold.reserved;
        a.free += credit;
        a.held -= credit;
        r.count++;
        r.base += hold.left;
        r.fees += hold.reserved;
        r.net += credit;
        hold.left = hold.reserved = 0;
        close(hold, q.op);
    }

    private String expire() {
        for (Tx t : s.slots) {
            if (t.liveHold() && q.day >= t.expiry) release(t);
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
                Tx t = s.slots[q.ref];
                if (!t.kind.equals("CA")) return "BREF";
                if (!t.belongsTo(q)) return "BOWN";
                if (!t.state.equals("QU")) return "BDON";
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

        List<Integer> queue = new ArrayList<>();
        String error = checkQueue(queue);
        if (error != null) return error;
        return switch (q.op) {
            case "BP" -> post(queue);
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            case "DY" -> changeDay();
            default -> "BARG";
        };
    }

    private boolean hasEarlierCapture(Tx current) {
        for (Tx t : s.slots) {
            if (t.kind.equals("CA") && t.ref == current.ref && t.seq < current.seq
                    && t.day == current.day && t.amount == current.amount
                    && (t.state.equals("QU") || t.state.equals("PO"))) return true;
        }
        return false;
    }

    // Validate the entire queue before an injected stop can retain a prefix.
    private String checkQueue(List<Integer> queue) {
        int postings = 0, settled = 0;
        boolean[] ordinals = new boolean[SLOTS + 1];
        for (int slot = 1; slot <= SLOTS; slot++) {
            Tx t = s.slots[slot];
            if (!t.kind.equals("CA")) continue;
            Tx hold = s.slots[t.ref];
            if (!hold.kind.equals("AU") || t.ac != hold.ac || t.mc != hold.mc
                    || t.seq <= hold.seq || t.day < hold.day || t.day >= hold.expiry) return "BSRC";
            if (t.state.equals("QU")) {
                queue.add(slot);
            } else if (t.state.equals("PO") || t.state.equals("RJ")) {
                settled++;
                if (t.state.equals("PO")) postings++;
                if (t.ordinal < 1 || t.ordinal > s.ordinal || ordinals[t.ordinal]
                        || t.endStep <= t.seq || t.endStep > s.step) return "BORD";
                ordinals[t.ordinal] = true;
            } else {
                return "BQUE";
            }
        }
        if (queue.size() != s.pending || postings != s.posted || settled != s.ordinal) return "BQUE";
        if (s.stop != 0 && (queue.isEmpty() || queue.get(0) != s.stop)) return "BCHK";
        if (q.op.equals("BP") && q.mode == 'F' && !queue.contains(q.slot)) return "BSTP";
        for (int slot = 1; slot <= SLOTS; slot++) {
            Tx t = s.slots[slot];
            if (t.kind.equals("AU") && !balancedHold(slot)) return "BSRC";
            if (t.kind.equals("CA") && !balancedAdjustments(slot)) return "BADJ";
        }
        for (int mc = 1; mc <= MERCHANTS; mc++) {
            if (!balancedMerchant(mc)) return "BLED";
        }
        return null;
    }

    private boolean balancedAdjustments(int slot) {
        Tx sale = s.slots[slot];
        long returned = 0, pending = 0;
        for (Tx child : s.slots) {
            if (child.ref != slot) continue;
            if (!sale.state.equals("PO") || child.ac != sale.ac || child.mc != sale.mc
                    || child.seq <= sale.endStep || child.fee != 0) return false;
            if (child.is("RF", "OK") || child.is("DS", "AC")) returned += child.amount;
            else if (child.is("DS", "OP")) pending += child.amount;
            else if (!child.is("DS", "MC")) return false;
        }
        return returned == sale.back && pending == sale.open && returned + pending <= sale.amount;
    }

    // Free plus held changes on funding, capture, and realized compensation.
    // Rebuild those flows independently of the statement event order.
    private boolean balancedWallet(int ac) {
        Account a = s.accounts[ac];
        long held = 0, spent = 0, movement = 0;
        for (Tx t : s.slots) {
            if (t.kind.equals("TR") && t.code == ac) movement += t.amount;
            if (t.ac != ac) continue;
            switch (t.kind) {
                case "LD" -> movement += t.amount - t.fee;
                case "WD", "TR" -> movement -= t.amount + t.fee;
                case "AU" -> held += t.left + t.reserved;
                case "CA" -> {
                    if (!t.state.equals("RJ")) {
                        movement -= t.amount + t.fee;
                        if (t.day == s.day) spent += t.amount;
                    }
                }
                case "RF" -> movement += t.amount;
                case "DS" -> {
                    if (t.state.equals("AC")) movement += t.amount;
                }
            }
        }
        if (a.held != held || a.spend != spent || withdrawalsToday(ac) < 0) return false;
        long opening = a.free + a.held - movement;
        return a.tier == 0 ? opening == 0 : opening >= 10000 && opening <= 300000;
    }

    private boolean balancedMerchant(int mc) {
        long queued = 0, gross = 0, sales = 0, reserved = 0, back = 0, returns = 0;
        int items = 0;
        for (Tx t : s.slots) {
            if (t.mc != mc) continue;
            if (t.is("CA", "QU")) {
                queued += t.amount;
            } else if (t.is("CA", "PO")) {
                gross += t.amount;
                if (t.endDay == s.day) {
                    sales += t.amount;
                    items++;
                }
            } else if (t.is("DS", "OP")) {
                reserved += t.amount;
            } else if (t.kind.equals("RF") || t.is("DS", "AC")) {
                back += t.amount;
                if ((t.kind.equals("RF") ? t.day : t.endDay) == s.day) returns += t.amount;
            }
        }
        Merchant m = s.merchants[mc];
        return m.pending == queued && m.gross == gross && m.book == gross - back
                && m.pay == gross - back - reserved && m.back == back
                && m.items == items && m.sales == sales && m.returns == returns;
    }

    private String post(List<Integer> queue) {
        if (queue.isEmpty()) return r.unchanged("BEMP");
        for (int slot : queue) {
            if (q.mode == 'F' && slot == q.slot) {
                s.stop = slot;
                r.flag = 'I';
                return "BINT";
            }
            retire(s.slots[slot], true);
        }
        if (q.mode == 'R') {
            s.stop = 0;
            return r.commit("BRES");
        }
        return r.commit("BPOS");
    }

    private void retire(Tx t, boolean posting) {
        Merchant m = s.merchants[t.mc];
        m.pending -= t.amount;
        s.pending--;
        t.ordinal = ++s.ordinal;
        close(t, posting ? "PO" : "RJ");
        r.include(t);
        if (posting) {
            s.posted++;
            m.items++;
            m.gross += t.amount;
            m.book += t.amount;
            m.pay += t.amount;
            m.sales += t.amount;
            r.net += t.amount;
            if (t.day < s.day) r.audit += t.amount;
        } else {
            r.audit = m.pending;
        }
    }

    private String rejectCapture() {
        if (!balancedWallet(q.ac)) return "BWAL";
        Tx t = s.slots[q.ref];
        Account a = s.accounts[q.ac];
        long credit = t.amount + t.fee;
        if (a.free + credit > 9_999_999_999L || (t.day == s.day && a.spend < t.amount)) return "BWAL";
        retire(t, false);
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        Merchant m = s.merchants[q.mc];
        if (q.code == 1) {
            dailySales(q.mc);
            return r.unchanged("BREC");
        }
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
                r.net = m.book;
                r.audit = m.pay;
            }
            case 2, 3 -> r.net = r.base + r.fees;
            case 4 -> r.net = -r.base;
        }
        return r.unchanged("BREC");
    }

    private void dailySales(int mc) {
        for (Tx t : s.slots) {
            if (mc != 0 && t.mc != mc) continue;
            if (t.is("CA", "PO") && t.endDay == s.day) {
                r.include(t);
                if (mc != 0 && t.day < s.day) r.audit += t.amount;
            }
        }
        r.net = r.base;
        for (int i = 1; i <= MERCHANTS; i++) {
            if (mc == 0 || i == mc) r.net -= s.merchants[i].returns;
        }
    }

    private String changeDay() {
        for (int ac = 1; ac <= ACCOUNTS; ac++) {
            if (!balancedWallet(ac)) return "BWAL";
        }
        dailySales(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.resetDaily();
        }
        for (Account a : s.accounts) a.resetDaily();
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
        if (q.op.equals("ST")) return balancedWallet(q.ac) ? statement() : "DLED";
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot != 0 && !s.slots[q.slot].empty()) return "DUSE";

        boolean resolving = q.op.equals("RV");
        int saleSlot = q.ref;
        if (resolving) {
            Tx claim = s.slots[q.ref];
            if (!claim.kind.equals("DS")) return "DREF";
            if (!claim.belongsTo(q)) return "DOWN";
            if (!claim.state.equals("OP")) return "DONE";
            saleSlot = claim.ref;
        }
        Tx sale = s.slots[saleSlot];
        if (!sale.kind.equals("CA")) return "DREF";
        if (!sale.belongsTo(q)) return "DOWN";
        if (!sale.state.equals("PO")) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || sale.endStep <= sale.seq
                || sale.endStep > s.step || sale.endDay < sale.day || sale.endDay > s.day) return "DLED";
        Tx hold = s.slots[sale.ref];
        if (!hold.kind.equals("AU") || hold.ac != q.ac || hold.ref != 0 || hold.seq == 0) return "DLED";
        if (hold.mc != q.mc) return "DOWN";
        if (!balancedHold(sale.ref) || !balancedWallet(q.ac) || !balancedMerchant(q.mc)) return "DLED";

        long realized = 0, disputed = 0;
        boolean blockedReason = false;
        for (Tx t : s.slots) {
            if (t.ref != saleSlot || t.empty()) continue;
            if (!t.belongsTo(q) || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step || t.amount == 0
                    || t.amount > sale.amount || t.fee != 0) return "DLED";
            if (t.is("RF", "OK")) {
                if (t.endStep != 0) return "DLED";
                realized += t.amount;
            } else if (t.is("DS", "OP")) {
                if (t.endStep != 0 || t.endDay != 0) return "DLED";
                disputed += t.amount;
                if (t.code == q.code) blockedReason = true;
            } else if (t.is("DS", "AC") || t.is("DS", "MC")) {
                if (t.endStep <= t.seq || t.endStep > s.step || t.endDay < t.day || t.endDay > s.day) {
                    return "DLED";
                }
                if (t.state.equals("AC")) realized += t.amount;
                else if (t.code == q.code) blockedReason = true;
            } else {
                return "DLED";
            }
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amount) {
            return "DLED";
        }
        // From this point a refusal retains the verified pre-request principal.
        long available = sale.amount - realized - disputed;
        r.audit = available;
        if (resolving) return resolve(sale, m);

        boolean dispute = q.op.equals("DS");
        int days = choice(sale.policy, 14, 21, 30, 45) + choice(m.category, 0, 0, 7, -7);
        if (dispute) days += 14;
        if (q.code == 1) days = dispute ? 7 : 1;
        if (q.code == 2) days += 14;
        if (s.day - sale.endDay > days) return "DTIM";
        if (dispute) {
            if (blockedReason) return "DCON";
            if (disputed > 0 && (s.policy == 1 || m.category == 4 || q.code == 1)) return "DCON";
        } else if (q.code == 1 && disputed > 0) {
            return "DCON";
        }
        if (q.amount > available || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : available)) return "DFUL";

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

    private boolean balancedHold(int slot) {
        Tx hold = s.slots[slot];
        int lastDraw = 0;
        for (Tx child : s.slots) {
            if (!child.kind.equals("CA") || child.ref != slot) continue;
            if (child.ac != hold.ac || child.mc != hold.mc || child.seq <= hold.seq
                    || child.seq > s.step || child.day < hold.day || child.day >= hold.expiry
                    || child.amount == 0) return false;
            lastDraw = Math.max(lastDraw, child.seq);
        }
        Allocation balance = unallocated(slot);
        if (balance.principal < 0 || balance.fees < 0) return false;
        return switch (hold.state) {
            case "OP", "PT" -> balance.principal > 0 && balance.principal == hold.left
                    && balance.fees == hold.reserved && hold.endStep == 0
                    && (lastDraw == 0) == hold.state.equals("OP");
            case "CL" -> balance.principal == 0 && balance.fees == 0 && lastDraw == hold.endStep;
            case "VO", "EX" -> balance.principal > 0 && lastDraw < hold.endStep
                    && hold.seq < hold.endStep && hold.endStep <= s.step;
            default -> false;
        };
    }

    private String resolve(Tx sale, Merchant m) {
        Tx claim = s.slots[q.ref];
        if (q.code == 2) {
            int days = choice(claim.policy, 5, 7, 14, 14);
            if (m.category == 3) days += 3;
            if (s.day - claim.day > days) return "DLAT";
        }
        if (claim.amount > sale.open || m.pay + claim.amount > m.book) return "DLED";
        r.count = 1;
        r.base = claim.amount;
        sale.open -= claim.amount;
        if (q.code == 1) {
            close(claim, "AC");
            credit(sale, m, claim.amount);
            return r.commit("DCRD");
        }
        close(claim, "MC");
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

    // Creation wins a tie with a terminal event in the same commit. The
    // stable sort preserves ascending slot order for a sweep or posting run.
    private record Event(int step, int order, int day, long principal, long fees) { }

    private String statement() {
        List<Event> history = new ArrayList<>();
        for (int slot = 1; slot <= SLOTS; slot++) {
            Tx t = s.slots[slot];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            long principal = 0, fees = 0;
            switch (t.kind) {
                case "LD" -> {
                    principal = t.amount;
                    fees = t.fee;
                }
                case "WD", "AU" -> {
                    principal = -t.amount;
                    fees = t.fee;
                }
                case "TR" -> {
                    principal = t.ac == q.ac ? -t.amount : t.amount;
                    if (t.ac == q.ac) fees = t.fee;
                }
                case "RF" -> principal = t.amount;
                case "CA", "DS" -> { }
                default -> { return "DLED"; }
            }
            history.add(new Event(t.seq, 0, t.day, principal, fees));
            if (t.endStep == 0) continue;
            principal = fees = 0;
            if (t.is("AU", "VO") || t.is("AU", "EX")) {
                if (!balancedHold(slot)) return "DLED";
                Allocation released = unallocated(slot);
                principal = released.principal;
                fees = -released.fees;
            } else if (t.is("CA", "RJ")) {
                principal = t.amount;
                fees = -t.fee;
            } else if (t.is("DS", "AC")) {
                principal = t.amount;
            } else if (!t.is("AU", "CL") && !t.is("CA", "PO") && !t.is("DS", "MC")) {
                return "DLED";
            }
            history.add(new Event(t.endStep, 1, t.endDay, principal, fees));
        }

        history.sort(Comparator.comparingInt(Event::step).thenComparingInt(Event::order));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifetime = 0, low = 0, high = 0, drop = 0;
        for (Event event : history) {
            if (event.day < lastDay) return "DLED";
            lastDay = event.day;
            lifetime += event.principal - event.fees;
            low = Math.min(low, lifetime);
            if (event.day < firstDay) continue;
            r.count++;
            r.base += event.principal;
            r.fees += event.fees;
            r.net = r.base - r.fees;
            high = Math.max(high, r.net);
            drop = Math.max(drop, high - r.net);
        }
        long opening = s.accounts[q.ac].free - lifetime;
        if (opening < 10000 || opening > 300000 || opening + low < 0) return "DLED";
        r.audit = drop;
        return r.unchanged("DSTT");
    }
}
