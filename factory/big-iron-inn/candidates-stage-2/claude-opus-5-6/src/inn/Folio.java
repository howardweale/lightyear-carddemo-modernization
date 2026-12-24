package inn;

import java.util.ArrayList;
import java.util.List;

/** Program BIVO05: folio, posting and check-out F05, screen BI05A. */
final class Folio extends Program {
    private static final int PAGE_SIZE = 8;

    private static final int SLOT_RSV = 1;
    private static final int SLOT_ROM = 2;

    private static final String LINE_EDIT = "----,--9.99";
    private static final String TOTAL_EDIT = "--,---,--9.99";

    /** FO-PENDING: the update waiting for F10 in the confirm state. */
    private enum Pending {
        NONE, POST, CHECK_OUT
    }

    /** One item of queue BIVQ plus the terminal: the first sequence of a page visited. */
    private static final class PageItem {
        final int resNo;
        final int firstSeq;

        PageItem(int resNo, int firstSeq) {
            this.resNo = resNo;
            this.firstSeq = firstSeq;
        }
    }

    private static final class Line {
        String seq = "";
        String date = "";
        String code = "";
        String desc = "";
        String amount = "";
        String tax = "";
    }

    /** WS-FOLIO-INPUT, kept in CA-INPUT. */
    private static final class Input {
        // FO-FIELDS
        String resNo = Cobol.spaces(7);
        String postCode = Cobol.spaces(4);
        String postAmount = Cobol.spaces(10);
        String postText = Cobol.spaces(28);
        String payMethod = Cobol.spaces(2);
        String payAmount = Cobol.spaces(11);

        // FO-SHOWN
        String room = "";
        String guestName = "";
        String arrival = "";
        String depart = "";
        String status = "";
        String posted = "";
        final List<Line> lines = new ArrayList<>();
        String charges = "";
        String taxes = "";
        String payments = "";
        String balance = "";

        int shownResNo;
        int lastSeq;
        boolean moreLines;
        Pending pending = Pending.NONE;

        // The posting checked by F6
        String checkedCode = "";
        String checkedDesc = "";
        long checkedAmount;
        int checkedTaxRate;

        // The check-out started by F10
        long checkedDue;

        void initShown() {
            room = "";
            guestName = "";
            arrival = "";
            depart = "";
            status = "";
            posted = "";
            lines.clear();
            charges = "";
            taxes = "";
            payments = "";
            balance = "";
        }
    }

    private Input fo = new Input();
    private final String queueName;
    /** The map field in error, or null. */
    private String error;

    private int resNo;
    private int firstSeq;
    private int nextSeq;
    /** WS-SEQ-EDIT: set by the posting and by every line shown after it. */
    private int seqEdit;

    // Totals in cents
    private long balance;
    private long nightsNet;
    private long nightsTax;
    private int nightsAdded;
    private int endDay;
    private int departDay;

    // Records as last read
    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rom rom;
    private Rec.Chg chg;

