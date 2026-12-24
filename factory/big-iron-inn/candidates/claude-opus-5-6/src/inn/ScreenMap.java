package inn;

import java.util.List;

/** The physical maps BI00A (mapset BIVM00) and BI04A (mapset BIVM04). */
final class ScreenMap {
    /** One DFHMDF macro; row and col are its POS, the place of the attribute byte. */
    record FieldDef(String name, int row, int col, int length, Attr attr, String initial) {
        /** Buffer offset of the first character, one position after the attribute. */
        int start() {
            return (row - 1) * Terminal.COLUMNS + col;
        }
    }

    static final ScreenMap BI00A = new ScreenMap(List.of(
            text(1, 1, 5, "BI00A"),
            text(1, 8, 12, "BIG IRON INN"),
            text(1, 22, 9, "MAIN MENU"),
            text(1, 64, 5, "Date:"),
            named("HDDATE", 1, 70, 10, Attr.ASKIP),
            text(4, 9, 46, "Type the number of a function and press Enter."),
            text(6, 11, 20, "1  Room availability"),
            text(7, 11, 45, "2  Reservations: new, change, cancel, inquire"),
            text(8, 11, 19, "3  Reservation list"),
            text(9, 11, 11, "4  Check-in"),
            text(10, 11, 22, "5  Folio and check-out"),
            text(11, 11, 20, "6  Guest maintenance"),
            text(12, 11, 23, "7  Rooms and room types"),
            text(13, 11, 21, "8  Housekeeping sweep"),
            text(16, 9, 18, "Selection . . .  :"),
            named("MENUSEL", 16, 28, 1, Attr.UNPROT_FSET),
            text(16, 30, 1, ""),
            named("MSGLINE", 23, 1, 79, Attr.ASKIP_BRT),
            text(24, 1, 28, "Enter=Select  F3=End session")));

    static final ScreenMap BI04A = new ScreenMap(List.of(
            text(1, 1, 5, "BI04A"),
            text(1, 8, 12, "BIG IRON INN"),
            text(1, 22, 8, "CHECK-IN"),
            text(1, 64, 5, "Date:"),
            named("HDDATE", 1, 70, 10, Attr.ASKIP),
            text(4, 1, 18, "Reservation no.  :"),
            named("RESNO", 4, 20, 7, Attr.UNPROT_FSET),
            text(4, 28, 1, ""),
            text(6, 1, 18, "Guest . . . . .  :"),
            named("GNAME", 6, 20, 46, Attr.ASKIP),
            text(7, 1, 18, "Room type . . .  :"),
            named("RTYPE", 7, 20, 3, Attr.ASKIP),
            named("TDESC", 7, 29, 30, Attr.ASKIP),
            text(8, 1, 18, "Arrival date  .  :"),
            named("ARRIVAL", 8, 20, 10, Attr.ASKIP),
            text(8, 39, 18, "Departure date   :"),
            named("DEPART", 8, 58, 10, Attr.ASKIP),
            text(9, 1, 18, "Guests  . . . .  :"),
            named("GUESTS", 9, 20, 1, Attr.ASKIP),
            text(9, 39, 18, "Nights  . . . .  :"),
            named("NIGHTS", 9, 58, 2, Attr.ASKIP),
            text(10, 1, 18, "Status  . . . .  :"),
            named("RSTATUS", 10, 20, 11, Attr.ASKIP),
            text(12, 1, 18, "Room number . .  :"),
            named("ROOM", 12, 20, 3, Attr.UNPROT_FSET),
            text(12, 24, 1, ""),
            text(14, 1, 30, "Clean free rooms of this type:"),
            named("FREE", 15, 1, 79, Attr.ASKIP),
            named("MSGLINE", 23, 1, 79, Attr.ASKIP_BRT),
            text(24, 1, 13, "Enter=Display"),
            text(24, 16, 7, "F3=Menu"),
            text(24, 25, 12, "F10=Check in"),
            text(24, 39, 9, "F12=Clear")));

    private final List<FieldDef> fields;

    private ScreenMap(List<FieldDef> fields) {
        this.fields = fields;
    }

    List<FieldDef> fields() {
        return fields;
    }

    private static FieldDef text(int row, int col, int length, String initial) {
        return new FieldDef(null, row, col, length, Attr.ASKIP, initial);
    }

    private static FieldDef named(String name, int row, int col, int length, Attr attr) {
        return new FieldDef(name, row, col, length, attr, "");
    }
}
