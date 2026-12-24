package inn;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Locale;

// One char per storage byte. A group, its children and its redefinitions
// are views of the same array. Only elementary numeric moves convert data.
class Cobol {
    static final Character LOW = '\0', HIGH = '\377';
    private final char[] bytes, defaults;

    Cobol(int size) {
        bytes = new char[size];
        Arrays.fill(bytes, ' ');
        defaults = bytes.clone();
    }

    private enum Kind { TEXT, DISPLAY, PACKED, BINARY, EDITED }

    final class Field {
        final int offset, width, digits, scale;
        final boolean signed;
        final Kind kind;
        final String mask;

        Field(int offset, int width, Kind kind, int digits, int scale, boolean signed, String mask) {
            this.offset = offset;
            this.width = width;
            this.kind = kind;
            this.digits = digits;
            this.scale = scale;
            this.signed = signed;
            this.mask = mask;
        }

        Field at(Object index, int stride) {
            int distance = (asInt(index) - 1) * stride;
            return new Field(offset + distance, width, kind, digits, scale, signed, mask);
        }

        Field part(Object start, Object size) {
            return text(offset + asInt(start) - 1, asInt(size));
        }

        Field part(Object start) {
            return part(start, width - asInt(start) + 1);
        }

        void initialize() {
            System.arraycopy(defaults, offset, bytes, offset, width);
        }

        String raw() {
            return new String(bytes, offset, width);
        }

        void put(String s) {
            int n = Math.min(s.length(), width);
            s.getChars(0, n, bytes, offset);
            Arrays.fill(bytes, offset + n, offset + width, ' ');
        }

        boolean isNumber() {
            return digits != 0;
        }

        int integer() {
            return scale == 0 ? (int) units() : decimalValue().intValue();
        }

        BigDecimal decimalValue() {
            return isNumber() ? BigDecimal.valueOf(units(), scale) : decimal(raw().strip());
        }

        private long units() {
            long v = 0;
            int end = offset + width;
            switch (kind) {
                case PACKED -> {
                    for (int i = offset; i < end - 1; i++) {
                        int b = bytes[i];
                        v = v * 100 + (b >> 4) * 10 + (b & 15);
                    }
                    int last = bytes[end - 1];
                    v = v * 10 + (last >> 4);
                    return (last & 15) == 13 ? -v : v;
                }
                case BINARY -> {
                    if (signed && bytes[offset] >= 128) v = -1;
                    for (int i = offset; i < end; i++) v = (v << 8) | bytes[i];
                    return v;
                }
                case DISPLAY -> {
                    for (int i = offset; i < end; i++) {
                        char ch = bytes[i];
                        if (signed && i == end - 1 && ch >= 'p' && ch <= 'y')
                            return -(v * 10 + (ch - 'p'));
                        v = v * 10 + (ch & 15);
                    }
                    return v;
                }
                default -> throw new IllegalStateException();
            }
        }

        private void store(long value) {
            boolean negative = signed && value < 0;
            long magnitude = Math.abs(value);
            int i = offset + width;
            switch (kind) {
                case BINARY -> {
                    long v = negative ? -magnitude : magnitude;
                    while (i > offset) {
                        bytes[--i] = (char) (v & 255);
                        v >>= 8;
                    }
                }
                case PACKED -> {
                    int sign = negative ? 13 : signed ? 12 : 15;
                    bytes[--i] = (char) (16 * (magnitude % 10) + sign);
                    magnitude /= 10;
                    while (i > offset) {
                        long pair = magnitude % 100;
                        bytes[--i] = (char) (16 * (pair / 10) + pair % 10);
                        magnitude /= 100;
                    }
                }
                case DISPLAY -> {
                    while (i > offset) {
                        bytes[--i] = (char) ('0' + magnitude % 10);
                        magnitude /= 10;
                    }
                    if (negative) bytes[offset + width - 1] += 'p' - '0';
                }
                default -> throw new IllegalStateException();
            }
        }

        void set(Object value) {
            if (value instanceof Character fill) {
                Arrays.fill(bytes, offset, offset + width, fill);
            } else if (kind == Kind.TEXT) {
                put(string(value));
            } else if (kind == Kind.EDITED) {
                put(format(mask, number(value)));
            } else {
                assign(number(value), RoundingMode.DOWN);
            }
        }

        private void assign(BigDecimal value, RoundingMode mode) {
            long n = value.setScale(scale, mode).unscaledValue().longValue();
            store(n % POWERS[digits]);
        }

        void rounded(Object value) {
            assign(number(value), RoundingMode.HALF_UP);
        }

        void add(Object value) {
            set(plus(this, value));
        }

        void subtract(Object value) {
            set(minus(this, value));
        }

        void cleanInput() {
            for (int i = offset; i < offset + width; i++)
                if (bytes[i] == '_' || bytes[i] == 0) bytes[i] = ' ';
        }
    }

    private static final long[] POWERS = new long[19];
    static {
        POWERS[0] = 1;
        for (int i = 1; i < POWERS.length; i++) POWERS[i] = 10 * POWERS[i - 1];
    }

    Field text(int p, int n) {
        return new Field(p, n, Kind.TEXT, 0, 0, false, null);
    }

    Field edited(int p, int n, String mask) {
        return new Field(p, n, Kind.EDITED, 0, 0, false, mask);
    }

