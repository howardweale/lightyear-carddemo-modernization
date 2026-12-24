package inn;

/** The mapsets BIVM00 to BIVM08. */
final class Maps {
    static final MapDef BI00A = bi00a();
    static final MapDef BI01A = bi01a();
    static final MapDef BI02A = bi02a();
    static final MapDef BI03A = bi03a();
    static final MapDef BI04A = bi04a();
    static final MapDef BI05A = bi05a();
    static final MapDef BI06A = bi06a();
    static final MapDef BI07A = bi07a();
    static final MapDef BI07B = bi07b();
    static final MapDef BI08A = bi08a();

    private Maps() {
    }

    /** Row 1 of every screen: identifier, product, title and business date. */
    private static MapDef header(String name, String title, String dateName) {
        return new MapDef(name)
                .text(1, 1, name)
                .text(1, 8, "BIG IRON INN")
                .text(1, 22, title)
                .text(1, 64, "Date:")
                .out(dateName, 1, 70, 10);
    }

    private static MapDef bi00a() {
        return header("BI00A", "MAIN MENU", "HDDATE")
                .text(4, 9, "Type the number of a function and press Enter.")
                .text(6, 11, "1  Room availability")
                .text(7, 11, "2  Reservations: new, change, cancel, inquire")
                .text(8, 11, "3  Reservation list")
                .text(9, 11, "4  Check-in")
                .text(10, 11, "5  Folio and check-out")
                .text(11, 11, "6  Guest maintenance")
                .text(12, 11, "7  Rooms and room types")
                .text(13, 11, "8  Housekeeping sweep")
                .text(16, 9, "Selection . . .  :")
                .inIc("MENUSEL", 16, 28, 1)
                .stop(16, 30)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Select  F3=End session");
    }

    private static MapDef bi01a() {
        MapDef m = header("BI01A", "ROOM AVAILABILITY", "HDDATE")
                .text(4, 1, "Arrival date  .  :")
                .inIc("ARRIVAL", 4, 20, 10)
                .stop(4, 31)
                .text(4, 39, "Departure date   :")
                .in("DEPART", 4, 58, 10)
                .stop(4, 69)
                .text(5, 1, "Guests  . . . .  :")
                .in("GUESTS", 5, 20, 1)
                .stop(5, 22)
                .text(5, 39, "Nights  . . . .  :")
                .out("NIGHTS", 5, 58, 2)
                .text(7, 1, "S Type Description" + " ".repeat(20) + "Beds Max " + " ".repeat(5)
                        + "Rate  Free  Stay total");
        for (int i = 1; i <= 10; i++) {
            String n = Cob.num(i, 2);
            int r = 7 + i;
            m.in("SEL" + n, r, 1, 1)
                    .out("TYP" + n, r, 3, 3)
                    .out("DSC" + n, r, 8, 30)
                    .out("BED" + n, r, 40, 1)
                    .out("MAX" + n, r, 45, 1)
                    .out("RAT" + n, r, 48, 9)
                    .out("FRE" + n, r, 59, 3)
                    .out("TOT" + n, r, 65, 10);
        }
        return m.msg("MSGLINE")
                .text(24, 1, "Enter=Search  F3=Menu  F6=Book selected type  F12=Clear");
    }

    private static MapDef bi02a() {
        return header("BI02A", "RESERVATION", "HDDATE")
                .text(4, 1, "Action  . . . .  :")
                .inIc("ACTION", 4, 20, 1)
                .stop(4, 22)
                .text(4, 24, "N=New  C=Change  X=Cancel  I=Inquire")
                .text(5, 1, "Reservation no.  :")
                .in("RESNO", 5, 20, 7)
                .stop(5, 28)
                .text(7, 1, "Guest number  .  :")
                .in("GUESTNO", 7, 20, 6)
                .stop(7, 27)
                .out("GNAME", 7, 29, 46)
                .text(8, 1, "Loyalty level .  :")
                .out("LOYALTY", 8, 20, 6)
                .text(9, 1, "Room type . . .  :")
                .in("RTYPE", 9, 20, 3)
                .stop(9, 24)
                .out("TDESC", 9, 29, 30)
                .text(10, 1, "Arrival date  .  :")
                .in("ARRIVAL", 10, 20, 10)
                .stop(10, 31)
                .text(10, 39, "Departure date   :")
                .in("DEPART", 10, 58, 10)
                .stop(10, 69)
                .text(11, 1, "Guests  . . . .  :")
                .in("GUESTS", 11, 20, 1)
                .stop(11, 22)
                .text(11, 39, "Nights  . . . .  :")
                .out("NIGHTS", 11, 58, 2)
                .text(12, 1, "Deposit . . . .  :")
                .in("DEPOSIT", 12, 20, 10)
                .stop(12, 31)
                .text(14, 1, "Status  . . . .  :")
                .out("RSTATUS", 14, 20, 11)
                .text(14, 39, "Assigned room .  :")
                .out("ROOM", 14, 58, 3)
                .text(15, 1, "Rate per night   :")
                .out("RATE", 15, 20, 9)
                .text(15, 39, "Discount  . . .  :")
                .out("DISC", 15, 58, 3)
                .text(16, 1, "Estimated stay   :")
                .out("ESTIMAT", 16, 20, 10)
                .text(16, 39, "Of which tax  .  :")
                .out("ESTTAX", 16, 58, 10)
                .text(17, 1, "Folio balance .  :")
                .out("BALANCE", 17, 20, 11)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Check  F3=Menu  F10=Confirm  F12=Back");
    }

