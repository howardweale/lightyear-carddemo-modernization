package inn;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;

// One storage area per activation. A char stores one logical byte, including
// binary/packed bytes, so that group moves also preserve redefined items.
abstract class Cobol {
    private final char[] data;
    private char[] defaults;
    private BIVR01 pricer;
    private BIVR02 editor;

    Cobol(int length) {
        data = new char[length];
        Arrays.fill(data, ' ');
    }

    enum Fill {
        BLANK(' '), ZEROS('0'), LOWS('\0'), HIGHS((char)255);
        final char value;
        Fill(char c) { value = c; }
    }
    static final Fill SPACE = Fill.BLANK, ZERO = Fill.ZEROS, LOW = Fill.LOWS, HIGH = Fill.HIGHS;

    // X and J are text (left/right), D display, P packed, B binary.
    // The numeric descriptors carry precision, optional sign and scale.
    // All other pictures are expanded numeric editing masks.
    static final class Field {
        final char[] area;
        final int pos, len, stride;
        final String pic;
        final char type;
        final boolean signed;
        final int precision, scale;

        Field(char[] area, int pos, int len, String pic, int stride) {
            this.area = area;
            this.pos = pos;
            this.len = len;
            this.pic = pic;
            this.stride = stride;
            type = pic.charAt(0);
            signed = pic.indexOf('s') >= 0;
            if (numeric()) {
                int v = pic.indexOf('v');
                int end = v < 0 ? pic.length() : v;
                precision = Integer.parseInt(pic, 1, end - (signed ? 1 : 0), 10);
                scale = v < 0 ? 0 : Integer.parseInt(pic.substring(v + 1));
            } else {
                precision = 0;
                scale = pic.contains(".") ? pic.length() - pic.indexOf('.') - 1 : 0;
            }
        }

        boolean numeric() { return type == 'D' || type == 'P' || type == 'B'; }
        boolean text() { return type == 'X' || type == 'J'; }

        Field at(Object index) {
            return new Field(area, pos + (integer(index) - 1) * stride, len, pic, 0);
        }

        Field part(Object start) {
            int first = integer(start) - 1;
            return new Field(area, pos + first, len - first, "X", 0);
        }

        Field part(Object start, Object count) {
            return new Field(area, pos + integer(start) - 1, integer(count), "X", 0);
        }

        String raw() { return new String(area, pos, len); }

        void fill(char c) { Arrays.fill(area, pos, pos + len, c); }

        void put(String s) {
            int n = Math.min(len, s.length());
            int skip = type == 'J' ? len - n : 0;
            int from = type == 'J' ? s.length() - n : 0;
            if (n < len) fill(' ');
            s.getChars(from, from + n, area, pos + skip);
        }

        // The file records use BCD with C/D (signed) or F (unsigned)
        // in the low nibble. COMP halfwords and fullwords are big endian.
        BigDecimal value() {
            long n = 0;
            int last = pos + len - 1;
            if (type == 'B') {
                n = signed && area[pos] >= 128 ? -1 : 0;
                for (int j = pos; j <= last; j++) n = (n << 8) | area[j];
            } else if (type == 'P') {
                for (int j = pos; j <= last; j++) {
                    n = n * 10 + (area[j] >> 4);
                    if (j < last) n = n * 10 + (area[j] & 15);
                }
                if ((area[last] & 15) == 13) n = -n;
            } else if (type == 'D') {
                for (int j = pos; j <= last; j++) n = n * 10 + (area[j] & 15);
                if (signed && (area[last] & 0xf0) == 0xd0) n = -n;
            } else {
                return decimal(raw().replace(",", "").replace(" ", ""));
            }
            return BigDecimal.valueOf(n, scale);
        }

        void number(BigDecimal amount, RoundingMode rounding) {
            BigDecimal exact = amount.setScale(scale, rounding);
            if (!numeric()) {
                put(editNumber(exact, pic));
                return;
            }
            BigInteger magnitude = exact.unscaledValue().abs();
            if (exact.precision() > precision) magnitude = magnitude.mod(BigInteger.TEN.pow(precision));
            long n = magnitude.longValue();
            boolean negative = signed && n != 0 && exact.signum() < 0;
            int j = pos + len - 1;
            if (type == 'B') {
                if (negative) n = -n;
                for (; j >= pos; j--, n >>= 8) area[j] = (char)(n & 255);
            } else if (type == 'P') {
                area[j--] = (char)(16 * (n % 10) + (negative ? 13 : signed ? 12 : 15));
                n /= 10;
                for (; j >= pos; j--, n /= 100) area[j] = (char)(16 * ((n / 10) % 10) + n % 10);
            } else {
                for (; j >= pos; j--, n /= 10) area[j] = (char)('0' + n % 10);
                if (negative) area[pos + len - 1] += 0xa0;
            }
        }
    }

