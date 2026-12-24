package inn;

/** The paragraphs that BIVO00 and BIVO04 have in common. */
abstract class OnlineProgram {
    private static final int MESSAGE_LENGTH = 79;

    final Cics.Task task;
    final Store store;
    final Terminal terminal;
    final ErrorBlock error = new ErrorBlock();
    private final String program;
    private final String function;
    private final String screenId;

    Context ca;
    Records.Control control;
    String dateText;
    String message = Cobol.spaces(MESSAGE_LENGTH);

    OnlineProgram(Cics.Task task, String program, String function, String screenId) {
        this.task = task;
        this.store = task.store;
        this.terminal = task.terminal;
        this.program = program;
        this.function = function;
        this.screenId = screenId;
    }

    /** Takes over the COMMAREA, or starts with an empty context area. */
    final void acceptContext() {
        ca = task.commarea instanceof Context area ? area : new Context();
    }

    /** True unless this program owns the context area, so it shows its first screen. */
    final boolean isFirstEntry() {
        return !ca.valid || !ca.program.equals(program);
    }

    final void setOwner() {
        ca.program = program;
        ca.function = function;
        ca.screen = screenId;
        ca.businessDate = control.busDate();
        ca.auditState = control.auditState();
    }

    /** READ-CONTROL, BR-01: the business date comes from the control record only. */
    final void readControl() {
        VsamFile.Read<Records.Control> read = store.control.read(Records.Control.KEY);
        if (!read.normal()) {
            error.at("READ-CONTROL", "READ BICTL", "BICTL", Records.Control.KEY);
            throw failure(read.resp(), read.resp2());
        }
        control = read.record();
        dateText = EditServices.showStoredDate(control.busDate());
        if (dateText == null || control.busDate() == 0) {
            error.paragraph = "READ-CONTROL";
            error.command = "READ BICTL";
            error.detail = "CTL-BUS-DATE IS NOT A VALID BUSINESS DATE";
            throw leaveForErrorHandler();
        }
    }

    final void formatMessage(String id, String... values) {
        showMessage(EditServices.formatMessage(id, values));
    }

    final void showMessage(String line) {
        message = Cobol.fit(line, MESSAGE_LENGTH);
    }

    /** CICS-FAILURE and FILE-FAILURE: the caller has named the command in the block. */
    final RuntimeException failure(int resp, int resp2) {
        error.resp = resp;
        error.resp2 = resp2;
        return leaveForErrorHandler();
    }

    /** Rolls back first, so the handler finds no open unit of work. */
    final RuntimeException leaveForErrorHandler() {
        error.program = program;
        error.function = function;
        error.transid = task.tranid;
        error.termid = terminal.id;
        task.uow.rollback();
        error.rolledBack = true;
        return new Cics.Xctl(ErrorProgram.PROGRAM, error);
    }

    /** INSPECT REPLACING: underscores and nulls of an input field are blanks. */
    static String blanked(String input) {
        return input.replace('_', ' ').replace('\0', ' ');
    }
}
