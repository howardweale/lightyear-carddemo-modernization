package inn;

/** Program BIVO02: reservation F02, screen BI02A: new, change, cancel and inquire. */
final class Reservation extends Program {
    private static final int MAX_NIGHTS = 14;
    private static final int MAX_LEAD_DAYS = 365;
    private static final int FREE_CANCEL_DAYS = 2;

    private static final int SLOT_RSV = 1;
    private static final int SLOT_RTY = 2;
    private static final int SLOT_GST = 3;

    private static final String[] INPUTS = {"ACTION", "RESNO", "GUESTNO", "RTYPE", "ARRIVAL",
        "DEPART", "GUESTS", "DEPOSIT"};

    /** RI-MODE: which fields take input outside the confirm state. */
    private enum Mode {
        OPEN, SHOWN, CHANGE, DONE
    }

    /** WS-RES-INPUT, kept in CA-INPUT. */
    private static final class Input {
        // RI-FIELDS
        String action = " ";
        String resNo = Cobol.spaces(7);
        String guestNo = Cobol.spaces(6);
        String type = Cobol.spaces(3);
        String arrival = Cobol.spaces(10);
        String depart = Cobol.spaces(10);
        String guests = " ";
        String deposit = Cobol.spaces(10);

        // RI-SHOWN
        String guestName = "";
        String loyalty = "";
        String typeDesc = "";
        String status = "";
        int room;
        int nights;
        long rate;
        int disc;
        long estimate;
        long estTax;
        long balance;
        boolean stayShown;
        boolean recordShown;

        Mode mode = Mode.OPEN;
        String lastAction = " ";
        String lastResNo = Cobol.spaces(7);

        // RI-CHECKED: the values checked at Enter, applied by F10
        int checkedGuest;
        String checkedType = "";
        int checkedArrival;
        int checkedDepart;
        int checkedGuests;
        long checkedDeposit;
        long checkedRate;
        int checkedDisc;
        long checkedEstimate;

        // RI-ORIGINAL: the reservation as read by the first Enter of C
        String originalType = "";
        int originalArrival;
        int originalDepart;
        int originalGuests;
        long originalRate;
        int originalDisc;

        /** INITIALIZE RI-SHOWN RI-CHECKED RI-ORIGINAL, nothing shown, every field open. */
        void initShown() {
            guestName = "";
            loyalty = "";
            typeDesc = "";
            status = "";
            room = 0;
            nights = 0;
            rate = 0;
            disc = 0;
            estimate = 0;
            estTax = 0;
            balance = 0;
            stayShown = false;
            recordShown = false;
            checkedGuest = 0;
            checkedType = "";
            checkedArrival = 0;
            checkedDepart = 0;
            checkedGuests = 0;
            checkedDeposit = 0;
            checkedRate = 0;
            checkedDisc = 0;
            checkedEstimate = 0;
            originalType = "";
            originalArrival = 0;
            originalDepart = 0;
            originalGuests = 0;
            originalRate = 0;
            originalDisc = 0;
            mode = Mode.OPEN;
        }

        /** Guest number to deposit go blank. */
        void clearStay() {
            guestNo = Cobol.spaces(6);
            type = Cobol.spaces(3);
            arrival = Cobol.spaces(10);
            depart = Cobol.spaces(10);
            guests = " ";
            deposit = Cobol.spaces(10);
        }
    }

    private Input ri = new Input();
    /** The map field in error, or null. */
    private String error;
    /** The map field that takes the cursor without an error. */
    private String cursor = "ACTION";
    private boolean recheck;

    // WS-STAY and WS-VALUES
    private int arrivalDate;
    private int arrivalDay;
    private int departDate;
    private int departDay;
    private int guests;
    private int resNo;
    private int guestNo;
    private long rate;
    private int disc;
    private long deposit;
    private long estimate;
    private long fee;
    private long feeTax;
    private String feeDesc = "";

    // Records as last read
    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rty rty;

