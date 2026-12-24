package inn;

/** Program BIVO04: check-in F04, screen BI04A. */
final class CheckIn extends Program {
    /** BI04A lists at most this many rooms, then a plus sign. */
    private static final int FREE_LIMIT = 19;

    private static final int SLOT_RSV = 1;
    private static final int SLOT_ROM = 2;

    /** CK-MODE: what the screen shows and which inputs it opens. */
    private enum Mode {
        EMPTY, REFUSED, READY, DONE
    }

    /** WS-CHECKIN-INPUT, kept in CA-INPUT. */
    private static final class Input {
        String resNo = Cobol.spaces(7);
        String room = Cobol.spaces(3);

        // CK-SHOWN
        String guestName = "";
        String type = "";
        String typeDesc = "";
        String arrival = "";
        String depart = "";
        String guests = "";
        String nights = "";
        String status = "";
        String free = "";

        Mode mode = Mode.EMPTY;
        int shownResNo;

        void initShown() {
            guestName = "";
            type = "";
            typeDesc = "";
            arrival = "";
            depart = "";
            guests = "";
            nights = "";
            status = "";
            free = "";
        }
    }

    private Input ck = new Input();
    /** The map field in error, or null. */
    private String error;

    private int resNo;
    private int freeCount;
    private int freeFirst;

    // Records as last read
    private Rec.Rsv rsv;
    private Rec.Gst gst;
    private Rec.Rty rty;
    private Rec.Rom rom;

