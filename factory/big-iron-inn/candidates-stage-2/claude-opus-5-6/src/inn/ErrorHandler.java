package inn;

/** Program BIVE00: the technical error screen. It ends the session. */
final class ErrorHandler {
    private static final String LEADER = ". . . . . . . . :";
    private static final int VALUE_SIZE = 60;

    private final Task task;
    private final ErrorBlock er;
    private final String[] rows = new String[Terminal.ROWS + 1];
    private int line = 6;

    ErrorHandler(Task task, ErrorBlock er) {
        this.task = task;
        this.er = er;
    }

    void run() {
        if (!er.rolledBack) {
            task.work.rollback();
            er.rolledBack = true;
        }
        for (int i = 1; i <= Terminal.ROWS; i++) {
            rows[i] = "";
        }
        rows[1] = " BIE00   BIG IRON INN   TECHNICAL ERROR";
        rows[3] = " A technical problem stopped this transaction.";
        rows[4] = " The changes of the current action were undone.";
        detail("Program", er.program);
        detail("Paragraph", er.paragraph);
        detail("Command", er.command);
        detail("File", er.file);
        detail("Key", er.key);
        detail("RESP", Cobol.edit("---------9", er.resp));
        detail("RESP2", Cobol.edit("---------9", er.resp2));
        detail("Abend code", er.abendCode);
        detail("Transaction", er.transId);
        detail("Terminal", er.termId);
        detail("Function", er.function);
        detail("Detail", er.detail);
        rows[20] = " Please report the details above to system support.";
        rows[21] = " The session has ended; clear the screen to start over.";
        StringBuilder sb = new StringBuilder(Terminal.ROWS * Terminal.COLUMNS);
        for (int i = 1; i <= Terminal.ROWS; i++) {
            sb.append(Cobol.pad(rows[i], Terminal.COLUMNS));
        }
        task.terminal.sendText(sb.toString());
        throw new Task.Return(null, null);
    }

    /** One "label . . . : value" line; an empty value reads "(none)". */
    private void detail(String label, String value) {
        String shown = Cobol.isBlank(value) ? "(none)" : value;
        String left = " " + label + LEADER.substring(label.length());
        rows[line] = Cobol.pad(left, 20) + Cobol.pad(shown, VALUE_SIZE);
        line++;
    }
}
