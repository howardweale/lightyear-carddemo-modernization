package inn;

/** BIVO01, room availability F01. */
final class Bivo01 extends Prog {
    private static final int MAX_LINES = 10;
    private static final int MAX_NIGHTS = 14;
    private static final int MAX_LEAD_DAYS = 365;

    /** AI-LINE. */
    private static final class Line {
        String sel = " ";
        String type;
        String desc;
        int beds;
        int maxocc;
        long rate;
        int free;
        long total;
    }

    /** WS-AVAIL-INPUT. */
    private static final class Input {
        String arrival = Cob.spaces(10);
        String depart = Cob.spaces(10);
        String guests = " ";
        int listArrival;
        int listDepart;
        int listGuests;
        int nights;
        int lineCount;
        final Line[] line = new Line[MAX_LINES + 1];
    }

    private Input in;
    private int arrivalDate;
    private int arrivalDay;
    private int departDate;
    private int departDay;
    private int nights;
    private int guests;
    private int roomTaxrate;
    private int freeTypes;
    /** WS-ERROR-FIELD: space, A, D, G or S. */
    private char error = ' ';
    private int errorLine;

    Bivo01(Task task) {
        super(task, "BIVO01", "F01", "BI01A");
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        setContext();
        ca.state = 'E';
        if (first) {
            ca.clearCounters();
            clearScreen();
        } else {
            in = (Input) ca.input;
            switch (task.aid) {
                case "ENTER":
                    searchAvailability();
                    break;
                case "F3":
                    throw returnToMenu();
                case "F6":
                    bookSelectedType();
                    break;
                case "F12":
                    clearScreen();
                    break;
                default:
                    msg("BI002E");
                    sendErase = true;
                    sendScreen();
                    break;
            }
        }
        throw endTask();
    }

    private void clearScreen() {
        in = new Input();
        message = "";
        error = ' ';
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        SymMap m = receive(Maps.BI01A);
        in.arrival = cleanUpper(m.in("ARRIVAL"));
        in.depart = cleanUpper(m.in("DEPART"));
        in.guests = cleanUpper(m.in("GUESTS"));
        for (int i = 1; i <= in.lineCount; i++) {
            in.line[i].sel = cleanUpper(m.in("SEL" + Cob.num(i, 2)));
        }
    }

    private void searchAvailability() {
        receiveScreen();
        checkArrival();
        if (error == ' ') {
            checkDeparture();
        }
        if (error == ' ') {
            checkGuests();
        }
        if (error == ' ') {
            listRoomTypes();
        } else {
            in.lineCount = 0;
            in.nights = 0;
        }
        sendErase = false;
        sendScreen();
    }

    private void checkArrival() {
        if (!ed.dateToNumber(in.arrival)) {
            message = ed.msgLine;
            error = 'A';
            return;
        }
        arrivalDate = ed.date;
        arrivalDay = Cob.dayOf(arrivalDate);
        if (arrivalDay < businessDay) {
            msg("BI020E");
            error = 'A';
        } else if (arrivalDay - businessDay > MAX_LEAD_DAYS) {
            msg("BI023E");
            error = 'A';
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
            msg("BI021E");
            error = 'D';
        } else if (departDay - arrivalDay > MAX_NIGHTS) {
            msg("BI022E");
            error = 'D';
        } else {
            nights = departDay - arrivalDay;
        }
    }

    private void checkGuests() {
        char c = in.guests.charAt(0);
        if (c == ' ') {
            guests = 0;
        } else if (c >= '1' && c <= '9') {
            guests = c - '0';
        } else {
            msg("BI024E");
            error = 'G';
        }
    }

    private void listRoomTypes() {
        in.lineCount = 0;
        freeTypes = 0;
        in.listArrival = arrivalDate;
        in.listDepart = departDate;
        in.listGuests = guests;
        in.nights = nights;
        readRoomTaxRate();
        for (Rec.Rty t : store.rty.all()) {
            if (in.lineCount == MAX_LINES) {
                break;
            }
            if (t.maxocc >= guests) {
                in.lineCount++;
                in.line[in.lineCount] = fillLine(t);
            }
        }
        if (freeTypes > 0) {
            msg("BI101I", Integer.toString(in.nights));
        } else {
            msg("BI102W");
        }
    }

    private Line fillLine(Rec.Rty t) {
        Line l = new Line();
        l.type = t.code;
        l.desc = t.desc;
        l.beds = t.beds;
        l.maxocc = t.maxocc;
        l.rate = t.rate;
        int capacity = countRoomsInService(t.code);
        int lowest = capacity;
        if (capacity > 0) {
            int[] booked = countBookedNights(t.code);
            for (int n = 0; n < nights; n++) {
                lowest = Math.min(lowest, capacity - booked[n]);
            }
        }
        if (lowest > 0) {
            l.free = lowest;
            Price p = Price.stay(t.rate, 0, roomTaxrate, arrivalDate, departDate);
            if (!p.ok) {
                er.paragraph = "PRICE-STAY";
                er.command = "CALL BIVR01";
                throw detailFailure("THE PRICING ROUTINE REJECTED A CHECKED STAY");
            }
            l.total = p.total;
            freeTypes++;
        }
        return l;
    }

