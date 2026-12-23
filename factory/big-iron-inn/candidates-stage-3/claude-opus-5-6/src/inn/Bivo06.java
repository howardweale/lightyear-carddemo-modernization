package inn;

import java.util.Arrays;

/** BIVO06, guest maintenance F06. */
final class Bivo06 extends Prog {
    private static final int SLOT_GST = 1;

    /** The fields of GM-GUEST by their map names and lengths. */
    private static final String[] FIELDS = {
        "GLAST", "GFIRST", "ADDR1", "ADDR2", "CITY", "POSTAL", "COUNTRY", "PHONE", "EMAIL", "LOYALTY"};
    private static final int[] LENGTHS = {25, 20, 30, 30, 20, 10, 2, 16, 40, 1};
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

    /** WS-GUEST-INPUT. */
    private static final class Input {
        String action = " ";
        String guestno = Cob.spaces(6);
        String[] guest = blankGuest();
        String open = "";
        String total = "";
        /** Space empty, S shown, E edit, A add. */
        char mode = ' ';
        int shownGuestno;
        String[] readGuest = blankGuest();
    }

    private static String[] blankGuest() {
        String[] g = new String[LENGTHS.length];
        for (int i = 0; i < g.length; i++) {
            g[i] = Cob.spaces(LENGTHS[i]);
        }
        return g;
    }

    private Input in;
    /** The map name of the field in error, or null. */
    private String error;
    private Rec.Gst gst;
    private int guestNo;
    private int openCount;
    private int totalCount;

    Bivo06(Task task) {
        super(task, "BIVO06", "F06", "BI06A");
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
        boolean confirm = ca.state == 'C' || ca.state == 'D';
        String aid = task.aid;
        if (aid.equals("F3")) {
            ca.state = 'E';
            throw returnToMenu();
        } else if (aid.equals("F10")) {
            if (confirm) {
                confirmUpdate();
            } else {
                receiveScreen();
                msg("BI019E");
            }
            sendErase = false;
            sendScreen();
        } else if (aid.equals("F12")) {
            if (confirm) {
                ca.state = 'E';
                sendErase = false;
                sendScreen();
            } else {
                clearScreen();
            }
        } else if (aid.equals("ENTER") && !confirm) {
            checkEntries();
            sendErase = false;
            sendScreen();
        } else {
            msg("BI002E");
            sendErase = true;
            sendScreen();
        }
        throw endTask();
    }

