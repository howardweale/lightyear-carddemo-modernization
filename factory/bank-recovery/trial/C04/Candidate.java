import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public final class Candidate {
    private static final int LEDGER = 51;
    private static final int ITEM = 82;
    private static final int TOKEN = 109;
    private static final int RESULT = 122;
    private static final int CREDIT = 123;
    private static final int RESTART = 146;

    private final String line;
    private final int key, day;
    private final char fault;
    private final int balance, suspense, income, seq;
    private final char stage, result;
    private final int saved, amount, fee, stamp, ver, token, endDay, endVer;
    private final char receipt, mark;
    private final int ref, paid, remote, cursor, seen;

    private Candidate(String line) {
        this.line = line;
        key = number(1, 7);
        day = number(17, 20);
        fault = line.charAt(20);

        balance = number(LEDGER, 60);
        suspense = number(60, 69);
        income = number(69, 78);
        seq = number(78, ITEM);

        stage = line.charAt(ITEM);
        saved = number(83, 89);
        amount = number(89, 96);
        fee = number(96, 102);
        stamp = number(102, 105);
        ver = number(105, TOKEN);
        token = number(TOKEN, 115);
        endDay = number(115, 118);
        endVer = number(118, RESULT);
        result = line.charAt(RESULT);

        receipt = line.charAt(CREDIT);
        ref = number(124, 130);
        paid = number(130, 137);
        remote = number(137, RESTART);

        mark = line.charAt(RESTART);
        cursor = number(147, 153);
        seen = number(153, 157);
    }

    private int number(int start, int end) {
        return Integer.parseInt(line, start, end, 10);
    }

    private static String digits(int value, int width) {
        String s = Integer.toString(value);
        return "0".repeat(width - s.length()) + s;
    }

    private String unchanged(String code) {
        return code + "X" + line.substring(LEDGER);
    }

    private String guard() {
        boolean closed = stage == 'S' || stage == 'V';
        if (stage == 'N') {
            if (suspense != 0 || result != 'N') return "EMPT";
            for (int i = ITEM + 1; i < RESULT; i++) {
                if (line.charAt(i) != '0') return "EMPT";
            }
        } else if (stage == 'W' || closed) {
            if (key == 0 || saved != key || amount == 0 || stamp == 0 || stamp > day
                    || ver == 0 || ver > seq) return "LINK";
            if (stage == 'W') {
                if (suspense != amount) return "HOLD";
                if (income < fee) return "FEES";
                if (token != 0 || endDay != 0 || endVer != 0 || result != 'N') return "BORD";
            } else if (suspense != 0 || token != saved || endDay < stamp || endDay > day
                    || endVer != ver + 1 || endVer > seq || result != stage) {
                return "CLOS";
            }
        } else {
            return "STAG";
        }

        boolean validReceipt = switch (receipt) {
            case 'N' -> ref == 0 && paid == 0;
            case 'S' -> stage != 'N' && ref == saved && paid == amount && remote >= paid;
            case 'V' -> stage != 'N' && ref == saved && paid == 0;
            default -> false;
        };
        if (!validReceipt) return "ORPH";
        if (closed && receipt != stage) return "PAIR";

        if (mark == 'N') {
            if (cursor != 0 || seen != 0) return "CKPT";
        } else if (!closed || mark != stage || cursor != saved || seen != endVer) {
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

    private String ledgerReply(String code, int spendable, int reserved, int fees, String item) {
        return code + "D" + digits(spendable, 9) + digits(reserved, 9) + digits(fees, 9)
                + digits(seq + 1, 4) + item + line.substring(CREDIT);
    }

    private String post() {
        for (int i = 7; i < 14; i++) {
            char digit = line.charAt(i);
            if (digit < '0' || digit > '9') return unchanged("PACK");
        }
        char sign = line.charAt(14);
        if (sign != 'C' && sign != 'F') return unchanged("PACK");
        int principal = number(7, 14);
        if (principal == 0) return unchanged("ZERO");
        char flags = line.charAt(15);
        if (line.charAt(16) != '0' || "048C".indexOf(flags) < 0) return unchanged("BITS");
        if (stage != 'N') return unchanged(amount == principal ? "DUPL" : "CONF");

        if (fault == 'I') return unchanged("IMSE");
        int parent = number(21, 27);
        char status = line.charAt(33);
        if (parent == 0 || status == 'X') return unchanged("MISS");
        if (parent != number(27, 33)) return unchanged("TREE");
        if (status != 'A') return unchanged("STOP");
        int tier = line.charAt(34) - '0';
        if (tier < 1 || tier > 3) return unchanged("TIER");
        int limit = number(35, 43);
        int used = number(43, LEDGER);
        if (used + principal > limit) return unchanged("LIMT");

        int charge = tariff(principal, tier, flags);
        if (balance < principal + charge) return unchanged("FUND");
        if (seq >= 9998) return unchanged("FULL");
        if (fault == 'D') return unchanged("RETR");
        String item = "W" + digits(key, 6) + digits(principal, 7) + digits(charge, 6)
                + digits(day, 3) + digits(seq + 1, 4) + line.substring(TOKEN, CREDIT);
        return ledgerReply("BOOK", balance - principal - charge, principal, income + charge, item);
    }

    private String credit() {
        if (fault == 'T') return unchanged("TIME");
        boolean refused = fault == 'V';
        int payment = refused ? 0 : amount;
        String posting = (refused ? "V" : "S") + digits(saved, 6)
                + digits(payment, 7) + digits(remote + payment, 9);
        return (refused ? "DECLO" : "SENDO") + line.substring(LEDGER, CREDIT)
                + posting + line.substring(RESTART);
    }

    private String acknowledge() {
        if (ver != seq || seq >= 9999) return unchanged("RACE");
        if (fault == 'D') return unchanged("RETR");
        String item = receipt + line.substring(ITEM + 1, TOKEN) + digits(saved, 6)
                + digits(day, 3) + digits(seq + 1, 4) + receipt;
        if (receipt == 'S') return ledgerReply("DONE", balance, 0, income, item);
        return ledgerReply("UNDO", balance + amount + fee, 0, income - fee, item);
    }

    private String resume() {
        if (stage == 'N') return unchanged("NONE");
        if (stage == 'W') return receipt == 'N' ? credit() : acknowledge();
        if (mark != 'N') return unchanged("SAME");
        if (fault == 'K') return unchanged("BUSY");
        return "MARKK" + line.substring(LEDGER, RESTART) + stage + digits(saved, 6) + digits(endVer, 4);
    }

    private String process() {
        String error = guard();
        if (error != null) return unchanged(error);
        return switch (line.charAt(0)) {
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
