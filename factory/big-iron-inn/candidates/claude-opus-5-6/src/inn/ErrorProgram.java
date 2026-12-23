package inn;

import java.util.Arrays;

/** BIVE00: shows the technical error screen and ends the session. */
final class ErrorProgram {
    static final String PROGRAM = "BIVE00";

    private static final String LEADER = ". . . . . . . . :";
    private static final int FIRST_DETAIL_ROW = 6;

    private final Cics.Task task;
    private final String[] rows = new String[Terminal.ROWS];
    private int row = FIRST_DETAIL_ROW;

    ErrorProgram(Cics.Task task) {
        this.task = task;
    }

    void run() {
        ErrorBlock error = task.commarea instanceof ErrorBlock block ? block : abendFacts();
        if (!error.rolledBack) {
            task.uow.rollback();
            error.rolledBack = true;
        }
        formatReport(error);
        task.terminal.sendText(String.join("", rows));
        throw new Cics.Return(null, null);
    }

    /** Entered as the abend exit: CICS knows the program and the code. */
    private ErrorBlock abendFacts() {
        ErrorBlock error = new ErrorBlock();
        error.command = "HANDLE ABEND EXIT";
        error.abcode = task.abendCode;
        error.program = task.abendProgram;
        error.transid = task.tranid;
        error.termid = task.terminal.id;
        return error;
    }

    private void formatReport(ErrorBlock error) {
        Arrays.fill(rows, Cobol.spaces(Terminal.COLUMNS));
        setRow(1, "BIE00   BIG IRON INN   TECHNICAL ERROR");
        setRow(3, "A technical problem stopped this transaction.");
        setRow(4, error.rolledBack
                ? "The changes of the current action were undone."
                : "The changes of the current action may be lost.");
        addDetail("Program", error.program);
        addDetail("Paragraph", error.paragraph);
        addDetail("Command", error.command);
        addDetail("File", error.file);
        addDetail("Key", error.ridfld);
        addDetail("RESP", editCode(error.resp));
        addDetail("RESP2", editCode(error.resp2));
        addDetail("Abend code", error.abcode);
        addDetail("Transaction", error.transid);
        addDetail("Terminal", error.termid);
        addDetail("Function", error.function);
        addDetail("Detail", error.detail);
        setRow(20, "Please report the details above to system support.");
        setRow(21, "The session has ended; clear the screen to start over.");
    }

    /** The text starts in the second position of its row. */
    private void setRow(int number, String text) {
        rows[number - 1] = Cobol.fit(" " + text, Terminal.COLUMNS);
    }

    /** One "label . . . : value" line; an empty value reads "(none)". */
    private void addDetail(String label, String value) {
        String shown = Cobol.isSpaces(value) ? "(none)" : value;
        setRow(row, label + LEADER.substring(label.length()) + "  " + shown);
        row++;
    }

    /** PIC -(9)9: ten positions, right-justified. */
    private static String editCode(int code) {
        String text = Integer.toString(code);
        return Cobol.spaces(10 - text.length()) + text;
    }
}
