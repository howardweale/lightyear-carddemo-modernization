package inn;

/** Error block passed to BIVE00 after unwinding the current action. */
final class Failure extends RuntimeException {
    private final String paragraph;
    private final String command;
    private final String file;
    private final String key;
    private final int resp;
    private final int resp2;
    private final String detail;

    private Failure(String paragraph, String command, String file, String key,
                    int resp, int resp2, String detail) {
        super(command);
        this.paragraph = paragraph;
        this.command = command;
        this.file = file;
        this.key = key;
        this.resp = resp;
        this.resp2 = resp2;
        this.detail = detail;
    }

    static Failure missing(String paragraph, String file, String key) {
        return new Failure(paragraph, "READ " + file, file, key, 13, 80, "");
    }

    static Failure badBusinessDate() {
        return new Failure("READ-CONTROL", "READ BICTL", "", "", 0, 0,
                "CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
    }

    private static String code(int value) {
        String digits = Integer.toString(value);
        return " ".repeat(10 - digits.length()) + digits;
    }

    Screen report(String program, String function, String transaction, String terminal) {
        String[] rows = new String[24];
        rows[0] = " BIE00   BIG IRON INN   TECHNICAL ERROR";
        rows[2] = " A technical problem stopped this transaction.";
        rows[3] = " The changes of the current action were undone.";
        rows[5] = line("Program", program);
        rows[6] = line("Paragraph", paragraph);
        rows[7] = line("Command", command);
        rows[8] = line("File", file);
        rows[9] = line("Key", key);
        rows[10] = line("RESP", code(resp));
        rows[11] = line("RESP2", code(resp2));
        rows[12] = line("Abend code", "");
        rows[13] = line("Transaction", transaction);
        rows[14] = line("Terminal", terminal);
        rows[15] = line("Function", function);
        rows[16] = line("Detail", detail);
        rows[19] = " Please report the details above to system support.";
        rows[20] = " The session has ended; clear the screen to start over.";

        StringBuilder buffer = new StringBuilder(1920);
        for (String row : rows) {
            buffer.append(Edit.pad(row == null ? "" : row, 80));
        }
        return Screen.text(buffer.toString());
    }

    private static String line(String label, String value) {
        String leader = ". . . . . . . . :";
        String prefix = " " + label + leader.substring(label.length()) + "  ";
        return prefix + (Edit.trim(value).isEmpty() ? "(none)" : value);
    }
}
