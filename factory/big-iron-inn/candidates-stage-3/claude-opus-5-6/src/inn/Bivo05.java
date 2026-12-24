package inn;

/** BIVO05, folio and check-out F05. */
final class Bivo05 extends Prog {
    private static final int PAGE_SIZE = 8;
    private static final int SLOT_RSV = 1;
    private static final int SLOT_ROM = 2;
    private static final String[] INPUTS = {
        "RESNO", "PCODE", "PAMOUNT", "PTEXT", "PAYMETH", "PAYAMT"};

    /** WS-TS-RECORD, one item for each page visited. */
    private static final class Page {
        final int resNo;
        final int firstSeq;

        Page(int resNo, int firstSeq) {
            this.resNo = resNo;
            this.firstSeq = firstSeq;
        }
    }

    /** WS-FOLIO-INPUT. */
    private static final class Input {
        String resno = Cob.spaces(7);
        String pcode = Cob.spaces(4);
        String pamount = Cob.spaces(10);
        String ptext = Cob.spaces(28);
        String paymeth = Cob.spaces(2);
        String payamt = Cob.spaces(11);
        // FO-SHOWN
        String room;
        String gname;
        String arrival;
        String depart;
        String status;
        String posted;
        /** SEQ, DAT, COD, DSC, AMT and TAX of each row. */
        final String[][] line = new String[PAGE_SIZE + 1][];
        String charges;
        String taxtot;
        String payments;
        String balance;
        int shownResno;
        int linesShown;
        int lastSeq;
        boolean more;
        /** Space none, P posting, O check-out. */
        char pending = ' ';
        String pCode;
        String pDesc;
        long pAmount;
        int pTaxrate;
        long cDue;

        Input() {
            clearShown();
        }

        void clearShown() {
            room = "";
            gname = "";
            arrival = "";
            depart = "";
            status = "";
            posted = "";
            clearLines();
            charges = "";
            taxtot = "";
            payments = "";
            balance = "";
            shownResno = 0;
        }

        void clearLines() {
            for (int i = 1; i <= PAGE_SIZE; i++) {
                line[i] = new String[] {"", "", "", "", "", ""};
            }
            linesShown = 0;
            lastSeq = 0;
            more = false;
        }
    }

    private Input in;
    /** WS-ERROR-FIELD: space, R, C, A, M or P. */
    private char error = ' ';

    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rom rom;
    private Rec.Chg chg;

    private int resNo;
    private int roomNo;
    private int firstSeq;
    private int nextSeq;
    private long balance;
    private int departDay;
    private int endDay;
    private int nightsAdded;
    private long nightsNet;
    private long nightsTax;

