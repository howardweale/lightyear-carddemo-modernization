package inn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The physical BMS maps of mapsets BIVM00 to BIVM08. Rows and columns are those of POS, the attribute byte. */
final class ScreenMap {
    /** One DFHMDF. */
    static final class Field {
        /** Null for a field without a name. */
        final String name;
        final int position;
        final int length;
        final char attribute;
        final String initial;

        Field(String name, int row, int col, int length, char attribute, String initial) {
            this.name = name;
            this.position = (row - 1) * Terminal.COLUMNS + col - 1;
            this.length = length;
            this.attribute = attribute;
            this.initial = initial;
        }
    }

    final String name;
    final List<Field> fields = new ArrayList<>();
    private final Map<String, Field> named = new HashMap<>();
    /** The field with IC. */
    private String initialCursor;

    private ScreenMap(String name, String title) {
        this.name = name;
        text(1, 1, name);
        text(1, 8, "BIG IRON INN");
        text(1, 22, title);
        text(1, 64, "Date:");
    }

    Field field(String fieldName) {
        Field f = named.get(fieldName);
        if (f == null) {
            throw new IllegalArgumentException("no field " + fieldName + " in map " + name);
        }
        return f;
    }

    Field initialCursorField() {
        return initialCursor == null ? null : named.get(initialCursor);
    }

    private void text(int row, int col, String initial) {
        fields.add(new Field(null, row, col, initial.length(), Attr.ASKIP, initial));
    }

    /** The one-byte field that ends an input field. */
    private void stop(int row, int col) {
        fields.add(new Field(null, row, col, 1, Attr.ASKIP, ""));
    }

    private void add(Field f) {
        fields.add(f);
        named.put(f.name, f);
    }

    /** Autoskip output field. */
    private void out(String fieldName, int row, int col, int length) {
        add(new Field(fieldName, row, col, length, Attr.ASKIP, ""));
    }

    /** Unprotected input field with FSET. */
    private void in(String fieldName, int row, int col, int length) {
        add(new Field(fieldName, row, col, length, Attr.UNPROT_FSET, ""));
    }

    private void messageLine(String fieldName) {
        add(new Field(fieldName, 23, 1, 79, Attr.ASKIP_BRT, ""));
    }

    // The maps ------------------------------------------------------------------------------

    static final ScreenMap BI00A = bi00a();
    static final ScreenMap BI01A = bi01a();
    static final ScreenMap BI02A = bi02a();
    static final ScreenMap BI03A = bi03a();
    static final ScreenMap BI04A = bi04a();
    static final ScreenMap BI05A = bi05a();
    static final ScreenMap BI06A = bi06a();
    static final ScreenMap BI07A = bi07a();
    static final ScreenMap BI07B = bi07b();
    static final ScreenMap BI08A = bi08a();

