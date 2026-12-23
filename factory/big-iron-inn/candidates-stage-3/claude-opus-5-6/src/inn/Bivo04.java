package inn;

/** BIVO04, check-in F04. */
final class Bivo04 extends Prog {
    private static final int FREE_LIMIT = 19;
    private static final int SLOT_RSV = 1;
    private static final int SLOT_ROM = 2;

    /** WS-CHECKIN-INPUT. */
    private static final class Input {
        String resno = Cob.spaces(7);
        String room = Cob.spaces(3);
        // CK-SHOWN
        String gname;
        String type;
        String tdesc;
        String arrival;
        String depart;
        String guests;
        String nights;
        String status;
        String free;
        /** Space empty, R refused, S ready, D done. */
        char mode = ' ';
        int shownResno;

        Input() {
            clearShown();
        }

        void clearShown() {
            gname = "";
            type = "";
            tdesc = "";
            arrival = "";
            depart = "";
            guests = "";
            nights = "";
            status = "";
            free = "";
        }
    }

    private Input in;
    /** WS-ERROR-FIELD: space, R or M. */
    private char error = ' ';

    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rty rty;
    private Rec.Rom rom;

    private int resNo;
    private int roomNo;
    private int freeCount;
    private int freeFirst;

    Bivo04(Task task) {
        super(task, "BIVO04", "F04", "BI04A");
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
        boolean confirm = ca.state == 'C';
        switch (task.aid) {
            case "ENTER":
                if (confirm) {
                    checkTypedRoom();
                } else {
                    checkEntries();
                }
                break;
            case "F3":
                ca.state = 'E';
                throw returnToMenu();
            case "F10":
                if (confirm) {
                    confirmCheckIn();
                } else {
                    receiveScreen();
                    msg("BI019E");
                }
                sendErase = false;
                sendScreen();
                break;
            case "F12":
                if (confirm) {
                    ca.state = 'E';
                    sendErase = false;
                    sendScreen();
                } else {
                    clearScreen();
                }
                break;
            default:
                msg("BI002E");
                sendErase = true;
                sendScreen();
                break;
        }
        throw endTask();
    }

    private void clearScreen() {
        in = new Input();
        ca.state = 'E';
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.roomType = "   ";
        ca.clearCounters();
        sendErase = true;
        sendScreen();
    }

    /** The letters are not folded here. */
    private void receiveScreen() {
        SymMap m = receive(Maps.BI04A);
        in.resno = clean(m.in("RESNO"));
        in.room = clean(m.in("ROOM"));
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI04A);
        m.put("HDDATE", dateText);
        m.put("RESNO", in.resno);
        m.put("ROOM", in.room);
        m.put("GNAME", in.gname);
        m.put("RTYPE", in.type);
        m.put("TDESC", in.tdesc);
        m.put("ARRIVAL", in.arrival);
        m.put("DEPART", in.depart);
        m.put("GUESTS", in.guests);
        m.put("NIGHTS", in.nights);
        m.put("RSTATUS", in.status);
        m.put("FREE", in.free);
        boolean confirm = ca.state == 'C';
        boolean roomOpen = confirm || in.mode == 'S';
        m.attr("RESNO", confirm ? Attr.ASKIP_FSET : Attr.UNPROT_FSET);
        m.attr("ROOM", roomOpen ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        if (error == 'R') {
            m.attr("RESNO", Attr.UNPROT_BRT_FSET).cursor("RESNO");
        } else if (error == 'M') {
            m.attr("ROOM", Attr.UNPROT_BRT_FSET).cursor("ROOM");
        } else {
            m.cursor(roomOpen ? "ROOM" : "RESNO");
        }
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    private void fail(char field, String id, String... values) {
        msg(id, values);
        error = field;
    }

    // Enter

    private void checkEntries() {
        receiveScreen();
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
                if (resNo != in.shownResno || in.mode != 'S' || Cob.blank(in.room)) {
                    showAndPropose();
                } else {
                    recheckAndCheckRoom();
                }
                break;
        }
        sendErase = false;
        sendScreen();
    }

    private void checkTypedRoom() {
        receiveScreen();
        recheckShown();
        sendErase = false;
        sendScreen();
    }

    /** The reservation shown again, with the room as typed. */
    private void recheckShown() {
        resNo = in.shownResno;
        in.resno = Cob.num(resNo, 7);
        recheckAndCheckRoom();
    }

    private void showAndPropose() {
        ca.state = 'E';
        in.room = Cob.spaces(3);
        showReservation();
        if (error == ' ') {
            listFreeRooms();
            if (freeCount == 0) {
                in.mode = 'R';
                msg("BI408W");
            } else {
                in.room = Cob.num(freeFirst, 3);
                checkRoom();
            }
        }
    }

    private void recheckAndCheckRoom() {
        ca.state = 'E';
        showReservation();
        if (error == ' ') {
            listFreeRooms();
            checkRoom();
        }
    }

    private void showReservation() {
        rsv = store.rsv.read(Cob.num(resNo, 7));
        if (rsv == null) {
            clearReservation();
            fail('R', "BI011E");
        } else {
            readGuestAndType();
            moveReservation();
            checkCanCheckIn();
        }
    }

    private void checkCanCheckIn() {
        if (rsv.status != 'B') {
            in.mode = 'R';
            in.room = Cob.spaces(3);
            in.free = "";
            fail('R', "BI401E", in.status);
        } else if (rsv.arrival != businessDate) {
            in.mode = 'R';
            in.room = Cob.spaces(3);
            in.free = "";
            fail('R', "BI402E", in.arrival);
        } else {
            in.mode = 'S';
        }
    }

