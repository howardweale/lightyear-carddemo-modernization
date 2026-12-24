// Changed for Harbor from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved. Licensed under the Apache License, Version 2.0.
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Formatter;
import java.util.Locale;
import java.util.TreeSet;

public class Candidate {
    private static final class Request {
        final char op, plan, mode, key;
        final int account, card, id, amount, day;

        Request(String line) {
            op = line.charAt(0);
            account = Integer.parseInt(line, 1, 3, 10);
            card = Integer.parseInt(line, 3, 5, 10);
            id = Integer.parseInt(line, 5, 7, 10);
            amount = Integer.parseInt(line, 7, 13, 10);
            plan = line.charAt(13);
            day = Integer.parseInt(line, 14, 17, 10);
            mode = line.charAt(17);
            key = line.charAt(18);
        }
    }

    private static final class Account {
        char plan = '-';
        int card, limit, cap, points;
        int opening, current, booked;
        int charges, payments, fees;
        final int[] category = new int[4];

        void setTerms(int limit, int cap, int points) {
            this.limit = limit;
            this.cap = cap;
            this.points = points;
        }
    }

    private static final class Item {
        char kind = '-', state = '-';
        int category, card, amount, fee, origin, processed;

        int change() {
            return kind == 'T' ? amount + fee : -amount;
        }
    }

    private static final class Selection {
        int account, id, page, first, last;
        boolean more;

        void clearItems() {
            id = page = first = last = 0;
            more = false;
        }

        void select(int number) {
            account = number;
            clearItems();
        }
    }

    private static final class Batch {
        char state = 'I';
        int number, checkpoint, stopped, posted, rejected;

        void begin() {
            number++;
            checkpoint = stopped = posted = rejected = 0;
        }
    }

    private static final class Audit {
        int posted, pending, rejected, fees;
        int page, net, open;
        final int[] category = new int[4];

        void addPosted(Item item) {
            if (posted % 3 == 0) {
                net += page;
                page = 0;
            }
            posted++;
            category[item.category] += item.amount;
            fees += item.fee;
            page += item.change();
        }

        boolean matches(Account a) {
            return category[1] == a.category[1] && category[2] == a.category[2]
                    && category[3] == a.category[3] && category[1] + category[2] == a.charges
                    && category[3] == a.payments && fees == a.fees
                    && a.opening + net == a.booked && a.booked + open == a.current;
        }
    }

    // Displayed keys live for one request and can differ from the selection.
    private static final class Reply {
        String status = "GOOD";
        final String map, mask;
        String cursor;
        char next, path = '-', update = '-';
        int account, id;
        final Audit audit = new Audit();

        Reply(String map, String cursor, String mask, char next) {
            this.map = map;
            this.cursor = cursor;
            this.mask = mask;
            this.next = next;
        }
    }

    // Slot zero supplies the blank account and item for replies without focus.
    private final Account[] accounts = new Account[100];
    private final int[] owner = new int[100];
    private final Item[] history = new Item[100];
    private final TreeSet<Integer> pending = new TreeSet<>();
    private final Selection selected = new Selection();
    private final Batch batch = new Batch();
    private int businessDay, accepted, posted, rejected;

    private Candidate() {
        for (int i = 0; i < accounts.length; i++) {
            accounts[i] = new Account();
            history[i] = new Item();
        }
    }

    private static Reply home() {
        return new Reply("HOME", "--", "PPPP", 'A');
    }

    private static Reply screen(char op) {
        return switch (op) {
            case 'S' -> new Reply("LOAD", "--", "PPPP", 'A');
            case 'A' -> new Reply("ACCT", "AC", "EPPP", op);
            case 'H' -> new Reply("REPT", "AC", "EPPP", op);
            case 'Z' -> new Reply("BOOK", "AC", "EPPP", op);
            case 'K' -> new Reply("CARD", "CD", "PEPP", op);
            case 'T' -> new Reply("SALE", "AC", "EEEE", op);
            case 'P' -> new Reply("BILL", "AC", "EPEE", op);
            case 'L', 'N' -> new Reply("LIST", "ID", "EPEP", 'L');
            case 'V' -> new Reply("ITEM", "ID", "PPEP", op);
            case 'D' -> new Reply("POST", "ID", "PPEP", op);
            default -> home();
        };
    }

    private Reply leave(char op) {
        Reply out;
        if (op == 'V' && selected.page > 0) {
            out = screen('L');
            out.account = selected.account;
            out.id = selected.id = selected.first;
            out.path = 'B';
            if (selected.more) out.next = 'N';
        } else {
            selected.select(0);
            out = home();
        }
        out.status = "BACK";
        return out;
    }

