package inn;

/** Copybook BIVCEDIT and routine BIVR02: dates, amounts and messages. Amounts are in cents. */
final class Edit {
    static final int OK = 0;
    static final int EMPTY = 4;
    static final int REJECTED = 8;

    private static final int LINE_SIZE = 100;
    private static final int VALUE_SIZE = 20;

    /** ED-SIGN: stays set for the rest of the task once a program allows a sign. */
    boolean signAllowed;
    String dateText = Cobol.spaces(10);
    int date;
    String amountText = Cobol.spaces(12);
    long amount;
    String line = Cobol.spaces(LINE_SIZE);
    int rc;

    boolean ok() {
        return rc == OK;
    }

    /** Request T: screen date to number. */
    void dateToNumber(String text) {
        dateText = Cobol.pad(text, 10);
        line = Cobol.spaces(LINE_SIZE);
        rc = OK;
        date = 0;
        if (Cobol.isBlank(dateText)) {
            rc = EMPTY;
            line = build("BI009E");
            return;
        }
        String year = dateText.substring(0, 4);
        String month = dateText.substring(5, 7);
        String day = dateText.substring(8, 10);
        if (dateText.charAt(4) == '-' && dateText.charAt(7) == '-'
                && Cobol.isNumeric(year) && Cobol.isNumeric(month) && Cobol.isNumeric(day)) {
            int number = Integer.parseInt(year + month + day);
            if (Cobol.validDate(number)) {
                date = number;
                return;
            }
        }
        rc = REJECTED;
        line = build("BI006E");
    }

    /** Request F: stored date to screen form; zero gives spaces. */
    String dateFromNumber(int number) {
        date = number;
        line = Cobol.spaces(LINE_SIZE);
        rc = OK;
        dateText = Cobol.spaces(10);
        if (number != 0) {
            if (Cobol.validDate(number)) {
                dateText = Cobol.screenDate(number);
            } else {
                rc = REJECTED;
            }
        }
        return dateText;
    }

    /** Request A: amount text to cents. */
    void checkAmount(String text) {
        amountText = Cobol.pad(text, 12);
        line = Cobol.spaces(LINE_SIZE);
        rc = OK;
        amount = 0;
        if (Cobol.isBlank(amountText)) {
            rc = EMPTY;
            line = build("BI009E");
            return;
        }
        String t = Cobol.trim(amountText);
        boolean negative = false;
        int pos = 0;
        char first = t.charAt(0);
        if (signAllowed && (first == '+' || first == '-')) {
            negative = first == '-';
            pos = 1;
        }
        int whole = 0;
        int cents = 0;
        int points = 0;
        long value = 0;
        boolean good = true;
        for (; pos < t.length() && good; pos++) {
            char c = t.charAt(pos);
            if (c >= '0' && c <= '9') {
                if (points == 0) {
                    whole++;
                } else {
                    cents++;
                }
                value = value * 10 + (c - '0');
            } else if (c == '.') {
                points++;
            } else {
                good = false;
            }
        }
        if (!good || points > 1 || whole > 7 || cents > 2 || whole + cents == 0) {
            rc = REJECTED;
            line = build("BI008E");
            return;
        }
        for (int i = cents; i < 2; i++) {
            value *= 10;
        }
        amount = negative ? -value : value;
    }

    /** Request E: cents to text without leading spaces. */
    String editAmount(long cents) {
        amount = cents;
        line = Cobol.spaces(LINE_SIZE);
        rc = OK;
        amountText = Cobol.pad(Cobol.trim(Cobol.edit("-------9.99", cents)), 12);
        return amountText;
    }

    /** Request M: the message with its values in the order of the placeholders. */
    String message(String id, String... values) {
        rc = Messages.text(id) == null ? REJECTED : OK;
        line = build(id, values);
        return line;
    }

    private static String build(String id, String... values) {
        String text = Messages.text(id);
        if (text == null) {
            return Cobol.spaces(LINE_SIZE);
        }
        StringBuilder sb = new StringBuilder(id).append(' ');
        int pos = 0;
        int valueNo = 0;
        while (pos < text.length()) {
            int open = text.indexOf("{{", pos);
            if (open < 0) {
                sb.append(text, pos, text.length());
                break;
            }
            sb.append(text, pos, open);
            int close = text.indexOf("}}", open);
            pos = close < 0 ? text.length() : close + 2;
            if (valueNo < values.length) {
                sb.append(Cobol.trimRight(Cobol.pad(values[valueNo], VALUE_SIZE)));
            }
            valueNo++;
        }
        return Cobol.pad(sb.toString(), LINE_SIZE);
    }
}
