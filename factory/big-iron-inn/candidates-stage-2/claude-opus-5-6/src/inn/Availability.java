package inn;

/** Program BIVO01: room availability F01, screen BI01A. */
final class Availability extends Program {
    private static final int MAX_LINES = 10;
    private static final int MAX_NIGHTS = 14;
    private static final int MAX_LEAD_DAYS = 365;

    /** WS-AVAIL-INPUT, kept in CA-INPUT: the input fields and the list on the screen. */
    private static final class Input {
        String arrival = Cobol.spaces(10);
        String depart = Cobol.spaces(10);
        String guests = " ";
        int listArrival;
        int listDepart;
        int listGuests;
        int nights;
        int lineCount;
        /** Lines 1 to 10. */
        final Line[] lines = new Line[MAX_LINES + 1];
    }

    private static final class Line {
        String sel = " ";
        String type = "";
        String desc = "";
        int beds;
        int maxOcc;
        long rate;
        int free;
        long total;
    }

    private enum Bad {
        NONE, ARRIVAL, DEPART, GUESTS, SELECTION
    }

    private Input in = new Input();
    private Bad error = Bad.NONE;
    private int errorLine;

    private int arrivalDate;
    private int arrivalDay;
    private int departDate;
    private int departDay;
    private int guests;

    Availability(Task task, CommArea commArea) {
        super(task, commArea, "01");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            context();
            ca.initCounters();
            clearScreen();
        } else {
            if (ca.input instanceof Input kept) {
                in = kept;
            }
            context();
            switch (aid) {
                case "ENTER":
                    search();
                    break;
                case "F3":
                    ca.input = null;
                    ca.nextMsgId = "";
                    xctl("BIVO00");
                    break;
                case "F6":
                    bookSelectedType();
                    break;
                case "F12":
                    clearScreen();
                    break;
                default:
                    show("BI002E");
                    sendErase = true;
                    sendScreen();
                    break;
            }
        }
        endTask();
    }

    private void context() {
        setContext("BI01A");
        ca.state = CommArea.ENTRY;
    }

    private void clearScreen() {
        in = new Input();
        message = "";
        error = Bad.NONE;
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI01A);
        if (map == null) {
            map = new MapData(ScreenMap.BI01A);
        }
        in.arrival = Cobol.upper(map.clean("ARRIVAL"));
        in.depart = Cobol.upper(map.clean("DEPART"));
        in.guests = Cobol.upper(map.clean("GUESTS"));
        for (int i = 1; i <= in.lineCount; i++) {
            in.lines[i].sel = Cobol.upper(map.clean("SEL" + i));
        }
    }

    /** Enter: check the stay, then list the room types. An error drops the list. */
    private void search() {
        receiveScreen();
        checkArrival();
        if (error == Bad.NONE) {
            checkDeparture();
        }
        if (error == Bad.NONE) {
            checkGuests();
        }
        if (error == Bad.NONE) {
            listRoomTypes();
        } else {
            in.lineCount = 0;
            in.nights = 0;
        }
        sendErase = false;
        sendScreen();
    }

    private void refuse(Bad field, String id) {
        show(id);
        error = field;
    }

    private void checkArrival() {
        edit.dateToNumber(in.arrival);
        if (!edit.ok()) {
            message = edit.line;
            error = Bad.ARRIVAL;
            return;
        }
        arrivalDate = edit.date;
        arrivalDay = Cobol.integerOfDate(arrivalDate);
        if (arrivalDay < businessDay) {
            refuse(Bad.ARRIVAL, "BI020E");
        } else if (arrivalDay - businessDay > MAX_LEAD_DAYS) {
            refuse(Bad.ARRIVAL, "BI023E");
        }
    }

    private void checkDeparture() {
        edit.dateToNumber(in.depart);
        if (!edit.ok()) {
            message = edit.line;
            error = Bad.DEPART;
            return;
        }
        departDate = edit.date;
        departDay = Cobol.integerOfDate(departDate);
        if (departDay <= arrivalDay) {
            refuse(Bad.DEPART, "BI021E");
        } else if (departDay - arrivalDay > MAX_NIGHTS) {
            refuse(Bad.DEPART, "BI022E");
        }
    }

    private void checkGuests() {
        char c = in.guests.charAt(0);
        if (c == ' ') {
            guests = 0;
        } else if (c >= '1' && c <= '9') {
            guests = c - '0';
        } else {
            refuse(Bad.GUESTS, "BI024E");
        }
    }

    /** Up to ten room types in code order that take the guests. */
    private void listRoomTypes() {
        in.lineCount = 0;
        in.listArrival = arrivalDate;
        in.listDepart = departDate;
        in.listGuests = guests;
        in.nights = departDay - arrivalDay;
        Rec.Chg room = region.chg.read("ROOM");
        if (room == null) {
            fileFailure("READ-ROOM-TAX-RATE", "READ BICHG", "BICHG", "ROOM", RESP_NOTFND, 80);
        }
        int freeTypes = 0;
        Ksds.Browse<Rec.Rty> browse = region.rty.startBrowse("");
        Rec.Rty type = browse == null ? null : browse.next();
        while (type != null && in.lineCount < MAX_LINES) {
            if (type.maxOcc >= guests) {
                in.lineCount++;
                Line line = fillLine(type, room.taxRate);
                in.lines[in.lineCount] = line;
                if (line.free > 0) {
                    freeTypes++;
                }
            }
            type = browse.next();
        }
        if (freeTypes > 0) {
            show("BI101I", Cobol.trim(Cobol.edit("Z9", in.nights)));
        } else {
            show("BI102W");
        }
    }

    /** The lowest number of free rooms over the nights of the stay, and its price. */
    private Line fillLine(Rec.Rty type, int taxRate) {
        Line line = new Line();
        line.type = type.code;
        line.desc = type.desc;
        line.beds = type.beds;
        line.maxOcc = type.maxOcc;
        line.rate = type.rate;
        int capacity = Rooms.count(region, type.code)[1];
        int lowest = capacity;
        if (capacity > 0) {
            int[] booked = Rooms.bookedNights(region, type.code, arrivalDay, departDay, 14, -1);
            for (int count : booked) {
                lowest = Math.min(lowest, capacity - count);
            }
        }
        if (lowest > 0) {
            line.free = lowest;
            Pricing price = Pricing.stay(type.rate, 0, taxRate, arrivalDate, departDate);
            if (!price.ok) {
                leave("PRICE-STAY", "CALL BIVR01", "THE PRICING ROUTINE REJECTED A CHECKED STAY");
            }
            line.total = price.total;
        }
        return line;
    }

    /** F6: exactly one line marked S, with a free room, opens F02. */
    private void bookSelectedType() {
        receiveScreen();
        int marked = 0;
        int markedLine = 0;
        errorLine = 0;
        for (int i = 1; i <= in.lineCount && error == Bad.NONE; i++) {
            char c = in.lines[i].sel.charAt(0);
            if (c == 'S') {
                marked++;
                if (markedLine == 0) {
                    markedLine = i;
                }
            } else if (c != ' ') {
                refuse(Bad.SELECTION, "BI104E");
                errorLine = i;
            }
        }
        if (error == Bad.NONE && marked != 1) {
            refuse(Bad.SELECTION, "BI103E");
            errorLine = markedLine;
            if (errorLine == 0 && in.lineCount > 0) {
                errorLine = 1;
            }
        }
        if (error == Bad.NONE && in.lines[markedLine].free == 0) {
            refuse(Bad.SELECTION, "BI105E");
            errorLine = markedLine;
        }
        if (error == Bad.NONE) {
            ca.linkType = in.lines[markedLine].type;
            ca.linkArrival = in.listArrival;
            ca.linkDeparture = in.listDepart;
            ca.linkGuests = in.listGuests;
            ca.linkAction = 'N';
            ca.linkMsgId = "BI106I";
            ca.returnFunction = "";
            ca.input = null;
            ca.nextMsgId = "";
            xctl("BIVO02");
        }
        sendErase = false;
        sendScreen();
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI01A);
        out.set("HDDATE", headerDate);
        out.set("ARRIVAL", in.arrival);
        out.set("DEPART", in.depart);
        out.set("GUESTS", in.guests);
        out.set("NIGHTS", in.lineCount == 0 ? "" : Cobol.edit("Z9", in.nights));
        out.attribute(Attr.ASKIP, "NIGHTS");
        for (int i = 1; i <= MAX_LINES; i++) {
            String[] names = {"SEL" + i, "TYP" + i, "DSC" + i, "BED" + i, "MAX" + i, "RAT" + i,
                "FRE" + i, "TOT" + i};
            if (i > in.lineCount) {
                for (String name : names) {
                    out.set(name, "");
                }
                out.attribute(Attr.ASKIP_DRK, names);
            } else {
                Line line = in.lines[i];
                out.set(names[0], line.sel);
                out.set(names[1], line.type);
                out.set(names[2], line.desc);
                out.set(names[3], Cobol.digits(line.beds, 1));
                out.set(names[4], Cobol.digits(line.maxOcc, 1));
                out.set(names[5], Cobol.edit("ZZ,ZZ9.99", line.rate));
                out.set(names[6], Cobol.edit("ZZ9", line.free));
                out.set(names[7], line.free > 0 ? Cobol.edit("ZZZ,ZZ9.99", line.total) : "");
                out.attribute(Attr.ASKIP, names);
                out.attribute(Attr.UNPROT_FSET, names[0]);
            }
        }
        out.attribute(Attr.UNPROT_FSET, "ARRIVAL", "DEPART", "GUESTS");
        if (error == Bad.ARRIVAL) {
            out.error("ARRIVAL");
        } else if (error == Bad.DEPART) {
            out.error("DEPART");
        } else if (error == Bad.GUESTS) {
            out.error("GUESTS");
        } else if (error == Bad.SELECTION && errorLine > 0) {
            out.error("SEL" + errorLine);
        } else {
            out.cursor("ARRIVAL");
        }
        out.set("MSGLINE", message);
        ca.input = in;
        send(out);
    }
}
