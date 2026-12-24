package inn;

import inn.Screen.Field;
import inn.Store.Control;
import inn.Store.Reservation;
import inn.Store.Room;

import static inn.Edit.message;
import static inn.Screen.Field.RESNO;
import static inn.Screen.Field.ROOM;

/** BIVO04. A terminal's saved fields are independent of the shared records. */
final class CheckIn {
    private enum Mode { EMPTY, REFUSED, READY, DONE }

    private final Store store;
    private final String terminalId;

    // CA-INPUT and the two saved record keys and change counts.
    private Mode mode = Mode.EMPTY;
    private boolean confirming;
    private String resno = "";
    private String room = "";
    private String shownResno = "";
    private String guestName = "";
    private String type = "";
    private String description = "";
    private String arrival = "";
    private String departure = "";
    private String guests = "";
    private String nights = "";
    private String status = "";
    private String free = "";
    private String confirmedRoom = "";
    private int reservationCount;
    private int roomCount;

    // Reinitialized at the start of every task.
    private Control control;
    private Field error;
    private String line = "";

    CheckIn(Store store, String terminalId) {
        this.store = store;
        this.terminalId = terminalId;
    }

    Screen start(Control today) {
        control = today;
        return send();
    }

    Screen key(Control today, Screen terminal, String key) {
        control = today;
        error = null;
        line = "";
        switch (key) {
            case "ENTER" -> {
                receive(terminal);
                if (confirming) {
                    recheck();
                } else {
                    checkEntries();
                }
            }
            case "F10" -> {
                receive(terminal);
                if (confirming) {
                    confirm();
                } else {
                    line = message("BI019E");
                }
            }
            case "F12" -> {
                if (confirming) {
                    confirming = false;
                } else {
                    resno = "";
                    clearReservation();
                }
            }
            // F3 is handled by the session. No RECEIVE for other keys.
            default -> line = message("BI002E");
        }
        return send();
    }

    private void receive(Screen terminal) {
        resno = terminal.receive(RESNO);
        room = terminal.receive(ROOM);
    }

    private Screen send() {
        boolean roomOpen = confirming || mode == Mode.READY;
        Field cursor = error != null ? error : (roomOpen ? ROOM : RESNO);
        Screen screen = Screen.checkIn(cursor, control.displayDate(), line);
        screen.field(RESNO, resno, !confirming || error == RESNO);
        screen.field(ROOM, room, roomOpen || error == ROOM);
        screen.put(6, 21, guestName);
        screen.put(7, 21, type);
        screen.put(7, 30, description);
        screen.put(8, 21, arrival);
        screen.put(8, 59, departure);
        screen.put(9, 21, guests);
        screen.put(9, 59, nights);
        screen.put(10, 21, status);
        screen.put(15, 2, free);
        return screen;
    }

    private void clearReservation() {
        mode = Mode.EMPTY;
        room = shownResno = guestName = type = description = "";
        arrival = departure = guests = nights = status = free = "";
        confirmedRoom = "";
        reservationCount = roomCount = 0;
    }

    private void reject(Field field, String id, String... values) {
        error = field;
        line = message(id, values);
    }

    private String parse(Field field, String text) {
        String number = Edit.number(text, field.length);
        if (number == null) {
            reject(field, "BI025E");
            return null;
        }
        if (number.isEmpty()) {
            reject(field, "BI009E");
            return null;
        }
        return number;
    }

    private void checkEntries() {
        String number = parse(RESNO, resno);
        if (number == null) {
            return;
        }
        resno = number;
        boolean propose = !number.equals(shownResno) || mode != Mode.READY
                || Edit.trim(room).isEmpty();
        displayAndCheck(propose);
    }

    private void recheck() {
        resno = shownResno;
        displayAndCheck(false);
    }

