package inn;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static java.nio.charset.StandardCharsets.US_ASCII;

/** Shared files. Record identity (and hence the update lock) survives a REWRITE. */
final class Store {
    static class Row {
        private String text;
        private int changes;

        Row(String text) {
            this.text = text;
        }

        // Field offsets follow the one-based sequential layouts.
        final String field(int start, int length) {
            return text.substring(start - 1, start - 1 + length);
        }

        final int changes() {
            return changes;
        }

        final String replacing(int start, String value) {
            return text.substring(0, start - 1) + value + text.substring(start - 1 + value.length());
        }

        final void rewrite(String replacement) {
            text = replacement;
            changes = (changes + 1) % 10_000_000;
        }

        final String image() {
            return text;
        }
    }

    static final class Reservation extends Row {
        Reservation(String text) {
            super(text);
        }

        String number()  { return field(1, 7); }
        String guest()   { return field(8, 6); }
        String type()    { return field(14, 3); }
        String arrival() { return field(17, 8); }
        String depart()  { return field(25, 8); }
        String guests()  { return field(33, 1); }
        String status()  { return field(34, 1); }
    }

    static final class Room extends Row {
        Room(String text) {
            super(text);
        }

        String number()     { return field(1, 3); }
        String type()       { return field(4, 3); }
        boolean inService() { return field(8, 1).equals("S"); }
        boolean clean()     { return field(9, 1).equals("C"); }
        boolean vacant()    { return field(10, 7).equals("0000000"); }
    }

    record Control(String date, String displayDate, boolean auditRunning) {}

    // OPEN supplies ascending primary keys. Stage 1 never adds, deletes or rekeys.
    private static final class Table<T extends Row> {
        private final String name;
        private final Map<String, T> records = new LinkedHashMap<>();

        Table(Path folder, String name, int keySize, Function<String, T> decode) throws IOException {
            this.name = name;
            try (BufferedReader in = Files.newBufferedReader(folder.resolve(name), US_ASCII)) {
                for (String line; (line = in.readLine()) != null; ) {
                    String key = keySize == 0 ? "1" : line.substring(0, keySize);
                    records.put(key, decode.apply(line));
                }
            }
        }

        void dump(Path folder) throws IOException {
            try (BufferedWriter out = Files.newBufferedWriter(folder.resolve(name), US_ASCII)) {
                for (T row : records.values()) {
                    out.write(row.image());
                    out.write('\n');
                }
            }
        }
    }

    private final Table<Row> control;
    private final Table<Row> types;
    private final Table<Room> rooms;
    private final Table<Row> guests;
    private final Table<Reservation> reservations;
    private final Table<Row> folios;
    private final Table<Row> charges;
    private final List<String> audit = new ArrayList<>();

    Store(Path folder) throws IOException {
        control = new Table<>(folder, "ctl.txt", 0, Row::new);
        types = new Table<>(folder, "rty.txt", 3, Row::new);
        rooms = new Table<>(folder, "rom.txt", 3, Room::new);
        guests = new Table<>(folder, "gst.txt", 6, Row::new);
        reservations = new Table<>(folder, "rsv.txt", 7, Reservation::new);
        folios = new Table<>(folder, "fol.txt", 10, Row::new);
        charges = new Table<>(folder, "chg.txt", 4, Row::new);
    }

    synchronized void dump(Path folder) throws IOException {
        control.dump(folder);
        types.dump(folder);
        rooms.dump(folder);
        guests.dump(folder);
        reservations.dump(folder);
        folios.dump(folder);
        charges.dump(folder);
    }

    Control readControl() {
        Row row = control.records.get("1");
        if (row == null) {
            throw Failure.missing("READ-CONTROL", "BICTL", "1");
        }
        String date = row.field(1, 8);
        String display = Edit.storedDate(date);
        if (display == null || display.isEmpty()) {
            throw Failure.badBusinessDate();
        }
        return new Control(date, display, row.field(22, 1).equals("R"));
    }

    Reservation reservation(String number) {
        return reservations.records.get(number);
    }

    Room room(String number) {
        return rooms.records.get(number);
    }

    String guestName(String number) {
        Row guest = guests.records.get(number);
        if (guest == null) {
            throw Failure.missing("READ-GUEST-AND-TYPE", "BIGST", number);
        }
        String last = Edit.trim(guest.field(7, 25));
        String first = Edit.trim(guest.field(32, 20));
        return Edit.limit(last + ", " + first, 46);
    }

    String typeDescription(String code) {
        Row type = types.records.get(code);
        if (type == null) {
            throw Failure.missing("READ-GUEST-AND-TYPE", "BIRTY", code);
        }
        return type.field(4, 30);
    }

    // Within one generic BIROMP1 type key, primary key order is browse order.
    String freeRooms(String type) {
        StringBuilder list = new StringBuilder(79);
        for (Room room : rooms.records.values()) {
            if (room.type().equals(type) && room.inService() && room.vacant() && room.clean()) {
                if (list.length() == 19 * 4) {
                    list.append('+');
                    break;
                }
                list.append(room.number()).append(' ');
            }
        }
        return list.toString();
    }

    // The caller holds both READ UPDATE locks. Prepare the entire unit before
    // publication. The two final assignments and counter increments cannot fail.
    synchronized void commit(Reservation reservation, Room room, Control today, String terminal) {
        assert Thread.holdsLock(reservation) && Thread.holdsLock(room);
        String newReservation = reservation.replacing(34, "I" + room.number());
        String newRoom = room.replacing(10, reservation.number());
        String entry = today.date() + "BV04F04KRSV" + Edit.pad(reservation.number(), 10)
                + Edit.pad(terminal, 4) + " ".repeat(47);
        audit.add(entry);
        reservation.rewrite(newReservation);
        room.rewrite(newRoom);
    }
}
