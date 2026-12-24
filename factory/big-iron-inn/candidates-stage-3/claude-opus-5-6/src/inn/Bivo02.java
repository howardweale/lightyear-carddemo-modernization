package inn;

/** BIVO02, reservation F02: new, change, cancel and inquire. */
final class Bivo02 extends Prog {
    private static final int MAX_NIGHTS = 14;
    private static final int MAX_LEAD_DAYS = 365;
    private static final int FREE_CANCEL_DAYS = 2;
    private static final int SLOT_RSV = 1;
    private static final int SLOT_RTY = 2;
    private static final int SLOT_GST = 3;
    private static final String[] INPUTS = {
        "ACTION", "RESNO", "GUESTNO", "RTYPE", "ARRIVAL", "DEPART", "GUESTS", "DEPOSIT"};

    /** WS-RES-INPUT. */
    private static final class Input {
        // RI-FIELDS
        String action = " ";
        String resno = Cob.spaces(7);
        String guestno;
        String type;
        String arrival;
        String depart;
        String guests;
        String deposit;
        // RI-SHOWN
        String gname;
        String loyalty;
        String tdesc;
        String status;
        int room;
        int nights;
        long rate;
        int disc;
        long estimate;
        long esttax;
        long balance;
        boolean stayShown;
        boolean recordShown;
        /** Space open, S shown, C change, D done. */
        char mode = ' ';
        String lastAction = " ";
        String lastResno = Cob.spaces(7);
        // RI-CHECKED
        int cGuest;
        String cType;
        int cArrival;
        int cDepart;
        int cGuests;
        long cDeposit;
        long cRate;
        int cDisc;
        long cEstimate;
        // RI-ORIGINAL
        String oType;
        int oArrival;
        int oDepart;
        int oGuests;
        long oRate;
        int oDisc;

        Input() {
            clearEntries();
            clearShown();
        }

        void clearEntries() {
            guestno = Cob.spaces(6);
            type = Cob.spaces(3);
            arrival = Cob.spaces(10);
            depart = Cob.spaces(10);
            guests = " ";
            deposit = Cob.spaces(10);
        }

        /** INITIALIZE RI-SHOWN RI-CHECKED RI-ORIGINAL, both groups hidden. */
        void clearShown() {
            gname = "";
            loyalty = "";
            tdesc = "";
            status = "";
            room = 0;
            nights = 0;
            rate = 0;
            disc = 0;
            estimate = 0;
            esttax = 0;
            balance = 0;
            stayShown = false;
            recordShown = false;
            cGuest = 0;
            cType = Cob.spaces(3);
            cArrival = 0;
            cDepart = 0;
            cGuests = 0;
            cDeposit = 0;
            cRate = 0;
            cDisc = 0;
            cEstimate = 0;
            oType = Cob.spaces(3);
            oArrival = 0;
            oDepart = 0;
            oGuests = 0;
            oRate = 0;
            oDisc = 0;
        }
    }

    private Input in;
    /** WS-ERROR-FIELD, with its letters. */
    private char error = ' ';
    /** WS-CURSOR-FIELD: space, G or T. */
    private char cursor = ' ';
    private boolean recheck;

    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rty rty;
    private Rec.Chg chg;

    private int arrivalDate;
    private int arrivalDay;
    private int departDate;
    private int departDay;
    private int nights;
    private int guests;
    private int resNo;
    private int guestNo;
    private long rate;
    private int disc;
    private long deposit;
    private long estimate;
    private long fee;
    private long feeTax;