    Folio(Task task, CommArea commArea) {
        super(task, commArea, "05");
        queueName = "BIVQ" + terminal.id;
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            setContext("BI05A");
            clearScreen();
        } else {
            if (ca.input instanceof Input kept) {
                fo = kept;
            }
            setContext("BI05A");
            if (ca.state == CommArea.CONFIRM) {
                switch (aid) {
                    case "F3":
                        returnToMenu();
                        break;
                    case "F10":
                        if (fo.pending == Pending.POST) {
                            confirmPosting();
                        } else {
                            confirmCheckOut();
                        }
                        break;
                    case "F12":
                        endConfirm();
                        sendErase = false;
                        sendScreen();
                        break;
                    default:
                        rejectKey();
                        break;
                }
            } else {
                switch (aid) {
                    case "ENTER":
                        displayFolio();
                        break;
                    case "F3":
                        returnToMenu();
                        break;
                    case "F6":
                        checkPosting();
                        break;
                    case "F7":
                        pageBack();
                        break;
                    case "F8":
                        pageForward();
                        break;
                    case "F10":
                        startCheckOut();
                        break;
                    case "F12":
                        clearScreen();
                        break;
                    default:
                        rejectKey();
                        break;
                }
            }
        }
        endTask();
    }

    private void returnToMenu() {
        deleteQueue();
        ca.input = null;
        ca.nextMsgId = "";
        ca.pageNo = 0;
        ca.state = CommArea.ENTRY;
        xctl("BIVO00");
    }

    private void clearScreen() {
        deleteQueue();
        fo = new Input();
        ca.state = CommArea.ENTRY;
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.pageNo = 0;
        ca.initCounters();
        sendErase = true;
        sendScreen();
    }

    private void endConfirm() {
        ca.state = CommArea.ENTRY;
        fo.pending = Pending.NONE;
    }

    private void rejectKey() {
        show("BI002E");
        sendErase = true;
        sendScreen();
    }

    // Screen --------------------------------------------------------------------------------

    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI05A);
        if (map == null) {
            map = new MapData(ScreenMap.BI05A);
        }
        fo.resNo = Cobol.upper(map.clean("RESNO"));
        fo.postCode = Cobol.upper(map.clean("PCODE"));
        fo.postAmount = Cobol.upper(map.clean("PAMOUNT"));
        fo.postText = Cobol.upper(map.clean("PTEXT"));
        fo.payMethod = Cobol.upper(map.clean("PAYMETH"));
        fo.payAmount = Cobol.upper(map.clean("PAYAMT"));
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI05A);
        out.set("HDDATE", headerDate);
        out.set("RESNO", fo.resNo);
        out.set("ROOM", fo.room);
        out.set("GNAME", fo.guestName);
        out.set("ARRIVAL", fo.arrival);
        out.set("DEPART", fo.depart);
        out.set("RSTATUS", fo.status);
        out.set("POSTED", fo.posted);
        for (int i = 1; i <= PAGE_SIZE; i++) {
            boolean used = i <= fo.lines.size();
            Line line = used ? fo.lines.get(i - 1) : new Line();
            out.set("SEQ" + i, line.seq);
            out.set("DAT" + i, line.date);
            out.set("COD" + i, line.code);
            out.set("DSC" + i, line.desc);
            out.set("AMT" + i, line.amount);
            out.set("TAX" + i, line.tax);
            out.attribute(used ? Attr.ASKIP : Attr.ASKIP_DRK, "SEQ" + i, "DAT" + i, "COD" + i,
                    "DSC" + i, "AMT" + i, "TAX" + i);
        }
        out.set("CHARGES", fo.charges);
        out.set("TAXTOT", fo.taxes);
        out.set("PAYMNTS", fo.payments);
        out.set("BALANCE", fo.balance);
        out.set("PCODE", fo.postCode);
        out.set("PAMOUNT", fo.postAmount);
        out.set("PTEXT", fo.postText);
        out.set("PAYMETH", fo.payMethod);
        out.set("PAYAMT", fo.payAmount);
        setAttributes(out);
        out.set("MSGLINE", message);
        ca.input = fo;
        send(out);
    }

    /** A waiting posting protects every input; a waiting check-out opens only the payment. */
    private void setAttributes(MapData out) {
        boolean confirming = ca.state == CommArea.CONFIRM;
        boolean paying = confirming && fo.pending == Pending.CHECK_OUT;
        out.attribute(confirming ? Attr.ASKIP_FSET : Attr.UNPROT_FSET, "RESNO", "PCODE",
                "PAMOUNT", "PTEXT");
        out.attribute(confirming && !paying ? Attr.ASKIP_FSET : Attr.UNPROT_FSET, "PAYMETH",
                "PAYAMT");
        if (error != null) {
            out.error(error);
        } else {
            out.cursor(paying ? "PAYMETH" : "RESNO");
        }
    }

    private void refuse(String field, String id, String... values) {
        show(id, values);
        error = field;
    }

    // Enter, F7 and F8: show the folio ------------------------------------------------------

    private void displayFolio() {
        receiveScreen();
        ca.pageNo = 0;
        loadFolio();
        if (error == null) {
            show("BI510I", edit.editAmount(balance));
        }
        sendErase = false;
        sendScreen();
    }

    /** The typed reservation, its totals and the page of CA-PAGE-NO. */
    private void loadFolio() {
        int number = Cobol.parseNumber(fo.resNo);
        if (number == Cobol.NUMBER_EMPTY) {
            refuse("RESNO", "BI009E");
            return;
        }
        if (number == Cobol.NUMBER_BAD) {
            refuse("RESNO", "BI025E");
            return;
        }
        resNo = number;
        fo.resNo = Cobol.digits(resNo, 7);
        readReservation();
        if (rsv == null) {
            clearFolio();
            refuse("RESNO", "BI011E");
            return;
        }
        if (resNo != fo.shownResNo) {
            deleteQueue();
            ca.pageNo = 0;
        }
        moveReservation();
        readTotals();
        showSamePage();
    }

    private void moveReservation() {
        fo.shownResNo = resNo;
        ca.resNo = resNo;
        ca.counter(SLOT_RSV, "BIRSV", fo.resNo, rsv.changeCount);
        ca.counterUsed = 1;
        ca.roomNo = rsv.room;
        fo.room = rsv.room == 0 ? "" : Cobol.digits(rsv.room, 3);
        fo.guestName = Cobol.fullName(gst.last, gst.first, 46);
        fo.arrival = Cobol.screenDate(rsv.arrival);
        fo.depart = Cobol.screenDate(rsv.depart);
        fo.status = rsv.statusName();
    }

    private void clearFolio() {
        deleteQueue();
        fo.initShown();
        fo.moreLines = false;
        fo.shownResNo = 0;
        fo.lastSeq = 0;
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.pageNo = 0;
        ca.initCounters();
    }

    /** Kinds C and S are charges, P and R payments; every line adds its tax. */
    private void readTotals() {
        long charges = 0;
        long taxes = 0;
        long payments = 0;
        int roomNights = 0;
        Ksds.Browse<Rec.Fol> browse = region.fol.startBrowse(Cobol.digits(resNo, 7));
        Rec.Fol fol = browse == null ? null : browse.next();
        while (fol != null && fol.resNo == resNo) {
            readChargeCode(fol.code);
            if (chg == null) {
                chargeCodeMissing("ADD-TOTAL-LINE", fol.code);
            }
            if (chg.kind == 'C' || chg.kind == 'S') {
                charges += fol.amount;
            } else if (chg.kind == 'P' || chg.kind == 'R') {
                payments += fol.amount;
            }
            taxes += fol.tax;
            if (fol.code.equals("ROOM")) {
                roomNights++;
            }
            fol = browse.next();
        }
        balance = charges + taxes + payments;
        fo.charges = Cobol.edit(TOTAL_EDIT, charges);
        fo.taxes = Cobol.edit(TOTAL_EDIT, taxes);
        fo.payments = Cobol.edit(TOTAL_EDIT, payments);
        fo.balance = Cobol.edit(TOTAL_EDIT, balance);
        fo.posted = Cobol.trim(Cobol.edit("Z9", roomNights));
    }

    private void pageForward() {
        receiveScreen();
        if (fo.shownResNo == 0 || !fo.moreLines) {
            show("BI015W");
        } else {
            refreshStay();
            if (error == null) {
                showNextPage();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void pageBack() {
        receiveScreen();
        if (fo.shownResNo == 0 || ca.pageNo <= 1) {
            show("BI014W");
        } else {
            refreshStay();
            if (error == null) {
                ca.pageNo--;
                showSamePage();
            }
        }
        sendErase = false;
        sendScreen();
    }

    /** The folio shown, read again; BI010E when another user removed it. */
    private void refreshStay() {
        resNo = fo.shownResNo;
        fo.resNo = Cobol.digits(resNo, 7);
        readReservation();
        if (rsv == null) {
            clearFolio();
            refuse("RESNO", "BI010E");
        } else {
            moveReservation();
            readTotals();
        }
    }

    private void showFirstPage() {
        deleteQueue();
        ca.pageNo = 1;
        firstSeq = 0;
        writePageItem();
        fillPage();
    }

    /** The page of CA-PAGE-NO from its queue item; without one, the first page. */
    private void showSamePage() {
        PageItem item = ca.pageNo == 0 ? null : readPageItem();
        if (item == null) {
            showFirstPage();
        } else {
            firstSeq = item.firstSeq;
            fillPage();
        }
    }

    private void showNextPage() {
        firstSeq = Cobol.fitInt(fo.lastSeq + 1L, 3);
        ca.pageNo++;
        writePageItem();
        fillPage();
    }

    private void showLastPage() {
        showSamePage();
        while (fo.moreLines) {
            showNextPage();
        }
    }

    /** Up to eight lines from firstSeq on; a ninth only tells that more follow. */
    private void fillPage() {
        fo.lines.clear();
        fo.lastSeq = 0;
        fo.moreLines = false;
        Ksds.Browse<Rec.Fol> browse =
                region.fol.startBrowse(Cobol.digits(resNo, 7) + Cobol.digits(firstSeq, 3));
        Rec.Fol fol = browse == null ? null : browse.next();
        while (fol != null && fol.resNo == resNo) {
            if (fo.lines.size() == PAGE_SIZE) {
                fo.moreLines = true;
                return;
            }
            Line line = new Line();
            line.seq = Cobol.digits(fol.seq, 3);
            line.date = Cobol.screenDate(fol.date);
            line.code = fol.code;
            line.desc = fol.desc;
            line.amount = Cobol.edit(LINE_EDIT, fol.amount);
            line.tax = Cobol.edit(LINE_EDIT, fol.tax);
            fo.lines.add(line);
            fo.lastSeq = fol.seq;
            seqEdit = fol.seq;
            fol = browse.next();
        }
    }

    // F6 and F10: post one line -------------------------------------------------------------

    private void checkPosting() {
        receiveScreen();
        loadFolio();
        if (error == null && rsv.status != 'I') {
            refuse("PCODE", "BI501E");
        }
        if (error == null) {
            checkChargeCode();
        }
        if (error == null) {
            checkPostingAmount();
        }
        if (error == null) {
            long amount = edit.amount;
            fo.checkedCode = chg.code;
            fo.checkedTaxRate = chg.taxRate;
            fo.checkedDesc = Cobol.isBlank(fo.postText) ? chg.desc : Cobol.pad(fo.postText, 30);
            fo.checkedAmount = chg.kind == 'P' ? -amount : amount;
            fo.pending = Pending.POST;
            ca.state = CommArea.CONFIRM;
            show("BI511I");
        }
        sendErase = false;
        sendScreen();
    }

    /** Only kinds C and P are postable online. */
    private void checkChargeCode() {
        if (Cobol.isBlank(fo.postCode)) {
            refuse("PCODE", "BI009E");
            return;
        }
        readChargeCode(fo.postCode);
        if (chg == null) {
            refuse("PCODE", "BI502E");
        } else if (chg.kind != 'C' && chg.kind != 'P') {
            refuse("PCODE", "BI503E", chg.code);
        }
    }

    private void checkPostingAmount() {
        edit.signAllowed = false;
        edit.checkAmount(fo.postAmount);
        if (edit.rc == Edit.EMPTY) {
            refuse("PAMOUNT", "BI009E");
        } else if (!edit.ok()) {
            message = edit.line;
            error = "PAMOUNT";
        } else if (edit.amount < 1 || edit.amount > 999999) {
            refuse("PAMOUNT", "BI504E");
        }
    }

    private void confirmPosting() {
        if (ctl.auditRunning()) {
            show("BI004E");
        } else {
            applyPosting();
        }
        sendErase = false;
        sendScreen();
    }

    private void applyPosting() {
        resNo = fo.shownResNo;
        int seen = ca.counterValue[SLOT_RSV];
        rsv = work.readForUpdate(region.rsv, Cobol.digits(resNo, 7));
        if (rsv == null) {
            showRemoved();
        } else if (rsv.status != 'I') {
            showNotCheckedIn("BI501E");
        } else if (rsv.changeCount != seen) {
            showChangedData();
        } else {
            postLine();
        }
    }

    private void postLine() {
        nextSeq = rsv.nextSeq;
        seqEdit = nextSeq;
        writeFolioLine(businessDate, fo.checkedCode, fo.checkedDesc, fo.checkedAmount,
                Cobol.divideRounded(fo.checkedAmount * fo.checkedTaxRate, 10000));
        rsv.nextSeq = nextSeq;
        rewriteReservation();
        audit('P', "RSV", Cobol.digits(resNo, 7));
        work.commit();
        endConfirm();
        fo.postCode = Cobol.spaces(4);
        fo.postAmount = Cobol.spaces(10);
        fo.postText = Cobol.spaces(28);
        refreshStay();
        showLastPage();
        show("BI505I", Cobol.digits(seqEdit, 3), edit.editAmount(balance));
    }

    // F10: check the guest out --------------------------------------------------------------

    /** The nights still to post, the balance due after them, and the payment fields open. */
    private void startCheckOut() {
        receiveScreen();
        loadFolio();
        if (error == null && rsv.status != 'I') {
            refuse("RESNO", "BI512E");
        }
        if (error == null) {
            rom = region.rom.read(Cobol.digits(rsv.room, 3));
            if (rom == null) {
                refuse("RESNO", "BI010E");
            }
        }
        if (error == null) {
            ca.counter(SLOT_ROM, "BIROM", fo.room, rom.changeCount);
            ca.counterUsed = 2;
            priceRemainingNights(false);
            long due = balance + nightsNet + nightsTax;
            fo.checkedDue = Cobol.fit(due, 9);
            fo.pending = Pending.CHECK_OUT;
            ca.state = CommArea.CONFIRM;
            show("BI506I", Cobol.trim(Cobol.edit("Z9", nightsAdded)), edit.editAmount(due));
        }
        sendErase = false;
        sendScreen();
    }

    /** A refused payment keeps the confirm state. */
    private void confirmCheckOut() {
        receiveScreen();
        if (fo.checkedDue != 0 && !fo.payMethod.equals("CA") && !fo.payMethod.equals("CC")) {
            refuse("PAYMETH", "BI507E");
        }
        if (error == null) {
            checkPaymentAmount();
        }
        if (error == null) {
            if (ctl.auditRunning()) {
                show("BI004E");
            } else {
                applyCheckOut();
            }
        }
        sendErase = false;
        sendScreen();
    }

    /** A blank amount counts as zero, so it passes only when nothing is due. */
    private void checkPaymentAmount() {
        edit.signAllowed = true;
        edit.checkAmount(fo.payAmount);
        if (edit.rc == Edit.REJECTED) {
            message = edit.line;
            error = "PAYAMT";
        } else if (edit.amount != fo.checkedDue) {
            refuse("PAYAMT", "BI508E", edit.editAmount(fo.checkedDue));
        }
    }

    private void applyCheckOut() {
        resNo = fo.shownResNo;
        int seenRsv = ca.counterValue[SLOT_RSV];
        int seenRom = ca.counterValue[SLOT_ROM];
        rsv = work.readForUpdate(region.rsv, Cobol.digits(resNo, 7));
        if (rsv == null) {
            showRemoved();
        } else if (rsv.status != 'I') {
            showNotCheckedIn("BI512E");
        } else if (rsv.changeCount != seenRsv) {
            showChangedData();
        } else {
            rom = work.readForUpdate(region.rom, Cobol.digits(rsv.room, 3));
            if (rom == null || rom.changeCount != seenRom) {
                showChangedData();
            } else {
                closeStay();
            }
        }
    }

    /** The due is computed again under the locks and must match the F10 before. */
    private void closeStay() {
        int roomNo = rsv.room;
        readTotals();
        nextSeq = rsv.nextSeq;
        priceRemainingNights(true);
        if (balance + nightsNet + nightsTax != fo.checkedDue) {
            showChangedData();
            return;
        }
        if (fo.checkedDue != 0) {
            postPayment();
        }
        closeReservation();
        rom.occupiedBy = 0;
        rom.hkeep = 'D';
        rom.changeCount = Cobol.nextCount(rom.changeCount);
        work.rewrite(region.rom, rom);
        audit('O', "RSV", Cobol.digits(resNo, 7));
        work.commit();
        endConfirm();
        fo.payMethod = Cobol.spaces(2);
        fo.payAmount = Cobol.spaces(11);
        refreshStay();
        showLastPage();
        show("BI509I", Cobol.digits(roomNo, 3));
    }

    /** The CASH or CARD line carries the negated due; a refund line is positive. */
    private void postPayment() {
        String code = fo.payMethod.equals("CA") ? "CASH" : "CARD";
        readChargeCode(code);
        if (chg == null) {
            chargeCodeMissing("POST-PAYMENT", code);
        }
        long amount = -fo.checkedDue;
        writeFolioLine(businessDate, chg.code, chg.desc, amount,
                Cobol.divideRounded(amount * chg.taxRate, 10000));
    }

    /**
     * Every night after RSV-POSTED-THRU and before the end: the earlier of the business date and the
     * departure, but at least the day after arrival. With write, each one becomes a ROOM line.
     */
    private void priceRemainingNights(boolean write) {
        nightsAdded = 0;
        nightsNet = 0;
        nightsTax = 0;
        int arrivalDay = Cobol.integerOfDate(rsv.arrival);
        departDay = Cobol.integerOfDate(rsv.depart);
        endDay = Math.min(businessDay, departDay);
        if (endDay <= arrivalDay) {
            endDay = arrivalDay + 1;
        }
        int startDay = rsv.postedThru == 0
                ? arrivalDay : Cobol.integerOfDate(rsv.postedThru) + 1;
        readChargeCode("ROOM");
        if (chg == null) {
            chargeCodeMissing("READ-ROOM-TAXRATE", "ROOM");
        }
        int taxRate = chg.taxRate;
        for (int day = startDay; day < endDay; day++) {
            int date = Cobol.dateOfInteger(day);
            Pricing price = Pricing.night(rsv.rate, rsv.disc, taxRate, date);
            if (!price.ok) {
                leave("PRICE-ONE-NIGHT", "CALL BIVR01", "R01 REFUSED A NIGHT OF THE STAY");
            }
            nightsAdded++;
            nightsNet += price.net;
            nightsTax += price.tax;
            if (write) {
                String desc = "Room " + Cobol.digits(rsv.room, 3) + " night "
                        + Cobol.screenDate(date);
                writeFolioLine(date, "ROOM", Cobol.pad(desc, 30), price.net, price.tax);
            }
        }
    }

    /** An early check-out moves the departure to the end of the stay. */
    private void closeReservation() {
        rsv.status = 'O';
        rsv.nextSeq = nextSeq;
        if (endDay < departDay) {
            rsv.depart = Cobol.dateOfInteger(endDay);
        }
        if (nightsAdded > 0) {
            rsv.postedThru = Cobol.dateOfInteger(endDay - 1);
        }
        rewriteReservation();
    }

    private void rewriteReservation() {
        rsv.changeCount = Cobol.nextCount(rsv.changeCount);
        work.rewrite(region.rsv, rsv);
    }

    // Outcomes shared by both updates -------------------------------------------------------

    private void showRemoved() {
        work.rollback();
        endConfirm();
        clearFolio();
        refuse("RESNO", "BI010E");
    }

    /** The status changed meanwhile: current data and the message, no field in error. */
    private void showNotCheckedIn(String id) {
        work.rollback();
        endConfirm();
        refreshStay();
        showSamePage();
        show(id);
    }

    private void showChangedData() {
        work.rollback();
        endConfirm();
        refreshStay();
        if (error == null) {
            showSamePage();
            show("BI005E");
        }
    }

    // VSAM access ---------------------------------------------------------------------------

    private void readReservation() {
        rsv = region.rsv.read(Cobol.digits(resNo, 7));
        if (rsv != null) {
            String guestKey = Cobol.digits(rsv.guest, 6);
            gst = region.gst.read(guestKey);
            if (gst == null) {
                fileFailure("READ-GUEST", "READ BIGST", "BIGST", guestKey, RESP_NOTFND, 80);
            }
        }
    }

    private void readChargeCode(String code) {
        chg = region.chg.read(code);
    }

    private void chargeCodeMissing(String paragraph, String code) {
        fileFailure(paragraph, "READ BICHG", "BICHG", code, RESP_NOTFND, 80);
    }

    /** The line takes the next sequence of the reservation. */
    private void writeFolioLine(int date, String code, String desc, long amount, long tax) {
        Rec.Fol fol = new Rec.Fol();
        fol.resNo = resNo;
        fol.seq = nextSeq;
        fol.date = date;
        fol.code = code;
        fol.desc = desc;
        fol.amount = amount;
        fol.tax = tax;
        if (!work.write(region.fol, fol)) {
            fileFailure("WRITE-FOLIO-LINE", "WRITE BIFOL", "BIFOL", fol.key(), RESP_DUPREC, 150);
        }
        nextSeq = Cobol.fitInt(nextSeq + 1L, 3);
    }

    // TS queue: one item per page visited ---------------------------------------------------

    /** Item CA-PAGE-NO; null when it is missing or belongs to another folio. */
    private PageItem readPageItem() {
        List<Object> items = region.queues.get(queueName);
        if (items == null || ca.pageNo > items.size()) {
            return null;
        }
        return items.get(ca.pageNo - 1) instanceof PageItem item && item.resNo == resNo
                ? item : null;
    }

    private void writePageItem() {
        List<Object> items = region.queues.computeIfAbsent(queueName, k -> new ArrayList<>());
        PageItem item = new PageItem(resNo, firstSeq);
        if (ca.pageNo <= items.size()) {
            items.set(ca.pageNo - 1, item);
        } else {
            items.add(item);
        }
    }

    private void deleteQueue() {
        region.queues.remove(queueName);
    }
}