    private void clearScreen() {
        in = new Input();
        ca.state = 'E';
        ca.guestNo = 0;
        ca.clearCounters();
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        SymMap m = receive(Maps.BI06A);
        in.action = cleanUpper(m.in("ACTION"));
        in.guestno = clean(m.in("GUESTNO"));
        for (int i = 0; i < FIELDS.length; i++) {
            String s = clean(m.in(FIELDS[i]));
            if (i == POSTAL || i == COUNTRY || i == PHONE || i == LOYALTY) {
                s = Cob.upper(s);
            }
            in.guest[i] = Cob.pad(Cob.ltrim(s), LENGTHS[i]);
        }
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI06A);
        m.put("HDDATE", dateText);
        m.put("ACTION", in.action);
        m.put("GUESTNO", in.guestno);
        m.put("OPENBK", in.open);
        m.put("TOTALBK", in.total);
        boolean confirm = ca.state == 'C' || ca.state == 'D';
        boolean numberOpen = !confirm && in.mode != 'A';
        boolean guestOpen = !confirm && in.mode != 'S';
        m.attr("ACTION", confirm ? Attr.ASKIP_FSET : Attr.UNPROT_FSET);
        m.attr("GUESTNO", numberOpen ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        for (int i = 0; i < FIELDS.length; i++) {
            m.put(FIELDS[i], in.guest[i]);
            m.attr(FIELDS[i], guestOpen ? Attr.UNPROT_FSET : Attr.ASKIP_FSET);
        }
        if (error == null) {
            m.cursor("ACTION");
        } else {
            m.attr(error, Attr.UNPROT_BRT_FSET).cursor(error);
        }
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    private void fail(String field, String id) {
        msg(id);
        error = field;
    }

    // Enter

    private void checkEntries() {
        receiveScreen();
        switch (in.action) {
            case "A":
                checkAdd();
                break;
            case "C":
                if (in.mode == 'E' && parseNumber(in.guestno) == Num.GOOD
                        && numValue == in.shownGuestno) {
                    checkChange();
                } else {
                    showGuest();
                }
                break;
            case "D":
            case "I":
                showGuest();
                break;
            default:
                fail("ACTION", "BI016E");
                break;
        }
    }

    private void checkAdd() {
        in.mode = 'A';
        in.guestno = Cob.spaces(6);
        in.open = "";
        in.total = "";
        in.shownGuestno = 0;
        ca.guestNo = 0;
        ca.clearCounters();
        validateGuest();
        if (error == null) {
            ca.action = 'A';
            ca.state = 'C';
            msg("BI017I");
        }
    }

    private void checkChange() {
        validateGuest();
        if (error != null) {
            return;
        }
        if (Arrays.equals(in.guest, in.readGuest)) {
            msg("BI007I");
        } else {
            ca.action = 'C';
            ca.state = 'C';
            msg("BI017I");
        }
    }

    private void showGuest() {
        switch (parseNumber(in.guestno)) {
            case EMPTY:
                clearGuest();
                fail("GUESTNO", "BI009E");
                break;
            case BAD:
                clearGuest();
                fail("GUESTNO", "BI025E");
                break;
            default:
                guestNo = numValue;
                gst = store.gst.read(Cob.num(guestNo, 6));
                if (gst == null) {
                    clearGuest();
                    in.guestno = Cob.num(guestNo, 6);
                    fail("GUESTNO", "BI012E");
                } else {
                    moveGuest();
                    countReservations();
                    decideShownGuest();
                }
                break;
        }
    }

    private void decideShownGuest() {
        if (in.action.equals("C")) {
            in.mode = 'E';
            msg("BI615I");
        } else if (in.action.equals("D")) {
            in.mode = 'S';
            testDeleteRules();
            if (error == null) {
                ca.action = 'D';
                ca.state = 'D';
                msg("BI018W");
            }
        } else {
            in.mode = 'S';
            msg("BI615I");
        }
    }

    private void testDeleteRules() {
        if (openCount > 0) {
            fail("GUESTNO", "BI613E");
        } else if (totalCount > 0) {
            fail("GUESTNO", "BI614E");
        }
    }

    private void moveGuest() {
        in.guestno = Cob.num(guestNo, 6);
        in.shownGuestno = guestNo;
        ca.guestNo = guestNo;
        in.guest = new String[] {
            gst.last, gst.first, gst.addr1, gst.addr2, gst.city, gst.postal, gst.country,
            gst.phone, gst.email, String.valueOf(gst.loyalty)};
        in.readGuest = in.guest.clone();
        keepGuestCounter();
    }

    private void keepGuestCounter() {
        ca.keepCounter(SLOT_GST, "BIGST", in.guestno, gst.count);
        ca.counterUsed = 1;
    }

    private void clearGuest() {
        in.guest = blankGuest();
        in.open = "";
        in.total = "";
        in.readGuest = blankGuest();
        in.shownGuestno = 0;
        ca.guestNo = 0;
        in.mode = ' ';
        ca.clearCounters();
    }

    /** The guest fields in screen order; the first error stops. */
    private void validateGuest() {
        String[] g = in.guest;
        String c = g[COUNTRY];
        if (Cob.blank(g[LAST])) {
            fail(FIELDS[LAST], "BI009E");
        } else if (!letter(g[LAST].charAt(0))) {
            fail(FIELDS[LAST], "BI603E");
        } else if (Cob.blank(g[FIRST])) {
            fail(FIELDS[FIRST], "BI009E");
        } else if (Cob.blank(g[ADDR1])) {
            fail(FIELDS[ADDR1], "BI009E");
        } else if (Cob.blank(g[CITY])) {
            fail(FIELDS[CITY], "BI009E");
        } else if (Cob.blank(g[POSTAL])) {
            fail(FIELDS[POSTAL], "BI009E");
        } else if (!upperLetter(c.charAt(0)) || !upperLetter(c.charAt(1))) {
            fail(FIELDS[COUNTRY], "BI604E");
        } else if (!phoneGood(g[PHONE])) {
            fail(FIELDS[PHONE], "BI605E");
        } else if (!emailGood(g[EMAIL])) {
            fail(FIELDS[EMAIL], "BI606E");
        } else {
            if (g[LOYALTY].equals(" ")) {
                g[LOYALTY] = "N";
            }
            if ("NSG".indexOf(g[LOYALTY].charAt(0)) < 0) {
                fail(FIELDS[LOYALTY], "BI607E");
            }
        }
    }

    private static boolean upperLetter(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean letter(char c) {
        return upperLetter(c) || c >= 'a' && c <= 'z';
    }

    private static boolean phoneGood(String s) {
        for (int i = 0; i < s.length(); i++) {
            if ("0123456789 +-()".indexOf(s.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Blank, or one @ inside, no spaces, and a domain with an inner point. */
    private static boolean emailGood(String text) {
        String s = Cob.rtrim(text);
        if (s.isEmpty()) {
            return true;
        }
        int at = s.indexOf('@');
        if (at < 1 || at != s.lastIndexOf('@') || at == s.length() - 1 || s.indexOf(' ') >= 0) {
            return false;
        }
        String domain = s.substring(at + 1);
        return !domain.startsWith(".") && !domain.endsWith(".") && domain.indexOf('.') >= 0;
    }

    private void countReservations() {
        openCount = 0;
        totalCount = 0;
        for (Rec.Rsv r : store.rsv.path(Store.P1).tailMap(Cob.num(guestNo, 6), true).values()) {
            if (r.guest != guestNo) {
                break;
            }
            totalCount++;
            if (r.open()) {
                openCount++;
            }
        }
        showCounts();
    }

    private void showCounts() {
        in.open = Cob.z9(openCount, 3);
        in.total = Cob.z9(totalCount, 3);
    }

    // F10

    private void confirmUpdate() {
        if (ctl.running()) {
            msg("BI004E");
            return;
        }
        ca.state = 'E';
        if (ca.action == 'A') {
            applyAdd();
        } else if (ca.action == 'C') {
            applyChange();
        } else {
            applyDelete();
        }
    }

    /** The audit state cannot have changed since readControl read it. */
    private void applyAdd() {
        lockControl("LOCK-CONTROL");
        guestNo = ctl.nextGuestno;
        gst = new Rec.Gst();
        moveGuestFields();
        write(store.gst, gst, "APPLY-ADD", "BIGST");
        ctl.nextGuestno = (ctl.nextGuestno + 1) % 1000000;
        ctl.count = Cob.nextCount(ctl.count);
        rewrite(store.ctl, ctl, "APPLY-ADD", "BICTL");
        writeAudit('A', "GST", Cob.num(guestNo, 6));
        commit();
        moveSavedGuest();
        openCount = 0;
        totalCount = 0;
        showCounts();
        guestMessage("BI609I");
    }

    private void applyChange() {
        if (!lockCurrentGuest()) {
            return;
        }
        moveGuestFields();
        gst.count = Cob.nextCount(gst.count);
        rewrite(store.gst, gst, "APPLY-CHANGE", "BIGST");
        writeAudit('C', "GST", Cob.num(guestNo, 6));
        commit();
        moveSavedGuest();
        guestMessage("BI610I");
    }

    private void applyDelete() {
        if (!lockCurrentGuest()) {
            return;
        }
        countReservations();
        testDeleteRules();
        if (error != null) {
            store.rollback();
            return;
        }
        String key = Cob.num(guestNo, 6);
        mark("APPLY-DELETE", "DELETE BIGST", "BIGST", key);
        store.gst.delete(key);
        writeAudit('D', "GST", key);
        commit();
        clearGuest();
        guestMessage("BI612I");
    }

    /** False after BI010E or BI005E. */
    private boolean lockCurrentGuest() {
        guestNo = ca.guestNo;
        int seen = ca.counter(SLOT_GST);
        String key = Cob.num(guestNo, 6);
        gst = store.gst.read(key);
        if (gst == null) {
            store.rollback();
            clearGuest();
            fail("GUESTNO", "BI010E");
            return false;
        }
        mark("LOCK-GUEST", "READ BIGST UPDATE", "BIGST", key);
        if (gst.count != seen) {
            store.rollback();
            moveGuest();
            countReservations();
            in.mode = ca.action == 'C' ? 'E' : 'S';
            msg("BI005E");
            return false;
        }
        return true;
    }

    private void moveSavedGuest() {
        in.guestno = Cob.num(guestNo, 6);
        in.shownGuestno = guestNo;
        ca.guestNo = guestNo;
        in.readGuest = in.guest.clone();
        keepGuestCounter();
        in.mode = 'E';
    }

    private void moveGuestFields() {
        String[] g = in.guest;
        gst.number = guestNo;
        gst.last = g[LAST];
        gst.first = g[FIRST];
        gst.addr1 = g[ADDR1];
        gst.addr2 = g[ADDR2];
        gst.city = g[CITY];
        gst.postal = g[POSTAL];
        gst.country = g[COUNTRY];
        gst.phone = g[PHONE];
        gst.email = g[EMAIL];
        gst.loyalty = g[LOYALTY].charAt(0);
    }

    private void guestMessage(String id) {
        in.guestno = Cob.num(guestNo, 6);
        msg(id, in.guestno);
    }
}