    // SHOW-AND-PROPOSE and RECHECK-AND-CHECK-ROOM differ on blank room
    // input and on what to do if the refreshed free list is empty.
    private void displayAndCheck(boolean propose) {
        confirming = false;
        if (propose) {
            room = "";
        }
        Reservation reservation = store.reservation(resno);
        if (reservation == null) {
            clearReservation();
            reject(RESNO, "BI011E");
            return;
        }
        if (!showReservation(reservation)) {
            return;
        }
        free = store.freeRooms(type);
        if (propose) {
            if (free.isEmpty()) {
                mode = Mode.REFUSED;
                line = message("BI408W");
                return;
            }
            room = free.substring(0, 3);
        }
        String number = parse(ROOM, room);
        if (number == null) {
            return;
        }
        room = number;
        Room candidate = store.room(room);
        if (testRoom(candidate)) {
            confirmedRoom = room;
            roomCount = candidate.changes();
            confirming = true;
            line = message("BI409I");
        }
    }

    private boolean showReservation(Reservation reservation) {
        guestName = store.guestName(reservation.guest());
        type = reservation.type();
        description = store.typeDescription(type);
        shownResno = reservation.number();
        reservationCount = reservation.changes();
        arrival = Edit.stayDate(reservation.arrival());
        departure = Edit.stayDate(reservation.depart());
        guests = reservation.guests();
        nights = Edit.nights(reservation.arrival(), reservation.depart());
        status = statusName(reservation.status());

        if (!reservation.status().equals("B")) {
            reject(RESNO, "BI401E", status);
        } else if (!reservation.arrival().equals(control.date())) {
            reject(RESNO, "BI402E", arrival);
        } else {
            mode = Mode.READY;
            return true;
        }
        mode = Mode.REFUSED;
        room = free = "";
        return false;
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

    private boolean testRoom(Room candidate) {
        if (candidate == null) {
            reject(ROOM, "BI403E", room);
        } else if (!candidate.type().equals(type)) {
            reject(ROOM, "BI404E", room, type);
        } else if (!candidate.inService()) {
            reject(ROOM, "BI405E", room);
        } else if (!candidate.vacant()) {
            reject(ROOM, "BI406E", room);
        } else if (!candidate.clean()) {
            reject(ROOM, "BI407E", room);
        } else {
            return true;
        }
        return false;
    }

    private void confirm() {
        // Compare numeric values before checking the audit flag. A different
        // room needs a fresh confirmation, even if all its checks pass.
        if (!confirmedRoom.equals(Edit.number(room, ROOM.length))) {
            recheck();
        } else if (control.auditRunning()) {
            line = message("BI004E");
        } else {
            apply();
        }
    }

    private void apply() {
        confirming = false;
        Reservation reservation = store.reservation(shownResno);
        if (reservation == null) {
            clearReservation();
            reject(RESNO, "BI010E");
            return;
        }

        if (tryUpdate(reservation)) {
            mode = Mode.DONE;
            status = statusName("I");
            free = store.freeRooms(type);
            reservationCount = roomCount = 0;
            line = message("BI410I", room);
        } else if (mode == Mode.READY) {
            // PROPOSE-AGAIN after rollback retains the original error and
            // does not re-enter confirmation, even if another room is free.
            free = store.freeRooms(type);
            room = free.isEmpty() ? "" : free.substring(0, 3);
        }
    }

    private boolean tryUpdate(Reservation reservation) {
        int seenReservation = reservationCount;
        int seenRoom = roomCount;
        synchronized (reservation) {
            if (!showReservation(reservation)) {
                return false;
            }
            room = confirmedRoom;
            Room candidate = store.room(room);
            if (candidate == null) {
                return testRoom(null);
            }
            synchronized (candidate) {
                if (!testRoom(candidate)) {
                    return false;
                }
                if (reservation.changes() != seenReservation || candidate.changes() != seenRoom) {
                    line = message("BI005E");
                    return false;
                }
                store.commit(reservation, candidate, control, terminalId);
                return true;
            }
        }
    }
}
