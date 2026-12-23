package inn;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** BIVB03, job BJ03: arrivals and occupancy of a period. It only reads. */
final class Bivb03 extends Job {
    private static final int PAGE_LINES = 60;
    private static final int TYPE_LIMIT = 100;
    private static final int LONGEST_STAY = 14;

    /** WS-TOTAL-SET; every count has five digits. */
    private static final class Totals {
        int arrivals;
        int guests;
        int occupied;
        int capacity;

        void add(Totals t) {
            arrivals = (arrivals + t.arrivals) % 100000;
            guests = (guests + t.guests) % 100000;
            occupied = (occupied + t.occupied) % 100000;
            capacity = (capacity + t.capacity) % 100000;
        }
    }

    /** A sort record. */
    private static final class Arrival {
        final Rec.Rsv rsv;
        final String guest;

        Arrival(Rec.Rsv rsv, String guest) {
            this.rsv = rsv;
            this.guest = guest;
        }
    }

    private int busDate;
    private String busIso;
    private int fromDate;
    private int toDate;
    private String fromIso;
    private String toIso;
    /** The capacity of each room type, in code order. */
    private final TreeMap<String, Integer> types = new TreeMap<>();

    private Iterator<Arrival> sorted;
    /** The arrival last returned by the sort, null at its end. */
    private Arrival next;
    private int day;
    private int nightDate;
    private String nightIso;

    private Report report;
    private boolean continued;
    private int pageNo;
    private int lineNo;

    Bivb03(Store store, Path folder) {
        super("BIVB03", store, folder);
    }

    @Override
    void execute() throws IOException {
        for (Item item : parameterItems()) {
            checkItem(item);
            if (stopped) {
                return;
            }
        }
        Rec.Ctl ctl = readControlRecord();
        if (ctl == null) {
            return;
        }
        busDate = ctl.busDate;
        busIso = ed.dateFromNumber(busDate);
        checkPeriod();
        if (!stopped) {
            loadRoomTypes();
        }
        if (stopped) {
            return;
        }
        report = openReport("ARRRPT");
        sorted = selectArrivals().iterator();
        printReport();
    }

    private void checkItem(Item item) {
        int date = 0;
        if (item.equals == 1 && item.value.length() == 8 && Cob.digits(item.value)) {
            int n = Integer.parseInt(item.value);
            date = Cob.validDate(n) ? n : 0;
        }
        if (item.keyword.equals("FROM") && date != 0 && fromDate == 0) {
            fromDate = date;
        } else if (item.keyword.equals("TO") && date != 0 && toDate == 0) {
            toDate = date;
        } else {
            rejectParameter(item.text);
        }
    }

    private void checkPeriod() {
        if (fromDate == 0) {
            fromDate = busDate;
        }
        if (toDate == 0) {
            toDate = Cob.dateOf(Cob.dayOf(fromDate) + 6);
        }
        if (fromDate < busDate || toDate < fromDate) {
            message("BI913E");
            stop(8);
        } else {
            fromIso = ed.dateFromNumber(fromDate);
            toIso = ed.dateFromNumber(toDate);
        }
    }

    private void loadRoomTypes() {
        for (Rec.Rty t : store.rty.all()) {
            if (types.size() >= TYPE_LIMIT) {
                display("MORE ROOM TYPES THAN " + TYPE_LIMIT);
                stop(12);
                return;
            }
            types.put(t.code, 0);
        }
        for (Rec.Rom r : store.rom.all()) {
            if (r.inService() && types.containsKey(r.type)) {
                types.merge(r.type, 1, Integer::sum);
            }
        }
    }

    /** The arrivals of the period, sorted by date, room type and number. */
    private List<Arrival> selectArrivals() {
        TreeMap<String, Arrival> sort = new TreeMap<>();
        String from = Cob.num(fromDate, 8) + "0000000";
        for (Rec.Rsv r : store.rsv.path(Store.P2).tailMap(from, true).values()) {
            if (r.arrival > toDate) {
                break;
            }
            if ((r.open() || r.status == 'N') && types.containsKey(r.type)) {
                Rec.Gst g = store.gst.read(Cob.num(r.guest, 6));
                if (g != null) {
                    sort.put(Cob.num(r.arrival, 8) + r.type + Cob.num(r.number, 7),
                            new Arrival(r, lastFirst(g, 30)));
                }
            }
        }
        return new ArrayList<>(sort.values());
    }

