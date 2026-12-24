package inn;

import java.util.Arrays;

final class Bive00 extends Program {
    private final char[] report = new char[1920];
    private int line = 6;

    Bive00(Cics task) {
        super(task, COMMON_SIZE);
    }

    String abend(String program) {
        ER_KIND.set("A");
        ER_PROGRAM.set(program);
        ER_ABCODE.set("ASRA");
        ER_COMMAND.set("HANDLE ABEND EXIT");
        ER_TRANSID.set(EIBTRNID);
        ER_TERMID.set(EIBTRMID);
        return BIVCERR.raw();
    }

    @Override
    void run() {
        if (task.area.length() >= BIVCERR.width) BIVCERR.put(task.area);
        if (!eq(ER_EYECATCHER, "BIVE")) {
            BIVCERR.initialize();
            ER_EYECATCHER.set("BIVE");
            ER_DETAIL.set("The COMMAREA received is not an error block.");
        }
        if (eq(ER_TRANSID, " ")) ER_TRANSID.set(EIBTRNID);
        if (eq(ER_TERMID, " ")) ER_TERMID.set(EIBTRMID);
        if (!eq(ER_ROLLBACK, "Y") && task.rollback() == Cics.NORMAL) ER_ROLLBACK.set("Y");

        Arrays.fill(report, ' ');
        put(1, 2, "BIE00   BIG IRON INN   TECHNICAL ERROR");
        put(3, 2, "A technical problem stopped this transaction.");
        put(4, 2, eq(ER_ROLLBACK, "Y")
                ? "The changes of the current action were undone."
                : "The changes of the current action may be lost.");
        detail("Program", ER_PROGRAM.raw());
        detail("Paragraph", ER_PARAGRAPH.raw());
        detail("Command", ER_COMMAND.raw());
        detail("File", ER_FILE.raw());
        detail("Key", ER_RIDFLD.raw());
        detail("RESP", code(ER_RESP));
        detail("RESP2", code(ER_RESP2));
        detail("Abend code", ER_ABCODE.raw());
        detail("Transaction", ER_TRANSID.raw());
        detail("Terminal", ER_TERMID.raw());
        detail("Function", ER_FUNCTION.raw());
        detail("Detail", ER_DETAIL.raw());
        put(20, 2, "Please report the details above to system support.");
        put(21, 2, "The session has ended; clear the screen to start over.");
        task.terminal.sendText(new String(report));
        task.finish(null, null);
    }

    private static String code(Field response) {
        String s = Integer.toString(response.integer());
        return " ".repeat(10 - s.length()) + s;
    }

    private void detail(String label, String value) {
        put(line, 2, ". . . . . . . . :");
        put(line, 2, label);
        put(line, 21, value.isBlank() ? "(none)" : value);
        line++;
    }

    private void put(int row, int col, String text) {
        text.getChars(0, Math.min(81 - col, text.length()), report, 80 * (row - 1) + col - 1);
    }
}
