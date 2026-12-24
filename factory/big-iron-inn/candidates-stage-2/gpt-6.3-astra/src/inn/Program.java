package inn;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

abstract class Program extends Data {
    final Cics task;

    Program(Cics task, int size) {
        super(size);
        this.task = task;
        EIBCALEN.set(task.area.length());
        DFHCOMMAREA.put(task.area);
        EIBTRNID.set(task.terminal.transaction);
        EIBTRMID.set(task.terminal.id);
    }

    abstract void run();

    void respond(int status) {
        WS_RESP.set(status);
        WS_RESP2.set(0);
    }

    void inquire(Field enabled, Field open, Field update) {
        enabled.set(Cics.ENABLED);
        open.set(Cics.OPEN);
        update.set(Cics.UPDATABLE);
        respond(Cics.NORMAL);
    }

    // COBOL integer date 1 is 1601-01-01.
    private static final LocalDate EPOCH = LocalDate.of(1600, 12, 31);

    private static LocalDate date(int value) {
        if (value < 16010101 || value > 99991231) return null;
        try {
            return LocalDate.of(value / 10000, value / 100 % 100, value % 100);
        } catch (DateTimeException invalid) {
            return null;
        }
    }

    static int integerOfDate(Field f) {
        LocalDate d = date(f.integer());
        return d == null ? 0 : (int) (d.toEpochDay() - EPOCH.toEpochDay());
    }

    static int dateOfInteger(Object n) {
        LocalDate d = EPOCH.plusDays(asInt(n));
        if (d.getYear() < 1601 || d.getYear() > 9999) return 0;
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    // BIVR01. Each ROUNDED target receives its own result before the
    // next expression uses it, including the discount amount.
    private static BigDecimal cents(BigDecimal n) {
        return n.setScale(2, RoundingMode.HALF_UP);
    }

    void price() {
        PR_OUTPUT.initialize();
        int first = integerOfDate(PR_FROM);
        int nights = switch (PR_FUNCTION.raw()) {
            case "N" -> 1;
            case "S" -> integerOfDate(PR_TO) - first;
            default -> 0;
        };
        if (first == 0 || nights < 1 || nights > 14) {
            PR_RC.set(8);
            return;
        }
        PR_NIGHTS.set(nights);
        for (int i = 0; i < nights; i++) {
            int weekday = (first + i - 1) % 7;
            BigDecimal gross = number(PR_RATE);
            if (weekday == 4 || weekday == 5) gross = cents(gross.multiply(decimal("1.20")));
            BigDecimal discount = cents(times(gross, PR_DISC).movePointLeft(2));
            BigDecimal net = gross.subtract(discount);
            BigDecimal tax = cents(times(net, PR_TAXRATE).movePointLeft(2));
            if (i == 0) PR_FIRST_NET.set(net);
            PR_NET.add(net);
            PR_TAX.add(tax);
        }
        PR_TOTAL.set(plus(PR_NET, PR_TAX));
    }

    // BIVR02. The caller owns ED-MSG-ID, even after a rejected edit.
    void edit() {
        ED_MSG_LINE.set(" ");
        ED_RC.set(0);
        switch (ED_FUNCTION.raw()) {
            case "T", "D" -> {
                String s = ED_DATE_TEXT.raw();
                int n = s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")
                        ? Integer.parseInt(s.replace("-", "")) : 0;
                if (date(n) == null) {
                    reject(s.isBlank(), "BI006E");
                    n = 0;
                }
                if (eq(ED_FUNCTION, "T")) ED_DATE.set(n);
            }
            case "F" -> {
                ED_DATE_TEXT.set(" ");
                if (!eq(ED_DATE, 0)) {
                    LocalDate d = date(ED_DATE.integer());
                    if (d == null) ED_RC.set(8);
                    else ED_DATE_TEXT.set(d.toString());
                }
            }
            case "A" -> checkAmount();
            case "E" -> ED_AMOUNT_TEXT.set(number(ED_AMOUNT).toPlainString());
            case "M" -> message(ED_MSG_ID.raw());
            default -> ED_RC.set(8);
        }
    }

    private static final Pattern AMOUNT =
            Pattern.compile("(?:[0-9]{1,7}(?:[.][0-9]{0,2})?|[.][0-9]{1,2})");

    private void checkAmount() {
        ED_AMOUNT.set(0);
        String s = trim(ED_AMOUNT_TEXT);
        boolean sign = eq(ED_SIGN, "Y") && (s.startsWith("-") || s.startsWith("+"));
        if (AMOUNT.matcher(sign ? s.substring(1) : s).matches()) {
            ED_AMOUNT.set(decimal(s));
        } else {
            reject(s.isEmpty(), "BI008E");
        }
    }

    private void reject(boolean empty, String id) {
        ED_RC.set(empty ? 4 : 8);
        message(empty ? "BI009E" : id);
    }

    private void message(String id) {
        String template = Messages.template(id);
        if (template == null) {
            ED_RC.set(8);
            return;
        }
        StringBuilder line = new StringBuilder(id).append(' ');
        int start = 0, value = 1, p;
        while ((p = template.indexOf("{{", start)) >= 0) {
            line.append(template, start, p);
            start = template.indexOf("}}", p + 2) + 2;
            if (value <= 4) line.append(trimTrailing(ED_VALUE.at(value, 20)));
            value++;
        }
        ED_MSG_LINE.set(line.append(template.substring(start)).toString());
    }
}
