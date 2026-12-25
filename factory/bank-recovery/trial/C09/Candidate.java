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
    private static final int PACKED = 7;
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

    private final char[] row;

    private Candidate(String line) {
        row = line.toCharArray();
    }

    private int get(Decimal field) {
        int value = 0;
        int end = field.start() + field.width();
        for (int i = field.start(); i < end; i++) {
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

    private String reply(String code, char writer) {
        return code + writer + new String(row, BALANCE.start(), row.length - BALANCE.start());
    }

    private String unchanged(String code) {
        return reply(code, 'X');
    }

    private String checkInstruction() {
        char stage = row[STAGE];
        if (stage == 'N') {
            for (int i = SAVED.start(); i < RESULT; i++) {
                if (row[i] != '0') return "EMPT";
            }
            if (row[RESULT] != 'N' || get(SUSPENSE) != 0) return "EMPT";
            return null;
        }
        if (stage != 'W' && stage != 'S' && stage != 'V') return "STAG";
        if (get(KEY) == 0 || get(SAVED) != get(KEY) || get(AMOUNT) == 0
                || get(STAMP) == 0 || get(STAMP) > get(DAY)
                || get(VER) == 0 || get(VER) > get(SEQ)) {
            return "LINK";
        }
        if (stage == 'W') {
            if (get(SUSPENSE) != get(AMOUNT)) return "HOLD";
            if (get(INCOME) < get(FEE)) return "FEES";
            if (get(TOKEN) != 0 || get(ENDDAY) != 0 || get(ENDVER) != 0 || row[RESULT] != 'N') {
                return "BORD";
            }
        } else if (get(SUSPENSE) != 0 || get(TOKEN) != get(SAVED)
                || get(ENDDAY) < get(STAMP) || get(ENDDAY) > get(DAY)
                || get(ENDVER) != get(VER) + 1 || get(ENDVER) > get(SEQ)
                || row[RESULT] != stage) {
            return "CLOS";
        }
        return null;
    }

    private String checkRecord() {
        String error = checkInstruction();
        if (error != null) return error;

        char stage = row[STAGE];
        char receipt = row[RECEIPT];
        int paid = get(PAID);
        switch (receipt) {
            case 'N' -> {
                if (get(REF) != 0 || paid != 0) return "ORPH";
            }
            case 'S', 'V' -> {
                if (stage == 'N' || get(REF) != get(SAVED)) return "ORPH";
                if (receipt == 'S' && (paid != get(AMOUNT) || get(REMOTE) < paid)) return "ORPH";
                if (receipt == 'V' && paid != 0) return "ORPH";
            }
            default -> {
                return "ORPH";
            }
        }
        boolean closed = stage == 'S' || stage == 'V';
        if (closed && receipt != stage) return "PAIR";
        if (row[MARK] == 'N') {
            if (get(CURSOR) != 0 || get(SEEN) != 0) return "CKPT";
        } else if (!closed || row[MARK] != stage || get(CURSOR) != get(SAVED)
                || get(SEEN) != get(ENDVER)) {
            return "CKPT";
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
        int principal = 0;
        for (int i = PACKED; i < PACKED + 7; i++) {
            if (row[i] < '0' || row[i] > '9') return unchanged("PACK");
            principal = principal * 10 + (row[i] - '0');
        }
        char sign = row[PACKED + 7];
        if (sign != 'C' && sign != 'F') return unchanged("PACK");
        if (principal == 0) return unchanged("ZERO");
        char flags = row[FLAGS];
        if (row[FLAGS + 1] != '0' || (flags != '0' && flags != '4' && flags != '8' && flags != 'C')) {
            return unchanged("BITS");
        }
        if (row[STAGE] != 'N') {
            return unchanged(get(AMOUNT) == principal ? "DUPL" : "CONF");
        }
        if (row[FAULT] == 'I') return unchanged("IMSE");
        if (get(PARENT) == 0 || row[STATUS] == 'X') return unchanged("MISS");
        if (get(PARENT) != get(CHILD)) return unchanged("TREE");
        if (row[STATUS] != 'A') return unchanged("STOP");
        if (row[TIER] < '1' || row[TIER] > '3') return unchanged("TIER");
        if (get(USED) + principal > get(LIMIT)) return unchanged("LIMT");

        int charge = tariff(principal, flags);
        int revision = get(SEQ);
        if (get(BALANCE) < principal + charge) return unchanged("FUND");
        if (revision >= 9998) return unchanged("FULL");
        if (row[FAULT] == 'D') return unchanged("RETR");

        put(BALANCE, get(BALANCE) - principal - charge);
        put(SUSPENSE, principal);
        put(INCOME, get(INCOME) + charge);
        put(SEQ, revision + 1);
        row[STAGE] = 'W';
        put(SAVED, get(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, get(DAY));
        put(VER, revision + 1);
        return reply("BOOK", 'D');
    }

    private String credit() {
        if (row[FAULT] == 'T') return unchanged("TIME");
        boolean declined = row[FAULT] == 'V';
        int paid = declined ? 0 : get(AMOUNT);
        row[RECEIPT] = declined ? 'V' : 'S';
        put(REF, get(SAVED));
        put(PAID, paid);
        put(REMOTE, get(REMOTE) + paid);
        return reply(declined ? "DECL" : "SEND", 'O');
    }

    private String acknowledge() {
        int revision = get(SEQ);
        if (get(VER) != revision || revision >= 9999) return unchanged("RACE");
        if (row[FAULT] == 'D') return unchanged("RETR");

        put(SEQ, revision + 1);
        put(SUSPENSE, 0);
        row[STAGE] = row[RECEIPT];
        row[RESULT] = row[RECEIPT];
        put(TOKEN, get(SAVED));
        put(ENDDAY, get(DAY));
        put(ENDVER, revision + 1);
        if (row[RECEIPT] == 'S') return reply("DONE", 'D');
        put(BALANCE, get(BALANCE) + get(AMOUNT) + get(FEE));
        put(INCOME, get(INCOME) - get(FEE));
        return reply("UNDO", 'D');
    }

    private String resume() {
        if (row[STAGE] == 'N') return unchanged("NONE");
        if (row[STAGE] == 'W') {
            return row[RECEIPT] == 'N' ? credit() : acknowledge();
        }
        if (row[MARK] != 'N') return unchanged("SAME");
        if (row[FAULT] == 'K') return unchanged("BUSY");
        row[MARK] = row[STAGE];
        put(CURSOR, get(SAVED));
        put(SEEN, get(ENDVER));
        return reply("MARK", 'K');
    }

    private String process() {
        String error = checkRecord();
        if (error != null) return unchanged(error);
        return switch (row[OP]) {
            case 'Q' -> unchanged("INQR");
            case 'P' -> post();
            case 'R' -> resume();
            default -> unchanged("OPER");
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null) {
            output.write(new Candidate(line).process());
            output.write('\n');
            output.flush();
        }
    }
}
