package inn;

import java.util.ArrayList;
import java.util.List;

/** What the online programs have in common. Each run gets fresh working storage. */
abstract class Prog {
    static final int NOTFND = 13;
    static final int DUPREC = 14;

    /** The fields below a parsed number field. */
    enum Num {
        EMPTY, BAD, GOOD
    }

    final Task task;
    final Store store;
    final Terminal term;
    final String program;
    final String function;
    final String screenId;
    final Edit ed = new Edit();
    final Err er = new Err();

    CommArea ca;
    /** The control record as last read. */
    Rec.Ctl ctl;
    int businessDate;
    int businessDay;
    /** The business date as YYYY-MM-DD. */
    String dateText = "";
    /** WS-MESSAGE, at most 79 characters. */
    String message = "";
    /** WS-SEND-MODE: true for ERASE, false for DATAONLY. */
    boolean sendErase;
    /** WS-NUM-VALUE of the last parseNumber. */
    int numValue;
    /** The paragraph that reports a business date that is not valid. */
    String busDateParagraph = "READ-CONTROL";

    Prog(Task task, String program, String function, String screenId) {
        this.task = task;
        this.store = task.store;
        this.term = task.term;
        this.program = program;
        this.function = function;
        this.screenId = screenId;
    }

    /** The PROCEDURE DIVISION; it ends by one of the Task exceptions. */
    abstract void run();

    /** True when no COMMAREA came, or one that another program owns. */
    boolean firstEntry() {
        return term.ca == null || !program.equals(term.ca.program);
    }

    /** RETURN TRANSID with the context area. */
    Task.Leave endTask() {
        term.ca = ca;
        return new Task.Return("BV" + program.substring(4));
    }

    Task.Leave xctl(String target) {
        term.ca = ca;
        return new Task.Xctl(target);
    }

    Task.Leave returnToMenu() {
        ca.input = null;
        ca.nextMsgId = "";
        return xctl("BIVO00");
    }

    void setContext() {
        ca.program = program;
        ca.function = function;
        ca.screen = screenId;
        ca.businessDate = businessDate;
        ca.auditState = ctl.auditState;
    }

    /** READ-CONTROL: the control record and its business date. */
    void readControl() {
        Rec.Ctl c = store.ctl.read("1");
        if (c == null) {
            throw fileFailure("READ-CONTROL", "READ BICTL", "BICTL", "1", NOTFND);
        }
        ctl = c;
        setBusinessDate();
    }

