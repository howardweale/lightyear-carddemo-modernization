// Changed for Harbor from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved. Licensed under the Apache License, Version 2.0.
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.TreeMap;

public class Candidate {
    private static String digits(int value, int width) {
        String s = Integer.toString(value);
        return "0".repeat(width - s.length()) + s;
    }

    private static String two(int value) {
        return digits(value, 2);
    }

    private static String signed(int value) {
        return (value < 0 ? "-" : "+") + digits(Math.abs(value), 7);
    }

    private record Terms(int limit, int cap, int points) {}

    private static final class Account {
        final int number, card, opening;
        final char plan;
        final Terms terms;
        final int[] categories = new int[4];
        int current, booked, charges, payments, fees;

        Account(int number, int card, char plan, int opening) {
            this.number = number;
            this.card = card;
            this.plan = plan;
            this.opening = opening;
            current = booked = opening;
            terms = switch (plan) {
                case 'R' -> new Terms(185000, 85000, 185);
                case 'G' -> new Terms(350000, 225000, 75);
                case 'B' -> new Terms(275000, 150000, 125);
                default -> new Terms(0, 0, 0);
            };
        }

        String profile() {
            return two(number) + two(card) + plan + digits(terms.limit(), 6)
                    + digits(terms.cap(), 6) + digits(opening, 6);
        }

        String balances() {
            return signed(current) + signed(booked) + digits(charges, 7)
                    + digits(payments, 7) + digits(fees, 6);
        }
    }

    private static final class Item {
        final Account owner;
        final int id, category, amount, fee, origin;
        final char kind;
        char state = '-';
        int processed;

        Item(Account owner, int id, char kind, int category, int amount, int fee, int origin) {
            this.owner = owner;
            this.id = id;
            this.kind = kind;
            this.category = category;
            this.amount = amount;
            this.fee = fee;
            this.origin = origin;
        }

        int change() {
            return kind == 'T' ? amount + fee : -amount;
        }

        String detail() {
            return two(id) + kind + category + two(owner.card) + digits(amount, 6)
                    + digits(fee, 4) + state + digits(origin, 3) + digits(processed, 3);
        }
    }

    private static final Account NO_ACCOUNT = new Account(0, 0, '-', 0);
    private static final Item NO_ITEM = new Item(NO_ACCOUNT, 0, '-', 0, 0, 0, 0);

    private final Account[] accounts = new Account[100];
    private final Account[] cards = new Account[100];
    private final TreeMap<Integer, Item> history = new TreeMap<>();
    private final TreeMap<Integer, Item> pending = new TreeMap<>();
    private int businessDay, posted, rejected;

    private Account chosen = NO_ACCOUNT;
    private int chosenId, page, firstId, lastId;
    private boolean more;

    private char batchState = 'I';
    private int batchNo, checkpoint, stopped, batchPosted, batchRejected;

    private void clearDetails() {
        chosenId = page = firstId = lastId = 0;
        more = false;
    }

    private void settle(Item item) {
        Account account = item.owner;
        int proposed = account.booked + item.change();
        if (item.kind == 'T' && proposed > account.terms.limit()) {
            account.current -= item.change();
            item.state = 'L';
            rejected++;
            batchRejected++;
        } else {
            account.categories[item.category] += item.amount;
            if (item.kind == 'T') {
                account.charges += item.amount;
                account.fees += item.fee;
            } else {
                account.payments += item.amount;
            }
            account.booked = proposed;
            item.state = 'P';
            posted++;
            batchPosted++;
        }
        item.processed = businessDay;
        pending.remove(item.id);
        checkpoint = item.id;
    }

    private static final class Audit {
        final int[] categories = new int[4];
        int posted, pending, rejected, fees, pageNet, net, open;

        void addPosted(Item item) {
            if (posted % 3 == 0) {
                pageNet = 0;
            }
            posted++;
            categories[item.category] += item.amount;
            fees += item.fee;
            pageNet += item.change();
            net += item.change();
        }