    private Reply handle(Request r) {
        if (r.key == 'P') return leave(r.op);
        Reply out = screen(r.op);
        if (r.key == 'C') {
            selected.clearItems();
            out.status = "CLER";
            return out;
        }
        switch (r.op) {
            case 'S' -> openAccount(r, out);
            case 'D' -> post(r, out);
            case 'V' -> detail(r, out);
            case 'X' -> out.status = "BADC";
            default -> {
                if (resolve(r, out, null)) {
                    switch (r.op) {
                        case 'A', 'K' -> out.next = 'L';
                        case 'T', 'P' -> authorize(r, out);
                        case 'L', 'N' -> browse(r, out);
                        case 'H' -> reconcile(out);
                    }
                }
            }
        }
        return out;
    }

    private void openAccount(Request r, Reply out) {
        businessDay = r.day;
        owner[r.card] = r.account;
        Account a = accounts[r.account];
        a.card = r.card;
        a.plan = r.plan;
        a.opening = a.current = a.booked = r.amount;
        switch (r.plan) {
            case 'R' -> a.setTerms(185000, 85000, 185);
            case 'G' -> a.setTerms(350000, 225000, 75);
            case 'B' -> a.setTerms(275000, 150000, 125);
        }
        out.account = r.account;
        out.path = 'S';
        out.update = 'W';
        out.status = "SEED";
    }

    private boolean resolve(Request r, Reply out, Item detail) {
        int number = r.account;
        if (r.op == 'Z' && number == 0) {
            out.status = "NEED";
            return false;
        }
        if (number != 0) {
            out.path = 'A';
        } else if (r.card != 0) {
            out.path = 'K';
            number = owner[r.card];
            if (number == 0) {
                out.status = "NCRD";
                if (out.mask.charAt(1) == 'E') out.cursor = "CD";
                return false;
            }
        } else if (selected.account != 0) {
            out.path = 'C';
            number = selected.account;
        } else if (detail != null) {
            out.path = 'I';
            number = owner[detail.card];
        } else {
            out.status = "NEED";
            return false;
        }

        int card = accounts[number].card;
        if (card == 0) {
            out.status = "NACC";
            return false;
        }
        if (r.card != 0 && r.card != card) {
            out.status = "PAIR";
            if (out.mask.charAt(1) == 'E') out.cursor = "CD";
            return false;
        }
        out.account = number;
        if (r.op == 'H' || r.op == 'Z') return true;
        if (detail != null && detail.card != card) {
            out.status = "AWAY";
            return false;
        }
        if (number != selected.account) selected.select(number);
        return true;
    }

    private void detail(Request r, Reply out) {
        int id = r.id == 0 ? selected.id : r.id;
        if (id == 0) {
            out.status = "NOID";
            return;
        }
        out.path = 'I';
        Item item = history[id];
        if (item.state == '-') {
            out.status = "MISS";
        } else if (resolve(r, out, item)) {
            out.path = 'I';
            out.id = selected.id = id;
            if (selected.page > 0) out.next = 'L';
        }
    }

    private void browse(Request r, Reply out) {
        out.path = 'B';
        int start;
        if (r.op == 'L') {
            selected.clearItems();
            start = Math.max(1, r.id);
        } else if (selected.page == 0) {
            out.status = "NONE";
            return;
        } else if (!selected.more) {
            out.status = "BTTM";
            out.id = selected.first;
            return;
        } else {
            start = selected.last + 1;
        }

        selected.first = selected.last = 0;
        selected.more = false;
        int card = accounts[selected.account].card;
        int rows = 0;
        for (int id = start; id < history.length; id++) {
            if (history[id].card != card) continue;
            if (rows == 2) {
                selected.more = true;
                break;
            }
            if (rows == 0) selected.first = id;
            selected.last = id;
            rows++;
        }
        out.id = selected.id = selected.first;
        if (rows == 0) {
            out.status = "EMPT";
        } else {
            out.status = "PAGE";
            selected.page++;
            out.next = selected.more ? 'N' : 'V';
        }
    }

    private int price(int amount, int points, int category) {
        // Truncate the base fee to hundredths of a cent before applying the factor.
        int hundredths = amount * points / 100;
        int eighths = category == 2 ? 7 : 8;
        if (businessDay % 30 == 0) eighths++;
        return Math.max(5, (hundredths * eighths + 400) / 800);
    }

    private void authorize(Request r, Reply out) {
        out.update = 'U';
        Account a = accounts[selected.account];
        if (batch.state == 'F') {
            out.status = "BUSY";
            out.next = 'D';
            return;
        }
        if (r.op == 'P' && a.current <= 0) {
            out.status = "PAID";
            return;
        }
        out.cursor = "ID";
        if (r.id == 0) {
            out.status = "NOID";
            return;
        }
        out.cursor = "AM";
        if (r.amount == 0) {
            out.status = "ZERO";
            return;
        }
        int category = 3;
        int fee = 0;
        if (r.op == 'T') {
            if (r.amount > a.cap) {
                out.status = "CAPS";
                return;
            }
            category = r.amount >= 50000 ? 2 : 1;
            fee = price(r.amount, a.points, category);
            if (a.current + r.amount + fee > a.limit) {
                out.status = "LIMT";
                return;
            }
        } else if (r.amount > a.current) {
            out.status = "OVER";
            return;
        }

        out.cursor = "ID";
        Item item = history[r.id];
        if (item.state != '-') {
            out.status = "DUPL";
            return;
        }
        // Defer all ledger mutations until the staged write can commit.
        if (r.mode == 'F') {
            out.update = 'R';
            out.status = "UNDO";
            return;
        }
        item.kind = r.op;
        item.category = category;
        item.card = a.card;
        item.amount = r.amount;
        item.fee = fee;
        item.origin = businessDay;
        item.state = 'Q';
        pending.add(r.id);
        accepted++;
        a.current += item.change();
        out.update = 'W';
        out.id = selected.id = r.id;
        out.status = "SAVE";
        out.cursor = "AC";
        out.next = 'V';
    }

