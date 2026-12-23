package inn;

import java.io.IOException;
import java.nio.file.Path;

/** BIVB02, job BJ02: the night audit, with restart from the control record. */
final class Bivb02 extends Job {
    private static final int PAGE_LINES = 60;

    private boolean commitGiven;
    private boolean stopAfterGiven;
    private int commitSize = 5;
    private int stopAfter;
    private int commits;
    private int openCount;
    private int startPhase;
    private int phase;
    private int startKey;
    private int lastKey;
    private boolean finished;
    private boolean failed;

    private Rec.Ctl ctl;
    private int busDate;
    private String busIso;
    private String nextIso;
    private Rec.Chg nosh;
    private Rec.Chg roomCharge;

    /** The reservation just read, null at the end of the file. */
    private Rec.Rsv rsv;
    private Price price;
    private String guestName;

    private Report report;
    private int pageNo;
    private int lineNo = 99;
    private int noShows;
    private int nights;
    private int overdue;
    private long totalNet;
    private long totalTax;

    Bivb02(Store store, Path folder) {
        super("BIVB02", store, folder);
    }

    @Override
    void execute() throws IOException {
        for (Item item : parameterItems()) {
            checkItem(item);
            if (stopped) {
                return;
            }
        }
        ctl = readControlRecord();
        if (ctl == null) {
            return;
        }
        busDate = ctl.busDate;
        busIso = ed.dateFromNumber(busDate);
        nosh = store.chg.read("NOSH");
        if (nosh == null) {
            storeLacks("READ BICHG NOSH");
            return;
        }
        roomCharge = store.chg.read("ROOM");
        if (roomCharge == null) {
            storeLacks("READ BICHG ROOM");
            return;
        }
        report = openReport("AUDRPT");
        startOrResume();
        if (!stopped && startPhase < 2) {
            markNoShows();
        }
        if (!stopped && startPhase < 3) {
            if (startPhase < 2) {
                startKey = 0;
            }
            postRoomNights();
        }
        if (!stopped) {
            advanceBusinessDate();
        }
        if (!failed) {
            printTotals();
        }
    }

    private void checkItem(Item item) {
        int value = countValue(item);
        if (item.keyword.equals("COMMIT") && value > 0 && !commitGiven) {
            commitSize = value;
            commitGiven = true;
        } else if (item.keyword.equals("STOPAFTER") && value > 0 && !stopAfterGiven) {
            stopAfter = value;
            stopAfterGiven = true;
        } else {
            rejectParameter(item.text);
        }
    }

    /** The value of 1 to 3 digits, or zero when it is not good. */
    private static int countValue(Item item) {
        if (item.equals != 1 || item.value.length() > 3 || !Cob.digits(item.value)) {
            return 0;
        }
        return Integer.parseInt(item.value);
    }

    /** VSAM-FAILED: a failed run prints no totals. */
    @Override
    void fileFailed(String status, String where) {
        super.fileFailed(status, where);
        failed = true;
    }

    private void startOrResume() {
        if (ctl.running()) {
            startPhase = ctl.auditPhase == 0 ? 1 : ctl.auditPhase;
            startKey = ctl.auditLastkey;
            lastKey = startKey;
            phase = startPhase;
            message("BI905I", Integer.toString(startPhase), Cob.num(startKey, 7));
        } else {
            startPhase = 1;
            phase = 1;
            startKey = 0;
            lastKey = 0;
            ctl.auditState = 'R';
            saveControl();
            if (!stopped) {
                message("BI904I", busIso);
            }
        }
    }

    // Phase 1

    private void markNoShows() {
        phase = 1;
        rsv = store.rsv.after(Cob.num(startKey, 7));
        while (rsv != null && !stopped) {
            if (rsv.status == 'B' && rsv.arrival <= busDate) {
                markOneNoShow();
            }
            readNextReservation();
        }
        if (!stopped && openCount > 0) {
            endInterval();
        }
    }

    private void markOneNoShow() {
        readGuestName();
        if (!stopped) {
            priceNight(rsv.arrival, nosh.taxrate);
        }
        if (!stopped) {
            writeFolioLine("NOSH", nosh.desc);
        }
        if (!stopped) {
            rsv.status = 'N';
            rewriteReservation();
        }
        if (!stopped) {
            noShows++;
            printPosted("No-show", "", "NOSH");
            countProcessed();
        }
    }

    // Phase 2

    private void postRoomNights() {
        phase = 2;
        rsv = store.rsv.after(Cob.num(startKey, 7));
        while (rsv != null && !stopped) {
            if (rsv.status == 'I') {
                if (rsv.depart <= busDate) {
                    listOverdue();
                } else if (rsv.postedThru < busDate) {
                    postNight();
                }
            }
            readNextReservation();
        }
        if (!stopped && openCount > 0) {
            endInterval();
        }
    }

    private void listOverdue() {
        readGuestName();
        if (!stopped) {
            overdue++;
            printDetail(detailStart("Overdue", Cob.num(rsv.room, 3)) + Cob.pad("Departure", 10)
                    + ed.dateFromNumber(rsv.depart));
        }
    }

