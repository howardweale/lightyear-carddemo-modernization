package inn;

/** Copybook BIVCCOMM: the context area of one terminal, passed by RETURN TRANSID and XCTL. */
final class CommArea {
    static final char ENTRY = 'E';
    static final char CONFIRM = 'C';
    static final char DELETE = 'D';
    static final char LOOP = 'L';

    // CA-HEADER
    boolean valid;
    String program = "";
    String function = "";
    String screen = "";
    char state = ' ';
    char action = ' ';
    int businessDate;
    char auditState = ' ';
    String nextMsgId = "";

    // CA-KEYS
    int resNo;
    int guestNo;
    int roomNo;
    String roomType = "";
    String chargeCode = "";
    int folioSeq;
    int floor;

    // CA-COUNTERS: slots 1 to 4
    int counterUsed;
    final String[] counterFile = new String[5];
    final String[] counterKey = new String[5];
    final int[] counterValue = new int[5];

    // CA-LINK
    String returnFunction = "";
    int returnPage;
    String returnInput = "";
    String linkType = "";
    int linkArrival;
    int linkDeparture;
    int linkGuests;
    char linkAction = ' ';
    String linkMsgId = "";

    // CA-PAGING
    int pageNo;
    char pageEdge = ' ';
    String pagePath = "";
    int sweepSkipped;
    int sweepService;
    int sweepCleaned;

    /** CA-INPUT: an object of the owning program; null stands for spaces. */
    Object input;

    CommArea() {
        initCounters();
    }

    void initKeys() {
        resNo = 0;
        guestNo = 0;
        roomNo = 0;
        roomType = "";
        chargeCode = "";
        folioSeq = 0;
        floor = 0;
    }

    void initCounters() {
        counterUsed = 0;
        for (int i = 0; i < counterFile.length; i++) {
            counterFile[i] = "";
            counterKey[i] = "";
            counterValue[i] = 0;
        }
    }

    void initLink() {
        returnFunction = "";
        returnPage = 0;
        returnInput = "";
        linkType = "";
        linkArrival = 0;
        linkDeparture = 0;
        linkGuests = 0;
        linkAction = ' ';
        linkMsgId = "";
    }

    void initPaging() {
        pageNo = 0;
        pageEdge = ' ';
        pagePath = "";
        sweepSkipped = 0;
        sweepService = 0;
        sweepCleaned = 0;
    }

    void counter(int slot, String file, String key, int value) {
        counterFile[slot] = file;
        counterKey[slot] = key;
        counterValue[slot] = value;
    }

    boolean auditRunning() {
        return auditState == 'R';
    }
}
