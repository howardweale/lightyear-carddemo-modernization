package inn;

import java.time.DateTimeException;
import java.time.LocalDate;

/** The few COBOL rules the programs rely on: fixed-width text, edit pictures, dates and rounding. */
final class Cobol {
    private Cobol() {
    }

    /** Day 0 of INTEGER-OF-DATE, so that 1601-01-01 is day 1. */
    private static final long DAY_ZERO = LocalDate.of(1600, 12, 31).toEpochDay();

    /** MOVE to PIC X(width): left-justified, filled with spaces, cut on the right. */
    static String pad(String text, int width) {
        String s = text == null ? "" : text;
        if (s.length() > width) {
            return s.substring(0, width);
        }
        if (s.length() == width) {
            return s;
        }
        StringBuilder sb = new StringBuilder(width);
        sb.append(s);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }

    static String spaces(int width) {
        return pad("", width);
    }

    static boolean isBlank(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) != ' ') {
                return false;
            }
        }
        return true;
    }

    /** COBOL compare of alphanumeric items: the shorter one counts as filled with spaces. */
    static boolean same(String a, String b) {
        int width = Math.max(a.length(), b.length());
        return pad(a, width).equals(pad(b, width));
    }

    static String trimRight(String s) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == ' ') {
            end--;
        }
        return s.substring(0, end);
    }

    /** FUNCTION TRIM: leading and trailing spaces only. All spaces give a zero-length text. */
    static String trim(String s) {
        String t = trimRight(s);
        int start = 0;
        while (start < t.length() && t.charAt(start) == ' ') {
            start++;
        }
        return t.substring(start);
    }

    /** PIC 9(width): unsigned, high-order digits cut. */
    static String digits(long value, int width) {
        String s = Long.toString(Math.abs(value));
        if (s.length() > width) {
            return s.substring(s.length() - width);
        }
        StringBuilder sb = new StringBuilder(width);
        for (int i = s.length(); i < width; i++) {
            sb.append('0');
        }
        return sb.append(s).toString();
    }

    /** IS NUMERIC on an alphanumeric item: digits only. */
    static boolean isNumeric(String s) {
        if (s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /** INSPECT ... REPLACING ALL '_' BY SPACE ALL LOW-VALUE BY SPACE, on a received field. */
    static String clean(String received, int width) {
        if (received == null) {
            return spaces(width);
        }
        return pad(received, width).replace('_', ' ').replace('\0', ' ');
    }

    /** FUNCTION UPPER-CASE. */
    static String upper(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c >= 'a' && c <= 'z' ? (char) (c - 32) : c);
        }
        return sb.toString();
    }

    /** Keeps the low-order digits, as a store without ON SIZE ERROR does. */
    static long fit(long value, int digits) {
        long limit = 1;
        for (int i = 0; i < digits; i++) {
            limit *= 10;
        }
        return value % limit;
    }

    static int fitInt(long value, int digits) {
        return (int) fit(value, digits);
    }

    /** ROUNDED division, half away from zero. The divisor is positive. */
    static long divideRounded(long dividend, long divisor) {
        long magnitude = (2 * Math.abs(dividend) + divisor) / (2 * divisor);
        return dividend < 0 ? -magnitude : magnitude;
    }

    // Dates as CCYYMMDD numbers -------------------------------------------------------------

    /** TEST-DATE-YYYYMMDD gives zero. */
    static boolean validDate(int date) {
        int year = date / 10000;
        if (year < 1601 || year > 9999) {
            return false;
        }
        try {
            LocalDate.of(year, date / 100 % 100, date % 100);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    static int integerOfDate(int date) {
        LocalDate d = LocalDate.of(date / 10000, date / 100 % 100, date % 100);
        return (int) (d.toEpochDay() - DAY_ZERO);
    }

    static int dateOfInteger(int day) {
        LocalDate d = LocalDate.ofEpochDay(day + DAY_ZERO);
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    /** CCYYMMDD to YYYY-MM-DD without a check; zero gives spaces. */
    static String screenDate(int date) {
        if (date == 0) {
            return spaces(10);
        }
        String s = digits(date, 8);
        return s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6, 8);
    }

    // Edit pictures -------------------------------------------------------------------------

    /**
     * MOVE of a number to an edited item. The value is scaled by the decimals of the picture.
     * Handles Z, 9, comma, point, one fixed leading minus and a floating minus.
     */
    static String edit(String picture, long value) {
        int minus = 0;
        int digitCount = 0;
        for (int i = 0; i < picture.length(); i++) {
            char p = picture.charAt(i);
            if (p == '-') {
                minus++;
            } else if (p == 'Z' || p == '9') {
                digitCount++;
            }
        }
        boolean floating = minus > 1;
        if (floating) {
            digitCount += minus - 1;
        }
        String source = digits(value, digitCount);
        boolean negative = value < 0 && fit(value, digitCount) != 0;
        char[] out = new char[picture.length()];
        boolean suppress = true;
        int firstShown = -1;
        int next = 0;
        boolean floatSeen = false;
        for (int i = 0; i < picture.length(); i++) {
            char p = picture.charAt(i);
            char c;
            if (p == '-' && !floating) {
                out[i] = negative ? '-' : ' ';
                continue;
            }
            if (p == '-' && !floatSeen) {
                floatSeen = true;
                out[i] = ' ';
                continue;
            }
            if (p == ',') {
                c = suppress ? ' ' : ',';
            } else if (p == '.') {
                suppress = false;
                c = '.';
            } else {
                char d = source.charAt(next++);
                if (p == '9' || d != '0') {
                    suppress = false;
                }
                c = suppress ? ' ' : d;
            }
            if (!suppress && firstShown < 0) {
                firstShown = i;
            }
            out[i] = c;
        }
        if (floating && negative && firstShown > 0) {
            out[firstShown - 1] = '-';
        }
        return new String(out);
    }

    // Number fields of the screens ----------------------------------------------------------

    static final int NUMBER_EMPTY = -1;
    static final int NUMBER_BAD = -2;

    /**
     * PARSE-NUMBER of the programs: spaces around the number are dropped and only digits may be
     * left. Returns the value, NUMBER_EMPTY or NUMBER_BAD.
     */
    static int parseNumber(String text) {
        String t = trim(text);
        if (t.isEmpty()) {
            return NUMBER_EMPTY;
        }
        if (!isNumeric(t)) {
            return NUMBER_BAD;
        }
        return Integer.parseInt(t);
    }

    /** CHANGE-COUNT wraps from 9999999 to 0. */
    static int nextCount(int count) {
        return count == 9999999 ? 0 : count + 1;
    }

    /** Last name, comma, space and first name, cut to the width. */
    static String fullName(String last, String first, int width) {
        return pad(trim(last) + ", " + trim(first), width);
    }
}