    private void moveReservation() {
        in.shownResno = resNo;
        ca.resNo = resNo;
        ca.keepCounter(SLOT_RSV, "BIRSV", in.resno, rsv.count);
        in.gname = guestName(gst);
        in.type = rsv.type;
        ca.roomType = rsv.type;
        in.tdesc = rty.desc;
        in.arrival = showDate(rsv.arrival);
        in.depart = showDate(rsv.depart);
        in.guests = Cob.num(rsv.guests, 1);
        in.nights = Cob.z9(Cob.dayOf(rsv.depart) - Cob.dayOf(rsv.arrival), 2);
        in.status = listedStatus(rsv.status);
    }

    private void clearReservation() {
        in.room = Cob.spaces(3);
        in.clearShown();
        in.shownResno = 0;
        ca.resNo = 0;
        ca.roomNo = 0;
        in.mode = ' ';
        ca.clearCounters();
    }

    private void checkRoom() {
        switch (parseNumber(in.room)) {
            case EMPTY:
                fail('M', "BI009E");
                break;
            case BAD:
                fail('M', "BI025E");
                break;
            default:
                roomNo = numValue;
                in.room = Cob.num(roomNo, 3);
                rom = store.rom.read(in.room);
                if (testRoomRules()) {
                    ca.roomNo = roomNo;
                    ca.keepCounter(SLOT_ROM, "BIROM", in.room, rom.count);
                    ca.counterUsed = 2;
                    ca.state = 'C';
                    msg("BI409I");
                }
                break;
        }
    }

    /** The room just read, null when it is gone, against BR-18. */
    private boolean testRoomRules() {
        if (rom == null) {
            fail('M', "BI403E", in.room);
        } else if (!rom.type.equals(ca.roomType)) {
            fail('M', "BI404E", in.room, ca.roomType);
        } else if (!rom.inService()) {
            fail('M', "BI405E", in.room);
        } else if (rom.occupiedBy != 0) {
            fail('M', "BI406E", in.room);
        } else if (rom.hkeep != 'C') {
            fail('M', "BI407E", in.room);
        } else {
            return true;
        }
        return false;
    }

    private void listFreeRooms() {
        StringBuilder list = new StringBuilder();
        freeCount = 0;
        freeFirst = 0;
        for (Rec.Rom r : store.rom.path(0).tailMap(ca.roomType, true).values()) {
            if (!r.type.equals(ca.roomType)) {
                break;
            }
            if (r.inService() && r.occupiedBy == 0 && r.hkeep == 'C') {
                freeCount++;
                if (freeCount == 1) {
                    freeFirst = r.number;
                }
                if (freeCount > FREE_LIMIT) {
                    list.append('+');
                    break;
                }
                list.append(Cob.num(r.number, 3)).append(' ');
            }
        }
        in.free = list.toString();
    }

    // F10

    private void confirmCheckIn() {
        receiveScreen();
        if (parseNumber(in.room) != Num.GOOD || numValue != ca.roomNo) {
            recheckShown();
        } else if (ctl.running()) {
            msg("BI004E");
        } else {
            applyCheckIn();
        }
    }

    private void applyCheckIn() {
        ca.state = 'E';
        resNo = in.shownResno;
        int seenRsv = ca.counter(SLOT_RSV);
        int seenRom = ca.counter(SLOT_ROM);
        roomNo = ca.roomNo;
        String key = Cob.num(resNo, 7);
        rsv = store.rsv.read(key);
        if (rsv == null) {
            store.rollback();
            clearReservation();
            fail('R', "BI010E");
            return;
        }
        mark("LOCK-RESERVATION", "READ BIRSV UPDATE", "BIRSV", key);
        readGuestAndType();
        moveReservation();
        checkCanCheckIn();
        if (error == ' ') {
            in.room = Cob.num(roomNo, 3);
            rom = store.rom.read(in.room);
            if (rom != null) {
                mark("LOCK-ROOM", "READ BIROM UPDATE", "BIROM", in.room);
            }
            testRoomRules();
        }
        if (error != ' ') {
            store.rollback();
            proposeAgain();
        } else if (rsv.count != seenRsv || rom.count != seenRom) {
            store.rollback();
            proposeAgain();
            msg("BI005E");
        } else {
            rewriteRecords();
        }
    }

    private void proposeAgain() {
        if (in.mode == 'S') {
            listFreeRooms();
            in.room = freeCount == 0 ? Cob.spaces(3) : Cob.num(freeFirst, 3);
        }
    }

    private void rewriteRecords() {
        rsv.status = 'I';
        rsv.room = roomNo;
        rsv.count = Cob.nextCount(rsv.count);
        rewrite(store.rsv, rsv, "REWRITE-RECORDS", "BIRSV");
        rom.occupiedBy = resNo;
        rom.count = Cob.nextCount(rom.count);
        rewrite(store.rom, rom, "REWRITE-RECORDS", "BIROM");
        writeAudit('K', "RSV", Cob.num(resNo, 7));
        commit();
        in.mode = 'D';
        in.status = "Checked in";
        listFreeRooms();
        ca.clearCounters();
        msg("BI410I", in.room);
    }

    private void readGuestAndType() {
        String key = Cob.num(rsv.guest, 6);
        gst = store.gst.read(key);
        if (gst == null) {
            throw fileFailure("READ-GUEST-AND-TYPE", "READ BIGST", "BIGST", key, NOTFND);
        }
        rty = store.rty.read(rsv.type);
        if (rty == null) {
            throw fileFailure("READ-GUEST-AND-TYPE", "READ BIRTY", "BIRTY", rsv.type, NOTFND);
        }
    }
}