    Field field(int offset, int len, String pic, int stride) {
        return new Field(data, offset, len, pic, stride);
    }

    void zeros(Field f, int count) {
        f.number(BigDecimal.ZERO, RoundingMode.DOWN);
        for (int i = 1; i < count; i++)
            System.arraycopy(data, f.pos, data, f.pos + i * f.stride, f.len);
    }

    void saveDefaults() { defaults = data.clone(); }

    void initialize(Field... fields) {
        for (Field f : fields) System.arraycopy(defaults, f.pos, data, f.pos, f.len);
    }

    static String editNumber(BigDecimal value, String pic) {
        // Floating minus occupies the position immediately to the left
        // of the first significant digit, including a suppressed comma.
        boolean floating = pic.startsWith("--");
        boolean sign = pic.startsWith("+") || pic.startsWith("-");
        int point = pic.indexOf('.');
        int whole = point < 0 ? pic.length() : point;
        int capacity = whole - (sign ? 1 : 0);
        for (int i = 0; i < whole; i++) if (pic.charAt(i) == ',') capacity--;
        if (value.precision() - value.scale() > capacity)
            value = value.remainder(BigDecimal.ONE.scaleByPowerOfTen(capacity)).setScale(value.scale());
        char[] out = pic.toCharArray();
        String number = value.abs().toPlainString();
        int dot = number.indexOf('.');
        int k = (dot < 0 ? number.length() : dot) - 1;
        if (point >= 0) number.getChars(dot, number.length(), out, point);
        int first = whole;
        for (int j = whole - 1; j >= (sign ? 1 : 0); j--) {
            char token = pic.charAt(j);
            if (token == ',') {
                if (k < 0) out[j] = ' ';
            } else if (k >= 0 || token == '9') {
                out[j] = k >= 0 ? number.charAt(k--) : '0';
                first = j;
            } else out[j] = ' ';
        }
        if (sign) {
            out[0] = pic.startsWith("+") ? '+' : ' ';
            if (value.signum() < 0) out[floating ? first - 1 : 0] = '-';
        }
        return new String(out);
    }

    static String str(Object x) {
        if (x instanceof Field f) return f.raw();
        if (x instanceof Fill fill) return String.valueOf(fill.value);
        return x.toString();
    }

