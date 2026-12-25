import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private record Decimal(int offset, int width) {}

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
    private static final Decimal TIER = new Decimal(34, 1);
    private static final Decimal LIMIT = new Decimal(35, 8);
    private static final Decimal USED = new Decimal(43, 8);

    private static final int MUTABLE = 51;
    private static final Decimal BALANCE = new Decimal(MUTABLE, 9);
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
    private static final Decimal ENDDAY = new Decimal(115, 3);
    private static final Decimal ENDVER = new Decimal(118, 4);
    private static final int RESULT = 122;

    private static final int RECEIPT = 123;
    private static final Decimal REF = new Decimal(124, 6);
    private static final Decimal PAID = new Decimal(130, 7);
    private static final Decimal REMOTE = new Decimal(137, 9);

    private static final int MARK = 146;
    private static final Decimal CURSOR = new Decimal(147, 6);
    private static final Decimal SEEN = new Decimal(153, 4);

    private final char[] data;

    private Candidate(String request) {
        data = request.toCharArray();
    }

    private int get(Decimal field) {
        int value = 0;
        int end = field.offset() + field.width();
        for (int i = field.offset(); i < end; i++) {
            value = value * 10 + (data[i] - '0');
        }
        return value;
    }

    private void put(Decimal field, int value) {
        for (int i = field.offset() + field.width() - 1; i >= field.offset(); i--) {
            data[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String reply(String code, char writer) {
        return code + writer + new String(data, MUTABLE, data.length - MUTABLE);
    }

    private String unchanged(String code) {
        return reply(code, 'X');
    }

    private String validate() {
        char stage = data[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = STAGE + 1; i < RESULT; i++) {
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
                        || data[RESULT] != 'N') return "BORD";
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
        for (int i = PRINCIPAL.offset(); i < SIGN; i++) {
            if (data[i] < '0' || data[i] > '9') return unchanged("PACK");
        }
        if (data[SIGN] != 'C' && data[SIGN] != 'F') return unchanged("PACK");
        int principal = get(PRINCIPAL);
        if (principal == 0) return unchanged("ZERO");
        char flags = data[FLAGS];
        if (data[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return unchanged("BITS");

        if (data[STAGE] != 'N') {
            return unchanged(get(AMOUNT) == principal ? "DUPL" : "CONF");
        }
        if (data[FAULT] == 'I') return unchanged("IMSE");
        if (get(PARENT) == 0 || data[STATUS] == 'X') return unchanged("MISS");
        if (get(PARENT) != get(CHILD)) return unchanged("TREE");
        if (data[STATUS] != 'A') return unchanged("STOP");
        int tier = get(TIER);
        if (tier < 1 || tier > 3) return unchanged("TIER");
        if (get(USED) + principal > get(LIMIT)) return unchanged("LIMT");

        int charge = tariff(principal, tier, flags);
        int total = principal + charge;
        if (get(BALANCE) < total) return unchanged("FUND");
        if (get(SEQ) >= 9998) return unchanged("FULL");
        if (data[FAULT] == 'D') return unchanged("RETR");

        int revision = get(SEQ) + 1;
        put(BALANCE, get(BALANCE) - total);
        put(SUSPENSE, principal);
        put(INCOME, get(INCOME) + charge);
        put(SEQ, revision);
        data[STAGE] = 'W';
        put(SAVED, get(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, get(DAY));
        put(VER, revision);
        return reply("BOOK", 'D');
    }

    private String credit() {
        if (data[FAULT] == 'T') return unchanged("TIME");
        boolean refused = data[FAULT] == 'V';
        int paid = refused ? 0 : get(AMOUNT);
        data[RECEIPT] = refused ? 'V' : 'S';
        put(REF, get(SAVED));
        put(PAID, paid);
        put(REMOTE, get(REMOTE) + paid);
        return reply(refused ? "DECL" : "SEND", 'O');
    }

    private String acknowledge() {
        int seq = get(SEQ);
        if (get(VER) != seq || seq >= 9999) return unchanged("RACE");
        if (data[FAULT] == 'D') return unchanged("RETR");

        put(SEQ, seq + 1);
        put(SUSPENSE, 0);
        data[STAGE] = data[RECEIPT];
        data[RESULT] = data[RECEIPT];
        put(TOKEN, get(SAVED));
        put(ENDDAY, get(DAY));
        put(ENDVER, seq + 1);
        if (data[RECEIPT] == 'S') return reply("DONE", 'D');

        put(BALANCE, get(BALANCE) + get(AMOUNT) + get(FEE));
        put(INCOME, get(INCOME) - get(FEE));
        return reply("UNDO", 'D');
    }

    private String resume() {
        if (data[STAGE] == 'N') return unchanged("NONE");
        if (data[STAGE] == 'W') {
            return data[RECEIPT] == 'N' ? credit() : acknowledge();
        }
        if (data[MARK] != 'N') return unchanged("SAME");
        if (data[FAULT] == 'K') return unchanged("BUSY");
        data[MARK] = data[STAGE];
        put(CURSOR, get(SAVED));
        put(SEEN, get(ENDVER));
        return reply("MARK", 'K');
    }

    private String process() {
        String error = validate();
        if (error != null) return unchanged(error);
        return switch (data[OP]) {
            case 'Q' -> unchanged("INQR");
            case 'P' -> post();
            case 'R' -> resume();
            default -> unchanged("OPER");
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            output.write(new Candidate(line).process());
            output.write('\n');
            output.flush();
        }
    }
}