        String check(Account account) {
            if (!Arrays.equals(categories, account.categories)
                    || categories[1] + categories[2] != account.charges
                    || categories[3] != account.payments
                    || fees != account.fees
                    || account.opening + net != account.booked
                    || account.booked + open != account.current) {
                return "DIFF";
            }
            return pending > 0 ? "PEND" : "EVEN";
        }

        String totals() {
            return two(posted) + two(pending) + two(rejected)
                    + digits(categories[1], 7) + digits(categories[2], 7)
                    + digits(categories[3], 7) + digits(fees, 6)
                    + signed(pageNet) + signed(net) + signed(open);
        }
    }

    // A fresh exchange holds only the input and display fields for one request.
    private final class Exchange {
        final char op, plan, mode, key;
        final int accountNo, cardNo, id, amount, day;
        final Audit audit = new Audit();
        String status = "GOOD";
        String map, cursor, mask;
        char next, access = '-', update = '-';
        Account focus = NO_ACCOUNT;
        Item shown = NO_ITEM;

        Exchange(String line) {
            op = line.charAt(0);
            accountNo = Integer.parseInt(line, 1, 3, 10);
            cardNo = Integer.parseInt(line, 3, 5, 10);
            id = Integer.parseInt(line, 5, 7, 10);
            amount = Integer.parseInt(line, 7, 13, 10);
            plan = line.charAt(13);
            day = Integer.parseInt(line, 14, 17, 10);
            mode = line.charAt(17);
            key = line.charAt(18);
        }

        void screen(String map, String cursor, String mask, char next) {
            this.map = map;
            this.cursor = cursor;
            this.mask = mask;
            this.next = next;
        }

        void prepare() {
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

        void leave() {
            status = "BACK";
            if (op == 'V' && page > 0) {
                screen("LIST", "ID", "EPEP", more ? 'N' : 'L');
                focus = chosen;
                chosenId = firstId;
                shown = history.get(firstId);
                access = 'B';
            } else {
                chosen = NO_ACCOUNT;
                clearDetails();
                screen("HOME", "--", "PPPP", 'A');
            }
        }

        void openAccount() {
            businessDay = day;
            focus = new Account(accountNo, cardNo, plan, amount);
            accounts[accountNo] = focus;
            cards[cardNo] = focus;
            access = 'S';
            update = 'W';
            status = "SEED";
        }

        boolean resolve(Item detail) {
            Account found;
            if (op == 'Z' && accountNo == 0) {
                status = "NEED";
                return false;
            }
            if (accountNo != 0) {
                access = 'A';
                found = accounts[accountNo];
            } else if (cardNo != 0) {
                access = 'K';
                found = cards[cardNo];
                if (found == null) {
                    status = "NCRD";
                    if (mask.charAt(1) == 'E') cursor = "CD";
                    return false;
                }
            } else if (chosen != NO_ACCOUNT) {
                access = 'C';
                found = chosen;
            } else if (detail != null) {
                access = 'I';
                found = detail.owner;
            } else {
                status = "NEED";
                return false;
            }

            if (found == null) {
                status = "NACC";
                return false;
            }
            if (cardNo != 0 && cardNo != found.card) {
                status = "PAIR";
                if (mask.charAt(1) == 'E') cursor = "CD";
                return false;
            }
            focus = found;
            if (op == 'H' || op == 'Z') return true;
            if (detail != null && detail.owner != found) {
                status = "AWAY";
                return false;
            }
            if (chosen != found) {
                clearDetails();
                chosen = found;
            }
            return true;
        }

        void view() {
            int target = id == 0 ? chosenId : id;
            if (target == 0) {
                status = "NOID";
                return;
            }
            access = 'I';
            Item item = history.get(target);
            if (item == null) {
                status = "MISS";
            } else if (resolve(item)) {
                access = 'I';
                chosenId = target;
                shown = item;
                if (page > 0) next = 'L';
            }
        }

        void browse() {
            access = 'B';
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
                if (item.owner != chosen) continue;
                if (rows == 2) {
                    more = true;
                    break;
                }
                if (rows == 0) {
                    firstId = item.id;
                    shown = item;
                }
                lastId = item.id;
                rows++;
            }
            chosenId = firstId;
            if (rows == 0) {
                status = "EMPT";
            } else {
                status = "PAGE";
                page++;
                next = more ? 'N' : 'V';
            }
        }

