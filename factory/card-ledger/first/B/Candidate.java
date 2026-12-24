// Changed for Harbor from AWS CardDemo. Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved. Licensed under the Apache License, Version 2.0.
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Formatter;
import java.util.Locale;
import java.util.TreeMap;

public class Candidate {
    private static final class Account {
        final int number, card, opening;
        final char plan;
        int limit, cap, points;
        int current, booked, charges, payments, fees;
        final int[] categories = new int[4];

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

        void settle(Item item, int day) {
            int proposed = booked + item.change();
            if (item.kind == 'T' && proposed > limit) {
                current -= item.change();
                item.state = 'L';
            } else {
                categories[item.category] += item.amount;
                if (item.kind == 'T') {
                    charges += item.amount;
                    fees += item.fee;
                } else {
                    payments += item.amount;
                }
                booked = proposed;
                item.state = 'P';
            }
            item.processed = day;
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
    }

    private static final class Batch {
        char state = 'I';
        int number, checkpoint, stopped, good, rejected;

        void begin() {
            number++;
            checkpoint = stopped = good = rejected = 0;
        }
    }

    private static final class Audit {
        int posted, pending, rejected;
        int small, large, paid, fees;
        int page, net, open;

        void addPosted(Item item) {
            if (posted % 3 == 0) {
                page = 0;
            }
            posted++;
            switch (item.category) {
                case 1 -> small += item.amount;
                case 2 -> large += item.amount;
                case 3 -> paid += item.amount;
            }
            fees += item.fee;
            page += item.change();
            net += item.change();
        }

        boolean matches(Account account) {
            return small == account.categories[1]
                    && large == account.categories[2]
                    && paid == account.categories[3]
                    && small + large == account.charges
                    && paid == account.payments
                    && fees == account.fees
                    && account.opening + net == account.booked
                    && account.booked + open == account.current;
        }
    }

    private static final Account NO_ACCOUNT = new Account(0, 0, '-', 0);
    private static final Item NO_ITEM = new Item(0, '-', 0, NO_ACCOUNT, 0, 0, 0);

    private final Account[] accounts = new Account[100];
    private final Account[] cardOwners = new Account[100];
    private final TreeMap<Integer, Item> history = new TreeMap<>();
    private final TreeMap<Integer, Item> queue = new TreeMap<>();
    private final Batch batch = new Batch();
    private int businessDay, posted, refused;

    private Account selected = NO_ACCOUNT;
    private int chosenId, page, firstId, lastId;
    private boolean more;

    private void clearBrowse() {
        chosenId = page = firstId = lastId = 0;
        more = false;
    }

    // Each input line has its own display focus and audit fields.
    private final class Exchange {
        final char op, plan, mode, key;
        final int accountNumber, card, id, amount, day;
        final Audit audit = new Audit();
        String status = "GOOD";
        String map, cursor, mask;
        char next, path = '-', mark = '-';
        Account focusAccount = NO_ACCOUNT;
        Item focusItem = NO_ITEM;

        Exchange(String line) {
            op = line.charAt(0);
            accountNumber = Integer.parseInt(line, 1, 3, 10);
            card = Integer.parseInt(line, 3, 5, 10);
            id = Integer.parseInt(line, 5, 7, 10);
            amount = Integer.parseInt(line, 7, 13, 10);
            plan = line.charAt(13);
            day = Integer.parseInt(line, 14, 17, 10);
            mode = line.charAt(17);
            key = line.charAt(18);
        }

        void screen(String name, String position, String attributes, char suggestion) {
            map = name;
            cursor = position;
            mask = attributes;
            next = suggestion;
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
                focusAccount = selected;
                chosenId = firstId;
                focusItem = history.get(firstId);
                path = 'B';
            } else {
                selected = NO_ACCOUNT;
                clearBrowse();
                screen("HOME", "--", "PPPP", 'A');
            }
        }