    private static MapDef bi03a() {
        MapDef m = header("BI03A", "RESERVATION LIST", "HDDATE")
                .text(4, 1, "Guest number  .  :")
                .inIc("GUESTNO", 4, 20, 6)
                .stop(4, 27)
                .out("GNAME", 4, 29, 46)
                .text(5, 1, "Arrival date  .  :")
                .in("ARRIVAL", 5, 20, 10)
                .stop(5, 31)
                .text(5, 39, "Status filter .  :")
                .in("STATUS", 5, 58, 1)
                .stop(5, 60)
                .text(7, 1, "S Res no")
                .text(7, 11, "Guest")
                .text(7, 34, "Type Arrival")
                .text(7, 50, "Departure")
                .text(7, 61, "G Room Status");
        for (int i = 1; i <= 12; i++) {
            String n = Cob.num(i, 2);
            int r = 7 + i;
            m.in("SEL" + n, r, 1, 1)
                    .out("RES" + n, r, 3, 7)
                    .out("NAM" + n, r, 11, 22)
                    .out("TYP" + n, r, 34, 3)
                    .out("ARR" + n, r, 39, 10)
                    .out("DEP" + n, r, 50, 10)
                    .out("GST" + n, r, 61, 1)
                    .out("ROM" + n, r, 63, 3)
                    .out("STA" + n, r, 68, 11);
        }
        return m.out("PAGENO", 21, 1, 8)
                .out("MORE", 21, 59, 20)
                .msg("MSGLINE")
                .text(24, 1, "Enter=List")
                .text(24, 13, "F3=Menu")
                .text(24, 22, "F7=Back")
                .text(24, 31, "F8=Forward")
                .text(24, 43, "F12=Clear");
    }

    private static MapDef bi04a() {
        return header("BI04A", "CHECK-IN", "HDDATE")
                .text(4, 1, "Reservation no.  :")
                .inIc("RESNO", 4, 20, 7)
                .stop(4, 28)
                .text(6, 1, "Guest . . . . .  :")
                .out("GNAME", 6, 20, 46)
                .text(7, 1, "Room type . . .  :")
                .out("RTYPE", 7, 20, 3)
                .out("TDESC", 7, 29, 30)
                .text(8, 1, "Arrival date  .  :")
                .out("ARRIVAL", 8, 20, 10)
                .text(8, 39, "Departure date   :")
                .out("DEPART", 8, 58, 10)
                .text(9, 1, "Guests  . . . .  :")
                .out("GUESTS", 9, 20, 1)
                .text(9, 39, "Nights  . . . .  :")
                .out("NIGHTS", 9, 58, 2)
                .text(10, 1, "Status  . . . .  :")
                .out("RSTATUS", 10, 20, 11)
                .text(12, 1, "Room number . .  :")
                .in("ROOM", 12, 20, 3)
                .stop(12, 24)
                .text(14, 1, "Clean free rooms of this type:")
                .out("FREE", 15, 1, 79)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Display")
                .text(24, 16, "F3=Menu")
                .text(24, 25, "F10=Check in")
                .text(24, 39, "F12=Clear");
    }

