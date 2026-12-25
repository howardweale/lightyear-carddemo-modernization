import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Candidate {
    private static final int ACCOUNTS = 8, MERCHANTS = 6, SLOTS = 40;
    private static final long MAX_BALANCE = 9_999_999_999L;

    private record Request(String op, int ac, int mc, int slot, int ref, long amt,
                           int day, int code, char mode, int ser) {
        static Request parse(String line) {
            return new Request(line.substring(0, 2),
                    Integer.parseInt(line, 2, 4, 10), Integer.parseInt(line, 4, 6, 10),
                    Integer.parseInt(line, 6, 8, 10), Integer.parseInt(line, 8, 10, 10),
                    Long.parseLong(line, 10, 16, 10), Integer.parseInt(line, 16, 19, 10),
                    Integer.parseInt(line, 19, 21, 10), line.charAt(21),
                    Integer.parseInt(line, 22, 25, 10));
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

        void include(long principal, long fee) {
            count++;
            base += principal;
            fees += fee;
        }
    }

    private static String digits(long value, int width) {
        String number = Long.toString(value);
        return "0".repeat(width - number.length()) + number;
    }

    private static String signed(long cents) {
        return (cents < 0 ? "-" : "+") + digits(Math.abs(cents), 11);
    }

    // The saved image and the state summary visit exactly the same numeric fields.
    // A null input writes the image. Otherwise each field reads its original width.
    private static final class Layout {
        final String input;
        final StringBuilder output;
        int offset;
        long sum;

        Layout(String input) {
            this.input = input;
            output = input == null ? new StringBuilder(4284) : null;
        }

        long number(long value, int width) {
            if (input == null) {
                output.append(digits(value, width));
            } else {
                value = Long.parseLong(input, offset, offset + width, 10);
                offset += width;
            }
            sum += value;
            return value;
        }

        int small(int value, int width) {
            return (int) number(value, width);
        }

        String pair(String value) {
            if (input == null) {
                output.append(value);
            } else {
                value = input.substring(offset, offset + 2);
                offset += 2;
            }
            return value;
        }
    }

    private static final class Account {
        int tier, lock, ops;
        long free, held, load, out, in, spend;

        void fields(Layout f) {
            tier = f.small(tier, 2);
            lock = f.small(lock, 2);
            free = f.number(free, 10);
            held = f.number(held, 10);
            load = f.number(load, 10);
            out = f.number(out, 10);
            in = f.number(in, 10);
            spend = f.number(spend, 10);
            ops = f.small(ops, 3);
        }

        void clearDay() {
            load = out = in = spend = 0;
            ops = 0;
        }
    }

    private static final class Merchant {
        int category, items;
        long book, pay, pending, gross, back, sales, returns;

        void fields(Layout f) {
            category = f.small(category, 2);
            book = f.number(book, 10);
            pay = f.number(pay, 10);
            pending = f.number(pending, 10);
            gross = f.number(gross, 10);
            back = f.number(back, 10);
            sales = f.number(sales, 10);
            returns = f.number(returns, 10);
            items = f.small(items, 3);
        }

        void clearDay() {
            sales = returns = 0;
            items = 0;
        }
    }

    private static final class Tx {
        String kind = "00", state = "00";
        int seq, day, ser, ac, mc, ref, code, policy;
        long limit, amt, fee;
        int expiry;
        long left, reserved, back, open;
        int endDay, endSer, endCode, endStep, ordinal;

        void fields(Layout f) {
            kind = f.pair(kind);
            state = f.pair(state);
            seq = f.small(seq, 3);
            day = f.small(day, 3);
            ser = f.small(ser, 3);
            ac = f.small(ac, 2);
            mc = f.small(mc, 2);
            ref = f.small(ref, 2);
            code = f.small(code, 2);
            policy = f.small(policy, 2);
            limit = f.number(limit, 6);
            amt = f.number(amt, 6);
            fee = f.number(fee, 6);
            expiry = f.small(expiry, 3);
            left = f.number(left, 6);
            reserved = f.number(reserved, 6);
            back = f.number(back, 6);
            open = f.number(open, 6);
            endDay = f.small(endDay, 3);
            endSer = f.small(endSer, 3);
            endCode = f.small(endCode, 2);
            endStep = f.small(endStep, 3);
            ordinal = f.small(ordinal, 2);
            if (exists()) {
                f.sum++;
                if (state.equals("OP") || state.equals("PT")) f.sum++;
            }
        }

        boolean exists() {
            return !kind.equals("00");
        }

        boolean openHold() {
            return kind.equals("AU") && (state.equals("OP") || state.equals("PT"));
        }

        boolean funding() {
            return kind.equals("LD") || kind.equals("WD") || kind.equals("TR");
        }

        boolean forAccount(int key) {
            return ac == key || (kind.equals("TR") && code == key);
        }

        boolean matches(String type, String phase) {
            return kind.equals(type) && state.equals(phase);
        }
    }

    // All tables are one-based. Row zero supplies the fields of an absent key.
    private static final class State {
        int policy, day, step, pending, posted, stop, ordinal;
        long limit, fMark, aMark, bMark, dMark;
        final Account[] accounts = new Account[ACCOUNTS + 1];
        final Merchant[] merchants = new Merchant[MERCHANTS + 1];
        final Tx[] rows = new Tx[SLOTS + 1];
        String snapshot;
        long summary;

        State() {
            for (int i = 0; i <= ACCOUNTS; i++) accounts[i] = new Account();
            for (int i = 0; i <= MERCHANTS; i++) merchants[i] = new Merchant();
            for (int i = 0; i <= SLOTS; i++) rows[i] = new Tx();
            save();
        }

        private void fields(Layout f) {
            policy = f.small(policy, 2);
            limit = f.number(limit, 6);
            day = f.small(day, 3);
            step = f.small(step, 3);
            pending = f.small(pending, 2);
            posted = f.small(posted, 2);
            stop = f.small(stop, 2);
            ordinal = f.small(ordinal, 2);
            fMark = f.number(fMark, 9);
            aMark = f.number(aMark, 9);
            bMark = f.number(bMark, 9);
            dMark = f.number(dMark, 9);
            for (int i = 1; i <= ACCOUNTS; i++) accounts[i].fields(f);
            for (int i = 1; i <= MERCHANTS; i++) merchants[i].fields(f);
            for (int i = 1; i <= SLOTS; i++) rows[i].fields(f);
            summary = f.sum % 1_000_000_000L;
        }

        void save() {
            Layout f = new Layout(null);
            fields(f);
            snapshot = f.output.toString();
        }

        void restore(String image) {
            fields(new Layout(image));
            snapshot = image;
        }
    }

    private final State s = new State();
    private Request q;
    private Result r;

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        Candidate desk = new Candidate();
        String line = input.readLine();
        if (line != null && line.startsWith("@")) {
            desk.s.restore(line.substring(1));
            line = input.readLine();
        }
        while (line != null && !line.equals(".") && !line.isEmpty()) {
            boolean save = line.equals("!");
            output.write(save ? desk.s.snapshot : desk.answer(line));
            output.write('\n');
            output.flush();
            if (save) break;
            line = input.readLine();
        }
    }

    private String answer(String line) {
        q = Request.parse(line);
        r = new Result();
        String status = dispatch();
        if (r.flag == 'C' && q.mode == 'F') {
            r.flag = 'U';
            status = "KUND";
        }
        if (r.flag == 'C' || r.flag == 'I') {
            s.step++;
            s.save();
        } else {
            s.restore(s.snapshot);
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
            case "LK", "LD", "WD", "TR" -> funding();
            case "AU", "CA", "VO", "EX" -> purchase();
            case "BP", "RJ", "RC", "DY" -> settlement();
            case "RF", "DS", "RV", "ST" -> aftercare();
            default -> "KUNK";
        };
    }

    private String response(String status) {
        int key = q.slot != 0 ? q.slot : q.ref;
        Tx t = s.rows[key];
        int ac = q.ac != 0 ? q.ac : t.ac;
        int mc = q.mc != 0 ? q.mc : t.mc;
        Account a = s.accounts[ac];
        Merchant m = s.merchants[mc];
        return String.join("|", status, q.op, digits(q.ser, 3), String.valueOf(r.flag),
                digits(s.policy, 2), digits(s.day, 3), digits(s.limit, 6),
                digits(ac, 2), digits(a.tier, 2), digits(a.lock, 2),
                digits(a.free, 10), digits(a.held, 10), digits(a.spend, 10),
                digits(mc, 2), digits(m.category, 2), digits(m.book, 10),
                digits(m.pay, 10), digits(m.pending, 10),
                digits(key, 2), t.kind, t.state, digits(t.ref, 2),
                digits(t.amt, 6), digits(t.fee, 6), digits(t.left, 6),
                digits(t.reserved, 6), digits(t.back, 6), digits(t.open, 6),
                digits(t.expiry, 3), digits(t.endDay, 3), digits(t.ordinal, 2),
                digits(s.stop, 2), digits(s.pending, 2), digits(s.posted, 2),
                digits(r.count, 3), signed(r.base), signed(r.fees), signed(r.net),
                digits(r.audit, 9), digits(s.step, 3), digits(s.summary, 9));
    }

    private static long stamp(int step, int day, int serial) {
        return step * 1_000_000L + day * 1000L + serial;
    }

    private String seed() {
        if (q.slot != 0 || q.ref != 0) return "KARG";
        if (q.code < 1 || q.code > 4) return "KCOD";
        String status;
        switch (q.op) {
            case "CF" -> {
                if (q.ac != 0 || q.mc != 0) return "KARG";
                if (q.amt < 20000 || q.amt > 300000) return "KAMT";
                if (q.code == s.policy && q.amt == s.limit) return r.unchanged("KCFG");
                s.policy = q.code;
                s.limit = q.amt;
                s.day = q.day;
                status = "KCFG";
            }
            case "OA" -> {
                if (q.ac == 0 || q.mc != 0) return "KARG";
                if (q.amt < 10000 || q.amt > 300000) return "KAMT";
                Account a = s.accounts[q.ac];
                if (a.tier != 0) return "KDUP";
                a.tier = q.code;
                a.free = r.net = q.amt;
                status = "KACT";
            }
            default -> {
                if (q.mc == 0 || q.ac != 0) return "KARG";
                if (q.amt != 0) return "KAMT";
                Merchant m = s.merchants[q.mc];
                if (m.category != 0) return "KDUP";
                m.category = q.code;
                status = "KMER";
            }
        }
        r.include(q.amt, 0);
        r.audit = stamp(s.step + 1, q.day, q.ser);
        return r.commit(status);
    }

    private String query() {
        if (q.ref != 0 || q.amt != 0 || q.code != 0) return "KARG";
        switch (q.op) {
            case "QA" -> {
                if (q.ac == 0 || q.mc != 0 || q.slot != 0) return "KARG";
                Account a = s.accounts[q.ac];
                if (a.tier == 0) return "KMIS";
                r.count = a.ops;
                r.base = a.load + a.in;
                for (Tx t : s.rows) {
                    if (t.ac == q.ac && t.day == s.day && t.funding()) r.fees += t.fee;
                }
                r.net = r.base - a.out - r.fees;
                r.audit = s.fMark;
            }
            case "QM" -> {
                if (q.mc == 0 || q.ac != 0 || q.slot != 0) return "KARG";
                if (s.merchants[q.mc].category == 0) return "KMIS";
                dailyTotals(q.mc);
                r.audit = s.bMark;
            }
            case "QT" -> {
                if (q.slot == 0 || q.ac != 0 || q.mc != 0) return "KARG";
                Tx t = s.rows[q.slot];
                if (!t.exists()) return "KMIS";
                r.include(t.amt, t.fee);
                r.audit = stamp(t.seq, t.day, t.ser);
            }
        }
        return r.unchanged("KGET");
    }

    private Tx insert(String state, long fee) {
        Tx t = new Tx();
        t.kind = q.op;
        t.state = state;
        t.seq = s.step + 1;
        t.day = q.day;
        t.ser = q.ser;
        t.ac = q.ac;
        t.mc = q.mc;
        t.ref = q.ref;
        t.code = q.code;
        t.policy = s.policy;
        t.limit = s.limit;
        t.amt = q.amt;
        t.fee = fee;
        s.rows[q.slot] = t;
        return t;
    }

    private void finish(Tx t, String state) {
        t.state = state;
        t.endDay = q.day;
        t.endSer = q.ser;
        t.endCode = q.code;
        t.endStep = s.step + 1;
    }

    // Four-column tables are indexed by an already validated tier, policy or category.
    private static int pick(int key, int first, int second, int third, int fourth) {
        return switch (key) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            default -> fourth;
        };
    }

    private long cap(int percent) {
        return s.limit * percent / 100;
    }

    // Funding and transfers
    private String funding() {
        if (q.mc != 0 || q.ref != 0) return "FARG";
        if (q.ac == 0) return "FACC";
        Account a = s.accounts[q.ac];
        if (q.op.equals("LK")) {
            if (q.slot != 0 || q.amt != 0) return "FARG";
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
        if (q.amt == 0 || q.amt > 400000) return "FAMT";
        if (q.slot == 0) return "FKEY";
        if (s.rows[q.slot].exists()) return "FDUP";
        if (a.tier == 0) return "FACC";
        Account receiver = transfer ? s.accounts[q.code] : a;
        if (transfer && receiver.tier == 0) return "FREC";
        if (a.lock == 2 || (a.lock == 1 && !load)) return "FBLK";
        if (transfer && receiver.lock == 2) return "FFRZ";

        int withdrawals = checkFundingLedger(q.ac);
        if (withdrawals < 0) return "FLED";
        String error = senderLimit(a, load);
        if (error != null) return error;
        if (transfer && checkFundingLedger(q.code) < 0) return "FLED";
        if (load || transfer) {
            error = inflowLimit(receiver, transfer);
            if (error != null) return error;
        }

        if (load) {
            r.fees = loadFee(a);
        } else if (transfer) {
            error = priceTransfer(a, receiver);
            if (error != null) return error;
        } else {
            r.fees = withdrawalFee(a, withdrawals);
        }
        if (r.fees < 0) return "FFEE";
        if (load) {
            if (r.fees >= q.amt) return "FNET";
            r.net = q.amt - r.fees;
        } else {
            if (a.free < q.amt + r.fees) return "FBAL";
            r.net = -q.amt - r.fees;
        }
        if (a.free + r.net < 0 || a.free + r.net > MAX_BALANCE) return "FRNG";
        if (transfer && receiver.free + q.amt > MAX_BALANCE) return "FRNG";

        TransferBefore before = transfer ? new TransferBefore(a, receiver) : null;
        insert("OK", r.fees);
        a.free += r.net;
        a.ops++;
        r.count = 1;
        r.base = q.amt;
        if (load) {
            a.load += q.amt;
            r.audit = a.load;
            return r.commit("FLOD");
        }
        a.out += q.amt;
        if (transfer) {
            receiver.free += q.amt;
            receiver.in += q.amt;
            if (!verifyTransfer(before)) return "FCHK";
        }
        r.audit = a.out;
        return r.commit(transfer ? "FXFR" : "FWDR");
    }

    private record TransferBefore(long senderFree, long receiverFree, long out, long in,
                                  int ops, long senderHeld, long receiverHeld) {
        TransferBefore(Account sender, Account receiver) {
            this(sender.free, receiver.free, sender.out, receiver.in,
                    sender.ops, sender.held, receiver.held);
        }
    }

    private boolean verifyTransfer(TransferBefore before) {
        Tx t = s.rows[q.slot];
        if (!t.matches("TR", "OK") || t.seq != s.step + 1 || t.day != s.day
                || t.ser != q.ser || t.ref != 0 || t.amt != q.amt || t.fee != r.fees
                || t.ac != q.ac || t.code != q.code) return false;
        Account sender = s.accounts[t.ac], receiver = s.accounts[t.code];
        return sender.free + t.amt + t.fee == before.senderFree
                && receiver.free - t.amt == before.receiverFree
                && sender.out - t.amt == before.out && receiver.in - t.amt == before.in
                && sender.ops == before.ops + 1
                && sender.held == before.senderHeld && receiver.held == before.receiverHeld;
    }

    // Reconstruct the daily funding columns and count withdrawals for the fee waiver.
    private int checkFundingLedger(int ac) {
        long load = 0, out = 0, in = 0;
        int ops = 0, withdrawals = 0;
        for (Tx t : s.rows) {
            if (t.day != s.day || !t.funding() || !t.forAccount(ac)) continue;
            if (!t.state.equals("OK") || t.amt == 0 || t.ref != 0 || t.mc != 0
                    || t.seq < 1 || t.seq > s.step) return -1;
            if (t.ac == ac) {
                ops++;
                if (t.kind.equals("LD")) load += t.amt;
                else out += t.amt;
                if (t.kind.equals("WD")) withdrawals++;
            } else {
                in += t.amt;
            }
        }
        Account a = s.accounts[ac];
        if (a.load != load || a.out != out || a.in != in || a.ops != ops) return -1;
        return withdrawals;
    }

    private String senderLimit(Account a, boolean load) {
        int maxOps = pick(a.tier, 5, 8, 12, 18);
        int loads = pick(a.tier, 100, 125, 150, 200);
        int debits = pick(a.tier, 75, 100, 125, 150);
        switch (s.policy) {
            case 2 -> loads += 20;
            case 3 -> {
                maxOps += 2;
                debits += 25;
            }
            case 4 -> {
                maxOps--;
                loads -= 15;
                debits -= 15;
            }
        }
        if (a.ops >= maxOps) return "FOPS";
        if (load && a.load + q.amt > cap(loads)) return "FLIM";
        if (!load && a.out + q.amt > cap(debits)) return "FOUT";
        return null;
    }

    private String inflowLimit(Account a, boolean transfer) {
        int receipts = pick(a.tier, 75, 100, 125, 175) + pick(s.policy, 0, 0, 25, -15);
        int combined = pick(a.tier, 125, 160, 200, 250) + pick(s.policy, 0, 20, 25, -15);
        if (transfer && a.in + q.amt > cap(receipts)) return "FRCV";
        if (a.in + a.load + q.amt > cap(combined)) return "FINC";
        return null;
    }

    // Fees are expressed in ten-thousandths of one cent until this final rounding.
    private static long roundFee(long raw, int minimum, int maximum, boolean express) {
        if (raw < 0 || minimum < 0 || maximum < minimum || maximum > 999999) return -1;
        long fee;
        if (express) {
            fee = (raw + 49999) / 50000 * 5;
        } else {
            fee = raw / 10000;
            long fraction = raw % 10000;
            if (fraction > 5000 || (fraction == 5000 && fee % 2 == 1)) fee++;
        }
        return Math.min(maximum, Math.max(minimum, fee));
    }

    private long loadFee(Account a) {
        int rate = pick(s.policy, 40, 25, 55, 65) - (a.tier - 1) * 5;
        int day = (s.day - 1) % 30 + 1;
        long waived = 0;
        if ((day == 1 || day == 15) && a.load < 5000) waived = Math.min(q.amt, 5000 - a.load);
        long billable = q.amt - waived;
        long lower = Math.min(billable, Math.max(0, s.limit / 3 - a.load - waived));
        long raw = lower * rate + (billable - lower) * (rate + 25);
        if (q.code == 1) return roundFee(raw + 200000 + q.amt * 10, 25, 1700, true);
        return roundFee(raw, billable > 0 ? 2 : 0, 950, false);
    }

    private boolean weekend() {
        return (s.day - 1) % 7 >= 5;
    }

    private long withdrawalFee(Account a, int withdrawals) {
        int rate = pick(a.tier, 85, 70, 55, 40);
        int band = pick(a.tier, 10000, 20000, 35000, 50000);
        int service = pick(s.policy, 30, 50, 15, 70);
        boolean express = q.code == 1;
        if (weekend()) service += 20;
        else if (withdrawals == 0 && !express) service = 0;
        if (express) {
            rate += 15;
            service += 40;
        }
        long raw = service * 10000L + q.amt * rate + Math.max(0, q.amt - band) * 30;
        return roundFee(raw, express ? 75 : 10, express ? 2500 : 1800, express);
    }

    private String priceTransfer(Account a, Account receiver) {
        long sent = 0, received = 0;
        Tx latest = null;
        for (Tx t : s.rows) {
            if (!t.kind.equals("TR") || t.day != s.day) continue;
            if (t.ac == q.ac && t.code == q.code) sent += t.amt;
            else if (t.ac == q.code && t.code == q.ac) received += t.amt;
            else continue;
            if (latest == null || t.seq > latest.seq) latest = t;
        }
        int percent = pick(Math.min(a.tier, receiver.tier), 60, 80, 100, 125);
        percent += pick(s.policy, 0, 0, 15, -10);
        if (sent + q.amt > cap(percent)) return "FPRL";

        // Only newly matched principal uses the return limit. The lower tariff
        // is further bounded by the most recent transfer between the two parties.
        long discounted = 0;
        if (received > sent) {
            long matched = Math.min(received - sent, q.amt);
            if (sent + matched > cap(pick(s.policy, 30, 25, 50, 15))) return "FREV";
            if (latest != null && latest.ac == q.code) discounted = Math.min(matched, latest.amt);
        }
        int rate = pick(s.policy, 35, 45, 25, 55) - 2 * (a.tier + receiver.tier);
        if (weekend()) rate += 8;
        long ordinary = q.amt - discounted;
        long raw = ordinary * rate + Math.max(0, ordinary - 30000) * 10
                + discounted * 5 + (sent > 0 ? 80000 : 0);
        r.fees = roundFee(raw, 1, 900, false);
        return null;
    }

    // Authorizations, captures and releases
    private String purchase() {
        boolean authorize = q.op.equals("AU");
        boolean isCapture = q.op.equals("CA");
        if (authorize || isCapture) {
            if (authorize && q.ref != 0) return "AARG";
            if (q.code > (authorize ? 2 : 1)) return "AOPT";
            if (q.amt == 0) return "AAMT";
            if (q.slot == 0) return "ASLT";
        } else {
            if (q.slot != 0 || q.amt != 0 || q.code != 0) return "AARG";
            if (q.op.equals("EX")) {
                if (q.ac != 0 || q.mc != 0 || q.ref != 0) return "AARG";
                return expire();
            }
        }
        Account a = s.accounts[q.ac];
        Merchant m = s.merchants[q.mc];
        if (a.tier == 0) return "AACC";
        if (m.category == 0) return "AMER";
        if (authorize && a.lock != 0) return "ALCK";
        if ((authorize || isCapture) && s.rows[q.slot].exists()) return "ADUP";

        String status;
        if (authorize) {
            status = hold(a, m);
        } else {
            Tx parent = s.rows[q.ref];
            if (!parent.kind.equals("AU")) return "AREF";
            if (parent.ac != q.ac || parent.mc != q.mc) return "AOWN";
            if (!parent.openHold()) return "ADON";
            if (parent.state.equals("OP")) {
                if (parent.left != parent.amt || parent.reserved != parent.fee) return "ABAL";
            } else if (parent.left >= parent.amt) {
                return "ABAL";
            }
            if (q.day >= parent.expiry) return "ALAT";
            if (isCapture) {
                if (q.amt > parent.left) return "AOVR";
                if (q.code == 1 && q.amt < parent.left) return "AFUL";
                status = capture(a, m, parent);
            } else {
                if (!release(parent)) return "ABAL";
                status = r.commit("AVOI");
            }
        }
        if (r.flag == 'C') r.audit = a.held;
        return status;
    }

    private long purchaseCap(Account a) {
        return cap(pick(a.tier, 100, 150, 200, 300));
    }

    private String hold(Account a, Merchant m) {
        int count = 0;
        long outstanding = 0, reserved = 0;
        for (Tx t : s.rows) {
            if (t.ac == q.ac && t.openHold()) {
                if (t.left == 0 || t.left > t.amt || t.reserved > t.fee) return "ABAL";
                count++;
                outstanding += t.left;
                reserved += t.reserved;
            }
        }
        if (outstanding + reserved != a.held) return "ABAL";
        if (q.amt > s.limit) return "ALIM";
        if (count >= pick(a.tier, 3, 5, 7, 10)) return "ACNT";
        if (outstanding + q.amt > purchaseCap(a)) return "ARSK";
        if (q.code == 2 && m.category < 3) return "AOPT";
        int expiry = firstExpiredDay(m.category);
        long fee = purchaseFee(m.category);
        long debit = q.amt + fee;
        if (a.free < debit) return "AFND";
        if (a.held + debit > MAX_BALANCE) return "ABAL";
        Tx t = insert("OP", fee);
        t.expiry = expiry;
        t.left = q.amt;
        t.reserved = fee;
        a.free -= debit;
        a.held += debit;
        r.include(q.amt, fee);
        r.net = -debit;
        return r.commit("AHLD");
    }

    private int firstExpiredDay(int category) {
        if (q.code == 1) return q.day + 1;
        int days = pick(category, 2, 3, 5, 7);
        switch (s.policy) {
            case 2 -> days = Math.min(3, days);
            case 3 -> days = Math.max(4, days);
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
        long fee = Math.max((q.amt * rate + 5000) / 10000, pick(s.policy, 5, 2, 10, 1));
        if (q.code == 2) fee += pick(s.policy, 25, 15, 40, 30);
        return Math.min(fee, pick(s.policy, 1800, 2400, 1200, 3000));
    }

    private String capture(Account a, Merchant m, Tx parent) {
        int waiting = 0;
        long due = 0, spent = 0;
        for (Tx t : s.rows) {
            if (!t.kind.equals("CA") || t.state.equals("RJ")) continue;
            if (t.state.equals("QU")) {
                waiting++;
                if (t.mc == q.mc) due += t.amt;
            } else if (!t.state.equals("PO")) {
                return "ABAL";
            }
            if (t.ac == q.ac && t.day == q.day) spent += t.amt;
        }
        if (waiting != s.pending || due != m.pending || spent != a.spend) return "ABAL";
        if (a.spend + q.amt > purchaseCap(a)) return "ADAY";

        // Rejected captures still used their allocation. Truncate the cumulative
        // entitlement only once, then remove the fees of all previous captures.
        long priorBase = 0, priorFee = 0;
        for (Tx child : s.rows) {
            if (child.kind.equals("CA") && child.ref == q.ref) {
                if (child.ac != q.ac || child.mc != q.mc) return "ABAL";
                priorBase += child.amt;
                priorFee += child.fee;
            }
        }
        if (parent.amt == 0 || priorBase + parent.left != parent.amt
                || priorFee + parent.reserved != parent.fee) return "ABAL";
        long fee = q.amt == parent.left ? parent.reserved
                : parent.fee * (priorBase + q.amt) / parent.amt - priorFee;
        if (!draw(parent, q.amt, fee)) return "ABAL";
        insert("QU", fee);
        m.pending += q.amt;
        s.pending++;
        a.spend += q.amt;
        r.include(q.amt, fee);
        return r.commit("ACAP");
    }

    private boolean draw(Tx parent, long principal, long fee) {
        Account a = s.accounts[parent.ac];
        if (parent.left <= 0 || parent.left > parent.amt || parent.reserved > parent.fee
                || a.held < parent.left + parent.reserved) return false;
        if (principal < 1 || principal > parent.left || fee < 0 || fee > parent.reserved
                || (principal == parent.left && fee != parent.reserved)) return false;
        a.held -= principal + fee;
        parent.left -= principal;
        parent.reserved -= fee;
        if (parent.left > 0) parent.state = "PT";
        else finish(parent, q.op.equals("CA") ? "CL" : q.op);
        return true;
    }

    private boolean release(Tx parent) {
        long principal = parent.left, fee = parent.reserved;
        if (!draw(parent, principal, fee)) return false;
        Account a = s.accounts[parent.ac];
        if (a.free + principal + fee > MAX_BALANCE) return false;
        a.free += principal + fee;
        r.include(principal, fee);
        r.net += principal + fee;
        return true;
    }

    private String expire() {
        for (Tx t : s.rows) {
            if (t.openHold() && q.day >= t.expiry) {
                if (s.accounts[t.ac].tier == 0) return "AACC";
                if (s.merchants[t.mc].category == 0) return "AMER";
                if (!release(t)) return "ABAL";
            }
        }
        for (Account a : s.accounts) r.audit += a.held;
        if (r.count == 0) return r.unchanged("ANIL");
        return r.commit("AEXP");
    }

    // Settlement
    private String settlement() {
        if (q.amt != 0) return "BARG";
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
                String error = rejectionReason(s.rows[q.ref]);
                if (error != null) return error;
            }
            case "RC" -> {
                if (q.ac != 0 || q.slot != 0 || q.ref != 0) return "BARG";
                if (q.code > 4) return "BOPT";
                if (s.merchants[q.mc].category == 0) return "BMER";
            }
            case "DY" -> {
                if (q.ac != 0 || q.mc != 0 || q.slot != 0 || q.ref != 0 || q.code != 0) {
                    return "BARG";
                }
            }
        }
        List<Integer> queue = new ArrayList<>();
        String error = checkSettlement(queue);
        if (error != null) return error;
        return switch (q.op) {
            case "BP" -> post(queue);
            case "RJ" -> rejectCapture(s.rows[q.ref]);
            case "RC" -> reconcile();
            default -> closeDay();
        };
    }

    private String rejectionReason(Tx t) {
        if (!t.kind.equals("CA")) return "BREF";
        if (t.ac != q.ac || t.mc != q.mc) return "BOWN";
        if (!t.state.equals("QU")) return "BDON";
        if (q.code == 1 && t.day != s.day) return "BAGE";
        if (q.code == 2 && t.day >= s.day) return "BAGE";
        if (q.code == 3) {
            for (Tx other : s.rows) {
                if (other.kind.equals("CA") && other.ref == t.ref && other.seq < t.seq
                        && other.day == t.day && other.amt == t.amt
                        && (other.state.equals("QU") || other.state.equals("PO"))) return null;
            }
            return "BTWN";
        }
        return null;
    }

    // Freeze the pending keys and check both the queue and the books before
    // posting any prefix. An interruption leaves the first unposted key live.
    private String checkSettlement(List<Integer> queue) {
        Tx[] history = new Tx[SLOTS + 1];
        int posted = 0, settled = 0;
        for (int key = 1; key <= SLOTS; key++) {
            Tx t = s.rows[key];
            if (!t.kind.equals("CA")) continue;
            Tx parent = s.rows[t.ref];
            if (!parent.kind.equals("AU") || parent.ac != t.ac || parent.mc != t.mc
                    || t.seq <= parent.seq || t.seq > s.step || t.day < parent.day
                    || t.day > s.day || t.day >= parent.expiry) return "BSRC";
            if (t.state.equals("QU")) {
                if (t.endStep != 0 || t.ordinal != 0 || t.endDay != 0
                        || t.endSer != 0 || t.endCode != 0) return "BORD";
                queue.add(key);
            } else if (t.state.equals("PO") || t.state.equals("RJ")) {
                if (t.ordinal < 1 || t.ordinal > SLOTS || history[t.ordinal] != null) return "BORD";
                history[t.ordinal] = t;
                if (t.state.equals("PO")) posted++;
                settled++;
            } else {
                return "BQUE";
            }
        }
        if (queue.size() != s.pending || posted != s.posted || settled != s.ordinal) return "BQUE";
        Tx prior = null;
        for (int i = 1; i <= settled; i++) {
            Tx t = history[i];
            if (t == null || t.endStep <= t.seq || t.endStep > s.step || t.endSer == 0
                    || t.endDay < t.day || t.endDay > s.day) return "BORD";
            if (prior != null) {
                if (t.endStep < prior.endStep || t.endDay < prior.endDay) return "BORD";
                if (t.endStep == prior.endStep && (!prior.state.equals("PO") || !t.state.equals("PO")
                        || t.endDay != prior.endDay || t.endSer != prior.endSer)) return "BORD";
            }
            prior = t;
        }
        if (s.stop != 0 && (queue.isEmpty() || queue.get(0) != s.stop)) return "BCHK";
        if (q.op.equals("BP") && q.mode == 'F' && !queue.contains(q.slot)) return "BSTP";
        for (int key = 1; key <= SLOTS; key++) {
            Tx t = s.rows[key];
            if (t.kind.equals("AU") && (s.accounts[t.ac].tier == 0 || s.merchants[t.mc].category == 0
                    || t.day < 1 || t.day > s.day || t.seq > s.step || t.amt == 0
                    || allocation(key) == null)) return "BSRC";
            if (t.matches("CA", "PO") && claims(key) == null) return "BADJ";
            if ((t.kind.equals("RF") || t.kind.equals("DS"))
                    && !s.rows[t.ref].matches("CA", "PO")) return "BADJ";
        }
        for (int mc = 1; mc <= MERCHANTS; mc++) {
            if (!merchantBalances(mc)) return "BLED";
        }
        return null;
    }

    private String post(List<Integer> queue) {
        if (queue.isEmpty()) return r.unchanged("BEMP");
        for (int key : queue) {
            if (q.mode == 'F' && key == q.slot) {
                s.stop = key;
                r.flag = 'I';
                return "BINT";
            }
            if (!retire(s.rows[key], false)) return "BQUE";
        }
        if (q.mode == 'R') {
            s.stop = 0;
            return r.commit("BRES");
        }
        return r.commit("BPOS");
    }

    private boolean retire(Tx t, boolean rejected) {
        Merchant m = s.merchants[t.mc];
        if (!t.matches("CA", "QU") || s.pending == 0 || s.ordinal >= SLOTS
                || m.pending < t.amt) return false;
        m.pending -= t.amt;
        s.pending--;
        t.ordinal = ++s.ordinal;
        finish(t, rejected ? "RJ" : "PO");
        r.include(t.amt, t.fee);
        if (rejected) {
            r.audit = m.pending;
        } else {
            s.posted++;
            m.items++;
            m.gross += t.amt;
            m.book += t.amt;
            m.pay += t.amt;
            m.sales += t.amt;
            r.net += t.amt;
            if (t.day < s.day) r.audit += t.amt;
        }
        return true;
    }

    private String rejectCapture(Tx t) {
        if (!walletBalances(q.ac)) return "BWAL";
        Account a = s.accounts[q.ac];
        long credit = t.amt + t.fee;
        if (a.free + credit > MAX_BALANCE || (t.day == s.day && a.spend < t.amt)) return "BWAL";
        if (!retire(t, true)) return "BQUE";
        a.free += credit;
        if (t.day == s.day) a.spend -= t.amt;
        r.net = credit;
        return r.commit("BREJ");
    }

    private String reconcile() {
        if (q.code == 1) {
            dailyTotals(q.mc);
            return r.unchanged("BREC");
        }
        for (Tx t : s.rows) {
            if (t.mc != q.mc) continue;
            if (q.code == 0 && t.matches("CA", "PO")) {
                r.include(t.amt, t.fee);
            } else if (q.code == 2 && t.matches("CA", "QU")) {
                r.include(t.amt, t.fee);
                if (t.day < s.day) r.audit += t.amt;
            } else if (q.code == 3 && t.matches("CA", "RJ")) {
                r.include(t.amt, t.fee);
                if (t.day == t.endDay) r.audit += t.amt;
            } else if (q.code == 4 && t.matches("DS", "OP")) {
                r.include(t.amt, 0);
                if (t.day < s.day) r.audit += t.amt;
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

    private void dailyTotals(int selected) {
        long returns = 0;
        for (int mc = 1; mc <= MERCHANTS; mc++) {
            if (selected != 0 && mc != selected) continue;
            Merchant m = s.merchants[mc];
            r.count += m.items;
            r.base += m.sales;
            returns += m.returns;
        }
        r.net = r.base - returns;
        for (Tx t : s.rows) {
            if (t.matches("CA", "PO") && t.endDay == s.day
                    && (selected == 0 || selected == t.mc)) {
                r.fees += t.fee;
                if (q.op.equals("RC") && t.day < s.day) r.audit += t.amt;
            }
        }
    }

    private String closeDay() {
        for (int ac = 1; ac <= ACCOUNTS; ac++) {
            if (!walletBalances(ac)) return "BWAL";
        }
        dailyTotals(0);
        for (Merchant m : s.merchants) {
            r.audit += m.pending;
            m.clearDay();
        }
        for (Account a : s.accounts) a.clearDay();
        s.day = q.day;
        return r.commit("BDAY");
    }

    // Balances used for settlement and adjustment controls are rebuilt from
    // creation dates for spend, posting dates for sales and credit dates for returns.
    private boolean walletBalances(int ac) {
        if (checkFundingLedger(ac) < 0) return false;
        long held = 0, spent = 0;
        for (Tx t : s.rows) {
            if (t.ac != ac) continue;
            if (t.openHold()) held += t.left + t.reserved;
            if (t.kind.equals("CA") && t.day == s.day && !t.state.equals("RJ")) spent += t.amt;
        }
        Account a = s.accounts[ac];
        return a.held == held && a.spend == spent;
    }

    private boolean merchantBalances(int mc) {
        int items = 0;
        long pending = 0, gross = 0, back = 0, open = 0, sales = 0, returns = 0;
        for (Tx t : s.rows) {
            if (t.mc != mc) continue;
            if (t.matches("CA", "QU")) {
                pending += t.amt;
            } else if (t.matches("CA", "PO")) {
                gross += t.amt;
                back += t.back;
                open += t.open;
                if (t.endDay == s.day) {
                    items++;
                    sales += t.amt;
                }
            } else if ((t.kind.equals("RF") && t.day == s.day)
                    || (t.matches("DS", "AC") && t.endDay == s.day)) {
                returns += t.amt;
            }
        }
        Merchant m = s.merchants[mc];
        return m.pending == pending && m.gross == gross && m.back == back
                && m.book == gross - back && m.pay == gross - back - open
                && m.items == items && m.sales == sales && m.returns == returns;
    }

    // Aftercare
    private record Movement(long principal, long fee) { }
    private record Claims(long available, int openCount, boolean conflict) { }

    // This reconstructs the balance at release even after the parent has been
    // zeroed. The last draw is selected by creation step, independent of slot order.
    private Movement allocation(int key) {
        if (key < 1 || key > SLOTS) return null;
        Tx parent = s.rows[key];
        if (!parent.kind.equals("AU") || parent.ref != 0 || parent.seq == 0) return null;
        long principal = parent.amt, fee = parent.fee;
        int lastDraw = 0;
        for (Tx t : s.rows) {
            if (!t.kind.equals("CA") || t.ref != key) continue;
            if (t.ac != parent.ac || t.mc != parent.mc || t.seq <= parent.seq || t.seq > s.step
                    || t.day < parent.day || t.day >= parent.expiry || t.amt == 0
                    || t.amt > principal || t.fee > fee) return null;
            principal -= t.amt;
            fee -= t.fee;
            lastDraw = Math.max(lastDraw, t.seq);
        }
        switch (parent.state) {
            case "OP", "PT" -> {
                if (principal <= 0 || principal != parent.left || fee != parent.reserved
                        || parent.endStep != 0 || (lastDraw == 0) != parent.state.equals("OP")) {
                    return null;
                }
            }
            case "CL" -> {
                if (principal != 0 || fee != 0 || lastDraw != parent.endStep) return null;
            }
            case "VO", "EX" -> {
                if (principal <= 0 || lastDraw >= parent.endStep
                        || parent.endStep <= parent.seq || parent.endStep > s.step) return null;
            }
            default -> { return null; }
        }
        return new Movement(principal, fee);
    }

    private Claims claims(int saleKey) {
        Tx sale = s.rows[saleKey];
        long realized = 0, disputed = 0;
        int openCount = 0;
        boolean conflict = false;
        for (Tx t : s.rows) {
            if (!t.exists() || t.ref != saleKey) continue;
            if (t.ac != sale.ac || t.mc != sale.mc || t.day < sale.endDay || t.day > s.day
                    || t.seq <= sale.endStep || t.seq > s.step || t.amt == 0
                    || t.amt > sale.amt || t.fee != 0) return null;
            if (t.kind.equals("RF")) {
                if (!t.state.equals("OK") || t.endStep != 0) return null;
                realized += t.amt;
            } else if (t.kind.equals("DS")) {
                if (t.state.equals("OP")) {
                    if (t.endStep != 0 || t.endDay != 0) return null;
                    openCount++;
                    disputed += t.amt;
                    if (t.code == q.code) conflict = true;
                } else {
                    if (t.endStep <= t.seq || t.endStep > s.step
                            || t.endDay < t.day || t.endDay > s.day) return null;
                    if (t.state.equals("AC")) realized += t.amt;
                    else if (t.state.equals("MC")) {
                        if (t.code == q.code) conflict = true;
                    } else return null;
                }
            } else return null;
        }
        if (realized != sale.back || disputed != sale.open || realized + disputed > sale.amt) {
            return null;
        }
        return new Claims(sale.amt - realized - disputed, openCount, conflict);
    }

    private String aftercare() {
        if (q.ac == 0) return "DARG";
        boolean resolve = q.op.equals("RV");
        if (q.op.equals("ST")) {
            if (q.mc != 0 || q.slot != 0 || q.ref != 0 || q.amt != 0) return "DARG";
            if (q.code > 3) return "DOPT";
        } else if (resolve) {
            if (q.slot != 0 || q.amt != 0) return "DARG";
            if (q.code != 1 && q.code != 2) return "DOPT";
        } else {
            if (q.slot == 0 || q.amt == 0) return "DARG";
            if (q.code > 2) return "DOPT";
        }
        if (s.accounts[q.ac].tier == 0) return "DACC";
        if (q.op.equals("ST")) {
            if (!walletBalances(q.ac)) return "DLED";
            return statement();
        }
        if (q.mc == 0 || q.ref == 0) return "DARG";
        Merchant m = s.merchants[q.mc];
        if (m.category == 0) return "DMRC";
        if (q.slot > 0 && s.rows[q.slot].exists()) return "DUSE";

        Tx source = s.rows[q.ref];
        int saleKey = q.ref;
        if (resolve) {
            if (!source.kind.equals("DS")) return "DREF";
            if (source.ac != q.ac || source.mc != q.mc) return "DOWN";
            if (!source.state.equals("OP")) return "DONE";
            saleKey = source.ref;
        }
        Tx sale = s.rows[saleKey];
        if (!sale.kind.equals("CA")) return "DREF";
        if (sale.ac != q.ac || sale.mc != q.mc) return "DOWN";
        if (!sale.state.equals("PO")) return "DPOS";
        if (sale.ordinal == 0 || sale.ordinal > s.ordinal || sale.endStep <= sale.seq
                || sale.endStep > s.step || sale.endDay < sale.day || sale.endDay > s.day) {
            return "DLED";
        }
        Tx parent = s.rows[sale.ref];
        if (!parent.kind.equals("AU") || parent.ac != q.ac) return "DLED";
        if (parent.mc != q.mc) return "DOWN";
        if (allocation(sale.ref) == null || !walletBalances(q.ac) || !merchantBalances(q.mc)) {
            return "DLED";
        }
        Claims prior = claims(saleKey);
        if (prior == null) return "DLED";
        // Later business rejections retain the verified balance in the audit.
        r.audit = prior.available;
        if (resolve) return resolveClaim(source, sale, m, prior);
        return fileAdjustment(sale, m, prior);
    }

    private String fileAdjustment(Tx sale, Merchant m, Claims prior) {
        boolean dispute = q.op.equals("DS");
        int days = pick(sale.policy, 14, 21, 30, 45);
        if (m.category == 3) days += 7;
        if (m.category == 4) days -= 7;
        if (dispute) days += 14;
        if (q.code == 1) days = dispute ? 7 : 1;
        if (q.code == 2) days += 14;
        if (s.day - sale.endDay > days) return "DTIM";

        if (dispute) {
            if (prior.conflict) return "DCON";
            if (prior.openCount > 0 && (s.policy == 1 || m.category == 4 || q.code == 1)) {
                return "DCON";
            }
        } else if (q.code == 1 && prior.openCount > 0) {
            return "DCON";
        }
        if (q.amt > prior.available || q.amt > m.pay) return "DAMT";
        if (q.code == 1 && q.amt != (dispute ? sale.amt : prior.available)) return "DFUL";

        insert(dispute ? "OP" : "OK", 0);
        r.include(q.amt, 0);
        m.pay -= q.amt;
        r.audit -= q.amt;
        if (dispute) {
            sale.open += q.amt;
            return r.commit("DOPN");
        }
        if (!credit(sale, m, prior)) return "DLED";
        return r.commit("DRFD");
    }

    private String resolveClaim(Tx claim, Tx sale, Merchant m, Claims prior) {
        if (q.code == 2) {
            int days = pick(claim.policy, 5, 7, 14, 14);
            if (m.category == 3) days += 3;
            if (s.day - claim.day > days) return "DLAT";
        }
        if (claim.amt > sale.open || m.pay + claim.amt > m.book) return "DLED";
        r.include(claim.amt, 0);
        sale.open -= claim.amt;
        if (q.code == 1) {
            finish(claim, "AC");
            if (!credit(sale, m, prior)) return "DLED";
            return r.commit("DCRD");
        }
        finish(claim, "MC");
        m.pay += claim.amt;
        r.audit += claim.amt;
        return r.commit("DREL");
    }

    private boolean credit(Tx sale, Merchant m, Claims prior) {
        Account a = s.accounts[q.ac];
        if (m.pay + r.base > m.book || sale.open + sale.back + r.base > sale.amt
                || a.free + r.base > MAX_BALANCE || m.back + r.base > MAX_BALANCE
                || m.returns + r.base > MAX_BALANCE) {
            r.audit = prior.available;
            return false;
        }
        m.book -= r.base;
        sale.back += r.base;
        m.back += r.base;
        m.returns += r.base;
        a.free += r.base;
        r.net = r.base;
        return true;
    }

    // Statements merge creations and terminal events. A capture can be created
    // in the same step as its authorization closes, with creation counted first.
    private record Event(int step, int day, int slot, boolean closing) { }

    private String statement() {
        List<Event> events = new ArrayList<>();
        for (int key = 1; key <= SLOTS; key++) {
            Tx t = s.rows[key];
            if (!t.forAccount(q.ac)) continue;
            if (t.seq == 0 || t.seq > s.step || t.day == 0 || t.day > s.day) return "DLED";
            events.add(new Event(t.seq, t.day, key, false));
            if (t.endStep != 0) {
                if (t.endStep <= t.seq || t.endStep > s.step
                        || t.endDay < t.day || t.endDay > s.day) return "DLED";
                events.add(new Event(t.endStep, t.endDay, key, true));
            }
        }
        events.sort(Comparator.comparingInt(Event::step)
                .thenComparingInt(event -> event.closing ? 1 : 0).thenComparingInt(Event::slot));
        int firstDay = switch (q.code) {
            case 1 -> s.day;
            case 2 -> s.day - 6;
            case 3 -> s.day - 29;
            default -> 1;
        };
        int lastDay = 0;
        long lifeNet = 0, lifeLow = 0, periodHigh = 0, worstDrop = 0;
        for (Event event : events) {
            if (event.day < lastDay) return "DLED";
            lastDay = event.day;
            Movement change = movement(event);
            if (change == null) return "DLED";
            lifeNet += change.principal - change.fee;
            lifeLow = Math.min(lifeLow, lifeNet);
            if (event.day >= firstDay) {
                r.include(change.principal, change.fee);
                r.net = r.base - r.fees;
                periodHigh = Math.max(periodHigh, r.net);
                worstDrop = Math.max(worstDrop, periodHigh - r.net);
            }
        }
        long opening = s.accounts[q.ac].free - lifeNet;
        if (opening < 10000 || opening > 300000 || opening + lifeLow < 0) return "DLED";
        r.audit = worstDrop;
        return r.unchanged("DSTT");
    }

    private Movement movement(Event event) {
        Tx t = s.rows[event.slot];
        if (!event.closing) {
            return switch (t.kind) {
                case "LD" -> new Movement(t.amt, t.fee);
                case "WD", "AU" -> new Movement(-t.amt, t.fee);
                case "TR" -> t.ac == q.ac ? new Movement(-t.amt, t.fee) : new Movement(t.amt, 0);
                case "RF" -> new Movement(t.amt, 0);
                case "CA", "DS" -> new Movement(0, 0);
                default -> null;
            };
        }
        if (t.matches("AU", "VO") || t.matches("AU", "EX")) {
            Movement balance = allocation(event.slot);
            return balance == null ? null : new Movement(balance.principal, -balance.fee);
        }
        if (t.matches("CA", "RJ")) return new Movement(t.amt, -t.fee);
        if (t.matches("DS", "AC")) return new Movement(t.amt, 0);
        if (t.matches("AU", "CL") || t.matches("CA", "PO") || t.matches("DS", "MC")) {
            return new Movement(0, 0);
        }
        return null;
    }
}