        void process() {
            prepareMap();
            if (key == 'C') {
                status = "CLER";
                clearBrowse();
                return;
            }
            if (key == 'P') {
                leaveMap();
                return;
            }
            switch (op) {
                case 'S' -> openAccount();
                case 'D' -> post();
                case 'V' -> detail();
                case 'X' -> status = "BADC";
                default -> {
                    if (resolve(null)) {
                        switch (op) {
                            case 'A', 'K' -> next = 'L';
                            case 'L', 'N' -> browse();
                            case 'T', 'P' -> authorize();
                            case 'H' -> reconcile();
                        }
                    }
                }
            }
        }

        void openAccount() {
            businessDay = day;
            focusAccount = new Account(accountNumber, card, plan, amount);
            accounts[accountNumber] = focusAccount;
            cardOwners[card] = focusAccount;
            path = 'S';
            mark = 'W';
            status = "SEED";
        }

        boolean cardError(String code) {
            status = code;
            if (mask.charAt(1) == 'E') {
                cursor = "CD";
            }
            return false;
        }

        boolean resolve(Item detail) {
            Account found;
            if (op == 'Z' && accountNumber == 0) {
                status = "NEED";
                return false;
            }
            if (accountNumber != 0) {
                path = 'A';
                found = accounts[accountNumber];
            } else if (card != 0) {
                path = 'K';
                found = cardOwners[card];
                if (found == null) {
                    return cardError("NCRD");
                }
            } else if (selected != NO_ACCOUNT) {
                path = 'C';
                found = selected;
            } else if (detail != null) {
                path = 'I';
                found = detail.owner;
            } else {
                status = "NEED";
                return false;
            }
            if (found == null) {
                status = "NACC";
                return false;
            }
            if (card != 0 && card != found.card) {
                return cardError("PAIR");
            }
            focusAccount = found;
            if (op == 'H' || op == 'Z') {
                return true;
            }
            if (detail != null && detail.owner != found) {
                status = "AWAY";
                return false;
            }
            if (selected != found) {
                clearBrowse();
                selected = found;
            }
            return true;
        }

        void detail() {
            int lookupId = id != 0 ? id : chosenId;
            if (lookupId == 0) {
                status = "NOID";
                return;
            }
            path = 'I';
            Item item = history.get(lookupId);
            if (item == null) {
                status = "MISS";
            } else if (resolve(item)) {
                path = 'I';
                chosenId = lookupId;
                focusItem = item;
                if (page > 0) {
                    next = 'L';
                }
            }
        }

