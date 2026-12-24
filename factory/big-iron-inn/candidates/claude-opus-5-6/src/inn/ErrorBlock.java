package inn;

/** BIVCERR, the error block that a failing program passes to BIVE00. */
final class ErrorBlock {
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
    boolean rolledBack;
    String detail = "";

    /** Names the command that is about to be judged. */
    void at(String paragraphName, String commandText, String fileName, String key) {
        paragraph = paragraphName;
        command = commandText;
        file = fileName;
        ridfld = key;
    }
}
