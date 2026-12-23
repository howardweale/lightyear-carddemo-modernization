package inn;

/** Program BIVO06: guest maintenance F06, screen BI06A. */
final class GuestMaintenance extends Program {
    private static final int SLOT_GST = 1;

    /** The guest fields of the screen, GM-GUEST, in screen order. */
    private static final String[] FIELDS = {"GLAST", "GFIRST", "ADDR1", "ADDR2", "CITY", "POSTAL",
        "COUNTRY", "PHONE", "EMAIL", "LOYALTY"};
    private static final int LAST = 0;
    private static final int FIRST = 1;
    private static final int ADDR1 = 2;
    private static final int ADDR2 = 3;
    private static final int CITY = 4;
    private static final int POSTAL = 5;
    private static final int COUNTRY = 6;
    private static final int PHONE = 7;
    private static final int EMAIL = 8;
    private static final int LOYALTY = 9;

    /** GM-MODE: what the screen shows and which inputs it opens. */
    private enum Mode {
        EMPTY, SHOWN, EDIT, ADD
    }

    /** WS-GUEST-INPUT, kept in CA-INPUT. */
    private static final class Input {
        String action = " ";
        String guestNo = Cobol.spaces(6);
        /** GM-GUEST, each value padded to the length of its field. */
        final String[] guest = blankGuest();
        String open = "";
        String total = "";
        Mode mode = Mode.EMPTY;
        int shownGuestNo;
        /** The guest fields as read, to tell a change from none. */
        String readGuest = "";
    }

    private static String[] blankGuest() {
        String[] values = new String[FIELDS.length];
        for (int i = 0; i < FIELDS.length; i++) {
            values[i] = Cobol.spaces(ScreenMap.BI06A.field(FIELDS[i]).length);
        }
        return values;
    }

    private Input gm = new Input();
    /** The map field in error, or null. */
    private String error;

    private int guestNo;
    private int openCount;
    private int totalCount;
    private Rec.Gst gst;

    GuestMaintenance(Task task, CommArea commArea) {
        super(task, commArea, "06");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            setContext("BI06A");
            clearScreen();
        } else {
            if (ca.input instanceof Input kept) {
                gm = kept;
            }
            setContext("BI06A");
            boolean confirming = confirming();
            switch (aid) {
                case "ENTER":
                    if (confirming) {
                        rejectKey();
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
                        confirmUpdate();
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
                    rejectKey();
                    break;
            }
        }
        endTask();
    }

    private boolean confirming() {
        return ca.state == CommArea.CONFIRM || ca.state == CommArea.DELETE;
    }

    private void clearScreen() {
        gm = new Input();
        ca.state = CommArea.ENTRY;
        ca.guestNo = 0;
        ca.initCounters();
        sendErase = true;
        sendScreen();
    }

    private void rejectKey() {
        show("BI002E");
        sendErase = true;
        sendScreen();
    }

    // Screen --------------------------------------------------------------------------------

