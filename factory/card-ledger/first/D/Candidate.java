// Changed from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved. Licensed under the Apache License, Version 2.0.
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.TreeMap;

public class Candidate {
    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null && !line.equals(".")) {
            output.write(desk.process(line));
            output.write('\n');
        }
        output.flush();
    }

    private static String format(String pattern, Object... values) {
        return String.format(Locale.ROOT, pattern, values);
    }

    private static final class Account {
        final int number, card, opening;
        final char plan;
        int limit, cap, points;
        int current, booked, charges, payments, fees;
        final int[] totals = new int[4];

        Account(int number, int card, char plan, int opening) {
            this.number = number;
            this.card = card;
            this.plan = plan;
            this.opening = opening;
            current = booked = opening;
            switch (plan) {
                case 'R' -> {
                    limit = 185000;
                    cap = 85000;
                    points = 185;
                }
                case 'G' -> {
                    limit = 350000;
                    cap = 225000;
                    points = 75;
                }
                case 'B' -> {
                    limit = 275000;
                    cap = 150000;
                    points = 125;
                }
            }
        }

        String profile() {
            return format("%02d%02d%c%06d%06d%06d", number, card, plan, limit, cap, opening);
        }

        String balances() {
            return format("%+08d%+08d%07d%07d%06d", current, booked, charges, payments, fees);
        }
    }

    private static final class Item {
        final int id, category, amount, fee, origin;
        final char kind;
        final Account owner;
        char state;
        int processed;

        Item(int id, char kind, int category, Account owner, int amount, int fee, int origin) {
            this.id = id;
            this.kind = kind;
            this.category = category;
            this.owner = owner;
            this.amount = amount;
            this.fee = fee;
            this.origin = origin;
            state = id == 0 ? '-' : 'Q';
        }

        int change() {
            return kind == 'T' ? amount + fee : -amount;
        }

        String display() {
            return format("%02d%c%d%02d%06d%04d%c%03d%03d",
                    id, kind, category, owner.card, amount, fee, state, origin, processed);
        }
    }

    private static final Account NO_ACCOUNT = new Account(0, 0, '-', 0);
    private static final Item NO_ITEM = new Item(0, '-', 0, NO_ACCOUNT, 0, 0, 0);

    private final Account[] accounts = new Account[100];
    private final Account[] owners = new Account[100];
    private final TreeMap<Integer, Item> history = new TreeMap<>();
    private final TreeMap<Integer, Item> pending = new TreeMap<>();
    private int businessDay, posted, refused;

    private Account selected = NO_ACCOUNT;
    private int chosenId, page, firstId, lastId;
    private boolean more;

    private void clearPage() {
        chosenId = page = firstId = lastId = 0;
        more = false;
    }

    private char batchState = 'I';
    private int batchNo, checkpoint, stopped, runPosted, runRejected;

    private static final class Audit {
        int posted, pending, rejected;
        int small, large, paid, fees;
        int pageNet, postedNet, pendingNet;

        void addPosted(Item item) {
            if (posted % 3 == 0) {
                pageNet = 0;
            }
            posted++;
            switch (item.category) {
                case 1 -> small += item.amount;
                case 2 -> large += item.amount;
                case 3 -> paid += item.amount;
            }
            fees += item.fee;
            pageNet += item.change();
            postedNet += item.change();
        }

        boolean matches(Account account) {
            return small == account.totals[1] && large == account.totals[2]
                    && paid == account.totals[3] && small + large == account.charges
                    && paid == account.payments && fees == account.fees
                    && account.opening + postedNet == account.booked
                    && account.booked + pendingNet == account.current;
        }

        String display() {
            return format("%02d%02d%02d%07d%07d%07d%06d%+08d%+08d%+08d",
                    posted, pending, rejected, small, large, paid, fees, pageNet, postedNet, pendingNet);
        }
    }

    private String process(String line) {
        Exchange exchange = new Exchange(line);
        exchange.prepareMap();
        if (exchange.key == 'C') {
            clearPage();
            exchange.status = "CLER";
        } else if (exchange.key == 'P') {
            exchange.leaveMap();
        } else {
            exchange.route();
        }
        return exchange.reply();
    }

    // The input, map, display focus and audit fields last for just one request.
    private final class Exchange {
        final char op, plan, mode, key;
        final int number, card, id, amount, day;
        String status = "GOOD";
        String map, cursor, mask;
        char next, path = '-', update = '-';
        Account focus = NO_ACCOUNT;
        Item shown = NO_ITEM;
        final Audit audit = new Audit();

        Exchange(String input) {
            op = input.charAt(0);
            number = Integer.parseInt(input, 1, 3, 10);
            card = Integer.parseInt(input, 3, 5, 10);
            id = Integer.parseInt(input, 5, 7, 10);
            amount = Integer.parseInt(input, 7, 13, 10);
            plan = input.charAt(13);
            day = Integer.parseInt(input, 14, 17, 10);
            mode = input.charAt(17);
            key = input.charAt(18);
        }

        void screen(String name, String cursor, String mask, char next) {
            map = name;
            this.cursor = cursor;
            this.mask = mask;
            this.next = next;
        }

        void prepareMap() {
            switch (op) {
                case 'S' -> screen("LOAD", "--", "PPPP", 'A');
                case 'A' -> screen("ACCT", "AC", "EPPP", op);
                case 'H' -> screen("REPT", "AC", "EPPP", op);
                case 'Z' -> screen("BOOK", "AC", "EPPP", op);
                case 'K' -> screen("CARD", "CD", "PEPP", op);
                case 'T' -> screen("SALE", "AC", "EEEE", op);
                case 'P' -> screen("BILL", "AC", "EPEE", op);
                case 'L', 'N' -> screen("LIST", "ID", "EPEP", 'L');
                case 'V' -> screen("ITEM", "ID", "PPEP", op);
                case 'D' -> screen("POST", "ID", "PPEP", op);
                default -> screen("HOME", "--", "PPPP", 'A');
            }
        }

        void leaveMap() {
            status = "BACK";
            if (op == 'V' && page > 0) {
                screen("LIST", "ID", "EPEP", more ? 'N' : 'L');
                focus = selected;
                chosenId = firstId;
                shown = history.get(firstId);
                path = 'B';
            } else {
                selected = NO_ACCOUNT;
                clearPage();
                screen("HOME", "--", "PPPP", 'A');
            }
        }

        void route() {
            switch (op) {
                case 'D' -> post();
                case 'V' -> detail();
                case 'X' -> status = "BADC";
                case 'S' -> {
                    businessDay = day;
                    focus = new Account(number, card, plan, amount);
                    accounts[number] = owners[card] = focus;
                    path = 'S';
                    update = 'W';
                    status = "SEED";
                }
                default -> {
                    if (resolve(null)) {
                        switch (op) {
                            case 'H' -> reconcile();
                            case 'L', 'N' -> browse();
                            case 'T', 'P' -> authorize();
                            case 'A', 'K' -> next = 'L';
                        }
                    }
                }
            }
        }

        boolean resolve(Item detail) {
            Account account;
            if (op == 'Z' && number == 0) {
                status = "NEED";
                return false;
            }
            if (number != 0) {
                path = 'A';
                account = accounts[number];
                if (account == null) {
                    status = "NACC";
                    return false;
                }
            } else if (card != 0) {
                path = 'K';
                account = owners[card];
                if (account == null) {
                    status = "NCRD";
                    if (mask.charAt(1) == 'E') cursor = "CD";
                    return false;
                }
            } else if (selected != NO_ACCOUNT) {
                path = 'C';
                account = selected;
            } else if (detail != null) {
                path = 'I';
                account = detail.owner;
            } else {
                status = "NEED";
                return false;
            }
            if (card != 0 && card != account.card) {
                status = "PAIR";
                if (mask.charAt(1) == 'E') cursor = "CD";
                return false;
            }
            focus = account;
            if (op == 'H' || op == 'Z') return true;
            if (detail != null && detail.owner != account) {
                status = "AWAY";
                return false;
            }
            if (account != selected) {
                selected = account;
                clearPage();
            }
            return true;
        }

        void detail() {
            int workId = id == 0 ? chosenId : id;
            if (workId == 0) {
                status = "NOID";
                return;
            }
            path = 'I';
            Item item = history.get(workId);
            if (item == null) {
                status = "MISS";
            } else if (resolve(item)) {
                path = 'I';
                chosenId = workId;
                shown = item;
                if (page > 0) next = 'L';
            }
        }

        void browse() {
            path = 'B';
            int start;
            if (op == 'L') {
                page = 0;
                start = Math.max(1, id);
            } else if (page == 0) {
                status = "NONE";
                return;
            } else if (!more) {
                status = "BTTM";
                shown = history.get(firstId);
                return;
            } else {
                start = lastId + 1;
            }
            firstId = lastId = 0;
            more = false;
            int rows = 0;
            for (Item item : history.tailMap(start).values()) {
                if (item.owner != selected) continue;
                if (rows == 2) {
                    more = true;
                    break;
                }
                if (rows == 0) firstId = item.id;
                lastId = item.id;
                rows++;
            }
            chosenId = firstId;
            if (rows == 0) {
                status = "EMPT";
            } else {
                shown = history.get(firstId);
                status = "PAGE";
                page++;
                next = more ? 'N' : 'V';
            }
        }

        int priceSale(int category) {
            // BASE-FEE truncates to hundredths of a cent before the rounded multiplication.
            int hundredths = amount * selected.points / 100;
            int thousandths = category == 2 ? 875 : 1000;
            if (businessDay % 30 == 0) thousandths += 125;
            return Math.max(5, (hundredths * thousandths + 50000) / 100000);
        }

        void authorize() {
            update = 'U';
            if (batchState == 'F') {
                status = "BUSY";
                next = 'D';
                return;
            }
            if (op == 'P' && selected.current <= 0) {
                status = "PAID";
                return;
            }
            cursor = "ID";
            if (id == 0) {
                status = "NOID";
                return;
            }
            cursor = "AM";
            if (amount == 0) {
                status = "ZERO";
                return;
            }
            int category = 3;
            int fee = 0;
            if (op == 'T') {
                if (amount > selected.cap) {
                    status = "CAPS";
                    return;
                }
                category = amount >= 50000 ? 2 : 1;
                fee = priceSale(category);
                if (selected.current + amount + fee > selected.limit) {
                    status = "LIMT";
                    return;
                }
            } else if (amount > selected.current) {
                status = "OVER";
                return;
            }

            cursor = "ID";
            if (history.containsKey(id)) {
                status = "DUPL";
                return;
            }
            // Defer the ledger mutation until the unit of work can commit.
            if (mode == 'F') {
                update = 'R';
                status = "UNDO";
                return;
            }
            Item item = new Item(id, op, category, selected, amount, fee, businessDay);
            history.put(id, item);
            pending.put(id, item);
            selected.current += item.change();
            chosenId = id;
            shown = item;
            update = 'W';
            status = "SAVE";
            cursor = "AC";
            next = 'V';
        }

        void post() {
            path = 'Q';
            if (mode == 'R') {
                if (batchState != 'F') {
                    status = "IDLE";
                    return;
                }
                stopped = 0;
            } else {
                if (batchState == 'F') {
                    status = "BUSY";
                    return;
                }
                if (mode == 'F' && !pending.containsKey(id)) {
                    status = id == 0 ? "NOID" : "MISS";
                    return;
                }
                if (pending.isEmpty()) {
                    status = "EMPT";
                    return;
                }
                batchNo++;
                checkpoint = stopped = runPosted = runRejected = 0;
            }

            while (!pending.isEmpty()) {
                shown = pending.firstEntry().getValue();
                focus = shown.owner;
                // The display keeps the failed head. Only prior items have committed.
                if (mode == 'F' && shown.id == id) {
                    update = 'R';
                    batchState = 'F';
                    stopped = shown.id;
                    status = "STOP";
                    return;
                }
                settle(shown);
                pending.pollFirstEntry();
                checkpoint = shown.id;
                update = 'W';
            }
            batchState = 'C';
            next = 'H';
            status = runRejected == 0 ? "DONE" : "WARN";
        }

        void settle(Item item) {
            Account account = item.owner;
            int proposed = account.booked + item.change();
            if (item.kind == 'T' && proposed > account.limit) {
                account.current -= item.change();
                item.state = 'L';
                refused++;
                runRejected++;
            } else {
                account.totals[item.category] += item.amount;
                if (item.kind == 'T') {
                    account.charges += item.amount;
                    account.fees += item.fee;
                } else {
                    account.payments += item.amount;
                }
                account.booked = proposed;
                item.state = 'P';
                posted++;
                runPosted++;
            }
            item.processed = businessDay;
        }

        void reconcile() {
            path = 'H';
            for (Item item : history.values()) {
                if (item.owner != focus || item.processed != businessDay) continue;
                if (item.state == 'P') audit.addPosted(item);
                if (item.state == 'L') audit.rejected++;
            }
            for (Item item : pending.values()) {
                if (item.owner == focus) {
                    audit.pending++;
                    audit.pendingNet += item.change();
                }
            }
            if (!audit.matches(focus)) {
                status = "DIFF";
            } else {
                status = audit.pending > 0 ? "PEND" : "EVEN";
            }
        }

        String reply() {
            int head = pending.isEmpty() ? 0 : pending.firstKey();
            return String.join("|",
                    status, map, cursor, mask, String.valueOf(next),
                    format("%02d%02d%02d%02d%02d%02d%c",
                            selected.number, selected.card, chosenId, page, firstId, lastId, more ? 'Y' : 'N'),
                    format("%c%c", path, update),
                    focus.profile(), focus.balances(), shown.display(),
                    format("%02d%02d%02d%02d%02d", history.size(), pending.size(), head, posted, refused),
                    format("%c%02d%02d%02d%02d%02d", batchState, batchNo, checkpoint, stopped, runPosted, runRejected),
                    audit.display());
        }
    }
}
