package inn;

import java.util.ArrayList;
import java.util.List;

/** Program BIVO03: reservation list F03, screen BI03A, with its page state in a TS queue. */
final class ReservationList extends Program {
    private static final int PAGE_SIZE = 12;

    /** WS-TS-RECORD, the one item of queue BIVQ plus the terminal. */
    private static final class Page {
        boolean byGuest;
        int guestNo;
        int arrival;
        String status = " ";
        String typedGuestNo = Cobol.spaces(6);
        String typedArrival = Cobol.spaces(10);
        String guestName = "";
        int pageNo;
        String firstKey = "";
        String lastKey = "";

        Page copy() {
            Page p = new Page();
            p.byGuest = byGuest;
            p.guestNo = guestNo;
            p.arrival = arrival;
            p.status = status;
            p.typedGuestNo = typedGuestNo;
            p.typedArrival = typedArrival;
            p.guestName = guestName;
            p.pageNo = pageNo;
            p.firstKey = firstKey;
            p.lastKey = lastKey;
            return p;
        }
    }

    /** One line in its screen format, with its path key. */
    private static final class Line {
        String resNo = "";
        String name = "";
        String type = "";
        String arrival = "";
        String depart = "";
        String guests = "";
        String room = "";
        String status = "";
        String key = "";
    }

    /** WS-LIST-INPUT, kept in CA-INPUT. */
    private static final class Input {
        String guestNo = Cobol.spaces(6);
        String arrival = Cobol.spaces(10);
        String status = " ";
        /** Selection column, lines 1 to 12. */
        final String[] sel = new String[PAGE_SIZE + 1];
        String listedGuestNo = Cobol.spaces(6);
        String listedArrival = Cobol.spaces(10);
        String listedStatus = " ";
        String guestName = "";
        int lineCount;
        final Line[] lines = new Line[PAGE_SIZE + 1];
        String page = "";
        String more = "";

        Input() {
            clearLines();
        }

        void clearLines() {
            page = "";
            more = "";
            for (int i = 1; i <= PAGE_SIZE; i++) {
                sel[i] = " ";
                lines[i] = null;
            }
            lineCount = 0;
        }
    }

    private Input in = new Input();
    private Page ts = new Page();
    private final String queueName;
    /** The map field in error, or null. */
    private String error;
    private final List<Line> fetched = new ArrayList<>();
    private Rec.Gst gst;

    ReservationList(Task task, CommArea commArea) {
        super(task, commArea, "03");
        queueName = "BIVQ" + terminal.id;
    }