        int saleFee(int category) {
            // Truncate the base to hundredths of a cent before scaling and rounding.
            int hundredths = amount * chosen.terms.points() / 100;
            int eighths = category == 2 ? 7 : 8;
            if (businessDay % 30 == 0) eighths++;
            return Math.max(5, (hundredths * eighths + 400) / 800);
        }

        void authorize() {
            update = 'U';
            if (batchState == 'F') {
                status = "BUSY";
                next = 'D';
                return;
            }
            if (op == 'P' && chosen.current <= 0) {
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
                if (amount > chosen.terms.cap()) {
                    status = "CAPS";
                    return;
                }
                category = amount >= 50000 ? 2 : 1;
                fee = saleFee(category);
                if (chosen.current + amount + fee > chosen.terms.limit()) {
                    status = "LIMT";
                    return;
                }
            } else if (amount > chosen.current) {
                status = "OVER";
                return;
            }

            cursor = "ID";
            if (history.containsKey(id)) {
                status = "DUPL";
                return;
            }
            // Defer changes to the books until the unit can commit.
            if (mode == 'F') {
                update = 'R';
                status = "UNDO";
                return;
            }
            Item item = new Item(chosen, id, op, category, amount, fee, businessDay);
            item.state = 'Q';
            history.put(id, item);
            pending.put(id, item);
            chosen.current += item.change();
            chosenId = id;
            shown = item;
            update = 'W';
            status = "SAVE";
            cursor = "AC";
            next = 'V';
        }

        void post() {
            access = 'Q';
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
                checkpoint = stopped = batchPosted = batchRejected = 0;
            }
            while (!pending.isEmpty()) {
                shown = pending.firstEntry().getValue();
                focus = shown.owner;
                if (mode == 'F' && id == shown.id) {
                    update = 'R';
                    batchState = 'F';
                    stopped = shown.id;
                    status = "STOP";
                    return;
                }
                settle(shown);
                update = 'W';
            }
            batchState = 'C';
            next = 'H';
            status = batchRejected == 0 ? "DONE" : "WARN";
        }

        void reconcile() {
            access = 'H';
            for (Item item : history.values()) {
                if (item.owner != focus || item.processed != businessDay) continue;
                if (item.state == 'P') audit.addPosted(item);
                if (item.state == 'L') audit.rejected++;
            }
            for (Item item : pending.values()) {
                if (item.owner == focus) {
                    audit.pending++;
                    audit.open += item.change();
                }
            }
            status = audit.check(focus);
        }

        void route() {
            switch (op) {
                case 'S' -> openAccount();
                case 'D' -> post();
                case 'V' -> view();
                case 'X' -> status = "BADC";
                default -> {
                    if (!resolve(null)) return;
                    switch (op) {
                        case 'A', 'K' -> next = 'L';
                        case 'H' -> reconcile();
                        case 'L', 'N' -> browse();
                        case 'T', 'P' -> authorize();
                    }
                }
            }
        }

        String respond() {
            prepare();
            switch (key) {
                case 'C' -> {
                    status = "CLER";
                    clearDetails();
                }
                case 'P' -> leave();
                default -> route();
            }
            String carried = two(chosen.number) + two(chosen.card) + two(chosenId)
                    + two(page) + two(firstId) + two(lastId) + (more ? 'Y' : 'N');
            String queue = two(history.size()) + two(pending.size())
                    + two(pending.isEmpty() ? 0 : pending.firstKey()) + two(posted) + two(rejected);
            String batch = batchState + two(batchNo) + two(checkpoint) + two(stopped)
                    + two(batchPosted) + two(batchRejected);
            return String.join("|", status, map, cursor, mask, String.valueOf(next), carried,
                    "" + access + update, focus.profile(), focus.balances(), shown.detail(),
                    queue, batch, audit.totals());
        }
    }

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = in.readLine()) != null && !line.equals(".")) {
            Exchange exchange = desk.new Exchange(line);
            out.write(exchange.respond());
            out.write('\n');
            out.flush();
        }
    }
}
