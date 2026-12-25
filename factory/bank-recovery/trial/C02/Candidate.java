import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Decimal(int start, int width) {}

    private static final int OP = 0, SIGN = 14, FLAGS = 15, FAULT = 20;
    private static final Decimal KEY = new Decimal(1, 6);
    private static final Decimal PRINCIPAL = new Decimal(7, 7);
    private static final Decimal DAY = new Decimal(17, 3);

    private static final Decimal PARENT = new Decimal(21, 6);
    private static final Decimal CHILD = new Decimal(27, 6);
    private static final int STATUS = 33;
    private static final Decimal TIER = new Decimal(34, 1);
    private static final Decimal LIMIT = new Decimal(35, 8);
    private static final Decimal USED = new Decimal(43, 8);

    private static final Decimal BALANCE = new Decimal(51, 9);
    private static final Decimal SUSPENSE = new Decimal(60, 9);
    private static final Decimal INCOME = new Decimal(69, 9);
    private static final Decimal SEQ = new Decimal(78, 4);

    private static final int STAGE = 82, RESULT = 122;
    private static final Decimal SAVED = new Decimal(83, 6);
    private static final Decimal AMOUNT = new Decimal(89, 7);
    private static final Decimal FEE = new Decimal(96, 6);
    private static final Decimal STAMP = new Decimal(102, 3);
    private static final Decimal VER = new Decimal(105, 4);
    private static final Decimal TOKEN = new Decimal(109, 6);
    private static final Decimal ENDDAY = new Decimal(115, 3);
    private static final Decimal ENDVER = new Decimal(118, 4);

    private static final int RECEIPT = 123;
    private static final Decimal REF = new Decimal(124, 6);
    private static final Decimal PAID = new Decimal(130, 7);
    private static final Decimal REMOTE = new Decimal(137, 9);

    private static final int MARK = 146;
    private static final Decimal CURSOR = new Decimal(147, 6);
    private static final Decimal SEEN = new Decimal(153, 4);

    private final char[] row;
    private char writer = 'X';

    private Candidate(String line) {
        row = line.toCharArray();
    }

    private int read(Decimal field) {
        int value = 0;
        for (int i = field.start(); i < field.start() + field.width(); i++) {
            value = 10 * value + (row[i] - '0');
        }
        return value;
    }

    private void write(Decimal field, int value) {
        for (int i = field.start() + field.width() - 1; i >= field.start(); i--) {
            row[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String guard() {
        char stage = row[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = SAVED.start(); i < RESULT; i++) {
                if (row[i] != '0') return "EMPT";
            }
            if (row[RESULT] != 'N' || read(SUSPENSE) != 0) return "EMPT";
        } else if (stage == 'W' || closed) {
            if (read(KEY) == 0 || read(SAVED) != read(KEY) || read(AMOUNT) == 0
                    || read(STAMP) == 0 || read(STAMP) > read(DAY)
                    || read(VER) == 0 || read(VER) > read(SEQ)) return "LINK";
            if (stage == 'W') {
                if (read(SUSPENSE) != read(AMOUNT)) return "HOLD";
                if (read(INCOME) < read(FEE)) return "FEES";
                if (read(TOKEN) != 0 || read(ENDDAY) != 0 || read(ENDVER) != 0
                        || row[RESULT] != 'N') return "BORD";
            } else if (read(SUSPENSE) != 0 || read(TOKEN) != read(SAVED)
                    || read(ENDDAY) < read(STAMP) || read(ENDDAY) > read(DAY)
                    || read(ENDVER) != read(VER) + 1 || read(ENDVER) > read(SEQ)
                    || row[RESULT] != stage) {
                return "CLOS";
            }
        } else {
            return "STAG";
        }

        boolean validReceipt = switch (row[RECEIPT]) {
            case 'N' -> read(REF) == 0 && read(PAID) == 0;
            case 'S' -> stage != 'N' && read(REF) == read(SAVED)
                    && read(PAID) == read(AMOUNT) && read(REMOTE) >= read(PAID);
            case 'V' -> stage != 'N' && read(REF) == read(SAVED) && read(PAID) == 0;
            default -> false;
        };
        if (!validReceipt) return "ORPH";
        if (closed && row[RECEIPT] != stage) return "PAIR";

        if (row[MARK] == 'N') {
            if (read(CURSOR) != 0 || read(SEEN) != 0) return "CKPT";
        } else if (!closed || row[MARK] != stage || read(CURSOR) != read(SAVED)
                || read(SEEN) != read(ENDVER)) {
            return "CKPT";
        }
        return null;
    }

    private static int tariff(int principal, int tier, char flags) {
        int factor = switch (tier) {
            case 1 -> 37;
            case 2 -> 23;
            default -> 11;
        };
        int charge = (principal * factor + 5000) / 10000;
        charge = Math.min(3500, Math.max(9, charge));
        if (flags == '4' || flags == 'C') charge /= 2;
        if (flags == '8' || flags == 'C') charge += 75;
        return charge;
    }

    private String post() {
        for (int i = PRINCIPAL.start(); i < SIGN; i++) {
            if (row[i] < '0' || row[i] > '9') return "PACK";
        }
        if (row[SIGN] != 'C' && row[SIGN] != 'F') return "PACK";
        int principal = read(PRINCIPAL);
        if (principal == 0) return "ZERO";
        char flags = row[FLAGS];
        if (row[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITS";
        if (row[STAGE] != 'N') return read(AMOUNT) == principal ? "DUPL" : "CONF";

        if (row[FAULT] == 'I') return "IMSE";
        if (read(PARENT) == 0 || row[STATUS] == 'X') return "MISS";
        if (read(PARENT) != read(CHILD)) return "TREE";
        if (row[STATUS] != 'A') return "STOP";
        int tier = read(TIER);
        if (tier < 1 || tier > 3) return "TIER";
        if (read(USED) + principal > read(LIMIT)) return "LIMT";

        int charge = tariff(principal, tier, flags);
        if (read(BALANCE) < principal + charge) return "FUND";
        if (read(SEQ) >= 9998) return "FULL";
        if (row[FAULT] == 'D') return "RETR";

        int next = read(SEQ) + 1;
        write(BALANCE, read(BALANCE) - principal - charge);
        write(SUSPENSE, principal);
        write(INCOME, read(INCOME) + charge);
        write(SEQ, next);
        row[STAGE] = 'W';
        write(SAVED, read(KEY));
        write(AMOUNT, principal);
        write(FEE, charge);
        write(STAMP, read(DAY));
        write(VER, next);
        writer = 'D';
        return "BOOK";
    }

    private String credit() {
        if (row[FAULT] == 'T') return "TIME";
        boolean declined = row[FAULT] == 'V';
        int paid = declined ? 0 : read(AMOUNT);
        row[RECEIPT] = declined ? 'V' : 'S';
        write(REF, read(SAVED));
        write(PAID, paid);
        write(REMOTE, read(REMOTE) + paid);
        writer = 'O';
        return declined ? "DECL" : "SEND";
    }

    private String acknowledge() {
        if (read(VER) != read(SEQ) || read(SEQ) >= 9999) return "RACE";
        if (row[FAULT] == 'D') return "RETR";

        int next = read(SEQ) + 1;
        write(SEQ, next);
        write(SUSPENSE, 0);
        row[STAGE] = row[RECEIPT];
        row[RESULT] = row[RECEIPT];
        write(TOKEN, read(SAVED));
        write(ENDDAY, read(DAY));
        write(ENDVER, next);
        writer = 'D';
        if (row[RECEIPT] == 'S') return "DONE";
        write(BALANCE, read(BALANCE) + read(AMOUNT) + read(FEE));
        write(INCOME, read(INCOME) - read(FEE));
        return "UNDO";
    }

    private String resume() {
        if (row[STAGE] == 'N') return "NONE";
        if (row[STAGE] == 'W') {
            return row[RECEIPT] == 'N' ? credit() : acknowledge();
        }
        if (row[MARK] != 'N') return "SAME";
        if (row[FAULT] == 'K') return "BUSY";
        row[MARK] = row[STAGE];
        write(CURSOR, read(SAVED));
        write(SEEN, read(ENDVER));
        writer = 'K';
        return "MARK";
    }

    private String process() {
        String error = guard();
        if (error != null) return error;
        return switch (row[OP]) {
            case 'Q' -> "INQR";
            case 'P' -> post();
            case 'R' -> resume();
            default -> "OPER";
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null && line.length() == 157) {
            Candidate item = new Candidate(line);
            String code = item.process();
            output.write(code);
            output.write(item.writer);
            output.write(item.row, BALANCE.start(), item.row.length - BALANCE.start());
            output.write('\n');
            output.flush();
        }
    }
}
