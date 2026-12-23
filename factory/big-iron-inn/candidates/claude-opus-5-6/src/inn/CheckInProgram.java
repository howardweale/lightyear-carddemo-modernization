package inn;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** BIVO04: check-in F04, transaction BV04, screen BI04A. Methods follow its paragraphs. */
final class CheckInProgram extends OnlineProgram {
    static final String PROGRAM = "BIVO04";
    private static final String FUNCTION = "F04";

    /** BI04A lists at most this many rooms, then a plus sign. */
    private static final int FREE_LIMIT = 19;
    private static final int NUMBER_LENGTH = 7;
    private static final int MAX_COUNT = 9_999_999;

    private enum ErrorField { NONE, RESNO, ROOM }

    private enum NumberState { GOOD, EMPTY, BAD }

    private Context.CheckIn ck = new Context.CheckIn();
    private ErrorField errorField = ErrorField.NONE;

    private int resNo;
    private int roomNo;
    private int freeCount;
    private int freeFirst;
    private NumberState numberState;
    private int numberValue;

    /** The record areas; null after a read that found nothing. */
    private Records.Reservation reservation;
    private Records.Guest guest;
    private Records.RoomType roomType;
    private Records.Room room;

    CheckInProgram(Cics.Task task) {
        super(task, PROGRAM, FUNCTION, "BI04A");
    }

    void run() {
        acceptContext();
        readControl();
        if (isFirstEntry()) {
            startCheckIn();
        } else {
            ck = ca.checkIn;
            setOwner();
            if (inConfirmState()) {
                switch (task.aid) {
                    case "ENTER" -> checkTypedRoom();
                    case "F3" -> returnToMenu();
                    case "F10" -> confirmCheckIn();
                    case "F12" -> leaveConfirm();
                    default -> rejectKey();
                }
            } else {
                switch (task.aid) {
                    case "ENTER" -> checkEntries();
                    case "F3" -> returnToMenu();
                    case "F10" -> nothingToConfirm();
                    case "F12" -> clearScreen();
                    default -> rejectKey();
                }
            }
        }
        throw endTask();
    }

    private RuntimeException endTask() {
        return new Cics.Return("BV04", ca);
    }

    // ---- Session handling: first entry, context, keys and screen I/O ----------

    private void startCheckIn() {
        if (!ca.valid) {
            ca.initialize();
            ca.valid = true;
        }
        setOwner();
        clearScreen();
    }

    private boolean inConfirmState() {
        return ca.state == Context.STATE_CONFIRM;
    }

    private boolean isReady() {
        return ck.mode == Context.CheckIn.MODE_READY;
    }

    private void returnToMenu() {
        ca.clearInput();
        ca.nextMsgId = Cobol.spaces(6);
        ca.state = Context.STATE_ENTRY;
        throw new Cics.Xctl(MenuProgram.PROGRAM, ca);
    }

    /** F12 outside the confirm state: an empty screen. */
    private void clearScreen() {
        ck = new Context.CheckIn();
        ca.state = Context.STATE_ENTRY;
        ca.clearKeys();
        ca.clearCounters();
        sendScreen(true);
    }

    /** F12 in the confirm state: the reservation number opens again. */
    private void leaveConfirm() {
        ca.state = Context.STATE_ENTRY;
        sendScreen(false);
    }

    private void nothingToConfirm() {
        receiveScreen();
        formatMessage("BI019E");
        sendScreen(false);
    }

    /** The screen comes back from the context area; typed data is lost. */
    private void rejectKey() {
        formatMessage("BI002E");
        sendScreen(true);
    }

    private void receiveScreen() {
        ck.resno = blanked(terminal.receive("RESNO"));
        ck.room = blanked(terminal.receive("ROOM"));
    }

