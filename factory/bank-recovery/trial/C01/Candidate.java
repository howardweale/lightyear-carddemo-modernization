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
    private static final int SIGN = 14, FLAGS = 15;
    private static final Decimal DAY = new Decimal(17, 3);
    private static final int FAULT = 20;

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

    private final StringBuilder data;
    private char writer = 'X';

    private Candidate(String line) {
        data = new StringBuilder(line);
    }

    private int read(Decimal field) {
        return Integer.parseInt(data, field.start, field.start + field.width, 10);
    }

    private void put(Decimal field, int value) {
        for (int i = field.start + field.width - 1; i >= field.start; i--) {
            data.setCharAt(i, (char) ('0' + value % 10));
            value /= 10;
        }
    }

    private String guard() {
        char stage = data.charAt(STAGE);
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = SAVED.start; i < RESULT; i++) {
                if (data.charAt(i) != '0') return "EMPT";
            }
            if (data.charAt(RESULT) != 'N' || read(SUSPENSE) != 0) return "EMPT";
        } else if (stage == 'W' || closed) {
            int key = read(KEY);
            int day = read(DAY);
            int stamp = read(STAMP);
            int ver = read(VER);
            int seq = read(SEQ);
            if (key == 0 || read(SAVED) != key || read(AMOUNT) == 0
                    || stamp == 0 || stamp > day || ver == 0 || ver > seq) {
                return "LINK";
            }
            if (stage == 'W') {
                if (read(SUSPENSE) != read(AMOUNT)) return "HOLD";
                if (read(INCOME) < read(FEE)) return "FEES";
                if (read(TOKEN) != 0 || read(END_DAY) != 0 || read(END_VER) != 0
                        || data.charAt(RESULT) != 'N') {
                    return "BORD";
                }
            } else {
                int endDay = read(END_DAY);
                int endVer = read(END_VER);
                if (read(SUSPENSE) != 0 || read(TOKEN) != read(SAVED)
                        || endDay < stamp || endDay > day
                        || endVer != ver + 1 || endVer > seq || data.charAt(RESULT) != stage) {
                    return "CLOS";
                }
            }
        } else {
            return "STAG";
        }

        char receipt = data.charAt(RECEIPT);
        int paid = read(PAID);
        switch (receipt) {
            case 'N' -> {
                if (read(REF) != 0 || paid != 0) return "ORPH";
            }
            case 'S', 'V' -> {
                if (stage == 'N' || read(REF) != read(SAVED)) return "ORPH";
                if (receipt == 'S' && (paid != read(AMOUNT) || read(REMOTE) < paid)) return "ORPH";
                if (receipt == 'V' && paid != 0) return "ORPH";
            }
            default -> { return "ORPH"; }
        }
        if (closed && receipt != stage) return "PAIR";

        char mark = data.charAt(MARK);
        if (mark == 'N') {
            if (read(CURSOR) != 0 || read(SEEN) != 0) return "CKPT";
        } else if (!closed || mark != stage || read(CURSOR) != read(SAVED)
                || read(SEEN) != read(END_VER)) {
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
        for (int i = PRINCIPAL.start; i < SIGN; i++) {
            char digit = data.charAt(i);
            if (digit < '0' || digit > '9') return "PACK";
        }
        char sign = data.charAt(SIGN);
        if (sign != 'C' && sign != 'F') return "PACK";
        int principal = read(PRINCIPAL);
        if (principal == 0) return "ZERO";
        char flags = data.charAt(FLAGS);
        if (data.charAt(FLAGS + 1) != '0' || "048C".indexOf(flags) < 0) return "BITS";

        if (data.charAt(STAGE) != 'N') {
            return read(AMOUNT) == principal ? "DUPL" : "CONF";
        }
        char fault = data.charAt(FAULT);
        if (fault == 'I') return "IMSE";
        int parent = read(PARENT);
        if (parent == 0 || data.charAt(STATUS) == 'X') return "MISS";
        if (parent != read(CHILD)) return "TREE";
        if (data.charAt(STATUS) != 'A') return "STOP";
        int tier = read(TIER);
        if (tier < 1 || tier > 3) return "TIER";
        if (read(USED) + principal > read(LIMIT)) return "LIMT";

        int charge = tariff(principal, tier, flags);
        int balance = read(BALANCE);
        if (balance < principal + charge) return "FUND";
        int seq = read(SEQ);
        if (seq >= 9998) return "FULL";
        if (fault == 'D') return "RETR";

        put(BALANCE, balance - principal - charge);
        put(SUSPENSE, principal);
        put(INCOME, read(INCOME) + charge);
        put(SEQ, seq + 1);
        data.setCharAt(STAGE, 'W');
        put(SAVED, read(KEY));
        put(AMOUNT, principal);
        put(FEE, charge);
        put(STAMP, read(DAY));
        put(VER, seq + 1);
        writer = 'D';
        return "BOOK";
    }

    private String credit() {
        char fault = data.charAt(FAULT);
        if (fault == 'T') return "TIME";
        boolean declined = fault == 'V';
        int paid = declined ? 0 : read(AMOUNT);
        data.setCharAt(RECEIPT, declined ? 'V' : 'S');
        put(REF, read(SAVED));
        put(PAID, paid);
        put(REMOTE, read(REMOTE) + paid);
        writer = 'O';
        return declined ? "DECL" : "SEND";
    }

    private String acknowledge() {
        int seq = read(SEQ);
        if (read(VER) != seq || seq >= 9999) return "RACE";
        if (data.charAt(FAULT) == 'D') return "RETR";

        char receipt = data.charAt(RECEIPT);
        put(SEQ, seq + 1);
        put(SUSPENSE, 0);
        data.setCharAt(STAGE, receipt);
        data.setCharAt(RESULT, receipt);
        put(TOKEN, read(SAVED));
        put(END_DAY, read(DAY));
        put(END_VER, seq + 1);
        writer = 'D';
        if (receipt == 'S') return "DONE";
        int fee = read(FEE);
        put(BALANCE, read(BALANCE) + read(AMOUNT) + fee);
        put(INCOME, read(INCOME) - fee);
        return "UNDO";
    }

    private String resume() {
        char stage = data.charAt(STAGE);
        if (stage == 'N') return "NONE";
        if (stage == 'W') {
            return data.charAt(RECEIPT) == 'N' ? credit() : acknowledge();
        }
        if (data.charAt(MARK) != 'N') return "SAME";
        if (data.charAt(FAULT) == 'K') return "BUSY";
        data.setCharAt(MARK, stage);
        put(CURSOR, read(SAVED));
        put(SEEN, read(END_VER));
        writer = 'K';
        return "MARK";
    }

    private String process() {
        String code = guard();
        if (code == null) {
            code = switch (data.charAt(OP)) {
                case 'Q' -> "INQR";
                case 'P' -> post();
                case 'R' -> resume();
                default -> "OPER";
            };
        }
        return code + writer + data.substring(BALANCE.start);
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