    Bivo02(Task task) {
        super(task, "BIVO02", "F02", "BI02A");
        busDateParagraph = "SET-BUSINESS-DATE";
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        if (first) {
            startReservation();
            throw endTask();
        }
        in = (Input) ca.input;
        setContext();
        if (ca.state == 'C') {
            switch (task.aid) {
                case "F3":
                    throw toMenu();
                case "F10":
                    confirmUpdate();
                    break;
                case "F12":
                    leaveConfirm();
                    break;
                default:
                    rejectKey();
                    break;
            }
        } else {
            switch (task.aid) {
                case "ENTER":
                    checkEntries();
                    break;
                case "F3":
                    throw toMenu();
                case "F10":
                    receiveScreen();
                    msg("BI019E");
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
        throw endTask();
    }

    private Task.Leave toMenu() {
        ca.state = 'E';
        return returnToMenu();
    }

    private void startReservation() {
        setContext();
        ca.state = 'E';
        ca.action = ' ';
        ca.clearCounters();
        in = new Input();
        if (ca.linkAction == 'N') {
            startFromAvailability();
        } else if (ca.linkAction == 'I') {
            in.action = "I";
            in.lastAction = "I";
            in.resno = Cob.num(ca.resNo, 7);
            in.lastResno = in.resno;
            inquireReservation();
        }
        ca.linkType = "   ";
        ca.linkAction = ' ';
        ca.linkMsgId = "";
        ca.linkArrival = 0;
        ca.linkDeparture = 0;
        ca.linkGuests = 0;
        ca.action = in.action.charAt(0);
        sendErase = true;
        sendScreen();
    }

    private void startFromAvailability() {
        in.action = "N";
        in.lastAction = "N";
        in.type = Cob.pad(ca.linkType, 3);
        in.arrival = ed.dateFromNumber(ca.linkArrival);
        in.depart = ed.dateFromNumber(ca.linkDeparture);
        if (ca.linkGuests > 0) {
            in.guests = Integer.toString(ca.linkGuests);
        }
        msg(ca.linkMsgId);
        cursor = 'G';
    }

    private void goBack() {
        if (ca.returnFunction.equals("F03")) {
            ca.input = null;
            ca.nextMsgId = "";
            throw xctl("BIVO03");
        }
        clearScreen();
    }

    private void clearScreen() {
        in = new Input();
        ca.action = ' ';
        ca.state = 'E';
        ca.clearCounters();
        message = "";
        sendErase = true;
        sendScreen();
    }

    private void leaveConfirm() {
        ca.state = 'E';
        if (ca.action == 'C') {
            cursor = 'T';
        }
        sendErase = false;
        sendScreen();
    }

    private void rejectKey() {
        msg("BI002E");
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        SymMap m = receive(Maps.BI02A);
        in.action = cleanUpper(m.in("ACTION"));
        in.resno = cleanUpper(m.in("RESNO"));
        in.guestno = cleanUpper(m.in("GUESTNO"));
        in.type = cleanUpper(m.in("RTYPE"));
        in.arrival = cleanUpper(m.in("ARRIVAL"));
        in.depart = cleanUpper(m.in("DEPART"));
        in.guests = cleanUpper(m.in("GUESTS"));
        in.deposit = cleanUpper(m.in("DEPOSIT"));
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI02A);
        m.put("HDDATE", dateText);
        m.put("ACTION", in.action);
        m.put("RESNO", in.resno);
        m.put("GUESTNO", in.guestno);
        m.put("RTYPE", in.type);
        m.put("ARRIVAL", in.arrival);
        m.put("DEPART", in.depart);
        m.put("GUESTS", in.guests);
        m.put("DEPOSIT", in.deposit);
        m.put("GNAME", in.gname);
        m.put("LOYALTY", in.loyalty);
        m.put("TDESC", in.tdesc);
        boolean stay = in.stayShown;
        m.put("NIGHTS", stay ? Cob.z9(in.nights, 2) : "");
        m.put("RATE", stay ? Cob.zAmount(in.rate, 5) : "");
        m.put("DISC", stay ? Cob.z9(in.disc, 2) + "%" : "");
        m.put("ESTIMAT", stay ? Cob.zAmount(in.estimate, 6) : "");
        m.put("ESTTAX", stay ? Cob.zAmount(in.esttax, 6) : "");
        boolean rec = in.recordShown;
        m.put("RSTATUS", rec ? in.status : "");
        m.put("ROOM", rec && in.room != 0 ? Cob.num(in.room, 3) : "");
        m.put("BALANCE", rec ? Cob.fixedMinus(in.balance, 6) : "");
        setInputAttributes(m);
        setCursor(m);
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    private void setInputAttributes(SymMap m) {
        boolean closed = ca.state == 'C' || in.mode == 'D';
        for (int i = 0; i < INPUTS.length; i++) {
            boolean open;
            if (closed) {
                open = false;
            } else if (i < 2 || in.mode == ' ') {
                open = true;
            } else {
                open = in.mode == 'C' && !INPUTS[i].equals("GUESTNO") && !INPUTS[i].equals("DEPOSIT");
            }
            m.attr(INPUTS[i], open ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        }
    }

    private void setCursor(SymMap m) {
        int wrong = "ARGTVDNP".indexOf(error);
        if (wrong >= 0) {
            m.attr(INPUTS[wrong], Attr.UNPROT_BRT_FSET).cursor(INPUTS[wrong]);
        } else if (cursor == 'G') {
            m.cursor("GUESTNO");
        } else if (cursor == 'T') {
            m.cursor("RTYPE");
        } else {
            m.cursor("ACTION");
        }
    }

    private void fail(char field, String id, String... values) {
        msg(id, values);
        error = field;
    }

    // Enter

    private void checkEntries() {
        receiveScreen();
        if (in.mode == 'D') {
            clearScreen();
            return;
        }
        if (!in.action.equals(in.lastAction) || !in.resno.equals(in.lastResno)) {
            restartAction();
        }
        in.lastAction = in.action;
        ca.action = in.action.charAt(0);
        switch (ca.action) {
            case 'N':
                validateNew();
                if (error == ' ') {
                    ca.state = 'C';
                    msg("BI207I");
                }
                break;
            case 'C':
                if (in.mode == 'C') {
                    validateChange();
                    if (error == ' ') {
                        ca.state = 'C';
                        msg("BI210I");
                    }
                } else {
                    openChange();
                }
                break;
            case 'X':
                checkCancel();
                break;
            case 'I':
                inquireReservation();
                break;
            default:
                fail('A', "BI201E");
                break;
        }
        in.lastResno = in.resno;
        sendErase = false;
        sendScreen();
    }

    private void restartAction() {
        if (in.mode != ' ') {
            in.clearEntries();
        }
        in.clearShown();
        in.mode = ' ';
        ca.clearCounters();
    }

    private void validateNew() {
        error = ' ';
        in.stayShown = false;
        in.recordShown = false;
        checkGuest();
        if (error == ' ') {
            checkRoomType();
        }
        if (error == ' ') {
            rate = rty.rate;
            checkArrival(true);
        }
        if (error == ' ') {
            checkDeparture();
        }
        if (error == ' ') {
            checkGuests();
        }
        if (error == ' ') {
            checkAvailability(0);
        }
        if (error == ' ') {
            priceStay();
            checkDeposit();
        }
        if (error == ' ') {
            in.cGuest = guestNo;
            in.cType = rty.code;
            in.cDeposit = deposit;
            keepCheckedStay();
            ca.keepCounter(SLOT_GST, "BIGST", in.guestno, gst.count);
            ca.counterUsed = SLOT_GST;
        }
    }

    private void openChange() {
        findReservation();
        if (error == ' ') {
            if (rsv.status == 'B') {
                openStay();
                msg("BI217I");
                cursor = 'T';
            } else {
                refuseNotBooked();
            }
        }
    }

    /** The reservation as read, to compare the changed stay with. */
    private void openStay() {
        in.mode = 'C';
        in.oType = rsv.type;
        in.oArrival = arrivalDate;
        in.oDepart = departDate;
        in.oGuests = rsv.guests;
        in.oRate = rsv.rate;
        in.oDisc = rsv.disc;
    }

    private void validateChange() {
        error = ' ';
        resNo = Integer.parseInt(in.resno);
        in.stayShown = false;
        checkRoomType();
        if (error == ' ') {
            rate = rty.code.equals(in.oType) ? in.oRate : rty.rate;
            disc = in.oDisc;
            checkArrival(false);
            if (error == ' ' && arrivalDate != in.oArrival) {
                checkArrival(true);
            }
        }
        if (error == ' ') {
            checkDeparture();
        }
        if (error == ' ') {
            checkGuests();
        }
        if (error == ' ' && rty.code.equals(in.oType) && arrivalDate == in.oArrival
                && departDate == in.oDepart && guests == in.oGuests) {
            fail('T', "BI218E");
        }
        if (error == ' ') {
            checkAvailability(resNo);
        }
        if (error == ' ') {
            priceStay();
            in.cType = rty.code;
            keepCheckedStay();
        }
    }

    private void checkCancel() {
        findReservation();
        if (error != ' ') {
            return;
        }
        if (rsv.status != 'B') {
            refuseNotBooked();
            return;
        }
        computeCancelFee();
        ca.state = 'C';
        if (fee == 0) {
            msg("BI212I");
        } else {
            msg("BI213W", ed.editAmount(fee));
        }
    }

    private void inquireReservation() {
        findReservation();
        if (error == ' ') {
            msg("BI216I");
        }
    }

    private void refuseNotBooked() {
        fail('R', "BI209E", in.status);
    }

    // Field checks

    private void findReservation() {
        error = ' ';
        switch (parseNumber(in.resno)) {
            case EMPTY:
                fail('R', "BI009E");
                break;
            case BAD:
                fail('R', "BI025E");
                break;
            default:
                resNo = numValue;
                in.resno = Cob.num(resNo, 7);
                ca.resNo = resNo;
                if (readReservation()) {
                    showReservation();
                } else {
                    fail('R', "BI011E");
                }
                break;
        }
    }

    private void checkGuest() {
        in.gname = "";
        in.loyalty = "";
        switch (parseNumber(in.guestno)) {
            case EMPTY:
                fail('G', "BI009E");
                break;
            case BAD:
                fail('G', "BI025E");
                break;
            default:
                guestNo = numValue;
                in.guestno = Cob.num(guestNo, 6);
                gst = store.gst.read(in.guestno);
                if (gst == null) {
                    fail('G', recheck ? "BI010E" : "BI012E");
                } else {
                    showGuest();
                }
                break;
        }
    }

    private void checkRoomType() {
        in.tdesc = "";
        if (Cob.blank(in.type)) {
            fail('T', "BI009E");
            return;
        }
        rty = store.rty.read(in.type);
        if (rty == null) {
            fail('T', recheck ? "BI010E" : "BI013E");
        } else {
            in.tdesc = rty.desc;
        }
    }

    private void checkArrival(boolean checkLead) {
        if (!ed.dateToNumber(in.arrival)) {
            message = ed.msgLine;
            error = 'V';
            return;
        }
        arrivalDate = ed.date;
        arrivalDay = Cob.dayOf(arrivalDate);
        if (checkLead) {
            if (arrivalDay < businessDay) {
                fail('V', "BI020E");
            } else if (arrivalDay - businessDay > MAX_LEAD_DAYS) {
                fail('V', "BI023E");
            }
        }
    }

    private void checkDeparture() {
        if (!ed.dateToNumber(in.depart)) {
            message = ed.msgLine;
            error = 'D';
            return;
        }
        departDate = ed.date;
        departDay = Cob.dayOf(departDate);
        if (departDay <= arrivalDay) {
            fail('D', "BI021E");
        } else if (departDay - arrivalDay > MAX_NIGHTS) {
            fail('D', "BI022E");
        } else {
            nights = departDay - arrivalDay;
        }
    }

    private void checkGuests() {
        char c = in.guests.charAt(0);
        if (c == ' ') {
            fail('N', "BI009E");
        } else if (c < '1' || c > '9') {
            fail('N', "BI024E");
        } else {
            guests = c - '0';
            if (guests > rty.maxocc) {
                fail('N', "BI205E", rty.code, Integer.toString(rty.maxocc));
            }
        }
    }

    private void checkAvailability(int excludeResNo) {
        int capacity = countRoomsInService(rty.code);
        int[] booked = countBookedNights(rty.code, excludeResNo);
        int lowest = capacity;
        for (int n = 0; n < nights; n++) {
            lowest = Math.min(lowest, capacity - booked[n]);
        }
        if (lowest < 1) {
            fail('T', "BI206E");
        }
    }

    private int[] countBookedNights(String type, int excludeResNo) {
        int[] booked = new int[MAX_NIGHTS];
        String from = type + Cob.num(Cob.dateOf(arrivalDay - 13), 8);
        er.paragraph = "COUNT-BOOKED-NIGHTS";
        er.file = "BIRSVP3";
        er.ridfld = from;
        for (Rec.Rsv r : store.rsv.path(Store.P3).tailMap(from, true).values()) {
            if (!r.type.equals(type) || r.arrival >= departDate) {
                break;
            }
            if (r.open() && r.number != excludeResNo) {
                int first = Math.max(Cob.dayOf(r.arrival), arrivalDay);
                int end = Math.min(Cob.dayOf(r.depart), departDay);
                for (int d = first; d < end; d++) {
                    booked[d - arrivalDay]++;
                }
            }
        }
        return booked;
    }

    private void checkDeposit() {
        ed.signAllowed = false;
        ed.checkAmount(in.deposit);
        if (ed.rc == Edit.EMPTY) {
            deposit = 0;
        } else if (ed.ok()) {
            deposit = ed.amount;
        } else {
            message = ed.msgLine;
            error = 'P';
        }
        if (error == ' ' && deposit > estimate) {
            fail('P', "BI215E", ed.editAmount(estimate));
        }
    }

    // Display of the records read

    private void showGuest() {
        in.gname = guestName(gst);
        switch (gst.loyalty) {
            case 'S':
                in.loyalty = "Silver";
                disc = 5;
                break;
            case 'G':
                in.loyalty = "Gold";
                disc = 10;
                break;
            default:
                in.loyalty = "None";
                disc = 0;
                break;
        }
    }

    private void showReservation() {
        guestNo = rsv.guest;
        in.guestno = Cob.num(guestNo, 6);
        showGuest();
        in.type = rsv.type;
        in.tdesc = rty.desc;
        arrivalDate = rsv.arrival;
        in.arrival = ed.dateFromNumber(arrivalDate);
        arrivalDay = Cob.dayOf(arrivalDate);
        departDate = rsv.depart;
        in.depart = ed.dateFromNumber(departDate);
        guests = rsv.guests;
        in.guests = Integer.toString(guests);
        in.deposit = Cob.pad(ed.editAmount(rsv.deposit), 10);
        in.status = statusName(rsv.status);
        in.room = rsv.room;
        rate = rsv.rate;
        disc = rsv.disc;
        priceStay();
        readBalance();
        in.recordShown = true;
        in.mode = 'S';
        ca.keepCounter(SLOT_RSV, "BIRSV", in.resno, rsv.count);
        ca.counterUsed = SLOT_RSV;
    }

    private void keepCheckedStay() {
        in.cArrival = arrivalDate;
        in.cDepart = departDate;
        in.cGuests = guests;
        in.cRate = rate;
        in.cDisc = disc;
        in.cEstimate = estimate;
        ca.keepCounter(SLOT_RTY, "BIRTY", rty.code, rty.count);
        ca.counterUsed = Math.max(ca.counterUsed, SLOT_RTY);
    }

    // Pricing

    private void priceStay() {
        readChargeCode("ROOM");
        Price p = Price.stay(rate, disc, chg.taxrate, arrivalDate, departDate);
        if (!p.ok) {
            er.paragraph = "PRICE-STAY";
            er.command = "CALL BIVR01";
            throw detailFailure("THE PRICING ROUTINE REJECTED A CHECKED STAY");
        }
        estimate = p.total;
        in.estimate = p.total;
        in.esttax = p.tax;
        in.nights = p.nights;
        in.rate = rate;
        in.disc = disc;
        in.stayShown = true;
    }

    private void computeCancelFee() {
        if (arrivalDay - businessDay >= FREE_CANCEL_DAYS) {
            fee = 0;
            feeTax = 0;
            return;
        }
        readChargeCode("CANX");
        Price p = Price.night(rsv.rate, rsv.disc, chg.taxrate, arrivalDate);
        if (!p.ok) {
            er.paragraph = "COMPUTE-CANCEL-FEE";
            er.command = "CALL BIVR01";
            throw detailFailure("THE PRICING ROUTINE REJECTED A FIRST NIGHT");
        }
        fee = p.net;
        feeTax = p.tax;
    }

    // F10

    private void confirmUpdate() {
        recheck = true;
        lockControl("LOCK-CONTROL");
        setBusinessDate();
        ca.auditState = ctl.auditState;
        if (ctl.running()) {
            msg("BI004E");
        } else {
            boolean known = ca.action == 'N' || ca.action == 'C' || ca.action == 'X';
            ca.state = 'E';
            if (ca.action == 'N') {
                confirmNew();
            } else if (ca.action == 'C') {
                confirmChange();
            } else if (known) {
                confirmCancel();
            } else {
                msg("BI019E");
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void confirmNew() {
        int seenGst = ca.counter(SLOT_GST);
        int seenRty = ca.counter(SLOT_RTY);
        validateNew();
        if (error == ' ') {
            if (gst.count != seenGst || rty.count != seenRty) {
                msg("BI005E");
            } else {
                applyNew();
            }
        }
    }

    private void applyNew() {
        resNo = ctl.nextResno;
        ctl.nextResno = (ctl.nextResno + 1) % 10000000;
        ctl.count = Cob.nextCount(ctl.count);
        rewrite(store.ctl, ctl, "APPLY-NEW", "BICTL");
        writeReservation();
        if (in.cDeposit > 0) {
            readChargeCode("DEPO");
            long amount = -in.cDeposit;
            writeFolioLine(1, amount, Cob.roundDiv(amount * chg.taxrate, 10000));
        }
        writeAudit(ca.action, "RSV", Cob.num(resNo, 7));
        commit();
        in.resno = Cob.num(resNo, 7);
        in.lastResno = in.resno;
        ca.resNo = resNo;
        in.status = "Booked";
        in.room = 0;
        readBalance();
        in.recordShown = true;
        in.mode = 'D';
        msg("BI208I", in.resno, ed.editAmount(in.cEstimate));
    }

    private void writeReservation() {
        Rec.Rsv r = new Rec.Rsv();
        r.number = resNo;
        r.guest = in.cGuest;
        r.type = in.cType;
        r.arrival = in.cArrival;
        r.depart = in.cDepart;
        r.guests = in.cGuests;
        r.status = 'B';
        r.rate = in.cRate;
        r.disc = in.cDisc;
        r.deposit = in.cDeposit;
        r.bookedOn = businessDate;
        r.nextSeq = in.cDeposit > 0 ? 2 : 1;
        r.invoiced = 'N';
        write(store.rsv, r, "WRITE-RESERVATION", "BIRSV");
    }

    private void confirmChange() {
        resNo = Integer.parseInt(in.resno);
        if (!readReservation()) {
            showRecordGone();
        } else if (rsv.count != ca.counter(SLOT_RSV)) {
            showChangedReservation();
        } else {
            int seenRty = ca.counter(SLOT_RTY);
            validateChange();
            if (error == ' ') {
                if (rty.count != seenRty) {
                    msg("BI005E");
                } else {
                    applyChange();
                }
            }
        }
    }

    /** The record cannot have changed since confirmChange compared it. */
    private void applyChange() {
        if (!lockReservation()) {
            showRecordGone();
            return;
        }
        rsv.type = in.cType;
        rsv.arrival = in.cArrival;
        rsv.depart = in.cDepart;
        rsv.guests = in.cGuests;
        rsv.rate = in.cRate;
        rsv.count = Cob.nextCount(rsv.count);
        rewrite(store.rsv, rsv, "REWRITE-RESERVATION", "BIRSV");
        writeAudit(ca.action, "RSV", Cob.num(resNo, 7));
        commit();
        rereadReservation();
        msg("BI211I", in.resno);
    }

    private void confirmCancel() {
        if (!lockReservation()) {
            showRecordGone();
        } else if (rsv.count != ca.counter(SLOT_RSV)) {
            showChangedReservation();
        } else if (rsv.status != 'B') {
            rereadReservation();
            refuseNotBooked();
        } else {
            applyCancel();
        }
    }

    private void applyCancel() {
        arrivalDate = rsv.arrival;
        arrivalDay = Cob.dayOf(arrivalDate);
        computeCancelFee();
        int seq = rsv.nextSeq;
        if (fee > 0) {
            rsv.nextSeq = (rsv.nextSeq + 1) % 1000;
        }
        rsv.status = 'C';
        rsv.count = Cob.nextCount(rsv.count);
        rewrite(store.rsv, rsv, "REWRITE-RESERVATION", "BIRSV");
        if (fee > 0) {
            writeFolioLine(seq, fee, feeTax);
        }
        writeAudit(ca.action, "RSV", Cob.num(resNo, 7));
        commit();
        rereadReservation();
        msg("BI214I", in.resno, ed.editAmount(in.balance));
    }

    private void showChangedReservation() {
        rereadReservation();
        if (error == ' ') {
            if (ca.action == 'C' && rsv.status == 'B') {
                openStay();
            }
            msg("BI005E");
        }
    }

    private void showRecordGone() {
        in.clearEntries();
        in.clearShown();
        in.mode = ' ';
        ca.clearCounters();
        msg("BI010E");
    }

    private void rereadReservation() {
        error = ' ';
        resNo = Integer.parseInt(in.resno);
        if (readReservation()) {
            showReservation();
        } else {
            showRecordGone();
            error = 'R';
        }
    }

    // Records

    /** Reads the reservation resNo with its guest and room type; false when it is gone. */
    private boolean readReservation() {
        String key = Cob.num(resNo, 7);
        rsv = store.rsv.read(key);
        if (rsv == null) {
            return false;
        }
        guestNo = rsv.guest;
        gst = store.gst.read(Cob.num(guestNo, 6));
        rty = store.rty.read(rsv.type);
        if (gst == null || rty == null) {
            mark("READ-RESERVATION", "READ BIGST OR BIRTY", "BIRSV", key);
            throw detailFailure("GUEST OR ROOM TYPE OF RESERVATION IS MISSING");
        }
        return true;
    }

    private boolean lockReservation() {
        resNo = Integer.parseInt(in.resno);
        String key = Cob.num(resNo, 7);
        rsv = store.rsv.read(key);
        if (rsv == null) {
            return false;
        }
        mark("LOCK-RESERVATION", "READ BIRSV UPDATE", "BIRSV", key);
        return true;
    }

    private void readChargeCode(String code) {
        chg = store.chg.read(code);
        if (chg == null) {
            throw fileFailure("READ-CHARGE-CODE", "READ BICHG", "BICHG", code, NOTFND);
        }
    }

    private void readBalance() {
        er.paragraph = "READ-BALANCE";
        er.file = "BIFOL";
        er.ridfld = Cob.num(resNo, 7) + "000";
        long sum = 0;
        for (Rec.Fol f : folio(resNo)) {
            sum += f.amount + f.tax;
        }
        in.balance = Cob.cut(sum, 7);
    }

    private void writeFolioLine(int seq, long amount, long tax) {
        Rec.Fol f = new Rec.Fol();
        f.resno = resNo;
        f.seq = seq;
        f.date = businessDate;
        f.code = chg.code;
        f.desc = chg.desc;
        f.amount = amount;
        f.tax = tax;
        write(store.fol, f, "WRITE-FOLIO-LINE", "BIFOL");
    }
}
