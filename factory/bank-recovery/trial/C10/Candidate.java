import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Decimal(int start, int width) {}

    private static final int OP = 0;
    private static final Decimal KEY = new Decimal(1, 6);
    private static final Decimal PRINCIPAL = new Decimal(7, 7);
    private static final int SIGN = 14;
    private static final int FLAGS = 15;
    private static final Decimal DAY = new Decimal(17, 3);
    private static final int FAULT = 20;

    private static final Decimal PARENT = new Decimal(21, 6);
    private static final Decimal CHILD = new Decimal(27, 6);
    private static final int STATUS = 33;
    private static final int TIER = 34;
    private static final Decimal LIMIT = new Decimal(35, 8);
    private static final Decimal USED = new Decimal(43, 8);

    private static final Decimal BALANCE = new Decimal(51, 9);
    private static final Decimal SUSPENSE = new Decimal(60, 9);
    private static final Decimal INCOME = new Decimal(69, 9);
    private static final Decimal SEQ = new Decimal(78, 4);

    private static final int STAGE = 82;
    private static final Decimal SAVED = new Decimal(83, 6);
    private static final Decimal AMOUNT = new Decimal(89, 7);
    private static final Decimal FEE = new Decimal(96, 6);
    private static final Decimal STAMP = new Decimal(102, 3);
    private static final Decimal VER = new Decimal(105, 4);
    private static final Decimal TOKEN = new Decimal(109, 6);
    private static final Decimal END_DAY = new Decimal(115, 3);
    private static final Decimal END_VER = new Decimal(118, 4);
    private static final int RESULT = 122;

    private static final int RECEIPT = 123;
    private static final Decimal REF = new Decimal(124, 6);
    private static final Decimal PAID = new Decimal(130, 7);
    private static final Decimal REMOTE = new Decimal(137, 9);

    private static final int MARK = 146;
    private static final Decimal CURSOR = new Decimal(147, 6);
    private static final Decimal SEEN = new Decimal(153, 4);

    private final char[] row;

    private Candidate(String line) {
        row = line.toCharArray();
    }

    private int read(Decimal field) {
        int value = 0;
        for (int i = field.start(); i < field.start() + field.width(); i++) {
            value = value * 10 + (row[i] - '0');
        }
        return value;
    }

    private void put(Decimal field, int value) {
        for (int i = field.start() + field.width() - 1; i >= field.start(); i--) {
            row[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String guard() {
        char stage = row[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = STAGE + 1; i < RESULT; i++) {
                if (row[i] != '0') return "EMPTX";
            }
            if (row[RESULT] != 'N' || read(SUSPENSE) != 0) return "EMPTX";
        } else if (stage == 'W' || closed) {
            if (read(KEY) == 0 || read(SAVED) != read(KEY) || read(AMOUNT) == 0
                    || read(STAMP) == 0 || read(STAMP) > read(DAY)
                    || read(VER) == 0 || read(VER) > read(SEQ)) {
                return "LINKX";
            }
            if (stage == 'W') {
                if (read(SUSPENSE) != read(AMOUNT)) return "HOLDX";
                if (read(INCOME) < read(FEE)) return "FEESX";
                if (read(TOKEN) != 0 || read(END_DAY) != 0 || read(END_VER) != 0
                        || row[RESULT] != 'N') {
                    return "BORDX";
                }
            } else if (read(SUSPENSE) != 0 || read(TOKEN) != read(SAVED)
                    || read(END_DAY) < read(STAMP) || read(END_DAY) > read(DAY)
                    || read(END_VER) != read(VER) + 1 || read(END_VER) > read(SEQ)
                    || row[RESULT] != stage) {
                return "CLOSX";
            }
        } else {
            return "STAGX";
        }

        boolean validReceipt = switch (row[RECEIPT]) {
            case 'N' -> read(REF) == 0 && read(PAID) == 0;
            case 'S' -> stage != 'N' && read(REF) == read(SAVED)
                    && read(PAID) == read(AMOUNT) && read(REMOTE) >= read(PAID);
            case 'V' -> stage != 'N' && read(REF) == read(SAVED) && read(PAID) == 0;
            default -> false;
        };
        if (!validReceipt) return "ORPHX";
        if (closed && row[RECEIPT] != stage) return "PAIRX";

        if (row[MARK] == 'N') {
            if (read(CURSOR) != 0 || read(SEEN) != 0) return "CKPTX";
        } else if (!closed || row[MARK] != stage || read(CURSOR) != read(SAVED)
                || read(SEEN) != read(END_VER)) {
            return "CKPTX";
        }
        return null;
    }

    private int tariff(int principal, char flags) {
        int factor = switch (row[TIER]) {
            case '1' -> 37;
            case '2' -> 23;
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
            if (row[i] < '0' || row[i] > '9') return "PACKX";
        }
        if (row[SIGN] != 'C' && row[SIGN] != 'F') return "PACKX";
        int principal = read(PRINCIPAL);
        if (principal == 0) return "ZEROX";
        char flags = row[FLAGS];
        if (row[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITSX";
        if (row[STAGE] != 'N') return read(AMOUNT) == principal ? "DUPLX" : "CONFX";

        if (row[FAULT] == 'I') return "IMSEX";
        if (read(PARENT) == 0 || row[STATUS] == 'X') return "MISSX";
        if (read(PARENT) != read(CHILD)) return "TREEX";
        if (row[STATUS] != 'A') return "STOPX";
        if (row[TIER] < '1' || row[TIER] > '3') return "TIERX";
        if (read(USED) + principal > read(LIMIT)) return "LIMTX";

        int charge = tariff(principal, flags);
        if (read(BALANCE) < principal + charge) return "FUNDX";
        if (read(SEQ) >= 9998) return "FULLX";
        if (row[FAULT] == 'D') return "RETRX";

        int next = read(SEQ) + 1;
        put(BALANCE, read(BALANCE) - principal - charge);
        put(SUSPENSE, principal);
        put(INCOME, read(INCOME) + charge);
        put(SEQ, next);
        row[STAGE] = 'W';
        put(SAVED, read(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, read(DAY));
        put(VER, next);
        return "BOOKD";
    }

    private String credit() {
        if (row[FAULT] == 'T') return "TIMEX";
        boolean declined = row[FAULT] == 'V';
        int paid = declined ? 0 : read(AMOUNT);
        row[RECEIPT] = declined ? 'V' : 'S';
        put(REF, read(SAVED));
        put(PAID, paid);
        put(REMOTE, read(REMOTE) + paid);
        return declined ? "DECLO" : "SENDO";
    }

    private String acknowledge() {
        if (read(VER) != read(SEQ) || read(SEQ) >= 9999) return "RACEX";
        if (row[FAULT] == 'D') return "RETRX";

        int next = read(SEQ) + 1;
        put(SEQ, next);
        put(SUSPENSE, 0);
        row[STAGE] = row[RECEIPT];
        row[RESULT] = row[RECEIPT];
        put(TOKEN, read(SAVED));
        put(END_DAY, read(DAY));
        put(END_VER, next);
        if (row[RECEIPT] == 'S') return "DONED";
        put(BALANCE, read(BALANCE) + read(AMOUNT) + read(FEE));
        put(INCOME, read(INCOME) - read(FEE));
        return "UNDOD";
    }

    private String resume() {
        if (row[STAGE] == 'N') return "NONEX";
        if (row[STAGE] == 'W') {
            return row[RECEIPT] == 'N' ? credit() : acknowledge();
        }
        if (row[MARK] != 'N') return "SAMEX";
        if (row[FAULT] == 'K') return "BUSYX";
        row[MARK] = row[STAGE];
        put(CURSOR, read(SAVED));
        put(SEEN, read(END_VER));
        return "MARKK";
    }

    private String process() {
        String error = guard();
        if (error != null) return error;
        return switch (row[OP]) {
            case 'Q' -> "INQRX";
            case 'P' -> post();
            case 'R' -> resume();
            default -> "OPERX";
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            Candidate item = new Candidate(line);
            output.write(item.process());
            output.write(item.row, BALANCE.start(), item.row.length - BALANCE.start());
            output.write('\n');
            output.flush();
        }
    }
}