    /** Names, address lines, city and email keep their case. Text starts in column one. */
    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI06A);
        if (map == null) {
            map = new MapData(ScreenMap.BI06A);
        }
        gm.action = Cobol.upper(map.clean("ACTION"));
        gm.guestNo = map.clean("GUESTNO");
        for (int i = 0; i < FIELDS.length; i++) {
            String value = map.clean(FIELDS[i]);
            if (i == POSTAL || i == COUNTRY || i == PHONE || i == LOYALTY) {
                value = Cobol.upper(value);
            }
            gm.guest[i] = Cobol.pad(Cobol.trim(value), value.length());
        }
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI06A);
        out.set("HDDATE", headerDate);
        out.set("ACTION", gm.action);
        out.set("GUESTNO", gm.guestNo);
        for (int i = 0; i < FIELDS.length; i++) {
            out.set(FIELDS[i], gm.guest[i]);
        }
        out.set("OPENBK", gm.open);
        out.set("TOTALBK", gm.total);
        boolean confirming = confirming();
        out.attribute(confirming ? Attr.ASKIP_FSET : Attr.UNPROT_FSET, "ACTION");
        out.attribute(confirming || gm.mode == Mode.ADD ? Attr.ASKIP_FSET : Attr.UNPROT_FSET,
                "GUESTNO");
        out.attribute(confirming || gm.mode == Mode.SHOWN ? Attr.ASKIP_FSET : Attr.UNPROT_FSET,
                FIELDS);
        if (error != null) {
            out.error(error);
        } else {
            out.cursor("ACTION");
        }
        out.set("MSGLINE", message);
        ca.input = gm;
        send(out);
    }

    private void refuse(String field, String id) {
        show(id);
        error = field;
    }

    // Enter ---------------------------------------------------------------------------------

    private void checkEntries() {
        receiveScreen();
        switch (gm.action.charAt(0)) {
            case 'A':
                checkAdd();
                break;
            case 'C':
                if (gm.mode == Mode.EDIT && Cobol.parseNumber(gm.guestNo) == gm.shownGuestNo) {
                    checkChange();
                } else {
                    showGuest();
                }
                break;
            case 'D':
            case 'I':
                showGuest();
                break;
            default:
                refuse("ACTION", "BI016E");
                break;
        }
        sendErase = false;
        sendScreen();
    }

    /** The number comes at F10, so the guest number stays blank. */
    private void checkAdd() {
        gm.mode = Mode.ADD;
        gm.guestNo = Cobol.spaces(6);
        gm.open = "";
        gm.total = "";
        gm.shownGuestNo = 0;
        ca.guestNo = 0;
        ca.initCounters();
        validateGuest();
        if (error == null) {
            ca.action = 'A';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    private void checkChange() {
        validateGuest();
        if (error != null) {
            return;
        }
        if (String.join("", gm.guest).equals(gm.readGuest)) {
            show("BI007I");
        } else {
            ca.action = 'C';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    /** I, C and D: the number, then the guest on file. */
    private void showGuest() {
        int number = Cobol.parseNumber(gm.guestNo);
        if (number == Cobol.NUMBER_EMPTY) {
            clearGuest();
            refuse("GUESTNO", "BI009E");
        } else if (number == Cobol.NUMBER_BAD) {
            clearGuest();
            refuse("GUESTNO", "BI025E");
        } else {
            guestNo = number;
            gst = region.gst.read(Cobol.digits(guestNo, 6));
            if (gst == null) {
                clearGuest();
                gm.guestNo = Cobol.digits(guestNo, 6);
                refuse("GUESTNO", "BI012E");
            } else {
                moveGuest();
                countReservations();
                decideShownGuest();
            }
        }
    }

    private void decideShownGuest() {
        switch (gm.action.charAt(0)) {
            case 'C':
                gm.mode = Mode.EDIT;
                show("BI615I");
                break;
            case 'D':
                gm.mode = Mode.SHOWN;
                testDeleteRules();
                if (error == null) {
                    ca.action = 'D';
                    ca.state = CommArea.DELETE;
                    show("BI018W");
                }
                break;
            default:
                gm.mode = Mode.SHOWN;
                show("BI615I");
                break;
        }
    }

    /** Open reservations first, then closed ones. */
    private void testDeleteRules() {
        if (openCount > 0) {
            refuse("GUESTNO", "BI613E");
        } else if (totalCount > 0) {
            refuse("GUESTNO", "BI614E");
        }
    }

    /** The guest just read onto the screen, with its counter for F10. */
    private void moveGuest() {
        gm.guestNo = Cobol.digits(guestNo, 6);
        gm.shownGuestNo = guestNo;
        ca.guestNo = guestNo;
        put(LAST, gst.last);
        put(FIRST, gst.first);
        put(ADDR1, gst.addr1);
        put(ADDR2, gst.addr2);
        put(CITY, gst.city);
        put(POSTAL, gst.postal);
        put(COUNTRY, gst.country);
        put(PHONE, gst.phone);
        put(EMAIL, gst.email);
        put(LOYALTY, String.valueOf(gst.loyalty));
        gm.readGuest = String.join("", gm.guest);
        keepGuestCounter();
    }

    private void put(int index, String value) {
        gm.guest[index] = Cobol.pad(value, gm.guest[index].length());
    }

    private void keepGuestCounter() {
        ca.counter(SLOT_GST, "BIGST", gm.guestNo, gst.changeCount);
        ca.counterUsed = 1;
    }

    /** Everything below the guest number goes blank. */
    private void clearGuest() {
        for (int i = 0; i < FIELDS.length; i++) {
            put(i, "");
        }
        gm.open = "";
        gm.total = "";
        gm.readGuest = "";
        gm.shownGuestNo = 0;
        ca.guestNo = 0;
        gm.mode = Mode.EMPTY;
        ca.initCounters();
    }

    /** The guest fields in screen order; the first error stops. */
    private void validateGuest() {
        String country = gm.guest[COUNTRY];
        if (Cobol.isBlank(gm.guest[LAST])) {
            refuse("GLAST", "BI009E");
        } else if (!isLetter(gm.guest[LAST].charAt(0))) {
            refuse("GLAST", "BI603E");
        } else if (Cobol.isBlank(gm.guest[FIRST])) {
            refuse("GFIRST", "BI009E");
        } else if (Cobol.isBlank(gm.guest[ADDR1])) {
            refuse("ADDR1", "BI009E");
        } else if (Cobol.isBlank(gm.guest[CITY])) {
            refuse("CITY", "BI009E");
        } else if (Cobol.isBlank(gm.guest[POSTAL])) {
            refuse("POSTAL", "BI009E");
        } else if (!isUpper(country.charAt(0)) || !isUpper(country.charAt(1))) {
            refuse("COUNTRY", "BI604E");
        } else if (!phoneGood(gm.guest[PHONE])) {
            refuse("PHONE", "BI605E");
        } else if (!emailGood(gm.guest[EMAIL])) {
            refuse("EMAIL", "BI606E");
        } else {
            if (gm.guest[LOYALTY].equals(" ")) {
                gm.guest[LOYALTY] = "N";
            }
            if ("NSG".indexOf(gm.guest[LOYALTY].charAt(0)) < 0) {
                refuse("LOYALTY", "BI607E");
            }
        }
    }

    private static boolean isUpper(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean isLetter(char c) {
        return isUpper(c) || c >= 'a' && c <= 'z';
    }

    private static boolean phoneGood(String phone) {
        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if ((c < '0' || c > '9') && " +-()".indexOf(c) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Optional; one @ after a character, no spaces, and a domain with a point inside. */
    private static boolean emailGood(String text) {
        String email = Cobol.trimRight(text);
        if (email.isEmpty()) {
            return true;
        }
        int at = email.indexOf('@');
        if (at < 1 || email.indexOf('@', at + 1) >= 0 || email.indexOf(' ') >= 0
                || at == email.length() - 1) {
            return false;
        }
        String domain = email.substring(at + 1);
        return !domain.startsWith(".") && !domain.endsWith(".") && domain.indexOf('.') >= 0;
    }

    /** Open means booked or checked in; the total counts every status. */
    private void countReservations() {
        openCount = 0;
        totalCount = 0;
        Ksds.Browse<Rec.Rsv> browse = region.rsvByGuest.startBrowse(Cobol.digits(guestNo, 6));
        Rec.Rsv rsv = browse == null ? null : browse.next();
        while (rsv != null && rsv.guest == guestNo) {
            totalCount++;
            if (rsv.open()) {
                openCount++;
            }
            rsv = browse.next();
        }
        showCounts();
    }

    private void showCounts() {
        gm.open = Cobol.edit("ZZ9", openCount);
        gm.total = Cobol.edit("ZZ9", totalCount);
    }

    // F10 -----------------------------------------------------------------------------------

    private void confirmUpdate() {
        if (ctl.auditRunning()) {
            show("BI004E");
        } else {
            char savedState = ca.state;
            ca.state = CommArea.ENTRY;
            switch (ca.action) {
                case 'A':
                    applyAdd(savedState);
                    break;
                case 'C':
                    applyChange();
                    break;
                default:
                    applyDelete();
                    break;
            }
        }
        sendErase = false;
        sendScreen();
    }

    /** The number comes from the control record, rewritten in the same unit of work. */
    private void applyAdd(char savedState) {
        lockControl();
        if (ctl.auditRunning()) {
            work.rollback();
            ca.state = savedState;
            show("BI004E");
            return;
        }
        guestNo = ctl.nextGuestNo;
        gst = new Rec.Gst();
        moveGuestFields();
        if (!work.write(region.gst, gst)) {
            fileFailure("APPLY-ADD", "WRITE BIGST", "BIGST", gst.key(), RESP_DUPREC, 150);
        }
        ctl.nextGuestNo = Cobol.fitInt(ctl.nextGuestNo + 1L, 6);
        ctl.changeCount = Cobol.nextCount(ctl.changeCount);
        work.rewrite(region.ctl, ctl);
        auditAndCommit('A');
        moveSavedGuest();
        openCount = 0;
        totalCount = 0;
        showCounts();
        showGuestMessage("BI609I");
    }

    private void applyChange() {
        if (lockCurrentGuest()) {
            moveGuestFields();
            gst.changeCount = Cobol.nextCount(gst.changeCount);
            work.rewrite(region.gst, gst);
            auditAndCommit('C');
            moveSavedGuest();
            showGuestMessage("BI610I");
        }
    }

    private void applyDelete() {
        if (lockCurrentGuest()) {
            countReservations();
            testDeleteRules();
            if (error == null) {
                work.delete(region.gst, gst.key());
                auditAndCommit('D');
                clearGuest();
                showGuestMessage("BI612I");
            } else {
                work.rollback();
            }
        }
    }

    private void auditAndCommit(char action) {
        audit(action, "GST", Cobol.digits(guestNo, 6));
        work.commit();
    }

    /** False when the guest is gone (BI010E) or changed (BI005E with the current data). */
    private boolean lockCurrentGuest() {
        guestNo = ca.guestNo;
        int seen = ca.counterValue[SLOT_GST];
        gst = work.readForUpdate(region.gst, Cobol.digits(guestNo, 6));
        if (gst == null) {
            work.rollback();
            clearGuest();
            refuse("GUESTNO", "BI010E");
            return false;
        }
        if (gst.changeCount != seen) {
            work.rollback();
            moveGuest();
            countReservations();
            gm.mode = ca.action == 'C' ? Mode.EDIT : Mode.SHOWN;
            show("BI005E");
            return false;
        }
        return true;
    }

    /** After A or C: the saved guest stays open for a change. */
    private void moveSavedGuest() {
        gm.guestNo = Cobol.digits(guestNo, 6);
        gm.shownGuestNo = guestNo;
        ca.guestNo = guestNo;
        gm.readGuest = String.join("", gm.guest);
        keepGuestCounter();
        gm.mode = Mode.EDIT;
    }

    /** The screen fields into the record; the counter stays. */
    private void moveGuestFields() {
        gst.number = guestNo;
        gst.last = gm.guest[LAST];
        gst.first = gm.guest[FIRST];
        gst.addr1 = gm.guest[ADDR1];
        gst.addr2 = gm.guest[ADDR2];
        gst.city = gm.guest[CITY];
        gst.postal = gm.guest[POSTAL];
        gst.country = gm.guest[COUNTRY];
        gst.phone = gm.guest[PHONE];
        gst.email = gm.guest[EMAIL];
        gst.loyalty = gm.guest[LOYALTY].charAt(0);
    }

    private void showGuestMessage(String id) {
        gm.guestNo = Cobol.digits(guestNo, 6);
        show(id, gm.guestNo);
    }
}