    Reservation(Task task, CommArea commArea) {
        super(task, commArea, "02");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            startReservation();
        } else {
            if (ca.input instanceof Input kept) {
                ri = kept;
            }
            setContext("BI02A");
            if (ca.state == CommArea.CONFIRM) {
                switch (aid) {
                    case "F3":
                        returnToMenu();
                        break;
                    case "F10":
                        confirmUpdate();
                        break;
                    case "F12":
                        ca.state = CommArea.ENTRY;
                        if (ca.action == 'C') {
                            cursor = "RTYPE";
                        }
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
                        checkEntries();
                        break;
                    case "F3":
                        returnToMenu();
                        break;
                    case "F10":
                        receiveScreen();
                        show("BI019E");
                        sendErase = false;
                        sendScreen();
                        break;
                    case "F12":
                        goBack();
                        break;
                    default:
                        rejectKey();
                        break;
                }
            }
        }
        endTask();
    }

    /** First display: empty, from the availability list, or from the reservation list. */
    private void startReservation() {
        if (freshSession()) {
            newCommArea();
        }
        setContext("BI02A");
        ca.state = CommArea.ENTRY;
        ca.action = ' ';
        ca.initCounters();
        ri = new Input();
        if (ca.linkAction == 'N') {
            ri.action = "N";
            ri.lastAction = "N";
            ri.type = Cobol.pad(ca.linkType, 3);
            ri.arrival = edit.dateFromNumber(ca.linkArrival);
            ri.depart = edit.dateFromNumber(ca.linkDeparture);
            if (ca.linkGuests > 0) {
                ri.guests = Cobol.digits(ca.linkGuests, 1);
            }
            show(ca.linkMsgId);
            cursor = "GUESTNO";
        } else if (ca.linkAction == 'I') {
            ri.action = "I";
            ri.lastAction = "I";
            resNo = ca.resNo;
            ri.resNo = Cobol.digits(resNo, 7);
            ri.lastResNo = ri.resNo;
            inquire();
        }
        ca.linkType = "";
        ca.linkAction = ' ';
        ca.linkMsgId = "";
        ca.linkArrival = 0;
        ca.linkDeparture = 0;
        ca.linkGuests = 0;
        ca.action = ri.action.charAt(0);
        sendErase = true;
        sendScreen();
    }

    private void returnToMenu() {
        ca.input = null;
        ca.nextMsgId = "";
        ca.state = CommArea.ENTRY;
        xctl("BIVO00");
    }

    /** F12 outside the confirm state: back to the list that opened this screen, or clear. */
    private void goBack() {
        if (ca.returnFunction.equals("F03")) {
            ca.input = null;
            ca.nextMsgId = "";
            xctl("BIVO03");
        }
        clearScreen();
    }

    private void clearScreen() {
        ri = new Input();
        ca.action = ' ';
        ca.state = CommArea.ENTRY;
        ca.initCounters();
        message = "";
        sendErase = true;
        sendScreen();
    }

    private void rejectKey() {
        show("BI002E");
        sendErase = true;
        sendScreen();
    }

    // Screen --------------------------------------------------------------------------------

    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI02A);
        if (map == null) {
            map = new MapData(ScreenMap.BI02A);
        }
        ri.action = Cobol.upper(map.clean("ACTION"));
        ri.resNo = Cobol.upper(map.clean("RESNO"));
        ri.guestNo = Cobol.upper(map.clean("GUESTNO"));
        ri.type = Cobol.upper(map.clean("RTYPE"));
        ri.arrival = Cobol.upper(map.clean("ARRIVAL"));
        ri.depart = Cobol.upper(map.clean("DEPART"));
        ri.guests = Cobol.upper(map.clean("GUESTS"));
        ri.deposit = Cobol.upper(map.clean("DEPOSIT"));
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI02A);
        out.set("HDDATE", headerDate);
        out.set("ACTION", ri.action);
        out.set("RESNO", ri.resNo);
        out.set("GUESTNO", ri.guestNo);
        out.set("RTYPE", ri.type);
        out.set("ARRIVAL", ri.arrival);
        out.set("DEPART", ri.depart);
        out.set("GUESTS", ri.guests);
        out.set("DEPOSIT", ri.deposit);
        out.set("GNAME", ri.guestName);
        out.set("LOYALTY", ri.loyalty);
        out.set("TDESC", ri.typeDesc);
        if (ri.stayShown) {
            out.set("NIGHTS", Cobol.edit("Z9", ri.nights));
            out.set("RATE", Cobol.edit("ZZ,ZZ9.99", ri.rate));
            out.set("DISC", Cobol.edit("Z9", ri.disc) + "%");
            out.set("ESTIMAT", Cobol.edit("ZZZ,ZZ9.99", ri.estimate));
            out.set("ESTTAX", Cobol.edit("ZZZ,ZZ9.99", ri.estTax));
        } else {
            out.set("NIGHTS", "");
            out.set("RATE", "");
            out.set("DISC", "");
            out.set("ESTIMAT", "");
            out.set("ESTTAX", "");
        }
        if (ri.recordShown) {
            out.set("RSTATUS", ri.status);
            out.set("ROOM", ri.room == 0 ? "" : Cobol.digits(ri.room, 3));
            out.set("BALANCE", Cobol.edit("-ZZZ,ZZ9.99", ri.balance));
        } else {
            out.set("RSTATUS", "");
            out.set("ROOM", "");
            out.set("BALANCE", "");
        }
        setAttributes(out);
        if (error != null) {
            out.error(error);
        } else {
            out.cursor(cursor);
        }
        out.set("MSGLINE", message);
        ca.input = ri;
        send(out);
    }

    /** Every input is autoskip in the confirm state; outside it, the mode opens fields. */
    private void setAttributes(MapData out) {
        out.attribute(Attr.ASKIP_FSET, INPUTS);
        if (ca.state == CommArea.CONFIRM || ri.mode == Mode.DONE) {
            return;
        }
        out.attribute(Attr.UNPROT_FSET, "ACTION", "RESNO");
        if (ri.mode == Mode.OPEN) {
            out.attribute(Attr.UNPROT_FSET, INPUTS);
        } else if (ri.mode == Mode.CHANGE) {
            out.attribute(Attr.UNPROT_FSET, "RTYPE", "ARRIVAL", "DEPART", "GUESTS");
        }
    }

    // Enter ---------------------------------------------------------------------------------

    private void refuse(String field, String id, String... values) {
        show(id, values);
        error = field;
    }

    private void checkEntries() {
        receiveScreen();
        if (ri.mode == Mode.DONE) {
            clearScreen();
            return;
        }
        if (!ri.action.equals(ri.lastAction) || !ri.resNo.equals(ri.lastResNo)) {
            restartAction();
        }
        ri.lastAction = ri.action;
        ca.action = ri.action.charAt(0);
        switch (ca.action) {
            case 'N':
                validateNew();
                if (error == null) {
                    ca.state = CommArea.CONFIRM;
                    show("BI207I");
                }
                break;
            case 'C':
                if (ri.mode == Mode.CHANGE) {
                    validateChange();
                    if (error == null) {
                        ca.state = CommArea.CONFIRM;
                        show("BI210I");
                    }
                } else {
                    openChange();
                }
                break;
            case 'X':
                checkCancel();
                break;
            case 'I':
                inquire();
                break;
            default:
                refuse("ACTION", "BI201E");
                break;
        }
        ri.lastResNo = ri.resNo;
        sendErase = false;
        sendScreen();
    }

    /** A changed action or number: values the program filled in are dropped. */
    private void restartAction() {
        if (ri.mode != Mode.OPEN) {
            ri.clearStay();
        }
        ri.initShown();
        ca.initCounters();
    }

    /** N: guest, room type, stay, guests, free rooms and deposit; also the recheck of F10. */
    private void validateNew() {
        error = null;
        ri.stayShown = false;
        ri.recordShown = false;
        checkGuest();
        if (error == null) {
            checkRoomType();
        }
        if (error == null) {
            rate = rty.rate;
            checkArrival(true);
        }
        if (error == null) {
            checkDeparture();
        }
        if (error == null) {
            checkGuests();
        }
        if (error == null) {
            checkAvailability(0);
        }
        if (error == null) {
            priceStay();
            checkDeposit();
        }
        if (error == null) {
            ri.checkedGuest = guestNo;
            ri.checkedType = rty.code;
            ri.checkedDeposit = deposit;
            keepCheckedStay();
            ca.counter(SLOT_GST, "BIGST", ri.guestNo, gst.changeCount);
            ca.counterUsed = SLOT_GST;
        }
    }

    /** C, first Enter: show the reservation and open its stay when it is booked. */
    private void openChange() {
        findReservation();
        if (error != null) {
            return;
        }
        if (rsv.status == 'B') {
            keepOriginal();
            show("BI217I");
            cursor = "RTYPE";
        } else {
            refuseNotBooked();
        }
    }

    private void keepOriginal() {
        ri.mode = Mode.CHANGE;
        ri.originalType = rsv.type;
        ri.originalArrival = arrivalDate;
        ri.originalDepart = departDate;
        ri.originalGuests = rsv.guests;
        ri.originalRate = rsv.rate;
        ri.originalDisc = rsv.disc;
    }

    /** C, next Enter and F10: a new type takes its current rate, discount and deposit stay. */
    private void validateChange() {
        error = null;
        resNo = Cobol.parseNumber(ri.resNo);
        ri.stayShown = false;
        checkRoomType();
        if (error == null) {
            rate = rty.code.equals(ri.originalType) ? ri.originalRate : rty.rate;
            disc = ri.originalDisc;
            checkArrival(false);
            if (error == null && arrivalDate != ri.originalArrival) {
                checkArrival(true);
            }
        }
        if (error == null) {
            checkDeparture();
        }
        if (error == null) {
            checkGuests();
        }
        if (error == null && rty.code.equals(ri.originalType)
                && arrivalDate == ri.originalArrival && departDate == ri.originalDepart
                && guests == ri.originalGuests) {
            refuse("RTYPE", "BI218E");
        }
        if (error == null) {
            checkAvailability(resNo);
        }
        if (error == null) {
            priceStay();
            ri.checkedType = rty.code;
            keepCheckedStay();
        }
    }

    /** X: show the reservation and the late fee, then wait for F10. */
    private void checkCancel() {
        findReservation();
        if (error != null) {
            return;
        }
        if (rsv.status != 'B') {
            refuseNotBooked();
            return;
        }
        computeCancelFee();
        ca.state = CommArea.CONFIRM;
        if (fee == 0) {
            show("BI212I");
        } else {
            show("BI213W", edit.editAmount(fee));
        }
    }

    private void inquire() {
        findReservation();
        if (error == null) {
            show("BI216I");
        }
    }

    private void refuseNotBooked() {
        refuse("RESNO", "BI209E", ri.status);
    }

    // Field checks --------------------------------------------------------------------------

    private void findReservation() {
        error = null;
        int number = Cobol.parseNumber(ri.resNo);
        if (number == Cobol.NUMBER_EMPTY) {
            refuse("RESNO", "BI009E");
        } else if (number == Cobol.NUMBER_BAD) {
            refuse("RESNO", "BI025E");
        } else {
            resNo = number;
            ri.resNo = Cobol.digits(resNo, 7);
            ca.resNo = resNo;
            readReservation();
            if (rsv == null) {
                refuse("RESNO", "BI011E");
            } else {
                showReservation();
            }
        }
    }

    private void checkGuest() {
        ri.guestName = "";
        ri.loyalty = "";
        int number = Cobol.parseNumber(ri.guestNo);
        if (number == Cobol.NUMBER_EMPTY) {
            refuse("GUESTNO", "BI009E");
        } else if (number == Cobol.NUMBER_BAD) {
            refuse("GUESTNO", "BI025E");
        } else {
            guestNo = number;
            ri.guestNo = Cobol.digits(guestNo, 6);
            gst = region.gst.read(ri.guestNo);
            if (gst == null) {
                refuse("GUESTNO", recheck ? "BI010E" : "BI012E");
            } else {
                showGuest();
            }
        }
    }

    private void checkRoomType() {
        ri.typeDesc = "";
        if (Cobol.isBlank(ri.type)) {
            refuse("RTYPE", "BI009E");
            return;
        }
        rty = region.rty.read(ri.type);
        if (rty == null) {
            refuse("RTYPE", recheck ? "BI010E" : "BI013E");
        } else {
            ri.typeDesc = rty.desc;
        }
    }

    private void checkArrival(boolean checkLead) {
        edit.dateToNumber(ri.arrival);
        if (!edit.ok()) {
            message = edit.line;
            error = "ARRIVAL";
            return;
        }
        arrivalDate = edit.date;
        arrivalDay = Cobol.integerOfDate(arrivalDate);
        if (checkLead) {
            if (arrivalDay < businessDay) {
                refuse("ARRIVAL", "BI020E");
            } else if (arrivalDay - businessDay > MAX_LEAD_DAYS) {
                refuse("ARRIVAL", "BI023E");
            }
        }
    }

    private void checkDeparture() {
        edit.dateToNumber(ri.depart);
        if (!edit.ok()) {
            message = edit.line;
            error = "DEPART";
            return;
        }
        departDate = edit.date;
        departDay = Cobol.integerOfDate(departDate);
        if (departDay <= arrivalDay) {
            refuse("DEPART", "BI021E");
        } else if (departDay - arrivalDay > MAX_NIGHTS) {
            refuse("DEPART", "BI022E");
        }
    }

    private void checkGuests() {
        char c = ri.guests.charAt(0);
        if (c == ' ') {
            refuse("GUESTS", "BI009E");
        } else if (c < '1' || c > '9') {
            refuse("GUESTS", "BI024E");
        } else {
            guests = c - '0';
            if (guests > rty.maxOcc) {
                refuse("GUESTS", "BI205E", rty.code, Cobol.digits(rty.maxOcc, 1));
            }
        }
    }

    private void checkAvailability(int exclude) {
        int lowest = Rooms.count(region, rty.code)[1];
        int capacity = lowest;
        for (int count : Rooms.bookedNights(region, rty.code, arrivalDay, departDay, 13, exclude)) {
            lowest = Math.min(lowest, capacity - count);
        }
        if (lowest < 1) {
            refuse("RTYPE", "BI206E");
        }
    }

    private void checkDeposit() {
        edit.signAllowed = false;
        edit.checkAmount(ri.deposit);
        if (edit.rc == Edit.EMPTY) {
            deposit = 0;
        } else if (edit.ok()) {
            deposit = edit.amount;
        } else {
            message = edit.line;
            error = "DEPOSIT";
        }
        if (error == null && deposit > estimate) {
            refuse("DEPOSIT", "BI215E", edit.editAmount(estimate));
        }
    }

    // Display of the records read -----------------------------------------------------------

    /** Name and loyalty level, with the discount of the level. */
    private void showGuest() {
        ri.guestName = Cobol.fullName(gst.last, gst.first, 46);
        switch (gst.loyalty) {
            case 'S':
                ri.loyalty = "Silver";
                disc = 5;
                break;
            case 'G':
                ri.loyalty = "Gold";
                disc = 10;
                break;
            default:
                ri.loyalty = "None";
                disc = 0;
                break;
        }
    }

    private void showReservation() {
        guestNo = rsv.guest;
        ri.guestNo = Cobol.digits(guestNo, 6);
        showGuest();
        ri.type = rsv.type;
        ri.typeDesc = rty.desc;
        arrivalDate = rsv.arrival;
        ri.arrival = edit.dateFromNumber(arrivalDate);
        arrivalDay = Cobol.integerOfDate(arrivalDate);
        departDate = rsv.depart;
        ri.depart = edit.dateFromNumber(departDate);
        guests = rsv.guests;
        ri.guests = Cobol.digits(guests, 1);
        ri.deposit = Cobol.pad(edit.editAmount(rsv.deposit), 10);
        ri.status = rsv.statusName();
        ri.room = rsv.room;
        rate = rsv.rate;
        disc = rsv.disc;
        priceStay();
        readBalance();
        ri.recordShown = true;
        ri.mode = Mode.SHOWN;
        ca.counter(SLOT_RSV, "BIRSV", ri.resNo, rsv.changeCount);
        ca.counterUsed = SLOT_RSV;
    }

    private void keepCheckedStay() {
        ri.checkedArrival = arrivalDate;
        ri.checkedDepart = departDate;
        ri.checkedGuests = guests;
        ri.checkedRate = rate;
        ri.checkedDisc = disc;
        ri.checkedEstimate = estimate;
        ca.counter(SLOT_RTY, "BIRTY", rty.code, rty.changeCount);
        if (ca.counterUsed < SLOT_RTY) {
            ca.counterUsed = SLOT_RTY;
        }
    }

    // Pricing -------------------------------------------------------------------------------

    private void priceStay() {
        Rec.Chg room = readChargeCode("ROOM");
        Pricing price = Pricing.stay(rate, disc, room.taxRate, arrivalDate, departDate);
        if (!price.ok) {
            leave("PRICE-STAY", "CALL BIVR01", "THE PRICING ROUTINE REJECTED A CHECKED STAY");
        }
        estimate = price.total;
        ri.estimate = price.total;
        ri.estTax = price.tax;
        ri.nights = price.nights;
        ri.rate = rate;
        ri.disc = disc;
        ri.stayShown = true;
    }

    /** Free up to two days before arrival, then the net price of the first night. */
    private void computeCancelFee() {
        fee = 0;
        feeTax = 0;
        if (arrivalDay - businessDay >= FREE_CANCEL_DAYS) {
            return;
        }
        Rec.Chg code = readChargeCode("CANX");
        Pricing price = Pricing.night(rsv.rate, rsv.disc, code.taxRate, arrivalDate);
        if (!price.ok) {
            leave("COMPUTE-CANCEL-FEE", "CALL BIVR01",
                    "THE PRICING ROUTINE REJECTED A FIRST NIGHT");
        }
        fee = price.net;
        feeTax = price.tax;
        feeDesc = code.desc;
    }

    // F10 -----------------------------------------------------------------------------------

    private void confirmUpdate() {
        recheck = true;
        lockControl();
        ca.auditState = ctl.auditState;
        if (ctl.auditRunning()) {
            show("BI004E");
        } else {
            ca.state = CommArea.ENTRY;
            switch (ca.action) {
                case 'N':
                    confirmNew();
                    break;
                case 'C':
                    confirmChange();
                    break;
                case 'X':
                    confirmCancel();
                    break;
                default:
                    show("BI019E");
                    break;
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void confirmNew() {
        int seenGuest = ca.counterValue[SLOT_GST];
        int seenType = ca.counterValue[SLOT_RTY];
        validateNew();
        if (error != null) {
            return;
        }
        if (gst.changeCount != seenGuest || rty.changeCount != seenType) {
            show("BI005E");
            return;
        }
        resNo = ctl.nextResNo;
        ctl.nextResNo = Cobol.fitInt(ctl.nextResNo + 1L, 7);
        ctl.changeCount = Cobol.nextCount(ctl.changeCount);
        work.rewrite(region.ctl, ctl);
        writeReservation();
        if (ri.checkedDeposit > 0) {
            Rec.Chg code = readChargeCode("DEPO");
            long amount = -ri.checkedDeposit;
            writeFolioLine(1, code.code, code.desc, amount,
                    Cobol.divideRounded(amount * code.taxRate, 10000));
        }
        audit(ca.action, "RSV", Cobol.digits(resNo, 7));
        work.commit();
        ri.resNo = Cobol.digits(resNo, 7);
        ri.lastResNo = ri.resNo;
        ca.resNo = resNo;
        ri.status = "Booked";
        ri.room = 0;
        readBalance();
        ri.recordShown = true;
        ri.mode = Mode.DONE;
        show("BI208I", ri.resNo, edit.editAmount(ri.checkedEstimate));
    }

    private void writeReservation() {
        Rec.Rsv r = new Rec.Rsv();
        r.number = resNo;
        r.guest = ri.checkedGuest;
        r.type = ri.checkedType;
        r.arrival = ri.checkedArrival;
        r.depart = ri.checkedDepart;
        r.guests = ri.checkedGuests;
        r.status = 'B';
        r.rate = ri.checkedRate;
        r.disc = ri.checkedDisc;
        r.deposit = ri.checkedDeposit;
        r.bookedOn = businessDate;
        r.nextSeq = ri.checkedDeposit > 0 ? 2 : 1;
        r.invoiced = 'N';
        if (!work.write(region.rsv, r)) {
            fileFailure("WRITE-RESERVATION", "WRITE BIRSV", "BIRSV", r.key(), RESP_DUPREC, 150);
        }
    }

    private void confirmChange() {
        resNo = Cobol.parseNumber(ri.resNo);
        readReservation();
        if (rsv == null) {
            showRecordGone();
            return;
        }
        if (rsv.changeCount != ca.counterValue[SLOT_RSV]) {
            showChangedReservation();
            return;
        }
        int seenType = ca.counterValue[SLOT_RTY];
        validateChange();
        if (error != null) {
            return;
        }
        if (rty.changeCount != seenType) {
            show("BI005E");
            return;
        }
        rsv = work.readForUpdate(region.rsv, Cobol.digits(resNo, 7));
        if (rsv == null) {
            showRecordGone();
            return;
        }
        if (rsv.changeCount != ca.counterValue[SLOT_RSV]) {
            work.unlock(region.rsv, rsv.key());
            showChangedReservation();
            return;
        }
        rsv.type = ri.checkedType;
        rsv.arrival = ri.checkedArrival;
        rsv.depart = ri.checkedDepart;
        rsv.guests = ri.checkedGuests;
        rsv.rate = ri.checkedRate;
        rsv.changeCount = Cobol.nextCount(rsv.changeCount);
        work.rewrite(region.rsv, rsv);
        audit(ca.action, "RSV", Cobol.digits(resNo, 7));
        work.commit();
        rereadReservation();
        show("BI211I", ri.resNo);
    }

    private void confirmCancel() {
        resNo = Cobol.parseNumber(ri.resNo);
        rsv = work.readForUpdate(region.rsv, Cobol.digits(resNo, 7));
        if (rsv == null) {
            showRecordGone();
            return;
        }
        if (rsv.changeCount != ca.counterValue[SLOT_RSV]) {
            work.unlock(region.rsv, rsv.key());
            showChangedReservation();
            return;
        }
        if (rsv.status != 'B') {
            work.unlock(region.rsv, rsv.key());
            rereadReservation();
            refuseNotBooked();
            return;
        }
        arrivalDate = rsv.arrival;
        arrivalDay = Cobol.integerOfDate(arrivalDate);
        computeCancelFee();
        int seq = rsv.nextSeq;
        if (fee > 0) {
            rsv.nextSeq = Cobol.fitInt(rsv.nextSeq + 1L, 3);
        }
        rsv.status = 'C';
        rsv.changeCount = Cobol.nextCount(rsv.changeCount);
        work.rewrite(region.rsv, rsv);
        if (fee > 0) {
            writeFolioLine(seq, "CANX", feeDesc, fee, feeTax);
        }
        audit(ca.action, "RSV", Cobol.digits(resNo, 7));
        work.commit();
        rereadReservation();
        show("BI214I", ri.resNo, edit.editAmount(ri.balance));
    }

    /** BI005E with the current data; C opens the stay again. */
    private void showChangedReservation() {
        rereadReservation();
        if (error == null) {
            if (ca.action == 'C' && rsv.status == 'B') {
                keepOriginal();
            }
            show("BI005E");
        }
    }

    /** BI010E keeps action and number and clears the rest. */
    private void showRecordGone() {
        ri.clearStay();
        ri.initShown();
        ca.initCounters();
        show("BI010E");
    }

    private void rereadReservation() {
        error = null;
        resNo = Cobol.parseNumber(ri.resNo);
        readReservation();
        if (rsv == null) {
            showRecordGone();
            error = "RESNO";
        } else {
            showReservation();
        }
    }

    // VSAM access ---------------------------------------------------------------------------

    /** The reservation of resNo with its guest and room type; rsv stays null when it is gone. */
    private void readReservation() {
        String key = Cobol.digits(resNo, 7);
        rsv = region.rsv.read(key);
        if (rsv == null) {
            return;
        }
        guestNo = rsv.guest;
        gst = region.gst.read(Cobol.digits(guestNo, 6));
        rty = region.rty.read(rsv.type);
        if (gst == null || rty == null) {
            fail("READ-RESERVATION", "READ BIGST OR BIRTY", "BIRSV", key, 0, 0,
                    "GUEST OR ROOM TYPE OF RESERVATION IS MISSING");
        }
    }

    private Rec.Chg readChargeCode(String code) {
        Rec.Chg chg = region.chg.read(code);
        if (chg == null) {
            throw fileFailure("READ-CHARGE-CODE", "READ BICHG", "BICHG", code, RESP_NOTFND, 80);
        }
        return chg;
    }

    /** The balance is the sum of all nets and taxes of the folio. */
    private void readBalance() {
        long sum = 0;
        Ksds.Browse<Rec.Fol> browse = region.fol.startBrowse(Cobol.digits(resNo, 7));
        Rec.Fol fol = browse == null ? null : browse.next();
        while (fol != null && fol.resNo == resNo) {
            sum += fol.amount + fol.tax;
            fol = browse.next();
        }
        ri.balance = Cobol.fit(sum, 9);
    }

    private void writeFolioLine(int seq, String code, String desc, long amount, long tax) {
        Rec.Fol fol = new Rec.Fol();
        fol.resNo = resNo;
        fol.seq = seq;
        fol.date = businessDate;
        fol.code = code;
        fol.desc = desc;
        fol.amount = amount;
        fol.tax = tax;
        if (!work.write(region.fol, fol)) {
            fileFailure("WRITE-FOLIO-LINE", "WRITE BIFOL", "BIFOL", fol.key(), RESP_DUPREC, 150);
        }
    }
}
