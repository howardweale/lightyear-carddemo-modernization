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

    private static void digits(StringBuilder buf, long n, int width) {
        int start = buf.length();
        buf.setLength(start + width);
        for (int i = start + width - 1; i >= start; --i) {
            buf.setCharAt(i, (char) ('0' + n % 10));
            n /= 10;
        }
    }

    // A single field layout serves checkpoints, rollback and the numeric state sum.
    // Empty text fields are encoded as 00. Empty rows have all numeric fields zero.
    private static final class Image {
        final String source;
        final StringBuilder data;
        int offset;
        long sum;

        Image(String source) {
            this.source = source;
            data = source == null ? new StringBuilder(4284) : null;
        }

        long number(long value, int width) {
            if (source == null) {
                digits(data, value, width);
            } else {
                value = Long.parseLong(source, offset, offset + width, 10);
                offset += width;
            }
            sum += value;
            return value;
        }

        int small(int value, int width) {
            return (int) number(value, width);
        }

        String pair(String value) {
            if (source == null) {
                data.append(value);
            } else {
                value = source.substring(offset, offset + 2);
                offset += 2;
            }
            return value;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void fields(Image x) {
            tier = x.small(tier, 2);
            lock = x.small(lock, 2);
            free = x.number(free, 10);
            held = x.number(held, 10);
            load = x.number(load, 10);
            out = x.number(out, 10);
            in = x.number(in, 10);
            spend = x.number(spend, 10);
            ops = x.small(ops, 3);
        }

        void resetDay() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void fields(Image x) {
            category = x.small(category, 2);
            book = x.number(book, 10);
            pay = x.number(pay, 10);
            pending = x.number(pending, 10);
            gross = x.number(gross, 10);
            back = x.number(back, 10);
            sales = x.number(sales, 10);
            returns = x.number(returns, 10);
            items = x.small(items, 3);
        }

        void resetDay() {
            sales = returns = 0;
            items = 0;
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

        boolean is(String operation, String status) {
            return kind.equals(operation) && state.equals(status);
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }

        void fields(Image x) {
            kind = x.pair(kind);
            state = x.pair(state);
            seq = x.small(seq, 3);
            day = x.small(day, 3);
            serial = x.small(serial, 3);
            ac = x.small(ac, 2);
            mc = x.small(mc, 2);
            ref = x.small(ref, 2);
            code = x.small(code, 2);
            policy = x.small(policy, 2);
            limit = x.number(limit, 6);
            amount = x.number(amount, 6);
            fee = x.number(fee, 6);
            expiry = x.small(expiry, 3);
            left = x.number(left, 6);
            reserve = x.number(reserve, 6);
            back = x.number(back, 6);
            open = x.number(open, 6);
            endDay = x.small(endDay, 3);
            endSerial = x.small(endSerial, 3);
            endCode = x.small(endCode, 2);
            endStep = x.small(endStep, 3);
            ordinal = x.small(ordinal, 2);
            if (!empty()) x.sum++;
            if (active()) x.sum++;
        }
    }

    private static final class State {
        int policy, day, step, pending, posted, stop, ordinal;
        long limit, fMark, aMark, bMark, dMark;
        // Index zero represents an absent selection and never receives a booking.
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Entry[] entries = new Entry[SLOTS + 1];

        State() {
            for (int i = 0; i <= ACCOUNTS; ++i) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; ++i) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; ++i) entries[i] = new Entry();
        }

        void fields(Image x) {
            policy = x.small(policy, 2);
            limit = x.number(limit, 6);
            day = x.small(day, 3);
            step = x.small(step, 3);
            pending = x.small(pending, 2);
            posted = x.small(posted, 2);
            stop = x.small(stop, 2);
            ordinal = x.small(ordinal, 2);
            fMark = x.number(fMark, 9);
            aMark = x.number(aMark, 9);
            bMark = x.number(bMark, 9);
            dMark = x.number(dMark, 9);
            for (int i = 1; i <= ACCOUNTS; ++i) accounts[i].fields(x);
            for (int i = 1; i <= MERCHANTS; ++i) merchants[i].fields(x);
            for (int i = 1; i <= SLOTS; ++i) entries[i].fields(x);
        }

        Image save() {
            Image x = new Image(null);
            fields(x);
            return x;
        }

        void restore(String data) {
            fields(new Image(data));
        }
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        State state = new State();
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            state.restore(line.substring(1));
            line = input.readLine();
        }
        while (line != null && !line.equals(".")) {
            if (line.equals("!")) {
                output.write(state.save().data.toString());
                output.write('\n');
                output.flush();
                return;
            }
            Candidate action = new Candidate(state, new Request(line));
            output.write(action.execute());
            output.write('\n');
            output.flush();
            line = input.readLine();
        }
    }

    private final State s;
    private final Request q;
    private char flag = 'E';
    private int count;
    private long base, fees, net, audit;

    private Candidate(State state, Request request) {
        s = state;
        q = request;
    }

    private String commit(String status) {
        flag = 'C';
        return status;
    }

    private String unchanged(String status) {
        flag = 'S';
        return status;
    }

    private String execute() {
        Image image = s.save();
        String status = dispatch();
        if (flag == 'C' && q.mode == 'F') {
            status = "KUND";
            flag = 'U';
        }
        if (flag == 'C' || flag == 'I') {
            ++s.step;
            image = s.save();
        } else {
            s.restore(image.data.toString());
            if (flag == 'E') {
                count = 0;
                base = fees = net = 0;
            }
        }
        return response(status, image.sum % 1_000_000_000L);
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
            case "CF", "OA", "OM" -> configure();
            case "QA", "QM", "QT" -> inspect();
            case "LD", "WD", "TR", "LK" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> "KUNK";
        };
    }

    private static final class Line {
        final StringBuilder text = new StringBuilder(249);

        void number(long n, int width) {
            text.append('|');
            digits(text, n, width);
        }

        void signed(long n) {
            text.append('|').append(n < 0 ? '-' : '+');
            digits(text, Math.abs(n), 11);
        }
    }

    private String response(String status, long summary) {
        int slot = q.slot != 0 ? q.slot : q.ref;
        Entry t = s.entries[slot];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        Line p = new Line();
        p.text.append(status).append('|').append(q.op);
        p.number(q.serial, 3);
        p.text.append('|').append(flag);
        p.number(s.policy, 2);
        p.number(s.day, 3);
        p.number(s.limit, 6);
        p.number(ac, 2);
        p.number(a.tier, 2);
        p.number(a.lock, 2);
        p.number(a.free, 10);
        p.number(a.held, 10);
        p.number(a.spend, 10);
        p.number(mc, 2);
        p.number(m.category, 2);
        p.number(m.book, 10);
        p.number(m.pay, 10);
        p.number(m.pending, 10);
        p.number(slot, 2);
        p.text.append('|').append(t.kind).append('|').append(t.state);
        p.number(t.ref, 2);
        p.number(t.amount, 6);
        p.number(t.fee, 6);
        p.number(t.left, 6);
        p.number(t.reserve, 6);
        p.number(t.back, 6);
        p.number(t.open, 6);
        p.number(t.expiry, 3);
        p.number(t.endDay, 3);
        p.number(t.ordinal, 2);
        p.number(s.stop, 2);
        p.number(s.pending, 2);
        p.number(s.posted, 2);
        p.number(count, 3);
        p.signed(base);
        p.signed(fees);
        p.signed(net);
        p.number(audit, 9);
        p.number(s.step, 3);
        p.number(summary, 9);
        return p.text.toString();
    }

    private Entry insert(String state, long fee) {
        Entry t = new Entry();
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
        s.entries[q.slot] = t;
        return t;
    }

    private void finish(Entry t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSerial = q.serial;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    private void include(Entry t) {
        ++count;
        base += t.amount;
        fees += t.fee;
    }

    private String configure() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        if (q.op.equals("CF")) {
            if (q.ac != 0 || q.mc != 0) return "KARG";
            if (q.amount < 20000 || q.amount > 300000) return "KAMT";
            if (q.code == s.policy && q.amount == s.limit) return unchanged("KCFG");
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
            a.free = net = q.amount;
            status = "KACT";
        } else {
            if (q.mc == 0 || q.ac != 0) return "KARG";
            if (q.amount != 0) return "KAMT";
            Merchant m = s.merchants[q.mc];
            if (m.category != 0) return "KDUP";
            m.category = q.code;
            status = "KMER";
        }
        count = 1;
        base = q.amount;
        audit = (s.step + 1) * 1_000_000L + q.day * 1000 + q.serial;
        return commit(status);
    }

    private String inspect() {
        if (q.ref != 0 || q.amount != 0 || q.code != 0) return "KARG";
        if (q.op.equals("QA")) {
            if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
            Account a = s.accounts[q.ac];
            if (a.tier == 0) return "KMIS";
            count = a.ops;
            base = a.load + a.in;
            for (Entry t : s.entries) {
                if (t.ac == q.ac && t.day == s.day && t.funding()) fees += t.fee;
            }
            net = base - a.out - fees;
            audit = s.fMark;
        } else if (q.op.equals("QM")) {
            if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
            Merchant m = s.merchants[q.mc];
            if (m.category == 0) return "KMIS";
            count = m.items;
            base = m.sales;
            for (Entry t : s.entries) {
                if (t.mc == q.mc && t.endDay == s.day && t.is("CA", "PO")) fees += t.fee;
            }
            net = base - m.returns;
            audit = s.bMark;
        } else {
            if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
            Entry t = s.entries[q.slot];
            if (t.empty()) return "KMIS";
            include(t);
            audit = t.seq * 1_000_000L + t.day * 1000 + t.serial;
        }
        return unchanged("KGET");
    }

    // Each policy, tier and category number selects one of four terms.
    private static int term(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            case 4 -> fourth;
            default -> 0;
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
            audit = a.ops;
            if (a.lock == q.code) return unchanged("FSAM");
            a.lock = q.code;
            count = 1;
            return commit("FLCK");
        }

        boolean load = q.op.equals("LD");
        boolean transfer = q.op.equals("TR");
        if (transfer) {
            if (q.code < 1 || q.code > ACCOUNTS) return "FREC";
            if (q.code == q.ac) return "FSLF";
        } else if (q.code > 1) {
            return "FOPT";
        }
        if (q.amount == 0 || q.amount > 400000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (!s.entries[q.slot].empty()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account recipient = transfer ? s.accounts[q.code] : a;
        if (transfer && recipient.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && recipient.lock == 2) return "FFRZ";

        int withdrawals = fundingHistory(q.ac);
        if (withdrawals < 0) return "FLED";
        int maxOps = term(a.tier, 5, 8, 12, 18) + term(s.policy, 0, 0, 2, -1);
        if (a.ops >= maxOps) return "FOPS";
        if (load) {
            int percent = term(a.tier, 100, 125, 150, 200) + term(s.policy, 0, 20, 0, -15);
            if (a.load + q.amount > capacity(percent)) return "FLIM";
        } else {
            int percent = term(a.tier, 75, 100, 125, 150) + term(s.policy, 0, 0, 25, -15);
            if (a.out + q.amount > capacity(percent)) return "FOUT";
        }
        if (transfer) {
            if (fundingHistory(q.code) < 0) return "FLED";
            int receipt = term(recipient.tier, 75, 100, 125, 175) + term(s.policy, 0, 0, 25, -15);
            if (recipient.in + q.amount > capacity(receipt)) return "FRCV";
        }
        if (load || transfer) {
            int combined = term(recipient.tier, 125, 160, 200, 250) + term(s.policy, 0, 20, 25, -15);
            if (recipient.in + recipient.load + q.amount > capacity(combined)) return "FINC";
        }

        if (transfer) {
            String reason = priceTransfer(a, recipient);
            if (reason != null) return reason;
        } else if (load) {
            fees = loadFee(a);
        } else {
            fees = withdrawalFee(a, withdrawals);
        }
        if (fees < 0) return "FFEE";
        if (load && fees >= q.amount) return "FNET";
        net = (load ? q.amount : -q.amount) - fees;
        if (a.free + net < 0) return "FBAL";
        if (a.free + net > MAX_BALANCE) return "FRNG";
        if (transfer && recipient.free + q.amount > MAX_BALANCE) return "FRNG";

        TransferBefore before = transfer ? new TransferBefore(a, recipient) : null;
        Entry booked = insert("OK", fees);
        a.free += net;
        ++a.ops;
        count = 1;
        base = q.amount;
        if (load) {
            a.load += q.amount;
            audit = a.load;
            return commit("FLOD");
        }
        a.out += q.amount;
        if (transfer) {
            recipient.free += q.amount;
            recipient.in += q.amount;
            if (!before.matches(a, recipient, booked)) return "FCHK";
        }
        audit = a.out;
        return commit(transfer ? "FXFR" : "FWDR");
    }

    private record TransferBefore(long senderFree, long receiverFree, long outgoing,
                                  long incoming, int ops, long senderHeld, long receiverHeld) {
        TransferBefore(Account sender, Account receiver) {
            this(sender.free, receiver.free, sender.out, receiver.in, sender.ops,
                    sender.held, receiver.held);
        }

        boolean matches(Account sender, Account receiver, Entry t) {
            return sender.free + t.amount + t.fee == senderFree
                    && receiver.free - t.amount == receiverFree
                    && sender.out - t.amount == outgoing && receiver.in - t.amount == incoming
                    && sender.ops == ops + 1 && sender.held == senderHeld && receiver.held == receiverHeld;
        }
    }

    // The first regular withdrawal on a weekday can waive its service charge.
    private int fundingHistory(int ac) {
        Account a = s.accounts[ac];
        long load = 0, out = 0, in = 0;
        int ops = 0, withdrawals = 0;
        for (Entry t : s.entries) {
            if (t.day != s.day || !t.funding()) continue;
            if (t.ac != ac && !(t.kind.equals("TR") && t.code == ac)) continue;
            if (!t.state.equals("OK") || t.amount == 0 || t.ref != 0 || t.mc != 0
                    || t.seq == 0 || t.seq > s.step) return -1;
            if (t.ac != ac) {
                in += t.amount;
            } else {
                ++ops;
                if (t.kind.equals("LD")) load += t.amount;
                else out += t.amount;
                if (t.kind.equals("WD")) ++withdrawals;
            }
        }
        if (a.load != load || a.out != out || a.in != in || a.ops != ops) return -1;
        return withdrawals;
    }

    // Keep the entire fee in ten-thousandths of a cent up to the final rounding.
    private long fundingFee(long raw, int floor, int ceiling) {
        if (raw < 0 || floor < 0 || ceiling < floor || ceiling > 999999) return -1;
        long cents;
        if (!q.op.equals("TR") && q.code == 1) {
            cents = (raw + 49999) / 50000 * 5;
        } else {
            cents = raw / 10000;
            long remainder = raw % 10000;
            if (remainder > 5000 || (remainder == 5000 && cents % 2 == 1)) ++cents;
        }
        return Math.min(ceiling, Math.max(floor, cents));
    }

    private long loadFee(Account a) {
        int rate = term(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int cycle = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((cycle == 1 || cycle == 15) && a.load < 5000) {
            waived = Math.min(q.amount, 5000 - a.load);
        }
        long billable = q.amount - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return fundingFee(raw + 200000 + q.amount * 10, 25, 1700);
        return fundingFee(raw, billable > 0 ? 2 : 0, 950);
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = term(a.tier, 85, 70, 55, 40);
        int band = term(a.tier, 10000, 20000, 35000, 50000);
        int service = term(s.policy, 30, 50, 15, 70);
        if ((s.day - 1) % 7 >= 5) service += 20;
        else if (withdrawals == 0 && q.code == 0) service = 0;
        if (q.code == 1) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + q.amount * rate + Math.max(0, q.amount - band) * 30;
        return q.code == 1 ? fundingFee(raw, 75, 2500) : fundingFee(raw, 10, 1800);
    }

    private String priceTransfer(Account sender, Account receiver) {
        long sent = 0, received = 0;
        Entry latest = null;
        for (Entry t : s.entries) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amount;
            else if (t.ac == q.code && t.code == q.ac) received += t.amount;
            else continue;
            if (latest == null || t.seq > latest.seq) latest = t;
        }
        int lowerTier = Math.min(sender.tier, receiver.tier);
        int percent = term(lowerTier, 60, 80, 100, 125) + term(s.policy, 0, 0, 15, -10);
        if (sent + q.amount > capacity(percent)) return "FPRL";

        // Only a newly matched amount counts against the return limit. The
        // discounted portion must also fit within the latest opposite leg.
        long discounted = 0;
        if (received > sent) {
            long offset = Math.min(q.amount, received - sent);
            if (sent + offset > capacity(term(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest != null && latest.ac == q.code) discounted = Math.min(offset, latest.amount);
        }
        int rate = term(s.policy, 35, 45, 25, 55) - 2 * (sender.tier + receiver.tier);
        if ((s.day - 1) % 7 >= 5) rate += 8;
        long ordinary = q.amount - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        fees = fundingFee(raw, 1, 900);
        return null;
    }

    private String purchase() {
        boolean authorize = q.op.equals("AU");
        boolean capture = q.op.equals("CA");
        if (authorize || capture) {
            if (authorize && q.ref != 0) return "AARG";
            if (q.code > (authorize ? 2 : 1)) return "AOPT";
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
        if (authorize && a.lock != 0) return "ALCK";
        if ((authorize || capture) && !s.entries[q.slot].empty()) return "ADUP";
        if (authorize) return placeHold(a, m);

        Entry hold = s.entries[q.ref];
        if (!hold.kind.equals("AU")) return "AREF";
        if (hold.ac != q.ac || hold.mc != q.mc) return "AOWN";
        if (!hold.active()) return "ADON";
        if (hold.state.equals("OP")) {
            if (hold.left != hold.amount || hold.reserve != hold.fee) return "ABAL";
        } else if (hold.left >= hold.amount) {
            return "ABAL";
        }
        if (q.day >= hold.expiry) return "ALAT";
        if (capture) {
            if (q.amount > hold.left) return "AOVR";
            if (q.code == 1 && q.amount < hold.left) return "AFUL";
            return captureHold(a, m, hold);
        }
        if (!release(hold)) return "ABAL";
        audit = a.held;
        return commit("AVOI");
    }

    private long purchaseLimit(Account a) {
        return capacity(term(a.tier, 100, 150, 200, 300));
    }

    private String placeHold(Account a, Merchant m) {
        long principal = 0, reservedFees = 0;
        int outstanding = 0;
        for (Entry t : s.entries) {
            if (t.ac != q.ac || !t.kind.equals("AU")) continue;
            if (t.active()) {
                if (t.left == 0 || t.left > t.amount || t.reserve > t.fee) return "ABAL";
                ++outstanding;
                principal += t.left;
                reservedFees += t.reserve;
            } else if (t.left != 0 || t.reserve != 0) {
                return "ABAL";
            }
        }
        if (principal + reservedFees != a.held) return "ABAL";
        if (q.amount > s.limit) return "ALIM";
        if (outstanding >= term(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (principal + q.amount > purchaseLimit(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";

        int duration = term(m.category, 2, 3, 5, 7);
        if (q.code == 1) {
            duration = 1;
        } else {
            if (s.policy == 2) duration = Math.min(3, duration);
            if (s.policy == 3) duration = Math.max(4, duration);
            if (s.policy == 4) ++duration;
            if (q.code == 2) duration += term(s.policy, 3, 2, 5, 7);
        }
        int rate = switch (s.policy) {
            case 1 -> term(m.category, 65, 85, 120, 140);
            case 2 -> term(m.category, 75, 120, 150, 175);
            case 3 -> term(m.category, 40, 60, 95, 130);
            default -> term(m.category, 90, 100, 135, 125);
        };
        long quote = Math.max((q.amount * rate + 5000) / 10000, term(s.policy, 5, 2, 10, 1));
        if (q.code == 2) quote += term(s.policy, 25, 15, 40, 30);
        quote = Math.min(quote, term(s.policy, 1800, 2400, 1200, 3000));
        if (a.free < q.amount + quote) return "AFND";

        Entry hold = insert("OP", quote);
        hold.left = hold.amount;
        hold.reserve = hold.fee;
        hold.expiry = q.day + duration;
        include(hold);
        net = -(base + fees);
        a.free += net;
        a.held -= net;
        audit = a.held;
        return commit("AHLD");
    }

    private String captureHold(Account a, Merchant m, Entry hold) {
        int queued = 0;
        long due = 0, today = 0, priorBase = 0, priorFee = 0;
        for (Entry t : s.entries) {
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                ++queued;
                if (t.mc == q.mc) due += t.amount;
            }
            if (!t.state.equals("RJ") && t.day == q.day && t.ac == q.ac) today += t.amount;
            // Rejection compensates a draw without giving it back to the hold.
            if (t.ref == q.ref) {
                priorBase += t.amount;
                priorFee += t.fee;
            }
        }
        if (queued != s.pending || due != m.pending || today != a.spend) return "ABAL";
        if (a.spend + q.amount > purchaseLimit(a)) return "ADAY";
        if (hold.amount == 0 || priorBase + hold.left != hold.amount
                || priorFee + hold.reserve != hold.fee) return "ABAL";
        long share = q.amount == hold.left ? hold.reserve
                : hold.fee * (priorBase + q.amount) / hold.amount - priorFee;
        if (share < 0 || share > hold.reserve || q.amount + share > a.held) return "ABAL";
        hold.left -= q.amount;
        hold.reserve -= share;
        a.held -= q.amount + share;
        if (hold.left == 0) finish(hold, "CL");
        else hold.state = "PT";
        include(insert("QU", share));
        ++s.pending;
        m.pending += q.amount;
        a.spend += q.amount;
        audit = a.held;
        return commit("ACAP");
    }

    private boolean release(Entry hold) {
        Account a = s.accounts[hold.ac];
        long credit = hold.left + hold.reserve;
        if (a.held < credit || a.free + credit > MAX_BALANCE) return false;
        ++count;
        base += hold.left;
        fees += hold.reserve;
        net += credit;
        a.held -= credit;
        a.free += credit;
        hold.left = hold.reserve = 0;
        finish(hold, q.op);
        return true;
    }

    private String expireHolds() {
        for (Entry t : s.entries) {
            if (!t.kind.equals("AU") || !t.active() || t.expiry > q.day) continue;
            if (s.accounts[t.ac].tier == 0) return "AACC";
            if (s.merchants[t.mc].category == 0) return "AMER";
            if (!release(t)) return "ABAL";
        }
        for (Account a : s.accounts) audit += a.held;
        return count == 0 ? unchanged("ANIL") : commit("AEXP");
    }

    private String settlement() {
        if (q.amount != 0) return "BARG";
        switch (q.op) {
            case "BP" -> {
                if (q.ac != 0 || q.mc != 0 || q.ref != 0 || q.code != 0) return "BARG";
                if (q.mode == 'F') {
                    if (q.slot == 0 || !s.entries[q.slot].is("CA", "QU")) return "BSTP";
                } else if (q.slot != 0) return "BARG";
            }
            case "RJ" -> {
                if (q.slot != 0) return "BARG";
                if (q.code > 3) return "BOPT";
                if (s.accounts[q.ac].tier == 0) return "BACC";
                if (s.merchants[q.mc].category == 0) return "BMER";
                Entry t = s.entries[q.ref];
                if (!t.kind.equals("CA")) return "BREF";
                if (t.ac != q.ac || t.mc != q.mc) return "BOWN";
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
        String error = settlementChecks();
        if (error != null) return error;
        return switch (q.op) {
            case "BP" -> postBatch();
            case "RJ" -> rejectCapture();
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private boolean hasEarlierCapture(Entry t) {
        for (Entry other : s.entries) {
            if (other.kind.equals("CA") && other.ref == t.ref && other.seq < t.seq
                    && other.day == t.day && other.amount == t.amount
                    && (other.state.equals("QU") || other.state.equals("PO"))) return true;
        }
        return false;
    }

    private String settlementChecks() {
        int queued = 0, first = 0, settled = 0, posted = 0;
        boolean[] seen = new boolean[SLOTS + 1];
        for (int i = 1; i <= SLOTS; ++i) {
            Entry t = s.entries[i];
            if (!t.kind.equals("CA")) continue;
            if (t.state.equals("QU")) {
                if (queued == 0) first = i;
                ++queued;
                if (t.ordinal != 0 || t.endStep != 0) return "BQUE";
            } else {
                if (t.ordinal < 1 || t.ordinal > s.ordinal || seen[t.ordinal]) return "BORD";
                seen[t.ordinal] = true;
                ++settled;
                if (t.state.equals("PO")) ++posted;
                else if (!t.state.equals("RJ")) return "BQUE";
            }
        }
        if (queued != s.pending) return "BQUE";
        if (s.stop != 0 && first != s.stop) return "BCHK";
        if (posted != s.posted || settled != s.ordinal) return "BORD";
        for (int i = 1; i <= SLOTS; ++i) {
            Entry t = s.entries[i];
            if (t.kind.equals("AU") && residual(i) == null) return "BSRC";
            if (t.kind.equals("CA")) {
                if (!s.entries[t.ref].kind.equals("AU")) return "BSRC";
                if (claims(i) == null) return "BADJ";
            }
        }
        for (int mc = 1; mc <= MERCHANTS; ++mc) {
            if (!merchantMatches(mc)) return "BLED";
        }
        return null;
    }

    private boolean merchantMatches(int mc) {
        long pending = 0, gross = 0, back = 0, open = 0, sales = 0, returns = 0;
        int items = 0;
        for (Entry t : s.entries) {
            if (t.mc != mc) continue;
            if (t.is("CA", "QU")) {
                pending += t.amount;
            } else if (t.is("CA", "PO")) {
                gross += t.amount;
                back += t.back;
                open += t.open;
                if (t.endDay == s.day) {
                    sales += t.amount;
                    ++items;
                }
            } else if ((t.kind.equals("RF") && t.day == s.day)
                    || (t.is("DS", "AC") && t.endDay == s.day)) {
                returns += t.amount;
            }
        }
        Merchant m = s.merchants[mc];
        return m.pending == pending && m.gross == gross && m.back == back
                && m.book == gross - back && m.pay == m.book - open
                && m.sales == sales && m.returns == returns && m.items == items;
    }

    private boolean walletMatches(int ac) {
        long held = 0, spend = 0;
        for (Entry t : s.entries) {
            if (t.ac != ac) continue;
            if (t.kind.equals("AU") && t.active()) held += t.left + t.reserve;
            if (t.kind.equals("CA") && t.day == s.day && !t.state.equals("RJ")) spend += t.amount;
        }
        Account a = s.accounts[ac];
        return a.held == held && a.spend == spend && fundingHistory(ac) >= 0;
    }

    private void retire(Entry t, String status) {
        include(t);
        --s.pending;
        s.merchants[t.mc].pending -= t.amount;
        t.ordinal = ++s.ordinal;
        finish(t, status);
    }

    private String postBatch() {
        if (s.pending == 0) return unchanged("BEMP");
        // The checkpoint names the first unprocessed row, even for an empty prefix.
        for (int i = s.stop == 0 ? 1 : s.stop; i <= SLOTS; ++i) {
            Entry t = s.entries[i];
            if (!t.is("CA", "QU")) continue;
            if (q.mode == 'F' && i == q.slot) {
                s.stop = i;
                flag = 'I';
                return "BINT";
            }
            retire(t, "PO");
            ++s.posted;
            Merchant m = s.merchants[t.mc];
            ++m.items;
            m.gross += t.amount;
            m.book += t.amount;
            m.pay += t.amount;
            m.sales += t.amount;
            net += t.amount;
            if (t.day < s.day) audit += t.amount;
        }
        s.stop = 0;
        return commit(q.mode == 'R' ? "BRES" : "BPOS");
    }

    private String rejectCapture() {
        if (!walletMatches(q.ac)) return "BWAL";
        Entry t = s.entries[q.ref];
        Account a = s.accounts[q.ac];
        long credit = t.amount + t.fee;
        if (a.free + credit > MAX_BALANCE || (t.day == s.day && a.spend < t.amount)) return "BWAL";
        retire(t, "RJ");
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amount;
        net = credit;
        audit = s.merchants[q.mc].pending;
        return commit("BREJ");
    }

    private void dailyTotals(int mc) {
        for (Entry t : s.entries) {
            if (mc != 0 && t.mc != mc) continue;
            if (t.is("CA", "PO") && t.endDay == s.day) {
                include(t);
                if (mc != 0 && t.day < s.day) audit += t.amount;
            }
        }
        net = base;
        if (mc == 0) {
            for (Merchant m : s.merchants) net -= m.returns;
        } else {
            net -= s.merchants[mc].returns;
        }
    }

    private String reconcile() {
        if (q.code == 1) {
            dailyTotals(q.mc);
            return unchanged("BREC");
        }
        for (Entry t : s.entries) {
            if (t.mc != q.mc) continue;
            if (q.code == 0 && t.is("CA", "PO")) {
                include(t);
            } else if (q.code == 2 && t.is("CA", "QU")) {
                include(t);
                if (t.day < s.day) audit += t.amount;
            } else if (q.code == 3 && t.is("CA", "RJ")) {
                include(t);
                if (t.day == t.endDay) audit += t.amount;
            } else if (q.code == 4 && t.is("DS", "OP")) {
                ++count;
                base += t.amount;
                if (t.day < s.day) audit += t.amount;
            }
        }
        if (q.code == 0) {
            net = s.merchants[q.mc].book;
            audit = s.merchants[q.mc].pay;
        } else {
            net = q.code == 4 ? -base : base + fees;
        }
        return unchanged("BREC");
    }

    private String closeDay() {
        for (int ac = 1; ac <= ACCOUNTS; ++ac) {
            if (!walletMatches(ac)) return "BWAL";
        }
        dailyTotals(0);
        for (int mc = 1; mc <= MERCHANTS; ++mc) {
            Merchant m = s.merchants[mc];
            audit += m.pending;
            m.resetDay();
        }
        for (int ac = 1; ac <= ACCOUNTS; ++ac) s.accounts[ac].resetDay();
        s.day = q.day;
        return commit("BDAY");
    }

    private record Residual(long principal, long fee) {}

    // The remaining amounts in a released row are zero. Rebuild the amounts
    // released at its closing step from all captures, including rejected ones.
    private Residual residual(int slot) {
        Entry hold = s.entries[slot];
        if (!hold.kind.equals("AU") || hold.ref != 0 || hold.seq == 0) return null;
        long principal = hold.amount, fee = hold.fee;
        int latest = 0;
        for (Entry t : s.entries) {
            if (t.ref != slot || !t.kind.equals("CA")) continue;
            if (t.ac != hold.ac || t.mc != hold.mc || t.seq <= hold.seq || t.seq > s.step
                    || t.day < hold.day || t.day >= hold.expiry || t.amount == 0
                    || t.amount > principal || t.fee > fee) return null;
            principal -= t.amount;
            fee -= t.fee;
            latest = Math.max(latest, t.seq);
        }
        switch (hold.state) {
            case "OP", "PT" -> {
                if (principal <= 0 || principal != hold.left || fee != hold.reserve
                        || hold.endStep != 0 || (latest == 0) != hold.state.equals("OP")) return null;
            }
            case "CL" -> {
                if (principal != 0 || fee != 0 || latest != hold.endStep) return null;
            }
            case "VO", "EX" -> {
                if (principal <= 0 || latest >= hold.endStep || hold.endStep <= hold.seq
                        || hold.endStep > s.step) return null;
            }
            default -> { return null; }
        }
        return new Residual(principal, fee);
    }

    private boolean validEnd(Entry t) {
        return t.endStep > t.seq && t.endStep <= s.step && t.endDay >= t.day && t.endDay <= s.day;
    }

    private record Claims(long available, int pending, boolean conflict) {}

    private Claims claims(int slot) {
        Entry sale = s.entries[slot];
        long realized = 0, disputed = 0;
        int pending = 0;
        boolean conflict = false;
        for (Entry t : s.entries) {
            if (t.ref != slot || t.empty()) continue;
            if (t.ac != sale.ac || t.mc != sale.mc || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step || t.amount == 0
                    || t.amount > sale.amount || t.fee != 0) return null;
            if (t.is("RF", "OK")) {
                if (t.endStep != 0) return null;
                realized += t.amount;
            } else if (t.is("DS", "OP")) {
                if (t.endStep != 0 || t.endDay != 0) return null;
                ++pending;
                disputed += t.amount;
                if (t.code == q.code) conflict = true;
            } else if (t.is("DS", "AC") && validEnd(t)) {
                realized += t.amount;
            } else if (t.is("DS", "MC") && validEnd(t)) {
                if (t.code == q.code) conflict = true;
            } else {
                return null;
            }
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amount) {
            return null;
        }
        return new Claims(sale.amount - realized - disputed, pending, conflict);
    }

    private String aftercare() {
        if (q.ac == 0) return "DARG";
        boolean resolve = q.op.equals("RV");
        if (q.op.equals("ST")) {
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
        if (q.op.equals("ST")) {
            if (!walletMatches(q.ac)) return "DLED";
            return statement();
        }
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot != 0 && !s.entries[q.slot].empty()) return "DUSE";

        int saleSlot = q.ref;
        if (resolve) {
            Entry claim = s.entries[q.ref];
            if (!claim.kind.equals("DS")) return "DREF";
            if (claim.ac != q.ac || claim.mc != q.mc) return "DOWN";
            if (!claim.state.equals("OP")) return "DONE";
            saleSlot = claim.ref;
        }
        Entry sale = s.entries[saleSlot];
        if (!sale.kind.equals("CA")) return "DREF";
        if (sale.ac != q.ac || sale.mc != q.mc) return "DOWN";
        if (!sale.state.equals("PO")) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || !validEnd(sale)) return "DLED";
        Entry parent = s.entries[sale.ref];
        if (!parent.kind.equals("AU") || parent.ac != q.ac) return "DLED";
        if (parent.mc != q.mc) return "DOWN";
        if (residual(sale.ref) == null || !walletMatches(q.ac) || !merchantMatches(q.mc)) {
            return "DLED";
        }
        Claims history = claims(saleSlot);
        if (history == null) return "DLED";
        // A verified pre-action balance survives a subsequent business rejection.
        audit = history.available();
        if (resolve) return decideClaim(sale, m, s.entries[q.ref]);

        boolean dispute = q.op.equals("DS");
        int days = term(sale.policy, 14, 21, 30, 45) + term(m.category, 0, 0, 7, -7);
        if (dispute) days += 14;
        if (q.code == 1) days = dispute ? 7 : 1;
        if (q.code == 2) days += 14;
        if (s.day - sale.endDay > days) return "DTIM";

        if (dispute && history.conflict()) return "DCON";
        if (history.pending() > 0 && (q.code == 1
                || (dispute && (s.policy == 1 || m.category == 4)))) return "DCON";
        if (q.amount > history.available() || q.amount > m.pay) return "DAMT";
        if (q.code == 1 && q.amount != (dispute ? sale.amount : history.available())) return "DFUL";

        include(insert(dispute ? "OP" : "OK", 0));
        m.pay -= q.amount;
        audit -= q.amount;
        if (dispute) {
            sale.open += q.amount;
            return commit("DOPN");
        }
        credit(sale, m, q.amount);
        return commit("DRFD");
    }

    private String decideClaim(Entry sale, Merchant m, Entry claim) {
        if (q.code == 2) {
            int days = term(claim.policy, 5, 7, 14, 14);
            if (m.category == 3) days += 3;
            if (s.day - claim.day > days) return "DLAT";
        }
        if (claim.amount > sale.open || m.pay + claim.amount > m.book) return "DLED";
        count = 1;
        base = claim.amount;
        sale.open -= claim.amount;
        if (q.code == 1) {
            finish(claim, "AC");
            credit(sale, m, claim.amount);
            return commit("DCRD");
        }
        finish(claim, "MC");
        m.pay += claim.amount;
        audit += claim.amount;
        return commit("DREL");
    }

    private void credit(Entry sale, Merchant m, long amount) {
        s.accounts[q.ac].free += amount;
        sale.back += amount;
        m.book -= amount;
        m.back += amount;
        m.returns += amount;
        net = amount;
    }

    private record Event(int step, boolean closing, int slot) {}

    private String statement() {
        ArrayList<Event> events = new ArrayList<>();
        for (int slot = 1; slot <= SLOTS; ++slot) {
            Entry t = s.entries[slot];
            if (t.ac != q.ac && !(t.kind.equals("TR") && t.code == q.ac)) continue;
            if (t.seq == 0 || t.seq > s.step || t.day == 0 || t.day > s.day) return "DLED";
            events.add(new Event(t.seq, false, slot));
            if (t.endStep != 0) {
                if (!validEnd(t)) return "DLED";
                events.add(new Event(t.endStep, true, slot));
            }
        }
        // A capture can simultaneously create a row and close its authorization.
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(e -> e.closing() ? 1 : 0)
                .thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        long lifeNet = 0, lifeLow = 0, high = 0, drop = 0;
        int lastDay = 0;
        for (Event e : events) {
            Entry t = s.entries[e.slot()];
            int day = e.closing() ? t.endDay : t.day;
            if (day < lastDay) return "DLED";
            lastDay = day;
            long movement = 0, charge = 0;
            if (!e.closing()) {
                switch (t.kind) {
                    case "LD" -> {
                        movement = t.amount;
                        charge = t.fee;
                    }
                    case "WD", "AU" -> {
                        movement = -t.amount;
                        charge = t.fee;
                    }
                    case "TR" -> {
                        movement = t.ac == q.ac ? -t.amount : t.amount;
                        if (t.ac == q.ac) charge = t.fee;
                    }
                    case "RF" -> movement = t.amount;
                    case "CA", "DS" -> { }
                    default -> { return "DLED"; }
                }
            } else if (t.is("AU", "VO") || t.is("AU", "EX")) {
                Residual released = residual(e.slot());
                if (released == null) return "DLED";
                movement = released.principal();
                charge = -released.fee();
            } else if (t.is("CA", "RJ")) {
                movement = t.amount;
                charge = -t.fee;
            } else if (t.is("DS", "AC")) {
                movement = t.amount;
            } else if (!t.is("AU", "CL") && !t.is("CA", "PO") && !t.is("DS", "MC")) {
                return "DLED";
            }

            lifeNet += movement - charge;
            lifeLow = Math.min(lifeLow, lifeNet);
            if (day >= firstDay) {
                ++count;
                base += movement;
                fees += charge;
                net = base - fees;
                high = Math.max(high, net);
                drop = Math.max(drop, high - net);
            }
        }
        long opening = s.accounts[q.ac].free - lifeNet;
        if (opening < 10000 || opening > 300000 || opening + lifeLow < 0) return "DLED";
        audit = drop;
        return unchanged("DSTT");
    }
}
