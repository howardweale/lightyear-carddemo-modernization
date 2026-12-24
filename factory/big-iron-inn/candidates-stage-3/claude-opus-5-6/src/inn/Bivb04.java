package inn;

import java.io.IOException;
import java.nio.file.Path;

/** BIVB04, job BJ04: prints the invoices of checked-out stays. */
final class Bivb04 extends Job {
    private static final int LINES_PER_PAGE = 30;
    private static final String COLUMNS =
            Cob.pad("Seq  Date       Code  Description", 58) + "Amount         Tax";

    /** WS-REPRINT-NO, zero when no REPRINT came. */
    private int reprintNo;
    private String busIso;
    private Report report;
    private int invoices;

    private int pageNo;
    private int pageLines;
    private long charges;
    private long tax;
    private long payments;

    Bivb04(Store store, Path folder) {
        super("BIVB04", store, folder);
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
        busIso = ed.dateFromNumber(ctl.busDate);
        report = openReport("INVPRT");
        if (reprintNo != 0) {
            reprintOneInvoice();
        } else {
            printNewInvoices();
        }
        if (!stopped) {
            message("BI910I", Integer.toString(invoices));
            if (invoices == 0) {
                rc = 4;
            }
        }
    }

    private void checkItem(Item item) {
        int value = 0;
        if (item.equals == 1 && item.value.length() < 8 && Cob.digits(item.value)) {
            value = Integer.parseInt(item.value);
        }
        if (item.keyword.equals("REPRINT") && value > 0 && reprintNo == 0) {
            reprintNo = value;
        } else {
            rejectParameter(item.text);
        }
    }

    private void reprintOneInvoice() {
        Rec.Rsv r = store.rsv.read(Cob.num(reprintNo, 7));
        if (r != null && r.status == 'O') {
            printInvoice(r);
            if (!stopped) {
                invoices++;
            }
        } else {
            message("BI911E", Cob.num(reprintNo, 7));
            stop(8);
        }
    }

    private void printNewInvoices() {
        Rec.Rsv r = store.rsv.after("");
        while (r != null && !stopped) {
            if (r.status == 'O' && r.invoiced == 'N') {
                printNewInvoice(r);
            }
            r = store.rsv.after(r.key());
        }
    }

    private void printNewInvoice(Rec.Rsv r) {
        printInvoice(r);
        if (stopped) {
            return;
        }
        r.invoiced = 'Y';
        r.count = Cob.nextCount(r.count);
        if (store.rsv.rewrite(r)) {
            invoices++;
        } else {
            fileFailed("23", "REWRITE BIRSV");
        }
    }

    private void printInvoice(Rec.Rsv r) {
        pageNo = 0;
        charges = 0;
        tax = 0;
        payments = 0;
        Rec.Gst g = store.gst.read(Cob.num(r.guest, 6));
        if (g == null) {
            fileFailed("23", "READ BIGST");
            return;
        }
        printPageHeadings(r);
        printGuestAddress(g);
        report.line("");
        printStayLine(r);
        report.line("");
        report.line(COLUMNS);
        pageLines = 0;
        for (Rec.Fol f : store.fol.from(Cob.num(r.number, 7))) {
            if (f.resno != r.number) {
                break;
            }
            Rec.Chg c = store.chg.read(f.code);
            if (c != null) {
                printFolioLine(r, f, c.kind);
            }
        }
        printTotals();
    }

    private void printPageHeadings(Rec.Rsv r) {
        pageNo++;
        report.page(Cob.pad("BIG IRON INN", 64) + "INVOICE  " + Cob.num(r.number, 7));
        report.line(Cob.pad("1 Mainframe Way, Port Iron", 61) + "Date     " + busIso);
        report.line(Cob.spaces(61) + "Page" + Cob.z9(pageNo, 15));
    }

    private void printGuestAddress(Rec.Gst g) {
        report.line(Cob.rtrim(g.first) + " " + Cob.rtrim(g.last));
        if (!Cob.blank(g.addr1)) {
            report.line(g.addr1);
        }
        if (!Cob.blank(g.addr2)) {
            report.line(g.addr2);
        }
        if (!Cob.blank(g.postal)) {
            report.line(Cob.rtrim(g.postal) + " " + g.city);
        } else if (!Cob.blank(g.city)) {
            report.line(g.city);
        }
        if (!Cob.blank(g.country)) {
            report.line("Country " + g.country);
        }
    }

    private void printStayLine(Rec.Rsv r) {
        int nights = r.depart > r.arrival ? (Cob.dayOf(r.depart) - Cob.dayOf(r.arrival)) % 1000 : 0;
        report.line("Stay " + ed.dateFromNumber(r.arrival) + " to " + ed.dateFromNumber(r.depart) + ", "
                + nights + (nights == 1 ? " night, room " : " nights, room ") + Cob.num(r.room, 3)
                + ", guest " + Cob.num(r.guest, 6));
    }

    private void printFolioLine(Rec.Rsv r, Rec.Fol f, char kind) {
        if (pageLines >= LINES_PER_PAGE) {
            printPageHeadings(r);
            report.line("");
            report.line(COLUMNS);
            pageLines = 0;
        }
        report.line(Cob.num(f.seq, 3) + "  " + ed.dateFromNumber(f.date) + " " + f.code + "  " + f.desc
                + Cob.plainMinus(f.amount, 8) + Cob.plainMinus(f.tax, 8));
        pageLines++;
        if (kind == 'C' || kind == 'S') {
            charges += f.amount;
        } else if (kind == 'P' || kind == 'R') {
            payments += f.amount;
        }
        tax += f.tax;
    }

    private void printTotals() {
        report.line("");
        printSum("Charges", charges);
        printSum("Tax", tax);
        printSum("Payments", payments);
        printSum("Balance", charges + tax + payments);
        report.line("");
        report.line("Thank you for staying at Big Iron Inn.");
    }

    private void printSum(String label, long amount) {
        report.line(Cob.spaces(41) + Cob.pad(label, 9) + Cob.plainMinus(amount, 10));
    }
}
