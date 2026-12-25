import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Digits(int start, int width) {}

    private static final int OP = 0;
    private static final Digits KEY = new Digits(1, 6);
    private static final int PACKED = 7;
    private static final int FLAGS = 15;
    private static final Digits DAY = new Digits(17, 3);
    private static final int FAULT = 20;

    private static final Digits PARENT = new Digits(21, 6);
    private static final Digits CHILD = new Digits(27, 6);
    private static final int STATUS = 33;
    private static final Digits TIER = new Digits(34, 1);
    private static final Digits LIMIT = new Digits(35, 8);
    private static final Digits USED = new Digits(43, 8);

    private static final Digits BALANCE = new Digits(51, 9);
    private static final Digits SUSPENSE = new Digits(60, 9);
    private static final Digits INCOME = new Digits(69, 9);
    private static final Digits SEQ = new Digits(78, 4);

    private static final int STAGE = 82;
    private static final Digits SAVED = new Digits(83, 6);
    private static final Digits AMOUNT = new Digits(89, 7);
    private static final Digits FEE = new Digits(96, 6);
    private static final Digits STAMP = new Digits(102, 3);
    private static final Digits VER = new Digits(105, 4);
    private static final Digits TOKEN = new Digits(109, 6);
    private static final Digits ENDDAY = new Digits(115, 3);
    private static final Digits ENDVER = new Digits(118, 4);
    private static final int RESULT = 122;

    private static final int RECEIPT = 123;
    private static final Digits REF = new Digits(124, 6);
    private static final Digits PAID = new Digits(130, 7);
    private static final Digits REMOTE = new Digits(137, 9);

    private static final int MARK = 146;
    private static final Digits CURSOR = new Digits(147, 6);
    private static final Digits SEEN = new Digits(153, 4);

    private final char[] row;

    private Candidate(String line) {
        row = line.toCharArray();
    }

    private int get(Digits field) {
        int value = 0;
        for (int i = field.start(); i < field.start() + field.width(); i++) {
            value = value * 10 + (row[i] - '0');
        }
        return value;
    }

    private void put(Digits field, int value) {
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
            if (row[RESULT] != 'N' || get(SUSPENSE) != 0) return "EMPTX";
        } else if (stage == 'W' || closed) {
            if (get(KEY) == 0 || get(SAVED) != get(KEY) || get(AMOUNT) == 0
                    || get(STAMP) == 0 || get(STAMP) > get(DAY)
                    || get(VER) == 0 || get(VER) > get(SEQ)) {
                return "LINKX";
            }
            if (stage == 'W') {
                if (get(SUSPENSE) != get(AMOUNT)) return "HOLDX";
                if (get(INCOME) < get(FEE)) return "FEESX";
                if (get(TOKEN) != 0 || get(ENDDAY) != 0 || get(ENDVER) != 0
                        || row[RESULT] != 'N') {
                    return "BORDX";
                }
            } else if (get(SUSPENSE) != 0 || get(TOKEN) != get(SAVED)
                    || get(ENDDAY) < get(STAMP) || get(ENDDAY) > get(DAY)
                    || get(ENDVER) != get(VER) + 1 || get(ENDVER) > get(SEQ)
                    || row[RESULT] != stage) {
                return "CLOSX";
            }
        } else {
            return "STAGX";
        }

        char receipt = row[RECEIPT];
        if (receipt == 'N') {
            if (get(REF) != 0 || get(PAID) != 0) return "ORPHX";
        } else if (receipt == 'S' || receipt == 'V') {
            if (stage == 'N' || get(REF) != get(SAVED)) return "ORPHX";
            if (receipt == 'S') {
                if (get(PAID) != get(AMOUNT) || get(REMOTE) < get(PAID)) return "ORPHX";
            } else if (get(PAID) != 0) {
                return "ORPHX";
            }
        } else {
            return "ORPHX";
        }
        if (closed && receipt != stage) return "PAIRX";

        if (row[MARK] == 'N') {
            if (get(CURSOR) != 0 || get(SEEN) != 0) return "CKPTX";
        } else if (!closed || row[MARK] != stage || get(CURSOR) != get(SAVED)
                || get(SEEN) != get(ENDVER)) {
            return "CKPTX";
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
        int principal = 0;
        for (int i = PACKED; i < PACKED + 7; i++) {
            if (row[i] < '0' || row[i] > '9') return "PACKX";
            principal = principal * 10 + (row[i] - '0');
        }
        char sign = row[PACKED + 7];
        if (sign != 'C' && sign != 'F') return "PACKX";
        if (principal == 0) return "ZEROX";
        char flags = row[FLAGS];
        if (row[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITSX";

        if (row[STAGE] != 'N') return get(AMOUNT) == principal ? "DUPLX" : "CONFX";
        if (row[FAULT] == 'I') return "IMSEX";
        if (get(PARENT) == 0 || row[STATUS] == 'X') return "MISSX";
        if (get(PARENT) != get(CHILD)) return "TREEX";
        if (row[STATUS] != 'A') return "STOPX";
        int tier = get(TIER);
        if (tier < 1 || tier > 3) return "TIERX";
        if (get(USED) + principal > get(LIMIT)) return "LIMTX";

        int charge = tariff(principal, tier, flags);
        if (get(BALANCE) < principal + charge) return "FUNDX";
        if (get(SEQ) >= 9998) return "FULLX";
        if (row[FAULT] == 'D') return "RETRX";

        put(BALANCE, get(BALANCE) - principal - charge);
        put(SUSPENSE, principal);
        put(INCOME, get(INCOME) + charge);
        put(SEQ, get(SEQ) + 1);
        row[STAGE] = 'W';
        put(SAVED, get(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, get(DAY));
        put(VER, get(SEQ));
        return "BOOKD";
    }

    private String credit() {
        if (row[FAULT] == 'T') return "TIMEX";
        boolean declined = row[FAULT] == 'V';
        int paid = declined ? 0 : get(AMOUNT);
        row[RECEIPT] = declined ? 'V' : 'S';
        put(REF, get(SAVED));
        put(PAID, paid);
        put(REMOTE, get(REMOTE) + paid);
        return declined ? "DECLO" : "SENDO";
    }

    private String acknowledge() {
        if (get(VER) != get(SEQ) || get(SEQ) >= 9999) return "RACEX";
        if (row[FAULT] == 'D') return "RETRX";
        put(SEQ, get(SEQ) + 1);
        put(SUSPENSE, 0);
        row[STAGE] = row[RECEIPT];
        row[RESULT] = row[RECEIPT];
        put(TOKEN, get(SAVED));
        put(ENDDAY, get(DAY));
        put(ENDVER, get(SEQ));
        if (row[RECEIPT] == 'S') return "DONED";
        put(BALANCE, get(BALANCE) + get(AMOUNT) + get(FEE));
        put(INCOME, get(INCOME) - get(FEE));
        return "UNDOD";
    }

    private String resume() {
        if (row[STAGE] == 'N') return "NONEX";
        if (row[STAGE] == 'W') return row[RECEIPT] == 'N' ? credit() : acknowledge();
        if (row[MARK] != 'N') return "SAMEX";
        if (row[FAULT] == 'K') return "BUSYX";
        row[MARK] = row[STAGE];
        put(CURSOR, get(SAVED));
        put(SEEN, get(ENDVER));
        return "MARKK";
    }

    private String process() {
        String failure = guard();
        if (failure != null) return failure;
        return switch (row[OP]) {
            case 'Q' -> "INQRX";
            case 'P' -> post();
            case 'R' -> resume();
            default -> "OPERX";
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            if (line.length() != 157) return;
            Candidate record = new Candidate(line);
            output.write(record.process());
            output.write(record.row, BALANCE.start(), record.row.length - BALANCE.start());
            output.write('\n');
            output.flush();
        }
    }
}