    private static ScreenMap bi00a() {
        ScreenMap m = new ScreenMap("BI00A", "MAIN MENU");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 9, "Type the number of a function and press Enter.");
        m.text(6, 11, "1  Room availability");
        m.text(7, 11, "2  Reservations: new, change, cancel, inquire");
        m.text(8, 11, "3  Reservation list");
        m.text(9, 11, "4  Check-in");
        m.text(10, 11, "5  Folio and check-out");
        m.text(11, 11, "6  Guest maintenance");
        m.text(12, 11, "7  Rooms and room types");
        m.text(13, 11, "8  Housekeeping sweep");
        m.text(16, 9, "Selection . . .  :");
        m.in("MENUSEL", 16, 28, 1);
        m.initialCursor = "MENUSEL";
        m.stop(16, 30);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Select  F3=End session");
        return m;
    }

    private static ScreenMap bi01a() {
        ScreenMap m = new ScreenMap("BI01A", "ROOM AVAILABILITY");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Arrival date  .  :");
        m.in("ARRIVAL", 4, 20, 10);
        m.initialCursor = "ARRIVAL";
        m.stop(4, 31);
        m.text(4, 39, "Departure date   :");
        m.in("DEPART", 4, 58, 10);
        m.stop(4, 69);
        m.text(5, 1, "Guests  . . . .  :");
        m.in("GUESTS", 5, 20, 1);
        m.stop(5, 22);
        m.text(5, 39, "Nights  . . . .  :");
        m.out("NIGHTS", 5, 58, 2);
        m.text(7, 1, "S Type Description                    Beds Max "
                + "     Rate  Free  Stay total");
        for (int i = 1; i <= 10; i++) {
            int row = 7 + i;
            m.in("SEL" + i, row, 1, 1);
            m.out("TYP" + i, row, 3, 3);
            m.out("DSC" + i, row, 8, 30);
            m.out("BED" + i, row, 40, 1);
            m.out("MAX" + i, row, 45, 1);
            m.out("RAT" + i, row, 48, 9);
            m.out("FRE" + i, row, 59, 3);
            m.out("TOT" + i, row, 65, 10);
        }
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Search  F3=Menu  F6=Book selected type  F12=Clear");
        return m;
    }

    private static ScreenMap bi02a() {
        ScreenMap m = new ScreenMap("BI02A", "RESERVATION");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Action  . . . .  :");
        m.in("ACTION", 4, 20, 1);
        m.initialCursor = "ACTION";
        m.stop(4, 22);
        m.text(4, 24, "N=New  C=Change  X=Cancel  I=Inquire");
        m.text(5, 1, "Reservation no.  :");
        m.in("RESNO", 5, 20, 7);
        m.stop(5, 28);
        m.text(7, 1, "Guest number  .  :");
        m.in("GUESTNO", 7, 20, 6);
        m.stop(7, 27);
        m.out("GNAME", 7, 29, 46);
        m.text(8, 1, "Loyalty level .  :");
        m.out("LOYALTY", 8, 20, 6);
        m.text(9, 1, "Room type . . .  :");
        m.in("RTYPE", 9, 20, 3);
        m.stop(9, 24);
        m.out("TDESC", 9, 29, 30);
        m.text(10, 1, "Arrival date  .  :");
        m.in("ARRIVAL", 10, 20, 10);
        m.stop(10, 31);
        m.text(10, 39, "Departure date   :");
        m.in("DEPART", 10, 58, 10);
        m.stop(10, 69);
        m.text(11, 1, "Guests  . . . .  :");
        m.in("GUESTS", 11, 20, 1);
        m.stop(11, 22);
        m.text(11, 39, "Nights  . . . .  :");
        m.out("NIGHTS", 11, 58, 2);
        m.text(12, 1, "Deposit . . . .  :");
        m.in("DEPOSIT", 12, 20, 10);
        m.stop(12, 31);
        m.text(14, 1, "Status  . . . .  :");
        m.out("RSTATUS", 14, 20, 11);
        m.text(14, 39, "Assigned room .  :");
        m.out("ROOM", 14, 58, 3);
        m.text(15, 1, "Rate per night   :");
        m.out("RATE", 15, 20, 9);
        m.text(15, 39, "Discount  . . .  :");
        m.out("DISC", 15, 58, 3);
        m.text(16, 1, "Estimated stay   :");
        m.out("ESTIMAT", 16, 20, 10);
        m.text(16, 39, "Of which tax  .  :");
        m.out("ESTTAX", 16, 58, 10);
        m.text(17, 1, "Folio balance .  :");
        m.out("BALANCE", 17, 20, 11);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Check  F3=Menu  F10=Confirm  F12=Back");
        return m;
    }

    private static ScreenMap bi03a() {
        ScreenMap m = new ScreenMap("BI03A", "RESERVATION LIST");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Guest number  .  :");
        m.in("GUESTNO", 4, 20, 6);
        m.initialCursor = "GUESTNO";
        m.stop(4, 27);
        m.out("GNAME", 4, 29, 46);
        m.text(5, 1, "Arrival date  .  :");
        m.in("ARRIVAL", 5, 20, 10);
        m.stop(5, 31);
        m.text(5, 39, "Status filter .  :");
        m.in("STATUS", 5, 58, 1);
        m.stop(5, 60);
        m.text(7, 1, "S Res no");
        m.text(7, 11, "Guest");
        m.text(7, 34, "Type Arrival");
        m.text(7, 50, "Departure");
        m.text(7, 61, "G Room Status");
        for (int i = 1; i <= 12; i++) {
            int row = 7 + i;
            m.in("SEL" + i, row, 1, 1);
            m.out("RES" + i, row, 3, 7);
            m.out("NAM" + i, row, 11, 22);
            m.out("TYP" + i, row, 34, 3);
            m.out("ARR" + i, row, 39, 10);
            m.out("DEP" + i, row, 50, 10);
            m.out("GST" + i, row, 61, 1);
            m.out("ROM" + i, row, 63, 3);
            m.out("STA" + i, row, 68, 11);
        }
        m.out("PAGENO", 21, 1, 8);
        m.out("MORE", 21, 59, 20);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=List");
        m.text(24, 13, "F3=Menu");
        m.text(24, 22, "F7=Back");
        m.text(24, 31, "F8=Forward");
        m.text(24, 43, "F12=Clear");
        return m;
    }

    private static ScreenMap bi04a() {
        ScreenMap m = new ScreenMap("BI04A", "CHECK-IN");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Reservation no.  :");
        m.in("RESNO", 4, 20, 7);
        m.initialCursor = "RESNO";
        m.stop(4, 28);
        m.text(6, 1, "Guest . . . . .  :");
        m.out("GNAME", 6, 20, 46);
        m.text(7, 1, "Room type . . .  :");
        m.out("RTYPE", 7, 20, 3);
        m.out("TDESC", 7, 29, 30);
        m.text(8, 1, "Arrival date  .  :");
        m.out("ARRIVAL", 8, 20, 10);
        m.text(8, 39, "Departure date   :");
        m.out("DEPART", 8, 58, 10);
        m.text(9, 1, "Guests  . . . .  :");
        m.out("GUESTS", 9, 20, 1);
        m.text(9, 39, "Nights  . . . .  :");
        m.out("NIGHTS", 9, 58, 2);
        m.text(10, 1, "Status  . . . .  :");
        m.out("RSTATUS", 10, 20, 11);
        m.text(12, 1, "Room number . .  :");
        m.in("ROOM", 12, 20, 3);
        m.stop(12, 24);
        m.text(14, 1, "Clean free rooms of this type:");
        m.out("FREE", 15, 1, 79);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Display");
        m.text(24, 16, "F3=Menu");
        m.text(24, 25, "F10=Check in");
        m.text(24, 39, "F12=Clear");
        return m;
    }

    private static ScreenMap bi05a() {
        ScreenMap m = new ScreenMap("BI05A", "FOLIO AND CHECK-OUT");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Reservation no.  :");
        m.in("RESNO", 4, 20, 7);
        m.initialCursor = "RESNO";
        m.stop(4, 28);
        m.text(4, 39, "Room  . . . . .  :");
        m.out("ROOM", 4, 58, 3);
        m.text(5, 1, "Guest . . . . .  :");
        m.out("GNAME", 5, 20, 46);
        m.text(6, 1, "Arrival date  .  :");
        m.out("ARRIVAL", 6, 20, 10);
        m.text(6, 39, "Departure date   :");
        m.out("DEPART", 6, 58, 10);
        m.text(7, 1, "Status  . . . .  :");
        m.out("RSTATUS", 7, 20, 11);
        m.text(7, 39, "Nights posted .  :");
        m.out("POSTED", 7, 58, 2);
        m.text(9, 1, "Seq");
        m.text(9, 6, "Date");
        m.text(9, 17, "Code");
        m.text(9, 23, "Description");
        m.text(9, 59, "Amount");
        m.text(9, 74, "Tax");
        for (int i = 1; i <= 8; i++) {
            int row = 9 + i;
            m.out("SEQ" + i, row, 1, 3);
            m.out("DAT" + i, row, 6, 10);
            m.out("COD" + i, row, 17, 4);
            m.out("DSC" + i, row, 23, 30);
            m.out("AMT" + i, row, 55, 11);
            m.out("TAX" + i, row, 68, 11);
        }
        m.text(18, 1, "Charges . . . .  :");
        m.out("CHARGES", 18, 20, 13);
        m.text(18, 39, "Tax . . . . . .  :");
        m.out("TAXTOT", 18, 58, 13);
        m.text(19, 1, "Payments  . . .  :");
        m.out("PAYMNTS", 19, 20, 13);
        m.text(19, 39, "Balance . . . .  :");
        m.out("BALANCE", 19, 58, 13);
        m.text(21, 1, "Post charge code :");
        m.in("PCODE", 21, 20, 4);
        m.text(21, 25, " Amount:");
        m.in("PAMOUNT", 21, 34, 10);
        m.text(21, 45, " Text:");
        m.in("PTEXT", 21, 52, 28);
        m.text(22, 1, "Pay method  . .  :");
        m.in("PAYMETH", 22, 20, 2);
        m.stop(22, 23);
        m.text(22, 26, "Amount:");
        m.in("PAYAMT", 22, 34, 11);
        m.stop(22, 46);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Display");
        m.text(24, 16, "F3=Menu");
        m.text(24, 25, "F6=Post");
        m.text(24, 34, "F7=Back");
        m.text(24, 43, "F8=Fwd");
        m.text(24, 51, "F10=Check out");
        m.text(24, 66, "F12=Clear");
        return m;
    }

    private static ScreenMap bi06a() {
        ScreenMap m = new ScreenMap("BI06A", "GUEST MAINTENANCE");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Action  . . . .  :");
        m.in("ACTION", 4, 20, 1);
        m.initialCursor = "ACTION";
        m.stop(4, 22);
        m.text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire");
        m.text(5, 1, "Guest number  .  :");
        m.in("GUESTNO", 5, 20, 6);
        m.stop(5, 27);
        m.text(7, 1, "Last name . . .  :");
        m.in("GLAST", 7, 20, 25);
        m.stop(7, 46);
        m.text(8, 1, "First name  . .  :");
        m.in("GFIRST", 8, 20, 20);
        m.stop(8, 41);
        m.text(9, 1, "Address line 1   :");
        m.in("ADDR1", 9, 20, 30);
        m.stop(9, 51);
        m.text(10, 1, "Address line 2   :");
        m.in("ADDR2", 10, 20, 30);
        m.stop(10, 51);
        m.text(11, 1, "City  . . . . .  :");
        m.in("CITY", 11, 20, 20);
        m.stop(11, 41);
        m.text(11, 44, "Postal code . .  :");
        m.in("POSTAL", 11, 63, 10);
        m.stop(11, 74);
        m.text(12, 1, "Country . . . .  :");
        m.in("COUNTRY", 12, 20, 2);
        m.stop(12, 23);
        m.text(13, 1, "Phone . . . . .  :");
        m.in("PHONE", 13, 20, 16);
        m.stop(13, 37);
        m.text(14, 1, "Email . . . . .  :");
        m.in("EMAIL", 14, 20, 40);
        m.stop(14, 61);
        m.text(15, 1, "Loyalty level .  :");
        m.in("LOYALTY", 15, 20, 1);
        m.stop(15, 22);
        m.text(15, 24, "N=None  S=Silver  G=Gold");
        m.text(17, 1, "Open bookings .  :");
        m.out("OPENBK", 17, 20, 3);
        m.text(17, 39, "Total bookings   :");
        m.out("TOTALBK", 17, 58, 3);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Check");
        m.text(24, 14, "F3=Menu");
        m.text(24, 23, "F10=Confirm");
        m.text(24, 36, "F12=Back");
        return m;
    }

    private static ScreenMap bi07a() {
        ScreenMap m = new ScreenMap("BI07A", "ROOM MAINTENANCE");
        m.out("ADATE", 1, 70, 10);
        m.text(4, 1, "Action  . . . .  :");
        m.in("AACTION", 4, 20, 1);
        m.initialCursor = "AACTION";
        m.stop(4, 22);
        m.text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire");
        m.text(5, 1, "Room number . .  :");
        m.in("AROOMNO", 5, 20, 3);
        m.stop(5, 24);
        m.text(7, 1, "Room type . . .  :");
        m.in("ATYPE", 7, 20, 3);
        m.stop(7, 24);
        m.out("ATDESC", 7, 29, 30);
        m.text(8, 1, "Floor . . . . .  :");
        m.out("AFLOOR", 8, 20, 1);
        m.text(9, 1, "Status  . . . .  :");
        m.in("ASTATUS", 9, 20, 1);
        m.stop(9, 22);
        m.text(9, 24, "S=In service  O=Out of service");
        m.text(10, 1, "Housekeeping  .  :");
        m.in("AHKEEP", 10, 20, 1);
        m.stop(10, 22);
        m.text(10, 24, "C=Clean  D=Dirty");
        m.text(11, 1, "Occupied by . .  :");
        m.out("AOCCUP", 11, 20, 7);
        m.messageLine("AMSG");
        m.text(24, 1, "Enter=Check");
        m.text(24, 14, "F3=Menu");
        m.text(24, 23, "F4=Room types");
        m.text(24, 38, "F10=Confirm");
        m.text(24, 51, "F12=Back");
        return m;
    }

    private static ScreenMap bi07b() {
        ScreenMap m = new ScreenMap("BI07B", "ROOM TYPE MAINTENANCE");
        m.out("BDATE", 1, 70, 10);
        m.text(4, 1, "Action  . . . .  :");
        m.in("BACTION", 4, 20, 1);
        m.initialCursor = "BACTION";
        m.stop(4, 22);
        m.text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire");
        m.text(5, 1, "Room type . . .  :");
        m.in("BCODE", 5, 20, 3);
        m.stop(5, 24);
        m.text(7, 1, "Description . .  :");
        m.in("BDESC", 7, 20, 30);
        m.stop(7, 51);
        m.text(8, 1, "Beds  . . . . .  :");
        m.in("BBEDS", 8, 20, 1);
        m.stop(8, 22);
        m.text(9, 1, "Max occupancy .  :");
        m.in("BMAXOCC", 9, 20, 1);
        m.stop(9, 22);
        m.text(10, 1, "Nightly rate  .  :");
        m.in("BRATE", 10, 20, 9);
        m.stop(10, 30);
        m.text(12, 1, "Rooms . . . . .  :");
        m.out("BROOMS", 12, 20, 3);
        m.text(12, 39, "In service  . .  :");
        m.out("BINSERV", 12, 58, 3);
        m.messageLine("BMSG");
        m.text(24, 1, "Enter=Check");
        m.text(24, 14, "F3=Menu");
        m.text(24, 23, "F4=Rooms");
        m.text(24, 33, "F10=Confirm");
        m.text(24, 46, "F12=Back");
        return m;
    }

    private static ScreenMap bi08a() {
        ScreenMap m = new ScreenMap("BI08A", "HOUSEKEEPING SWEEP");
        m.out("HDDATE", 1, 70, 10);
        m.text(4, 1, "Scope . . . . .  :");
        m.in("SCOPE", 4, 20, 1);
        m.initialCursor = "SCOPE";
        m.stop(4, 22);
        m.text(4, 24, "A=All floors  1-9=One floor");
        m.text(6, 1, "Floor");
        m.text(6, 8, "Rooms");
        m.text(6, 15, "Cleaned");
        m.text(6, 24, "To service");
        m.text(6, 36, "Out of service");
        m.text(6, 52, "State");
        for (int i = 1; i <= 9; i++) {
            int row = 6 + i;
            m.out("FLR" + i, row, 3, 1);
            m.out("RMS" + i, row, 9, 3);
            m.out("CLN" + i, row, 17, 3);
            m.out("SRV" + i, row, 28, 3);
            m.out("SKP" + i, row, 42, 3);
            m.out("STA" + i, row, 56, 11);
        }
        m.text(17, 1, "Total");
        m.out("TROOMS", 17, 9, 3);
        m.out("TCLEAN", 17, 17, 3);
        m.out("TSERV", 17, 28, 3);
        m.out("TSKIP", 17, 42, 3);
        m.text(19, 1, "Progress  . . .  :");
        m.out("BAR", 19, 20, 50);
        m.out("PCT", 19, 72, 4);
        m.messageLine("MSGLINE");
        m.text(24, 1, "Enter=Start");
        m.text(24, 14, "F3=Menu");
        return m;
    }
}
