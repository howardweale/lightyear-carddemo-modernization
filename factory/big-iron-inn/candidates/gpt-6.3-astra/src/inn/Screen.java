package inn;

import java.util.Arrays;
import java.util.EnumSet;

/** One 3270 display, including edits made since the last SEND. */
final class Screen {
    private static final int WIDTH = 80;
    private static final int HEIGHT = 24;

    // Coordinates throughout are for the first data byte (BMS POS plus one).
    enum Field {
        SELECTION(16, 29, 1), RESNO(4, 21, 7), ROOM(12, 21, 3);

        final int row;
        final int col;
        final int length;

        Field(int row, int col, int length) {
            this.row = row;
            this.col = col;
            this.length = length;
        }

        int offset() {
            return (row - 1) * WIDTH + col - 1;
        }
    }

    private final char[] cells = new char[HEIGHT * WIDTH];
    private final EnumSet<Field> open = EnumSet.noneOf(Field.class);
    private final Field cursor;

    private Screen(Field cursor) {
        this.cursor = cursor;
        Arrays.fill(cells, ' ');
    }

    static Screen text(String value) {
        Screen screen = new Screen(null);
        screen.put(1, 2, value);
        return screen;
    }

    private static Screen map(Field cursor, String id, String title, String date, String message) {
        Screen screen = new Screen(cursor);
        screen.put(1, 2, id);
        screen.put(1, 9, "BIG IRON INN");
        screen.put(1, 23, title);
        screen.put(1, 65, "Date:");
        screen.put(1, 71, date);
        screen.put(23, 2, Edit.limit(message, 79));
        return screen;
    }

    static Screen menu(String date, String selection, String message) {
        Screen s = map(Field.SELECTION, "BI00A", "MAIN MENU", date, message);
        s.put(4, 10, "Type the number of a function and press Enter.");
        s.put(6, 12, "1  Room availability");
        s.put(7, 12, "2  Reservations: new, change, cancel, inquire");
        s.put(8, 12, "3  Reservation list");
        s.put(9, 12, "4  Check-in");
        s.put(10, 12, "5  Folio and check-out");
        s.put(11, 12, "6  Guest maintenance");
        s.put(12, 12, "7  Rooms and room types");
        s.put(13, 12, "8  Housekeeping sweep");
        s.put(16, 10, "Selection . . .  :");
        s.field(Field.SELECTION, selection, true);
        s.put(24, 2, "Enter=Select  F3=End session");
        return s;
    }

    static Screen checkIn(Field cursor, String date, String message) {
        Screen s = map(cursor, "BI04A", "CHECK-IN", date, message);
        s.put(4, 2, "Reservation no.  :");
        s.put(6, 2, "Guest . . . . .  :");
        s.put(7, 2, "Room type . . .  :");
        s.put(8, 2, "Arrival date  .  :");
        s.put(8, 40, "Departure date   :");
        s.put(9, 2, "Guests  . . . .  :");
        s.put(9, 40, "Nights  . . . .  :");
        s.put(10, 2, "Status  . . . .  :");
        s.put(12, 2, "Room number . .  :");
        s.put(14, 2, "Clean free rooms of this type:");
        s.put(24, 2, "Enter=Display");
        s.put(24, 17, "F3=Menu");
        s.put(24, 26, "F10=Check in");
        s.put(24, 40, "F12=Clear");
        return s;
    }

    void put(int row, int col, String value) {
        int start = (row - 1) * WIDTH + col - 1;
        value.getChars(0, Math.min(value.length(), cells.length - start), cells, start);
    }

    void field(Field field, String value, boolean unprotected) {
        put(field.row, field.col, Edit.limit(value, field.length));
        if (unprotected) {
            open.add(field);
        }
    }

    boolean type(int row, int col, String text) {
        for (Field field : open) {
            if (row == field.row && col == field.col) {
                int start = field.offset();
                Arrays.fill(cells, start, start + field.length, '\0');
                text.getChars(0, text.length(), cells, start);
                return true;
            }
        }
        return false;
    }

    // All three fields are FSET. Protection only affects TYPE.
    String receive(Field field) {
        return new String(cells, field.offset(), field.length).replace('_', ' ').replace('\0', ' ');
    }

    boolean ended() {
        return cursor == null;
    }

    String answer() {
        StringBuilder result = new StringBuilder("SCREEN\n");
        for (int row = 0; row < HEIGHT; row++) {
            result.append('|').append(cells, row * WIDTH, WIDTH).append("|\n");
        }
        result.append("CURSOR ");
        if (ended()) {
            result.append("1 1\nENDED");
        } else {
            result.append(cursor.row).append(' ').append(cursor.col).append("\nREADY");
        }
        return result.toString().replace('\0', ' ');
    }
}
