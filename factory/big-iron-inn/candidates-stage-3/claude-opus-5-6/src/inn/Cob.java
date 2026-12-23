package inn;

import java.time.DateTimeException;
import java.time.LocalDate;

/** COBOL moves, edited pictures and date functions used by all programs. */
final class Cob {
    /** INTEGER-OF-DATE counts from 1601-01-01 as day 1. */
    private static final long DAY_ZERO = LocalDate.of(1600, 12, 31).toEpochDay();
    private static final int LAST_DAY = (int) (LocalDate.of(9999, 12, 31).toEpochDay() - DAY_ZERO);

    private Cob() {
    }

    static String spaces(int n) {
        return n <= 0 ? "" : " ".repeat(n);
    }

    /** Alphanumeric MOVE: left justified, cut or filled with spaces. */
    static String pad(String s, int n) {
        if (s == null) {
            return spaces(n);
        }
        int len = s.length();
        if (len == n) {
            return s;
        }
        return len > n ? s.substring(0, n) : s + spaces(n - len);
    }

    /** An unsigned number in n display digits; high digits are cut. */
    static String num(long v, int n) {
        String s = Long.toString(Math.abs(v));
        if (s.length() > n) {
            return s.substring(s.length() - n);
        }
        return "0".repeat(n - s.length()) + s;
    }

    static boolean blank(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) != ' ') {
                return false;
            }
        }
        return true;
    }

    static String rtrim(String s) {
        int e = s.length();
        while (e > 0 && s.charAt(e - 1) == ' ') {
            e--;
        }
        return s.substring(0, e);
    }

    static String ltrim(String s) {
        int b = 0;
        while (b < s.length() && s.charAt(b) == ' ') {
            b++;
        }
        return s.substring(b);
    }

    /** FUNCTION TRIM; a text of spaces gives a text of length zero. */
    static String trim(String s) {
        return ltrim(rtrim(s));
    }

    /** The class condition NUMERIC of an alphanumeric or unsigned item. */
    static boolean digits(String s) {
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

    /** FUNCTION UPPER-CASE for ASCII letters. */
    static String upper(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(c >= 'a' && c <= 'z' ? (char) (c - 32) : c);
        }
        return b.toString();
    }

    /** The value right justified in n positions; high positions are cut. */
    static String right(String s, int n) {
        if (s.length() >= n) {
            return s.substring(s.length() - n);
        }
        return spaces(n - s.length()) + s;
    }

    /** Picture Z(n-1)9: leading zeros become spaces. */
    static String z9(long v, int n) {
        return right(Long.toString(Long.parseLong(num(v, n))), n);
    }

    /** Cents as digits, a point and two decimals, with a leading minus. */
    static String amount(long cents) {
        long a = Math.abs(cents);
        String s = (a / 100) + "." + num(a % 100, 2);
        return cents < 0 ? "-" + s : s;
    }

    /** Cents with commas between thousands and a leading minus. */
    static String commaAmount(long cents) {
        long a = Math.abs(cents);
        String whole = Long.toString(a / 100);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < whole.length(); i++) {
            if (i > 0 && (whole.length() - i) % 3 == 0) {
                b.append(',');
            }
            b.append(whole.charAt(i));
        }
        b.append('.').append(num(a % 100, 2));
        return cents < 0 ? "-" + b : b.toString();
    }

    /** The amount without the digits left of its last whole ones. */
    static long cut(long cents, int whole) {
        long m = 100;
        for (int i = 0; i < whole; i++) {
            m *= 10;
        }
        return cents % m;
    }

    /** Positions of an amount picture with commas and no sign. */
    private static int width(int whole) {
        return whole + (whole - 1) / 3 + 3;
    }

    /** Picture ZZZ,ZZ9.99 with this number of whole digits; it shows no sign. */
    static String zAmount(long cents, int whole) {
        return right(commaAmount(Math.abs(cut(cents, whole))), width(whole));
    }

    /** Picture -ZZZ,ZZ9.99: the sign keeps the first position. */
    static String fixedMinus(long cents, int whole) {
        return (cut(cents, whole) < 0 ? "-" : " ") + zAmount(cents, whole);
    }

    /** Picture ----,--9.99: a floating minus with commas. */
    static String floatMinus(long cents, int whole) {
        return right(commaAmount(cut(cents, whole)), width(whole) + 1);
    }

    /** Picture -(whole)9.99, which holds whole digits before the point. */
    static String plainMinus(long cents, int whole) {
        return right(amount(cut(cents, whole)), whole + 4);
    }

    /** Picture +9(n).99 of the canonical files; zero gets a plus sign. */
    static String signed(long cents, int whole) {
        long a = Math.abs(cents);
        return (cents < 0 ? "-" : "+") + num(a / 100, whole) + "." + num(a % 100, 2);
    }

    /** The cents of a text sign, digits, point, two decimals. */
    static long parseSigned(String s) {
        int p = s.indexOf('.');
        long v = Long.parseLong(s.substring(1, p)) * 100 + Long.parseLong(s.substring(p + 1));
        return s.charAt(0) == '-' ? -v : v;
    }

    /** COMPUTE ... ROUNDED of num / den: half away from zero. */
    static long roundDiv(long num, long den) {
        long a = Math.abs(num);
        long q = (a * 2 + den) / (den * 2);
        return num < 0 ? -q : q;
    }

    /** FUNCTION TEST-DATE-YYYYMMDD (n) = ZERO. */
    static boolean validDate(int ymd) {
        int y = ymd / 10000;
        if (y < 1601 || y > 9999) {
            return false;
        }
        try {
            LocalDate.of(y, ymd / 100 % 100, ymd % 100);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    /** FUNCTION INTEGER-OF-DATE; zero for a date that is not valid. */
    static int dayOf(int ymd) {
        if (!validDate(ymd)) {
            return 0;
        }
        return (int) (LocalDate.of(ymd / 10000, ymd / 100 % 100, ymd % 100).toEpochDay() - DAY_ZERO);
    }

    /** FUNCTION DATE-OF-INTEGER; zero for a day out of range. */
    static int dateOf(int day) {
        if (day < 1 || day > LAST_DAY) {
            return 0;
        }
        LocalDate d = LocalDate.ofEpochDay(day + DAY_ZERO);
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    /** The next change count: 9999999 wraps to zero. */
    static int nextCount(int count) {
        return count == 9999999 ? 0 : count + 1;
    }
}
