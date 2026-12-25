import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Field(int start, int end) {}

    private static final int OP = 0;
    private static final Field KEY = new Field(1, 7);
    private static final Field PRINCIPAL = new Field(7, 14);
    private static final int SIGN = 14;
    private static final int FLAGS = 15;
    private static final Field DAY = new Field(17, 20);
    private static final int FAULT = 20;

    private static final Field PARENT = new Field(21, 27);
    private static final Field CHILD = new Field(27, 33);
    private static final int STATUS = 33;
    private static final int TIER = 34;
    private static final Field LIMIT = new Field(35, 43);
    private static final Field USED = new Field(43, 51);

    private static final Field BALANCE = new Field(51, 60);
    private static final Field SUSPENSE = new Field(60, 69);
    private static final Field INCOME = new Field(69, 78);
    private static final Field SEQ = new Field(78, 82);

    private static final int STAGE = 82;
    private static final Field SAVED = new Field(83, 89);
    private static final Field AMOUNT = new Field(89, 96);
    private static final Field FEE = new Field(96, 102);
    private static final Field STAMP = new Field(102, 105);
    private static final Field VER = new Field(105, 109);
    private static final Field TOKEN = new Field(109, 115);
    private static final Field ENDDAY = new Field(115, 118);
    private static final Field ENDVER = new Field(118, 122);
    private static final int RESULT = 122;

    private static final int RECEIPT = 123;
    private static final Field REF = new Field(124, 130);
    private static final Field PAID = new Field(130, 137);
    private static final Field REMOTE = new Field(137, 146);

    private static final int MARK = 146;
    private static final Field CURSOR = new Field(147, 153);
    private static final Field SEEN = new Field(153, 157);

    private final char[] data;

    private Candidate(String line) {
        data = line.toCharArray();
    }

    private int get(Field field) {
        int value = 0;
        for (int i = field.start(); i < field.end(); ++i) {
            value = value * 10 + (data[i] - '0');
        }
        return value;
    }

    private void put(Field field, int value) {
        for (int i = field.end() - 1; i >= field.start(); --i) {
            data[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String guard() {
        char stage = data[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = SAVED.start(); i < RESULT; ++i) {
                if (data[i] != '0') return "EMPTX";
            }
            if (data[RESULT] != 'N' || get(SUSPENSE) != 0) return "EMPTX";
        } else if (stage == 'W' || closed) {
            if (get(KEY) == 0 || get(SAVED) != get(KEY) || get(AMOUNT) == 0
                    || get(STAMP) == 0 || get(STAMP) > get(DAY)
                    || get(VER) == 0 || get(VER) > get(SEQ)) {
                return "LINKX";
            }
            if (stage == 'W') {
                if (get(SUSPENSE) != get(AMOUNT)) return "HOLDX";
                if (get(INCOME) < get(FEE)) return "FEESX";
                if (get(TOKEN) != 0 || get(ENDDAY) != 0
                        || get(ENDVER) != 0 || data[RESULT] != 'N') {
                    return "BORDX";
                }
            } else if (get(SUSPENSE) != 0 || get(TOKEN) != get(SAVED)
                    || get(ENDDAY) < get(STAMP) || get(ENDDAY) > get(DAY)
                    || get(ENDVER) != get(VER) + 1 || get(ENDVER) > get(SEQ)
                    || data[RESULT] != stage) {
                return "CLOSX";
            }
        } else {
            return "STAGX";
        }

        char receipt = data[RECEIPT];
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

        if (data[MARK] == 'N') {
            if (get(CURSOR) != 0 || get(SEEN) != 0) return "CKPTX";
        } else if (!closed || data[MARK] != stage || get(CURSOR) != get(SAVED)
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

    private String submit() {
        for (int i = PRINCIPAL.start(); i < PRINCIPAL.end(); ++i) {
            if (data[i] < '0' || data[i] > '9') return "PACKX";
        }
        if (data[SIGN] != 'C' && data[SIGN] != 'F') return "PACKX";
        int principal = get(PRINCIPAL);
        if (principal == 0) return "ZEROX";
        char flags = data[FLAGS];
        if (data[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITSX";
        if (data[STAGE] != 'N') return get(AMOUNT) == principal ? "DUPLX" : "CONFX";

        if (data[FAULT] == 'I') return "IMSEX";
        if (get(PARENT) == 0 || data[STATUS] == 'X') return "MISSX";
        if (get(PARENT) != get(CHILD)) return "TREEX";
        if (data[STATUS] != 'A') return "STOPX";
        int tier = data[TIER] - '0';
        if (tier < 1 || tier > 3) return "TIERX";
        if (get(USED) + principal > get(LIMIT)) return "LIMTX";

        int charge = tariff(principal, tier, flags);
        int debit = principal + charge;
        if (get(BALANCE) < debit) return "FUNDX";
        if (get(SEQ) >= 9998) return "FULLX";
        if (data[FAULT] == 'D') return "RETRX";

        int revision = get(SEQ) + 1;
        put(BALANCE, get(BALANCE) - debit);
        put(SUSPENSE, principal);
        put(INCOME, get(INCOME) + charge);
        put(SEQ, revision);
        data[STAGE] = 'W';
        put(SAVED, get(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, get(DAY));
        put(VER, revision);
        return "BOOKD";
    }

    private String credit() {
        if (data[FAULT] == 'T') return "TIMEX";
        boolean declined = data[FAULT] == 'V';
        int paid = declined ? 0 : get(AMOUNT);
        data[RECEIPT] = declined ? 'V' : 'S';
        put(REF, get(SAVED));
        put(PAID, paid);
        put(REMOTE, get(REMOTE) + paid);
        return declined ? "DECLO" : "SENDO";
    }

    private String acknowledge() {
        int seq = get(SEQ);
        if (get(VER) != seq || seq >= 9999) return "RACEX";
        if (data[FAULT] == 'D') return "RETRX";

        put(SEQ, seq + 1);
        put(SUSPENSE, 0);
        data[STAGE] = data[RECEIPT];
        put(TOKEN, get(SAVED));
        put(ENDDAY, get(DAY));
        put(ENDVER, seq + 1);
        data[RESULT] = data[RECEIPT];
        if (data[RECEIPT] == 'S') return "DONED";
        put(BALANCE, get(BALANCE) + get(AMOUNT) + get(FEE));
        put(INCOME, get(INCOME) - get(FEE));
        return "UNDOD";
    }

    private String resume() {
        if (data[STAGE] == 'N') return "NONEX";
        if (data[STAGE] == 'W') {
            return data[RECEIPT] == 'N' ? credit() : acknowledge();
        }
        if (data[MARK] != 'N') return "SAMEX";
        if (data[FAULT] == 'K') return "BUSYX";
        data[MARK] = data[STAGE];
        put(CURSOR, get(SAVED));
        put(SEEN, get(ENDVER));
        return "MARKK";
    }

    private String process() {
        String error = guard();
        if (error != null) return error;
        return switch (data[OP]) {
            case 'Q' -> "INQRX";
            case 'P' -> submit();
            case 'R' -> resume();
            default -> "OPERX";
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            Candidate request = new Candidate(line);
            output.write(request.process());
            output.write(request.data, BALANCE.start(), request.data.length - BALANCE.start());
            output.write('\n');
            output.flush();
        }
    }
}
