package inn;

import java.util.NavigableMap;

/** BIVO03, the reservation list F03. */
final class Bivo03 extends Prog {
    private static final int PAGE_SIZE = 12;

    /** WS-TS-RECORD, the only item of the queue. */
    private static final class Page {
        /** G by guest, D by date. */
        char mode = ' ';
        int guestNo;
        int arrival;
        char status = ' ';
        String typedGuestno = Cob.spaces(6);
        String typedArrival = Cob.spaces(10);
        String gname = "";
        int pageNo;
        String firstKey = "";
        String lastKey = "";

        Page copy() {
            Page p = new Page();
            p.mode = mode;
            p.guestNo = guestNo;
            p.arrival = arrival;
            p.status = status;
            p.typedGuestno = typedGuestno;
            p.typedArrival = typedArrival;
            p.gname = gname;
            p.pageNo = pageNo;
            p.firstKey = firstKey;
            p.lastKey = lastKey;
            return p;
        }
    }

    /** WS-FETCH-ROW, also one LI-LINE. */
    private static final class Row {
        String key;
        String resno;
        String name;
        String type;
        String arr;
        String dep;
        String guests;
        String room;
        String stat;
    }

    /** WS-LIST-INPUT. */
    private static final class Input {
        String guestno = Cob.spaces(6);
        String arrival = Cob.spaces(10);
        String status = " ";
        final String[] sel = new String[PAGE_SIZE + 1];
        String listedGuestno = Cob.spaces(6);
        String listedArrival = Cob.spaces(10);
        String listedStatus = " ";
        String gname = "";
        int lines;
        final Row[] line = new Row[PAGE_SIZE + 1];
        String page = "";
        String more = "";

        Input() {
            clearLines();
        }

        void clearLines() {
            page = "";
            more = "";
            for (int i = 1; i <= PAGE_SIZE; i++) {
                line[i] = null;
                sel[i] = " ";
            }
            lines = 0;
        }
    }

    private Input in;
    private Page ts = new Page();
    /** WS-ERROR-FIELD: space, G, A, S or L. */
    private char error = ' ';
    private int errorLine;
    private final Row[] fetched = new Row[PAGE_SIZE + 2];
    private int fetchCount;
    private Rec.Gst gst;

    Bivo03(Task task) {
        super(task, "BIVO03", "F03", "BI03A");
    }

    @Override
    void run() {
        CommArea old = term.ca;
        ca = old == null ? new CommArea() : old;
        readControl();
        if (old == null) {
            startList();
        } else if (old.program.equals("BIVO02") && old.returnFunction.equals(function)) {
            resumeList();
        } else if (!old.program.equals(program)) {
            startList();
        } else {
            in = (Input) ca.input;
            enter();
            switch (task.aid) {
                case "ENTER":
                    checkEntries();
                    break;
                case "F3":
                    deleteQueue();
                    ca.pagePath = "";
                    ca.pageNo = 0;
                    throw returnToMenu();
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
                    msg("BI002E");
                    sendErase = true;
                    sendScreen();
                    break;
            }
        }
        throw endTask();
    }

    /** SET-CONTEXT, which also sets the entry state here. */
    private void enter() {
        setContext();
        ca.state = 'E';
    }

    private void startList() {
        enter();
        clearScreen();
    }

