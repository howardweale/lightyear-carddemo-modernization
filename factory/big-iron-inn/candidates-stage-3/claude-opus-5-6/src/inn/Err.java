package inn;

import java.util.Arrays;

/** BIVCERR, the error block, and the technical screen BIVE00 shows from it. */
final class Err {
    String program = "";
    String paragraph = "";
    String command = "";
    int resp;
    int resp2;
    String file = "";
    String ridfld = "";
    String abcode = "";
    String transid = "";
    String termid = "";
    String function = "";
    String detail = "";

    /** The 24 rows of WS-SCREEN as one text of 1920 characters. */
    String report() {
        String[] rows = new String[24];
        Arrays.fill(rows, "");
        rows[0] = " BIE00   BIG IRON INN   TECHNICAL ERROR";
        rows[2] = " A technical problem stopped this transaction.";
        rows[3] = " The changes of the current action were undone.";
        rows[5] = detailLine("Program", program, 8);
        rows[6] = detailLine("Paragraph", paragraph, 30);
        rows[7] = detailLine("Command", command, 30);
        rows[8] = detailLine("File", file, 8);
        rows[9] = detailLine("Key", ridfld, 10);
        rows[10] = detailLine("RESP", Cob.right(Integer.toString(resp), 10), 10);
        rows[11] = detailLine("RESP2", Cob.right(Integer.toString(resp2), 10), 10);
        rows[12] = detailLine("Abend code", abcode, 4);
        rows[13] = detailLine("Transaction", transid, 4);
        rows[14] = detailLine("Terminal", termid, 4);
        rows[15] = detailLine("Function", function, 3);
        rows[16] = detailLine("Detail", detail, 60);
        rows[19] = " Please report the details above to system support.";
        rows[20] = " The session has ended; clear the screen to start over.";
        StringBuilder b = new StringBuilder(1920);
        for (String r : rows) {
            b.append(Cob.pad(r, 80));
        }
        return b.toString();
    }

    private static String detailLine(String label, String value, int len) {
        String leader = ". . . . . . . . :";
        String shown = Cob.pad(value, len);
        if (Cob.blank(shown)) {
            shown = "(none)";
        }
        return " " + label + leader.substring(label.length()) + "  " + shown;
    }
}
