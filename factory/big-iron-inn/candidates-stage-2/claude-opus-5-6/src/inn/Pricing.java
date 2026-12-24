package inn;

/** Routine BIVR01: price of a night or a stay. Amounts in cents, tax rate in hundredths of a percent. */
final class Pricing {
    private static final int MAX_NIGHTS = 14;

    int nights;
    long net;
    long tax;
    long total;
    boolean ok;

    private Pricing() {
    }

    /** PR-FUNCTION N. */
    static Pricing night(long rate, int disc, int taxRate, int from) {
        Pricing p = new Pricing();
        if (Cobol.validDate(from)) {
            p.price(rate, disc, taxRate, Cobol.integerOfDate(from), 1);
        }
        return p;
    }

    /** PR-FUNCTION S. */
    static Pricing stay(long rate, int disc, int taxRate, int from, int to) {
        Pricing p = new Pricing();
        if (Cobol.validDate(from) && Cobol.validDate(to)) {
            int first = Cobol.integerOfDate(from);
            int count = Cobol.integerOfDate(to) - first;
            if (count >= 1 && count <= MAX_NIGHTS) {
                p.price(rate, disc, taxRate, first, count);
            }
        }
        return p;
    }

    private void price(long rate, int disc, int taxRate, int firstDay, int count) {
        ok = true;
        for (int day = firstDay; day < firstDay + count; day++) {
            int weekday = (day - 1) % 7;
            long surcharged = weekday == 4 || weekday == 5
                    ? Cobol.divideRounded(rate * 120, 100) : rate;
            long discount = Cobol.divideRounded(surcharged * disc, 100);
            long nightNet = surcharged - discount;
            long nightTax = Cobol.divideRounded(nightNet * taxRate, 10000);
            net = Cobol.fit(net + nightNet, 9);
            tax = Cobol.fit(tax + nightTax, 9);
        }
        nights = count;
        total = Cobol.fit(net + tax, 9);
    }
}
