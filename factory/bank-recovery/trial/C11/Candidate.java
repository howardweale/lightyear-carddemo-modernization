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

    private Candidate(String line) {
        data = line.toCharArray();
    }

    private int read(Decimal field) {
        int value = 0;
        int end = field.start() + field.width();
        for (int i = field.start(); i < end; i++) {
            value = value * 10 + (data[i] - '0');
        }
        return value;
    }

    private void put(Decimal field, int value) {
        for (int i = field.start() + field.width() - 1; i >= field.start(); i--) {
            data[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }

    private String guard() {
        char stage = data[STAGE];
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            for (int i = SAVED.start(); i < RESULT; i++) {
                if (data[i] != '0') return "EMPT";
            }
            if (data[RESULT] != 'N' || read(SUSPENSE) != 0) return "EMPT";
        } else if (stage == 'W' || closed) {
            int key = read(KEY);
            int amount = read(AMOUNT);
            int stamp = read(STAMP);
            int day = read(DAY);
            int ver = read(VER);
            int seq = read(SEQ);
            if (key == 0 || read(SAVED) != key || amount == 0
                    || stamp == 0 || stamp > day || ver == 0 || ver > seq) {
                return "LINK";
            }
            if (stage == 'W') {
                if (read(SUSPENSE) != amount) return "HOLD";
                if (read(INCOME) < read(FEE)) return "FEES";
                if (read(TOKEN) != 0 || read(ENDDAY) != 0
                        || read(ENDVER) != 0 || data[RESULT] != 'N') {
                    return "BORD";
                }
            } else {
                int endDay = read(ENDDAY);
                int endVer = read(ENDVER);
                if (read(SUSPENSE) != 0 || read(TOKEN) != read(SAVED)
                        || endDay < stamp || endDay > day
                        || endVer != ver + 1 || endVer > seq || data[RESULT] != stage) {
                    return "CLOS";
                }
            }
        } else {
            return "STAG";
        }

        char receipt = data[RECEIPT];
        int ref = read(REF);
        int paid = read(PAID);
        if (receipt == 'N') {
            if (ref != 0 || paid != 0) return "ORPH";
        } else if (receipt == 'S' || receipt == 'V') {
            if (stage == 'N' || ref != read(SAVED)) return "ORPH";
            if (receipt == 'S' && (paid != read(AMOUNT) || read(REMOTE) < paid)) {
                return "ORPH";
            }
            if (receipt == 'V' && paid != 0) return "ORPH";
        } else {
            return "ORPH";
        }
        if (closed && receipt != stage) return "PAIR";

        if (data[MARK] == 'N') {
            if (read(CURSOR) != 0 || read(SEEN) != 0) return "CKPT";
        } else if (!closed || data[MARK] != stage || read(CURSOR) != read(SAVED)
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
        int fee = (principal * factor + 5000) / 10000;
        fee = Math.min(3500, Math.max(9, fee));
        if (flags == '4' || flags == 'C') fee /= 2;
        if (flags == '8' || flags == 'C') fee += 75;
        return fee;
    }

    private String post() {
        for (int i = PRINCIPAL.start(); i < SIGN; i++) {
            if (data[i] < '0' || data[i] > '9') return "PACKX";
        }
        if (data[SIGN] != 'C' && data[SIGN] != 'F') return "PACKX";
        int principal = read(PRINCIPAL);
        if (principal == 0) return "ZEROX";
        char flags = data[FLAGS];
        if (data[FLAGS + 1] != '0' || "048C".indexOf(flags) < 0) return "BITSX";

        if (data[STAGE] != 'N') {
            return read(AMOUNT) == principal ? "DUPLX" : "CONFX";
        }
        if (data[FAULT] == 'I') return "IMSEX";
        int parent = read(PARENT);
        if (parent == 0 || data[STATUS] == 'X') return "MISSX";
        if (parent != read(CHILD)) return "TREEX";
        if (data[STATUS] != 'A') return "STOPX";
        int tier = data[TIER] - '0';
        if (tier < 1 || tier > 3) return "TIERX";
        if (read(USED) + principal > read(LIMIT)) return "LIMTX";

        int fee = tariff(principal, tier, flags);
        int balance = read(BALANCE);
        if (balance < principal + fee) return "FUNDX";
        int seq = read(SEQ);
        if (seq >= 9998) return "FULLX";
        if (data[FAULT] == 'D') return "RETRX";

        put(BALANCE, balance - principal - fee);
        put(SUSPENSE, principal);
        put(INCOME, read(INCOME) + fee);
        put(SEQ, seq + 1);
        data[STAGE] = 'W';
        put(SAVED, read(KEY));
        put(AMOUNT, principal);
        put(FEE, fee);
        put(STAMP, read(DAY));
        put(VER, seq + 1);
        return "BOOKD";
    }

    private String credit() {
        if (data[FAULT] == 'T') return "TIMEX";
        boolean declined = data[FAULT] == 'V';
        int paid = declined ? 0 : read(AMOUNT);
        data[RECEIPT] = declined ? 'V' : 'S';
        put(REF, read(SAVED));
        put(PAID, paid);
        put(REMOTE, read(REMOTE) + paid);
        return declined ? "DECLO" : "SENDO";
    }

    private String acknowledge() {
        int seq = read(SEQ);
        if (read(VER) != seq || seq >= 9999) return "RACEX";
        if (data[FAULT] == 'D') return "RETRX";

        put(SEQ, seq + 1);
        put(SUSPENSE, 0);
        data[STAGE] = data[RECEIPT];
        data[RESULT] = data[RECEIPT];
        put(TOKEN, read(SAVED));
        put(ENDDAY, read(DAY));
        put(ENDVER, seq + 1);
        if (data[RECEIPT] == 'S') return "DONED";
        put(BALANCE, read(BALANCE) + read(AMOUNT) + read(FEE));
        put(INCOME, read(INCOME) - read(FEE));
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
        put(CURSOR, read(SAVED));
        put(SEEN, read(ENDVER));
        return "MARKK";
    }

    private String process() {
        String error = guard();
        if (error != null) return error + "X";
        return switch (data[OP]) {
            case 'Q' -> "INQRX";
            case 'P' -> post();
            case 'R' -> resume();
            default -> "OPERX";
        };
    }

    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));
        String line;
        while ((line = in.readLine()) != null) {
            if (line.length() != 157 || line.charAt(156) == ' ') return;
            Candidate request = new Candidate(line);
            out.write(request.process());
            out.write(request.data, BALANCE.start(), request.data.length - BALANCE.start());
            out.write('\n');
            out.flush();
        }
    }
}
