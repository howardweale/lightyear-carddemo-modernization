import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Digits(int offset, int width) {}

    private static final int OP = 0;
    private static final Digits KEY = new Digits(1, 6);
    private static final int PACKED = 7;
    private static final int SIGN = 14;
    private static final int FLAGS = 15;
    private static final Digits DAY = new Digits(17, 3);
    private static final int FAULT = 20;

    private static final Digits PARENT = new Digits(21, 6);
    private static final Digits CHILD = new Digits(27, 6);
    private static final int STATUS = 33;
    private static final int TIER = 34;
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

    private final char[] data;
    private char writer = 'X';

    private Candidate(String line) {
        data = line.toCharArray();
    }

    private int get(Digits field) {
        int value = 0;
        int end = field.offset() + field.width();
        for (int i = field.offset(); i < end; i++) {
            value = value * 10 + (data[i] - '0');
        }
        return value;
    }

    private void put(Digits field, int value) {
        for (int i = field.offset() + field.width() - 1; i >= field.offset(); i--) {
            data[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String guard() {
        char stage = data[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = SAVED.offset(); i < RESULT; i++) {
                if (data[i] != '0') return "EMPT";
            }
            if (data[RESULT] != 'N' || get(SUSPENSE) != 0) return "EMPT";
        } else if (stage == 'W' || closed) {
            if (get(KEY) == 0 || get(SAVED) != get(KEY) || get(AMOUNT) == 0
                    || get(STAMP) == 0 || get(STAMP) > get(DAY)
                    || get(VER) == 0 || get(VER) > get(SEQ)) {
                return "LINK";
            }
            if (stage == 'W') {
                if (get(SUSPENSE) != get(AMOUNT)) return "HOLD";
                if (get(INCOME) < get(FEE)) return "FEES";
                if (get(TOKEN) != 0 || get(ENDDAY) != 0 || get(ENDVER) != 0
                        || data[RESULT] != 'N') {
                    return "BORD";
                }
            } else if (get(SUSPENSE) != 0 || get(TOKEN) != get(SAVED)
                    || get(ENDDAY) < get(STAMP) || get(ENDDAY) > get(DAY)
                    || get(ENDVER) != get(VER) + 1 || get(ENDVER) > get(SEQ)
                    || data[RESULT] != stage) {
                return "CLOS";
            }
        } else {
            return "STAG";
        }

        char receipt = data[RECEIPT];
        if (receipt == 'N') {
            if (get(REF) != 0 || get(PAID) != 0) return "ORPH";
        } else if (receipt == 'S' || receipt == 'V') {
            if (stage == 'N' || get(REF) != get(SAVED)) return "ORPH";
            if (receipt == 'S') {
                if (get(PAID) != get(AMOUNT) || get(REMOTE) < get(PAID)) return "ORPH";
            } else if (get(PAID) != 0) {
                return "ORPH";
            }
        } else {
            return "ORPH";
        }
        if (closed && receipt != stage) return "PAIR";

        if (data[MARK] == 'N') {
            if (get(CURSOR) != 0 || get(SEEN) != 0) return "CKPT";
        } else if (!closed || data[MARK] != stage || get(CURSOR) != get(SAVED)
                || get(SEEN) != get(ENDVER)) {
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
        int principal = 0;
        for (int i = PACKED; i < SIGN; i++) {
            if (data[i] < '0' || data[i] > '9') return "PACK";
            principal = principal * 10 + (data[i] - '0');
        }
        if (data[SIGN] != 'C' && data[SIGN] != 'F') return "PACK";
        if (principal == 0) return "ZERO";
        char flags = data[FLAGS];
        if (data[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITS";

        if (data[STAGE] != 'N') return get(AMOUNT) == principal ? "DUPL" : "CONF";
        if (data[FAULT] == 'I') return "IMSE";
        if (get(PARENT) == 0 || data[STATUS] == 'X') return "MISS";
        if (get(PARENT) != get(CHILD)) return "TREE";
        if (data[STATUS] != 'A') return "STOP";
        int tier = data[TIER] - '0';
        if (tier < 1 || tier > 3) return "TIER";
        if (get(USED) + principal > get(LIMIT)) return "LIMT";

        int fee = tariff(principal, tier, flags);
        if (get(BALANCE) < principal + fee) return "FUND";
        if (get(SEQ) >= 9998) return "FULL";
        if (data[FAULT] == 'D') return "RETR";

        writer = 'D';
        put(BALANCE, get(BALANCE) - principal - fee);
        put(SUSPENSE, principal);
        put(INCOME, get(INCOME) + fee);
        put(SEQ, get(SEQ) + 1);
        data[STAGE] = 'W';
        put(SAVED, get(KEY));
        put(AMOUNT, principal);
        put(FEE, fee);
        put(STAMP, get(DAY));
        put(VER, get(SEQ));
        return "BOOK";
    }

    private String credit() {
        if (data[FAULT] == 'T') return "TIME";
        boolean declined = data[FAULT] == 'V';
        int paid = declined ? 0 : get(AMOUNT);
        writer = 'O';
        data[RECEIPT] = declined ? 'V' : 'S';
        put(REF, get(SAVED));
        put(PAID, paid);
        put(REMOTE, get(REMOTE) + paid);
        return declined ? "DECL" : "SEND";
    }

    private String acknowledge() {
        if (get(VER) != get(SEQ) || get(SEQ) >= 9999) return "RACE";
        if (data[FAULT] == 'D') return "RETR";

        writer = 'D';
        put(SEQ, get(SEQ) + 1);
        put(SUSPENSE, 0);
        data[STAGE] = data[RECEIPT];
        data[RESULT] = data[RECEIPT];
        put(TOKEN, get(SAVED));
        put(ENDDAY, get(DAY));
        put(ENDVER, get(SEQ));
        if (data[RECEIPT] == 'S') return "DONE";
        put(BALANCE, get(BALANCE) + get(AMOUNT) + get(FEE));
        put(INCOME, get(INCOME) - get(FEE));
        return "UNDO";
    }

    private String resume() {
        if (data[STAGE] == 'N') return "NONE";
        if (data[STAGE] == 'W') return data[RECEIPT] == 'N' ? credit() : acknowledge();
        if (data[MARK] != 'N') return "SAME";
        if (data[FAULT] == 'K') return "BUSY";

        writer = 'K';
        data[MARK] = data[STAGE];
        put(CURSOR, get(SAVED));
        put(SEEN, get(ENDVER));
        return "MARK";
    }

    private String reply() {
        String code = guard();
        if (code == null) {
            code = switch (data[OP]) {
                case 'Q' -> "INQR";
                case 'P' -> post();
                case 'R' -> resume();
                default -> "OPER";
            };
        }
        return code + writer + new String(data, BALANCE.offset(), data.length - BALANCE.offset());
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            output.write(new Candidate(line).reply());
            output.write('\n');
            output.flush();
        }
    }
}