    private void sendScreen(boolean erase) {
        SymbolicMap out = new SymbolicMap();
        out.value("HDDATE", dateText);
        out.value("RESNO", ck.resno);
        out.value("ROOM", ck.room);
        out.value("GNAME", ck.gname);
        out.value("RTYPE", ck.type);
        out.value("TDESC", ck.tdesc);
        out.value("ARRIVAL", ck.arrival);
        out.value("DEPART", ck.depart);
        out.value("GUESTS", ck.guests);
        out.value("NIGHTS", ck.nights);
        out.value("RSTATUS", ck.status);
        out.value("FREE", ck.free);
        setAttributes(out);
        out.value("MSGLINE", message);
        ca.checkIn = ck;
        terminal.sendMap(ScreenMap.BI04A, out, erase);
    }

    private void setAttributes(SymbolicMap out) {
        boolean roomOpen = inConfirmState() || isReady();
        out.attribute("RESNO", inConfirmState() ? Attr.ASKIP_FSET : Attr.UNPROT_FSET);
        out.attribute("ROOM", roomOpen ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        if (errorField == ErrorField.RESNO) {
            out.attribute("RESNO", Attr.UNPROT_BRT_FSET);
            out.cursor("RESNO");
        } else if (errorField == ErrorField.ROOM) {
            out.attribute("ROOM", Attr.UNPROT_BRT_FSET);
            out.cursor("ROOM");
        } else if (roomOpen) {
            out.cursor("ROOM");
        } else {
            out.cursor("RESNO");
        }
    }

    // ---- Enter: show a reservation, propose a room or check one ---------------

    /**
     * A new number, or a room left blank, shows the reservation and proposes a room;
     * the same number with a room checks that room.
     */
    private void checkEntries() {
        receiveScreen();
        checkReservationNumber();
        if (errorField == ErrorField.NONE) {
            if (resNo != ck.shownResno || !isReady() || Cobol.isSpaces(ck.room)) {
                showAndPropose();
            } else {
                recheckAndCheckRoom();
            }
        }
        sendScreen(false);
    }

    private void checkTypedRoom() {
        receiveScreen();
        takeShownReservation();
        recheckAndCheckRoom();
        sendScreen(false);
    }

    private void takeShownReservation() {
        resNo = ck.shownResno;
        ck.resno = Records.Reservation.keyOf(resNo);
    }

    private void checkReservationNumber() {
        parseNumber(ck.resno);
        switch (numberState) {
            case EMPTY -> {
                formatMessage("BI009E");
                errorField = ErrorField.RESNO;
            }
            case BAD -> {
                formatMessage("BI025E");
                errorField = ErrorField.RESNO;
            }
            case GOOD -> {
                resNo = numberValue;
                ck.resno = Records.Reservation.keyOf(resNo);
            }
        }
    }

    private void showAndPropose() {
        ca.state = Context.STATE_ENTRY;
        ck.room = Cobol.spaces(3);
        showReservation();
        if (errorField == ErrorField.NONE) {
            listFreeRooms();
            if (freeCount == 0) {
                ck.mode = Context.CheckIn.MODE_REFUSED;
                formatMessage("BI408W");
            } else {
                ck.room = Records.Room.keyOf(freeFirst);
                checkRoom();
            }
        }
    }

    private void recheckAndCheckRoom() {
        ca.state = Context.STATE_ENTRY;
        showReservation();
        if (errorField == ErrorField.NONE) {
            listFreeRooms();
            checkRoom();
        }
    }

    private void showReservation() {
        readReservation();
        if (reservation == null) {
            clearReservation();
            formatMessage("BI011E");
            errorField = ErrorField.RESNO;
        } else {
            moveReservation();
            checkCanCheckIn();
        }
    }

    /** BR-18: status B (BI401E) and arrival today (BI402E). */
    private void checkCanCheckIn() {
        if (!reservation.booked()) {
            refuseReservation("BI401E", ck.status);
        } else if (reservation.arrival() != control.busDate()) {
            refuseReservation("BI402E", ck.arrival);
        } else {
            ck.mode = Context.CheckIn.MODE_READY;
        }
    }

    private void refuseReservation(String messageId, String value) {
        ck.mode = Context.CheckIn.MODE_REFUSED;
        ck.room = Cobol.spaces(3);
        ck.free = Cobol.spaces(79);
        formatMessage(messageId, value);
        errorField = ErrorField.RESNO;
    }

    private void moveReservation() {
        ck.shownResno = resNo;
        ca.resNo = resNo;
        ca.setCounter(Context.SLOT_RSV, "BIRSV", ck.resno, reservation.changeCount());
        // 25 + 2 + 20 characters into 46: STRING drops the last one.
        ck.gname = Cobol.fit(Cobol.trim(guest.last()) + ", " + Cobol.trim(guest.first()), 46);
        ck.type = reservation.type();
        ca.roomType = reservation.type();
        ck.tdesc = roomType.desc();
        ck.arrival = formatDate(reservation.arrival());
        ck.depart = formatDate(reservation.depart());
        ck.guests = Cobol.digits(reservation.guests(), 1);
        ck.nights = editNights(ChronoUnit.DAYS.between(
                toDate(reservation.arrival()), toDate(reservation.depart())));
        ck.status = Cobol.fit(statusName(reservation.status()), 11);
    }

    private static LocalDate toDate(int date) {
        return LocalDate.of(date / 10000, date / 100 % 100, date % 100);
    }

    /** PIC Z9: the last two digits without a sign, a leading zero as a space. */
    private static String editNights(long nights) {
        String digits = Cobol.digits(nights, 2);
        return digits.charAt(0) == '0' ? " " + digits.charAt(1) : digits;
    }

    private static String statusName(String code) {
        return switch (code) {
            case "B" -> "Booked";
            case "I" -> "Checked in";
            case "O" -> "Checked out";
            case "C" -> "Canceled";
            case "N" -> "No-show";
            default -> code;
        };
    }

    private static String formatDate(int date) {
        if (date == 0) {
            return Cobol.spaces(10);
        }
        String digits = Cobol.digits(date, 8);
        return digits.substring(0, 4) + "-" + digits.substring(4, 6) + "-"
                + digits.substring(6);
    }

    /** Everything below the reservation number goes blank. */
    private void clearReservation() {
        ck.room = Cobol.spaces(3);
        ck.clearShown();
        ck.shownResno = 0;
        ca.resNo = 0;
        ca.roomNo = 0;
        ck.mode = Context.CheckIn.MODE_EMPTY;
        ca.clearCounters();
    }

    /** A room that passes enters the confirm state with its counter kept for F10. */
    private void checkRoom() {
        parseNumber(ck.room);
        if (numberState == NumberState.EMPTY) {
            formatMessage("BI009E");
            errorField = ErrorField.ROOM;
        } else if (numberState == NumberState.BAD || numberValue > 999) {
            formatMessage("BI025E");
            errorField = ErrorField.ROOM;
        } else {
            roomNo = numberValue;
            ck.room = Records.Room.keyOf(roomNo);
            room = store.rooms.read(ck.room).record();
            if (testRoomRules()) {
                ca.roomNo = roomNo;
                ca.setCounter(Context.SLOT_ROM, "BIROM", ck.room, room.changeCount());
                ca.counterUsed = 2;
                ca.state = Context.STATE_CONFIRM;
                formatMessage("BI409I");
            }
        }
    }

    /** The room just read against BR-18, BI403E to BI407E in this order. */
    private boolean testRoomRules() {
        String messageId;
        if (room == null) {
            messageId = "BI403E";
        } else if (!room.type().equals(ca.roomType)) {
            messageId = "BI404E";
        } else if (!room.inService()) {
            messageId = "BI405E";
        } else if (!room.vacant()) {
            messageId = "BI406E";
        } else if (!room.clean()) {
            messageId = "BI407E";
        } else {
            return true;
        }
        // Only BI404E has a second placeholder, for the type.
        formatMessage(messageId, ck.room, ca.roomType);
        errorField = ErrorField.ROOM;
        return false;
    }

    /** Up to 19 clean free rooms of the type and a plus sign when more exist. */
    private void listFreeRooms() {
        StringBuilder free = new StringBuilder();
        freeCount = 0;
        freeFirst = 0;
        for (Records.Room next : store.browseRoomsByType(ca.roomType)) {
            if (!next.type().equals(ca.roomType)) {
                break;
            }
            if (next.inService() && next.vacant() && next.clean()) {
                freeCount++;
                if (freeCount == 1) {
                    freeFirst = next.number();
                }
                if (freeCount > FREE_LIMIT) {
                    free.append('+');
                    break;
                }
                free.append(next.key()).append(' ');
            }
        }
        ck.free = Cobol.fit(free.toString(), 79);
    }

    // ---- F10: check in on current data, as one unit of work -------------------

    /** An overtyped room is checked first, never applied unchecked. */
    private void confirmCheckIn() {
        receiveScreen();
        parseNumber(ck.room);
        if (numberState != NumberState.GOOD || numberValue != ca.roomNo) {
            takeShownReservation();
            recheckAndCheckRoom();
        } else if (control.auditRunning()) {
            formatMessage("BI004E");
        } else {
            applyCheckIn();
        }
        sendScreen(false);
    }

    /** BR-28: lock both records, recheck the rules, then compare the counters. */
    private void applyCheckIn() {
        ca.state = Context.STATE_ENTRY;
        resNo = ck.shownResno;
        int seenReservationCount = ca.counterValue[Context.SLOT_RSV];
        int seenRoomCount = ca.counterValue[Context.SLOT_ROM];
        roomNo = ca.roomNo;
        lockReservation();
        if (reservation == null) {
            task.uow.rollback();
            clearReservation();
            formatMessage("BI010E");
            errorField = ErrorField.RESNO;
            return;
        }
        readGuestAndType();
        moveReservation();
        checkCanCheckIn();
        if (errorField == ErrorField.NONE) {
            ck.room = Records.Room.keyOf(roomNo);
            lockRoom();
            testRoomRules();
        }
        if (errorField != ErrorField.NONE) {
            task.uow.rollback();
            proposeAgain();
        } else if (reservation.changeCount() != seenReservationCount
                || room.changeCount() != seenRoomCount) {
            task.uow.rollback();
            proposeAgain();
            formatMessage("BI005E");
        } else {
            rewriteRecords();
        }
    }

    /** After a failed recheck: refreshed free rooms, a new proposal. */
    private void proposeAgain() {
        if (isReady()) {
            listFreeRooms();
            ck.room = freeCount == 0 ? Cobol.spaces(3) : Records.Room.keyOf(freeFirst);
        }
    }

    /** BR-27: both rewrites and the audit record commit together. */
    private void rewriteRecords() {
        reservation = reservation.checkedIn(roomNo, nextCount(reservation.changeCount()));
        int resp = store.reservations.rewrite(reservation, task.uow);
        error.at("REWRITE-RECORDS", "REWRITE BIRSV", "BIRSV", reservation.key());
        checkUpdateResp(resp, resp == Resp.NORMAL ? 0 : Resp.NO_READ_UPDATE);
        room = room.occupied(resNo, nextCount(room.changeCount()));
        resp = store.rooms.rewrite(room, task.uow);
        error.at("REWRITE-RECORDS", "REWRITE BIROM", "BIROM", room.key());
        checkUpdateResp(resp, resp == Resp.NORMAL ? 0 : Resp.NO_READ_UPDATE);
        writeAudit();
        task.uow.commit();
        ca.filesHeld = false;
        ck.mode = Context.CheckIn.MODE_DONE;
        ck.status = Cobol.fit(statusName("I"), 11);
        listFreeRooms();
        ca.clearCounters();
        formatMessage("BI410I", ck.room);
    }

    /** CHANGE-COUNT wraps from 9999999 to 0. */
    private static int nextCount(int count) {
        return count == MAX_COUNT ? 0 : count + 1;
    }

    /** BIVCAUD, 80 bytes; K means check-in. */
    private void writeAudit() {
        String record = Cobol.digits(control.busDate(), 8)
                + Cobol.fit(task.tranid, 4)
                + FUNCTION
                + "K"
                + "RSV"
                + Cobol.fit(Records.Reservation.keyOf(resNo), 10)
                + Cobol.fit(terminal.id, 4);
        task.uow.writeAudit(Cobol.fit(record, 80));
    }

    /** The caller has named the command in the error block. */
    private void checkUpdateResp(int resp, int resp2) {
        switch (resp) {
            case Resp.NORMAL -> {
            }
            case Resp.NOTAUTH, Resp.INVREQ, Resp.DISABLED -> updatesOnHold();
            default -> throw failure(resp, resp2);
        }
    }

    /** BR-29: nothing of this action stays, but the confirm state does. */
    private void updatesOnHold() {
        task.uow.rollback();
        ca.filesHeld = true;
        ca.state = Context.STATE_CONFIRM;
        formatMessage("BI004E");
        sendScreen(false);
        throw endTask();
    }

    // ---- VSAM access ----------------------------------------------------------

    private void readReservation() {
        reservation = store.reservations.read(Records.Reservation.keyOf(resNo)).record();
        if (reservation != null) {
            readGuestAndType();
        }
    }

    private void lockReservation() {
        String key = Records.Reservation.keyOf(resNo);
        VsamFile.Read<Records.Reservation> read =
                store.reservations.readUpdate(key, task.uow);
        if (!read.notFound()) {
            error.at("LOCK-RESERVATION", "READ BIRSV UPDATE", "BIRSV", key);
            checkUpdateResp(read.resp(), read.resp2());
        }
        reservation = read.record();
    }

    /** A guest or room type that a reservation names must exist. */
    private void readGuestAndType() {
        String guestKey = Records.Guest.keyOf(reservation.guest());
        VsamFile.Read<Records.Guest> guestRead = store.guests.read(guestKey);
        if (!guestRead.normal()) {
            error.at("READ-GUEST-AND-TYPE", "READ BIGST", "BIGST", guestKey);
            throw failure(guestRead.resp(), guestRead.resp2());
        }
        guest = guestRead.record();
        String typeKey = reservation.type();
        VsamFile.Read<Records.RoomType> typeRead = store.roomTypes.read(typeKey);
        if (!typeRead.normal()) {
            error.at("READ-GUEST-AND-TYPE", "READ BIRTY", "BIRTY", typeKey);
            throw failure(typeRead.resp(), typeRead.resp2());
        }
        roomType = typeRead.record();
    }

    private void lockRoom() {
        String key = Records.Room.keyOf(roomNo);
        VsamFile.Read<Records.Room> read = store.rooms.readUpdate(key, task.uow);
        if (!read.notFound()) {
            error.at("LOCK-ROOM", "READ BIROM UPDATE", "BIROM", key);
            checkUpdateResp(read.resp(), read.resp2());
        }
        room = read.record();
    }

    // ---- Numbers --------------------------------------------------------------

    /** Spaces around a number are dropped; inside it only digits are allowed. */
    private void parseNumber(String input) {
        String text = Cobol.trim(input);
        numberValue = 0;
        if (text.isEmpty()) {
            numberState = NumberState.EMPTY;
        } else if (text.length() > NUMBER_LENGTH || !Cobol.isNumeric(text)) {
            numberState = NumberState.BAD;
        } else {
            numberState = NumberState.GOOD;
            numberValue = Integer.parseInt(text);
        }
    }
}
