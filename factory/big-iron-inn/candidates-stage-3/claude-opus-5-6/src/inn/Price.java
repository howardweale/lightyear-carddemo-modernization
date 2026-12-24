package inn;

/** BIVR01, the pricing routine. Amounts are cents, tax rates hundredths of a percent. */
final class Price {
    int nights;
    long net;
    long tax;
    long total;
    long firstNet;
    boolean ok;

    private Price() {
    }

    /** Function N: the night that starts on the date from. */
    static Price night(long rate, int disc, int taxrate, int from) {
        Price p = new Price();
        if (Cob.validDate(from)) {
            p.run(rate, disc, taxrate, Cob.dayOf(from), 1);
        }
        return p;
    }

    /** Function S: a stay of 1 to 14 nights. */
    static Price stay(long rate, int disc, int taxrate, int from, int to) {
        Price p = new Price();
        if (Cob.validDate(from) && Cob.validDate(to)) {
            int first = Cob.dayOf(from);
            int count = Cob.dayOf(to) - first;
            if (count >= 1 && count <= 14) {
                p.run(rate, disc, taxrate, first, count);
            }
        }
        return p;
    }

    private void run(long rate, int disc, int taxrate, int first, int count) {
        ok = true;
        for (int day = first; day < first + count; day++) {
            int weekday = (day - 1) % 7;
            long surcharged = rate;
            if (weekday == 4 || weekday == 5) {
                surcharged = Cob.roundDiv(rate * 120, 100);
            }
            long discount = Cob.roundDiv(surcharged * disc, 100);
            long nightNet = surcharged - discount;
            long nightTax = Cob.roundDiv(nightNet * taxrate, 10000);
            if (day == first) {
                firstNet = nightNet;
            }
            net += nightNet;
            tax += nightTax;
        }
        nights = count;
        total = net + tax;
    }
}