    /** The open stays of the type on each night of the checked stay. */
    private int[] countBookedNights(String type) {
        int[] booked = new int[MAX_NIGHTS];
        String from = type + Cob.num(Cob.dateOf(arrivalDay - 14), 8);
        for (Rec.Rsv r : store.rsv.path(Store.P3).tailMap(from, true).values()) {
            if (!r.type.equals(type) || r.arrival >= departDate) {
                break;
            }
            if (r.open()) {
                int first = Math.max(Cob.dayOf(r.arrival), arrivalDay);
                int end = Math.min(Cob.dayOf(r.depart), departDay);
                for (int d = first; d < end; d++) {
                    booked[d - arrivalDay]++;
                }
            }
        }
        return booked;
    }

    private void readRoomTaxRate() {
        Rec.Chg c = store.chg.read("ROOM");
        if (c == null) {
            throw fileFailure("READ-ROOM-TAX-RATE", "READ BICHG", "BICHG", "ROOM", NOTFND);
        }
        roomTaxrate = c.taxrate;
    }

    private void bookSelectedType() {
        receiveScreen();
        int marked = 0;
        int markedLine = 0;
        for (int i = 1; i <= in.lineCount && error == ' '; i++) {
            char c = in.line[i].sel.charAt(0);
            if (c == 'S') {
                marked++;
                if (markedLine == 0) {
                    markedLine = i;
                }
            } else if (c != ' ') {
                msg("BI104E");
                error = 'S';
                errorLine = i;
            }
        }
        if (error == ' ' && marked != 1) {
            msg("BI103E");
            error = 'S';
            errorLine = markedLine;
            if (errorLine == 0 && in.lineCount > 0) {
                errorLine = 1;
            }
        }
        if (error == ' ' && in.line[markedLine].free == 0) {
            msg("BI105E");
            error = 'S';
            errorLine = markedLine;
        }
        if (error == ' ') {
            ca.linkType = in.line[markedLine].type;
            ca.linkArrival = in.listArrival;
            ca.linkDeparture = in.listDepart;
            ca.linkGuests = in.listGuests;
            ca.linkAction = 'N';
            ca.linkMsgId = "BI106I";
            ca.returnFunction = "";
            ca.input = null;
            ca.nextMsgId = "";
            throw xctl("BIVO02");
        }
        sendErase = false;
        sendScreen();
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI01A);
        m.put("HDDATE", dateText);
        m.put("ARRIVAL", in.arrival).attr("ARRIVAL", Attr.UNPROT_FSET);
        m.put("DEPART", in.depart).attr("DEPART", Attr.UNPROT_FSET);
        m.put("GUESTS", in.guests).attr("GUESTS", Attr.UNPROT_FSET);
        m.put("NIGHTS", in.lineCount == 0 ? "" : Cob.z9(in.nights, 2)).attr("NIGHTS", Attr.ASKIP);
        for (int i = 1; i <= MAX_LINES; i++) {
            showLine(m, Cob.num(i, 2), i > in.lineCount ? null : in.line[i]);
        }
        switch (error) {
            case 'A':
                m.attr("ARRIVAL", Attr.UNPROT_BRT_FSET).cursor("ARRIVAL");
                break;
            case 'D':
                m.attr("DEPART", Attr.UNPROT_BRT_FSET).cursor("DEPART");
                break;
            case 'G':
                m.attr("GUESTS", Attr.UNPROT_BRT_FSET).cursor("GUESTS");
                break;
            default:
                if (error == 'S' && errorLine > 0) {
                    String sel = "SEL" + Cob.num(errorLine, 2);
                    m.attr(sel, Attr.UNPROT_BRT_FSET).cursor(sel);
                } else {
                    m.cursor("ARRIVAL");
                }
                break;
        }
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    /** SHOW-LINE, or SHOW-UNUSED-LINE for null. */
    private static void showLine(SymMap m, String n, Line l) {
        String[] names = {"TYP", "DSC", "BED", "MAX", "RAT", "FRE", "TOT"};
        if (l == null) {
            m.put("SEL" + n, "").attr("SEL" + n, Attr.ASKIP_DRK);
            for (String f : names) {
                m.put(f + n, "").attr(f + n, Attr.ASKIP_DRK);
            }
            return;
        }
        m.put("SEL" + n, l.sel).attr("SEL" + n, Attr.UNPROT_FSET);
        m.put("TYP" + n, l.type);
        m.put("DSC" + n, l.desc);
        m.put("BED" + n, Cob.num(l.beds, 1));
        m.put("MAX" + n, Cob.num(l.maxocc, 1));
        m.put("RAT" + n, Cob.zAmount(l.rate, 5));
        m.put("FRE" + n, Cob.z9(l.free, 3));
        m.put("TOT" + n, l.free > 0 ? Cob.zAmount(l.total, 6) : "");
        for (String f : names) {
            m.attr(f + n, Attr.ASKIP);
        }
    }
}