    private void returnArrival() {
        next = sorted.hasNext() ? sorted.next() : null;
    }

    private void printReport() {
        returnArrival();
        Totals period = new Totals();
        day = Cob.dayOf(fromDate);
        int lastDay = Cob.dayOf(toDate);
        while (day <= lastDay) {
            printOneDate(period);
            day++;
        }
        printLine("");
        printTotal("Period total", period);
        printLine("*** End of report ***");
    }

    private void printOneDate(Totals period) {
        nightDate = Cob.dateOf(day);
        nightIso = ed.dateFromNumber(nightDate);
        Totals date = new Totals();
        continued = false;
        startPage();
        for (Map.Entry<String, Integer> type : types.entrySet()) {
            printTypeGroup(type.getKey(), type.getValue(), date);
        }
        printTotal("Date total", date);
        period.add(date);
    }

    private void printTypeGroup(String type, int capacity, Totals date) {
        Totals group = new Totals();
        while (next != null && next.rsv.arrival == nightDate && next.rsv.type.equals(type)) {
            printArrival(group);
            returnArrival();
        }
        group.occupied = countOccupied(type);
        group.capacity = capacity;
        printTotal("Type " + type, group);
        date.add(group);
    }

    private void printArrival(Totals group) {
        Rec.Rsv r = next.rsv;
        int nights = r.depart > r.arrival ? Cob.dayOf(r.depart) - Cob.dayOf(r.arrival) : 0;
        String status = r.status == 'B' ? "Booked" : r.status == 'I' ? "Checked in" : "No-show";
        printLine(r.type + "  " + Cob.num(r.number, 7) + " " + next.guest
                + Cob.z9(nights % 1000, 7) + Cob.z9(r.guests, 7) + " " + status);
        group.arrivals++;
        group.guests += r.guests;
    }

    /** booked(T, D) of BR-07. */
    private int countOccupied(String type) {
        int n = 0;
        String from = type + Cob.num(Cob.dateOf(day - LONGEST_STAY), 8);
        for (Rec.Rsv r : store.rsv.path(Store.P3).tailMap(from, true).values()) {
            if (!r.type.equals(type) || r.arrival > nightDate) {
                break;
            }
            if (r.open() && r.depart > nightDate) {
                n++;
            }
        }
        return n;
    }

    /** Occupancy in percent with one decimal, rounded; zero capacity shows 0.0. */
    private void printTotal(String label, Totals t) {
        long tenths = t.capacity == 0 ? 0 : Cob.roundDiv(t.occupied * 1000L, t.capacity) % 10000;
        printLine("     " + Cob.pad(label, 13) + "Arrivals" + Cob.z9(t.arrivals, 4)
                + " Guests" + Cob.z9(t.guests, 4) + " Occupied" + Cob.z9(t.occupied, 4)
                + " of" + Cob.z9(t.capacity, 4) + " Occupancy "
                + Cob.z9(tenths / 10, 3) + "." + tenths % 10 + "%");
    }

    private void printLine(String line) {
        if (lineNo >= PAGE_LINES) {
            continued = true;
            startPage();
        }
        report.line(line);
        lineNo++;
    }

    private void startPage() {
        pageNo++;
        report.page("BJ03  BIG IRON INN  " + Cob.pad("ARRIVALS AND OCCUPANCY", 27) + "Business date "
                + busIso + "  Page" + Cob.z9(pageNo, 3));
        report.line("Period " + fromIso + " to " + toIso);
        report.line("");
        report.line("Date " + nightIso + " " + (continued ? "(continued)" : ""));
        report.line(Cob.pad("Type Res no  Guest", 44) + "Nights Guests Status");
        lineNo = 5;
    }
}