    private static MapDef bi05a() {
        MapDef m = header("BI05A", "FOLIO AND CHECK-OUT", "HDDATE")
                .text(4, 1, "Reservation no.  :")
                .inIc("RESNO", 4, 20, 7)
                .stop(4, 28)
                .text(4, 39, "Room  . . . . .  :")
                .out("ROOM", 4, 58, 3)
                .text(5, 1, "Guest . . . . .  :")
                .out("GNAME", 5, 20, 46)
                .text(6, 1, "Arrival date  .  :")
                .out("ARRIVAL", 6, 20, 10)
                .text(6, 39, "Departure date   :")
                .out("DEPART", 6, 58, 10)
                .text(7, 1, "Status  . . . .  :")
                .out("RSTATUS", 7, 20, 11)
                .text(7, 39, "Nights posted .  :")
                .out("POSTED", 7, 58, 2)
                .text(9, 1, "Seq")
                .text(9, 6, "Date")
                .text(9, 17, "Code")
                .text(9, 23, "Description")
                .text(9, 59, "Amount")
                .text(9, 74, "Tax");
        for (int i = 1; i <= 8; i++) {
            String n = Cob.num(i, 2);
            int r = 9 + i;
            m.out("SEQ" + n, r, 1, 3)
                    .out("DAT" + n, r, 6, 10)
                    .out("COD" + n, r, 17, 4)
                    .out("DSC" + n, r, 23, 30)
                    .out("AMT" + n, r, 55, 11)
                    .out("TAX" + n, r, 68, 11);
        }
        return m.text(18, 1, "Charges . . . .  :")
                .out("CHARGES", 18, 20, 13)
                .text(18, 39, "Tax . . . . . .  :")
                .out("TAXTOT", 18, 58, 13)
                .text(19, 1, "Payments  . . .  :")
                .out("PAYMNTS", 19, 20, 13)
                .text(19, 39, "Balance . . . .  :")
                .out("BALANCE", 19, 58, 13)
                .text(21, 1, "Post charge code :")
                .in("PCODE", 21, 20, 4)
                .text(21, 25, " Amount:")
                .in("PAMOUNT", 21, 34, 10)
                .text(21, 45, " Text:")
                .in("PTEXT", 21, 52, 28)
                .text(22, 1, "Pay method  . .  :")
                .in("PAYMETH", 22, 20, 2)
                .stop(22, 23)
                .text(22, 26, "Amount:")
                .in("PAYAMT", 22, 34, 11)
                .stop(22, 46)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Display")
                .text(24, 16, "F3=Menu")
                .text(24, 25, "F6=Post")
                .text(24, 34, "F7=Back")
                .text(24, 43, "F8=Fwd")
                .text(24, 51, "F10=Check out")
                .text(24, 66, "F12=Clear");
    }

    private static MapDef bi06a() {
        return header("BI06A", "GUEST MAINTENANCE", "HDDATE")
                .text(4, 1, "Action  . . . .  :")
                .inIc("ACTION", 4, 20, 1)
                .stop(4, 22)
                .text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire")
                .text(5, 1, "Guest number  .  :")
                .in("GUESTNO", 5, 20, 6)
                .stop(5, 27)
                .text(7, 1, "Last name . . .  :")
                .in("GLAST", 7, 20, 25)
                .stop(7, 46)
                .text(8, 1, "First name  . .  :")
                .in("GFIRST", 8, 20, 20)
                .stop(8, 41)
                .text(9, 1, "Address line 1   :")
                .in("ADDR1", 9, 20, 30)
                .stop(9, 51)
                .text(10, 1, "Address line 2   :")
                .in("ADDR2", 10, 20, 30)
                .stop(10, 51)
                .text(11, 1, "City  . . . . .  :")
                .in("CITY", 11, 20, 20)
                .stop(11, 41)
                .text(11, 44, "Postal code . .  :")
                .in("POSTAL", 11, 63, 10)
                .stop(11, 74)
                .text(12, 1, "Country . . . .  :")
                .in("COUNTRY", 12, 20, 2)
                .stop(12, 23)
                .text(13, 1, "Phone . . . . .  :")
                .in("PHONE", 13, 20, 16)
                .stop(13, 37)
                .text(14, 1, "Email . . . . .  :")
                .in("EMAIL", 14, 20, 40)
                .stop(14, 61)
                .text(15, 1, "Loyalty level .  :")
                .in("LOYALTY", 15, 20, 1)
                .stop(15, 22)
                .text(15, 24, "N=None  S=Silver  G=Gold")
                .text(17, 1, "Open bookings .  :")
                .out("OPENBK", 17, 20, 3)
                .text(17, 39, "Total bookings   :")
                .out("TOTALBK", 17, 58, 3)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Check")
                .text(24, 14, "F3=Menu")
                .text(24, 23, "F10=Confirm")
                .text(24, 36, "F12=Back");
    }

