package inn;

/** Copybook BIVCERR: what a failing program tells the error handler BIVE00. */
final class ErrorBlock {
    String program = "";
    String paragraph = "";
    String command = "";
    int resp;
    int resp2;
    String file = "";
    String key = "";
    String abendCode = "";
    String transId = "";
    String termId = "";
    String function = "";
    boolean rolledBack;
    String detail = "";
}
