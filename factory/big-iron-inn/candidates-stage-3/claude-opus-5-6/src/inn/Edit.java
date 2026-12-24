package inn;

/**
 * BIVR02, the edit services. One instance is one copy of the area BIVCEDIT,
 * so a program sees the values it left there before.
 */
final class Edit {
    static final int OK = 0;
    static final int EMPTY = 4;
    static final int REJECTED = 8;

    /** ED-SIGN: a sign may start an amount. */
    boolean signAllowed;
    /** ED-DATE-TEXT, 10 characters. */
    String dateText = Cob.spaces(10);
    /** ED-DATE. */
    int date;
    /** ED-AMOUNT-TEXT, 12 characters. */
    String amountText = Cob.spaces(12);
    /** ED-AMOUNT in cents. */
    long amount;
    /** ED-MSG-LINE, 100 characters. */
    String msgLine = Cob.spaces(100);
    int rc;

    boolean ok() {
        return rc == OK;
    }

    /** Function T; function D differs only in leaving ED-DATE alone. */
    boolean dateToNumber(String text) {
        dateText = Cob.pad(text, 10);
        start();
        int d = checkScreenDate();
        date = rc == OK ? d : 0;
        return rc == OK;
    }

    /** Function F: a stored date as YYYY-MM-DD; zero gives spaces. */
    String dateFromNumber(int stored) {
        date = stored;
        start();
        dateText = Cob.spaces(10);
        if (stored != 0) {
            if (Cob.validDate(stored)) {
                String s = Cob.num(stored, 8);
                dateText = s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6);
            } else {
                rc = REJECTED;
            }
        }
        return dateText;
    }

    /** Function A: checks and parses an amount text. */
    boolean checkAmount(String text) {
        amountText = Cob.pad(text, 12);
        start();
        amount = 0;
        if (Cob.blank(amountText)) {
            rc = EMPTY;
            msgLine = build("BI009E", new String[0]);
            return false;
        }
        String s = Cob.trim(amountText);
        int i = 0;
        boolean negative = false;
        if (signAllowed && (s.charAt(0) == '+' || s.charAt(0) == '-')) {
            negative = s.charAt(0) == '-';
            i = 1;
        }
        int whole = 0;
        int cents = 0;
        int points = 0;
        boolean good = true;
        long value = 0;
        for (; i < s.length() && good; i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                if (points == 0) {
                    whole++;
                } else {
                    cents++;
                }
                if (whole <= 7 && cents <= 2) {
                    value = value * 10 + (c - '0');
                }
            } else if (c == '.') {
                points++;
            } else {
                good = false;
            }
        }
        if (points > 1 || whole > 7 || cents > 2 || whole + cents == 0) {
            good = false;
        }
        if (!good) {
            rc = REJECTED;
            msgLine = build("BI008E", new String[0]);
            return false;
        }
        for (int k = cents; k < 2; k++) {
            value *= 10;
        }
        amount = negative ? -value : value;
        return true;
    }

    /** Function E: an amount without leading spaces, in 12 characters. */
    String editAmount(long cents) {
        amount = Cob.cut(cents, 7);
        start();
        amountText = Cob.pad(Cob.amount(amount), 12);
        return amountText;
    }

    /** Function M: the message line of an identifier and its values. */
    String message(String id, String... values) {
        start();
        String line = build(id, values);
        if (line == null) {
            rc = REJECTED;
            line = Cob.spaces(100);
        }
        msgLine = line;
        return line;
    }

    private void start() {
        msgLine = Cob.spaces(100);
        rc = OK;
    }

    private int checkScreenDate() {
        if (Cob.blank(dateText)) {
            rc = EMPTY;
            msgLine = build("BI009E", new String[0]);
            return 0;
        }
        String y = dateText.substring(0, 4);
        String m = dateText.substring(5, 7);
        String d = dateText.substring(8, 10);
        if (dateText.charAt(4) == '-' && dateText.charAt(7) == '-'
                && Cob.digits(y) && Cob.digits(m) && Cob.digits(d)) {
            int n = Integer.parseInt(y + m + d);
            if (Cob.validDate(n)) {
                return n;
            }
        }
        rc = REJECTED;
        msgLine = build("BI006E", new String[0]);
        return 0;
    }

    /** Each placeholder takes the next value, cut to 20 characters. */
    private static String build(String id, String[] values) {
        String text = Messages.text(id);
        if (text == null) {
            return null;
        }
        StringBuilder b = new StringBuilder(id).append(' ');
        int p = 0;
        int v = 0;
        while (p < text.length()) {
            int q = text.indexOf("{{", p);
            if (q < 0) {
                b.append(text, p, text.length());
                break;
            }
            b.append(text, p, q);
            p = text.indexOf("}}", q) + 2;
            if (v < values.length && v < 4) {
                b.append(Cob.rtrim(Cob.pad(values[v], 20)));
            }
            v++;
        }
        return Cob.pad(b.toString(), 100);
    }
}