    private void postNight() {
        String room = Cob.num(rsv.room, 3);
        readGuestName();
        if (!stopped) {
            priceNight(busDate, roomCharge.taxrate);
        }
        if (!stopped) {
            writeFolioLine("ROOM", Cob.pad("Room " + room + " night " + busIso, 30));
        }
        if (!stopped) {
            rsv.postedThru = busDate;
            rewriteReservation();
        }
        if (!stopped) {
            nights++;
            printPosted("Room night", room, "ROOM");
            countProcessed();
        }
    }

    // Phase 3

    private void advanceBusinessDate() {
        int next = Cob.dateOf(Cob.dayOf(busDate) + 1);
        nextIso = ed.dateFromNumber(next);
        ctl.busDate = next;
        ctl.auditState = ' ';
        phase = 0;
        lastKey = 0;
        saveControl();
        if (!stopped) {
            finished = true;
            message("BI907I", nextIso);
        }
    }

    // Reservation access and intervals

    private void readNextReservation() {
        rsv = stopped ? null : store.rsv.after(rsv.key());
    }

    private void rewriteReservation() {
        rsv.nextSeq = (rsv.nextSeq + 1) % 1000;
        rsv.count = Cob.nextCount(rsv.count);
        if (!store.rsv.rewrite(rsv)) {
            fileFailed("23", "REWRITE BIRSV");
        }
    }

    /** A line with the same key, date and code is a repeat and stays as it is. */
    private void writeFolioLine(String code, String desc) {
        Rec.Fol f = new Rec.Fol();
        f.resno = rsv.number;
        f.seq = rsv.nextSeq;
        f.date = busDate;
        f.code = code;
        f.desc = desc;
        f.amount = price.net;
        f.tax = price.tax;
        if (!store.fol.write(f)) {
            Rec.Fol old = store.fol.read(f.key());
            if (old.date != f.date || !old.code.equals(f.code)) {
                fileFailed("22", "WRITE BIFOL OTHER LINE");
                return;
            }
        }
        totalNet += price.net;
        totalTax += price.tax;
    }

    private void countProcessed() {
        openCount++;
        lastKey = rsv.number;
        if (openCount >= commitSize) {
            endInterval();
        }
    }

    private void endInterval() {
        saveControl();
        if (stopped) {
            return;
        }
        openCount = 0;
        commits++;
        if (stopAfter > 0 && commits >= stopAfter) {
            message("BI908S", Integer.toString(commits));
            stop(16);
        }
    }

    private void saveControl() {
        ctl.auditPhase = phase;
        ctl.auditLastkey = lastKey;
        ctl.count = Cob.nextCount(ctl.count);
        if (!store.ctl.rewrite(ctl)) {
            fileFailed("23", "REWRITE BICTL");
        }
    }

    private void priceNight(int from, int taxrate) {
        price = Price.night(rsv.rate, rsv.disc, taxrate, from);
        if (!price.ok) {
            display("R01 REJECTED RESERVATION " + Cob.num(rsv.number, 7));
            stop(16);
            failed = true;
        }
    }

    // Report

    private void readGuestName() {
        Rec.Gst g = store.gst.read(Cob.num(rsv.guest, 6));
        if (g == null) {
            fileFailed("23", "READ BIGST");
        } else {
            guestName = lastFirst(g, 26);
        }
    }

    /** The first 51 print positions of a detail line. */
    private String detailStart(String action, String room) {
        return Cob.pad(action, 12) + Cob.num(rsv.number, 7) + " " + guestName + " " + Cob.pad(room, 4);
    }

    private void printPosted(String action, String room, String code) {
        printDetail(detailStart(action, room) + Cob.pad(code, 7) + Cob.plainMinus(price.net, 7)
                + Cob.plainMinus(price.tax, 7));
    }

    private void printDetail(String line) {
        if (lineNo >= PAGE_LINES) {
            printHeadings();
        }
        report.line(line);
        lineNo++;
    }

    private void printHeadings() {
        pageNo++;
        report.page("BJ02  BIG IRON INN  " + Cob.pad("NIGHT AUDIT", 27) + "Business date " + busIso
                + "  Page" + Cob.z9(pageNo, 3));
        report.line("");
        report.line("Action      Res no  " + Cob.pad("Guest", 26) + "Room Code        Amount"
                + "        Tax");
        lineNo = 3;
    }

    private void printTotals() {
        if (lineNo > PAGE_LINES - 3) {
            printHeadings();
        }
        report.line("");
        report.line("No-shows" + Cob.z9(noShows, 4) + "   Room nights" + Cob.z9(nights, 4)
                + "   Overdue" + Cob.z9(overdue, 4) + "   Net" + Cob.plainMinus(totalNet, 7)
                + "   Tax" + Cob.plainMinus(totalTax, 7));
        lineNo += 2;
        if (finished) {
            report.line("New business date " + nextIso);
            lineNo++;
        }
    }
}