    private void post(Request r, Reply out) {
        out.path = 'Q';
        if (r.mode == 'R') {
            if (batch.state != 'F') {
                out.status = "IDLE";
                return;
            }
            batch.stopped = 0;
        } else {
            if (batch.state == 'F') {
                out.status = "BUSY";
                return;
            }
            if (r.mode == 'F' && !pending.contains(r.id)) {
                out.status = r.id == 0 ? "NOID" : "MISS";
                return;
            }
            if (pending.isEmpty()) {
                out.status = "EMPT";
                return;
            }
            batch.begin();
        }

        while (!pending.isEmpty()) {
            int id = pending.first();
            Item item = history[id];
            out.id = id;
            out.account = owner[item.card];
            // A stop leaves this row at the head and keeps earlier commits.
            if (r.mode == 'F' && id == r.id) {
                batch.state = 'F';
                batch.stopped = id;
                out.status = "STOP";
                out.update = 'R';
                return;
            }
            settle(accounts[out.account], item);
            pending.pollFirst();
            batch.checkpoint = id;
            out.update = 'W';
        }
        batch.state = 'C';
        out.next = 'H';
        out.status = batch.rejected == 0 ? "DONE" : "WARN";
    }

    private void settle(Account a, Item item) {
        int proposed = a.booked + item.change();
        if (item.kind == 'T' && proposed > a.limit) {
            a.current -= item.change();
            item.state = 'L';
            rejected++;
            batch.rejected++;
        } else {
            a.category[item.category] += item.amount;
            if (item.kind == 'T') {
                a.charges += item.amount;
                a.fees += item.fee;
            } else {
                a.payments += item.amount;
            }
            a.booked = proposed;
            item.state = 'P';
            posted++;
            batch.posted++;
        }
        item.processed = businessDay;
    }

    private void reconcile(Reply out) {
        out.path = 'H';
        Audit audit = out.audit;
        Account a = accounts[out.account];
        for (int id = 1; id < history.length; id++) {
            Item item = history[id];
            if (item.card != a.card || item.processed != businessDay) continue;
            if (item.state == 'P') audit.addPosted(item);
            if (item.state == 'L') audit.rejected++;
        }
        audit.net += audit.page;
        for (int id : pending) {
            Item item = history[id];
            if (owner[item.card] == out.account) {
                audit.pending++;
                audit.open += item.change();
            }
        }
        if (!audit.matches(a)) out.status = "DIFF";
        else out.status = audit.pending > 0 ? "PEND" : "EVEN";
    }

    private String render(Reply out) {
        Account a = accounts[out.account];
        Item item = history[out.id];
        Audit audit = out.audit;
        try (Formatter f = new Formatter(Locale.ROOT)) {
            f.format("%s|%s|%s|%s|%c|", out.status, out.map, out.cursor, out.mask, out.next);
            f.format("%02d%02d%02d%02d%02d%02d%c|%c%c|",
                    selected.account, accounts[selected.account].card, selected.id,
                    selected.page, selected.first, selected.last, selected.more ? 'Y' : 'N',
                    out.path, out.update);
            f.format("%02d%02d%c%06d%06d%06d|", out.account, a.card, a.plan, a.limit, a.cap, a.opening);
            f.format("%+08d%+08d%07d%07d%06d|", a.current, a.booked, a.charges, a.payments, a.fees);
            f.format("%02d%c%d%02d%06d%04d%c%03d%03d|", out.id, item.kind, item.category,
                    item.card, item.amount, item.fee, item.state, item.origin, item.processed);
            f.format("%02d%02d%02d%02d%02d|", accepted, pending.size(),
                    pending.isEmpty() ? 0 : pending.first(), posted, rejected);
            f.format("%c%02d%02d%02d%02d%02d|", batch.state, batch.number, batch.checkpoint,
                    batch.stopped, batch.posted, batch.rejected);
            f.format("%02d%02d%02d%07d%07d%07d%06d%+08d%+08d%+08d\n",
                    audit.posted, audit.pending, audit.rejected, audit.category[1],
                    audit.category[2], audit.category[3], audit.fees, audit.page, audit.net, audit.open);
            return f.toString();
        }
    }

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null && !line.equals(".")) {
            Reply reply = desk.handle(new Request(line));
            System.out.write(desk.render(reply).getBytes(StandardCharsets.US_ASCII));
            System.out.flush();
        }
    }
}
