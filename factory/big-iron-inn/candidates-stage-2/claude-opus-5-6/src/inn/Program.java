package inn;

/** What the nine online programs have in common. One object serves one entry of a program into a task. */
abstract class Program {
    static final int RESP_NOTFND = 13;
    static final int RESP_DUPREC = 14;

    final Task task;
    final Region region;
    final Terminal terminal;
    final UnitOfWork work;
    /** EIBAID. */
    final String aid;
    final String programId;
    final String functionId;
    final String transaction;
    /** EIBCALEN is zero. */
    final boolean noCommArea;

    CommArea ca;
    final Edit edit = new Edit();
    /** WS-MESSAGE. */
    String message = "";
    /** WS-SEND-ERASE, otherwise WS-SEND-DATA. */
    boolean sendErase;

    /** The control record as last read. */
    Rec.Ctl ctl;
    int businessDate;
    int businessDay;
    /** The business date for the first row of the screen. */
    String headerDate = "";

    Program(Task task, CommArea commArea, String number) {
        this.task = task;
        this.region = task.region;
        this.terminal = task.terminal;
        this.work = task.work;
        this.aid = task.aid;
        this.programId = "BIVO" + number;
        this.functionId = "F" + number;
        this.transaction = "BV" + number;
        this.noCommArea = commArea == null;
        this.ca = commArea == null ? new CommArea() : commArea;
    }

    /** The main paragraph; it ends with RETURN or XCTL, both thrown. */
    abstract void run();

    /** EIBCALEN = 0 OR NOT CA-VALID. */
    boolean freshSession() {
        return noCommArea || !ca.valid;
    }

    void newCommArea() {
        ca = new CommArea();
        ca.valid = true;
    }

    /** SET-CONTEXT without the state, which some programs keep. */
    void setContext(String screen) {
        ca.program = programId;
        ca.function = functionId;
        ca.screen = screen;
        ca.businessDate = businessDate;
        ca.auditState = ctl.auditState;
    }

    /** RETURN TRANSID with the context area. */
    void endTask() {
        throw new Task.Return(transaction, ca);
    }

    void xctl(String program) {
        throw new Task.Xctl(program, ca, null);
    }

    /** READ-CONTROL: the business date comes from the control record only. */
    void readControl() {
        ctl = region.ctl.read("1");
        if (ctl == null) {
            fileFailure("READ-CONTROL", "READ BICTL", "BICTL", "1", RESP_NOTFND, 80);
        }
        useControl();
    }

    /** READ BICTL UPDATE: serializes the updates of all terminals. */
    void lockControl() {
        ctl = work.readForUpdate(region.ctl, "1");
        if (ctl == null) {
            fileFailure("LOCK-CONTROL", "READ BICTL UPDATE", "BICTL", "1", RESP_NOTFND, 80);
        }
        useControl();
    }

    private void useControl() {
        String text = edit.dateFromNumber(ctl.busDate);
        if (!edit.ok() || ctl.busDate == 0) {
            leave("READ-CONTROL", "READ BICTL", "CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
        }
        headerDate = text;
        businessDate = ctl.busDate;
        businessDay = Cobol.integerOfDate(businessDate);
    }

    /** FORMAT-MESSAGE and FORMAT-MESSAGE-VALUES. */
    void show(String id, String... values) {
        message = Cobol.pad(edit.message(id, values), 79);
    }

    void send(MapData map) {
        if (sendErase) {
            terminal.sendErase(map);
        } else {
            terminal.sendDataOnly(map);
        }
    }

    void audit(char action, String file, String key) {
        work.audit(businessDate, task.transId, functionId, action, file, key, terminal.id);
    }

    // Failures ------------------------------------------------------------------------------

    /** FILE-FAILURE. */
    RuntimeException fileFailure(String paragraph, String command, String file, String key,
            int resp, int resp2) {
        return fail(paragraph, command, file, key, resp, resp2, "");
    }

    /** LEAVE-FOR-ERROR-HANDLER with a detail text and no response code. */
    RuntimeException leave(String paragraph, String command, String detail) {
        return fail(paragraph, command, "", "", 0, 0, detail);
    }

    /** Rolls back and passes control to BIVE00. Never returns. */
    RuntimeException fail(String paragraph, String command, String file, String key, int resp,
            int resp2, String detail) {
        ErrorBlock er = new ErrorBlock();
        er.program = programId;
        er.function = functionId;
        er.transId = task.transId;
        er.termId = terminal.id;
        er.paragraph = paragraph;
        er.command = command;
        er.file = file;
        er.key = key;
        er.resp = resp;
        er.resp2 = resp2;
        er.detail = detail;
        work.rollback();
        er.rolledBack = true;
        throw new Task.Xctl("BIVE00", null, er);
    }
}
