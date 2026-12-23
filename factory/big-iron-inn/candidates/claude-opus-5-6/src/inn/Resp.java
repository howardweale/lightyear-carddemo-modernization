package inn;

/** The CICS response codes (DFHRESP values) that the translated programs can meet. */
final class Resp {
    static final int NORMAL = 0;
    static final int NOTFND = 13;
    static final int INVREQ = 16;
    static final int NOTAUTH = 70;
    static final int DISABLED = 84;

    /** RESP2 of NOTFND on a keyed READ. */
    static final int KEY_NOT_FOUND = 80;
    /** RESP2 of INVREQ on a REWRITE without a preceding READ UPDATE. */
    static final int NO_READ_UPDATE = 30;

    private Resp() {
    }
}