        void browse() {
            path = 'B';
            int start;
            if (op == 'L') {
                clearBrowse();
                start = Math.max(1, id);
            } else if (page == 0) {
                status = "NONE";
                return;
            } else if (!more) {
                status = "BTTM";
                focusItem = history.get(firstId);
                return;
            } else {
                start = lastId + 1;
            }
            int rows = 0;
            firstId = lastId = 0;
            more = false;
            for (Item item : history.tailMap(start, true).values()) {
                if (item.owner != selected) {
                    continue;
                }
                if (rows == 2) {
                    more = true;
                    break;
                }
                if (rows == 0) {
                    firstId = item.id;
                    focusItem = item;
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
            // Truncate to PIC 9(4)V99 before multiplying by the three-place factor.
            int hundredths = amount * selected.points / 100;
            int factor = category == 2 ? 875 : 1000;
            if (businessDay % 30 == 0) {
                factor += 125;
            }
            return Math.max(5, (hundredths * factor + 50000) / 100000);
        }

        // Only day-file mutations roll back. Defer them until this item can commit.
        boolean commitAllowed(int workId) {
            if (mode == 'F' && id == workId) {
                mark = 'R';
                status = "UNDO";
                return false;
            }
            mark = 'W';
            return true;
        }

        void authorize() {
            mark = 'U';
            if (batch.state == 'F') {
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
            int category, fee;
            if (op == 'T') {
                if (amount > selected.cap) {
                    status = "CAPS";
                    return;
                }
                category = amount >= 50000 ? 2 : 1;
                fee = saleFee(category);
                if (selected.current + amount + fee > selected.limit) {
                    status = "LIMT";
                    return;
                }
            } else {
                if (amount > selected.current) {
                    status = "OVER";
                    return;
                }
                category = 3;
                fee = 0;
            }
            cursor = "ID";
            if (history.containsKey(id)) {
                status = "DUPL";
                return;
            }
            if (!commitAllowed(id)) {
                return;
            }
            Item item = new Item(id, op, category, selected, amount, fee, businessDay);
            history.put(id, item);
            queue.put(id, item);
            selected.current += item.change();
            chosenId = id;
            focusItem = item;
            status = "SAVE";
            cursor = "AC";
            next = 'V';
        }

        boolean beginPass() {
            if (mode == 'R') {
                if (batch.state != 'F') {
                    status = "IDLE";
                    return false;
                }
                batch.stopped = 0;
                return true;
            }
            if (batch.state == 'F') {
                status = "BUSY";
                return false;
            }
            if (mode == 'F' && !queue.containsKey(id)) {
                status = id == 0 ? "NOID" : "MISS";
                return false;
            }
            if (queue.isEmpty()) {
                status = "EMPT";
                return false;
            }
            batch.begin();
            return true;
        }

        void post() {
            path = 'Q';
            if (!beginPass()) {
                return;
            }
            while (!queue.isEmpty()) {
                focusItem = queue.firstEntry().getValue();
                focusAccount = focusItem.owner;
                if (!commitAllowed(focusItem.id)) {
                    batch.state = 'F';
                    batch.stopped = focusItem.id;
                    status = "STOP";
                    return;
                }
                focusAccount.settle(focusItem, businessDay);
                queue.pollFirstEntry();
                batch.checkpoint = focusItem.id;
                if (focusItem.state == 'P') {
                    posted++;
                    batch.good++;
                } else {
                    refused++;
                    batch.rejected++;
                }
            }
            batch.state = 'C';
            next = 'H';
            status = batch.rejected == 0 ? "DONE" : "WARN";
        }

        void reconcile() {
            path = 'H';
            for (Item item : history.values()) {
                if (item.owner == focusAccount && item.processed == businessDay) {
                    if (item.state == 'P') {
                        audit.addPosted(item);
                    } else if (item.state == 'L') {
                        audit.rejected++;
                    }
                }
            }
            for (Item item : queue.values()) {
                if (item.owner == focusAccount) {
                    audit.pending++;
                    audit.open += item.change();
                }
            }
            if (!audit.matches(focusAccount)) {
                status = "DIFF";
            } else {
                status = audit.pending > 0 ? "PEND" : "EVEN";
            }
        }

        String reply() {
            Account a = focusAccount;
            Item t = focusItem;
            Formatter out = new Formatter(Locale.ROOT);
            out.format("%s|%s|%s|%s|%c|", status, map, cursor, mask, next);
            out.format("%02d%02d%02d%02d%02d%02d%c|%c%c|",
                    selected.number, selected.card, chosenId, page, firstId, lastId,
                    more ? 'Y' : 'N', path, mark);
            out.format("%02d%02d%c%06d%06d%06d|",
                    a.number, a.card, a.plan, a.limit, a.cap, a.opening);
            out.format("%+08d%+08d%07d%07d%06d|",
                    a.current, a.booked, a.charges, a.payments, a.fees);
            out.format("%02d%c%d%02d%06d%04d%c%03d%03d|",
                    t.id, t.kind, t.category, t.owner.card, t.amount, t.fee,
                    t.state, t.origin, t.processed);
            out.format("%02d%02d%02d%02d%02d|", history.size(), queue.size(),
                    queue.isEmpty() ? 0 : queue.firstKey(), posted, refused);
            out.format("%c%02d%02d%02d%02d%02d|", batch.state, batch.number,
                    batch.checkpoint, batch.stopped, batch.good, batch.rejected);
            out.format("%02d%02d%02d%07d%07d%07d%06d%+08d%+08d%+08d\n",
                    audit.posted, audit.pending, audit.rejected, audit.small, audit.large,
                    audit.paid, audit.fees, audit.page, audit.net, audit.open);
            return out.toString();
        }
    }

    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        Candidate session = new Candidate();
        String line;
        while ((line = in.readLine()) != null && !line.equals(".")) {
            Exchange request = session.new Exchange(line);
            request.process();
            out.write(request.reply());
        }
        out.flush();
    }
}