    void setBusinessDate() {
        String text = ed.dateFromNumber(ctl.busDate);
        if (!ed.ok() || ctl.busDate == 0) {
            er.paragraph = busDateParagraph;
            er.command = "READ BICTL";
            throw detailFailure("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
        }
        dateText = text;
        businessDate = ctl.busDate;
        businessDay = Cob.dayOf(businessDate);
    }

    /** FORMAT-MESSAGE and FORMAT-MESSAGE-VALUES. */
    void msg(String id, String... values) {
        message = ed.message(id, values);
    }

    /** RECEIVE MAP; a key without data gives an empty map. */
    SymMap receive(MapDef def) {
        return term.receive(def);
    }

    void send(SymMap m) {
        if (sendErase) {
            term.sendErase(m);
        } else {
            term.sendData(m);
        }
    }

    /** Underscores count as unfilled positions. */
    static String clean(String s) {
        return s.replace('_', ' ');
    }

    /** Nulls and underscores become spaces, letters upper case. */
    static String cleanUpper(String s) {
        return Cob.upper(clean(s));
    }

    /** PARSE-NUMBER: spaces around the digits are dropped. */
    Num parseNumber(String text) {
        String s = Cob.trim(text);
        numValue = 0;
        if (s.isEmpty()) {
            return Num.EMPTY;
        }
        if (!Cob.digits(s)) {
            return Num.BAD;
        }
        numValue = Integer.parseInt(s);
        return Num.GOOD;
    }

    /** WS-CAPACITY: the rooms in service of a type, by path BIROMP1. */
    int countRoomsInService(String type) {
        int n = 0;
        for (Rec.Rom r : store.rom.path(0).tailMap(type, true).values()) {
            if (!r.type.equals(type)) {
                break;
            }
            if (r.inService()) {
                n++;
            }
        }
        return n;
    }

    /** The folio lines of one reservation in sequence, for reading only. */
    List<Rec.Fol> folio(int resNo) {
        List<Rec.Fol> lines = new ArrayList<>();
        for (Rec.Fol f : store.fol.from(Cob.num(resNo, 7))) {
            if (f.resno != resNo) {
                break;
            }
            lines.add(f);
        }
        return lines;
    }

    /** WRITEQ TD BVAU: one audit record in the unit of work. */
    void writeAudit(char action, String file, String key) {
        store.audit(Cob.num(businessDate, 8) + Cob.pad(task.transid, 4) + function + action
                + Cob.pad(file, 3) + Cob.pad(key, 10) + Cob.pad(term.id, 4) + Cob.spaces(47));
    }

    /** COMMIT-UPDATE. */
    void commit() {
        store.commit();
        ca.fileHold = ' ';
    }

    /** LOCK-CONTROL: the control record again, now with UPDATE. */
    void lockControl(String paragraph) {
        mark(paragraph, "READ BICTL UPDATE", "BICTL", "1");
        Rec.Ctl c = store.ctl.read("1");
        if (c == null) {
            throw fileFailure(NOTFND);
        }
        ctl = c;
    }

    /** Fills the error block before a command, as the programs do. */
    void mark(String paragraph, String command, String file, String key) {
        er.paragraph = paragraph;
        er.command = command;
        er.file = file;
        er.ridfld = key;
    }

    /** REWRITE of a record read with UPDATE. */
    <T extends Rec<T>> void rewrite(KFile<T> f, T rec, String paragraph, String file) {
        mark(paragraph, "REWRITE " + file, file, rec.key());
        if (!f.rewrite(rec)) {
            throw fileFailure(NOTFND);
        }
    }

    <T extends Rec<T>> void write(KFile<T> f, T rec, String paragraph, String file) {
        mark(paragraph, "WRITE " + file, file, rec.key());
        if (!f.write(rec)) {
            throw fileFailure(DUPREC);
        }
    }

    /** The display name: last name, comma, space and first name. */
    static String guestName(Rec.Gst g) {
        return Cob.pad(Cob.trim(g.last) + ", " + Cob.trim(g.first), 46);
    }

    /** FORMAT-DATE: YYYY-MM-DD without a check; the zero date shows blank. */
    static String showDate(int ymd) {
        if (ymd == 0) {
            return Cob.spaces(10);
        }
        String s = Cob.num(ymd, 8);
        return s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6);
    }

    /** The status name of the lists; an unknown status shows as it is. */
    static String listedStatus(char status) {
        return "BIOCN".indexOf(status) < 0 ? String.valueOf(status) : statusName(status);
    }

    // Temporary storage queue BIVQ plus the terminal identifier

    private String queueName() {
        return "BIVQ" + Cob.pad(term.id, 4);
    }

    /** READQ TS of one item, or null when the queue or the item is missing. */
    Object readQueue(int item) {
        List<Object> q = store.queues.get(queueName());
        return q == null || item < 1 || item > q.size() ? null : q.get(item - 1);
    }

    /** WRITEQ TS REWRITE, or a new last item when there is no such item. */
    void writeQueue(int item, Object record) {
        List<Object> q = store.queues.computeIfAbsent(queueName(), k -> new ArrayList<>());
        if (item >= 1 && item <= q.size()) {
            q.set(item - 1, record);
        } else {
            q.add(record);
        }
    }

    void deleteQueue() {
        store.queues.remove(queueName());
    }

    /** RSV-STATUS in words. */
    static String statusName(char status) {
        switch (status) {
            case 'B':
                return "Booked";
            case 'I':
                return "Checked in";
            case 'O':
                return "Checked out";
            case 'C':
                return "Canceled";
            default:
                return "No-show";
        }
    }

    /** FILE-FAILURE after the block was filled in. */
    Task.Leave fileFailure(int resp) {
        er.resp = resp;
        er.resp2 = resp == NOTFND ? 80 : resp == DUPREC ? 150 : 0;
        return leaveForErrorHandler();
    }

    Task.Leave fileFailure(String paragraph, String command, String file, String key, int resp) {
        er.paragraph = paragraph;
        er.command = command;
        er.file = file;
        er.ridfld = key;
        return fileFailure(resp);
    }

    Task.Leave detailFailure(String detail) {
        er.detail = detail;
        return leaveForErrorHandler();
    }

    private Task.Leave leaveForErrorHandler() {
        er.program = program;
        er.function = function;
        er.transid = task.transid;
        er.termid = term.id;
        task.failure = er;
        return new Task.Failed();
    }
}