    Bivo05(Task task) {
        super(task, "BIVO05", "F05", "BI05A");
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        setContext();
        if (first) {
            clearScreen();
            throw endTask();
        }
        in = (Input) ca.input;
        if (ca.state == 'C') {
            switch (task.aid) {
                case "F3":
                    throw toMenu();
                case "F10":
                    if (in.pending == 'P') {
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
            switch (task.aid) {
                case "ENTER":
                    displayFolio();
                    break;
                case "F3":
                    throw toMenu();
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
        throw endTask();
    }

    private Task.Leave toMenu() {
        deleteQueue();
        ca.pageNo = 0;
        ca.state = 'E';
        return returnToMenu();
    }

    private void clearScreen() {
        deleteQueue();
        in = new Input();
        ca.state = 'E';
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.pageNo = 0;
        ca.clearCounters();
        sendErase = true;
        sendScreen();
    }

    private void endConfirm() {
        ca.state = 'E';
        in.pending = ' ';
    }

    private void rejectKey() {
        msg("BI002E");
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        SymMap m = receive(Maps.BI05A);
        in.resno = cleanUpper(m.in("RESNO"));
        in.pcode = cleanUpper(m.in("PCODE"));
        in.pamount = cleanUpper(m.in("PAMOUNT"));
        in.ptext = cleanUpper(m.in("PTEXT"));
        in.paymeth = cleanUpper(m.in("PAYMETH"));
        in.payamt = cleanUpper(m.in("PAYAMT"));
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI05A);
        m.put("HDDATE", dateText);
        m.put("RESNO", in.resno);
        m.put("ROOM", in.room);
        m.put("GNAME", in.gname);
        m.put("ARRIVAL", in.arrival);
        m.put("DEPART", in.depart);
        m.put("RSTATUS", in.status);
        m.put("POSTED", in.posted);
        String[] names = {"SEQ", "DAT", "COD", "DSC", "AMT", "TAX"};
        for (int i = 1; i <= PAGE_SIZE; i++) {
            char attr = i > in.linesShown ? Attr.ASKIP_DRK : Attr.ASKIP;
            String n = Cob.num(i, 2);
            for (int k = 0; k < names.length; k++) {
                m.put(names[k] + n, in.line[i][k]).attr(names[k] + n, attr);
            }
        }
        m.put("CHARGES", in.charges);
        m.put("TAXTOT", in.taxtot);
        m.put("PAYMNTS", in.payments);
        m.put("BALANCE", in.balance);
        m.put("PCODE", in.pcode);
        m.put("PAMOUNT", in.pamount);
        m.put("PTEXT", in.ptext);
        m.put("PAYMETH", in.paymeth);
        m.put("PAYAMT", in.payamt);
        setAttributes(m);
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    private void setAttributes(SymMap m) {
        boolean confirm = ca.state == 'C';
        boolean paying = confirm && in.pending == 'O';
        for (int i = 0; i < INPUTS.length; i++) {
            boolean open = !confirm || paying && i >= 4;
            m.attr(INPUTS[i], open ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        }
        String wrong = null;
        switch (error) {
            case 'R':
                wrong = "RESNO";
                break;
            case 'C':
                wrong = "PCODE";
                break;
            case 'A':
                wrong = "PAMOUNT";
                break;
            case 'M':
                wrong = "PAYMETH";
                break;
            case 'P':
                wrong = "PAYAMT";
                break;
            default:
                m.cursor(paying ? "PAYMETH" : "RESNO");
                break;
        }
        if (wrong != null) {
            m.attr(wrong, Attr.UNPROT_BRT_FSET).cursor(wrong);
        }
    }

    private void fail(char field, String id, String... values) {
        msg(id, values);
        error = field;
    }

    // Enter, F7 and F8

    private void displayFolio() {
        receiveScreen();
        ca.pageNo = 0;
        loadFolio();
        if (error == ' ') {
            msg("BI510I", ed.editAmount(balance));
        }
        sendErase = false;
        sendScreen();
    }

    private void loadFolio() {
        switch (parseNumber(in.resno)) {
            case EMPTY:
                fail('R', "BI009E");
                return;
            case BAD:
                fail('R', "BI025E");
                return;
            default:
                break;
        }
        resNo = numValue;
        in.resno = Cob.num(resNo, 7);
        if (!readReservation()) {
            clearFolio();
            fail('R', "BI011E");
            return;
        }
        if (resNo != in.shownResno) {
            deleteQueue();
            ca.pageNo = 0;
        }
        moveReservation();
        readTotals();
        showSamePage();
    }

    private void moveReservation() {
        in.shownResno = resNo;
        ca.resNo = resNo;
        ca.keepCounter(SLOT_RSV, "BIRSV", in.resno, rsv.count);
        ca.counterUsed = 1;
        ca.roomNo = rsv.room;
        in.room = rsv.room == 0 ? "" : Cob.num(rsv.room, 3);
        in.gname = guestName(gst);
        in.arrival = showDate(rsv.arrival);
        in.depart = showDate(rsv.depart);
        in.status = listedStatus(rsv.status);
    }

    private void clearFolio() {
        deleteQueue();
        in.clearShown();
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.pageNo = 0;
        ca.clearCounters();
    }

    private void readTotals() {
        long charges = 0;
        long taxes = 0;
        long payments = 0;
        int roomNights = 0;
        er.paragraph = "READ-TOTALS";
        for (Rec.Fol f : folio(resNo)) {
            if (!readChargeCode(f.code)) {
                throw fileFailure("ADD-TOTAL-LINE", "READ BICHG", "BICHG", f.code, NOTFND);
            }
            if (chg.kind == 'C' || chg.kind == 'S') {
                charges += f.amount;
            } else if (chg.kind == 'P' || chg.kind == 'R') {
                payments += f.amount;
            }
            taxes += f.tax;
            if (f.code.equals("ROOM")) {
                roomNights++;
            }
        }
        balance = charges + taxes + payments;
        in.charges = Cob.floatMinus(charges, 7);
        in.taxtot = Cob.floatMinus(taxes, 7);
        in.payments = Cob.floatMinus(payments, 7);
        in.balance = Cob.floatMinus(balance, 7);
        in.posted = Integer.toString(roomNights % 100);
    }

    private void pageForward() {
        receiveScreen();
        if (in.shownResno == 0 || !in.more) {
            msg("BI015W");
        } else {
            refreshStay();
            if (error == ' ') {
                showNextPage();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void pageBack() {
        receiveScreen();
        if (in.shownResno == 0 || ca.pageNo <= 1) {
            msg("BI014W");
        } else {
            refreshStay();
            if (error == ' ') {
                ca.pageNo--;
                showSamePage();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void refreshStay() {
        resNo = in.shownResno;
        in.resno = Cob.num(resNo, 7);
        if (readReservation()) {
            moveReservation();
            readTotals();
        } else {
            clearFolio();
            fail('R', "BI010E");
        }
    }

    private void showFirstPage() {
        deleteQueue();
        ca.pageNo = 1;
        firstSeq = 0;
        writePageItem();
        fillPage();
    }

    private void showSamePage() {
        Object item = ca.pageNo == 0 ? null : readQueue(ca.pageNo);
        if (item instanceof Page && ((Page) item).resNo == resNo) {
            firstSeq = ((Page) item).firstSeq;
            fillPage();
        } else {
            showFirstPage();
        }
    }

    private void showNextPage() {
        firstSeq = (in.lastSeq + 1) % 1000;
        ca.pageNo = (ca.pageNo + 1) % 1000;
        writePageItem();
        fillPage();
    }

    private void showLastPage() {
        showSamePage();
        while (in.more) {
            showNextPage();
        }
    }

    private void writePageItem() {
        writeQueue(ca.pageNo, new Page(resNo, firstSeq));
    }

    private void fillPage() {
        in.clearLines();
        er.paragraph = "FILL-PAGE";
        for (Rec.Fol f : store.fol.from(Cob.num(resNo, 7) + Cob.num(firstSeq, 3))) {
            if (f.resno != resNo) {
                break;
            }
            if (in.linesShown == PAGE_SIZE) {
                in.more = true;
                break;
            }
            in.linesShown++;
            in.lastSeq = f.seq;
            in.line[in.linesShown] = new String[] {
                Cob.num(f.seq, 3), showDate(f.date), f.code, f.desc,
                Cob.floatMinus(f.amount, 6), Cob.floatMinus(f.tax, 6)};
        }
    }

    // F6 and F10: post one line

    private void checkPosting() {
        receiveScreen();
        loadFolio();
        if (error == ' ' && rsv.status != 'I') {
            fail('C', "BI501E");
        }
        if (error == ' ') {
            checkChargeCode();
        }
        if (error == ' ') {
            checkPostingAmount();
        }
        if (error == ' ') {
            in.pCode = chg.code;
            in.pTaxrate = chg.taxrate;
            in.pDesc = Cob.blank(in.ptext) ? chg.desc : Cob.pad(in.ptext, 30);
            in.pAmount = chg.kind == 'P' ? -ed.amount : ed.amount;
            in.pending = 'P';
            ca.state = 'C';
            msg("BI511I");
        }
        sendErase = false;
        sendScreen();
    }

    private void checkChargeCode() {
        if (Cob.blank(in.pcode)) {
            fail('C', "BI009E");
        } else if (!readChargeCode(in.pcode)) {
            fail('C', "BI502E");
        } else if (chg.kind != 'C' && chg.kind != 'P') {
            fail('C', "BI503E", chg.code);
        }
    }

    private void checkPostingAmount() {
        ed.signAllowed = false;
        ed.checkAmount(in.pamount);
        if (ed.rc == Edit.EMPTY) {
            fail('A', "BI009E");
        } else if (!ed.ok()) {
            message = ed.msgLine;
            error = 'A';
        } else if (ed.amount < 1 || ed.amount > 999999) {
            fail('A', "BI504E");
        }
    }

    private void confirmPosting() {
        if (ctl.running()) {
            msg("BI004E");
        } else {
            applyPosting();
        }
        sendErase = false;
        sendScreen();
    }

    private void applyPosting() {
        resNo = in.shownResno;
        int seen = ca.counter(SLOT_RSV);
        if (!lockReservation()) {
            showRemoved();
        } else if (rsv.status != 'I') {
            showNotCheckedIn("BI501E");
        } else if (rsv.count != seen) {
            showChangedData();
        } else {
            postLine();
        }
    }

    private void showNotCheckedIn(String id) {
        store.rollback();
        endConfirm();
        refreshStay();
        showSamePage();
        msg(id);
    }

    private void postLine() {
        nextSeq = rsv.nextSeq;
        String seqText = Cob.num(nextSeq, 3);
        long tax = Cob.roundDiv(in.pAmount * in.pTaxrate, 10000);
        writeFolioLine(in.pCode, in.pDesc, businessDate, in.pAmount, tax);
        rsv.nextSeq = nextSeq;
        rewriteReservation();
        writeAudit('P', "RSV", Cob.num(resNo, 7));
        commit();
        endConfirm();
        in.pcode = Cob.spaces(4);
        in.pamount = Cob.spaces(10);
        in.ptext = Cob.spaces(28);
        refreshStay();
        showLastPage();
        msg("BI505I", seqText, ed.editAmount(balance));
    }

    // F10: check-out

    private void startCheckOut() {
        receiveScreen();
        loadFolio();
        if (error == ' ' && rsv.status != 'I') {
            fail('R', "BI512E");
        }
        if (error == ' ') {
            roomNo = rsv.room;
            rom = store.rom.read(Cob.num(roomNo, 3));
            if (rom == null) {
                fail('R', "BI010E");
            }
        }
        if (error == ' ') {
            ca.keepCounter(SLOT_ROM, "BIROM", in.room, rom.count);
            ca.counterUsed = 2;
            priceRemainingNights(false);
            long due = balance + nightsNet + nightsTax;
            in.cDue = Cob.cut(due, 7);
            in.pending = 'O';
            ca.state = 'C';
            msg("BI506I", Integer.toString(nightsAdded), ed.editAmount(due));
        }
        sendErase = false;
        sendScreen();
    }

    private void confirmCheckOut() {
        receiveScreen();
        if (in.cDue != 0 && !in.paymeth.equals("CA") && !in.paymeth.equals("CC")) {
            fail('M', "BI507E");
        }
        if (error == ' ') {
            checkPaymentAmount();
        }
        if (error == ' ') {
            if (ctl.running()) {
                msg("BI004E");
            } else {
                applyCheckOut();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void checkPaymentAmount() {
        ed.signAllowed = true;
        ed.checkAmount(in.payamt);
        if (ed.rc == Edit.REJECTED) {
            message = ed.msgLine;
            error = 'P';
        } else if (ed.amount != in.cDue) {
            fail('P', "BI508E", ed.editAmount(in.cDue));
        }
    }

    private void applyCheckOut() {
        resNo = in.shownResno;
        int seenRsv = ca.counter(SLOT_RSV);
        int seenRom = ca.counter(SLOT_ROM);
        if (!lockReservation()) {
            showRemoved();
        } else if (rsv.status != 'I') {
            showNotCheckedIn("BI512E");
        } else if (rsv.count != seenRsv) {
            showChangedData();
        } else {
            roomNo = rsv.room;
            String key = Cob.num(roomNo, 3);
            rom = store.rom.read(key);
            if (rom != null) {
                mark("LOCK-ROOM", "READ BIROM UPDATE", "BIROM", key);
            }
            if (rom == null || rom.count != seenRom) {
                showChangedData();
            } else {
                closeStay();
            }
        }
    }

    private void closeStay() {
        readTotals();
        nextSeq = rsv.nextSeq;
        priceRemainingNights(true);
        if (balance + nightsNet + nightsTax != in.cDue) {
            showChangedData();
            return;
        }
        if (in.cDue != 0) {
            postPayment();
        }
        closeReservation();
        rom.occupiedBy = 0;
        rom.hkeep = 'D';
        rom.count = Cob.nextCount(rom.count);
        rewrite(store.rom, rom, "FREE-ROOM", "BIROM");
        writeAudit('O', "RSV", Cob.num(resNo, 7));
        commit();
        endConfirm();
        in.paymeth = Cob.spaces(2);
        in.payamt = Cob.spaces(11);
        refreshStay();
        showLastPage();
        msg("BI509I", Cob.num(roomNo, 3));
    }

    private void postPayment() {
        String code = in.paymeth.equals("CA") ? "CASH" : "CARD";
        if (!readChargeCode(code)) {
            throw fileFailure("POST-PAYMENT", "READ BICHG", "BICHG", code, NOTFND);
        }
        long amount = -in.cDue;
        writeFolioLine(code, chg.desc, businessDate, amount,
                Cob.roundDiv(amount * chg.taxrate, 10000));
    }

    /** Prices the nights not posted yet, and writes their ROOM lines at F10. */
    private void priceRemainingNights(boolean write) {
        nightsAdded = 0;
        nightsNet = 0;
        nightsTax = 0;
        int arrivalDay = Cob.dayOf(rsv.arrival);
        departDay = Cob.dayOf(rsv.depart);
        endDay = Math.min(businessDay, departDay);
        if (endDay <= arrivalDay) {
            endDay = arrivalDay + 1;
        }
        int startDay = rsv.postedThru == 0 ? arrivalDay : Cob.dayOf(rsv.postedThru) + 1;
        if (!readChargeCode("ROOM")) {
            throw fileFailure("READ-ROOM-TAXRATE", "READ BICHG", "BICHG", "ROOM", NOTFND);
        }
        int taxrate = chg.taxrate;
        for (int day = startDay; day < endDay; day++) {
            int night = Cob.dateOf(day);
            Price p = Price.night(rsv.rate, rsv.disc, taxrate, night);
            if (!p.ok) {
                er.paragraph = "PRICE-ONE-NIGHT";
                er.command = "CALL BIVR01";
                throw detailFailure("R01 REFUSED A NIGHT OF THE STAY");
            }
            nightsAdded = (nightsAdded + 1) % 100;
            nightsNet = Cob.cut(nightsNet + p.net, 7);
            nightsTax = Cob.cut(nightsTax + p.tax, 7);
            if (write) {
                String desc = "Room " + Cob.num(rsv.room, 3) + " night " + showDate(night);
                writeFolioLine("ROOM", Cob.pad(desc, 30), night, p.net, p.tax);
            }
        }
    }

    private void closeReservation() {
        rsv.status = 'O';
        rsv.nextSeq = nextSeq;
        if (endDay < departDay) {
            rsv.depart = Cob.dateOf(endDay);
        }
        if (nightsAdded > 0) {
            rsv.postedThru = Cob.dateOf(endDay - 1);
        }
        rewriteReservation();
    }

    private void rewriteReservation() {
        rsv.count = Cob.nextCount(rsv.count);
        rewrite(store.rsv, rsv, "REWRITE-RESERVATION", "BIRSV");
    }

    // Outcomes of both updates

    private void showRemoved() {
        store.rollback();
        endConfirm();
        clearFolio();
        fail('R', "BI010E");
    }

    private void showChangedData() {
        store.rollback();
        endConfirm();
        refreshStay();
        if (error == ' ') {
            showSamePage();
            msg("BI005E");
        }
    }

    // Records

    private boolean readReservation() {
        rsv = store.rsv.read(Cob.num(resNo, 7));
        if (rsv == null) {
            return false;
        }
        String key = Cob.num(rsv.guest, 6);
        gst = store.gst.read(key);
        if (gst == null) {
            throw fileFailure("READ-GUEST", "READ BIGST", "BIGST", key, NOTFND);
        }
        return true;
    }

    private boolean lockReservation() {
        String key = Cob.num(resNo, 7);
        rsv = store.rsv.read(key);
        if (rsv == null) {
            return false;
        }
        mark("LOCK-RESERVATION", "READ BIRSV UPDATE", "BIRSV", key);
        return true;
    }

    private boolean readChargeCode(String code) {
        chg = store.chg.read(code);
        return chg != null;
    }

    /** WRITE-FOLIO-LINE: the line takes the next sequence of the reservation. */
    private void writeFolioLine(String code, String desc, int date, long amount, long tax) {
        Rec.Fol f = new Rec.Fol();
        f.resno = resNo;
        f.seq = nextSeq;
        f.date = date;
        f.code = code;
        f.desc = desc;
        f.amount = amount;
        f.tax = tax;
        write(store.fol, f, "WRITE-FOLIO-LINE", "BIFOL");
        nextSeq = (nextSeq + 1) % 1000;
    }
}