    private void resumeList() {
        enter();
        ca.returnFunction = "";
        ca.linkAction = ' ';
        ca.returnPage = 0;
        in = new Input();
        if (!loadPage()) {
            clearScreen();
            return;
        }
        in.guestno = ts.typedGuestno;
        in.listedGuestno = ts.typedGuestno;
        in.arrival = ts.typedArrival;
        in.listedArrival = ts.typedArrival;
        in.status = String.valueOf(ts.status);
        in.listedStatus = in.status;
        in.gname = ts.gname;
        fetchForward(ts.firstKey, true);
        if (fetchCount == 0) {
            listFirstPage();
        } else {
            showForwardPage();
            writeQueue(1, ts.copy());
        }
        sendErase = true;
        sendScreen();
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

    private void receiveScreen() {
        SymMap m = receive(Maps.BI03A);
        in.guestno = cleanUpper(m.in("GUESTNO"));
        in.arrival = cleanUpper(m.in("ARRIVAL"));
        in.status = cleanUpper(m.in("STATUS"));
        for (int i = 1; i <= PAGE_SIZE; i++) {
            in.sel[i] = cleanUpper(m.in("SEL" + Cob.num(i, 2)));
        }
    }

    private void sendScreen() {
        SymMap m = new SymMap(Maps.BI03A);
        m.put("HDDATE", dateText);
        m.put("GUESTNO", in.guestno).attr("GUESTNO", Attr.UNPROT_FSET);
        m.put("GNAME", in.gname);
        m.put("ARRIVAL", in.arrival).attr("ARRIVAL", Attr.UNPROT_FSET);
        m.put("STATUS", in.status).attr("STATUS", Attr.UNPROT_FSET);
        for (int i = 1; i <= PAGE_SIZE; i++) {
            sendLine(m, Cob.num(i, 2), i > in.lines ? null : in.line[i], in.sel[i]);
        }
        m.put("PAGENO", in.page);
        m.put("MORE", in.more);
        String wrong = null;
        switch (error) {
            case 'A':
                wrong = "ARRIVAL";
                break;
            case 'S':
                wrong = "STATUS";
                break;
            case 'L':
                wrong = "SEL" + Cob.num(errorLine, 2);
                break;
            case 'G':
                wrong = "GUESTNO";
                break;
            default:
                m.cursor("GUESTNO");
                break;
        }
        if (wrong != null) {
            m.attr(wrong, Attr.UNPROT_BRT_FSET).cursor(wrong);
        }
        m.put("MSGLINE", message);
        ca.input = in;
        send(m);
    }

    private static void sendLine(SymMap m, String n, Row r, String sel) {
        boolean used = r != null;
        m.put("SEL" + n, used ? sel : "").attr("SEL" + n, used ? Attr.UNPROT_FSET : Attr.ASKIP_DRK);
        String[] names = {"RES", "NAM", "TYP", "ARR", "DEP", "GST", "ROM", "STA"};
        String[] values = used
                ? new String[] {r.resno, r.name, r.type, r.arr, r.dep, r.guests, r.room, r.stat}
                : new String[] {"", "", "", "", "", "", "", ""};
        for (int i = 0; i < names.length; i++) {
            m.put(names[i] + n, values[i]).attr(names[i] + n, used ? Attr.ASKIP : Attr.ASKIP_DRK);
        }
    }

    private void fail(char field, String id) {
        msg(id);
        error = field;
    }

    // Enter

    private void checkEntries() {
        receiveScreen();
        int marks = 0;
        for (int i = 1; i <= in.lines; i++) {
            if (!in.sel[i].equals(" ")) {
                marks++;
            }
        }
        if (ca.pageNo > 0 && marks > 0 && in.guestno.equals(in.listedGuestno)
                && in.arrival.equals(in.listedArrival) && in.status.equals(in.listedStatus)) {
            checkSelection();
        } else {
            checkSelectionFields();
            if (error == ' ') {
                startNewList();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void checkSelectionFields() {
        boolean noGuest = Cob.blank(in.guestno);
        boolean noArrival = Cob.blank(in.arrival);
        if (noGuest == noArrival) {
            fail('G', "BI301E");
        } else if (!noGuest) {
            checkGuest();
        } else {
            checkArrival();
        }
        if (error == ' ' && " BIOCN".indexOf(in.status.charAt(0)) < 0) {
            fail('S', "BI302E");
        }
    }

    private void checkGuest() {
        if (parseNumber(in.guestno) != Num.GOOD) {
            fail('G', "BI025E");
            return;
        }
        gst = store.gst.read(Cob.num(numValue, 6));
        if (gst == null) {
            fail('G', "BI012E");
        } else {
            ts.mode = 'G';
            ts.guestNo = gst.number;
            ts.arrival = 0;
            ts.gname = guestName(gst);
        }
    }

    private void checkArrival() {
        if (ed.dateToNumber(in.arrival)) {
            ts.mode = 'D';
            ts.guestNo = 0;
            ts.arrival = ed.date;
            ts.gname = "";
        } else {
            fail('A', "BI006E");
        }
    }

    private void startNewList() {
        ts.status = in.status.charAt(0);
        ts.typedGuestno = in.guestno;
        in.listedGuestno = in.guestno;
        ts.typedArrival = in.arrival;
        in.listedArrival = in.arrival;
        in.listedStatus = in.status;
        in.gname = ts.gname;
        listFirstPage();
    }

    private void listFirstPage() {
        deleteQueue();
        ts.pageNo = 0;
        String start = ts.mode == 'G'
                ? Cob.num(ts.guestNo, 6) + Cob.num(0, 15)
                : Cob.num(ts.arrival, 8) + Cob.num(0, 7);
        fetchForward(start, true);
        if (fetchCount == 0) {
            in.clearLines();
            ca.pageNo = 0;
            msg("BI303W");
        } else {
            showForwardPage();
            writeQueue(1, ts.copy());
        }
    }

    private void checkSelection() {
        int count = 0;
        int selLine = 0;
        int badLine = 0;
        for (int i = 1; i <= in.lines; i++) {
            if (in.sel[i].equals("S")) {
                count++;
                if (selLine == 0) {
                    selLine = i;
                }
            } else if (!in.sel[i].equals(" ") && badLine == 0) {
                badLine = i;
            }
        }
        if (badLine > 0) {
            fail('L', "BI306E");
            errorLine = badLine;
        } else if (count > 1) {
            fail('L', "BI305E");
            errorLine = selLine;
        } else {
            ca.resNo = Integer.parseInt(in.line[selLine].resno);
            ca.linkAction = 'I';
            ca.returnFunction = "F03";
            ca.returnPage = ca.pageNo;
            ca.returnInput = in.listedGuestno + in.listedArrival + in.listedStatus;
            ca.input = null;
            ca.nextMsgId = "";
            throw xctl("BIVO02");
        }
    }

    // F7 and F8

    private void pageForward() {
        receiveScreen();
        if (!loadPage() || ca.pageNo == 0) {
            msg("BI015W");
        } else {
            restoreListed();
            fetchForward(ts.lastKey, false);
            if (fetchCount == 0) {
                msg("BI015W");
            } else {
                ts.pageNo++;
                showForwardPage();
                writeQueue(1, ts.copy());
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void pageBack() {
        receiveScreen();
        if (!loadPage() || ca.pageNo == 0) {
            msg("BI014W");
        } else {
            restoreListed();
            fetchBackward(ts.firstKey);
            if (fetchCount == 0) {
                msg("BI014W");
            } else if (fetchCount < PAGE_SIZE) {
                listFirstPage();
            } else {
                showBackwardPage();
                writeQueue(1, ts.copy());
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void restoreListed() {
        in.guestno = in.listedGuestno;
        in.arrival = in.listedArrival;
        in.status = in.listedStatus;
    }

    private void showForwardPage() {
        if (ts.pageNo == 0) {
            ts.pageNo = 1;
        }
        in.clearLines();
        for (int i = 1; i <= fetchCount && i <= PAGE_SIZE; i++) {
            in.line[i] = fetched[i];
            in.lines = i;
        }
        ts.firstKey = fetched[1].key;
        ts.lastKey = fetched[in.lines].key;
        showPageState(ts.pageNo > 1, fetchCount > PAGE_SIZE);
    }

    private void showBackwardPage() {
        in.clearLines();
        for (int i = 1; i <= PAGE_SIZE; i++) {
            in.line[i] = fetched[PAGE_SIZE + 1 - i];
        }
        in.lines = PAGE_SIZE;
        ts.firstKey = fetched[PAGE_SIZE].key;
        ts.lastKey = fetched[1].key;
        boolean previous = fetchCount > PAGE_SIZE;
        if (previous) {
            ts.pageNo = ts.pageNo > 2 ? ts.pageNo - 1 : 2;
        } else {
            ts.pageNo = 1;
        }
        showPageState(previous, true);
    }

    private void showPageState(boolean previous, boolean next) {
        ca.pageNo = ts.pageNo;
        in.page = "Page " + ts.pageNo;
        if (previous && next) {
            in.more = "More: F7 F8";
        } else if (previous) {
            in.more = "More: F7";
        } else if (next) {
            in.more = "More: F8";
        } else {
            in.more = "";
        }
        msg("BI304I", Integer.toString(ts.pageNo));
    }

    // Browses

    private NavigableMap<String, Rec.Rsv> choosePath() {
        boolean byGuest = ts.mode == 'G';
        ca.pagePath = byGuest ? "BIRSVP1" : "BIRSVP2";
        return store.rsv.path(byGuest ? Store.P1 : Store.P2);
    }

    private void fetchForward(String edge, boolean included) {
        fetch(choosePath().tailMap(edge, included));
    }

    private void fetchBackward(String edge) {
        fetch(choosePath().headMap(edge, false).descendingMap());
    }

    /** Up to 13 lines of the selection that pass the status filter. */
    private void fetch(NavigableMap<String, Rec.Rsv> records) {
        fetchCount = 0;
        gst = null;
        for (Rec.Rsv r : records.values()) {
            boolean selected = ts.mode == 'G' ? r.guest == ts.guestNo : r.arrival == ts.arrival;
            if (!selected) {
                break;
            }
            if (ts.status == ' ' || ts.status == r.status) {
                fetchCount++;
                fetched[fetchCount] = keepRow(r);
                if (fetchCount > PAGE_SIZE) {
                    break;
                }
            }
        }
    }

    private Row keepRow(Rec.Rsv r) {
        if (gst == null || gst.number != r.guest) {
            String key = Cob.num(r.guest, 6);
            gst = store.gst.read(key);
            if (gst == null) {
                mark("KEEP-ROW", "READ BIGST", "BIGST", key);
                throw detailFailure("GUEST OF RESERVATION IS MISSING");
            }
        }
        Row w = new Row();
        w.key = ts.mode == 'G' ? r.p1() : r.p2();
        w.resno = Cob.num(r.number, 7);
        w.name = Cob.pad(guestName(gst), 22);
        w.type = r.type;
        w.arr = showDate(r.arrival);
        w.dep = showDate(r.depart);
        w.guests = Cob.num(r.guests, 1);
        w.room = r.room == 0 ? "" : Cob.num(r.room, 3);
        w.stat = listedStatus(r.status);
        return w;
    }

    /** READ-QUEUE: false, and no page shown, when the item is missing. */
    private boolean loadPage() {
        Object item = readQueue(1);
        if (item instanceof Page) {
            ts = ((Page) item).copy();
            return true;
        }
        ca.pageNo = 0;
        return false;
    }
}