    Field display(int p, int n, int d, int s, boolean sign) {
        return new Field(p, n, Kind.DISPLAY, d, s, sign, null);
    }

    Field packed(int p, int n, int d, int s, boolean sign) {
        return new Field(p, n, Kind.PACKED, d, s, sign, null);
    }

    Field binary(int p, int n, int d, int s, boolean sign) {
        return new Field(p, n, Kind.BINARY, d, s, sign, null);
    }

    void zeroField(Field f) {
        f.store(0);
        System.arraycopy(bytes, f.offset, defaults, f.offset, f.width);
    }

    void zeroTable(Field f, int count, int stride) {
        for (int i = 1; i <= count; i++) zeroField(f.at(i, stride));
    }

    static BigDecimal decimal(String s) {
        return s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s);
    }

    static BigDecimal number(Object value) {
        if (value instanceof Field f) return f.decimalValue();
        if (value instanceof BigDecimal d) return d;
        if (value instanceof Number n) return BigDecimal.valueOf(n.longValue());
        return decimal(value.toString().strip());
    }

    static int asInt(Object v) {
        return v instanceof Field f ? f.integer() : ((Number) v).intValue();
    }

    static BigDecimal plus(Object a, Object b) { return number(a).add(number(b)); }
    static BigDecimal minus(Object a, Object b) { return number(a).subtract(number(b)); }
    static BigDecimal times(Object a, Object b) { return number(a).multiply(number(b)); }
    static BigDecimal divide(Object a, Object b) {
        return number(a).divide(number(b), 18, RoundingMode.DOWN);
    }
    static BigDecimal numval(Field f) { return number(f); }

    static String digits(long v, int width) {
        String s = Long.toString(Math.abs(v) % POWERS[width]);
        return "0".repeat(width - s.length()) + s;
    }

    static String string(Object value) {
        if (value instanceof Field f) {
            if (!f.isNumber() || (f.kind == Kind.DISPLAY && !f.signed)) return f.raw();
            return digits(f.units(), f.digits);
        }
        return value.toString();
    }

    static String trim(Object s) { return string(s).strip(); }
    static String trimLeading(Object s) { return string(s).stripLeading(); }
    static String trimTrailing(Object s) { return string(s).stripTrailing(); }
    static int length(String s) { return s.length(); }
    static String upperCase(Field f) { return f.raw().toUpperCase(Locale.ROOT); }
    static int beforeSpace(Field f) {
        int p = f.raw().indexOf(' ');
        return p < 0 ? f.width : p;
    }
    static int count(Field f, String s) {
        return (int) f.raw().chars().filter(c -> c == s.charAt(0)).count();
    }

    static boolean numeric(Field f) {
        return f.width > 0 && f.raw().chars().allMatch(c -> c >= '0' && c <= '9');
    }

    static boolean alphabetic(Field f) {
        return f.raw().chars().allMatch(c -> c == ' ' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z');
    }

    static boolean alphabeticUpper(Field f) {
        return f.raw().chars().allMatch(c -> c == ' ' || c >= 'A' && c <= 'Z');
    }

    private static boolean isNumeric(Object x) {
        return x instanceof Number || x instanceof Field f && f.isNumber();
    }

    static int cmp(Object a, Object b) {
        if (isNumeric(a) && isNumeric(b)) return number(a).compareTo(number(b));
        String left = string(a), right = string(b);
        int n = Math.max(left.length(), right.length());
        for (int i = 0; i < n; i++) {
            char x = i < left.length() ? left.charAt(i) : ' ';
            char y = i < right.length() ? right.charAt(i) : ' ';
            if (x != y) return x - y;
        }
        return 0;
    }

    static boolean eq(Object a, Object b) { return cmp(a, b) == 0; }

    static void concatenate(Field target, Field pointer, Object... parts) {
        StringBuilder s = new StringBuilder();
        for (Object part : parts) s.append(string(part));
        int p = pointer == null ? 1 : pointer.integer();
        int n = Math.min(s.length(), target.width - p + 1);
        if (n <= 0) return;
        target.part(p, n).put(s.substring(0, n));
        if (pointer != null) pointer.set(p + n);
    }

    // Numeric-edited pictures in the online programs have either no
    // fraction or two decimals. A run of '-' floats the sign before the
    // first significant digit. A single '-' reserves the leftmost column.
    private static String format(String mask, BigDecimal value) {
        int point = mask.indexOf('.');
        int scale = point < 0 ? 0 : 2;
        int end = point < 0 ? mask.length() : point;
        boolean sign = mask.startsWith("-");
        boolean floating = mask.startsWith("--");
        int capacity = end - (sign ? 1 : 0);
        for (int i = 0; i < end; i++) if (mask.charAt(i) == ',') capacity--;
        long units = value.movePointRight(scale).longValue() % POWERS[capacity + scale];
        long abs = Math.abs(units);
        String whole = Long.toString(scale == 0 ? abs : abs / 100);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < whole.length(); i++) {
            if (i > 0 && (whole.length() - i) % 3 == 0 && mask.contains(",")) result.append(',');
            result.append(whole.charAt(i));
        }
        if (floating && units < 0) result.insert(0, '-');
        if (scale == 2) result.append('.').append(digits(abs, 2));
        String prefix = sign && !floating ? (units < 0 ? "-" : " ") : "";
        return prefix + " ".repeat(mask.length() - prefix.length() - result.length()) + result;
    }
}