    @Override
    void run() {
        readControl();
        if (freshSession()) {
            newCommArea();
            startList();
        } else if (ca.program.equals("BIVO02") && ca.returnFunction.equals(functionId)) {
            resumeList();
        } else if (!ca.program.equals(programId)) {
            startList();
        } else {
            if (ca.input instanceof Input kept) {
                in = kept;
            }
            context();
            switch (aid) {
                case "ENTER":
                    checkEntries();
                    break;
                case "F3":
                    returnToMenu();
                    break;
                case "F7":
                    pageBack();
                    break;
                case "F8":
                    pageForward();
                    break;
                case "F12":
                    clearScreen();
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

    private void context() {
        setContext("BI03A");
        ca.state = CommArea.ENTRY;
    }

    private void startList() {
        context();
        clearScreen();
    }

    /** F12 in F02: the page shown before S, read again from its first path key. */
    private void resumeList() {
        context();
        ca.returnFunction = "";
        ca.linkAction = ' ';
        ca.returnPage = 0;
        in = new Input();
        if (!readQueue()) {
            clearScreen();
            return;
        }
        in.guestNo = ts.typedGuestNo;
        in.listedGuestNo = ts.typedGuestNo;
        in.arrival = ts.typedArrival;
        in.listedArrival = ts.typedArrival;
        in.status = ts.status;
        in.listedStatus = ts.status;
        in.guestName = ts.guestName;
        fetchForward(ts.firstKey, true);
        if (fetched.isEmpty()) {
            listFirstPage();
        } else {
            showForwardPage();
            writeQueue();
        }
        sendErase = true;
        sendScreen();
    }

    private void returnToMenu() {
        deleteQueue();
        ca.input = null;
        ca.nextMsgId = "";
        ca.pagePath = "";
        ca.pageNo = 0;
        xctl("BIVO00");
    }

    private void clearScreen() {
        deleteQueue();
        in = new Input();
        ca.pageNo = 0;
        ca.resNo = 0;
        ca.pagePath = "";
        sendErase = true;
        sendScreen();
    }

    // Screen --------------------------------------------------------------------------------

    private void receiveScreen() {
        MapData map = terminal.receive(ScreenMap.BI03A);
        if (map == null) {
            map = new MapData(ScreenMap.BI03A);
        }
        in.guestNo = Cobol.upper(map.clean("GUESTNO"));
        in.arrival = Cobol.upper(map.clean("ARRIVAL"));
        in.status = Cobol.upper(map.clean("STATUS"));
        for (int i = 1; i <= PAGE_SIZE; i++) {
            in.sel[i] = Cobol.upper(map.clean("SEL" + i));
        }
    }

    private void sendScreen() {
        MapData out = new MapData(ScreenMap.BI03A);
        out.set("HDDATE", headerDate);
        out.set("GUESTNO", in.guestNo);
        out.set("GNAME", in.guestName);
        out.set("ARRIVAL", in.arrival);
        out.set("STATUS", in.status);
        out.attribute(Attr.UNPROT_FSET, "GUESTNO", "ARRIVAL", "STATUS");
        for (int i = 1; i <= PAGE_SIZE; i++) {
            String[] names = {"SEL" + i, "RES" + i, "NAM" + i, "TYP" + i, "ARR" + i, "DEP" + i,
                "GST" + i, "ROM" + i, "STA" + i};
            if (i > in.lineCount) {
                for (String name : names) {
                    out.set(name, "");
                }
                out.attribute(Attr.ASKIP_DRK, names);
            } else {
                Line line = in.lines[i];
                out.set(names[0], in.sel[i]);
                out.set(names[1], line.resNo);
                out.set(names[2], line.name);
                out.set(names[3], line.type);
                out.set(names[4], line.arrival);
                out.set(names[5], line.depart);
                out.set(names[6], line.guests);
                out.set(names[7], line.room);
                out.set(names[8], line.status);
                out.attribute(Attr.ASKIP, names);
                out.attribute(Attr.UNPROT_FSET, names[0]);
            }
        }
        out.set("PAGENO", in.page);
        out.set("MORE", in.more);
        if (error != null) {
            out.error(error);
        } else {
            out.cursor("GUESTNO");
        }
        out.set("MSGLINE", message);
        ca.input = in;
        send(out);
    }

    // Enter ---------------------------------------------------------------------------------

    private void refuse(String field, String id) {
        show(id);
        error = field;
    }

    /** With an unchanged selection, Enter acts on the S column; otherwise it lists afresh. */
    private void checkEntries() {
        receiveScreen();
        boolean marked = false;
        for (int i = 1; i <= in.lineCount; i++) {
            if (!in.sel[i].equals(" ")) {
                marked = true;
            }
        }
        if (ca.pageNo > 0 && marked && in.guestNo.equals(in.listedGuestNo)
                && in.arrival.equals(in.listedArrival) && in.status.equals(in.listedStatus)) {
            checkSelection();
        } else {
            checkSelectionFields();
            if (error == null) {
                startNewList();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void checkSelectionFields() {
        boolean noGuest = Cobol.isBlank(in.guestNo);
        boolean noArrival = Cobol.isBlank(in.arrival);
        if (noGuest == noArrival) {
            refuse("GUESTNO", "BI301E");
        } else if (!noGuest) {
            checkGuest();
        } else {
            checkArrival();
        }
        if (error == null && " BIOCN".indexOf(in.status.charAt(0)) < 0) {
            refuse("STATUS", "BI302E");
        }
    }

    private void checkGuest() {
        int number = Cobol.parseNumber(in.guestNo);
        if (number < 0) {
            refuse("GUESTNO", "BI025E");
            return;
        }
        gst = region.gst.read(Cobol.digits(number, 6));
        if (gst == null) {
            refuse("GUESTNO", "BI012E");
        } else {
            ts.byGuest = true;
            ts.guestNo = number;
            ts.arrival = 0;
            ts.guestName = Cobol.fullName(gst.last, gst.first, 46);
        }
    }

    private void checkArrival() {
        edit.dateToNumber(in.arrival);
        if (edit.ok()) {
            ts.byGuest = false;
            ts.guestNo = 0;
            ts.arrival = edit.date;
            ts.guestName = "";
        } else {
            refuse("ARRIVAL", "BI006E");
        }
    }

    private void startNewList() {
        ts.status = in.status;
        ts.typedGuestNo = in.guestNo;
        in.listedGuestNo = in.guestNo;
        ts.typedArrival = in.arrival;
        in.listedArrival = in.arrival;
        in.listedStatus = in.status;
        in.guestName = ts.guestName;
        listFirstPage();
    }

    /** Page 1 from the first key of the selection on its path; the queue is written anew. */
    private void listFirstPage() {
        deleteQueue();
        ts.pageNo = 0;
        String edge = ts.byGuest
                ? Cobol.digits(ts.guestNo, 6) + Cobol.digits(0, 15)
                : Cobol.digits(ts.arrival, 8) + Cobol.digits(0, 7);
        fetchForward(edge, true);
        if (fetched.isEmpty()) {
            in.clearLines();
            ca.pageNo = 0;
            show("BI303W");
        } else {
            showForwardPage();
            writeQueue();
        }
    }

    private void checkSelection() {
        int count = 0;
        int selected = 0;
        int bad = 0;
        for (int i = 1; i <= in.lineCount; i++) {
            char c = in.sel[i].charAt(0);
            if (c == 'S') {
                count++;
                if (selected == 0) {
                    selected = i;
                }
            } else if (c != ' ' && bad == 0) {
                bad = i;
            }
        }
        if (bad > 0) {
            refuse("SEL" + bad, "BI306E");
        } else if (count > 1) {
            refuse("SEL" + selected, "BI305E");
        } else {
            openReservation(selected);
        }
    }

    private void openReservation(int line) {
        ca.resNo = Integer.parseInt(in.lines[line].resNo);
        ca.linkAction = 'I';
        ca.returnFunction = "F03";
        ca.returnPage = ca.pageNo;
        ca.returnInput = in.listedGuestNo + in.listedArrival + in.listedStatus;
        ca.input = null;
        ca.nextMsgId = "";
        xctl("BIVO02");
    }

    // F7 and F8 -----------------------------------------------------------------------------

    private void pageForward() {
        receiveScreen();
        boolean found = readQueue();
        if (ca.pageNo == 0 || !found) {
            show("BI015W");
        } else {
            restoreListed();
            fetchForward(ts.lastKey, false);
            if (fetched.isEmpty()) {
                show("BI015W");
            } else {
                ts.pageNo = Cobol.fitInt(ts.pageNo + 1L, 3);
                showForwardPage();
                writeQueue();
            }
        }
        sendErase = false;
        sendScreen();
    }

    /** Fewer lines than a page means the list start moved, so page 1 shows afresh. */
    private void pageBack() {
        receiveScreen();
        boolean found = readQueue();
        if (ca.pageNo == 0 || !found) {
            show("BI014W");
        } else {
            restoreListed();
            fetchBackward(ts.firstKey);
            if (fetched.isEmpty()) {
                show("BI014W");
            } else if (fetched.size() < PAGE_SIZE) {
                listFirstPage();
            } else {
                showBackwardPage();
                writeQueue();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void restoreListed() {
        in.guestNo = in.listedGuestNo;
        in.arrival = in.listedArrival;
        in.status = in.listedStatus;
    }

    private void showForwardPage() {
        if (ts.pageNo == 0) {
            ts.pageNo = 1;
        }
        in.clearLines();
        in.lineCount = Math.min(fetched.size(), PAGE_SIZE);
        for (int i = 1; i <= in.lineCount; i++) {
            in.lines[i] = fetched.get(i - 1);
        }
        ts.firstKey = in.lines[1].key;
        ts.lastKey = in.lines[in.lineCount].key;
        showPageState(ts.pageNo > 1, fetched.size() > PAGE_SIZE);
    }

    private void showBackwardPage() {
        in.clearLines();
        in.lineCount = PAGE_SIZE;
        for (int i = 1; i <= PAGE_SIZE; i++) {
            in.lines[i] = fetched.get(PAGE_SIZE - i);
        }
        ts.firstKey = in.lines[1].key;
        ts.lastKey = in.lines[PAGE_SIZE].key;
        boolean previous = fetched.size() > PAGE_SIZE;
        if (previous) {
            ts.pageNo = ts.pageNo > 2 ? ts.pageNo - 1 : 2;
        } else {
            ts.pageNo = 1;
        }
        showPageState(previous, true);
    }

    private void showPageState(boolean previous, boolean next) {
        ca.pageNo = ts.pageNo;
        String number = Cobol.trim(Cobol.edit("ZZ9", ts.pageNo));
        in.page = "Page " + number;
        if (previous && next) {
            in.more = "More: F7 F8";
        } else if (previous) {
            in.more = "More: F7";
        } else if (next) {
            in.more = "More: F8";
        } else {
            in.more = "";
        }
        show("BI304I", number);
    }

    // Browses of BIRSVP1 or BIRSVP2 ---------------------------------------------------------

    private Ksds.AltPath<Rec.Rsv> choosePath() {
        ca.pagePath = ts.byGuest ? "BIRSVP1" : "BIRSVP2";
        return ts.byGuest ? region.rsvByGuest : region.rsvByArrival;
    }

    /** Up to 13 lines at or after the edge key. */
    private void fetchForward(String edge, boolean edgeIncluded) {
        fetched.clear();
        gst = null;
        Ksds.Browse<Rec.Rsv> browse = choosePath().startBrowse(edge);
        Rec.Rsv rsv = browse == null ? null : browse.next();
        while (rsv != null && fetched.size() <= PAGE_SIZE) {
            String key = rowKey(rsv);
            int order = key.compareTo(edge);
            if (order > 0 || order == 0 && edgeIncluded) {
                if (!inSelection(rsv)) {
                    return;
                }
                takeRow(rsv, key);
            }
            rsv = browse.next();
        }
    }

    /** Up to 13 lines before the edge key, the nearest first. */
    private void fetchBackward(String edge) {
        fetched.clear();
        gst = null;
        Ksds.AltPath<Rec.Rsv> path = choosePath();
        Ksds.Browse<Rec.Rsv> browse = path.startBrowse(edge);
        if (browse == null) {
            browse = path.startBrowse(Ksds.Browse.HIGH_VALUES);
        }
        Rec.Rsv rsv = browse.previous();
        while (rsv != null && fetched.size() <= PAGE_SIZE) {
            String key = rowKey(rsv);
            if (key.compareTo(edge) < 0) {
                if (!inSelection(rsv)) {
                    return;
                }
                takeRow(rsv, key);
            }
            rsv = browse.previous();
        }
    }

    private String rowKey(Rec.Rsv rsv) {
        return ts.byGuest ? rsv.p1Key() : rsv.p2Key();
    }

    private boolean inSelection(Rec.Rsv rsv) {
        return ts.byGuest ? rsv.guest == ts.guestNo : rsv.arrival == ts.arrival;
    }

    private void takeRow(Rec.Rsv rsv, String key) {
        char status = ts.status.charAt(0);
        if (status != ' ' && status != rsv.status) {
            return;
        }
        if (gst == null || gst.number != rsv.guest) {
            String guestKey = Cobol.digits(rsv.guest, 6);
            gst = region.gst.read(guestKey);
            if (gst == null) {
                throw fail("KEEP-ROW", "READ BIGST", "BIGST", guestKey, 0, 0,
                        "GUEST OF RESERVATION IS MISSING");
            }
        }
        Line line = new Line();
        line.key = key;
        line.resNo = Cobol.digits(rsv.number, 7);
        line.name = Cobol.fullName(gst.last, gst.first, 22);
        line.type = rsv.type;
        line.arrival = Cobol.screenDate(rsv.arrival);
        line.depart = Cobol.screenDate(rsv.depart);
        line.guests = Cobol.digits(rsv.guests, 1);
        line.room = rsv.room == 0 ? "" : Cobol.digits(rsv.room, 3);
        line.status = rsv.statusName();
        fetched.add(line);
    }

    // TS queue ------------------------------------------------------------------------------

    /** False for QIDERR; the page number is then zero. */
    private boolean readQueue() {
        List<Object> items = region.queues.get(queueName);
        if (items != null && !items.isEmpty() && items.get(0) instanceof Page page) {
            ts = page.copy();
            return true;
        }
        ca.pageNo = 0;
        return false;
    }

    private void writeQueue() {
        List<Object> items = region.queues.computeIfAbsent(queueName, k -> new ArrayList<>());
        if (items.isEmpty()) {
            items.add(ts.copy());
        } else {
            items.set(0, ts.copy());
        }
    }

    private void deleteQueue() {
        region.queues.remove(queueName);
    }
}