    private static MapDef bi07a() {
        return header("BI07A", "ROOM MAINTENANCE", "ADATE")
                .text(4, 1, "Action  . . . .  :")
                .inIc("AACTION", 4, 20, 1)
                .stop(4, 22)
                .text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire")
                .text(5, 1, "Room number . .  :")
                .in("AROOMNO", 5, 20, 3)
                .stop(5, 24)
                .text(7, 1, "Room type . . .  :")
                .in("ATYPE", 7, 20, 3)
                .stop(7, 24)
                .out("ATDESC", 7, 29, 30)
                .text(8, 1, "Floor . . . . .  :")
                .out("AFLOOR", 8, 20, 1)
                .text(9, 1, "Status  . . . .  :")
                .in("ASTATUS", 9, 20, 1)
                .stop(9, 22)
                .text(9, 24, "S=In service  O=Out of service")
                .text(10, 1, "Housekeeping  .  :")
                .in("AHKEEP", 10, 20, 1)
                .stop(10, 22)
                .text(10, 24, "C=Clean  D=Dirty")
                .text(11, 1, "Occupied by . .  :")
                .out("AOCCUP", 11, 20, 7)
                .msg("AMSG")
                .text(24, 1, "Enter=Check")
                .text(24, 14, "F3=Menu")
                .text(24, 23, "F4=Room types")
                .text(24, 38, "F10=Confirm")
                .text(24, 51, "F12=Back");
    }

    private static MapDef bi07b() {
        return header("BI07B", "ROOM TYPE MAINTENANCE", "BDATE")
                .text(4, 1, "Action  . . . .  :")
                .inIc("BACTION", 4, 20, 1)
                .stop(4, 22)
                .text(4, 24, "A=Add  C=Change  D=Delete  I=Inquire")
                .text(5, 1, "Room type . . .  :")
                .in("BCODE", 5, 20, 3)
                .stop(5, 24)
                .text(7, 1, "Description . .  :")
                .in("BDESC", 7, 20, 30)
                .stop(7, 51)
                .text(8, 1, "Beds  . . . . .  :")
                .in("BBEDS", 8, 20, 1)
                .stop(8, 22)
                .text(9, 1, "Max occupancy .  :")
                .in("BMAXOCC", 9, 20, 1)
                .stop(9, 22)
                .text(10, 1, "Nightly rate  .  :")
                .in("BRATE", 10, 20, 9)
                .stop(10, 30)
                .text(12, 1, "Rooms . . . . .  :")
                .out("BROOMS", 12, 20, 3)
                .text(12, 39, "In service  . .  :")
                .out("BINSERV", 12, 58, 3)
                .msg("BMSG")
                .text(24, 1, "Enter=Check")
                .text(24, 14, "F3=Menu")
                .text(24, 23, "F4=Rooms")
                .text(24, 33, "F10=Confirm")
                .text(24, 46, "F12=Back");
    }

    private static MapDef bi08a() {
        MapDef m = header("BI08A", "HOUSEKEEPING SWEEP", "HDDATE")
                .text(4, 1, "Scope . . . . .  :")
                .inIc("SCOPE", 4, 20, 1)
                .stop(4, 22)
                .text(4, 24, "A=All floors  1-9=One floor")
                .text(6, 1, "Floor")
                .text(6, 8, "Rooms")
                .text(6, 15, "Cleaned")
                .text(6, 24, "To service")
                .text(6, 36, "Out of service")
                .text(6, 52, "State");
        for (int i = 1; i <= 9; i++) {
            String n = Cob.num(i, 2);
            int r = 6 + i;
            m.out("FLR" + n, r, 3, 1)
                    .out("RMS" + n, r, 9, 3)
                    .out("CLN" + n, r, 17, 3)
                    .out("SRV" + n, r, 28, 3)
                    .out("SKP" + n, r, 42, 3)
                    .out("STA" + n, r, 56, 11);
        }
        return m.text(17, 1, "Total")
                .out("TROOMS", 17, 9, 3)
                .out("TCLEAN", 17, 17, 3)
                .out("TSERV", 17, 28, 3)
                .out("TSKIP", 17, 42, 3)
                .text(19, 1, "Progress  . . .  :")
                .out("BAR", 19, 20, 50)
                .out("PCT", 19, 72, 4)
                .msg("MSGLINE")
                .text(24, 1, "Enter=Start")
                .text(24, 14, "F3=Menu");
    }
}