    static BigDecimal decimal(String s) {
        return s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s);
    }

    static BigDecimal num(Object x) {
        if (x instanceof Field f) return f.value();
        if (x instanceof BigDecimal b) return b;
        if (x instanceof Number n) return BigDecimal.valueOf(n.longValue());
        if (x instanceof Fill) return BigDecimal.ZERO;
        return decimal(str(x).trim());
    }

    static int integer(Object x) { return num(x).intValue(); }
    static boolean numeric(Object x) {
        return x == ZERO || x instanceof Number || (x instanceof Field f && f.numeric());
    }

    static void move(Object value, Field... fields) {
        for (Field f : fields) {
            if (value instanceof Fill fill && (value != ZERO || f.text())) f.fill(fill.value);
            else if (!f.text()) f.number(num(value), RoundingMode.DOWN);
            else if (value instanceof Field from && (from.type == 'P' || from.type == 'B')) {
                String s = from.value().unscaledValue().abs().toString();
                f.put("0".repeat(Math.max(0, from.precision - s.length())) + s);
            } else f.put(str(value));
        }
    }

    static void rounded(Object value, Field f) { f.number(num(value), RoundingMode.HALF_UP); }

    static int cmp(Object a, Object b) {
        if (numeric(a) && numeric(b)) return num(a).compareTo(num(b));
        String x = str(a), y = str(b);
        char xp = a instanceof Fill fill ? fill.value : ' ';
        char yp = b instanceof Fill fill ? fill.value : ' ';
        for (int j = 0; j < Math.max(x.length(), y.length()); j++) {
            int diff = (j < x.length() ? x.charAt(j) : xp) - (j < y.length() ? y.charAt(j) : yp);
            if (diff != 0) return diff;
        }
        return 0;
    }

    static boolean eq(Object a, Object b) { return cmp(a,b) == 0; }

    static BigDecimal plus(Object a, Object b) { return num(a).add(num(b)); }
    static BigDecimal minus(Object a, Object b) { return num(a).subtract(num(b)); }
    static BigDecimal times(Object a, Object b) { return num(a).multiply(num(b)); }
    static BigDecimal divide(Object a, Object b) { return num(a).divide(num(b), 24, RoundingMode.DOWN); }
    static int mod(Object a, Object b) { return Math.floorMod(integer(a), integer(b)); }
    static BigDecimal numval(Object a) { return decimal(trim(a)); }

    static String trim(Object a) { return ltrim(rtrim(a)); }
    static String rtrim(Object a) {
        String s = str(a);
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == ' ') end--;
        return s.substring(0, end);
    }
    static String ltrim(Object a) {
        String s = str(a);
        int first = 0;
        while (first < s.length() && s.charAt(first) == ' ') first++;
        return s.substring(first);
    }
    static String upper(Object a) { return str(a).toUpperCase(Locale.ROOT); }
    static String reverse(Object a) { return new StringBuilder(str(a)).reverse().toString(); }
    static int length(Object a) { return str(a).length(); }

    static boolean digits(Object a) {
        String s = str(a);
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++)
            if (s.charAt(i) < '0' || s.charAt(i) > '9') return false;
        return true;
    }

    static boolean upperLetters(Object a) { return str(a).matches("[A-Z ]+"); }
    static boolean letters(Object a) { return str(a).matches("[A-Za-z ]+"); }
    static boolean biText(Object a) { return str(a).matches("[A-Za-z0-9 .,'/@+()&#-]+"); }

    static void replace(Field f, Object old, Object replacement, boolean leading) {
        char a = str(old).charAt(0), b = str(replacement).charAt(0);
        for (int i = f.pos; i < f.pos + f.len; i++) {
            if (f.area[i] == a) f.area[i] = b;
            else if (leading) break;
        }
    }

    static void tally(Field dest, Object value, String mode, Object pattern) {
        String s = str(value);
        char c = str(pattern).charAt(0);
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (mode.equals("CHARACTERS")) {
                if (s.charAt(i) == c) break;
                n++;
            } else if (s.charAt(i) == c) n++;
            else if (mode.equals("LEADING")) break;
        }
        move(plus(dest,n), dest);
    }

    static void appendTo(Field dest, Field pointer, Object... args) {
        int start = pointer == null ? 0 : integer(pointer) - 1;
        for (Object arg : args) {
            if (start >= dest.len) break;
            String s = str(arg);
            int count = Math.min(s.length(), dest.len - start);
            s.getChars(0, count, dest.area, dest.pos + start);
            start += count;
        }
        if (pointer != null) move(start + 1, pointer);
    }

    static void splitInto(Object input, String sep, Field pointer, Field delimiter,
                          Field count, Field... targets) {
        String s = str(input);
        int start = pointer == null ? 0 : integer(pointer) - 1;
        for (Field f : targets) {
            if (start >= s.length()) break;
            int found = s.indexOf(sep, start);
            int end = found < 0 ? s.length() : found;
            move(s.substring(start, end), f);
            if (delimiter != null) move(found < 0 ? "" : sep, delimiter);
            if (count != null) move(Math.min(f.len, end - start), count);
            start = found < 0 ? end : end + sep.length();
        }
        if (pointer != null) move(start + 1, pointer);
    }

    static boolean locate(Field index, Object count, Field key, Object wanted) {
        int low = 1, high = integer(count);
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int diff = cmp(key.at(mid), wanted);
            if (diff == 0) {
                move(mid, index);
                return true;
            }
            if (diff < 0) low = mid + 1;
            else high = mid - 1;
        }
        return false;
    }

    static final long BASE = LocalDate.of(1600, 12, 31).toEpochDay();
    static LocalDate parsed(int d) { return LocalDate.of(d / 10000, d / 100 % 100, d % 100); }
    static int testDate(Object a) {
        int d = integer(a);
        if (d < 16010101 || d > 99991231) return 1;
        try {
            parsed(d);
            return 0;
        } catch (DateTimeException ex) { return 1; }
    }

    static int day(Object a) {
        try { return (int)(parsed(integer(a)).toEpochDay() - BASE); }
        catch (DateTimeException ex) { return 0; }
    }

    static int date(Object a) {
        LocalDate d = LocalDate.ofEpochDay(BASE + integer(a));
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    static void display(Object... args) {
        StringBuilder s = new StringBuilder();
        for (Object x : args) s.append(str(x));
        System.err.println(s);
    }

    void price(Field linkage) {
        if (pricer == null) pricer = new BIVR01();
        move(linkage, pricer.BIVCPRIC);
        pricer.run();
        move(pricer.BIVCPRIC, linkage);
    }

    void edit(Field linkage) {
        if (editor == null) editor = new BIVR02();
        move(linkage, editor.BIVCEDIT);
        editor.run();
        move(editor.BIVCEDIT, linkage);
    }
}