    CheckIn(Task task, CommArea commArea) {
        super(task, commArea, "04");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            setContext("BI04A");
            clearScreen();
        } else {
            if (ca.input instanceof Input kept) {
                ck = kept;
            }
            setContext("BI04A");
            boolean confirming = ca.state == CommArea.CONFIRM;
            switch (aid) {
                case "ENTER":
                    if (confirming) {
                        checkTypedRoom();
                    } else {
                        checkEntries();
                    }
                    break;
                case "F3":
                    ca.input = null;
                    ca.nextMsgId = "";
                    ca.state = CommArea.ENTRY;
                    xctl("BIVO00");
                    break;
                case "F10":
                    if (confirming) {
                        confirmCheckIn();
                    } else {
                        receiveScreen();
                        show("BI019E");
                        sendErase = false;
                        sendScreen();
                    }
                    break;
                case "F12":
                    if (confirming) {
                        ca.state = CommArea.ENTRY;
                        sendErase = false;
                        sendScreen();
                    } else {
                        clearScreen();
                    }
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

    private void clearScreen() {
        ck = new Input();
        ca.state = CommArea.ENTRY;
        ca.resNo = 0;
        ca.roomNo = 0;
        ca.roomType = "";
        ca.initCounters();
        sendErase = true;
        sendScreen();
    }

    // Screen --------------------------------------------------------------------------------

    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI04A);
        if (map == null) {
            map = new MapData(ScreenMap.BI04A);
        }
        ck.resNo = map.clean("RESNO");
        ck.room = map.clean("ROOM");
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI04A);
        out.set("HDDATE", headerDate);
        out.set("RESNO", ck.resNo);
        out.set("ROOM", ck.room);
        out.set("GNAME", ck.guestName);
        out.set("RTYPE", ck.type);
        out.set("TDESC", ck.typeDesc);
        out.set("ARRIVAL", ck.arrival);
        out.set("DEPART", ck.depart);
        out.set("GUESTS", ck.guests);
        out.set("NIGHTS", ck.nights);
        out.set("RSTATUS", ck.status);
        out.set("FREE", ck.free);
        boolean confirming = ca.state == CommArea.CONFIRM;
        boolean roomOpen = confirming || ck.mode == Mode.READY;
        out.attribute(confirming ? Attr.ASKIP_FSET : Attr.UNPROT_FSET, "RESNO");
        out.attribute(roomOpen ? Attr.UNPROT_FSET : Attr.ASKIP_FSET, "ROOM");
        if (error != null) {
            out.error(error);
        } else {
            out.cursor(roomOpen ? "ROOM" : "RESNO");
        }
        out.set("MSGLINE", message);
        ca.input = ck;
        send(out);
    }

    private void refuse(String field, String id, String... values) {
        show(id, values);
        error = field;
    }

    // Enter ---------------------------------------------------------------------------------

    /** A new number, or a room left blank, proposes a room; otherwise the typed room is checked. */
    private void checkEntries() {
        receiveScreen();
        int number = Cobol.parseNumber(ck.resNo);
        if (number == Cobol.NUMBER_EMPTY) {
            refuse("RESNO", "BI009E");
        } else if (number == Cobol.NUMBER_BAD) {
            refuse("RESNO", "BI025E");
        } else {
            resNo = number;
            ck.resNo = Cobol.digits(resNo, 7);
            if (resNo != ck.shownResNo || ck.mode != Mode.READY || Cobol.isBlank(ck.room)) {
                showAndPropose();
            } else {
                recheckAndCheckRoom();
            }
        }
        sendErase = false;
        sendScreen();
    }

    /** Enter in the confirm state: the room, possibly overtyped, is checked again. */
    private void checkTypedRoom() {
        receiveScreen();
        resNo = ck.shownResNo;
        ck.resNo = Cobol.digits(resNo, 7);
        recheckAndCheckRoom();
        sendErase = false;
        sendScreen();
    }

    private void showAndPropose() {
        ca.state = CommArea.ENTRY;
        ck.room = Cobol.spaces(3);
        showReservation();
        if (error != null) {
            return;
        }
        listFreeRooms();
        if (freeCount == 0) {
            ck.mode = Mode.REFUSED;
            show("BI408W");
        } else {
            ck.room = Cobol.digits(freeFirst, 3);
            checkRoom();
        }
    }

    private void recheckAndCheckRoom() {
        ca.state = CommArea.ENTRY;
        showReservation();
        if (error == null) {
            listFreeRooms();
            checkRoom();
        }
    }

    private void showReservation() {
        String key = Cobol.digits(resNo, 7);
        rsv = region.rsv.read(key);
        if (rsv == null) {
            clearReservation();
            refuse("RESNO", "BI011E");
        } else {
            readGuestAndType();
            moveReservation();
            checkCanCheckIn();
        }
    }

    /** Status booked and arrival today. */
    private void checkCanCheckIn() {
        if (rsv.status != 'B') {
            ck.mode = Mode.REFUSED;
            ck.room = Cobol.spaces(3);
            ck.free = "";
            refuse("RESNO", "BI401E", ck.status);
        } else if (rsv.arrival != businessDate) {
            ck.mode = Mode.REFUSED;
            ck.room = Cobol.spaces(3);
            ck.free = "";
            refuse("RESNO", "BI402E", ck.arrival);
        } else {
            ck.mode = Mode.READY;
        }
    }

    /** The reservation fields of the screen and the counter seen. */
    private void moveReservation() {
        ck.shownResNo = resNo;
        ca.resNo = resNo;
        ca.counter(SLOT_RSV, "BIRSV", ck.resNo, rsv.changeCount);
        ck.guestName = Cobol.fullName(gst.last, gst.first, 46);
        ck.type = rsv.type;
        ca.roomType = rsv.type;
        ck.typeDesc = rty.desc;
        ck.arrival = Cobol.screenDate(rsv.arrival);
        ck.depart = Cobol.screenDate(rsv.depart);
        ck.guests = Cobol.digits(rsv.guests, 1);
        int nights = Cobol.integerOfDate(rsv.depart) - Cobol.integerOfDate(rsv.arrival);
        ck.nights = Cobol.edit("Z9", nights);
        ck.status = rsv.statusName();
    }

    private void clearReservation() {
        ck.room = Cobol.spaces(3);
        ck.initShown();
        ck.shownResNo = 0;
        ca.resNo = 0;
        ca.roomNo = 0;
        ck.mode = Mode.EMPTY;
        ca.initCounters();
    }

    /** A room that passes enters the confirm state with its counter kept for F10. */
    private void checkRoom() {
        int number = Cobol.parseNumber(ck.room);
        if (number == Cobol.NUMBER_EMPTY) {
            refuse("ROOM", "BI009E");
        } else if (number == Cobol.NUMBER_BAD) {
            refuse("ROOM", "BI025E");
        } else {
            ck.room = Cobol.digits(number, 3);
            rom = region.rom.read(ck.room);
            if (roomPasses()) {
                ca.roomNo = number;
                ca.counter(SLOT_ROM, "BIROM", ck.room, rom.changeCount);
                ca.counterUsed = 2;
                ca.state = CommArea.CONFIRM;
                show("BI409I");
            }
        }
    }

    /** The room just read against BR-18; sets the message on failure. */
    private boolean roomPasses() {
        if (rom == null) {
            refuse("ROOM", "BI403E", ck.room);
        } else if (!rom.type.equals(ca.roomType)) {
            refuse("ROOM", "BI404E", ck.room, ca.roomType);
        } else if (!rom.inService()) {
            refuse("ROOM", "BI405E", ck.room);
        } else if (rom.occupiedBy != 0) {
            refuse("ROOM", "BI406E", ck.room);
        } else if (rom.hkeep != 'C') {
            refuse("ROOM", "BI407E", ck.room);
        } else {
            return true;
        }
        return false;
    }

    /** Up to 19 clean free rooms of the type in number order, and a plus sign when more exist. */
    private void listFreeRooms() {
        StringBuilder list = new StringBuilder();
        freeCount = 0;
        freeFirst = 0;
        Ksds.Browse<Rec.Rom> browse = region.romByType.startBrowse(ca.roomType);
        Rec.Rom room = browse == null ? null : browse.next();
        while (room != null && room.type.equals(ca.roomType) && freeCount <= FREE_LIMIT) {
            if (room.inService() && room.occupiedBy == 0 && room.hkeep == 'C') {
                freeCount++;
                if (freeCount == 1) {
                    freeFirst = room.number;
                }
                if (freeCount > FREE_LIMIT) {
                    list.append('+');
                } else {
                    list.append(Cobol.digits(room.number, 3)).append(' ');
                }
            }
            room = browse.next();
        }
        ck.free = list.toString();
    }

    // F10 -----------------------------------------------------------------------------------

    /** An overtyped room is checked first, never applied unchecked. */
    private void confirmCheckIn() {
        receiveScreen();
        int number = Cobol.parseNumber(ck.room);
        if (number < 0 || number != ca.roomNo) {
            resNo = ck.shownResNo;
            ck.resNo = Cobol.digits(resNo, 7);
            recheckAndCheckRoom();
        } else if (ctl.auditRunning()) {
            show("BI004E");
        } else {
            applyCheckIn();
        }
        sendErase = false;
        sendScreen();
    }

    private void applyCheckIn() {
        ca.state = CommArea.ENTRY;
        resNo = ck.shownResNo;
        int seenRsv = ca.counterValue[SLOT_RSV];
        int seenRom = ca.counterValue[SLOT_ROM];
        int roomNo = ca.roomNo;
        rsv = work.readForUpdate(region.rsv, Cobol.digits(resNo, 7));
        if (rsv == null) {
            work.rollback();
            clearReservation();
            refuse("RESNO", "BI010E");
            return;
        }
        readGuestAndType();
        moveReservation();
        checkCanCheckIn();
        if (error == null) {
            ck.room = Cobol.digits(roomNo, 3);
            rom = work.readForUpdate(region.rom, ck.room);
            roomPasses();
        }
        if (error != null) {
            work.rollback();
            proposeAgain();
        } else if (rsv.changeCount != seenRsv || rom.changeCount != seenRom) {
            work.rollback();
            proposeAgain();
            show("BI005E");
        } else {
            rewriteRecords(roomNo);
        }
    }

    /** After a failed recheck: refreshed free rooms, a new proposal. */
    private void proposeAgain() {
        if (ck.mode == Mode.READY) {
            listFreeRooms();
            ck.room = freeCount == 0 ? Cobol.spaces(3) : Cobol.digits(freeFirst, 3);
        }
    }

    private void rewriteRecords(int roomNo) {
        rsv.status = 'I';
        rsv.room = roomNo;
        rsv.changeCount = Cobol.nextCount(rsv.changeCount);
        work.rewrite(region.rsv, rsv);
        rom.occupiedBy = resNo;
        rom.changeCount = Cobol.nextCount(rom.changeCount);
        work.rewrite(region.rom, rom);
        audit('K', "RSV", Cobol.digits(resNo, 7));
        work.commit();
        ck.mode = Mode.DONE;
        ck.status = "Checked in";
        listFreeRooms();
        ca.initCounters();
        show("BI410I", ck.room);
    }

    // VSAM access ---------------------------------------------------------------------------

    /** A guest or room type that is missing although a reservation names it is a failure. */
    private void readGuestAndType() {
        String guestKey = Cobol.digits(rsv.guest, 6);
        gst = region.gst.read(guestKey);
        if (gst == null) {
            throw fileFailure("READ-GUEST-AND-TYPE", "READ BIGST", "BIGST", guestKey,
                    RESP_NOTFND, 80);
        }
        rty = region.rty.read(rsv.type);
        if (rty == null) {
            throw fileFailure("READ-GUEST-AND-TYPE", "READ BIRTY", "BIRTY", rsv.type,
                    RESP_NOTFND, 80);
        }
    }
}
